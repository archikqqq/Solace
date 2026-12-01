package com.v2nox.app

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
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

internal data class AppearanceSettings(
    val followSystem: Boolean = true,
    val darkTheme: Boolean = false,
    val dynamicColor: Boolean = true,
    val routeRussiaDirect: Boolean = false,
    val wallpaperPath: String? = null,
    val effectStrength: WallpaperEffectStrength = WallpaperEffectStrength.MEDIUM,
    val wallpaperRevision: String? = null,
)

/** UI-only preferences, deliberately separate from server/VPN configuration. */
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
            dynamicColor = preferences[DYNAMIC_COLOR] ?: true,
            routeRussiaDirect = preferences[ROUTE_RUSSIA_DIRECT] ?: false,
            wallpaperPath = preferences[WALLPAPER_PATH]?.takeIf { it == wallpaperFile.absolutePath && wallpaperFile.isFile },
            effectStrength = WallpaperEffectStrength.entries.firstOrNull { it.name == preferences[EFFECT_STRENGTH] }
                ?: WallpaperEffectStrength.MEDIUM,
            wallpaperRevision = preferences[WALLPAPER_REVISION],
        )
    }.flowOn(Dispatchers.IO)

    suspend fun setFollowSystem(value: Boolean) { dataStore.edit { it[FOLLOW_SYSTEM] = value } }
    suspend fun setDarkTheme(value: Boolean) { dataStore.edit { it[DARK_THEME] = value } }
    suspend fun setDynamicColor(value: Boolean) { dataStore.edit { it[DYNAMIC_COLOR] = value } }
    suspend fun setRouteRussiaDirect(value: Boolean) { dataStore.edit { it[ROUTE_RUSSIA_DIRECT] = value } }

    suspend fun setEffectStrength(value: WallpaperEffectStrength) {
        dataStore.edit { it[EFFECT_STRENGTH] = value.name }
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
                }
            }
        }
    }

    private companion object {
        val wallpaperMutex = Mutex()
        val FOLLOW_SYSTEM = booleanPreferencesKey("follow_system")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val ROUTE_RUSSIA_DIRECT = booleanPreferencesKey("route_russia_direct")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_REVISION = stringPreferencesKey("wallpaper_revision")
        val EFFECT_STRENGTH = stringPreferencesKey("effect_strength")
    }
}
