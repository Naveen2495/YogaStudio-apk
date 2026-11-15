package com.samyukthayoga.studio.data.local

import android.content.Context
import com.samyukthayoga.studio.data.model.ClassScheduleEntity
import com.samyukthayoga.studio.data.model.FollowUpNote
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.model.StudioSettingsEntity
import com.samyukthayoga.studio.data.model.YogaClassEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import java.time.LocalDate

@Serializable
private data class RawZohoLead(
    val id: Long,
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
    val hasYogaMat: JsonElement? = null,
    val bookingId: String = "",
    val passNumber: String = "",
    val source: String = "Zoho Form",
    val notes: List<FollowUpNote> = emptyList()
)

object SeedDataProvider {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val allowedLeadStatuses = setOf(
        "Pending",
        "Trial Completed",
        "Trial Postponed",
        "Membership Purchased",
        "Not Interested"
    )

    val defaultSettings = StudioSettingsEntity()

    val defaultPackages = listOf(
        PackageEntity("pkg_1", "", "Monthly Standard", "Monthly Package", "1 Month", "3500", "3000", "Unlimited standard morning & evening yoga classes for 1 month."),
        PackageEntity("pkg_2", "", "Quarterly Wellness", "Quarterly Package", "3 Months", "9500", "8500", "Full access to all classes + monthly posture assessment."),
        PackageEntity("pkg_3", "", "Annual Premium", "Annual Package", "1 Year", "30000", "27000", "VIP all-inclusive year-round access with personal consultations."),
        PackageEntity("pkg_4", "", "10-Class Pass", "Class Pack", "10 Sessions", "4000", "3600", "Flexible 10 sessions pass valid for 60 days."),
        PackageEntity("pkg_5", "", "Drop in session", "Drop in session", "1 Session", "500", "", "Single class pass for visitors and trial follow-ups.")
    )

    val defaultClasses = listOf(
        YogaClassEntity("class_1", "", "Morning Hatha Yoga", "Priya Sharma", "07:00", listOf("Mon", "Wed", "Fri"), 20, 8, "Active"),
        YogaClassEntity("class_2", "", "Vinyasa Flow", "Rahul Verma", "08:30", listOf("Tue", "Thu", "Sat"), 18, 12, "Active"),
        YogaClassEntity("class_3", "", "Evening Power Yoga", "Ananya Patel", "18:00", listOf("Mon", "Wed", "Fri"), 22, 15, "Active"),
        YogaClassEntity("class_4", "", "Pranayama & Meditation", "Swami Shanti", "19:15", listOf("Tue", "Thu"), 25, 10, "Active"),
        YogaClassEntity("class_5", "", "Weekend Gentle Restorative", "Priya Sharma", "08:00", listOf("Sat", "Sun"), 20, 6, "Active")
    )

    val defaultSchedules = listOf(
        ClassScheduleEntity("sched_101_Monday", "", "Morning Hatha Yoga", "Priya Sharma", "Monday", "07:00", "08:00"),
        ClassScheduleEntity("sched_101_Wednesday", "", "Morning Hatha Yoga", "Priya Sharma", "Wednesday", "07:00", "08:00"),
        ClassScheduleEntity("sched_101_Friday", "", "Morning Hatha Yoga", "Priya Sharma", "Friday", "07:00", "08:00"),
        ClassScheduleEntity("sched_102_Tuesday", "", "Vinyasa Flow", "Rahul Verma", "Tuesday", "08:30", "09:30"),
        ClassScheduleEntity("sched_102_Thursday", "", "Vinyasa Flow", "Rahul Verma", "Thursday", "08:30", "09:30"),
        ClassScheduleEntity("sched_102_Saturday", "", "Vinyasa Flow", "Rahul Verma", "Saturday", "08:30", "09:30"),
        ClassScheduleEntity("sched_103_Monday", "", "Evening Power Yoga", "Ananya Patel", "Monday", "18:00", "19:00"),
        ClassScheduleEntity("sched_103_Wednesday", "", "Evening Power Yoga", "Ananya Patel", "Wednesday", "18:00", "19:00"),
        ClassScheduleEntity("sched_103_Friday", "", "Evening Power Yoga", "Ananya Patel", "Friday", "18:00", "19:00"),
        ClassScheduleEntity("sched_104_Sunday", "", "Weekend Gentle Restorative", "Priya Sharma", "Sunday", "08:00", "09:00")
    )

