package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.CustomReminder
import com.example.core.model.NotificationPreferences
import com.example.notifications.SmartNotificationScheduler
import com.example.ui.HerCycleUiState
import com.example.ui.components.NumberStepperRow
import com.example.ui.components.SafetyAlarmPreviewDialog
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSettingsScreen(
  state: HerCycleUiState,
  onUpdatePrefs: ((NotificationPreferences) -> NotificationPreferences) -> Unit,
  onSaveCustomReminder: (CustomReminder) -> Unit,
  onDeleteCustomReminder: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current
  val context = LocalContext.current
  val prefs = state.notificationPrefs

  var hasPermission by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
      } else {
        true
      },
    )
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasPermission = granted
  }

  var showAddCustomDialog by remember { mutableStateOf(false) }

  if (showAddCustomDialog) {
    AddCustomReminderDialog(
      onDismiss = { showAddCustomDialog = false },
      onConfirm = { title, body, hour, minute ->
        onSaveCustomReminder(
          CustomReminder(
            id = "",
            title = title,
            message = body,
            hour = hour,
            minute = minute,
            enabled = true,
            repeatDaily = true,
          ),
        )
        showAddCustomDialog = false
      },
    )
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(
            strings.notificationsTitle,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
          )
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
          titleContentColor = MaterialTheme.colorScheme.onBackground,
          navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
        ),
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
              shape = RoundedCornerShape(18.dp),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = strings.notificationPermissionPrompt,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.weight(1f).padding(end = 10.dp),
                )
                Button(
                  onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                  modifier = Modifier.testTag("grant_notif_permission_button"),
                ) {
                  Text(strings.grantPermission)
                }
              }
            }
          }
        }

        // Safety Period Alarms Card (2 days & 1 day before period)
        item {
          var testFeedback by remember { mutableStateOf<String?>(null) }
          var showAlarmPreview by remember { mutableStateOf(false) }
          if (showAlarmPreview) {
            SafetyAlarmPreviewDialog(onDismiss = { showAlarmPreview = false })
          }
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(
                  text = strings.safetyAlarmSectionTitle,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(strings.safetyTwoDayAlarmTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                      strings.safetyTwoDayAlarmDesc,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Switch(
                    checked = prefs.safetyTwoDayAlarmEnabled,
                    onCheckedChange = { v -> onUpdatePrefs { it.copy(safetyTwoDayAlarmEnabled = v) } },
                    modifier = Modifier.testTag("safety_two_day_alarm_switch"),
                  )
                }
                if (prefs.safetyTwoDayAlarmEnabled) {
                  OutlinedTextField(
                    value = prefs.customSafetyMessage,
                    onValueChange = { msg -> onUpdatePrefs { it.copy(customSafetyMessage = msg.take(160)) } },
                    placeholder = { Text(strings.customMessageHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                  Text(strings.alarmRingToggleTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                  Text(
                    strings.alarmRingToggleDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = prefs.alarmRingEnabled,
                  onCheckedChange = { v -> onUpdatePrefs { it.copy(alarmRingEnabled = v) } },
                  modifier = Modifier.testTag("alarm_ring_switch"),
                )
              }
              FilledTonalButton(
                onClick = {
                  if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  } else {
                    SmartNotificationScheduler.ensureNotificationChannel(context)
                    SmartNotificationScheduler.triggerTestAlarm(
                      context = context,
                      language = language,
                      discreetPrivacyMode = prefs.discreetPrivacyMode,
                    )
                    showAlarmPreview = true
                    testFeedback = strings.testSafetyAlarmTriggered
                  }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("test_safety_alarm_button"),
              ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.testSafetyAlarmButton)
              }
              testFeedback?.let { msg ->
                Text(
                  text = msg,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }

        // Privacy Mode Card
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(strings.discreetPrivacyTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                  strings.discreetPrivacyDesc,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = prefs.discreetPrivacyMode,
                onCheckedChange = { enabled -> onUpdatePrefs { it.copy(discreetPrivacyMode = enabled) } },
                modifier = Modifier.testTag("discreet_privacy_switch"),
              )
            }
          }
        }

        // Time, Days Before, Delay Days, Quiet Hours
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Rounded.AccessTime, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                  Spacer(Modifier.width(8.dp))
                  Text(strings.reminderTimeLabel, style = MaterialTheme.typography.bodyLarge)
                }
                OutlinedButton(
                  onClick = {
                    TimePickerDialog(
                      context,
                      { _, h, m -> onUpdatePrefs { it.copy(reminderHour = h, reminderMinute = m) } },
                      prefs.reminderHour,
                      prefs.reminderMinute,
                      false,
                    ).show()
                  },
                ) {
                  Text(LocaleFormatter.formatTime(prefs.reminderHour, prefs.reminderMinute, language))
                }
              }

              NumberStepperRow(
                label = strings.daysBeforePeriodLabel,
                value = prefs.daysBeforePeriod,
                unit = strings.daysUnit,
                range = 1..7,
                onValueChange = { days -> onUpdatePrefs { it.copy(daysBeforePeriod = days) } },
              )

              NumberStepperRow(
                label = strings.delayDaysAfterLabel,
                value = prefs.delayReminderDaysAfter,
                unit = strings.daysUnit,
                range = 1..7,
                onValueChange = { days -> onUpdatePrefs { it.copy(delayReminderDaysAfter = days) } },
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(strings.quietHoursLabel, style = MaterialTheme.typography.bodyLarge)
                  Text(
                    "${strings.quietHoursWindowLabel}: ${LocaleFormatter.formatTime(prefs.quietStartHour, 0, language)} – ${LocaleFormatter.formatTime(prefs.quietEndHour, 0, language)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = prefs.quietHoursEnabled,
                  onCheckedChange = { enabled -> onUpdatePrefs { it.copy(quietHoursEnabled = enabled) } },
                )
              }
            }
          }
        }

        // Individual Cycle Reminders
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              ReminderToggleItem(
                title = strings.upcomingPeriodNotifTitle,
                checked = prefs.upcomingPeriodEnabled,
                customMessage = prefs.customUpcomingMessage,
                customHint = strings.customMessageHint,
                onCheckedChange = { v -> onUpdatePrefs { it.copy(upcomingPeriodEnabled = v) } },
                onMessageChange = { msg -> onUpdatePrefs { it.copy(customUpcomingMessage = msg.take(160)) } },
              )
              ReminderToggleItem(
                title = strings.expectedPeriodNotifTitle,
                checked = prefs.expectedPeriodEnabled,
                customMessage = prefs.customExpectedMessage,
                customHint = strings.customMessageHint,
                onCheckedChange = { v -> onUpdatePrefs { it.copy(expectedPeriodEnabled = v) } },
                onMessageChange = { msg -> onUpdatePrefs { it.copy(customExpectedMessage = msg.take(160)) } },
              )
              ReminderToggleItem(
                title = strings.delayReminderNotifTitle,
                checked = prefs.delayReminderEnabled,
                customMessage = prefs.customDelayMessage,
                customHint = strings.customMessageHint,
                onCheckedChange = { v -> onUpdatePrefs { it.copy(delayReminderEnabled = v) } },
                onMessageChange = { msg -> onUpdatePrefs { it.copy(customDelayMessage = msg.take(160)) } },
              )
              ReminderToggleItem(
                title = strings.ovulationNotifTitle,
                checked = prefs.ovulationEnabled,
                customMessage = prefs.customOvulationMessage,
                customHint = strings.customMessageHint,
                onCheckedChange = { v -> onUpdatePrefs { it.copy(ovulationEnabled = v) } },
                onMessageChange = { msg -> onUpdatePrefs { it.copy(customOvulationMessage = msg.take(160)) } },
              )
              ReminderToggleItem(
                title = strings.fertileWindowNotifTitle,
                checked = prefs.fertileWindowEnabled,
                customMessage = prefs.customFertileMessage,
                customHint = strings.customMessageHint,
                onCheckedChange = { v -> onUpdatePrefs { it.copy(fertileWindowEnabled = v) } },
                onMessageChange = { msg -> onUpdatePrefs { it.copy(customFertileMessage = msg.take(160)) } },
              )
            }
          }
        }

        // Custom Reminders Section
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(strings.customRemindersTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedButton(
              onClick = { showAddCustomDialog = true },
              modifier = Modifier.testTag("add_custom_reminder_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(Modifier.width(4.dp))
              Text(strings.add)
            }
          }
        }

        items(state.customReminders, key = { it.id }) { item ->
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text(
                  "${LocaleFormatter.formatTime(item.hour, item.minute, language)} • ${item.message}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = item.enabled,
                onCheckedChange = { enabled -> onSaveCustomReminder(item.copy(enabled = enabled)) },
              )
              IconButton(
                onClick = { onDeleteCustomReminder(item.id) },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ReminderToggleItem(
  title: String,
  checked: Boolean,
  customMessage: String,
  customHint: String,
  onCheckedChange: (Boolean) -> Unit,
  onMessageChange: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(end = 8.dp))
      Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
    if (checked) {
      OutlinedTextField(
        value = customMessage,
        onValueChange = onMessageChange,
        placeholder = { Text(customHint) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
private fun AddCustomReminderDialog(
  onDismiss: () -> Unit,
  onConfirm: (title: String, body: String, hour: Int, minute: Int) -> Unit,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current
  val context = LocalContext.current

  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }
  var hour by remember { mutableIntStateOf(9) }
  var minute by remember { mutableIntStateOf(0) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.addCustomReminder) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { if (it.length <= 50) title = it },
          label = { Text(strings.reminderTitleHint) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = body,
          onValueChange = { if (it.length <= 160) body = it },
          label = { Text(strings.reminderBodyHint) },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
          onClick = {
            TimePickerDialog(
              context,
              { _, h, m ->
                hour = h
                minute = m
              },
              hour,
              minute,
              false,
            ).show()
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("${strings.reminderTimeLabel}: ${LocaleFormatter.formatTime(hour, minute, language)}")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(title.trim().ifBlank { "HerCycle" }, body.trim(), hour, minute) },
      ) {
        Text(strings.save)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel)
      }
    },
  )
}
