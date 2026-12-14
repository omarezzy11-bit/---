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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.BatchWithItems
import com.example.data.local.FieldTaskEntity
import com.example.data.local.ReportPeriodFilter
import com.example.data.local.ReportTypeFilter
import com.example.data.local.TaskStatus
import com.example.data.repository.DistributionRepository
import com.example.ui.ReportsFilterState
import com.example.ui.components.BranchChartEntry
import com.example.ui.components.BranchComparisonChartCard
import com.example.ui.components.CollectionDonutChartCard
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess

@Composable
fun ReportsScreen(
  filters: ReportsFilterState,
  filteredBatches: List<BatchWithItems>,
  filteredTasks: List<FieldTaskEntity>,
  availableBranches: List<String>,
  availableSectors: List<String>,
  onUpdateFilters: ((ReportsFilterState) -> ReportsFilterState) -> Unit,
  onExportPdf: () -> Unit,
  onExportCsv: () -> Unit,
  onShareWhatsApp: () -> Unit,
  onShareEmail: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val totalDispatched = filteredBatches.sumOf { it.batch.dispatchedQuantity }
  val totalSold = filteredBatches.sumOf { it.totalSoldQuantity }
  val totalDue = filteredBatches.sumOf { it.totalDueAmount }
  val totalPaid = filteredBatches.sumOf { it.totalPaidAmount }
  val totalRemaining = (totalDue - totalPaid).coerceAtLeast(0.0)

  val branchChartEntries =
    remember(filteredBatches, filters.reportType) {
      filteredBatches
        .groupBy { it.batch.branchName }
        .map { (branch, list) ->
          if (filters.reportType == ReportTypeFilter.COLLECTIONS_DEBTS) {
            BranchChartEntry(
              branchName = branch,
              primaryValue = list.sumOf { it.totalPaidAmount },
              secondaryValue = list.sumOf { it.totalRemainingAmount },
            )
          } else {
            BranchChartEntry(
              branchName = branch,
              primaryValue = list.sumOf { it.totalSoldQuantity },
              secondaryValue = list.sumOf { it.batch.dispatchedQuantity },
            )
          }
        }
    }

  val completedTasks = filteredTasks.count { it.status == TaskStatus.COMPLETED }
  val inProgressTasks = filteredTasks.count { it.status == TaskStatus.IN_PROGRESS }
  val postponedTasks = filteredTasks.count { it.status == TaskStatus.POSTPONED }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "التقارير التحليلية والتصدير",
          style = MaterialTheme.typography.headlineMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "تصدير كشوفات PDF الرسمية وملفات Excel/CSV ومشاركتها مباشرة",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Filters Card
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        tonalElevation = 1.dp,
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "فلاتر التقرير",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = EmeraldDeep,
          )

          Text("الفترة الزمنية:", style = MaterialTheme.typography.labelMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ReportPeriodFilter.entries) { period ->
              FilterChip(
                selected = filters.periodFilter == period,
                onClick = { onUpdateFilters { it.copy(periodFilter = period) } },
                label = { Text(period.arabicLabel) },
              )
            }
          }

          if (filters.periodFilter == ReportPeriodFilter.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              DatePickerField(
                label = "من تاريخ",
                selectedMillis = filters.customStartMillis,
                onDateSelected = { d -> onUpdateFilters { it.copy(customStartMillis = d) } },
                modifier = Modifier.weight(1f),
              )
              DatePickerField(
                label = "إلى تاريخ",
                selectedMillis = filters.customEndMillis,
                onDateSelected = { d -> onUpdateFilters { it.copy(customEndMillis = d) } },
                modifier = Modifier.weight(1f),
              )
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterDropdownSelector(
              label = "الفرع",
              selected = filters.branchFilter,
              options = availableBranches,
              onSelect = { b -> onUpdateFilters { it.copy(branchFilter = b) } },
              modifier = Modifier.weight(1f),
            )
            FilterDropdownSelector(
              label = "القطاع",
              selected = filters.sectorFilter,
              options = availableSectors,
              onSelect = { s -> onUpdateFilters { it.copy(sectorFilter = s) } },
              modifier = Modifier.weight(1f),
            )
          }

          Text("نوع البيانات:", style = MaterialTheme.typography.labelMedium)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ReportTypeFilter.entries) { type ->
              FilterChip(
                selected = filters.reportType == type,
                onClick = { onUpdateFilters { it.copy(reportType = type) } },
                label = { Text(type.arabicLabel) },
              )
            }
          }
        }
      }
    }

    // Export & Direct Share Buttons
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "التصدير والمشاركة المباشرة",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = onExportPdf,
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              modifier = Modifier.weight(1f).testTag("export_pdf_button"),
            ) {
              Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("تصدير PDF")
            }
            FilledTonalButton(
              onClick = onExportCsv,
              colors =
                ButtonDefaults.filledTonalButtonColors(
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
              modifier = Modifier.weight(1f).testTag("export_csv_button"),
            ) {
              Icon(Icons.Rounded.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Excel / CSV")
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onShareWhatsApp,
              modifier = Modifier.weight(1f).testTag("share_whatsapp_button"),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("مشاركة واتساب")
            }
            OutlinedButton(
              onClick = onShareEmail,
              modifier = Modifier.weight(1f).testTag("share_email_button"),
            ) {
              Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("بريد إلكتروني")
            }
          }
        }
      }
    }

    // In-Screen Analytical Summary & Charts
    if (filters.reportType == ReportTypeFilter.TASKS_PROGRESS) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "ملخص إنجاز المهام (${filteredTasks.size} مهمة)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              ReportSummaryStat("مكتملة", completedTasks.toDouble(), StatusSuccess)
              ReportSummaryStat("قيد التنفيذ", inProgressTasks.toDouble(), HoneyGold)
              ReportSummaryStat("مؤجلة", postponedTasks.toDouble(), StatusDanger)
            }
          }
        }
      }
      if (filteredTasks.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Rounded.Assessment,
            title = "لا توجد مهام ضمن الفلتر المحدد",
            message = "قم بتغيير الفترة الزمنية أو الفرع لعرض بيانات المهام.",
          )
        }
      }
    } else {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          tonalElevation = 1.dp,
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "الملخص التحليلي (${filteredBatches.size} دفعة)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              ReportSummaryStat("المصروف", totalDispatched, EmeraldDeep)
              ReportSummaryStat("المباع", totalSold, StatusSuccess)
              ReportSummaryStat("المقبوض", totalPaid, StatusSuccess)
              ReportSummaryStat("المتبقي", totalRemaining, StatusDanger)
            }
          }
        }
      }

      item {
        CollectionDonutChartCard(
          totalDue = totalDue,
          totalPaid = totalPaid,
        )
      }

      item {
        BranchComparisonChartCard(
          title =
            if (filters.reportType == ReportTypeFilter.COLLECTIONS_DEBTS)
              "مقارنة التحصيل والمديونيات حسب الفرع"
            else "مقارنة المبيعات والمصروف حسب الفرع",
          primaryLabel =
            if (filters.reportType == ReportTypeFilter.COLLECTIONS_DEBTS) "المقبوض" else "المباع",
          secondaryLabel =
            if (filters.reportType == ReportTypeFilter.COLLECTIONS_DEBTS) "المتبقي" else "المصروف",
          entries = branchChartEntries,
        )
      }
    }
  }
}

@Composable
private fun ReportSummaryStat(label: String, value: Double, color: androidx.compose.ui.graphics.Color) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
private fun FilterDropdownSelector(
  label: String,
  selected: String,
  options: List<String>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expanded by remember { mutableStateOf(false) }
  Surface(
    modifier = modifier.clickable { expanded = true },
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(selected, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
      DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        options.forEach { opt ->
          DropdownMenuItem(
            text = { Text(opt) },
            onClick = {
              onSelect(opt)
              expanded = false
            },
          )
        }
      }
    }
  }
}
