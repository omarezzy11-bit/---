package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BatchWithItems
import com.example.data.local.DistributionItemEntity
import com.example.data.local.DistributionItemWithPayments
import com.example.data.local.ReferenceCatalog
import com.example.data.local.SavedPosEntity
import com.example.data.repository.DistributionRepository
import com.example.data.repository.ValidationResult
import com.example.ui.components.DatePickerField
import com.example.ui.components.EditableDropdownField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormatUtils
import com.example.ui.components.InvoiceStatusBadge
import com.example.ui.components.SignaturePadDialog
import com.example.ui.components.SignaturePreviewCard
import com.example.ui.components.WarehouseUsageBar
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import java.util.concurrent.TimeUnit

private enum class SignatureRole {
  SECTOR_SUPERVISOR,
  BRANCH_MANAGER,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchDetailScreen(
  batchWithItems: BatchWithItems,
  savedPosList: List<SavedPosEntity>,
  onBack: () -> Unit,
  onEditHeader: (
    batchCode: String,
    branchName: String,
    sectorName: String,
    dispatchedQty: Double,
    dispatchDateMillis: Long,
    notes: String,
    onResult: (ValidationResult, Long?) -> Unit,
  ) -> Unit,
  onSaveItem: (
    existingItem: DistributionItemEntity?,
    posName: String,
    itemName: String,
    soldQty: Double,
    invoiceNumber: String,
    totalDue: Double,
    paidAmount: Double,
    agreedDays: Int,
    customDueDateMillis: Long?,
    onResult: (ValidationResult) -> Unit,
  ) -> Unit,
  onAddPayment: (
    item: DistributionItemEntity,
    amount: Double,
    note: String,
    onResult: (ValidationResult) -> Unit,
  ) -> Unit,
  onDeleteItem: (DistributionItemEntity) -> Unit,
  onSaveApprovals: (
    supervisorName: String,
    supervisorSigPath: String?,
    managerName: String,
    managerSigPath: String?,
  ) -> Unit,
  onExportBatchPdf: (BatchWithItems) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val batch = batchWithItems.batch
  var showEditHeaderDialog by remember { mutableStateOf(false) }
  var showItemDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<DistributionItemEntity?>(null) }
  var paymentDialogItem by remember { mutableStateOf<DistributionItemWithPayments?>(null) }
  var activeSignatureRole by remember { mutableStateOf<SignatureRole?>(null) }

