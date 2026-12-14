package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.export.ReportExporter
import com.example.ui.MainViewModel
import com.example.ui.screens.BatchDetailScreen
import com.example.ui.screens.BatchesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.AlRaheeqTheme

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_BATCHES = "batches"
private const val ROUTE_TASKS = "tasks"
private const val ROUTE_REPORTS = "reports"

private data class NavDestination(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val bottomDestinations =
  listOf(
    NavDestination(
      route = ROUTE_DASHBOARD,
      labelRes = R.string.nav_dashboard,
      selectedIcon = Icons.Filled.Dashboard,
      unselectedIcon = Icons.Outlined.Dashboard,
      testTag = "nav_dashboard",
    ),
    NavDestination(
      route = ROUTE_BATCHES,
      labelRes = R.string.nav_batches,
      selectedIcon = Icons.Filled.LocalShipping,
      unselectedIcon = Icons.Outlined.LocalShipping,
      testTag = "nav_batches",
    ),
    NavDestination(
      route = ROUTE_TASKS,
      labelRes = R.string.nav_tasks,
      selectedIcon = Icons.Filled.TaskAlt,
      unselectedIcon = Icons.Outlined.TaskAlt,
      testTag = "nav_tasks",
    ),
    NavDestination(
      route = ROUTE_REPORTS,
      labelRes = R.string.nav_reports,
      selectedIcon = Icons.Filled.Assessment,
      unselectedIcon = Icons.Outlined.Assessment,
      testTag = "nav_reports",
    ),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      AlRaheeqTheme {
        AlRaheeqRootScreen()
      }
    }
  }
}

