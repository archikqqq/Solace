package com.v2nox.app

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.UUID

private val Context.appearancePreferences by preferencesDataStore(name = "appearance")

internal enum class SolaceThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    OLED_BLACK,
}

internal data class AppearanceSettings(
    val followSystem: Boolean = true,
    val darkTheme: Boolean = false,
    val oledBlack: Boolean = false,
    val dynamicColor: Boolean = true,
    val frostedGlass: Boolean = false,
    val routeRussiaDirect: Boolean = false,
    val wallpaperPath: String? = null,
    val effectStrength: WallpaperEffectStrength = WallpaperEffectStrength.MEDIUM,
    val wallpaperRevision: String? = null,
    val wallpaperBlurDpOverride: Float? = null,
    val wallpaperDimOverride: Float? = null,
    val customDirectRules: String = "",
    val customProxyRules: String = "",
    val splitTunnelEnabled: Boolean = false,
    val splitTunnelBypassMode: Boolean = true,
    val splitTunnelApps: Set<String> = emptySet(),
    val xrayLogLevel: String = "warning",
    val autoPingOnConnect: Boolean = true,
) {
    val themeMode: SolaceThemeMode
        get() = when {
            followSystem -> SolaceThemeMode.SYSTEM
            oledBlack -> SolaceThemeMode.OLED_BLACK
            darkTheme -> SolaceThemeMode.DARK
            else -> SolaceThemeMode.LIGHT
        }
}

