package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "members")
data class Member(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val memberCode: String = "",
  val fullName: String = "",
  val fatherName: String = "",
  val houseName: String = "",
  val role: String = "সাধারণ সদস্য (General Member)",
  val country: String = "",
  val city: String = "",
  val phone: String = "",
  val email: String = "",
  val villageArea: String = "",
  val totalDonationBdt: Long = 0L,
  val monthlyFeeBdt: Long = 0L,
  val bloodGroup: String = "",
  val emergencyContact: String = "",
  val joinDate: String = "",
  val status: String = "active",
  val photoUri: String = "",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "donations")
data class Donation(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val donorName: String = "",
  val memberCode: String = "",
  val category: String = "monthly_subscription",
  val amountBdt: Long = 0L,
  val paymentMethod: String = "Bank",
  val receiptNo: String = "",
  val dateLabel: String = "",
  val status: String = "pending",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "aid_cases")
data class AidCase(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val beneficiaryName: String = "",
  val villageArea: String = "",
  val category: String = "medical",
  val requestedAmountBdt: Long = 0L,
  val disbursedAmountBdt: Long = 0L,
  val status: String = "pending",
  val description: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "aid_contributions",
  foreignKeys = [
    ForeignKey(
      entity = AidCase::class,
      parentColumns = ["id"],
      childColumns = ["aidCaseId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["aidCaseId"])],
)
data class AidContribution(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val aidCaseId: Long = 0L,
  val memberCode: String = "",
  val memberName: String = "",
  val amountBdt: Long = 0L,
  val dateLabel: String = "",
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "meetings")
data class Meeting(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String = "",
  val agenda: String = "",
  val meetingDate: String = "",
  val meetingTime: String = "",
  val platform: String = "হীরাপাড়া জুম মিটিং রুম",
  val roomCode: String = "",
  val status: String = "scheduled",
  val attendeeCount: Long = 1L,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "meeting_minutes",
  foreignKeys = [
    ForeignKey(
      entity = Meeting::class,
      parentColumns = ["id"],
      childColumns = ["meetingId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["meetingId"])],
)
data class MeetingMinute(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val meetingId: Long = 0L,
  val authorName: String = "",
  val content: String = "",
  val kind: String = "discussion",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "meeting_participants",
  foreignKeys = [
    ForeignKey(
      entity = Meeting::class,
      parentColumns = ["id"],
      childColumns = ["meetingId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index(value = ["meetingId"])],
)
data class MeetingParticipant(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val meetingId: Long = 0L,
  val memberId: Long? = null,
  val memberCode: String = "",
  val displayName: String = "",
  val roleLabel: String = "",
  val country: String = "",
  val isHost: Boolean = false,
  val isMuted: Boolean = false,
  val isVideoOn: Boolean = true,
  val isHandRaised: Boolean = false,
  val isPinned: Boolean = false,
  val joinedAt: Long = System.currentTimeMillis(),
)

object FoundationLabels {
  fun memberRoleLabel(role: String): String {
    val clean = role.trim()
    return when (clean) {
      "executive" -> "কার্যকরী সদস্য"
      "advisor" -> "উপদেষ্টা"
      "volunteer" -> "স্বেচ্ছাসেবক"
      "member" -> "সাধারণ সদস্য"
      "" -> "সাধারণ সদস্য"
      else -> clean
    }
  }

  fun compactRoleLabel(role: String): String {
    val labeled = memberRoleLabel(role)
    return when {
      labeled.equals("Advisor (উপদেষ্টা)", ignoreCase = true) -> "উপদেষ্টা"
      labeled.endsWith(")") && labeled.contains(" (") -> {
        labeled.substringBefore(" (").trim().ifEmpty { labeled }
      }
      else -> labeled
    }
  }

  fun memberStatusLabel(status: String): String =
    when (status) {
      "active" -> "সক্রিয়"
      else -> "নিস্ক্রিয়"
    }

  fun donationCategoryLabel(category: String): String {
    val clean = category.trim()
    return when (clean) {
      "monthly_subscription" -> "মাসিক চাঁদা"
      "zakat_fitrah" -> "যাকাত ও ফিতরা"
      "emergency_relief" -> "জরুরি ত্রাণ"
      "medical_aid" -> "চিকিৎসা সহায়তা"
      "education" -> "শিক্ষা বৃত্তি"
      "general", "" -> "সাধারণ অনুদান"
      else -> clean
    }
  }

  fun donationStatusLabel(status: String): String =
    when (status) {
      "verified" -> "যাচাইকৃত"
      else -> "অপেক্ষমাণ"
    }

  fun aidCategoryLabel(category: String): String =
    when (category) {
      "medical" -> "চিকিৎসা সহায়তা"
      "food_relief" -> "খাদ্য সহায়তা"
      "education" -> "শিক্ষা সহায়তা"
      "housing" -> "গৃহ নির্মাণ"
      else -> "জরুরি মানবিক সহায়তা"
    }

  fun aidStatusLabel(status: String): String =
    when (status) {
      "disbursed" -> "বিতরণ সম্পন্ন"
      "approved" -> "অনুমোদিত"
      else -> "পর্যালোচনাধীন"
    }

  fun meetingStatusLabel(status: String): String =
    when (status) {
      "live" -> "চলমান সভা"
      "ended" -> "সমাপ্ত"
      else -> "নির্ধারিত"
    }

  fun minuteKindLabel(kind: String): String =
    when (kind) {
      "decision" -> "গৃহীত সিদ্ধান্ত"
      "action_item" -> "করনীয়"
      else -> "আলোচনা"
    }

  fun formatBdt(amount: Long): String {
    val str = amount.coerceAtLeast(0L).toString()
    val formatted =
      if (str.length <= 3) {
        str
      } else {
        val lastThree = str.takeLast(3)
        val rest = str.dropLast(3)
        val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
        "$groupedRest,$lastThree"
      }
    return "৳$formatted"
  }
}
