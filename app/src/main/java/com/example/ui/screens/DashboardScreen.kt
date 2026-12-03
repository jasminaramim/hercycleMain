package com.example.ui.screens

import androidx.compose.foundation.Image
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.l10n.AppStrings
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.core.model.ThemeModePref
import com.example.notifications.SmartNotificationScheduler
import com.example.ui.HerCycleUiState
import com.example.ui.components.CycleProgressRing
import com.example.ui.components.DashboardInsightsCard
import com.example.ui.components.DashboardWellnessTipsSection
import com.example.ui.components.DeveloperCreditFooter
import com.example.ui.components.EstimateTag
import com.example.ui.components.LanguageQuickPill
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.components.SafetyAlarmPreviewDialog
import com.example.ui.components.ThemeQuickToggle
import com.example.ui.theme.HerLavender
import com.example.ui.theme.HerOvulationPurple
import com.example.ui.theme.HerRose
import com.example.ui.theme.HerSoftPink
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsDarkTheme
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DashboardScreen(
  state: HerCycleUiState,
  onSelectLanguage: (AppLanguage) -> Unit,
  onToggleTheme: (ThemeModePref) -> Unit,
  onStartPeriodToday: () -> Unit,
  onEndPeriodToday: () -> Unit,
  onNavigateToLog: () -> Unit,
  onNavigateToPeriodLog: () -> Unit,
  onNavigateToInsights: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current
  val isDark = LocalIsDarkTheme.current
  val context = LocalContext.current
  val prediction = state.prediction
  val today = LocalDate.now()
  val todayLog = state.dailyLogs.firstOrNull { it.date == today }

  var showAlarmPreviewDialog by remember { mutableStateOf(false) }
  var hasNotifPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
      } else {
        true
      },
    )
  }
  val launchTestAlarm = {
    SmartNotificationScheduler.ensureNotificationChannel(context)
    SmartNotificationScheduler.triggerTestAlarm(
      context = context,
      language = language,
      discreetPrivacyMode = state.notificationPrefs.discreetPrivacyMode,
    )
    showAlarmPreviewDialog = true
  }
  val notifPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotifPermission = granted
    launchTestAlarm()
  }

  if (showAlarmPreviewDialog) {
    SafetyAlarmPreviewDialog(
      onDismiss = { showAlarmPreviewDialog = false },
    )
  }

  val hour = LocalTime.now().hour
  val timeAtmosphere = remember(hour, strings) { resolveTimeOfDayMood(hour, strings) }
  val displayGreeting = if (state.settings.userName.isNotBlank()) {
    "${timeAtmosphere.greeting}, ${state.settings.userName}"
  } else {
    timeAtmosphere.greeting
  }

  val rootBrush = if (isDark) {
    Brush.verticalGradient(
      listOf(
        MaterialTheme.colorScheme.background,
        MaterialTheme.colorScheme.background,
      ),
    )
  } else {
    Brush.verticalGradient(
      listOf(
        Color(0xFFFFD4E8),
        MaterialTheme.colorScheme.background,
        Color(0xFFFFE5F1),
      ),
    )
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(rootBrush),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header with sky badge, White/Dark theme toggle, language pill & greeting
      item {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
              shape = RoundedCornerShape(50),
              modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 8.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = timeAtmosphere.icon,
                  contentDescription = timeAtmosphere.skyBadge,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                  text = timeAtmosphere.skyBadge,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ThemeQuickToggle(onToggleTheme = onToggleTheme)
              LanguageQuickPill(
                currentLanguage = language,
                onSelectLanguage = onSelectLanguage,
              )
            }
          }
          Spacer(Modifier.height(10.dp))
          Text(
            text = displayGreeting,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = LocaleFormatter.formatFullDate(today, language),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Hero Cycle Progress Ring Card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(28.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(28.dp)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(
                  if (isDark) {
                    listOf(
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                      MaterialTheme.colorScheme.surface,
                    )
                  } else {
                    listOf(
                      Color(0xFFFFC8E2),
                      Color(0xFFFFE3F0),
                    )
                  },
                ),
              )
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            CycleProgressRing(prediction = prediction)
            val anchorStart = prediction.lastPeriodStart
            if (anchorStart != null) {
              Spacer(Modifier.height(8.dp))
              val anchorEnd = prediction.lastPeriodEnd
              val anchorLabel = if (anchorEnd != null) {
                if (language == AppLanguage.BN) {
                  "সর্বশেষ পিরিয়ড: ${LocaleFormatter.formatFullDate(anchorStart, language)} – ${LocaleFormatter.formatFullDate(anchorEnd, language)}"
                } else {
                  "Period: ${LocaleFormatter.formatFullDate(anchorStart, language)} – ${LocaleFormatter.formatFullDate(anchorEnd, language)}"
                }
              } else {
                if (language == AppLanguage.BN) {
                  "শুরু হয়েছে: ${LocaleFormatter.formatFullDate(anchorStart, language)} • চলমান"
                } else {
                  "Started: ${LocaleFormatter.formatFullDate(anchorStart, language)} • Ongoing"
                }
              }
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .clickable(onClick = onNavigateToPeriodLog),
              ) {
                Text(
                  text = anchorLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
              }
            }
            val daysLeft = prediction.daysUntilNextPeriod
            val safetyWindowActive = !prediction.isCurrentlyOnPeriod &&
              daysLeft != null &&
              daysLeft in 1..2 &&
              (state.notificationPrefs.safetyTwoDayAlarmEnabled || state.notificationPrefs.upcomingPeriodEnabled)
            if (safetyWindowActive) {
              Spacer(Modifier.height(8.dp))
              Surface(
                color = HerRose.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.border(1.dp, HerRose.copy(alpha = 0.35f), RoundedCornerShape(50)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = HerRose,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = strings.safetyPrepActiveHomeBanner,
                    style = MaterialTheme.typography.labelMedium,
                    color = HerRose,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
            Spacer(Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (prediction.activeOngoingPeriod != null) {
                Button(
                  onClick = onEndPeriodToday,
                  shape = RoundedCornerShape(16.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("dashboard_end_period_button"),
                ) {
                  Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = strings.endPeriodToday,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                  )
                }
              } else {
                Button(
                  onClick = onStartPeriodToday,
                  shape = RoundedCornerShape(16.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("dashboard_start_period_button"),
                ) {
                  Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = strings.startPeriodNow,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                  )
                }
              }
              FilledTonalButton(
                onClick = onNavigateToLog,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 52.dp)
                  .testTag("dashboard_quick_log_button"),
              ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                  text = strings.quickLogToday,
                  style = MaterialTheme.typography.labelLarge,
                  textAlign = TextAlign.Center,
                  maxLines = 2,
                )
              }
            }
            Spacer(Modifier.height(6.dp))
            TextButton(
              onClick = onNavigateToPeriodLog,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("dashboard_set_dates_button"),
            ) {
              Text(strings.dashboardSetPeriodDatesLabel)
            }
          }
        }
      }

      // Safety Alarm Schedule & Quick Verification Card
      item {
        val nextStart = prediction.nextExpectedPeriodStart
        val timeText = LocaleFormatter.formatTime(
          state.notificationPrefs.reminderHour,
          state.notificationPrefs.reminderMinute,
          language,
        )
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .testTag("home_safety_alarm_card"),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.horizontalGradient(
                  if (isDark) {
                    listOf(
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f),
                      MaterialTheme.colorScheme.surface,
                    )
                  } else {
                    listOf(
                      Color(0xFFFFCDE5),
                      Color(0xFFFFE4F1),
                    )
                  },
                ),
              )
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                  modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                  text = strings.homeAlarmStatusTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              OutlinedButton(
                onClick = {
                  if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    launchTestAlarm()
                  }
                },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("home_test_alarm_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = strings.testSafetyAlarmButton,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
            if (nextStart != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                if (state.notificationPrefs.safetyTwoDayAlarmEnabled) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                      Text(
                        text = strings.alarmDay2Short,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                      Text(
                        text = "${LocaleFormatter.formatShortDate(nextStart.minusDays(2), language)} • $timeText",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
                if (state.notificationPrefs.upcomingPeriodEnabled) {
                  Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                      Text(
                        text = strings.alarmDay1Short,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                      )
                      Text(
                        text = "${LocaleFormatter.formatShortDate(nextStart.minusDays(state.notificationPrefs.daysBeforePeriod.toLong()), language)} • $timeText",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                      )
                    }
                  }
                }
              }
            } else {
              Text(
                text = strings.safetyTwoDayAlarmDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Prediction Estimates Row
      if (prediction.hasRecords) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              PredictionStatCard(
                title = strings.predictedPeriodDateLabel,
                value = prediction.nextExpectedPeriodStart?.let {
                  LocaleFormatter.formatShortDate(it, language)
                } ?: "—",
                accent = HerRose,
                modifier = Modifier.weight(1f),
              )
              PredictionStatCard(
                title = strings.estimatedOvulationLabel,
                value = prediction.estimatedOvulationDate?.let {
                  LocaleFormatter.formatShortDate(it, language)
                } ?: "—",
                accent = HerOvulationPurple,
                modifier = Modifier.weight(1f),
              )
            }
            val fertileStart = prediction.fertileWindowStart
            val fertileEnd = prediction.fertileWindowEnd
            if (fertileStart != null && fertileEnd != null) {
              PredictionStatCard(
                title = strings.fertileWindowLabel,
                value = "${LocaleFormatter.formatShortDate(fertileStart, language)} – ${LocaleFormatter.formatShortDate(fertileEnd, language)}",
                accent = HerLavender,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }

      // Today's Summary
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
              }
              Spacer(Modifier.width(10.dp))
              Text(strings.todaysSummaryTitle, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            if (todayLog == null) {
              Text(
                text = strings.nothingLoggedToday,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              val symptomsText = if (todayLog.symptoms.isEmpty()) {
                "—"
              } else {
                todayLog.symptoms.joinToString(", ") { strings.symptomLabel(it) }
              }
              Text(
                text = "${strings.moodLabel}: ${strings.moodLabel(todayLog.mood)} • ${strings.waterIntakeLabel}: ${LocaleFormatter.formatNumber(todayLog.waterGlasses, language)} ${strings.glassesUnit}",
                style = MaterialTheme.typography.bodyMedium,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = "${strings.symptomsLabel}: $symptomsText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Cycle Insights Snapshot on Home
      item {
        DashboardInsightsCard(
          prediction = prediction,
          dailyLogs = state.dailyLogs,
          onNavigateToInsights = onNavigateToInsights,
        )
      }

      // Curated Wellness & Self-Care Tips Showcase
      item {
        DashboardWellnessTipsSection(phase = prediction.currentPhase)
      }

      item {
        MedicalDisclaimerBanner(text = strings.medicalDisclaimerShort)
      }

      item {
        DeveloperCreditFooter()
      }
    }
  }
}

data class TimeOfDayMood(
  val greeting: String,
  val skyBadge: String,
  val icon: ImageVector,
)

fun resolveTimeOfDayMood(hour: Int, strings: AppStrings): TimeOfDayMood = when (hour) {
  in 5..11 -> TimeOfDayMood(strings.greetingMorning, strings.skyMorningBadge, Icons.Rounded.WbSunny)
  in 12..16 -> TimeOfDayMood(strings.greetingAfternoon, strings.skyAfternoonBadge, Icons.Rounded.LightMode)
  in 17..20 -> TimeOfDayMood(strings.greetingEvening, strings.skyEveningBadge, Icons.Rounded.WbTwilight)
  else -> TimeOfDayMood(strings.greetingNight, strings.skyNightBadge, Icons.Rounded.NightsStay)
}

@Composable
private fun PredictionStatCard(
  title: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(20.dp),
    modifier = modifier
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.weight(1f),
        )
        EstimateTag()
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = accent,
      )
    }
  }
}
