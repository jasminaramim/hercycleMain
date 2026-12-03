package com.example.notifications

import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.core.model.CustomReminder
import com.example.core.model.CyclePredictionSummary
import com.example.core.model.NotificationPreferences
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.absoluteValue

enum class ReminderKind {
  SAFETY_ALARM_2_DAYS,
  UPCOMING_PERIOD,
  EXPECTED_PERIOD,
  PERIOD_DELAY,
  OVULATION,
  FERTILE_WINDOW,
  CUSTOM
}

data class ScheduledReminderPlan(
  val id: Int,
  val kind: ReminderKind,
  val triggerAtEpochMs: Long,
  val title: String,
  val body: String,
  val repeatDaily: Boolean = false,
  val isAlarm: Boolean = false,
  val stopAlarmLabel: String = "Stop Alarm",
)

object NotificationIdRegistry {
  const val ID_UPCOMING_PERIOD = 1001
  const val ID_EXPECTED_PERIOD = 1002
  const val ID_PERIOD_DELAY = 1003
  const val ID_OVULATION = 1004
  const val ID_FERTILE_WINDOW = 1005
  const val ID_SAFETY_2_DAYS = 1006

  val cycleNotificationIds = listOf(
    ID_SAFETY_2_DAYS,
    ID_UPCOMING_PERIOD,
    ID_EXPECTED_PERIOD,
    ID_PERIOD_DELAY,
    ID_OVULATION,
    ID_FERTILE_WINDOW,
  )

  fun customId(customReminderId: String): Int =
    2000 + (customReminderId.hashCode().absoluteValue % 50000)
}

/**
 * Pure planner that computes all local notification triggers using real cycle predictions,
 * user notification preferences, quiet hours, discreet privacy settings, language, and local timezone.
 *
 * Guarantees stable IDs and at most one plan per reminder ID (zero duplicates).
 */
object ReminderPlanner {

