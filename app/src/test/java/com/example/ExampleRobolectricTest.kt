package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InvoiceDueStatus
import com.example.data.repository.DistributionRepository
import com.example.data.repository.ValidationResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  private lateinit var db: AppDatabase
  private lateinit var repo: DistributionRepository

  @Before
  fun setup() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    repo = DistributionRepository(db.distributionDao())
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `read string from context matches Arabic app name`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("الرحيق", appName)
  }

  @Test
  fun `prevent selling more than dispatched warehouse quantity`() = runTest {
    val (headerRes, batchId) =
      repo.saveBatchHeader(
        batchCode = "NR-100",
        branchName = "عدن - المنصورة",
        sectorName = "قطاع المنصورة والشيخ عثمان",
        dispatchedQuantity = 50.0,
        dispatchDateMillis = System.currentTimeMillis(),
        notes = "",
      )
    assertTrue(headerRes is ValidationResult.Success)
    val id = batchId!!

    val firstSale =
      repo.saveDistributionItem(
        batchId = id,
        posName = "سوبرماركت النخيل",
        itemName = "رحيق مانجو 250 مل",
        soldQuantity = 35.0,
        invoiceNumber = "INV-1",
        totalDueAmount = 70000.0,
        paidAmount = 40000.0,
        agreedDays = 14,
      )
    assertTrue(firstSale is ValidationResult.Success)

    val oversell =
      repo.saveDistributionItem(
        batchId = id,
        posName = "بقالة السلام",
        itemName = "رحيق مانجو 250 مل",
        soldQuantity = 20.0, // 35 + 20 = 55 > 50
        invoiceNumber = "INV-2",
        totalDueAmount = 40000.0,
        paidAmount = 0.0,
        agreedDays = 7,
      )
    assertTrue(oversell is ValidationResult.Error)
  }

  @Test
  fun `prevent paid amount exceeding total due and track subsequent payments`() = runTest {
    val (_, batchId) =
      repo.saveBatchHeader(
        batchCode = "NR-101",
        branchName = "عدن - كريتر",
        sectorName = "قطاع كريتر والمعلا والتواهي",
        dispatchedQuantity = 100.0,
        dispatchDateMillis = System.currentTimeMillis(),
        notes = "",
      )
    val id = batchId!!

    val invalidPay =
      repo.saveDistributionItem(
        batchId = id,
        posName = "مركز عدن التجاري",
        itemName = "رحيق جوافة 250 مل",
        soldQuantity = 10.0,
        invoiceNumber = "INV-10",
        totalDueAmount = 20000.0,
        paidAmount = 25000.0,
        agreedDays = 10,
      )
    assertTrue(invalidPay is ValidationResult.Error)

    val validSale =
      repo.saveDistributionItem(
        batchId = id,
        posName = "مركز عدن التجاري",
        itemName = "رحيق جوافة 250 مل",
        soldQuantity = 10.0,
        invoiceNumber = "INV-10",
        totalDueAmount = 20000.0,
        paidAmount = 5000.0,
        agreedDays = 10,
      )
    assertTrue(validSale is ValidationResult.Success)

    val batch = repo.observeBatch(id).first()!!
    val item = batch.items.first().item
    assertEquals(15000.0, item.remainingAmount, 0.01)

    val overSubsequent = repo.addSubsequentPayment(item, 18000.0, "دفعة زائدة")
    assertTrue(overSubsequent is ValidationResult.Error)

    val okSubsequent = repo.addSubsequentPayment(item, 15000.0, "سداد كامل")
    assertTrue(okSubsequent is ValidationResult.Success)

    val updatedBatch = repo.observeBatch(id).first()!!
    val updatedItem = updatedBatch.items.first().item
    assertEquals(0.0, updatedItem.remainingAmount, 0.01)
    assertEquals(InvoiceDueStatus.SETTLED, DistributionRepository.computeDueStatus(updatedItem))
  }

  @Test
  fun `compute due status accurately for overdue and due soon invoices`() = runTest {
    val now = System.currentTimeMillis()
    val (_, batchId) =
      repo.saveBatchHeader(
        batchCode = "NR-102",
        branchName = "حضرموت - المكلا",
        sectorName = "قطاع حضرموت الساحل والوادي",
        dispatchedQuantity = 40.0,
        dispatchDateMillis = now - TimeUnit.DAYS.toMillis(20),
        notes = "",
      )
    val id = batchId!!

    repo.saveDistributionItem(
      batchId = id,
      posName = "متجر المكلا",
      itemName = "رحيق 500 مل",
      soldQuantity = 10.0,
      invoiceNumber = "INV-99",
      totalDueAmount = 10000.0,
      paidAmount = 2000.0,
      agreedDays = 7, // due 13 days ago -> OVERDUE
    )
    val batch = repo.observeBatch(id).first()!!
    val status = DistributionRepository.computeDueStatus(batch.items.first().item, now)
    assertEquals(InvoiceDueStatus.OVERDUE, status)
  }
}
