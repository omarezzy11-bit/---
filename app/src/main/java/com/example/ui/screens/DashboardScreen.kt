package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Warehouse
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InvoiceDueStatus
import com.example.data.repository.DistributionRepository
import com.example.data.repository.InvoiceAlert
import com.example.ui.DashboardKpiState
import com.example.ui.components.CollectionDonutChartCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormatUtils
import com.example.ui.components.InvoiceStatusBadge
import com.example.ui.components.KpiMetricCard
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.HoneyAmber
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun DashboardScreen(
  kpis: DashboardKpiState,
  onNewBatchClick: () -> Unit,
  onNewTaskClick: () -> Unit,
  onOpenReportsClick: () -> Unit,
  onOpenBatchDetail: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      CorporateHeroHeader(
        activeBatches = kpis.activeBatchCount,
        pendingTasks = kpis.pendingTasksCount,
      )
    }

    item {
      QuickActionsRow(
        onNewBatchClick = onNewBatchClick,
        onNewTaskClick = onNewTaskClick,
        onOpenReportsClick = onOpenReportsClick,
      )
    }

    item {
      Text(
        text = "مؤشرات الأداء الفورية",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiMetricCard(
            title = "المصروف من المخازن",
            value = DistributionRepository.formatNumber(kpis.totalDispatchedQty),
            subtitle = "إجمالي الكمية المنصرفة",
            icon = Icons.Rounded.Warehouse,
            accentColor = EmeraldDeep,
            modifier = Modifier.weight(1f),
          )
          KpiMetricCard(
            title = "إجمالي الكميات المباعة",
            value = DistributionRepository.formatNumber(kpis.totalSoldQty),
            subtitle = "موزعة على نقاط البيع",
            icon = Icons.Rounded.ShoppingCartCheckout,
            accentColor = StatusInfo,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiMetricCard(
            title = "المتبقي بالمخازن",
            value = DistributionRepository.formatNumber(kpis.remainingWarehouseQty),
            subtitle = "رصيد قيد التوزيع",
            icon = Icons.Rounded.Inventory2,
            accentColor = HoneyGold,
            modifier = Modifier.weight(1f),
          )
          KpiMetricCard(
            title = "إجمالي المبالغ المستحقة",
            value = DistributionRepository.formatNumber(kpis.totalDueAmount),
            subtitle = "قيمة الفواتير الصادرة",
            icon = Icons.Rounded.ReceiptLong,
            accentColor = EmeraldRich,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiMetricCard(
            title = "المبالغ المقبوضة",
            value = DistributionRepository.formatNumber(kpis.totalPaidAmount),
            subtitle = "التحصيل النقدي الفعلي",
            icon = Icons.Rounded.Payments,
            accentColor = StatusSuccess,
            modifier = Modifier.weight(1f),
          )
          KpiMetricCard(
            title = "المبالغ المتبقية (الآجل)",
            value = DistributionRepository.formatNumber(kpis.totalRemainingAmount),
            subtitle = "مستحقة قيد المتابعة",
            icon = Icons.Rounded.AccountBalanceWallet,
            accentColor = if (kpis.totalRemainingAmount > 0.0) StatusDanger else StatusSuccess,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    item {
      CollectionDonutChartCard(
        totalDue = kpis.totalDueAmount,
        totalPaid = kpis.totalPaidAmount,
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = "تنبيهات الاستحقاق",
            tint = HoneyGold,
          )
          Text(
            text = "تنبيهات الفواتير والاستحقاق",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        }
        if (kpis.alerts.isNotEmpty()) {
          Surface(
            color = StatusDanger.copy(alpha = 0.12f),
            shape = RoundedCornerShape(50),
          ) {
            Text(
              text = "${kpis.alerts.size} تنبيه",
              style = MaterialTheme.typography.labelMedium,
              color = StatusDanger,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }
    }

    if (kpis.alerts.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Rounded.CheckCircleOutline,
          title = "لا توجد فواتير متأخرة أو قريبة الاستحقاق",
          message = "جميع الفواتير المسجلة حالياً ضمن المدة المتفق عليها أو مسددة بالكامل.",
        )
      }
    } else {
      items(kpis.alerts, key = { it.item.id }) { alert ->
        SmartInvoiceAlertCard(
          alert = alert,
          onClick = { onOpenBatchDetail(alert.batchId) },
        )
      }
    }
  }
}

@Composable
private fun CorporateHeroHeader(activeBatches: Int, pendingTasks: Int) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .background(EmeraldDeep),
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_nectar_banner_1797247790373),
      contentDescription = "شعار منتج الرحيق",
      modifier = Modifier.matchParentSize(),
      contentScale = ContentScale.Crop,
      alpha = 0.85f,
    )
    Box(
      modifier =
        Modifier.matchParentSize()
          .background(
            Brush.horizontalGradient(
              colors = listOf(EmeraldDeep.copy(alpha = 0.94f), EmeraldDeep.copy(alpha = 0.72f))
            )
          )
    )
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        color = HoneyAmber.copy(alpha = 0.22f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, HoneyAmber.copy(alpha = 0.65f)),
      ) {
        Text(
          text = stringResource(R.string.product_brand),
          style = MaterialTheme.typography.labelMedium,
          color = HoneyAmber,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
      }
      Text(
        text = stringResource(R.string.company_full_name),
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = stringResource(R.string.admin_division),
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.88f),
      )
      Spacer(Modifier.height(4.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HeroStatPill(label = "دفعات التوزيع", value = "$activeBatches")
        HeroStatPill(label = "مهام قيد المتابعة", value = "$pendingTasks")
      }
    }
  }
}

