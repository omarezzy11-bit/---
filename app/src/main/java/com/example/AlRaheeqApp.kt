package com.example

import android.app.Application
import com.example.reminders.TaskReminderScheduler

class AlRaheeqApp : Application() {
  override fun onCreate() {
    super.onCreate()
    TaskReminderScheduler.ensureNotificationChannel(this)
  }
}