@Composable
fun AlRaheeqRootScreen(viewModel: MainViewModel = viewModel()) {
  val context = LocalContext.current
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  val kpis by viewModel.dashboardKpis.collectAsStateWithLifecycle()
  val allBatches by viewModel.allBatches.collectAsStateWithLifecycle()
  val savedPosList by viewModel.savedPosList.collectAsStateWithLifecycle()
  val allTasks by viewModel.allTasks.collectAsStateWithLifecycle()
  val selectedBatch by viewModel.selectedBatch.collectAsStateWithLifecycle()
  val reportFilters by viewModel.reportFilters.collectAsStateWithLifecycle()
  val filteredBatches by viewModel.filteredBatchesForReport.collectAsStateWithLifecycle()
  val filteredTasks by viewModel.filteredTasksForReport.collectAsStateWithLifecycle()
  val availableBranches by viewModel.availableBranches.collectAsStateWithLifecycle()
  val availableSectors by viewModel.availableSectors.collectAsStateWithLifecycle()
  val uiMessage by viewModel.uiMessage.collectAsStateWithLifecycle()

  var triggerCreateBatch by remember { mutableStateOf(false) }
  var triggerCreateTask by remember { mutableStateOf(false) }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(uiMessage) {
    val msg = uiMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  val activeBatchDetail = selectedBatch
  if (activeBatchDetail != null) {
    BatchDetailScreen(
      batchWithItems = activeBatchDetail,
      savedPosList = savedPosList,
      onBack = { viewModel.openBatch(null) },
      onEditHeader = { code, branch, sector, qty, dateMillis, notes, onResult ->
        viewModel.saveBatchHeader(
          existingId = activeBatchDetail.batch.id,
          batchCode = code,
          branchName = branch,
          sectorName = sector,
          dispatchedQuantity = qty,
          dispatchDateMillis = dateMillis,
          notes = notes,
          onResult = onResult,
        )
      },
      onSaveItem = { existing, pos, itemName, soldQty, inv, due, paid, days, customDue, onRes ->
        viewModel.saveDistributionItem(
          batchId = activeBatchDetail.batch.id,
          existingItem = existing,
          posName = pos,
          itemName = itemName,
          soldQuantity = soldQty,
          invoiceNumber = inv,
          totalDueAmount = due,
          paidAmount = paid,
          agreedDays = days,
          customDueDateMillis = customDue,
          onResult = onRes,
        )
      },
      onAddPayment = { item, amount, note, onRes ->
        viewModel.addSubsequentPayment(item, amount, note, onRes)
      },
      onDeleteItem = { viewModel.deleteDistributionItem(it) },
      onSaveApprovals = { supName, supSig, mgrName, mgrSig ->
        viewModel.updateBatchApprovals(
          batchId = activeBatchDetail.batch.id,
          sectorSupervisorName = supName,
          sectorSupervisorSignaturePath = supSig,
          branchManagerName = mgrName,
          branchManagerSignaturePath = mgrSig,
        )
      },
      onExportBatchPdf = { bwi ->
        runCatching {
          val pdf = ReportExporter.exportSingleBatchPdf(context, bwi)
          ReportExporter.shareFileGeneric(
            context = context,
            file = pdf,
            mimeType = "application/pdf",
            title = "كشف توزيع دفعة ${bwi.batch.batchCode} - الرحيق",
          )
        }.onFailure {
          viewModel.postMessage("تعذر تصدير ملف PDF: ${it.localizedMessage ?: ""}")
        }
      },
    )
    return
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    bottomBar = {
      NavigationBar {
        bottomDestinations.forEach { dest ->
          val selected = currentRoute == dest.route
          NavigationBarItem(
            selected = selected,
            onClick = {
              navController.navigate(dest.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
              }
            },
            icon = {
              Icon(
                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                contentDescription = stringResource(dest.labelRes),
              )
            },
            label = { Text(stringResource(dest.labelRes)) },
            modifier = Modifier.testTag(dest.testTag),
          )
        }
      }
    },
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = ROUTE_DASHBOARD,
      modifier = Modifier.fillMaxSize().padding(innerPadding),
    ) {
      composable(ROUTE_DASHBOARD) {
        DashboardScreen(
          kpis = kpis,
          onNewBatchClick = {
            triggerCreateBatch = true
            navController.navigate(ROUTE_BATCHES) {
              popUpTo(navController.graph.findStartDestination().id) { saveState = true }
              launchSingleTop = true
            }
          },
          onNewTaskClick = {
            triggerCreateTask = true
            navController.navigate(ROUTE_TASKS) {
              popUpTo(navController.graph.findStartDestination().id) { saveState = true }
              launchSingleTop = true
            }
          },
          onOpenReportsClick = {
            navController.navigate(ROUTE_REPORTS) {
              popUpTo(navController.graph.findStartDestination().id) { saveState = true }
              launchSingleTop = true
            }
          },
          onOpenBatchDetail = { batchId -> viewModel.openBatch(batchId) },
        )
      }

      composable(ROUTE_BATCHES) {
        BatchesScreen(
          batches = allBatches,
          showCreateDialogInitially = triggerCreateBatch,
          onConsumeCreateTrigger = { triggerCreateBatch = false },
          onOpenBatch = { batchId -> viewModel.openBatch(batchId) },
          onSaveBatchHeader = { existingId, code, branch, sector, qty, dateMillis, notes, onRes ->
            viewModel.saveBatchHeader(existingId, code, branch, sector, qty, dateMillis, notes, onRes)
          },
          onDeleteBatch = { viewModel.deleteBatch(it) },
        )
      }

      composable(ROUTE_TASKS) {
        TasksScreen(
          tasks = allTasks,
          savedPosList = savedPosList,
          showCreateDialogInitially = triggerCreateTask,
          onConsumeCreateTrigger = { triggerCreateTask = false },
          onSaveTask = { existing, title, desc, period, priority, cat, branch, sector, pos, reminder, onRes ->
            viewModel.saveTask(
              existingTask = existing,
              title = title,
              description = desc,
              periodType = period,
              priority = priority,
              category = cat,
              branchName = branch,
              sectorName = sector,
              posName = pos,
              reminderTimeMillis = reminder,
              onResult = onRes,
            )
          },
          onCycleTaskStatus = { viewModel.cycleTaskStatus(it) },
          onDeleteTask = { viewModel.deleteTask(it) },
        )
      }

      composable(ROUTE_REPORTS) {
        ReportsScreen(
          filters = reportFilters,
          filteredBatches = filteredBatches,
          filteredTasks = filteredTasks,
          availableBranches = availableBranches,
          availableSectors = availableSectors,
          onUpdateFilters = { viewModel.updateReportFilters(it) },
          onExportPdf = {
            runCatching {
              val file =
                ReportExporter.exportReportPdf(context, reportFilters, filteredBatches, filteredTasks)
              ReportExporter.shareFileGeneric(
                context = context,
                file = file,
                mimeType = "application/pdf",
                title = "تقرير ${reportFilters.reportType.arabicLabel} - الرحيق",
              )
            }.onFailure {
              viewModel.postMessage("تعذر تصدير PDF: ${it.localizedMessage ?: ""}")
            }
          },
          onExportCsv = {
            runCatching {
              val file =
                ReportExporter.exportReportCsv(context, reportFilters, filteredBatches, filteredTasks)
              ReportExporter.shareFileGeneric(
                context = context,
                file = file,
                mimeType = "text/csv",
                title = "تقرير Excel/CSV - الرحيق",
              )
            }.onFailure {
              viewModel.postMessage("تعذر تصدير CSV: ${it.localizedMessage ?: ""}")
            }
          },
          onShareWhatsApp = {
            runCatching {
              val file =
                ReportExporter.exportReportPdf(context, reportFilters, filteredBatches, filteredTasks)
              ReportExporter.shareViaWhatsApp(
                context = context,
                file = file,
                mimeType = "application/pdf",
                caption =
                  "تقرير ${reportFilters.reportType.arabicLabel} (${reportFilters.periodFilter.arabicLabel}) - مجموعة آسيا والزهراء / منتج الرحيق (عدن)",
              )
            }.onFailure {
              viewModel.postMessage("تعذر المشاركة عبر واتساب: ${it.localizedMessage ?: ""}")
            }
          },
          onShareEmail = {
            runCatching {
              val file =
                ReportExporter.exportReportPdf(context, reportFilters, filteredBatches, filteredTasks)
              ReportExporter.shareViaEmail(
                context = context,
                file = file,
                mimeType = "application/pdf",
                subject = "تقرير ${reportFilters.reportType.arabicLabel} - منتج الرحيق (عدن)",
                body =
                  "تحية طيبة،\nمرفق تقرير ${reportFilters.reportType.arabicLabel} الخاص بمجموعة آسيا والزهراء للتجارة العامة والتوكيلات وتسويق الإنتاج - منتج الرحيق (عدن).",
              )
            }.onFailure {
              viewModel.postMessage("تعذر الإرسال عبر البريد: ${it.localizedMessage ?: ""}")
            }
          },
        )
      }
    }
  }
}
