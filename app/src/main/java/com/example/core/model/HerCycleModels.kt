package com.example.core.model

import java.time.LocalDate

enum class AppLanguage(val code: String) {
  EN("en"),
  BN("bn");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
  }
}

enum class ThemeModePref {
  SYSTEM,
  LIGHT,
  DARK;

  companion object {
    fun fromName(name: String?): ThemeModePref =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYSTEM
  }
}

enum class FlowIntensity {
  NONE,
  LIGHT,
  MEDIUM,
  HEAVY,
  VERY_HEAVY;

  companion object {
    fun fromName(name: String?): FlowIntensity =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MEDIUM
  }
}

enum class SymptomType {
  CRAMPS,
  HEADACHE,
  BACK_PAIN,
  ACNE,
  BLOATING,
  FATIGUE,
  BREAST_TENDERNESS,
  NAUSEA,
  INSOMNIA,
  DIZZINESS;

  companion object {
    fun fromName(name: String?): SymptomType? =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
  }
}

enum class MoodType {
  NONE,
  HAPPY,
  SAD,
  ANXIOUS,
  CALM,
  IRRITATED,
  ENERGETIC;

  companion object {
    fun fromName(name: String?): MoodType =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
  }
}

enum class DischargeType {
  NONE,
  DRY,
  STICKY,
  CREAMY,
  WATERY,
  EGG_WHITE;

  companion object {
    fun fromName(name: String?): DischargeType =
      entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: NONE
  }
}

enum class CyclePhase {
  MENSTRUAL,
  FOLLICULAR,
  OVULATION,
  LUTEAL,
  UNKNOWN
}

enum class CycleRegularity {
  REGULAR,
  SLIGHTLY_IRREGULAR,
  IRREGULAR,
  INSUFFICIENT_DATA
}

enum class SyncStatus {
  PENDING,
  SYNCED
}

data class PeriodRecord(
  val id: String,
  val startDate: LocalDate,
  val endDate: LocalDate? = null,
  val flowIntensity: FlowIntensity = FlowIntensity.MEDIUM,
  val painLevel: Int = 0,
  val symptoms: List<SymptomType> = emptyList(),
  val mood: MoodType = MoodType.NONE,
  val notes: String = "",
  val createdAtEpochMs: Long = System.currentTimeMillis(),
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
  val deletedAtEpochMs: Long? = null,
  val syncStatus: SyncStatus = SyncStatus.PENDING,
  val userId: String? = null,
) {
  val isDeleted: Boolean get() = deletedAtEpochMs != null
  val isOngoing: Boolean get() = endDate == null
}

data class DailyLog(
  val id: String,
  val date: LocalDate,
  val flowIntensity: FlowIntensity = FlowIntensity.NONE,
  val symptoms: List<SymptomType> = emptyList(),
  val mood: MoodType = MoodType.NONE,
  val painLevel: Int = 0,
  val energyLevel: Int = 5,
  val sleepHours: Float = 7.5f,
  val waterGlasses: Int = 6,
  val discharge: DischargeType = DischargeType.NONE,
  val notes: String = "",
  val createdAtEpochMs: Long = System.currentTimeMillis(),
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
  val deletedAtEpochMs: Long? = null,
  val syncStatus: SyncStatus = SyncStatus.PENDING,
  val userId: String? = null,
) {
  val isDeleted: Boolean get() = deletedAtEpochMs != null
}

data class CustomReminder(
  val id: String,
  val title: String,
  val message: String,
  val hour: Int,
  val minute: Int,
  val enabled: Boolean = true,
  val repeatDaily: Boolean = true,
  val createdAtEpochMs: Long = System.currentTimeMillis(),
  val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

data class NotificationPreferences(
  val safetyTwoDayAlarmEnabled: Boolean = true,
  val upcomingPeriodEnabled: Boolean = true,
  val expectedPeriodEnabled: Boolean = true,
  val delayReminderEnabled: Boolean = false,
  val ovulationEnabled: Boolean = false,
  val fertileWindowEnabled: Boolean = false,
  val alarmRingEnabled: Boolean = true,
  val daysBeforePeriod: Int = 1,
  val delayReminderDaysAfter: Int = 2,
  val reminderHour: Int = 9,
  val reminderMinute: Int = 0,
  val quietHoursEnabled: Boolean = true,
  val quietStartHour: Int = 22,
  val quietEndHour: Int = 7,
  val discreetPrivacyMode: Boolean = true,
  val customSafetyMessage: String = "",
  val customUpcomingMessage: String = "",
  val customExpectedMessage: String = "",
  val customDelayMessage: String = "",
  val customOvulationMessage: String = "",
  val customFertileMessage: String = "",
)

data class CycleSettings(
  val userName: String = "",
  val averageCycleLength: Int = 28,
  val averagePeriodDuration: Int = 5,
  val irregularCycle: Boolean = false,
  val onboardingCompleted: Boolean = false,
  val themeMode: ThemeModePref = ThemeModePref.SYSTEM,
  val language: AppLanguage = AppLanguage.EN,
  val lastSyncEpochMs: Long? = null,
)

data class HistoricalCycleItem(
  val startDate: LocalDate,
  val endDate: LocalDate?,
  val cycleLengthDays: Int?,
  val periodDurationDays: Int,
  val flowIntensity: FlowIntensity,
)

data class CyclePredictionSummary(
  val referenceDate: LocalDate,
  val hasRecords: Boolean,
  val hasEnoughHistoryForEstimate: Boolean,
  val lastPeriodStart: LocalDate?,
  val lastPeriodEnd: LocalDate?,
  val isCurrentlyOnPeriod: Boolean,
  val activeOngoingPeriod: PeriodRecord?,
  val computedAverageCycleLength: Int,
  val computedAveragePeriodDuration: Int,
  val historicalCycleLengths: List<Int>,
  val shortestCycleLength: Int?,
  val longestCycleLength: Int?,
  val regularity: CycleRegularity,
  val uncertaintyDays: Int,
  val nextExpectedPeriodStart: LocalDate?,
  val nextExpectedPeriodEnd: LocalDate?,
  val daysUntilNextPeriod: Int?,
  val isPeriodDelayed: Boolean,
  val delayDays: Int,
  val estimatedOvulationDate: LocalDate?,
  val fertileWindowStart: LocalDate?,
  val fertileWindowEnd: LocalDate?,
  val currentCycleDay: Int?,
  val currentPeriodDay: Int? = null,
  val currentPhase: CyclePhase,
  val cycleHistory: List<HistoricalCycleItem>,
  val symptomCounts: Map<SymptomType, Int>,
  val moodCounts: Map<MoodType, Int>,
)
