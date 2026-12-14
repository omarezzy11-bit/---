package com.example.data.local

import androidx.room.TypeConverter

class Converters {
  @TypeConverter fun fromTaskPeriod(value: TaskPeriod): String = value.name

  @TypeConverter
  fun toTaskPeriod(value: String): TaskPeriod =
    runCatching { TaskPeriod.valueOf(value) }.getOrDefault(TaskPeriod.DAILY)

  @TypeConverter fun fromTaskPriority(value: TaskPriority): String = value.name

  @TypeConverter
  fun toTaskPriority(value: String): TaskPriority =
    runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.MEDIUM)

  @TypeConverter fun fromTaskStatus(value: TaskStatus): String = value.name

  @TypeConverter
  fun toTaskStatus(value: String): TaskStatus =
    runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.IN_PROGRESS)
}