/** UI and routing/UX preferences, deliberately separate from server configuration. */
internal class AppearanceRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.appearancePreferences
    private val wallpaperFile = File(appContext.filesDir, "custom_wallpaper.jpg")
    val settings = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { preferences ->
        AppearanceSettings(
            followSystem = preferences[FOLLOW_SYSTEM] ?: true,
            darkTheme = preferences[DARK_THEME] ?: false,
            oledBlack = preferences[OLED_BLACK] ?: false,
            dynamicColor = preferences[DYNAMIC_COLOR] ?: true,
            frostedGlass = preferences[FROSTED_GLASS] ?: false,
            routeRussiaDirect = preferences[ROUTE_RUSSIA_DIRECT] ?: false,
            wallpaperPath = preferences[WALLPAPER_PATH]?.takeIf { it == wallpaperFile.absolutePath && wallpaperFile.isFile },
            effectStrength = WallpaperEffectStrength.entries.firstOrNull { it.name == preferences[EFFECT_STRENGTH] }
                ?: WallpaperEffectStrength.MEDIUM,
            wallpaperRevision = preferences[WALLPAPER_REVISION],
            wallpaperBlurDpOverride = preferences[WALLPAPER_BLUR_OVERRIDE],
            wallpaperDimOverride = preferences[WALLPAPER_DIM_OVERRIDE],
            customDirectRules = preferences[CUSTOM_DIRECT_RULES].orEmpty(),
            customProxyRules = preferences[CUSTOM_PROXY_RULES].orEmpty(),
            splitTunnelEnabled = preferences[SPLIT_TUNNEL_ENABLED] ?: false,
            splitTunnelBypassMode = preferences[SPLIT_TUNNEL_BYPASS] ?: true,
            splitTunnelApps = preferences[SPLIT_TUNNEL_APPS] ?: emptySet(),
            xrayLogLevel = preferences[XRAY_LOG_LEVEL] ?: "warning",
            autoPingOnConnect = preferences[AUTO_PING_ON_CONNECT] ?: true,
        )
    }.flowOn(Dispatchers.IO)

    suspend fun setFollowSystem(value: Boolean) { dataStore.edit { it[FOLLOW_SYSTEM] = value } }
    suspend fun setDarkTheme(value: Boolean) { dataStore.edit { it[DARK_THEME] = value } }
    suspend fun setOledBlack(value: Boolean) { dataStore.edit { it[OLED_BLACK] = value } }
    suspend fun setThemeMode(mode: SolaceThemeMode) {
        dataStore.edit {
            when (mode) {
                SolaceThemeMode.SYSTEM -> {
                    it[FOLLOW_SYSTEM] = true
                }
                SolaceThemeMode.LIGHT -> {
                    it[FOLLOW_SYSTEM] = false
                    it[DARK_THEME] = false
                    it[OLED_BLACK] = false
                }
                SolaceThemeMode.DARK -> {
                    it[FOLLOW_SYSTEM] = false
                    it[DARK_THEME] = true
                    it[OLED_BLACK] = false
                }
                SolaceThemeMode.OLED_BLACK -> {
                    it[FOLLOW_SYSTEM] = false
                    it[DARK_THEME] = true
                    it[OLED_BLACK] = true
                }
            }
        }
    }

    suspend fun setDynamicColor(value: Boolean) { dataStore.edit { it[DYNAMIC_COLOR] = value } }
    suspend fun setFrostedGlass(value: Boolean) { dataStore.edit { it[FROSTED_GLASS] = value } }
    suspend fun setRouteRussiaDirect(value: Boolean) { dataStore.edit { it[ROUTE_RUSSIA_DIRECT] = value } }

    suspend fun setEffectStrength(value: WallpaperEffectStrength) {
        dataStore.edit {
            it[EFFECT_STRENGTH] = value.name
            it.remove(WALLPAPER_BLUR_OVERRIDE)
            it.remove(WALLPAPER_DIM_OVERRIDE)
        }
    }

    suspend fun setWallpaperBlurOverride(blurDp: Float) {
        dataStore.edit { it[WALLPAPER_BLUR_OVERRIDE] = blurDp.coerceIn(0f, 24f) }
    }

    suspend fun setWallpaperDimOverride(dimAlpha: Float) {
        dataStore.edit { it[WALLPAPER_DIM_OVERRIDE] = dimAlpha.coerceIn(0.10f, 0.90f) }
    }

    suspend fun setCustomDirectRules(rules: String) {
        dataStore.edit { it[CUSTOM_DIRECT_RULES] = rules }
    }

    suspend fun setCustomProxyRules(rules: String) {
        dataStore.edit { it[CUSTOM_PROXY_RULES] = rules }
    }

    suspend fun setSplitTunnelEnabled(enabled: Boolean) {
        dataStore.edit { it[SPLIT_TUNNEL_ENABLED] = enabled }
    }

    suspend fun setSplitTunnelBypassMode(bypass: Boolean) {
        dataStore.edit { it[SPLIT_TUNNEL_BYPASS] = bypass }
    }

    suspend fun toggleSplitTunnelApp(packageName: String) {
        dataStore.edit { prefs ->
            val current = prefs[SPLIT_TUNNEL_APPS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[SPLIT_TUNNEL_APPS] = current
        }
    }

    suspend fun clearSplitTunnelApps() {
        dataStore.edit { it.remove(SPLIT_TUNNEL_APPS) }
    }

    suspend fun setXrayLogLevel(level: String) {
        dataStore.edit { it[XRAY_LOG_LEVEL] = level }
    }

    suspend fun setAutoPingOnConnect(enabled: Boolean) {
        dataStore.edit { it[AUTO_PING_ON_CONNECT] = enabled }
    }

    suspend fun setWallpaper(uri: Uri) = withContext(Dispatchers.IO) {
        wallpaperMutex.withLock {
            val pending = File.createTempFile("wallpaper-", ".tmp", appContext.filesDir)
            try {
                val input = appContext.contentResolver.openInputStream(uri)
                    ?: throw IOException("Could not open wallpaper")
                input.use { source ->
                    pending.outputStream().use { target -> source.copyTo(target) }
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(pending.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Invalid wallpaper image")
                ensureActive()
                // Finish publishing the file and its cache revision together if the screen closes.
                withContext(NonCancellable) {
                    Files.move(pending.toPath(), wallpaperFile.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
                    dataStore.edit {
                        it[WALLPAPER_PATH] = wallpaperFile.absolutePath
                        it[WALLPAPER_REVISION] = UUID.randomUUID().toString()
                    }
                }
            } finally {
                pending.delete()
            }
        }
    }

    suspend fun resetWallpaper() = withContext(Dispatchers.IO) {
        wallpaperMutex.withLock {
            withContext(NonCancellable) {
                Files.deleteIfExists(wallpaperFile.toPath())
                dataStore.edit {
                    it.remove(WALLPAPER_PATH)
                    it.remove(WALLPAPER_REVISION)
                    it.remove(WALLPAPER_BLUR_OVERRIDE)
                    it.remove(WALLPAPER_DIM_OVERRIDE)
                }
            }
        }
    }

    private companion object {
        val wallpaperMutex = Mutex()
        val FOLLOW_SYSTEM = booleanPreferencesKey("follow_system")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val OLED_BLACK = booleanPreferencesKey("oled_black")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val FROSTED_GLASS = booleanPreferencesKey("frosted_glass")
        val ROUTE_RUSSIA_DIRECT = booleanPreferencesKey("route_russia_direct")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_REVISION = stringPreferencesKey("wallpaper_revision")
        val EFFECT_STRENGTH = stringPreferencesKey("effect_strength")
        val WALLPAPER_BLUR_OVERRIDE = floatPreferencesKey("wallpaper_blur_override")
        val WALLPAPER_DIM_OVERRIDE = floatPreferencesKey("wallpaper_dim_override")
        val CUSTOM_DIRECT_RULES = stringPreferencesKey("custom_direct_rules")
        val CUSTOM_PROXY_RULES = stringPreferencesKey("custom_proxy_rules")
        val SPLIT_TUNNEL_ENABLED = booleanPreferencesKey("split_tunnel_enabled")
        val SPLIT_TUNNEL_BYPASS = booleanPreferencesKey("split_tunnel_bypass")
        val SPLIT_TUNNEL_APPS = stringSetPreferencesKey("split_tunnel_apps")
        val XRAY_LOG_LEVEL = stringPreferencesKey("xray_log_level")
        val AUTO_PING_ON_CONNECT = booleanPreferencesKey("auto_ping_on_connect")
    }
}
