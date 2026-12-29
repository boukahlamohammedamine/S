package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ChimeTone
import com.example.data.DailyWisdom

object NotificationHelper {

    const val EXTRA_DAY_OF_YEAR = "extra_day_of_year"
    private const val DAILY_NOTIFICATION_ID = 202701
    private const val TEST_NOTIFICATION_ID = 202799

    private var previewPlayer: MediaPlayer? = null

    fun soundUriForTone(context: Context, tone: ChimeTone): Uri =
        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/raw/${tone.rawFileName}")

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        ChimeTone.entries.forEach { tone ->
            if (manager.getNotificationChannel(tone.channelId) == null) {
                val channel = NotificationChannel(
                    tone.channelId,
                    context.getString(tone.channelNameResId),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(tone.channelDescResId)
                    setSound(soundUriForTone(context, tone), audioAttributes)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 220, 120, 220)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showDailyNotification(
        context: Context,
        wisdom: DailyWisdom,
        tone: ChimeTone,
        isTest: Boolean = false
    ): Boolean {
        ensureChannelsCreated(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DAY_OF_YEAR, wisdom.dayOfYear)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            wisdom.dayOfYear,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = context.getString(
            R.string.notification_title_format,
            wisdom.formattedArabicDate(includeYear = false)
        )
        val goalLine = context.getString(R.string.notification_goal_prefix, wisdom.goal)
        val expandedBody = buildString {
            append(wisdom.quote)
            if (wisdom.author.isNotBlank()) {
                append(" — ")
                append(wisdom.author)
            }
            append("\n\n")
            append(wisdom.tip)
            append("\n\n")
            append(goalLine)
        }

        val builder = NotificationCompat.Builder(context, tone.channelId)
            .setSmallIcon(R.drawable.ic_stat_2027)
            .setContentTitle(title)
            .setContentText(goalLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedBody))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 220, 120, 220))
            .addAction(
                0,
                context.getString(R.string.notification_action_open),
                pendingIntent
            )

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setSound(soundUriForTone(context, tone))
        }

        return try {
            val notificationId = if (isTest) TEST_NOTIFICATION_ID else DAILY_NOTIFICATION_ID
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun playPreview(context: Context, tone: ChimeTone, onFinished: () -> Unit) {
        stopPreview()
        try {
            val player = MediaPlayer.create(context.applicationContext, tone.rawResId)
            if (player == null) {
                onFinished()
                return
            }
            previewPlayer = player
            player.setOnCompletionListener {
                stopPreview()
                onFinished()
            }
            player.setOnErrorListener { _, _, _ ->
                stopPreview()
                onFinished()
                true
            }
            player.start()
        } catch (_: Exception) {
            stopPreview()
            onFinished()
        }
    }

    fun stopPreview() {
        val player = previewPlayer
        previewPlayer = null
        try {
            if (player != null) {
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Exception) {
            // Safe cleanup
        }
    }
}