  var supervisorName by remember(batch.id, batch.sectorSupervisorName) {
    mutableStateOf(batch.sectorSupervisorName)
  }
  var supervisorSigPath by remember(batch.id, batch.sectorSupervisorSignaturePath) {
    mutableStateOf(batch.sectorSupervisorSignaturePath)
  }
  var managerName by remember(batch.id, batch.branchManagerName) {
    mutableStateOf(batch.branchManagerName)
  }
  var managerSigPath by remember(batch.id, batch.branchManagerSignaturePath) {
    mutableStateOf(batch.branchManagerSignaturePath)
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "دفعة ${batch.batchCode}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${batch.branchName} • ${batch.sectorName}",
              style = MaterialTheme.typography.bodySmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("batch_detail_back")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
          }
        },
        actions = {
          IconButton(
            onClick = { onExportBatchPdf(batchWithItems) },
            modifier = Modifier.testTag("export_single_batch_pdf"),
          ) {
            Icon(Icons.Rounded.PictureAsPdf, contentDescription = "تصدير PDF للدفعة")
          }
          IconButton(
            onClick = { showEditHeaderDialog = true },
            modifier = Modifier.testTag("edit_batch_header_button"),
          ) {
            Icon(Icons.Rounded.Edit, contentDescription = "تعديل رأس الدفعة")
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // 1. Batch Header Summary Card
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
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
            ) {
              Text(
                text = "بيانات رأس الدفعة",
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldDeep,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "تاريخ الصرف: ${FormatUtils.formatDate(batch.dispatchDateMillis)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            WarehouseUsageBar(
              dispatched = batch.dispatchedQuantity,
              sold = batchWithItems.totalSoldQuantity,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              MiniSummaryStat("إجمالي المستحق", batchWithItems.totalDueAmount, EmeraldDeep)
              MiniSummaryStat("المقبوض", batchWithItems.totalPaidAmount, StatusSuccess)
              MiniSummaryStat("المتبقي", batchWithItems.totalRemainingAmount, HoneyGold)
            }
          }
        }
      }

      // 2. POS Distribution Table Header + Add Button
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "جدول توزيع نقاط البيع (${batchWithItems.items.size})",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "مرن وغير مقيد بعدد صفوف محدد",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Button(
            onClick = {
              editingItem = null
              showItemDialog = true
            },
            enabled = batchWithItems.remainingWarehouseQuantity > 0.0,
            modifier = Modifier.testTag("add_pos_row_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("إضافة نقطة بيع")
          }
        }
      }

      // Dynamic Table Horizontal Overview Strip (for quick tabular scanning)
      if (batchWithItems.items.isNotEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            color = MaterialTheme.colorScheme.surface,
          ) {
            Row(
              modifier =
                Modifier.horizontalScroll(rememberScrollState())
                  .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                  .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
              Text("م", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Text("نقطة البيع", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
              Text("الصنف", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(120.dp))
              Text("المباعة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(65.dp))
              Text("الفاتورة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(75.dp))
              Text("المستحق", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp))
              Text("المقبوض", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp))
              Text("المتبقي", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(80.dp))
              Text("الاستحقاق", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(90.dp))
            }
          }
        }
      }

      if (batchWithItems.items.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Storefront,
            title = "لم يتم إضافة نقاط بيع لهذه الدفعة بعد",
            message = "اضغط على زر \"إضافة نقطة بيع\" لتسجيل الكميات المباعة والفواتير والمبالغ.",
            actionLabel = "إضافة أول نقطة بيع",
            onAction = {
              editingItem = null
              showItemDialog = true
            },
          )
        }
      } else {
        items(batchWithItems.items, key = { it.item.id }) { itemWithPayments ->
          DistributionRowCard(
            entry = itemWithPayments,
            onEdit = {
              editingItem = itemWithPayments.item
              showItemDialog = true
            },
            onRecordPayment = { paymentDialogItem = itemWithPayments },
            onDelete = { onDeleteItem(itemWithPayments.item) },
          )
        }
      }

      // 3. Approvals & Digital Signatures Section
      item {
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
          text = "التوثيق والاعتماد الإلكتروني",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedTextField(
              value = supervisorName,
              onValueChange = { supervisorName = it },
              label = { Text("اسم مسؤول القطاع") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("supervisor_name_input"),
            )
            SignaturePreviewCard(
              roleTitle = "توقيع مسؤول القطاع",
              signerName = supervisorName,
              signaturePath = supervisorSigPath,
              onOpenPad = { activeSignatureRole = SignatureRole.SECTOR_SUPERVISOR },
              testTagPrefix = "supervisor",
            )

            OutlinedTextField(
              value = managerName,
              onValueChange = { managerName = it },
              label = { Text("اسم مدير الفرع") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("manager_name_input"),
            )
            SignaturePreviewCard(
              roleTitle = "توقيع مدير الفرع",
              signerName = managerName,
              signaturePath = managerSigPath,
              onOpenPad = { activeSignatureRole = SignatureRole.BRANCH_MANAGER },
              testTagPrefix = "manager",
            )

            Button(
              onClick = {
                onSaveApprovals(supervisorName, supervisorSigPath, managerName, managerSigPath)
              },
              modifier = Modifier.fillMaxWidth().testTag("save_approvals_button"),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
              Text("حفظ التوثيق والاعتماد")
            }
          }
        }
      }

      item { Spacer(Modifier.height(24.dp)) }
    }
  }

  if (showEditHeaderDialog) {
    BatchHeaderDialog(
      existingBatch = batch,
      onDismiss = { showEditHeaderDialog = false },
      onConfirm = { code, branch, sector, qty, dateMillis, notes, onError ->
        onEditHeader(code, branch, sector, qty, dateMillis, notes) { res, _ ->
          when (res) {
            is ValidationResult.Success -> showEditHeaderDialog = false
            is ValidationResult.Error -> onError(res.message)
          }
        }
      },
    )
  }

  if (showItemDialog) {
    val existingSoldByOthers =
      batchWithItems.items
        .filter { it.item.id != (editingItem?.id ?: -1L) }
        .sumOf { it.item.soldQuantity }
    val maxAllowedQty = (batch.dispatchedQuantity - existingSoldByOthers).coerceAtLeast(0.0)

    DistributionItemDialog(
      existingItem = editingItem,
      maxAllowedQuantity = maxAllowedQty,
      baseDispatchMillis = batch.dispatchDateMillis,
      savedPosSuggestions = savedPosList.map { it.name }.distinct(),
      onDismiss = { showItemDialog = false },
      onConfirm = { pos, itemName, soldQty, inv, due, paid, days, customDue, onError ->
        onSaveItem(editingItem, pos, itemName, soldQty, inv, due, paid, days, customDue) { res ->
          when (res) {
            is ValidationResult.Success -> showItemDialog = false
            is ValidationResult.Error -> onError(res.message)
          }
        }
      },
    )
  }

  paymentDialogItem?.let { entry ->
    SubsequentPaymentDialog(
      entry = entry,
      onDismiss = { paymentDialogItem = null },
      onConfirm = { amount, note, onError ->
        onAddPayment(entry.item, amount, note) { res ->
          when (res) {
            is ValidationResult.Success -> paymentDialogItem = null
            is ValidationResult.Error -> onError(res.message)
          }
        }
      },
    )
  }

  activeSignatureRole?.let { role ->
    val title =
      if (role == SignatureRole.SECTOR_SUPERVISOR) "التوقيع الإلكتروني - مسؤول القطاع"
      else "التوقيع الإلكتروني - مدير الفرع"
    SignaturePadDialog(
      title = title,
      onDismiss = { activeSignatureRole = null },
      onSignatureSaved = { path ->
        if (role == SignatureRole.SECTOR_SUPERVISOR) {
          supervisorSigPath = path
        } else {
          managerSigPath = path
        }
        onSaveApprovals(
          supervisorName,
          if (role == SignatureRole.SECTOR_SUPERVISOR) path else supervisorSigPath,
          managerName,
          if (role == SignatureRole.BRANCH_MANAGER) path else managerSigPath,
        )
        activeSignatureRole = null
      },
    )
  }
}

