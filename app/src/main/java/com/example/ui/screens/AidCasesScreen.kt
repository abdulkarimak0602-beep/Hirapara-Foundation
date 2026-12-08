package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AidCase
import com.example.data.model.AidContribution
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import com.example.ui.UiState
import com.example.ui.components.ChartJewelPalette
import com.example.ui.components.DonationReceiptPreviewDialog
import com.example.util.AidCaseImageExportDialog
import com.example.util.MemberSearchHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val OngoingGradient = listOf(Color(0xFFD97706), Color(0xFFEA580C))
private val OngoingAccent = Color(0xFFD97706)
private val CompletedGradient = listOf(Color(0xFF059669), Color(0xFF0D9488))
private val CompletedAccent = Color(0xFF059669)

@Composable
fun AidCasesScreen(
  aidCasesState: UiState<List<AidCase>>,
  aidContributionsState: UiState<List<AidContribution>>,
  members: List<Member>,
  isAdmin: Boolean,
  isBusy: Boolean,
  onAddAidCase: (AidCase, () -> Unit) -> Unit,
  onApproveAidCase: (Long) -> Unit,
  onDisburseAidCase: (Long, Long, () -> Unit) -> Unit,
  onDeleteAidCase: (Long) -> Unit,
  onAddAidContribution: (AidContribution, () -> Unit) -> Unit,
  onDeleteAidContribution: (Long) -> Unit,
) {
  var activeColumnTab by remember { mutableStateOf("both") } // "both", "ongoing", "completed"
  var showAddSheet by remember { mutableStateOf(false) }
  var disburseTarget by remember { mutableStateOf<AidCase?>(null) }
  var deleteTarget by remember { mutableStateOf<AidCase?>(null) }
  var addContributionTarget by remember { mutableStateOf<AidCase?>(null) }
  var receiptTarget by remember { mutableStateOf<Pair<AidCase, AidContribution>?>(null) }
  var imageExportTarget by remember { mutableStateOf<AidCase?>(null) }

  val cases = (aidCasesState as? UiState.Success)?.data.orEmpty()
  val allContributions = (aidContributionsState as? UiState.Success)?.data.orEmpty()

  val ongoingCases = remember(cases) { cases.filter { it.status != "disbursed" } }
  val completedCases = remember(cases) { cases.filter { it.status == "disbursed" } }

  val ongoingIds = remember(ongoingCases) { ongoingCases.map { it.id }.toSet() }
  val completedIds = remember(completedCases) { completedCases.map { it.id }.toSet() }

  val ongoingContributions =
    remember(allContributions, ongoingIds) { allContributions.filter { it.aidCaseId in ongoingIds } }
  val completedContributions =
    remember(allContributions, completedIds) { allContributions.filter { it.aidCaseId in completedIds } }

  val totalOngoingCollected = ongoingContributions.sumOf { it.amountBdt }
  val totalOngoingTarget = ongoingCases.sumOf { it.requestedAmountBdt }
  val totalDisbursedAmount = completedCases.sumOf { it.disbursedAmountBdt }

  val contributionsByCase =
    remember(allContributions) { allContributions.groupBy { it.aidCaseId } }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isTwoColumnWide = maxWidth >= 700.dp

    when (aidCasesState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        EmptyStateCard(
          icon = Icons.Filled.VolunteerActivism,
          title = "সহায়তা তথ্য লোড করা যায়নি",
          subtitle = aidCasesState.message,
        )
      }
      is UiState.Success -> {
        Column(modifier = Modifier.fillMaxSize()) {
          // Colorful Dual-Column Summary Header
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              // Ongoing Summary Pill Card
              Card(
                modifier =
                  Modifier.weight(1f)
                    .clickable { if (!isTwoColumnWide) activeColumnTab = "ongoing" }
                    .testTag("aid_summary_ongoing_card"),
                shape = RoundedCornerShape(18.dp),
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .background(Brush.linearGradient(OngoingGradient))
                      .padding(14.dp),
                ) {
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        Icons.Filled.PendingActions,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "চলমান সহায়তা (${ongoingCases.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Text(
                      text = FoundationLabels.formatBdt(totalOngoingCollected),
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                    )
                    Text(
                      text = "লক্ষ্য: ${FoundationLabels.formatBdt(totalOngoingTarget)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.88f),
                    )
                  }
                }
              }

              // Disbursed / Completed Summary Pill Card
              Card(
                modifier =
                  Modifier.weight(1f)
                    .clickable { if (!isTwoColumnWide) activeColumnTab = "completed" }
                    .testTag("aid_summary_completed_card"),
                shape = RoundedCornerShape(18.dp),
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .background(Brush.linearGradient(CompletedGradient))
                      .padding(14.dp),
                ) {
                  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "বিতরণ সম্পূর্ণ (${completedCases.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Text(
                      text = FoundationLabels.formatBdt(totalDisbursedAmount),
                      style = MaterialTheme.typography.titleLarge,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                    )
                    Text(
                      text = "${completedContributions.size} টি সদস্য অবদান",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White.copy(alpha = 0.88f),
                    )
                  }
                }
              }
            }

            if (isAdmin) {
              Button(
                onClick = { showAddSheet = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_aid_case_button"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("নতুন সহায়তা আবেদন", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }

            // Compact phone Column Selector (Both / Ongoing Column / Completed Column)
            if (!isTwoColumnWide) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(
                  "both" to "উভয় কলাম",
                  "ongoing" to "চলমান (${ongoingCases.size})",
                  "completed" to "বিতরণ সম্পূর্ণ (${completedCases.size})",
                ).forEach { (key, label) ->
                  FilterChip(
                    selected = activeColumnTab == key,
                    onClick = { activeColumnTab = key },
                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("aid_column_tab_$key"),
                  )
                }
              }
            }
          }

          // Main Content: Adaptive Side-by-Side 2 Columns on Wide Screens, Stacked/Tabbed Columns on Phones
          if (isTwoColumnWide) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              // LEFT COLUMN: চলমান সহায়তা
              LazyColumn(
                modifier = Modifier.weight(1f).fillMaxSize().testTag("aid_ongoing_column"),
                contentPadding = PaddingValues(bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (ongoingCases.isEmpty()) {
                  item {
                    EmptyColumnNotice(text = "বর্তমানে কোনো চলমান সহায়তা কার্যক্রম নেই।")
                  }
                } else {
                  items(ongoingCases, key = { it.id }) { aid ->
                    AidCaseCard(
                      aidCase = aid,
                      contributions = contributionsByCase[aid.id].orEmpty(),
                      isAdmin = isAdmin,
                      isBusy = isBusy,
                      onApprove = { onApproveAidCase(aid.id) },
                      onDisburse = { disburseTarget = aid },
                      onDelete = { deleteTarget = aid },
                      onAddMemberContribution = { addContributionTarget = aid },
                      onDeleteContribution = onDeleteAidContribution,
                      onShareReceipt = { contribution -> receiptTarget = aid to contribution },
                      onExportImage = { imageExportTarget = aid },
                    )
                  }
                }
              }

              // RIGHT COLUMN: বিতরণ সম্পূর্ণ সহায়তা
              LazyColumn(
                modifier = Modifier.weight(1f).fillMaxSize().testTag("aid_completed_column"),
                contentPadding = PaddingValues(bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (completedCases.isEmpty()) {
                  item {
                    EmptyColumnNotice(text = "এখনো কোনো বিতরণ সম্পূর্ণ সহায়তা রেকর্ড নেই।")
                  }
                } else {
                  items(completedCases, key = { it.id }) { aid ->
                    AidCaseCard(
                      aidCase = aid,
                      contributions = contributionsByCase[aid.id].orEmpty(),
                      isAdmin = isAdmin,
                      isBusy = isBusy,
                      onApprove = { onApproveAidCase(aid.id) },
                      onDisburse = { disburseTarget = aid },
                      onDelete = { deleteTarget = aid },
                      onAddMemberContribution = { addContributionTarget = aid },
                      onDeleteContribution = onDeleteAidContribution,
                      onShareReceipt = { contribution -> receiptTarget = aid to contribution },
                      onExportImage = { imageExportTarget = aid },
                    )
                  }
                }
              }
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (activeColumnTab == "both" || activeColumnTab == "ongoing") {
                if (ongoingCases.isEmpty()) {
                  item(key = "ongoing_empty") {
                    EmptyColumnNotice(text = "বর্তমানে কোনো চলমান সহায়তা কার্যক্রম নেই।")
                  }
                } else {
                  items(ongoingCases, key = { "ongoing_${it.id}" }) { aid ->
                    AidCaseCard(
                      aidCase = aid,
                      contributions = contributionsByCase[aid.id].orEmpty(),
                      isAdmin = isAdmin,
                      isBusy = isBusy,
                      onApprove = { onApproveAidCase(aid.id) },
                      onDisburse = { disburseTarget = aid },
                      onDelete = { deleteTarget = aid },
                      onAddMemberContribution = { addContributionTarget = aid },
                      onDeleteContribution = onDeleteAidContribution,
                      onShareReceipt = { contribution -> receiptTarget = aid to contribution },
                      onExportImage = { imageExportTarget = aid },
                    )
                  }
                }
              }

              if (activeColumnTab == "both") {
                item(key = "column_divider") {
                  HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
              }

              if (activeColumnTab == "both" || activeColumnTab == "completed") {
                if (completedCases.isEmpty()) {
                  item(key = "completed_empty") {
                    EmptyColumnNotice(text = "এখনো কোনো বিতরণ সম্পূর্ণ সহায়তা রেকর্ড নেই।")
                  }
                } else {
                  items(completedCases, key = { "completed_${it.id}" }) { aid ->
                    AidCaseCard(
                      aidCase = aid,
                      contributions = contributionsByCase[aid.id].orEmpty(),
                      isAdmin = isAdmin,
                      isBusy = isBusy,
                      onApprove = { onApproveAidCase(aid.id) },
                      onDisburse = { disburseTarget = aid },
                      onDelete = { deleteTarget = aid },
                      onAddMemberContribution = { addContributionTarget = aid },
                      onDeleteContribution = onDeleteAidContribution,
                      onShareReceipt = { contribution -> receiptTarget = aid to contribution },
                      onExportImage = { imageExportTarget = aid },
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

  if (showAddSheet && isAdmin) {
    AddAidCaseSheet(
      isBusy = isBusy,
      onDismiss = { showAddSheet = false },
      onSubmit = { aidCase -> onAddAidCase(aidCase) { showAddSheet = false } },
    )
  }

  addContributionTarget?.let { targetCase ->
    if (isAdmin) {
      AddAidContributionSheet(
        aidCase = targetCase,
        members = members,
        isBusy = isBusy,
        onDismiss = { addContributionTarget = null },
        onSubmit = { contribution ->
          onAddAidContribution(contribution) { addContributionTarget = null }
        },
      )
    }
  }

  disburseTarget?.let { target ->
    val collected = contributionsByCase[target.id].orEmpty().sumOf { it.amountBdt }
    val defaultAmount = if (collected > 0L) collected else target.requestedAmountBdt
    var amountText by remember(target.id) { mutableStateOf(defaultAmount.toString()) }
    AlertDialog(
      onDismissRequest = { disburseTarget = null },
      title = { Text("সহায়তা বিতরণ নিশ্চিত করুন") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("${target.beneficiaryName} (${target.villageArea}) এর জন্য প্রদত্ত টাকার পরিমাণ লিখুন:")
          OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter(Char::isDigit) },
            label = { Text("বিতরণকৃত পরিমাণ (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val amount = amountText.toLongOrNull() ?: defaultAmount
            onDisburseAidCase(target.id, amount) { disburseTarget = null }
          },
          enabled = !isBusy,
        ) {
          Text("বিতরণ সম্পন্ন")
        }
      },
      dismissButton = {
        TextButton(onClick = { disburseTarget = null }) { Text("বাতিল") }
      },
    )
  }

  deleteTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("সহায়তা রেকর্ড মুছবেন?") },
      text = { Text("${target.beneficiaryName} এর সহায়তার আবেদন ও এর অবদান তালিকা মুছে যাবে।") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteAidCase(target.id)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("মুছে ফেলুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("বাতিল") }
      },
    )
  }

  receiptTarget?.let { (aidCase, contribution) ->
    val matchedMember =
      remember(contribution, members) {
        members.firstOrNull { m ->
          (contribution.memberCode.isNotBlank() &&
            m.memberCode.equals(contribution.memberCode, ignoreCase = true)) ||
            m.fullName.equals(contribution.memberName, ignoreCase = true)
        }
      }
    val yearPart = contribution.dateLabel.take(4).ifBlank { "2025" }
    val aidTitle =
      aidCase.beneficiaryName.trim().ifBlank { FoundationLabels.aidCategoryLabel(aidCase.category) }
    val receiptDonation =
      remember(aidCase, contribution) {
        Donation(
          id = contribution.id,
          receiptNo = "HP-AID-${contribution.id.toString().padStart(3, '0')}-$yearPart",
          donorName = contribution.memberName,
          memberCode = contribution.memberCode,
          category = aidTitle,
          amountBdt = contribution.amountBdt,
          paymentMethod = "সহায়তা অনুদান",
          dateLabel = contribution.dateLabel.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) },
          notes = contribution.notes,
          status = "verified",
        )
      }
    DonationReceiptPreviewDialog(
      donation = receiptDonation,
      member = matchedMember,
      onDismiss = { receiptTarget = null },
    )
  }

  imageExportTarget?.let { targetCase ->
    AidCaseImageExportDialog(
      aidCase = targetCase,
      contributions = contributionsByCase[targetCase.id].orEmpty(),
      onDismiss = { imageExportTarget = null },
    )
  }
}

@Composable
private fun EmptyColumnNotice(text: String) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(16.dp),
    )
  }
}

