package com.v2nox.app

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal val Context.serverPreferences by preferencesDataStore(name = "servers")

class ServerRepository(context: Context) {
    private val dataStore = context.applicationContext.serverPreferences

    val servers: Flow<List<ServerConfig>> = dataStore.data.map { preferences ->
        decodeServers(preferences[SERVER_LIST_KEY].orEmpty())
    }

    val activeServerId: Flow<String?> = dataStore.data.map { preferences ->
        preferences[ACTIVE_SERVER_ID_KEY]
    }

    internal val selection = dataStore.data.map { preferences ->
        preferences[SERVER_LIST_KEY].orEmpty() to preferences[ACTIVE_SERVER_ID_KEY]
    }.distinctUntilChanged().map { (list, id) -> decodeServers(list) to id }.flowOn(Dispatchers.IO)

    val activeServer: Flow<ServerConfig?> = selection.map { (configs, activeId) ->
        configs.firstOrNull { it.id == activeId }
    }

    suspend fun measurePing(server: ServerConfig): Long = withContext(Dispatchers.IO) {
        ActiveProxyLatency.probe(server.id).also { recordPing(server, it) }
    }

    suspend fun recordPing(server: ServerConfig, latency: Long) {
        if (activeServerId.first() == server.id) {
            lastPing.value = server to latency
        }
    }

    suspend fun saveServer(config: ServerConfig) = saveServers(listOf(config))

    suspend fun saveServers(configs: List<ServerConfig>, selectFirst: Boolean = false) {
        dataStore.edit { preferences ->
            val current = decodeServers(preferences[SERVER_LIST_KEY].orEmpty()).associateBy { it.id }.toMutableMap()
            configs.forEach { current[it.id] = it }
            preferences[SERVER_LIST_KEY] = encodeServers(current.values.toList())
            if (selectFirst && preferences[ACTIVE_SERVER_ID_KEY] == null && configs.isNotEmpty()) {
                preferences[ACTIVE_SERVER_ID_KEY] = configs.first().id
            }
        }
    }

    suspend fun restoreSelection(expected: String, previous: String) {
        dataStore.edit {
            if (it[ACTIVE_SERVER_ID_KEY] == expected && decodeServers(it[SERVER_LIST_KEY].orEmpty()).any { s -> s.id == previous }) {
                it[ACTIVE_SERVER_ID_KEY] = previous
            }
        }
    }

    suspend fun removeServer(id: String) {
        dataStore.edit { preferences ->
            val updated = decodeServers(preferences[SERVER_LIST_KEY].orEmpty()).filterNot { it.id == id }
            preferences[SERVER_LIST_KEY] = encodeServers(updated)
            if (preferences[ACTIVE_SERVER_ID_KEY] == id) {
                if (updated.isEmpty()) preferences.remove(ACTIVE_SERVER_ID_KEY)
                else preferences[ACTIVE_SERVER_ID_KEY] = updated.first().id
            }
        }
    }

    internal fun replaceSubscriptionServers(preferences: MutablePreferences, subscriptionId: String, newServers: List<ServerConfig>) {
        val current = decodeServers(preferences[SERVER_LIST_KEY].orEmpty())
        val previous = current.filter { it.subscriptionId == subscriptionId }
        val replacements = matchSubscriptionServers(previous, newServers, subscriptionId)
        val updated = current.filterNot { it.subscriptionId == subscriptionId } + replacements
        preferences[SERVER_LIST_KEY] = encodeServers(updated)

        val activeId = preferences[ACTIVE_SERVER_ID_KEY]
        if (previous.any { it.id == activeId } && replacements.none { it.id == activeId }) {
            val nextActiveId = (replacements.firstOrNull() ?: updated.firstOrNull())?.id
            if (nextActiveId == null) preferences.remove(ACTIVE_SERVER_ID_KEY)
            else preferences[ACTIVE_SERVER_ID_KEY] = nextActiveId
        } else if (activeId == null && replacements.isNotEmpty()) {
            preferences[ACTIVE_SERVER_ID_KEY] = replacements.first().id
        }
    }

    suspend fun setActiveServerId(id: String?) {
        dataStore.edit { preferences ->
            if (id == null) preferences.remove(ACTIVE_SERVER_ID_KEY)
            else preferences[ACTIVE_SERVER_ID_KEY] = id
        }
    }

    private fun decodeServers(value: String): List<ServerConfig> {
        if (value.isBlank()) return emptyList()

        return runCatching {
            val array = JSONArray(value)
            buildList {
                for (index in 0 until array.length()) {
                    runCatching {
                        val item = array.getJSONObject(index)
                        ServerConfig(
                            id = item.getString("id"),
                            name = item.getString("name"),
                            address = item.getString("address"),
                            port = item.getInt("port"),
                            rawUrl = item.optionalString("rawUrl"),
                            security = item.optionalString("security"),
                            protocol = item.optionalString("protocol") ?: "VLESS",
                            subscriptionId = item.optionalString("subscriptionId"),
                            outboundJson = item.optionalString("outboundJson"),
                            fullConfigJson = item.optionalString("fullConfigJson"),
                        )
                    }.getOrNull()?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeServers(servers: List<ServerConfig>): String = JSONArray().apply {
        servers.forEach { config ->
            put(JSONObject().apply {
                put("id", config.id)
                put("name", config.name)
                put("address", config.address)
                put("port", config.port)
                put("rawUrl", config.rawUrl ?: JSONObject.NULL)
                put("security", config.security ?: JSONObject.NULL)
                put("protocol", config.protocol)
                put("subscriptionId", config.subscriptionId ?: JSONObject.NULL)
                put("outboundJson", config.outboundJson ?: JSONObject.NULL)
                put("fullConfigJson", config.fullConfigJson ?: JSONObject.NULL)
            })
        }
    }.toString()

    private fun JSONObject.optionalString(name: String): String? =
        if (isNull(name) || !has(name)) null else optString(name)

    companion object {
        internal val lastPing = MutableStateFlow<Pair<ServerConfig, Long>?>(null)
        private val SERVER_LIST_KEY = stringPreferencesKey("server_list")
        private val ACTIVE_SERVER_ID_KEY = stringPreferencesKey("active_server_id")
    }
}

internal fun matchSubscriptionServers(
    previous: List<ServerConfig>,
    incoming: List<ServerConfig>,
    subscriptionId: String,
): List<ServerConfig> {
    val oldByIdentity = previous.groupBy { it.refreshIdentity }
        .mapValues { (_, servers) -> ArrayDeque(servers) }
    val exactMatches = incoming.map { oldByIdentity[it.refreshIdentity]?.removeFirstOrNull() }
    val unmatchedPrevious = oldByIdentity.values.flatten().groupBy { it.subscriptionEndpoint }
    val unmatchedIncoming = incoming.filterIndexed { index, _ -> exactMatches[index] == null }
        .groupingBy { it.subscriptionEndpoint }.eachCount()

    return incoming.mapIndexed { index, server ->
        val endpoint = server.subscriptionEndpoint
        val match = exactMatches[index] ?: unmatchedPrevious[endpoint]?.singleOrNull()
            ?.takeIf { unmatchedIncoming[endpoint] == 1 }
        server.copy(id = match?.id ?: server.id, subscriptionId = subscriptionId)
    }
}

private data class SubscriptionEndpoint(val name: String, val protocol: String, val address: String, val port: Int)

private val ServerConfig.subscriptionEndpoint: SubscriptionEndpoint
    get() = SubscriptionEndpoint(name, protocol.lowercase(), address.lowercase(), port)
