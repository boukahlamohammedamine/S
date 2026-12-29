package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ArabicCalendar2027
import com.example.data.UserPreferencesStore
import com.example.data.WisdomRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesStore(appContext).current()
                if (prefs.reminderEnabled) {
                    val repo = WisdomRepository(appContext)
                    val todayWisdom = repo.getByDayOfYear(ArabicCalendar2027.currentDayOfYear())
                    NotificationHelper.showDailyNotification(
                        context = appContext,
                        wisdom = todayWisdom,
                        tone = prefs.chimeTone,
                        isTest = false
                    )
                    AlarmScheduler.scheduleDaily(
                        context = appContext,
                        hour = prefs.reminderHour,
                        minute = prefs.reminderMinute
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
