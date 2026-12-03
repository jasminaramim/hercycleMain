package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.MainActivity
import com.example.core.model.AppLanguage
import com.example.core.model.CustomReminder
import com.example.core.model.CyclePredictionSummary
import com.example.core.model.NotificationPreferences
import java.time.ZoneId

interface AlarmGateway {
  fun schedule(plan: ScheduledReminderPlan)
  fun cancel(notificationId: Int)
}

class AndroidAlarmGateway(private val context: Context) : AlarmGateway {
  private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

  override fun schedule(plan: ScheduledReminderPlan) {
    val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
      putExtra(ReminderBroadcastReceiver.EXTRA_NOTIF_ID, plan.id)
      putExtra(ReminderBroadcastReceiver.EXTRA_TITLE, plan.title)
      putExtra(ReminderBroadcastReceiver.EXTRA_BODY, plan.body)
      putExtra(ReminderBroadcastReceiver.EXTRA_REPEAT_DAILY, plan.repeatDaily)
      putExtra(ReminderBroadcastReceiver.EXTRA_IS_ALARM, plan.isAlarm)
      putExtra(ReminderBroadcastReceiver.EXTRA_STOP_LABEL, plan.stopAlarmLabel)
    }
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      plan.id,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    if (plan.repeatDaily) {
      alarmManager.setInexactRepeating(
        AlarmManager.RTC_WAKEUP,
        plan.triggerAtEpochMs,
        AlarmManager.INTERVAL_DAY,
        pendingIntent,
      )
    } else if (plan.isAlarm) {
      val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
      var scheduledExact = false
      if (canExact) {
        scheduledExact = runCatching {
          val showIntent = PendingIntent.getActivity(
            context,
            plan.id + 100,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
          alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(plan.triggerAtEpochMs, showIntent),
            pendingIntent,
          )
        }.isSuccess
      }
      if (!scheduledExact) {
        alarmManager.setAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          plan.triggerAtEpochMs,
          pendingIntent,
        )
      }
    } else {
      alarmManager.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        plan.triggerAtEpochMs,
        pendingIntent,
      )
    }
  }

  override fun cancel(notificationId: Int) {
    val intent = Intent(context, ReminderBroadcastReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
      context,
      notificationId,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
      pendingIntent.cancel()
    }
  }
}

