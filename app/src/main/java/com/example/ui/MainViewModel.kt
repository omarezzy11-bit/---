package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BatchWithItems
import com.example.data.local.DistributionBatchEntity
import com.example.data.local.DistributionItemEntity
import com.example.data.local.FieldTaskEntity
import com.example.data.local.ReportPeriodFilter
import com.example.data.local.ReportTypeFilter
import com.example.data.local.SavedPosEntity
import com.example.data.local.TaskPeriod
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.data.repository.DistributionRepository
import com.example.data.repository.InvoiceAlert
import com.example.data.repository.TaskRepository
import com.example.data.repository.ValidationResult
import com.example.reminders.TaskReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class DashboardKpiState(
  val totalDispatchedQty: Double = 0.0,
  val totalSoldQty: Double = 0.0,
  val remainingWarehouseQty: Double = 0.0,
  val totalDueAmount: Double = 0.0,
  val totalPaidAmount: Double = 0.0,
  val totalRemainingAmount: Double = 0.0,
  val activeBatchCount: Int = 0,
  val alerts: List<InvoiceAlert> = emptyList(),
  val pendingTasksCount: Int = 0,
)

data class ReportsFilterState(
  val periodFilter: ReportPeriodFilter = ReportPeriodFilter.MONTHLY,
  val customStartMillis: Long = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30),
  val customEndMillis: Long = System.currentTimeMillis(),
  val branchFilter: String = "الكل",
  val sectorFilter: String = "الكل",
  val reportType: ReportTypeFilter = ReportTypeFilter.DISTRIBUTION_SALES,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val db = AppDatabase.getInstance(application)
  private val distributionRepo = DistributionRepository(db.distributionDao())
  private val taskRepo = TaskRepository(db.fieldTaskDao())

  val allBatches: StateFlow<List<BatchWithItems>> =
    distributionRepo.allBatches.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val savedPosList: StateFlow<List<SavedPosEntity>> =
    distributionRepo.savedPosList.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allTasks: StateFlow<List<FieldTaskEntity>> =
    taskRepo.allTasks.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val dashboardKpis: StateFlow<DashboardKpiState> =
    combine(allBatches, allTasks) { batches, tasks ->
      val dispatched = batches.sumOf { it.batch.dispatchedQuantity }
      val sold = batches.sumOf { it.totalSoldQuantity }
      val remainingQty = (dispatched - sold).coerceAtLeast(0.0)
      val due = batches.sumOf { it.totalDueAmount }
      val paid = batches.sumOf { it.totalPaidAmount }
      val remainingAmt = (due - paid).coerceAtLeast(0.0)
      val alerts = DistributionRepository.extractSmartAlerts(batches)
      val pendingTasks = tasks.count { it.status != TaskStatus.COMPLETED }
      DashboardKpiState(
        totalDispatchedQty = dispatched,
        totalSoldQty = sold,
        remainingWarehouseQty = remainingQty,
        totalDueAmount = due,
        totalPaidAmount = paid,
        totalRemainingAmount = remainingAmt,
        activeBatchCount = batches.size,
        alerts = alerts,
        pendingTasksCount = pendingTasks,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = DashboardKpiState(),
    )

  private val _selectedBatchId = MutableStateFlow<Long?>(null)
  val selectedBatchId: StateFlow<Long?> = _selectedBatchId.asStateFlow()

  val selectedBatch: StateFlow<BatchWithItems?> =
    combine(allBatches, _selectedBatchId) { batches, id ->
      if (id == null) null else batches.firstOrNull { it.batch.id == id }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = null,
    )

  private val _reportFilters = MutableStateFlow(ReportsFilterState())
  val reportFilters: StateFlow<ReportsFilterState> = _reportFilters.asStateFlow()

  private val _uiMessage = MutableStateFlow<String?>(null)
  val uiMessage: StateFlow<String?> = _uiMessage.asStateFlow()

  fun clearMessage() {
    _uiMessage.value = null
  }

  fun postMessage(msg: String) {
    _uiMessage.value = msg
  }

  fun openBatch(batchId: Long?) {
    _selectedBatchId.value = batchId
  }

  fun saveBatchHeader(
    existingId: Long?,
    batchCode: String,
    branchName: String,
    sectorName: String,
    dispatchedQuantity: Double,
    dispatchDateMillis: Long,
    notes: String,
    onResult: (ValidationResult, Long?) -> Unit,
  ) {
    viewModelScope.launch {
      val (result, newId) =
        distributionRepo.saveBatchHeader(
          existingId = existingId,
          batchCode = batchCode,
          branchName = branchName,
          sectorName = sectorName,
          dispatchedQuantity = dispatchedQuantity,
          dispatchDateMillis = dispatchDateMillis,
          notes = notes,
        )
      if (result is ValidationResult.Success && newId != null) {
        _selectedBatchId.value = newId
      }
      onResult(result, newId)
    }
  }

  fun updateBatchApprovals(
    batchId: Long,
    sectorSupervisorName: String,
    sectorSupervisorSignaturePath: String?,
    branchManagerName: String,
    branchManagerSignaturePath: String?,
  ) {
    viewModelScope.launch {
      val res =
        distributionRepo.updateBatchApprovals(
          batchId = batchId,
          sectorSupervisorName = sectorSupervisorName,
          sectorSupervisorSignaturePath = sectorSupervisorSignaturePath,
          branchManagerName = branchManagerName,
          branchManagerSignaturePath = branchManagerSignaturePath,
        )
      if (res is ValidationResult.Success) {
        _uiMessage.value = "تم حفظ بيانات التوثيق والاعتماد بنجاح"
      } else if (res is ValidationResult.Error) {
        _uiMessage.value = res.message
      }
    }
  }

  fun deleteBatch(batch: DistributionBatchEntity) {
    viewModelScope.launch {
      distributionRepo.deleteBatch(batch)
      if (_selectedBatchId.value == batch.id) {
        _selectedBatchId.value = null
      }
      _uiMessage.value = "تم حذف الدفعة"
    }
  }

  fun saveDistributionItem(
    batchId: Long,
    existingItem: DistributionItemEntity?,
    posName: String,
    itemName: String,
    soldQuantity: Double,
    invoiceNumber: String,
    totalDueAmount: Double,
    paidAmount: Double,
    agreedDays: Int,
    customDueDateMillis: Long?,
    onResult: (ValidationResult) -> Unit,
  ) {
    viewModelScope.launch {
      val result =
        distributionRepo.saveDistributionItem(
          batchId = batchId,
          existingItem = existingItem,
          posName = posName,
          itemName = itemName,
          soldQuantity = soldQuantity,
          invoiceNumber = invoiceNumber,
          totalDueAmount = totalDueAmount,
          paidAmount = paidAmount,
          agreedDays = agreedDays,
          customDueDateMillis = customDueDateMillis,
        )
      onResult(result)
    }
  }

  fun addSubsequentPayment(
    item: DistributionItemEntity,
    paymentAmount: Double,
    note: String,
    onResult: (ValidationResult) -> Unit,
  ) {
    viewModelScope.launch {
      val res = distributionRepo.addSubsequentPayment(item, paymentAmount, note)
      if (res is ValidationResult.Success) {
        _uiMessage.value = "تم تسجيل دفعة السداد وتحديث الرصيد"
      }
      onResult(res)
    }
  }

  fun deleteDistributionItem(item: DistributionItemEntity) {
    viewModelScope.launch {
      distributionRepo.deleteDistributionItem(item)
      _uiMessage.value = "تم حذف السجل وإعادة ترقيم التسلسل"
    }
  }

  fun saveTask(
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
  ) {
    viewModelScope.launch {
      val (res, savedId) =
        taskRepo.saveTask(
          existingTask = existingTask,
          title = title,
          description = description,
          periodType = periodType,
          priority = priority,
          category = category,
          branchName = branchName,
          sectorName = sectorName,
          posName = posName,
          reminderTimeMillis = reminderTimeMillis,
        )
      if (res is ValidationResult.Success && savedId != null) {
        if (reminderTimeMillis != null && reminderTimeMillis > System.currentTimeMillis()) {
          TaskReminderScheduler.scheduleReminder(
            context = getApplication(),
            taskId = savedId,
            title = title.trim(),
            body =
              buildString {
                append(category)
                if (branchName.isNotBlank()) append(" • $branchName")
                if (posName.isNotBlank()) append(" ($posName)")
              },
            triggerAtMillis = reminderTimeMillis,
          )
        } else {
          TaskReminderScheduler.cancelReminder(getApplication(), savedId)
        }
        _uiMessage.value = "تم حفظ المهمة بنجاح"
      }
      onResult(res)
    }
  }

  fun cycleTaskStatus(task: FieldTaskEntity) {
    viewModelScope.launch {
      val next = taskRepo.cycleTaskStatus(task)
      if (next == TaskStatus.COMPLETED) {
        TaskReminderScheduler.cancelReminder(getApplication(), task.id)
      }
    }
  }

  fun setTaskStatus(task: FieldTaskEntity, status: TaskStatus) {
    viewModelScope.launch {
      taskRepo.setTaskStatus(task.id, status)
      if (status == TaskStatus.COMPLETED) {
        TaskReminderScheduler.cancelReminder(getApplication(), task.id)
      }
    }
  }

  fun deleteTask(task: FieldTaskEntity) {
    viewModelScope.launch {
      TaskReminderScheduler.cancelReminder(getApplication(), task.id)
      taskRepo.deleteTask(task)
      _uiMessage.value = "تم حذف المهمة"
    }
  }

  fun updateReportFilters(transform: (ReportsFilterState) -> ReportsFilterState) {
    _reportFilters.update(transform)
  }

  val filteredBatchesForReport: StateFlow<List<BatchWithItems>> =
    combine(allBatches, reportFilters) { batches, filter ->
      val (startMillis, endMillis) = resolveReportDateRange(filter)
      batches.filter { bwi ->
        val matchesDate = bwi.batch.dispatchDateMillis in startMillis..endMillis
        val matchesBranch =
          filter.branchFilter == "الكل" || bwi.batch.branchName == filter.branchFilter
        val matchesSector =
          filter.sectorFilter == "الكل" || bwi.batch.sectorName == filter.sectorFilter
        matchesDate && matchesBranch && matchesSector
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val filteredTasksForReport: StateFlow<List<FieldTaskEntity>> =
    combine(allTasks, reportFilters) { tasks, filter ->
      val (startMillis, endMillis) = resolveReportDateRange(filter)
      tasks.filter { task ->
        val matchesDate = task.createdAtMillis in startMillis..endMillis
        val matchesBranch =
          filter.branchFilter == "الكل" || task.branchName == filter.branchFilter
        val matchesSector =
          filter.sectorFilter == "الكل" || task.sectorName == filter.sectorFilter
        matchesDate && matchesBranch && matchesSector
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val availableBranches: StateFlow<List<String>> =
    allBatches
      .map { batches ->
        listOf("الكل") + batches.map { it.batch.branchName }.filter { it.isNotBlank() }.distinct()
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("الكل"))

  val availableSectors: StateFlow<List<String>> =
    allBatches
      .map { batches ->
        listOf("الكل") + batches.map { it.batch.sectorName }.filter { it.isNotBlank() }.distinct()
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("الكل"))

  fun resolveReportDateRange(filter: ReportsFilterState): Pair<Long, Long> {
    val now = System.currentTimeMillis()
    return when (filter.periodFilter) {
      ReportPeriodFilter.WEEKLY -> (now - TimeUnit.DAYS.toMillis(7)) to (now + TimeUnit.DAYS.toMillis(1))
      ReportPeriodFilter.MONTHLY -> (now - TimeUnit.DAYS.toMillis(30)) to (now + TimeUnit.DAYS.toMillis(1))
      ReportPeriodFilter.CUSTOM ->
        minOf(filter.customStartMillis, filter.customEndMillis) to
          (maxOf(filter.customStartMillis, filter.customEndMillis) + TimeUnit.DAYS.toMillis(1))
    }
  }
}
