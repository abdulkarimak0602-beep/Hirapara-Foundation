package com.example.util

import android.content.Context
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
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AidCase
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FoundationPdfGenerator {
  private const val PAGE_WIDTH = 595 // A4 width in points
  private const val PAGE_HEIGHT = 842 // A4 height in points
  private const val MARGIN = 36f
  private const val CONTENT_WIDTH = PAGE_WIDTH - 72 // 523

  fun writeFinancialAndAidReportToUri(
    context: Context,
    uri: Uri,
    members: List<Member>,
    donations: List<Donation>,
    aidCases: List<AidCase>,
  ): Result<Unit> {
    return runCatching {
      val outputStream =
        context.contentResolver.openOutputStream(uri)
          ?: throw IllegalStateException("PDF ফাইল লেখার জন্য ওপেন করা যায়নি।")
      outputStream.use { stream ->
        generateReportPdf(
          context = context,
          outputStream = stream,
          members = members,
          donations = donations,
          aidCases = aidCases,
        )
      }
    }
  }

  fun generateReportPdf(
    context: Context,
    outputStream: OutputStream,
    members: List<Member>,
    donations: List<Donation>,
    aidCases: List<AidCase>,
  ) {
    val typeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT

    val pdf = PdfDocument()
    var pageNumber = 1
    var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
    var canvas = currentPage.canvas
    var y = MARGIN

    val headerBgPaint = Paint().apply { color = Color.rgb(9, 88, 66) } // Emerald
    val cardBgPaint = Paint().apply { color = Color.rgb(245, 243, 236) }
    val rowAltPaint = Paint().apply { color = Color.rgb(248, 250, 249) }
    val dividerPaint = Paint().apply {
      color = Color.rgb(212, 222, 218)
      strokeWidth = 1f
    }

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 17f
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(225, 242, 236)
      textSize = 10.5f
      this.typeface = typeface
    }
    val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(9, 88, 66)
      textSize = 13f
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(25, 33, 30)
      textSize = 10f
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(45, 55, 52)
      textSize = 9.5f
      this.typeface = typeface
    }
    val mutedPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(100, 112, 108)
      textSize = 8.5f
      this.typeface = typeface
    }

    fun finishAndStartNewPage() {
      // Page footer
      drawTextBlock(
        canvas = canvas,
        text = "পৃষ্ঠা $pageNumber • হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
        paint = mutedPaint,
        x = MARGIN,
        y = PAGE_HEIGHT - 26f,
        width = CONTENT_WIDTH,
      )
      pdf.finishPage(currentPage)
      pageNumber++
      currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      canvas = currentPage.canvas
      y = MARGIN
    }

    fun ensureSpace(neededHeight: Float) {
      if (y + neededHeight > PAGE_HEIGHT - 44f) {
        finishAndStartNewPage()
      }
    }

    val generatedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

    // 1. Official Pad Letterhead Banner with Foundation Logo
    val padBgPaint = Paint().apply { color = Color.rgb(206, 224, 198) }
    val padBorderPaint = Paint().apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.5f
      color = Color.rgb(9, 88, 66)
    }
    canvas.drawRoundRect(
      RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f),
      10f,
      10f,
      padBgPaint,
    )
    canvas.drawRoundRect(
      RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f),
      10f,
      10f,
      padBorderPaint,
    )

    val logoBitmap = runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.ic_foundation_emblem)
    }.getOrNull()
    val textStartX = if (logoBitmap != null) {
      canvas.drawBitmap(
        logoBitmap,
        null,
        Rect((MARGIN + 10f).toInt(), (y + 10f).toInt(), (MARGIN + 74f).toInt(), (y + 74f).toInt()),
        Paint(Paint.ANTI_ALIAS_FLAG),
      )
      MARGIN + 86f
    } else {
      MARGIN + 14f
    }
    val headerTextWidth = (CONTENT_WIDTH - (textStartX - MARGIN) - 10f).toInt()

    val padTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(9, 88, 66)
      textSize = 15.5f
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    val padSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(30, 45, 38)
      textSize = 9.2f
      this.typeface = typeface
    }
    drawTextBlock(
      canvas = canvas,
      text = "বিসমিল্লাহির রাহমানির রহিম",
      paint = padSubPaint,
      x = textStartX,
      y = y + 8f,
      width = headerTextWidth,
    )
    drawTextBlock(
      canvas = canvas,
      text = "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
      paint = padTitlePaint,
      x = textStartX,
      y = y + 23f,
      width = headerTextWidth,
    )
    drawTextBlock(
      canvas = canvas,
      text = "মুছাপুর, ওসমানিয়া, সন্দ্বীপ, চট্টগ্রাম • স্থাপিত: ২০২৫ • রিপোর্ট: $generatedDate",
      paint = padSubPaint,
      x = textStartX,
      y = y + 50f,
      width = headerTextWidth,
    )
    y += 96f

    // 2. Summary KPI Box
    val verifiedTotal = donations.filter { it.status == "verified" }.sumOf { it.amountBdt }
    val pendingTotal = donations.filter { it.status != "verified" }.sumOf { it.amountBdt }
    val disbursedTotal = aidCases.filter { it.status == "disbursed" }.sumOf { it.disbursedAmountBdt }
    val netBalance = (verifiedTotal - disbursedTotal).coerceAtLeast(0L)

    canvas.drawRoundRect(
      RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 64f),
      8f,
      8f,
      cardBgPaint,
    )
    val summaryLine1 =
      "মোট সদস্য: ${members.size} জন   |   মোট অনুদান রসিদ: ${donations.size} টি   |   মানবিক সহায়তা: ${aidCases.size} টি"
    val summaryLine2 =
      "যাচাইকৃত অনুদান: ${FoundationLabels.formatBdt(verifiedTotal)}   |   অপেক্ষমাণ: ${FoundationLabels.formatBdt(pendingTotal)}"
    val summaryLine3 =
      "বিতরণকৃত সহায়তা: ${FoundationLabels.formatBdt(disbursedTotal)}   |   নিট ফাউন্ডেশন তহবিল: ${FoundationLabels.formatBdt(netBalance)}"

    drawTextBlock(canvas, summaryLine1, bodyBoldPaint, MARGIN + 12f, y + 8f, CONTENT_WIDTH - 24)
    drawTextBlock(canvas, summaryLine2, bodyPaint, MARGIN + 12f, y + 26f, CONTENT_WIDTH - 24)
    drawTextBlock(canvas, summaryLine3, bodyBoldPaint, MARGIN + 12f, y + 44f, CONTENT_WIDTH - 24)
    y += 78f

    // 3. Donations Section
    ensureSpace(44f)
    y += drawTextBlock(
      canvas = canvas,
      text = "১. সদস্যদের অনুদানের তালিকা (${donations.size} টি রসিদ)",
      paint = sectionPaint,
      x = MARGIN,
      y = y,
      width = CONTENT_WIDTH,
    ) + 6f
    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
    y += 8f

    if (donations.isEmpty()) {
      y += drawTextBlock(canvas, "কোনো অনুদান রেকর্ড পাওয়া যায়নি।", mutedPaint, MARGIN, y, CONTENT_WIDTH) + 12f
    } else {
      donations.forEachIndexed { index, d ->
        val headerText =
          "${index + 1}. ${d.donorName}" +
            (if (d.memberCode.isNotBlank()) " (${d.memberCode})" else "") +
            " — ${FoundationLabels.formatBdt(d.amountBdt)}"
        val detailText =
          "রসিদ: ${d.receiptNo} | তারিখ: ${d.dateLabel} | খাত: ${FoundationLabels.donationCategoryLabel(d.category)} | মাধ্যম: ${d.paymentMethod} | অবস্থা: ${FoundationLabels.donationStatusLabel(d.status)}" +
            if (d.notes.isNotBlank()) "\nমন্তব্য: ${d.notes}" else ""

        val h1 = measureTextHeight(headerText, bodyBoldPaint, CONTENT_WIDTH - 16)
        val h2 = measureTextHeight(detailText, bodyPaint, CONTENT_WIDTH - 16)
        val rowHeight = h1 + h2 + 14f
        ensureSpace(rowHeight + 4f)

        if (index % 2 == 1) {
          canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, rowAltPaint)
        }
        drawTextBlock(canvas, headerText, bodyBoldPaint, MARGIN + 8f, y + 4f, CONTENT_WIDTH - 16)
        drawTextBlock(canvas, detailText, bodyPaint, MARGIN + 8f, y + 4f + h1 + 2f, CONTENT_WIDTH - 16)
        y += rowHeight
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
        y += 4f
      }
    }

    y += 14f

    // 4. Humanitarian Aid Cases Section
    ensureSpace(44f)
    y += drawTextBlock(
      canvas = canvas,
      text = "২. মানবিক সহায়তার তালিকা (${aidCases.size} টি আবেদন)",
      paint = sectionPaint,
      x = MARGIN,
      y = y,
      width = CONTENT_WIDTH,
    ) + 6f
    canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
    y += 8f

    if (aidCases.isEmpty()) {
      y += drawTextBlock(canvas, "কোনো মানবিক সহায়তার রেকর্ড পাওয়া যায়নি।", mutedPaint, MARGIN, y, CONTENT_WIDTH) + 12f
    } else {
      aidCases.forEachIndexed { index, aid ->
        val headerText =
          "${index + 1}. ${aid.beneficiaryName} (${aid.villageArea}) — ${FoundationLabels.aidCategoryLabel(aid.category)}"
        val detailText =
          "আবেদিত: ${FoundationLabels.formatBdt(aid.requestedAmountBdt)} | বিতরণকৃত: ${FoundationLabels.formatBdt(aid.disbursedAmountBdt)} | অবস্থা: ${FoundationLabels.aidStatusLabel(aid.status)}" +
            if (aid.description.isNotBlank()) "\nবিবরণ: ${aid.description}" else ""

        val h1 = measureTextHeight(headerText, bodyBoldPaint, CONTENT_WIDTH - 16)
        val h2 = measureTextHeight(detailText, bodyPaint, CONTENT_WIDTH - 16)
        val rowHeight = h1 + h2 + 14f
        ensureSpace(rowHeight + 4f)

        if (index % 2 == 1) {
          canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowHeight, rowAltPaint)
        }
        drawTextBlock(canvas, headerText, bodyBoldPaint, MARGIN + 8f, y + 4f, CONTENT_WIDTH - 16)
        drawTextBlock(canvas, detailText, bodyPaint, MARGIN + 8f, y + 4f + h1 + 2f, CONTENT_WIDTH - 16)
        y += rowHeight
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint)
        y += 4f
      }
    }

    // Final page footer
    drawTextBlock(
      canvas = canvas,
      text = "পৃষ্ঠা $pageNumber • হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
      paint = mutedPaint,
      x = MARGIN,
      y = PAGE_HEIGHT - 26f,
      width = CONTENT_WIDTH,
    )
    pdf.finishPage(currentPage)

    pdf.writeTo(outputStream)
    pdf.close()
  }

  private fun measureTextHeight(text: String, paint: TextPaint, width: Int): Float {
    val layout =
      StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(2f, 1f)
        .build()
    return layout.height.toFloat()
  }

  private fun drawTextBlock(
    canvas: Canvas,
    text: String,
    paint: TextPaint,
    x: Float,
    y: Float,
    width: Int,
  ): Float {
    val layout =
      StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setLineSpacing(2f, 1f)
        .build()
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
    return layout.height.toFloat()
  }
}
