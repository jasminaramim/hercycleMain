package com.example.core.cycle

import com.example.core.model.CyclePhase
import com.example.core.model.CyclePredictionSummary
import com.example.core.model.CycleRegularity
import com.example.core.model.CycleSettings
import com.example.core.model.DailyLog
import com.example.core.model.HistoricalCycleItem
import com.example.core.model.MoodType
import com.example.core.model.PeriodRecord
import com.example.core.model.SymptomType
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure, deterministic, timezone-normalized menstrual cycle calculation engine.
 *
 * All calculations operate exclusively on calendar [LocalDate] values normalized to the provided
 * [ZoneId] so DST shifts, timezone changes, leap years, and month boundaries are handled safely.
 *
 * Predictions are estimates based on user history and baseline configuration and are never
 * presented as medical diagnoses or contraception.
 */
object CycleCalculationEngine {

  private const val MIN_VALID_CYCLE_DAYS = 15
  private const val MAX_VALID_CYCLE_DAYS = 60
  private const val ROLLING_HISTORY_WINDOW = 6
  private const val LUTEAL_OFFSET_DAYS = 14L

  fun analyze(
    records: List<PeriodRecord>,
    dailyLogs: List<DailyLog>,
    settings: CycleSettings,
    zoneId: ZoneId = ZoneId.systemDefault(),
    referenceDate: LocalDate = LocalDate.now(zoneId),
  ): CyclePredictionSummary {
    val activeRecords = records
      .filter { !it.isDeleted }
      .sortedBy { it.startDate }

    val activeLogs = dailyLogs.filter { !it.isDeleted }

    val symptomCounts = buildSymptomCounts(activeRecords, activeLogs)
    val moodCounts = buildMoodCounts(activeRecords, activeLogs)

    if (activeRecords.isEmpty()) {
      return CyclePredictionSummary(
        referenceDate = referenceDate,
        hasRecords = false,
        hasEnoughHistoryForEstimate = false,
        lastPeriodStart = null,
        lastPeriodEnd = null,
        isCurrentlyOnPeriod = false,
        activeOngoingPeriod = null,
        computedAverageCycleLength = settings.averageCycleLength.coerceIn(MIN_VALID_CYCLE_DAYS, MAX_VALID_CYCLE_DAYS),
        computedAveragePeriodDuration = settings.averagePeriodDuration.coerceIn(1, 15),
        historicalCycleLengths = emptyList(),
        shortestCycleLength = null,
        longestCycleLength = null,
        regularity = CycleRegularity.INSUFFICIENT_DATA,
        uncertaintyDays = if (settings.irregularCycle) 4 else 2,
        nextExpectedPeriodStart = null,
        nextExpectedPeriodEnd = null,
        daysUntilNextPeriod = null,
        isPeriodDelayed = false,
        delayDays = 0,
        estimatedOvulationDate = null,
        fertileWindowStart = null,
        fertileWindowEnd = null,
        currentCycleDay = null,
        currentPhase = CyclePhase.UNKNOWN,
        cycleHistory = emptyList(),
        symptomCounts = symptomCounts,
        moodCounts = moodCounts,
      )
    }

    // Compute cycle intervals between consecutive period start dates
    val rawIntervals = mutableListOf<Int>()
    for (i in 0 until activeRecords.size - 1) {
      val gap = ChronoUnit.DAYS.between(activeRecords[i].startDate, activeRecords[i + 1].startDate).toInt()
      if (gap in MIN_VALID_CYCLE_DAYS..MAX_VALID_CYCLE_DAYS) {
        rawIntervals.add(gap)
      }
    }

    val recentIntervals = rawIntervals.takeLast(ROLLING_HISTORY_WINDOW)
    val averageCycleLength = if (recentIntervals.isNotEmpty()) {
      filterOutliersIfEnoughData(recentIntervals).average().roundToInt()
        .coerceIn(MIN_VALID_CYCLE_DAYS, MAX_VALID_CYCLE_DAYS)
    } else {
      settings.averageCycleLength.coerceIn(MIN_VALID_CYCLE_DAYS, MAX_VALID_CYCLE_DAYS)
    }

    // Compute period durations from completed records
    val completedDurations = activeRecords.mapNotNull { record ->
      record.endDate?.let { end ->
        val days = ChronoUnit.DAYS.between(record.startDate, end).toInt() + 1
        days.coerceIn(1, 15)
      }
    }
    val averagePeriodDuration = if (completedDurations.isNotEmpty()) {
      completedDurations.takeLast(ROLLING_HISTORY_WINDOW).average().roundToInt().coerceIn(1, 15)
    } else {
      settings.averagePeriodDuration.coerceIn(1, 15)
    }

    val regularity = determineRegularity(recentIntervals, settings.irregularCycle)
    val uncertaintyDays = when (regularity) {
      CycleRegularity.REGULAR -> 1
      CycleRegularity.SLIGHTLY_IRREGULAR -> 3
      CycleRegularity.IRREGULAR -> 5
      CycleRegularity.INSUFFICIENT_DATA -> if (settings.irregularCycle) 4 else 2
    }

    val currentCycleRecord = activeRecords.lastOrNull { !it.startDate.isAfter(referenceDate) }
      ?: activeRecords.last()
    val ongoingRecord = activeRecords.lastOrNull { it.endDate == null && !it.startDate.isAfter(referenceDate) }

    // Determine if user is currently on period on referenceDate
    val activeBleedingRecord = activeRecords.lastOrNull { record ->
      if (record.startDate.isAfter(referenceDate)) {
        false
      } else {
        val explicitEnd = record.endDate
        if (explicitEnd != null) {
          !referenceDate.isAfter(explicitEnd)
        } else {
          record == currentCycleRecord && ChronoUnit.DAYS.between(record.startDate, referenceDate) <= 14L
        }
      }
    }
    val isCurrentlyOnPeriod = activeBleedingRecord != null
    val currentPeriodDay = activeBleedingRecord?.let {
      (ChronoUnit.DAYS.between(it.startDate, referenceDate).toInt() + 1).coerceAtLeast(1)
    }

    val nextExpectedPeriodStart = currentCycleRecord.startDate.plusDays(averageCycleLength.toLong())
    val nextExpectedPeriodEnd = nextExpectedPeriodStart.plusDays((averagePeriodDuration - 1).toLong().coerceAtLeast(0L))

    val daysUntilNextPeriod = ChronoUnit.DAYS.between(referenceDate, nextExpectedPeriodStart).toInt()
    val isPeriodDelayed = !isCurrentlyOnPeriod && daysUntilNextPeriod < 0
    val delayDays = if (isPeriodDelayed) -daysUntilNextPeriod else 0

    val estimatedOvulationDate = if (averageCycleLength >= 20) {
      nextExpectedPeriodStart.minusDays(LUTEAL_OFFSET_DAYS)
    } else {
      currentCycleRecord.startDate.plusDays((averageCycleLength / 2).toLong())
    }
    val fertileWindowStart = estimatedOvulationDate.minusDays(5)
    val fertileWindowEnd = estimatedOvulationDate.plusDays(1)

    val rawCycleDay = ChronoUnit.DAYS.between(currentCycleRecord.startDate, referenceDate).toInt() + 1
    val currentCycleDay = if (rawCycleDay >= 1) rawCycleDay else null

    val currentPhase = when {
      currentCycleDay == null -> CyclePhase.UNKNOWN
      isCurrentlyOnPeriod -> CyclePhase.MENSTRUAL
      currentCycleRecord.endDate == null && currentCycleDay <= averagePeriodDuration -> CyclePhase.MENSTRUAL
      !referenceDate.isBefore(fertileWindowStart) && !referenceDate.isAfter(fertileWindowEnd) &&
        abs(ChronoUnit.DAYS.between(referenceDate, estimatedOvulationDate)) <= 1 -> CyclePhase.OVULATION
      referenceDate.isBefore(estimatedOvulationDate) -> CyclePhase.FOLLICULAR
      else -> CyclePhase.LUTEAL
    }

    val cycleHistory = activeRecords.mapIndexed { index, record ->
      val cycleLen = if (index < activeRecords.size - 1) {
        val gap = ChronoUnit.DAYS.between(record.startDate, activeRecords[index + 1].startDate).toInt()
        if (gap in MIN_VALID_CYCLE_DAYS..MAX_VALID_CYCLE_DAYS) gap else null
      } else {
        null
      }
      val duration = record.endDate?.let {
        (ChronoUnit.DAYS.between(record.startDate, it).toInt() + 1).coerceIn(1, 15)
      } ?: averagePeriodDuration
      HistoricalCycleItem(
        startDate = record.startDate,
        endDate = record.endDate,
        cycleLengthDays = cycleLen,
        periodDurationDays = duration,
        flowIntensity = record.flowIntensity,
      )
    }.reversed()

    return CyclePredictionSummary(
      referenceDate = referenceDate,
      hasRecords = true,
      hasEnoughHistoryForEstimate = rawIntervals.isNotEmpty(),
      lastPeriodStart = currentCycleRecord.startDate,
      lastPeriodEnd = currentCycleRecord.endDate,
      isCurrentlyOnPeriod = isCurrentlyOnPeriod,
      activeOngoingPeriod = ongoingRecord,
      computedAverageCycleLength = averageCycleLength,
      computedAveragePeriodDuration = averagePeriodDuration,
      historicalCycleLengths = rawIntervals,
      shortestCycleLength = rawIntervals.minOrNull(),
      longestCycleLength = rawIntervals.maxOrNull(),
      regularity = regularity,
      uncertaintyDays = uncertaintyDays,
      nextExpectedPeriodStart = nextExpectedPeriodStart,
      nextExpectedPeriodEnd = nextExpectedPeriodEnd,
      daysUntilNextPeriod = daysUntilNextPeriod,
      isPeriodDelayed = isPeriodDelayed,
      delayDays = delayDays,
      estimatedOvulationDate = estimatedOvulationDate,
      fertileWindowStart = fertileWindowStart,
      fertileWindowEnd = fertileWindowEnd,
      currentCycleDay = currentCycleDay,
      currentPeriodDay = currentPeriodDay,
      currentPhase = currentPhase,
      cycleHistory = cycleHistory,
      symptomCounts = symptomCounts,
      moodCounts = moodCounts,
    )
  }