@Composable
private fun AidCaseCard(
  aidCase: AidCase,
  contributions: List<AidContribution>,
  isAdmin: Boolean,
  isBusy: Boolean,
  onApprove: () -> Unit,
  onDisburse: () -> Unit,
  onDelete: () -> Unit,
  onAddMemberContribution: () -> Unit,
  onDeleteContribution: (Long) -> Unit,
  onShareReceipt: (AidContribution) -> Unit,
  onExportImage: () -> Unit,
) {
  val isDisbursed = aidCase.status == "disbursed"
  val headerGradient = if (isDisbursed) CompletedGradient else OngoingGradient
  val accentColor = if (isDisbursed) CompletedAccent else OngoingAccent
  val collectedTotal = contributions.sumOf { it.amountBdt }

  Card(
    modifier = Modifier.fillMaxWidth().testTag("aid_card_${aidCase.id}"),
    shape = RoundedCornerShape(22.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Colorful Gradient Header Banner
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .background(Brush.horizontalGradient(headerGradient))
            .padding(horizontal = 16.dp, vertical = 14.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = aidCase.beneficiaryName,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = "${FoundationLabels.aidCategoryLabel(aidCase.category)} • ${aidCase.villageArea}",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.9f),
            )
          }
          Spacer(Modifier.width(8.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.22f),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              horizontalAlignment = Alignment.End,
            ) {
              Text(
                text =
                  FoundationLabels.formatBdt(
                    if (isDisbursed) aidCase.disbursedAmountBdt else aidCase.requestedAmountBdt
                  ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text = if (isDisbursed) "বিতরণ সম্পন্ন" else "লক্ষ্যমাত্রা",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.9f),
              )
            }
          }
        }
      }

      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (aidCase.description.isNotBlank()) {
          Text(
            text = aidCase.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        // Collected Amount Summary Strip (No horizontal bar, no percentage)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = accentColor.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "সদস্যদের মোট সহায়তা (${contributions.size} জন)",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = FoundationLabels.formatBdt(collectedTotal),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = accentColor,
            )
          }
        }

        // Colorful Jewel-Palette Member Contributions List (Matching Reference Design)
        if (contributions.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            contributions.forEachIndexed { idx, item ->
              val chipColor = ChartJewelPalette[idx % ChartJewelPalette.size]
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = chipColor.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, chipColor.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier = Modifier.size(10.dp).clip(CircleShape).background(chipColor)
                    )
                    if (item.memberCode.isNotBlank()) {
                      Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = chipColor.copy(alpha = 0.2f),
                      ) {
                        Text(
                          text = item.memberCode,
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = chipColor,
                          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                      }
                    }
                    Text(
                      text = item.memberName,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(Modifier.width(6.dp))
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = FoundationLabels.formatBdt(item.amountBdt),
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = chipColor,
                    )
                    Surface(
                      onClick = { onShareReceipt(item) },
                      shape = RoundedCornerShape(8.dp),
                      color = Color(0xFF059669).copy(alpha = 0.18f),
                      modifier = Modifier.testTag("aid_contrib_receipt_btn_${item.id}"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                          contentDescription = "অনুদানের রসিদ দিন",
                          tint = Color(0xFF059669),
                          modifier = Modifier.size(14.dp),
                        )
                        Text(
                          text = "রসিদ",
                          style = MaterialTheme.typography.labelSmall,
                          fontWeight = FontWeight.Bold,
                          color = Color(0xFF059669),
                        )
                      }
                    }
                    if (isAdmin) {
                      IconButton(
                        onClick = { onDeleteContribution(item.id) },
                        modifier = Modifier.size(32.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Close,
                          contentDescription = "সদস্যের অবদান মুছুন",
                          tint = MaterialTheme.colorScheme.error,
                          modifier = Modifier.size(15.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

      // Footer Status, Specific Aid Picture Export & Admin Controls
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = accentColor.copy(alpha = 0.14f),
          ) {
            Text(
              text = FoundationLabels.aidStatusLabel(aidCase.status),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = accentColor,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }

          Surface(
            onClick = onExportImage,
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF059669).copy(alpha = 0.14f),
            border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f)),
            modifier = Modifier.height(38.dp).testTag("aid_export_image_btn_${aidCase.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = "পিকচার এক্সপোর্ট",
                tint = Color(0xFF059669),
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "পিকচার এক্সপোর্ট",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF059669),
              )
            }
          }
        }

        if (isAdmin) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilledTonalButton(
                onClick = onAddMemberContribution,
                enabled = !isBusy,
                modifier = Modifier.height(38.dp).testTag("add_aid_contrib_btn_${aidCase.id}"),
                contentPadding = PaddingValues(horizontal = 10.dp),
              ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("সহায়তা যোগ", style = MaterialTheme.typography.labelSmall)
              }
              if (aidCase.status == "pending") {
                OutlinedButton(
                  onClick = onApprove,
                  enabled = !isBusy,
                  modifier = Modifier.height(38.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                  Text("অনুমোদন", style = MaterialTheme.typography.labelSmall)
                }
              }
              if (!isDisbursed) {
                Button(
                  onClick = onDisburse,
                  enabled = !isBusy,
                  modifier = Modifier.height(38.dp),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                  Text("বিতরণ", style = MaterialTheme.typography.labelSmall)
                }
              }
              IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAidContributionSheet(
  aidCase: AidCase,
  members: List<Member>,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (AidContribution) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var showSuggestionsPopup by remember { mutableStateOf(false) }
  var selectedMember by remember { mutableStateOf<Member?>(members.firstOrNull()) }
  var amountText by remember { mutableStateOf("") }
  var notes by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val filteredMembers =
    remember(members, searchQuery) {
      MemberSearchHelper.filterAndRankMembers(members, searchQuery)
    }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "সদস্যের সহায়তা যুক্ত করুন",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "সহায়তা: ${aidCase.beneficiaryName} (${FoundationLabels.aidStatusLabel(aidCase.status)})",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = searchQuery,
        onValueChange = {
          searchQuery = it
          showSuggestionsPopup = it.isNotBlank()
        },
        label = { Text("সদস্য খুঁজুন (নাম, আইডি, পিতা বা ইংরেজি)") },
        placeholder = { Text("যেমন: 12, রিয়াদ, riyad, ইব্রাহিম...") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = {
                searchQuery = ""
                showSuggestionsPopup = false
              },
              modifier = Modifier.testTag("aid_clear_member_search_btn"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = "সার্চ মুছুন")
            }
          }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("aid_member_search_input"),
        shape = RoundedCornerShape(12.dp),
      )

      // Elevated Suggestion Popup while typing
      AnimatedVisibility(visible = showSuggestionsPopup && searchQuery.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          tonalElevation = 6.dp,
          shadowElevation = 8.dp,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().testTag("aid_member_suggestion_popup"),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "সাজেশন (${filteredMembers.size} জন)",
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
            if (filteredMembers.isEmpty()) {
              Text(
                text = "মিলে যাওয়া কোনো সদস্য পাওয়া যায়নি। আইডি সংখ্যা (যেমন 12) বা পিতার নাম দিয়ে চেষ্টা করুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(8.dp),
              )
            } else {
              LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                items(filteredMembers, key = { "suggest_${it.id}" }) { member ->
                  val isSelected = selectedMember?.id == member.id
                  Surface(
                    onClick = {
                      selectedMember = member
                      showSuggestionsPopup = false
                      errorMsg = null
                    },
                    shape = RoundedCornerShape(10.dp),
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().testTag("aid_suggest_${member.memberCode}"),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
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
                        val subInfo =
                          listOfNotNull(
                            member.fatherName.takeIf { it.isNotBlank() }?.let { "পিতা: $it" },
                            member.houseName.takeIf { it.isNotBlank() },
                          ).joinToString(" • ")
                        if (subInfo.isNotBlank()) {
                          Text(
                            text = subInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                      if (isSelected) {
                        Icon(
                          Icons.Filled.CheckCircle,
                          contentDescription = null,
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
        }
      }

      // Currently Selected Member Highlight Strip
      selectedMember?.let { current ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().testTag("aid_selected_member_banner"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "নির্বাচিত: ${current.memberCode} • ${current.fullName}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val details =
                listOfNotNull(
                  current.fatherName.takeIf { it.isNotBlank() }?.let { "পিতা: $it" },
                  current.houseName.takeIf { it.isNotBlank() },
                ).joinToString(" • ")
              if (details.isNotBlank()) {
                Text(
                  text = details,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Icon(
              Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      // Scrollable Full Member Picker List (all filtered members, no 6-item cap)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "সদস্য তালিকা (${filteredMembers.size} জন) — স্ক্রল করে বেছে নিন",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
          )
          if (filteredMembers.isEmpty()) {
            Text(
              text = "কোনো সদস্য পাওয়া যায়নি।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            )
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxWidth().height(230.dp).testTag("aid_member_picker_list"),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              items(filteredMembers, key = { "picker_${it.id}" }) { member ->
                val isSelected = selectedMember?.id == member.id
                Surface(
                  onClick = {
                    selectedMember = member
                    showSuggestionsPopup = false
                    errorMsg = null
                  },
                  shape = RoundedCornerShape(10.dp),
                  color =
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent,
                  modifier = Modifier.fillMaxWidth().testTag("aid_pick_${member.memberCode}"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${member.memberCode} • ${member.fullName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color =
                          if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                          else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      val meta =
                        listOfNotNull(
                          member.fatherName.takeIf { it.isNotBlank() }?.let { "পিতা: $it" },
                          member.houseName.takeIf { it.isNotBlank() },
                        ).joinToString(" • ")
                      if (meta.isNotBlank()) {
                        Text(
                          text = meta,
                          style = MaterialTheme.typography.labelSmall,
                          color =
                            if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                    if (isSelected) {
                      Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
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
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = {
          amountText = it.filter(Char::isDigit)
          errorMsg = null
        },
        label = { Text("সহায়তার পরিমাণ (৳) *") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("aid_contrib_amount_input"),
        shape = RoundedCornerShape(12.dp),
      )

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("মন্তব্য (ঐচ্ছিক)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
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
            val member = selectedMember
            val amount = amountText.toLongOrNull() ?: 0L
            if (member == null || amount <= 0L) {
              errorMsg = "অনুগ্রহ করে একজন সদস্য নির্বাচন করুন এবং সঠিক টাকার পরিমাণ লিখুন।"
              return@Button
            }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            onSubmit(
              AidContribution(
                aidCaseId = aidCase.id,
                memberCode = member.memberCode,
                memberName = member.fullName,
                amountBdt = amount,
                dateLabel = today,
                notes = notes.trim(),
              )
            )
          },
          enabled = !isBusy,
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_aid_contrib_btn"),
        ) {
          Text("চার্টে যুক্ত করুন")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddAidCaseSheet(
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (AidCase) -> Unit,
) {
  var beneficiaryName by remember { mutableStateOf("") }
  var villageArea by remember { mutableStateOf("মুছাপুর, সন্দ্বীপ") }
  var requestedAmountText by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("medical") }
  var description by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("নতুন মানবিক সহায়তা আবেদন", style = MaterialTheme.typography.headlineSmall)

      OutlinedTextField(
        value = beneficiaryName,
        onValueChange = { beneficiaryName = it },
        label = { Text("সহায়তার নাম / উপকারভোগী *") },
        placeholder = { Text("যেমন: মসজিদের এসির জন্য সহায়তা") },
        modifier = Modifier.fillMaxWidth().testTag("aid_beneficiary_input"),
        singleLine = true,
      )

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = villageArea,
          onValueChange = { villageArea = it },
          label = { Text("এলাকা / পাড়া *") },
          modifier = Modifier.weight(1f),
          singleLine = true,
        )
        OutlinedTextField(
          value = requestedAmountText,
          onValueChange = { requestedAmountText = it.filter(Char::isDigit) },
          label = { Text("প্রয়োজনীয় টাকা (৳) *") },
          modifier = Modifier.weight(1f),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
      }

      Text("সহায়তার ধরন", style = MaterialTheme.typography.labelLarge)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
          "medical" to "চিকিৎসা",
          "food_relief" to "খাদ্য সহায়তা",
          "education" to "শিক্ষা",
          "housing" to "গৃহ নির্মাণ",
          "emergency" to "জরুরি",
        ).forEach { (key, label) ->
          FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
        }
      }

      OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Text("বিবরণ ও যাচাই তথ্য (ঐচ্ছিক)") },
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
            val req = requestedAmountText.toLongOrNull() ?: 0L
            if (beneficiaryName.trim().length < 2 || villageArea.trim().isEmpty() || req <= 0L) {
              errorMsg = "অনুগ্রহ করে উপকারভোগীর নাম, এলাকা ও সঠিক টাকার পরিমাণ দিন।"
              return@Button
            }
            onSubmit(
              AidCase(
                beneficiaryName = beneficiaryName.trim(),
                villageArea = villageArea.trim(),
                category = category,
                requestedAmountBdt = req,
                disbursedAmountBdt = 0L,
                status = "pending",
                description = description.trim(),
              )
            )
          },
          enabled = !isBusy,
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_aid_case_button"),
        ) {
          Text("সংরক্ষণ করুন")
        }
      }
    }
  }
}
