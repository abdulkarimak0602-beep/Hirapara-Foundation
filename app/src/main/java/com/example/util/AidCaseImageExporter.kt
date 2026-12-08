package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.model.AidCase
import com.example.data.model.AidContribution
import com.example.data.model.FoundationLabels
import com.example.ui.components.aggregateAidContributions
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object AidCaseImageExporter {
  const val IMAGE_WIDTH = 1080

  private val JewelColorsInt = intArrayOf(
    Color.rgb(16, 185, 129),  // Emerald
    Color.rgb(99, 102, 241),  // Indigo
    Color.rgb(245, 158, 11),  // Amber
    Color.rgb(244, 63, 94),   // Rose
    Color.rgb(14, 165, 233),  // Sky Blue
    Color.rgb(168, 85, 247),  // Violet
    Color.rgb(249, 115, 22),  // Tangerine
    Color.rgb(34, 197, 94),   // Leaf Green
  )

  fun createAidCaseBitmap(
    context: Context,
    aidCase: AidCase,
    contributions: List<AidContribution>,
  ): Bitmap {
    val shares = aggregateAidContributions(contributions)
    val isDisbursed = aidCase.status == "disbursed"
    val collectedTotal = contributions.sumOf { it.amountBdt }
    val targetOrDisbursed =
      if (isDisbursed) aidCase.disbursedAmountBdt else aidCase.requestedAmountBdt

    val headerTop = 20f
    val headerHeight = 148f
    val summaryTop = headerTop + headerHeight + 12f
    val summaryHeight = 64f
    val chartBlockHeight = if (shares.isNotEmpty()) 330f else 0f
    val listStartY = summaryTop + summaryHeight + 16f + chartBlockHeight
    val rowHeight = if (shares.size <= 24) 62f else 54f
    val rowGap = if (shares.size <= 24) 6f else 4f
    val rowStride = rowHeight + rowGap
    val rowsHeight = if (shares.isEmpty()) 140f else shares.size * rowStride
    val footerHeight = 48f
    val totalHeight = (listStartY + rowsHeight + footerHeight).toInt().coerceAtLeast(680)

    val bitmap = Bitmap.createBitmap(IMAGE_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Deep dark obsidian-emerald background
    canvas.drawColor(Color.rgb(11, 18, 16))

    val baseTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT
    val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

    // 1. Header Banner (Emerald for completed, Amber-Orange for ongoing)
    val headerStart = if (isDisbursed) Color.rgb(6, 78, 59) else Color.rgb(180, 83, 9)
    val headerEnd = if (isDisbursed) Color.rgb(15, 118, 110) else Color.rgb(234, 88, 12)
    val headerBorder = if (isDisbursed) Color.rgb(52, 211, 153) else Color.rgb(251, 191, 36)
    val headerRect = RectF(20f, headerTop, IMAGE_WIDTH - 20f, headerTop + headerHeight)

    canvas.drawRoundRect(
      headerRect,
      20f,
      20f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
          headerRect.left,
          headerRect.top,
          headerRect.right,
          headerRect.bottom,
          headerStart,
          headerEnd,
          Shader.TileMode.CLAMP,
        )
      },
    )
    canvas.drawRoundRect(
      headerRect,
      20f,
      20f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = headerBorder
      },
    )

    val logo = runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.ic_foundation_emblem)
    }.getOrNull()
    if (logo != null) {
      canvas.drawBitmap(logo, null, Rect(40, 44, 124, 128), Paint(Paint.ANTI_ALIAS_FLAG))
    }

    val textStartX = if (logo != null) 144f else 42f
    val orgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(230, 255, 255, 255)
      textSize = 21f
      typeface = boldTypeface
    }
    val aidTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 31f
      typeface = boldTypeface
    }
    val aidMetaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(235, 254, 243, 199)
      textSize = 20f
      typeface = baseTypeface
    }

    val maxHeaderTextW = (IMAGE_WIDTH - 42f - textStartX).coerceAtLeast(300f)
    val aidTitle =
      TextUtils.ellipsize(
        aidCase.beneficiaryName.ifBlank { FoundationLabels.aidCategoryLabel(aidCase.category) },
        aidTitlePaint,
        maxHeaderTextW,
        TextUtils.TruncateAt.END,
      ).toString()
    val metaLine =
      TextUtils.ellipsize(
        "${FoundationLabels.aidCategoryLabel(aidCase.category)} • ${aidCase.villageArea} • ${FoundationLabels.aidStatusLabel(aidCase.status)}",
        aidMetaPaint,
        maxHeaderTextW,
        TextUtils.TruncateAt.END,
      ).toString()

    canvas.drawText("হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন", textStartX, 58f, orgPaint)
    canvas.drawText(aidTitle, textStartX, 102f, aidTitlePaint)
    canvas.drawText(metaLine, textStartX, 138f, aidMetaPaint)

    // 2. Summary Strip
    val summaryRect = RectF(20f, summaryTop, IMAGE_WIDTH - 20f, summaryTop + summaryHeight)
    val summaryColor = if (isDisbursed) Color.rgb(16, 185, 129) else Color.rgb(245, 158, 11)
    canvas.drawRoundRect(
      summaryRect,
      14f,
      14f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.blendARGB(Color.rgb(17, 26, 24), summaryColor, 0.16f)
      },
    )
    canvas.drawRoundRect(
      summaryRect,
      14f,
      14f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
        color = ColorUtils.setAlphaComponent(summaryColor, 110)
      },
    )

    val sumLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(226, 232, 240)
      textSize = 21f
      typeface = boldTypeface
    }
    val sumAmountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = ColorUtils.blendARGB(summaryColor, Color.WHITE, 0.35f)
      textSize = 24f
      typeface = boldTypeface
      textAlign = Paint.Align.RIGHT
    }
    val targetLabel = if (isDisbursed) "বিতরণ:" else "লক্ষ্য:"
    canvas.drawText(
      "অংশগ্রহণকারী: ${shares.size} জন   •   $targetLabel ${FoundationLabels.formatBdt(targetOrDisbursed)}",
      38f,
      summaryRect.centerY() + 8f,
      sumLabelPaint,
    )
    canvas.drawText(
      "মোট: ${FoundationLabels.formatBdt(collectedTotal)}",
      IMAGE_WIDTH - 38f,
      summaryRect.centerY() + 9f,
      sumAmountPaint,
    )

    // 3. Compact Donut Chart (same vibrant style as Aid chart screenshot)
    if (shares.isNotEmpty()) {
      val chartCenterX = IMAGE_WIDTH / 2f
      val chartCenterY = summaryTop + summaryHeight + 16f + 150f
      val radius = 118f
      val strokeW = 38f
      val oval =
        RectF(
          chartCenterX - radius,
          chartCenterY - radius,
          chartCenterX + radius,
          chartCenterY + radius,
        )

      val grandTotal = shares.sumOf { it.totalAmountBdt }.coerceAtLeast(1L).toFloat()
      val gapDeg = if (shares.size > 1) 2.5f else 0f
      var startAngle = -90f
      shares.forEachIndexed { idx, share ->
        val rawSweep = (share.totalAmountBdt.toFloat() / grandTotal) * 360f
        val sweep = (rawSweep - gapDeg).coerceAtLeast(1.5f)
        val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = strokeW
          strokeCap = Paint.Cap.BUTT
          color = JewelColorsInt[idx % JewelColorsInt.size]
        }
        canvas.drawArc(oval, startAngle, sweep, false, slicePaint)
        startAngle += rawSweep
      }

      val centerCountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(203, 213, 225)
        textSize = 20f
        typeface = baseTypeface
        textAlign = Paint.Align.CENTER
      }
      val centerTotalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(245, 158, 11)
        textSize = 28f
        typeface = boldTypeface
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText("${shares.size} জন সদস্য", chartCenterX, chartCenterY - 8f, centerCountPaint)
      canvas.drawText(
        FoundationLabels.formatBdt(collectedTotal),
        chartCenterX,
        chartCenterY + 26f,
        centerTotalPaint,
      )
    }

    // 4. Colorful Member Contribution Rows
    if (shares.isEmpty()) {
      val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(203, 213, 225)
        textSize = 24f
        typeface = baseTypeface
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText("এখনো কোনো সদস্য অবদান যুক্ত হয়নি", IMAGE_WIDTH / 2f, listStartY + 60f, emptyPaint)
    } else {
      val darkBase = Color.rgb(17, 26, 24)
      val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 16.5f
        typeface = boldTypeface
      }
      val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = if (shares.size <= 24) 22f else 20f
        typeface = boldTypeface
      }
      val amountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = if (shares.size <= 24) 22f else 20f
        typeface = boldTypeface
        textAlign = Paint.Align.RIGHT
      }

      val cardLeft = 20f
      val cardRight = IMAGE_WIDTH - 20f

      shares.forEachIndexed { idx, share ->
        val y = listStartY + idx * rowStride
        val jewel = JewelColorsInt[idx % JewelColorsInt.size]
        val cardFill = ColorUtils.blendARGB(darkBase, jewel, 0.16f)
        val cardBorder = ColorUtils.setAlphaComponent(jewel, 105)
        val codeBg = ColorUtils.setAlphaComponent(jewel, 58)
        val textTint = ColorUtils.blendARGB(jewel, Color.WHITE, 0.30f)

        val cardRect = RectF(cardLeft, y, cardRight, y + rowHeight)
        canvas.drawRoundRect(
          cardRect,
          14f,
          14f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardFill },
        )
        canvas.drawRoundRect(
          cardRect,
          14f,
          14f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            color = cardBorder
          },
        )

        // Colored Dot
        val cy = cardRect.centerY()
        canvas.drawCircle(
          cardLeft + 26f,
          cy,
          8.5f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply { color = jewel },
        )

        var textX = cardLeft + 48f
        if (share.memberCode.isNotBlank()) {
          val codeW = codePaint.measureText(share.memberCode)
          val pillW = codeW + 20f
          val pillH = 28f
          val pillRect = RectF(textX, cy - pillH / 2f, textX + pillW, cy + pillH / 2f)
          canvas.drawRoundRect(
            pillRect,
            8f,
            8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = codeBg },
          )
          codePaint.color = textTint
          val codeBase = cy - (codePaint.ascent() + codePaint.descent()) / 2f
          canvas.drawText(share.memberCode, textX + 10f, codeBase, codePaint)
          textX += pillW + 14f
        }

        val amountStr = FoundationLabels.formatBdt(share.totalAmountBdt)
        amountPaint.color = textTint
        val amountW = amountPaint.measureText(amountStr)
        val amountBaseline = cy - (amountPaint.ascent() + amountPaint.descent()) / 2f
        canvas.drawText(amountStr, cardRight - 18f, amountBaseline, amountPaint)

        val maxNameW = (cardRight - 28f - amountW - textX).coerceAtLeast(160f)
        val ellipsizedName =
          TextUtils.ellipsize(share.memberName, namePaint, maxNameW, TextUtils.TruncateAt.END)
            .toString()
        val nameBaseline = cy - (namePaint.ascent() + namePaint.descent()) / 2f
        canvas.drawText(ellipsizedName, textX, nameBaseline, namePaint)
      }
    }

    // Minimal Bottom Footer
    val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(148, 163, 184)
      textSize = 16f
      typeface = baseTypeface
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText(
      "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন • স্থাপিত: ২০২৫",
      IMAGE_WIDTH / 2f,
      totalHeight - 16f,
      footerPaint,
    )

    return bitmap
  }

  fun shareAidCaseImage(
    context: Context,
    aidCase: AidCase,
    bitmap: Bitmap,
  ): Result<Unit> = runCatching {
    val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    val file = File(dir, "Hirapara_Aid_${aidCase.id}_$stamp.png")
    FileOutputStream(file).use { out ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
          Intent.EXTRA_TEXT,
          "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন — ${aidCase.beneficiaryName}",
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val chooser = Intent.createChooser(shareIntent, "সহায়তা তালিকা পিকচার শেয়ার করুন")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
  }
}