  fun buildPlans(
    prediction: CyclePredictionSummary,
    prefs: NotificationPreferences,
    customReminders: List<CustomReminder>,
    language: AppLanguage,
    zoneId: ZoneId = ZoneId.systemDefault(),
    now: ZonedDateTime = ZonedDateTime.now(zoneId),
  ): List<ScheduledReminderPlan> {
    val plans = LinkedHashMap<Int, ScheduledReminderPlan>()

    val stopLabel = if (language == AppLanguage.BN) "অ্যালার্ম বন্ধ করুন" else "Stop Alarm"

    val nextPeriod = prediction.nextExpectedPeriodStart
    if (nextPeriod != null) {
      // 0. 2-Day Safety Prep Alarm (2 days before predicted period)
      val skip2DayForDuplicateUpcoming = prefs.upcomingPeriodEnabled && prefs.daysBeforePeriod == 2
      if (prefs.safetyTwoDayAlarmEnabled && !prediction.isCurrentlyOnPeriod && !skip2DayForDuplicateUpcoming) {
        val safetyDate = nextPeriod.minusDays(2L)
        val triggerZdt = resolveTriggerTime(safetyDate, prefs.reminderHour, prefs.reminderMinute, prefs, zoneId)
        if (triggerZdt.isAfter(now)) {
          val (title, body) = buildCopy(
            kind = ReminderKind.SAFETY_ALARM_2_DAYS,
            prefs = prefs,
            language = language,
            targetDate = nextPeriod,
          )
          plans[NotificationIdRegistry.ID_SAFETY_2_DAYS] = ScheduledReminderPlan(
            id = NotificationIdRegistry.ID_SAFETY_2_DAYS,
            kind = ReminderKind.SAFETY_ALARM_2_DAYS,
            triggerAtEpochMs = triggerZdt.toInstant().toEpochMilli(),
            title = title,
            body = body,
            isAlarm = prefs.alarmRingEnabled,
            stopAlarmLabel = stopLabel,
          )
        }
      }

      // 1. Upcoming Period Reminder & Alarm (N days before predicted period; default 1 day before)
      if (prefs.upcomingPeriodEnabled && !prediction.isCurrentlyOnPeriod) {
        val targetDate = nextPeriod.minusDays(prefs.daysBeforePeriod.toLong().coerceAtLeast(1L))
        val triggerZdt = resolveTriggerTime(targetDate, prefs.reminderHour, prefs.reminderMinute, prefs, zoneId)
        if (triggerZdt.isAfter(now)) {
          val (title, body) = buildCopy(
            kind = ReminderKind.UPCOMING_PERIOD,
            prefs = prefs,
            language = language,
            targetDate = nextPeriod,
          )
          plans[NotificationIdRegistry.ID_UPCOMING_PERIOD] = ScheduledReminderPlan(
            id = NotificationIdRegistry.ID_UPCOMING_PERIOD,
            kind = ReminderKind.UPCOMING_PERIOD,
            triggerAtEpochMs = triggerZdt.toInstant().toEpochMilli(),
            title = title,
            body = body,
            isAlarm = prefs.alarmRingEnabled,
            stopAlarmLabel = stopLabel,
          )
        }
      }

      // 2. Expected Period Reminder (on predicted date)
      if (prefs.expectedPeriodEnabled && !prediction.isCurrentlyOnPeriod) {
        val triggerZdt = resolveTriggerTime(nextPeriod, prefs.reminderHour, prefs.reminderMinute, prefs, zoneId)
        if (triggerZdt.isAfter(now)) {
          val (title, body) = buildCopy(
            kind = ReminderKind.EXPECTED_PERIOD,
            prefs = prefs,
            language = language,
            targetDate = nextPeriod,
          )
          plans[NotificationIdRegistry.ID_EXPECTED_PERIOD] = ScheduledReminderPlan(
            id = NotificationIdRegistry.ID_EXPECTED_PERIOD,
            kind = ReminderKind.EXPECTED_PERIOD,
            triggerAtEpochMs = triggerZdt.toInstant().toEpochMilli(),
            title = title,
            body = body,
          )
        }
      }

      // 3. Period Delay Reminder (if enabled and user hasn't logged a new period)
      if (prefs.delayReminderEnabled && !prediction.isCurrentlyOnPeriod) {
        val delayDate = nextPeriod.plusDays(prefs.delayReminderDaysAfter.toLong().coerceAtLeast(1L))
        val triggerZdt = resolveTriggerTime(delayDate, prefs.reminderHour, prefs.reminderMinute, prefs, zoneId)
        if (triggerZdt.isAfter(now)) {
          val (title, body) = buildCopy(
            kind = ReminderKind.PERIOD_DELAY,
            prefs = prefs,
            language = language,
            targetDate = nextPeriod,
          )
          plans[NotificationIdRegistry.ID_PERIOD_DELAY] = ScheduledReminderPlan(
            id = NotificationIdRegistry.ID_PERIOD_DELAY,
            kind = ReminderKind.PERIOD_DELAY,
            triggerAtEpochMs = triggerZdt.toInstant().toEpochMilli(),
            title = title,
            body = body,
          )
        }
      }
    }

    // 4. Estimated Ovulation Reminder
    val ovulationDate = prediction.estimatedOvulationDate
    if (prefs.ovulationEnabled && ovulationDate != null) {
      val triggerZdt = resolveTriggerTime(ovulationDate, prefs.reminderHour, prefs.reminderMinute, prefs, zoneId)
      if (triggerZdt.isAfter(now)) {
        val (title, body) = buildCopy(
          kind = ReminderKind.OVULATION,
          prefs = prefs,
          language = language,
          targetDate = ovulationDate,
        )
        plans[NotificationIdRegistry.ID_OVULATION] = ScheduledReminderPlan(
          id = NotificationIdRegistry.ID_OVULATION,
          kind = ReminderKind.OVULATION,
          triggerAtEpochMs = triggerZdt.toInstant().toEpochMilli(),
          title = title,
          body = body,
        )
      }
    }

    // 5. Estimated Fertile Window Start Reminder
    val fertileStart = prediction.fertileWindowStart
    if (prefs.fertileWindowEnabled && fertileStart != null) {
      val triggerZdt = resolveTriggerTime(fertileStart, prefs.reminderHour, prefs.reminderMinute, prefs, zoneId)
      if (triggerZdt.isAfter(now)) {
        val (title, body) = buildCopy(
          kind = ReminderKind.FERTILE_WINDOW,
          prefs = prefs,
          language = language,
          targetDate = fertileStart,
        )
        plans[NotificationIdRegistry.ID_FERTILE_WINDOW] = ScheduledReminderPlan(
          id = NotificationIdRegistry.ID_FERTILE_WINDOW,
          kind = ReminderKind.FERTILE_WINDOW,
          triggerAtEpochMs = triggerZdt.toInstant().toEpochMilli(),
          title = title,
          body = body,
        )
      }
    }

    // 6. Custom Reminders
    for (custom in customReminders.filter { it.enabled }) {
      val notifId = NotificationIdRegistry.customId(custom.id)
      var targetDate = now.toLocalDate()
      var triggerZdt = resolveTriggerTime(targetDate, custom.hour, custom.minute, prefs, zoneId)
      if (!triggerZdt.isAfter(now)) {
        targetDate = targetDate.plusDays(1)
        triggerZdt = resolveTriggerTime(targetDate, custom.hour, custom.minute, prefs, zoneId)
      }
      val title = if (prefs.discreetPrivacyMode && custom.title.isBlank()) {
        "HerCycle"
      } else {
        custom.title.ifBlank { "HerCycle" }
      }
      val body = if (custom.message.isNotBlank()) {
        custom.message
      } else {
        discreetDefaultBody(language)
      }
      plans[notifId] = ScheduledReminderPlan(
        id = notifId,
        kind = ReminderKind.CUSTOM,
        triggerAtEpochMs = triggerZdt.toInstant().toEpochMilli(),
        title = title,
        body = body,
        repeatDaily = custom.repeatDaily,
      )
    }

    return plans.values.toList()
  }

