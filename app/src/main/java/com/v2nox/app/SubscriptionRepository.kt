// Ported from ChumpyXray/Chumpy (MIT)
package com.v2nox.app

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class SubscriptionRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.subscriptionPreferences
    private val servers = ServerRepository(appContext)
    private val fetcher = SubscriptionFetcher(appContext)

    // Keep metadata, servers and selection in one DataStore transaction, including deletion.
    private val profiles = appContext.serverPreferences
    private suspend fun migrate() {
        val legacy = dataStore.data.first()[SUBSCRIPTION_LIST_KEY] ?: return
        profiles.edit { if (it[SUBSCRIPTION_LIST_KEY] == null) it[SUBSCRIPTION_LIST_KEY] = legacy }
        dataStore.edit { it.remove(SUBSCRIPTION_LIST_KEY) }
    }

    val subscriptions: Flow<List<SubscriptionConfig>> = profiles.data.onStart { migrate() }
        .map { it[SUBSCRIPTION_LIST_KEY].orEmpty() }.distinctUntilChanged()
        .map(::decodeSubscriptions).flowOn(Dispatchers.IO)

    val autoUpdateSettings = dataStore.data.map { preferences ->
        SubscriptionAutoUpdateSettings(
            enabled = preferences[AUTO_UPDATE_ENABLED] ?: false,
            intervalHours = preferences[AUTO_UPDATE_HOURS]?.takeIf { it in SubscriptionAutoUpdateSettings.intervals } ?: 6,
            wifiOnly = preferences[AUTO_UPDATE_WIFI] ?: false,
        )
    }

    suspend fun setAutoUpdate(enabled: Boolean? = null, hours: Int? = null, wifiOnly: Boolean? = null) {
        require(hours == null || hours in SubscriptionAutoUpdateSettings.intervals)
        scheduleLock.withLock {
            dataStore.edit {
                enabled?.let { value -> it[AUTO_UPDATE_ENABLED] = value }
                hours?.let { value -> it[AUTO_UPDATE_HOURS] = value }
                wifiOnly?.let { value -> it[AUTO_UPDATE_WIFI] = value }
            }
            scheduleAutoUpdates()
        }
    }

    suspend fun restoreAutoUpdates() = scheduleLock.withLock {
        val manager = WorkManager.getInstance(appContext)
        subscriptions.first().forEach { manager.cancelUniqueWork(WORK_PREFIX + it.id) }
        scheduleAutoUpdates()
    }

    suspend fun subscriptionById(id: String): SubscriptionConfig? =
        subscriptions.first().firstOrNull { it.id == id }

    suspend fun add(url: String, name: String? = null): Result<SubscriptionConfig> =
        withContext(Dispatchers.IO) {
            resultOf {
                val normalizedUrl = fetcher.normalizeUrl(url)
                val response = fetchWithNestedExpansion(normalizedUrl)
                val (parsed, warning) = parseResponse(response)
                val now = System.currentTimeMillis()
                val subscription = SubscriptionConfig(
                    id = UUID.randomUUID().toString(),
                    name = name?.trim()?.takeIf { it.isNotBlank() }
                        ?: response.metadata.title ?: fetcher.hostNameOf(normalizedUrl),
                    url = normalizedUrl,
                ).withMetadata(response.metadata, now).copy(lastError = warning)
                lockFor(subscription.id).withLock {
                    save(subscription, parsed)
                }
                subscription
            }
        }

    suspend fun update(id: String): Result<SubscriptionConfig> = withContext(Dispatchers.IO) {
        lockFor(id).withLock {
            resultOf {
                val current = subscriptionById(id) ?: error("Подписка не найдена")
                val attemptAt = System.currentTimeMillis()
                try {
                    val response = fetchWithNestedExpansion(current.url)
                    val (parsed, warning) = parseResponse(response)
                    val updated = current.withMetadata(response.metadata, attemptAt).copy(
                        name = response.metadata.title ?: current.name,
                        lastError = warning,
                    )
                    save(updated, parsed)
                    updated
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    save(current.copy(
                        lastUpdateAttempt = attemptAt,
                        lastError = "Не удалось обновить подписку",
                    ))
                    throw e
                }
            }
        }
    }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        lockFor(id).withLock {
            WorkManager.getInstance(appContext).cancelUniqueWork(WORK_PREFIX + id)
            migrate()
            profiles.edit { preferences ->
                servers.replaceSubscriptionServers(preferences, id, emptyList())
                preferences[SUBSCRIPTION_LIST_KEY] = encodeSubscriptions(
                    decodeSubscriptions(preferences[SUBSCRIPTION_LIST_KEY].orEmpty()).filterNot { it.id == id },
                )
            }
        }
    }

    private suspend fun save(subscription: SubscriptionConfig, replacements: List<ServerConfig>? = null) {
        migrate()
        profiles.edit { preferences ->
            if (replacements != null) servers.replaceSubscriptionServers(preferences, subscription.id, replacements)
            val current = decodeSubscriptions(preferences[SUBSCRIPTION_LIST_KEY].orEmpty()).toMutableList()
            val index = current.indexOfFirst { it.id == subscription.id }
            if (index >= 0) current[index] = subscription else current.add(subscription)
            preferences[SUBSCRIPTION_LIST_KEY] = encodeSubscriptions(current)
        }
    }

    private suspend fun fetchWithNestedExpansion(url: String): SubscriptionFetcher.FetchResult {
        val visited = mutableSetOf(fetcher.normalizeUrl(url))
        var response = fetcher.fetch(url)
        var depth = 0
        while (true) {
            val nested = SubscriptionParser.isNestedSubscriptionUrl(response.preparedBody) ?: return response
            require(depth < 2) { "Вложенность подписки превышает 2 уровня" }
            val normalized = fetcher.normalizeUrl(nested)
            require(visited.add(normalized)) { "Обнаружен цикл вложенных подписок" }
            response = fetcher.fetch(normalized)
            depth++
        }
    }

    private fun parseResponse(response: SubscriptionFetcher.FetchResult): Pair<List<ServerConfig>, String?> {
        var skipped = 0
        val analysis = SubscriptionParser.analyze(response.preparedBody) { _, _ -> skipped++ }
        require(analysis.servers.isNotEmpty()) { analysis.failureMessage() }
        return analysis.servers to if (skipped > 0) "Пропущено строк: $skipped" else null
    }

    private suspend fun scheduleAutoUpdates() {
        val manager = WorkManager.getInstance(appContext)
        val settings = autoUpdateSettings.first()
        if (!settings.enabled) {
            manager.cancelUniqueWork(AUTO_UPDATE_WORK)
            return
        }
        val network = if (settings.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val request = PeriodicWorkRequestBuilder<SubscriptionUpdateWorker>(settings.intervalHours.toLong(), TimeUnit.HOURS)
            .setInitialDelay(settings.intervalHours.toLong(), TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
            .build()
        manager.enqueueUniquePeriodicWork(AUTO_UPDATE_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun SubscriptionConfig.withMetadata(metadata: SubscriptionMetadata, attemptAt: Long) = copy(
        lastUpdateAttempt = attemptAt,
        lastUpdateSuccess = System.currentTimeMillis(),
        updateIntervalHours = metadata.updateIntervalHours,
        uploadBytes = metadata.uploadBytes,
        downloadBytes = metadata.downloadBytes,
        totalBytes = metadata.totalBytes,
        expireEpochSeconds = metadata.expireEpochSeconds,
        lastError = null,
    )

    private suspend fun <T> resultOf(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Result.failure(e)
    }

    private fun decodeSubscriptions(value: String): List<SubscriptionConfig> {
        if (value.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(value)
            buildList {
                for (index in 0 until array.length()) {
                    runCatching {
                        val item = array.getJSONObject(index)
                        SubscriptionConfig(
                            id = item.getString("id"),
                            name = item.optString("name"),
                            url = item.getString("url"),
                            createdAt = item.optLong("createdAt"),
                            lastUpdateAttempt = item.optLong("lastUpdateAttempt"),
                            lastUpdateSuccess = item.optLong("lastUpdateSuccess"),
                            updateIntervalHours = if (item.isNull("updateIntervalHours")) null
                                else item.getInt("updateIntervalHours"),
                            autoUpdate = item.optBoolean("autoUpdate", true),
                            uploadBytes = item.optLong("uploadBytes"),
                            downloadBytes = item.optLong("downloadBytes"),
                            totalBytes = item.optLong("totalBytes"),
                            expireEpochSeconds = item.optLong("expireEpochSeconds"),
                            lastError = if (item.isNull("lastError")) null else item.optString("lastError"),
                        )
                    }.getOrNull()?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeSubscriptions(subscriptions: List<SubscriptionConfig>): String = JSONArray().apply {
        subscriptions.forEach { subscription ->
            put(JSONObject().apply {
                put("id", subscription.id)
                put("name", subscription.name)
                put("url", subscription.url)
                put("createdAt", subscription.createdAt)
                put("lastUpdateAttempt", subscription.lastUpdateAttempt)
                put("lastUpdateSuccess", subscription.lastUpdateSuccess)
                put("updateIntervalHours", subscription.updateIntervalHours ?: JSONObject.NULL)
                put("autoUpdate", subscription.autoUpdate)
                put("uploadBytes", subscription.uploadBytes)
                put("downloadBytes", subscription.downloadBytes)
                put("totalBytes", subscription.totalBytes)
                put("expireEpochSeconds", subscription.expireEpochSeconds)
                put("lastError", subscription.lastError ?: JSONObject.NULL)
            })
        }
    }.toString()

    private companion object {
        val SUBSCRIPTION_LIST_KEY = stringPreferencesKey("subscription_list")
        val AUTO_UPDATE_ENABLED = booleanPreferencesKey("auto_update_enabled")
        val AUTO_UPDATE_HOURS = intPreferencesKey("auto_update_hours")
        val AUTO_UPDATE_WIFI = booleanPreferencesKey("auto_update_wifi")
        val scheduleLock = Mutex()
        const val AUTO_UPDATE_WORK = "subscription-auto-update"
        const val WORK_PREFIX = "subscription-update-"
        // Shared by UI and worker repository instances; retained to avoid lock replacement races.
        val locks = ConcurrentHashMap<String, Mutex>()
        fun lockFor(id: String): Mutex = locks.getOrPut(id) { Mutex() }
    }
}
