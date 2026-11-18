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
}

@Composable
fun MemberAvatar(
  photoUri: String,
  fullName: String,
  memberCode: String = "",
  size: Dp = 48.dp,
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
    shape = CircleShape,
    border = BorderStroke(1.5.dp, baseColor.copy(alpha = 0.4f)),
    color = baseColor.copy(alpha = 0.14f),
  ) {
    if (hasValidPhoto) {
      val model: Any = if (photoUri.startsWith("/")) File(photoUri) else Uri.parse(photoUri)
      AsyncImage(
        model = model,
        contentDescription = "$fullName এর প্রোফাইল ছবি",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize().clip(CircleShape),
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
