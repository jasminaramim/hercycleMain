package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.l10n.LocaleFormatter
import com.example.ui.HerCycleUiState
import com.example.ui.components.MedicalDisclaimerBanner
import com.example.ui.theme.HerFertileLavender
import com.example.ui.theme.HerOvulationPurple
import com.example.ui.theme.HerPredictedPink
import com.example.ui.theme.HerRose
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

@Composable
fun CalendarScreen(
  state: HerCycleUiState,
  onAddPeriodForDate: (LocalDate) -> Unit,
  onLogDailyForDate: (LocalDate) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current
  val prediction = state.prediction

  var isWeeklyMode by remember { mutableStateOf(false) }
  var currentMonth by remember { mutableStateOf(YearMonth.now()) }
  var selectedDate by remember { mutableStateOf(LocalDate.now()) }

  val today = LocalDate.now()

  // Compute day classification sets
  val actualPeriodDays = remember(state.periods, prediction.computedAveragePeriodDuration) {
    buildSet {
      state.periods.forEach { p ->
        val end = p.endDate ?: p.startDate.plusDays((prediction.computedAveragePeriodDuration - 1).toLong().coerceAtLeast(0L))
        var cursor = p.startDate
        while (!cursor.isAfter(end)) {
          add(cursor)
          cursor = cursor.plusDays(1)
        }
      }
    }
  }

  val predictedPeriodDays = remember(prediction) {
    buildSet {
      val start = prediction.nextExpectedPeriodStart
      val end = prediction.nextExpectedPeriodEnd
      if (start != null && end != null) {
        var cursor: LocalDate = start
        while (!cursor.isAfter(end)) {
          add(cursor)
          cursor = cursor.plusDays(1)
        }
      }
    }
  }

  val fertileDays = remember(prediction) {
    buildSet {
      val start = prediction.fertileWindowStart
      val end = prediction.fertileWindowEnd
      if (start != null && end != null) {
        var cursor: LocalDate = start
        while (!cursor.isAfter(end)) {
          add(cursor)
          cursor = cursor.plusDays(1)
        }
      }
    }
  }

  val ovulationDay = prediction.estimatedOvulationDate
  val dailyLogDates = remember(state.dailyLogs) { state.dailyLogs.map { it.date }.toSet() }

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
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = strings.calendarTitle,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
          )
          SingleChoiceSegmentedButtonRow {
            SegmentedButton(
              selected = !isWeeklyMode,
              onClick = { isWeeklyMode = false },
              shape = SegmentedButtonDefaults.itemShape(0, 2),
            ) {
              Text(strings.monthlyView)
            }
            SegmentedButton(
              selected = isWeeklyMode,
              onClick = { isWeeklyMode = true },
              shape = SegmentedButtonDefaults.itemShape(1, 2),
            ) {
              Text(strings.weeklyView)
            }
          }
        }
      }

      // Calendar Card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(24.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  if (isWeeklyMode) {
                    selectedDate = selectedDate.minusWeeks(1)
                    currentMonth = YearMonth.from(selectedDate)
                  } else {
                    currentMonth = currentMonth.minusMonths(1)
                  }
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous")
              }
              Text(
                text = LocaleFormatter.formatMonthYear(currentMonth, language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              IconButton(
                onClick = {
                  if (isWeeklyMode) {
                    selectedDate = selectedDate.plusWeeks(1)
                    currentMonth = YearMonth.from(selectedDate)
                  } else {
                    currentMonth = currentMonth.plusMonths(1)
                  }
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next")
              }
            }

            Spacer(Modifier.height(8.dp))

            // Weekday Headers (Mon -> Sun)
            Row(modifier = Modifier.fillMaxWidth()) {
              DayOfWeek.entries.forEach { dow ->
                Text(
                  text = LocaleFormatter.formatWeekdayShort(dow, language),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.weight(1f),
                )
              }
            }

            Spacer(Modifier.height(8.dp))

            if (isWeeklyMode) {
              val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
              Row(modifier = Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                  val date = weekStart.plusDays(i.toLong())
                  CalendarDayCell(
                    date = date,
                    inCurrentMonth = true,
                    isToday = date == today,
                    isSelected = date == selectedDate,
                    isActualPeriod = date in actualPeriodDays,
                    isPredictedPeriod = date in predictedPeriodDays,
                    isFertile = date in fertileDays,
                    isOvulation = date == ovulationDay,
                    hasDailyLog = date in dailyLogDates,
                    onClick = { selectedDate = date },
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            } else {
              val firstOfMonth = currentMonth.atDay(1)
              val leadingBlanks = (firstOfMonth.dayOfWeek.value - 1)
              val daysInMonth = currentMonth.lengthOfMonth()
              val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (rowStart in 0 until totalCells step 7) {
                  Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                      val cellIndex = rowStart + col
                      val dayNumber = cellIndex - leadingBlanks + 1
                      if (dayNumber in 1..daysInMonth) {
                        val date = currentMonth.atDay(dayNumber)
                        CalendarDayCell(
                          date = date,
                          inCurrentMonth = true,
                          isToday = date == today,
                          isSelected = date == selectedDate,
                          isActualPeriod = date in actualPeriodDays,
                          isPredictedPeriod = date in predictedPeriodDays,
                          isFertile = date in fertileDays,
                          isOvulation = date == ovulationDay,
                          hasDailyLog = date in dailyLogDates,
                          onClick = { selectedDate = date },
                          modifier = Modifier.weight(1f),
                        )
                      } else {
                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                      }
                    }
                  }
                }
              }
            }

            Spacer(Modifier.height(14.dp))
            // Legend
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
              LegendChip(color = HerRose, label = strings.legendPeriod)
              LegendChip(color = HerPredictedPink, label = strings.legendPredicted)
              LegendChip(color = HerFertileLavender, label = strings.legendFertile, darkText = true)
              LegendChip(color = HerOvulationPurple, label = strings.legendOvulation)
            }
          }
        }
      }

      // Selected Date Detail Card
      item {
        val logForDate = state.dailyLogs.firstOrNull { it.date == selectedDate }
        val periodForDate = state.periods.firstOrNull { p ->
          val end = p.endDate ?: p.startDate.plusDays((prediction.computedAveragePeriodDuration - 1).toLong().coerceAtLeast(0L))
          !selectedDate.isBefore(p.startDate) && !selectedDate.isAfter(end)
        }
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = LocaleFormatter.formatFullDate(selectedDate, language),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
            when {
              periodForDate != null -> {
                Text(
                  text = "${strings.legendPeriod} • ${strings.flowIntensityLabel}: ${strings.flowLabel(periodForDate.flowIntensity)}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = HerRose,
                )
              }
              selectedDate == ovulationDay -> {
                Text(
                  text = "${strings.estimatedOvulationLabel} (${strings.estimateBadge})",
                  style = MaterialTheme.typography.bodyMedium,
                  color = HerOvulationPurple,
                )
              }
              selectedDate in fertileDays -> {
                Text(
                  text = "${strings.fertileWindowLabel} (${strings.estimateBadge})",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
              selectedDate in predictedPeriodDays -> {
                Text(
                  text = "${strings.predictedPeriodDateLabel} (${strings.estimateBadge})",
                  style = MaterialTheme.typography.bodyMedium,
                  color = HerRose,
                )
              }
              else -> {
                if (logForDate == null) {
                  Text(
                    text = strings.noActivityForDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
            if (logForDate != null) {
              Spacer(Modifier.height(6.dp))
              Text(
                text = "${strings.moodLabel}: ${strings.moodLabel(logForDate.mood)} • ${strings.painLevelLabel}: ${LocaleFormatter.formatNumber(logForDate.painLevel, language)}/10",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(14.dp))
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Button(
                onClick = { onAddPeriodForDate(selectedDate) },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 52.dp)
                  .testTag("calendar_add_period_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.addPeriodOnDate, textAlign = TextAlign.Center, maxLines = 2)
              }
              FilledTonalButton(
                onClick = { onLogDailyForDate(selectedDate) },
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 52.dp)
                  .testTag("calendar_log_daily_button"),
              ) {
                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.logSymptomsForDate, textAlign = TextAlign.Center, maxLines = 2)
              }
            }
          }
        }
      }

      item {
        MedicalDisclaimerBanner(text = strings.medicalDisclaimerShort)
      }
    }
  }
}