@Composable
fun AidCaseImageExportDialog(
  aidCase: AidCase,
  contributions: List<AidContribution>,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var previewBitmap by remember(aidCase, contributions) { mutableStateOf<Bitmap?>(null) }
  var isWorking by remember { mutableStateOf(false) }

  val safPngLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
      val bmp = previewBitmap
      if (uri != null && bmp != null) {
        scope.launch {
          isWorking = true
          val res = withContext(Dispatchers.IO) { MembersImageExporter.writePngToUri(context, uri, bmp) }
          isWorking = false
          val msg =
            if (res.isSuccess) "সহায়তা পিকচার সংরক্ষিত হয়েছে।"
            else "সংরক্ষণ করা যায়নি।"
          Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
      }
    }

  LaunchedEffect(aidCase, contributions) {
    previewBitmap =
      withContext(Dispatchers.Default) {
        AidCaseImageExporter.createAidCaseBitmap(context, aidCase, contributions)
      }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier =
        Modifier.widthIn(max = 460.dp)
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 18.dp)
          .testTag("aid_image_export_dialog"),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = aidCase.beneficiaryName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "মোবাইল স্ক্রিন ফিট কালারফুল পিকচার এক্সপোর্ট",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
          }
        }

        Surface(
          shape = RoundedCornerShape(16.dp),
          color = androidx.compose.ui.graphics.Color(0xFF0B1210),
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(min = 240.dp, max = 470.dp)
              .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp),
              ),
        ) {
          val bmp = previewBitmap
          if (bmp == null) {
            Box(
              modifier = Modifier.fillMaxWidth().height(260.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(modifier = Modifier.size(30.dp))
            }
          } else {
            Box(
              modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(6.dp)
            ) {
              Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "সহায়তা পিকচার প্রিভিউ",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              val bmp = previewBitmap ?: return@OutlinedButton
              if (!isWorking) {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                val fileName = "Hirapara_Aid_${aidCase.id}_$stamp.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                  isWorking = true
                  scope.launch {
                    val res =
                      withContext(Dispatchers.IO) {
                        MembersImageExporter.savePngToGallery(context, bmp, fileName)
                      }
                    isWorking = false
                    if (res.isSuccess) {
                      Toast.makeText(
                        context,
                        res.getOrDefault("গ্যালারিতে সংরক্ষিত হয়েছে।"),
                        Toast.LENGTH_LONG,
                      ).show()
                    } else {
                      safPngLauncher.launch(fileName)
                    }
                  }
                } else {
                  safPngLauncher.launch(fileName)
                }
              }
            },
            enabled = previewBitmap != null && !isWorking,
            modifier = Modifier.weight(1f).height(48.dp).testTag("save_aid_image_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("সেভ করুন", fontWeight = FontWeight.SemiBold)
          }

          Button(
            onClick = {
              val bmp = previewBitmap ?: return@Button
              if (!isWorking) {
                isWorking = true
                scope.launch {
                  val res =
                    withContext(Dispatchers.IO) {
                      AidCaseImageExporter.shareAidCaseImage(context, aidCase, bmp)
                    }
                  isWorking = false
                  if (res.isFailure) {
                    Toast.makeText(context, "শেয়ার করা যায়নি।", Toast.LENGTH_SHORT).show()
                  }
                }
              }
            },
            enabled = previewBitmap != null && !isWorking,
            modifier = Modifier.weight(1f).height(48.dp).testTag("share_aid_image_btn"),
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = androidx.compose.ui.graphics.Color(0xFF059669)
              ),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("শেয়ার করুন", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
