package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import com.example.ui.UiState
import com.example.ui.components.DonationReceiptPreviewDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DonationsScreen(
  donationsState: UiState<List<Donation>>,
  members: List<Member> = emptyList(),
  isAdmin: Boolean,
  isBusy: Boolean,
  showAddDialogInitial: Boolean,
  onConsumeAddDialogTrigger: () -> Unit,
  onAddDonation: (Donation, () -> Unit) -> Unit,
  onVerifyDonation: (Long) -> Unit,
  onDeleteDonation: (Long) -> Unit,
  onExportPdfReport: () -> Unit = {},
) {
  var selectedFilter by remember { mutableStateOf("all") }
  var showAddSheet by remember(showAddDialogInitial, isAdmin) {
    mutableStateOf(showAddDialogInitial && isAdmin)
  }
  var pendingDelete by remember { mutableStateOf<Donation?>(null) }
  var receiptPreviewTarget by remember { mutableStateOf<Donation?>(null) }

  if (showAddDialogInitial) {
    onConsumeAddDialogTrigger()
  }

  val donations = (donationsState as? UiState.Success)?.data.orEmpty()
  val totalVerified = donations.filter { it.status == "verified" }.sumOf { it.amountBdt }
  val totalPending = donations.filter { it.status == "pending" }.sumOf { it.amountBdt }

  val filtered =
    remember(donations, selectedFilter) {
      when (selectedFilter) {
        "verified" -> donations.filter { it.status == "verified" }
        "pending" -> donations.filter { it.status == "pending" }
        else -> donations
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
      // Summary Header
      Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(18.dp),
        colors =
          CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "মোট যাচাইকৃত অনুদান",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = FoundationLabels.formatBdt(totalVerified),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = "অপেক্ষমাণ: ${FoundationLabels.formatBdt(totalPending)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              )
            }

            if (isAdmin) {
              Spacer(Modifier.width(8.dp))
              Column(verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.End) {
                Button(
                  onClick = { showAddSheet = true },
                  modifier = Modifier.testTag("add_donation_button"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("রসিদ যোগ")
                }
                OutlinedButton(
                  onClick = onExportPdfReport,
                  modifier = Modifier.height(38.dp).testTag("donations_pdf_export_btn"),
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text("PDF রিপোর্ট", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }

      LazyRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(
          listOf(
            "all" to "সকল (${donations.size})",
            "pending" to "অপেক্ষমাণ (${donations.count { it.status == "pending" }})",
            "verified" to "যাচাইকৃত (${donations.count { it.status == "verified" }})",
          )
        ) { (key, label) ->
          FilterChip(
            selected = selectedFilter == key,
            onClick = { selectedFilter = key },
            label = { Text(label) },
          )
        }
      }

      Spacer(Modifier.height(6.dp))

      when (donationsState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          EmptyStateCard(
            icon = Icons.Filled.AccountBalanceWallet,
            title = "তহবিল তথ্য লোড করা যায়নি",
            subtitle = donationsState.message,
          )
        }
        is UiState.Success -> {
          if (filtered.isEmpty()) {
            EmptyStateCard(
              icon = Icons.AutoMirrored.Filled.ReceiptLong,
              title = "কোনো অনুদান রসিদ পাওয়া যায়নি",
              subtitle =
                if (isAdmin) {
                  "নতুন মাসিক চাঁদা, যাকাত বা জরুরি তহবিলের রসিদ সংরক্ষণ করতে 'রসিদ যোগ' বাটনে চাপুন।"
                } else {
                  "এই বিভাগে কোনো অনুদান রসিদ নেই।"
                },
              actionLabel = if (donations.isEmpty() && isAdmin) "প্রথম অনুদান যোগ করুন" else null,
              onAction = if (donations.isEmpty() && isAdmin) { { showAddSheet = true } } else null,
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(filtered, key = { it.id }) { donation ->
                DonationCard(
                  donation = donation,
                  isAdmin = isAdmin,
                  isBusy = isBusy,
                  onShareReceipt = { receiptPreviewTarget = donation },
                  onVerify = { onVerifyDonation(donation.id) },
                  onDelete = { pendingDelete = donation },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showAddSheet && isAdmin) {
    AddDonationSheet(
      isBusy = isBusy,
      suggestedReceipt = "RCP-${(donations.size + 1).toString().padStart(3, '0')}",
      onDismiss = { showAddSheet = false },
      onSubmit = { donation ->
        onAddDonation(donation) { showAddSheet = false }
      },
    )
  }

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text("অনুদান রসিদ মুছবেন?") },
      text = { Text("${target.donorName} (${target.receiptNo}) এর রসিদ মুছে যাবে।") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteDonation(target.id)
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
  receiptPreviewTarget?.let { targetDonation ->
    val matchedMember =
      remember(members, targetDonation.memberCode, targetDonation.donorName) {
        members.firstOrNull { m ->
          (targetDonation.memberCode.isNotBlank() &&
            m.memberCode.equals(targetDonation.memberCode, ignoreCase = true)) ||
            m.fullName.equals(targetDonation.donorName, ignoreCase = true)
        }
      }
    DonationReceiptPreviewDialog(
      donation = targetDonation,
      member = matchedMember,
      onDismiss = { receiptPreviewTarget = null },
    )
  }
}

@Composable
private fun DonationCard(
  donation: Donation,
  isAdmin: Boolean,
  isBusy: Boolean,
  onShareReceipt: () -> Unit,
  onVerify: () -> Unit,
  onDelete: () -> Unit,
) {
  val isVerified = donation.status == "verified"
  Card(
    modifier = Modifier.fillMaxWidth().testTag("donation_card_${donation.receiptNo}"),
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = donation.donorName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text =
              "${FoundationLabels.donationCategoryLabel(donation.category)} • ${donation.paymentMethod}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = FoundationLabels.formatBdt(donation.amountBdt),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Text(
        text =
          "রসিদ: ${donation.receiptNo} • ${donation.dateLabel}" +
            if (donation.memberCode.isNotBlank()) " • ${donation.memberCode}" else "",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (donation.notes.isNotBlank()) {
        Text(
          text = donation.notes,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color =
            if (isVerified) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.secondaryContainer
            },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = if (isVerified) Icons.Filled.Lock else Icons.Filled.CheckCircle,
              contentDescription = null,
              modifier = Modifier.size(14.dp),
              tint =
                if (isVerified) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSecondaryContainer
                },
            )
            Text(
              text =
                if (isVerified) "যাচাইকৃত (সংরক্ষিত)" else FoundationLabels.donationStatusLabel(donation.status),
              style = MaterialTheme.typography.labelSmall,
              color =
                if (isVerified) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSecondaryContainer
                },
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FilledTonalButton(
            onClick = onShareReceipt,
            modifier = Modifier.height(40.dp).testTag("share_receipt_${donation.receiptNo}"),
            contentPadding = PaddingValues(horizontal = 12.dp),
            shape = RoundedCornerShape(10.dp),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text("রসিদ", style = MaterialTheme.typography.labelMedium)
          }

          if (isAdmin) {
            if (!isVerified) {
              FilledTonalButton(
                onClick = onVerify,
                enabled = !isBusy,
                modifier = Modifier.height(40.dp).testTag("verify_donation_${donation.receiptNo}"),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Text("যাচাই", style = MaterialTheme.typography.labelMedium)
              }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(44.dp)) {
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddDonationSheet(
  isBusy: Boolean,
  suggestedReceipt: String,
  onDismiss: () -> Unit,
  onSubmit: (Donation) -> Unit,
) {
  val todayLabel = remember {
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
  }
  var donorName by remember { mutableStateOf("") }
  var memberCode by remember { mutableStateOf("") }
  var amountText by remember { mutableStateOf("") }
  var receiptNo by remember { mutableStateOf(suggestedReceipt) }
  var dateLabel by remember { mutableStateOf(todayLabel) }
  var category by remember { mutableStateOf("monthly_subscription") }
  var customPurpose by remember { mutableStateOf("") }
  var paymentMethod by remember { mutableStateOf("bKash") }
  var notes by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("নতুন অনুদান রসিদ যুক্ত করুন", style = MaterialTheme.typography.headlineSmall)

      OutlinedTextField(
        value = donorName,
        onValueChange = { donorName = it },
        label = { Text("দাতার নাম *") },
        modifier = Modifier.fillMaxWidth().testTag("donation_donor_input"),
        singleLine = true,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter(Char::isDigit) },
          label = { Text("পরিমাণ (৳) *") },
          modifier = Modifier.weight(1f).testTag("donation_amount_input"),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
        OutlinedTextField(
          value = memberCode,
          onValueChange = { memberCode = it },
          label = { Text("সদস্য কোড (ঐচ্ছিক)") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = receiptNo,
          onValueChange = { receiptNo = it },
          label = { Text("রসিদ নম্বর *") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = dateLabel,
          onValueChange = { dateLabel = it },
          label = { Text("তারিখ *") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
      }

      Text("অনুদানের খাত", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
          "monthly_subscription" to "মাসিক চাঁদা",
          "zakat_fitrah" to "যাকাত ও ফিতরা",
          "emergency_relief" to "জরুরি ত্রাণ",
          "medical_aid" to "চিকিৎসা",
          "education" to "শিক্ষা",
          "general" to "সাধারণ",
          "custom" to "অন্যান্য (লিখুন)",
        ).forEach { (key, label) ->
          FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
        }
      }

      if (category == "custom") {
        OutlinedTextField(
          value = customPurpose,
          onValueChange = { customPurpose = it },
          label = { Text("বাবদ / সহায়তার নাম *") },
          placeholder = { Text("যেমন: মসজিদের এসির জন্য সহায়তা") },
          modifier = Modifier.fillMaxWidth().testTag("donation_custom_purpose_input"),
          singleLine = true,
        )
      }

      Text("মাধ্যম", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("bKash", "Nagad", "Bank", "Rocket", "Cash").forEach { method ->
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
        modifier = Modifier.fillMaxWidth(),
        maxLines = 2,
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
            val amount = amountText.toLongOrNull() ?: 0L
            if (donorName.trim().length < 2 || amount <= 0L || receiptNo.trim().isEmpty()) {
              errorMsg = "দাতার নাম, সঠিক টাকা ও রসিদ নম্বর দিন।"
              return@Button
            }
            if (category == "custom" && customPurpose.trim().isEmpty()) {
              errorMsg = "অনুগ্রহ করে বাবদ বা সহায়তার নাম লিখুন।"
              return@Button
            }
            val finalCategory =
              if (category == "custom") customPurpose.trim() else category
            onSubmit(
              Donation(
                donorName = donorName.trim(),
                memberCode = memberCode.trim(),
                category = finalCategory,
                amountBdt = amount,
                paymentMethod = paymentMethod,
                receiptNo = receiptNo.trim(),
                dateLabel = dateLabel.trim().ifEmpty { todayLabel },
                status = "pending",
                notes = notes.trim(),
              )
            )
          },
          enabled = !isBusy,
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_donation_button"),
        ) {
          Text("রসিদ সংরক্ষণ")
        }
      }
    }
  }
}
