package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AppTab
import com.example.data.ArabicCalendar2027
import com.example.data.ChimeTone
import com.example.data.DailyWisdom
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.UserPreferencesStore
import com.example.data.WisdomRepository
import com.example.notifications.AlarmScheduler
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val isLoading: Boolean = true,
    val allWisdom: List<DailyWisdom> = emptyList(),
    val todayDayOfYear: Int = ArabicCalendar2027.currentDayOfYear(),
    val selectedDayOfYear: Int = ArabicCalendar2027.currentDayOfYear(),
    val selectedTab: AppTab = AppTab.TODAY,
    val selectedCalendarMonth: Int = 1,
    val searchQuery: String = "",
    val selectedCategory: String = "الكل",
    val detailDayOfYear: Int? = null,
    val savedSubTab: Int = 0, // 0 = favorites, 1 = journal
    val preferences: UserPreferences = UserPreferences(),
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val previewingChimeId: String? = null,
    val statusMessage: String? = null
) {
    val activeWisdom: DailyWisdom?
        get() = allWisdom.getOrNull(selectedDayOfYear - 1) ?: allWisdom.firstOrNull()

    val detailWisdom: DailyWisdom?
        get() = detailDayOfYear?.let { allWisdom.getOrNull(it - 1) }

    val currentStreak: Int
        get() {
            val done = preferences.completedDays
            if (done.isEmpty()) return 0
            var streak = 0
            var cursor = todayDayOfYear
            if (!done.contains(cursor) && cursor > 1 && done.contains(cursor - 1)) {
                cursor -= 1
            }
            while (cursor >= 1 && done.contains(cursor)) {
                streak += 1
                cursor -= 1
            }
            return streak
        }

    val filteredSearchWisdom: List<DailyWisdom>
        get() {
            val query = searchQuery.trim()
            val cat = selectedCategory
            return allWisdom.filter { item ->
                val matchesCat = cat == "الكل" || item.category == cat
                val matchesQuery = query.isEmpty() ||
                    item.quote.contains(query, ignoreCase = true) ||
                    item.author.contains(query, ignoreCase = true) ||
                    item.tip.contains(query, ignoreCase = true) ||
                    item.goal.contains(query, ignoreCase = true) ||
                    item.formattedArabicDate(false).contains(query, ignoreCase = true)
                matchesCat && matchesQuery
            }
        }
}

