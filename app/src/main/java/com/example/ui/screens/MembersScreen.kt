package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import com.example.ui.UiState
import com.example.ui.components.DonationReceiptPreviewDialog
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberPhotoStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MembersScreen(
  membersState: UiState<List<Member>>,
  donationsState: UiState<List<Donation>>,
  isAdmin: Boolean,
  isBusy: Boolean,
  onOpenRegistration: (Member?) -> Unit,
  onDeleteMember: (Long) -> Unit,
  onAddMemberDonation: (Donation, () -> Unit) -> Unit,
  onUpdateMemberPhoto: (Member, String) -> Unit = { _, _ -> },
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCountry by remember { mutableStateOf("all") }
  var selectedMemberId by remember { mutableStateOf<Long?>(null) }
  var pendingDelete by remember { mutableStateOf<Member?>(null) }
  var addDonationForMember by remember { mutableStateOf<Member?>(null) }
  var shareReceiptPair by remember { mutableStateOf<Pair<Donation, Member>?>(null) }

  val members = (membersState as? UiState.Success)?.data.orEmpty()
  val allDonations = (donationsState as? UiState.Success)?.data.orEmpty()
  val selectedMemberDetail = remember(members, selectedMemberId) {
    members.firstOrNull { it.id == selectedMemberId }
  }

  val countryOptions =
    remember(members) {
      val counts = members.groupBy { it.country.trim().ifEmpty { "অন্যান্য" } }.mapValues { it.value.size }
      listOf("all" to "সকল (${members.size})") +
        counts.entries
          .sortedByDescending { it.value }
          .map { (country, count) -> country to "$country ($count)" }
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
            m.villageArea.lowercase().contains(q)
        matchesCountry && matchesSearch
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {

      // Search & Filter Bar
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          modifier = Modifier.fillMaxWidth().testTag("member_search_input"),
          placeholder = { Text("নাম বা সদস্য আইডি (যেমন: MEM-001) দিয়ে খুঁজুন") },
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

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(countryOptions, key = { it.first }) { (key, label) ->
              FilterChip(
                selected = selectedCountry == key,
                onClick = { selectedCountry = key },
                label = { Text(label) },
              )
            }
          }

          if (isAdmin) {
            Spacer(Modifier.width(8.dp))
            Button(
              onClick = { onOpenRegistration(null) },
              modifier = Modifier.testTag("add_member_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("যোগ করুন")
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
                    "প্রবাসী ও দেশীয় ফাউন্ডেশন সদস্যদের তালিকা সংরক্ষণ করতে 'যোগ করুন' বাটনে ট্যাপ করুন।"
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
              items(filtered, key = { it.id }) { member ->
                MemberCard(
                  member = member,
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
    val memberDonations =
      remember(allDonations, detailMember.memberCode, detailMember.fullName) {
        allDonations.filter { d ->
          (d.memberCode.isNotBlank() && d.memberCode.equals(detailMember.memberCode, ignoreCase = true)) ||
            (d.memberCode.isBlank() && d.donorName.equals(detailMember.fullName, ignoreCase = true))
        }
      }
    MemberDetailSheet(
      member = detailMember,
      memberDonations = memberDonations,
      isAdmin = isAdmin,
      onDismiss = { selectedMemberId = null },
      onEdit = {
        selectedMemberId = null
        onOpenRegistration(detailMember)
      },
      onAddDonation = { addDonationForMember = detailMember },
      onUpdatePhoto = { newPhotoPath -> onUpdateMemberPhoto(detailMember, newPhotoPath) },
      onShareReceipt = { donation -> shareReceiptPair = donation to detailMember },
    )
  }

  shareReceiptPair?.let { (donation, member) ->
    DonationReceiptPreviewDialog(
      donation = donation,
      member = member,
      onDismiss = { shareReceiptPair = null },
    )
  }

  addDonationForMember?.let { targetMember ->
    if (isAdmin) {
      AddMemberDonationDialog(
        member = targetMember,
        suggestedReceipt = "RCP-${(allDonations.size + 1).toString().padStart(3, '0')}",
        isBusy = isBusy,
        onDismiss = { addDonationForMember = null },
        onSubmit = { donation ->
          onAddMemberDonation(donation) { addDonationForMember = null }
        },
      )
    }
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
  isAdmin: Boolean,
  onClick: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("member_card_${member.memberCode}"),
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
          MemberAvatar(
            photoUri = member.photoUri,
            fullName = member.fullName,
            memberCode = member.memberCode,
            size = 46.dp,
          )
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Text(
                  text = member.memberCode,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text = member.fullName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        if (member.totalDonationBdt > 0L) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = FoundationLabels.formatBdt(member.totalDonationBdt),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Text(
        text = FoundationLabels.memberRoleLabel(member.role),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )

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
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(
            Icons.Filled.Public,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
          )
          val locationLabel =
            if (member.city.isNotBlank()) "${member.country} (${member.city})" else member.country
          Text(locationLabel, style = MaterialTheme.typography.bodySmall)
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
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(16.dp),
            )
            Text(member.villageArea, style = MaterialTheme.typography.bodySmall)
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (member.phone.isNotBlank()) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
              Icons.Filled.Phone,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberDetailSheet(
  member: Member,
  memberDonations: List<Donation>,
  isAdmin: Boolean,
  onDismiss: () -> Unit,
  onEdit: () -> Unit,
  onAddDonation: () -> Unit,
  onUpdatePhoto: (String) -> Unit,
  onShareReceipt: (Donation) -> Unit,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val historyTotal = memberDonations.sumOf { it.amountBdt }.coerceAtLeast(member.totalDonationBdt)

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        coroutineScope.launch {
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

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Profile Photo + Identity Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        MemberAvatar(
          photoUri = member.photoUri,
          fullName = member.fullName,
          memberCode = member.memberCode,
          size = 76.dp,
          modifier = Modifier.testTag("profile_detail_avatar"),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = member.memberCode,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = FoundationLabels.memberStatusLabel(member.status),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          Text(
            text = member.fullName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = FoundationLabels.memberRoleLabel(member.role),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      if (isAdmin) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier.weight(1f).height(44.dp).testTag("profile_add_photo_btn"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (member.photoUri.isBlank()) "প্রোফাইল ছবি যোগ করুন" else "ছবি পরিবর্তন করুন")
          }
          if (member.photoUri.isNotBlank()) {
            OutlinedButton(
              onClick = { onUpdatePhoto("") },
              modifier = Modifier.height(44.dp).testTag("profile_remove_photo_btn"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                Icons.Filled.DeleteOutline,
                contentDescription = "ছবি সরান",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(17.dp),
              )
            }
          }
        }
      }

      HorizontalDivider()

      DetailRow("পিতার নাম", member.fatherName.ifBlank { "উল্লেখ নেই" })
      DetailRow("বাড়ির নাম", member.houseName.ifBlank { "উল্লেখ নেই" })
      DetailRow("প্রবাসী দেশ", member.country.ifBlank { "উল্লেখ নেই" })
      DetailRow("শহর / কর্মস্থল", member.city.ifBlank { "উল্লেখ নেই" })
      DetailRow("গ্রাম / পাড়া", member.villageArea.ifBlank { "উল্লেখ নেই" })
      DetailRow("ফোন / হোয়াটসঅ্যাপ", member.phone.ifBlank { "উল্লেখ নেই" })
      if (member.email.isNotBlank()) DetailRow("ইমেইল", member.email)
      DetailRow("মোট অনুদান", FoundationLabels.formatBdt(historyTotal))
      if (member.monthlyFeeBdt > 0L) {
        DetailRow("নির্ধারিত মাসিক চাঁদা", FoundationLabels.formatBdt(member.monthlyFeeBdt))
      }
      if (member.notes.isNotBlank()) DetailRow("মন্তব্য", member.notes)

      if (member.phone.isNotBlank()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = {
              val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone.trim()}"))
              runCatching { context.startActivity(dialIntent) }
            },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("কল করুন")
          }
          OutlinedButton(
            onClick = {
              val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
              clipboard.setPrimaryClip(ClipData.newPlainText("phone", member.phone.trim()))
              Toast.makeText(context, "নম্বর কপি করা হয়েছে", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("কপি করুন")
          }
        }
      }

      HorizontalDivider()

      // Member Donation History Section
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AccountBalanceWallet,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "অনুদানের ইতিহাস (${memberDonations.size} টি)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }

        if (isAdmin) {
          FilledTonalButton(
            onClick = onAddDonation,
            modifier = Modifier.height(40.dp).testTag("member_profile_add_donation_btn"),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("অনুদান যোগ", style = MaterialTheme.typography.labelMedium)
          }
        }
      }

      if (memberDonations.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text =
              if (isAdmin) {
                "এই সদস্যের কোনো অনুদান রসিদ এখনো এন্ট্রি করা হয়নি। 'অনুদান যোগ' বাটনে ট্যাপ করে এন্ট্রি করুন।"
              } else {
                "এই সদস্যের কোনো অনুদান রসিদ এখনো নথিভুক্ত হয়নি।"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          memberDonations.forEach { d ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = "${d.receiptNo} • ${FoundationLabels.donationCategoryLabel(d.category)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                  Text(
                    text = "${d.dateLabel} • ${d.paymentMethod} • ${FoundationLabels.donationStatusLabel(d.status)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (d.notes.isNotBlank()) {
                    Text(
                      text = d.notes,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Spacer(Modifier.width(8.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = FoundationLabels.formatBdt(d.amountBdt),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  IconButton(
                    onClick = { onShareReceipt(d) },
                    modifier = Modifier.size(40.dp).testTag("member_share_receipt_${d.receiptNo}"),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.Share,
                      contentDescription = "অনুদান রসিদ শেয়ার করুন",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (isAdmin) {
        Spacer(Modifier.height(4.dp))
        Button(
          onClick = onEdit,
          modifier = Modifier.fillMaxWidth().height(48.dp),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("সদস্যের তথ্য সম্পাদনা করুন")
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMemberDonationDialog(
  member: Member,
  suggestedReceipt: String,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (Donation) -> Unit,
) {
  val todayLabel = remember {
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
  }
  var amountText by remember { mutableStateOf("") }
  var receiptNo by remember { mutableStateOf(suggestedReceipt) }
  var dateLabel by remember { mutableStateOf(todayLabel) }
  var category by remember { mutableStateOf("monthly_subscription") }
  var paymentMethod by remember { mutableStateOf("bKash") }
  var notes by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${member.fullName} — অনুদান এন্ট্রি") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "সদস্য আইডি: ${member.memberCode}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        OutlinedTextField(
          value = amountText,
          onValueChange = {
            amountText = it.filter(Char::isDigit)
            errorMsg = null
          },
          label = { Text("অনুদানের পরিমাণ (৳) *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("member_donation_amount_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = receiptNo,
            onValueChange = { receiptNo = it },
            label = { Text("রসিদ নম্বর") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = dateLabel,
            onValueChange = { dateLabel = it },
            label = { Text("তারিখ") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(
            "monthly_subscription" to "মাসিক চাঁদা",
            "zakat_fitrah" to "যাকাত",
            "emergency_relief" to "ত্রাণ",
            "general" to "সাধারণ",
          ).forEach { (key, label) ->
            FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
          }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("bKash", "Nagad", "Bank", "Cash").forEach { method ->
            FilterChip(
              selected = paymentMethod == method,
              onClick = { paymentMethod = method },
              label = { Text(method) },
            )
          }
        }
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("মন্তব্য / ট্রানজেকশন আইডি") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorMsg != null) {
          Text(
            text = errorMsg.orEmpty(),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amount = amountText.toLongOrNull() ?: 0L
          if (amount <= 0L) {
            errorMsg = "অনুগ্রহ করে সঠিক টাকার পরিমাণ লিখুন।"
            return@Button
          }
          onSubmit(
            Donation(
              donorName = member.fullName,
              memberCode = member.memberCode,
              category = category,
              amountBdt = amount,
              paymentMethod = paymentMethod,
              receiptNo = receiptNo.trim().ifEmpty { suggestedReceipt },
              dateLabel = dateLabel.trim().ifEmpty { todayLabel },
              status = "verified",
              notes = notes.trim(),
            )
          )
        },
        enabled = !isBusy,
        modifier = Modifier.testTag("member_donation_save_btn"),
      ) {
        Text("সংরক্ষণ করুন")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun DetailRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.weight(0.42f),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.58f),
    )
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
