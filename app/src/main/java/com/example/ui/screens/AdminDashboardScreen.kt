package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AidCase
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import com.example.util.MemberSearchHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  isAdmin: Boolean,
  members: List<Member>,
  donations: List<Donation>,
  aidCases: List<AidCase>,
  updateSource: String = "",
  isCheckingUpdate: Boolean = false,
  updateStatusMessage: String? = null,
  onSaveUpdateSourceAndCheck: (String) -> Unit = {},
  onCheckUpdateNow: () -> Unit = {},
  onNavigateBack: () -> Unit,
  onRequestUnlock: () -> Unit,
  onOpenSecuritySettings: () -> Unit,
  onLockAdmin: () -> Unit,
  onAddMember: () -> Unit,
  onEditMember: (Member) -> Unit,
  onDeleteMember: (Long) -> Unit,
  onExportPdfReport: () -> Unit,
) {
  BackHandler { onNavigateBack() }

  var searchQuery by remember { mutableStateOf("") }
  var pendingDelete by remember { mutableStateOf<Member?>(null) }
  var updateSourceInput by remember(updateSource) { mutableStateOf(updateSource) }

  val filteredMembers =
    remember(members, searchQuery) {
      MemberSearchHelper.filterAndRankMembers(members, searchQuery)
    }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "এডমিন ড্যাশবোর্ড",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = if (isAdmin) "সদস্য ব্যবস্থাপনা ও PDF রিপোর্ট" else "সাধারণ সদস্যদের জন্য লক করা",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("admin_dashboard_back"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পিছনে যান")
          }
        },
        actions = {
          if (isAdmin) {
            IconButton(
              onClick = onOpenSecuritySettings,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("admin_pin_settings_btn"),
            ) {
              Icon(Icons.Filled.Settings, contentDescription = "এডমিন পিন ও নিরাপত্তা")
            }
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
          ),
      )
    },
  ) { innerPadding ->
    if (!isAdmin) {
      // Locked Screen for General Members
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Card(
          modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().testTag("admin_locked_card"),
          shape = RoundedCornerShape(24.dp),
          colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(18.dp),
              color = MaterialTheme.colorScheme.errorContainer,
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "লক করা",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(16.dp).size(36.dp),
              )
            }
            Text(
              text = "এডমিন ড্যাশবোর্ড লক করা আছে",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
            )
            Text(
              text =
                "এই ড্যাশবোর্ডটি শুধুমাত্র ফাউন্ডেশন এডমিনদের জন্য সংরক্ষিত। সদস্য যোগ, আপডেট, ডিলিট এবং PDF রিপোর্ট ডাউনলোড করতে এডমিন পিন দিয়ে আনলক করুন।",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Button(
              onClick = onRequestUnlock,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_dashboard_unlock_btn"),
              shape = RoundedCornerShape(14.dp),
            ) {
              Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("এডমিন পিন দিয়ে আনলক করুন")
            }
            OutlinedButton(
              onClick = onNavigateBack,
              modifier = Modifier.fillMaxWidth().height(48.dp),
              shape = RoundedCornerShape(14.dp),
            ) {
              Text("সাধারণ মোডে ফিরে যান")
            }
          }
        }
      }
      return@Scaffold
    }

    // Unlocked Admin Dashboard
    val ongoingAidCount = aidCases.count { it.status != "disbursed" }
    val disbursedAid = aidCases.filter { it.status == "disbursed" }.sumOf { it.disbursedAmountBdt }

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Admin Status + Lock Banner
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors =
              CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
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
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Text(
                    text = "এডমিন কন্ট্রোল প্যানেল সক্রিয়",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                FilledTonalButton(
                  onClick = onLockAdmin,
                  modifier = Modifier.height(40.dp).testTag("admin_dashboard_lock_btn"),
                ) {
                  Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("লক করুন")
                }
              }
              Text(
                text =
                  "মোট সদস্য: ${members.size} জন • চলমান সহায়তা: $ongoingAidCount টি • বিতরণকৃত সহায়তা: ${FoundationLabels.formatBdt(disbursedAid)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
              )
            }
          }
        }

        // PDF Report Export Card (Admin Only)
        item {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("admin_pdf_export_card"),
            shape = RoundedCornerShape(20.dp),
            colors =
              CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.PictureAsPdf,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "পিডিএফ (PDF) রিপোর্ট ডাউনলোড",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Text(
                    text =
                      "সদস্যদের পূর্ণাঙ্গ তালিকা (${members.size} জন) এবং মানবিক সহায়তার চার্ট ও তথ্য (${aidCases.size} টি) একত্রে PDF রিপোর্ট হিসেবে সংরক্ষণ করুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                  )
                }
              }
              Button(
                onClick = onExportPdfReport,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_download_pdf_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("সদস্য ও সহায়তা PDF ডাউনলোড করুন")
              }
            }
          }
        }

        // Auto App Update Configuration Card
        item {
          Card(
            modifier = Modifier.fillMaxWidth().testTag("admin_auto_update_card"),
            shape = RoundedCornerShape(20.dp),
            colors =
              CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.SystemUpdate,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.size(26.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "অটো অ্যাপ আপডেট সিস্টেম",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                  )
                  Text(
                    text =
                      "বর্তমান ভার্সন: v${BuildConfig.VERSION_NAME} (বিল্ড ${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                  )
                }
              }

              Text(
                text =
                  "আপনার GitHub রিপো (যেমন: username/hirapara-app) বা version.json লিংক যুক্ত রাখুন। নতুন আপডেট Push বা Release করলেই ইনস্টল করা অ্যাপে ঢুকলে অটোমেটিক আপডেট পোপাপ দেখাবে।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f),
              )

              OutlinedTextField(
                value = updateSourceInput,
                onValueChange = { updateSourceInput = it },
                label = { Text("GitHub রিপো বা version.json লিংক") },
                placeholder = { Text("username/repo অথবা https://.../version.json") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_update_source_input"),
                shape = RoundedCornerShape(12.dp),
              )

              if (!updateStatusMessage.isNullOrBlank()) {
                Text(
                  text = updateStatusMessage,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = { onSaveUpdateSourceAndCheck(updateSourceInput) },
                  enabled = !isCheckingUpdate,
                  modifier =
                    Modifier.weight(1f).height(46.dp).testTag("admin_save_update_source_btn"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  if (isCheckingUpdate) {
                    CircularProgressIndicator(
                      modifier = Modifier.size(16.dp),
                      strokeWidth = 2.dp,
                      color = MaterialTheme.colorScheme.onPrimary,
                    )
                  } else {
                    Text("সংরক্ষণ ও চেক", maxLines = 1)
                  }
                }
                OutlinedButton(
                  onClick = onCheckUpdateNow,
                  enabled = !isCheckingUpdate && updateSource.isNotBlank(),
                  modifier = Modifier.height(46.dp).testTag("admin_check_update_btn"),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("চেক")
                }
              }
            }
          }
        }

        // Member Management Header (Add / Update / Delete)
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "সদস্য ব্যবস্থাপনা (যোগ / আপডেট / ডিলিট)",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "মোট ${members.size} জন সদস্য ডাটাবেজে সংরক্ষিত",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Button(
                onClick = onAddMember,
                modifier = Modifier.height(44.dp).testTag("admin_add_member_btn"),
                shape = RoundedCornerShape(12.dp),
              ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("নতুন সদস্য")
              }
            }

            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("নাম, আইডি (যেমন 12), পিতা বা ইংরেজিতে খুঁজুন...") },
              leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
              trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                  IconButton(onClick = { searchQuery = "" }) {
                    Icon(Icons.Filled.Close, contentDescription = "সার্চ মুছুন")
                  }
                }
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("admin_member_search_input"),
              shape = RoundedCornerShape(14.dp),
            )
          }
        }

        // Member CRUD rows
        items(filteredMembers, key = { it.id }) { member ->
          Card(
            modifier = Modifier.fillMaxWidth().testTag("admin_member_row_${member.memberCode}"),
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                if (member.phone.isNotBlank()) {
                  Text(
                    text = member.phone,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { onEditMember(member) },
                  modifier = Modifier.size(48.dp).testTag("admin_edit_${member.memberCode}"),
                ) {
                  Icon(
                    Icons.Filled.Edit,
                    contentDescription = "আপডেট করুন",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                IconButton(
                  onClick = { pendingDelete = member },
                  modifier = Modifier.size(48.dp).testTag("admin_delete_${member.memberCode}"),
                ) {
                  Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "ডিলিট করুন",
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

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text("সদস্য ডিলিট করবেন?") },
      text = { Text("${target.fullName} (${target.memberCode}) এর তথ্য স্থায়ীভাবে মুছে যাবে।") },
      confirmButton = {
        Button(
          onClick = {
            onDeleteMember(target.id)
            pendingDelete = null
          }
        ) {
          Text("ডিলিট করুন")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) { Text("বাতিল") }
      },
    )
  }
}
