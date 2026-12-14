package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.FieldTaskEntity
import com.example.data.local.ReferenceCatalog
import com.example.data.local.SavedPosEntity
import com.example.data.local.TaskPeriod
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.repository.ValidationResult
import com.example.ui.components.DatePickerField
import com.example.ui.components.EditableDropdownField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormatUtils
import com.example.ui.components.TaskPriorityChip
import com.example.ui.components.TaskStatusBadge
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import java.util.Calendar

@Composable
fun TasksScreen(
  tasks: List<FieldTaskEntity>,
  savedPosList: List<SavedPosEntity>,
  showCreateDialogInitially: Boolean,
  onConsumeCreateTrigger: () -> Unit,
  onSaveTask: (
    existingTask: FieldTaskEntity?,
    title: String,
    description: String,
    periodType: TaskPeriod,
    priority: TaskPriority,
    category: String,
    branchName: String,
    sectorName: String,
    posName: String,
    reminderTimeMillis: Long?,
    onResult: (ValidationResult) -> Unit,
  ) -> Unit,
  onCycleTaskStatus: (FieldTaskEntity) -> Unit,
  onDeleteTask: (FieldTaskEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  val activePeriod = if (selectedTab == 0) TaskPeriod.DAILY else TaskPeriod.WEEKLY

  var showTaskDialog by remember(showCreateDialogInitially) {
    mutableStateOf(showCreateDialogInitially)
  }
  var editingTask by remember { mutableStateOf<FieldTaskEntity?>(null) }

  val periodTasks =
    remember(tasks, activePeriod) { tasks.filter { it.periodType == activePeriod } }
  val completedCount = periodTasks.count { it.status == TaskStatus.COMPLETED }
  val inProgressCount = periodTasks.count { it.status == TaskStatus.IN_PROGRESS }
  val postponedCount = periodTasks.count { it.status == TaskStatus.POSTPONED }
  val completionRatio =
    if (periodTasks.isEmpty()) 0f else (completedCount.toFloat() / periodTasks.size.toFloat())
  val animatedProgress by animateFloatAsState(targetValue = completionRatio, label = "taskProgress")

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingTask = null
          showTaskDialog = true
        },
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        modifier = Modifier.testTag("add_task_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "إضافة مهمة جديدة")
      }
    },
  ) { innerPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(
          text = "المهام اليومية والأسبوعية",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "تنظيم الزيارات الميدانية ومتابعة التحصيل والجرد بالتنبيهات المحلية",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      TabRow(selectedTabIndex = selectedTab) {
        Tab(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          text = { Text(TaskPeriod.DAILY.arabicLabel, fontWeight = FontWeight.Bold) },
          modifier = Modifier.testTag("daily_tasks_tab"),
        )
        Tab(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          text = { Text(TaskPeriod.WEEKLY.arabicLabel, fontWeight = FontWeight.Bold) },
          modifier = Modifier.testTag("weekly_tasks_tab"),
        )
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Progress Summary Card
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            tonalElevation = 2.dp,
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "نسبة إنجاز ${activePeriod.arabicLabel}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${(completionRatio * 100).toInt()}%",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = EmeraldDeep,
                )
              }
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth(animatedProgress)
                      .height(10.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .background(StatusSuccess)
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text("مكتملة: $completedCount", style = MaterialTheme.typography.labelMedium, color = StatusSuccess)
                Text("قيد التنفيذ: $inProgressCount", style = MaterialTheme.typography.labelMedium)
                Text("مؤجلة: $postponedCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }

        if (periodTasks.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.TaskAlt,
              title = "لا توجد مهام في ${activePeriod.arabicLabel}",
              message = "أضف مهمة جديدة لمتابعة التحصيل أو الزيارات الميدانية أو الجرد المخزني مع تفعيل التذكير.",
              actionLabel = "إضافة مهمة جديدة",
              onAction = {
                editingTask = null
                showTaskDialog = true
              },
            )
          }
        } else {
          items(periodTasks, key = { it.id }) { task ->
            TaskCard(
              task = task,
              onToggleStatus = { onCycleTaskStatus(task) },
              onEdit = {
                editingTask = task
                showTaskDialog = true
              },
              onDelete = { onDeleteTask(task) },
            )
          }
        }
      }
    }
  }

  if (showTaskDialog) {
    TaskEditorDialog(
      existingTask = editingTask,
      defaultPeriod = activePeriod,
      savedPosSuggestions = savedPosList.map { it.name }.distinct(),
      onDismiss = {
        showTaskDialog = false
        onConsumeCreateTrigger()
      },
      onConfirm = { title, desc, period, priority, cat, branch, sector, pos, reminder, onError ->
        onSaveTask(editingTask, title, desc, period, priority, cat, branch, sector, pos, reminder) {
          res ->
          when (res) {
            is ValidationResult.Success -> {
              showTaskDialog = false
              onConsumeCreateTrigger()
            }
            is ValidationResult.Error -> onError(res.message)
          }
        }
      },
    )
  }
}

