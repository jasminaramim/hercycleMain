package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.cycle.CycleCalculationEngine
import com.example.core.model.AppLanguage
import com.example.core.model.CustomReminder
import com.example.core.model.CyclePredictionSummary
import com.example.core.model.CycleSettings
import com.example.core.model.DailyLog
import com.example.core.model.NotificationPreferences
import com.example.core.model.PeriodRecord
import com.example.core.model.ThemeModePref
import com.example.data.AuthManager
import com.example.data.HerCycleRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class HerCycleUiState(
  val isLoading: Boolean = true,
  val settings: CycleSettings = CycleSettings(),
  val notificationPrefs: NotificationPreferences = NotificationPreferences(),
  val periods: List<PeriodRecord> = emptyList(),
  val dailyLogs: List<DailyLog> = emptyList(),
  val customReminders: List<CustomReminder> = emptyList(),
  val prediction: CyclePredictionSummary = CycleCalculationEngine.analyze(
    emptyList(),
    emptyList(),
    CycleSettings(),
  ),
  val currentUser: FirebaseUser? = null,
  val isSyncing: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
)

class HerCycleViewModel(
  private val repository: HerCycleRepository,
) : ViewModel() {

  private val transientState = MutableStateFlow(TransientFlags())
  private val clockTickState = MutableStateFlow(System.currentTimeMillis())

  private data class TransientFlags(
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
  )

  private val baseDataFlow = combine(
    repository.cycleSettingsFlow,
    repository.notificationPreferencesFlow,
    repository.periodsFlow,
    repository.dailyLogsFlow,
    repository.customRemindersFlow,
  ) { settings, notifPrefs, periods, logs, reminders ->
    BaseBundle(settings, notifPrefs, periods, logs, reminders)
  }

  private data class BaseBundle(
    val settings: CycleSettings,
    val notifPrefs: NotificationPreferences,
    val periods: List<PeriodRecord>,
    val logs: List<DailyLog>,
    val reminders: List<CustomReminder>,
  )

  val uiState: StateFlow<HerCycleUiState> = combine(
    baseDataFlow,
    AuthManager.authStateFlow(),
    transientState,
    clockTickState,
  ) { bundle, user, flags, _ ->
    val zoneId = ZoneId.systemDefault()
    val prediction = CycleCalculationEngine.analyze(
      records = bundle.periods,
      dailyLogs = bundle.logs,
      settings = bundle.settings,
      zoneId = zoneId,
      referenceDate = LocalDate.now(zoneId),
    )
    HerCycleUiState(
      isLoading = false,
      settings = bundle.settings,
      notificationPrefs = bundle.notifPrefs,
      periods = bundle.periods,
      dailyLogs = bundle.logs,
      customReminders = bundle.reminders,
      prediction = prediction,
      currentUser = user,
      isSyncing = flags.isSyncing,
      statusMessage = flags.statusMessage,
      errorMessage = flags.errorMessage,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = HerCycleUiState(isLoading = true),
  )

  init {
    viewModelScope.launch {
      runCatching { repository.rescheduleNotificationsFromCurrentData() }
    }
  }

  fun refreshDate() {
    clockTickState.value = System.currentTimeMillis()
  }

  fun clearMessages() {
    transientState.value = transientState.value.copy(statusMessage = null, errorMessage = null)
  }

  fun completeOnboarding(
    userName: String,
    lastPeriodStart: LocalDate?,
    lastPeriodEnd: LocalDate?,
    isLastPeriodOngoing: Boolean,
    averagePeriodDuration: Int,
    averageCycleLength: Int,
    irregularCycle: Boolean,
    enableNotifications: Boolean,
  ) {
    viewModelScope.launch {
      repository.completeOnboarding(
        userName = userName,
        lastPeriodStart = lastPeriodStart,
        lastPeriodEnd = lastPeriodEnd,
        isLastPeriodOngoing = isLastPeriodOngoing,
        averagePeriodDuration = averagePeriodDuration,
        averageCycleLength = averageCycleLength,
        irregularCycle = irregularCycle,
        enableNotifications = enableNotifications,
      )
    }
  }

  fun startPeriodToday() {
    viewModelScope.launch {
      repository.startPeriodOn(LocalDate.now())
    }
  }

  fun endActivePeriodToday() {
    viewModelScope.launch {
      repository.endActivePeriodOn(LocalDate.now())
    }
  }

  fun savePeriodRecord(record: PeriodRecord, successMsg: String) {
    viewModelScope.launch {
      val result = repository.savePeriodRecord(record)
      result.onSuccess {
        transientState.value = transientState.value.copy(statusMessage = successMsg, errorMessage = null)
      }.onFailure { err ->
        transientState.value = transientState.value.copy(errorMessage = err.message)
      }
    }
  }

  fun deletePeriodRecord(id: String, deletedMsg: String) {
    viewModelScope.launch {
      repository.deletePeriodRecord(id)
      transientState.value = transientState.value.copy(statusMessage = deletedMsg)
    }
  }

  fun saveDailyLog(log: DailyLog, successMsg: String) {
    viewModelScope.launch {
      repository.saveDailyLog(log)
      transientState.value = transientState.value.copy(statusMessage = successMsg)
    }
  }

  fun saveCustomReminder(reminder: CustomReminder) {
    viewModelScope.launch {
      repository.saveCustomReminder(reminder)
    }
  }

  fun deleteCustomReminder(id: String) {
    viewModelScope.launch {
      repository.deleteCustomReminder(id)
    }
  }

  fun updateCycleBaseline(
    userName: String,
    averageCycleLength: Int,
    averagePeriodDuration: Int,
    irregularCycle: Boolean,
    savedMsg: String,
  ) {
    viewModelScope.launch {
      repository.updateCycleBaseline(userName, averageCycleLength, averagePeriodDuration, irregularCycle)
      transientState.value = transientState.value.copy(statusMessage = savedMsg)
    }
  }

  fun updateNotificationPreferences(transform: (NotificationPreferences) -> NotificationPreferences) {
    viewModelScope.launch {
      repository.updateNotificationPreferences(transform)
    }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch {
      repository.setLanguage(language)
    }
  }

  fun setThemeMode(mode: ThemeModePref) {
    viewModelScope.launch {
      repository.setThemeMode(mode)
    }
  }

  fun syncCloudNow() {
    viewModelScope.launch {
      transientState.value = transientState.value.copy(isSyncing = true, errorMessage = null)
      val result = repository.syncWithCloud()
      transientState.value = transientState.value.copy(
        isSyncing = false,
        errorMessage = result.exceptionOrNull()?.localizedMessage,
      )
    }
  }

  fun signOut(context: Context) {
    viewModelScope.launch {
      AuthManager.signOut(context)
    }
  }

  suspend fun exportDataJson(): String = repository.exportAllDataAsJson()

  fun deleteAllPersonalData(alsoDeleteCloud: Boolean) {
    viewModelScope.launch {
      repository.deleteAllPersonalData(alsoDeleteCloud)
    }
  }
}
