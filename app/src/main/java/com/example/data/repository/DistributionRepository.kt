package com.example.data.repository

import com.example.data.local.BatchWithItems
import com.example.data.local.DistributionBatchEntity
import com.example.data.local.DistributionDao
import com.example.data.local.DistributionItemEntity
import com.example.data.local.InvoiceDueStatus
import com.example.data.local.SavedPosEntity
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

sealed class ValidationResult {
  data object Success : ValidationResult()

  data class Error(val message: String) : ValidationResult()
}

data class InvoiceAlert(
  val batchId: Long,
  val batchCode: String,
  val branchName: String,
  val sectorName: String,
  val item: DistributionItemEntity,
  val status: InvoiceDueStatus,
  val daysDelta: Long,
)

class DistributionRepository(private val dao: DistributionDao) {

  val allBatches: Flow<List<BatchWithItems>> = dao.observeAllBatchesWithItems()

  val savedPosList: Flow<List<SavedPosEntity>> = dao.observeSavedPos()

  fun observeBatch(batchId: Long): Flow<BatchWithItems?> = dao.observeBatchById(batchId)

  suspend fun saveBatchHeader(
    existingId: Long? = null,
    batchCode: String,
    branchName: String,
    sectorName: String,
    dispatchedQuantity: Double,
    dispatchDateMillis: Long,
    notes: String,
  ): Pair<ValidationResult, Long?> {
    if (branchName.isBlank()) {
      return ValidationResult.Error("يرجى إدخال أو اختيار اسم الفرع") to null
    }
    if (sectorName.isBlank()) {
      return ValidationResult.Error("يرجى إدخال أو اختيار اسم القطاع") to null
    }
    if (dispatchedQuantity <= 0.0) {
      return ValidationResult.Error("يجب أن تكون الكمية المصروفة من المخازن أكبر من صفر") to null
    }

    if (existingId != null && existingId > 0L) {
      val currentBatch = dao.getBatchByIdOnce(existingId)
      if (currentBatch != null) {
        val alreadySold = currentBatch.totalSoldQuantity
        if (dispatchedQuantity < alreadySold) {
          return ValidationResult.Error(
            "لا يمكن تقليل الكمية المصروفة عن إجمالي الكميات المباعة حالياً (${formatNumber(alreadySold)})"
          ) to null
        }
        val updated =
          currentBatch.batch.copy(
            batchCode = batchCode.trim().ifBlank { currentBatch.batch.batchCode },
            branchName = branchName.trim(),
            sectorName = sectorName.trim(),
            dispatchedQuantity = dispatchedQuantity,
            dispatchDateMillis = dispatchDateMillis,
            notes = notes.trim(),
          )
        dao.updateBatch(updated)
        return ValidationResult.Success to existingId
      }
    }

    val generatedCode =
      batchCode.trim().ifBlank {
        "NR-${(System.currentTimeMillis() % 100000).toString().padStart(5, '0')}"
      }
    val newId =
      dao.insertBatch(
        DistributionBatchEntity(
          batchCode = generatedCode,
          branchName = branchName.trim(),
          sectorName = sectorName.trim(),
          dispatchedQuantity = dispatchedQuantity,
          dispatchDateMillis = dispatchDateMillis,
          notes = notes.trim(),
        )
      )
    return ValidationResult.Success to newId
  }

  suspend fun updateBatchApprovals(
    batchId: Long,
    sectorSupervisorName: String,
    sectorSupervisorSignaturePath: String?,
    branchManagerName: String,
    branchManagerSignaturePath: String?,
  ): ValidationResult {
    val current =
      dao.getBatchByIdOnce(batchId)
        ?: return ValidationResult.Error("تعذر العثور على الدفعة المحددة")
    dao.updateBatch(
      current.batch.copy(
        sectorSupervisorName = sectorSupervisorName.trim(),
        sectorSupervisorSignaturePath = sectorSupervisorSignaturePath,
        branchManagerName = branchManagerName.trim(),
        branchManagerSignaturePath = branchManagerSignaturePath,
      )
    )
    return ValidationResult.Success
  }

