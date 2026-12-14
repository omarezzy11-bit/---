package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.BatchWithItems
import com.example.data.local.FieldTaskEntity
import com.example.data.local.ReportTypeFilter
import com.example.data.repository.DistributionRepository
import com.example.ui.ReportsFilterState
import com.example.ui.components.FormatUtils
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

  private const val PAGE_WIDTH = 595
  private const val PAGE_HEIGHT = 842
  private const val MARGIN = 32f
  private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2)

  fun exportSingleBatchPdf(context: Context, batchWithItems: BatchWithItems): File {
    val fileName = "AlRaheeq_Batch_${batchWithItems.batch.batchCode}_${System.currentTimeMillis()}.pdf"
    val outFile = prepareExportFile(context, fileName)
    val cairo = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
    val tajawal = ResourcesCompat.getFont(context, R.font.tajawal) ?: Typeface.DEFAULT

    val doc = PdfDocument()
    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
    var canvas = page.canvas

    var y = drawCorporateHeader(canvas, cairo, tajawal, "كشف توزيع دفعة رقم: ${batchWithItems.batch.batchCode}")

    val b = batchWithItems.batch
    val metaLines =
      "الفرع: ${b.branchName}   |   القطاع: ${b.sectorName}\n" +
        "تاريخ الصرف: ${FormatUtils.formatDate(b.dispatchDateMillis)}   |   " +
        "المصروف: ${DistributionRepository.formatNumber(b.dispatchedQuantity)}   |   " +
        "المباع: ${DistributionRepository.formatNumber(batchWithItems.totalSoldQuantity)}   |   " +
        "المتبقي بالمخزن: ${DistributionRepository.formatNumber(batchWithItems.remainingWarehouseQuantity)}"
    y = drawRtlParagraph(canvas, tajawal, 10.5f, Color.parseColor("#15221C"), metaLines, MARGIN, y, CONTENT_WIDTH) + 10f

    val colWidths = floatArrayOf(28f, 108f, 95f, 44f, 56f, 64f, 64f, 72f) // sum = 531
    val headers = listOf("م", "نقطة البيع", "الصنف", "الكمية", "الفاتورة", "المستحق", "المقبوض", "المتبقي / الحالة")
    y = drawRtlTableRow(canvas, cairo, 9f, headers, colWidths, y, isHeader = true)

    batchWithItems.items.forEach { entry ->
      if (y > PAGE_HEIGHT - 130f) {
        drawPageFooter(canvas, tajawal, pageNum)
        doc.finishPage(page)
        pageNum++
        page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        canvas = page.canvas
        y = drawCorporateHeader(canvas, cairo, tajawal, "تابع كشف توزيع دفعة: ${b.batchCode}")
        y = drawRtlTableRow(canvas, cairo, 9f, headers, colWidths, y, isHeader = true)
      }
      val item = entry.item
      val statusLabel = DistributionRepository.computeDueStatus(item).arabicLabel
      val row =
        listOf(
          "${item.serialNumber}",
          item.posName,
          item.itemName,
          DistributionRepository.formatNumber(item.soldQuantity),
          item.invoiceNumber,
          DistributionRepository.formatNumber(item.totalDueAmount),
          DistributionRepository.formatNumber(item.paidAmount),
          "${DistributionRepository.formatNumber(item.remainingAmount)} ($statusLabel)",
        )
      y = drawRtlTableRow(canvas, tajawal, 8.5f, row, colWidths, y, isHeader = false)
    }

    y += 14f
    if (y > PAGE_HEIGHT - 150f) {
      drawPageFooter(canvas, tajawal, pageNum)
      doc.finishPage(page)
      pageNum++
      page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
      canvas = page.canvas
      y = MARGIN + 10f
    }

    drawSignatureBlock(
      canvas = canvas,
      cairo = cairo,
      tajawal = tajawal,
      yStart = y,
      supervisorName = b.sectorSupervisorName,
      supervisorSigPath = b.sectorSupervisorSignaturePath,
      managerName = b.branchManagerName,
      managerSigPath = b.branchManagerSignaturePath,
    )
    drawPageFooter(canvas, tajawal, pageNum)
    doc.finishPage(page)

    FileOutputStream(outFile).use { doc.writeTo(it) }
    doc.close()
    return outFile
  }

  fun exportReportPdf(
    context: Context,
    filters: ReportsFilterState,
    batches: List<BatchWithItems>,
    tasks: List<FieldTaskEntity>,
  ): File {
    val fileName = "AlRaheeq_Report_${filters.reportType.name}_${System.currentTimeMillis()}.pdf"
    val outFile = prepareExportFile(context, fileName)
    val cairo = ResourcesCompat.getFont(context, R.font.cairo) ?: Typeface.DEFAULT_BOLD
    val tajawal = ResourcesCompat.getFont(context, R.font.tajawal) ?: Typeface.DEFAULT

    val doc = PdfDocument()
    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
    var canvas = page.canvas

    val reportTitle =
      "تقرير ${filters.reportType.arabicLabel} (${filters.periodFilter.arabicLabel})"
    var y = drawCorporateHeader(canvas, cairo, tajawal, reportTitle)

    val filterSummary =
      "الفرع: ${filters.branchFilter}   |   القطاع: ${filters.sectorFilter}   |   " +
        "تاريخ الإصدار: ${FormatUtils.formatDate(System.currentTimeMillis())}"
    y = drawRtlParagraph(canvas, tajawal, 10f, Color.parseColor("#53635B"), filterSummary, MARGIN, y, CONTENT_WIDTH) + 8f

    if (filters.reportType == ReportTypeFilter.TASKS_PROGRESS) {
      val completed = tasks.count { it.status == com.example.data.local.TaskStatus.COMPLETED }
      val summary =
        "إجمالي المهام: ${tasks.size}   |   مكتملة: $completed   |   " +
          "نسبة الإنجاز: ${if (tasks.isEmpty()) 0 else (completed * 100 / tasks.size)}%"
      y = drawRtlParagraph(canvas, cairo, 11f, Color.parseColor("#114232"), summary, MARGIN, y, CONTENT_WIDTH) + 10f

      val colWidths = floatArrayOf(120f, 80f, 70f, 70f, 95f, 96f) // 531
      val headers = listOf("عنوان المهمة", "التصنيف", "الفترة", "الأولوية", "الحالة", "الفرع / نقطة البيع")
      y = drawRtlTableRow(canvas, cairo, 9f, headers, colWidths, y, isHeader = true)

      tasks.forEach { t ->
        if (y > PAGE_HEIGHT - 80f) {
          drawPageFooter(canvas, tajawal, pageNum)
          doc.finishPage(page)
          pageNum++
          page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
          canvas = page.canvas
          y = drawCorporateHeader(canvas, cairo, tajawal, "تابع $reportTitle")
          y = drawRtlTableRow(canvas, cairo, 9f, headers, colWidths, y, isHeader = true)
        }
        val loc = listOf(t.branchName, t.posName).filter { it.isNotBlank() }.joinToString(" - ").ifBlank { "-" }
        y =
          drawRtlTableRow(
            canvas,
            tajawal,
            8.5f,
            listOf(t.title, t.category, t.periodType.arabicLabel, t.priority.arabicLabel, t.status.arabicLabel, loc),
            colWidths,
            y,
            isHeader = false,
          )
      }
    } else {
      val dispatched = batches.sumOf { it.batch.dispatchedQuantity }
      val sold = batches.sumOf { it.totalSoldQuantity }
      val due = batches.sumOf { it.totalDueAmount }
      val paid = batches.sumOf { it.totalPaidAmount }
      val remaining = (due - paid).coerceAtLeast(0.0)
      val summary =
        "عدد الدفعات: ${batches.size}   |   المصروف: ${DistributionRepository.formatNumber(dispatched)}   |   " +
          "المباع: ${DistributionRepository.formatNumber(sold)}\n" +
          "المستحق: ${DistributionRepository.formatNumber(due)}   |   " +
          "المقبوض: ${DistributionRepository.formatNumber(paid)}   |   " +
          "المتبقي (الآجل): ${DistributionRepository.formatNumber(remaining)}"
      y = drawRtlParagraph(canvas, cairo, 10.5f, Color.parseColor("#114232"), summary, MARGIN, y, CONTENT_WIDTH) + 10f

      val colWidths = floatArrayOf(68f, 92f, 92f, 55f, 70f, 70f, 84f) // 531
      val headers = listOf("الدفعة", "الفرع", "نقطة البيع", "المباعة", "المستحق", "المقبوض", "المتبقي / الحالة")
      y = drawRtlTableRow(canvas, cairo, 9f, headers, colWidths, y, isHeader = true)

      batches.forEach { bwi ->
        bwi.items.forEach { entry ->
          if (y > PAGE_HEIGHT - 80f) {
            drawPageFooter(canvas, tajawal, pageNum)
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            canvas = page.canvas
            y = drawCorporateHeader(canvas, cairo, tajawal, "تابع $reportTitle")
            y = drawRtlTableRow(canvas, cairo, 9f, headers, colWidths, y, isHeader = true)
          }
          val item = entry.item
          val status = DistributionRepository.computeDueStatus(item).arabicLabel
          val row =
            listOf(
              bwi.batch.batchCode,
              bwi.batch.branchName,
              item.posName,
              DistributionRepository.formatNumber(item.soldQuantity),
              DistributionRepository.formatNumber(item.totalDueAmount),
              DistributionRepository.formatNumber(item.paidAmount),
              "${DistributionRepository.formatNumber(item.remainingAmount)} ($status)",
            )
          y = drawRtlTableRow(canvas, tajawal, 8.5f, row, colWidths, y, isHeader = false)
        }
      }
    }

    drawPageFooter(canvas, tajawal, pageNum)
    doc.finishPage(page)

    FileOutputStream(outFile).use { doc.writeTo(it) }
    doc.close()
    return outFile
  }

  fun exportReportCsv(
    context: Context,
    filters: ReportsFilterState,
    batches: List<BatchWithItems>,
    tasks: List<FieldTaskEntity>,
  ): File {
    val fileName = "AlRaheeq_Report_${filters.reportType.name}_${System.currentTimeMillis()}.csv"
    val outFile = prepareExportFile(context, fileName)

    val sb = StringBuilder()
    sb.append('\uFEFF') // UTF-8 BOM for Microsoft Excel Arabic compatibility
    sb.appendLine("مجموعة آسيا والزهراء للتجارة العامة والتوكيلات وتسويق الإنتاج - منتج الرحيق (N Nectar)")
    sb.appendLine("الإدارة العامة - عدن - إدارة المحافظات الجنوبية والشرقية")
    sb.appendLine("نوع التقرير,${csvEscape(filters.reportType.arabicLabel)},الفترة,${csvEscape(filters.periodFilter.arabicLabel)}")
    sb.appendLine()

    if (filters.reportType == ReportTypeFilter.TASKS_PROGRESS) {
      sb.appendLine("العنوان,الوصف,الفترة,الأولوية,الحالة,التصنيف,الفرع,القطاع,نقطة البيع")
      tasks.forEach { t ->
        sb.appendLine(
          listOf(
            t.title,
            t.description,
            t.periodType.arabicLabel,
            t.priority.arabicLabel,
            t.status.arabicLabel,
            t.category,
            t.branchName,
            t.sectorName,
            t.posName,
          ).joinToString(",") { csvEscape(it) }
        )
      }
    } else {
      sb.appendLine(
        "رقم الدفعة,الفرع,القطاع,تاريخ الصرف,م,نقطة البيع,الصنف,الكمية المباعة,رقم الفاتورة,المبلغ المستحق,المبلغ المقبوض,المتبقي,المدة بالأيام,تاريخ الاستحقاق,الحالة,مسؤول القطاع,مدير الفرع"
      )
      batches.forEach { bwi ->
        val b = bwi.batch
        if (bwi.items.isEmpty()) {
          sb.appendLine(
            listOf(
              b.batchCode,
              b.branchName,
              b.sectorName,
              FormatUtils.formatDate(b.dispatchDateMillis),
              "0",
              "-",
              "-",
              "0",
              "-",
              "0",
              "0",
              "0",
              "0",
              "-",
              "مصروفة من المخزن (${b.dispatchedQuantity})",
              b.sectorSupervisorName,
              b.branchManagerName,
            ).joinToString(",") { csvEscape(it) }
          )
        } else {
          bwi.items.forEach { entry ->
            val i = entry.item
            val status = DistributionRepository.computeDueStatus(i).arabicLabel
            sb.appendLine(
              listOf(
                b.batchCode,
                b.branchName,
                b.sectorName,
                FormatUtils.formatDate(b.dispatchDateMillis),
                i.serialNumber.toString(),
                i.posName,
                i.itemName,
                i.soldQuantity.toString(),
                i.invoiceNumber,
                i.totalDueAmount.toString(),
                i.paidAmount.toString(),
                i.remainingAmount.toString(),
                i.agreedDays.toString(),
                FormatUtils.formatDate(i.dueDateMillis),
                status,
                b.sectorSupervisorName,
                b.branchManagerName,
              ).joinToString(",") { csvEscape(it) }
            )
          }
        }
      }
    }

    outFile.writeText(sb.toString(), Charsets.UTF_8)
    return outFile
  }

  fun shareFileGeneric(context: Context, file: File, mimeType: String, title: String) {
    val uri = getShareUri(context, file)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title - مرفق من نظام الرحيق للتوزيع (عدن)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, title))
  }

  fun shareViaWhatsApp(context: Context, file: File, mimeType: String, caption: String) {
    val uri = getShareUri(context, file)
    val whatsappIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    if (whatsappIntent.resolveActivity(context.packageManager) != null) {
      context.startActivity(whatsappIntent)
    } else {
      shareFileGeneric(context, file, mimeType, caption)
    }
  }

  fun shareViaEmail(context: Context, file: File, mimeType: String, subject: String, body: String) {
    val uri = getShareUri(context, file)
    val emailIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(emailIntent, "إرسال عبر البريد الإلكتروني"))
  }

  private fun getShareUri(context: Context, file: File): Uri {
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  }

  private fun prepareExportFile(context: Context, fileName: String): File {
    val dir = File(context.filesDir, "exports").apply { mkdirs() }
    return File(dir, fileName)
  }

  private fun csvEscape(value: String): String {
    val clean = value.replace("\"", "\"\"")
    return "\"$clean\""
  }

  private fun drawCorporateHeader(
    canvas: Canvas,
    cairo: Typeface,
    tajawal: Typeface,
    documentTitle: String,
  ): Float {
    val headerRect = RectF(MARGIN, 24f, PAGE_WIDTH - MARGIN, 108f)
    val bgPaint = Paint().apply { color = Color.parseColor("#114232") }
    canvas.drawRoundRect(headerRect, 10f, 10f, bgPaint)

    val goldLine = Paint().apply { color = Color.parseColor("#F5B731"); strokeWidth = 3f }
    canvas.drawLine(MARGIN, 114f, PAGE_WIDTH - MARGIN, 114f, goldLine)

    var y = 32f
    y =
      drawRtlParagraph(
        canvas,
        cairo,
        13f,
        Color.WHITE,
        "مجموعة آسيا والزهراء للتجارة العامة والتوكيلات وتسويق الإنتاج",
        MARGIN + 10f,
        y,
        CONTENT_WIDTH - 20f,
      )
    y =
      drawRtlParagraph(
        canvas,
        tajawal,
        10.5f,
        Color.parseColor("#F5B731"),
        "منتج الرحيق (N Nectar) • الإدارة العامة - عدن - إدارة المحافظات الجنوبية والشرقية",
        MARGIN + 10f,
        y + 2f,
        CONTENT_WIDTH - 20f,
      )
    drawRtlParagraph(
      canvas,
      tajawal,
      9f,
      Color.parseColor("#E0EFE8"),
      "نسخة إدارية معتمدة - نظام التوزيع الرقمي",
      MARGIN + 10f,
      y + 2f,
      CONTENT_WIDTH - 20f,
    )

    return drawRtlParagraph(
      canvas,
      cairo,
      13.5f,
      Color.parseColor("#114232"),
      documentTitle,
      MARGIN,
      124f,
      CONTENT_WIDTH,
    ) + 8f
  }

  private fun drawRtlParagraph(
    canvas: Canvas,
    typeface: Typeface,
    textSizeSp: Float,
    color: Int,
    text: String,
    x: Float,
    y: Float,
    width: Float,
  ): Float {
    val tp =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = textSizeSp
        this.color = color
      }
    val layout =
      StaticLayout.Builder.obtain(text, 0, text.length, tp, width.toInt().coerceAtLeast(10))
        .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
        .setIncludePad(false)
        .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
    return y + layout.height
  }

  private fun drawRtlTableRow(
    canvas: Canvas,
    typeface: Typeface,
    fontSize: Float,
    cells: List<String>,
    colWidths: FloatArray,
    yStart: Float,
    isHeader: Boolean,
  ): Float {
    val tp =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.typeface = typeface
        textSize = fontSize
        color = if (isHeader) Color.WHITE else Color.parseColor("#15221C")
      }
    val layouts =
      cells.mapIndexed { idx, txt ->
        val w = (colWidths[idx] - 8f).toInt().coerceAtLeast(10)
        StaticLayout.Builder.obtain(txt, 0, txt.length, tp, w)
          .setAlignment(Layout.Alignment.ALIGN_CENTER)
          .setIncludePad(false)
          .build()
      }
    val rowHeight = (layouts.maxOfOrNull { it.height } ?: 14) + 12f
    val rowRect = RectF(MARGIN, yStart, PAGE_WIDTH - MARGIN, yStart + rowHeight)

    val fillPaint =
      Paint().apply {
        color = if (isHeader) Color.parseColor("#114232") else Color.parseColor("#FCFBF7")
      }
    val borderPaint =
      Paint().apply {
        color = Color.parseColor("#D8D0BE")
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
      }
    canvas.drawRect(rowRect, fillPaint)
    canvas.drawRect(rowRect, borderPaint)

    // Draw columns Right-to-Left
    var cursorRight = PAGE_WIDTH - MARGIN
    cells.indices.forEach { idx ->
      val colW = colWidths[idx]
      val colLeft = cursorRight - colW
      if (idx > 0) {
        canvas.drawLine(cursorRight, yStart, cursorRight, yStart + rowHeight, borderPaint)
      }
      val layout = layouts[idx]
      canvas.save()
      canvas.translate(colLeft + 4f, yStart + (rowHeight - layout.height) / 2f)
      layout.draw(canvas)
      canvas.restore()
      cursorRight = colLeft
    }
    return yStart + rowHeight
  }

  private fun drawSignatureBlock(
    canvas: Canvas,
    cairo: Typeface,
    tajawal: Typeface,
    yStart: Float,
    supervisorName: String,
    supervisorSigPath: String?,
    managerName: String,
    managerSigPath: String?,
  ) {
    val boxW = (CONTENT_WIDTH - 20f) / 2f
    val rightBoxLeft = PAGE_WIDTH - MARGIN - boxW
    val leftBoxLeft = MARGIN

    drawSingleSignatureBox(
      canvas,
      cairo,
      tajawal,
      rightBoxLeft,
      yStart,
      boxW,
      "توقيع مسؤول القطاع",
      supervisorName,
      supervisorSigPath,
    )
    drawSingleSignatureBox(
      canvas,
      cairo,
      tajawal,
      leftBoxLeft,
      yStart,
      boxW,
      "توقيع مدير الفرع",
      managerName,
      managerSigPath,
    )
  }

  private fun drawSingleSignatureBox(
    canvas: Canvas,
    cairo: Typeface,
    tajawal: Typeface,
    left: Float,
    top: Float,
    width: Float,
    title: String,
    signerName: String,
    sigPath: String?,
  ) {
    val rect = RectF(left, top, left + width, top + 96f)
    val border =
      Paint().apply {
        color = Color.parseColor("#D8D0BE")
        style = Paint.Style.STROKE
        strokeWidth = 1f
      }
    canvas.drawRoundRect(rect, 8f, 8f, border)
    val y1 = drawRtlParagraph(canvas, cairo, 10f, Color.parseColor("#114232"), title, left + 8f, top + 6f, width - 16f)
    val y2 =
      drawRtlParagraph(
        canvas,
        tajawal,
        9.5f,
        Color.parseColor("#53635B"),
        signerName.ifBlank { "الاسم: ...................." },
        left + 8f,
        y1 + 2f,
        width - 16f,
      )
    if (!sigPath.isNullOrBlank()) {
      val file = File(sigPath)
      if (file.exists()) {
        val bmp = BitmapFactory.decodeFile(file.absolutePath)
        if (bmp != null) {
          val dest = Rect((left + 14).toInt(), (y2 + 4).toInt(), (left + width - 14).toInt(), (top + 90).toInt())
          canvas.drawBitmap(bmp, null, dest, null)
          bmp.recycle()
        }
      }
    }
  }

  private fun drawPageFooter(canvas: Canvas, tajawal: Typeface, pageNum: Int) {
    drawRtlParagraph(
      canvas,
      tajawal,
      8.5f,
      Color.parseColor("#53635B"),
      "مجموعة آسيا والزهراء • منتج الرحيق (N Nectar) - عدن  |  صفحة $pageNum",
      MARGIN,
      PAGE_HEIGHT - 26f,
      CONTENT_WIDTH,
    )
  }
}
