package com.ivangames.pymaster.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.pymasterSettings: DataStore<Preferences> by preferencesDataStore(
    name = "pymaster_settings",
    corruptionHandler = ReplaceFileCorruptionHandler(produceNewData = { emptyPreferences() }),
)

/** Все пользовательские настройки в одном объекте. */
data class AppSettings(
    val darkTheme: Boolean = true,
    val notifications: Boolean = true,
    val autoSaveProgress: Boolean = true,
    val autoNextLesson: Boolean = false,
    val showHints: Boolean = true,
    val confirmLessonComplete: Boolean = true,
    val lastLessonId: String? = null,
    val userName: String = DEFAULT_USER_NAME,
) {
    companion object {
        const val DEFAULT_USER_NAME = "Ученик"
    }
}

/** Хранилище настроек на DataStore. Значения сохраняются после закрытия приложения. */
class SettingsStore(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val AUTO_SAVE = booleanPreferencesKey("auto_save_progress")
        val AUTO_NEXT = booleanPreferencesKey("auto_next_lesson")
        val SHOW_HINTS = booleanPreferencesKey("show_hints")
        val CONFIRM_COMPLETE = booleanPreferencesKey("confirm_lesson_complete")
        val LAST_LESSON = stringPreferencesKey("last_lesson_id")
        val USER_NAME = stringPreferencesKey("user_name")
    }

    private val store: DataStore<Preferences> get() = context.pymasterSettings

    val settings: Flow<AppSettings> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            AppSettings(
                darkTheme = prefs[Keys.DARK_THEME] ?: true,
                notifications = prefs[Keys.NOTIFICATIONS] ?: true,
                autoSaveProgress = prefs[Keys.AUTO_SAVE] ?: true,
                autoNextLesson = prefs[Keys.AUTO_NEXT] ?: false,
                showHints = prefs[Keys.SHOW_HINTS] ?: true,
                confirmLessonComplete = prefs[Keys.CONFIRM_COMPLETE] ?: true,
                lastLessonId = prefs[Keys.LAST_LESSON],
                userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() }
                    ?: AppSettings.DEFAULT_USER_NAME,
            )
        }

    suspend fun setDarkTheme(value: Boolean) = put(Keys.DARK_THEME, value)

    suspend fun setNotifications(value: Boolean) = put(Keys.NOTIFICATIONS, value)

    suspend fun setAutoSaveProgress(value: Boolean) = put(Keys.AUTO_SAVE, value)

    suspend fun setAutoNextLesson(value: Boolean) = put(Keys.AUTO_NEXT, value)

    suspend fun setShowHints(value: Boolean) = put(Keys.SHOW_HINTS, value)

    suspend fun setConfirmLessonComplete(value: Boolean) = put(Keys.CONFIRM_COMPLETE, value)

    suspend fun setUserName(value: String) = put(Keys.USER_NAME, value.trim().take(30))

    /** Запоминает последний открытый урок (для кнопки «Продолжить обучение»). */
    suspend fun setLastLesson(lessonId: String?) {
        store.edit { prefs ->
            if (lessonId == null) {
                prefs.remove(Keys.LAST_LESSON)
            } else {
                prefs[Keys.LAST_LESSON] = lessonId
            }
        }
    }

    /** Сбрасывает только учебные данные, пользовательские настройки остаются. */
    suspend fun clearLearningFields() {
        store.edit { prefs -> prefs.remove(Keys.LAST_LESSON) }
    }

    private suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        store.edit { prefs -> prefs[key] = value }
    }
}
