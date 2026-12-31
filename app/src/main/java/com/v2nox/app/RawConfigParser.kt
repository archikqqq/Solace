package com.v2nox.app

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.util.UUID

/** Reads full client configs without rebuilding or dropping outbound settings. */
object RawConfigParser {
    private val proxyProtocols = setOf("vless", "vmess", "trojan", "shadowsocks")

    /** Null means a different dialect; an empty list means no supported proxies. */
    fun parse(body: String): List<ServerConfig>? = parse(body, storedFull = false)

    private fun parse(body: String, storedFull: Boolean): List<ServerConfig>? {
        require(body.toByteArray().size <= SubscriptionFetcher.MAX_BODY_BYTES) { "Слишком большая конфигурация" }
        val text = body.trim().removePrefix("\uFEFF").trim()
        if (!text.startsWith("[") && !text.startsWith("{")) return null
        val root = runCatching {
            val tokener = JSONTokener(text)
            tokener.nextValue().also { require(tokener.nextClean() == '\u0000') }
        }.getOrNull() ?: return null
        val bundle = root is JSONObject && root.has("outbound") && !root.has("outbounds")
        val configs = when (root) {
            is JSONObject -> if (bundle) {
                val outbounds = JSONArray().put(root.getJSONObject("outbound"))
                val extra = if (root.has("extra")) root.getJSONArray("extra") else JSONArray()
                for (i in 0 until extra.length()) outbounds.put(extra.getJSONObject(i))
                listOf(JSONObject().put("outbounds", outbounds))
            } else listOf(root)
            is JSONArray -> root.objects()
            else -> return null
        }
        if (configs.none { it.optJSONArray("outbounds") != null }) return null

        var remaining = SubscriptionFetcher.MAX_BODY_BYTES * 2
        return configs.flatMap { config ->
            val outbounds = config.optJSONArray("outbounds")?.objects().orEmpty()
            val proxies = (if (bundle) outbounds.take(1) else outbounds).filter { it.optString("protocol") in proxyProtocols }
            val remarks = config.optString("remarks", "").trim()
            // Older imports stored even name-only metadata as a full config.
            val fullConfig = (storedFull && config.has("name")) ||
                config.keys().asSequence().any { it !in setOf("remarks", "name", "outbounds") }
            if (fullConfig && proxies.isNotEmpty()) {
                VpnTunnelConfig.validateRaw(JSONObject(config.toString()))
            }
            val profiles = proxies.asSequence().mapNotNull { source ->
                val endpoint = source.proxyEndpoint() ?: return@mapNotNull null
                val address = endpoint.optString("address", "")
                val port = endpoint.optInt("port", 0)
                if (address.isBlank() || port !in 1..65535) return@mapNotNull null
                val tag = source.optString("tag", "")
                val name = when {
                    !fullConfig && proxies.size > 1 && remarks.isNotEmpty() && tag.isNotEmpty() -> "$remarks · $tag"
                    remarks.isNotEmpty() -> remarks
                    tag.isNotEmpty() -> tag
                    else -> address
                }
                val serialized = source.toString()
                remaining -= serialized.length + name.length
                require(remaining >= 0) { "Слишком большой набор профилей" }
                val outbound = JSONObject(serialized).put("tag", "proxy")
                val extra = JSONArray()
                val visited = mutableSetOf(tag)
                var dependency = if (fullConfig) null else source.dialerProxy()
                while (!dependency.isNullOrBlank() && visited.add(dependency)) {
                    val linked = outbounds.firstOrNull { it.optString("tag") == dependency } ?: break
                    val linkedJson = linked.toString()
                    remaining -= linkedJson.length
                    require(remaining >= 0) { "Слишком большой набор профилей" }
                    extra.put(JSONObject(linkedJson))
                    dependency = linked.dialerProxy()
                }
                ServerConfig(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    address = address,
                    port = port,
                    protocol = source.getString("protocol").uppercase(),
                    security = source.optJSONObject("streamSettings")
                        ?.optString("security", "")?.takeIf(String::isNotBlank),
                    outboundJson = JSONObject().put("outbound", outbound).put("extra", extra).toString(),
                    fullConfigJson = if (fullConfig) config.toString() else null,
                )
            }
            (if (fullConfig) profiles.take(1) else profiles).toList()
        }.distinctBy { it.fullConfigJson ?: it.identityKey }
    }

    fun singleProfile(text: String): ServerConfig =
        parse(text)?.singleOrNull() ?: error("Нужен один поддерживаемый профиль Xray")

    fun validateStored(config: ServerConfig) {
        val text = config.fullConfigJson ?: config.outboundJson ?: return
        val parsed = requireNotNull(parse(text, storedFull = config.fullConfigJson != null)?.singleOrNull())
        require((config.fullConfigJson != null) == (parsed.fullConfigJson != null))
    }

    private fun JSONArray.objects(): List<JSONObject> =
        (0 until length()).mapNotNull { optJSONObject(it) }

    private fun JSONObject.dialerProxy(): String? =
        optJSONObject("streamSettings")?.optJSONObject("sockopt")?.optString("dialerProxy")
}

internal fun JSONObject.proxyEndpoint(): JSONObject? {
    val settings = optJSONObject("settings") ?: this
    return settings.optJSONArray("vnext")?.optJSONObject(0)
        ?: settings.optJSONArray("servers")?.optJSONObject(0)
        ?: settings
}
