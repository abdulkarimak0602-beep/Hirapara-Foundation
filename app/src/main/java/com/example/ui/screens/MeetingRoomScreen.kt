package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FrontHand
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PresentToAll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.FoundationLabels
import com.example.data.model.Meeting
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingParticipant
import com.example.data.model.Member
import com.example.ui.UiState
import com.example.ui.components.LiveCameraPreview
import com.example.ui.components.MeetingAudioRouter
import com.example.ui.components.rememberLiveAudioLevel
import kotlinx.coroutines.delay

private val RoomBgDark = Color(0xFF0D1419)
private val RoomSurface = Color(0xFF17222B)
private val RoomTileBg = Color(0xFF1E2C36)
private val RoomEmerald = Color(0xFF0F7A5D)
private val RoomGold = Color(0xFFE8B44D)
private val RoomDanger = Color(0xFFD9383A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeetingRoomScreen(
  meeting: Meeting,
  participantsState: UiState<List<MeetingParticipant>>,
  minutesState: UiState<List<MeetingMinute>>,
  allMembers: List<Member>,
  isAdmin: Boolean,
  isBusy: Boolean,
  onLeaveRoom: () -> Unit,
  onStartMeeting: () -> Unit,
  onEndMeeting: () -> Unit,
  onAddMembers: (List<Member>, () -> Unit) -> Unit,
  onRemoveParticipant: (MeetingParticipant) -> Unit,
  onToggleMute: (MeetingParticipant) -> Unit,
  onToggleVideo: (MeetingParticipant) -> Unit,
  onToggleHand: (MeetingParticipant) -> Unit,
  onPinParticipant: (Long, Boolean) -> Unit,
  onMuteAll: (Boolean) -> Unit,
  onLowerAllHands: () -> Unit,
  onAddMinute: (String, String, () -> Unit) -> Unit,
) {
  BackHandler { onLeaveRoom() }

  val context = LocalContext.current
  val participants = (participantsState as? UiState.Success)?.data.orEmpty()
  val minutes = (minutesState as? UiState.Success)?.data.orEmpty()
  val hostParticipant = participants.firstOrNull { it.isHost }

  var isGalleryView by remember { mutableStateOf(true) }
  var showAgendaBoard by remember { mutableStateOf(false) }
  var showParticipantsSheet by remember { mutableStateOf(false) }
  var showAddMemberPicker by remember { mutableStateOf(false) }
  var showChatSheet by remember { mutableStateOf(false) }
  var showEndOrLeaveDialog by remember { mutableStateOf(false) }
  var selectedTileParticipant by remember { mutableStateOf<MeetingParticipant?>(null) }
  var kickConfirmationTarget by remember { mutableStateOf<MeetingParticipant?>(null) }
  var localPinnedId by remember { mutableStateOf<Long?>(null) }
  var isSpeakerOn by remember { mutableStateOf(true) }
  var useFrontCamera by remember { mutableStateOf(true) }

  // Runtime Camera & Microphone Permissions
  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var hasAudioPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var pendingActionAfterPermission by remember { mutableStateOf<String?>(null) }
  var permissionRequestedOnce by remember { mutableStateOf(false) }

  // Viewer local state when not Admin
  var viewerMuted by remember { mutableStateOf(false) }
  var viewerVideoOn by remember { mutableStateOf(true) }
  var viewerHandRaised by remember { mutableStateOf(false) }

  val permissionsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
      val camGranted =
        result[Manifest.permission.CAMERA]
          ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED)
      val micGranted =
        result[Manifest.permission.RECORD_AUDIO]
          ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED)
      hasCameraPermission = camGranted
      hasAudioPermission = micGranted
      permissionRequestedOnce = true

      when (pendingActionAfterPermission) {
        "mic" -> {
          if (micGranted) {
            if (isAdmin && hostParticipant != null && hostParticipant.isMuted) {
              onToggleMute(hostParticipant)
            } else {
              viewerMuted = false
            }
          } else {
            Toast.makeText(context, "অডিও চালু করতে মাইক্রোফোন অনুমতি প্রয়োজন।", Toast.LENGTH_SHORT).show()
          }
        }
        "video" -> {
          if (camGranted) {
            if (isAdmin && hostParticipant != null && !hostParticipant.isVideoOn) {
              onToggleVideo(hostParticipant)
            } else {
              viewerVideoOn = true
            }
          } else {
            Toast.makeText(context, "ভিডিও চালু করতে ক্যামেরা অনুমতি প্রয়োজন।", Toast.LENGTH_SHORT).show()
          }
        }
      }
      pendingActionAfterPermission = null
    }

  // Request camera + microphone permissions automatically when entering Meeting Room
  LaunchedEffect(Unit) {
    val missing = buildList {
      if (!hasCameraPermission) add(Manifest.permission.CAMERA)
      if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
    }
    if (missing.isNotEmpty()) {
      permissionsLauncher.launch(missing.toTypedArray())
    }
  }

  // Real Android AudioManager routing (Speakerphone vs Earpiece)
  LaunchedEffect(isSpeakerOn) {
    MeetingAudioRouter.applyAudioRoute(context, isSpeakerOn)
  }
  DisposableEffect(Unit) {
    onDispose {
      MeetingAudioRouter.resetAudioRoute(context)
    }
  }

  // Floating reaction state
  var activeReaction by remember { mutableStateOf<String?>(null) }
  LaunchedEffect(activeReaction) {
    if (activeReaction != null) {
      delay(2200L)
      activeReaction = null
    }
  }

  // Live ticking elapsed timer when meeting is live
  var elapsedSeconds by remember(meeting.id, meeting.status) { mutableIntStateOf(0) }
  LaunchedEffect(meeting.status) {
    if (meeting.status == "live") {
      while (true) {
        delay(1000L)
        elapsedSeconds++
      }
    }
  }

  val formattedTimer = remember(elapsedSeconds) {
    val mins = elapsedSeconds / 60
    val secs = elapsedSeconds % 60
    "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
  }

  val spotlightParticipant =
    remember(participants, localPinnedId) {
      participants.firstOrNull { it.id == localPinnedId }
        ?: participants.firstOrNull { it.isPinned }
        ?: participants.firstOrNull { it.isHost }
        ?: participants.firstOrNull()
    }

  val effectiveMicOn =
    hasAudioPermission &&
      (if (isAdmin && hostParticipant != null) !hostParticipant.isMuted else !viewerMuted)
  val effectiveVideoOn =
    hasCameraPermission &&
      (if (isAdmin && hostParticipant != null) hostParticipant.isVideoOn else viewerVideoOn)
  val effectiveHandRaised =
    if (isAdmin && hostParticipant != null) hostParticipant.isHandRaised else viewerHandRaised

  // Real live microphone amplitude (0f..1f) from Android AudioRecord
  val liveAudioLevel =
    rememberLiveAudioLevel(
      isMicActive = effectiveMicOn,
      hasAudioPermission = hasAudioPermission,
    )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(RoomBgDark)
        .windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // 1. Zoom Top Bar
      Surface(color = RoomSurface, modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
          ) {
            IconButton(
              onClick = onLeaveRoom,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("room_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "মিটিং রুম থেকে বের হন",
                tint = Color.White,
              )
            }

            Column(modifier = Modifier.weight(1f)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (meeting.status == "live") {
                  Box(
                    modifier =
                      Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF39D98A))
                  )
                }
                Text(
                  text = meeting.title,
                  color = Color.White,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text =
                    when (meeting.status) {
                      "live" -> "লাইভ $formattedTimer • ${meeting.roomCode}"
                      "ended" -> "সমাপ্ত • ${meeting.roomCode}"
                      else -> "নির্ধারিত • ${meeting.roomCode}"
                    },
                  color = Color.White.copy(alpha = 0.72f),
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = RoomEmerald.copy(alpha = 0.35f),
                ) {
                  Text(
                    text = "সঞ্চালক: এডমিন",
                    color = Color(0xFF9DF2D1),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            if (effectiveVideoOn && hasCameraPermission) {
              IconButton(
                onClick = { useFrontCamera = !useFrontCamera },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("room_flip_camera_btn"),
              ) {
                Icon(
                  imageVector = Icons.Filled.Cameraswitch,
                  contentDescription = "ক্যামেরা ঘোরান",
                  tint = Color.White,
                )
              }
            }
            IconButton(
              onClick = { isGalleryView = !isGalleryView },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("room_layout_toggle"),
            ) {
              Icon(
                imageVector = if (isGalleryView) Icons.Filled.ViewCarousel else Icons.Filled.GridView,
                contentDescription = if (isGalleryView) "স্পিকার ভিউ" else "গ্যালারি গ্রিড",
                tint = Color.White,
              )
            }
            IconButton(
              onClick = {
                val inviteText =
                  "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন — মিটিং রুম আমন্ত্রণ\n" +
                    "সভা: ${meeting.title}\n" +
                    "সময়: ${meeting.meetingDate} • ${meeting.meetingTime}\n" +
                    "রুম কোড: ${meeting.roomCode}\n" +
                    "সঞ্চালক: এডমিন (${participants.size} জন যুক্ত)"
                val sendIntent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, inviteText)
                  }
                runCatching {
                  context.startActivity(Intent.createChooser(sendIntent, "মিটিং আমন্ত্রণ শেয়ার করুন"))
                }
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("room_share_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = "আমন্ত্রণ শেয়ার করুন",
                tint = Color.White,
              )
            }
          }
        }
      }

      // Permission Request Banner if Camera or Microphone Permission is Missing
      if (!hasCameraPermission || !hasAudioPermission) {
        Surface(
          color = Color(0xFF4A2511),
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 6.dp)
              .testTag("room_permission_banner"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, RoomGold.copy(alpha = 0.65f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val missingLabel =
              when {
                !hasCameraPermission && !hasAudioPermission ->
                  "ভিডিও ও অডিও কলের জন্য ক্যামেরা ও মাইক্রোফোন অনুমতি দিন।"
                !hasCameraPermission -> "লাইভ ভিডিওর জন্য ক্যামেরা অনুমতি দিন।"
                else -> "কথা বলার জন্য মাইক্রোফোন অনুমতি দিন।"
              }
            Text(
              text = missingLabel,
              color = Color(0xFFFFE7B3),
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = {
                val missing = buildList {
                  if (!hasCameraPermission) add(Manifest.permission.CAMERA)
                  if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
                }
                if (permissionRequestedOnce && missing.isNotEmpty()) {
                  permissionsLauncher.launch(missing.toTypedArray())
                } else if (missing.isNotEmpty()) {
                  permissionsLauncher.launch(missing.toTypedArray())
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = RoomGold),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier = Modifier.height(36.dp).testTag("room_grant_permission_btn"),
            ) {
              Text(
                text = "অনুমতি দিন",
                color = Color(0xFF1F1600),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            if (permissionRequestedOnce) {
              TextButton(
                onClick = {
                  val intent =
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                      data = Uri.fromParts("package", context.packageName, null)
                    }
                  runCatching { context.startActivity(intent) }
                },
                contentPadding = PaddingValues(horizontal = 6.dp),
              ) {
                Text("সেটিংস", color = Color.White, style = MaterialTheme.typography.labelSmall)
              }
            }
          }
        }
      }

      // Admin quick start banner if meeting hasn't started yet
      if (isAdmin && meeting.status == "scheduled") {
        Surface(
          color = RoomEmerald.copy(alpha = 0.25f),
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "সভাটি এখনও শুরু হয়নি। সঞ্চালক হিসেবে এখনই লাইভ শুরু করুন।",
              color = Color(0xFFD2FAEB),
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = onStartMeeting,
              colors = ButtonDefaults.buttonColors(containerColor = RoomEmerald),
              modifier = Modifier.height(38.dp).testTag("room_start_meeting_btn"),
            ) {
              Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("শুরু করুন")
            }
          }
        }
      }

      // 2. Toggleable Shared Agenda / Decision Board
      AnimatedVisibility(visible = showAgendaBoard, enter = fadeIn(), exit = fadeOut()) {
        Card(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFF14352B)),
          border = BorderStroke(1.dp, RoomEmerald),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "শেয়ারকৃত আলোচ্য বিষয় ও সিদ্ধান্ত বোর্ড",
                color = Color(0xFF9DF2D1),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              IconButton(
                onClick = {
                  val clipboard =
                    context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                  clipboard.setPrimaryClip(ClipData.newPlainText("roomCode", meeting.roomCode))
                  Toast.makeText(context, "রুম কোড কপি হয়েছে", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.size(36.dp),
              ) {
                Icon(
                  Icons.Filled.ContentCopy,
                  contentDescription = "রুম কোড কপি",
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            Text(
              text = meeting.agenda.ifBlank { "আলোচ্য বিষয়: ফাউন্ডেশনের কার্যক্রম সমন্বয়।" },
              color = Color.White,
              style = MaterialTheme.typography.bodySmall,
            )
            val latestDecision = minutes.lastOrNull { it.kind == "decision" } ?: minutes.lastOrNull()
            if (latestDecision != null) {
              Text(
                text = "সর্বশেষ নোট (${latestDecision.authorName}): ${latestDecision.content}",
                color = RoomGold,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }

      // 3. Main Zoom Stage (Gallery Grid or Speaker Spotlight)
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (participants.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Groups,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(48.dp),
              )
              Text(
                text = "মিটিং রুম প্রস্তুত হচ্ছে...",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
              )
            }
          }
        } else if (isGalleryView) {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(participants, key = { it.id }) { participant ->
              val showLiveCam = isAdmin && participant.isHost && effectiveVideoOn && hasCameraPermission
              val tileAudioLevel = if (isAdmin && participant.isHost) liveAudioLevel else 0f
              ParticipantVideoTile(
                participant = participant,
                isLargeSpotlight = false,
                showLiveCamera = showLiveCam,
                useFrontCamera = useFrontCamera,
                liveAudioLevel = tileAudioLevel,
                onClick = {
                  if (isAdmin) {
                    selectedTileParticipant = participant
                  } else {
                    localPinnedId = participant.id
                    isGalleryView = false
                  }
                },
              )
            }

            if (isAdmin) {
              item(key = "add_member_tile") {
                AddMemberTileCard(onClick = { showAddMemberPicker = true })
              }
            }
          }
        } else {
          // Speaker Spotlight View
          Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (spotlightParticipant != null) {
              val showSpotlightCam =
                isAdmin && spotlightParticipant.isHost && effectiveVideoOn && hasCameraPermission
              Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ParticipantVideoTile(
                  participant = spotlightParticipant,
                  isLargeSpotlight = true,
                  showLiveCamera = showSpotlightCam,
                  useFrontCamera = useFrontCamera,
                  liveAudioLevel = if (isAdmin && spotlightParticipant.isHost) liveAudioLevel else 0f,
                  onClick = {
                    if (isAdmin) {
                      selectedTileParticipant = spotlightParticipant
                    }
                  },
                )
              }
            }

            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().height(112.dp),
            ) {
              items(participants, key = { it.id }) { participant ->
                Box(modifier = Modifier.width(124.dp).height(110.dp)) {
                  ParticipantVideoTile(
                    participant = participant,
                    isLargeSpotlight = false,
                    showLiveCamera = false,
                    useFrontCamera = useFrontCamera,
                    liveAudioLevel = if (isAdmin && participant.isHost) liveAudioLevel else 0f,
                    onClick = {
                      if (isAdmin) {
                        selectedTileParticipant = participant
                      } else {
                        localPinnedId = participant.id
                      }
                    },
                  )
                }
              }
            }
          }
        }

        // General Member Self-Camera PiP Preview when Video is ON
        if (!isAdmin && effectiveVideoOn && hasCameraPermission) {
          Card(
            modifier =
              Modifier.align(Alignment.BottomEnd)
                .padding(12.dp)
                .width(116.dp)
                .height(152.dp)
                .testTag("viewer_live_camera_pip"),
            shape = RoundedCornerShape(16.dp),
            border =
              BorderStroke(
                width = if (liveAudioLevel > 0.08f) 2.5.dp else 1.5.dp,
                color = if (liveAudioLevel > 0.08f) Color(0xFF39D98A) else Color.White.copy(alpha = 0.5f),
              ),
          ) {
            Box(modifier = Modifier.fillMaxSize()) {
              LiveCameraPreview(useFrontCamera = useFrontCamera, modifier = Modifier.fillMaxSize())
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text("আপনি", color = Color.White, style = MaterialTheme.typography.labelSmall)
                  Icon(
                    imageVector = if (effectiveMicOn) Icons.Filled.Mic else Icons.Filled.MicOff,
                    contentDescription = null,
                    tint = if (effectiveMicOn) Color(0xFF39D98A) else Color(0xFFFF7A7A),
                    modifier = Modifier.size(12.dp),
                  )
                }
              }
            }
          }
        }

        // Floating animated reaction overlay
        activeReaction?.let { emoji ->
          Surface(
            shape = CircleShape,
            color = RoomSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, RoomGold.copy(alpha = 0.7f)),
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
          ) {
            Text(
              text = emoji,
              fontSize = 30.sp,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
          }
        }
      }

      // 4. Quick Reactions + Host Action Ribbon
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isAdmin) {
          Surface(
            onClick = { showAddMemberPicker = true },
            shape = RoundedCornerShape(50),
            color = RoomEmerald,
            modifier = Modifier.height(40.dp).testTag("room_quick_add_member"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                Icons.Filled.PersonAdd,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "সদস্য এড করুন",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        listOf("👏", "👍", "❤️", "🤲").forEach { emoji ->
          Surface(
            onClick = { activeReaction = emoji },
            shape = RoundedCornerShape(50),
            color = RoomTileBg,
            modifier = Modifier.height(40.dp),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 14.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(text = emoji, fontSize = 18.sp)
            }
          }
        }
      }

      // 5. Zoom Bottom Control Bar
      Surface(color = RoomSurface, modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ZoomControlButton(
            icon = if (effectiveMicOn) Icons.Filled.Mic else Icons.Filled.MicOff,
            label = if (effectiveMicOn) "মিউট" else "আনমিউট",
            active = effectiveMicOn,
            activeColor = Color.White,
            inactiveColor = RoomDanger,
            testTag = "room_mic_button",
            onClick = {
              if (!hasAudioPermission) {
                pendingActionAfterPermission = "mic"
                permissionsLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
              } else if (isAdmin && hostParticipant != null) {
                onToggleMute(hostParticipant)
              } else {
                viewerMuted = !viewerMuted
              }
            },
          )

          ZoomControlButton(
            icon = if (effectiveVideoOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
            label = if (effectiveVideoOn) "ভিডিও বন্ধ" else "ভিডিও চালু",
            active = effectiveVideoOn,
            activeColor = Color.White,
            inactiveColor = RoomDanger,
            testTag = "room_video_button",
            onClick = {
              if (!hasCameraPermission) {
                pendingActionAfterPermission = "video"
                permissionsLauncher.launch(arrayOf(Manifest.permission.CAMERA))
              } else if (isAdmin && hostParticipant != null) {
                onToggleVideo(hostParticipant)
              } else {
                viewerVideoOn = !viewerVideoOn
              }
            },
          )

          ZoomControlButton(
            icon = if (isSpeakerOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            label = if (isSpeakerOn) "স্পিকার" else "ইয়ারপিস",
            active = isSpeakerOn,
            activeColor = Color.White,
            inactiveColor = RoomGold,
            testTag = "room_speaker_button",
            onClick = { isSpeakerOn = !isSpeakerOn },
          )

          ZoomControlButton(
            icon = Icons.Filled.PresentToAll,
            label = "বোর্ড",
            active = showAgendaBoard,
            activeColor = Color(0xFF39D98A),
            inactiveColor = Color.White,
            testTag = "room_board_button",
            onClick = { showAgendaBoard = !showAgendaBoard },
          )

          ZoomControlButton(
            icon = Icons.Filled.PanTool,
            label = if (effectiveHandRaised) "হাত নামান" else "হাত তুলুন",
            active = effectiveHandRaised,
            activeColor = RoomGold,
            inactiveColor = Color.White,
            testTag = "room_hand_button",
            onClick = {
              if (isAdmin && hostParticipant != null) {
                onToggleHand(hostParticipant)
              } else {
                viewerHandRaised = !viewerHandRaised
              }
            },
          )

          ZoomControlButton(
            icon = Icons.Filled.Groups,
            label = "সদস্য (${participants.size})",
            active = true,
            activeColor = Color.White,
            inactiveColor = Color.White,
            badgeCount = participants.size,
            testTag = "room_participants_button",
            onClick = { showParticipantsSheet = true },
          )

          ZoomControlButton(
            icon = Icons.AutoMirrored.Filled.Chat,
            label = "চ্যাট (${minutes.size})",
            active = true,
            activeColor = Color.White,
            inactiveColor = Color.White,
            badgeCount = minutes.size,
            testTag = "room_chat_button",
            onClick = { showChatSheet = true },
          )

          Surface(
            onClick = {
              if (isAdmin) {
                showEndOrLeaveDialog = true
              } else {
                onLeaveRoom()
              }
            },
            shape = RoundedCornerShape(14.dp),
            color = RoomDanger,
            modifier = Modifier.height(48.dp).padding(start = 4.dp).testTag("room_leave_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CallEnd,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (isAdmin) "সমাপ্ত" else "ত্যাগ",
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }

  // Host per-tile action sheet
  selectedTileParticipant?.let { target ->
    AlertDialog(
      onDismissRequest = { selectedTileParticipant = null },
      title = {
        Text(
          text = target.displayName,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${target.roleLabel} • ${target.country}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FilledTonalButton(
            onClick = {
              onPinParticipant(target.id, !target.isPinned)
              isGalleryView = false
              selectedTileParticipant = null
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (target.isPinned) "স্পটলাইট সরান" else "স্পটলাইটে পিন করুন")
          }
          FilledTonalButton(
            onClick = {
              onToggleMute(target)
              selectedTileParticipant = null
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Icon(
              if (target.isMuted) Icons.Filled.Mic else Icons.Filled.MicOff,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(if (target.isMuted) "মাইক আনমিউট করুন" else "মাইক মিউট করুন")
          }
          FilledTonalButton(
            onClick = {
              onToggleVideo(target)
              selectedTileParticipant = null
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Icon(
              if (target.isVideoOn) Icons.Filled.VideocamOff else Icons.Filled.Videocam,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(if (target.isVideoOn) "ভিডিও বন্ধ করুন" else "ভিডিও চালু করুন")
          }
          if (target.isHandRaised) {
            FilledTonalButton(
              onClick = {
                onToggleHand(target)
                selectedTileParticipant = null
              },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Filled.FrontHand, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("হাত নামিয়ে দিন")
            }
          }
          if (!target.isHost) {
            OutlinedButton(
              onClick = {
                selectedTileParticipant = null
                kickConfirmationTarget = target
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dialog_kick_participant_${target.memberCode}"),
            ) {
              Icon(
                Icons.Filled.PersonRemove,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text("রুম থেকে কিক করুন", color = MaterialTheme.colorScheme.error)
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedTileParticipant = null }) { Text("বন্ধ করুন") }
      },
    )
  }

  // Participants Drawer Sheet
  if (showParticipantsSheet) {
    ModalBottomSheet(onDismissRequest = { showParticipantsSheet = false }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "অংশগ্রহণকারী (${participants.size} জন)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          if (isAdmin) {
            Button(
              onClick = {
                showParticipantsSheet = false
                showAddMemberPicker = true
              },
              modifier = Modifier.testTag("participants_sheet_add_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("সদস্য এড করুন")
            }
          }
        }

        if (isAdmin && participants.size > 1) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilledTonalButton(
              onClick = { onMuteAll(true) },
              modifier = Modifier.weight(1f).height(44.dp),
            ) {
              Text("সকলকে মিউট", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
              onClick = onLowerAllHands,
              modifier = Modifier.weight(1f).height(44.dp),
            ) {
              Text("হাত নামান", style = MaterialTheme.typography.labelMedium)
            }
          }
        }

        HorizontalDivider()

        LazyColumn(
          modifier = Modifier.fillMaxWidth().height(340.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(participants, key = { it.id }) { p ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = p.displayName,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    if (p.isHost) {
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                      ) {
                        Text(
                          text = "সঞ্চালক",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                    if (p.isHandRaised) {
                      Text("✋", fontSize = 14.sp)
                    }
                  }
                  Text(
                    text = "${p.roleLabel} • ${p.country}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                  IconButton(
                    onClick = { if (isAdmin) onToggleMute(p) },
                    enabled = isAdmin,
                    modifier = Modifier.size(44.dp),
                  ) {
                    Icon(
                      imageVector = if (p.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                      contentDescription = "মাইক",
                      tint =
                        if (p.isMuted) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                    )
                  }
                  if (isAdmin && !p.isHost) {
                    IconButton(
                      onClick = { kickConfirmationTarget = p },
                      modifier = Modifier.size(48.dp).testTag("kick_participant_${p.memberCode}"),
                    ) {
                      Icon(
                        imageVector = Icons.Filled.PersonRemove,
                        contentDescription = "কিক করুন",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
              }
            }
          }
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }

  // Add Foundation Members to Meeting Picker Sheet (Admin-only)
  if (showAddMemberPicker && isAdmin) {
    AddMembersToMeetingSheet(
      allMembers = allMembers,
      existingParticipants = participants,
      isBusy = isBusy,
      onDismiss = { showAddMemberPicker = false },
      onAddSelected = { selected ->
        onAddMembers(selected) { showAddMemberPicker = false }
      },
    )
  }

  // In-Meeting Chat & Minutes Sheet
  if (showChatSheet) {
    MeetingChatAndMinutesSheet(
      meeting = meeting,
      minutesState = minutesState,
      isAdmin = isAdmin,
      isBusy = isBusy,
      onDismiss = { showChatSheet = false },
      onAddMinute = onAddMinute,
    )
  }

  // Admin Kick Participant Confirmation Dialog
  kickConfirmationTarget?.let { target ->
    AlertDialog(
      modifier = Modifier.testTag("kick_confirm_dialog"),
      onDismissRequest = { kickConfirmationTarget = null },
      icon = {
        Icon(
          imageVector = Icons.Filled.PersonRemove,
          contentDescription = null,
          tint = RoomDanger,
        )
      },
      title = { Text("সদস্যকে কিক করবেন?") },
      text = {
        Text(
          "${target.displayName} (${target.memberCode}) কে এই মিটিং রুম থেকে কিক করে বের করে দিতে চান? পরবর্তীতে এডমিন চাইলে আবার যুক্ত করতে পারবেন।"
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onRemoveParticipant(target)
            kickConfirmationTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = RoomDanger),
          modifier = Modifier.testTag("confirm_kick_button"),
        ) {
          Text("কিক করুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { kickConfirmationTarget = null }) { Text("বাতিল") }
      },
    )
  }

  // Admin End / Leave Confirmation Dialog
  if (showEndOrLeaveDialog) {
    AlertDialog(
      onDismissRequest = { showEndOrLeaveDialog = false },
      title = { Text("মিটিং রুম নিয়ন্ত্রণ") },
      text = {
        Text("আপনি কি রুম থেকে শুধু বের হবেন, নাকি সবার জন্য এই সভাটি সমাপ্ত হিসেবে সংরক্ষণ করবেন?")
      },
      confirmButton = {
        Button(
          onClick = {
            showEndOrLeaveDialog = false
            onEndMeeting()
            onLeaveRoom()
          },
          colors = ButtonDefaults.buttonColors(containerColor = RoomDanger),
        ) {
          Text("সবার জন্য সমাপ্ত করুন")
        }
      },
      dismissButton = {
        TextButton(
          onClick = {
            showEndOrLeaveDialog = false
            onLeaveRoom()
          }
        ) {
          Text("শুধু বের হন")
        }
      },
    )
  }
}

@Composable
private fun ParticipantVideoTile(
  participant: MeetingParticipant,
  isLargeSpotlight: Boolean,
  showLiveCamera: Boolean,
  useFrontCamera: Boolean,
  liveAudioLevel: Float,
  onClick: () -> Unit,
) {
  val transition = rememberInfiniteTransition(label = "speaking_pulse")
  val pulseAlpha by
    transition.animateFloat(
      initialValue = 0.5f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "pulse",
    )

  val isActivelySpeaking = liveAudioLevel > 0.08f
  val borderColor =
    when {
      isActivelySpeaking -> Color(0xFF39D98A)
      !participant.isMuted -> Color(0xFF39D98A).copy(alpha = pulseAlpha)
      participant.isHost -> RoomGold.copy(alpha = 0.7f)
      else -> Color.White.copy(alpha = 0.12f)
    }

  val cardModifier =
    if (isLargeSpotlight) {
      Modifier.fillMaxSize()
    } else {
      Modifier.fillMaxWidth().aspectRatio(0.92f)
    }

  Card(
    modifier =
      cardModifier
        .clickable(onClick = onClick)
        .testTag("participant_tile_${participant.memberCode}"),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(if (isActivelySpeaking) 3.dp else if (!participant.isMuted) 2.dp else 1.dp, borderColor),
    colors = CardDefaults.cardColors(containerColor = RoomTileBg),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      if (showLiveCamera) {
        LiveCameraPreview(
          useFrontCamera = useFrontCamera,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors =
                    if (participant.isHost) {
                      listOf(Color(0xFF143C31), RoomTileBg)
                    } else if (participant.isVideoOn) {
                      listOf(Color(0xFF1F303D), RoomTileBg)
                    } else {
                      listOf(Color(0xFF151C22), Color(0xFF11161B))
                    }
                )
              )
        )
      }

      Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        // Top-left Host/Member badge
        Row(
          modifier = Modifier.align(Alignment.TopStart),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (participant.isHost) {
            Surface(shape = RoundedCornerShape(8.dp), color = RoomGold) {
              Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Shield,
                  contentDescription = null,
                  tint = Color(0xFF1F1600),
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = "সঞ্চালক",
                  color = Color(0xFF1F1600),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          } else if (participant.memberCode.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color.White.copy(alpha = 0.14f),
            ) {
              Text(
                text = participant.memberCode,
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        // Top-right Raised Hand / Pinned badge
        Row(
          modifier = Modifier.align(Alignment.TopEnd),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (participant.isPinned) {
            Surface(shape = CircleShape, color = RoomEmerald.copy(alpha = 0.9f)) {
              Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = "পিন করা",
                tint = Color.White,
                modifier = Modifier.padding(4.dp).size(13.dp),
              )
            }
          }
          if (participant.isHandRaised) {
            Surface(shape = RoundedCornerShape(8.dp), color = RoomGold) {
              Text(
                text = "✋",
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        // Center Avatar Monogram (Only when live camera is not active on this tile)
        if (!showLiveCamera) {
          Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            val initials =
              participant.displayName
                .trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.take(1) }
                .ifEmpty { "HP" }

            Box(
              modifier =
                Modifier.size(if (isLargeSpotlight) 84.dp else 56.dp)
                  .clip(CircleShape)
                  .background(
                    if (participant.isHost) RoomEmerald else Color(0xFF2B4152)
                  ),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = initials,
                color = Color.White,
                style =
                  if (isLargeSpotlight) {
                    MaterialTheme.typography.headlineMedium
                  } else {
                    MaterialTheme.typography.titleMedium
                  },
                fontWeight = FontWeight.Bold,
              )
            }

            if (!participant.isVideoOn) {
              Text(
                text = "ক্যামেরা বন্ধ",
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }

      // Bottom Name & Mic Pill
      Surface(
        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = Color.Black.copy(alpha = 0.52f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = participant.displayName,
              color = Color.White,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = participant.country.ifBlank { participant.roleLabel },
              color = Color.White.copy(alpha = 0.7f),
              style = MaterialTheme.typography.labelSmall,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = if (participant.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
            contentDescription = if (participant.isMuted) "মিউট" else "কথা বলছেন",
            tint = if (participant.isMuted) Color(0xFFFF7A7A) else Color(0xFF39D98A),
            modifier = Modifier.size(16.dp),
          )
        }
      }
      }
    }
  }
}

@Composable
private fun AddMemberTileCard(onClick: () -> Unit) {
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .aspectRatio(0.92f)
        .clickable(onClick = onClick)
        .testTag("room_add_member_tile"),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.5.dp, RoomEmerald.copy(alpha = 0.7f)),
    colors = CardDefaults.cardColors(containerColor = Color(0xFF122622)),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier.size(48.dp)
            .clip(CircleShape)
            .background(RoomEmerald.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.PersonAdd,
          contentDescription = "সদস্য যোগ করুন",
          tint = Color(0xFF9DF2D1),
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = "সদস্য এড করুন",
        color = Color.White,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "সদস্য তালিকা থেকে বাছাই করুন",
        color = Color.White.copy(alpha = 0.65f),
        style = MaterialTheme.typography.labelSmall,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun ZoomControlButton(
  icon: ImageVector,
  label: String,
  active: Boolean,
  activeColor: Color,
  inactiveColor: Color,
  badgeCount: Int? = null,
  testTag: String,
  onClick: () -> Unit,
) {
  val tint = if (active) activeColor else inactiveColor
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(horizontal = 8.dp, vertical = 4.dp)
        .testTag(testTag),
  ) {
    if (badgeCount != null && badgeCount > 0) {
      BadgedBox(
        badge = {
          Badge(containerColor = RoomEmerald, contentColor = Color.White) {
            Text(badgeCount.toString())
          }
        }
      ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
      }
    } else {
      Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
    }
    Spacer(Modifier.height(3.dp))
    Text(
      text = label,
      color = tint,
      style = MaterialTheme.typography.labelSmall,
      maxLines = 1,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMembersToMeetingSheet(
  allMembers: List<Member>,
  existingParticipants: List<MeetingParticipant>,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onAddSelected: (List<Member>) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedIds by remember { mutableStateOf(setOf<Long>()) }

  val existingMemberIds =
    remember(existingParticipants) { existingParticipants.mapNotNull { it.memberId }.toSet() }
  val existingCodes =
    remember(existingParticipants) { existingParticipants.map { it.memberCode }.toSet() }

  val filteredMembers =
    remember(allMembers, searchQuery) {
      com.example.util.MemberSearchHelper.filterAndRankMembers(allMembers, searchQuery)
    }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "মিটিং রুমে সদস্য এড করুন",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "ফাউন্ডেশনের তালিকা থেকে যাদের মিটিংয়ে যুক্ত করতে চান তাদের নির্বাচন করুন।",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("নাম, আইডি (যেমন 12), পিতা বা ইংরেজিতে খুঁজুন") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Filled.Close, contentDescription = "সার্চ মুছুন")
            }
          }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("room_member_search_input"),
        shape = RoundedCornerShape(12.dp),
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(320.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(filteredMembers, key = { it.id }) { member ->
          val alreadyInRoom = member.id in existingMemberIds || member.memberCode in existingCodes
          val isSelected = member.id in selectedIds
          Surface(
            onClick = {
              if (!alreadyInRoom) {
                selectedIds =
                  if (isSelected) selectedIds - member.id else selectedIds + member.id
              }
            },
            shape = RoundedCornerShape(12.dp),
            color =
              if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
              } else {
                MaterialTheme.colorScheme.surfaceContainerLow
              },
            modifier = Modifier.fillMaxWidth().testTag("pick_member_${member.memberCode}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${member.memberCode} • ${member.fullName}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "${FoundationLabels.memberRoleLabel(member.role)} • ${member.country}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (alreadyInRoom) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      Icons.Filled.CheckCircle,
                      contentDescription = null,
                      modifier = Modifier.size(14.dp),
                    )
                    Text("যুক্ত আছেন", style = MaterialTheme.typography.labelSmall)
                  }
                }
              } else {
                Checkbox(
                  checked = isSelected,
                  onCheckedChange = { checked ->
                    selectedIds =
                      if (checked) selectedIds + member.id else selectedIds - member.id
                  },
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("বাতিল")
        }
        Button(
          onClick = {
            val chosen = allMembers.filter { it.id in selectedIds }
            onAddSelected(chosen)
          },
          enabled = !isBusy && selectedIds.isNotEmpty(),
          modifier = Modifier.weight(1.4f).height(48.dp).testTag("confirm_add_members_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("রুমে যুক্ত করুন (${selectedIds.size})")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MeetingChatAndMinutesSheet(
  meeting: Meeting,
  minutesState: UiState<List<MeetingMinute>>,
  isAdmin: Boolean,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onAddMinute: (String, String, () -> Unit) -> Unit,
) {
  var content by remember { mutableStateOf("") }
  var kind by remember { mutableStateOf("discussion") }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "মিটিং চ্যাট ও কার্যবিবরণী",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "${meeting.title} • ${meeting.roomCode}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      HorizontalDivider()

      Box(modifier = Modifier.fillMaxWidth().height(240.dp)) {
        when (minutesState) {
          is UiState.Loading -> Text("লোড হচ্ছে...", modifier = Modifier.align(Alignment.Center))
          is UiState.Error ->
            Text(
              minutesState.message,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.align(Alignment.Center),
            )
          is UiState.Success -> {
            val list = minutesState.data
            if (list.isEmpty()) {
              Text(
                text = "এখনো কোনো আলোচনা বা সিদ্ধান্ত নোট করা হয়নি।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center),
              )
            } else {
              LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list, key = { it.id }) { note ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(
                      modifier = Modifier.padding(10.dp),
                      verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                      ) {
                        Text(
                          text = note.authorName,
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                          text = FoundationLabels.minuteKindLabel(note.kind),
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.secondary,
                        )
                      }
                      Text(text = note.content, style = MaterialTheme.typography.bodyMedium)
                    }
                  }
                }
              }
            }
          }
        }
      }

      if (isAdmin) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            "discussion" to "আলোচনা",
            "decision" to "গৃহীত সিদ্ধান্ত",
            "action_item" to "করনীয়",
          ).forEach { (key, label) ->
            FilterChip(selected = kind == key, onClick = { kind = key }, label = { Text(label) })
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            placeholder = { Text("সঞ্চালক হিসেবে আলোচনা বা সিদ্ধান্ত লিখুন...") },
            modifier = Modifier.weight(1f).testTag("room_chat_input"),
            maxLines = 2,
          )
          IconButton(
            onClick = {
              if (content.trim().isNotEmpty()) {
                onAddMinute(content.trim(), kind) { content = "" }
              }
            },
            enabled = !isBusy && content.trim().isNotEmpty(),
            modifier = Modifier.size(48.dp).testTag("room_chat_send_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "পাঠান",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      } else {
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}
