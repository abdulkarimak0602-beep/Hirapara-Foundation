package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AdminPreferences
import com.example.data.local.FoundationDatabase
import com.example.data.model.AidContribution
import com.example.data.model.Donation
import com.example.data.model.FoundationLabels
import com.example.data.model.Member
import com.example.ui.components.aggregateAidContributions
import com.example.ui.components.countryFlagEmoji
import com.example.ui.components.createMemberIdCardBitmap
import com.example.util.AidCaseImageExporter
import com.example.util.AppUpdateChecker
import com.example.util.MemberSearchHelper
import com.example.util.MembersImageExporter
import com.example.util.RemoteAppVersion
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FoundationDatabaseTest {

  private lateinit var db: FoundationDatabase
  private lateinit var repository: FoundationRepository
  private lateinit var prefsFile: File

  @Before
  fun setUp() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    db = Room.inMemoryDatabaseBuilder(context, FoundationDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    prefsFile = File.createTempFile("test_admin_prefs", ".preferences_pb", context.cacheDir)
    val dataStore = PreferenceDataStoreFactory.create(produceFile = { prefsFile })
    repository = FoundationRepository(db.foundationDao(), AdminPreferences(dataStore))
  }

  @After
  fun tearDown() {
    db.close()
    prefsFile.delete()
  }

  @Test
  fun `ensureSeeded loads all 27 CSV members donations and default host meeting`() = runTest {
    repository.ensureSeeded()
    repository.ensureSeeded()

    val members = repository.observeMembers().first()
    val donations = repository.observeDonations().first()
    val meetings = repository.observeMeetings().first()

    assertEquals(27, members.size)
    assertEquals("MEM-001", members.first().memberCode)
    assertEquals("আর এস ইব্রাহিম", members.first().fullName)
    assertEquals(50000L, members.first().totalDonationBdt)
    assertEquals("MEM-013", members[12].memberCode)
    assertEquals("সাহেদ আলম", members[12].fullName)
    assertEquals("MEM-027", members.last().memberCode)
    assertEquals("মুজিবুর রহমান ফরহাদ", members.last().fullName)

    assertEquals(2, donations.size)
    assertEquals(85000L, donations.sumOf { it.amountBdt })

    assertEquals(1, meetings.size)
    val participants = repository.observeMeetingParticipants(meetings.first().id).first()
    assertEquals(1, participants.size)
    assertTrue(participants.first().isHost)
    assertEquals("এডমিন (সঞ্চালক)", participants.first().displayName)
  }

  @Test
  fun `general mode blocks writes and admin mode unlocks CRUD with PIN`() = runTest {
    repository.ensureSeeded()
    assertFalse(repository.isAdminMode.first())

    val blockedResult =
      repository.createMember(
        Member(
          memberCode = "MEM-028",
          fullName = "টেস্ট সদস্য",
          country = "UAE",
          phone = "+971500000000",
          villageArea = "হীরাপাড়া",
        )
      )
    assertTrue(blockedResult.isFailure)
    assertEquals(27, repository.observeMembers().first().size)

    assertFalse(repository.unlockAdmin("0000"))
    assertFalse(repository.isAdminMode.first())

    assertTrue(repository.unlockAdmin("2026"))
    assertTrue(repository.isAdminMode.first())

    val createdId =
      repository.createMember(
        Member(
          memberCode = "MEM-028",
          fullName = "নতুন প্রবাসী সদস্য",
          fatherName = "আবুল কালাম",
          houseName = "হীরাপাড়া বাড়ি",
          role = "সিনিয়র সদস্য (Senior Member)",
          country = "Qatar",
          city = "দোহা",
          phone = "+97450001111",
          villageArea = "হীরাপাড়া, সন্দ্বীপ",
          totalDonationBdt = 10000L,
        )
      ).getOrThrow()

    var members = repository.observeMembers().first()
    assertEquals(28, members.size)
    val inserted = members.first { it.id == createdId }
    assertEquals("MEM-028", inserted.memberCode)

    repository.updateMember(inserted.copy(fullName = "সংশোধিত প্রবাসী সদস্য")).getOrThrow()
    members = repository.observeMembers().first()
    assertEquals("সংশোধিত প্রবাসী সদস্য", members.first { it.id == createdId }.fullName)

    repository.deleteMember(createdId).getOrThrow()
    assertEquals(27, repository.observeMembers().first().size)

    repository.lockAdmin()
    assertFalse(repository.isAdminMode.first())
  }

  @Test
  fun `meeting room has default admin host and admin can add and manage members`() = runTest {
    repository.ensureSeeded()
    val members = repository.observeMembers().first()
    val meeting = repository.observeMeetings().first().first()

    // General mode cannot add members to meeting room
    val blockedAdd = repository.addMembersToMeeting(meeting.id, members.take(2))
    assertTrue(blockedAdd.isFailure)

    // Unlock Admin
    assertTrue(repository.unlockAdmin("2026"))
    val addedCount = repository.addMembersToMeeting(meeting.id, members.take(2)).getOrThrow()
    assertEquals(2, addedCount)

    // Duplicate add adds 0
    val dupCount = repository.addMembersToMeeting(meeting.id, members.take(2)).getOrThrow()
    assertEquals(0, dupCount)

    var participants = repository.observeMeetingParticipants(meeting.id).first()
    assertEquals(3, participants.size)
    val host = participants.first { it.isHost }
    val memberParticipant = participants.first { !it.isHost }

    // Default host cannot be removed
    val removeHost = repository.removeParticipantFromMeeting(meeting.id, host)
    assertTrue(removeHost.isFailure)

    // Admin can mute/unmute, pin, and remove non-host members
    repository.toggleParticipantMute(memberParticipant).getOrThrow()
    repository.pinParticipant(meeting.id, memberParticipant.id, true).getOrThrow()
    repository.removeParticipantFromMeeting(meeting.id, memberParticipant).getOrThrow()

    participants = repository.observeMeetingParticipants(meeting.id).first()
    assertEquals(2, participants.size)
  }

  @Test
  fun `adding and deleting member donation syncs member totalDonationBdt`() = runTest {
    repository.ensureSeeded()
    assertTrue(repository.unlockAdmin("2026"))

    val targetBefore = repository.observeMembers().first().first { it.memberCode == "MEM-002" }
    assertEquals(0L, targetBefore.totalDonationBdt)

    val donationId =
      repository.createDonation(
        Donation(
          memberCode = "MEM-002",
          donorName = targetBefore.fullName,
          amountBdt = 15000L,
          category = "monthly_subscription",
          paymentMethod = "বিকাশ",
          dateLabel = "২০২৬-১১-১৭",
          status = "verified",
        )
      ).getOrThrow()

    val targetAfterAdd = repository.observeMembers().first().first { it.memberCode == "MEM-002" }
    assertEquals(15000L, targetAfterAdd.totalDonationBdt)

    // Deleting donation syncs member total back to 0
    repository.deleteDonation(donationId).getOrThrow()
    val targetAfterDelete = repository.observeMembers().first().first { it.memberCode == "MEM-002" }
    assertEquals(0L, targetAfterDelete.totalDonationBdt)
  }

  @Test
  fun `ongoing and disbursed aid columns have member contributions and admin can add more`() = runTest {
    repository.ensureSeeded()

    val aidCases = repository.observeAidCases().first()
    val ongoing = aidCases.filter { it.status != "disbursed" }
    val completed = aidCases.filter { it.status == "disbursed" }
    assertEquals(2, ongoing.size)
    assertEquals(2, completed.size)

    val contributions = repository.observeAidContributions().first()
    val ongoingContribs = contributions.filter { c -> ongoing.any { it.id == c.aidCaseId } }
    val completedContribs = contributions.filter { c -> completed.any { it.id == c.aidCaseId } }
    assertTrue(ongoingContribs.isNotEmpty())
    assertTrue(completedContribs.isNotEmpty())

    // General mode cannot add contribution
    val blocked =
      repository.addAidContribution(
        AidContribution(
          aidCaseId = ongoing.first().id,
          memberCode = "MEM-005",
          memberName = "আবু সুফিয়ান",
          amountBdt = 5000L,
        )
      )
    assertTrue(blocked.isFailure)

    // Admin can add contribution and aggregation includes it
    assertTrue(repository.unlockAdmin("2026"))
    val newId =
      repository.addAidContribution(
        AidContribution(
          aidCaseId = ongoing.first().id,
          memberCode = "MEM-005",
          memberName = "আবু সুফিয়ান",
          amountBdt = 5000L,
        )
      ).getOrThrow()

    val updatedOngoingContribs =
      repository.observeAidContributions().first().filter { c -> ongoing.any { it.id == c.aidCaseId } }
    val aggregated = aggregateAidContributions(updatedOngoingContribs)
    assertTrue(aggregated.any { it.memberCode == "MEM-005" && it.totalAmountBdt == 5000L })

    repository.deleteAidContribution(newId).getOrThrow()
  }

  @Test
  fun `aid list chart aggregation groups and sorts ongoing and completed contributions`() = runTest {
    repository.ensureSeeded()
    val aidCases = repository.observeAidCases().first()
    val ongoingIds = aidCases.filter { it.status != "disbursed" }.map { it.id }.toSet()
    val completedIds = aidCases.filter { it.status == "disbursed" }.map { it.id }.toSet()
    val ongoingId = ongoingIds.first()
    val baseContributions = repository.observeAidContributions().first()
    val extraContributions =
      (1..5).map { idx ->
        AidContribution(
          id = 1000L + idx,
          aidCaseId = ongoingId,
          memberCode = "MEM-${100 + idx}",
          memberName = "প্রবাসী সদস্য $idx",
          amountBdt = 1000L * idx,
          dateLabel = "২০২৬-১২-০৮",
        )
      }
    val all = baseContributions + extraContributions

    val ongoingShares = aggregateAidContributions(all.filter { it.aidCaseId in ongoingIds })
    val completedShares = aggregateAidContributions(all.filter { it.aidCaseId in completedIds })

    assertTrue(ongoingShares.isNotEmpty())
    assertTrue(completedShares.isNotEmpty())
    // Descending order by totalAmountBdt
    assertTrue(
      ongoingShares.zipWithNext().all { (a, b) -> a.totalAmountBdt >= b.totalAmountBdt }
    )
    assertTrue(
      completedShares.zipWithNext().all { (a, b) -> a.totalAmountBdt >= b.totalAmountBdt }
    )
  }

  @Test
  fun `member bloodGroup emergencyContact joinDate persist and country flags map properly`() = runTest {
    repository.ensureSeeded()
    assertTrue(repository.unlockAdmin("2026"))

    val createdId =
      repository.createMember(
        Member(
          memberCode = "MEM-099",
          fullName = "নুরুল আফসার",
          role = "Advisor (উপদেষ্টা)",
          country = "Oman",
          villageArea = "হীরাপাড়া",
          phone = "+968 9838 7729",
          email = "abdur@example.com",
          bloodGroup = "B+",
          emergencyContact = "+8801811223344",
          joinDate = "2026-10-25",
          monthlyFeeBdt = 1000L,
        )
      ).getOrThrow()

    val saved = repository.observeMembers().first().first { it.id == createdId }
    assertEquals("B+", saved.bloodGroup)
    assertEquals("+8801811223344", saved.emergencyContact)
    assertEquals("2026-10-25", saved.joinDate)
    assertEquals(1000L, saved.monthlyFeeBdt)
    assertEquals("🇴🇲", countryFlagEmoji(saved.country))
    assertEquals("🇦🇪", countryFlagEmoji("UAE"))
    assertEquals("🇸🇦", countryFlagEmoji("Saudi Arabia"))

    repository.deleteMember(createdId).getOrThrow()
  }

  @Test
  fun `compact members list and single aid case export generate tall mobile screen bitmaps`() = runTest {
    repository.ensureSeeded()
    val context = ApplicationProvider.getApplicationContext<Context>()
    val members = repository.observeMembers().first()
    val aidCases = repository.observeAidCases().first()
    val contributions = repository.observeAidContributions().first()

    assertEquals("সভাপতি", FoundationLabels.compactRoleLabel("সভাপতি (President)"))
    assertEquals("উপদেষ্টা", FoundationLabels.compactRoleLabel("Advisor (উপদেষ্টা)"))
    assertEquals(
      "সহ দুর্যোগ ও ত্রাণ সম্পাদক",
      FoundationLabels.compactRoleLabel("সহ দুর্যোগ ও ত্রাণ সম্পাদক (Assistant Disaster & Relief Secretary)"),
    )

    val membersBitmap = MembersImageExporter.createCompactMembersListBitmap(context, members)
    assertEquals(MembersImageExporter.IMAGE_WIDTH, membersBitmap.width)
    assertTrue(
      "Expected 27 members to fit cleanly in a tall mobile portrait bitmap, got height=${membersBitmap.height}",
      membersBitmap.height in 1800..2500,
    )

    val targetAid = aidCases.first()
    val targetContributions = contributions.filter { it.aidCaseId == targetAid.id }
    val aidBitmap = AidCaseImageExporter.createAidCaseBitmap(context, targetAid, targetContributions)
    assertEquals(AidCaseImageExporter.IMAGE_WIDTH, aidBitmap.width)
    assertTrue(aidBitmap.height >= 680)

    val idCardBitmap = createMemberIdCardBitmap(context, members.first())
    assertEquals(1200, idCardBitmap.width)
    assertEquals(740, idCardBitmap.height)
  }

  @Test
  fun `member search handles Bengali Unicode normalization digits Banglish and multi-token queries`() =
    runTest {
      repository.ensureSeeded()
      val members = repository.observeMembers().first()

      // Decomposed Bengali "রিয়াদ" matches precomposed "মোঃ রিয়াদ" (MEM-012)
      val riyadBn = MemberSearchHelper.filterAndRankMembers(members, "রিয়াদ")
      assertTrue(riyadBn.any { it.memberCode == "MEM-012" })

      // Bengali and ASCII numbers match MEM-012 first
      assertEquals("MEM-012", MemberSearchHelper.filterAndRankMembers(members, "১২").first().memberCode)
      assertEquals("MEM-012", MemberSearchHelper.filterAndRankMembers(members, "12").first().memberCode)

      // Banglish queries work naturally
      assertEquals("MEM-001", MemberSearchHelper.filterAndRankMembers(members, "ibrahim").first().memberCode)
      assertEquals("MEM-012", MemberSearchHelper.filterAndRankMembers(members, "riyad").first().memberCode)
      assertTrue(MemberSearchHelper.filterAndRankMembers(members, "karim").any { it.memberCode == "MEM-006" })
      assertTrue(MemberSearchHelper.filterAndRankMembers(members, "mahfuz").any { it.memberCode == "MEM-002" })

      // Multi-token search across name + father/house
      val multi = MemberSearchHelper.filterAndRankMembers(members, "রহিম ইব্রাহিম")
      assertEquals(1, multi.size)
      assertEquals("MEM-001", multi.first().memberCode)
    }

  @Test
  fun `app update checker parses GitHub releases and version json and compares versions`() = runTest {
    val slugTargets = AppUpdateChecker.normalizeFeedTargets("https://github.com/karim/hirapara-app.git")
    assertEquals(3, slugTargets.size)
    assertTrue(slugTargets.first().isGitHubApi)
    assertEquals("https://api.github.com/repos/karim/hirapara-app/releases/latest", slugTargets.first().url)

    val treeTargets = AppUpdateChecker.normalizeFeedTargets("0602-beep/Hirapara-Foundation/tree/main")
    assertEquals(3, treeTargets.size)
    assertEquals("https://api.github.com/repos/0602-beep/Hirapara-Foundation/releases/latest", treeTargets[0].url)
    assertEquals("https://raw.githubusercontent.com/0602-beep/Hirapara-Foundation/main/version.json", treeTargets[1].url)

    val blobTargets =
      AppUpdateChecker.normalizeFeedTargets("https://github.com/0602-beep/Hirapara-Foundation/blob/main/version.json")
    assertEquals("https://raw.githubusercontent.com/0602-beep/Hirapara-Foundation/main/version.json", blobTargets.first().url)

    val ghJson =
      """
      {
        "tag_name": "v1.3",
        "body": "নতুন সার্চ ও আপডেট ফিচার (versionCode: 4)",
        "html_url": "https://github.com/karim/hirapara-app/releases/tag/v1.3",
        "assets": [
          { "browser_download_url": "https://github.com/karim/hirapara-app/releases/download/v1.3/app.apk" }
        ]
      }
      """.trimIndent()
    val parsedGh = AppUpdateChecker.parseGitHubReleaseJson(ghJson)!!
    assertEquals("1.3", parsedGh.versionName)
    assertEquals(4, parsedGh.versionCode)
    assertTrue(parsedGh.downloadUrl.endsWith(".apk"))
    assertTrue(AppUpdateChecker.isUpdateAvailable(2, "1.1", parsedGh))
    assertFalse(AppUpdateChecker.isUpdateAvailable(4, "1.3", parsedGh))

    val versionJson =
      """
      {
        "versionCode": 3,
        "versionName": "1.2",
        "downloadUrl": "https://example.com/hirapara.apk",
        "releaseNotes": "বাগ ফিক্স",
        "forceUpdate": true
      }
      """.trimIndent()
    val parsedJson = AppUpdateChecker.parseVersionJson(versionJson)!!
    assertTrue(AppUpdateChecker.isUpdateAvailable(2, "1.1", parsedJson))
    assertFalse(AppUpdateChecker.isUpdateAvailable(3, "1.2", parsedJson))
    assertTrue(parsedJson.forceUpdate)

    // Snooze & update source persistence in repository
    assertTrue(repository.unlockAdmin("2026"))
    repository.setUpdateSource("karim/hirapara-app").getOrThrow()
    assertEquals("karim/hirapara-app", repository.getUpdateSource())
    repository.dismissUpdateVersion(3, "1.2")
    assertEquals(3 to "1.2", repository.getDismissedUpdateVersion())
    repository.setUpdateSource("karim/hirapara-app-v2").getOrThrow()
    assertEquals(0 to "", repository.getDismissedUpdateVersion())
  }
}
