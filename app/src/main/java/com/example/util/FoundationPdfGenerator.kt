package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AidCase
import com.example.data.model.AidContribution
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import com.example.ui.components.aggregateAidContributions
import java.io.File
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FoundationPdfGenerator {
  private const val PAGE_WIDTH = 595 // A4 width in points
  private const val PAGE_HEIGHT = 842 // A4 height in points
  private const val MARGIN = 36f
  private const val CONTENT_WIDTH = PAGE_WIDTH - 72 // 523

  private val JewelColorsInt = intArrayOf(
    Color.rgb(14, 165, 140),  // Emerald Teal
    Color.rgb(79, 70, 229),   // Royal Indigo
    Color.rgb(245, 158, 11),  // Amber Gold
    Color.rgb(225, 29, 72),   // Coral Rose
    Color.rgb(2, 132, 199),   // Ocean Blue
    Color.rgb(147, 51, 234),  // Vivid Violet
    Color.rgb(234, 88, 12),   // Sunset Tangerine
    Color.rgb(22, 163, 74),   // Fresh Leaf Green
  )

  fun writeFinancialAndAidReportToUri(
    context: Context,
    uri: Uri,
    members: List<Member>,
    donations: List<Donation>,
    aidCases: List<AidCase>,
    aidContributions: List<AidContribution> = emptyList(),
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
          aidContributions = aidContributions,
        )
      }
    }
  }

  fun writeAidListChartPdfToUri(
    context: Context,
    uri: Uri,
    aidCases: List<AidCase>,
    aidContributions: List<AidContribution>,
  ): Result<Unit> {
    return runCatching {
      val outputStream =
        context.contentResolver.openOutputStream(uri)
          ?: throw IllegalStateException("PDF ফাইল লেখার জন্য ওপেন করা যায়নি।")
      outputStream.use { stream ->
        generateAidListChartPdf(
          context = context,
          outputStream = stream,
          aidCases = aidCases,
          aidContributions = aidContributions,
        )
      }
    }
  }

  fun writeMembersDirectoryPdfToUri(
    context: Context,
    uri: Uri,
    members: List<Member>,
  ): Result<Unit> {
    return runCatching {
      val outputStream =
        context.contentResolver.openOutputStream(uri)
          ?: throw IllegalStateException("PDF ফাইল লেখার জন্য ওপেন করা যায়নি।")
      outputStream.use { stream ->
        generateMembersDirectoryPdf(
          context = context,
          outputStream = stream,
          members = members,
        )
      }
    }
  }

  fun generateMembersDirectoryPdf(
    context: Context,
    outputStream: OutputStream,
    members: List<Member>,
  ) {
    val typeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT

    val pdf = PdfDocument()
    val state = PdfPageState(pdf, typeface)
    val generatedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

    drawOfficialLetterhead(context, state, "সদস্য তালিকা ও ঠিকানা • $generatedDate")

    val activeCount = members.count { it.status == "active" }
    val countriesCount = members.mapNotNull { it.country.trim().takeIf(String::isNotEmpty) }.toSet().size

    // Colorful Summary Banner
    state.ensureSpace(58f)
    val summaryRect = RectF(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y + 46f)
    val summaryGradient = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        summaryRect.left,
        summaryRect.top,
        summaryRect.right,
        summaryRect.top,
        Color.rgb(6, 95, 70),
        Color.rgb(15, 118, 110),
        Shader.TileMode.CLAMP,
      )
    }
    state.canvas.drawRoundRect(summaryRect, 12f, 12f, summaryGradient)
    val summaryTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 11f
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    val summarySubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(209, 250, 229)
      textSize = 9.2f
      this.typeface = typeface
    }
    drawTextBlock(
      state.canvas,
      "মোট নিবন্ধিত সদস্য: ${members.size} জন   •   সক্রিয় সদস্য: $activeCount জন   •   প্রবাসী দেশ: $countriesCount+ টি",
      summaryTitlePaint,
      MARGIN + 14f,
      state.y + 8f,
      CONTENT_WIDTH - 28,
    )
    drawTextBlock(
      state.canvas,
      "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন — অফিসিয়াল কালারফুল সদস্য ডিরেক্টরি",
      summarySubPaint,
      MARGIN + 14f,
      state.y + 25f,
      CONTENT_WIDTH - 28,
    )
    state.y += 58f

    drawMembersDirectorySection(state, members)

    state.finishDocument()
    pdf.writeTo(outputStream)
    pdf.close()
  }

  fun generateAidListChartPdf(
    context: Context,
    outputStream: OutputStream,
    aidCases: List<AidCase>,
    aidContributions: List<AidContribution>,
  ) {
    val typeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT

    val pdf = PdfDocument()
    val state = PdfPageState(pdf, typeface)

    val generatedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
    drawOfficialLetterhead(context, state, "সহায়তা লিস্ট ও অবদান চার্ট • $generatedDate")

    val ongoingCases = aidCases.filter { it.status != "disbursed" }
    val completedCases = aidCases.filter { it.status == "disbursed" }
    val ongoingIds = ongoingCases.map { it.id }.toSet()
    val completedIds = completedCases.map { it.id }.toSet()
    val ongoingContribs = aidContributions.filter { it.aidCaseId in ongoingIds }
    val completedContribs = aidContributions.filter { it.aidCaseId in completedIds }

    val totalOngoing = ongoingContribs.sumOf { it.amountBdt }
    val totalDisbursed = completedCases.sumOf { it.disbursedAmountBdt }

    // Summary Box
    state.ensureSpace(56f)
    val summaryPaint = Paint().apply { color = Color.rgb(245, 243, 236) }
    state.canvas.drawRoundRect(
      RectF(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y + 46f),
      10f,
      10f,
      summaryPaint,
    )
    drawTextBlock(
      state.canvas,
      "চলমান সহায়তা: ${ongoingCases.size} টি (সংগৃহীত ${FoundationLabels.formatBdt(totalOngoing)})   |   বিতরণ সম্পূর্ণ: ${completedCases.size} টি (প্রদত্ত ${FoundationLabels.formatBdt(totalDisbursed)})",
      state.bodyBoldPaint,
      MARGIN + 12f,
      state.y + 8f,
      CONTENT_WIDTH - 24,
    )
    drawTextBlock(
      state.canvas,
      "মোট সদস্য অবদান: ${aidContributions.size} টি এন্ট্রি (${FoundationLabels.formatBdt(aidContributions.sumOf { it.amountBdt })})",
      state.bodyPaint,
      MARGIN + 12f,
      state.y + 25f,
      CONTENT_WIDTH - 24,
    )
    state.y += 58f

    // Donut Chart 1: Ongoing Aid
    if (ongoingContribs.isNotEmpty()) {
      drawDonutChartCard(
        state = state,
        title = "চলমান সহায়তা — সদস্য অবদান চার্ট",
        subtitle = "চলমান সহায়তায় কে কত টাকা দিয়েছেন",
        badgeText = "${ongoingCases.size} টি চলমান",
        headerStartColor = Color.rgb(217, 119, 6),
        headerEndColor = Color.rgb(234, 88, 12),
        accentColor = Color.rgb(245, 158, 11),
        contributions = ongoingContribs,
      )
    }

    // Donut Chart 2: Disbursed Aid
    if (completedContribs.isNotEmpty()) {
      drawDonutChartCard(
        state = state,
        title = "বিতরণ সম্পূর্ণ — সদস্য অবদান চার্ট",
        subtitle = "সম্পন্ন সহায়তায় কে কত টাকা দিয়েছেন",
        badgeText = "${completedCases.size} টি সম্পন্ন",
        headerStartColor = Color.rgb(5, 150, 105),
        headerEndColor = Color.rgb(13, 148, 136),
        accentColor = Color.rgb(16, 185, 129),
        contributions = completedContribs,
      )
    }

    // Fallback single combined chart if no categorized contributions exist yet
    if (ongoingContribs.isEmpty() && completedContribs.isEmpty()) {
      drawDonutChartCard(
        state = state,
        title = "মানবিক সহায়তা — সদস্য অবদান চার্ট",
        subtitle = "সদস্যদের সম্মিলিত সহায়তা হিসাব",
        badgeText = "${aidCases.size} টি কার্যক্রম",
        headerStartColor = Color.rgb(5, 150, 105),
        headerEndColor = Color.rgb(13, 148, 136),
        accentColor = Color.rgb(16, 185, 129),
        contributions = aidContributions,
      )
    }

    // Detailed Colorful Aid List
    drawAidCasesSection(state, aidCases, aidContributions)

    state.finishDocument()
    pdf.writeTo(outputStream)
    pdf.close()
  }

  fun generateReportPdf(
    context: Context,
    outputStream: OutputStream,
    members: List<Member>,
    donations: List<Donation>,
    aidCases: List<AidCase>,
    aidContributions: List<AidContribution> = emptyList(),
  ) {
    val typeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT

    val pdf = PdfDocument()
    val state = PdfPageState(pdf, typeface)
    val generatedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

    drawOfficialLetterhead(context, state, "রিপোর্ট: $generatedDate")

    // Summary KPI Box (Members + Humanitarian Aid)
    val ongoingCases = aidCases.filter { it.status != "disbursed" }
    val completedCases = aidCases.filter { it.status == "disbursed" }
    val ongoingCollected =
      aidContributions.filter { c -> ongoingCases.any { it.id == c.aidCaseId } }.sumOf { it.amountBdt }
    val disbursedTotal = completedCases.sumOf { it.disbursedAmountBdt }

    val cardBgPaint = Paint().apply { color = Color.rgb(245, 243, 236) }
    state.canvas.drawRoundRect(
      RectF(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y + 52f),
      10f,
      10f,
      cardBgPaint,
    )
    drawTextBlock(
      state.canvas,
      "মোট সদস্য: ${members.size} জন   |   চলমান সহায়তা: ${ongoingCases.size} টি (${FoundationLabels.formatBdt(ongoingCollected)})",
      state.bodyBoldPaint,
      MARGIN + 12f,
      state.y + 8f,
      CONTENT_WIDTH - 24,
    )
    drawTextBlock(
      state.canvas,
      "বিতরণ সম্পূর্ণ সহায়তা: ${completedCases.size} টি   |   মোট বিতরণকৃত: ${FoundationLabels.formatBdt(disbursedTotal)}",
      state.bodyPaint,
      MARGIN + 12f,
      state.y + 28f,
      CONTENT_WIDTH - 24,
    )
    state.y += 66f

    drawMembersDirectorySection(state, members)
    state.y += 12f

    // Aid Contribution Donut Charts inside full report too
    if (aidContributions.isNotEmpty()) {
      val ongoingIds = aidCases.filter { it.status != "disbursed" }.map { it.id }.toSet()
      val completedIds = aidCases.filter { it.status == "disbursed" }.map { it.id }.toSet()
      val ongoingContribs = aidContributions.filter { it.aidCaseId in ongoingIds }
      val completedContribs = aidContributions.filter { it.aidCaseId in completedIds }

      if (ongoingContribs.isNotEmpty()) {
        drawDonutChartCard(
          state = state,
          title = "চলমান সহায়তা — সদস্য অবদান চার্ট",
          subtitle = "চলমান সহায়তায় কে কত টাকা দিয়েছেন",
          badgeText = "${ongoingIds.size} টি চলমান",
          headerStartColor = Color.rgb(217, 119, 6),
          headerEndColor = Color.rgb(234, 88, 12),
          accentColor = Color.rgb(245, 158, 11),
          contributions = ongoingContribs,
        )
      }
      if (completedContribs.isNotEmpty()) {
        drawDonutChartCard(
          state = state,
          title = "বিতরণ সম্পূর্ণ — সদস্য অবদান চার্ট",
          subtitle = "সম্পন্ন সহায়তায় কে কত টাকা দিয়েছেন",
          badgeText = "${completedIds.size} টি সম্পন্ন",
          headerStartColor = Color.rgb(5, 150, 105),
          headerEndColor = Color.rgb(13, 148, 136),
          accentColor = Color.rgb(16, 185, 129),
          contributions = completedContribs,
        )
      }
    }

    drawAidCasesSection(state, aidCases, aidContributions)

    state.finishDocument()
    pdf.writeTo(outputStream)
    pdf.close()
  }

  private fun drawOfficialLetterhead(
    context: Context,
    state: PdfPageState,
    subtitleInfo: String,
  ) {
    val padBgPaint = Paint().apply { color = Color.rgb(206, 224, 198) }
    val padBorderPaint = Paint().apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.5f
      color = Color.rgb(9, 88, 66)
    }
    state.canvas.drawRoundRect(
      RectF(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y + 84f),
      10f,
      10f,
      padBgPaint,
    )
    state.canvas.drawRoundRect(
      RectF(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y + 84f),
      10f,
      10f,
      padBorderPaint,
    )

    val logoBitmap = runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.ic_foundation_emblem)
    }.getOrNull()
    val textStartX = if (logoBitmap != null) {
      state.canvas.drawBitmap(
        logoBitmap,
        null,
        Rect((MARGIN + 10f).toInt(), (state.y + 10f).toInt(), (MARGIN + 74f).toInt(), (state.y + 74f).toInt()),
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
      this.typeface = Typeface.create(state.typeface, Typeface.BOLD)
    }
    val padSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(30, 45, 38)
      textSize = 9.2f
      this.typeface = state.typeface
    }
    drawTextBlock(
      canvas = state.canvas,
      text = "বিসমিল্লাহির রাহমানির রহিম",
      paint = padSubPaint,
      x = textStartX,
      y = state.y + 8f,
      width = headerTextWidth,
    )
    drawTextBlock(
      canvas = state.canvas,
      text = "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
      paint = padTitlePaint,
      x = textStartX,
      y = state.y + 23f,
      width = headerTextWidth,
    )
    drawTextBlock(
      canvas = state.canvas,
      text = "মুছাপুর, ওসমানিয়া, সন্দ্বীপ, চট্টগ্রাম • স্থাপিত: ২০২৫ • $subtitleInfo",
      paint = padSubPaint,
      x = textStartX,
      y = state.y + 50f,
      width = headerTextWidth,
    )
    state.y += 96f
  }

  private fun drawDonutChartCard(
    state: PdfPageState,
    title: String,
    subtitle: String,
    badgeText: String,
    headerStartColor: Int,
    headerEndColor: Int,
    accentColor: Int,
    contributions: List<AidContribution>,
  ) {
    val shares = aggregateAidContributions(contributions)
    val grandTotal = shares.sumOf { it.totalAmountBdt }

    val darkCardBg = Color.rgb(18, 23, 26) // Matches dark theme card from screenshot
    val darkCardBorder = Color.rgb(42, 52, 48)

    val headerHeight = 46f
    val donutAreaHeight = if (shares.isEmpty() || grandTotal <= 0L) 54f else 172f
    val rowHeight = 32f
    val rowGap = 7f
    val initialCardHeight =
      headerHeight + donutAreaHeight + (if (shares.isEmpty()) 0f else 16f)

    // Ensure header + donut fits together cleanly
    state.ensureSpace(initialCardHeight + (if (shares.isNotEmpty()) rowHeight + 16f else 10f))

    val cardLeft = MARGIN
    val cardRight = PAGE_WIDTH - MARGIN
    val headerTop = state.y

    // Estimate rows fitting on current page or split across pages cleanly
    val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkCardBg }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.2f
      color = darkCardBorder
    }

    // Calculate how many rows fit on this page so card border wraps cleanly
    val availableForRows = (PAGE_HEIGHT - 48f) - (headerTop + headerHeight + donutAreaHeight + 16f)
    val maxRowsFirstPage =
      if (shares.isEmpty()) 0
      else ((availableForRows / (rowHeight + rowGap)).toInt()).coerceIn(1, shares.size)
    val firstPageRows = shares.take(maxRowsFirstPage)
    val firstCardHeight =
      headerHeight +
        donutAreaHeight +
        (if (firstPageRows.isEmpty()) 12f else 16f + firstPageRows.size * (rowHeight + rowGap) + 8f)

    // Draw dark card background + border
    val cardRect = RectF(cardLeft, headerTop, cardRight, headerTop + firstCardHeight)
    state.canvas.drawRoundRect(cardRect, 16f, 16f, cardBgPaint)
    state.canvas.drawRoundRect(cardRect, 16f, 16f, cardBorderPaint)

    // Gradient Header clipped nicely with rounded top
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        cardLeft,
        headerTop,
        cardRight,
        headerTop,
        headerStartColor,
        headerEndColor,
        Shader.TileMode.CLAMP,
      )
    }
    state.canvas.drawRoundRect(
      RectF(cardLeft, headerTop, cardRight, headerTop + headerHeight),
      16f,
      16f,
      headerPaint,
    )
    // Flatten bottom corners of header strip
    state.canvas.drawRect(
      cardLeft,
      headerTop + headerHeight - 12f,
      cardRight,
      headerTop + headerHeight,
      headerPaint,
    )

    val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 12.5f
      this.typeface = Typeface.create(state.typeface, Typeface.BOLD)
    }
    val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(225, 255, 255, 255)
      textSize = 9f
      this.typeface = state.typeface
    }
    drawTextBlock(state.canvas, title, headerTitlePaint, cardLeft + 14f, headerTop + 8f, CONTENT_WIDTH - 120)
    drawTextBlock(state.canvas, subtitle, headerSubPaint, cardLeft + 14f, headerTop + 26f, CONTENT_WIDTH - 120)

    // Header badge pill
    val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 9.5f
      this.typeface = Typeface.create(state.typeface, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val badgeW = (badgePaint.measureText(badgeText) + 18f).coerceAtLeast(60f)
    val badgeRect = RectF(cardRight - badgeW - 14f, headerTop + 12f, cardRight - 14f, headerTop + 34f)
    state.canvas.drawRoundRect(
      badgeRect,
      11f,
      11f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(56, 255, 255, 255) },
    )
    state.canvas.drawText(badgeText, badgeRect.centerX(), headerTop + 26.5f, badgePaint)

    var innerY = headerTop + headerHeight + 12f

    if (shares.isEmpty() || grandTotal <= 0L) {
      val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(180, 190, 186)
        textSize = 10f
        this.typeface = state.typeface
      }
      drawTextBlock(
        state.canvas,
        "এই বিভাগে এখনো কোনো সদস্যের সহায়তা রেকর্ড করা হয়নি।",
        emptyPaint,
        cardLeft + 16f,
        innerY + 10f,
        CONTENT_WIDTH - 32,
      )
      state.y = headerTop + firstCardHeight + 12f
      return
    }

    // Centered Donut Ring Chart matching the exact screenshot proportions
    val ringDiameter = 128f
    val ringStroke = 21f
    val centerX = PAGE_WIDTH / 2f
    val centerY = innerY + ringDiameter / 2f + 4f
    val arcOval = RectF(
      centerX - (ringDiameter - ringStroke) / 2f,
      centerY - (ringDiameter - ringStroke) / 2f,
      centerX + (ringDiameter - ringStroke) / 2f,
      centerY + (ringDiameter - ringStroke) / 2f,
    )
    val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = ringStroke
      strokeCap = Paint.Cap.BUTT
    }

    var startAngle = -90f
    val gapDegrees = if (shares.size > 1) 3.5f else 0f
    shares.forEachIndexed { idx, share ->
      val sweep = (share.totalAmountBdt.toFloat() / grandTotal.toFloat()) * 360f
      arcPaint.color = JewelColorsInt[idx % JewelColorsInt.size]
      state.canvas.drawArc(
        arcOval,
        startAngle,
        (sweep - gapDegrees).coerceAtLeast(2f),
        false,
        arcPaint,
      )
      startAngle += sweep
    }

    // Center Donut Text: "N জন সদস্য" & "৳X,XX,XXX"
    val centerCountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(200, 208, 204)
      textSize = 9.5f
      this.typeface = state.typeface
      textAlign = Paint.Align.CENTER
    }
    val centerAmountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 14f
      this.typeface = Typeface.create(state.typeface, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    state.canvas.drawText("${shares.size} জন সদস্য", centerX, centerY - 4f, centerCountPaint)
    state.canvas.drawText(FoundationLabels.formatBdt(grandTotal), centerX, centerY + 14f, centerAmountPaint)

    innerY = centerY + ringDiameter / 2f + 16f

    // Subtle divider line inside dark card
    state.canvas.drawLine(
      cardLeft + 16f,
      innerY,
      cardRight - 16f,
      innerY,
      Paint().apply {
        color = darkCardBorder
        strokeWidth = 1f
      },
    )
    innerY += 12f

    // Render first page rows inside dark card
    firstPageRows.forEachIndexed { idx, share ->
      drawColorfulChartMemberRow(
        canvas = state.canvas,
        typeface = state.typeface,
        left = cardLeft + 14f,
        top = innerY,
        right = cardRight - 14f,
        height = rowHeight,
        darkCardBg = darkCardBg,
        jewelColor = JewelColorsInt[idx % JewelColorsInt.size],
        memberCode = share.memberCode,
        memberName = share.memberName,
        amountText = FoundationLabels.formatBdt(share.totalAmountBdt),
      )
      innerY += rowHeight + rowGap
    }

    state.y = headerTop + firstCardHeight + 12f

    // Overflow rows on next page(s) inside matching dark card continuation
    var offset = maxRowsFirstPage
    while (offset < shares.size) {
      state.finishAndStartNewPage()
      val maxPerPage = ((PAGE_HEIGHT - 84f) / (rowHeight + rowGap)).toInt().coerceAtLeast(1)
      val chunk = shares.subList(offset, (offset + maxPerPage).coerceAtMost(shares.size))
      val contHeight = 20f + chunk.size * (rowHeight + rowGap) + 6f
      val contTop = state.y
      state.canvas.drawRoundRect(
        RectF(cardLeft, contTop, cardRight, contTop + contHeight),
        16f,
        16f,
        cardBgPaint,
      )
      state.canvas.drawRoundRect(
        RectF(cardLeft, contTop, cardRight, contTop + contHeight),
        16f,
        16f,
        cardBorderPaint,
      )
      var rowY = contTop + 12f
      chunk.forEachIndexed { localIdx, share ->
        val globalIdx = offset + localIdx
        drawColorfulChartMemberRow(
          canvas = state.canvas,
          typeface = state.typeface,
          left = cardLeft + 14f,
          top = rowY,
          right = cardRight - 14f,
          height = rowHeight,
          darkCardBg = darkCardBg,
          jewelColor = JewelColorsInt[globalIdx % JewelColorsInt.size],
          memberCode = share.memberCode,
          memberName = share.memberName,
          amountText = FoundationLabels.formatBdt(share.totalAmountBdt),
        )
        rowY += rowHeight + rowGap
      }
      state.y = contTop + contHeight + 12f
      offset += chunk.size
    }
  }

  private fun drawColorfulChartMemberRow(
    canvas: Canvas,
    typeface: Typeface,
    left: Float,
    top: Float,
    right: Float,
    height: Float,
    darkCardBg: Int,
    jewelColor: Int,
    memberCode: String,
    memberName: String,
    amountText: String,
  ) {
    val rowBg = blendOverDark(darkCardBg, jewelColor, 0.14f)
    val badgeBg = blendOverDark(darkCardBg, jewelColor, 0.24f)

    canvas.drawRoundRect(
      RectF(left, top, right, top + height),
      10f,
      10f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rowBg },
    )

    val centerY = top + height / 2f
    var cursorX = left + 14f

    // Colored circle dot
    canvas.drawCircle(
      cursorX + 4f,
      centerY,
      4.5f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = jewelColor },
    )
    cursorX += 18f

    // Tinted Member Code Pill (MEM-012)
    if (memberCode.isNotBlank()) {
      val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = jewelColor
        textSize = 9.5f
        this.typeface = Typeface.create(typeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
      val pillW = (codePaint.measureText(memberCode) + 16f).coerceAtLeast(52f)
      val pillRect = RectF(cursorX, top + 6f, cursorX + pillW, top + height - 6f)
      canvas.drawRoundRect(
        pillRect,
        6f,
        6f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBg },
      )
      canvas.drawText(memberCode, pillRect.centerX(), centerY + 3.5f, codePaint)
      cursorX += pillW + 10f
    }

    // Amount on right
    val amountPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = jewelColor
      textSize = 11f
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
      textAlign = Paint.Align.RIGHT
    }
    canvas.drawText(amountText, right - 12f, centerY + 4f, amountPaint)
    val amountWidth = amountPaint.measureText(amountText) + 18f

    // Member Name
    val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 11f
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
    }
    val maxNameW = (right - amountWidth - cursorX).coerceAtLeast(40f)
    val fittedName =
      android.text.TextUtils.ellipsize(
        memberName,
        namePaint,
        maxNameW,
        android.text.TextUtils.TruncateAt.END,
      ).toString()
    canvas.drawText(fittedName, cursorX, centerY + 4f, namePaint)
  }

  private fun drawAidCasesSection(
    state: PdfPageState,
    aidCases: List<AidCase>,
    aidContributions: List<AidContribution>,
  ) {
    state.ensureSpace(44f)
    state.y += drawTextBlock(
      canvas = state.canvas,
      text = "মানবিক সহায়তার বিস্তারিত তালিকা (${aidCases.size} টি কার্যক্রম)",
      paint = state.sectionPaint,
      x = MARGIN,
      y = state.y,
      width = CONTENT_WIDTH,
    ) + 6f
    state.canvas.drawLine(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y, state.dividerPaint)
    state.y += 8f

    if (aidCases.isEmpty()) {
      state.y += drawTextBlock(state.canvas, "কোনো মানবিক সহায়তার রেকর্ড পাওয়া যায়নি।", state.mutedPaint, MARGIN, state.y, CONTENT_WIDTH) + 12f
      return
    }

    val contribsByCase = aidContributions.groupBy { it.aidCaseId }
    aidCases.forEachIndexed { index, aid ->
      val caseContribs = contribsByCase[aid.id].orEmpty()
      val collectedSum = caseContribs.sumOf { it.amountBdt }
      val accent =
        if (aid.status == "disbursed") Color.rgb(5, 150, 105) else Color.rgb(217, 119, 6)
      val bgTint =
        if (aid.status == "disbursed") Color.rgb(236, 253, 245) else Color.rgb(255, 247, 237)

      val headerText =
        "${index + 1}. ${aid.beneficiaryName} (${aid.villageArea}) — ${FoundationLabels.aidCategoryLabel(aid.category)}"
      val detailText =
        "লক্ষ্যমাত্রা: ${FoundationLabels.formatBdt(aid.requestedAmountBdt)} | সংগৃহীত: ${FoundationLabels.formatBdt(collectedSum)} | বিতরণকৃত: ${FoundationLabels.formatBdt(aid.disbursedAmountBdt)} | অবস্থা: ${FoundationLabels.aidStatusLabel(aid.status)}" +
          if (aid.description.isNotBlank()) "\nবিবরণ: ${aid.description}" else ""
      val contribLine =
        if (caseContribs.isNotEmpty()) {
          "সহায়তাকারী সদস্য: " +
            caseContribs.joinToString(", ") {
              "${it.memberName} (${FoundationLabels.formatBdt(it.amountBdt)})"
            }
        } else {
          ""
        }

      val h1 = measureTextHeight(headerText, state.bodyBoldPaint, CONTENT_WIDTH - 24)
      val h2 = measureTextHeight(detailText, state.bodyPaint, CONTENT_WIDTH - 24)
      val h3 =
        if (contribLine.isNotEmpty())
          measureTextHeight(contribLine, state.bodyPaint, CONTENT_WIDTH - 24) + 4f
        else 0f
      val boxHeight = h1 + h2 + h3 + 18f
      state.ensureSpace(boxHeight + 6f)

      val rect = RectF(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y + boxHeight)
      state.canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgTint })
      // Left colorful accent bar
      state.canvas.drawRoundRect(
        RectF(MARGIN, state.y, MARGIN + 5f, state.y + boxHeight),
        4f,
        4f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent },
      )

      drawTextBlock(state.canvas, headerText, state.bodyBoldPaint, MARGIN + 12f, state.y + 6f, CONTENT_WIDTH - 24)
      drawTextBlock(state.canvas, detailText, state.bodyPaint, MARGIN + 12f, state.y + 8f + h1, CONTENT_WIDTH - 24)
      if (contribLine.isNotEmpty()) {
        drawTextBlock(
          state.canvas,
          contribLine,
          state.bodyPaint,
          MARGIN + 12f,
          state.y + 12f + h1 + h2,
          CONTENT_WIDTH - 24,
        )
      }
      state.y += boxHeight + 8f
    }
  }

  private fun drawMembersDirectorySection(
    state: PdfPageState,
    members: List<Member>,
  ) {
    state.ensureSpace(44f)
    state.y += drawTextBlock(
      canvas = state.canvas,
      text = "সদস্যদের পূর্ণাঙ্গ তালিকা ও ঠিকানা (${members.size} জন)",
      paint = state.sectionPaint,
      x = MARGIN,
      y = state.y,
      width = CONTENT_WIDTH,
    ) + 6f
    state.canvas.drawLine(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y, state.dividerPaint)
    state.y += 10f

    if (members.isEmpty()) {
      state.y += drawTextBlock(state.canvas, "কোনো সদস্য রেকর্ড পাওয়া যায়নি।", state.mutedPaint, MARGIN, state.y, CONTENT_WIDTH) + 12f
      return
    }

    members.forEachIndexed { index, m ->
      val accent = JewelColorsInt[index % JewelColorsInt.size]
      val bgTint = Color.rgb(
        (255 * 0.91f + Color.red(accent) * 0.09f).toInt(),
        (255 * 0.91f + Color.green(accent) * 0.09f).toInt(),
        (255 * 0.91f + Color.blue(accent) * 0.09f).toInt(),
      )
      val badgeTint = Color.rgb(
        (255 * 0.80f + Color.red(accent) * 0.20f).toInt(),
        (255 * 0.80f + Color.green(accent) * 0.20f).toInt(),
        (255 * 0.80f + Color.blue(accent) * 0.20f).toInt(),
      )

      val countryDisplay =
        if (m.city.isNotBlank()) "${m.country} (${m.city})" else m.country.ifBlank { "উল্লেখ নেই" }
      val lineage =
        listOfNotNull(
          m.fatherName.takeIf { it.isNotBlank() }?.let { "পিতা: $it" },
          m.houseName.takeIf { it.isNotBlank() }?.let { "বাড়ি: $it" },
        ).joinToString("  |  ")

      val line1 = buildString {
        append("পদবি: ${FoundationLabels.memberRoleLabel(m.role)}   •   দেশ: $countryDisplay")
        if (m.bloodGroup.isNotBlank()) append("   •   রক্তের গ্রুপ: ${m.bloodGroup}")
      }
      val line2 = buildString {
        append("গ্রাম / ঠিকানা: ${m.villageArea.ifBlank { "উল্লেখ নেই" }}")
        if (lineage.isNotBlank()) append("\n$lineage")
      }
      val line3 = buildString {
        append("ফোন / হোয়াটসঅ্যাপ: ${m.phone.ifBlank { "উল্লেখ নেই" }}")
        if (m.email.isNotBlank()) append("   •   ইমেইল: ${m.email}")
        if (m.emergencyContact.isNotBlank()) append("   •   জরুরি: ${m.emergencyContact}")
        if (m.joinDate.isNotBlank()) append("   •   যোগদান: ${m.joinDate}")
      }

      val avatarSpace = 48f
      val textWidth = (CONTENT_WIDTH - 24f - avatarSpace).toInt()
      val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(15, 23, 42)
        textSize = 11f
        this.typeface = Typeface.create(state.typeface, Typeface.BOLD)
      }
      val hName = measureTextHeight("${m.memberCode}  •  ${m.fullName}", namePaint, textWidth)
      val h1 = measureTextHeight(line1, state.bodyPaint, textWidth)
      val h2 = measureTextHeight(line2, state.bodyPaint, textWidth)
      val h3 = measureTextHeight(line3, state.bodyPaint, textWidth)
      val cardHeight = maxOf(62f, hName + h1 + h2 + h3 + 24f)

      state.ensureSpace(cardHeight + 8f)

      val cardRect = RectF(MARGIN, state.y, PAGE_WIDTH - MARGIN, state.y + cardHeight)
      state.canvas.drawRoundRect(
        cardRect,
        12f,
        12f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgTint },
      )
      state.canvas.drawRoundRect(
        cardRect,
        12f,
        12f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = 0.9f
          color = badgeTint
        },
      )
      // Left colorful accent strip
      state.canvas.drawRoundRect(
        RectF(MARGIN, state.y, MARGIN + 6f, state.y + cardHeight),
        5f,
        5f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent },
      )

      // Avatar Photo or Colored Initial Circle on Left
      val avatarLeft = MARGIN + 14f
      val avatarTop = state.y + 12f
      val avatarSize = 36f
      val avatarRect = RectF(avatarLeft, avatarTop, avatarLeft + avatarSize, avatarTop + avatarSize)
      val photoFile = m.photoUri.takeIf { it.startsWith("/") }?.let { File(it) }
      val memberBmp =
        if (photoFile != null && photoFile.exists()) {
          runCatching { BitmapFactory.decodeFile(photoFile.absolutePath) }.getOrNull()
        } else null

      if (memberBmp != null) {
        state.canvas.save()
        val clipPath = android.graphics.Path().apply {
          addRoundRect(avatarRect, 8f, 8f, android.graphics.Path.Direction.CW)
        }
        state.canvas.clipPath(clipPath)
        state.canvas.drawBitmap(memberBmp, null, avatarRect, Paint(Paint.ANTI_ALIAS_FLAG))
        state.canvas.restore()
      } else {
        state.canvas.drawRoundRect(
          avatarRect,
          8f,
          8f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent },
        )
        val initPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 15f
          this.typeface = Typeface.create(state.typeface, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
        val initial = m.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "স"
        state.canvas.drawText(initial, avatarRect.centerX(), avatarRect.centerY() + 5f, initPaint)
      }

      val textX = avatarLeft + avatarSize + 10f
      var cursorY = state.y + 8f

      // Member code pill + Name header
      val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        textSize = 9f
        this.typeface = Typeface.create(state.typeface, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
      val codeW = (codePaint.measureText(m.memberCode) + 14f).coerceAtLeast(48f)
      val codeRect = RectF(textX, cursorY, textX + codeW, cursorY + 15f)
      state.canvas.drawRoundRect(codeRect, 5f, 5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeTint })
      state.canvas.drawText(m.memberCode, codeRect.centerX(), cursorY + 10.5f, codePaint)

      drawTextBlock(
        state.canvas,
        m.fullName,
        namePaint,
        textX + codeW + 8f,
        cursorY - 1f,
        (textWidth - codeW - 8f).toInt(),
      )
      cursorY += hName + 3f

      drawTextBlock(state.canvas, line1, state.bodyPaint, textX, cursorY, textWidth)
      cursorY += h1 + 2f
      drawTextBlock(state.canvas, line2, state.bodyPaint, textX, cursorY, textWidth)
      cursorY += h2 + 2f
      drawTextBlock(state.canvas, line3, state.bodyPaint, textX, cursorY, textWidth)

      state.y += cardHeight + 8f
    }
  }

  private fun blendOverDark(base: Int, overlay: Int, alpha: Float): Int {
    val inv = 1f - alpha
    val r = (Color.red(base) * inv + Color.red(overlay) * alpha).toInt().coerceIn(0, 255)
    val g = (Color.green(base) * inv + Color.green(overlay) * alpha).toInt().coerceIn(0, 255)
    val b = (Color.blue(base) * inv + Color.blue(overlay) * alpha).toInt().coerceIn(0, 255)
    return Color.rgb(r, g, b)
  }

  private class PdfPageState(
    val pdf: PdfDocument,
    val typeface: Typeface,
  ) {
    var pageNumber = 1
    var currentPage: PdfDocument.Page =
      pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
    var canvas: Canvas = currentPage.canvas
    var y: Float = MARGIN

    val rowAltPaint = Paint().apply { color = Color.rgb(248, 250, 249) }
    val dividerPaint = Paint().apply {
      color = Color.rgb(212, 222, 218)
      strokeWidth = 1f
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
      currentPage =
        pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
      canvas = currentPage.canvas
      y = MARGIN
    }

    fun ensureSpace(neededHeight: Float) {
      if (y + neededHeight > PAGE_HEIGHT - 44f) {
        finishAndStartNewPage()
      }
    }

    fun finishDocument() {
      drawTextBlock(
        canvas = canvas,
        text = "পৃষ্ঠা $pageNumber • হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
        paint = mutedPaint,
        x = MARGIN,
        y = PAGE_HEIGHT - 26f,
        width = CONTENT_WIDTH,
      )
      pdf.finishPage(currentPage)
    }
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
