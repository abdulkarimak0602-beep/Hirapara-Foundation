package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Member
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberPhotoStorage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemberRegistrationScreen(
  initialMember: Member?,
  suggestedMembershipId: String,
  isBusy: Boolean,
  onNavigateBack: () -> Unit,
  onSaveMember: (Member, Boolean, () -> Unit) -> Unit,
) {
  BackHandler(enabled = !isBusy) { onNavigateBack() }

  val isEdit = initialMember != null
  var fullName by remember(initialMember?.id) { mutableStateOf(initialMember?.fullName.orEmpty()) }
  var membershipId by
    remember(initialMember?.id, suggestedMembershipId) {
      mutableStateOf(initialMember?.memberCode ?: suggestedMembershipId)
    }
  var fatherName by remember(initialMember?.id) { mutableStateOf(initialMember?.fatherName.orEmpty()) }
  var houseName by remember(initialMember?.id) { mutableStateOf(initialMember?.houseName.orEmpty()) }
  var role by
    remember(initialMember?.id) {
      mutableStateOf(initialMember?.role ?: "সাধারণ সদস্য (General Member)")
    }
  var phone by remember(initialMember?.id) { mutableStateOf(initialMember?.phone.orEmpty()) }
  var email by remember(initialMember?.id) { mutableStateOf(initialMember?.email.orEmpty()) }
  var country by remember(initialMember?.id) { mutableStateOf(initialMember?.country ?: "UAE") }
  var city by remember(initialMember?.id) { mutableStateOf(initialMember?.city.orEmpty()) }
  var villageArea by
    remember(initialMember?.id) {
      mutableStateOf(initialMember?.villageArea ?: "মুছাপুর, সন্দ্বীপ")
    }
  var bloodGroup by
    remember(initialMember?.id) {
      mutableStateOf(initialMember?.bloodGroup.orEmpty())
    }
  var emergencyContact by
    remember(initialMember?.id) {
      mutableStateOf(initialMember?.emergencyContact.orEmpty())
    }
  val defaultJoinDate = remember {
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
  }
  var joinDate by
    remember(initialMember?.id) {
      mutableStateOf(
        initialMember?.joinDate?.takeIf { it.isNotBlank() }
          ?: initialMember?.createdAt?.let {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(it))
          }
          ?: defaultJoinDate
      )
    }
  var monthlyFeeText by
    remember(initialMember?.id) {
      mutableStateOf((initialMember?.monthlyFeeBdt ?: 0L).toString())
    }
  var status by remember(initialMember?.id) { mutableStateOf(initialMember?.status ?: "active") }
  var photoUri by remember(initialMember?.id) { mutableStateOf(initialMember?.photoUri.orEmpty()) }
  var notes by remember(initialMember?.id) { mutableStateOf(initialMember?.notes.orEmpty()) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        coroutineScope.launch {
          val copied = withContext(Dispatchers.IO) { MemberPhotoStorage.copyUriToInternalPhoto(context, uri) }
          copied.onSuccess { savedPath -> photoUri = savedPath }
            .onFailure { validationError = "ছবি সংরক্ষণ করা যায়নি, আবার চেষ্টা করুন।" }
        }
      }
    }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = if (isEdit) "সদস্যের তথ্য সম্পাদনা" else "নতুন সদস্য নিবন্ধন",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "এডমিন মোড • হীরাপাড়া প্রবাসী মানব কল্যাণ ফাউন্ডেশন",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onNavigateBack,
            enabled = !isBusy,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("reg_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "পিছনে যান",
            )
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
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 600.dp)
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.AdminPanelSettings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text = "শুধুমাত্র এডমিন নতুন সদস্য যুক্ত বা তথ্য সংশোধন করতে পারেন। সংরক্ষণ করলে তা সদস্য তালিকায় দেখাবে।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }

        // Section 1: Member Identity & Family Lineage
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
            Text(
              text = "সদস্য পরিচিতি ও পারিবারিক তথ্য",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )

            // Profile Photo Picker Section
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              MemberAvatar(
                photoUri = photoUri,
                fullName = fullName.ifBlank { "সদস্য" },
                memberCode = membershipId,
                size = 76.dp,
                modifier = Modifier.testTag("reg_member_avatar"),
              )
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "সদস্যের প্রোফাইল ছবি",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  FilledTonalButton(
                    onClick = {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    modifier = Modifier.height(42.dp).testTag("reg_pick_photo_button"),
                    shape = RoundedCornerShape(10.dp),
                  ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = if (photoUri.isBlank()) "ছবি যোগ করুন" else "পরিবর্তন করুন",
                      style = MaterialTheme.typography.labelMedium,
                    )
                  }
                  if (photoUri.isNotBlank()) {
                    TextButton(
                      onClick = { photoUri = "" },
                      modifier = Modifier.height(42.dp).testTag("reg_remove_photo_button"),
                    ) {
                      Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(Modifier.width(4.dp))
                      Text("সরান", color = MaterialTheme.colorScheme.error)
                    }
                  }
                }
              }
            }

            OutlinedTextField(
              value = fullName,
              onValueChange = {
                fullName = it
                validationError = null
              },
              label = { Text("পূর্ণ নাম (Name) *") },
              placeholder = { Text("যেমন: মোঃ আব্দুল করিম") },
              leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
              modifier = Modifier.fillMaxWidth().testTag("reg_name_input"),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = membershipId,
                onValueChange = {
                  membershipId = it
                  validationError = null
                },
                label = { Text("সদস্য আইডি *") },
                placeholder = { Text("MEM-028") },
                leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("reg_membership_id_input"),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
              )

              OutlinedTextField(
                value = joinDate,
                onValueChange = { joinDate = it },
                label = { Text("যোগদানের তারিখ") },
                placeholder = { Text("2026-10-25") },
                leadingIcon = { Icon(Icons.Filled.CalendarToday, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("reg_join_date_input"),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
              )
            }

            OutlinedTextField(
              value = bloodGroup,
              onValueChange = { bloodGroup = it },
              label = { Text("রক্তের গ্রুপ (Blood Group)") },
              placeholder = { Text("যেমন: B+") },
              leadingIcon = { Icon(Icons.Filled.WaterDrop, contentDescription = null) },
              modifier = Modifier.fillMaxWidth().testTag("reg_blood_group_input"),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-").forEach { bg ->
                FilterChip(
                  selected = bloodGroup.equals(bg, ignoreCase = true),
                  onClick = { bloodGroup = if (bloodGroup.equals(bg, ignoreCase = true)) "" else bg },
                  label = { Text(bg, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }

            OutlinedTextField(
              value = fatherName,
              onValueChange = { fatherName = it },
              label = { Text("পিতার নাম (Father Name)") },
              leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
              modifier = Modifier.fillMaxWidth().testTag("reg_father_input"),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
              value = houseName,
              onValueChange = { houseName = it },
              label = { Text("বাড়ির নাম (House Name)") },
              leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
              modifier = Modifier.fillMaxWidth().testTag("reg_house_input"),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
              value = role,
              onValueChange = { role = it },
              label = { Text("পদবি / কমিটি (Role/Committee)") },
              modifier = Modifier.fillMaxWidth().testTag("reg_role_input"),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf(
                "সাধারণ সদস্য (General Member)",
                "সিনিয়র সদস্য (Senior Member)",
                "Advisor (উপদেষ্টা)",
                "যুগ্ম সম্পাদক (Joint Secretary)",
                "সহ-সভাপতি (Vice President)",
              ).forEach { presetRole ->
                FilterChip(
                  selected = role == presetRole,
                  onClick = { role = presetRole },
                  label = { Text(presetRole, style = MaterialTheme.typography.labelSmall) },
                )
              }
            }

            Text("সদস্যতার অবস্থা", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = status == "active",
                onClick = { status = "active" },
                label = { Text("সক্রিয়") },
              )
              FilterChip(
                selected = status == "inactive",
                onClick = { status = "inactive" },
                label = { Text("নিস্ক্রিয়") },
              )
            }
          }
        }

        // Section 2: Contact & Expatriate Details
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
            Text(
              text = "যোগাযোগ ও প্রবাস ঠিকানা",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.primary,
            )

            OutlinedTextField(
              value = phone,
              onValueChange = {
                phone = it
                validationError = null
              },
              label = { Text("ফোন / হোয়াটসঅ্যাপ *") },
              placeholder = { Text("+971... বা +880...") },
              leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
              modifier = Modifier.fillMaxWidth().testTag("reg_phone_input"),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = country,
                onValueChange = {
                  country = it
                  validationError = null
                },
                label = { Text("প্রবাসী দেশ *") },
                leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("reg_country_input"),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
              )

              OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("শহর / কর্মস্থল") },
                leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("reg_city_input"),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
              )
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              listOf("UAE", "Saudi Arabia", "Qatar", "Kuwait", "Oman", "Bahrain", "Malaysia", "United Kingdom")
                .forEach { preset ->
                  FilterChip(
                    selected = country == preset,
                    onClick = { country = preset },
                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                  )
                }
            }

            OutlinedTextField(
              value = villageArea,
              onValueChange = {
                villageArea = it
                validationError = null
              },
              label = { Text("গ্রাম / পাড়া *") },
              leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
              modifier = Modifier.fillMaxWidth().testTag("reg_area_input"),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
              value = emergencyContact,
              onValueChange = { emergencyContact = it },
              label = { Text("দেশে জরুরি যোগাযোগ (ঐচ্ছিক)") },
              placeholder = { Text("+8801...") },
              leadingIcon = { Icon(Icons.Filled.ContactPhone, contentDescription = null) },
              modifier = Modifier.fillMaxWidth().testTag("reg_emergency_contact_input"),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("ইমেইল (ঐচ্ছিক)") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                modifier = Modifier.weight(1f).testTag("reg_email_input"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
              )
              OutlinedTextField(
                value = monthlyFeeText,
                onValueChange = { monthlyFeeText = it.filter(Char::isDigit) },
                label = { Text("মাসিক প্রতিশ্রুতি (৳)") },
                modifier = Modifier.weight(0.9f).testTag("reg_fee_input"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
              )
            }

            OutlinedTextField(
              value = notes,
              onValueChange = { notes = it },
              label = { Text("অতিরিক্ত মন্তব্য (ঐচ্ছিক)") },
              modifier = Modifier.fillMaxWidth().testTag("reg_notes_input"),
              maxLines = 3,
              shape = RoundedCornerShape(14.dp),
            )
          }
        }

        if (validationError != null) {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors =
              CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(
              text = validationError.orEmpty(),
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodyMedium,
              modifier = Modifier.padding(14.dp),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedButton(
            onClick = onNavigateBack,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).height(52.dp).minimumInteractiveComponentSize(),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text("বাতিল")
          }

          Button(
            onClick = {
              val cleanName = fullName.trim()
              val cleanId = membershipId.trim()
              val cleanPhone = phone.trim()
              val cleanCountry = country.trim()
              val cleanArea = villageArea.trim()

              when {
                cleanName.length < 2 -> {
                  validationError = "অনুগ্রহ করে সদস্যের পূর্ণ নাম লিখুন (কমপক্ষে ২ অক্ষর)।"
                  return@Button
                }
                cleanId.isEmpty() -> {
                  validationError = "অনুগ্রহ করে সদস্য আইডি (Membership ID) লিখুন।"
                  return@Button
                }
                cleanPhone.length < 5 -> {
                  validationError = "অনুগ্রহ করে যোগাযোগের সঠিক মোবাইল বা হোয়াটসঅ্যাপ নম্বর দিন।"
                  return@Button
                }
                cleanCountry.length < 2 || cleanArea.isEmpty() -> {
                  validationError = "অনুগ্রহ করে দেশ ও গ্রাম/পাড়ার নাম লিখুন।"
                  return@Button
                }
              }

              val member =
                (initialMember ?: Member()).copy(
                  memberCode = cleanId,
                  fullName = cleanName,
                  fatherName = fatherName.trim(),
                  houseName = houseName.trim(),
                  role = role.trim().ifEmpty { "সাধারণ সদস্য (General Member)" },
                  country = cleanCountry,
                  city = city.trim(),
                  villageArea = cleanArea,
                  phone = cleanPhone,
                  email = email.trim(),
                  bloodGroup = bloodGroup.trim(),
                  emergencyContact = emergencyContact.trim(),
                  joinDate = joinDate.trim().ifEmpty { defaultJoinDate },
                  monthlyFeeBdt = monthlyFeeText.toLongOrNull() ?: 0L,
                  status = status,
                  photoUri = photoUri,
                  notes = notes.trim(),
                )
              onSaveMember(member, isEdit, onNavigateBack)
            },
            enabled = !isBusy,
            modifier =
              Modifier.weight(1.6f)
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("reg_submit_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            if (isBusy) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
              Spacer(Modifier.width(8.dp))
              Text("সংরক্ষণ হচ্ছে...")
            } else {
              Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isEdit) "তথ্য হালনাগাদ করুন" else "নিবন্ধন সংরক্ষণ করুন")
            }
          }
        }
      }
    }
  }
}