  private fun filterOutliersIfEnoughData(intervals: List<Int>): List<Int> {
    if (intervals.size < 4) return intervals
    val sorted = intervals.sorted()
    val median = sorted[sorted.size / 2]
    val filtered = intervals.filter { abs(it - median) <= 10 }
    return if (filtered.isNotEmpty()) filtered else intervals
  }

  private fun determineRegularity(intervals: List<Int>, userMarkedIrregular: Boolean): CycleRegularity {
    if (userMarkedIrregular) return CycleRegularity.IRREGULAR
    if (intervals.size < 2) return CycleRegularity.INSUFFICIENT_DATA
    val spread = (intervals.maxOrNull() ?: 0) - (intervals.minOrNull() ?: 0)
    return when {
      spread <= 3 -> CycleRegularity.REGULAR
      spread <= 7 -> CycleRegularity.SLIGHTLY_IRREGULAR
      else -> CycleRegularity.IRREGULAR
    }
  }

  private fun buildSymptomCounts(
    records: List<PeriodRecord>,
    logs: List<DailyLog>,
  ): Map<SymptomType, Int> {
    val map = mutableMapOf<SymptomType, Int>()
    records.forEach { r ->
      r.symptoms.forEach { s -> map[s] = (map[s] ?: 0) + 1 }
    }
    logs.forEach { l ->
      l.symptoms.forEach { s -> map[s] = (map[s] ?: 0) + 1 }
    }
    return map.entries.sortedByDescending { it.value }.associate { it.key to it.value }
  }

  private fun buildMoodCounts(
    records: List<PeriodRecord>,
    logs: List<DailyLog>,
  ): Map<MoodType, Int> {
    val map = mutableMapOf<MoodType, Int>()
    records.forEach { r ->
      if (r.mood != MoodType.NONE) map[r.mood] = (map[r.mood] ?: 0) + 1
    }
    logs.forEach { l ->
      if (l.mood != MoodType.NONE) map[l.mood] = (map[l.mood] ?: 0) + 1
    }
    return map.entries.sortedByDescending { it.value }.associate { it.key to it.value }
  }
}
