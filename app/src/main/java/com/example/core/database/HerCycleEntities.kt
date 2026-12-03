package com.example.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.model.CustomReminder
import com.example.core.model.DailyLog
import com.example.core.model.DischargeType
import com.example.core.model.FlowIntensity
import com.example.core.model.MoodType
import com.example.core.model.PeriodRecord
import com.example.core.model.SymptomType
import com.example.core.model.SyncStatus
import java.time.LocalDate

@Entity(tableName = "period_records")
data class PeriodRecordEntity(
  @PrimaryKey val id: String,
  val startDateIso: String,
  val endDateIso: String?,
  val flowIntensity: String,
  val painLevel: Int,
  val symptomsCsv: String,
  val mood: String,
  val notes: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
  val deletedAtEpochMs: Long?,
  val syncStatus: String,
  val userId: String?,
) {
  fun toDomain(): PeriodRecord = PeriodRecord(
    id = id,
    startDate = LocalDate.parse(startDateIso),
    endDate = endDateIso?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) },
    flowIntensity = FlowIntensity.fromName(flowIntensity),
    painLevel = painLevel,
    symptoms = symptomsCsv.split(",").mapNotNull { SymptomType.fromName(it.trim()) },
    mood = MoodType.fromName(mood),
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    deletedAtEpochMs = deletedAtEpochMs,
    syncStatus = if (syncStatus == SyncStatus.SYNCED.name) SyncStatus.SYNCED else SyncStatus.PENDING,
    userId = userId,
  )

  companion object {
    fun fromDomain(model: PeriodRecord): PeriodRecordEntity = PeriodRecordEntity(
      id = model.id,
      startDateIso = model.startDate.toString(),
      endDateIso = model.endDate?.toString(),
      flowIntensity = model.flowIntensity.name,
      painLevel = model.painLevel,
      symptomsCsv = model.symptoms.joinToString(",") { it.name },
      mood = model.mood.name,
      notes = model.notes,
      createdAtEpochMs = model.createdAtEpochMs,
      updatedAtEpochMs = model.updatedAtEpochMs,
      deletedAtEpochMs = model.deletedAtEpochMs,
      syncStatus = model.syncStatus.name,
      userId = model.userId,
    )
  }
}

@Entity(tableName = "daily_logs")
data class DailyLogEntity(
  @PrimaryKey val id: String,
  val dateIso: String,
  val flowIntensity: String,
  val symptomsCsv: String,
  val mood: String,
  val painLevel: Int,
  val energyLevel: Int,
  val sleepHours: Float,
  val waterGlasses: Int,
  val discharge: String,
  val notes: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
  val deletedAtEpochMs: Long?,
  val syncStatus: String,
  val userId: String?,
) {
  fun toDomain(): DailyLog = DailyLog(
    id = id,
    date = LocalDate.parse(dateIso),
    flowIntensity = FlowIntensity.fromName(flowIntensity),
    symptoms = symptomsCsv.split(",").mapNotNull { SymptomType.fromName(it.trim()) },
    mood = MoodType.fromName(mood),
    painLevel = painLevel,
    energyLevel = energyLevel,
    sleepHours = sleepHours,
    waterGlasses = waterGlasses,
    discharge = DischargeType.fromName(discharge),
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    deletedAtEpochMs = deletedAtEpochMs,
    syncStatus = if (syncStatus == SyncStatus.SYNCED.name) SyncStatus.SYNCED else SyncStatus.PENDING,
    userId = userId,
  )

  companion object {
    fun fromDomain(model: DailyLog): DailyLogEntity = DailyLogEntity(
      id = model.id,
      dateIso = model.date.toString(),
      flowIntensity = model.flowIntensity.name,
      symptomsCsv = model.symptoms.joinToString(",") { it.name },
      mood = model.mood.name,
      painLevel = model.painLevel,
      energyLevel = model.energyLevel,
      sleepHours = model.sleepHours,
      waterGlasses = model.waterGlasses,
      discharge = model.discharge.name,
      notes = model.notes,
      createdAtEpochMs = model.createdAtEpochMs,
      updatedAtEpochMs = model.updatedAtEpochMs,
      deletedAtEpochMs = model.deletedAtEpochMs,
      syncStatus = model.syncStatus.name,
      userId = model.userId,
    )
  }
}

@Entity(tableName = "custom_reminders")
data class CustomReminderEntity(
  @PrimaryKey val id: String,
  val title: String,
  val message: String,
  val hour: Int,
  val minute: Int,
  val enabled: Boolean,
  val repeatDaily: Boolean,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
) {
  fun toDomain(): CustomReminder = CustomReminder(
    id = id,
    title = title,
    message = message,
    hour = hour,
    minute = minute,
    enabled = enabled,
    repeatDaily = repeatDaily,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
  )

  companion object {
    fun fromDomain(model: CustomReminder): CustomReminderEntity = CustomReminderEntity(
      id = model.id,
      title = model.title,
      message = model.message,
      hour = model.hour,
      minute = model.minute,
      enabled = model.enabled,
      repeatDaily = model.repeatDaily,
      createdAtEpochMs = model.createdAtEpochMs,
      updatedAtEpochMs = model.updatedAtEpochMs,
    )
  }
}
