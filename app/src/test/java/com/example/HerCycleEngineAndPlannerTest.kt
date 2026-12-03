package com.example

import com.example.core.cycle.CycleCalculationEngine
import com.example.core.l10n.BanglaStrings
import com.example.core.l10n.EnglishStrings
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.core.model.CustomReminder
import com.example.core.model.CyclePhase
import com.example.core.model.CycleRegularity
import com.example.core.model.CycleSettings
import com.example.core.model.NotificationPreferences
import com.example.core.model.PeriodRecord
import com.example.notifications.AlarmGateway
import com.example.notifications.NotificationIdRegistry
import com.example.notifications.ReminderKind
import com.example.notifications.ReminderPlanner
import com.example.notifications.ScheduledIdStore
import com.example.notifications.ScheduledReminderPlan
import com.example.notifications.SmartNotificationScheduler
import com.example.ui.components.DEVELOPER_PORTFOLIO_URL
import com.example.ui.screens.resolveTimeOfDayMood
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

class HerCycleEngineAndPlannerTest {

  private class FakeAlarmGateway : AlarmGateway {
    val scheduled = linkedMapOf<Int, ScheduledReminderPlan>()
    val cancelledIds = mutableListOf<Int>()

    override fun schedule(plan: ScheduledReminderPlan) {
      scheduled[plan.id] = plan
    }

    override fun cancel(notificationId: Int) {
      scheduled.remove(notificationId)
      cancelledIds.add(notificationId)
    }
  }

  private class InMemoryIdStore : ScheduledIdStore {
    private var ids: Set<Int> = emptySet()
    override fun getScheduledIds(): Set<Int> = ids
    override fun saveScheduledIds(ids: Set<Int>) {
      this.ids = ids.toSet()
    }
  }

  // 1. Next period prediction
  @Test
  fun `next period prediction calculates Nov 10 plus 28 days equals Dec 8 dynamically`() {
    val records = listOf(
      PeriodRecord(
        id = "p1",
        startDate = LocalDate.of(2026, 11, 10),
        endDate = LocalDate.of(2026, 11, 14),
      ),
    )
    val settings = CycleSettings(averageCycleLength = 28, averagePeriodDuration = 5)
    val summary = CycleCalculationEngine.analyze(
      records = records,
      dailyLogs = emptyList(),
      settings = settings,
      referenceDate = LocalDate.of(2026, 11, 20),
    )

    assertEquals(LocalDate.of(2026, 12, 8), summary.nextExpectedPeriodStart)
    assertEquals(LocalDate.of(2026, 12, 12), summary.nextExpectedPeriodEnd)
    assertEquals(18, summary.daysUntilNextPeriod)
    assertEquals(LocalDate.of(2026, 11, 24), summary.estimatedOvulationDate)
    assertEquals(LocalDate.of(2026, 11, 19), summary.fertileWindowStart)
    assertEquals(LocalDate.of(2026, 11, 25), summary.fertileWindowEnd)
    assertFalse(summary.isPeriodDelayed)
  }

  // 2. Historical cycle calculation
  @Test
  fun `historical cycle calculation computes rolling average regularity and delay`() {
    val records = listOf(
      PeriodRecord(id = "p1", startDate = LocalDate.of(2026, 7, 1), endDate = LocalDate.of(2026, 7, 4)),
      PeriodRecord(id = "p2", startDate = LocalDate.of(2026, 7, 30), endDate = LocalDate.of(2026, 8, 3)), // 29d
      PeriodRecord(id = "p3", startDate = LocalDate.of(2026, 8, 28), endDate = LocalDate.of(2026, 9, 1)), // 29d
      PeriodRecord(id = "p4", startDate = LocalDate.of(2026, 9, 28), endDate = LocalDate.of(2026, 10, 2)), // 31d
    )
    val summary = CycleCalculationEngine.analyze(
      records = records,
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      referenceDate = LocalDate.of(2026, 10, 30), // 2 days past expected Oct 28
    )

    assertEquals(listOf(29, 29, 31), summary.historicalCycleLengths)
    assertEquals(30, summary.computedAverageCycleLength)
    assertEquals(29, summary.shortestCycleLength)
    assertEquals(31, summary.longestCycleLength)
    assertEquals(CycleRegularity.REGULAR, summary.regularity)
    assertEquals(LocalDate.of(2026, 10, 28), summary.nextExpectedPeriodStart)
    assertTrue(summary.isPeriodDelayed)
    assertEquals(2, summary.delayDays)
  }