    val defaultMembers = listOf(
        MemberEntity(
            id = "member_1",
            name = "Sarah Jenkins",
            mobile = "9876543211",
            gender = "Female",
            age = "29",
            plan = "Annual Premium",
            status = "Active",
            startDate = LocalDate.now().minusMonths(2).toString(),
            expires = LocalDate.now().plusMonths(10).toString(),
            healthConditions = "Mild lower back stiffness"
        ),
        MemberEntity(
            id = "member_2",
            name = "Michael Chen",
            mobile = "9876543212",
            gender = "Male",
            age = "34",
            plan = "Monthly Standard",
            status = "Active",
            startDate = LocalDate.now().minusDays(25).toString(),
            expires = LocalDate.now().plusDays(5).toString(),
            healthConditions = "None"
        ),
        MemberEntity(
            id = "member_3",
            name = "Priya Sharma",
            mobile = "9876543213",
            gender = "Female",
            age = "31",
            plan = "10-Class Pass",
            status = "Active",
            startDate = LocalDate.now().minusDays(10).toString(),
            expires = "10 Sessions",
            healthConditions = "Neck tension from desk work"
        )
    )

    val defaultFallbackLeads = listOf(
        LeadEntity(
            id = "lead_1001",
            firstName = "Anjali",
            lastName = "Menon",
            mobile = "9845011223",
            gender = "Female",
            age = "28",
            trialTime = "07:00 AM - 08:00 AM",
            yogaExperience = "Beginner",
            trialDate = LocalDate.now().toString(),
            status = "Pending",
            priority = 4,
            hasYogaMat = "Yes I have yoga mat",
            bookingId = "SAM-1001",
            passNumber = "EX1001",
            source = "Studio Trial"
        ),
        LeadEntity(
            id = "lead_1002",
            firstName = "Karthik",
            lastName = "Rao",
            mobile = "9880123456",
            gender = "Male",
            age = "35",
            trialTime = "06:00 PM - 07:00 PM",
            yogaExperience = "Intermediate",
            trialDate = LocalDate.now().plusDays(1).toString(),
            status = "Pending",
            priority = 3,
            hasYogaMat = "No i dont have",
            bookingId = "SAM-1002",
            passNumber = "EX1002",
            source = "Studio Trial"
        )
    )

    fun loadZohoLeads(context: Context): List<LeadEntity> {
        return runCatching {
            val rawText = context.assets.open("zoho_leads.json").bufferedReader().use { it.readText() }
            val rawList = json.decodeFromString<List<RawZohoLead>>(rawText)
            rawList.map { r ->
                val matText = when (val elem = r.hasYogaMat) {
                    is JsonPrimitive -> when (elem.booleanOrNull) {
                        true -> "Yes I have yoga mat"
                        false -> "No i dont have"
                        null -> elem.contentOrNull.orEmpty()
                    }
                    else -> ""
                }
                val normalizedStatus = when (r.status) {
                    "Confirmed", "Pending", "" -> "Pending"
                    "Attended", "Trial Completed" -> "Trial Completed"
                    "Trial Postponed" -> "Trial Postponed"
                    "Membership Purchased" -> "Membership Purchased"
                    "Not Interested" -> "Not Interested"
                    else -> if (r.status in allowedLeadStatuses) r.status else "Pending"
                }
                LeadEntity(
                    id = "zoho_${r.id}",
                    firstName = r.firstName.trim().ifBlank { "Guest" },
                    lastName = r.lastName.trim(),
                    mobile = r.mobile.trim(),
                    gender = r.gender.ifBlank { "Female" },
                    age = r.age,
                    bodyWeight = r.bodyWeight,
                    healthCondition0 = r.healthCondition0,
                    healthCondition1 = r.healthCondition1,
                    trialTime = r.trialTime,
                    yogaExperience = r.yogaExperience.ifBlank { "Beginner" },
                    trialDate = r.trialDate,
                    status = normalizedStatus,
                    priority = r.priority.coerceIn(0, 5),
                    hasYogaMat = matText,
                    bookingId = r.bookingId,
                    passNumber = r.passNumber,
                    source = r.source.ifBlank { "Zoho Form" },
                    notes = r.notes.take(50)
                )
            }
        }.getOrDefault(defaultFallbackLeads)
    }
}
