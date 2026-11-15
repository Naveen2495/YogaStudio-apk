package com.samyukthayoga.studio.data.repository

import com.google.common.truth.Truth.assertThat
import com.google.firebase.firestore.FirebaseFirestoreException
import com.samyukthayoga.studio.base.FirestoreEmulatorTestBase
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.FollowUpNote
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.UserRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Test
import java.util.UUID
import kotlin.test.assertFailsWith

class StudioRepositoryRuleTest : FirestoreEmulatorTestBase() {

    private val studioId = StudioRepository.DEFAULT_STUDIO_ID

    @Test
    fun ensureSeededForStudio_seedsProfileAndCollections() = runBlocking {
        val repository = StudioRepository(context, firestore, studioId)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.ensureSeededForStudio(studioId)
        }

        val settings = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeSettings(studioId).first { it.seeded }
        }
        assertThat(settings.userId).isEqualTo(studioId)
        assertThat(settings.seeded).isTrue()

        val members = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeMembers(studioId).first { it.isNotEmpty() }
        }
        assertThat(members).isNotEmpty()

        val packages = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observePackages(studioId).first { it.isNotEmpty() }
        }
        assertThat(packages).isNotEmpty()
    }

    @Test
    fun saveAndObserveMember_emitsRealtimeUpdates() = runBlocking {
        val repository = StudioRepository(context, firestore, studioId)
        val uniqueSuffix = UUID.randomUUID().toString().take(8)
        val memberName = "Aarav $uniqueSuffix"

        val savedId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveMember(
                MemberEntity(
                    id = "",
                    name = memberName,
                    mobile = "9876500111",
                    gender = "Male",
                    plan = "Monthly Standard",
                    status = "Active",
                    startDate = "2026-11-01",
                    expires = "2026-12-01"
                )
            )
        }
        assertThat(savedId).isNotEmpty()

        val emitted = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeMembers(studioId).first { list -> list.any { it.id == savedId } }
        }
        val created = emitted.first { it.id == savedId }
        assertThat(created.name).isEqualTo(memberName)

        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveMember(created.copy(status = "Paused"))
        }
        val updatedList = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeMembers(studioId).first { list ->
                list.any { it.id == savedId && it.status == "Paused" }
            }
        }
        assertThat(updatedList.first { it.id == savedId }.status).isEqualTo("Paused")
    }

    @Test
    fun saveLeadAddNoteAndConvert_succeeds() = runBlocking {
        val repository = StudioRepository(context, firestore, studioId)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.ensureSeededForStudio(studioId)
        }

        val uniquePhone = "9900${(100000..999999).random()}"
        val leadId = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveLead(
                LeadEntity(
                    id = "",
                    firstName = "Meera",
                    lastName = "Nair",
                    mobile = uniquePhone,
                    status = "Pending",
                    priority = 4,
                    trialDate = "2026-11-18",
                    hasYogaMat = "No, borrow studio mat"
                )
            )
        }
        assertThat(leadId).isNotEmpty()

        val storedLead = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeLeads(studioId).first { list -> list.any { it.id == leadId } }
        }.first { it.id == leadId }

        val afterNote = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.addLeadNote(
                storedLead,
                FollowUpNote(
                    id = "note_${UUID.randomUUID().toString().take(8)}",
                    category = "Call",
                    text = "Confirmed morning slot",
                    timestamp = "2026-11-15 09:00"
                )
            )
        }
        assertThat(afterNote.notes).hasSize(1)

        val convertedMember = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.convertLeadToMember(afterNote)
        }
        assertThat(convertedMember.id).isNotEmpty()
        assertThat(convertedMember.mobile).isEqualTo(uniquePhone)
    }

    @Test
    fun switchWorkspaceRole_andSaveAttendance_succeeds() = runBlocking {
        val repository = StudioRepository(context, firestore, studioId)
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.ensureSeededForStudio(studioId)
            repository.switchWorkspaceRole(UserRole.MANAGER)
        }

        val settings = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeSettings(studioId).first { it.activeRole == "MANAGER" }
        }
        assertThat(settings.activeRole).isEqualTo("MANAGER")

        val attendanceId = "att_${UUID.randomUUID().toString().take(8)}"
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.saveAttendanceBatch(
                listOf(
                    AttendanceEntity(
                        id = attendanceId,
                        name = "Sarah Jenkins",
                        date = "2026-11-15",
                        time = "07:05 AM",
                        type = "Member",
                        classType = "Morning Hatha Yoga",
                        method = "Manual",
                        status = "Present"
                    )
                )
            )
        }

        val attendanceList = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeAttendance(studioId).first { list -> list.any { it.id == attendanceId } }
        }
        assertThat(attendanceList.map { it.id }).contains(attendanceId)
    }

    @Test
    fun disallowedWorkspace_andLegacyUsersPath_failWithPermissionDenied() = runBlocking {
        val rogueRepo = StudioRepository(context, firestore, "rogue_studio")

        val rogueReadEx = assertFailsWith<Exception> {
            withTimeout(FLOW_TIMEOUT_MS) { rogueRepo.observeMembers("rogue_studio").first() }
        }
        val readFirestoreEx = checkNotNull(rogueReadEx.unwrapFirestoreException()) {
            "Expected FirebaseFirestoreException, got $rogueReadEx"
        }
        assertThat(readFirestoreEx.code).isEqualTo(FirebaseFirestoreException.Code.PERMISSION_DENIED)

        val rogueWriteEx = assertFailsWith<Exception> {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                rogueRepo.saveMember(
                    MemberEntity(
                        id = "",
                        name = "Rogue Member",
                        mobile = "9876543219",
                        gender = "Female",
                        plan = "Monthly Standard",
                        status = "Active"
                    )
                )
            }
        }
        val writeFirestoreEx = checkNotNull(rogueWriteEx.unwrapFirestoreException()) {
            "Expected FirebaseFirestoreException, got $rogueWriteEx"
        }
        assertThat(writeFirestoreEx.code).isEqualTo(FirebaseFirestoreException.Code.PERMISSION_DENIED)

        val legacyUsersEx = assertFailsWith<FirebaseFirestoreException> {
            withTimeout(DEFAULT_TIMEOUT_MS) {
                firestore.collection("users")
                    .document("random_uid")
                    .collection("members")
                    .get()
                    .await()
            }
        }
        assertThat(legacyUsersEx.code).isEqualTo(FirebaseFirestoreException.Code.PERMISSION_DENIED)
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 8000L
        const val FLOW_TIMEOUT_MS = 4000L
    }
}
