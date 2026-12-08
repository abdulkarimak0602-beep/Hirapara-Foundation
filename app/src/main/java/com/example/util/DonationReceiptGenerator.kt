package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import java.io.File
import java.io.FileOutputStream

object DonationReceiptGenerator {
  private const val WIDTH = 1600
  private const val HEIGHT = 1020

  fun createReceiptBitmap(
    context: Context,
    donation: Donation,
    member: Member? = null,
  ): Bitmap {
    val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)

    val baseTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT
    val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

    val emeraldDark = Color.rgb(11, 79, 50)
    val sageBg = Color.rgb(218, 239, 224)
    val crimsonRed = Color.rgb(185, 28, 28)
    val creamFill = Color.rgb(245, 241, 227)
    val creamStroke = Color.rgb(200, 190, 166)
    val mintPillBg = Color.rgb(209, 250, 229)
    val mintPillStroke = Color.rgb(52, 211, 153)
    val darkText = Color.rgb(23, 33, 28)
    val mutedText = Color.rgb(75, 85, 80)

    // 1. Outer Dark Green Frame
    val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 10f
      color = emeraldDark
    }
    canvas.drawRect(14f, 14f, WIDTH - 14f, HEIGHT - 14f, framePaint)

    // 2. Centered Watermark Logo
    val logoBitmap = runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.ic_foundation_emblem)
    }.getOrNull()
    if (logoBitmap != null) {
      val wmSize = 460
      val wmLeft = (WIDTH - wmSize) / 2
      val wmTop = 310
      val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 24 }
      canvas.drawBitmap(
        logoBitmap,
        null,
        Rect(wmLeft, wmTop, wmLeft + wmSize, wmTop + wmSize),
        wmPaint,
      )
    }

    // 3. Top Official Header Card (Sage Green)
    val headerRect = RectF(44f, 40f, WIDTH - 44f, 226f)
    val headerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = sageBg
    }
    val headerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2.5f
      color = emeraldDark
    }
    canvas.drawRoundRect(headerRect, 22f, 22f, headerFillPaint)
    canvas.drawRoundRect(headerRect, 22f, 22f, headerBorderPaint)

    if (logoBitmap != null) {
      val logoSize = 140
      val logoLeft = 72
      val logoTop = 62
      canvas.drawBitmap(
        logoBitmap,
        null,
        Rect(logoLeft, logoTop, logoLeft + logoSize, logoTop + logoSize),
        Paint(Paint.ANTI_ALIAS_FLAG),
      )
    }

    val centerTextX = WIDTH / 2f + 24f
    val bismillahPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = darkText
      textSize = 26f
      typeface = boldTypeface
      textAlign = Paint.Align.CENTER
    }
    val orgTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = emeraldDark
      textSize = 46f
      typeface = boldTypeface
      textAlign = Paint.Align.CENTER
    }
    val orgSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = darkText
      textSize = 25f
      typeface = boldTypeface
      textAlign = Paint.Align.CENTER
    }
    val orgAddrPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedText
      textSize = 23f
      typeface = baseTypeface
      textAlign = Paint.Align.CENTER
    }

    canvas.drawText("বিসমিল্লাহির রাহমানির রহিম", centerTextX, 82f, bismillahPaint)
    canvas.drawText("হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন", centerTextX, 134f, orgTitlePaint)
    canvas.drawText("একটি অরাজনৈতিক ও সমাজ-সেবামূলক সংগঠন", centerTextX, 172f, orgSubPaint)
    canvas.drawText("মুছাপুর, ওসমানিয়া, সন্দ্বীপ, চট্টগ্রাম। স্থাপিত: ২০২৫", centerTextX, 206f, orgAddrPaint)

    // 4. Crimson Red Pill Badge: টাকার রশিদ / MONEY RECEIPT
    val pillRect = RectF(WIDTH / 2f - 210f, 260f, WIDTH / 2f + 210f, 314f)
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = crimsonRed }
    canvas.drawRoundRect(pillRect, 27f, 27f, pillPaint)
    val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 27f
      typeface = boldTypeface
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText("টাকার রশিদ / MONEY RECEIPT", WIDTH / 2f, 297f, pillTextPaint)

    // Paints for Form Rows
    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = darkText
      textSize = 27f
      typeface = boldTypeface
    }
    val valueBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = darkText
      textSize = 28f
      typeface = boldTypeface
    }
    val valueNormalPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = mutedText
      textSize = 25f
      typeface = baseTypeface
    }
    val boxFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = creamFill
    }
    val boxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2f
      color = creamStroke
    }
    val mintBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = mintPillBg
    }
    val mintBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.8f
      color = mintPillStroke
    }
    val mintTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = emeraldDark
      textSize = 22f
      typeface = boldTypeface
      textAlign = Paint.Align.CENTER
    }

    fun drawFieldBox(left: Float, top: Float, right: Float, bottom: Float) {
      val rect = RectF(left, top, right, bottom)
      canvas.drawRoundRect(rect, 12f, 12f, boxFillPaint)
      canvas.drawRoundRect(rect, 12f, 12f, boxStrokePaint)
    }

    // Row 1: Voucher No & Date
    val row1Top = 350f
    canvas.drawText("রশিদ নং / Voucher No :", 44f, row1Top + 37f, labelPaint)
    drawFieldBox(318f, row1Top, 560f, row1Top + 56f)
    canvas.drawText(donation.receiptNo.ifBlank { "HP-REC-001" }, 338f, row1Top + 38f, valueBoldPaint)

    canvas.drawText("তারিখ / Date :", 1140f, row1Top + 37f, labelPaint)
    drawFieldBox(1310f, row1Top, WIDTH - 44f, row1Top + 56f)
    canvas.drawText(donation.dateLabel.ifBlank { "২০২৬" }, 1330f, row1Top + 38f, valueBoldPaint)

    // Row 2: Name + Father + MemberCode Pill + House Name
    val row2Top = 434f
    canvas.drawText("নাম / Name :", 44f, row2Top + 42f, labelPaint)
    drawFieldBox(290f, row2Top, WIDTH - 44f, row2Top + 66f)

    var cursorX = 312f
    val donorDisplay = donation.donorName.ifBlank { member?.fullName ?: "সম্মানিত দাতা" }
    canvas.drawText(donorDisplay, cursorX, row2Top + 43f, valueBoldPaint)
    cursorX += valueBoldPaint.measureText(donorDisplay) + 16f

    val fatherName = member?.fatherName?.trim().orEmpty()
    if (fatherName.isNotEmpty()) {
      val fatherLabel = "(পিতা: $fatherName)"
      canvas.drawText(fatherLabel, cursorX, row2Top + 43f, valueNormalPaint)
      cursorX += valueNormalPaint.measureText(fatherLabel) + 18f
    }

    val code = donation.memberCode.ifBlank { member?.memberCode.orEmpty() }
    if (code.isNotBlank()) {
      val pillW = (mintTextPaint.measureText(code) + 30f).coerceAtLeast(100f)
      val codeRect = RectF(cursorX, row2Top + 14f, cursorX + pillW, row2Top + 52f)
      canvas.drawRoundRect(codeRect, 8f, 8f, mintBgPaint)
      canvas.drawRoundRect(codeRect, 8f, 8f, mintBorderPaint)
      canvas.drawText(code, codeRect.centerX(), row2Top + 40f, mintTextPaint)
    }

    val houseName = member?.houseName?.trim().orEmpty()
    if (houseName.isNotEmpty()) {
      val rightHousePaint = TextPaint(valueNormalPaint).apply { textAlign = Paint.Align.RIGHT }
      canvas.drawText(houseName, WIDTH - 66f, row2Top + 43f, rightHousePaint)
    }

    // Row 3: Address
    val row3Top = 524f
    canvas.drawText("ঠিকানা / Address :", 44f, row3Top + 42f, labelPaint)
    drawFieldBox(290f, row3Top, WIDTH - 44f, row3Top + 66f)
    val addressParts = buildList {
      member?.villageArea?.takeIf { it.isNotBlank() }?.let { add(it) }
      member?.country?.takeIf { it.isNotBlank() }?.let { add("প্রবাস: $it") }
      member?.phone?.takeIf { it.isNotBlank() }?.let { add("ফোন: $it") }
    }
    val addressText =
      if (addressParts.isNotEmpty()) addressParts.joinToString(" • ")
      else "মুছাপুর, সন্দ্বীপ, চট্টগ্রাম"
    canvas.drawText(addressText, 312f, row3Top + 43f, valueBoldPaint)

    // Row 4: Amount + Payment Method Pill + Purpose
    val row4Top = 614f
    canvas.drawText("পরিমাণ / Amount :", 44f, row4Top + 42f, labelPaint)
    drawFieldBox(290f, row4Top, 780f, row4Top + 66f)
    val amountDisplay = "${FoundationLabels.formatBdt(donation.amountBdt)}/-"
    val amountPaint = TextPaint(valueBoldPaint).apply { textSize = 32f }
    canvas.drawText(amountDisplay, 312f, row4Top + 45f, amountPaint)

    val methodText = donation.paymentMethod.ifBlank { "Bank" }
    val methodW = (mintTextPaint.measureText(methodText) + 36f).coerceAtLeast(120f)
    val methodRect = RectF(762f - methodW, row4Top + 13f, 762f, row4Top + 53f)
    canvas.drawRoundRect(methodRect, 8f, 8f, mintBgPaint)
    canvas.drawRoundRect(methodRect, 8f, 8f, mintBorderPaint)
    canvas.drawText(methodText, methodRect.centerX(), row4Top + 40f, mintTextPaint)

    canvas.drawText("বাবদ / Purpose :", 802f, row4Top + 42f, labelPaint)
    val purposeBoxLeft = 1020f
    val purposeBoxRight = WIDTH - 44f
    drawFieldBox(purposeBoxLeft, row4Top, purposeBoxRight, row4Top + 66f)
    val purposeText = FoundationLabels.donationCategoryLabel(donation.category)
    val maxPurposeWidth = (purposeBoxRight - purposeBoxLeft) - 40f
    val purposePaint = TextPaint(valueBoldPaint)
    while (purposePaint.textSize > 18f && purposePaint.measureText(purposeText) > maxPurposeWidth) {
      purposePaint.textSize -= 1f
    }
    val fittedPurpose =
      android.text.TextUtils.ellipsize(
        purposeText,
        purposePaint,
        maxPurposeWidth,
        android.text.TextUtils.TruncateAt.END,
      ).toString()
    val purposeBaselineY =
      row4Top + 33f - (purposePaint.descent() + purposePaint.ascent()) / 2f
    canvas.drawText(fittedPurpose, purposeBoxLeft + 20f, purposeBaselineY, purposePaint)

    // Row 5: In Words
    val row5Top = 704f
    canvas.drawText("কথায় / In Words :", 44f, row5Top + 42f, labelPaint)
    drawFieldBox(290f, row5Top, WIDTH - 44f, row5Top + 66f)
    val inWordsText = formatBdtInWords(donation.amountBdt)
    canvas.drawText(inWordsText, 312f, row5Top + 43f, valueBoldPaint)

    // 5. Signature Lines
    val sigY = 875f
    val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2.5f
      color = mutedText
      pathEffect = DashPathEffect(floatArrayOf(6f, 6f), 0f)
    }
    canvas.drawLine(90f, sigY, 410f, sigY, dashedPaint)
    canvas.drawLine(WIDTH - 410f, sigY, WIDTH - 90f, sigY, dashedPaint)

    val sigLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = darkText
      textSize = 26f
      typeface = boldTypeface
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText("আদায়কারীর স্বাক্ষর", 250f, sigY + 38f, sigLabelPaint)
    canvas.drawText("অনুমোদনকারীর স্বাক্ষর", WIDTH - 250f, sigY + 38f, sigLabelPaint)

    // 6. Crimson Red Bottom Footer Banner
    val footerTop = HEIGHT - 76f
    canvas.drawRect(19f, footerTop, WIDTH - 19f, HEIGHT - 19f, pillPaint)
    val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 23f
      typeface = boldTypeface
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText(
      "বি: দ্র: আপনার মানবসেবামূলক অনুদান এলাকার কার্যক্রমে অনুপ্রেরণা যোগায়। ধন্যবাদ।",
      WIDTH / 2f,
      footerTop + 37f,
      footerPaint,
    )

    return bitmap
  }

  fun shareReceiptImage(
    context: Context,
    donation: Donation,
    member: Member? = null,
  ): Result<Unit> {
    return runCatching {
      val bitmap = createReceiptBitmap(context, donation, member)
      val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
      val safeCode = donation.receiptNo.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "receipt" }
      val file = File(receiptsDir, "Hirapara_Receipt_${safeCode}.png")
      FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

      val purposeLabel = FoundationLabels.donationCategoryLabel(donation.category)
      val shareCaption =
        "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন — অনুদান রসিদ\n" +
          "দাতা: ${donation.donorName}\n" +
          "বাবদ: $purposeLabel\n" +
          "পরিমাণ: ${FoundationLabels.formatBdt(donation.amountBdt)}\n" +
          "রসিদ নং: ${donation.receiptNo} • তারিখ: ${donation.dateLabel}\n" +
          "আপনার মানবসেবামূলক অনুদানের জন্য আন্তরিক ধন্যবাদ।"

      val shareIntent =
        Intent(Intent.ACTION_SEND).apply {
          type = "image/png"
          putExtra(Intent.EXTRA_STREAM, uri)
          putExtra(Intent.EXTRA_TEXT, shareCaption)
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
      val chooser = Intent.createChooser(shareIntent, "হোয়াটসঅ্যাপ বা সোশ্যাল মিডিয়ায় রসিদ পাঠান")
      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(chooser)
    }
  }

  fun formatBdtInWords(amount: Long): String {
    if (amount <= 0L) return "শূন্য টাকা মাত্র (Zero Taka Only)"
    val english = numberToEnglishWords(amount)
    return "${FoundationLabels.formatBdt(amount)} টাকা মাত্র ($english Taka Only)"
  }

  private fun numberToEnglishWords(n: Long): String {
    if (n == 0L) return "Zero"
    val ones = arrayOf(
      "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
      "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
      "Seventeen", "Eighteen", "Nineteen"
    )
    val tens = arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")

    fun underThousand(num: Int): String {
      return buildString {
        if (num >= 100) {
          append(ones[num / 100]).append(" Hundred")
          if (num % 100 != 0) append(" ")
        }
        val rem = num % 100
        if (rem >= 20) {
          append(tens[rem / 10])
          if (rem % 10 != 0) append(" ").append(ones[rem % 10])
        } else if (rem > 0) {
          append(ones[rem])
        }
      }
    }

    val parts = mutableListOf<String>()
    var rem = n
    val crore = (rem / 10_000_000L).toInt()
    if (crore > 0) {
      parts.add("${underThousand(crore)} Crore")
      rem %= 10_000_000L
    }
    val lakh = (rem / 100_000L).toInt()
    if (lakh > 0) {
      parts.add("${underThousand(lakh)} Lakh")
      rem %= 100_000L
    }
    val thousand = (rem / 1000L).toInt()
    if (thousand > 0) {
      parts.add("${underThousand(thousand)} Thousand")
      rem %= 1000L
    }
    if (rem > 0) {
      parts.add(underThousand(rem.toInt()))
    }
    return parts.joinToString(" ")
  }
}
