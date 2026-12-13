package com.samyukthayoga.studio.data.model

import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import kotlinx.serialization.Serializable

@Serializable
enum class UserRole {
    ADMIN,
    MANAGER,
    MEMBER
}

@Serializable
data class UserSession(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val mobile: String = "",
    val role: UserRole = UserRole.ADMIN
)

@Immutable
@IgnoreExtraProperties
@Serializable
data class FollowUpNote(
    val id: String = "",
    val category: String = "General",
    val text: String = "",
    val timestamp: String = "",
    val followUpDate: String? = null,
    val completed: Boolean = false
) {
    fun toMap(): Map<String, Any> = buildMap {
        put("id", id)
        put("category", category)
        put("text", text)
        put("timestamp", timestamp)
        followUpDate?.takeIf { it.isNotBlank() }?.let { put("followUpDate", it) }
        put("completed", completed)
    }
}

@Immutable
@IgnoreExtraProperties
@Serializable
data class AssessmentHistoryEntry(
    val id: String = "",
    val date: String = "",
    val trainerName: String = "",
    val fitnessGoals: String = "",
    val trainerAssessment: String = "",
    val fitnessActionPlan: String = "",
    val notes: String = "",
    val sortEpochSeconds: Long = 0L
) {
    fun toMap(): Map<String, Any> = buildMap {
        if (id.isNotBlank()) put("id", id.take(80))
        if (date.isNotBlank()) put("date", date.take(40))
        if (trainerName.isNotBlank()) put("trainerName", trainerName.take(120))
        if (fitnessGoals.isNotBlank()) put("fitnessGoals", fitnessGoals.take(2000))
        if (trainerAssessment.isNotBlank()) put("trainerAssessment", trainerAssessment.take(4000))
        if (fitnessActionPlan.isNotBlank()) put("fitnessActionPlan", fitnessActionPlan.take(4000))
        if (notes.isNotBlank()) put("notes", notes.take(2000))
    }
}

