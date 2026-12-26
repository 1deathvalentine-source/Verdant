package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.RepeatMode
import com.example.data.model.SortOrder
import com.example.i18n.AppLanguage
import com.example.ui.theme.VerdantPresets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.verdantDataStore: DataStore<Preferences> by preferencesDataStore(name = "verdant_prefs")

class VerdantPreferences(private val context: Context) {

    private object Keys {
        val MUSIC_FOLDER_URI = stringPreferencesKey("music_folder_uri")
        val MUSIC_FOLDER_NAME = stringPreferencesKey("music_folder_name")
        val MUSIC_FOLDER_DISPLAY_PATH = stringPreferencesKey("music_folder_display_path")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val LAUNCH_ANIMATION_ENABLED = booleanPreferencesKey("launch_animation_enabled")
        val ARTWORK_GLOW_ENABLED = booleanPreferencesKey("artwork_glow_enabled")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val AUDIO_FOCUS_ENABLED = booleanPreferencesKey("audio_focus_enabled")
        val LOUDNESS_NORMALIZATION = booleanPreferencesKey("loudness_normalization")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_BAND_LEVELS_JSON = stringPreferencesKey("eq_band_levels_json")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }

    val settingsFlow: Flow<AppSettings> = context.verdantDataStore.data.map { prefs ->
        AppSettings(
            musicFolderUri = prefs[Keys.MUSIC_FOLDER_URI],
            musicFolderName = prefs[Keys.MUSIC_FOLDER_NAME],
            musicFolderDisplayPath = prefs[Keys.MUSIC_FOLDER_DISPLAY_PATH],
            activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: VerdantPresets.EmeraldBlack.id,
            customThemesJson = prefs[Keys.CUSTOM_THEMES_JSON] ?: "",
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            launchAnimationEnabled = prefs[Keys.LAUNCH_ANIMATION_ENABLED] ?: true,
            artworkGlowEnabled = prefs[Keys.ARTWORK_GLOW_ENABLED] ?: true,
            gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SECONDS] ?: 0,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = prefs[Keys.REPEAT_MODE]?.let {
                runCatching { RepeatMode.valueOf(it) }.getOrNull()
            } ?: RepeatMode.OFF,
            audioFocusEnabled = prefs[Keys.AUDIO_FOCUS_ENABLED] ?: true,
            loudnessNormalizationEnabled = prefs[Keys.LOUDNESS_NORMALIZATION] ?: false,
            sortOrder = prefs[Keys.SORT_ORDER]?.let {
                runCatching { SortOrder.valueOf(it) }.getOrNull()
            } ?: SortOrder.TITLE,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqBandLevelsJson = prefs[Keys.EQ_BAND_LEVELS_JSON] ?: "",
            appLanguage = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE])
        )
    }

    suspend fun setMusicFolder(uri: String, name: String, displayPath: String) {
        context.verdantDataStore.edit { prefs ->
            prefs[Keys.MUSIC_FOLDER_URI] = uri
            prefs[Keys.MUSIC_FOLDER_NAME] = name
            prefs[Keys.MUSIC_FOLDER_DISPLAY_PATH] = displayPath
        }
    }

    suspend fun setActiveThemeId(themeId: String) {
        context.verdantDataStore.edit { it[Keys.ACTIVE_THEME_ID] = themeId }
    }

    suspend fun setCustomThemesJson(json: String) {
        context.verdantDataStore.edit { it[Keys.CUSTOM_THEMES_JSON] = json }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.getSharedPreferences("device", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("anim_enabled", enabled)
            .apply()
        context.verdantDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun setLaunchAnimationEnabled(enabled: Boolean) {
        syncDeviceLaunchAnim(enabled)
        context.verdantDataStore.edit { it[Keys.LAUNCH_ANIMATION_ENABLED] = enabled }
    }

    fun isLaunchAnimationEnabledSync(): Boolean {
        val sp = context.getSharedPreferences("device", Context.MODE_PRIVATE)
        return sp.getBoolean("launch_anim_enabled", true) && sp.getBoolean("anim_enabled", true)
    }

    private fun syncDeviceLaunchAnim(enabled: Boolean) {
        context.getSharedPreferences("device", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("launch_anim_enabled", enabled)
            .apply()
    }

    suspend fun setArtworkGlowEnabled(enabled: Boolean) {
        context.verdantDataStore.edit { it[Keys.ARTWORK_GLOW_ENABLED] = enabled }
    }

    suspend fun setGaplessPlayback(enabled: Boolean) {
        context.verdantDataStore.edit { it[Keys.GAPLESS_PLAYBACK] = enabled }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.verdantDataStore.edit { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 12) }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.verdantDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatMode) {
        context.verdantDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun setAudioFocusEnabled(enabled: Boolean) {
        context.verdantDataStore.edit { it[Keys.AUDIO_FOCUS_ENABLED] = enabled }
    }

    suspend fun setLoudnessNormalization(enabled: Boolean) {
        context.verdantDataStore.edit { it[Keys.LOUDNESS_NORMALIZATION] = enabled }
    }

    suspend fun setSortOrder(sortOrder: SortOrder) {
        context.verdantDataStore.edit { it[Keys.SORT_ORDER] = sortOrder.name }
    }

    suspend fun setEqualizerState(enabled: Boolean, levelsJson: String) {
        context.verdantDataStore.edit {
            it[Keys.EQ_ENABLED] = enabled
            it[Keys.EQ_BAND_LEVELS_JSON] = levelsJson
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.getSharedPreferences("device", Context.MODE_PRIVATE)
            .edit()
            .putString("app_language", language.code)
            .apply()
        context.verdantDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    fun getAppLanguageSync(): AppLanguage {
        val sp = context.getSharedPreferences("device", Context.MODE_PRIVATE)
        return AppLanguage.fromCode(sp.getString("app_language", AppLanguage.SYSTEM.code))
    }

    suspend fun resetSettingsKeepingFolder() {
        context.getSharedPreferences("device", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("anim_enabled", true)
            .putBoolean("launch_anim_enabled", true)
            .putString("app_language", AppLanguage.SYSTEM.code)
            .apply()
        context.verdantDataStore.edit { prefs ->
            val uri = prefs[Keys.MUSIC_FOLDER_URI]
            val name = prefs[Keys.MUSIC_FOLDER_NAME]
            val path = prefs[Keys.MUSIC_FOLDER_DISPLAY_PATH]
            prefs.clear()
            if (uri != null) prefs[Keys.MUSIC_FOLDER_URI] = uri
            if (name != null) prefs[Keys.MUSIC_FOLDER_NAME] = name
            if (path != null) prefs[Keys.MUSIC_FOLDER_DISPLAY_PATH] = path
        }
    }
}
