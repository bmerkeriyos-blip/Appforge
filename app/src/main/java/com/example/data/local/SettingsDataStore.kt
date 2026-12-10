package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.BuildVariant
import com.example.domain.model.NeonAccent
import com.example.domain.model.StudioSettings
import com.example.domain.model.StudioThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "appforge_x_settings"
)

class SettingsDataStore(private val context: Context) {

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT = stringPreferencesKey("accent")
    val EDITOR_FONT_SIZE = intPreferencesKey("editor_font_size")
    val AUTOSAVE_ENABLED = booleanPreferencesKey("autosave_enabled")
    val AUTOSAVE_INTERVAL_SEC = intPreferencesKey("autosave_interval_sec")
    val SHOW_LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
    val WORD_WRAP = booleanPreferencesKey("word_wrap")
    val DEFAULT_BUILD_VARIANT = stringPreferencesKey("default_build_variant")
    val SANDBOX_WEB_PREVIEW_JS = booleanPreferencesKey("sandbox_web_preview_js")
    val REMOTE_BUILD_URL = stringPreferencesKey("remote_build_url")
    val REMOTE_BUILD_TOKEN = stringPreferencesKey("remote_build_token")
    val REMOTE_AIA_BUILD_URL = stringPreferencesKey("remote_aia_build_url")
    val TELEMETRY_RETENTION_DAYS = intPreferencesKey("telemetry_retention_days")
  }

  val settingsFlow: Flow<StudioSettings> =
    context.studioDataStore.data.map { prefs ->
      StudioSettings(
        themeMode = StudioThemeMode.fromName(prefs[Keys.THEME_MODE] ?: StudioThemeMode.DARK.name),
        accent = NeonAccent.fromName(prefs[Keys.ACCENT] ?: NeonAccent.ELECTRIC_CYAN.name),
        editorFontSizeSp = (prefs[Keys.EDITOR_FONT_SIZE] ?: 13).coerceIn(10, 22),
        autosaveEnabled = prefs[Keys.AUTOSAVE_ENABLED] ?: true,
        autosaveIntervalSec = (prefs[Keys.AUTOSAVE_INTERVAL_SEC] ?: 5).coerceIn(2, 60),
        showLineNumbers = prefs[Keys.SHOW_LINE_NUMBERS] ?: true,
        wordWrap = prefs[Keys.WORD_WRAP] ?: false,
        defaultBuildVariant =
          BuildVariant.entries.firstOrNull { it.name == prefs[Keys.DEFAULT_BUILD_VARIANT] }
            ?: BuildVariant.DEBUG,
        sandboxWebPreviewJs = prefs[Keys.SANDBOX_WEB_PREVIEW_JS] ?: true,
        remoteBuildUrl = prefs[Keys.REMOTE_BUILD_URL] ?: "",
        remoteBuildToken = prefs[Keys.REMOTE_BUILD_TOKEN] ?: "",
        remoteAiaBuildUrl = prefs[Keys.REMOTE_AIA_BUILD_URL] ?: "",
        telemetryRetentionDays = (prefs[Keys.TELEMETRY_RETENTION_DAYS] ?: 30).coerceIn(7, 365),
      )
    }

  suspend fun updateThemeMode(mode: StudioThemeMode) {
    context.studioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun updateAccent(accent: NeonAccent) {
    context.studioDataStore.edit { it[Keys.ACCENT] = accent.name }
  }

  suspend fun updateEditorFontSize(sizeSp: Int) {
    context.studioDataStore.edit { it[Keys.EDITOR_FONT_SIZE] = sizeSp.coerceIn(10, 22) }
  }

  suspend fun updateAutosave(enabled: Boolean, intervalSec: Int? = null) {
    context.studioDataStore.edit {
      it[Keys.AUTOSAVE_ENABLED] = enabled
      if (intervalSec != null) {
        it[Keys.AUTOSAVE_INTERVAL_SEC] = intervalSec.coerceIn(2, 60)
      }
    }
  }

  suspend fun updateLineNumbers(show: Boolean) {
    context.studioDataStore.edit { it[Keys.SHOW_LINE_NUMBERS] = show }
  }

  suspend fun updateWordWrap(wrap: Boolean) {
    context.studioDataStore.edit { it[Keys.WORD_WRAP] = wrap }
  }

  suspend fun updateDefaultBuildVariant(variant: BuildVariant) {
    context.studioDataStore.edit { it[Keys.DEFAULT_BUILD_VARIANT] = variant.name }
  }

  suspend fun updateSandboxWebPreviewJs(enabled: Boolean) {
    context.studioDataStore.edit { it[Keys.SANDBOX_WEB_PREVIEW_JS] = enabled }
  }

  suspend fun updateRemoteBuildConfig(url: String, token: String, aiaUrl: String) {
    context.studioDataStore.edit {
      it[Keys.REMOTE_BUILD_URL] = url.trim()
      it[Keys.REMOTE_BUILD_TOKEN] = token.trim()
      it[Keys.REMOTE_AIA_BUILD_URL] = aiaUrl.trim()
    }
  }

  suspend fun resetPreferences() {
    context.studioDataStore.edit { it.clear() }
  }
}
