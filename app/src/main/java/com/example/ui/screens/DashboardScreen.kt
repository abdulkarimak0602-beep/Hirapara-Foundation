package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AidCase
import com.example.data.model.AidContribution
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Meeting
import com.example.data.model.Member
import com.example.ui.UiState
import com.example.ui.components.ChartJewelPalette
import com.example.ui.components.MemberAidContributionChartCard
import com.example.ui.components.OfficialPadPreviewDialog

@Composable
fun DashboardScreen(
  membersState: UiState<List<Member>>,
  donationsState: UiState<List<Donation>>,
  aidCasesState: UiState<List<AidCase>>,
  aidContributionsState: UiState<List<AidContribution>>,
  meetingsState: UiState<List<Meeting>>,
  isAdmin: Boolean,
  onNavigateTab: (Int) -> Unit,
  onOpenAdminDashboard: () -> Unit,
  onEnterMeetingRoom: (Long) -> Unit,
  onQuickAddMember: () -> Unit,
  onQuickAddDonation: () -> Unit,
  onExportPdfReport: () -> Unit,
) {
  val members = (membersState as? UiState.Success)?.data.orEmpty()
  val donations = (donationsState as? UiState.Success)?.data.orEmpty()
  val aidCases = (aidCasesState as? UiState.Success)?.data.orEmpty()
  val aidContributions = (aidContributionsState as? UiState.Success)?.data.orEmpty()
  val meetings = (meetingsState as? UiState.Success)?.data.orEmpty()
  var showOfficialPadDialog by remember { mutableStateOf(false) }

  val isLoading =
    membersState is UiState.Loading ||
      donationsState is UiState.Loading ||
      aidCasesState is UiState.Loading ||
      meetingsState is UiState.Loading

  val totalVerifiedDonations = donations.filter { it.status == "verified" }.sumOf { it.amountBdt }
  val totalPendingDonations = donations.filter { it.status == "pending" }.sumOf { it.amountBdt }
  val ongoingAidCases = remember(aidCases) { aidCases.filter { it.status != "disbursed" } }
  val completedAidCases = remember(aidCases) { aidCases.filter { it.status == "disbursed" } }

  val ongoingAidIds = remember(ongoingAidCases) { ongoingAidCases.map { it.id }.toSet() }
  val completedAidIds = remember(completedAidCases) { completedAidCases.map { it.id }.toSet() }

  val ongoingContributions =
    remember(aidContributions, ongoingAidIds) {
      aidContributions.filter { it.aidCaseId in ongoingAidIds }
    }
  val completedContributions =
    remember(aidContributions, completedAidIds) {
      aidContributions.filter { it.aidCaseId in completedAidIds }
    }

  val totalOngoingCollected = ongoingContributions.sumOf { it.amountBdt }
  val totalDisbursedAid = completedAidCases.sumOf { it.disbursedAmountBdt }
  val totalFundInflow = totalVerifiedDonations + totalOngoingCollected
  val netFundBalance = (totalFundInflow - totalDisbursedAid).coerceAtLeast(0L)

  val activeMembersCount = members.count { it.status == "active" }
  val countriesBreakdown =
    members
      .groupBy { it.country.ifBlank { "অন্যান্য" } }
      .mapValues { it.value.size }
      .entries
      .sortedByDescending { it.value }
      .take(6)

  val topDonors =
    members
      .filter { it.totalDonationBdt > 0L }
      .sortedByDescending { it.totalDonationBdt }
      .take(3)

  val activeOrNextMeeting =
    meetings.firstOrNull { it.status == "live" } ?: meetings.firstOrNull { it.status == "scheduled" }

  BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    val isWideScreen = maxWidth >= 680.dp

    LazyColumn(
      modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // 1. Vibrant Colorful Hero Banner + Net Fund Balance Card
      item {
        Card(
          modifier = Modifier.fillMaxWidth().testTag("dashboard_hero_card"),
          shape = RoundedCornerShape(28.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        ) {
          Box(modifier = Modifier.fillMaxWidth()) {
            Image(
              painter = painterResource(R.drawable.img_foundation_banner),
              contentDescription = "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
              contentScale = ContentScale.Crop,
              modifier = Modifier.matchParentSize(),
            )
            Box(
              modifier =
                Modifier.matchParentSize()
                  .background(
                    Brush.linearGradient(
                      colors =
                        listOf(
                          Color(0xE8064E3B), // Deep Emerald
                          Color(0xE60F766E), // Rich Teal
                          Color(0xEA1E3A8A), // Royal Sapphire Accent
                        )
                    )
                  )
            )

            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              // Official Organization Letterhead Pad inside Hero Card
              Surface(
                onClick = { showOfficialPadDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier =
                  Modifier.fillMaxWidth()
                    .border(1.2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .testTag("hero_official_letterhead"),
              ) {
                Image(
                  painter = painterResource(R.drawable.img_official_pad_header),
                  contentDescription = "হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন অফিসিয়াল লেটারপ্যাড",
                  contentScale = ContentScale.FillWidth,
                  modifier = Modifier.fillMaxWidth().padding(4.dp).clip(RoundedCornerShape(12.dp)),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = "নিট ফাউন্ডেশন তহবিল",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f),
                  )
                  if (isLoading) {
                    CircularProgressIndicator(
                      modifier = Modifier.padding(vertical = 8.dp).size(28.dp),
                      color = Color.White,
                      strokeWidth = 2.5.dp,
                    )
                  } else {
                    Text(
                      text = FoundationLabels.formatBdt(netFundBalance),
                      style = MaterialTheme.typography.displaySmall,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                    )
                  }
                }

                Surface(
                  onClick = onOpenAdminDashboard,
                  shape = RoundedCornerShape(50),
                  color =
                    if (isAdmin) Color(0xFFF59E0B).copy(alpha = 0.35f)
                    else Color.White.copy(alpha = 0.2f),
                  modifier =
                    Modifier.border(
                        1.dp,
                        if (isAdmin) Color(0xFFFDE68A).copy(alpha = 0.6f)
                        else Color.White.copy(alpha = 0.35f),
                        RoundedCornerShape(50),
                      )
                      .testTag("mode_toggle_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      imageVector =
                        if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Lock,
                      contentDescription = if (isAdmin) "এডমিন মোড সক্রিয়" else "এডমিন মোড আনলক করুন",
                      tint = if (isAdmin) Color(0xFFFDE68A) else Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = "এডমিন",
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = FontWeight.Bold,
                      color = if (isAdmin) Color(0xFFFDE68A) else Color.White,
                    )
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                BalanceSubStat(
                  modifier = Modifier.weight(1f),
                  label = "চলমান সহায়তা সংগ্রহ",
                  value = FoundationLabels.formatBdt(totalOngoingCollected),
                  tint = Color(0xFFFDE68A),
                )
                BalanceSubStat(
                  modifier = Modifier.weight(1f),
                  label = "বিতরণ সম্পূর্ণ সহায়তা",
                  value = FoundationLabels.formatBdt(totalDisbursedAid),
                  tint = Color(0xFFA7F3D0),
                )
              }

              if (totalPendingDonations > 0L) {
                Text(
                  text = "অপেক্ষমাণ রসিদ: ${FoundationLabels.formatBdt(totalPendingDonations)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFFFDE68A),
                )
              }
            }
          }
        }
      }

      // 2. 3D Tactile Navigation Toggles (Replaces Bottom Bar)
      item {
        Row(
          modifier = Modifier.fillMaxWidth().testTag("dashboard_3d_nav_toggles"),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Tactile3DNavToggle(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Groups,
            label = "সদস্য",
            topGradient = listOf(Color(0xFF14B8A6), Color(0xFF059669)),
            baseColor = Color(0xFF047857),
            onClick = { onNavigateTab(1) },
            testTag = "nav_toggle_3d_members",
          )
          Tactile3DNavToggle(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.AccountBalanceWallet,
            label = "অনুদান",
            topGradient = listOf(Color(0xFF6366F1), Color(0xFF7C3AED)),
            baseColor = Color(0xFF4338CA),
            onClick = { onNavigateTab(2) },
            testTag = "nav_toggle_3d_donations",
          )
          Tactile3DNavToggle(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.VolunteerActivism,
            label = "সহায়তা",
            topGradient = listOf(Color(0xFFF59E0B), Color(0xFFEA580C)),
            baseColor = Color(0xFFC2410C),
            onClick = { onNavigateTab(3) },
            testTag = "nav_toggle_3d_aid",
          )
          Tactile3DNavToggle(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.VideoCall,
            label = "সভা",
            topGradient = listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)),
            baseColor = Color(0xFF1D4ED8),
            onClick = { onNavigateTab(4) },
            testTag = "nav_toggle_3d_meetings",
          )
        }
      }

      // 2b. Admin 3D Quick Action Pills (Shown Only in Admin Mode)
      if (isAdmin) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Tactile3DActionPill(
              icon = Icons.Filled.AdminPanelSettings,
              label = "এডমিন ড্যাশবোর্ড",
              topGradient = listOf(Color(0xFF4F46E5), Color(0xFF4338CA)),
              baseColor = Color(0xFF312E81),
              onClick = onOpenAdminDashboard,
              testTag = "dashboard_open_admin_panel_btn",
            )
            Tactile3DActionPill(
              icon = Icons.Filled.Add,
              label = "নতুন সদস্য",
              topGradient = listOf(Color(0xFF10B981), Color(0xFF059669)),
              baseColor = Color(0xFF065F46),
              onClick = onQuickAddMember,
              testTag = "dashboard_add_member_btn",
            )
            Tactile3DActionPill(
              icon = Icons.Filled.AccountBalanceWallet,
              label = "অনুদান যোগ",
              topGradient = listOf(Color(0xFFF59E0B), Color(0xFFD97706)),
              baseColor = Color(0xFF92400E),
              onClick = onQuickAddDonation,
              testTag = "dashboard_add_donation_btn",
            )
            Tactile3DActionPill(
              icon = Icons.Filled.PictureAsPdf,
              label = "PDF রিপোর্ট",
              topGradient = listOf(Color(0xFFEC4899), Color(0xFFDB2777)),
              baseColor = Color(0xFF9D174D),
              onClick = onExportPdfReport,
              testTag = "dashboard_pdf_export_btn",
            )
          }
        }
      }

      // 3. Colorful 3D 2x2 Summary KPI Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Tactile3DKpiCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Filled.Groups,
              title = "মোট সদস্য",
              value = "${members.size} জন",
              subtitle = "সক্রিয় $activeMembersCount • ${countriesBreakdown.size}+ দেশ",
              gradient = listOf(Color(0xFF14B8A6), Color(0xFF059669)),
              baseColor = Color(0xFF065F46),
              onClick = { onNavigateTab(1) },
              testTag = "kpi_members_card",
            )
            Tactile3DKpiCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Filled.AccountBalanceWallet,
              title = "মোট অনুদান",
              value = FoundationLabels.formatBdt(totalVerifiedDonations),
              subtitle = "${donations.size} টি যাচাইকৃত রসিদ",
              gradient = listOf(Color(0xFF6366F1), Color(0xFF7C3AED)),
              baseColor = Color(0xFF4338CA),
              onClick = { onNavigateTab(2) },
              testTag = "kpi_donations_card",
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Tactile3DKpiCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Filled.PendingActions,
              title = "চলমান সহায়তা",
              value = "${ongoingAidCases.size} টি",
              subtitle = "সংগৃহীত ${FoundationLabels.formatBdt(totalOngoingCollected)}",
              gradient = listOf(Color(0xFFF59E0B), Color(0xFFEA580C)),
              baseColor = Color(0xFFB45309),
              onClick = { onNavigateTab(3) },
              testTag = "kpi_ongoing_aid_card",
            )
            Tactile3DKpiCard(
              modifier = Modifier.weight(1f),
              icon = Icons.Filled.CheckCircle,
              title = "বিতরণ সম্পূর্ণ",
              value = "${completedAidCases.size} টি",
              subtitle = "প্রদত্ত ${FoundationLabels.formatBdt(totalDisbursedAid)}",
              gradient = listOf(Color(0xFF0EA5E9), Color(0xFF0284C7)),
              baseColor = Color(0xFF0369A1),
              onClick = { onNavigateTab(3) },
              testTag = "kpi_completed_aid_card",
            )
          }
        }
      }

      // 4. Dedicated Two-Column Aid Charts: চলমান সহায়তা & বিতরণ সম্পূর্ণ সহায়তা
      item {
        if (isWideScreen) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            MemberAidContributionChartCard(
              modifier = Modifier.weight(1f),
              title = "চলমান সহায়তা (চার্ট)",
              subtitle = "চলমান সহায়তায় সদস্যদের অবদান",
              badgeText = "${ongoingAidCases.size} টি চলমান",
              headerGradient = listOf(Color(0xFFD97706), Color(0xFFEA580C)),
              accentColor = Color(0xFFD97706),
              contributions = ongoingContributions,
              actionLabel = "চলমান কলাম দেখুন →",
              onAction = { onNavigateTab(3) },
              testTag = "dashboard_ongoing_aid_chart",
            )
            MemberAidContributionChartCard(
              modifier = Modifier.weight(1f),
              title = "বিতরণ সম্পূর্ণ (চার্ট)",
              subtitle = "সম্পন্ন সহায়তায় সদস্যদের অবদান",
              badgeText = "${completedAidCases.size} টি সম্পন্ন",
              headerGradient = listOf(Color(0xFF059669), Color(0xFF0D9488)),
              accentColor = Color(0xFF059669),
              contributions = completedContributions,
              actionLabel = "সম্পন্ন কলাম দেখুন →",
              onAction = { onNavigateTab(3) },
              testTag = "dashboard_completed_aid_chart",
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            MemberAidContributionChartCard(
              title = "চলমান সহায়তা — সদস্য অবদান চার্ট",
              subtitle = "চলমান সহায়তায় কে কত টাকা দিয়েছেন",
              badgeText = "${ongoingAidCases.size} টি চলমান",
              headerGradient = listOf(Color(0xFFD97706), Color(0xFFEA580C)),
              accentColor = Color(0xFFD97706),
              contributions = ongoingContributions,
              actionLabel = "চলমান সহায়তা কলাম দেখুন →",
              onAction = { onNavigateTab(3) },
              testTag = "dashboard_ongoing_aid_chart",
            )
            MemberAidContributionChartCard(
              title = "বিতরণ সম্পূর্ণ — সদস্য অবদান চার্ট",
              subtitle = "সম্পন্ন সহায়তায় কে কত টাকা দিয়েছেন",
              badgeText = "${completedAidCases.size} টি সম্পন্ন",
              headerGradient = listOf(Color(0xFF059669), Color(0xFF0D9488)),
              accentColor = Color(0xFF059669),
              contributions = completedContributions,
              actionLabel = "বিতরণ সম্পূর্ণ কলাম দেখুন →",
              onAction = { onNavigateTab(3) },
              testTag = "dashboard_completed_aid_chart",
            )
          }
        }
      }

      // 5. Live Meeting Room Spotlight
      if (activeOrNextMeeting != null) {
        item {
          Card(
            modifier =
              Modifier.fillMaxWidth()
                .clickable { onEnterMeetingRoom(activeOrNextMeeting.id) }
                .testTag("dashboard_meeting_spotlight"),
            shape = RoundedCornerShape(22.dp),
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .background(
                    Brush.linearGradient(
                      colors = listOf(Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFF064E3B))
                    )
                  )
                  .padding(16.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(10.dp)
                          .clip(CircleShape)
                          .background(
                            if (activeOrNextMeeting.status == "live") Color(0xFF34D399)
                            else Color(0xFFFBBF24)
                          )
                    )
                    Text(
                      text =
                        if (activeOrNextMeeting.status == "live") "চলমান জুম মিটিং রুম"
                        else "আসন্ন সমন্বয় সভা",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = Color(0xFF6EE7B7),
                    )
                  }
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.14f),
                  ) {
                    Text(
                      text = activeOrNextMeeting.roomCode,
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }

                Text(
                  text = activeOrNextMeeting.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text =
                    "${activeOrNextMeeting.meetingDate} • ${activeOrNextMeeting.meetingTime} • সঞ্চালক: এডমিন",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.8f),
                )

                Button(
                  onClick = { onEnterMeetingRoom(activeOrNextMeeting.id) },
                  modifier = Modifier.fillMaxWidth().height(46.dp).testTag("dashboard_join_meeting_btn"),
                  shape = RoundedCornerShape(12.dp),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                ) {
                  Icon(Icons.Filled.VideoCall, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("মিটিং রুমে প্রবেশ করুন", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      // 6. Top Donors Spotlight
      if (topDonors.isNotEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors =
              CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                  )
                  Text(
                    text = "শীর্ষ অনুদানদাতা সদস্যবৃন্দ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp).clickable { onNavigateTab(2) },
                )
              }

              topDonors.forEachIndexed { idx, donor ->
                val badgeColor = ChartJewelPalette[idx % ChartJewelPalette.size]
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surface,
                  modifier = Modifier.fillMaxWidth().clickable { onNavigateTab(1) },
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${donor.memberCode} • ${donor.fullName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = "${FoundationLabels.memberRoleLabel(donor.role)} • ${donor.country}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = badgeColor.copy(alpha = 0.14f),
                    ) {
                      Text(
                        text = FoundationLabels.formatBdt(donor.totalDonationBdt),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 7. Colorful Expatriate Country Breakdown
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Public,
                contentDescription = null,
                tint = Color(0xFF4F46E5),
              )
              Text(
                text = "দেশভিত্তিক প্রবাসী সদস্য (${members.size} জন)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }

            if (countriesBreakdown.isEmpty()) {
              Text(
                text = "সদস্যদের দেশভিত্তিক সংখ্যা এখানে দেখাবে।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              countriesBreakdown.forEachIndexed { idx, (country, count) ->
                val badgeColor = ChartJewelPalette[idx % ChartJewelPalette.size]
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = badgeColor.copy(alpha = 0.09f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Box(
                        modifier = Modifier.size(10.dp).clip(CircleShape).background(badgeColor)
                      )
                      Text(
                        text = country,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(50),
                      color = badgeColor.copy(alpha = 0.16f),
                    ) {
                      Text(
                        text = "$count জন",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // 8. Official Foundation Pad & Executive Committee Card
      item {
        Card(
          modifier =
            Modifier.fillMaxWidth()
              .clickable { showOfficialPadDialog = true }
              .testTag("dashboard_official_pad_card"),
          shape = RoundedCornerShape(22.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "অফিসিয়াল প্যাড ও কার্যকরী পরিষদ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "অফিসিয়াল প্যাড দেখুন",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            Image(
              painter = painterResource(R.drawable.img_official_pad_header),
              contentDescription = "সংগঠনের অফিসিয়াল প্যাড হেডার",
              contentScale = ContentScale.FillWidth,
              modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)),
            )
            Text(
              text = "সম্পূর্ণ অফিসিয়াল প্যাড ও কার্যকরী পরিষদ তালিকা দেখতে বা শেয়ার করতে ট্যাপ করুন।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  if (showOfficialPadDialog) {
    OfficialPadPreviewDialog(onDismiss = { showOfficialPadDialog = false })
  }
}

@Composable
private fun BalanceSubStat(
  modifier: Modifier = Modifier,
  label: String,
  value: String,
  tint: Color = Color.White,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.14f),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = tint,
      )
    }
  }
}

@Composable
private fun Tactile3DNavToggle(
  modifier: Modifier = Modifier,
  icon: ImageVector,
  label: String,
  topGradient: List<Color>,
  baseColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val depth = 6.dp
  val pressOffset by
    animateDpAsState(
      targetValue = if (isPressed) 4.dp else 0.dp,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "3d_nav_press",
    )
  val shape = RoundedCornerShape(20.dp)

  Box(
    modifier =
      modifier
        .height(92.dp)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        )
        .testTag(testTag)
  ) {
    // 3D Extruded Bottom Lip & Ambient Glow Shadow
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(top = depth)
          .shadow(
            elevation = if (isPressed) 2.dp else 9.dp,
            shape = shape,
            ambientColor = baseColor,
            spotColor = baseColor,
          )
          .clip(shape)
          .background(baseColor)
    )

    // Raised 3D Top Face with Glossy Specular Highlight
    Box(
      modifier =
        Modifier.fillMaxSize()
          .padding(bottom = depth)
          .offset(y = pressOffset)
          .clip(shape)
          .background(Brush.verticalGradient(topGradient))
          .border(
            width = 1.2.dp,
            brush =
              Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.08f))
              ),
            shape = shape,
          )
    ) {
      // Top Specular Gloss Sheen
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(34.dp)
            .background(
              Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        // 3D Floating Icon Orb
        Box(
          modifier =
            Modifier.size(38.dp)
              .shadow(elevation = 4.dp, shape = CircleShape)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.14f))
                )
              )
              .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
          )
        }
        Spacer(Modifier.height(6.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun Tactile3DActionPill(
  icon: ImageVector,
  label: String,
  topGradient: List<Color>,
  baseColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val depth = 5.dp
  val pressOffset by
    animateDpAsState(
      targetValue = if (isPressed) 3.5.dp else 0.dp,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "3d_pill_press",
    )
  val shape = RoundedCornerShape(16.dp)

  Box(
    modifier =
      Modifier.height(50.dp)
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        )
        .testTag(testTag)
  ) {
    Box(
      modifier =
        Modifier.matchParentSize()
          .padding(top = depth)
          .shadow(
            elevation = if (isPressed) 1.dp else 6.dp,
            shape = shape,
            ambientColor = baseColor,
            spotColor = baseColor,
          )
          .clip(shape)
          .background(baseColor)
    )
    Row(
      modifier =
        Modifier.height(45.dp)
          .offset(y = pressOffset)
          .clip(shape)
          .background(Brush.verticalGradient(topGradient))
          .border(
            width = 1.dp,
            brush =
              Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)
              ),
            shape = shape,
          )
          .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun Tactile3DKpiCard(
  modifier: Modifier = Modifier,
  icon: ImageVector,
  title: String,
  value: String,
  subtitle: String,
  gradient: List<Color>,
  baseColor: Color,
  onClick: () -> Unit,
  testTag: String,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val depth = 7.dp
  val pressOffset by
    animateDpAsState(
      targetValue = if (isPressed) 5.dp else 0.dp,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "3d_kpi_press",
    )
  val shape = RoundedCornerShape(22.dp)

  Box(
    modifier =
      modifier
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = onClick,
        )
        .testTag(testTag)
  ) {
    // 3D Extruded Depth Base + Colored Drop Shadow
    Box(
      modifier =
        Modifier.matchParentSize()
          .padding(top = depth)
          .shadow(
            elevation = if (isPressed) 2.dp else 10.dp,
            shape = shape,
            ambientColor = baseColor,
            spotColor = baseColor,
          )
          .clip(shape)
          .background(baseColor)
    )

    // Raised 3D Glossy Top Card
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .padding(bottom = depth)
          .offset(y = pressOffset)
          .clip(shape)
          .background(Brush.linearGradient(gradient))
          .border(
            width = 1.3.dp,
            brush =
              Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.08f))
              ),
            shape = shape,
          )
    ) {
      // Top Specular Highlight Gloss
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(52.dp)
            .background(
              Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.24f), Color.Transparent)
              )
            )
      )

      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier =
            Modifier.size(40.dp)
              .shadow(elevation = 4.dp, shape = CircleShape)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(
                  listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.14f))
                )
              )
              .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.92f),
        )
        Text(
          text = value,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.88f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
