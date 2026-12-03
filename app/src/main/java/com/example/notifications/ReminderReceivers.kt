package com.example.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.cycle.CycleCalculationEngine
import com.example.core.database.HerCycleDatabase
import com.example.core.preferences.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZoneId

class ReminderBroadcastReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    SmartNotificationScheduler.ensureNotificationChannel(context)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, NotificationIdRegistry.ID_UPCOMING_PERIOD)
    val title = intent.getStringExtra(EXTRA_TITLE) ?: "HerCycle"
    val body = intent.getStringExtra(EXTRA_BODY) ?: "Your wellness reminder is ready."
    val isAlarm = intent.getBooleanExtra(EXTRA_IS_ALARM, false)
    val stopLabel = intent.getStringExtra(EXTRA_STOP_LABEL) ?: "Stop Alarm"

    val tapIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val tapPendingIntent = PendingIntent.getActivity(
      context,
      notifId,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val channelId = if (isAlarm) SmartNotificationScheduler.CHANNEL_ALARM_ID else SmartNotificationScheduler.CHANNEL_ID
    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.mipmap.ic_launcher_round)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(if (isAlarm) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(tapPendingIntent)

    if (isAlarm) {
      val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val stopIntent = Intent(context, AlarmDismissReceiver::class.java).apply {
        putExtra(EXTRA_NOTIF_ID, notifId)
      }
      val stopPendingIntent = PendingIntent.getBroadcast(
        context,
        notifId + 5000,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      builder
        .setCategory(NotificationCompat.CATEGORY_ALARM)
        .setSound(alarmSound, AudioManager.STREAM_ALARM)
        .setVibrate(longArrayOf(0L, 500L, 300L, 500L, 300L, 500L))
        .addAction(0, stopLabel, stopPendingIntent)
    }

    val notification = builder.build().apply {
      if (isAlarm) {
        flags = flags or Notification.FLAG_INSISTENT
      }
    }

    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.notify(notifId, notification)
  }

  companion object {
    const val EXTRA_NOTIF_ID = "extra_notif_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_REPEAT_DAILY = "extra_repeat_daily"
    const val EXTRA_IS_ALARM = "extra_is_alarm"
    const val EXTRA_STOP_LABEL = "extra_stop_label"
  }
}

class AlarmDismissReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val notifId = intent.getIntExtra(ReminderBroadcastReceiver.EXTRA_NOTIF_ID, NotificationIdRegistry.ID_SAFETY_2_DAYS)
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    manager.cancel(notifId)
  }
}

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (
      action != Intent.ACTION_BOOT_COMPLETED &&
      action != Intent.ACTION_TIMEZONE_CHANGED &&
      action != Intent.ACTION_TIME_CHANGED
    ) {
      return
    }

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val db = HerCycleDatabase.getInstance(context.applicationContext)
        val settingsRepo = SettingsRepository(context.applicationContext)
        val scheduler = SmartNotificationScheduler(context.applicationContext)

        val settings = settingsRepo.getCycleSettingsOnce()
        val notifPrefs = settingsRepo.getNotificationPreferencesOnce()
        val periods = db.periodDao().getActivePeriodsOnce().map { it.toDomain() }
        val logs = db.dailyLogDao().getActiveDailyLogsOnce().map { it.toDomain() }
        val customReminders = db.customReminderDao().getRemindersOnce().map { it.toDomain() }

        val zoneId = ZoneId.systemDefault()
        val prediction = CycleCalculationEngine.analyze(periods, logs, settings, zoneId)
        scheduler.rescheduleAll(
          prediction = prediction,
          prefs = notifPrefs,
          customReminders = customReminders,
          language = settings.language,
          zoneId = zoneId,
        )
      } finally {
        pendingResult.finish()
      }
    }
  }
}
