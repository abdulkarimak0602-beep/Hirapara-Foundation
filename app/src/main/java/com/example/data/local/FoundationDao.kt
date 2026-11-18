package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AidCase
import com.example.data.model.AidContribution
import com.example.data.model.Donation
import com.example.data.model.Meeting
import com.example.data.model.MeetingMinute
import com.example.data.model.MeetingParticipant
import com.example.data.model.Member
import kotlinx.coroutines.flow.Flow

@Dao
interface FoundationDao {
  // --- Members ---
  @Query("SELECT * FROM members ORDER BY memberCode ASC, id ASC")
  fun observeMembers(): Flow<List<Member>>

  @Query("SELECT COUNT(*) FROM members")
  suspend fun countMembers(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMember(member: Member): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMembers(members: List<Member>)

  @Update
  suspend fun updateMember(member: Member)

  @Query("DELETE FROM members WHERE id = :id")
  suspend fun deleteMemberById(id: Long)

  // --- Donations ---
  @Query("SELECT * FROM donations ORDER BY createdAt DESC, id DESC")
  fun observeDonations(): Flow<List<Donation>>

  @Query("SELECT COUNT(*) FROM donations")
  suspend fun countDonations(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDonation(donation: Donation): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDonations(donations: List<Donation>)

  @Query("SELECT * FROM donations WHERE id = :id LIMIT 1")
  suspend fun getDonationById(id: Long): Donation?

  @Query("UPDATE members SET totalDonationBdt = COALESCE((SELECT SUM(amountBdt) FROM donations WHERE LOWER(memberCode) = LOWER(:memberCode)), 0), updatedAt = :updatedAt WHERE LOWER(memberCode) = LOWER(:memberCode)")
  suspend fun syncMemberTotalDonation(memberCode: String, updatedAt: Long)

  @Query("UPDATE donations SET status = 'verified', notes = COALESCE(:notes, notes), updatedAt = :updatedAt WHERE id = :id")
  suspend fun verifyDonation(id: Long, notes: String?, updatedAt: Long)

  @Query("DELETE FROM donations WHERE id = :id")
  suspend fun deleteDonationById(id: Long)

  // --- Humanitarian Aid Cases ---
  @Query("SELECT * FROM aid_cases ORDER BY createdAt DESC, id DESC")
  fun observeAidCases(): Flow<List<AidCase>>

  @Query("SELECT COUNT(*) FROM aid_cases")
  suspend fun countAidCases(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAidCase(aidCase: AidCase): Long

  @Query("UPDATE aid_cases SET status = 'approved', updatedAt = :updatedAt WHERE id = :id")
  suspend fun approveAidCase(id: Long, updatedAt: Long)

  @Query("UPDATE aid_cases SET status = 'disbursed', disbursedAmountBdt = :amountBdt, updatedAt = :updatedAt WHERE id = :id")
  suspend fun disburseAidCase(id: Long, amountBdt: Long, updatedAt: Long)

  @Query("DELETE FROM aid_cases WHERE id = :id")
  suspend fun deleteAidCaseById(id: Long)

  // --- Member Contributions per Aid Case ---
  @Query("SELECT * FROM aid_contributions ORDER BY amountBdt DESC, createdAt DESC")
  fun observeAllAidContributions(): Flow<List<AidContribution>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAidContribution(contribution: AidContribution): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAidContributions(contributions: List<AidContribution>)

  @Query("DELETE FROM aid_contributions WHERE id = :id")
  suspend fun deleteAidContributionById(id: Long)

  // --- Meetings & Minutes ---
  @Query("SELECT * FROM meetings ORDER BY createdAt DESC, id DESC")
  fun observeMeetings(): Flow<List<Meeting>>

  @Query("SELECT COUNT(*) FROM meetings")
  suspend fun countMeetings(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMeeting(meeting: Meeting): Long

  @Query("UPDATE meetings SET status = :status, attendeeCount = :attendeeCount, updatedAt = :updatedAt WHERE id = :id")
  suspend fun updateMeetingStatus(id: Long, status: String, attendeeCount: Long, updatedAt: Long)

  @Query("UPDATE meetings SET attendeeCount = (SELECT COUNT(*) FROM meeting_participants WHERE meetingId = :meetingId), updatedAt = :updatedAt WHERE id = :meetingId")
  suspend fun syncMeetingAttendeeCount(meetingId: Long, updatedAt: Long)

  @Query("DELETE FROM meetings WHERE id = :id")
  suspend fun deleteMeetingById(id: Long)

  @Query("SELECT * FROM meeting_minutes WHERE meetingId = :meetingId ORDER BY createdAt ASC, id ASC")
  fun observeMeetingMinutes(meetingId: Long): Flow<List<MeetingMinute>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMeetingMinute(minute: MeetingMinute): Long

  // --- Meeting Participants ---
  @Query("SELECT * FROM meeting_participants WHERE meetingId = :meetingId ORDER BY isHost DESC, isPinned DESC, joinedAt ASC, id ASC")
  fun observeMeetingParticipants(meetingId: Long): Flow<List<MeetingParticipant>>

  @Query("SELECT * FROM meeting_participants WHERE meetingId = :meetingId")
  suspend fun getMeetingParticipantsOnce(meetingId: Long): List<MeetingParticipant>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMeetingParticipant(participant: MeetingParticipant): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMeetingParticipants(participants: List<MeetingParticipant>)

  @Query("UPDATE meeting_participants SET isMuted = :isMuted WHERE id = :id")
  suspend fun updateParticipantMute(id: Long, isMuted: Boolean)

  @Query("UPDATE meeting_participants SET isVideoOn = :isVideoOn WHERE id = :id")
  suspend fun updateParticipantVideo(id: Long, isVideoOn: Boolean)

  @Query("UPDATE meeting_participants SET isHandRaised = :isHandRaised WHERE id = :id")
  suspend fun updateParticipantHand(id: Long, isHandRaised: Boolean)

  @Query("UPDATE meeting_participants SET isPinned = 0 WHERE meetingId = :meetingId")
  suspend fun clearPinnedInMeeting(meetingId: Long)

  @Query("UPDATE meeting_participants SET isPinned = :isPinned WHERE id = :id")
  suspend fun updateParticipantPinned(id: Long, isPinned: Boolean)

  @Query("UPDATE meeting_participants SET isMuted = :isMuted WHERE meetingId = :meetingId AND isHost = 0")
  suspend fun muteAllNonHostParticipants(meetingId: Long, isMuted: Boolean)

  @Query("UPDATE meeting_participants SET isHandRaised = 0 WHERE meetingId = :meetingId")
  suspend fun lowerAllHandsInMeeting(meetingId: Long)

  @Query("DELETE FROM meeting_participants WHERE id = :id AND isHost = 0")
  suspend fun removeMeetingParticipant(id: Long)
}
