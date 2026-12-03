package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.core.model.CyclePhase
import com.example.core.model.CyclePredictionSummary
import com.example.core.model.ThemeModePref
import com.example.ui.theme.HerDeepPurple
import com.example.ui.theme.HerLavender
import com.example.ui.theme.HerOvulationPurple
import com.example.ui.theme.HerRose
import com.example.ui.theme.HerSoftPink
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsDarkTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HerCycleDatePickerDialog(
  initialDate: LocalDate,
  onDateSelected: (LocalDate) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val initialMillis = initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
  val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
  DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = {
      TextButton(
        onClick = {
          val millis = pickerState.selectedDateMillis ?: initialMillis
          val selected = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
          onDateSelected(selected)
        },
        modifier = Modifier.testTag("date_picker_confirm_button"),
      ) {
        Text(strings.confirm)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel)
      }
    },
  ) {
    DatePicker(state = pickerState)
  }
}

@Composable
fun NumberStepperRow(
  label: String,
  value: Int,
  unit: String,
  range: IntRange,
  onValueChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val language = LocalAppLanguage.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
      FilledTonalIconButton(
        onClick = { if (value > range.first) onValueChange(value - 1) },
        enabled = value > range.first,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
      }
      Text(
        text = "${LocaleFormatter.formatNumber(value, language)} $unit",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 12.dp),
      )
      FilledTonalIconButton(
        onClick = { if (value < range.last) onValueChange(value + 1) },
        enabled = value < range.last,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
      }
    }
  }
}

