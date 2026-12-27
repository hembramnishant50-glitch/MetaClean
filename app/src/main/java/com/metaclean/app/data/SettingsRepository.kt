package com.metaclean.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.metaclean.app.domain.AppSettings
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "metaclean_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val DEFAULT_MODE = stringPreferencesKey("default_mode")
        val DEST_URI = stringPreferencesKey("default_destination_uri")
        val DEST_LABEL = stringPreferencesKey("default_destination_label")
        val SUFFIX = stringPreferencesKey("filename_suffix")
        val INCLUDE_SUBFOLDERS = booleanPreferencesKey("include_subfolders")
        val KEEP_ORIENTATION = booleanPreferencesKey("keep_orientation")
        val PRESERVE_COLOR = booleanPreferencesKey("preserve_color_profile")
        val DEEP_SCRUB = booleanPreferencesKey("deep_scrub_default")
        val ANONYMIZE_FILENAMES = booleanPreferencesKey("anonymize_filenames_default")
        val STRIP_MOTION_TRAILERS = booleanPreferencesKey("strip_motion_trailers_default")
        val REDACT_HISTORY = booleanPreferencesKey("redact_history_values")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock_history")
        val INCLUDE_HASHES = booleanPreferencesKey("include_integrity_hashes")
        val STRIP_VIDEO_COVER_ART = booleanPreferencesKey("strip_video_cover_art")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themePreference = prefs[Keys.THEME]?.let {
                runCatching { ThemePreference.valueOf(it) }.getOrNull()
            } ?: ThemePreference.DARK,
            defaultMode = prefs[Keys.DEFAULT_MODE]?.let {
                runCatching { CleaningMode.valueOf(it) }.getOrNull()
            } ?: CleaningMode.SAFE_COPY,
            defaultDestinationTreeUri = prefs[Keys.DEST_URI],
            defaultDestinationLabel = prefs[Keys.DEST_LABEL] ?: "Ask every time",
            filenameSuffix = prefs[Keys.SUFFIX] ?: "_clean",
            includeSubfoldersDefault = prefs[Keys.INCLUDE_SUBFOLDERS] ?: true,
            keepOrientationDefault = prefs[Keys.KEEP_ORIENTATION] ?: true,
            preserveColorProfileDefault = prefs[Keys.PRESERVE_COLOR] ?: true,
            deepScrubDefault = prefs[Keys.DEEP_SCRUB] ?: true,
            anonymizeFilenamesDefault = prefs[Keys.ANONYMIZE_FILENAMES] ?: false,
            stripMotionTrailersDefault = prefs[Keys.STRIP_MOTION_TRAILERS] ?: true,
            redactHistoryValues = prefs[Keys.REDACT_HISTORY] ?: true,
            biometricLockHistory = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            includeIntegrityHashesDefault = prefs[Keys.INCLUDE_HASHES] ?: false,
            stripVideoCoverArtDefault = prefs[Keys.STRIP_VIDEO_COVER_ART] ?: true
        )
    }

    suspend fun setTheme(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setDefaultMode(mode: CleaningMode) {
        context.dataStore.edit { it[Keys.DEFAULT_MODE] = mode.name }
    }

    suspend fun setDefaultDestination(uri: String?, label: String) {
        context.dataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(Keys.DEST_URI)
                prefs[Keys.DEST_LABEL] = "Ask every time"
            } else {
                prefs[Keys.DEST_URI] = uri
                prefs[Keys.DEST_LABEL] = label
            }
        }
    }

    suspend fun setFilenameSuffix(suffix: String) {
        context.dataStore.edit { it[Keys.SUFFIX] = suffix }
    }

    suspend fun setIncludeSubfoldersDefault(value: Boolean) {
        context.dataStore.edit { it[Keys.INCLUDE_SUBFOLDERS] = value }
    }

    suspend fun setKeepOrientationDefault(value: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_ORIENTATION] = value }
    }

    suspend fun setPreserveColorProfileDefault(value: Boolean) {
        context.dataStore.edit { it[Keys.PRESERVE_COLOR] = value }
    }

    suspend fun setDeepScrubDefault(value: Boolean) {
        context.dataStore.edit { it[Keys.DEEP_SCRUB] = value }
    }

    suspend fun setAnonymizeFilenamesDefault(value: Boolean) {
        context.dataStore.edit { it[Keys.ANONYMIZE_FILENAMES] = value }
    }

    suspend fun setStripMotionTrailersDefault(value: Boolean) {
        context.dataStore.edit { it[Keys.STRIP_MOTION_TRAILERS] = value }
    }

    suspend fun setRedactHistoryValues(value: Boolean) {
        context.dataStore.edit { it[Keys.REDACT_HISTORY] = value }
    }

    suspend fun setBiometricLockHistory(value: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_LOCK] = value }
    }

    suspend fun setIncludeIntegrityHashesDefault(value: Boolean) {
        context.dataStore.edit { it[Keys.INCLUDE_HASHES] = value }
    }

    suspend fun setStripVideoCoverArtDefault(value: Boolean) {
        context.dataStore.edit { it[Keys.STRIP_VIDEO_COVER_ART] = value }
    }
}