@Immutable
@IgnoreExtraProperties
data class MemberEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mobile: String = "",
    val gender: String = "Female",
    val age: String = "",
    val plan: String = "",
    val packageId: String = "",
    val status: String = "Active",
    val startDate: String = "",
    val expires: String = "",
    val feesPaid: String = "",
    val feesPaidDate: String = "",
    val paymentStatus: String = "",
    val paymentMethod: String = "",
    val paymentNotes: String = "",
    val bodyWeight: String = "",
    val healthConditions: String = "",
    val yogaExperience: String = "",
    val preferredSlot: String = "",
    val customMessage: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val trainerName: String = "",
    val assessmentDate: String = "",
    val fitnessGoals: String = "",
    val trainerAssessment: String = "",
    val fitnessActionPlan: String = "",
    val assessmentHistory: List<AssessmentHistoryEntry> = emptyList(),
    val photoUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "name" to name.trim().take(120),
        "mobile" to mobile.trim().take(30),
        "gender" to gender.ifBlank { "Female" }.take(30),
        "age" to age.trim().take(20),
        "plan" to plan.trim().take(100),
        "packageId" to packageId.trim().take(120),
        "status" to status.ifBlank { "Active" }.take(30),
        "startDate" to startDate.trim().take(30),
        "joiningDate" to startDate.trim().take(30),
        "expires" to expires.trim().take(40),
        "expiryDate" to expires.trim().take(40),
        "feesPaid" to feesPaid.trim().take(40),
        "fee" to feesPaid.trim().take(40),
        "amount" to feesPaid.trim().take(40),
        "feesPaidDate" to feesPaidDate.trim().take(40),
        "paymentDate" to feesPaidDate.trim().take(40),
        "paymentStatus" to paymentStatus.trim().take(40),
        "paymentMethod" to paymentMethod.trim().take(60),
        "paymentNotes" to paymentNotes.trim().take(300),
        "bodyWeight" to bodyWeight.trim().take(20),
        "healthConditions" to healthConditions.trim().take(300),
        "yogaExperience" to yogaExperience.trim().take(60),
        "preferredSlot" to preferredSlot.trim().take(60),
        "customMessage" to customMessage.trim().take(300),
        "branchId" to branchId.trim().take(80),
        "branchName" to branchName.trim().take(120),
        "trainerName" to trainerName.trim().take(120),
        "assessmentDate" to assessmentDate.trim().take(40),
        "fitnessGoals" to fitnessGoals.trim().take(2000),
        "trainerAssessment" to trainerAssessment.trim().take(4000),
        "fitnessActionPlan" to fitnessActionPlan.trim().take(4000),
        "assessmentHistory" to assessmentHistory.take(100).map { it.toMap() },
        "photoUri" to photoUri.trim().take(MemberPhotoUtils.MAX_MEMBER_PHOTO_FIELD_LENGTH),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "mobile" to mobile.trim().take(30),
        "gender" to gender.ifBlank { "Female" }.take(30),
        "age" to age.trim().take(20),
        "plan" to plan.trim().take(100),
        "packageId" to packageId.trim().take(120),
        "status" to status.ifBlank { "Active" }.take(30),
        "startDate" to startDate.trim().take(30),
        "joiningDate" to startDate.trim().take(30),
        "expires" to expires.trim().take(40),
        "expiryDate" to expires.trim().take(40),
        "feesPaid" to feesPaid.trim().take(40),
        "fee" to feesPaid.trim().take(40),
        "amount" to feesPaid.trim().take(40),
        "feesPaidDate" to feesPaidDate.trim().take(40),
        "paymentDate" to feesPaidDate.trim().take(40),
        "paymentStatus" to paymentStatus.trim().take(40),
        "paymentMethod" to paymentMethod.trim().take(60),
        "paymentNotes" to paymentNotes.trim().take(300),
        "bodyWeight" to bodyWeight.trim().take(20),
        "healthConditions" to healthConditions.trim().take(300),
        "yogaExperience" to yogaExperience.trim().take(60),
        "preferredSlot" to preferredSlot.trim().take(60),
        "customMessage" to customMessage.trim().take(300),
        "branchId" to branchId.trim().take(80),
        "branchName" to branchName.trim().take(120),
        "trainerName" to trainerName.trim().take(120),
        "assessmentDate" to assessmentDate.trim().take(40),
        "fitnessGoals" to fitnessGoals.trim().take(2000),
        "trainerAssessment" to trainerAssessment.trim().take(4000),
        "fitnessActionPlan" to fitnessActionPlan.trim().take(4000),
        "assessmentHistory" to assessmentHistory.take(100).map { it.toMap() },
        "photoUri" to photoUri.trim().take(MemberPhotoUtils.MAX_MEMBER_PHOTO_FIELD_LENGTH),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class AttendanceStatus(val label: String) {
    PRESENT("Present"),
    POSTPONED("Postponed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): AttendanceStatus = when (raw.trim().lowercase()) {
            "cancelled", "canceled" -> CANCELLED
            "postponed", "rescheduled" -> POSTPONED
            else -> PRESENT
        }
    }
}

