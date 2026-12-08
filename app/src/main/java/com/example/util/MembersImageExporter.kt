package com.example.util

import android.content.ContentValues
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
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.example.R
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object MembersImageExporter {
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

  fun createCompactMembersListBitmap(
    context: Context,
    members: List<Member>,
  ): Bitmap {
    val count = members.size
    val rowHeight = if (count <= 32) 66f else 58f
    val rowGap = if (count <= 32) 6f else 4f
    val rowStride = rowHeight + rowGap

    val headerTop = 18f
    val headerHeight = 106f
    val listStartY = headerTop + headerHeight + 14f
    val footerHeight = 44f
    val minBodyHeight = if (count == 0) 320f else count * rowStride
    val totalHeight = (listStartY + minBodyHeight + footerHeight).toInt().coerceAtLeast(520)

    val bitmap = Bitmap.createBitmap(IMAGE_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // Deep obsidian-emerald canvas background so colorful cards pop sharply on mobile screens
    canvas.drawColor(Color.rgb(11, 18, 16))

    val baseTypeface =
      runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
        ?: Typeface.DEFAULT
    val boldTypeface = Typeface.create(baseTypeface, Typeface.BOLD)

    // Compact Top Header Banner
    val headerRect = RectF(20f, headerTop, IMAGE_WIDTH - 20f, headerTop + headerHeight)
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        headerRect.left,
        headerRect.top,
        headerRect.right,
        headerRect.bottom,
        Color.rgb(6, 78, 59),
        Color.rgb(15, 118, 110),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRoundRect(headerRect, 20f, 20f, headerPaint)
    canvas.drawRoundRect(
      headerRect,
      20f,
      20f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        color = Color.rgb(52, 211, 153)
      },
    )

    val logo = runCatching {
      BitmapFactory.decodeResource(context.resources, R.drawable.ic_foundation_emblem)
    }.getOrNull()
    if (logo != null) {
      canvas.drawBitmap(logo, null, Rect(40, 35, 112, 107), Paint(Paint.ANTI_ALIAS_FLAG))
    }

    val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 30f
      typeface = boldTypeface
    }
    val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(167, 243, 208)
      textSize = 20f
      typeface = baseTypeface
    }
    val textStartX = if (logo != null) 132f else 42f
    canvas.drawText("হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন", textStartX, 66f, titlePaint)
    canvas.drawText(
      "সদস্য তালিকা (${members.size} জন) • নাম, পদবি, পিতার নাম ও বাড়ি",
      textStartX,
      100f,
      subtitlePaint,
    )

    if (members.isEmpty()) {
      val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(203, 213, 225)
        textSize = 26f
        typeface = baseTypeface
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText("কোনো সদস্য পাওয়া যায়নি", IMAGE_WIDTH / 2f, listStartY + 120f, emptyPaint)
    } else {
      val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = if (count <= 32) 23f else 21f
        typeface = boldTypeface
      }
      val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = if (count <= 32) 17f else 15.5f
        typeface = boldTypeface
      }
      val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(226, 232, 240)
        textSize = if (count <= 32) 18f else 16.5f
        typeface = baseTypeface
      }
      val badgeNumPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = if (count <= 32) 18f else 16f
        typeface = boldTypeface
        textAlign = Paint.Align.CENTER
      }

      val cardLeft = 20f
      val cardRight = IMAGE_WIDTH - 20f
      val darkBase = Color.rgb(17, 26, 24)

      members.forEachIndexed { index, member ->
        val y = listStartY + index * rowStride
        val jewel = JewelColorsInt[index % JewelColorsInt.size]
        val cardFill = ColorUtils.blendARGB(darkBase, jewel, 0.16f)
        val cardBorder = ColorUtils.setAlphaComponent(jewel, 105)
        val pillFill = ColorUtils.setAlphaComponent(jewel, 58)
        val pillBorder = ColorUtils.setAlphaComponent(jewel, 155)
        val roleTextTint = ColorUtils.blendARGB(jewel, Color.WHITE, 0.45f)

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

        // Left colorful accent bar
        canvas.drawRoundRect(
          RectF(cardLeft, y, cardLeft + 6f, y + rowHeight),
          4f,
          4f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply { color = jewel },
        )

        // Serial Number Circle
        val circleRadius = if (count <= 32) 17f else 15f
        val circleCx = cardLeft + 34f
        val circleCy = y + rowHeight / 2f
        canvas.drawCircle(
          circleCx,
          circleCy,
          circleRadius,
          Paint(Paint.ANTI_ALIAS_FLAG).apply { color = jewel },
        )
        val numBaseline = circleCy - (badgeNumPaint.ascent() + badgeNumPaint.descent()) / 2f
        canvas.drawText("${index + 1}", circleCx, numBaseline, badgeNumPaint)

        // Right Role Pill
        val roleLabel = FoundationLabels.compactRoleLabel(member.role)
        val maxRoleWidth = 370f
        val ellipsizedRole =
          TextUtils.ellipsize(roleLabel, rolePaint, maxRoleWidth, TextUtils.TruncateAt.END)
            .toString()
        val roleTextWidth = rolePaint.measureText(ellipsizedRole)
        val pillPadH = 14f
        val pillHeight = if (count <= 32) 26f else 23f
        val pillWidth = roleTextWidth + pillPadH * 2f
        val pillRight = cardRight - 14f
        val pillLeft = pillRight - pillWidth
        val pillTop = y + (if (count <= 32) 7f else 6f)
        val pillRect = RectF(pillLeft, pillTop, pillRight, pillTop + pillHeight)

        canvas.drawRoundRect(
          pillRect,
          pillHeight / 2f,
          pillHeight / 2f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillFill },
        )
        canvas.drawRoundRect(
          pillRect,
          pillHeight / 2f,
          pillHeight / 2f,
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = pillBorder
          },
        )
        rolePaint.color = roleTextTint
        val roleBaseline =
          pillRect.centerY() - (rolePaint.ascent() + rolePaint.descent()) / 2f
        canvas.drawText(ellipsizedRole, pillLeft + pillPadH, roleBaseline, rolePaint)

        // Line 1: Member Name
        val contentLeft = cardLeft + 64f
        val maxNameWidth = (pillLeft - 14f - contentLeft).coerceAtLeast(160f)
        val ellipsizedName =
          TextUtils.ellipsize(
            member.fullName.ifBlank { "নাম উল্লেখ নেই" },
            namePaint,
            maxNameWidth,
            TextUtils.TruncateAt.END,
          ).toString()
        val nameBaseline = y + (if (count <= 32) 28f else 24f)
        canvas.drawText(ellipsizedName, contentLeft, nameBaseline, namePaint)

        // Line 2: Father's Name + House Name
        val fatherPart = member.fatherName.trim().takeIf { it.isNotEmpty() }?.let { "পিতা: $it" }
        val housePart = member.houseName.trim().takeIf { it.isNotEmpty() }?.let { "বাড়ি: $it" }
        val lineage =
          listOfNotNull(fatherPart, housePart)
            .joinToString("   •   ")
            .ifBlank { "পিতা ও বাড়ির নাম সংরক্ষিত নেই" }
        val maxSubWidth = (cardRight - 16f - contentLeft).coerceAtLeast(240f)
        val ellipsizedSub =
          TextUtils.ellipsize(lineage, subPaint, maxSubWidth, TextUtils.TruncateAt.END).toString()
        val subBaseline = y + (if (count <= 32) 54f else 48f)
        canvas.drawText(ellipsizedSub, contentLeft, subBaseline, subPaint)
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

  fun savePngToGallery(
    context: Context,
    bitmap: Bitmap,
    displayName: String,
  ): Result<String> = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values =
        ContentValues().apply {
          put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
          put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
          put(
            MediaStore.MediaColumns.RELATIVE_PATH,
            "${Environment.DIRECTORY_PICTURES}/HiraparaFoundation",
          )
          put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
      val resolver = context.contentResolver
      val uri =
        resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: throw IllegalStateException("গ্যালারিতে পিকচার সংরক্ষণ করা যায়নি।")
      resolver.openOutputStream(uri)?.use { out ->
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
          throw IllegalStateException("PNG ফাইল তৈরি করা যায়নি।")
        }
      } ?: throw IllegalStateException("আউটপুট স্ট্রিম খোলা যায়নি।")
      values.clear()
      values.put(MediaStore.MediaColumns.IS_PENDING, 0)
      resolver.update(uri, values, null, null)
      "গ্যালারিতে সংরক্ষিত হয়েছে (Pictures/HiraparaFoundation)"
    } else {
      throw UnsupportedOperationException("REQUIRES_SAF_FALLBACK")
    }
  }

  fun writePngToUri(
    context: Context,
    uri: Uri,
    bitmap: Bitmap,
  ): Result<Unit> = runCatching {
    context.contentResolver.openOutputStream(uri)?.use { out ->
      if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
        throw IllegalStateException("PNG ফাইল তৈরি করা যায়নি।")
      }
    } ?: throw IllegalStateException("ফাইল সংরক্ষণের জন্য খোলা যায়নি।")
  }

  fun shareMembersImage(
    context: Context,
    bitmap: Bitmap,
  ): Result<Unit> = runCatching {
    val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    val file = File(dir, "Hirapara_Members_List_$stamp.png")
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
          "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন — সদস্য তালিকা",
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    val chooser = Intent.createChooser(shareIntent, "সদস্য তালিকা পিকচার শেয়ার করুন")
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
  }
}

