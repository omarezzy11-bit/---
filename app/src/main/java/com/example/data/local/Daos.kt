package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DistributionDao {

  @Transaction
  @Query("SELECT * FROM batches ORDER BY dispatchDateMillis DESC, id DESC")
  fun observeAllBatchesWithItems(): Flow<List<BatchWithItems>>

  @Transaction
  @Query("SELECT * FROM batches WHERE id = :batchId")
  fun observeBatchById(batchId: Long): Flow<BatchWithItems?>

  @Transaction
  @Query("SELECT * FROM batches WHERE id = :batchId")
  suspend fun getBatchByIdOnce(batchId: Long): BatchWithItems?

  @Query("SELECT * FROM distribution_items WHERE id = :itemId")
  suspend fun getItemByIdOnce(itemId: Long): DistributionItemEntity?

  @Query("SELECT COALESCE(MAX(serialNumber), 0) FROM distribution_items WHERE batchId = :batchId")
  suspend fun getMaxSerialForBatch(batchId: Long): Int

  @Query(
    "SELECT COALESCE(SUM(soldQuantity), 0.0) FROM distribution_items WHERE batchId = :batchId AND id != :excludeItemId"
  )
  suspend fun getSoldQuantityExcluding(batchId: Long, excludeItemId: Long): Double

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBatch(batch: DistributionBatchEntity): Long

  @Update suspend fun updateBatch(batch: DistributionBatchEntity)

  @Delete suspend fun deleteBatch(batch: DistributionBatchEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: DistributionItemEntity): Long

  @Update suspend fun updateItem(item: DistributionItemEntity)

  @Delete suspend fun deleteItem(item: DistributionItemEntity)

  @Query("SELECT * FROM distribution_items WHERE batchId = :batchId ORDER BY serialNumber ASC, id ASC")
  suspend fun getItemsForBatchOnce(batchId: Long): List<DistributionItemEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPayment(payment: PaymentRecordEntity): Long

  @Query("SELECT * FROM payment_records WHERE itemId = :itemId ORDER BY paymentDateMillis DESC")
  fun observePaymentsForItem(itemId: Long): Flow<List<PaymentRecordEntity>>

  @Query("SELECT * FROM saved_pos ORDER BY lastUsedAtMillis DESC")
  fun observeSavedPos(): Flow<List<SavedPosEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSavedPos(pos: SavedPosEntity)

  @Transaction
  suspend fun recordSubsequentPayment(
    itemId: Long,
    paymentAmount: Double,
    note: String,
    paymentDateMillis: Long,
  ) {
    val item = getItemByIdOnce(itemId) ?: return
    val newPaid = (item.paidAmount + paymentAmount).coerceAtMost(item.totalDueAmount)
    updateItem(item.copy(paidAmount = newPaid))
    insertPayment(
      PaymentRecordEntity(
        itemId = itemId,
        amount = paymentAmount,
        paymentDateMillis = paymentDateMillis,
        note = note,
      )
    )
  }

  @Transaction
  suspend fun deleteItemAndReindex(item: DistributionItemEntity) {
    deleteItem(item)
    val remaining = getItemsForBatchOnce(item.batchId)
    remaining.forEachIndexed { index, entry ->
      val expectedSerial = index + 1
      if (entry.serialNumber != expectedSerial) {
        updateItem(entry.copy(serialNumber = expectedSerial))
      }
    }
  }
}

@Dao
interface FieldTaskDao {

  @Query("SELECT * FROM field_tasks ORDER BY createdAtMillis DESC")
  fun observeAllTasks(): Flow<List<FieldTaskEntity>>

  @Query("SELECT * FROM field_tasks WHERE periodType = :period ORDER BY createdAtMillis DESC")
  fun observeTasksByPeriod(period: TaskPeriod): Flow<List<FieldTaskEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTask(task: FieldTaskEntity): Long

  @Update suspend fun updateTask(task: FieldTaskEntity)

  @Delete suspend fun deleteTask(task: FieldTaskEntity)

  @Query("UPDATE field_tasks SET status = :status WHERE id = :taskId")
  suspend fun updateTaskStatus(taskId: Long, status: TaskStatus)
}