  suspend fun deleteBatch(batch: DistributionBatchEntity) {
    dao.deleteBatch(batch)
  }

  suspend fun saveDistributionItem(
    batchId: Long,
    existingItem: DistributionItemEntity? = null,
    posName: String,
    itemName: String,
    soldQuantity: Double,
    invoiceNumber: String,
    totalDueAmount: Double,
    paidAmount: Double,
    agreedDays: Int,
    customDueDateMillis: Long? = null,
  ): ValidationResult {
    if (posName.isBlank()) {
      return ValidationResult.Error("يرجى إدخال اسم نقطة البيع")
    }
    if (itemName.isBlank()) {
      return ValidationResult.Error("يرجى تحديد اسم الصنف")
    }
    if (soldQuantity <= 0.0) {
      return ValidationResult.Error("يجب أن تكون الكمية المباعة أكبر من صفر")
    }
    if (invoiceNumber.isBlank()) {
      return ValidationResult.Error("يرجى إدخال رقم الفاتورة")
    }
    if (totalDueAmount < 0.0) {
      return ValidationResult.Error("إجمالي المبلغ المستحق غير صالح")
    }
    if (paidAmount < 0.0) {
      return ValidationResult.Error("المبلغ المقبوض لا يمكن أن يكون سالباً")
    }
    if (paidAmount > totalDueAmount) {
      return ValidationResult.Error(
        "خطأ مالي: المبلغ المقبوض (${formatNumber(paidAmount)}) لا يمكن أن يتجاوز إجمالي المستحق (${formatNumber(totalDueAmount)})"
      )
    }
    if (agreedDays <= 0 && customDueDateMillis == null) {
      return ValidationResult.Error("يجب تحديد المدة المتفق عليها بالأيام أو تاريخ الاستحقاق")
    }

    val batchWithItems =
      dao.getBatchByIdOnce(batchId)
        ?: return ValidationResult.Error("الدفعة غير موجودة")

    val excludeId = existingItem?.id ?: -1L
    val soldByOthers = dao.getSoldQuantityExcluding(batchId, excludeId)
    val availableInWarehouse = (batchWithItems.batch.dispatchedQuantity - soldByOthers).coerceAtLeast(0.0)

    if (soldQuantity > availableInWarehouse + 1e-6) {
      return ValidationResult.Error(
        "خطأ مخزني: الكمية المباعة (${formatNumber(soldQuantity)}) تتجاوز المتبقي في المخزن (${formatNumber(availableInWarehouse)})"
      )
    }

    val baseDispatchMillis = batchWithItems.batch.dispatchDateMillis
    val resolvedDueMillis =
      customDueDateMillis ?: (baseDispatchMillis + TimeUnit.DAYS.toMillis(agreedDays.toLong()))

    val effectiveAgreedDays =
      if (agreedDays > 0) agreedDays
      else
        TimeUnit.MILLISECONDS.toDays((resolvedDueMillis - baseDispatchMillis).coerceAtLeast(0L))
          .toInt()
          .coerceAtLeast(1)

    if (existingItem != null) {
      dao.updateItem(
        existingItem.copy(
          posName = posName.trim(),
          itemName = itemName.trim(),
          soldQuantity = soldQuantity,
          invoiceNumber = invoiceNumber.trim(),
          totalDueAmount = totalDueAmount,
          paidAmount = paidAmount,
          agreedDays = effectiveAgreedDays,
          dueDateMillis = resolvedDueMillis,
        )
      )
    } else {
      val nextSerial = dao.getMaxSerialForBatch(batchId) + 1
      val newItemId =
        dao.insertItem(
          DistributionItemEntity(
            batchId = batchId,
            serialNumber = nextSerial,
            posName = posName.trim(),
            itemName = itemName.trim(),
            soldQuantity = soldQuantity,
            invoiceNumber = invoiceNumber.trim(),
            totalDueAmount = totalDueAmount,
            paidAmount = paidAmount,
            agreedDays = effectiveAgreedDays,
            dueDateMillis = resolvedDueMillis,
          )
        )
      if (paidAmount > 0.0) {
        dao.insertPayment(
          com.example.data.local.PaymentRecordEntity(
            itemId = newItemId,
            amount = paidAmount,
            paymentDateMillis = System.currentTimeMillis(),
            note = "دفعة مقدمة عند التوزيع",
          )
        )
      }
    }

    dao.upsertSavedPos(
      SavedPosEntity(
        name = posName.trim(),
        branchName = batchWithItems.batch.branchName,
        sectorName = batchWithItems.batch.sectorName,
        lastUsedAtMillis = System.currentTimeMillis(),
      )
    )
    return ValidationResult.Success
  }

