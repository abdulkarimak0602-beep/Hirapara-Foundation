package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonPinCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import com.example.util.MembersImageExporter
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MemberProfileDialog(
  member: Member,
  isAdmin: Boolean,
  onDismiss: () -> Unit,
  onEdit: () -> Unit,
  onUpdatePhoto: (String) -> Unit,
  onRequestAdminUnlock: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var showPhotoSourceDialog by remember { mutableStateOf(false) }
  var showIdCardDialog by remember { mutableStateOf(false) }
  var isSharingIdCard by remember { mutableStateOf(false) }
  var pendingCameraFile by remember { mutableStateOf<File?>(null) }

  val galleryPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        scope.launch {
          val copied =
            withContext(Dispatchers.IO) { MemberPhotoStorage.copyUriToInternalPhoto(context, uri) }
          copied
            .onSuccess { savedPath -> onUpdatePhoto(savedPath) }
            .onFailure {
              Toast.makeText(context, "ছবি আপডেট করা যায়নি।", Toast.LENGTH_SHORT).show()
            }
        }
      }
    }

  val cameraCaptureLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
      val file = pendingCameraFile
      pendingCameraFile = null
      if (success && file != null) {
        scope.launch {
          val copied =
            withContext(Dispatchers.IO) { MemberPhotoStorage.copyFileToInternalPhoto(context, file) }
          copied
            .onSuccess { savedPath -> onUpdatePhoto(savedPath) }
            .onFailure {
              Toast.makeText(context, "ক্যামেরা ছবি সংরক্ষণ করা যায়নি।", Toast.LENGTH_SHORT).show()
            }
        }
      }
    }

  val launchCameraCapture = {
    val file = MemberPhotoStorage.createCameraCaptureFile(context)
    pendingCameraFile = file
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    cameraCaptureLauncher.launch(uri)
  }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        launchCameraCapture()
      } else {
        Toast.makeText(context, "ক্যামেরা পারমিশন প্রয়োজন অথবা গ্যালারি ব্যবহার করুন।", Toast.LENGTH_SHORT).show()
      }
    }

  val handlePhotoAction = {
    if (isAdmin) {
      showPhotoSourceDialog = true
    } else {
      onRequestAdminUnlock()
    }
  }

  val countryDisplay =
    remember(member.country, member.city) {
      val c = member.country.ifBlank { "উল্লেখ নেই" }
      if (member.city.isNotBlank()) "$c (${member.city})" else c
    }

  val lineageText =
    remember(member.fatherName, member.houseName) {
      listOfNotNull(
        member.fatherName.takeIf { it.isNotBlank() }?.let { "পিতা: $it" },
        member.houseName.takeIf { it.isNotBlank() },
      ).joinToString(" • ")
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier =
        Modifier.widthIn(max = 460.dp)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 20.dp)
          .testTag("member_profile_dialog"),
      shape = RoundedCornerShape(26.dp),
      color = Color.White,
      shadowElevation = 14.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
      ) {
        // Top Overlapping Header + Photo + Action Strip
        Box(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.fillMaxWidth()) {
            // Deep Emerald Gradient Header
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.linearGradient(
                      colors = listOf(Color(0xFF066047), Color(0xFF054B37), Color(0xFF033224))
                    )
                  )
                  .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 38.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Image(
                      painter = painterResource(R.drawable.ic_foundation_emblem),
                      contentDescription = "সংগঠনের লোগো",
                      contentScale = ContentScale.Crop,
                      modifier =
                        Modifier.size(30.dp)
                          .clip(CircleShape)
                          .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    )
                    Text(
                      text = "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
                      style = MaterialTheme.typography.labelLarge,
                      color = Color(0xFFA7F3D0),
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(Modifier.width(8.dp))
                  Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.28f),
                    modifier = Modifier.size(40.dp).testTag("member_profile_close_btn"),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "বন্ধ করুন",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                      )
                    }
                  }
                }

                // Member Code Pill
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = Color(0xFF0F7658),
                  border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.45f)),
                ) {
                  Text(
                    text = member.memberCode,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }

                // Member Full Name & Role
                Text(
                  text = member.fullName,
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = FoundationLabels.memberRoleLabel(member.role),
                  style = MaterialTheme.typography.titleSmall,
                  color = Color(0xFFA7F3D0),
                  fontWeight = FontWeight.Medium,
                )
              }
            }

            // White Shelf beside Overlapping Photo containing Action Pills
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .background(Color.White)
                  .padding(start = 116.dp, end = 14.dp, top = 10.dp, bottom = 10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              // ছবি তুলুন (Take/Pick Photo)
              Surface(
                onClick = handlePhotoAction,
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFD1FAE5),
                shadowElevation = 2.dp,
                modifier = Modifier.weight(1.1f).height(48.dp).testTag("profile_add_photo_btn"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    tint = Color(0xFF047857),
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(5.dp))
                  Text(
                    text = "ছবি তুলুন",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF065F46),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp,
                  )
                }
              }

              // আইডি কার্ড (Member Digital ID Card)
              Surface(
                onClick = { showIdCardDialog = true },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFEF3C7),
                shadowElevation = 2.dp,
                modifier = Modifier.weight(1.1f).height(48.dp).testTag("profile_id_card_btn"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.Badge,
                    contentDescription = null,
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(5.dp))
                  Text(
                    text = "আইডি কার্ড",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF92400E),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp,
                  )
                }
              }

              // এডিট (Edit)
              Surface(
                onClick = {
                  if (isAdmin) onEdit() else onRequestAdminUnlock()
                },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF1F5F9),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.height(48.dp).testTag("profile_edit_btn"),
              ) {
                Box(
                  modifier = Modifier.padding(horizontal = 12.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "এডিট",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF334155),
                  )
                }
              }
            }
          }

          // Overlapping Rounded-Square Member Photo + Top-Left Camera Badge + Bottom-Right Flag Badge
          Box(
            modifier =
              Modifier.align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 6.dp),
          ) {
            MemberAvatar(
              photoUri = member.photoUri,
              fullName = member.fullName,
              memberCode = member.memberCode,
              size = 86.dp,
              shape = RoundedCornerShape(18.dp),
              borderColor = Color.White,
              borderWidth = 3.dp,
              modifier =
                Modifier.shadow(6.dp, RoundedCornerShape(18.dp))
                  .clickable { handlePhotoAction() }
                  .testTag("profile_detail_avatar"),
            )

            // Top-left green camera badge
            Surface(
              onClick = handlePhotoAction,
              shape = CircleShape,
              color = Color(0xFF059669),
              border = BorderStroke(2.dp, Color.White),
              shadowElevation = 3.dp,
              modifier = Modifier.align(Alignment.TopStart).offset(x = (-6).dp, y = (-6).dp).size(28.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Filled.CameraAlt,
                  contentDescription = "ছবি পরিবর্তন করুন",
                  tint = Color.White,
                  modifier = Modifier.size(14.dp),
                )
              }
            }

            // Bottom-right country flag circle badge
            Surface(
              shape = CircleShape,
              color = Color.White,
              shadowElevation = 3.dp,
              border = BorderStroke(1.5.dp, Color(0xFFE2E8F0)),
              modifier = Modifier.align(Alignment.BottomEnd).offset(x = 6.dp, y = 4.dp).size(28.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = countryFlagEmoji(member.country),
                  fontSize = 15.sp,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(6.dp))

        // Structured Info Table Card (White Surface with Clean Border & Colored Icons)
        Surface(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFFFAFBFB),
          border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
            ProfileTableRow(
              icon = Icons.Filled.LocationOn,
              iconTint = Color(0xFF059669),
              label = "প্রবাসী দেশ ও শহর:",
              value = "${countryFlagEmoji(member.country)} $countryDisplay",
            )
            ProfileTableDivider()

            ProfileTableRow(
              icon = Icons.Filled.PersonPinCircle,
              iconTint = Color(0xFF0D9488),
              label = "গ্রাম / এলাকা:",
              value = member.villageArea.ifBlank { "হীরাপাড়া" },
            )
            if (lineageText.isNotBlank()) {
              ProfileTableDivider()
              ProfileTableRow(
                icon = Icons.Filled.Home,
                iconTint = Color(0xFF475569),
                label = "পিতা ও বাড়ি:",
                value = lineageText,
              )
            }
            ProfileTableDivider()

            ProfileTableRow(
              icon = Icons.Filled.Phone,
              iconTint = Color(0xFF2563EB),
              label = "হোয়াটসঅ্যাপ / ফোন নম্বর:",
              value = member.phone.ifBlank { "উল্লেখ নেই" },
            )
          }
        }

        // Bottom Action Buttons (WhatsApp Chat, Direct Call, & Share ID Card Picture)
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Button(
              onClick = { openWhatsAppChat(context, member.phone) },
              enabled = member.phone.isNotBlank(),
              modifier = Modifier.weight(1f).height(50.dp).testTag("profile_whatsapp_btn"),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A86B)),
              contentPadding = PaddingValues(horizontal = 10.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Chat,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "হোয়াটসঅ্যাপ চ্যাট",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Button(
              onClick = {
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone.trim()}"))
                runCatching { context.startActivity(dialIntent) }
              },
              enabled = member.phone.isNotBlank(),
              modifier = Modifier.weight(1f).height(50.dp).testTag("profile_direct_call_btn"),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565D8)),
              contentPadding = PaddingValues(horizontal = 10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = "সরাসরি কল",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          OutlinedButton(
            onClick = {
              if (!isSharingIdCard) {
                isSharingIdCard = true
                scope.launch {
                  val res =
                    withContext(Dispatchers.IO) {
                      shareMemberIdCardImage(context, member, createMemberIdCardBitmap(context, member))
                    }
                  isSharingIdCard = false
                  if (res.isFailure) {
                    Toast.makeText(context, "আইডি কার্ড শেয়ার করা যায়নি।", Toast.LENGTH_SHORT).show()
                  }
                }
              }
            },
            enabled = !isSharingIdCard,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_share_id_card_direct_btn"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color(0xFFD97706)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB45309)),
          ) {
            Icon(
              imageVector = Icons.Filled.Image,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isSharingIdCard) "পিকচার তৈরি হচ্ছে..." else "আইডি কার্ড পিকচার শেয়ার করুন",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }

  // Photo Source Choice Dialog (Camera / Gallery / Remove)
  if (showPhotoSourceDialog) {
    AlertDialog(
      onDismissRequest = { showPhotoSourceDialog = false },
      title = { Text("প্রোফাইল ছবি আপডেট") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = {
              showPhotoSourceDialog = false
              val hasCam =
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                  PackageManager.PERMISSION_GRANTED
              if (hasCam) {
                launchCameraCapture()
              } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("ক্যামেরা দিয়ে ছবি তুলুন")
          }
          OutlinedButton(
            onClick = {
              showPhotoSourceDialog = false
              galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("গ্যালারি থেকে ছবি বাছুন")
          }
          if (member.photoUri.isNotBlank()) {
            TextButton(
              onClick = {
                showPhotoSourceDialog = false
                onUpdatePhoto("")
              },
              modifier = Modifier.fillMaxWidth().height(44.dp),
            ) {
              Icon(
                Icons.Filled.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("বর্তমান ছবি সরান", color = MaterialTheme.colorScheme.error)
            }
          }
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { showPhotoSourceDialog = false }) { Text("বাতিল") }
      },
    )
  }

  // Digital Member ID Card Preview & Share Dialog
  if (showIdCardDialog) {
    MemberIdCardDialog(
      member = member,
      onDismiss = { showIdCardDialog = false },
    )
  }
}

@Composable
private fun ProfileTableRow(
  icon: ImageVector,
  iconTint: Color,
  label: String,
  value: String,
  valueColor: Color = Color(0xFF0F172A),
  valueBold: Boolean = true,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(0.48f),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = Color(0xFF475569),
      )
    }
    Spacer(Modifier.width(8.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (valueBold) FontWeight.SemiBold else FontWeight.Normal,
      color = valueColor,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.52f),
    )
  }
}

