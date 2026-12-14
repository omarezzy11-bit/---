package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BatchWithItems
import com.example.data.local.DistributionBatchEntity
import com.example.data.local.ReferenceCatalog
import com.example.data.repository.DistributionRepository
import com.example.data.repository.ValidationResult
import com.example.ui.components.DatePickerField
import com.example.ui.components.EditableDropdownField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormatUtils
import com.example.ui.components.WarehouseUsageBar
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg

@Composable
fun BatchesScreen(
  batches: List<BatchWithItems>,
  showCreateDialogInitially: Boolean,
  onConsumeCreateTrigger: () -> Unit,
  onOpenBatch: (Long) -> Unit,
  onSaveBatchHeader: (
    existingId: Long?,
    batchCode: String,
    branchName: String,
    sectorName: String,
    dispatchedQty: Double,
    dispatchDateMillis: Long,
    notes: String,
    onResult: (ValidationResult, Long?) -> Unit,
  ) -> Unit,
  onDeleteBatch: (DistributionBatchEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  var searchQuery by remember { mutableStateOf("") }
  var showBatchDialog by remember(showCreateDialogInitially) {
    mutableStateOf(showCreateDialogInitially)
  }
  var batchPendingDelete by remember { mutableStateOf<DistributionBatchEntity?>(null) }

  val filteredBatches =
    remember(batches, searchQuery) {
      if (searchQuery.isBlank()) batches
      else {
        batches.filter { b ->
          b.batch.branchName.contains(searchQuery, ignoreCase = true) ||
            b.batch.sectorName.contains(searchQuery, ignoreCase = true) ||
            b.batch.batchCode.contains(searchQuery, ignoreCase = true) ||
            b.items.any { it.item.posName.contains(searchQuery, ignoreCase = true) }
        }
      }
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showBatchDialog = true },
        containerColor = MaterialTheme.colorScheme.secondary,
        contentColor = MaterialTheme.colorScheme.onSecondary,
        modifier = Modifier.testTag("add_batch_fab"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "إضافة دفعة توزيع جديدة")
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "إدارة الدفعات والتوزيع",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "سجل دفعات الصرف من المخازن وتوزيع نقاط البيع والاعتمادات",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("ابحث بالفرع، القطاع، رقم الدفعة، أو نقطة البيع...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("batches_search_input"),
        )
      }

      if (filteredBatches.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.LocalShipping,
            title = if (batches.isEmpty()) "لا توجد دفعات توزيع مسجلة" else "لا توجد نتائج مطابقة",
            message =
              if (batches.isEmpty())
                "ابدأ بإنشاء أول دفعة توزيع لتسجيل الكميات المصروفة من المخازن وتوزيعها على نقاط البيع."
              else "جرّب تعديل كلمات البحث للعثور على الدفعة المطلوبة.",
            actionLabel = if (batches.isEmpty()) "إنشاء دفعة جديدة" else null,
            onAction = if (batches.isEmpty()) ({ showBatchDialog = true }) else null,
          )
        }
      } else {
        items(filteredBatches, key = { it.batch.id }) { batchWithItems ->
          BatchSummaryCard(
            batchWithItems = batchWithItems,
            onClick = { onOpenBatch(batchWithItems.batch.id) },
            onDeleteClick = { batchPendingDelete = batchWithItems.batch },
          )
        }
      }
    }
  }

  if (showBatchDialog) {
    BatchHeaderDialog(
      existingBatch = null,
      onDismiss = {
        showBatchDialog = false
        onConsumeCreateTrigger()
      },
      onConfirm = { code, branch, sector, qty, dateMillis, notes, onError ->
        onSaveBatchHeader(null, code, branch, sector, qty, dateMillis, notes) { result, _ ->
          when (result) {
            is ValidationResult.Success -> {
              showBatchDialog = false
              onConsumeCreateTrigger()
            }
            is ValidationResult.Error -> onError(result.message)
          }
        }
      },
    )
  }

  batchPendingDelete?.let { toDelete ->
    AlertDialog(
      onDismissRequest = { batchPendingDelete = null },
      title = { Text("حذف دفعة التوزيع") },
      text = {
        Text(
          "هل أنت متأكد من حذف الدفعة ${toDelete.batchCode} (${toDelete.branchName}) وجميع سجلات نقاط البيع المرتبطة بها؟"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteBatch(toDelete)
            batchPendingDelete = null
          }
        ) {
          Text("حذف")
        }
      },
      dismissButton = {
        TextButton(onClick = { batchPendingDelete = null }) { Text("إلغاء") }
      },
    )
  }
}

