package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import com.example.ui.UiState
import com.example.ui.components.ChartJewelPalette
import com.example.ui.components.MemberProfileDialog
import com.example.util.MemberSearchHelper
import com.example.util.MembersImageExportDialog

@Composable
fun MembersScreen(
  membersState: UiState<List<Member>>,
  isAdmin: Boolean,
  onOpenRegistration: (Member?) -> Unit,
  onDeleteMember: (Long) -> Unit,
  onUpdateMemberPhoto: (Member, String) -> Unit = { _, _ -> },
  onRequestAdminUnlock: () -> Unit = {},
) {
  var searchQuery by remember { mutableStateOf("") }
  var showSuggestionsPopup by remember { mutableStateOf(false) }
  var selectedMemberId by remember { mutableStateOf<Long?>(null) }
  var pendingDelete by remember { mutableStateOf<Member?>(null) }
  var showImageExportDialog by remember { mutableStateOf(false) }

  val members = (membersState as? UiState.Success)?.data.orEmpty()
  val selectedMemberDetail =
    remember(members, selectedMemberId) { members.firstOrNull { it.id == selectedMemberId } }

  val filtered =
    remember(members, searchQuery) {
      MemberSearchHelper.filterAndRankMembers(members, searchQuery)
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
      // Compact Search & Picture Export Bar
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = {
            searchQuery = it
            showSuggestionsPopup = it.isNotBlank()
          },
          modifier = Modifier.fillMaxWidth().testTag("member_search_input"),
          placeholder = { Text("নাম, আইডি (যেমন 12), পিতা বা ইংরেজিতে খুঁজুন") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = {
                  searchQuery = ""
                  showSuggestionsPopup = false
                },
                modifier = Modifier.testTag("clear_member_search_btn"),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "সার্চ মুছুন")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
        )

        AnimatedVisibility(visible = showSuggestionsPopup && searchQuery.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("member_suggestion_popup"),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "সাজেশন (${filtered.size} জন)",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
                TextButton(
                  onClick = { showSuggestionsPopup = false },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                  Text("বন্ধ", style = MaterialTheme.typography.labelSmall)
                }
              }
              HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
              if (filtered.isEmpty()) {
                Text(
                  text = "কোনো সদস্য মেলেনি। নাম, পিতা বা ইংরেজিতে লিখে চেষ্টা করুন।",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(8.dp),
                )
              } else {
                LazyColumn(
                  modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  items(filtered, key = { "member_suggest_${it.id}" }) { member ->
                    Surface(
                      onClick = {
                        selectedMemberId = member.id
                        showSuggestionsPopup = false
                      },
                      shape = RoundedCornerShape(10.dp),
                      color = MaterialTheme.colorScheme.surface,
                      modifier = Modifier.fillMaxWidth().testTag("member_suggest_${member.memberCode}"),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            Surface(
                              shape = RoundedCornerShape(6.dp),
                              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            ) {
                              Text(
                                text = member.memberCode,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                              )
                            }
                            Text(
                              text = member.fullName,
                              style = MaterialTheme.typography.bodyMedium,
                              fontWeight = FontWeight.SemiBold,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                          val sub =
                            listOfNotNull(
                              FoundationLabels.compactRoleLabel(member.role),
                              member.fatherName.takeIf { it.isNotBlank() }?.let { "পিতা: $it" },
                              member.houseName.takeIf { it.isNotBlank() },
                            ).joinToString(" • ")
                          Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = { showImageExportDialog = true },
            enabled = filtered.isNotEmpty(),
            modifier =
              Modifier.weight(1f).height(48.dp).testTag("export_members_image_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
          ) {
            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = "পিকচার এক্সপোর্ট (${filtered.size} জন)",
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          if (isAdmin) {
            Button(
              onClick = { onOpenRegistration(null) },
              modifier = Modifier.height(48.dp).testTag("add_member_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("নতুন সদস্য")
            }
          }
        }
      }

      when (membersState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          EmptyStateCard(
            icon = Icons.Filled.Groups,
            title = "তথ্য লোড করতে সমস্যা হয়েছে",
            subtitle = membersState.message,
          )
        }
        is UiState.Success -> {
          if (filtered.isEmpty()) {
            EmptyStateCard(
              icon = Icons.Filled.Groups,
              title = if (members.isEmpty()) "কোনো সদস্য যুক্ত নেই" else "মিলে যাওয়া কোনো সদস্য নেই",
              subtitle =
                if (members.isEmpty()) {
                  if (isAdmin) {
                    "সদস্যদের তালিকা সংরক্ষণ করতে 'নতুন সদস্য' বাটনে ট্যাপ করুন।"
                  } else {
                    "এখনো কোনো সদস্য তালিকা যুক্ত হয়নি।"
                  }
                } else {
                  "অন্য নাম, পদবি, পিতা বা বাড়ির নাম দিয়ে চেষ্টা করুন।"
                },
              actionLabel = if (members.isEmpty() && isAdmin) "প্রথম সদস্য নিবন্ধন করুন" else null,
              onAction =
                if (members.isEmpty() && isAdmin) {
                  { onOpenRegistration(null) }
                } else {
                  null
                },
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              itemsIndexed(filtered, key = { _, m -> m.id }) { index, member ->
                CompactMemberCard(
                  index = index,
                  member = member,
                  accentColor = ChartJewelPalette[index % ChartJewelPalette.size],
                  isAdmin = isAdmin,
                  onClick = { selectedMemberId = member.id },
                  onEdit = { onOpenRegistration(member) },
                  onDelete = { pendingDelete = member },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showImageExportDialog) {
    MembersImageExportDialog(
      members = filtered,
      onDismiss = { showImageExportDialog = false },
    )
  }

  selectedMemberDetail?.let { detailMember ->
    MemberProfileDialog(
      member = detailMember,
      isAdmin = isAdmin,
      onDismiss = { selectedMemberId = null },
      onEdit = {
        selectedMemberId = null
        onOpenRegistration(detailMember)
      },
      onUpdatePhoto = { newPhotoPath -> onUpdateMemberPhoto(detailMember, newPhotoPath) },
      onRequestAdminUnlock = onRequestAdminUnlock,
    )
  }

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text("সদস্য মুছে ফেলবেন?") },
      text = { Text("${target.fullName} (${target.memberCode}) এর রেকর্ড স্থায়ীভাবে মুছে যাবে।") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteMember(target.id)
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
private fun CompactMemberCard(
  index: Int,
  member: Member,
  accentColor: Color,
  isAdmin: Boolean,
  onClick: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val roleLabel = FoundationLabels.compactRoleLabel(member.role)
  val lineageText =
    listOfNotNull(
      member.fatherName.trim().takeIf { it.isNotEmpty() }?.let { "পিতা: $it" },
      member.houseName.trim().takeIf { it.isNotEmpty() }?.let { "বাড়ি: $it" },
    ).joinToString(" • ").ifBlank { "পিতা ও বাড়ির নাম সংরক্ষিত নেই" }

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .testTag("member_card_${member.memberCode}"),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.32f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .height(IntrinsicSize.Min)
          .background(accentColor.copy(alpha = 0.08f)),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Left vibrant jewel bar
      Box(
        modifier = Modifier.width(5.dp).fillMaxHeight().background(accentColor)
      )

      // Colorful serial number badge
      Box(
        modifier =
          Modifier.padding(start = 10.dp)
            .size(28.dp)
            .clip(CircleShape)
            .background(accentColor),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "${index + 1}",
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold,
        )
      }

      // Concise 2-line content: Name + Role badge, Father + House
      Column(
        modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = member.fullName,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = accentColor.copy(alpha = 0.16f),
            border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.35f)),
          ) {
            Text(
              text = roleLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = accentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }

        Text(
          text = lineageText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (isAdmin) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = onEdit,
            modifier = Modifier.size(48.dp).testTag("edit_member_${member.memberCode}"),
          ) {
            Icon(
              Icons.Filled.Edit,
              contentDescription = "সম্পাদনা করুন",
              tint = accentColor,
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp).testTag("delete_member_${member.memberCode}"),
          ) {
            Icon(
              Icons.Filled.DeleteOutline,
              contentDescription = "মুছে ফেলুন",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
) {
  Box(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors =
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(44.dp),
        )
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
          Spacer(Modifier.height(4.dp))
          Button(onClick = onAction, shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(actionLabel)
          }
        }
      }
    }
  }
}
