package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "batches")
data class DistributionBatchEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val batchCode: String,
  val branchName: String,
  val sectorName: String,
  val dispatchedQuantity: Double,
  val dispatchDateMillis: Long,
  val sectorSupervisorName: String = "",
  val sectorSupervisorSignaturePath: String? = null,
  val branchManagerName: String = "",
  val branchManagerSignaturePath: String? = null,
  val notes: String = "",
  val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "distribution_items",
  foreignKeys =
    [
      ForeignKey(
        entity = DistributionBatchEntity::class,
        parentColumns = ["id"],
        childColumns = ["batchId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["batchId"])],
)
data class DistributionItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val batchId: Long,
  val serialNumber: Int,
  val posName: String,
  val itemName: String,
  val soldQuantity: Double,
  val invoiceNumber: String,
  val totalDueAmount: Double,
  val paidAmount: Double,
  val agreedDays: Int,
  val dueDateMillis: Long,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val remainingAmount: Double
    get() = (totalDueAmount - paidAmount).coerceAtLeast(0.0)
}

@Entity(
  tableName = "payment_records",
  foreignKeys =
    [
      ForeignKey(
        entity = DistributionItemEntity::class,
        parentColumns = ["id"],
        childColumns = ["itemId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index(value = ["itemId"])],
)
data class PaymentRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val itemId: Long,
  val amount: Double,
  val paymentDateMillis: Long = System.currentTimeMillis(),
  val note: String = "",
)

@Entity(tableName = "saved_pos", indices = [Index(value = ["name"], unique = true)])
data class SavedPosEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val name: String,
  val branchName: String,
  val sectorName: String,
  val lastUsedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "field_tasks")
data class FieldTaskEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val description: String = "",
  val periodType: TaskPeriod,
  val priority: TaskPriority,
  val status: TaskStatus = TaskStatus.IN_PROGRESS,
  val category: String,
  val branchName: String = "",
  val sectorName: String = "",
  val posName: String = "",
  val reminderTimeMillis: Long? = null,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

data class DistributionItemWithPayments(
  @Embedded val item: DistributionItemEntity,
  @Relation(parentColumn = "id", entityColumn = "itemId") val payments: List<PaymentRecordEntity>,
)

data class BatchWithItems(
  @Embedded val batch: DistributionBatchEntity,
  @Relation(entity = DistributionItemEntity::class, parentColumn = "id", entityColumn = "batchId")
  val items: List<DistributionItemWithPayments>,
) {
  val totalSoldQuantity: Double
    get() = items.sumOf { it.item.soldQuantity }

  val remainingWarehouseQuantity: Double
    get() = (batch.dispatchedQuantity - totalSoldQuantity).coerceAtLeast(0.0)

  val totalDueAmount: Double
    get() = items.sumOf { it.item.totalDueAmount }

  val totalPaidAmount: Double
    get() = items.sumOf { it.item.paidAmount }

  val totalRemainingAmount: Double
    get() = (totalDueAmount - totalPaidAmount).coerceAtLeast(0.0)
}