@Composable
private fun MiniSummaryStat(label: String, value: Double, color: androidx.compose.ui.graphics.Color) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = DistributionRepository.formatNumber(value),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = color,
    )
  }
}

@Composable
private fun DistributionRowCard(
  entry: DistributionItemWithPayments,
  onEdit: () -> Unit,
  onRecordPayment: () -> Unit,
  onDelete: () -> Unit,
) {
  val item = entry.item
  val status = DistributionRepository.computeDueStatus(item)

  Surface(
    modifier = Modifier.fillMaxWidth().testTag("pos_row_${item.id}"),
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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier.size(28.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${item.serialNumber}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = item.posName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${item.itemName} • فاتورة #${item.invoiceNumber}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        InvoiceStatusBadge(status = status)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "الكمية: ${DistributionRepository.formatNumber(item.soldQuantity)}",
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "المدة: ${item.agreedDays} يوم (${FormatUtils.formatDate(item.dueDateMillis)})",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          MiniSummaryStat("المستحق", item.totalDueAmount, EmeraldDeep)
          MiniSummaryStat("المقبوض", item.paidAmount, StatusSuccess)
          MiniSummaryStat(
            "المتبقي",
            item.remainingAmount,
            if (item.remainingAmount > 0.0) StatusDanger else StatusSuccess,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (item.remainingAmount > 0.0) {
          FilledTonalButton(
            onClick = onRecordPayment,
            modifier = Modifier.weight(1f).testTag("pay_item_${item.id}"),
          ) {
            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("سداد دفعة")
          }
        }
        OutlinedButton(
          onClick = onEdit,
          modifier = Modifier.weight(0.9f),
        ) {
          Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("تعديل")
        }
        IconButton(onClick = onDelete) {
          Icon(
            Icons.Rounded.DeleteOutline,
            contentDescription = "حذف السجل",
            tint = StatusDanger.copy(alpha = 0.75f),
          )
        }
      }

      if (entry.payments.isNotEmpty()) {
        Text(
          text = "دفعات السداد المسجلة: ${entry.payments.size}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun DistributionItemDialog(
  existingItem: DistributionItemEntity?,
  maxAllowedQuantity: Double,
  baseDispatchMillis: Long,
  savedPosSuggestions: List<String>,
  onDismiss: () -> Unit,
  onConfirm: (
    posName: String,
    itemName: String,
    soldQty: Double,
    invoiceNumber: String,
    totalDue: Double,
    paidAmount: Double,
    agreedDays: Int,
    customDueDateMillis: Long?,
    onError: (String) -> Unit,
  ) -> Unit,
) {
  var posName by remember { mutableStateOf(existingItem?.posName ?: "") }
  var itemName by remember { mutableStateOf(existingItem?.itemName ?: ReferenceCatalog.nectarProducts.first()) }
  var soldQtyText by remember {
    mutableStateOf(
      existingItem?.soldQuantity?.let { DistributionRepository.formatNumber(it).replace(",", "") } ?: ""
    )
  }
  var invoiceNumber by remember { mutableStateOf(existingItem?.invoiceNumber ?: "") }
  var totalDueText by remember {
    mutableStateOf(
      existingItem?.totalDueAmount?.let { DistributionRepository.formatNumber(it).replace(",", "") } ?: ""
    )
  }
  var paidText by remember {
    mutableStateOf(
      existingItem?.paidAmount?.let { DistributionRepository.formatNumber(it).replace(",", "") } ?: "0"
    )
  }
  var useCustomDate by remember { mutableStateOf(false) }
  var agreedDaysText by remember { mutableStateOf(existingItem?.agreedDays?.toString() ?: "14") }
  var customDueMillis by remember {
    mutableStateOf(
      existingItem?.dueDateMillis ?: (baseDispatchMillis + TimeUnit.DAYS.toMillis(14))
    )
  }
  var errorText by remember { mutableStateOf<String?>(null) }

  val parsedDue = FormatUtils.parseDoubleOrNull(totalDueText) ?: 0.0
  val parsedPaid = FormatUtils.parseDoubleOrNull(paidText) ?: 0.0
  val liveRemaining = (parsedDue - parsedPaid).coerceAtLeast(0.0)

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = if (existingItem == null) "إضافة نقطة بيع للدفعة" else "تعديل بيانات نقطة البيع",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "الكمية المتاحة بالمخزن: ${DistributionRepository.formatNumber(maxAllowedQuantity)}",
          style = MaterialTheme.typography.labelMedium,
          color = EmeraldDeep,
          fontWeight = FontWeight.Bold,
        )
        EditableDropdownField(
          label = "اسم نقطة البيع *",
          value = posName,
          onValueChange = { posName = it },
          suggestions = savedPosSuggestions,
          placeholder = "ابحث أو أدخل نقطة بيع جديدة",
          testTag = "pos_name_input",
        )
        EditableDropdownField(
          label = "اسم الصنف *",
          value = itemName,
          onValueChange = { itemName = it },
          suggestions = ReferenceCatalog.nectarProducts,
          testTag = "pos_item_input",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = soldQtyText,
            onValueChange = { soldQtyText = it },
            label = { Text("الكمية المباعة *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pos_qty_input"),
          )
          OutlinedTextField(
            value = invoiceNumber,
            onValueChange = { invoiceNumber = it },
            label = { Text("رقم الفاتورة *") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pos_invoice_input"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = totalDueText,
            onValueChange = { totalDueText = it },
            label = { Text("المبلغ المستحق *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pos_due_input"),
          )
          OutlinedTextField(
            value = paidText,
            onValueChange = { paidText = it },
            label = { Text("المبلغ المقبوض") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pos_paid_input"),
          )
        }
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
          shape = RoundedCornerShape(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text("المبلغ المتبقي (تلقائي):", style = MaterialTheme.typography.labelMedium)
            Text(
              text = DistributionRepository.formatNumber(liveRemaining),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (parsedPaid > parsedDue) StatusDanger else EmeraldDeep,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (!useCustomDate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.weight(1f).clickable { useCustomDate = false },
          ) {
            Text(
              "المدة بالأيام",
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            )
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (useCustomDate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.weight(1f).clickable { useCustomDate = true },
          ) {
            Text(
              "تاريخ الاستحقاق",
              style = MaterialTheme.typography.labelMedium,
              modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            )
          }
        }

        if (!useCustomDate) {
          OutlinedTextField(
            value = agreedDaysText,
            onValueChange = { agreedDaysText = it },
            label = { Text("المدة المتفق عليها (بالأيام)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("pos_days_input"),
          )
        } else {
          DatePickerField(
            label = "تاريخ الاستحقاق المتفق عليه",
            selectedMillis = customDueMillis,
            onDateSelected = { customDueMillis = it },
          )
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
          val qty = FormatUtils.parseDoubleOrNull(soldQtyText) ?: 0.0
          val due = FormatUtils.parseDoubleOrNull(totalDueText) ?: -1.0
          val paid = FormatUtils.parseDoubleOrNull(paidText) ?: 0.0
          val days = agreedDaysText.trim().toIntOrNull() ?: 0
          onConfirm(
            posName,
            itemName,
            qty,
            invoiceNumber,
            due,
            paid,
            days,
            if (useCustomDate) customDueMillis else null,
          ) { err -> errorText = err }
        },
        modifier = Modifier.testTag("save_pos_row_button"),
      ) {
        Text("حفظ السجل")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}

@Composable
private fun SubsequentPaymentDialog(
  entry: DistributionItemWithPayments,
  onDismiss: () -> Unit,
  onConfirm: (amount: Double, note: String, onError: (String) -> Unit) -> Unit,
) {
  var amountText by remember { mutableStateOf("") }
  var noteText by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("تسجيل دفعة سداد لاحقة", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text =
            "${entry.item.posName} • المتبقي الحالي: ${DistributionRepository.formatNumber(entry.item.remainingAmount)}",
          style = MaterialTheme.typography.bodyMedium,
          color = EmeraldDeep,
          fontWeight = FontWeight.SemiBold,
        )
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text("مبلغ السداد *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("subsequent_payment_input"),
        )
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text("ملاحظة / رقم سند القبض") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        if (entry.payments.isNotEmpty()) {
          Text(
            text = "سجل الدفعات السابقة:",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
          )
          entry.payments.take(4).forEach { p ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = FormatUtils.formatDate(p.paymentDateMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = DistributionRepository.formatNumber(p.amount),
                style = MaterialTheme.typography.bodySmall,
                color = StatusSuccess,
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
          val amount = FormatUtils.parseDoubleOrNull(amountText) ?: 0.0
          onConfirm(amount, noteText) { err -> errorText = err }
        },
        modifier = Modifier.testTag("confirm_subsequent_payment_button"),
      ) {
        Text("تسجيل السداد")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("إلغاء") }
    },
  )
}