@Composable
fun MembersImageExportDialog(
  members: List<Member>,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var previewBitmap by remember(members) { mutableStateOf<Bitmap?>(null) }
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
            if (res.isSuccess) "সদস্য তালিকা পিকচার সংরক্ষিত হয়েছে।"
            else "সংরক্ষণ করা যায়নি।"
          Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
      }
    }

  LaunchedEffect(members) {
    previewBitmap =
      withContext(Dispatchers.Default) {
        MembersImageExporter.createCompactMembersListBitmap(context, members)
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
          .testTag("members_image_export_dialog"),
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
              text = "সদস্য তালিকা পিকচার (${members.size} জন)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "মোবাইল স্ক্রিন ফিট লম্বা কালারফুল PNG ছবি",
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
                contentDescription = "সদস্য তালিকা পিকচার প্রিভিউ",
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
                val fileName = "Hirapara_Members_$stamp.png"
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
            modifier = Modifier.weight(1f).height(48.dp).testTag("save_members_image_btn"),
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
                      MembersImageExporter.shareMembersImage(context, bmp)
                    }
                  isWorking = false
                  if (res.isFailure) {
                    Toast.makeText(context, "শেয়ার করা যায়নি।", Toast.LENGTH_SHORT).show()
                  }
                }
              }
            },
            enabled = previewBitmap != null && !isWorking,
            modifier = Modifier.weight(1f).height(48.dp).testTag("share_members_image_btn"),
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
