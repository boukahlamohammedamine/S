package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppTab
import com.example.notifications.NotificationHelper
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.DayDetailSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.SavedJournalScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.StayStrong2027Theme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            val incomingDay = intent?.getIntExtra(NotificationHelper.EXTRA_DAY_OF_YEAR, -1) ?: -1
            if (incomingDay in 1..365) {
                viewModel.handleIncomingDay(incomingDay)
            }
        }

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            val notificationPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                viewModel.refreshPermissions()
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                StayStrong2027Theme(themeMode = uiState.preferences.themeMode) {
                    StayStrongApp(
                        uiState = uiState,
                        onSelectTab = viewModel::selectTab,
                        onPrevDay = { viewModel.stepDay(-1) },
                        onNextDay = { viewModel.stepDay(1) },
                        onGoToday = viewModel::jumpToToday,
                        onSelectMonth = viewModel::selectCalendarMonth,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        onSelectCategory = viewModel::selectCategory,
                        onOpenDayDetail = viewModel::openDayDetail,
                        onCloseDayDetail = viewModel::closeDayDetail,
                        onSelectSavedSubTab = viewModel::selectSavedSubTab,
                        onToggleComplete = viewModel::toggleGoalCompleted,
                        onToggleBookmark = viewModel::toggleBookmark,
                        onSaveJournalNote = viewModel::saveJournalNote,
                        onShareWisdom = { wisdom ->
                            val chooserTitle = context.getString(R.string.share_chooser_title)
                            val sendIntent = viewModel.buildShareIntent(wisdom)
                            try {
                                context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
                            } catch (_: Exception) {
                                // Ignore safely if no share target exists
                            }
                        },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onToggleReminder = { enabled ->
                            if (enabled && !uiState.hasNotificationPermission &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.setReminderEnabled(enabled)
                        },
                        onChangeReminderTime = viewModel::setReminderTime,
                        onSelectTone = viewModel::setChimeTone,
                        onTogglePreviewTone = viewModel::togglePreviewChime,
                        onSendTestNotification = {
                            if (!uiState.hasNotificationPermission &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.sendTestNotification()
                        },
                        onSelectThemeMode = viewModel::setThemeMode,
                        onClearStatusMessage = viewModel::clearStatusMessage
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val incomingDay = intent.getIntExtra(NotificationHelper.EXTRA_DAY_OF_YEAR, -1)
        if (incomingDay in 1..365) {
            viewModel.handleIncomingDay(incomingDay)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }

    override fun onStop() {
        viewModel.stopChimePreview()
        super.onStop()
    }
}

@Composable
private fun StayStrongApp(
    uiState: MainUiState,
    onSelectTab: (AppTab) -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToday: () -> Unit,
    onSelectMonth: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenDayDetail: (Int) -> Unit,
    onCloseDayDetail: () -> Unit,
    onSelectSavedSubTab: (Int) -> Unit,
    onToggleComplete: (Int) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onSaveJournalNote: (Int, String) -> Unit,
    onShareWisdom: (com.example.data.DailyWisdom) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onChangeReminderTime: (Int, Int) -> Unit,
    onSelectTone: (com.example.data.ChimeTone) -> Unit,
    onTogglePreviewTone: (com.example.data.ChimeTone) -> Unit,
    onSendTestNotification: () -> Unit,
    onSelectThemeMode: (com.example.data.ThemeMode) -> Unit,
    onClearStatusMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onClearStatusMessage()
        }
    }

    // Back handler returns from secondary tabs to Today
    BackHandler(enabled = uiState.selectedTab != AppTab.TODAY && uiState.detailWisdom == null) {
        onSelectTab(AppTab.TODAY)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = stringResource(tab.labelResId)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelResId)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.tertiary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            if (useNavRail) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onSelectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = stringResource(tab.labelResId)
                                    )
                                },
                                label = { Text(stringResource(tab.labelResId)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.tertiary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        MainContentHost(
                            uiState = uiState,
                            onPrevDay = onPrevDay,
                            onNextDay = onNextDay,
                            onGoToday = onGoToday,
                            onSelectMonth = onSelectMonth,
                            onSearchQueryChange = onSearchQueryChange,
                            onSelectCategory = onSelectCategory,
                            onOpenDayDetail = onOpenDayDetail,
                            onSelectSavedSubTab = onSelectSavedSubTab,
                            onToggleComplete = onToggleComplete,
                            onToggleBookmark = onToggleBookmark,
                            onShareWisdom = onShareWisdom,
                            onRequestNotificationPermission = onRequestNotificationPermission,
                            onToggleReminder = onToggleReminder,
                            onChangeReminderTime = onChangeReminderTime,
                            onSelectTone = onSelectTone,
                            onTogglePreviewTone = onTogglePreviewTone,
                            onSendTestNotification = onSendTestNotification,
                            onSelectThemeMode = onSelectThemeMode,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        )
                    }
                }
            } else {
                MainContentHost(
                    uiState = uiState,
                    onPrevDay = onPrevDay,
                    onNextDay = onNextDay,
                    onGoToday = onGoToday,
                    onSelectMonth = onSelectMonth,
                    onSearchQueryChange = onSearchQueryChange,
                    onSelectCategory = onSelectCategory,
                    onOpenDayDetail = onOpenDayDetail,
                    onSelectSavedSubTab = onSelectSavedSubTab,
                    onToggleComplete = onToggleComplete,
                    onToggleBookmark = onToggleBookmark,
                    onShareWisdom = onShareWisdom,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onToggleReminder = onToggleReminder,
                    onChangeReminderTime = onChangeReminderTime,
                    onSelectTone = onSelectTone,
                    onTogglePreviewTone = onTogglePreviewTone,
                    onSendTestNotification = onSendTestNotification,
                    onSelectThemeMode = onSelectThemeMode,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                )
            }
        }

        // Day detail bottom sheet
        val detail = uiState.detailWisdom
        if (detail != null) {
            DayDetailSheet(
                wisdom = detail,
                isCompleted = uiState.preferences.completedDays.contains(detail.dayOfYear),
                isBookmarked = uiState.preferences.bookmarkedDays.contains(detail.dayOfYear),
                existingNote = uiState.preferences.journalNotes[detail.dayOfYear].orEmpty(),
                onDismiss = onCloseDayDetail,
                onToggleComplete = { onToggleComplete(detail.dayOfYear) },
                onToggleBookmark = { onToggleBookmark(detail.dayOfYear) },
                onShare = { onShareWisdom(detail) },
                onSaveNote = { note -> onSaveJournalNote(detail.dayOfYear, note) }
            )
        }
    }
}