private data class LocalUiSlice(
    val selectedTab: AppTab = AppTab.TODAY,
    val selectedDayOfYear: Int = ArabicCalendar2027.currentDayOfYear(),
    val selectedCalendarMonth: Int = 1,
    val searchQuery: String = "",
    val selectedCategory: String = "الكل",
    val detailDayOfYear: Int? = null,
    val savedSubTab: Int = 0,
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val previewingChimeId: String? = null,
    val statusMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WisdomRepository(application)
    private val prefsStore = UserPreferencesStore(application)

    private val todayDay = ArabicCalendar2027.currentDayOfYear()
    private val wisdomListFlow = MutableStateFlow<List<DailyWisdom>>(emptyList())
    private val localSlice = MutableStateFlow(
        LocalUiSlice(
            selectedDayOfYear = todayDay,
            selectedCalendarMonth = ArabicCalendar2027.monthNames.indices
                .firstOrNull { idx ->
                    val cal = java.util.Calendar.getInstance()
                    idx == cal.get(java.util.Calendar.MONTH)
                }?.plus(1) ?: 1,
            hasNotificationPermission = NotificationHelper.hasNotificationPermission(application),
            canScheduleExactAlarms = AlarmScheduler.canScheduleExactAlarms(application)
        )
    )

    val uiState: StateFlow<MainUiState> = combine(
        wisdomListFlow,
        prefsStore.preferencesFlow,
        localSlice
    ) { list, prefs, slice ->
        MainUiState(
            isLoading = list.isEmpty(),
            allWisdom = list,
            todayDayOfYear = todayDay,
            selectedDayOfYear = slice.selectedDayOfYear.coerceIn(1, 365),
            selectedTab = slice.selectedTab,
            selectedCalendarMonth = slice.selectedCalendarMonth.coerceIn(1, 12),
            searchQuery = slice.searchQuery,
            selectedCategory = slice.selectedCategory,
            detailDayOfYear = slice.detailDayOfYear,
            savedSubTab = slice.savedSubTab,
            preferences = prefs,
            hasNotificationPermission = slice.hasNotificationPermission,
            canScheduleExactAlarms = slice.canScheduleExactAlarms,
            previewingChimeId = slice.previewingChimeId,
            statusMessage = slice.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            NotificationHelper.ensureChannelsCreated(application)
            val list = repository.loadAll()
            wisdomListFlow.value = list

            val prefs = prefsStore.current()
            if (prefs.reminderEnabled) {
                AlarmScheduler.scheduleDaily(application, prefs.reminderHour, prefs.reminderMinute)
            }
        }
    }

    fun refreshPermissions() {
        val ctx = getApplication<Application>()
        localSlice.update {
            it.copy(
                hasNotificationPermission = NotificationHelper.hasNotificationPermission(ctx),
                canScheduleExactAlarms = AlarmScheduler.canScheduleExactAlarms(ctx)
            )
        }
    }

    fun handleIncomingDay(dayOfYear: Int?) {
        if (dayOfYear == null || dayOfYear !in 1..365) return
        localSlice.update {
            it.copy(
                selectedTab = AppTab.TODAY,
                selectedDayOfYear = dayOfYear,
                detailDayOfYear = null
            )
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab != AppTab.SETTINGS) {
            stopChimePreview()
        }
        localSlice.update { it.copy(selectedTab = tab) }
    }

    fun stepDay(delta: Int) {
        localSlice.update { slice ->
            val next = ((slice.selectedDayOfYear - 1 + delta + 365) % 365) + 1
            slice.copy(selectedDayOfYear = next)
        }
    }

    fun jumpToToday() {
        localSlice.update {
            it.copy(
                selectedDayOfYear = todayDay,
                selectedTab = AppTab.TODAY
            )
        }
    }

    fun selectCalendarMonth(month: Int) {
        localSlice.update { it.copy(selectedCalendarMonth = month.coerceIn(1, 12)) }
    }

    fun updateSearchQuery(query: String) {
        localSlice.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String) {
        localSlice.update { it.copy(selectedCategory = category) }
    }

    fun openDayDetail(dayOfYear: Int) {
        localSlice.update { it.copy(detailDayOfYear = dayOfYear.coerceIn(1, 365)) }
    }

    fun closeDayDetail() {
        localSlice.update { it.copy(detailDayOfYear = null) }
    }

    fun selectSavedSubTab(index: Int) {
        localSlice.update { it.copy(savedSubTab = index.coerceIn(0, 1)) }
    }

    fun toggleGoalCompleted(dayOfYear: Int) {
        viewModelScope.launch {
            prefsStore.toggleCompleted(dayOfYear)
        }
    }

    fun toggleBookmark(dayOfYear: Int) {
        viewModelScope.launch {
            prefsStore.toggleBookmark(dayOfYear)
        }
    }

    fun saveJournalNote(dayOfYear: Int, note: String) {
        viewModelScope.launch {
            prefsStore.saveJournalNote(dayOfYear, note)
            val ctx = getApplication<Application>()
            localSlice.update { it.copy(statusMessage = ctx.getString(R.string.journal_saved)) }
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            prefsStore.setReminderEnabled(enabled)
            val prefs = prefsStore.current()
            if (enabled) {
                AlarmScheduler.scheduleDaily(ctx, prefs.reminderHour, prefs.reminderMinute)
            } else {
                AlarmScheduler.cancel(ctx)
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            prefsStore.setReminderTime(hour, minute)
            val prefs = prefsStore.current()
            if (prefs.reminderEnabled) {
                AlarmScheduler.scheduleDaily(ctx, hour, minute)
            }
        }
    }

    fun setChimeTone(tone: ChimeTone) {
        viewModelScope.launch {
            prefsStore.setChimeTone(tone)
        }
    }

    fun togglePreviewChime(tone: ChimeTone) {
        val ctx = getApplication<Application>()
        val currentlyPlaying = localSlice.value.previewingChimeId
        if (currentlyPlaying == tone.id) {
            stopChimePreview()
            return
        }
        localSlice.update { it.copy(previewingChimeId = tone.id) }
        NotificationHelper.playPreview(ctx, tone) {
            localSlice.update {
                if (it.previewingChimeId == tone.id) it.copy(previewingChimeId = null) else it
            }
        }
    }

    fun stopChimePreview() {
        NotificationHelper.stopPreview()
        localSlice.update { it.copy(previewingChimeId = null) }
    }

    fun sendTestNotification() {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val prefs = prefsStore.current()
            val wisdom = repository.getByDayOfYear(uiState.value.selectedDayOfYear)
            val sent = NotificationHelper.showDailyNotification(
                context = ctx,
                wisdom = wisdom,
                tone = prefs.chimeTone,
                isTest = true
            )
            refreshPermissions()
            localSlice.update {
                it.copy(
                    statusMessage = if (sent) {
                        ctx.getString(R.string.test_notification_sent)
                    } else {
                        ctx.getString(R.string.perm_notification_title)
                    }
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
        }
    }

    fun clearStatusMessage() {
        localSlice.update { it.copy(statusMessage = null) }
    }

    fun buildShareIntent(wisdom: DailyWisdom): Intent {
        val ctx = getApplication<Application>()
        val text = buildString {
            append("📅 ")
            append(wisdom.formattedArabicDate(includeYear = true))
            append("\n\n")
            append("«")
            append(wisdom.quote)
            append("»")
            if (wisdom.author.isNotBlank()) {
                append("\n— ")
                append(wisdom.author)
            }
            append("\n\n💡 ")
            append(ctx.getString(R.string.section_tip))
            append(": ")
            append(wisdom.tip)
            append("\n\n🎯 ")
            append(ctx.getString(R.string.section_goal))
            append(": ")
            append(wisdom.goal)
            append("\n\n")
            append(ctx.getString(R.string.share_footer))
        }
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    override fun onCleared() {
        NotificationHelper.stopPreview()
        super.onCleared()
    }
}