  // 3. Leap years and month/year boundaries
  @Test
  fun `cycle prediction handles leap years Feb 29 non-leap Feb 28 and year rollover accurately`() {
    // Leap year 2024: Jan 31 + 29 days = Feb 29
    val leapRecords = listOf(
      PeriodRecord(id = "leap1", startDate = LocalDate.of(2024, 1, 31), endDate = LocalDate.of(2024, 2, 4)),
    )
    val leapSummary = CycleCalculationEngine.analyze(
      records = leapRecords,
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 29),
      referenceDate = LocalDate.of(2024, 2, 10),
    )
    assertEquals(LocalDate.of(2024, 2, 29), leapSummary.nextExpectedPeriodStart)

    // Non-leap year 2026: Jan 31 + 28 days = Feb 28
    val nonLeapRecords = listOf(
      PeriodRecord(id = "nonleap", startDate = LocalDate.of(2026, 1, 31), endDate = LocalDate.of(2026, 2, 4)),
    )
    val nonLeapSummary = CycleCalculationEngine.analyze(
      records = nonLeapRecords,
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      referenceDate = LocalDate.of(2026, 2, 10),
    )
    assertEquals(LocalDate.of(2026, 2, 28), nonLeapSummary.nextExpectedPeriodStart)

    // Year boundary: Dec 20, 2025 + 28 days = Jan 17, 2026
    val yearBoundaryRecords = listOf(
      PeriodRecord(id = "yb", startDate = LocalDate.of(2025, 12, 20), endDate = LocalDate.of(2025, 12, 24)),
    )
    val yearBoundarySummary = CycleCalculationEngine.analyze(
      records = yearBoundaryRecords,
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      referenceDate = LocalDate.of(2025, 12, 26),
    )
    assertEquals(LocalDate.of(2026, 1, 17), yearBoundarySummary.nextExpectedPeriodStart)
  }

  // 4. Notification scheduling, defaults, discreet copy, and quiet hours
  @Test
  fun `notification planner respects defaults discreet privacy and quiet hours`() {
    val zone = ZoneId.of("UTC")
    val now = ZonedDateTime.of(2026, 11, 15, 8, 0, 0, 0, zone)
    val summary = CycleCalculationEngine.analyze(
      records = listOf(PeriodRecord(id = "p1", startDate = LocalDate.of(2026, 11, 10), endDate = LocalDate.of(2026, 11, 14))),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      zoneId = zone,
      referenceDate = now.toLocalDate(),
    )

    // Default prefs: safety2Day=true, upcoming=true, expected=true, delay=false, ovulation=false, fertile=false
    val defaultPlans = ReminderPlanner.buildPlans(
      prediction = summary,
      prefs = NotificationPreferences(),
      customReminders = emptyList(),
      language = AppLanguage.EN,
      zoneId = zone,
      now = now,
    )
    assertEquals(3, defaultPlans.size)
    assertEquals(
      setOf(ReminderKind.SAFETY_ALARM_2_DAYS, ReminderKind.UPCOMING_PERIOD, ReminderKind.EXPECTED_PERIOD),
      defaultPlans.map { it.kind }.toSet(),
    )
    val safetyPlan = defaultPlans.first { it.kind == ReminderKind.SAFETY_ALARM_2_DAYS }
    val upcomingPlan = defaultPlans.first { it.kind == ReminderKind.UPCOMING_PERIOD }
    assertTrue(safetyPlan.isAlarm)
    assertTrue(upcomingPlan.isAlarm)
    assertEquals(
      LocalDate.of(2026, 12, 6),
      Instant.ofEpochMilli(safetyPlan.triggerAtEpochMs).atZone(zone).toLocalDate(),
    )
    assertEquals(
      LocalDate.of(2026, 12, 7),
      Instant.ofEpochMilli(upcomingPlan.triggerAtEpochMs).atZone(zone).toLocalDate(),
    )
    assertEquals("Your wellness reminder is ready.", upcomingPlan.body)

    // All enabled + quiet hours (23:00 should shift to next morning 07:00) + Bangla discreet text
    val fullPrefs = NotificationPreferences(
      safetyTwoDayAlarmEnabled = true,
      upcomingPeriodEnabled = true,
      expectedPeriodEnabled = true,
      delayReminderEnabled = true,
      ovulationEnabled = true,
      fertileWindowEnabled = true,
      reminderHour = 23,
      reminderMinute = 30,
      quietHoursEnabled = true,
      quietStartHour = 22,
      quietEndHour = 7,
      discreetPrivacyMode = true,
    )
    val custom = listOf(CustomReminder(id = "c1", title = "Hydrate", message = "Drink water", hour = 14, minute = 0))
    val allPlans = ReminderPlanner.buildPlans(
      prediction = summary,
      prefs = fullPrefs,
      customReminders = custom,
      language = AppLanguage.BN,
      zoneId = zone,
      now = now,
    )
    assertEquals(7, allPlans.size)
    val expectedPlan = allPlans.first { it.kind == ReminderKind.EXPECTED_PERIOD }
    assertEquals("আপনার স্বাস্থ্য সম্পর্কিত একটি রিমাইন্ডার রয়েছে।", expectedPlan.body)
    // Next expected Dec 8 at 23:30 shifts across overnight quiet hours to Dec 9 at 07:00 UTC
    val shiftedTime = Instant.ofEpochMilli(expectedPlan.triggerAtEpochMs).atZone(zone)
    assertEquals(LocalDate.of(2026, 12, 9), shiftedTime.toLocalDate())
    assertEquals(7, shiftedTime.hour)
  }

  // 5. Notification cancellation & starting new period cancels obsolete reminders
  @Test
  fun `scheduler cancels obsolete reminders when new period starts or preferences disabled`() {
    val gateway = FakeAlarmGateway()
    val idStore = InMemoryIdStore()
    val scheduler = SmartNotificationScheduler(gateway, idStore)
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)

    // Prior period ended 15 days ago -> next expected in 13 days (not currently on period)
    val prePeriodPrediction = CycleCalculationEngine.analyze(
      records = listOf(
        PeriodRecord(
          id = "p_old",
          startDate = today.minusDays(15),
          endDate = today.minusDays(11),
        ),
      ),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      zoneId = zone,
      referenceDate = today,
    )

    val prefs = NotificationPreferences(
      upcomingPeriodEnabled = true,
      expectedPeriodEnabled = true,
      delayReminderEnabled = true,
    )
    scheduler.rescheduleAll(prePeriodPrediction, prefs, emptyList(), AppLanguage.EN, zone)
    assertTrue(gateway.scheduled.containsKey(NotificationIdRegistry.ID_SAFETY_2_DAYS))
    assertTrue(gateway.scheduled.containsKey(NotificationIdRegistry.ID_UPCOMING_PERIOD))
    assertTrue(gateway.scheduled.containsKey(NotificationIdRegistry.ID_EXPECTED_PERIOD))
    assertTrue(gateway.scheduled.containsKey(NotificationIdRegistry.ID_PERIOD_DELAY))

    // User logs a brand new period starting today -> obsolete safety/upcoming/expected/delay cancelled
    val activePeriodPrediction = CycleCalculationEngine.analyze(
      records = listOf(
        PeriodRecord(id = "p_old", startDate = today.minusDays(15), endDate = today.minusDays(11)),
        PeriodRecord(id = "p_new", startDate = today, endDate = null),
      ),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      zoneId = zone,
      referenceDate = today,
    )
    assertTrue(activePeriodPrediction.isCurrentlyOnPeriod)
    scheduler.rescheduleAll(activePeriodPrediction, prefs, emptyList(), AppLanguage.EN, zone)
    assertNull(gateway.scheduled[NotificationIdRegistry.ID_SAFETY_2_DAYS])
    assertNull(gateway.scheduled[NotificationIdRegistry.ID_UPCOMING_PERIOD])
    assertNull(gateway.scheduled[NotificationIdRegistry.ID_EXPECTED_PERIOD])
    assertNull(gateway.scheduled[NotificationIdRegistry.ID_PERIOD_DELAY])

    // Explicit cancelAll clears any remaining alarms
    scheduler.cancelAll()
    assertTrue(gateway.scheduled.isEmpty())
  }

  // 6. Duplicate notification prevention
  @Test
  fun `repeated reschedule calls prevent duplicate notifications and preserve stable IDs`() {
    val gateway = FakeAlarmGateway()
    val idStore = InMemoryIdStore()
    val scheduler = SmartNotificationScheduler(gateway, idStore)
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)

    val prediction = CycleCalculationEngine.analyze(
      records = listOf(
        PeriodRecord(id = "p1", startDate = today.minusDays(12), endDate = today.minusDays(8)),
      ),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      zoneId = zone,
      referenceDate = today,
    )
    val custom = listOf(
      CustomReminder(id = "rem_daily_1", title = "Vitamins", message = "Take iron", hour = 10, minute = 0),
    )

    repeat(5) {
      scheduler.rescheduleAll(prediction, NotificationPreferences(), custom, AppLanguage.EN, zone)
    }

    // 4 unique notifications: 2-day safety alarm, 1-day upcoming alarm, expected, and 1 custom
    assertEquals(4, gateway.scheduled.size)
    assertEquals(4, idStore.getScheduledIds().size)
    assertTrue(gateway.scheduled.containsKey(NotificationIdRegistry.ID_SAFETY_2_DAYS))
    assertTrue(gateway.scheduled.containsKey(NotificationIdRegistry.ID_UPCOMING_PERIOD))
    assertTrue(gateway.scheduled.containsKey(NotificationIdRegistry.ID_EXPECTED_PERIOD))
    assertTrue(gateway.scheduled.containsKey(NotificationIdRegistry.customId("rem_daily_1")))
  }

  // 7. Timezone changes
  @Test
  fun `timezone changes shift trigger instant to match local wall clock in new zone`() {
    val dhakaZone = ZoneId.of("Asia/Dhaka") // UTC+6
    val laZone = ZoneId.of("America/Los_Angeles") // UTC-8 in December

    val summary = CycleCalculationEngine.analyze(
      records = listOf(PeriodRecord(id = "p1", startDate = LocalDate.of(2026, 11, 10), endDate = LocalDate.of(2026, 11, 14))),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      zoneId = dhakaZone,
      referenceDate = LocalDate.of(2026, 11, 20),
    )
    val prefs = NotificationPreferences(
      safetyTwoDayAlarmEnabled = false,
      upcomingPeriodEnabled = false,
      expectedPeriodEnabled = true,
    )

    val dhakaPlan = ReminderPlanner.buildPlans(
      prediction = summary,
      prefs = prefs,
      customReminders = emptyList(),
      language = AppLanguage.BN,
      zoneId = dhakaZone,
      now = ZonedDateTime.of(2026, 11, 20, 9, 0, 0, 0, dhakaZone),
    ).single()

    val laPlan = ReminderPlanner.buildPlans(
      prediction = summary,
      prefs = prefs,
      customReminders = emptyList(),
      language = AppLanguage.EN,
      zoneId = laZone,
      now = ZonedDateTime.of(2026, 11, 20, 9, 0, 0, 0, laZone),
    ).single()

    // Trigger epoch millis must differ by 14 hours (50,400,000 ms) between Dhaka and LA
    assertNotEquals(dhakaPlan.triggerAtEpochMs, laPlan.triggerAtEpochMs)
    assertEquals(14L * 3600L * 1000L, laPlan.triggerAtEpochMs - dhakaPlan.triggerAtEpochMs)

    // Both represent 09:00 AM on Dec 8, 2026 in their respective local timezones
    val dhakaWall = Instant.ofEpochMilli(dhakaPlan.triggerAtEpochMs).atZone(dhakaZone)
    val laWall = Instant.ofEpochMilli(laPlan.triggerAtEpochMs).atZone(laZone)
    assertEquals(LocalDate.of(2026, 12, 8), dhakaWall.toLocalDate())
    assertEquals(LocalDate.of(2026, 12, 8), laWall.toLocalDate())
    assertEquals(9, dhakaWall.hour)
    assertEquals(9, laWall.hour)
  }

  // 9. Bangla date & number formatting
  @Test
  fun `bangla and english date month weekday and number formatting matches spec`() {
    val dec8 = LocalDate.of(2026, 12, 8)
    assertEquals("December 8, 2026", LocaleFormatter.formatFullDate(dec8, AppLanguage.EN))
    assertEquals("৮ ডিসেম্বর ২০২৬", LocaleFormatter.formatFullDate(dec8, AppLanguage.BN))

    assertEquals("২৮", LocaleFormatter.formatNumber(28, AppLanguage.BN))
    assertEquals("28", LocaleFormatter.formatNumber(28, AppLanguage.EN))

    assertEquals("ডিসেম্বর ২০২৬", LocaleFormatter.formatMonthYear(YearMonth.of(2026, 12), AppLanguage.BN))
    assertEquals("রবি", LocaleFormatter.formatWeekdayShort(DayOfWeek.SUNDAY, AppLanguage.BN))
    assertEquals("সকাল ৯:০০", LocaleFormatter.formatTime(9, 0, AppLanguage.BN))
  }

  @Test
  fun `time of day greetings and sky badges cover morning afternoon evening and night in EN and BN`() {
    assertEquals("Good Morning", resolveTimeOfDayMood(8, EnglishStrings).greeting)
    assertEquals("Good Afternoon", resolveTimeOfDayMood(14, EnglishStrings).greeting)
    assertEquals("Good Evening", resolveTimeOfDayMood(18, EnglishStrings).greeting)
    assertEquals("Good Night", resolveTimeOfDayMood(22, EnglishStrings).greeting)
    assertEquals("Good Night", resolveTimeOfDayMood(2, EnglishStrings).greeting)

    assertEquals("শুভ সকাল", resolveTimeOfDayMood(7, BanglaStrings).greeting)
    assertEquals("শুভ দুপুর", resolveTimeOfDayMood(13, BanglaStrings).greeting)
    assertEquals("শুভ সন্ধ্যা", resolveTimeOfDayMood(19, BanglaStrings).greeting)
    assertEquals("শুভ রাত্রি", resolveTimeOfDayMood(23, BanglaStrings).greeting)

    assertEquals("https://jasmin-v01.vercel.app/", DEVELOPER_PORTFOLIO_URL)
  }

  @Test
  fun `cycle day and period day reflect exact start and end dates accurately`() {
    // Ongoing period started Nov 30 -> on Dec 2 it is Cycle Day 3, Period Day 3
    val ongoing = CycleCalculationEngine.analyze(
      records = listOf(PeriodRecord(id = "p1", startDate = LocalDate.of(2026, 11, 30), endDate = null)),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28, averagePeriodDuration = 5),
      referenceDate = LocalDate.of(2026, 12, 2),
    )
    assertEquals(3, ongoing.currentCycleDay)
    assertEquals(3, ongoing.currentPeriodDay)
    assertTrue(ongoing.isCurrentlyOnPeriod)
    assertEquals(CyclePhase.MENSTRUAL, ongoing.currentPhase)

    // Explicit short period Nov 28 - Nov 30 -> on Dec 2 it is Cycle Day 5 and already FOLLICULAR (not MENSTRUAL)
    val endedShort = CycleCalculationEngine.analyze(
      records = listOf(
        PeriodRecord(
          id = "p2",
          startDate = LocalDate.of(2026, 11, 28),
          endDate = LocalDate.of(2026, 11, 30),
        ),
      ),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28, averagePeriodDuration = 5),
      referenceDate = LocalDate.of(2026, 12, 2),
    )
    assertEquals(5, endedShort.currentCycleDay)
    assertNull(endedShort.currentPeriodDay)
    assertFalse(endedShort.isCurrentlyOnPeriod)
    assertEquals(CyclePhase.FOLLICULAR, endedShort.currentPhase)

    // Future record should keep currentCycleDay null (never Day 0)
    val futureOnly = CycleCalculationEngine.analyze(
      records = listOf(PeriodRecord(id = "p3", startDate = LocalDate.of(2026, 12, 10), endDate = null)),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      referenceDate = LocalDate.of(2026, 12, 2),
    )
    assertNull(futureOnly.currentCycleDay)
  }
}
