package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.InvoiceDueStatus
import com.example.data.local.TaskPriority
import com.example.data.local.TaskStatus
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
  private val dateFormatter = SimpleDateFormat("yyyy/MM/dd", Locale.US)
  private val dateTimeFormatter = SimpleDateFormat("yyyy/MM/dd - hh:mm a", Locale("ar"))

  fun formatDate(millis: Long): String = dateFormatter.format(Date(millis))

  fun formatDateTime(millis: Long): String = dateTimeFormatter.format(Date(millis))

  fun parseDoubleOrNull(raw: String): Double? =
    raw.trim().replace(",", "").replace("٫", ".").toDoubleOrNull()
}

@Composable
fun KpiMetricCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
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
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = accentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun InvoiceStatusBadge(status: InvoiceDueStatus) {
  val (bg, fg) =
    when (status) {
      InvoiceDueStatus.SETTLED -> StatusSuccessBg to StatusSuccess
      InvoiceDueStatus.VALID -> StatusInfoBg to StatusInfo
      InvoiceDueStatus.DUE_SOON -> StatusWarningBg to StatusWarning
      InvoiceDueStatus.OVERDUE -> StatusDangerBg to StatusDanger
    }
  Surface(color = bg, shape = RoundedCornerShape(50)) {
    Text(
      text = status.arabicLabel,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun TaskPriorityChip(priority: TaskPriority) {
  val (bg, fg) =
    when (priority) {
      TaskPriority.HIGH -> StatusDangerBg to StatusDanger
      TaskPriority.MEDIUM -> StatusWarningBg to StatusWarning
      TaskPriority.LOW -> StatusInfoBg to StatusInfo
    }
  Surface(color = bg, shape = RoundedCornerShape(50)) {
    Text(
      text = "أولوية ${priority.arabicLabel}",
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
    )
  }
}

@Composable
fun TaskStatusBadge(status: TaskStatus, onClick: () -> Unit, testTag: String) {
  val (bg, fg) =
    when (status) {
      TaskStatus.COMPLETED -> StatusSuccessBg to StatusSuccess
      TaskStatus.IN_PROGRESS -> StatusWarningBg to StatusWarning
      TaskStatus.POSTPONED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
  Surface(
    color = bg,
    shape = RoundedCornerShape(50),
    modifier =
      Modifier.heightIn(min = 36.dp)
        .clip(RoundedCornerShape(50))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
      Text(
        text = status.arabicLabel,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = fg,
      )
    }
  }
}

@Composable
fun EditableDropdownField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  suggestions: List<String>,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  testTag: String = "",
) {
  var expanded by remember { mutableStateOf(false) }
  val filtered =
    remember(value, suggestions) {
      if (value.isBlank()) suggestions
      else suggestions.filter { it.contains(value, ignoreCase = true) }.ifEmpty { suggestions }
    }

  Box(modifier = modifier.fillMaxWidth()) {
    OutlinedTextField(
      value = value,
      onValueChange = {
        onValueChange(it)
        if (suggestions.isNotEmpty()) expanded = true
      },
      label = { Text(label) },
      placeholder = { if (placeholder.isNotBlank()) Text(placeholder) },
      singleLine = true,
      trailingIcon = {
        if (suggestions.isNotEmpty()) {
          Icon(
            imageVector = Icons.Rounded.ArrowDropDown,
            contentDescription = "عرض القائمة",
            modifier = Modifier.size(28.dp).clickable { expanded = !expanded },
          )
        }
      },
      modifier = Modifier.fillMaxWidth().let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
    )
    DropdownMenu(
      expanded = expanded && filtered.isNotEmpty(),
      onDismissRequest = { expanded = false },
      modifier = Modifier.fillMaxWidth(0.85f).heightIn(max = 240.dp),
    ) {
      filtered.forEach { suggestion ->
        DropdownMenuItem(
          text = { Text(suggestion, style = MaterialTheme.typography.bodyMedium) },
          onClick = {
            onValueChange(suggestion)
            expanded = false
          },
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
  label: String,
  selectedMillis: Long,
  onDateSelected: (Long) -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "date_picker_field",
) {
  var showDialog by remember { mutableStateOf(false) }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 54.dp)
        .clip(RoundedCornerShape(12.dp))
        .clickable { showDialog = true }
        .testTag(testTag),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = FormatUtils.formatDate(selectedMillis),
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Medium,
        )
      }
      Icon(
        imageVector = Icons.Rounded.CalendarMonth,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }

  if (showDialog) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedMillis)
    DatePickerDialog(
      onDismissRequest = { showDialog = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let(onDateSelected)
            showDialog = false
          }
        ) {
          Text("تأكيد")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDialog = false }) { Text("إلغاء") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  message: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(30.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Button(onClick = onAction) {
          Text(actionLabel)
        }
      }
    }
  }
}
