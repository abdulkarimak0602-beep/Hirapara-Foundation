package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.FoundationLabels
import com.example.data.model.Meeting
import com.example.data.model.MeetingMinute
import com.example.ui.UiState

@Composable
fun MeetingsScreen(
  meetingsState: UiState<List<Meeting>>,
  minutesState: UiState<List<MeetingMinute>>,
  selectedMeetingId: Long?,
  isAdmin: Boolean,
  isBusy: Boolean,
  onSelectMeeting: (Long?) -> Unit,
  onEnterMeetingRoom: (Long) -> Unit,
  onAddMeeting: (Meeting, (Long) -> Unit) -> Unit,
  onUpdateMeetingStatus: (Long, String, Long) -> Unit,
  onDeleteMeeting: (Long) -> Unit,
  onAddMinute: (Long, String, String, String, () -> Unit) -> Unit,
) {
  var showCreateSheet by remember { mutableStateOf(false) }
  var pendingDelete by remember { mutableStateOf<Meeting?>(null) }

  val meetings = (meetingsState as? UiState.Success)?.data.orEmpty()
  val activeMeeting = meetings.firstOrNull { it.id == selectedMeetingId }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("সমন্বয় সভা ও মিটিং রুম", style = MaterialTheme.typography.titleLarge)
          Text(
            text =
              if (isAdmin) {
                "মিটিং রুমে প্রবেশ করুন, সদস্য এড করুন ও সিদ্ধান্ত নথিভুক্ত করুন"
              } else {
                "চলমান মিটিং রুম, সময়সূচি ও গৃহীত সিদ্ধান্তসমূহ দেখুন"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (isAdmin) {
          Spacer(Modifier.width(8.dp))
          Button(
            onClick = { showCreateSheet = true },
            modifier = Modifier.testTag("add_meeting_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("নতুন সভা")
          }
        }
      }

      when (meetingsState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          EmptyStateCard(
            icon = Icons.Filled.VideoCall,
            title = "সভার তথ্য লোড করা যায়নি",
            subtitle = meetingsState.message,
          )
        }
        is UiState.Success -> {
          if (meetings.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Filled.VideoCall,
              title = "কোনো সভা নির্ধারিত নেই",
              subtitle =
                if (isAdmin) {
                  "প্রবাসী ও দেশীয় সদস্যদের সমন্বয় সভার জন্য নতুন মিটিং রুম তৈরি করুন।"
                } else {
                  "এখনো কোনো সভার সময়সূচি যুক্ত করা হয়নি।"
                },
              actionLabel = if (isAdmin) "প্রথম সভা তৈরি করুন" else null,
              onAction = if (isAdmin) { { showCreateSheet = true } } else null,
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(meetings, key = { it.id }) { meeting ->
                MeetingCard(
                  meeting = meeting,
                  isAdmin = isAdmin,
                  isBusy = isBusy,
                  onEnterRoom = { onEnterMeetingRoom(meeting.id) },
                  onOpenMinutes = { onSelectMeeting(meeting.id) },
                  onStart = {
                    onUpdateMeetingStatus(meeting.id, "live", meeting.attendeeCount.coerceAtLeast(1L))
                  },
                  onEnd = { onUpdateMeetingStatus(meeting.id, "ended", meeting.attendeeCount) },
                  onDelete = { pendingDelete = meeting },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showCreateSheet && isAdmin) {
    CreateMeetingSheet(
      isBusy = isBusy,
      suggestedRoom = "HP-ROOM-${(meetings.size + 1).toString().padStart(2, '0')}",
      onDismiss = { showCreateSheet = false },
      onSubmit = { meeting ->
        onAddMeeting(meeting) { newId ->
          showCreateSheet = false
          onEnterMeetingRoom(newId)
        }
      },
    )
  }

  if (activeMeeting != null) {
    MeetingMinutesSheet(
      meeting = activeMeeting,
      minutesState = minutesState,
      isAdmin = isAdmin,
      isBusy = isBusy,
      onDismiss = { onSelectMeeting(null) },
      onAddMinute = { content, kind, clear ->
        onAddMinute(activeMeeting.id, "এডমিন", content, kind, clear)
      },
    )
  }

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text("সভা মুছে ফেলবেন?") },
      text = { Text("${target.title} এবং এর সময়সূচি মুছে যাবে।") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteMeeting(target.id)
            pendingDelete = null
          }
        ) {
          Text("মুছে ফেলুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) { Text("বাতিল") }
      },
    )
  }
}

@Composable
private fun MeetingCard(
  meeting: Meeting,
  isAdmin: Boolean,
  isBusy: Boolean,
  onEnterRoom: () -> Unit,
  onOpenMinutes: () -> Unit,
  onStart: () -> Unit,
  onEnd: () -> Unit,
  onDelete: () -> Unit,
) {
  val isLive = meeting.status == "live"
  val isEnded = meeting.status == "ended"
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onEnterRoom)
        .testTag("meeting_card_${meeting.roomCode}"),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = meeting.title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = RoundedCornerShape(50),
          color =
            when {
              isLive -> MaterialTheme.colorScheme.errorContainer
              isEnded -> MaterialTheme.colorScheme.surfaceVariant
              else -> MaterialTheme.colorScheme.primaryContainer
            },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            if (isLive) {
              Box(
                modifier =
                  Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.error)
              )
            }
            Text(
              text = FoundationLabels.meetingStatusLabel(meeting.status),
              style = MaterialTheme.typography.labelSmall,
              color =
                if (isLive) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Text(
        text = "${meeting.meetingDate} • ${meeting.meetingTime} • ${meeting.platform} (${meeting.roomCode})",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (meeting.agenda.isNotBlank()) {
        Text(text = meeting.agenda, style = MaterialTheme.typography.bodySmall)
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          Icons.Filled.Groups,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "সঞ্চালক: এডমিন • ${meeting.attendeeCount} জন যুক্ত",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onEnterRoom,
          modifier = Modifier.weight(1f).height(44.dp).testTag("enter_room_${meeting.roomCode}"),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Filled.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (isLive) "মিটিং রুমে যোগ দিন" else "মিটিং রুম খুলুন",
            style = MaterialTheme.typography.labelLarge,
          )
        }

        OutlinedButton(
          onClick = onOpenMinutes,
          modifier = Modifier.height(44.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.AutoMirrored.Filled.Notes, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("বিবরণী", style = MaterialTheme.typography.labelMedium)
        }
      }

      if (isAdmin) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (meeting.status == "scheduled") {
              FilledTonalButton(
                onClick = onStart,
                enabled = !isBusy,
                modifier = Modifier.height(38.dp),
              ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("শুরু করুন", style = MaterialTheme.typography.labelMedium)
              }
            } else if (isLive) {
              FilledTonalButton(
                onClick = onEnd,
                enabled = !isBusy,
                modifier = Modifier.height(38.dp),
              ) {
                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("সমাপ্ত করুন", style = MaterialTheme.typography.labelMedium)
              }
            }
          }

          IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "মুছে ফেলুন",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateMeetingSheet(
  isBusy: Boolean,
  suggestedRoom: String,
  onDismiss: () -> Unit,
  onSubmit: (Meeting) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var agenda by remember { mutableStateOf("") }
  var meetingDate by remember { mutableStateOf("আগামী শুক্রবার") }
  var meetingTime by remember { mutableStateOf("রাত ৯:০০ (BST)") }
  var platform by remember { mutableStateOf("ফাউন্ডেশন লাইভ রুম") }
  var roomCode by remember { mutableStateOf(suggestedRoom) }
  var attendeesText by remember { mutableStateOf("10") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("নতুন সমন্বয় সভা নির্ধারণ", style = MaterialTheme.typography.headlineSmall)

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("সভার শিরোনাম *") },
        modifier = Modifier.fillMaxWidth().testTag("meeting_title_input"),
        singleLine = true,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = meetingDate,
          onValueChange = { meetingDate = it },
          label = { Text("তারিখ *") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = meetingTime,
          onValueChange = { meetingTime = it },
          label = { Text("সময় *") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = platform,
          onValueChange = { platform = it },
          label = { Text("মাধ্যম / স্থান *") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = roomCode,
          onValueChange = { roomCode = it },
          label = { Text("রুম কোড *") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }

      OutlinedTextField(
        value = attendeesText,
        onValueChange = { attendeesText = it.filter(Char::isDigit) },
        label = { Text("প্রত্যাশিত উপস্থিতি") },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
      )

      OutlinedTextField(
        value = agenda,
        onValueChange = { agenda = it },
        label = { Text("আলোচ্য বিষয় (Agenda)") },
        modifier = Modifier.fillMaxWidth(),
        maxLines = 3,
      )

      if (errorMsg != null) {
        Text(
          text = errorMsg.orEmpty(),
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("বাতিল")
        }
        Button(
          onClick = {
            if (title.trim().length < 2 || meetingDate.trim().isEmpty() || roomCode.trim().isEmpty()) {
              errorMsg = "অনুগ্রহ করে সভার শিরোনাম, তারিখ ও রুম কোড লিখুন।"
              return@Button
            }
            onSubmit(
              Meeting(
                title = title.trim(),
                agenda = agenda.trim(),
                meetingDate = meetingDate.trim(),
                meetingTime = meetingTime.trim().ifEmpty { "রাত ৯:০০" },
                platform = platform.trim().ifEmpty { "ফাউন্ডেশন লাইভ রুম" },
                roomCode = roomCode.trim(),
                status = "scheduled",
                attendeeCount = attendeesText.toLongOrNull() ?: 0L,
              )
            )
          },
          enabled = !isBusy,
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_meeting_button"),
        ) {
          Text("সভা তৈরি করুন")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MeetingMinutesSheet(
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
      Text(text = meeting.title, style = MaterialTheme.typography.titleLarge)
      Text(
        text = "কার্যবিবরণী ও সিদ্ধান্তসমূহ • ${meeting.roomCode}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      HorizontalDivider()

      Box(modifier = Modifier.fillMaxWidth().height(220.dp)) {
        when (minutesState) {
          is UiState.Loading -> {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
          }
          is UiState.Error -> {
            Text(
              text = minutesState.message,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.align(Alignment.Center),
            )
          }
          is UiState.Success -> {
            val minutes = minutesState.data
            if (minutes.isEmpty()) {
              Text(
                text = "এখনও কোনো আলোচ্য নোট বা সিদ্ধান্ত যুক্ত হয়নি।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center),
              )
            } else {
              LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(minutes, key = { it.id }) { note ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
          modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            placeholder = { Text("এডমিন হিসেবে নোট লিখুন...") },
            modifier = Modifier.weight(1f).testTag("meeting_minute_input"),
            maxLines = 2,
          )
          IconButton(
            onClick = {
              if (content.trim().isNotEmpty()) {
                onAddMinute(content.trim(), kind) { content = "" }
              }
            },
            enabled = !isBusy && content.trim().isNotEmpty(),
            modifier = Modifier.size(48.dp).testTag("send_minute_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "কার্যবিবরণী যুক্ত করুন",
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
