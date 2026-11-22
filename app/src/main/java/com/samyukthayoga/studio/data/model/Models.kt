package com.samyukthayoga.studio.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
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

@IgnoreExtraProperties
data class MemberEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mobile: String = "",
    val gender: String = "Female",
    val age: String = "",
    val plan: String = "",
    val status: String = "Active",
    val startDate: String = "",
    val expires: String = "",
    val bodyWeight: String = "",
    val healthConditions: String = "",
    val yogaExperience: String = "",
    val preferredSlot: String = "",
    val customMessage: String = "",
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
        "status" to status.ifBlank { "Active" }.take(30),
        "startDate" to startDate.trim().take(30),
        "expires" to expires.trim().take(40),
        "bodyWeight" to bodyWeight.trim().take(20),
        "healthConditions" to healthConditions.trim().take(300),
        "yogaExperience" to yogaExperience.trim().take(60),
        "preferredSlot" to preferredSlot.trim().take(60),
        "customMessage" to customMessage.trim().take(300),
        "photoUri" to photoUri.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(120),
        "mobile" to mobile.trim().take(30),
        "gender" to gender.ifBlank { "Female" }.take(30),
        "age" to age.trim().take(20),
        "plan" to plan.trim().take(100),
        "status" to status.ifBlank { "Active" }.take(30),
        "startDate" to startDate.trim().take(30),
        "expires" to expires.trim().take(40),
        "bodyWeight" to bodyWeight.trim().take(20),
        "healthConditions" to healthConditions.trim().take(300),
        "yogaExperience" to yogaExperience.trim().take(60),
        "preferredSlot" to preferredSlot.trim().take(60),
        "customMessage" to customMessage.trim().take(300),
        "photoUri" to photoUri.trim().take(500),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@IgnoreExtraProperties
data class AttendanceEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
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
    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "name" to name.trim().take(120),
        "date" to date.trim().take(30),
        "time" to time.trim().take(30),
        "type" to if (type == "Visitor") "Visitor" else "Member",
        "classType" to classType.ifBlank { "General Yoga" }.take(100),
        "method" to method.ifBlank { "Manual" }.take(40),
        "status" to status.ifBlank { "Present" }.take(40),
        "photoUri" to photoUri.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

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

@IgnoreExtraProperties
data class PackageEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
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

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "name" to name.trim().take(100),
        "type" to type.ifBlank { "Monthly Package" }.take(60),
        "duration" to duration.ifBlank { "1 Month" }.take(40),
        "price" to price.ifBlank { "0" }.take(20),
        "discountedPrice" to discountedPrice.trim().take(20),
        "description" to description.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(100),
        "type" to type.ifBlank { "Monthly Package" }.take(60),
        "duration" to duration.ifBlank { "1 Month" }.take(40),
        "price" to price.ifBlank { "0" }.take(20),
        "discountedPrice" to discountedPrice.trim().take(20),
        "description" to description.trim().take(300),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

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
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
