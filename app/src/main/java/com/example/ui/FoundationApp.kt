package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.VideoCall
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AdminPreferences
import com.example.data.model.Member
import com.example.data.repository.FoundationRepository
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AidCasesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MeetingsScreen
import com.example.ui.screens.MemberRegistrationScreen
import com.example.ui.screens.MembersScreen
import com.example.util.AppUpdateChecker
import com.example.util.FoundationPdfGenerator
import com.example.util.RemoteAppVersion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class NavTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val FoundationTabs =
  listOf(
    NavTab("সারসংক্ষেপ", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_tab_dashboard"),
    NavTab("সদস্য", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_tab_members"),
    NavTab(
      "সহায়তা",
      Icons.Filled.VolunteerActivism,
      Icons.Outlined.VolunteerActivism,
      "nav_tab_aid",
    ),
    NavTab("সভা", Icons.Filled.VideoCall, Icons.Outlined.VideoCall, "nav_tab_meetings"),
  )

@Composable
fun AppNavigation() {
  MainFoundationScreen()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainFoundationScreen() {
  val viewModel: FoundationViewModel =
    viewModel(
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            FoundationViewModel(repository = FoundationRepository(app.applicationContext))
          }
        },
    )

  val isAdmin by viewModel.isAdminMode.collectAsStateWithLifecycle()
  val membersState by viewModel.membersState.collectAsStateWithLifecycle()
  val donationsState by viewModel.donationsState.collectAsStateWithLifecycle()
  val aidCasesState by viewModel.aidCasesState.collectAsStateWithLifecycle()
  val aidContributionsState by viewModel.aidContributionsState.collectAsStateWithLifecycle()
  val meetingsState by viewModel.meetingsState.collectAsStateWithLifecycle()
  val minutesState by viewModel.selectedMeetingMinutesState.collectAsStateWithLifecycle()
  val selectedMeetingId by viewModel.selectedMeetingId.collectAsStateWithLifecycle()
  val activeRoomMeetingId by viewModel.activeRoomMeetingId.collectAsStateWithLifecycle()
  val activeRoomParticipantsState by viewModel.activeRoomParticipantsState.collectAsStateWithLifecycle()
  val activeRoomMinutesState by viewModel.activeRoomMinutesState.collectAsStateWithLifecycle()
  val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
  val updateSource by viewModel.updateSource.collectAsStateWithLifecycle()
  val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
  val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()

  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var showAdminDashboard by rememberSaveable { mutableStateOf(false) }
  var showMemberRegistration by rememberSaveable { mutableStateOf(false) }
  var editingMember by remember { mutableStateOf<Member?>(null) }
  var showModeDialog by remember { mutableStateOf(false) }

  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val pdfExportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
      if (uri != null && isAdmin) {
        val members = (membersState as? UiState.Success)?.data.orEmpty()
        val donations = (donationsState as? UiState.Success)?.data.orEmpty()
        val aidCases = (aidCasesState as? UiState.Success)?.data.orEmpty()
        val aidContributions = (aidContributionsState as? UiState.Success)?.data.orEmpty()
        coroutineScope.launch {
          val result =
            withContext(Dispatchers.IO) {
              FoundationPdfGenerator.writeFinancialAndAidReportToUri(
                context = context,
                uri = uri,
                members = members,
                donations = donations,
                aidCases = aidCases,
                aidContributions = aidContributions,
              )
            }
          if (result.isSuccess) {
            snackbarHostState.showSnackbar("PDF রিপোর্ট সফলভাবে সংরক্ষিত হয়েছে।")
          } else {
            snackbarHostState.showSnackbar(
              "PDF তৈরি করতে সমস্যা হয়েছে: ${result.exceptionOrNull()?.localizedMessage ?: "পুনরায় চেষ্টা করুন"}"
            )
          }
        }
      }
    }

  val triggerPdfExport: () -> Unit = {
    if (isAdmin) {
      val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
      pdfExportLauncher.launch("Hirapara_Foundation_Report_$dateStamp.pdf")
    } else {
      showModeDialog = true
    }
  }

  LaunchedEffect(isAdmin) {
    if (!isAdmin) {
      showMemberRegistration = false
      editingMember = null
    }
  }

  LaunchedEffect(statusMessage) {
    val msg = statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  val activeRoomMeeting =
    (meetingsState as? UiState.Success)?.data?.firstOrNull { it.id == activeRoomMeetingId }

  BackHandler(
    enabled =
      !showMemberRegistration && !showAdminDashboard && activeRoomMeeting == null && selectedTab != 0
  ) {
    selectedTab = 0
  }

  availableUpdate?.let { remote ->
    AppUpdateDialog(
      remote = remote,
      onUpdateNow = {
        val opened = AppUpdateChecker.openUpdateUrl(context, remote.downloadUrl)
        if (!opened) {
          coroutineScope.launch {
            snackbarHostState.showSnackbar("আপডেট লিংক খোলা যায়নি।")
          }
        }
      },
      onDismiss = {
        if (!remote.forceUpdate) {
          viewModel.dismissUpdatePopup(remote)
        }
      },
    )
  }

  if (activeRoomMeeting != null) {
    val allMembers = (membersState as? UiState.Success)?.data.orEmpty()
    com.example.ui.screens.MeetingRoomScreen(
      meeting = activeRoomMeeting,
      participantsState = activeRoomParticipantsState,
      minutesState = activeRoomMinutesState,
      allMembers = allMembers,
      isAdmin = isAdmin,
      isBusy = isBusy,
      onLeaveRoom = { viewModel.openMeetingRoom(null) },
      onStartMeeting = {
        viewModel.updateMeetingStatus(
          activeRoomMeeting.id,
          "live",
          activeRoomMeeting.attendeeCount.coerceAtLeast(1L),
        )
      },
      onEndMeeting = {
        viewModel.updateMeetingStatus(
          activeRoomMeeting.id,
          "ended",
          activeRoomMeeting.attendeeCount,
        )
      },
      onAddMembers = { chosen, onDone ->
        viewModel.addMembersToRoom(activeRoomMeeting.id, chosen, onDone)
      },
      onRemoveParticipant = { p -> viewModel.removeParticipantFromRoom(activeRoomMeeting.id, p) },
      onToggleMute = viewModel::toggleParticipantMute,
      onToggleVideo = viewModel::toggleParticipantVideo,
      onToggleHand = viewModel::toggleParticipantHand,
      onPinParticipant = { participantId, pin ->
        viewModel.pinParticipant(activeRoomMeeting.id, participantId, pin)
      },
      onMuteAll = { mute -> viewModel.muteAllParticipants(activeRoomMeeting.id, mute) },
      onLowerAllHands = { viewModel.lowerAllHands(activeRoomMeeting.id) },
      onAddMinute = { content, kind, clear ->
        viewModel.addMinute(activeRoomMeeting.id, "এডমিন (সঞ্চালক)", content, kind, clear)
      },
    )
    return
  }

  if (showMemberRegistration && isAdmin) {
    val existingMembers = (membersState as? UiState.Success)?.data.orEmpty()
    val nextNumber =
      existingMembers
        .mapNotNull { Regex("\\d+").find(it.memberCode)?.value?.toIntOrNull() }
        .maxOrNull()
        ?.plus(1) ?: (existingMembers.size + 1)
    val suggestedId = "MEM-${nextNumber.toString().padStart(3, '0')}"

    MemberRegistrationScreen(
      initialMember = editingMember,
      suggestedMembershipId = suggestedId,
      isBusy = isBusy,
      onNavigateBack = {
        showMemberRegistration = false
        editingMember = null
      },
      onSaveMember = { member, isEdit, onDone ->
        viewModel.saveMember(member, isEdit) {
          onDone()
          if (!showAdminDashboard) {
            selectedTab = 1
          }
        }
      },
    )
    return
  }

  if (showAdminDashboard) {
    AdminDashboardScreen(
      isAdmin = isAdmin,
      members = (membersState as? UiState.Success)?.data.orEmpty(),
      donations = (donationsState as? UiState.Success)?.data.orEmpty(),
      aidCases = (aidCasesState as? UiState.Success)?.data.orEmpty(),
      updateSource = updateSource,
      isCheckingUpdate = isCheckingUpdate,
      updateStatusMessage = updateStatusMessage,
      onSaveUpdateSourceAndCheck = viewModel::saveUpdateSourceAndCheck,
      onCheckUpdateNow = { viewModel.checkForAppUpdate(manual = true) },
      onNavigateBack = { showAdminDashboard = false },
      onRequestUnlock = { showModeDialog = true },
      onOpenSecuritySettings = { showModeDialog = true },
      onLockAdmin = { viewModel.lockAdminMode() },
      onAddMember = {
        editingMember = null
        showMemberRegistration = true
      },
      onEditMember = { member ->
        editingMember = member
        showMemberRegistration = true
      },
      onDeleteMember = viewModel::deleteMember,
      onExportPdfReport = triggerPdfExport,
    )
    if (showModeDialog) {
      if (!isAdmin) {
        AdminUnlockDialog(
          onDismiss = { showModeDialog = false },
          onUnlock = { pin, onError ->
            viewModel.unlockAdminMode(
              pin = pin,
              onSuccess = { showModeDialog = false },
              onError = onError,
            )
          },
        )
      } else {
        AdminControlDialog(
          onDismiss = { showModeDialog = false },
          onSwitchToGeneralMode = {
            showModeDialog = false
            viewModel.lockAdminMode()
          },
          onChangePin = { currentPin, newPin, onSuccess, onError ->
            viewModel.changeAdminPin(
              currentPin = currentPin,
              newPin = newPin,
              onSuccess = onSuccess,
              onError = onError,
            )
          },
        )
      }
    }
    return
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      if (selectedTab != 0) {
        TopAppBar(
          navigationIcon = {
            IconButton(
              onClick = { selectedTab = 0 },
              modifier = Modifier.testTag("top_back_to_dashboard"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "ড্যাশবোর্ডে ফিরুন",
              )
            }
          },
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Image(
                painter = painterResource(R.drawable.ic_foundation_emblem),
                contentDescription = "সংগঠনের লোগো",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(34.dp).clip(CircleShape),
              )
              Column {
                Text(
                  text = FoundationTabs[selectedTab].label,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (isAdmin) {
                  Text(
                    text = "এডমিন মোড",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          },
          actions = {
            Surface(
              onClick = { showAdminDashboard = true },
              shape = RoundedCornerShape(50),
              color =
                if (isAdmin) {
                  MaterialTheme.colorScheme.secondaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceContainerHigh
                },
              modifier =
                Modifier.padding(end = 10.dp).heightIn(min = 48.dp).testTag("mode_toggle_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector =
                    if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Lock,
                  contentDescription = if (isAdmin) "এডমিন মোড সক্রিয়" else "এডমিন মোড আনলক করুন",
                  tint =
                    if (isAdmin) {
                      MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "এডমিন",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color =
                    if (isAdmin) {
                      MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                      MaterialTheme.colorScheme.onSurface
                    },
                )
              }
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        )
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      when (selectedTab) {
            0 ->
              DashboardScreen(
                membersState = membersState,
                aidCasesState = aidCasesState,
                aidContributionsState = aidContributionsState,
                meetingsState = meetingsState,
                isAdmin = isAdmin,
                onNavigateTab = { selectedTab = it },
                onOpenAdminDashboard = { showAdminDashboard = true },
                onEnterMeetingRoom = viewModel::openMeetingRoom,
                onQuickAddMember = {
                  if (isAdmin) {
                    editingMember = null
                    showMemberRegistration = true
                  } else {
                    showAdminDashboard = true
                  }
                },
                onExportPdfReport = triggerPdfExport,
              )
            1 ->
              MembersScreen(
                membersState = membersState,
                isAdmin = isAdmin,
                onOpenRegistration = { member ->
                  if (isAdmin) {
                    editingMember = member
                    showMemberRegistration = true
                  }
                },
                onDeleteMember = viewModel::deleteMember,
                onUpdateMemberPhoto = { member, newPhotoPath ->
                  viewModel.saveMember(member.copy(photoUri = newPhotoPath), isEdit = true)
                },
                onRequestAdminUnlock = { showModeDialog = true },
              )
            2 ->
              AidCasesScreen(
                aidCasesState = aidCasesState,
                aidContributionsState = aidContributionsState,
                members = (membersState as? UiState.Success)?.data.orEmpty(),
                isAdmin = isAdmin,
                isBusy = isBusy,
                onAddAidCase = viewModel::addAidCase,
                onApproveAidCase = viewModel::approveAidCase,
                onDisburseAidCase = viewModel::disburseAidCase,
                onDeleteAidCase = viewModel::deleteAidCase,
                onAddAidContribution = viewModel::addAidContribution,
                onDeleteAidContribution = viewModel::deleteAidContribution,
              )
            3 ->
              MeetingsScreen(
                meetingsState = meetingsState,
                minutesState = minutesState,
                selectedMeetingId = selectedMeetingId,
                isAdmin = isAdmin,
                isBusy = isBusy,
                onSelectMeeting = viewModel::selectMeeting,
                onEnterMeetingRoom = viewModel::openMeetingRoom,
                onAddMeeting = viewModel::addMeeting,
                onUpdateMeetingStatus = viewModel::updateMeetingStatus,
                onDeleteMeeting = viewModel::deleteMeeting,
                onAddMinute = viewModel::addMinute,
              )
        }
      }
    }

  if (showModeDialog) {
    if (!isAdmin) {
      AdminUnlockDialog(
        onDismiss = { showModeDialog = false },
        onUnlock = { pin, onError ->
          viewModel.unlockAdminMode(
            pin = pin,
            onSuccess = { showModeDialog = false },
            onError = onError,
          )
        },
      )
    } else {
      AdminControlDialog(
        onDismiss = { showModeDialog = false },
        onSwitchToGeneralMode = {
          showModeDialog = false
          viewModel.lockAdminMode()
        },
        onChangePin = { currentPin, newPin, onSuccess, onError ->
          viewModel.changeAdminPin(
            currentPin = currentPin,
            newPin = newPin,
            onSuccess = onSuccess,
            onError = onError,
          )
        },
      )
    }
  }
}

@Composable
private fun AdminUnlockDialog(
  onDismiss: () -> Unit,
  onUnlock: (String, (String) -> Unit) -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    modifier = Modifier.testTag("admin_pin_dialog"),
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.AdminPanelSettings,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = { Text("এডমিন মোড চালু করুন") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text =
            "সাধারণ মোডে সদস্যরা সকল তথ্য শুধুমাত্র দেখতে পারবেন। নতুন সদস্য, সহায়তা বা সভার তথ্য যোগ করতে এডমিন পিন দিন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = pin,
          onValueChange = {
            pin = it
            errorText = null
          },
          label = { Text("এডমিন পিন") },
          placeholder = { Text("ডিফল্ট পিন: ${AdminPreferences.DEFAULT_PIN}") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          modifier = Modifier.fillMaxWidth().testTag("admin_pin_input"),
          shape = RoundedCornerShape(12.dp),
        )
        if (errorText != null) {
          Text(
            text = errorText.orEmpty(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
        Text(
          text = "প্রাথমিক পিন: ${AdminPreferences.DEFAULT_PIN} (এডমিন মোড থেকে পরিবর্তনযোগ্য)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (pin.trim().isEmpty()) {
            errorText = "অনুগ্রহ করে এডমিন পিন লিখুন।"
          } else {
            onUnlock(pin) { err -> errorText = err }
          }
        },
        modifier = Modifier.testTag("unlock_admin_button"),
      ) {
        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("আনলক করুন")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun AdminControlDialog(
  onDismiss: () -> Unit,
  onSwitchToGeneralMode: () -> Unit,
  onChangePin: (String, String, () -> Unit, (String) -> Unit) -> Unit,
) {
  var showPinChange by remember { mutableStateOf(false) }
  var currentPin by remember { mutableStateOf("") }
  var newPin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    modifier = Modifier.testTag("admin_controls_dialog"),
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.AdminPanelSettings,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.secondary,
      )
    },
    title = { Text("এডমিন মোড সক্রিয় রয়েছে") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "আপনি এখন সকল ডাটা যোগ, সম্পাদনা ও পরিচালনা করতে পারবেন। কাজ শেষে সাধারণ মোডে লক করে রাখুন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (!showPinChange) {
          OutlinedButton(
            onClick = { showPinChange = true },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("এডমিন পিন পরিবর্তন করুন")
          }
        } else {
          HorizontalDivider()
          OutlinedTextField(
            value = currentPin,
            onValueChange = {
              currentPin = it
              errorText = null
            },
            label = { Text("বর্তমান পিন") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = newPin,
            onValueChange = {
              newPin = it
              errorText = null
            },
            label = { Text("নতুন পিন (কমপক্ষে ৪ সংখ্যা)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
          )
          if (errorText != null) {
            Text(
              text = errorText.orEmpty(),
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodySmall,
            )
          }
          FilledTonalButton(
            onClick = {
              onChangePin(
                currentPin,
                newPin,
                {
                  showPinChange = false
                  currentPin = ""
                  newPin = ""
                },
                { err -> errorText = err },
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("নতুন পিন সংরক্ষণ করুন")
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onSwitchToGeneralMode,
        modifier = Modifier.testTag("lock_admin_button"),
      ) {
        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("সাধারণ মোডে ফিরুন")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
    },
  )
}

@Composable
private fun AppUpdateDialog(
  remote: RemoteAppVersion,
  onUpdateNow: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    modifier = Modifier.testTag("app_update_popup_dialog"),
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.SystemUpdate,
        contentDescription = "অ্যাপ আপডেট",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp),
      )
    },
    title = {
      Text(
        text = "নতুন আপডেট পাওয়া গেছে!",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "বর্তমান: v${BuildConfig.VERSION_NAME}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text =
                if (remote.versionCode > 0) "নতুন: v${remote.versionName} (Build ${remote.versionCode})"
                else "নতুন: v${remote.versionName}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        if (remote.releaseNotes.isNotBlank()) {
          Text(
            text = remote.releaseNotes,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Text(
            text = "অ্যাপটির নতুন ও উন্নত সংস্করণ প্রকাশিত হয়েছে। নতুন ফিচারগুলো পেতে আপডেট করুন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onUpdateNow,
        modifier = Modifier.testTag("app_update_now_button"),
      ) {
        Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("এখনই আপডেট করুন")
      }
    },
    dismissButton = {
      if (!remote.forceUpdate) {
        TextButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("app_update_later_button"),
        ) {
          Text("পরে দেখবো")
        }
      }
    },
  )
}