@Composable
private fun TaskCard(
  task: FieldTaskEntity,
  onToggleStatus: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val isDone = task.status == TaskStatus.COMPLETED
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("task_card_${task.id}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    tonalElevation = 1.dp,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = task.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
            color =
              if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
              else MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = task.category,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        TaskStatusBadge(
          status = task.status,
          onClick = onToggleStatus,
          testTag = "task_status_badge_${task.id}",
        )
      }

      if (task.description.isNotBlank()) {
        Text(
          text = task.description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      val locationSummary =
        listOf(task.branchName, task.sectorName, task.posName)
          .filter { it.isNotBlank() }
          .joinToString(" • ")

      if (locationSummary.isNotBlank()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            Icons.Rounded.LocationOn,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = EmeraldDeep,
          )
          Text(
            text = locationSummary,
            style = MaterialTheme.typography.bodySmall,
            color = EmeraldDeep,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TaskPriorityChip(priority = task.priority)
          if (task.reminderTimeMillis != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Rounded.Alarm,
                contentDescription = "تذكير",
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(3.dp))
              Text(
                text = FormatUtils.formatDateTime(task.reminderTimeMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
        Row {
          IconButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = "تعديل المهمة", modifier = Modifier.size(19.dp))
          }
          IconButton(onClick = onDelete) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "حذف المهمة",
              tint = StatusDanger.copy(alpha = 0.75f),
              modifier = Modifier.size(19.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorDialog(
  existingTask: FieldTaskEntity?,
  defaultPeriod: TaskPeriod,
  savedPosSuggestions: List<String>,
  onDismiss: () -> Unit,
  onConfirm: (
    title: String,
    description: String,
    periodType: TaskPeriod,
    priority: TaskPriority,
    category: String,
    branchName: String,
    sectorName: String,
    posName: String,
    reminderTimeMillis: Long?,
    onError: (String) -> Unit,
  ) -> Unit,
) {
  val context = LocalContext.current
  var title by remember { mutableStateOf(existingTask?.title ?: "") }
  var description by remember { mutableStateOf(existingTask?.description ?: "") }
  var period by remember { mutableStateOf(existingTask?.periodType ?: defaultPeriod) }
  var priority by remember { mutableStateOf(existingTask?.priority ?: TaskPriority.MEDIUM) }
  var category by remember {
    mutableStateOf(existingTask?.category ?: ReferenceCatalog.taskCategories.first())
  }
  var branchName by remember { mutableStateOf(existingTask?.branchName ?: "") }
  var sectorName by remember { mutableStateOf(existingTask?.sectorName ?: "") }
  var posName by remember { mutableStateOf(existingTask?.posName ?: "") }

  var enableReminder by remember { mutableStateOf(existingTask?.reminderTimeMillis != null) }
  val initialReminder = existingTask?.reminderTimeMillis ?: (System.currentTimeMillis() + 3600_000L)
  var reminderDateMillis by remember { mutableLongStateOf(initialReminder) }
  val initCal = remember(initialReminder) { Calendar.getInstance().apply { timeInMillis = initialReminder } }
  var reminderHour by remember { mutableIntStateOf(initCal.get(Calendar.HOUR_OF_DAY)) }
  var reminderMinute by remember { mutableIntStateOf(initCal.get(Calendar.MINUTE)) }
  var showTimePicker by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  val notificationPermLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      enableReminder = granted
    }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (existingTask == null) "إضافة مهمة جديدة" else "تعديل المهمة",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان المهمة *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("التفاصيل / الوصف") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TaskPeriod.entries.forEach { p ->
            val selected = p == period
            Surface(
              shape = RoundedCornerShape(10.dp),
              color =
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.weight(1f).clickable { period = p },
            ) {
              Text(
                text = p.arabicLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
              )
            }
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TaskPriority.entries.forEach { pr ->
            val selected = pr == priority
            Surface(
              shape = RoundedCornerShape(10.dp),
              color =
                if (selected) MaterialTheme.colorScheme.secondaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.weight(1f).clickable { priority = pr },
            ) {
              Text(
                text = pr.arabicLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
              )
            }
          }
        }
        EditableDropdownField(
          label = "نوع المهمة",
          value = category,
          onValueChange = { category = it },
          suggestions = ReferenceCatalog.taskCategories,
        )
        EditableDropdownField(
          label = "ربط بفرع (اختياري)",
          value = branchName,
          onValueChange = { branchName = it },
          suggestions = ReferenceCatalog.southernAndEasternBranches,
        )
        EditableDropdownField(
          label = "ربط بنقطة بيع (اختياري)",
          value = posName,
          onValueChange = { posName = it },
          suggestions = savedPosSuggestions,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("تفعيل تذكير محلي", style = MaterialTheme.typography.titleSmall)
          Switch(
            checked = enableReminder,
            onCheckedChange = { checked ->
              if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPerm =
                  ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                if (!hasPerm) {
                  notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  enableReminder = true
                }
              } else {
                enableReminder = checked
              }
            },
          )
        }

        if (enableReminder) {
          DatePickerField(
            label = "تاريخ التذكير",
            selectedMillis = reminderDateMillis,
            onDateSelected = { reminderDateMillis = it },
          )
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { showTimePicker = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("وقت التذكير", style = MaterialTheme.typography.bodyMedium)
              Text(
                text = String.format(java.util.Locale.US, "%02d:%02d", reminderHour, reminderMinute),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        if (errorText != null) {
          Text(
            text = errorText!!,
            color = StatusDanger,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val resolvedReminder =
            if (enableReminder) {
              val cal = Calendar.getInstance().apply {
                timeInMillis = reminderDateMillis
                set(Calendar.HOUR_OF_DAY, reminderHour)
                set(Calendar.MINUTE, reminderMinute)
                set(Calendar.SECOND, 0)
              }
              cal.timeInMillis
            } else null

          onConfirm(
            title,
            description,
            period,
            priority,
            category,
            branchName,
            sectorName,
            posName,
            resolvedReminder,
          ) { err -> errorText = err }
        },
        modifier = Modifier.testTag("save_task_button"),
      ) {
        Text("حفظ المهمة")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )

  if (showTimePicker) {
    val timeState = rememberTimePickerState(initialHour = reminderHour, initialMinute = reminderMinute)
    AlertDialog(
      onDismissRequest = { showTimePicker = false },
      title = { Text("تحديد وقت التذكير") },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        Button(
          onClick = {
            reminderHour = timeState.hour
            reminderMinute = timeState.minute
            showTimePicker = false
          }
        ) {
          Text("موافق")
        }
      },
      dismissButton = {
        TextButton(onClick = { showTimePicker = false }) { Text("إلغاء") }
      },
    )
  }
}