@Composable
private fun BatchSummaryCard(
  batchWithItems: BatchWithItems,
  onClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  val batch = batchWithItems.batch
  val hasBothSignatures =
    !batch.sectorSupervisorSignaturePath.isNullOrBlank() &&
      !batch.branchManagerSignaturePath.isNullOrBlank()

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("batch_card_${batch.id}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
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
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = batch.batchCode,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Text(
              text = FormatUtils.formatDate(batch.dispatchDateMillis),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = batch.branchName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = batch.sectorName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (hasBothSignatures) {
            Surface(color = StatusSuccessBg, shape = RoundedCornerShape(50)) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  Icons.Rounded.Verified,
                  contentDescription = "معتمدة",
                  tint = StatusSuccess,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  "معتمدة",
                  style = MaterialTheme.typography.labelSmall,
                  color = StatusSuccess,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
          IconButton(onClick = onDeleteClick) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "حذف الدفعة",
              tint = StatusDanger.copy(alpha = 0.75f),
            )
          }
        }
      }

      WarehouseUsageBar(
        dispatched = batch.dispatchedQuantity,
        sold = batchWithItems.totalSoldQuantity,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "نقاط البيع: ${batchWithItems.items.size}",
          style = MaterialTheme.typography.labelMedium,
          color = EmeraldDeep,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "المستحق: ${DistributionRepository.formatNumber(batchWithItems.totalDueAmount)}",
          style = MaterialTheme.typography.labelMedium,
        )
        Text(
          text = "المتبقي: ${DistributionRepository.formatNumber(batchWithItems.totalRemainingAmount)}",
          style = MaterialTheme.typography.labelMedium,
          color = if (batchWithItems.totalRemainingAmount > 0.0) HoneyGold else StatusSuccess,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
fun BatchHeaderDialog(
  existingBatch: DistributionBatchEntity?,
  onDismiss: () -> Unit,
  onConfirm: (
    batchCode: String,
    branchName: String,
    sectorName: String,
    dispatchedQty: Double,
    dispatchDateMillis: Long,
    notes: String,
    onError: (String) -> Unit,
  ) -> Unit,
) {
  var batchCode by remember { mutableStateOf(existingBatch?.batchCode ?: "") }
  var branchName by remember { mutableStateOf(existingBatch?.branchName ?: "") }
  var sectorName by remember { mutableStateOf(existingBatch?.sectorName ?: "") }
  var dispatchedText by remember {
    mutableStateOf(
      existingBatch?.dispatchedQuantity?.let { DistributionRepository.formatNumber(it).replace(",", "") }
        ?: ""
    )
  }
  var dispatchDateMillis by remember {
    mutableLongStateOf(existingBatch?.dispatchDateMillis ?: System.currentTimeMillis())
  }
  var notes by remember { mutableStateOf(existingBatch?.notes ?: "") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (existingBatch == null) "بيان دفعة توزيع جديدة" else "تعديل رأس الدفعة",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditableDropdownField(
          label = "اسم الفرع *",
          value = branchName,
          onValueChange = { branchName = it },
          suggestions = ReferenceCatalog.southernAndEasternBranches,
          placeholder = "مثال: عدن - المنصورة",
          testTag = "batch_branch_input",
        )
        EditableDropdownField(
          label = "اسم القطاع *",
          value = sectorName,
          onValueChange = { sectorName = it },
          suggestions = ReferenceCatalog.defaultSectors,
          placeholder = "مثال: قطاع المنصورة والشيخ عثمان",
          testTag = "batch_sector_input",
        )
        OutlinedTextField(
          value = dispatchedText,
          onValueChange = { dispatchedText = it },
          label = { Text("الكمية المصروفة من المخازن *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("batch_qty_input"),
        )
        DatePickerField(
          label = "تاريخ صرف الكمية",
          selectedMillis = dispatchDateMillis,
          onDateSelected = { dispatchDateMillis = it },
          testTag = "batch_date_picker",
        )
        OutlinedTextField(
          value = batchCode,
          onValueChange = { batchCode = it },
          label = { Text("رقم/رمز الدفعة (اختياري)") },
          placeholder = { Text("يُنشأ تلقائياً إذا تُرك فارغاً") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("ملاحظات إضافية") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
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
          val qty = FormatUtils.parseDoubleOrNull(dispatchedText) ?: 0.0
          onConfirm(batchCode, branchName, sectorName, qty, dispatchDateMillis, notes) { err ->
            errorText = err
          }
        },
        modifier = Modifier.testTag("save_batch_header_button"),
      ) {
        Text("حفظ الدفعة")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}
