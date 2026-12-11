package com.englishlearning.app.notification

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.englishlearning.app.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StudyReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun ensureChannel() {
        val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = mgr.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Nhắc nhở giờ học TOEIC 990",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo nhắc nhở tự động khi đến giờ học mỗi ngày."
                enableVibration(true)
            }
            mgr.createNotificationChannel(ch)
        }
    }

    fun scheduleDailyReminder(hour: Int, minute: Int) {
        ensureChannel()
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildAlarmPendingIntent(context)

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis + 1_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmMgr.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            target.timeInMillis,
            pi
        )
    }

    fun cancelDailyReminder() {
        val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmMgr.cancel(buildAlarmPendingIntent(context))
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun sendReminderNotificationNow(isTest: Boolean = false) {
        ensureChannel()
        if (!hasNotificationPermission()) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isTest) "TOEIC 990 · Thử thông báo nhắc học" else "Đến giờ học TOEIC 990 rồi!"
        val body = if (isTest) {
            "Thông báo đã sẵn sàng! Hệ thống sẽ nhắc bạn đúng giờ mỗi ngày."
        } else {
            val goalPrefs = context.getSharedPreferences("toeic990_study_goals", Context.MODE_PRIVATE)
            val dailyTarget = goalPrefs.getInt("daily_target_xp", 50)
            val vocabPrefs = context.getSharedPreferences("toeic990_vocab_roadmap", Context.MODE_PRIVATE)
            val lastUnit = vocabPrefs.getInt("unit_index", 0) + 1
            val lastWord = vocabPrefs.getString("word_lemma", null)
            if (!lastWord.isNullOrBlank()) {
                "Mục tiêu hôm nay $dailyTarget XP — vào học tiếp Unit $lastUnit (từ \"$lastWord\") với FSRS nhé!"
            } else {
                "Vào học 10 phút để hoàn thành mục tiêu $dailyTarget XP hôm nay nhé!"
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    companion object {
        const val CHANNEL_ID = "toeic990_study_reminder"
        const val NOTIFICATION_ID = 9901

        fun buildAlarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, StudyReminderReceiver::class.java)
            return PendingIntent.getBroadcast(
                context,
                9902,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences("toeic990_study_goals", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("reminder_enabled", false)
        if (!enabled) return

        val scheduler = StudyReminderScheduler(context.applicationContext)
        scheduler.sendReminderNotificationNow(isTest = false)

        val hour = prefs.getInt("reminder_hour", 20)
        val minute = prefs.getInt("reminder_minute", 0)
        scheduler.scheduleDailyReminder(hour, minute)
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences("toeic990_study_goals", Context.MODE_PRIVATE)
        if (prefs.getBoolean("reminder_enabled", false)) {
            val hour = prefs.getInt("reminder_hour", 20)
            val minute = prefs.getInt("reminder_minute", 0)
            StudyReminderScheduler(context.applicationContext).scheduleDailyReminder(hour, minute)
        }
    }
}
