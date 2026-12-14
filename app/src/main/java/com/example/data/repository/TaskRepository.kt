package com.example.data.repository

import com.example.data.local.FieldTaskDao
import com.example.data.local.FieldTaskEntity
import com.example.data.local.TaskPeriod
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val dao: FieldTaskDao) {

  val allTasks: Flow<List<FieldTaskEntity>> = dao.observeAllTasks()

  fun observeTasksByPeriod(period: TaskPeriod): Flow<List<FieldTaskEntity>> =
    dao.observeTasksByPeriod(period)

  suspend fun saveTask(
    existingTask: FieldTaskEntity? = null,
    title: String,
    description: String,
    periodType: TaskPeriod,
    priority: TaskPriority,
    category: String,
    branchName: String,
    sectorName: String,
    posName: String,
    reminderTimeMillis: Long?,
  ): Pair<ValidationResult, Long?> {
    if (title.isBlank()) {
      return ValidationResult.Error("يرجى إدخال عنوان المهمة") to null
    }
    val entity =
      if (existingTask != null) {
        existingTask.copy(
          title = title.trim(),
          description = description.trim(),
          periodType = periodType,
          priority = priority,
          category = category.trim().ifBlank { "زيارة ميدانية" },
          branchName = branchName.trim(),
          sectorName = sectorName.trim(),
          posName = posName.trim(),
          reminderTimeMillis = reminderTimeMillis,
        )
      } else {
        FieldTaskEntity(
          title = title.trim(),
          description = description.trim(),
          periodType = periodType,
          priority = priority,
          status = TaskStatus.IN_PROGRESS,
          category = category.trim().ifBlank { "زيارة ميدانية" },
          branchName = branchName.trim(),
          sectorName = sectorName.trim(),
          posName = posName.trim(),
          reminderTimeMillis = reminderTimeMillis,
        )
      }
    val id = dao.insertTask(entity)
    return ValidationResult.Success to (if (existingTask != null) existingTask.id else id)
  }

  suspend fun cycleTaskStatus(task: FieldTaskEntity): TaskStatus {
    val next =
      when (task.status) {
        TaskStatus.IN_PROGRESS -> TaskStatus.COMPLETED
        TaskStatus.COMPLETED -> TaskStatus.POSTPONED
        TaskStatus.POSTPONED -> TaskStatus.IN_PROGRESS
      }
    dao.updateTaskStatus(task.id, next)
    return next
  }

  suspend fun setTaskStatus(taskId: Long, status: TaskStatus) {
    dao.updateTaskStatus(taskId, status)
  }

  suspend fun deleteTask(task: FieldTaskEntity) {
    dao.deleteTask(task)
  }
}
