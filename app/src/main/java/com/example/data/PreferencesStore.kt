package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DieHandedness
import com.example.model.MotionSourceSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cubeSenseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cubesense_preferences",
)

data class UserPreferences(
    val handedness: DieHandedness = DieHandedness.RIGHT_HANDED,
    val motionSource: MotionSourceSetting = MotionSourceSetting.BOTH,
    val sensitivity: Float = 0.55f,
    val coverThreshold: Float = 0.22f, // fraction of max luminance (0..1)
    val hapticsEnabled: Boolean = true,
    val xrayEnabled: Boolean = true,
    val boxShellEnabled: Boolean = true,
    val autoTrackEnabled: Boolean = true,
)

class PreferencesStore(private val context: Context) {

    private object Keys {
        val HANDEDNESS = stringPreferencesKey("handedness")
        val MOTION_SOURCE = stringPreferencesKey("motion_source")
        val SENSITIVITY = floatPreferencesKey("sensitivity")
        val COVER_THRESHOLD = floatPreferencesKey("cover_threshold")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val XRAY_ENABLED = booleanPreferencesKey("xray_enabled")
        val BOX_SHELL_ENABLED = booleanPreferencesKey("box_shell_enabled")
        val AUTO_TRACK_ENABLED = booleanPreferencesKey("auto_track_enabled")
    }

    val preferences: Flow<UserPreferences> = context.cubeSenseDataStore.data.map { prefs ->
        val handedness = prefs[Keys.HANDEDNESS]
            ?.let { name -> runCatching { DieHandedness.valueOf(name) }.getOrNull() }
            ?: DieHandedness.RIGHT_HANDED

        val motionSource = prefs[Keys.MOTION_SOURCE]
            ?.let { name -> runCatching { MotionSourceSetting.valueOf(name) }.getOrNull() }
            ?: MotionSourceSetting.BOTH

        UserPreferences(
            handedness = handedness,
            motionSource = motionSource,
            sensitivity = prefs[Keys.SENSITIVITY] ?: 0.55f,
            coverThreshold = prefs[Keys.COVER_THRESHOLD] ?: 0.22f,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            xrayEnabled = prefs[Keys.XRAY_ENABLED] ?: true,
            boxShellEnabled = prefs[Keys.BOX_SHELL_ENABLED] ?: true,
            autoTrackEnabled = prefs[Keys.AUTO_TRACK_ENABLED] ?: true,
        )
    }

    suspend fun setHandedness(handedness: DieHandedness) {
        context.cubeSenseDataStore.edit { it[Keys.HANDEDNESS] = handedness.name }
    }

    suspend fun setMotionSource(source: MotionSourceSetting) {
        context.cubeSenseDataStore.edit { it[Keys.MOTION_SOURCE] = source.name }
    }

    suspend fun setSensitivity(value: Float) {
        context.cubeSenseDataStore.edit { it[Keys.SENSITIVITY] = value.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setCoverThreshold(value: Float) {
        context.cubeSenseDataStore.edit { it[Keys.COVER_THRESHOLD] = value.coerceIn(0.08f, 0.55f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.cubeSenseDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setXrayEnabled(enabled: Boolean) {
        context.cubeSenseDataStore.edit { it[Keys.XRAY_ENABLED] = enabled }
    }

    suspend fun setBoxShellEnabled(enabled: Boolean) {
        context.cubeSenseDataStore.edit { it[Keys.BOX_SHELL_ENABLED] = enabled }
    }

    suspend fun setAutoTrackEnabled(enabled: Boolean) {
        context.cubeSenseDataStore.edit { it[Keys.AUTO_TRACK_ENABLED] = enabled }
    }
}
