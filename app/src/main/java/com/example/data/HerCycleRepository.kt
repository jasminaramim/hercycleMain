package com.example.data

import android.content.Context
import com.example.core.cycle.CycleCalculationEngine
import com.example.core.database.CustomReminderEntity
import com.example.core.database.DailyLogEntity
import com.example.core.database.HerCycleDatabase
import com.example.core.database.PeriodRecordEntity
import com.example.core.model.AppLanguage
import com.example.core.model.CustomReminder
import com.example.core.model.CyclePredictionSummary
import com.example.core.model.CycleSettings
import com.example.core.model.DailyLog
import com.example.core.model.FlowIntensity
import com.example.core.model.MoodType
import com.example.core.model.NotificationPreferences
import com.example.core.model.PeriodRecord
import com.example.core.model.SymptomType
import com.example.core.model.SyncStatus
import com.example.core.model.ThemeModePref
import com.example.core.preferences.SettingsRepository
import com.example.notifications.SmartNotificationScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * Primary offline-first repository combining Room local storage, DataStore preferences,
 * dynamic smart notification rescheduling, and optional Cloud Firestore synchronization.
 */
class HerCycleRepository(
  private val db: HerCycleDatabase,
  private val settingsRepo: SettingsRepository,
  private val notificationScheduler: SmartNotificationScheduler,
  private val cloudSyncRepo: CloudSyncRepository?,
) {
  constructor(context: Context) : this(
    db = HerCycleDatabase.getInstance(context.applicationContext),
    settingsRepo = SettingsRepository(context.applicationContext),
    notificationScheduler = SmartNotificationScheduler(context.applicationContext),
    cloudSyncRepo = runCatching {
      CloudSyncRepository(
        context.applicationContext,
        HerCycleDatabase.getInstance(context.applicationContext),
        SettingsRepository(context.applicationContext),
      )
    }.getOrNull(),
  )

  val periodsFlow: Flow<List<PeriodRecord>> = db.periodDao().observeActivePeriods()
    .map { entities -> entities.map { it.toDomain() } }

  val dailyLogsFlow: Flow<List<DailyLog>> = db.dailyLogDao().observeActiveDailyLogs()
    .map { entities -> entities.map { it.toDomain() } }

  val customRemindersFlow: Flow<List<CustomReminder>> = db.customReminderDao().observeReminders()
    .map { entities -> entities.map { it.toDomain() } }

  val cycleSettingsFlow: Flow<CycleSettings> = settingsRepo.cycleSettingsFlow

  val notificationPreferencesFlow: Flow<NotificationPreferences> = settingsRepo.notificationPreferencesFlow

  suspend fun savePeriodRecord(record: PeriodRecord): Result<PeriodRecord> {
    if (record.endDate != null && record.endDate.isBefore(record.startDate)) {
      return Result.failure(IllegalArgumentException("End date cannot precede start date."))
    }
    val now = System.currentTimeMillis()
    val isNewRecord = record.id.isBlank()
    if (isNewRecord) {
      // If user previously logged an overlapping entry in the same cycle (<= 7 days apart),
      // supersede it so adjusting a start date (e.g. Dec 2 -> Dec 1) never leaves a shadow record.
      val existingActive = db.periodDao().getActivePeriodsOnce().map { it.toDomain() }
      for (existing in existingActive) {
        val gap = kotlin.math.abs(java.time.temporal.ChronoUnit.DAYS.between(existing.startDate, record.startDate))
        if (gap <= 7L) {
          db.periodDao().softDelete(existing.id, now, now)
        }
      }
    }
    val updated = record.copy(
      id = record.id.ifBlank { "p_${record.startDate}_${UUID.randomUUID().toString().take(8)}" },
      painLevel = record.painLevel.coerceIn(0, 10),
      notes = record.notes.take(1000),
      updatedAtEpochMs = now,
      deletedAtEpochMs = null,
      syncStatus = SyncStatus.PENDING,
    )
    db.periodDao().upsert(PeriodRecordEntity.fromDomain(updated))
    rescheduleNotificationsFromCurrentData()
    return Result.success(updated)
  }

  suspend fun startPeriodOn(date: LocalDate): Result<PeriodRecord> {
    val existing = db.periodDao().getActivePeriodsOnce().map { it.toDomain() }
    val matching = existing.firstOrNull { it.startDate == date || (it.endDate == null && !date.isBefore(it.startDate)) }
    if (matching != null) {
      return Result.success(matching)
    }
    val record = PeriodRecord(
      id = "p_${date}_${UUID.randomUUID().toString().take(8)}",
      startDate = date,
      endDate = null,
      flowIntensity = FlowIntensity.MEDIUM,
    )
    return savePeriodRecord(record)
  }

  suspend fun endActivePeriodOn(date: LocalDate): Result<PeriodRecord?> {
    val existing = db.periodDao().getActivePeriodsOnce().map { it.toDomain() }
    val ongoing = existing.lastOrNull { it.endDate == null } ?: return Result.success(null)
    val safeEnd = if (date.isBefore(ongoing.startDate)) ongoing.startDate else date
    return savePeriodRecord(ongoing.copy(endDate = safeEnd))
  }

  suspend fun deletePeriodRecord(id: String) {
    val now = System.currentTimeMillis()
    db.periodDao().softDelete(id, now, now)
    rescheduleNotificationsFromCurrentData()
  }

  suspend fun saveDailyLog(log: DailyLog) {
    val now = System.currentTimeMillis()
    val deterministicId = log.id.ifBlank { "log_${log.date}" }
    val updated = log.copy(
      id = deterministicId,
      painLevel = log.painLevel.coerceIn(0, 10),
      energyLevel = log.energyLevel.coerceIn(0, 10),
      sleepHours = log.sleepHours.coerceIn(0f, 24f),
      waterGlasses = log.waterGlasses.coerceIn(0, 30),
      notes = log.notes.take(1000),
      updatedAtEpochMs = now,
      deletedAtEpochMs = null,
      syncStatus = SyncStatus.PENDING,
    )
    db.dailyLogDao().upsert(DailyLogEntity.fromDomain(updated))
  }

  suspend fun deleteDailyLog(id: String) {
    val now = System.currentTimeMillis()
    db.dailyLogDao().softDelete(id, now, now)
  }

  suspend fun saveCustomReminder(reminder: CustomReminder) {
    val now = System.currentTimeMillis()
    val updated = reminder.copy(
      id = reminder.id.ifBlank { "rem_${UUID.randomUUID().toString().take(8)}" },
      hour = reminder.hour.coerceIn(0, 23),
      minute = reminder.minute.coerceIn(0, 59),
      updatedAtEpochMs = now,
    )
    db.customReminderDao().upsert(CustomReminderEntity.fromDomain(updated))
    rescheduleNotificationsFromCurrentData()
  }

  suspend fun deleteCustomReminder(id: String) {
    db.customReminderDao().deleteById(id)
    rescheduleNotificationsFromCurrentData()
  }

  suspend fun completeOnboarding(
    userName: String,
    lastPeriodStart: LocalDate?,
    averagePeriodDuration: Int,
    averageCycleLength: Int,
    irregularCycle: Boolean,
    enableNotifications: Boolean,
    lastPeriodEnd: LocalDate? = null,
    isLastPeriodOngoing: Boolean = false,
  ) {
    val resolvedEnd = if (lastPeriodStart != null) {
      when {
        isLastPeriodOngoing -> null
        lastPeriodEnd != null && !lastPeriodEnd.isBefore(lastPeriodStart) -> lastPeriodEnd
        else -> {
          val guessedEnd = lastPeriodStart.plusDays((averagePeriodDuration - 1).toLong().coerceAtLeast(0L))
          if (guessedEnd.isAfter(LocalDate.now())) null else guessedEnd
        }
      }
    } else {
      null
    }
    val derivedDuration = if (lastPeriodStart != null && resolvedEnd != null) {
      (java.time.temporal.ChronoUnit.DAYS.between(lastPeriodStart, resolvedEnd).toInt() + 1).coerceIn(1, 15)
    } else {
      averagePeriodDuration.coerceIn(1, 15)
    }

    settingsRepo.updateCycleSettings { current ->
      current.copy(
        userName = userName.trim().take(60),
        averageCycleLength = averageCycleLength.coerceIn(15, 60),
        averagePeriodDuration = derivedDuration,
        irregularCycle = irregularCycle,
        onboardingCompleted = true,
      )
    }
    settingsRepo.updateNotificationPreferences { current ->
      current.copy(
        upcomingPeriodEnabled = enableNotifications,
        expectedPeriodEnabled = enableNotifications,
      )
    }
    if (lastPeriodStart != null) {
      savePeriodRecord(
        PeriodRecord(
          id = "p_${lastPeriodStart}_${UUID.randomUUID().toString().take(8)}",
          startDate = lastPeriodStart,
          endDate = resolvedEnd,
          flowIntensity = FlowIntensity.MEDIUM,
        )
      )
    } else {
      rescheduleNotificationsFromCurrentData()
    }
  }

  suspend fun updateCycleBaseline(
    userName: String,
    averageCycleLength: Int,
    averagePeriodDuration: Int,
    irregularCycle: Boolean,
  ) {
    settingsRepo.updateCycleSettings { current ->
      current.copy(
        userName = userName.trim().take(60),
        averageCycleLength = averageCycleLength.coerceIn(15, 60),
        averagePeriodDuration = averagePeriodDuration.coerceIn(1, 15),
        irregularCycle = irregularCycle,
      )
    }
    rescheduleNotificationsFromCurrentData()
  }

  suspend fun updateNotificationPreferences(transform: (NotificationPreferences) -> NotificationPreferences) {
    settingsRepo.updateNotificationPreferences(transform)
    rescheduleNotificationsFromCurrentData()
  }

  suspend fun setLanguage(language: AppLanguage) {
    settingsRepo.setLanguage(language)
    rescheduleNotificationsFromCurrentData()
  }

  suspend fun setThemeMode(mode: ThemeModePref) {
    settingsRepo.setThemeMode(mode)
  }

  suspend fun rescheduleNotificationsFromCurrentData(): CyclePredictionSummary {
    val settings = settingsRepo.getCycleSettingsOnce()
    val notifPrefs = settingsRepo.getNotificationPreferencesOnce()
    val periods = db.periodDao().getActivePeriodsOnce().map { it.toDomain() }
    val logs = db.dailyLogDao().getActiveDailyLogsOnce().map { it.toDomain() }
    val reminders = db.customReminderDao().getRemindersOnce().map { it.toDomain() }
    val zoneId = ZoneId.systemDefault()
    val prediction = CycleCalculationEngine.analyze(periods, logs, settings, zoneId)
    notificationScheduler.rescheduleAll(
      prediction = prediction,
      prefs = notifPrefs,
      customReminders = reminders,
      language = settings.language,
      zoneId = zoneId,
    )
    return prediction
  }

  suspend fun syncWithCloud(): Result<Long> {
    val syncer = cloudSyncRepo ?: return Result.failure(IllegalStateException("Cloud sync unavailable"))
    val result = syncer.syncBidirectional()
    if (result.isSuccess) {
      rescheduleNotificationsFromCurrentData()
    }
    return result
  }

  suspend fun exportAllDataAsJson(): String {
    val settings = settingsRepo.getCycleSettingsOnce()
    val periods = db.periodDao().getActivePeriodsOnce().map { it.toDomain() }
    val logs = db.dailyLogDao().getActiveDailyLogsOnce().map { it.toDomain() }

    val root = JSONObject()
    root.put("app", "HerCycle")
    root.put("exportedAtEpochMs", System.currentTimeMillis())
    root.put("settings", JSONObject().apply {
      put("averageCycleLength", settings.averageCycleLength)
      put("averagePeriodDuration", settings.averagePeriodDuration)
      put("irregularCycle", settings.irregularCycle)
      put("language", settings.language.code)
    })
    root.put("periods", JSONArray().apply {
      periods.forEach { p ->
        put(JSONObject().apply {
          put("id", p.id)
          put("startDate", p.startDate.toString())
          put("endDate", p.endDate?.toString() ?: JSONObject.NULL)
          put("flowIntensity", p.flowIntensity.name)
          put("painLevel", p.painLevel)
          put("symptoms", JSONArray(p.symptoms.map { it.name }))
          put("mood", p.mood.name)
          put("notes", p.notes)
        })
      }
    })
    root.put("dailyLogs", JSONArray().apply {
      logs.forEach { l ->
        put(JSONObject().apply {
          put("date", l.date.toString())
          put("flowIntensity", l.flowIntensity.name)
          put("symptoms", JSONArray(l.symptoms.map { it.name }))
          put("mood", l.mood.name)
          put("painLevel", l.painLevel)
          put("energyLevel", l.energyLevel)
          put("sleepHours", l.sleepHours)
          put("waterGlasses", l.waterGlasses)
          put("discharge", l.discharge.name)
          put("notes", l.notes)
        })
      }
    })
    return root.toString(2)
  }

  suspend fun deleteAllPersonalData(alsoDeleteCloud: Boolean) {
    notificationScheduler.cancelAll()
    db.periodDao().deleteAll()
    db.dailyLogDao().deleteAll()
    db.customReminderDao().deleteAll()
    settingsRepo.clearAllUserPreferences()
    if (alsoDeleteCloud) {
      cloudSyncRepo?.deleteCloudData()
    }
  }
}