@Composable
private fun MainContentHost(
    uiState: MainUiState,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onGoToday: () -> Unit,
    onSelectMonth: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onOpenDayDetail: (Int) -> Unit,
    onSelectSavedSubTab: (Int) -> Unit,
    onToggleComplete: (Int) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onShareWisdom: (com.example.data.DailyWisdom) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onChangeReminderTime: (Int, Int) -> Unit,
    onSelectTone: (com.example.data.ChimeTone) -> Unit,
    onTogglePreviewTone: (com.example.data.ChimeTone) -> Unit,
    onSendTestNotification: () -> Unit,
    onSelectThemeMode: (com.example.data.ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    Crossfade(
        targetState = uiState.selectedTab,
        label = "tab_crossfade",
        modifier = modifier
    ) { tab ->
        when (tab) {
            AppTab.TODAY -> {
                val active = uiState.activeWisdom
                if (active != null) {
                    TodayScreen(
                        wisdom = active,
                        todayDayOfYear = uiState.todayDayOfYear,
                        isCompleted = uiState.preferences.completedDays.contains(active.dayOfYear),
                        isBookmarked = uiState.preferences.bookmarkedDays.contains(active.dayOfYear),
                        journalNote = uiState.preferences.journalNotes[active.dayOfYear].orEmpty(),
                        onPrevDay = onPrevDay,
                        onNextDay = onNextDay,
                        onGoToday = onGoToday,
                        onToggleComplete = { onToggleComplete(active.dayOfYear) },
                        onToggleBookmark = { onToggleBookmark(active.dayOfYear) },
                        onShare = { onShareWisdom(active) },
                        onOpenJournal = { onOpenDayDetail(active.dayOfYear) }
                    )
                }
            }

            AppTab.CALENDAR -> {
                CalendarScreen(
                    allWisdom = uiState.allWisdom,
                    filteredWisdom = uiState.filteredSearchWisdom,
                    todayDayOfYear = uiState.todayDayOfYear,
                    selectedMonth = uiState.selectedCalendarMonth,
                    searchQuery = uiState.searchQuery,
                    selectedCategory = uiState.selectedCategory,
                    completedDays = uiState.preferences.completedDays,
                    bookmarkedDays = uiState.preferences.bookmarkedDays,
                    journalNotes = uiState.preferences.journalNotes,
                    onSelectMonth = onSelectMonth,
                    onSearchQueryChange = onSearchQueryChange,
                    onSelectCategory = onSelectCategory,
                    onOpenDay = onOpenDayDetail
                )
            }

            AppTab.SAVED -> {
                SavedJournalScreen(
                    allWisdom = uiState.allWisdom,
                    completedDays = uiState.preferences.completedDays,
                    bookmarkedDays = uiState.preferences.bookmarkedDays,
                    journalNotes = uiState.preferences.journalNotes,
                    currentStreak = uiState.currentStreak,
                    selectedSubTab = uiState.savedSubTab,
                    onSelectSubTab = onSelectSavedSubTab,
                    onOpenDay = onOpenDayDetail,
                    onToggleBookmark = onToggleBookmark
                )
            }

            AppTab.SETTINGS -> {
                SettingsScreen(
                    reminderEnabled = uiState.preferences.reminderEnabled,
                    reminderHour = uiState.preferences.reminderHour,
                    reminderMinute = uiState.preferences.reminderMinute,
                    selectedTone = uiState.preferences.chimeTone,
                    themeMode = uiState.preferences.themeMode,
                    hasNotificationPermission = uiState.hasNotificationPermission,
                    canScheduleExactAlarms = uiState.canScheduleExactAlarms,
                    previewingChimeId = uiState.previewingChimeId,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onToggleReminder = onToggleReminder,
                    onChangeReminderTime = onChangeReminderTime,
                    onSelectTone = onSelectTone,
                    onTogglePreviewTone = onTogglePreviewTone,
                    onSendTestNotification = onSendTestNotification,
                    onSelectThemeMode = onSelectThemeMode
                )
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.TODAY -> if (selected) Icons.Filled.WbSunny else Icons.Outlined.WbSunny
    AppTab.CALENDAR -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.SAVED -> if (selected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder
    AppTab.SETTINGS -> if (selected) Icons.Filled.NotificationsActive else Icons.Outlined.Notifications
}
