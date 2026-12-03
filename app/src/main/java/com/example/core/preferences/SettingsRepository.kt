package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.CycleSettings
import com.example.core.model.NotificationPreferences
import com.example.core.model.ThemeModePref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.herCycleDataStore: DataStore<Preferences> by preferencesDataStore(name = "hercycle_prefs")

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

  constructor(context: Context) : this(context.applicationContext.herCycleDataStore)

  private object Keys {
    val USER_NAME = stringPreferencesKey("user_name")
    val AVG_CYCLE_LENGTH = intPreferencesKey("avg_cycle_length")
    val AVG_PERIOD_DURATION = intPreferencesKey("avg_period_duration")
    val IRREGULAR_CYCLE = booleanPreferencesKey("irregular_cycle")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val LANGUAGE_CODE = stringPreferencesKey("language_code")
    val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")

    val SAFETY_2_DAY_ENABLED = booleanPreferencesKey("notif_safety_2_day_enabled")
    val UPCOMING_ENABLED = booleanPreferencesKey("notif_upcoming_enabled")
    val EXPECTED_ENABLED = booleanPreferencesKey("notif_expected_enabled")
    val DELAY_ENABLED = booleanPreferencesKey("notif_delay_enabled")
    val OVULATION_ENABLED = booleanPreferencesKey("notif_ovulation_enabled")
    val FERTILE_ENABLED = booleanPreferencesKey("notif_fertile_enabled")
    val ALARM_RING_ENABLED = booleanPreferencesKey("notif_alarm_ring_enabled")
    val DAYS_BEFORE_PERIOD = intPreferencesKey("notif_days_before_period")
    val DELAY_DAYS_AFTER = intPreferencesKey("notif_delay_days_after")
    val REMINDER_HOUR = intPreferencesKey("notif_hour")
    val REMINDER_MINUTE = intPreferencesKey("notif_minute")
    val QUIET_ENABLED = booleanPreferencesKey("notif_quiet_enabled")
    val QUIET_START_HOUR = intPreferencesKey("notif_quiet_start_hour")
    val QUIET_END_HOUR = intPreferencesKey("notif_quiet_end_hour")
    val DISCREET_PRIVACY = booleanPreferencesKey("notif_discreet_privacy")
    val MSG_SAFETY_2_DAY = stringPreferencesKey("notif_msg_safety_2_day")
    val MSG_UPCOMING = stringPreferencesKey("notif_msg_upcoming")
    val MSG_EXPECTED = stringPreferencesKey("notif_msg_expected")
    val MSG_DELAY = stringPreferencesKey("notif_msg_delay")
    val MSG_OVULATION = stringPreferencesKey("notif_msg_ovulation")
    val MSG_FERTILE = stringPreferencesKey("notif_msg_fertile")
  }

  val cycleSettingsFlow: Flow<CycleSettings> = dataStore.data.map { prefs ->
    mapCycleSettings(prefs)
  }

  val notificationPreferencesFlow: Flow<NotificationPreferences> = dataStore.data.map { prefs ->
    mapNotificationPrefs(prefs)
  }

  suspend fun getCycleSettingsOnce(): CycleSettings = mapCycleSettings(dataStore.data.first())

  suspend fun getNotificationPreferencesOnce(): NotificationPreferences = mapNotificationPrefs(dataStore.data.first())

  suspend fun updateCycleSettings(transform: (CycleSettings) -> CycleSettings) {
    dataStore.edit { prefs ->
      val updated = transform(mapCycleSettings(prefs))
      prefs[Keys.USER_NAME] = updated.userName
      prefs[Keys.AVG_CYCLE_LENGTH] = updated.averageCycleLength.coerceIn(15, 60)
      prefs[Keys.AVG_PERIOD_DURATION] = updated.averagePeriodDuration.coerceIn(1, 15)
      prefs[Keys.IRREGULAR_CYCLE] = updated.irregularCycle
      prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
      prefs[Keys.THEME_MODE] = updated.themeMode.name
      prefs[Keys.LANGUAGE_CODE] = updated.language.code
      if (updated.lastSyncEpochMs != null) {
        prefs[Keys.LAST_SYNC_MS] = updated.lastSyncEpochMs
      } else {
        prefs.remove(Keys.LAST_SYNC_MS)
      }
    }
  }

  suspend fun updateNotificationPreferences(transform: (NotificationPreferences) -> NotificationPreferences) {
    dataStore.edit { prefs ->
      val updated = transform(mapNotificationPrefs(prefs))
      prefs[Keys.SAFETY_2_DAY_ENABLED] = updated.safetyTwoDayAlarmEnabled
      prefs[Keys.UPCOMING_ENABLED] = updated.upcomingPeriodEnabled
      prefs[Keys.EXPECTED_ENABLED] = updated.expectedPeriodEnabled
      prefs[Keys.DELAY_ENABLED] = updated.delayReminderEnabled
      prefs[Keys.OVULATION_ENABLED] = updated.ovulationEnabled
      prefs[Keys.FERTILE_ENABLED] = updated.fertileWindowEnabled
      prefs[Keys.ALARM_RING_ENABLED] = updated.alarmRingEnabled
      prefs[Keys.DAYS_BEFORE_PERIOD] = updated.daysBeforePeriod.coerceIn(1, 7)
      prefs[Keys.DELAY_DAYS_AFTER] = updated.delayReminderDaysAfter.coerceIn(1, 7)
      prefs[Keys.REMINDER_HOUR] = updated.reminderHour.coerceIn(0, 23)
      prefs[Keys.REMINDER_MINUTE] = updated.reminderMinute.coerceIn(0, 59)
      prefs[Keys.QUIET_ENABLED] = updated.quietHoursEnabled
      prefs[Keys.QUIET_START_HOUR] = updated.quietStartHour.coerceIn(0, 23)
      prefs[Keys.QUIET_END_HOUR] = updated.quietEndHour.coerceIn(0, 23)
      prefs[Keys.DISCREET_PRIVACY] = updated.discreetPrivacyMode
      prefs[Keys.MSG_SAFETY_2_DAY] = updated.customSafetyMessage
      prefs[Keys.MSG_UPCOMING] = updated.customUpcomingMessage
      prefs[Keys.MSG_EXPECTED] = updated.customExpectedMessage
      prefs[Keys.MSG_DELAY] = updated.customDelayMessage
      prefs[Keys.MSG_OVULATION] = updated.customOvulationMessage
      prefs[Keys.MSG_FERTILE] = updated.customFertileMessage
    }
  }

  suspend fun setLanguage(language: AppLanguage) {
    dataStore.edit { prefs ->
      prefs[Keys.LANGUAGE_CODE] = language.code
    }
  }

  suspend fun setThemeMode(mode: ThemeModePref) {
    dataStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = mode.name
    }
  }

  suspend fun clearAllUserPreferences() {
    dataStore.edit { prefs ->
      val currentLanguage = prefs[Keys.LANGUAGE_CODE]
      prefs.clear()
      if (currentLanguage != null) {
        prefs[Keys.LANGUAGE_CODE] = currentLanguage
      }
    }
  }

  private fun mapCycleSettings(prefs: Preferences): CycleSettings = CycleSettings(
    userName = prefs[Keys.USER_NAME] ?: "",
    averageCycleLength = prefs[Keys.AVG_CYCLE_LENGTH] ?: 28,
    averagePeriodDuration = prefs[Keys.AVG_PERIOD_DURATION] ?: 5,
    irregularCycle = prefs[Keys.IRREGULAR_CYCLE] ?: false,
    onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
    themeMode = ThemeModePref.fromName(prefs[Keys.THEME_MODE]),
    language = AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE]),
    lastSyncEpochMs = prefs[Keys.LAST_SYNC_MS],
  )

  private fun mapNotificationPrefs(prefs: Preferences): NotificationPreferences = NotificationPreferences(
    safetyTwoDayAlarmEnabled = prefs[Keys.SAFETY_2_DAY_ENABLED] ?: true,
    upcomingPeriodEnabled = prefs[Keys.UPCOMING_ENABLED] ?: true,
    expectedPeriodEnabled = prefs[Keys.EXPECTED_ENABLED] ?: true,
    delayReminderEnabled = prefs[Keys.DELAY_ENABLED] ?: false,
    ovulationEnabled = prefs[Keys.OVULATION_ENABLED] ?: false,
    fertileWindowEnabled = prefs[Keys.FERTILE_ENABLED] ?: false,
    alarmRingEnabled = prefs[Keys.ALARM_RING_ENABLED] ?: true,
    daysBeforePeriod = prefs[Keys.DAYS_BEFORE_PERIOD] ?: 1,
    delayReminderDaysAfter = prefs[Keys.DELAY_DAYS_AFTER] ?: 2,
    reminderHour = prefs[Keys.REMINDER_HOUR] ?: 9,
    reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
    quietHoursEnabled = prefs[Keys.QUIET_ENABLED] ?: true,
    quietStartHour = prefs[Keys.QUIET_START_HOUR] ?: 22,
    quietEndHour = prefs[Keys.QUIET_END_HOUR] ?: 7,
    discreetPrivacyMode = prefs[Keys.DISCREET_PRIVACY] ?: true,
    customSafetyMessage = prefs[Keys.MSG_SAFETY_2_DAY] ?: "",
    customUpcomingMessage = prefs[Keys.MSG_UPCOMING] ?: "",
    customExpectedMessage = prefs[Keys.MSG_EXPECTED] ?: "",
    customDelayMessage = prefs[Keys.MSG_DELAY] ?: "",
    customOvulationMessage = prefs[Keys.MSG_OVULATION] ?: "",
    customFertileMessage = prefs[Keys.MSG_FERTILE] ?: "",
  )
}
