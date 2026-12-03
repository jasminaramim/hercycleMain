package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.HerCycleRepository
import com.example.ui.HerCycleViewModel
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InsightsWellnessScreen
import com.example.ui.screens.LanguageSettingsScreen
import com.example.ui.screens.LoggingScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.theme.HerCycleTheme
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LocalIsDarkTheme
import java.time.LocalDate

object HerCycleRoutes {
  const val HOME = "home"
  const val CALENDAR = "calendar"
  const val LOG = "log"
  const val INSIGHTS = "insights"
  const val PROFILE = "profile"
  const val NOTIFICATIONS = "notifications"
  const val LANGUAGE = "language"
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val appViewModel: HerCycleViewModel = viewModel(
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) as Application
            HerCycleViewModel(HerCycleRepository(app))
          }
        },
      )
      HerCycleRoot(viewModel = appViewModel)
    }
  }
}

@Composable
fun HerCycleRoot(viewModel: HerCycleViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  HerCycleTheme(
    themeMode = uiState.settings.themeMode,
    language = uiState.settings.language,
  ) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
      val msg = uiState.errorMessage ?: uiState.statusMessage
      if (msg != null) {
        snackbarHostState.showSnackbar(msg)
        viewModel.clearMessages()
      }
    }

    if (uiState.isLoading) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
      return@HerCycleTheme
    }

    if (!uiState.settings.onboardingCompleted) {
      OnboardingScreen(
        onSelectLanguage = viewModel::setLanguage,
        onComplete = viewModel::completeOnboarding,
      )
      return@HerCycleTheme
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
      val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          viewModel.refreshDate()
        }
      }
      lifecycleOwner.lifecycle.addObserver(observer)
      onDispose {
        lifecycleOwner.lifecycle.removeObserver(observer)
      }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: HerCycleRoutes.HOME

    var pendingLogDate by remember { mutableStateOf(LocalDate.now()) }
    var pendingLogTab by remember { mutableIntStateOf(0) }
    var pendingEditPeriod by remember { mutableStateOf<com.example.core.model.PeriodRecord?>(null) }
    var logNavRequestId by remember { mutableIntStateOf(0) }

    val bottomTabs = listOf(
      BottomTabSpec(HerCycleRoutes.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
      BottomTabSpec(HerCycleRoutes.CALENDAR, strings.navCalendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
      BottomTabSpec(HerCycleRoutes.LOG, strings.navLog, Icons.Rounded.EditNote, Icons.Outlined.EditNote),
      BottomTabSpec(HerCycleRoutes.INSIGHTS, strings.navInsights, Icons.Rounded.Analytics, Icons.Outlined.Analytics),
      BottomTabSpec(HerCycleRoutes.PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person),
    )

    val showBottomBar = currentRoute in bottomTabs.map { it.route }
    val isDark = LocalIsDarkTheme.current

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (showBottomBar) {
          NavigationBar(
            containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color(0xFFFFD3E8),
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
          ) {
            bottomTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.primary,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = if (isDark) MaterialTheme.colorScheme.primaryContainer else Color(0xFFFFADD3),
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.testTag("nav_${tab.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      NavHost(
        navController = navController,
        startDestination = HerCycleRoutes.HOME,
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        composable(HerCycleRoutes.HOME) {
          DashboardScreen(
            state = uiState,
            onSelectLanguage = viewModel::setLanguage,
            onToggleTheme = viewModel::setThemeMode,
            onStartPeriodToday = viewModel::startPeriodToday,
            onEndPeriodToday = viewModel::endActivePeriodToday,
            onNavigateToLog = {
              pendingLogDate = LocalDate.now()
              pendingLogTab = 1
              pendingEditPeriod = null
              logNavRequestId++
              navController.navigate(HerCycleRoutes.LOG) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
              }
            },
            onNavigateToPeriodLog = {
              val latestPeriod = uiState.periods.lastOrNull()
              pendingLogDate = latestPeriod?.startDate ?: LocalDate.now()
              pendingLogTab = 0
              pendingEditPeriod = latestPeriod
              logNavRequestId++
              navController.navigate(HerCycleRoutes.LOG) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
              }
            },
            onNavigateToInsights = {
              navController.navigate(HerCycleRoutes.INSIGHTS) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
              }
            },
          )
        }
        composable(HerCycleRoutes.CALENDAR) {
          CalendarScreen(
            state = uiState,
            onAddPeriodForDate = { date ->
              pendingLogDate = date
              pendingLogTab = 0
              pendingEditPeriod = null
              logNavRequestId++
              navController.navigate(HerCycleRoutes.LOG) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
              }
            },
            onLogDailyForDate = { date ->
              pendingLogDate = date
              pendingLogTab = 1
              pendingEditPeriod = null
              logNavRequestId++
              navController.navigate(HerCycleRoutes.LOG) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
              }
            },
          )
        }
        composable(HerCycleRoutes.LOG) {
          LoggingScreen(
            state = uiState,
            initialDate = pendingLogDate,
            initialTab = pendingLogTab,
            initialEditPeriod = pendingEditPeriod,
            logNavRequestId = logNavRequestId,
            onSavePeriod = { record ->
              viewModel.savePeriodRecord(record, strings.savedSuccessMessage)
            },
            onDeletePeriod = { id ->
              viewModel.deletePeriodRecord(id, strings.deletedSuccessMessage)
            },
            onSaveDailyLog = { log ->
              viewModel.saveDailyLog(log, strings.savedSuccessMessage)
            },
          )
        }
        composable(HerCycleRoutes.INSIGHTS) {
          InsightsWellnessScreen(state = uiState)
        }
        composable(HerCycleRoutes.PROFILE) {
          ProfileSettingsScreen(
            state = uiState,
            onOpenNotifications = { navController.navigate(HerCycleRoutes.NOTIFICATIONS) },
            onOpenLanguage = { navController.navigate(HerCycleRoutes.LANGUAGE) },
            onUpdateCycleBaseline = { name, cycleLen, periodDur, irregular ->
              viewModel.updateCycleBaseline(
                name,
                cycleLen,
                periodDur,
                irregular,
                strings.savedSuccessMessage,
              )
            },
            onSetThemeMode = viewModel::setThemeMode,
            onSyncCloud = viewModel::syncCloudNow,
            onSignOut = { viewModel.signOut(context) },
            onExportJson = viewModel::exportDataJson,
            onDeleteAllData = viewModel::deleteAllPersonalData,
          )
        }
        composable(HerCycleRoutes.NOTIFICATIONS) {
          NotificationsSettingsScreen(
            state = uiState,
            onUpdatePrefs = viewModel::updateNotificationPreferences,
            onSaveCustomReminder = viewModel::saveCustomReminder,
            onDeleteCustomReminder = viewModel::deleteCustomReminder,
            onBack = { navController.popBackStack() },
          )
        }
        composable(HerCycleRoutes.LANGUAGE) {
          LanguageSettingsScreen(
            onSelectLanguage = viewModel::setLanguage,
            onBack = { navController.popBackStack() },
          )
        }
      }
    }
  }
}

private data class BottomTabSpec(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)
