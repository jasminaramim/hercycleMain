package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.HerCycleDatabase
import com.example.core.model.AppLanguage
import com.example.core.model.CustomReminder
import com.example.core.model.DailyLog
import com.example.core.model.FlowIntensity
import com.example.core.model.MoodType
import com.example.core.model.PeriodRecord
import com.example.core.model.SymptomType
import com.example.core.preferences.SettingsRepository
import com.example.data.HerCycleRepository
import com.example.notifications.AlarmGateway
import com.example.notifications.ScheduledIdStore
import com.example.notifications.ScheduledReminderPlan
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import com.example.core.cycle.CycleCalculationEngine
import com.example.core.model.CyclePhase
import com.example.core.model.CycleSettings
import com.example.core.model.ThemeModePref
import com.example.notifications.SmartNotificationScheduler
import com.example.ui.components.CycleProgressRing
import com.example.ui.components.DashboardInsightsCard
import com.example.ui.components.DashboardWellnessTipsSection
import com.example.ui.components.DeveloperCreditFooter
import com.example.ui.components.ThemeQuickToggle
import com.example.ui.screens.LanguageSettingsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.HerCycleTheme
import com.example.ui.theme.HerDarkBg
import com.example.ui.theme.HerLightBg
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HerCycleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context
  private lateinit var tempDir: File

  private class FakeAlarmGateway : AlarmGateway {
    val scheduled = linkedMapOf<Int, ScheduledReminderPlan>()
    override fun schedule(plan: ScheduledReminderPlan) {
      scheduled[plan.id] = plan
    }

    override fun cancel(notificationId: Int) {
      scheduled.remove(notificationId)
    }
  }

  private class InMemoryIdStore : ScheduledIdStore {
    private var ids: Set<Int> = emptySet()
    override fun getScheduledIds(): Set<Int> = ids
    override fun saveScheduledIds(ids: Set<Int>) {
      this.ids = ids.toSet()
    }
  }

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    tempDir = File(context.cacheDir, "hercycle_test_${System.nanoTime()}").apply { mkdirs() }
  }

  @After
  fun tearDown() {
    tempDir.deleteRecursively()
  }

  // 8. Language switching without restarting application
  @Test
  fun `language switcher updates Compose tree immediately between English and Bangla without restart`() {
    var activeLanguage by mutableStateOf(AppLanguage.EN)

    composeTestRule.setContent {
      HerCycleTheme(language = activeLanguage) {
        LanguageSettingsScreen(
          onSelectLanguage = { activeLanguage = it },
          onBack = {},
        )
      }
    }

    // Initially English
    composeTestRule.onNodeWithText("Language").assertIsDisplayed()
    composeTestRule.onNodeWithText("English").assertIsDisplayed()

    // Tap Bangla option -> immediate live recomposition into Bangla
    composeTestRule.onNodeWithTag("language_option_bn").performClick()
    composeTestRule.waitForIdle()

    assertEquals(AppLanguage.BN, activeLanguage)
    composeTestRule.onNodeWithText("ভাষা / Language").assertIsDisplayed()
    composeTestRule.onNodeWithText("বাংলা").assertIsDisplayed()

    // Tap English option -> switches right back
    composeTestRule.onNodeWithTag("language_option_en").performClick()
    composeTestRule.waitForIdle()

    assertEquals(AppLanguage.EN, activeLanguage)
    composeTestRule.onNodeWithText("Language").assertIsDisplayed()
  }

  // 10. Persistence after restart (Room + DataStore + Repository notification sync)
  @Test
  fun `periods logs language and notification preferences persist across database and datastore restart`() = runBlocking {
    val dbFile = File(tempDir, "hercycle_persist.db")
    val dsFile = File(tempDir, "hercycle_persist.preferences_pb")
    val gateway = FakeAlarmGateway()
    val idStore = InMemoryIdStore()

    // --- Session 1: write data & preferences ---
    val scope1 = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val ds1 = PreferenceDataStoreFactory.create(scope = scope1) { dsFile }
    val db1 = Room.databaseBuilder(context, HerCycleDatabase::class.java, dbFile.absolutePath)
      .allowMainThreadQueries()
      .build()
    val settingsRepo1 = SettingsRepository(ds1)
    val repo1 = HerCycleRepository(
      db = db1,
      settingsRepo = settingsRepo1,
      notificationScheduler = SmartNotificationScheduler(gateway, idStore),
      cloudSyncRepo = null,
    )

    val futureLastPeriodStart = LocalDate.now().minusDays(10)
    val explicitLastPeriodEnd = futureLastPeriodStart.plusDays(5)
    repo1.completeOnboarding(
      userName = "Nadia",
      lastPeriodStart = futureLastPeriodStart,
      lastPeriodEnd = explicitLastPeriodEnd,
      isLastPeriodOngoing = false,
      averagePeriodDuration = 5,
      averageCycleLength = 28,
      irregularCycle = false,
      enableNotifications = true,
    )
    repo1.setLanguage(AppLanguage.BN)
    repo1.updateNotificationPreferences {
      it.copy(
        ovulationEnabled = true,
        reminderHour = 10,
        reminderMinute = 30,
        discreetPrivacyMode = true,
      )
    }
    repo1.saveDailyLog(
      DailyLog(
        id = "log_test_1",
        date = LocalDate.now(),
        flowIntensity = FlowIntensity.LIGHT,
        symptoms = listOf(SymptomType.CRAMPS, SymptomType.FATIGUE),
        mood = MoodType.CALM,
        painLevel = 3,
        energyLevel = 7,
        sleepHours = 8.0f,
        waterGlasses = 8,
        notes = "Hydrated well",
      ),
    )
    repo1.saveCustomReminder(
      CustomReminder(
        id = "custom_1",
        title = "Evening Tea",
        message = "Warm ginger tea",
        hour = 20,
        minute = 0,
      ),
    )

    // Verify notifications were scheduled in Bangla
    assertTrue(gateway.scheduled.values.any { it.body == "আপনার স্বাস্থ্য সম্পর্কিত একটি রিমাইন্ডার রয়েছে।" })

    db1.close()
    scope1.cancel()

    // --- Session 2: fresh DB and DataStore instances simulating app restart ---
    val scope2 = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val ds2 = PreferenceDataStoreFactory.create(scope = scope2) { dsFile }
    val db2 = Room.databaseBuilder(context, HerCycleDatabase::class.java, dbFile.absolutePath)
      .allowMainThreadQueries()
      .build()
    val settingsRepo2 = SettingsRepository(ds2)

    val restoredSettings = settingsRepo2.getCycleSettingsOnce()
    val restoredNotifPrefs = settingsRepo2.getNotificationPreferencesOnce()
    val restoredPeriods = db2.periodDao().getActivePeriodsOnce().map { it.toDomain() }
    val restoredLogs = db2.dailyLogDao().getActiveDailyLogsOnce().map { it.toDomain() }
    val restoredReminders = db2.customReminderDao().getRemindersOnce().map { it.toDomain() }

    assertEquals("Nadia", restoredSettings.userName)
    assertEquals(AppLanguage.BN, restoredSettings.language)
    assertTrue(restoredSettings.onboardingCompleted)
    assertTrue(restoredNotifPrefs.ovulationEnabled)
    assertEquals(10, restoredNotifPrefs.reminderHour)
    assertEquals(30, restoredNotifPrefs.reminderMinute)

    assertEquals(1, restoredPeriods.size)
    assertEquals(futureLastPeriodStart, restoredPeriods.first().startDate)
    assertEquals(explicitLastPeriodEnd, restoredPeriods.first().endDate)
    assertEquals(6, restoredSettings.averagePeriodDuration)

    assertEquals(1, restoredLogs.size)
    assertEquals(MoodType.CALM, restoredLogs.first().mood)
    assertEquals("Hydrated well", restoredLogs.first().notes)

    assertEquals(1, restoredReminders.size)
    assertNotNull(restoredReminders.firstOrNull { it.title == "Evening Tea" })

    db2.close()
    scope2.cancel()
  }

  @Test
  fun `onboarding step 2 provides both start date end date and ongoing controls`() {
    composeTestRule.setContent {
      HerCycleTheme(language = AppLanguage.EN) {
        OnboardingScreen(
          onSelectLanguage = {},
          onComplete = { _, _, _, _, _, _, _, _ -> },
        )
      }
    }

    // Advance from step 0 -> 1 -> 2
    composeTestRule.onNodeWithTag("onboarding_next_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("onboarding_next_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("onboarding_pick_date_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("onboarding_ongoing_switch").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("onboarding_pick_end_date_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `dark mode headings use pure white and developer credit footer is visible`() {
    var darkOnBackground: Color? = null
    composeTestRule.setContent {
      HerCycleTheme(themeMode = ThemeModePref.DARK, language = AppLanguage.EN) {
        darkOnBackground = MaterialTheme.colorScheme.onBackground
        DeveloperCreditFooter()
      }
    }

    composeTestRule.waitForIdle()
    assertEquals(Color.White, darkOnBackground)
    composeTestRule.onNodeWithTag("developer_credit_link").assertIsDisplayed()
    composeTestRule.onNodeWithText("Developed by Jasmin").assertIsDisplayed()
  }

  @Test
  fun `cycle progress ring renders accurate cycle day and running days in English and Bangla`() {
    val prediction = CycleCalculationEngine.analyze(
      records = listOf(
        PeriodRecord(
          id = "p_ring",
          startDate = LocalDate.of(2026, 11, 20),
          endDate = LocalDate.of(2026, 11, 24),
        ),
      ),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      referenceDate = LocalDate.of(2026, 12, 2),
    )
    var lang by mutableStateOf(AppLanguage.EN)

    composeTestRule.setContent {
      HerCycleTheme(language = lang) {
        CycleProgressRing(prediction = prediction)
      }
    }

    composeTestRule.onNodeWithText("Cycle Day 13").assertIsDisplayed()
    composeTestRule.onNodeWithText("13 of 28 days running").assertIsDisplayed()

    lang = AppLanguage.BN
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("সাইকেল দিন ১৩").assertIsDisplayed()
    composeTestRule.onNodeWithText("২৮ দিনের মধ্যে ১৩ দিন চলছে").assertIsDisplayed()
  }

  @Test
  fun `saving period record on yesterday supersedes shadow record on today and computes cycle day 2`() = runBlocking {
    val dbFile = File(tempDir, "hercycle_shadow_fix.db")
    val dsFile = File(tempDir, "hercycle_shadow_fix.preferences_pb")
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val ds = PreferenceDataStoreFactory.create(scope = scope) { dsFile }
    val db = Room.databaseBuilder(context, HerCycleDatabase::class.java, dbFile.absolutePath)
      .allowMainThreadQueries()
      .build()
    val settingsRepo = SettingsRepository(ds)
    val repo = HerCycleRepository(
      db = db,
      settingsRepo = settingsRepo,
      notificationScheduler = SmartNotificationScheduler(FakeAlarmGateway(), InMemoryIdStore()),
      cloudSyncRepo = null,
    )

    val today = LocalDate.of(2026, 12, 2)
    val yesterday = today.minusDays(1) // Dec 1

    // Step 1: User previously started/had a record on Dec 2 (Cycle Day 1)
    repo.startPeriodOn(today).getOrThrow()

    // Step 2: User sets actual start date as Dec 1 via a new PeriodRecord save
    repo.savePeriodRecord(
      PeriodRecord(
        id = "",
        startDate = yesterday,
        endDate = null,
        flowIntensity = FlowIntensity.MEDIUM,
      ),
    ).getOrThrow()

    val activePeriods = db.periodDao().getActivePeriodsOnce().map { it.toDomain() }
    assertEquals(1, activePeriods.size)
    assertEquals(yesterday, activePeriods.first().startDate)

    val prediction = CycleCalculationEngine.analyze(
      records = activePeriods,
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      referenceDate = today,
    )
    assertEquals(2, prediction.currentCycleDay)
    assertEquals(2, prediction.currentPeriodDay)

    db.close()
    scope.cancel()
  }

  @Test
  fun `quick theme toggle switches cleanly between White mode and Dark mode`() {
    var mode by mutableStateOf(ThemeModePref.LIGHT)
    var currentBg: Color? = null

    composeTestRule.setContent {
      HerCycleTheme(themeMode = mode, language = AppLanguage.EN) {
        currentBg = MaterialTheme.colorScheme.background
        ThemeQuickToggle(onToggleTheme = { mode = it })
      }
    }

    composeTestRule.waitForIdle()
    assertEquals(HerLightBg, currentBg)

    composeTestRule.onNodeWithTag("quick_theme_toggle").performClick()
    composeTestRule.waitForIdle()

    assertEquals(ThemeModePref.DARK, mode)
    assertEquals(HerDarkBg, currentBg)

    composeTestRule.onNodeWithTag("quick_theme_toggle").performClick()
    composeTestRule.waitForIdle()

    assertEquals(ThemeModePref.LIGHT, mode)
    assertEquals(HerLightBg, currentBg)
  }

  @Test
  fun `home insights card and curated wellness tips showcase render in English and Bangla`() {
    val prediction = CycleCalculationEngine.analyze(
      records = listOf(
        PeriodRecord(
          id = "p_home",
          startDate = LocalDate.of(2026, 12, 1),
          endDate = null,
        ),
      ),
      dailyLogs = emptyList(),
      settings = CycleSettings(averageCycleLength = 28),
      referenceDate = LocalDate.of(2026, 12, 2),
    )
    var lang by mutableStateOf(AppLanguage.EN)
    var insightsClicked = false

    composeTestRule.setContent {
      HerCycleTheme(themeMode = ThemeModePref.LIGHT, language = lang) {
        androidx.compose.foundation.layout.Column(
          modifier = androidx.compose.ui.Modifier.verticalScroll(rememberScrollState()),
        ) {
          DashboardInsightsCard(
            prediction = prediction,
            dailyLogs = emptyList(),
            onNavigateToInsights = { insightsClicked = true },
          )
          DashboardWellnessTipsSection(phase = CyclePhase.MENSTRUAL)
        }
      }
    }

    composeTestRule.onNodeWithTag("home_insights_card").assertIsDisplayed()
    composeTestRule.onNodeWithText("Cycle Insights").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_view_insights_button").performClick()
    assertTrue(insightsClicked)

    composeTestRule.onNodeWithTag("home_tips_section").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("Care & Wellness Tips").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_tip_card_0").performScrollTo().assertIsDisplayed()

    lang = AppLanguage.BN
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("সাইকেল ইনসাইটস").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithText("সুন্দর স্বাস্থ্য ও যত্নের টিপস").performScrollTo().assertIsDisplayed()
  }
}
