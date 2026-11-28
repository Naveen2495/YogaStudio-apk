package com.samyukthayoga.studio.data.repository

import android.content.Context
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.firebase.OperationType
import com.samyukthayoga.studio.data.firebase.handleFirestoreError
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.StudioSettingsEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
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

    private fun <T> Flow<T>.handleStreamError(
        path: String,
        operationType: OperationType = OperationType.LIST
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null) {
            handleFirestoreError(exceptionToLog, operationType, path)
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
                ) ?: StudioSettingsEntity(id = workspaceId, userId = workspaceId, activeRole = "MEMBER")
            }
            .handleStreamError(path, OperationType.GET)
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

    companion object {
        const val DEFAULT_STUDIO_ID = "samyuktha_studio_default"

        private val DISPLAY_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH)

        private val FLEXIBLE_DATE_FORMATTERS = listOf(
            DateTimeFormatter.ofPattern("yyyy-M-d", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-M-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MM/dd/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("M/d/yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d-MMM-yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMMM dd, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.ENGLISH)
        )

        fun daysUntilExpiry(expires: String): Int? {
            if (expires.isBlank() || expires.contains("Session", ignoreCase = true) || expires == "Unknown" || expires.equals("Ongoing", ignoreCase = true)) {
                return null
            }
            val parsed = parseFlexibleDate(expires) ?: return null
            return ChronoUnit.DAYS.between(LocalDate.now(), parsed).toInt()
        }

        fun parseFlexibleDate(dateStr: String): LocalDate? {
            val trimmed = dateStr.trim()
            if (trimmed.isBlank()) return null

            val withoutWeekday = trimmed.replace(
                Regex("""^(Mon|Tue|Wed|Thu|Fri|Sat|Sun)[a-z]*,?\s+""", RegexOption.IGNORE_CASE),
                ""
            ).trim()

            if (withoutWeekday.length >= 10 && withoutWeekday[4] == '-' && withoutWeekday[7] == '-') {
                runCatching { return LocalDate.parse(withoutWeekday.take(10)) }
            }
            runCatching { return OffsetDateTime.parse(withoutWeekday).toLocalDate() }
            runCatching { return Instant.parse(withoutWeekday).atZone(ZoneId.systemDefault()).toLocalDate() }

            val asEpoch = withoutWeekday.toLongOrNull()
            if (asEpoch != null && asEpoch > 1_000_000_000L) {
                val millis = if (asEpoch < 10_000_000_000L) asEpoch * 1000L else asEpoch
                return Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
            }

            for (fmt in FLEXIBLE_DATE_FORMATTERS) {
                runCatching { return LocalDate.parse(withoutWeekday, fmt) }
            }
            return null
        }

        fun formatDisplayDate(date: LocalDate): String = date.format(DISPLAY_DATE_FORMATTER)

        fun formatDisplayDate(dateStr: String): String {
            val trimmed = dateStr.trim()
            if (trimmed.isBlank()) return ""
            return parseFlexibleDate(trimmed)?.format(DISPLAY_DATE_FORMATTER) ?: trimmed
        }
    }
}