@Immutable
@IgnoreExtraProperties
data class AttendanceEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val name: String = "",
    val date: String = "",
    val time: String = "",
    val type: String = "Member",
    val classType: String = "General Yoga",
    val method: String = "Manual",
    val status: String = "Present",
    val photoUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus
        get() = AttendanceStatus.fromRaw(status)

    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        if (branchId.isNotBlank()) put("branchId", branchId.trim().take(80))
        put("name", name.trim().take(120))
        put("date", date.trim().take(30))
        put("time", time.trim().take(30))
        put("type", if (type == "Visitor") "Visitor" else "Member")
        put("classType", classType.ifBlank { "General Yoga" }.take(100))
        put("method", method.ifBlank { "Manual" }.take(40))
        put("status", status.ifBlank { AttendanceStatus.PRESENT.label }.take(40))
        put("photoUri", MemberPhotoUtils.toCompactAttendancePhotoUri(photoUri))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateStatusMap(newStatus: AttendanceStatus): Map<String, Any> = buildMap {
        put("userId", userId)
        if (branchId.isNotBlank()) put("branchId", branchId.trim().take(80))
        put("name", name.trim().take(120))
        put("date", date.trim().take(30))
        put("time", time.trim().take(30))
        put("type", if (type == "Visitor") "Visitor" else "Member")
        put("classType", classType.ifBlank { "General Yoga" }.take(100))
        put("method", method.ifBlank { "Manual" }.take(40))
        put("status", newStatus.label)
        put("photoUri", MemberPhotoUtils.toCompactAttendancePhotoUri(photoUri))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Immutable
@IgnoreExtraProperties
data class LeadEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val mobile: String = "",
    val gender: String = "Female",
    val age: String = "",
    val bodyWeight: String = "",
    val healthCondition0: String = "",
    val healthCondition1: String = "",
    val trialTime: String = "",
    val yogaExperience: String = "Beginner",
    val trialDate: String = "",
    val status: String = "Pending",
    val priority: Int = 0,
    val hasYogaMat: String = "",
    val bookingId: String = "",
    val passNumber: String = "",
    val source: String = "Direct",
    val notes: List<FollowUpNote> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val fullName: String
        get() = "$firstName $lastName".trim().ifEmpty { "Lead" }

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "firstName" to firstName.trim().ifEmpty { "Guest" }.take(80),
        "lastName" to lastName.trim().take(80),
        "mobile" to mobile.trim().take(30),
        "gender" to gender.ifBlank { "Female" }.take(30),
        "age" to age.trim().take(20),
        "bodyWeight" to bodyWeight.trim().take(20),
        "healthCondition0" to healthCondition0.trim().take(200),
        "healthCondition1" to healthCondition1.trim().take(200),
        "trialTime" to trialTime.trim().take(60),
        "yogaExperience" to yogaExperience.ifBlank { "Beginner" }.take(60),
        "trialDate" to trialDate.trim().take(30),
        "status" to status.ifBlank { "Pending" }.take(40),
        "priority" to priority.coerceIn(0, 5),
        "hasYogaMat" to hasYogaMat.trim().take(60),
        "bookingId" to bookingId.trim().take(40),
        "passNumber" to passNumber.trim().take(40),
        "source" to source.ifBlank { "Direct" }.take(60),
        "notes" to notes.take(50).map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "firstName" to firstName.trim().ifEmpty { "Guest" }.take(80),
        "lastName" to lastName.trim().take(80),
        "mobile" to mobile.trim().take(30),
        "gender" to gender.ifBlank { "Female" }.take(30),
        "age" to age.trim().take(20),
        "bodyWeight" to bodyWeight.trim().take(20),
        "healthCondition0" to healthCondition0.trim().take(200),
        "healthCondition1" to healthCondition1.trim().take(200),
        "trialTime" to trialTime.trim().take(60),
        "yogaExperience" to yogaExperience.ifBlank { "Beginner" }.take(60),
        "trialDate" to trialDate.trim().take(30),
        "status" to status.ifBlank { "Pending" }.take(40),
        "priority" to priority.coerceIn(0, 5),
        "hasYogaMat" to hasYogaMat.trim().take(60),
        "bookingId" to bookingId.trim().take(40),
        "passNumber" to passNumber.trim().take(40),
        "source" to source.ifBlank { "Direct" }.take(60),
        "notes" to notes.take(50).map { it.toMap() },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Immutable
@IgnoreExtraProperties
data class PackageEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val name: String = "",
    val type: String = "Monthly Package",
    val duration: String = "1 Month",
    val price: String = "0",
    val discountedPrice: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val effectivePriceValue: Double
        get() = discountedPrice.toDoubleOrNull()?.takeIf { it > 0.0 }
            ?: price.toDoubleOrNull()
            ?: 0.0

    fun toCreateMap(ownerUid: String): Map<String, Any> = buildMap {
        put("userId", ownerUid)
        if (branchId.isNotBlank()) put("branchId", branchId.trim().take(80))
        put("name", name.trim().take(100))
        put("type", type.ifBlank { "Monthly Package" }.take(60))
        put("duration", duration.ifBlank { "1 Month" }.take(40))
        put("price", price.ifBlank { "0" }.take(20))
        put("discountedPrice", discountedPrice.trim().take(20))
        put("description", description.trim().take(300))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        if (branchId.isNotBlank()) put("branchId", branchId.trim().take(80))
        put("name", name.trim().take(100))
        put("type", type.ifBlank { "Monthly Package" }.take(60))
        put("duration", duration.ifBlank { "1 Month" }.take(40))
        put("price", price.ifBlank { "0" }.take(20))
        put("discountedPrice", discountedPrice.trim().take(20))
        put("description", description.trim().take(300))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Immutable
@IgnoreExtraProperties
data class YogaClassEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val instructor: String = "",
    val startTime: String = "",
    val days: List<String> = emptyList(),
    val capacity: Int = 20,
    val enrolled: Int = 0,
    val status: String = "Active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "name" to name.trim().take(100),
        "instructor" to instructor.trim().take(100),
        "startTime" to startTime.trim().take(30),
        "days" to days.take(7),
        "capacity" to capacity.coerceIn(1, 500),
        "enrolled" to enrolled.coerceIn(0, 500),
        "status" to status.ifBlank { "Active" }.take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(100),
        "instructor" to instructor.trim().take(100),
        "startTime" to startTime.trim().take(30),
        "days" to days.take(7),
        "capacity" to capacity.coerceIn(1, 500),
        "enrolled" to enrolled.coerceIn(0, 500),
        "status" to status.ifBlank { "Active" }.take(30),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Immutable
@IgnoreExtraProperties
data class ClassScheduleEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val classType: String = "",
    val coach: String = "",
    val day: String = "",
    val startTime: String = "",
    val endTime: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "classType" to classType.trim().take(100),
        "coach" to coach.trim().take(100),
        "day" to day.trim().take(20),
        "startTime" to startTime.trim().take(20),
        "endTime" to endTime.trim().take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Immutable
@IgnoreExtraProperties
data class BranchEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val branchId: String = "",
    val code: String = "",
    val name: String = "",
    val address: String = "",
    val city: String = "",
    val phone: String = "",
    val email: String = "",
    val primary: Boolean = false,
    val active: Boolean = true,
    val managerNote: String = ""
) {
    val effectiveBranchId: String
        get() = branchId.ifBlank { id }
}

@Immutable
@IgnoreExtraProperties
data class StudioSettingsEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val centerName: String = "Samyuktha Yoga",
    val slogan: String = "Realign, transform and thrive",
    val email: String = "contact@samyukthayoga.com",
    val phone: String = "+91 98765 43210",
    val website: String = "www.samyukthayoga.com",
    val trialBookingUrl: String = "https://samyukthayoga.com/book-a-free-trial/",
    val trialLeadsFeedUrl: String = "",
    val externalLeadsProjectId: String = "",
    val externalLeadsApiKey: String = "",
    val externalLeadsDatabaseId: String = "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb",
    val externalLeadsCollection: String = "trial_bookings",
    val logoUri: String = "",
    val currency: String = "INR",
    val activeRole: String = "ADMIN",
    val seeded: Boolean = false,
    val multiBranchMigrated: Boolean = false,
    val defaultBranchId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String, seededValue: Boolean): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "centerName" to centerName.ifBlank { "Samyuktha Yoga" }.take(100),
        "slogan" to slogan.take(200),
        "email" to email.take(120),
        "phone" to phone.take(40),
        "website" to website.take(160),
        "trialBookingUrl" to trialBookingUrl.ifBlank { "https://samyukthayoga.com/book-a-free-trial/" }.take(500),
        "trialLeadsFeedUrl" to trialLeadsFeedUrl.take(500),
        "externalLeadsProjectId" to externalLeadsProjectId.trim().take(160),
        "externalLeadsApiKey" to externalLeadsApiKey.trim().take(200),
        "externalLeadsDatabaseId" to externalLeadsDatabaseId.trim().ifBlank { "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb" }.take(160),
        "externalLeadsCollection" to externalLeadsCollection.trim().ifBlank { "trial_bookings" }.take(120),
        "logoUri" to logoUri.take(500),
        "currency" to if (currency in listOf("INR", "USD", "EUR", "GBP")) currency else "INR",
        "activeRole" to if (activeRole in listOf("ADMIN", "MANAGER", "MEMBER")) activeRole else "ADMIN",
        "seeded" to seededValue,
        "multiBranchMigrated" to multiBranchMigrated,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "centerName" to centerName.ifBlank { "Samyuktha Yoga" }.take(100),
        "slogan" to slogan.take(200),
        "email" to email.take(120),
        "phone" to phone.take(40),
        "website" to website.take(160),
        "trialBookingUrl" to trialBookingUrl.ifBlank { "https://samyukthayoga.com/book-a-free-trial/" }.take(500),
        "trialLeadsFeedUrl" to trialLeadsFeedUrl.take(500),
        "externalLeadsProjectId" to externalLeadsProjectId.trim().take(160),
        "externalLeadsApiKey" to externalLeadsApiKey.trim().take(200),
        "externalLeadsDatabaseId" to externalLeadsDatabaseId.trim().ifBlank { "ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb" }.take(160),
        "externalLeadsCollection" to externalLeadsCollection.trim().ifBlank { "trial_bookings" }.take(120),
        "logoUri" to logoUri.take(500),
        "currency" to if (currency in listOf("INR", "USD", "EUR", "GBP")) currency else "INR",
        "activeRole" to if (activeRole in listOf("ADMIN", "MANAGER", "MEMBER")) activeRole else "ADMIN",
        "seeded" to seeded,
        "multiBranchMigrated" to multiBranchMigrated,
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Immutable
@IgnoreExtraProperties
data class StudyMaterialEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val category: String = "Asana Alignment",
    val mediaType: String = "IMAGE",
    val mediaUrl: String = "",
    val thumbnailUrl: String = "",
    val durationLabel: String = "",
    val level: String = "",
    val author: String = "",
    val branchId: String = "",
    val published: Boolean = true,
    val featured: Boolean = false,
    val sortOrder: Int = 0,
    val sourceKind: String = "CLOUD_LINK",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(ownerUid: String): Map<String, Any> {
        val normalizedType = when (mediaType.trim().uppercase()) {
            "VIDEO", "IMAGE", "AUDIO", "ARTICLE", "GUIDE" -> mediaType.trim().uppercase()
            "PDF", "DOC", "DOCUMENT" -> "ARTICLE"
            else -> "IMAGE"
        }
        return mapOf(
            "userId" to ownerUid,
            "title" to title.trim().ifEmpty { "Study Material" }.take(140),
            "subtitle" to subtitle.trim().take(240),
            "description" to description.trim().take(4000),
            "category" to category.trim().ifEmpty { "Asana Alignment" }.take(60),
            "mediaType" to normalizedType,
            "mediaUrl" to mediaUrl.trim().take(1000),
            "thumbnailUrl" to thumbnailUrl.trim().take(1000),
            "durationLabel" to durationLabel.trim().take(40),
            "level" to level.trim().take(60),
            "author" to author.trim().take(120),
            "branchId" to branchId.trim().take(80),
            "published" to published,
            "featured" to featured,
            "sortOrder" to sortOrder,
            "sourceKind" to if (sourceKind == "DEVICE_UPLOAD") "DEVICE_UPLOAD" else "CLOUD_LINK",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Immutable
@IgnoreExtraProperties
data class MindfulnessMaterialEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val guidanceScript: String = "",
    val category: String = "Guided Meditation",
    val mediaType: String = "AUDIO",
    val mediaUrl: String = "",
    val thumbnailUrl: String = "",
    val durationLabel: String = "",
    val instructor: String = "",
    val postureCue: String = "",
    val sanskritTag: String = "",
    val level: String = "",
    val branchId: String = "",
    val published: Boolean = true,
    val featured: Boolean = false,
    val sortOrder: Int = 0,
    val sourceKind: String = "CLOUD_LINK",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@IgnoreExtraProperties
data class MemberPaymentEntity(
    val id: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val memberMobile: String = "",
    val packageId: String = "",
    val packageName: String = "",
    val amountPaid: String = "",
    val currency: String = "",
    val paidDate: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val paymentMethod: String = "",
    val paymentStatus: String = "",
    val receiptRef: String = "",
    val sortEpochSeconds: Long = 0L,
    val source: String = ""
)

@Immutable
data class ResolvedMembershipPackageSummary(
    val packageName: String = "Studio Membership",
    val feesPaidDisplay: String = "Pending",
    val feesPaidDateDisplay: String = "Not recorded",
    val startDateDisplay: String = "Recorded",
    val endDateDisplay: String = "Ongoing",
    val rawEndDateForExpiry: String = "",
    val paymentDetailsDisplay: String = "",
    val paymentStatusLabel: String = "",
    val isFromPackageRateFallback: Boolean = false
)

