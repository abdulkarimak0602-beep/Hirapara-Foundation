package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.Donation
import com.example.data.model.Member
import com.example.util.DonationReceiptGenerator
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DonationReceiptPreviewDialog(
  donation: Donation,
  member: Member?,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var previewBitmap by remember(donation.id, member?.id) { mutableStateOf<Bitmap?>(null) }
  var isSharing by remember { mutableStateOf(false) }

  LaunchedEffect(donation, member) {
    previewBitmap =
      withContext(Dispatchers.Default) {
        DonationReceiptGenerator.createReceiptBitmap(context, donation, member)
      }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 20.dp)
          .testTag("donation_receipt_preview_dialog"),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "অফিসিয়াল অনুদান রসিদ",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${donation.donorName} • ${donation.receiptNo}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
          }
        }

        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth().aspectRatio(1600f / 1020f),
        ) {
          val bmp = previewBitmap
          if (bmp == null) {
            Box(contentAlignment = Alignment.Center) {
              CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
          } else {
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = "অফিসিয়াল অনুদান রসিদ প্রিভিউ",
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
            )
          }
        }

        Button(
          onClick = {
            if (!isSharing) {
              isSharing = true
              scope.launch {
                val res =
                  withContext(Dispatchers.IO) {
                    DonationReceiptGenerator.shareReceiptImage(context, donation, member)
                  }
                isSharing = false
                if (res.isFailure) {
                  Toast.makeText(context, "রসিদ শেয়ার করা যায়নি।", Toast.LENGTH_SHORT).show()
                }
              }
            }
          },
          enabled = !isSharing,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("share_receipt_social_btn"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isSharing) "রসিদ তৈরি হচ্ছে..." else "হোয়াটসঅ্যাপ / সোশ্যাল মিডিয়ায় পাঠান",
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
fun OfficialPadPreviewDialog(
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var isSharing by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 20.dp)
          .testTag("official_pad_preview_dialog"),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "অফিসিয়াল প্যাড ও কার্যকরী পরিষদ",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন • স্থাপিত ২০২৫",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন")
          }
        }

        Image(
          painter = painterResource(R.drawable.img_official_pad),
          contentDescription = "সংগঠনের অফিসিয়াল প্যাড ও কার্যকরী পরিষদ তালিকা",
          contentScale = ContentScale.FillWidth,
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
        )

        Button(
          onClick = {
            if (!isSharing) {
              isSharing = true
              scope.launch {
                val res =
                  withContext(Dispatchers.IO) {
                    runCatching {
                      val padBitmap =
                        BitmapFactory.decodeResource(context.resources, R.drawable.img_official_pad)
                      val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
                      val file = File(dir, "Hirapara_Official_Pad.jpg")
                      FileOutputStream(file).use { out ->
                        padBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                      }
                      val uri =
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                      val shareIntent =
                        Intent(Intent.ACTION_SEND).apply {
                          type = "image/jpeg"
                          putExtra(Intent.EXTRA_STREAM, uri)
                          putExtra(
                            Intent.EXTRA_TEXT,
                            "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন — অফিসিয়াল প্যাড ও কার্যকরী পরিষদ",
                          )
                          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                      val chooser = Intent.createChooser(shareIntent, "অফিসিয়াল প্যাড শেয়ার করুন")
                      chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                      context.startActivity(chooser)
                    }
                  }
                isSharing = false
                if (res.isFailure) {
                  Toast.makeText(context, "অফিসিয়াল প্যাড শেয়ার করা যায়নি।", Toast.LENGTH_SHORT).show()
                }
              }
            }
          },
          enabled = !isSharing,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("share_official_pad_btn"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("অফিসিয়াল প্যাড শেয়ার করুন", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
