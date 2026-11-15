package com.samyukthayoga.studio.data.repository

import android.content.Context
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.firebase.OperationType
import com.samyukthayoga.studio.data.firebase.handleFirestoreError
import com.samyukthayoga.studio.data.local.SeedDataProvider
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.ClassScheduleEntity
import com.samyukthayoga.studio.data.model.FollowUpNote
import com.samyukthayoga.studio.data.model.LeadEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.model.StudioSettingsEntity
import com.samyukthayoga.studio.data.model.UserRole
import com.samyukthayoga.studio.data.model.YogaClassEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class StudioRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val studioId: String = DEFAULT_STUDIO_ID
) {
    constructor(context: Context) : this(
        context = context.applicationContext,
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        studioId = DEFAULT_STUDIO_ID
    )

    private fun studioDoc(workspaceId: String = studioId): DocumentReference =
        db.collection("studios").document(workspaceId)

    private fun subCollection(workspaceId: String = studioId, name: String) =
        studioDoc(workspaceId).collection(name)

    private fun <T> Flow<T>.handleStreamError(path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeSettings(workspaceId: String = studioId): Flow<StudioSettingsEntity> {
        val path = "studios/$workspaceId"
        return studioDoc(workspaceId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(
                    StudioSettingsEntity::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: SeedDataProvider.defaultSettings.copy(id = workspaceId, userId = workspaceId)
            }
            .handleStreamError(path)
    }

    fun observeMembers(workspaceId: String = studioId): Flow<List<MemberEntity>> {
        val path = "studios/$workspaceId/members"
        return subCollection(workspaceId, "members")
            .orderBy("name", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    MemberEntity::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleStreamError(path)
    }

    fun observeAttendance(workspaceId: String = studioId): Flow<List<AttendanceEntity>> {
        val path = "studios/$workspaceId/attendance"
        return subCollection(workspaceId, "attendance")
            .orderBy("date", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    AttendanceEntity::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleStreamError(path)
    }

    fun observeLeads(workspaceId: String = studioId): Flow<List<LeadEntity>> {
        val path = "studios/$workspaceId/leads"
        return subCollection(workspaceId, "leads")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    LeadEntity::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleStreamError(path)
    }

    fun observePackages(workspaceId: String = studioId): Flow<List<PackageEntity>> {
        val path = "studios/$workspaceId/packages"
        return subCollection(workspaceId, "packages")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    PackageEntity::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleStreamError(path)
    }

    fun observeYogaClasses(workspaceId: String = studioId): Flow<List<YogaClassEntity>> {
        val path = "studios/$workspaceId/yoga_classes"
        return subCollection(workspaceId, "yoga_classes")
            .orderBy("startTime", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    YogaClassEntity::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleStreamError(path)
    }

    fun observeClassSchedules(workspaceId: String = studioId): Flow<List<ClassScheduleEntity>> {
        val path = "studios/$workspaceId/class_schedules"
        return subCollection(workspaceId, "class_schedules")
            .orderBy("startTime", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ClassScheduleEntity::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .handleStreamError(path)
    }

    suspend fun ensureSeededForStudio(workspaceId: String = studioId) = withContext(Dispatchers.IO) {
        val profileRef = studioDoc(workspaceId)
        try {
            val profileSnap = profileRef.get().await()
            val alreadySeeded = profileSnap.exists() && profileSnap.getBoolean("seeded") == true
            if (alreadySeeded) return@withContext

            val zohoLeads = SeedDataProvider.loadZohoLeads(context)
            val writes = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()

            if (!profileSnap.exists()) {
                val initialProfile = SeedDataProvider.defaultSettings
                writes += profileRef to initialProfile.toCreateMap(workspaceId, seededValue = true)
            } else {
                writes += profileRef to mapOf(
                    "seeded" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }

            if (subCollection(workspaceId, "packages").limit(1).get().await().isEmpty) {
                SeedDataProvider.defaultPackages.forEach { pkg ->
                    val ref = subCollection(workspaceId, "packages").document(pkg.id)
                    writes += ref to pkg.toCreateMap(workspaceId)
                }
            }

            if (subCollection(workspaceId, "yoga_classes").limit(1).get().await().isEmpty) {
                SeedDataProvider.defaultClasses.forEach { yc ->
                    val ref = subCollection(workspaceId, "yoga_classes").document(yc.id)
                    writes += ref to yc.toCreateMap(workspaceId)
                }
            }

            if (subCollection(workspaceId, "class_schedules").limit(1).get().await().isEmpty) {
                SeedDataProvider.defaultSchedules.forEach { sched ->
                    val ref = subCollection(workspaceId, "class_schedules").document(sched.id)
                    writes += ref to sched.toCreateMap(workspaceId)
                }
            }

            if (subCollection(workspaceId, "members").limit(1).get().await().isEmpty) {
                SeedDataProvider.defaultMembers.forEach { member ->
                    val ref = subCollection(workspaceId, "members").document(member.id)
                    writes += ref to member.toCreateMap(workspaceId)
                }
            }

            if (subCollection(workspaceId, "leads").limit(1).get().await().isEmpty) {
                zohoLeads.forEach { lead ->
                    val docId = lead.id.ifBlank { subCollection(workspaceId, "leads").document().id }
                    val ref = subCollection(workspaceId, "leads").document(docId)
                    writes += ref to lead.toCreateMap(workspaceId)
                }
            }

            writes.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, payload) ->
                    if (ref == profileRef && profileSnap.exists()) {
                        batch.update(ref, payload)
                    } else {
                        batch.set(ref, payload)
                    }
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, profileRef.path)
            throw e
        }
    }

    suspend fun switchWorkspaceRole(role: UserRole) {
        val ref = studioDoc(studioId)
        try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                val created = SeedDataProvider.defaultSettings.copy(activeRole = role.name)
                ref.set(created.toCreateMap(studioId, seededValue = true)).await()
            } else {
                ref.update(
                    mapOf(
                        "activeRole" to role.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun saveSettings(settings: StudioSettingsEntity) {
        val ref = studioDoc(studioId)
        try {
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(settings.toCreateMap(studioId, seededValue = true)).await()
            } else {
                ref.update(settings.copy(seeded = true).toUpdateMap()).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun saveMember(member: MemberEntity): String {
        val col = subCollection(studioId, "members")
        val ref = if (member.id.isBlank()) col.document() else col.document(member.id)
        var isCreate = member.id.isBlank()
        return try {
            if (!isCreate && member.createdAt == null) {
                isCreate = !ref.get().await().exists()
            }
            if (isCreate) {
                ref.set(member.toCreateMap(studioId)).await()
            } else {
                ref.update(member.toUpdateMap()).await()
            }
            ref.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun deleteMember(id: String) {
        val ref = subCollection(studioId, "members").document(id)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun saveAttendanceBatch(entries: List<AttendanceEntity>) {
        if (entries.isEmpty()) return
        val col = subCollection(studioId, "attendance")
        try {
            entries.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entry ->
                    val ref = if (entry.id.isBlank()) col.document() else col.document(entry.id)
                    batch.set(ref, entry.toCreateMap(studioId))
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "studios/$studioId/attendance")
            throw e
        }
    }

    suspend fun deleteAttendance(id: String) {
        val ref = subCollection(studioId, "attendance").document(id)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun saveLead(lead: LeadEntity): String {
        val col = subCollection(studioId, "leads")
        val ref = if (lead.id.isBlank()) col.document() else col.document(lead.id)
        var isCreate = lead.id.isBlank()
        return try {
            if (!isCreate && lead.createdAt == null) {
                isCreate = !ref.get().await().exists()
            }
            if (isCreate) {
                ref.set(lead.toCreateMap(studioId)).await()
            } else {
                ref.update(lead.toUpdateMap()).await()
            }
            ref.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun deleteLead(id: String) {
        val ref = subCollection(studioId, "leads").document(id)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun addLeadNote(lead: LeadEntity, note: FollowUpNote): LeadEntity {
        val updated = lead.copy(notes = (listOf(note) + lead.notes).take(50))
        saveLead(updated)
        return updated
    }

    suspend fun toggleLeadNoteCompleted(lead: LeadEntity, noteId: String): LeadEntity {
        val updated = lead.copy(
            notes = lead.notes.map { if (it.id == noteId) it.copy(completed = !it.completed) else it }
        )
        saveLead(updated)
        return updated
    }

    suspend fun deleteLeadNote(lead: LeadEntity, noteId: String): LeadEntity {
        val updated = lead.copy(notes = lead.notes.filterNot { it.id == noteId })
        saveLead(updated)
        return updated
    }

    suspend fun convertLeadToMember(lead: LeadEntity): MemberEntity {
        val membersCol = subCollection(studioId, "members")
        val existingMembers = membersCol.get().await().toObjects(
            MemberEntity::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        val cleanLeadPhone = lead.mobile.filter { it.isDigit() }
        val existing = existingMembers.firstOrNull {
            cleanLeadPhone.isNotEmpty() && it.mobile.filter { ch -> ch.isDigit() } == cleanLeadPhone
        }
        val pkgList = subCollection(studioId, "packages").get().await().toObjects(
            PackageEntity::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        val defaultPkg = pkgList.firstOrNull()
        val planName = defaultPkg?.name ?: "Monthly Standard"
        val startDate = LocalDate.now().toString()
        val expires = calculateExpiryFromList(startDate, planName, pkgList)

        val member = if (existing != null) {
            existing.copy(
                status = "Active",
                plan = existing.plan.ifBlank { planName },
                startDate = existing.startDate.ifBlank { startDate },
                expires = existing.expires.ifBlank { expires }
            )
        } else {
            MemberEntity(
                id = "",
                userId = studioId,
                name = lead.fullName,
                mobile = lead.mobile,
                gender = lead.gender.ifBlank { "Female" },
                age = lead.age,
                plan = planName,
                status = "Active",
                startDate = startDate,
                expires = expires,
                bodyWeight = lead.bodyWeight,
                healthConditions = listOf(lead.healthCondition0, lead.healthCondition1)
                    .filter { it.isNotBlank() }
                    .joinToString(", "),
                yogaExperience = lead.yogaExperience,
                preferredSlot = lead.trialTime,
                customMessage = "Converted from Trial Lead (${lead.bookingId.ifBlank { "Direct" }})"
            )
        }
        val savedId = saveMember(member)
        saveLead(lead.copy(status = "Membership Purchased"))
        return member.copy(id = savedId)
    }

    suspend fun savePackage(pkg: PackageEntity): String {
        val col = subCollection(studioId, "packages")
        val ref = if (pkg.id.isBlank()) col.document() else col.document(pkg.id)
        var isCreate = pkg.id.isBlank()
        return try {
            if (!isCreate && pkg.createdAt == null) {
                isCreate = !ref.get().await().exists()
            }
            if (isCreate) {
                ref.set(pkg.toCreateMap(studioId)).await()
            } else {
                ref.update(pkg.toUpdateMap()).await()
            }
            ref.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun deletePackage(id: String) {
        val ref = subCollection(studioId, "packages").document(id)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun saveYogaClass(yogaClass: YogaClassEntity): String {
        val col = subCollection(studioId, "yoga_classes")
        val ref = if (yogaClass.id.isBlank()) col.document() else col.document(yogaClass.id)
        var isCreate = yogaClass.id.isBlank()
        return try {
            if (!isCreate && yogaClass.createdAt == null) {
                isCreate = !ref.get().await().exists()
            }
            if (isCreate) {
                ref.set(yogaClass.toCreateMap(studioId)).await()
            } else {
                ref.update(yogaClass.toUpdateMap()).await()
            }
            ref.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, ref.path)
            throw e
        }
    }

    suspend fun deleteYogaClass(id: String) {
        val ref = subCollection(studioId, "yoga_classes").document(id)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun addScheduleEntries(entries: List<ClassScheduleEntity>) {
        if (entries.isEmpty()) return
        val col = subCollection(studioId, "class_schedules")
        try {
            entries.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { entry ->
                    val sanitizedId = entry.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                    val ref = if (sanitizedId.isBlank()) col.document() else col.document(sanitizedId)
                    batch.set(ref, entry.toCreateMap(studioId))
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "studios/$studioId/class_schedules")
            throw e
        }
    }

    suspend fun deleteScheduleEntry(id: String) {
        val ref = subCollection(studioId, "class_schedules").document(id)
        try {
            ref.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun calculateExpiry(startDateIso: String, planName: String): String {
        val packagesList = try {
            subCollection(studioId, "packages").get().await().toObjects(
                PackageEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "studios/$studioId/packages")
            SeedDataProvider.defaultPackages
        }
        return calculateExpiryFromList(startDateIso, planName, packagesList)
    }

    private fun calculateExpiryFromList(
        startDateIso: String,
        planName: String,
        packagesList: List<PackageEntity>
    ): String {
        val pkg = packagesList.firstOrNull { it.name == planName } ?: return "Unknown"
        if (pkg.type in listOf("Drop in session", "Free Trial Session", "Class Pack")) {
            return pkg.duration
        }
        val start = runCatching { LocalDate.parse(startDateIso) }.getOrElse { LocalDate.now() }
        val parts = pkg.duration.trim().split(" ")
        val num = parts.firstOrNull()?.toLongOrNull() ?: 1L
        val unit = parts.getOrNull(1)?.lowercase(Locale.ROOT).orEmpty()
        val expiry = when {
            unit.contains("month") -> start.plusMonths(num)
            unit.contains("year") -> start.plusYears(num)
            unit.contains("week") -> start.plusWeeks(num)
            unit.contains("day") -> start.plusDays(num)
            else -> start.plusMonths(1)
        }
        return expiry.toString()
    }

    companion object {
        const val DEFAULT_STUDIO_ID = "samyuktha_studio_default"
        const val PUBLIC_BOOKING_URL = "https://ais-dev-iuats2s6jovfiutlliuuug-585442136879.asia-southeast1.run.app/book-trial"

        fun daysUntilExpiry(expires: String): Int? {
            if (expires.isBlank() || expires.contains("Session", ignoreCase = true) || expires == "Unknown") {
                return null
            }
            val parsed = runCatching { LocalDate.parse(expires) }.getOrNull() ?: return null
            return ChronoUnit.DAYS.between(LocalDate.now(), parsed).toInt()
        }

        fun parseFlexibleDate(dateStr: String): LocalDate? {
            if (dateStr.isBlank()) return null
            runCatching { return LocalDate.parse(dateStr.take(10)) }
            val formats = listOf(
                DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH),
                DateTimeFormatter.ofPattern("d-MMM-yyyy", Locale.ENGLISH),
                DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH)
            )
            for (fmt in formats) {
                runCatching { return LocalDate.parse(dateStr, fmt) }
            }
            return null
        }

        fun formatCurrencyShort(amount: Double, currencyCode: String = "INR"): String {
            val symbol = when (currencyCode) {
                "USD" -> "$"
                "EUR" -> "€"
                "GBP" -> "£"
                else -> "₹"
            }
            return when {
                amount >= 100_000 -> String.format(Locale.US, "%s%.1fL", symbol, amount / 100_000.0)
                amount >= 1_000 -> String.format(Locale.US, "%s%.1fK", symbol, amount / 1_000.0)
                else -> String.format(Locale.US, "%s%.0f", symbol, amount)
            }
        }
    }
}
