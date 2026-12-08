package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AidCase
import com.example.data.model.AidContribution
import com.example.data.model.Donation
import com.example.data.model.Meeting
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingParticipant
import com.example.BuildConfig
import com.example.data.model.Member
import com.example.data.repository.FoundationRepository
import com.example.util.AppUpdateChecker
import com.example.util.RemoteAppVersion
import com.example.util.UpdateCheckResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class FoundationViewModel(
  private val repository: FoundationRepository,
) : ViewModel() {

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _selectedMeetingId = MutableStateFlow<Long?>(null)
  val selectedMeetingId: StateFlow<Long?> = _selectedMeetingId.asStateFlow()

  private val _activeRoomMeetingId = MutableStateFlow<Long?>(null)
  val activeRoomMeetingId: StateFlow<Long?> = _activeRoomMeetingId.asStateFlow()

  private val _availableUpdate = MutableStateFlow<RemoteAppVersion?>(null)
  val availableUpdate: StateFlow<RemoteAppVersion?> = _availableUpdate.asStateFlow()

  private val _isCheckingUpdate = MutableStateFlow(false)
  val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

  private val _updateStatusMessage = MutableStateFlow<String?>(null)
  val updateStatusMessage: StateFlow<String?> = _updateStatusMessage.asStateFlow()

  val isAdminMode: StateFlow<Boolean> =
    repository.isAdminMode.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = false,
    )

  val updateSource: StateFlow<String> =
    repository.updateSource.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = "",
    )

  init {
    viewModelScope.launch {
      runCatching { repository.ensureSeeded() }
        .onFailure { error ->
          if (error is CancellationException) throw error
          Log.w(TAG, "Failed to seed initial CSV directory", error)
          _statusMessage.value = "সদস্য তালিকা লোড করতে সমস্যা হয়েছে।"
        }
      runCatching { checkForAppUpdate(manual = false) }
    }
  }

  private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        if (error is CancellationException) throw error
        Log.w(TAG, "Error observing $label", error)
        emit(UiState.Error(error.localizedMessage ?: "তথ্য লোড করা যায়নি।"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val membersState: StateFlow<UiState<List<Member>>> =
    repository.observeMembers().toUiStateFlow("members")

  val donationsState: StateFlow<UiState<List<Donation>>> =
    repository.observeDonations().toUiStateFlow("donations")

  val aidCasesState: StateFlow<UiState<List<AidCase>>> =
    repository.observeAidCases().toUiStateFlow("aid_cases")

  val aidContributionsState: StateFlow<UiState<List<AidContribution>>> =
    repository.observeAidContributions().toUiStateFlow("aid_contributions")

  val meetingsState: StateFlow<UiState<List<Meeting>>> =
    repository.observeMeetings().toUiStateFlow("meetings")

  val selectedMeetingMinutesState: StateFlow<UiState<List<MeetingMinute>>> =
    _selectedMeetingId
      .flatMapLatest { meetingId ->
        if (meetingId == null || meetingId <= 0L) {
          flowOf(UiState.Success(emptyList()))
        } else {
          repository
            .observeMeetingMinutes(meetingId)
            .map<List<MeetingMinute>, UiState<List<MeetingMinute>>> { UiState.Success(it) }
            .catch { error ->
              if (error is CancellationException) throw error
              Log.w(TAG, "Error observing meeting minutes", error)
              emit(UiState.Error(error.localizedMessage ?: "কার্যবিবরণী লোড করা যায়নি।"))
            }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val activeRoomParticipantsState: StateFlow<UiState<List<MeetingParticipant>>> =
    _activeRoomMeetingId
      .flatMapLatest { meetingId ->
        if (meetingId == null || meetingId <= 0L) {
          flowOf(UiState.Success(emptyList()))
        } else {
          repository
            .observeMeetingParticipants(meetingId)
            .map<List<MeetingParticipant>, UiState<List<MeetingParticipant>>> { UiState.Success(it) }
            .catch { error ->
              if (error is CancellationException) throw error
              Log.w(TAG, "Error observing meeting participants", error)
              emit(UiState.Error(error.localizedMessage ?: "অংশগ্রহণকারী লোড করা যায়নি।"))
            }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val activeRoomMinutesState: StateFlow<UiState<List<MeetingMinute>>> =
    _activeRoomMeetingId
      .flatMapLatest { meetingId ->
        if (meetingId == null || meetingId <= 0L) {
          flowOf(UiState.Success(emptyList()))
        } else {
          repository
            .observeMeetingMinutes(meetingId)
            .map<List<MeetingMinute>, UiState<List<MeetingMinute>>> { UiState.Success(it) }
            .catch { error ->
              if (error is CancellationException) throw error
              Log.w(TAG, "Error observing room minutes", error)
              emit(UiState.Error(error.localizedMessage ?: "চ্যাট ও কার্যবিবরণী লোড করা যায়নি।"))
            }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  fun clearStatusMessage() {
    _statusMessage.value = null
  }

  fun saveUpdateSourceAndCheck(source: String) {
    viewModelScope.launch {
      repository.setUpdateSource(source)
        .onSuccess {
          if (source.isBlank()) {
            _availableUpdate.value = null
            _updateStatusMessage.value = "অটো আপডেট সোর্স মুছে ফেলা হয়েছে।"
          } else {
            checkForAppUpdate(manual = true)
          }
        }
        .onFailure {
          _updateStatusMessage.value = it.localizedMessage ?: "আপডেট সোর্স সংরক্ষণ করা যায়নি।"
        }
    }
  }

  fun checkForAppUpdate(manual: Boolean = true) {
    viewModelScope.launch {
      val source = repository.getUpdateSource().trim()
      if (source.isEmpty()) {
        if (manual) {
          _updateStatusMessage.value =
            "প্রথমে GitHub রিপো (যেমন: username/repo) অথবা version.json লিংক যুক্ত করুন।"
        }
        return@launch
      }
      _isCheckingUpdate.value = true
      val result =
        withContext(Dispatchers.IO) {
          AppUpdateChecker.checkForUpdate(
            sourceInput = source,
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME,
          )
        }
      _isCheckingUpdate.value = false
      when (result) {
        is UpdateCheckResult.UpdateAvailable -> {
          val remote = result.remote
          val (dismissedCode, dismissedName) = repository.getDismissedUpdateVersion()
          val shouldPrompt =
            manual ||
              remote.forceUpdate ||
              (remote.versionCode > 0 && remote.versionCode != dismissedCode) ||
              (remote.versionCode <= 0 && remote.versionName != dismissedName)
          if (shouldPrompt) {
            _availableUpdate.value = remote
          }
          _updateStatusMessage.value = "নতুন আপডেট পাওয়া গেছে: ভার্সন ${remote.versionName}"
        }
        is UpdateCheckResult.UpToDate -> {
          _availableUpdate.value = null
          if (manual) {
            _updateStatusMessage.value =
              "আপনার অ্যাপটি সর্বশেষ ভার্সনে আছে (v${result.currentVersionName})।"
          }
        }
        UpdateCheckResult.NotConfigured -> {
          if (manual) {
            _updateStatusMessage.value =
              "সঠিক GitHub রিপো (username/repo) অথবা https://...version.json লিংক দিন।"
          }
        }
        is UpdateCheckResult.Error -> {
          if (manual) {
            _updateStatusMessage.value = "আপডেট চেক করা যায়নি: ${result.message}"
          }
        }
      }
    }
  }

  fun dismissUpdatePopup(remote: RemoteAppVersion) {
    _availableUpdate.value = null
    viewModelScope.launch {
      repository.dismissUpdateVersion(remote.versionCode, remote.versionName)
    }
  }

  fun selectMeeting(meetingId: Long?) {
    _selectedMeetingId.value = meetingId
  }

  fun openMeetingRoom(meetingId: Long?) {
    _activeRoomMeetingId.value = meetingId
    if (meetingId != null && meetingId > 0L) {
      viewModelScope.launch {
        runCatching { repository.ensureDefaultHost(meetingId) }
      }
    }
  }

  fun unlockAdminMode(pin: String, onSuccess: () -> Unit = {}, onError: (String) -> Unit = {}) {
    viewModelScope.launch {
      val unlocked = repository.unlockAdmin(pin)
      if (unlocked) {
        _statusMessage.value = "এডমিন মোড চালু হয়েছে। এখন ডাটা ও মিটিং রুম পরিচালনা করা যাবে।"
        onSuccess()
      } else {
        onError("ভুল এডমিন পিন। আবার চেষ্টা করুন।")
      }
    }
  }

  fun lockAdminMode() {
    viewModelScope.launch {
      repository.lockAdmin()
      _statusMessage.value = "সাধারণ মোড চালু হয়েছে (শুধুমাত্র দেখার জন্য)।"
    }
  }

  fun changeAdminPin(
    currentPin: String,
    newPin: String,
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      repository.changeAdminPin(currentPin, newPin)
        .onSuccess {
          _statusMessage.value = "এডমিন পিন সফলভাবে পরিবর্তন হয়েছে।"
          onSuccess()
        }
        .onFailure {
          onError(it.localizedMessage ?: "পিন পরিবর্তন করা যায়নি।")
        }
    }
  }

  fun saveMember(member: Member, isEdit: Boolean, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val result =
        if (isEdit && member.id > 0L) {
          repository.updateMember(member)
        } else {
          repository.createMember(member).map {}
        }
      _isBusy.value = false
      result
        .onSuccess {
          _statusMessage.value = if (isEdit) "সদস্যের তথ্য হালনাগাদ হয়েছে।" else "নতুন সদস্য ডাটাবেজে যুক্ত হয়েছে।"
          onSuccess()
        }
        .onFailure {
          _statusMessage.value = "সদস্য সংরক্ষণ করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}"
        }
    }
  }

  fun deleteMember(memberId: Long) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteMember(memberId)
      _isBusy.value = false
      result
        .onSuccess { _statusMessage.value = "সদস্যের তথ্য মুছে ফেলা হয়েছে।" }
        .onFailure { _statusMessage.value = "মুছে ফেলা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}" }
    }
  }

  fun addDonation(donation: Donation, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.createDonation(donation)
      _isBusy.value = false
      result
        .onSuccess {
          _statusMessage.value = "অনুদান রসিদ ডাটাবেজে যুক্ত হয়েছে।"
          onSuccess()
        }
        .onFailure {
          _statusMessage.value = "অনুদান সংরক্ষণ করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}"
        }
    }
  }

  fun verifyDonation(donationId: Long) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.verifyDonation(donationId)
      _isBusy.value = false
      result
        .onSuccess { _statusMessage.value = "অনুদান রসিদ যাচাই ও সংরক্ষণ করা হয়েছে।" }
        .onFailure { _statusMessage.value = "যাচাই করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}" }
    }
  }

  fun deleteDonation(donationId: Long) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteDonation(donationId)
      _isBusy.value = false
      result
        .onSuccess { _statusMessage.value = "অনুদান রেকর্ড মুছে ফেলা হয়েছে।" }
        .onFailure { _statusMessage.value = "মুছে ফেলা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}" }
    }
  }

  fun addAidCase(aidCase: AidCase, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.createAidCase(aidCase)
      _isBusy.value = false
      result
        .onSuccess {
          _statusMessage.value = "মানবিক সহায়তার আবেদন যুক্ত হয়েছে।"
          onSuccess()
        }
        .onFailure {
          _statusMessage.value = "আবেদন সংরক্ষণ করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}"
        }
    }
  }

  fun approveAidCase(caseId: Long) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.approveAidCase(caseId)
      _isBusy.value = false
      result
        .onSuccess { _statusMessage.value = "সহায়তা আবেদন অনুমোদিত হয়েছে।" }
        .onFailure { _statusMessage.value = "অনুমোদন করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}" }
    }
  }

  fun disburseAidCase(caseId: Long, amountBdt: Long, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.disburseAidCase(caseId, amountBdt)
      _isBusy.value = false
      result
        .onSuccess {
          _statusMessage.value = "সহায়তা বিতরণ সম্পন্ন ও সংরক্ষিত হয়েছে।"
          onSuccess()
        }
        .onFailure {
          _statusMessage.value = "বিতরণ সম্পন্ন করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}"
        }
    }
  }

  fun deleteAidCase(caseId: Long) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteAidCase(caseId)
      _isBusy.value = false
      result
        .onSuccess { _statusMessage.value = "সহায়তা রেকর্ড মুছে ফেলা হয়েছে।" }
        .onFailure { _statusMessage.value = "মুছে ফেলা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}" }
    }
  }

  fun addAidContribution(contribution: AidContribution, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.addAidContribution(contribution)
      _isBusy.value = false
      result
        .onSuccess {
          _statusMessage.value = "${contribution.memberName} এর সহায়তা চার্টে যুক্ত হয়েছে।"
          onSuccess()
        }
        .onFailure {
          _statusMessage.value = "সদস্য সহায়তা যোগ করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}"
        }
    }
  }

  fun deleteAidContribution(contributionId: Long) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.deleteAidContribution(contributionId)
      _isBusy.value = false
      result
        .onSuccess { _statusMessage.value = "সদস্যের সহায়তা এন্ট্রি মুছে ফেলা হয়েছে।" }
        .onFailure { _statusMessage.value = "মুছে ফেলা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}" }
    }
  }

  fun addMeeting(meeting: Meeting, onSuccess: (Long) -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.createMeeting(meeting)
      _isBusy.value = false
      result
        .onSuccess { newId ->
          _statusMessage.value = "নতুন মিটিং রুম তৈরি হয়েছে (এডমিন ডিফল্ট সঞ্চালক)।"
          onSuccess(newId)
        }
        .onFailure {
          _statusMessage.value = "সভা তৈরি করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}"
        }
    }
  }

  fun updateMeetingStatus(meetingId: Long, newStatus: String, attendeeCount: Long) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.updateMeetingStatus(meetingId, newStatus, attendeeCount)
      _isBusy.value = false
      result
        .onSuccess {
          _statusMessage.value =
            when (newStatus) {
              "live" -> "সভা এখন চলমান।"
              "ended" -> "সভা সমাপ্ত ও সংরক্ষিত হয়েছে।"
              else -> "সভার অবস্থা হালনাগাদ হয়েছে।"
            }
        }
        .onFailure { _statusMessage.value = "অবস্থা পরিবর্তন করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}" }
    }
  }

  fun deleteMeeting(meetingId: Long) {
    viewModelScope.launch {
      _isBusy.value = true
      if (_selectedMeetingId.value == meetingId) _selectedMeetingId.value = null
      if (_activeRoomMeetingId.value == meetingId) _activeRoomMeetingId.value = null
      val result = repository.deleteMeeting(meetingId)
      _isBusy.value = false
      result
        .onSuccess { _statusMessage.value = "সভা মুছে ফেলা হয়েছে।" }
        .onFailure { _statusMessage.value = "মুছে ফেলা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}" }
    }
  }

  fun addMinute(meetingId: Long, authorName: String, content: String, kind: String, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.addMeetingMinute(meetingId, authorName, content, kind)
      _isBusy.value = false
      result
        .onSuccess {
          _statusMessage.value = "কার্যবিবরণী যুক্ত হয়েছে।"
          onSuccess()
        }
        .onFailure {
          _statusMessage.value = "নোট সংরক্ষণ করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}"
        }
    }
  }

  // --- Zoom-Style Meeting Room Controls ---

  fun addMembersToRoom(meetingId: Long, members: List<Member>, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val result = repository.addMembersToMeeting(meetingId, members)
      _isBusy.value = false
      result
        .onSuccess { addedCount ->
          _statusMessage.value =
            if (addedCount > 0) {
              "$addedCount জন সদস্যকে মিটিং রুমে যুক্ত করা হয়েছে।"
            } else {
              "নির্বাচিত সদস্যরা ইতিমধ্যেই রুমে যুক্ত আছেন।"
            }
          onSuccess()
        }
        .onFailure {
          _statusMessage.value = "সদস্য যোগ করা যায়নি: ${it.localizedMessage ?: "ত্রুটি"}"
        }
    }
  }

  fun removeParticipantFromRoom(meetingId: Long, participant: MeetingParticipant) {
    viewModelScope.launch {
      val result = repository.removeParticipantFromMeeting(meetingId, participant)
      result
        .onSuccess { _statusMessage.value = "${participant.displayName} কে রুম থেকে সরানো হয়েছে।" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "সরানো যায়নি।" }
    }
  }

  fun toggleParticipantMute(participant: MeetingParticipant) {
    viewModelScope.launch {
      repository.toggleParticipantMute(participant)
        .onFailure { _statusMessage.value = it.localizedMessage ?: "মাইক পরিবর্তন করা যায়নি।" }
    }
  }

  fun toggleParticipantVideo(participant: MeetingParticipant) {
    viewModelScope.launch {
      repository.toggleParticipantVideo(participant)
        .onFailure { _statusMessage.value = it.localizedMessage ?: "ভিডিও পরিবর্তন করা যায়নি।" }
    }
  }

  fun toggleParticipantHand(participant: MeetingParticipant) {
    viewModelScope.launch {
      repository.toggleParticipantHand(participant)
        .onFailure { _statusMessage.value = it.localizedMessage ?: "হাত তোলা পরিবর্তন করা যায়নি।" }
    }
  }

  fun pinParticipant(meetingId: Long, participantId: Long, pin: Boolean) {
    viewModelScope.launch {
      repository.pinParticipant(meetingId, participantId, pin)
        .onFailure { _statusMessage.value = it.localizedMessage ?: "স্পটলাইট পরিবর্তন করা যায়নি।" }
    }
  }

  fun muteAllParticipants(meetingId: Long, mute: Boolean) {
    viewModelScope.launch {
      repository.muteAllParticipants(meetingId, mute)
        .onSuccess {
          _statusMessage.value =
            if (mute) "সকল অংশগ্রহণকারীর মাইক মিউট করা হয়েছে।" else "সকলের মাইক আনমিউট করা হয়েছে।"
        }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "ত্রুটি হয়েছে।" }
    }
  }

  fun lowerAllHands(meetingId: Long) {
    viewModelScope.launch {
      repository.lowerAllHands(meetingId)
        .onSuccess { _statusMessage.value = "সবার হাত নামানো হয়েছে।" }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "ত্রুটি হয়েছে।" }
    }
  }

  private companion object {
    const val TAG = "FoundationVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
