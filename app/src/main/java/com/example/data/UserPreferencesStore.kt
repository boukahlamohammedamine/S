package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.stayStrongDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stay_strong_2027_prefs"
)

data class UserPreferences(
    val completedDays: Set<Int> = emptySet(),
    val bookmarkedDays: Set<Int> = emptySet(),
    val journalNotes: Map<Int, String> = emptyMap(),
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val chimeTone: ChimeTone = ChimeTone.DAWN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val COMPLETED_DAYS = stringSetPreferencesKey("completed_days")
        val BOOKMARKED_DAYS = stringSetPreferencesKey("bookmarked_days")
        val JOURNAL_NOTES_JSON = stringPreferencesKey("journal_notes_json")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val CHIME_ID = stringPreferencesKey("chime_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val preferencesFlow: Flow<UserPreferences> = context.stayStrongDataStore.data.map { prefs ->
        UserPreferences(
            completedDays = prefs[Keys.COMPLETED_DAYS].orEmpty()
                .mapNotNull { it.toIntOrNull() }
                .toSet(),
            bookmarkedDays = prefs[Keys.BOOKMARKED_DAYS].orEmpty()
                .mapNotNull { it.toIntOrNull() }
                .toSet(),
            journalNotes = parseJournalJson(prefs[Keys.JOURNAL_NOTES_JSON]),
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: true,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 8).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            chimeTone = ChimeTone.fromId(prefs[Keys.CHIME_ID]),
            themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE])
        )
    }

    suspend fun current(): UserPreferences = preferencesFlow.first()

    suspend fun toggleCompleted(dayOfYear: Int) {
        val key = dayOfYear.toString()
        context.stayStrongDataStore.edit { prefs ->
            val updated = prefs[Keys.COMPLETED_DAYS].orEmpty().toMutableSet()
            if (!updated.add(key)) {
                updated.remove(key)
            }
            prefs[Keys.COMPLETED_DAYS] = updated
        }
    }

    suspend fun toggleBookmark(dayOfYear: Int) {
        val key = dayOfYear.toString()
        context.stayStrongDataStore.edit { prefs ->
            val updated = prefs[Keys.BOOKMARKED_DAYS].orEmpty().toMutableSet()
            if (!updated.add(key)) {
                updated.remove(key)
            }
            prefs[Keys.BOOKMARKED_DAYS] = updated
        }
    }

    suspend fun saveJournalNote(dayOfYear: Int, text: String) {
        context.stayStrongDataStore.edit { prefs ->
            val currentMap = parseJournalJson(prefs[Keys.JOURNAL_NOTES_JSON]).toMutableMap()
            val cleaned = text.trim()
            if (cleaned.isEmpty()) {
                currentMap.remove(dayOfYear)
            } else {
                currentMap[dayOfYear] = cleaned
            }
            prefs[Keys.JOURNAL_NOTES_JSON] = encodeJournalJson(currentMap)
        }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.stayStrongDataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.stayStrongDataStore.edit { prefs ->
            prefs[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setChimeTone(tone: ChimeTone) {
        context.stayStrongDataStore.edit { prefs ->
            prefs[Keys.CHIME_ID] = tone.id
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.stayStrongDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.id
        }
    }

    private fun parseJournalJson(raw: String?): Map<Int, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val day = key.toIntOrNull() ?: continue
                val value = obj.optString(key, "").trim()
                if (value.isNotEmpty()) {
                    result[day] = value
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeJournalJson(map: Map<Int, String>): String {
        val obj = JSONObject()
        for ((day, note) in map) {
            obj.put(day.toString(), note)
        }
        return obj.toString()
    }
}