  /**
   * Adjusts trigger time if Quiet Hours are active so notifications are shifted to quiet end hour.
   */
  fun resolveTriggerTime(
    date: LocalDate,
    hour: Int,
    minute: Int,
    prefs: NotificationPreferences,
    zoneId: ZoneId,
  ): ZonedDateTime {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    if (!prefs.quietHoursEnabled) {
      return ZonedDateTime.of(date, LocalTime.of(safeHour, safeMinute), zoneId)
    }
    val start = prefs.quietStartHour.coerceIn(0, 23)
    val end = prefs.quietEndHour.coerceIn(0, 23)
    val inQuietHours = if (start < end) {
      safeHour in start until end
    } else if (start > end) {
      safeHour >= start || safeHour < end
    } else {
      false
    }

    return if (!inQuietHours) {
      ZonedDateTime.of(date, LocalTime.of(safeHour, safeMinute), zoneId)
    } else {
      val adjustedDate = if (start > end && safeHour >= start) date.plusDays(1) else date
      ZonedDateTime.of(adjustedDate, LocalTime.of(end, 0), zoneId)
    }
  }

  fun discreetDefaultBody(language: AppLanguage): String = when (language) {
    AppLanguage.EN -> "Your wellness reminder is ready."
    AppLanguage.BN -> "আপনার স্বাস্থ্য সম্পর্কিত একটি রিমাইন্ডার রয়েছে।"
  }

