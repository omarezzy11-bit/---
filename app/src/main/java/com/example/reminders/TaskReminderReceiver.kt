package com.example.reminders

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
import com.example.MainActivity
import com.example.R

object TaskReminderScheduler {
  const val CHANNEL_ID = "alraheeq_task_reminders"
  const val EXTRA_TASK_ID = "extra_task_id"
  const val EXTRA_TITLE = "extra_title"
  const val EXTRA_BODY = "extra_body"

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            "تذكيرات المهام الميدانية - الرحيق",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "تنبيهات مواعيد التحصيل والزيارات الميدانية والجرد"
          }
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      manager.createNotificationChannel(channel)
    }
  }

  fun scheduleReminder(
    context: Context,
    taskId: Long,
    title: String,
    body: String,
    triggerAtMillis: Long,
  ) {
    ensureNotificationChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = buildPendingIntent(context, taskId, title, body)
    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
  }

  fun cancelReminder(context: Context, taskId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pendingIntent = buildPendingIntent(context, taskId, "", "")
    alarmManager.cancel(pendingIntent)
  }

  private fun buildPendingIntent(
    context: Context,
    taskId: Long,
    title: String,
    body: String,
  ): PendingIntent {
    val intent =
      Intent(context, TaskReminderReceiver::class.java).apply {
        putExtra(EXTRA_TASK_ID, taskId)
        putExtra(EXTRA_TITLE, title)
        putExtra(EXTRA_BODY, body)
      }
    return PendingIntent.getBroadcast(
      context,
      taskId.toInt(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}

class TaskReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    TaskReminderScheduler.ensureNotificationChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val taskId = intent.getLongExtra(TaskReminderScheduler.EXTRA_TASK_ID, 0L)
    val title = intent.getStringExtra(TaskReminderScheduler.EXTRA_TITLE) ?: "تذكير مهمة - الرحيق"
    val body = intent.getStringExtra(TaskReminderScheduler.EXTRA_BODY) ?: "موعد تنفيذ المهمة الميدانية"

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        taskId.toInt(),
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, TaskReminderScheduler.CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    NotificationManagerCompat.from(context).notify(taskId.toInt(), notification)
  }
}