@Composable
private fun HeroStatPill(label: String, value: String) {
  Surface(
    color = Color.White.copy(alpha = 0.14f),
    shape = RoundedCornerShape(12.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = HoneyAmber,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun QuickActionsRow(
  onNewBatchClick: () -> Unit,
  onNewTaskClick: () -> Unit,
  onOpenReportsClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Button(
      onClick = onNewBatchClick,
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
      modifier = Modifier.weight(1.1f).testTag("quick_add_batch_button"),
    ) {
      Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(4.dp))
      Text("دفعة جديدة", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    FilledTonalButton(
      onClick = onNewTaskClick,
      colors =
        ButtonDefaults.filledTonalButtonColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
      modifier = Modifier.weight(1f).testTag("quick_add_task_button"),
    ) {
      Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(4.dp))
      Text("مهمة", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    FilledTonalButton(
      onClick = onOpenReportsClick,
      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
      modifier = Modifier.weight(1f).testTag("quick_reports_button"),
    ) {
      Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(4.dp))
      Text("التقارير", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun SmartInvoiceAlertCard(alert: InvoiceAlert, onClick: () -> Unit) {
  val borderColor = if (alert.status == InvoiceDueStatus.OVERDUE) StatusDanger else StatusWarning
  val deltaText =
    when {
      alert.daysDelta < 0 -> "متأخر منذ ${-alert.daysDelta} يوم"
      alert.daysDelta == 0L -> "تستحق اليوم"
      else -> "متبقي ${alert.daysDelta} يوم للاستحقاق"
    }

  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag("alert_card_${alert.item.id}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, borderColor.copy(alpha = 0.55f)),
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
          Icon(
            imageVector = Icons.Rounded.Storefront,
            contentDescription = null,
            tint = borderColor,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = alert.item.posName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        InvoiceStatusBadge(status = alert.status)
      }

      Text(
        text = "${alert.branchName} • ${alert.sectorName} • فاتورة #${alert.item.invoiceNumber}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "المتبقي: ${DistributionRepository.formatNumber(alert.item.remainingAmount)}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = StatusDanger,
        )
        Text(
          text = "$deltaText (${FormatUtils.formatDate(alert.item.dueDateMillis)})",
          style = MaterialTheme.typography.labelMedium,
          color = borderColor,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}