  private fun buildCopy(
    kind: ReminderKind,
    prefs: NotificationPreferences,
    language: AppLanguage,
    targetDate: LocalDate,
  ): Pair<String, String> {
    val customOverride = when (kind) {
      ReminderKind.SAFETY_ALARM_2_DAYS -> prefs.customSafetyMessage
      ReminderKind.UPCOMING_PERIOD -> prefs.customUpcomingMessage
      ReminderKind.EXPECTED_PERIOD -> prefs.customExpectedMessage
      ReminderKind.PERIOD_DELAY -> prefs.customDelayMessage
      ReminderKind.OVULATION -> prefs.customOvulationMessage
      ReminderKind.FERTILE_WINDOW -> prefs.customFertileMessage
      ReminderKind.CUSTOM -> ""
    }.trim()

    if (customOverride.isNotEmpty()) {
      return "HerCycle" to customOverride
    }

    if (prefs.discreetPrivacyMode) {
      return if (kind == ReminderKind.SAFETY_ALARM_2_DAYS) {
        if (language == AppLanguage.BN) {
          "HerCycle সেফটি অ্যালার্ম" to "আগামী ২ দিনের প্রস্তুতির জন্য প্রয়োজনীয় সামগ্রী সাথে রাখুন।"
        } else {
          "HerCycle Safety Alarm" to "Safety prep reminder: keep your essentials ready for the next 2 days."
        }
      } else {
        "HerCycle" to discreetDefaultBody(language)
      }
    }

    val formattedDate = LocaleFormatter.formatShortDate(targetDate, language)
    return when (kind) {
      ReminderKind.SAFETY_ALARM_2_DAYS -> if (language == AppLanguage.BN) {
        "HerCycle সেফটি অ্যালার্ম" to "সুরক্ষা সতর্কতা: আনুমানিক ২ দিন পর ($formattedDate) পিরিয়ড শুরু হতে পারে। প্রয়োজনীয় প্রস্তুতি রাখুন।"
      } else {
        "HerCycle Safety Alarm" to "Safety alert: your estimated period may begin in 2 days ($formattedDate). Keep essentials ready."
      }
      ReminderKind.UPCOMING_PERIOD -> if (language == AppLanguage.BN) {
        "HerCycle পিরিয়ড অ্যালার্ম" to "আপনার সম্ভাব্য পিরিয়ড কাল বা $formattedDate তারিখে শুরু হতে পারে (আনুমানিক)।"
      } else {
        "HerCycle Period Alarm" to "Reminder: your estimated period may begin around $formattedDate."
      }
      ReminderKind.EXPECTED_PERIOD -> if (language == AppLanguage.BN) {
        "HerCycle রিমাইন্ডার" to "আজ আপনার পিরিয়ড শুরুর সম্ভাব্য তারিখ ($formattedDate)।"
      } else {
        "HerCycle Reminder" to "Today ($formattedDate) is your estimated cycle start date."
      }
      ReminderKind.PERIOD_DELAY -> if (language == AppLanguage.BN) {
        "HerCycle রিমাইন্ডার" to "নতুন পিরিয়ড এখনো লগ করা হয়নি। প্রয়োজনে আপনার তথ্য আপডেট করুন।"
      } else {
        "HerCycle Reminder" to "No new period logged since $formattedDate. Tap to update your log."
      }
      ReminderKind.OVULATION -> if (language == AppLanguage.BN) {
        "HerCycle রিমাইন্ডার" to "আজ আপনার আনুমানিক ডিম্বস্ফোটন দিবস হতে পারে।"
      } else {
        "HerCycle Reminder" to "Today is near your estimated ovulation day."
      }
      ReminderKind.FERTILE_WINDOW -> if (language == AppLanguage.BN) {
        "HerCycle রিমাইন্ডার" to "আপনার আনুমানিক ফার্টাইল উইন্ডো আজ শুরু হচ্ছে।"
      } else {
        "HerCycle Reminder" to "Your estimated fertile window begins today."
      }
      ReminderKind.CUSTOM -> "HerCycle" to discreetDefaultBody(language)
    }
  }
}
