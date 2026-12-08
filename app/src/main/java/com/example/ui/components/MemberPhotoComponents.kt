package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

object MemberPhotoStorage {
  fun copyUriToInternalPhoto(context: Context, sourceUri: Uri): Result<String> {
    return runCatching {
      val photosDir = File(context.filesDir, "member_photos").apply { mkdirs() }
      val destFile = File(photosDir, "member_${System.currentTimeMillis()}.jpg")
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        FileOutputStream(destFile).use { output ->
          input.copyTo(output)
        }
      } ?: throw IllegalStateException("ছবি লোড করা যায়নি।")
      destFile.absolutePath
    }
  }

  fun createCameraCaptureFile(context: Context): File {
    val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
    return File(dir, "capture_${System.currentTimeMillis()}.jpg")
  }

  fun copyFileToInternalPhoto(context: Context, sourceFile: File): Result<String> {
    return runCatching {
      require(sourceFile.exists() && sourceFile.length() > 0L) { "ছবি সংরক্ষণ করা যায়নি।" }
      val photosDir = File(context.filesDir, "member_photos").apply { mkdirs() }
      val destFile = File(photosDir, "member_${System.currentTimeMillis()}.jpg")
      sourceFile.inputStream().use { input ->
        FileOutputStream(destFile).use { output ->
          input.copyTo(output)
        }
      }
      destFile.absolutePath
    }
  }
}

fun countryFlagEmoji(country: String): String {
  val normalized = country.trim().lowercase()
  return when {
    normalized.contains("oman") -> "🇴🇲"
    normalized.contains("uae") || normalized.contains("emirates") || normalized.contains("dubai") -> "🇦🇪"
    normalized.contains("saudi") || normalized.contains("ksa") -> "🇸🇦"
    normalized.contains("qatar") -> "🇶🇦"
    normalized.contains("kuwait") -> "🇰🇼"
    normalized.contains("bahrain") -> "🇧🇭"
    normalized.contains("malaysia") -> "🇲🇾"
    normalized.contains("united kingdom") || normalized == "uk" || normalized.contains("england") -> "🇬🇧"
    normalized.contains("bangladesh") || normalized == "bd" -> "🇧🇩"
    normalized.contains("usa") || normalized.contains("america") -> "🇺🇸"
    normalized.contains("italy") -> "🇮🇹"
    normalized.contains("singapore") -> "🇸🇬"
    normalized.contains("france") -> "🇫🇷"
    normalized.contains("canada") -> "🇨🇦"
    else -> "🌍"
  }
}

@Composable
fun MemberAvatar(
  photoUri: String,
  fullName: String,
  memberCode: String = "",
  size: Dp = 48.dp,
  shape: androidx.compose.ui.graphics.Shape = CircleShape,
  borderColor: Color? = null,
  borderWidth: Dp = 1.5.dp,
  modifier: Modifier = Modifier,
) {
  val hasValidPhoto =
    remember(photoUri) {
      if (photoUri.isBlank()) false
      else if (photoUri.startsWith("/")) File(photoUri).exists()
      else true
    }

  val baseColor =
    remember(fullName, memberCode) {
      val seed = (memberCode.ifBlank { fullName }).hashCode()
      ChartJewelPalette[abs(seed) % ChartJewelPalette.size]
    }

  val initialChar =
    remember(fullName) {
      fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "স"
    }

  Surface(
    modifier = modifier.size(size),
    shape = shape,
    border = BorderStroke(borderWidth, borderColor ?: baseColor.copy(alpha = 0.4f)),
    color = baseColor.copy(alpha = 0.14f),
  ) {
    if (hasValidPhoto) {
      val model: Any = if (photoUri.startsWith("/")) File(photoUri) else Uri.parse(photoUri)
      AsyncImage(
        model = model,
        contentDescription = "$fullName এর প্রোফাইল ছবি",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(shape),
      )
    } else {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.linearGradient(
                colors = listOf(baseColor, baseColor.copy(alpha = 0.72f))
              )
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = initialChar,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          fontSize = (size.value * 0.4f).sp,
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }
  }
}