@Composable
private fun CalendarDayCell(
  date: LocalDate,
  inCurrentMonth: Boolean,
  isToday: Boolean,
  isSelected: Boolean,
  isActualPeriod: Boolean,
  isPredictedPeriod: Boolean,
  isFertile: Boolean,
  isOvulation: Boolean,
  hasDailyLog: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val language = LocalAppLanguage.current
  val bgColor = when {
    isActualPeriod -> HerRose
    isOvulation -> HerOvulationPurple
    isPredictedPeriod -> HerPredictedPink.copy(alpha = 0.55f)
    isFertile -> HerFertileLavender
    else -> Color.Transparent
  }
  val textColor = when {
    isActualPeriod || isOvulation -> Color.White
    isFertile -> Color(0xFF3E1866)
    isPredictedPeriod -> Color(0xFF6B1540)
    !inCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    else -> MaterialTheme.colorScheme.onSurface
  }

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .padding(2.dp)
      .clip(CircleShape)
      .background(bgColor)
      .then(
        if (isSelected) {
          Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
        } else if (isToday) {
          Modifier.border(1.dp, MaterialTheme.colorScheme.secondary, CircleShape)
        } else {
          Modifier
        },
      )
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = LocaleFormatter.formatNumber(date.dayOfMonth, language),
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
        color = textColor,
      )
      if (hasDailyLog) {
        Box(
          modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(if (isActualPeriod || isOvulation) Color.White else MaterialTheme.colorScheme.primary),
        )
      }
    }
  }
}

@Composable
private fun LegendChip(
  color: Color,
  label: String,
  darkText: Boolean = false,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(10.dp)
        .clip(CircleShape)
        .background(color)
        .then(if (darkText) Modifier.border(0.5.dp, Color(0xFF8B5CF6), CircleShape) else Modifier),
    )
    Spacer(Modifier.width(5.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