@Composable
fun EstimateTag(modifier: Modifier = Modifier) {
  val strings = LocalAppStrings.current
  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer,
    shape = RoundedCornerShape(50),
    modifier = modifier,
  ) {
    Text(
      text = strings.estimateBadge,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun MedicalDisclaimerBanner(
  text: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Rounded.Info,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(10.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun CycleProgressRing(
  prediction: CyclePredictionSummary,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current

  val cycleLength = prediction.computedAverageCycleLength.coerceAtLeast(1)
  val currentDay = prediction.currentCycleDay
  val targetProgress = if (prediction.hasRecords && currentDay != null && currentDay > 0) {
    (currentDay.toFloat() / cycleLength.toFloat()).coerceIn(0f, 1f)
  } else {
    0.05f
  }
  val animatedProgress by animateFloatAsState(
    targetValue = targetProgress,
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
    label = "cycle_ring_progress",
  )

  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val periodColor = HerRose
  val fertileColor = HerLavender

  Box(
    modifier = modifier.size(258.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
      val strokeWidth = 18.dp.toPx()
      val diameter = size.minDimension
      val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
      val arcSize = Size(diameter, diameter)

      // Base track
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )

      // Period segment arc
      val periodSweep = (prediction.computedAveragePeriodDuration.toFloat() / cycleLength) * 360f
      drawArc(
        color = periodColor.copy(alpha = 0.25f),
        startAngle = -90f,
        sweepAngle = periodSweep.coerceIn(12f, 140f),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )

      // Fertile window arc (~days -19 to -13 before next period)
      val fertileStartRatio = ((cycleLength - 19).coerceAtLeast(1)).toFloat() / cycleLength
      val fertileSweep = (6f / cycleLength) * 360f
      drawArc(
        color = fertileColor.copy(alpha = 0.28f),
        startAngle = -90f + fertileStartRatio * 360f,
        sweepAngle = fertileSweep,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )

      // Progress gradient arc
      drawArc(
        brush = Brush.sweepGradient(
          colors = listOf(HerRose, HerLavender, HerDeepPurple, HerRose),
        ),
        startAngle = -90f,
        sweepAngle = animatedProgress * 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 32.dp),
    ) {
      if (!prediction.hasRecords) {
        Text(
          text = strings.noPeriodLoggedYet,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = strings.logFirstPeriodPrompt,
          style = MaterialTheme.typography.bodySmall,
          textAlign = TextAlign.Center,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        val phaseColor = when (prediction.currentPhase) {
          CyclePhase.MENSTRUAL -> HerRose
          CyclePhase.OVULATION -> HerOvulationPurple
          CyclePhase.FOLLICULAR -> HerLavender
          else -> MaterialTheme.colorScheme.primary
        }
        Surface(
          color = phaseColor.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
        ) {
          Text(
            text = strings.phaseLabel(prediction.currentPhase),
            style = MaterialTheme.typography.labelMedium,
            color = phaseColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Spacer(Modifier.height(6.dp))

        if (currentDay != null) {
          Text(
            text = "${strings.cycleDayLabel} ${LocaleFormatter.formatNumber(currentDay, language)}",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("cycle_day_heading"),
          )
          Spacer(Modifier.height(4.dp))

          val dayNumBn = LocaleFormatter.formatNumber(currentDay, language)
          val cycleLenBn = LocaleFormatter.formatNumber(cycleLength, language)
          val runningText = if (prediction.isCurrentlyOnPeriod && prediction.currentPeriodDay != null) {
            val pDayStr = LocaleFormatter.formatNumber(prediction.currentPeriodDay, language)
            if (language == AppLanguage.BN) {
              "${strings.onPeriodDayLabel} $pDayStr • $dayNumBn দিন চলছে"
            } else {
              "${strings.onPeriodDayLabel} $pDayStr • $currentDay ${if (currentDay == 1) "day" else "days"} running"
            }
          } else {
            if (language == AppLanguage.BN) {
              "$cycleLenBn দিনের মধ্যে $dayNumBn দিন চলছে"
            } else {
              "$currentDay of $cycleLength ${if (currentDay == 1) "day" else "days"} running"
            }
          }
          Text(
            text = runningText,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("cycle_running_status"),
          )
          Spacer(Modifier.height(2.dp))

          val daysUntil = prediction.daysUntilNextPeriod ?: 0
          val countdownLine = when {
            daysUntil > 0 -> {
              "${strings.nextPeriodInDays} ${LocaleFormatter.formatNumber(daysUntil, language)} ${strings.daysUnit}"
            }
            daysUntil == 0 -> strings.periodExpectedToday
            !prediction.isCurrentlyOnPeriod -> {
              "${strings.periodDelayedByDays} ${LocaleFormatter.formatNumber(prediction.delayDays, language)} ${strings.daysUnit}"
            }
            else -> ""
          }
          if (countdownLine.isNotEmpty()) {
            Text(
              text = countdownLine,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        } else {
          val start = prediction.lastPeriodStart
          val daysAhead = if (start != null) {
            java.time.temporal.ChronoUnit.DAYS.between(prediction.referenceDate, start).toInt().coerceAtLeast(1)
          } else {
            0
          }
          val aheadText = if (language == AppLanguage.BN) {
            "${LocaleFormatter.formatNumber(daysAhead, language)} দিন পর শুরু"
          } else {
            "Starts in $daysAhead ${if (daysAhead == 1) "day" else "days"}"
          }
          Text(
            text = aheadText,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("cycle_day_heading"),
          )
          if (start != null) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = LocaleFormatter.formatFullDate(start, language),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }
  }
}

@Composable
fun UkFlagIcon(modifier: Modifier = Modifier) {
  Canvas(
    modifier = modifier
      .size(width = 40.dp, height = 28.dp)
      .clip(RoundedCornerShape(6.dp))
      .border(0.5.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(6.dp)),
  ) {
    drawRect(Color(0xFF012169))
    // White diagonals
    drawLine(Color.White, Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = size.height * 0.2f)
    drawLine(Color.White, Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = size.height * 0.2f)
    // Red diagonals
    drawLine(Color(0xFFC8102E), Offset(0f, 0f), Offset(size.width, size.height), strokeWidth = size.height * 0.1f)
    drawLine(Color(0xFFC8102E), Offset(0f, size.height), Offset(size.width, 0f), strokeWidth = size.height * 0.1f)
    // White cross
    drawRect(Color.White, Offset(0f, size.height * 0.35f), Size(size.width, size.height * 0.3f))
    drawRect(Color.White, Offset(size.width * 0.4f, 0f), Size(size.width * 0.2f, size.height))
    // Red cross
    drawRect(Color(0xFFC8102E), Offset(0f, size.height * 0.41f), Size(size.width, size.height * 0.18f))
    drawRect(Color(0xFFC8102E), Offset(size.width * 0.44f, 0f), Size(size.width * 0.12f, size.height))
  }
}

@Composable
fun BangladeshFlagIcon(modifier: Modifier = Modifier) {
  Canvas(
    modifier = modifier
      .size(width = 40.dp, height = 28.dp)
      .clip(RoundedCornerShape(6.dp))
      .border(0.5.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(6.dp)),
  ) {
    drawRect(Color(0xFF006A4E))
    drawCircle(
      color = Color(0xFFF42A41),
      radius = size.minDimension * 0.32f,
      center = Offset(size.width * 0.45f, size.height * 0.5f),
    )
  }
}

@Composable
fun LanguageQuickPill(
  currentLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
      .padding(3.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    AppLanguage.entries.forEach { lang ->
      val selected = lang == currentLanguage
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
          .clickable { onSelectLanguage(lang) }
          .padding(horizontal = 10.dp, vertical = 6.dp)
          .testTag("quick_lang_${lang.code}"),
      ) {
        Text(
          text = if (lang == AppLanguage.EN) "EN" else "বাংলা",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun ThemeQuickToggle(
  onToggleTheme: (ThemeModePref) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = LocalIsDarkTheme.current
  val strings = LocalAppStrings.current
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(MaterialTheme.colorScheme.surfaceVariant)
      .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
      .clickable {
        onToggleTheme(if (isDark) ThemeModePref.LIGHT else ThemeModePref.DARK)
      }
      .minimumInteractiveComponentSize()
      .padding(4.dp)
      .testTag("quick_theme_toggle"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .width(50.dp)
        .clip(RoundedCornerShape(50))
        .background(if (!isDark) MaterialTheme.colorScheme.primary else Color.Transparent)
        .padding(vertical = 7.dp)
        .testTag("theme_pill_light"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.LightMode,
        contentDescription = if (!isDark) strings.toggleThemeDesc else null,
        tint = if (!isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
    Box(
      modifier = Modifier
        .width(50.dp)
        .clip(RoundedCornerShape(50))
        .background(if (isDark) MaterialTheme.colorScheme.primary else Color.Transparent)
        .padding(vertical = 7.dp)
        .testTag("theme_pill_dark"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.DarkMode,
        contentDescription = if (isDark) strings.toggleThemeDesc else null,
        tint = if (isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

const val DEVELOPER_PORTFOLIO_URL = "https://jasmin-v01.vercel.app/"

@Composable
fun DeveloperCreditFooter(
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val uriHandler = LocalUriHandler.current
  val context = LocalContext.current

  Box(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .clickable {
          val opened = runCatching { uriHandler.openUri(DEVELOPER_PORTFOLIO_URL) }.isSuccess
          if (!opened) {
            runCatching {
              context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DEVELOPER_PORTFOLIO_URL)))
            }
          }
        }
        .minimumInteractiveComponentSize()
        .padding(horizontal = 16.dp, vertical = 10.dp)
        .testTag("developer_credit_link"),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Text(
        text = strings.developedByJasmin,
        style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )
      Spacer(Modifier.width(6.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
        contentDescription = strings.developedByJasmin,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
fun SafetyAlarmPreviewDialog(
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val context = LocalContext.current

  DisposableEffect(Unit) {
    com.example.notifications.SmartNotificationScheduler.startAlarmPreview(context)
    onDispose {
      com.example.notifications.SmartNotificationScheduler.stopAlarmPreview()
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      manager?.cancel(com.example.notifications.NotificationIdRegistry.ID_SAFETY_2_DAYS)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Alarm,
        contentDescription = null,
        tint = HerRose,
        modifier = Modifier.size(36.dp),
      )
    },
    title = {
      Text(
        text = strings.safetyAlarmSectionTitle,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text = strings.alarmRingingPreviewDesc,
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        modifier = Modifier.testTag("stop_alarm_preview_button"),
      ) {
        Text(strings.stopAlarmLabel)
      }
    },
  )
}
