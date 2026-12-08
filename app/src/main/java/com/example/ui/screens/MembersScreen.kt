package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberProfileDialog
import com.example.ui.components.countryFlagEmoji

@Composable
fun MembersScreen(
  membersState: UiState<List<Member>>,
  isAdmin: Boolean,
  onOpenRegistration: (Member?) -> Unit,
  onDeleteMember: (Long) -> Unit,
  onUpdateMemberPhoto: (Member, String) -> Unit = { _, _ -> },
  onExportMembersPdf: () -> Unit = {},
  onRequestAdminUnlock: () -> Unit = {},
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCountry by remember { mutableStateOf("all") }
  var selectedMemberId by remember { mutableStateOf<Long?>(null) }
  var pendingDelete by remember { mutableStateOf<Member?>(null) }

  val members = (membersState as? UiState.Success)?.data.orEmpty()
  val selectedMemberDetail = remember(members, selectedMemberId) {
    members.firstOrNull { it.id == selectedMemberId }
  }

  val countryOptions =
    remember(members) {
      val counts = members.groupBy { it.country.trim().ifEmpty { "অন্যান্য" } }.mapValues { it.value.size }
      listOf("all" to "সকল (${members.size})") +
        counts.entries
          .sortedByDescending { it.value }
          .map { (country, count) -> country to "${countryFlagEmoji(country)} $country ($count)" }
    }

  val filtered =
    remember(members, searchQuery, selectedCountry) {
      members.filter { m ->
        val countryName = m.country.trim().ifEmpty { "অন্যান্য" }
        val matchesCountry = selectedCountry == "all" || countryName == selectedCountry
        val q = searchQuery.trim().lowercase()
        val matchesSearch =
          q.isEmpty() ||
            m.fullName.lowercase().contains(q) ||
            m.memberCode.lowercase().contains(q) ||
            m.fatherName.lowercase().contains(q) ||
            m.houseName.lowercase().contains(q) ||
            m.role.lowercase().contains(q) ||
            m.country.lowercase().contains(q) ||
            m.city.lowercase().contains(q) ||
            m.phone.lowercase().contains(q) ||
            m.villageArea.lowercase().contains(q) ||
            m.bloodGroup.lowercase().contains(q)
        matchesCountry && matchesSearch
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {

      // Search, Country Chips & PDF Export Bar
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          modifier = Modifier.fillMaxWidth().testTag("member_search_input"),
          placeholder = { Text("নাম, আইডি (MEM-001) বা এলাকা দিয়ে খুঁজুন") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(
                onClick = { searchQuery = "" },
                modifier = Modifier.testTag("clear_member_search_btn"),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "সার্চ মুছুন")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
        )

        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(countryOptions.size, key = { countryOptions[it].first }) { idx ->
            val (key, label) = countryOptions[idx]
            FilterChip(
              selected = selectedCountry == key,
              onClick = { selectedCountry = key },
              label = { Text(label) },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onExportMembersPdf,
            modifier =
              Modifier.weight(1f).height(48.dp).testTag("export_members_pdf_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
          ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = "সদস্য তালিকা PDF এক্সপোর্ট",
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
                    "প্রবাসী ও দেশীয় ফাউন্ডেশন সদস্যদের তালিকা সংরক্ষণ করতে 'নতুন সদস্য' বাটনে ট্যাপ করুন।"
                  } else {
                    "এখনো কোনো সদস্য তালিকা যুক্ত হয়নি।"
                  }
                } else {
                  "অন্য নাম, আইডি, দেশ বা ফিল্টার দিয়ে আবার চেষ্টা করুন।"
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
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              itemsIndexed(filtered, key = { _, m -> m.id }) { index, member ->
                MemberCard(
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
private fun MemberCard(
  member: Member,
  accentColor: Color,
  isAdmin: Boolean,
  onClick: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .testTag("member_card_${member.memberCode}"),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
  ) {
    Row(modifier = Modifier.fillMaxWidth()) {
      // Left colorful accent strip
      Box(
        modifier =
          Modifier.width(6.dp)
            .height(148.dp)
            .background(accentColor)
      )

      Column(
        modifier = Modifier.weight(1f).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            Box {
              MemberAvatar(
                photoUri = member.photoUri,
                fullName = member.fullName,
                memberCode = member.memberCode,
                size = 52.dp,
                shape = RoundedCornerShape(14.dp),
                borderColor = accentColor.copy(alpha = 0.55f),
                borderWidth = 1.5.dp,
              )
              Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp,
                modifier =
                  Modifier.align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 4.dp)
                    .size(22.dp)
                    .border(1.dp, Color(0xFFE2E8F0), CircleShape),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(text = countryFlagEmoji(member.country), fontSize = 12.sp)
                }
              }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(7.dp),
                  color = accentColor.copy(alpha = 0.16f),
                ) {
                  Text(
                    text = member.memberCode,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                  )
                }
                if (member.bloodGroup.isNotBlank()) {
                  Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = Color(0xFFFFE4E6),
                  ) {
                    Text(
                      text = member.bloodGroup,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = Color(0xFFBE123C),
                      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                  }
                }
              }
              Text(
                text = member.fullName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = FoundationLabels.memberRoleLabel(member.role),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (member.fatherName.isNotBlank() || member.houseName.isNotBlank()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              Icons.Filled.Home,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(15.dp),
            )
            val lineage =
              listOfNotNull(
                member.fatherName.takeIf { it.isNotBlank() }?.let { "পিতা: $it" },
                member.houseName.takeIf { it.isNotBlank() },
              ).joinToString(" • ")
            Text(
              text = lineage,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              Icons.Filled.Public,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(15.dp),
            )
            val locationLabel =
              if (member.city.isNotBlank()) "${member.country} (${member.city})" else member.country
            Text(locationLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
          }
          if (member.villageArea.isNotBlank()) {
            Row(
              modifier = Modifier.weight(1f),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = Color(0xFF059669),
                modifier = Modifier.size(15.dp),
              )
              Text(
                member.villageArea,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (member.phone.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                Icons.Filled.Phone,
                contentDescription = null,
                tint = Color(0xFF2563EB),
                modifier = Modifier.size(15.dp),
              )
              Text(
                member.phone,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            Spacer(Modifier.width(1.dp))
          }

          if (isAdmin) {
            Row {
              IconButton(
                onClick = onEdit,
                modifier = Modifier.size(48.dp).testTag("edit_member_${member.memberCode}"),
              ) {
                Icon(Icons.Filled.Edit, contentDescription = "সম্পাদনা করুন")
              }
              IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp).testTag("delete_member_${member.memberCode}"),
              ) {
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
