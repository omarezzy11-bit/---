package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.DistributionRepository
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.HoneyAmber
import com.example.ui.theme.HoneyGold
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess

@Composable
fun CollectionDonutChartCard(
  totalDue: Double,
  totalPaid: Double,
  modifier: Modifier = Modifier,
) {
  val remaining = (totalDue - totalPaid).coerceAtLeast(0.0)
  val targetRatio = if (totalDue > 0.0) (totalPaid / totalDue).toFloat().coerceIn(0f, 1f) else 0f
  val animatedRatio by animateFloatAsState(
    targetValue = targetRatio,
    animationSpec = spring(stiffness = 280f),
    label = "collectionRatio",
  )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        Canvas(modifier = Modifier.size(104.dp)) {
          val strokeWidth = 18.dp.toPx()
          val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
          val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

          drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
          )
          if (totalDue > 0.0) {
            // Remaining / Deferred slice
            drawArc(
              color = HoneyAmber,
              startAngle = -90f,
              sweepAngle = 360f,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            // Paid slice
            drawArc(
              color = EmeraldDeep,
              startAngle = -90f,
              sweepAngle = 360f * animatedRatio,
              useCenter = false,
              topLeft = topLeft,
              size = arcSize,
              style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
          }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "${(animatedRatio * 100).toInt()}%",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "نسبة التحصيل",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "ملخص الموقف المالي",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        ChartLegendRow(
          color = EmeraldDeep,
          label = "المقبوض الفعلي",
          value = DistributionRepository.formatNumber(totalPaid),
        )
        ChartLegendRow(
          color = HoneyAmber,
          label = "الآجل المتبقي",
          value = DistributionRepository.formatNumber(remaining),
        )
        ChartLegendRow(
          color = MaterialTheme.colorScheme.outline,
          label = "إجمالي المستحق",
          value = DistributionRepository.formatNumber(totalDue),
        )
      }
    }
  }
}

@Composable
private fun ChartLegendRow(color: Color, label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

data class BranchChartEntry(
  val branchName: String,
  val primaryValue: Double,
  val secondaryValue: Double,
)

@Composable
fun BranchComparisonChartCard(
  title: String,
  primaryLabel: String,
  secondaryLabel: String,
  entries: List<BranchChartEntry>,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          SmallLegendDot(color = EmeraldDeep, text = primaryLabel)
          SmallLegendDot(color = HoneyGold, text = secondaryLabel)
        }
      }

      if (entries.isEmpty()) {
        Text(
          text = "لا توجد بيانات كافية لعرض الرسم البياني ضمن الفلتر المحدد.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        val maxVal = entries.maxOf { maxOf(it.primaryValue, it.secondaryValue) }.coerceAtLeast(1.0)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          entries.take(6).forEach { entry ->
            val pFrac = (entry.primaryValue / maxVal).toFloat().coerceIn(0f, 1f)
            val sFrac = (entry.secondaryValue / maxVal).toFloat().coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = entry.branchName,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text =
                    "${DistributionRepository.formatNumber(entry.primaryValue)} / ${DistributionRepository.formatNumber(entry.secondaryValue)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              val track = MaterialTheme.colorScheme.surfaceVariant
              Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                val barH = 6.dp.toPx()
                drawRoundRect(
                  color = track,
                  topLeft = Offset(0f, 0f),
                  size = Size(size.width, barH),
                  cornerRadius = CornerRadius(6f, 6f),
                )
                if (pFrac > 0f) {
                  drawRoundRect(
                    color = EmeraldDeep,
                    topLeft = Offset(size.width * (1f - pFrac), 0f),
                    size = Size(size.width * pFrac, barH),
                    cornerRadius = CornerRadius(6f, 6f),
                  )
                }
                drawRoundRect(
                  color = track,
                  topLeft = Offset(0f, barH + 4.dp.toPx()),
                  size = Size(size.width, barH),
                  cornerRadius = CornerRadius(6f, 6f),
                )
                if (sFrac > 0f) {
                  drawRoundRect(
                    color = HoneyGold,
                    topLeft = Offset(size.width * (1f - sFrac), barH + 4.dp.toPx()),
                    size = Size(size.width * sFrac, barH),
                    cornerRadius = CornerRadius(6f, 6f),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SmallLegendDot(color: Color, text: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Spacer(Modifier.width(4.dp))
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun WarehouseUsageBar(
  dispatched: Double,
  sold: Double,
  modifier: Modifier = Modifier,
) {
  val fraction = if (dispatched > 0.0) (sold / dispatched).toFloat().coerceIn(0f, 1f) else 0f
  val barColor = if (fraction >= 0.99f) StatusSuccess else if (fraction >= 0.7f) HoneyGold else EmeraldDeep
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val remaining = (dispatched - sold).coerceAtLeast(0.0)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(
        text = "المباع: ${DistributionRepository.formatNumber(sold)} من ${DistributionRepository.formatNumber(dispatched)}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "المتبقي بالمخزن: ${DistributionRepository.formatNumber(remaining)}",
        style = MaterialTheme.typography.labelMedium,
        color = if (remaining <= 0.0) StatusSuccess else StatusDanger,
        fontWeight = FontWeight.Bold,
      )
    }
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(9.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(trackColor)
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(fraction)
            .height(9.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(barColor)
      )
    }
  }
}
