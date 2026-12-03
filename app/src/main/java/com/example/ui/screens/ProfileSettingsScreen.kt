package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.l10n.LocaleFormatter
import com.example.core.model.AppLanguage
import com.example.core.model.ThemeModePref
import com.example.data.AuthManager
import com.example.ui.HerCycleUiState
import com.example.ui.components.DeveloperCreditFooter
import com.example.ui.components.NumberStepperRow
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

@Composable
fun ProfileSettingsScreen(
  state: HerCycleUiState,
  onOpenNotifications: () -> Unit,
  onOpenLanguage: () -> Unit,
  onUpdateCycleBaseline: (userName: String, avgCycle: Int, avgPeriod: Int, irregular: Boolean) -> Unit,
  onSetThemeMode: (ThemeModePref) -> Unit,
  onSyncCloud: () -> Unit,
  onSignOut: () -> Unit,
  onExportJson: suspend () -> String,
  onDeleteAllData: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalAppStrings.current
  val language = LocalAppLanguage.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  var nameDraft by remember(state.settings.userName) { mutableStateOf(state.settings.userName) }
  var cycleLenDraft by remember(state.settings.averageCycleLength) { mutableIntStateOf(state.settings.averageCycleLength) }
  var periodDurDraft by remember(state.settings.averagePeriodDuration) { mutableIntStateOf(state.settings.averagePeriodDuration) }
  var irregularDraft by remember(state.settings.irregularCycle) { mutableStateOf(state.settings.irregularCycle) }

  var showDeleteDialog by remember { mutableStateOf(false) }
  var showPrivacyDialog by remember { mutableStateOf(false) }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text(strings.deleteConfirmTitle) },
      text = { Text(strings.deleteConfirmBody) },
      confirmButton = {
        Button(
          onClick = {
            onDeleteAllData(state.currentUser != null)
            showDeleteDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text(strings.delete)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) {
          Text(strings.cancel)
        }
      },
    )
  }

  if (showPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showPrivacyDialog = false },
      title = { Text(strings.privacyPolicyTitle) },
      text = { Text("${strings.privacyPolicyBody}\n\n${strings.medicalDisclaimerFull}") },
      confirmButton = {
        TextButton(onClick = { showPrivacyDialog = false }) {
          Text(strings.close)
        }
      },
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
          text = strings.profileTitle,
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
          fontWeight = FontWeight.Bold,
        )
      }

      // Account & Optional Cloud Sync Card
      item {
        val user = state.currentUser
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = if (user != null) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = if (user != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
              )
              Spacer(Modifier.width(10.dp))
              Text(
                text = if (user != null) strings.signedInAs else strings.guestModeTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }

            if (user == null) {
              Text(
                text = strings.guestModeDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              authError?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
              }
              Button(
                onClick = {
                  isSigningIn = true
                  authError = null
                  scope.launch {
                    val result = AuthManager.signInInteractive(context)
                    isSigningIn = false
                    result.onSuccess {
                      onSyncCloud()
                    }.onFailure { err ->
                      if (err !is androidx.credentials.exceptions.GetCredentialCancellationException) {
                        authError = err.localizedMessage
                      }
                    }
                  }
                },
                enabled = !isSigningIn,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("google_sign_in_button"),
              ) {
                if (isSigningIn) {
                  CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                  Text(strings.signInWithGoogle)
                }
              }
            } else {
              Text(
                text = user.email ?: user.displayName ?: user.uid,
                style = MaterialTheme.typography.bodyMedium,
              )
              val lastSyncStr = state.settings.lastSyncEpochMs?.let { ms ->
                val date = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
                LocaleFormatter.formatFullDate(date, language)
              } ?: strings.notSyncedYet
              Text(
                text = "${strings.lastSyncedLabel}: $lastSyncStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              state.errorMessage?.let { err ->
                Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
              }
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = onSyncCloud,
                  enabled = !state.isSyncing,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.weight(1f).height(48.dp).testTag("sync_cloud_button"),
                ) {
                  Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (state.isSyncing) strings.syncingLabel else strings.syncNow)
                }
                OutlinedButton(
                  onClick = onSignOut,
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.height(48.dp).testTag("sign_out_button"),
                ) {
                  Text(strings.signOut)
                }
              }
            }
          }
        }
      }

      // Navigation Rows: Notifications & Language
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
          Column {
            SettingsNavRow(
              icon = Icons.Rounded.NotificationsActive,
              title = strings.notificationsTitle,
              subtitle = LocaleFormatter.formatTime(
                state.notificationPrefs.reminderHour,
                state.notificationPrefs.reminderMinute,
                language,
              ),
              onClick = onOpenNotifications,
              modifier = Modifier.testTag("open_notifications_settings"),
            )
            SettingsNavRow(
              icon = Icons.Rounded.Language,
              title = strings.languageSettingsTitle,
              subtitle = if (language == AppLanguage.BN) strings.banglaOptionTitle else strings.englishOptionTitle,
              onClick = onOpenLanguage,
              modifier = Modifier.testTag("open_language_settings"),
            )
          }
        }
      }

      // Cycle Baseline Settings
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings.cycleSettingsTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
              value = nameDraft,
              onValueChange = { if (it.length <= 40) nameDraft = it },
              label = { Text(strings.editProfileName) },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            )
            NumberStepperRow(
              label = strings.avgCycleLengthLabel,
              value = cycleLenDraft,
              unit = strings.daysUnit,
              range = 15..60,
              onValueChange = { cycleLenDraft = it },
            )
            NumberStepperRow(
              label = strings.avgPeriodDurationLabel,
              value = periodDurDraft,
              unit = strings.daysUnit,
              range = 1..15,
              onValueChange = { periodDurDraft = it },
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(strings.irregularLabel, style = MaterialTheme.typography.bodyLarge)
              Switch(checked = irregularDraft, onCheckedChange = { irregularDraft = it })
            }
            Button(
              onClick = { onUpdateCycleBaseline(nameDraft, cycleLenDraft, periodDurDraft, irregularDraft) },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text(strings.save)
            }
          }
        }
      }

      // Theme Selector
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(strings.themeTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              ThemeModePref.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                  selected = state.settings.themeMode == mode,
                  onClick = { onSetThemeMode(mode) },
                  shape = SegmentedButtonDefaults.itemShape(idx, ThemeModePref.entries.size),
                ) {
                  Text(strings.themeLabel(mode))
                }
              }
            }
          }
        }
      }

      // Data Export, Privacy & Delete All Data
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(22.dp),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
        ) {
          Column {
            SettingsNavRow(
              icon = Icons.Rounded.Download,
              title = strings.exportDataTitle,
              subtitle = strings.exportDataDesc,
              onClick = {
                scope.launch {
                  val json = onExportJson()
                  val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_SUBJECT, "HerCycle Export")
                    putExtra(Intent.EXTRA_TEXT, json)
                  }
                  context.startActivity(Intent.createChooser(shareIntent, strings.exportDataTitle))
                }
              },
            )
            SettingsNavRow(
              icon = Icons.Rounded.PrivacyTip,
              title = strings.privacyPolicyTitle,
              subtitle = strings.aboutTitle,
              onClick = { showPrivacyDialog = true },
            )
            SettingsNavRow(
              icon = Icons.Rounded.DeleteForever,
              title = strings.deleteAllDataTitle,
              subtitle = strings.deleteAllDataDesc,
              onClick = { showDeleteDialog = true },
              isDestructive = true,
            )
          }
        }
      }

      item {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Text(
              text = "${strings.appName} • ${strings.tagline}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.height(4.dp))
          DeveloperCreditFooter()
        }
      }
    }
  }
}

@Composable
private fun SettingsNavRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isDestructive: Boolean = false,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.width(14.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