class SmartNotificationScheduler(
  private val alarmGateway: AlarmGateway,
  private val scheduledIdStore: ScheduledIdStore,
) {
  private val scheduledIdsLock = Any()

  constructor(context: Context) : this(
    alarmGateway = AndroidAlarmGateway(context.applicationContext),
    scheduledIdStore = SharedPrefsScheduledIdStore(context.applicationContext),
  ) {
    ensureNotificationChannel(context.applicationContext)
  }

  fun rescheduleAll(
    prediction: CyclePredictionSummary,
    prefs: NotificationPreferences,
    customReminders: List<CustomReminder>,
    language: AppLanguage,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): List<ScheduledReminderPlan> {
    synchronized(scheduledIdsLock) {
      // Cancel all previously scheduled IDs (prevents duplicates & stale reminders)
      val previousIds = scheduledIdStore.getScheduledIds()
      val idsToCancel = (previousIds + NotificationIdRegistry.cycleNotificationIds).distinct()
      for (id in idsToCancel) {
        alarmGateway.cancel(id)
      }

      val plans = ReminderPlanner.buildPlans(
        prediction = prediction,
        prefs = prefs,
        customReminders = customReminders,
        language = language,
        zoneId = zoneId,
      )

      val activeIds = mutableSetOf<Int>()
      for (plan in plans) {
        if (activeIds.add(plan.id)) {
          alarmGateway.schedule(plan)
        }
      }
      scheduledIdStore.saveScheduledIds(activeIds)
      return plans
    }
  }

  fun cancelAll() {
    synchronized(scheduledIdsLock) {
      val idsToCancel = (scheduledIdStore.getScheduledIds() + NotificationIdRegistry.cycleNotificationIds).distinct()
      for (id in idsToCancel) {
        alarmGateway.cancel(id)
      }
      scheduledIdStore.saveScheduledIds(emptySet())
    }
  }

  companion object {
    const val CHANNEL_ID = "hercycle_reminders"
    const val CHANNEL_ALARM_ID = "hercycle_safety_alarms"

    fun ensureNotificationChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
          val channel = NotificationChannel(
            CHANNEL_ID,
            "HerCycle Wellness Reminders",
            NotificationManager.IMPORTANCE_DEFAULT,
          ).apply {
            description = "Discreet cycle and daily wellness reminders"
          }
          manager.createNotificationChannel(channel)
        }
        if (manager.getNotificationChannel(CHANNEL_ALARM_ID) == null) {
          val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
          val alarmAudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
          val alarmChannel = NotificationChannel(
            CHANNEL_ALARM_ID,
            "HerCycle Period Safety Alarms",
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = "High-priority safety alarms 2 days and 1 day before your expected period"
            setSound(alarmSound, alarmAudioAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 500L, 300L, 500L, 300L, 500L)
            enableLights(true)
          }
          manager.createNotificationChannel(alarmChannel)
        }
      }
    }

    private var activePreviewRingtone: android.media.Ringtone? = null

    fun startAlarmPreview(context: Context) {
      stopAlarmPreview()
      runCatching {
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
          ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val ringtone = RingtoneManager.getRingtone(context.applicationContext, alarmUri)
        if (ringtone != null) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ringtone.isLooping = true
          }
          ringtone.play()
          activePreviewRingtone = ringtone
        }
      }
    }

    fun stopAlarmPreview() {
      runCatching {
        activePreviewRingtone?.stop()
        activePreviewRingtone = null
      }
    }

    fun triggerTestAlarm(
      context: Context,
      language: AppLanguage,
      discreetPrivacyMode: Boolean,
    ) {
      val isBn = language == AppLanguage.BN
      val title = if (isBn) "HerCycle সেফটি অ্যালার্ম" else "HerCycle Safety Alarm"
      val body = when {
        discreetPrivacyMode && isBn -> "আগামী ২ দিনের প্রস্তুতির জন্য প্রয়োজনীয় সামগ্রী সাথে রাখুন।"
        discreetPrivacyMode -> "Safety prep reminder: keep your essentials ready for the next 2 days."
        isBn -> "নিরাপত্তা সতর্কতা: আনুমানিক ১–২ দিনের মধ্যে পিরিয়ড শুরু হতে পারে। প্রস্তুতি রাখুন।"
        else -> "Safety alert: your estimated period may begin in 1–2 days. Keep essentials ready."
      }
      val stopLabel = if (isBn) "অ্যালার্ম বন্ধ করুন" else "Stop Alarm"
      val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
        putExtra(ReminderBroadcastReceiver.EXTRA_NOTIF_ID, NotificationIdRegistry.ID_SAFETY_2_DAYS)
        putExtra(ReminderBroadcastReceiver.EXTRA_TITLE, title)
        putExtra(ReminderBroadcastReceiver.EXTRA_BODY, body)
        putExtra(ReminderBroadcastReceiver.EXTRA_IS_ALARM, true)
        putExtra(ReminderBroadcastReceiver.EXTRA_STOP_LABEL, stopLabel)
      }
      context.sendBroadcast(intent)
    }
  }
}

interface ScheduledIdStore {
  fun getScheduledIds(): Set<Int>
  fun saveScheduledIds(ids: Set<Int>)
}

class SharedPrefsScheduledIdStore(context: Context) : ScheduledIdStore {
  private val prefs = context.getSharedPreferences("hercycle_notif_ids", Context.MODE_PRIVATE)

  override fun getScheduledIds(): Set<Int> {
    return prefs.getStringSet("ids", emptySet())
      ?.mapNotNull { it.toIntOrNull() }
      ?.toSet()
      ?: emptySet()
  }

  override fun saveScheduledIds(ids: Set<Int>) {
    prefs.edit().putStringSet("ids", ids.map { it.toString() }.toSet()).apply()
  }
}
