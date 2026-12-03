package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.DailyLog
import com.example.core.model.DischargeType
import com.example.core.model.FlowIntensity
import com.example.core.model.MoodType
import com.example.core.model.PeriodRecord
import com.example.core.model.SymptomType
import com.example.ui.HerCycleUiState
import com.example.ui.components.HerCycleDatePickerDialog
import com.example.ui.components.NumberStepperRow
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoggingScreen(
  state: HerCycleUiState,
  initialDate: LocalDate,
  initialTab: Int,
  onSavePeriod: (PeriodRecord) -> Unit,
  onDeletePeriod: (String) -> Unit,
  onSaveDailyLog: (DailyLog) -> Unit,
  modifier: Modifier = Modifier,
  initialEditPeriod: PeriodRecord? = null,
  logNavRequestId: Int = 0,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current

  var selectedTab by remember(initialTab, logNavRequestId) { mutableIntStateOf(initialTab) }

  // Period Record state
  var editingPeriodId by remember { mutableStateOf(initialEditPeriod?.id ?: "") }
  var startDate by remember(initialDate, logNavRequestId) {
    mutableStateOf(initialEditPeriod?.startDate ?: initialDate)
  }
  var endDate by remember(initialDate, logNavRequestId) {
    if (initialEditPeriod != null) {
      mutableStateOf(initialEditPeriod.endDate)
    } else {
      val defaultDur = (state.prediction.computedAveragePeriodDuration - 1).toLong().coerceAtLeast(0L)
      val guessed = initialDate.plusDays(defaultDur)
      mutableStateOf<LocalDate?>(if (guessed.isAfter(LocalDate.now())) null else guessed)
    }
  }
  var isOngoing by remember(initialDate, logNavRequestId) {
    if (initialEditPeriod != null) {
      mutableStateOf(initialEditPeriod.endDate == null)
    } else {
      val defaultDur = (state.prediction.computedAveragePeriodDuration - 1).toLong().coerceAtLeast(0L)
      mutableStateOf(initialDate.plusDays(defaultDur).isAfter(LocalDate.now()))
    }
  }
  var hasCustomEndDate by remember(initialDate, logNavRequestId) {
    mutableStateOf(initialEditPeriod != null)
  }
  var periodFlow by remember { mutableStateOf(initialEditPeriod?.flowIntensity ?: FlowIntensity.MEDIUM) }
  var periodPain by remember { mutableIntStateOf(initialEditPeriod?.painLevel ?: 2) }
  var periodMood by remember { mutableStateOf(initialEditPeriod?.mood ?: MoodType.CALM) }
  var periodSymptoms by remember { mutableStateOf(initialEditPeriod?.symptoms?.toSet() ?: emptySet()) }
  var periodNotes by remember { mutableStateOf(initialEditPeriod?.notes ?: "") }
  var periodValidationError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(logNavRequestId, initialEditPeriod?.id) {
    if (initialEditPeriod != null) {
      editingPeriodId = initialEditPeriod.id
      startDate = initialEditPeriod.startDate
      endDate = initialEditPeriod.endDate
      isOngoing = initialEditPeriod.endDate == null
      hasCustomEndDate = true
      periodFlow = initialEditPeriod.flowIntensity
      periodPain = initialEditPeriod.painLevel
      periodMood = initialEditPeriod.mood
      periodSymptoms = initialEditPeriod.symptoms.toSet()
      periodNotes = initialEditPeriod.notes
      periodValidationError = null
    } else {
      editingPeriodId = ""
    }
  }

  var pickStartDate by remember { mutableStateOf(false) }
  var pickEndDate by remember { mutableStateOf(false) }

  // Daily Journal state
  var journalDate by remember(initialDate) { mutableStateOf(initialDate) }
  var pickJournalDate by remember { mutableStateOf(false) }
  var dailyFlow by remember { mutableStateOf(FlowIntensity.NONE) }
  var dailySymptoms by remember { mutableStateOf(setOf<SymptomType>()) }
  var dailyMood by remember { mutableStateOf(MoodType.CALM) }
  var dailyPain by remember { mutableIntStateOf(0) }
  var dailyEnergy by remember { mutableIntStateOf(6) }
  var sleepHours by remember { mutableFloatStateOf(7.5f) }
  var waterGlasses by remember { mutableIntStateOf(6) }
  var discharge by remember { mutableStateOf(DischargeType.NONE) }
  var dailyNotes by remember { mutableStateOf("") }

  LaunchedEffect(journalDate, state.dailyLogs) {
    val existing = state.dailyLogs.firstOrNull { it.date == journalDate }
    if (existing != null) {
      dailyFlow = existing.flowIntensity
      dailySymptoms = existing.symptoms.toSet()
      dailyMood = existing.mood
      dailyPain = existing.painLevel
      dailyEnergy = existing.energyLevel
      sleepHours = existing.sleepHours
      waterGlasses = existing.waterGlasses
      discharge = existing.discharge
      dailyNotes = existing.notes
    }
  }

  if (pickStartDate) {
    HerCycleDatePickerDialog(
      initialDate = startDate,
      onDateSelected = { pickedStart ->
        startDate = pickedStart
        if (!hasCustomEndDate && editingPeriodId.isBlank()) {
          val defaultDur = (state.prediction.computedAveragePeriodDuration - 1).toLong().coerceAtLeast(0L)
          val guessed = pickedStart.plusDays(defaultDur)
          if (guessed.isAfter(LocalDate.now())) {
            isOngoing = true
            endDate = null
          } else {
            isOngoing = false
            endDate = guessed
          }
        } else if (!isOngoing && endDate != null && endDate!!.isBefore(pickedStart)) {
          endDate = pickedStart
        }
        periodValidationError = null
        pickStartDate = false
      },
      onDismiss = { pickStartDate = false },
    )
  }

  if (pickEndDate) {
    HerCycleDatePickerDialog(
      initialDate = endDate ?: startDate,
      onDateSelected = {
        endDate = it
        hasCustomEndDate = true
        isOngoing = false
        periodValidationError = null
        pickEndDate = false
      },
      onDismiss = { pickEndDate = false },
    )
  }

  if (pickJournalDate) {
    HerCycleDatePickerDialog(
      initialDate = journalDate,
      onDateSelected = {
        journalDate = it
        pickJournalDate = false
      },
      onDismiss = { pickJournalDate = false },
    )
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 600.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Text(
          text = strings.logScreenTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
          fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            shape = SegmentedButtonDefaults.itemShape(0, 2),
          ) {
            Text(strings.tabPeriodLog)
          }
          SegmentedButton(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            shape = SegmentedButtonDefaults.itemShape(1, 2),
          ) {
            Text(strings.tabDailyJournal)
          }
        }
      }

      if (selectedTab == 0) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                  onClick = { pickStartDate = true },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).height(58.dp).testTag("period_start_date_btn"),
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.startDateLabel, style = MaterialTheme.typography.labelSmall)
                    Text(
                      LocaleFormatter.formatFullDate(startDate, language),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                    )
                  }
                }
                OutlinedButton(
                  onClick = { if (!isOngoing) pickEndDate = true },
                  enabled = !isOngoing,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).height(58.dp).testTag("period_end_date_btn"),
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(strings.endDateLabel, style = MaterialTheme.typography.labelSmall)
                    Text(
                      if (isOngoing) "—" else endDate?.let { LocaleFormatter.formatFullDate(it, language) } ?: "—",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                    )
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(strings.ongoingPeriodLabel, style = MaterialTheme.typography.bodyLarge)
                Switch(
                  checked = isOngoing,
                  onCheckedChange = {
                    isOngoing = it
                    periodValidationError = null
                  },
                )
              }

              periodValidationError?.let { err ->
                Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
              }

              Text(strings.flowIntensityLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                  FlowIntensity.LIGHT,
                  FlowIntensity.MEDIUM,
                  FlowIntensity.HEAVY,
                  FlowIntensity.VERY_HEAVY,
                ).forEach { flow ->
                  FilterChip(
                    selected = periodFlow == flow,
                    onClick = { periodFlow = flow },
                    label = { Text(strings.flowLabel(flow)) },
                  )
                }
              }

              Text(
                text = "${strings.painLevelLabel}: ${LocaleFormatter.formatNumber(periodPain, language)} / 10",
                style = MaterialTheme.typography.titleMedium,
              )
              Slider(
                value = periodPain.toFloat(),
                onValueChange = { periodPain = it.roundToInt() },
                valueRange = 0f..10f,
                steps = 9,
              )

              Text(strings.symptomsLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SymptomType.entries.forEach { symptom ->
                  FilterChip(
                    selected = symptom in periodSymptoms,
                    onClick = {
                      periodSymptoms = if (symptom in periodSymptoms) periodSymptoms - symptom else periodSymptoms + symptom
                    },
                    label = { Text(strings.symptomLabel(symptom)) },
                  )
                }
              }

              Text(strings.moodLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoodType.entries.filter { it != MoodType.NONE }.forEach { mood ->
                  FilterChip(
                    selected = periodMood == mood,
                    onClick = { periodMood = mood },
                    label = { Text(strings.moodLabel(mood)) },
                  )
                }
              }

              OutlinedTextField(
                value = periodNotes,
                onValueChange = { if (it.length <= 500) periodNotes = it },
                label = { Text(strings.notesLabel) },
                placeholder = { Text(strings.notesPlaceholder) },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              )

              Button(
                onClick = {
                  val resolvedEnd = if (isOngoing) null else endDate
                  if (resolvedEnd != null && resolvedEnd.isBefore(startDate)) {
                    periodValidationError = strings.dateValidationError
                    return@Button
                  }
                  onSavePeriod(
                    PeriodRecord(
                      id = editingPeriodId,
                      startDate = startDate,
                      endDate = resolvedEnd,
                      flowIntensity = periodFlow,
                      painLevel = periodPain,
                      symptoms = periodSymptoms.toList(),
                      mood = periodMood,
                      notes = periodNotes.trim(),
                    ),
                  )
                  editingPeriodId = ""
                  periodNotes = ""
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("save_period_button"),
              ) {
                Text(strings.savePeriodRecord)
              }
            }
          }
        }

        // Period History
        item {
          Text(
            text = strings.periodHistoryTitle,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
          )
        }

        if (state.periods.isEmpty()) {
          item {
            Text(
              text = strings.emptyHistoryMessage,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          items(state.periods.reversed(), key = { it.id }) { record ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  val endStr = record.endDate?.let { LocaleFormatter.formatFullDate(it, language) }
                    ?: strings.ongoingPeriodLabel
                  Text(
                    text = "${LocaleFormatter.formatFullDate(record.startDate, language)} – $endStr",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${strings.flowLabel(record.flowIntensity)} • ${strings.painLevelLabel}: ${LocaleFormatter.formatNumber(record.painLevel, language)}/10",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row {
                  IconButton(
                    onClick = {
                      editingPeriodId = record.id
                      startDate = record.startDate
                      endDate = record.endDate
                      isOngoing = record.endDate == null
                      hasCustomEndDate = true
                      periodFlow = record.flowIntensity
                      periodPain = record.painLevel
                      periodMood = record.mood
                      periodSymptoms = record.symptoms.toSet()
                      periodNotes = record.notes
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                  }
                  IconButton(
                    onClick = { onDeletePeriod(record.id) },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                  }
                }
              }
            }
          }
        }
      } else {
        // Daily Health Journal
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              OutlinedButton(
                onClick = { pickJournalDate = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp),
              ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(LocaleFormatter.formatFullDate(journalDate, language))
              }

              Text(strings.flowIntensityLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowIntensity.entries.forEach { flow ->
                  FilterChip(
                    selected = dailyFlow == flow,
                    onClick = { dailyFlow = flow },
                    label = { Text(strings.flowLabel(flow)) },
                  )
                }
              }

              Text(strings.symptomsLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SymptomType.entries.forEach { symptom ->
                  FilterChip(
                    selected = symptom in dailySymptoms,
                    onClick = {
                      dailySymptoms = if (symptom in dailySymptoms) dailySymptoms - symptom else dailySymptoms + symptom
                    },
                    label = { Text(strings.symptomLabel(symptom)) },
                  )
                }
              }

              Text(strings.moodLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoodType.entries.filter { it != MoodType.NONE }.forEach { mood ->
                  FilterChip(
                    selected = dailyMood == mood,
                    onClick = { dailyMood = mood },
                    label = { Text(strings.moodLabel(mood)) },
                  )
                }
              }

              Text(
                text = "${strings.painLevelLabel}: ${LocaleFormatter.formatNumber(dailyPain, language)} / 10",
                style = MaterialTheme.typography.titleMedium,
              )
              Slider(
                value = dailyPain.toFloat(),
                onValueChange = { dailyPain = it.roundToInt() },
                valueRange = 0f..10f,
                steps = 9,
              )

              Text(
                text = "${strings.energyLevelLabel}: ${LocaleFormatter.formatNumber(dailyEnergy, language)} / 10",
                style = MaterialTheme.typography.titleMedium,
              )
              Slider(
                value = dailyEnergy.toFloat(),
                onValueChange = { dailyEnergy = it.roundToInt() },
                valueRange = 0f..10f,
                steps = 9,
              )

              Text(
                text = "${strings.sleepHoursLabel}: ${LocaleFormatter.formatDecimal(sleepHours, language)} ${strings.hoursUnit}",
                style = MaterialTheme.typography.titleMedium,
              )
              Slider(
                value = sleepHours,
                onValueChange = { sleepHours = (it * 2).roundToInt() / 2f },
                valueRange = 0f..14f,
              )

              NumberStepperRow(
                label = strings.waterIntakeLabel,
                value = waterGlasses,
                unit = strings.glassesUnit,
                range = 0..20,
                onValueChange = { waterGlasses = it },
              )

              Text(strings.dischargeLabel, style = MaterialTheme.typography.titleMedium)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DischargeType.entries.forEach { d ->
                  FilterChip(
                    selected = discharge == d,
                    onClick = { discharge = d },
                    label = { Text(strings.dischargeLabel(d)) },
                  )
                }
              }

              OutlinedTextField(
                value = dailyNotes,
                onValueChange = { if (it.length <= 500) dailyNotes = it },
                label = { Text(strings.notesLabel) },
                placeholder = { Text(strings.notesPlaceholder) },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              )

              Button(
                onClick = {
                  onSaveDailyLog(
                    DailyLog(
                      id = "log_$journalDate",
                      date = journalDate,
                      flowIntensity = dailyFlow,
                      symptoms = dailySymptoms.toList(),
                      mood = dailyMood,
                      painLevel = dailyPain,
                      energyLevel = dailyEnergy,
                      sleepHours = sleepHours,
                      waterGlasses = waterGlasses,
                      discharge = discharge,
                      notes = dailyNotes.trim(),
                    ),
                  )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(52.dp)
                  .testTag("save_daily_log_button"),
              ) {
                Text(strings.saveDailyLog)
              }
            }
          }
        }
      }
    }
  }
}