@Composable
private fun ProfileTableDivider() {
  HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.8.dp)
}

private fun openWhatsAppChat(context: Context, rawPhone: String) {
  val digits = rawPhone.replace(Regex("[^0-9]"), "")
  if (digits.isBlank()) {
    Toast.makeText(context, "সঠিক হোয়াটসঅ্যাপ নম্বর পাওয়া যায়নি।", Toast.LENGTH_SHORT).show()
    return
  }
  val uri = Uri.parse("https://wa.me/$digits")
  val intent = Intent(Intent.ACTION_VIEW, uri).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
  runCatching { context.startActivity(intent) }.onFailure {
    Toast.makeText(context, "হোয়াটসঅ্যাপ বা ব্রাউজার ওপেন করা যায়নি।", Toast.LENGTH_SHORT).show()
  }
}

@Composable
fun MemberIdCardDialog(
  member: Member,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var idBitmap by remember(member.id, member.photoUri, member.updatedAt) { mutableStateOf<Bitmap?>(null) }
  var isWorking by remember { mutableStateOf(false) }

  val safPngLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
      val bmp = idBitmap
      if (uri != null && bmp != null) {
        scope.launch {
          isWorking = true
          val res = withContext(Dispatchers.IO) { MembersImageExporter.writePngToUri(context, uri, bmp) }
          isWorking = false
          val msg =
            if (res.isSuccess) "আইডি কার্ড পিকচার সংরক্ষিত হয়েছে।" else "সংরক্ষণ করা যায়নি।"
          Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
      }
    }

  LaunchedEffect(member) {
    idBitmap = withContext(Dispatchers.Default) { createMemberIdCardBitmap(context, member) }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Card(
      modifier =
        Modifier.widthIn(max = 460.dp)
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 20.dp)
          .testTag("member_id_card_dialog"),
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
              text = "ডিজিটাল সদস্য আইডি কার্ড",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${member.memberCode} • ${member.fullName}",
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
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth().aspectRatio(1200f / 740f),
        ) {
          val bmp = idBitmap
          if (bmp == null) {
            Box(contentAlignment = Alignment.Center) {
              CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
          } else {
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = "সদস্য ডিজিটাল আইডি কার্ড",
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = {
              val bmp = idBitmap ?: return@OutlinedButton
              if (!isWorking) {
                val safeCode =
                  member.memberCode.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "id" }
                val fileName = "Hirapara_ID_${safeCode}.png"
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
            enabled = idBitmap != null && !isWorking,
            modifier = Modifier.weight(1f).height(48.dp).testTag("save_id_card_btn"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("সেভ করুন", fontWeight = FontWeight.SemiBold)
          }

          Button(
            onClick = {
              val bmp = idBitmap ?: return@Button
              if (!isWorking) {
                isWorking = true
                scope.launch {
                  val res =
                    withContext(Dispatchers.IO) {
                      shareMemberIdCardImage(context, member, bmp)
                    }
                  isWorking = false
                  if (res.isFailure) {
                    Toast.makeText(context, "আইডি কার্ড শেয়ার করা যায়নি।", Toast.LENGTH_SHORT).show()
                  }
                }
              }
            },
            enabled = idBitmap != null && !isWorking,
            modifier = Modifier.weight(1f).height(48.dp).testTag("share_id_card_btn"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isWorking) "তৈরি হচ্ছে..." else "পিকচার শেয়ার",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

fun shareMemberIdCardImage(
  context: Context,
  member: Member,
  bitmap: Bitmap,
): Result<Unit> = runCatching {
  val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
  val safeCode = member.memberCode.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "id" }
  val file = File(dir, "Member_ID_${safeCode}.png")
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
        "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন — সদস্য আইডি কার্ড (${member.memberCode}: ${member.fullName})",
      )
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  val chooser = Intent.createChooser(shareIntent, "আইডি কার্ড পিকচার শেয়ার করুন")
  chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  context.startActivity(chooser)
}

fun createMemberIdCardBitmap(context: Context, member: Member): Bitmap {
  val width = 1200
  val height = 740
  val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(bmp)

  val typeface =
    runCatching { ResourcesCompat.getFont(context, R.font.hind_siliguri) }.getOrNull()
      ?: Typeface.DEFAULT

  // White card base
  canvas.drawColor(android.graphics.Color.WHITE)

  // Emerald header
  val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    shader = LinearGradient(
      0f,
      0f,
      width.toFloat(),
      240f,
      android.graphics.Color.rgb(6, 96, 71),
      android.graphics.Color.rgb(3, 50, 36),
      Shader.TileMode.CLAMP,
    )
  }
  canvas.drawRect(0f, 0f, width.toFloat(), 230f, headerPaint)

  // Outer gold/emerald border
  val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 8f
    color = android.graphics.Color.rgb(16, 185, 129)
  }
  canvas.drawRoundRect(RectF(8f, 8f, width - 8f, height - 8f), 28f, 28f, borderPaint)

  // Organization Logo
  val logo = runCatching {
    BitmapFactory.decodeResource(context.resources, R.drawable.ic_foundation_emblem)
  }.getOrNull()
  if (logo != null) {
    canvas.drawBitmap(logo, null, Rect(44, 34, 174, 164), Paint(Paint.ANTI_ALIAS_FLAG))
  }

  val orgTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    textSize = 36f
    this.typeface = Typeface.create(typeface, Typeface.BOLD)
  }
  val orgSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(167, 243, 208)
    textSize = 23f
    this.typeface = typeface
  }
  canvas.drawText("হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন", 200f, 86f, orgTitlePaint)
  canvas.drawText("অফিসিয়াল সদস্য পরিচয়পত্র • স্থাপিত: ২০২৫ • সন্দ্বীপ, চট্টগ্রাম", 200f, 130f, orgSubPaint)

  // Member Code Badge in header
  val codeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(16, 185, 129)
  }
  canvas.drawRoundRect(RectF(200f, 152f, 410f, 198f), 14f, 14f, codeBgPaint)
  val codePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    textSize = 24f
    this.typeface = Typeface.create(typeface, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
  }
  canvas.drawText(member.memberCode, 305f, 184f, codePaint)

  // Member Photo or Initials Box on Left
  val photoRect = RectF(56f, 264f, 316f, 544f)
  val photoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(236, 253, 245)
  }
  canvas.drawRoundRect(photoRect, 24f, 24f, photoBgPaint)
  val photoFile = member.photoUri.takeIf { it.startsWith("/") }?.let { File(it) }
  val memberPhoto =
    if (photoFile != null && photoFile.exists()) {
      runCatching { BitmapFactory.decodeFile(photoFile.absolutePath) }.getOrNull()
    } else null

  if (memberPhoto != null) {
    canvas.save()
    val path = android.graphics.Path().apply {
      addRoundRect(photoRect, 24f, 24f, android.graphics.Path.Direction.CW)
    }
    canvas.clipPath(path)
    canvas.drawBitmap(memberPhoto, null, photoRect, Paint(Paint.ANTI_ALIAS_FLAG))
    canvas.restore()
  } else {
    val initPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = android.graphics.Color.rgb(5, 150, 105)
      textSize = 96f
      this.typeface = Typeface.create(typeface, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    val ch = member.fullName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "স"
    canvas.drawText(ch, photoRect.centerX(), photoRect.centerY() + 34f, initPaint)
  }
  canvas.drawRoundRect(
    photoRect,
    24f,
    24f,
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 4f
      color = android.graphics.Color.rgb(5, 150, 105)
    },
  )

  // Member Details on Right
  val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(15, 23, 42)
    textSize = 40f
    this.typeface = Typeface.create(typeface, Typeface.BOLD)
  }
  val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(5, 150, 105)
    textSize = 26f
    this.typeface = Typeface.create(typeface, Typeface.BOLD)
  }
  val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(51, 65, 85)
    textSize = 24f
    this.typeface = typeface
  }

  canvas.drawText(member.fullName, 356f, 308f, namePaint)
  canvas.drawText(FoundationLabels.memberRoleLabel(member.role), 356f, 348f, rolePaint)

  val detailsText = buildString {
    append("প্রবাস: ${countryFlagEmoji(member.country)} ${member.country}")
    if (member.city.isNotBlank()) append(" (${member.city})")
    append("\nগ্রাম/এলাকা: ${member.villageArea.ifBlank { "হীরাপাড়া, সন্দ্বীপ" }}")
    if (member.fatherName.isNotBlank()) append("\nপিতা: ${member.fatherName}")
    if (member.houseName.isNotBlank()) append("\nবাড়ি: ${member.houseName}")
    append("\nফোন/হোয়াটসঅ্যাপ: ${member.phone.ifBlank { "উল্লেখ নেই" }}")
  }
  val layout =
    StaticLayout.Builder.obtain(detailsText, 0, detailsText.length, detailPaint, 790)
      .setAlignment(Layout.Alignment.ALIGN_NORMAL)
      .setLineSpacing(8f, 1f)
      .build()
  canvas.save()
  canvas.translate(356f, 376f)
  layout.draw(canvas)
  canvas.restore()

  // Bottom strip
  val footerPaint = Paint().apply { color = android.graphics.Color.rgb(241, 245, 249) }
  canvas.drawRect(12f, height - 74f, width - 12f, height - 12f, footerPaint)
  val footerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(5, 81, 62)
    textSize = 22f
    this.typeface = Typeface.create(typeface, Typeface.BOLD)
    textAlign = Paint.Align.CENTER
  }
  canvas.drawText(
    "মানবতার সেবায় ঐক্যবদ্ধ • হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
    width / 2f,
    height - 34f,
    footerTextPaint,
  )

  return bmp
}
