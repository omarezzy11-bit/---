package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.io.File
import java.io.FileOutputStream

private data class SignatureStroke(val points: List<Offset>)

@Composable
fun SignaturePreviewCard(
  roleTitle: String,
  signerName: String,
  signaturePath: String?,
  onOpenPad: () -> Unit,
  modifier: Modifier = Modifier,
  testTagPrefix: String = "sig",
) {
  val bitmap =
    remember(signaturePath) {
      signaturePath?.let { path ->
        val file = File(path)
        if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
      }
    }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = roleTitle,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = signerName.ifBlank { "لم يتم تحديد الاسم بعد" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedButton(
          onClick = onOpenPad,
          modifier = Modifier.testTag("${testTagPrefix}_open_pad_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Draw,
            contentDescription = "توقيع إلكتروني",
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(if (bitmap != null) "تعديل التوقيع" else "توقيع الآن")
        }
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
      ) {
        if (bitmap != null) {
          Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "توقيع $roleTitle",
            modifier = Modifier.fillMaxSize().padding(6.dp),
            contentScale = ContentScale.Fit,
          )
        } else {
          Text(
            text = "لا يوجد توقيع إلكتروني مسجل",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF8C9690),
          )
        }
      }
    }
  }
}

@Composable
fun SignaturePadDialog(
  title: String,
  onDismiss: () -> Unit,
  onSignatureSaved: (String) -> Unit,
) {
  val context = LocalContext.current
  val strokes = remember { mutableStateListOf<SignatureStroke>() }
  var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
  var drawTick by remember { mutableIntStateOf(0) }
  var canvasSize by remember { mutableStateOf(IntSize(600, 300)) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "ارسم التوقيع الإلكتروني بالإصبع داخل اللوحة البيضاء أدناه",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Color.White)
              .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
              .onSizeChanged { canvasSize = it }
              .pointerInput(Unit) {
                detectDragGestures(
                  onDragStart = { startOffset ->
                    currentPoints = listOf(startOffset)
                    drawTick++
                  },
                  onDrag = { change, _ ->
                    change.consume()
                    currentPoints = currentPoints + change.position
                    drawTick++
                  },
                  onDragEnd = {
                    if (currentPoints.isNotEmpty()) {
                      strokes.add(SignatureStroke(currentPoints))
                      currentPoints = emptyList()
                      drawTick++
                    }
                  },
                  onDragCancel = {
                    currentPoints = emptyList()
                    drawTick++
                  },
                )
              }
              .testTag("signature_canvas"),
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            // Baseline guide line
            val guideY = size.height * 0.78f
            drawLine(
              color = Color(0xFFE2E8F0),
              start = Offset(24f, guideY),
              end = Offset(size.width - 24f, guideY),
              strokeWidth = 2f,
            )

            @Suppress("UNUSED_EXPRESSION")
            drawTick

            val allStrokes = strokes + if (currentPoints.isNotEmpty()) listOf(SignatureStroke(currentPoints)) else emptyList()
            for (stroke in allStrokes) {
              if (stroke.points.size == 1) {
                drawCircle(
                  color = Color(0xFF114232),
                  radius = 3.5f,
                  center = stroke.points.first(),
                )
              } else if (stroke.points.size > 1) {
                val path = Path().apply {
                  moveTo(stroke.points.first().x, stroke.points.first().y)
                  for (i in 1 until stroke.points.size) {
                    lineTo(stroke.points[i].x, stroke.points[i].y)
                  }
                }
                drawPath(
                  path = path,
                  color = Color(0xFF114232),
                  style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              strokes.clear()
              currentPoints = emptyList()
              drawTick++
            },
            modifier = Modifier.weight(1f).testTag("signature_clear_button"),
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("مسح")
          }

          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).testTag("signature_cancel_button"),
          ) {
            Text("إلغاء")
          }

          Button(
            onClick = {
              if (strokes.isNotEmpty()) {
                val savedPath =
                  saveSignatureBitmap(
                    context = context,
                    strokes = strokes.toList(),
                    width = canvasSize.width.coerceAtLeast(300),
                    height = canvasSize.height.coerceAtLeast(160),
                  )
                if (savedPath != null) {
                  onSignatureSaved(savedPath)
                }
              }
            },
            enabled = strokes.isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1.2f).testTag("signature_save_button"),
          ) {
            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("اعتماد")
          }
        }
      }
    }
  }
}

private fun saveSignatureBitmap(
  context: Context,
  strokes: List<SignatureStroke>,
  width: Int,
  height: Int,
): String? {
  return runCatching {
    val outDir = File(context.filesDir, "signatures").apply { mkdirs() }
    val outFile = File(outDir, "sig_${System.currentTimeMillis()}.png")

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(AndroidColor.WHITE)

    val paint =
      AndroidPaint().apply {
        color = AndroidColor.parseColor("#114232")
        style = AndroidPaint.Style.STROKE
        strokeWidth = 6f
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        isAntiAlias = true
      }

    for (stroke in strokes) {
      if (stroke.points.size == 1) {
        val pt = stroke.points.first()
        canvas.drawPoint(pt.x, pt.y, paint)
      } else if (stroke.points.size > 1) {
        val path = AndroidPath()
        path.moveTo(stroke.points.first().x, stroke.points.first().y)
        for (i in 1 until stroke.points.size) {
          path.lineTo(stroke.points[i].x, stroke.points[i].y)
        }
        canvas.drawPath(path, paint)
      }
    }

    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    bitmap.recycle()
    outFile.absolutePath
  }.getOrNull()
}
