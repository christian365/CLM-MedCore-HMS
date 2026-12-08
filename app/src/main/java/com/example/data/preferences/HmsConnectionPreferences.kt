package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hmsDataStore: DataStore<Preferences> by preferencesDataStore(name = "hms_connection_prefs")

enum class HmsDataMode {
    SANDBOX,
    LIVE_HMS
}

enum class AppPortal {
    DOCTOR,
    PATIENT,
    RADIOLOGY,
    ADMIN
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    FRENCH("fr", "Français"),
    SPANISH("es", "Español"),
    PORTUGUESE("pt", "Português"),
    SWAHILI("sw", "Kiswahili")
}

data class HmsConnectionConfig(
    val dataMode: HmsDataMode = HmsDataMode.SANDBOX,
    val hmsHost: String = "hms.hospital.local",
    val hmsApiPort: String = "8443",
    val ohifHost: String = "ohif.hospital.local",
    val ohifPort: String = "3000",
    val ohifViewerPath: String = "/viewer",
    val useHttps: Boolean = true,
    val apiToken: String = "",
    val activePortal: AppPortal = AppPortal.DOCTOR,
    val isDarkTheme: Boolean = false,
    val isHmsSettingsLocked: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val loggedInUserId: String? = null
) {
    val scheme: String get() = if (useHttps) "https" else "http"

    fun buildHmsBaseUrl(): String {
        val cleanHost = hmsHost.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
        val cleanPort = hmsApiPort.trim()
        return if (cleanPort.isNotEmpty()) "$scheme://$cleanHost:$cleanPort/" else "$scheme://$cleanHost/"
    }

    fun buildOhifStudyUrl(studyInstanceUid: String): String {
        val cleanHost = ohifHost.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
        val cleanPort = ohifPort.trim()
        val cleanPath = if (ohifViewerPath.startsWith("/")) ohifViewerPath else "/$ohifViewerPath"
        val base = if (cleanPort.isNotEmpty()) "$scheme://$cleanHost:$cleanPort" else "$scheme://$cleanHost"
        return "$base$cleanPath?StudyInstanceUIDs=$studyInstanceUid"
    }
}

class HmsConnectionPreferences(private val context: Context) {
    private object Keys {
        val DATA_MODE = stringPreferencesKey("data_mode")
        val HMS_HOST = stringPreferencesKey("hms_host")
        val HMS_PORT = stringPreferencesKey("hms_port")
        val OHIF_HOST = stringPreferencesKey("ohif_host")
        val OHIF_PORT = stringPreferencesKey("ohif_port")
        val OHIF_PATH = stringPreferencesKey("ohif_path")
        val USE_HTTPS = booleanPreferencesKey("use_https")
        val API_TOKEN = stringPreferencesKey("api_token")
        val ACTIVE_PORTAL = stringPreferencesKey("active_portal")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val IS_HMS_LOCKED = booleanPreferencesKey("is_hms_locked")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LOGGED_IN_USER_ID = stringPreferencesKey("logged_in_user_id")
    }

    val configFlow: Flow<HmsConnectionConfig> = context.hmsDataStore.data.map { prefs ->
        val mode = prefs[Keys.DATA_MODE]?.let {
            runCatching { HmsDataMode.valueOf(it) }.getOrNull()
        } ?: HmsDataMode.SANDBOX

        val portal = prefs[Keys.ACTIVE_PORTAL]?.let {
            runCatching { AppPortal.valueOf(it) }.getOrNull()
        } ?: AppPortal.DOCTOR

        val language = prefs[Keys.APP_LANGUAGE]?.let {
            runCatching { AppLanguage.valueOf(it) }.getOrNull()
        } ?: AppLanguage.ENGLISH

        HmsConnectionConfig(
            dataMode = mode,
            hmsHost = prefs[Keys.HMS_HOST] ?: "hms.hospital.local",
            hmsApiPort = prefs[Keys.HMS_PORT] ?: "8443",
            ohifHost = prefs[Keys.OHIF_HOST] ?: "ohif.hospital.local",
            ohifPort = prefs[Keys.OHIF_PORT] ?: "3000",
            ohifViewerPath = prefs[Keys.OHIF_PATH] ?: "/viewer",
            useHttps = prefs[Keys.USE_HTTPS] ?: true,
            apiToken = prefs[Keys.API_TOKEN] ?: "",
            activePortal = portal,
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: false,
            isHmsSettingsLocked = prefs[Keys.IS_HMS_LOCKED] ?: true,
            appLanguage = language,
            loggedInUserId = prefs[Keys.LOGGED_IN_USER_ID]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun saveConfig(config: HmsConnectionConfig) {
        context.hmsDataStore.edit { prefs ->
            prefs[Keys.DATA_MODE] = config.dataMode.name
            prefs[Keys.HMS_HOST] = config.hmsHost.trim()
            prefs[Keys.HMS_PORT] = config.hmsApiPort.trim()
            prefs[Keys.OHIF_HOST] = config.ohifHost.trim()
            prefs[Keys.OHIF_PORT] = config.ohifPort.trim()
            prefs[Keys.OHIF_PATH] = config.ohifViewerPath.trim().ifEmpty { "/viewer" }
            prefs[Keys.USE_HTTPS] = config.useHttps
            prefs[Keys.API_TOKEN] = config.apiToken.trim()
            prefs[Keys.ACTIVE_PORTAL] = config.activePortal.name
            prefs[Keys.IS_DARK_THEME] = config.isDarkTheme
            prefs[Keys.IS_HMS_LOCKED] = config.isHmsSettingsLocked
            prefs[Keys.APP_LANGUAGE] = config.appLanguage.name
        }
    }

    suspend fun setActivePortal(portal: AppPortal) {
        context.hmsDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PORTAL] = portal.name
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.hmsDataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = enabled
        }
    }

    suspend fun setHmsSettingsLocked(locked: Boolean) {
        context.hmsDataStore.edit { prefs ->
            prefs[Keys.IS_HMS_LOCKED] = locked
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.hmsDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.name
        }
    }

    suspend fun setLoggedInUserId(userId: String?) {
        context.hmsDataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(Keys.LOGGED_IN_USER_ID)
            } else {
                prefs[Keys.LOGGED_IN_USER_ID] = userId
            }
        }
    }
}
