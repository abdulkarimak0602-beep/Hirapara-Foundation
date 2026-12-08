package com.example.data.repository

import android.content.Context
import com.example.data.local.AdminPreferences
import com.example.data.local.CsvSeedData
import com.example.data.local.FoundationDao
import com.example.data.local.FoundationDatabase
import com.example.data.model.AidCase
import com.example.data.model.AidContribution
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Meeting
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingParticipant
import com.example.data.model.Member
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class FoundationRepository(
  private val dao: FoundationDao,
  private val adminPreferences: AdminPreferences,
) {

  constructor(context: Context) : this(
    dao = FoundationDatabase.getInstance(context.applicationContext).foundationDao(),
    adminPreferences = AdminPreferences(context.applicationContext),
  )

  private val seedMutex = Mutex()

  val isAdminMode: Flow<Boolean> = adminPreferences.isAdminMode

  val updateSource: Flow<String> = adminPreferences.updateSource

  suspend fun ensureSeeded() {
    seedMutex.withLock {
      val alreadySeeded = adminPreferences.hasSeededCsv()
      val needsReseedAfterMigration = dao.countMembers() == 0
      if (!alreadySeeded || needsReseedAfterMigration) {
        if (dao.countMembers() == 0) {
          dao.insertMembers(CsvSeedData.initialMembers)
        }
        if (dao.countDonations() == 0) {
          dao.insertDonations(CsvSeedData.initialDonations)
        }
        if (dao.countMeetings() == 0) {
          val meetingId = dao.insertMeeting(CsvSeedData.initialDefaultMeeting)
          dao.insertMeetingParticipant(CsvSeedData.createDefaultHostParticipant(meetingId))
          dao.syncMeetingAttendeeCount(meetingId, System.currentTimeMillis())
        }
        if (dao.countAidCases() == 0) {
          val ongoingMedicalId = dao.insertAidCase(CsvSeedData.initialOngoingMedicalAid)
          val ongoingHousingId = dao.insertAidCase(CsvSeedData.initialOngoingHousingAid)
          val disbursedSurgeryId = dao.insertAidCase(CsvSeedData.initialDisbursedSurgeryAid)
          val disbursedFoodId = dao.insertAidCase(CsvSeedData.initialDisbursedFoodAid)
          dao.insertAidContributions(
            CsvSeedData.createInitialAidContributions(
              ongoingMedicalId = ongoingMedicalId,
              ongoingHousingId = ongoingHousingId,
              disbursedSurgeryId = disbursedSurgeryId,
              disbursedFoodId = disbursedFoodId,
            )
          )
        }
        adminPreferences.setSeededCsv(true)
      }
    }
  }

  suspend fun unlockAdmin(pin: String): Boolean = adminPreferences.unlockAdmin(pin)

  suspend fun lockAdmin() = adminPreferences.lockAdmin()

  suspend fun changeAdminPin(currentPin: String, newPin: String): Result<Unit> {
    return runCatchingAdmin { adminPreferences.changeAdminPin(currentPin, newPin).getOrThrow() }
  }

  suspend fun getUpdateSource(): String = adminPreferences.getUpdateSource()

  suspend fun setUpdateSource(source: String): Result<Unit> = runCatchingAdmin {
    adminPreferences.setUpdateSource(source)
  }

  suspend fun getDismissedUpdateVersion(): Pair<Int, String> =
    adminPreferences.getDismissedUpdateVersion()

  suspend fun dismissUpdateVersion(versionCode: Int, versionName: String) {
    adminPreferences.dismissUpdateVersion(versionCode, versionName)
  }

  private suspend fun requireAdmin() {
    if (!adminPreferences.isAdminMode.first()) {
      throw SecurityException("ডাটা পরিবর্তন করতে এডমিন মোড চালু করুন।")
    }
  }

  private suspend fun <T> runCatchingAdmin(block: suspend () -> T): Result<T> {
    return try {
      requireAdmin()
      Result.success(block())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  // --- Members ---
  fun observeMembers(): Flow<List<Member>> = dao.observeMembers()

  suspend fun createMember(member: Member): Result<Long> = runCatchingAdmin {
    val now = System.currentTimeMillis()
    dao.insertMember(
      member.copy(
        id = 0L,
        memberCode = member.memberCode.trim().take(30),
        fullName = member.fullName.trim().take(100),
        fatherName = member.fatherName.trim().take(100),
        houseName = member.houseName.trim().take(100),
        role = member.role.trim().ifEmpty { "সাধারণ সদস্য (General Member)" }.take(80),
        country = member.country.trim().take(60),
        city = member.city.trim().take(60),
        phone = member.phone.trim().take(30),
        email = member.email.trim().take(150),
        villageArea = member.villageArea.trim().take(120),
        totalDonationBdt = member.totalDonationBdt.coerceIn(0L, 100_000_000L),
        monthlyFeeBdt = member.monthlyFeeBdt.coerceIn(0L, 1_000_000L),
        bloodGroup = member.bloodGroup.trim().take(16),
        emergencyContact = member.emergencyContact.trim().take(40),
        joinDate = member.joinDate.trim().take(30),
        photoUri = member.photoUri.trim().take(500),
        notes = member.notes.trim().take(400),
        createdAt = now,
        updatedAt = now,
      )
    )
  }

  suspend fun updateMember(member: Member): Result<Unit> = runCatchingAdmin {
    require(member.id > 0L) { "Member ID must be valid" }
    dao.updateMember(
      member.copy(
        memberCode = member.memberCode.trim().take(30),
        fullName = member.fullName.trim().take(100),
        fatherName = member.fatherName.trim().take(100),
        houseName = member.houseName.trim().take(100),
        role = member.role.trim().ifEmpty { "সাধারণ সদস্য (General Member)" }.take(80),
        country = member.country.trim().take(60),
        city = member.city.trim().take(60),
        phone = member.phone.trim().take(30),
        email = member.email.trim().take(150),
        villageArea = member.villageArea.trim().take(120),
        totalDonationBdt = member.totalDonationBdt.coerceIn(0L, 100_000_000L),
        monthlyFeeBdt = member.monthlyFeeBdt.coerceIn(0L, 1_000_000L),
        bloodGroup = member.bloodGroup.trim().take(16),
        emergencyContact = member.emergencyContact.trim().take(40),
        joinDate = member.joinDate.trim().take(30),
        photoUri = member.photoUri.trim().take(500),
        notes = member.notes.trim().take(400),
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteMember(memberId: Long): Result<Unit> = runCatchingAdmin {
    dao.deleteMemberById(memberId)
  }

  // --- Donations ---
  fun observeDonations(): Flow<List<Donation>> = dao.observeDonations()

  suspend fun createDonation(donation: Donation): Result<Long> = runCatchingAdmin {
    val now = System.currentTimeMillis()
    val cleanCode = donation.memberCode.trim().take(30)
    val id =
      dao.insertDonation(
        donation.copy(
          id = 0L,
          donorName = donation.donorName.trim().take(100),
          memberCode = cleanCode,
          amountBdt = donation.amountBdt.coerceIn(1L, 100_000_000L),
          receiptNo = donation.receiptNo.trim().take(40),
          dateLabel = donation.dateLabel.trim().take(40),
          notes = donation.notes.trim().take(400),
          createdAt = now,
          updatedAt = now,
        )
      )
    if (cleanCode.isNotEmpty()) {
      dao.syncMemberTotalDonation(cleanCode, now)
    }
    id
  }

  suspend fun verifyDonation(donationId: Long, notes: String? = null): Result<Unit> = runCatchingAdmin {
    dao.verifyDonation(
      id = donationId,
      notes = notes?.trim()?.take(400),
      updatedAt = System.currentTimeMillis(),
    )
  }

  suspend fun deleteDonation(donationId: Long): Result<Unit> = runCatchingAdmin {
    val existing = dao.getDonationById(donationId)
    dao.deleteDonationById(donationId)
    val code = existing?.memberCode?.trim().orEmpty()
    if (code.isNotEmpty()) {
      dao.syncMemberTotalDonation(code, System.currentTimeMillis())
    }
  }

  // --- Humanitarian Aid Cases ---
  fun observeAidCases(): Flow<List<AidCase>> = dao.observeAidCases()

  suspend fun createAidCase(aidCase: AidCase): Result<Long> = runCatchingAdmin {
    val now = System.currentTimeMillis()
    dao.insertAidCase(
      aidCase.copy(
        id = 0L,
        beneficiaryName = aidCase.beneficiaryName.trim().take(100),
        villageArea = aidCase.villageArea.trim().take(80),
        requestedAmountBdt = aidCase.requestedAmountBdt.coerceIn(1L, 50_000_000L),
        disbursedAmountBdt = aidCase.disbursedAmountBdt.coerceIn(0L, 50_000_000L),
        description = aidCase.description.trim().take(500),
        createdAt = now,
        updatedAt = now,
      )
    )
  }

  suspend fun approveAidCase(caseId: Long): Result<Unit> = runCatchingAdmin {
    dao.approveAidCase(caseId, System.currentTimeMillis())
  }

  suspend fun disburseAidCase(caseId: Long, amountBdt: Long): Result<Unit> = runCatchingAdmin {
    dao.disburseAidCase(
      id = caseId,
      amountBdt = amountBdt.coerceIn(0L, 50_000_000L),
      updatedAt = System.currentTimeMillis(),
    )
  }

  suspend fun deleteAidCase(caseId: Long): Result<Unit> = runCatchingAdmin {
    dao.deleteAidCaseById(caseId)
  }

  // --- Member Contributions per Aid Case ---
  fun observeAidContributions(): Flow<List<AidContribution>> = dao.observeAllAidContributions()

  suspend fun addAidContribution(contribution: AidContribution): Result<Long> = runCatchingAdmin {
    dao.insertAidContribution(
      contribution.copy(
        id = 0L,
        memberCode = contribution.memberCode.trim().take(30),
        memberName = contribution.memberName.trim().take(100),
        amountBdt = contribution.amountBdt.coerceIn(1L, 50_000_000L),
        dateLabel = contribution.dateLabel.trim().take(40),
        notes = contribution.notes.trim().take(300),
        createdAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteAidContribution(contributionId: Long): Result<Unit> = runCatchingAdmin {
    dao.deleteAidContributionById(contributionId)
  }

  // --- Meetings, Minutes & Meeting Room Participants ---
  fun observeMeetings(): Flow<List<Meeting>> = dao.observeMeetings()

  suspend fun createMeeting(meeting: Meeting): Result<Long> = runCatchingAdmin {
    val now = System.currentTimeMillis()
    val meetingId =
      dao.insertMeeting(
        meeting.copy(
          id = 0L,
          title = meeting.title.trim().take(120),
          agenda = meeting.agenda.trim().take(600),
          meetingDate = meeting.meetingDate.trim().take(40),
          meetingTime = meeting.meetingTime.trim().take(30),
          platform = meeting.platform.trim().take(60),
          roomCode = meeting.roomCode.trim().take(40),
          attendeeCount = meeting.attendeeCount.coerceIn(1L, 5000L),
          createdAt = now,
          updatedAt = now,
        )
      )
    // Automatically add Admin as the default Host/Moderator
    dao.insertMeetingParticipant(CsvSeedData.createDefaultHostParticipant(meetingId))
    dao.syncMeetingAttendeeCount(meetingId, now)
    meetingId
  }

  suspend fun ensureDefaultHost(meetingId: Long) {
    val participants = dao.getMeetingParticipantsOnce(meetingId)
    if (participants.none { it.isHost }) {
      dao.insertMeetingParticipant(CsvSeedData.createDefaultHostParticipant(meetingId))
      dao.syncMeetingAttendeeCount(meetingId, System.currentTimeMillis())
    }
  }

  suspend fun updateMeetingStatus(
    meetingId: Long,
    newStatus: String,
    attendeeCount: Long,
  ): Result<Unit> = runCatchingAdmin {
    dao.updateMeetingStatus(
      id = meetingId,
      status = newStatus,
      attendeeCount = attendeeCount.coerceIn(0L, 5000L),
      updatedAt = System.currentTimeMillis(),
    )
  }

  suspend fun deleteMeeting(meetingId: Long): Result<Unit> = runCatchingAdmin {
    dao.deleteMeetingById(meetingId)
  }

  fun observeMeetingMinutes(meetingId: Long): Flow<List<MeetingMinute>> =
    dao.observeMeetingMinutes(meetingId)

  suspend fun addMeetingMinute(
    meetingId: Long,
    authorName: String,
    content: String,
    kind: String,
  ): Result<Long> = runCatchingAdmin {
    dao.insertMeetingMinute(
      MeetingMinute(
        meetingId = meetingId,
        authorName = authorName.trim().ifEmpty { "এডমিন (সঞ্চালক)" }.take(80),
        content = content.trim().take(500),
        kind = kind,
        createdAt = System.currentTimeMillis(),
      )
    )
  }

  fun observeMeetingParticipants(meetingId: Long): Flow<List<MeetingParticipant>> =
    dao.observeMeetingParticipants(meetingId)

  suspend fun addMembersToMeeting(meetingId: Long, members: List<Member>): Result<Int> = runCatchingAdmin {
    ensureDefaultHost(meetingId)
    val existing = dao.getMeetingParticipantsOnce(meetingId)
    val existingMemberIds = existing.mapNotNull { it.memberId }.toSet()
    val existingCodes = existing.map { it.memberCode }.toSet()
    val now = System.currentTimeMillis()
    val toInsert =
      members
        .filter { m -> m.id !in existingMemberIds && m.memberCode !in existingCodes }
        .mapIndexed { idx, m ->
          MeetingParticipant(
            meetingId = meetingId,
            memberId = m.id,
            memberCode = m.memberCode,
            displayName = m.fullName,
            roleLabel = FoundationLabels.memberRoleLabel(m.role),
            country = if (m.city.isNotBlank()) "${m.country} • ${m.city}" else m.country,
            isHost = false,
            isMuted = true,
            isVideoOn = true,
            isHandRaised = false,
            isPinned = false,
            joinedAt = now + idx,
          )
        }
    if (toInsert.isNotEmpty()) {
      dao.insertMeetingParticipants(toInsert)
      dao.syncMeetingAttendeeCount(meetingId, now)
    }
    toInsert.size
  }

  suspend fun removeParticipantFromMeeting(
    meetingId: Long,
    participant: MeetingParticipant,
  ): Result<Unit> = runCatchingAdmin {
    require(!participant.isHost) { "ডিফল্ট সঞ্চালককে মিটিং রুম থেকে সরানো যাবে না।" }
    dao.removeMeetingParticipant(participant.id)
    dao.syncMeetingAttendeeCount(meetingId, System.currentTimeMillis())
  }

  suspend fun toggleParticipantMute(participant: MeetingParticipant): Result<Unit> = runCatchingAdmin {
    dao.updateParticipantMute(participant.id, !participant.isMuted)
  }

  suspend fun toggleParticipantVideo(participant: MeetingParticipant): Result<Unit> = runCatchingAdmin {
    dao.updateParticipantVideo(participant.id, !participant.isVideoOn)
  }

  suspend fun toggleParticipantHand(participant: MeetingParticipant): Result<Unit> = runCatchingAdmin {
    dao.updateParticipantHand(participant.id, !participant.isHandRaised)
  }

  suspend fun pinParticipant(meetingId: Long, participantId: Long, pin: Boolean): Result<Unit> =
    runCatchingAdmin {
      dao.clearPinnedInMeeting(meetingId)
      if (pin) {
        dao.updateParticipantPinned(participantId, true)
      }
    }

  suspend fun muteAllParticipants(meetingId: Long, mute: Boolean): Result<Unit> = runCatchingAdmin {
    dao.muteAllNonHostParticipants(meetingId, mute)
  }

  suspend fun lowerAllHands(meetingId: Long): Result<Unit> = runCatchingAdmin {
    dao.lowerAllHandsInMeeting(meetingId)
  }
}