  suspend fun addSubsequentPayment(
    item: DistributionItemEntity,
    paymentAmount: Double,
    note: String,
    paymentDateMillis: Long = System.currentTimeMillis(),
  ): ValidationResult {
    if (paymentAmount <= 0.0) {
      return ValidationResult.Error("يجب أن يكون مبلغ السداد أكبر من صفر")
    }
    if (paymentAmount > item.remainingAmount + 1e-6) {
      return ValidationResult.Error(
        "لا يمكن أن يتجاوز السداد المبلغ المتبقي (${formatNumber(item.remainingAmount)})"
      )
    }
    dao.recordSubsequentPayment(
      itemId = item.id,
      paymentAmount = paymentAmount,
      note = note.trim().ifBlank { "دفعة سداد لاحقة" },
      paymentDateMillis = paymentDateMillis,
    )
    return ValidationResult.Success
  }

  suspend fun deleteDistributionItem(item: DistributionItemEntity) {
    dao.deleteItemAndReindex(item)
  }

  companion object {
    fun computeDueStatus(
      item: DistributionItemEntity,
      nowMillis: Long = System.currentTimeMillis(),
    ): InvoiceDueStatus {
      if (item.remainingAmount <= 0.01) return InvoiceDueStatus.SETTLED
      val diffMillis = item.dueDateMillis - nowMillis
      val threeDaysMillis = TimeUnit.DAYS.toMillis(3)
      return when {
        diffMillis < 0L -> InvoiceDueStatus.OVERDUE
        diffMillis <= threeDaysMillis -> InvoiceDueStatus.DUE_SOON
        else -> InvoiceDueStatus.VALID
      }
    }

    fun extractSmartAlerts(
      batches: List<BatchWithItems>,
      nowMillis: Long = System.currentTimeMillis(),
    ): List<InvoiceAlert> {
      val alerts = mutableListOf<InvoiceAlert>()
      for (batchWithItems in batches) {
        for (itemWithPayments in batchWithItems.items) {
          val item = itemWithPayments.item
          val status = computeDueStatus(item, nowMillis)
          if (status == InvoiceDueStatus.OVERDUE || status == InvoiceDueStatus.DUE_SOON) {
            val daysDelta = TimeUnit.MILLISECONDS.toDays(item.dueDateMillis - nowMillis)
            alerts.add(
              InvoiceAlert(
                batchId = batchWithItems.batch.id,
                batchCode = batchWithItems.batch.batchCode,
                branchName = batchWithItems.batch.branchName,
                sectorName = batchWithItems.batch.sectorName,
                item = item,
                status = status,
                daysDelta = daysDelta,
              )
            )
          }
        }
      }
      return alerts.sortedWith(
        compareBy<InvoiceAlert> { it.status != InvoiceDueStatus.OVERDUE }
          .thenBy { it.item.dueDateMillis }
      )
    }

    fun formatNumber(value: Double): String {
      return if (value % 1.0 == 0.0) {
        String.format(java.util.Locale.US, "%,.0f", value)
      } else {
        String.format(java.util.Locale.US, "%,.2f", value)
      }
    }
  }
}
