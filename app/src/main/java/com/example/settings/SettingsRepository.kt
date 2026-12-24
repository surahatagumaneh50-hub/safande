package com.example.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.models.AppThemeMode
import com.example.models.DocumentFormat
import com.example.models.KeyboardHeightMode
import com.example.models.KeyboardThemeMode
import com.example.models.WritingLanguage
import com.example.models.WritingSystem
import com.example.sync.SyncConflictResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.security.MessageDigest

private val Context.soninkeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "soninke_text_settings"
)

data class AppSettings(
    val appLanguage: WritingLanguage = WritingLanguage.ENGLISH,
    val defaultWritingLanguage: WritingLanguage = WritingLanguage.SONINKE,
    val keyboardLanguage: WritingLanguage = WritingLanguage.SONINKE,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val keyboardThemeMode: KeyboardThemeMode = KeyboardThemeMode.DARK_NAVY,
    val defaultFontSizeSp: Float = 17f,
    val defaultDocumentFormat: DocumentFormat = DocumentFormat.RICH_TEXT,
    val autoSaveEnabled: Boolean = true,
    val autoSaveDelaySeconds: Int = 2,
    val hapticFeedbackEnabled: Boolean = true,
    val showNumberRow: Boolean = false,
    val keyboardHeightMode: KeyboardHeightMode = KeyboardHeightMode.NORMAL,
    val autoCorrectEnabled: Boolean = false,
    val customShortcuts: Map<String, String> = emptyMap(),
    val syncConflictResolution: SyncConflictResolution = SyncConflictResolution.KEEP_NEWEST,
    val customSoninkeCharacters: List<String> = DEFAULT_SONINKE_SPECIAL_CHARS,
    // Intentionally empty by default so we never invent unverified Soninke vocabulary.
    // Users expand this local dictionary directly in-app or from the keyboard suggestion bar.
    val soninkeDictionaryWords: List<String> = emptyList(),
    val profileDisplayName: String = "Soninke Writer",
    val profileBio: String = "Preserving Sooninkanxanne • SG GROUP",
    val notificationsEnabled: Boolean = true,
    val preferredWritingSystem: WritingSystem = WritingSystem.LATIN,
    val recentlyUsedTools: List<String> = emptyList(),
    val adminPinHash: String = ""
) {
    companion object {
        // Configurable starter list; orthography should be reviewed/validated with native specialists.
        val DEFAULT_SONINKE_SPECIAL_CHARS = listOf("ŋ", "Ŋ", "ɲ", "Ɲ", "ñ", "Ñ", "é", "è", "ë", "à", "ó", "ú", "í")
    }
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val DEFAULT_WRITING_LANGUAGE = stringPreferencesKey("default_writing_language")
        val KEYBOARD_LANGUAGE = stringPreferencesKey("keyboard_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val KEYBOARD_THEME_MODE = stringPreferencesKey("keyboard_theme_mode")
        val DEFAULT_FONT_SIZE_SP = floatPreferencesKey("default_font_size_sp")
        val DEFAULT_DOC_FORMAT = stringPreferencesKey("default_doc_format")
        val AUTO_SAVE_ENABLED = booleanPreferencesKey("auto_save_enabled")
        val AUTO_SAVE_DELAY_SECONDS = intPreferencesKey("auto_save_delay_seconds")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("kb_show_number_row")
        val KEYBOARD_HEIGHT_MODE = stringPreferencesKey("kb_height_mode")
        val AUTO_CORRECT_ENABLED = booleanPreferencesKey("kb_auto_correct_enabled")
        val CUSTOM_SHORTCUTS_JSON = stringPreferencesKey("kb_custom_shortcuts_json")
        val SYNC_CONFLICT_RESOLUTION = stringPreferencesKey("sync_conflict_resolution")
        val SONINKE_SPECIAL_CHARS = stringPreferencesKey("soninke_special_chars")
        val SONINKE_DICTIONARY = stringPreferencesKey("soninke_local_dictionary")
        val PROFILE_DISPLAY_NAME = stringPreferencesKey("profile_display_name")
        val PROFILE_BIO = stringPreferencesKey("profile_bio")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val PREFERRED_WRITING_SYSTEM = stringPreferencesKey("preferred_writing_system")
        val RECENTLY_USED_TOOLS = stringPreferencesKey("recently_used_tools")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
    }

    val settingsFlow: Flow<AppSettings> = context.soninkeDataStore.data.map { prefs ->
        val rawChars = prefs[Keys.SONINKE_SPECIAL_CHARS]
        val customChars = if (rawChars.isNullOrBlank()) {
            AppSettings.DEFAULT_SONINKE_SPECIAL_CHARS
        } else {
            rawChars.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                .ifEmpty { AppSettings.DEFAULT_SONINKE_SPECIAL_CHARS }
        }

        val rawDict = prefs[Keys.SONINKE_DICTIONARY]
        val dictionaryWords = if (rawDict.isNullOrBlank()) {
            emptyList()
        } else {
            rawDict.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        }

        val shortcuts = decodeShortcuts(prefs[Keys.CUSTOM_SHORTCUTS_JSON])

        val rawRecentTools = prefs[Keys.RECENTLY_USED_TOOLS]
        val recentTools = if (rawRecentTools.isNullOrBlank()) {
            emptyList()
        } else {
            rawRecentTools.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(6)
        }

        AppSettings(
            appLanguage = WritingLanguage.fromCode(prefs[Keys.APP_LANGUAGE] ?: "en"),
            defaultWritingLanguage = WritingLanguage.fromCode(prefs[Keys.DEFAULT_WRITING_LANGUAGE] ?: "snk"),
            keyboardLanguage = WritingLanguage.fromCode(prefs[Keys.KEYBOARD_LANGUAGE] ?: "snk"),
            themeMode = AppThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            keyboardThemeMode = KeyboardThemeMode.fromCode(prefs[Keys.KEYBOARD_THEME_MODE] ?: KeyboardThemeMode.DARK_NAVY.code),
            defaultFontSizeSp = (prefs[Keys.DEFAULT_FONT_SIZE_SP] ?: 17f).coerceIn(12f, 28f),
            defaultDocumentFormat = DocumentFormat.fromCode(prefs[Keys.DEFAULT_DOC_FORMAT]),
            autoSaveEnabled = prefs[Keys.AUTO_SAVE_ENABLED] ?: true,
            autoSaveDelaySeconds = (prefs[Keys.AUTO_SAVE_DELAY_SECONDS] ?: 2).coerceIn(1, 10),
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: false,
            keyboardHeightMode = KeyboardHeightMode.fromCode(prefs[Keys.KEYBOARD_HEIGHT_MODE]),
            autoCorrectEnabled = prefs[Keys.AUTO_CORRECT_ENABLED] ?: false,
            customShortcuts = shortcuts,
            syncConflictResolution = SyncConflictResolution.fromCode(prefs[Keys.SYNC_CONFLICT_RESOLUTION]),
            customSoninkeCharacters = customChars,
            soninkeDictionaryWords = dictionaryWords,
            profileDisplayName = prefs[Keys.PROFILE_DISPLAY_NAME]?.takeIf { it.isNotBlank() } ?: "Soninke Writer",
            profileBio = prefs[Keys.PROFILE_BIO] ?: "Preserving Sooninkanxanne • SG GROUP",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            preferredWritingSystem = WritingSystem.fromCode(prefs[Keys.PREFERRED_WRITING_SYSTEM]),
            recentlyUsedTools = recentTools,
            adminPinHash = prefs[Keys.ADMIN_PIN_HASH] ?: ""
        )
    }

    suspend fun setAppLanguage(language: WritingLanguage) {
        context.soninkeDataStore.edit { it[Keys.APP_LANGUAGE] = language.code }
    }

    suspend fun setDefaultWritingLanguage(language: WritingLanguage) {
        context.soninkeDataStore.edit { it[Keys.DEFAULT_WRITING_LANGUAGE] = language.code }
    }

    suspend fun setKeyboardLanguage(language: WritingLanguage) {
        context.soninkeDataStore.edit { it[Keys.KEYBOARD_LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.soninkeDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setKeyboardThemeMode(mode: KeyboardThemeMode) {
        context.soninkeDataStore.edit { it[Keys.KEYBOARD_THEME_MODE] = mode.code }
    }

    suspend fun setDefaultFontSizeSp(sizeSp: Float) {
        context.soninkeDataStore.edit { it[Keys.DEFAULT_FONT_SIZE_SP] = sizeSp.coerceIn(12f, 28f) }
    }

    suspend fun setDefaultDocumentFormat(format: DocumentFormat) {
        context.soninkeDataStore.edit { it[Keys.DEFAULT_DOC_FORMAT] = format.code }
    }

    suspend fun setAutoSaveEnabled(enabled: Boolean) {
        context.soninkeDataStore.edit { it[Keys.AUTO_SAVE_ENABLED] = enabled }
    }

    suspend fun setAutoSaveDelaySeconds(seconds: Int) {
        context.soninkeDataStore.edit { it[Keys.AUTO_SAVE_DELAY_SECONDS] = seconds.coerceIn(1, 10) }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.soninkeDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setShowNumberRow(enabled: Boolean) {
        context.soninkeDataStore.edit { it[Keys.SHOW_NUMBER_ROW] = enabled }
    }

    suspend fun setKeyboardHeightMode(mode: KeyboardHeightMode) {
        context.soninkeDataStore.edit { it[Keys.KEYBOARD_HEIGHT_MODE] = mode.code }
    }

    suspend fun setAutoCorrectEnabled(enabled: Boolean) {
        context.soninkeDataStore.edit { it[Keys.AUTO_CORRECT_ENABLED] = enabled }
    }

    suspend fun setSyncConflictResolution(resolution: SyncConflictResolution) {
        context.soninkeDataStore.edit { it[Keys.SYNC_CONFLICT_RESOLUTION] = resolution.code }
    }

    suspend fun addCustomShortcut(trigger: String, expansion: String) {
        val cleanTrigger = trigger.trim()
        val cleanExpansion = expansion.trim()
        if (cleanTrigger.isEmpty() || cleanExpansion.isEmpty()) return
        context.soninkeDataStore.edit { prefs ->
            val map = decodeShortcuts(prefs[Keys.CUSTOM_SHORTCUTS_JSON]).toMutableMap()
            map[cleanTrigger] = cleanExpansion
            prefs[Keys.CUSTOM_SHORTCUTS_JSON] = encodeShortcuts(map)
        }
    }

    suspend fun removeCustomShortcut(trigger: String) {
        context.soninkeDataStore.edit { prefs ->
            val map = decodeShortcuts(prefs[Keys.CUSTOM_SHORTCUTS_JSON]).toMutableMap()
            map.remove(trigger)
            prefs[Keys.CUSTOM_SHORTCUTS_JSON] = encodeShortcuts(map)
        }
    }

    suspend fun setCustomSoninkeCharacters(chars: List<String>) {
        val cleaned = chars.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        context.soninkeDataStore.edit {
            it[Keys.SONINKE_SPECIAL_CHARS] = if (cleaned.isEmpty()) {
                AppSettings.DEFAULT_SONINKE_SPECIAL_CHARS.joinToString(",")
            } else {
                cleaned.joinToString(",")
            }
        }
    }

    suspend fun resetCustomSoninkeCharacters() {
        setCustomSoninkeCharacters(AppSettings.DEFAULT_SONINKE_SPECIAL_CHARS)
    }

    suspend fun addSoninkeDictionaryWord(word: String) {
        val cleaned = word.trim()
        if (cleaned.isEmpty()) return
        context.soninkeDataStore.edit { prefs ->
            val current = prefs[Keys.SONINKE_DICTIONARY]
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                val updated = (current + cleaned).takeLast(5000)
                prefs[Keys.SONINKE_DICTIONARY] = updated.joinToString("\n")
            }
        }
    }

    suspend fun removeSoninkeDictionaryWord(word: String) {
        context.soninkeDataStore.edit { prefs ->
            val current = prefs[Keys.SONINKE_DICTIONARY]
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val updated = current.filterNot { it.equals(word.trim(), ignoreCase = true) }
            prefs[Keys.SONINKE_DICTIONARY] = updated.joinToString("\n")
        }
    }

    suspend fun clearSoninkeDictionary() {
        context.soninkeDataStore.edit { it[Keys.SONINKE_DICTIONARY] = "" }
    }

    suspend fun importSoninkeDictionaryWords(words: List<String>) {
        val cleanedNew = words.map { it.trim() }.filter { it.length >= 2 }
        if (cleanedNew.isEmpty()) return
        context.soninkeDataStore.edit { prefs ->
            val current = prefs[Keys.SONINKE_DICTIONARY]
                ?.split("\n")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val merged = (current + cleanedNew)
                .distinctBy { it.lowercase() }
                .take(5000)
            prefs[Keys.SONINKE_DICTIONARY] = merged.joinToString("\n")
        }
    }

    suspend fun setProfile(displayName: String, bio: String) {
        context.soninkeDataStore.edit { prefs ->
            prefs[Keys.PROFILE_DISPLAY_NAME] = displayName.trim().ifEmpty { "Soninke Writer" }
            prefs[Keys.PROFILE_BIO] = bio.trim()
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.soninkeDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setPreferredWritingSystem(system: WritingSystem) {
        context.soninkeDataStore.edit { it[Keys.PREFERRED_WRITING_SYSTEM] = system.code }
    }

    suspend fun recordToolUsed(toolId: String) {
        val clean = toolId.trim()
        if (clean.isEmpty()) return
        context.soninkeDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTLY_USED_TOOLS]
                ?.split(",")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?: emptyList()
            val updated = (listOf(clean) + current.filterNot { it == clean }).take(6)
            prefs[Keys.RECENTLY_USED_TOOLS] = updated.joinToString(",")
        }
    }

    suspend fun setAdminPin(pin: String) {
        context.soninkeDataStore.edit { prefs ->
            prefs[Keys.ADMIN_PIN_HASH] = if (pin.isBlank()) "" else hashPin(pin.trim())
        }
    }

    companion object {
        fun hashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest("sg_soninke:$pin".toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun encodeShortcuts(shortcuts: Map<String, String>): String {
            val obj = JSONObject()
            shortcuts.forEach { (k, v) -> obj.put(k, v) }
            return obj.toString()
        }

        fun decodeShortcuts(json: String?): Map<String, String> {
            if (json.isNullOrBlank()) return emptyMap()
            return try {
                val obj = JSONObject(json)
                buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optString(k, "")
                        if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                    }
                }
            } catch (_: Exception) {
                emptyMap()
            }
        }
    }
}
