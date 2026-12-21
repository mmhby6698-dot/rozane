package ir.roozaneh.app.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "roozaneh_settings")

data class AppSettings(
    val language: String = "fa",             // fa | en | system
    val theme: String = "system",            // system | light | dark
    val calendarJalali: Boolean = true,
    val dynamicColor: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val dailyDigestEnabled: Boolean = false,
    val dailyDigestMinutes: Int = 8 * 60,
    val defaultProviderId: Long? = null,
    val defaultModelId: Long? = null,
    val aiConfirmBeforeApply: Boolean = true,
    val pinEnabled: Boolean = false,
    val biometricEnabled: Boolean = false,
    val lastBackupAt: Long = 0,
    val seeded: Boolean = false,
    val onboardingDone: Boolean = false,
    /** "alarm" = rings like an alarm clock until dismissed, "notification" = normal notification. */
    val alarmStyle: String = "alarm",
    val snoozeMinutes: Int = 10,
    /** Minutes before the due time used for new reminders. */
    val defaultReminderOffset: Int = 0,
    val focusMinutes: Int = 25,
    val breakMinutes: Int = 5,
    /** Accent palette key, see ui.theme.Accent. */
    val accent: String = "violet",
    val uiStyle: String = "colorful",
    val quickAddNotification: Boolean = false
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val language = stringPreferencesKey("language")
        val theme = stringPreferencesKey("theme")
        val calendar = booleanPreferencesKey("calendar_jalali")
        val dynamic = booleanPreferencesKey("dynamic_color")
        val accent = androidx.datastore.preferences.core.stringPreferencesKey("accent")
        val uiStyle = androidx.datastore.preferences.core.stringPreferencesKey("ui_style")
        val quickAdd = booleanPreferencesKey("quick_add_notification")
        val notifications = booleanPreferencesKey("notifications_enabled")
        val digest = booleanPreferencesKey("digest_enabled")
        val digestMinutes = intPreferencesKey("digest_minutes")
        val provider = longPreferencesKey("default_provider")
        val model = longPreferencesKey("default_model")
        val confirm = booleanPreferencesKey("ai_confirm")
        val pin = booleanPreferencesKey("pin_enabled")
        val biometric = booleanPreferencesKey("biometric")
        val lastBackup = longPreferencesKey("last_backup")
        val seeded = booleanPreferencesKey("seeded")
        val onboarding = booleanPreferencesKey("onboarding")
        val alarmStyle = stringPreferencesKey("alarm_style")
        val snooze = intPreferencesKey("snooze_minutes")
        val reminderOffset = intPreferencesKey("default_reminder_offset")
        val focus = intPreferencesKey("focus_minutes")
        val breakMin = intPreferencesKey("break_minutes")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { p ->
        AppSettings(
            language = p[Keys.language] ?: "fa",
            theme = p[Keys.theme] ?: "system",
            calendarJalali = p[Keys.calendar] ?: true,
            dynamicColor = p[Keys.dynamic] ?: false,
            notificationsEnabled = p[Keys.notifications] ?: true,
            dailyDigestEnabled = p[Keys.digest] ?: false,
            dailyDigestMinutes = p[Keys.digestMinutes] ?: 8 * 60,
            defaultProviderId = p[Keys.provider],
            defaultModelId = p[Keys.model],
            aiConfirmBeforeApply = p[Keys.confirm] ?: true,
            pinEnabled = p[Keys.pin] ?: false,
            biometricEnabled = p[Keys.biometric] ?: false,
            lastBackupAt = p[Keys.lastBackup] ?: 0,
            seeded = p[Keys.seeded] ?: false,
            onboardingDone = p[Keys.onboarding] ?: false,
            alarmStyle = p[Keys.alarmStyle] ?: "alarm",
            snoozeMinutes = p[Keys.snooze] ?: 10,
            defaultReminderOffset = p[Keys.reminderOffset] ?: 0,
            focusMinutes = p[Keys.focus] ?: 25,
            breakMinutes = p[Keys.breakMin] ?: 5,
            accent = p[Keys.accent] ?: "violet",
            uiStyle = p[Keys.uiStyle] ?: "colorful",
            quickAddNotification = p[Keys.quickAdd] ?: false
        )
    }

    suspend fun setLanguage(value: String) = put { it[Keys.language] = value }
    suspend fun setTheme(value: String) = put { it[Keys.theme] = value }
    suspend fun setCalendarJalali(value: Boolean) = put { it[Keys.calendar] = value }
    suspend fun setDynamicColor(value: Boolean) = put { it[Keys.dynamic] = value }
    suspend fun setAccent(value: String) = put { it[Keys.accent] = value }
    suspend fun setUiStyle(value: String) = put { it[Keys.uiStyle] = value }
    suspend fun setQuickAddNotification(value: Boolean) = put { it[Keys.quickAdd] = value }
    suspend fun setNotifications(value: Boolean) = put { it[Keys.notifications] = value }
    suspend fun setDigest(enabled: Boolean) = put { it[Keys.digest] = enabled }
    suspend fun setDigestMinutes(minutes: Int) = put { it[Keys.digestMinutes] = minutes }
    suspend fun setDefaultProvider(id: Long?) = put { prefs ->
        if (id == null) prefs.remove(Keys.provider) else prefs[Keys.provider] = id
    }
    suspend fun setDefaultModel(id: Long?) = put { prefs ->
        if (id == null) prefs.remove(Keys.model) else prefs[Keys.model] = id
    }
    suspend fun setAiConfirm(value: Boolean) = put { it[Keys.confirm] = value }
    suspend fun setPinEnabled(value: Boolean) = put { it[Keys.pin] = value }
    suspend fun setBiometric(value: Boolean) = put { it[Keys.biometric] = value }
    suspend fun setLastBackup(at: Long) = put { it[Keys.lastBackup] = at }
    suspend fun setSeeded(value: Boolean) = put { it[Keys.seeded] = value }
    suspend fun setOnboardingDone(value: Boolean) = put { it[Keys.onboarding] = value }

    suspend fun setAlarmStyle(value: String) = put { it[Keys.alarmStyle] = value }
    suspend fun setSnoozeMinutes(value: Int) = put { it[Keys.snooze] = value }
    suspend fun setDefaultReminderOffset(value: Int) = put { it[Keys.reminderOffset] = value }
    suspend fun setFocusMinutes(value: Int) = put { it[Keys.focus] = value }
    suspend fun setBreakMinutes(value: Int) = put { it[Keys.breakMin] = value }

    private suspend fun put(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsDataStore.edit { block(it) }
    }
}
