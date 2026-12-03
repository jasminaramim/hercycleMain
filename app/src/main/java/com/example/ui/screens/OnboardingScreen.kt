package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.ui.components.HerCycleDatePickerDialog
import com.example.ui.components.LanguageQuickPill
import com.example.ui.components.NumberStepperRow
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import java.time.LocalDate

@Composable
fun OnboardingScreen(
  onSelectLanguage: (AppLanguage) -> Unit,
  onComplete: (
    userName: String,
    lastPeriodStart: LocalDate?,
    lastPeriodEnd: LocalDate?,
    isLastPeriodOngoing: Boolean,
    avgPeriodDuration: Int,
    avgCycleLength: Int,
    irregular: Boolean,
    enableNotifs: Boolean,
  ) -> Unit,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current

  var step by remember { mutableIntStateOf(0) }
  var userName by remember { mutableStateOf("") }
  var lastPeriodDate by remember { mutableStateOf<LocalDate?>(null) }
  var lastPeriodEndDate by remember { mutableStateOf<LocalDate?>(null) }
  var isPeriodOngoing by remember { mutableStateOf(false) }
  var showStartDatePicker by remember { mutableStateOf(false) }
  var showEndDatePicker by remember { mutableStateOf(false) }
  var onboardingDateError by remember { mutableStateOf<String?>(null) }
  var periodDuration by remember { mutableIntStateOf(5) }
  var cycleLength by remember { mutableIntStateOf(28) }
  var isIrregular by remember { mutableStateOf(false) }
  var enableNotifs by remember { mutableStateOf(true) }

  val totalSteps = 7

  if (showStartDatePicker) {
    HerCycleDatePickerDialog(
      initialDate = lastPeriodDate ?: LocalDate.now().minusDays(10),
      onDateSelected = { pickedStart ->
        lastPeriodDate = pickedStart
        onboardingDateError = null
        if (!isPeriodOngoing) {
          val currentEnd = lastPeriodEndDate
          if (currentEnd != null && currentEnd.isBefore(pickedStart)) {
            lastPeriodEndDate = pickedStart
          } else if (currentEnd == null) {
            val suggestedEnd = pickedStart.plusDays((periodDuration - 1).toLong().coerceAtLeast(0L))
            if (!suggestedEnd.isAfter(LocalDate.now())) {
              lastPeriodEndDate = suggestedEnd
            } else {
              isPeriodOngoing = true
            }
          }
        }
        val activeEnd = lastPeriodEndDate
        if (!isPeriodOngoing && activeEnd != null && !activeEnd.isBefore(pickedStart)) {
          periodDuration = (java.time.temporal.ChronoUnit.DAYS.between(pickedStart, activeEnd).toInt() + 1).coerceIn(1, 15)
        }
        showStartDatePicker = false
      },
      onDismiss = { showStartDatePicker = false },
    )
  }

  if (showEndDatePicker) {
    HerCycleDatePickerDialog(
      initialDate = lastPeriodEndDate ?: (lastPeriodDate ?: LocalDate.now()),
      onDateSelected = { pickedEnd ->
        val start = lastPeriodDate
        if (start != null && pickedEnd.isBefore(start)) {
          onboardingDateError = strings.dateValidationError
        } else {
          lastPeriodEndDate = pickedEnd
          isPeriodOngoing = false
          onboardingDateError = null
          if (start != null) {
            periodDuration = (java.time.temporal.ChronoUnit.DAYS.between(start, pickedEnd).toInt() + 1).coerceIn(1, 15)
          }
        }
        showEndDatePicker = false
      },
      onDismiss = { showEndDatePicker = false },
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.background,
          ),
        ),
      )
      .safeDrawingPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp)
        .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        LanguageQuickPill(
          currentLanguage = language,
          onSelectLanguage = onSelectLanguage,
        )
        TextButton(
          onClick = {
            onComplete(
              userName,
              lastPeriodDate,
              lastPeriodEndDate,
              isPeriodOngoing,
              periodDuration,
              cycleLength,
              isIrregular,
              enableNotifs,
            )
          },
          modifier = Modifier.testTag("onboarding_skip_all"),
        ) {
          Text(strings.skip)
        }
      }

      Spacer(Modifier.height(10.dp))
      LinearProgressIndicator(
        progress = { (step + 1).toFloat() / totalSteps.toFloat() },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(50)),
      )

      Spacer(Modifier.height(20.dp))

      AnimatedContent(
        targetState = step,
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState()),
        label = "onboarding_step",
      ) { currentStep ->
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          when (currentStep) {
            0 -> {
              Image(
                painter = painterResource(id = R.drawable.img_onboarding_welcome_1796266579917),
                contentDescription = strings.onboardingWelcomeTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(220.dp)
                  .clip(RoundedCornerShape(28.dp)),
              )
              Spacer(Modifier.height(24.dp))
              Text(
                text = strings.onboardingWelcomeTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(10.dp))
              Text(
                text = strings.tagline,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(12.dp))
              Text(
                text = strings.onboardingWelcomeBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(18.dp))
              OutlinedTextField(
                value = userName,
                onValueChange = { if (it.length <= 40) userName = it },
                label = { Text(strings.editProfileName) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("onboarding_name_input"),
              )
            }
            1 -> {
              Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
              )
              Spacer(Modifier.height(20.dp))
              Text(
                text = strings.onboardingExplainTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(12.dp))
              Text(
                text = strings.onboardingExplainBody,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(20.dp))
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = strings.onboardingGuestNote,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.primary,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(18.dp).fillMaxWidth(),
                )
              }
            }
            2 -> {
              Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
              )
              Spacer(Modifier.height(16.dp))
              Text(
                text = strings.onboardingLastPeriodTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = strings.onboardingLastPeriodWhy,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(20.dp))
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Text(
                    text = strings.startDateLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedButton(
                    onClick = { showStartDatePicker = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(54.dp)
                      .testTag("onboarding_pick_date_button"),
                  ) {
                    Text(
                      text = lastPeriodDate?.let { LocaleFormatter.formatFullDate(it, language) }
                        ?: strings.selectDateLabel,
                    )
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = strings.ongoingPeriodLabel,
                      style = MaterialTheme.typography.bodyLarge,
                      modifier = Modifier.weight(1f),
                    )
                    Switch(
                      checked = isPeriodOngoing,
                      onCheckedChange = { checked ->
                        isPeriodOngoing = checked
                        if (checked) {
                          lastPeriodEndDate = null
                        }
                        onboardingDateError = null
                      },
                      modifier = Modifier.testTag("onboarding_ongoing_switch"),
                    )
                  }

                  Text(
                    text = strings.endDateLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedButton(
                    onClick = { if (!isPeriodOngoing) showEndDatePicker = true },
                    enabled = !isPeriodOngoing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(54.dp)
                      .testTag("onboarding_pick_end_date_button"),
                  ) {
                    Text(
                      text = when {
                        isPeriodOngoing -> strings.ongoingPeriodLabel
                        lastPeriodEndDate != null -> LocaleFormatter.formatFullDate(lastPeriodEndDate!!, language)
                        else -> strings.selectDateLabel
                      },
                    )
                  }

                  onboardingDateError?.let { err ->
                    Text(
                      text = err,
                      color = MaterialTheme.colorScheme.error,
                      style = MaterialTheme.typography.bodySmall,
                    )
                  }
                }
              }
              if (lastPeriodDate != null || lastPeriodEndDate != null) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                  onClick = {
                    lastPeriodDate = null
                    lastPeriodEndDate = null
                    isPeriodOngoing = false
                    onboardingDateError = null
                  },
                ) {
                  Text(strings.noDateSelected)
                }
              }
            }
            3 -> {
              Text(
                text = strings.onboardingPeriodDurTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = strings.onboardingPeriodDurWhy,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(24.dp))
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
              ) {
                NumberStepperRow(
                  label = strings.avgPeriodDurationLabel,
                  value = periodDuration,
                  unit = strings.daysUnit,
                  range = 2..12,
                  onValueChange = { periodDuration = it },
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
            4 -> {
              Text(
                text = strings.onboardingCycleLenTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = strings.onboardingCycleLenWhy,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(24.dp))
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
              ) {
                NumberStepperRow(
                  label = strings.avgCycleLengthLabel,
                  value = cycleLength,
                  unit = strings.daysUnit,
                  range = 18..50,
                  onValueChange = { cycleLength = it },
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
            5 -> {
              Text(
                text = strings.onboardingRegularityTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = strings.onboardingRegularityWhy,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(24.dp))
              listOf(false to strings.regularLabel, true to strings.irregularLabel).forEach { (value, label) ->
                val selected = isIrregular == value
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                      if (selected) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surface,
                    )
                    .border(
                      width = if (selected) 2.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                      shape = RoundedCornerShape(18.dp),
                    )
                    .clickable { isIrregular = value }
                    .padding(18.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(label, style = MaterialTheme.typography.titleMedium)
                  if (selected) {
                    Icon(
                      Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                }
              }
            }
            else -> {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
              )
              Spacer(Modifier.height(16.dp))
              Text(
                text = strings.onboardingNotifTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = strings.onboardingNotifWhy,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(24.dp))
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = strings.onboardingNotifToggle,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                  )
                  Switch(
                    checked = enableNotifs,
                    onCheckedChange = { enableNotifs = it },
                  )
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(16.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (step > 0) {
          OutlinedButton(
            onClick = { step-- },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .weight(1f)
              .height(52.dp),
          ) {
            Text(strings.back)
          }
        }
        Button(
          onClick = {
            if (step < totalSteps - 1) {
              step++
            } else {
              onComplete(
                userName,
                lastPeriodDate,
                lastPeriodEndDate,
                isPeriodOngoing,
                periodDuration,
                cycleLength,
                isIrregular,
                enableNotifs,
              )
            }
          },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .weight(1.5f)
            .height(52.dp)
            .testTag(if (step < totalSteps - 1) "onboarding_next_button" else "onboarding_finish_button"),
        ) {
          Text(if (step < totalSteps - 1) strings.next else strings.onboardingFinishButton)
        }
      }
    }
  }
}
