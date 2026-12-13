package com.samyukthayoga.studio.data.repository

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.auth.AuthSessionManager
import com.samyukthayoga.studio.data.firebase.OperationType
import com.samyukthayoga.studio.data.firebase.handleFirestoreError
import com.samyukthayoga.studio.data.model.AssessmentHistoryEntry
import com.samyukthayoga.studio.data.model.AttendanceEntity
import com.samyukthayoga.studio.data.model.AttendanceStatus
import com.samyukthayoga.studio.data.model.BranchEntity
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.MemberPaymentEntity
import com.samyukthayoga.studio.data.model.MindfulnessMaterialEntity
import com.samyukthayoga.studio.data.model.PackageEntity
import com.samyukthayoga.studio.data.model.ResolvedMembershipPackageSummary
import com.samyukthayoga.studio.data.model.StudioSettingsEntity
import com.samyukthayoga.studio.data.model.StudyMaterialEntity
import com.samyukthayoga.studio.data.util.MemberPhotoUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Date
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

    fun observeBranches(workspaceId: String = studioId): Flow<List<BranchEntity>> {
        return subCollection(workspaceId, "branches")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val branchId = readFromMapTree(data, emptyList(), "branchId", "branch_id", "id").ifBlank { doc.id }
                    val name = readFromMapTree(data, emptyList(), "name", "branchName", "title").ifBlank { branchId }
                    if (name.isBlank()) return@mapNotNull null
                    BranchEntity(
                        id = doc.id,
                        userId = readFromMapTree(data, emptyList(), "userId", "studioId").ifBlank { workspaceId },
                        branchId = branchId,
                        code = readFromMapTree(data, emptyList(), "code", "branchCode"),
                        name = name,
                        address = readFromMapTree(data, emptyList(), "address"),
                        city = readFromMapTree(data, emptyList(), "city"),
                        phone = readFromMapTree(data, emptyList(), "phone", "mobile"),
                        email = readFromMapTree(data, emptyList(), "email"),
                        primary = (data["primary"] as? Boolean) == true,
                        active = (data["active"] as? Boolean) != false,
                        managerNote = readFromMapTree(data, emptyList(), "managerNote", "notes")
                    )
                }.sortedWith(
                    compareByDescending<BranchEntity> { it.primary }
                        .thenBy { it.name.lowercase(Locale.ENGLISH) }
                )
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(emptyList())
            }
            .onStart { emit(emptyList()) }
    }

    private fun observeMemberAssessmentEntries(
        memberId: String,
        workspaceId: String = studioId
    ): Flow<List<AssessmentHistoryEntry>> {
        val cleanId = memberId.trim()
        if (cleanId.isBlank()) return kotlinx.coroutines.flow.flowOf(emptyList())

        val subColNames = listOf(
            "assessments",
            "assessmentHistory",
            "assessment_history",
            "fitness_assessments",
            "trainer_assessments"
        )
        val studioMemberDoc = subCollection(workspaceId, "members").document(cleanId)
        val rootMemberDoc = db.collection("members").document(cleanId)

        fun streamSub(col: CollectionReference): Flow<List<AssessmentHistoryEntry>> {
            return col.snapshots()
                .map { snap ->
                    snap.documents.mapIndexedNotNull { idx, doc ->
                        val data = doc.data ?: return@mapIndexedNotNull null
                        mapAssessmentHistoryItem(
                            fallbackId = doc.id.ifBlank { "${cleanId}_sub_$idx" },
                            item = data,
                            fallbackOrder = (idx + 1).toLong()
                        )
                    }
                }
                .catch { err ->
                    if (err is CancellationException) throw err
                    emit(emptyList())
                }
                .onStart { emit(emptyList()) }
        }

        val streams = buildList {
            for (name in subColNames) {
                add(streamSub(studioMemberDoc.collection(name)))
                add(streamSub(rootMemberDoc.collection(name)))
            }
        }

        return combine(streams) { lists ->
            lists.asSequence()
                .flatMap { it.asSequence() }
                .distinctBy { entry ->
                    listOf(
                        entry.date.lowercase(Locale.ENGLISH),
                        entry.trainerName.lowercase(Locale.ENGLISH),
                        entry.fitnessGoals.lowercase(Locale.ENGLISH),
                        entry.trainerAssessment.lowercase(Locale.ENGLISH),
                        entry.fitnessActionPlan.lowercase(Locale.ENGLISH),
                        entry.notes.lowercase(Locale.ENGLISH)
                    ).joinToString("|")
                }
                .sortedByDescending { it.sortEpochSeconds }
                .toList()
        }
    }

    fun observeMemberById(
        memberId: String,
        workspaceId: String = studioId
    ): Flow<MemberEntity?> {
        val cleanId = memberId.trim()
        val path = "studios/$workspaceId/members/$cleanId"
        val studioStream = subCollection(workspaceId, "members")
            .document(cleanId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null else mapMemberSnapshot(snapshot, workspaceId)
            }
            .handleStreamError(path, OperationType.GET)

        val rootFallbackStream = db.collection("members")
            .document(cleanId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null else mapMemberSnapshot(snapshot, workspaceId)
            }
            .catch { err ->
                if (err is CancellationException) throw err
                emit(null)
            }
            .onStart { emit(null) }

        val assessmentEntriesStream = observeMemberAssessmentEntries(cleanId, workspaceId)

        return combine(studioStream, rootFallbackStream, assessmentEntriesStream) { studioMember, rootMember, subAssessments ->
            val baseMember = when {
                studioMember != null && rootMember != null -> {
                    val sSec = studioMember.updatedAt?.seconds ?: 0L
                    val rSec = rootMember.updatedAt?.seconds ?: 0L
                    if (rSec > sSec) mergeMemberEntities(rootMember, studioMember) else mergeMemberEntities(studioMember, rootMember)
                }
                studioMember != null -> studioMember
                else -> rootMember
            } ?: return@combine null

            if (subAssessments.isEmpty()) {
                baseMember
            } else {
                val combinedHistory = (baseMember.assessmentHistory + subAssessments)
                    .distinctBy { entry ->
                        listOf(
                            entry.date.lowercase(Locale.ENGLISH),
                            entry.trainerName.lowercase(Locale.ENGLISH),
                            entry.fitnessGoals.lowercase(Locale.ENGLISH),
                            entry.trainerAssessment.lowercase(Locale.ENGLISH),
                            entry.fitnessActionPlan.lowercase(Locale.ENGLISH),
                            entry.notes.lowercase(Locale.ENGLISH)
                        ).joinToString("|")
                    }
                    .sortedByDescending { it.sortEpochSeconds }
                val latest = combinedHistory.firstOrNull()
                baseMember.copy(
                    trainerName = baseMember.trainerName.ifBlank { latest?.trainerName.orEmpty() },
                    assessmentDate = baseMember.assessmentDate.ifBlank { latest?.date.orEmpty() },
                    fitnessGoals = baseMember.fitnessGoals.ifBlank { latest?.fitnessGoals.orEmpty() },
                    trainerAssessment = baseMember.trainerAssessment.ifBlank { latest?.trainerAssessment.orEmpty() },
                    fitnessActionPlan = baseMember.fitnessActionPlan.ifBlank { latest?.fitnessActionPlan.orEmpty() },
                    assessmentHistory = combinedHistory
                )
            }
        }
    }

    fun observeMembers(workspaceId: String = studioId): Flow<List<MemberEntity>> {
        val path = "studios/$workspaceId/members"
        return subCollection(workspaceId, "members")
            .orderBy("name", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    mapMemberSnapshot(doc, workspaceId)
                }
            }
            .handleStreamError(path)
    }

    fun observeMemberPaymentsForMember(
        memberId: String,
        workspaceId: String = studioId
    ): Flow<List<MemberPaymentEntity>> {
        val cleanId = memberId.trim()
        val paymentCollections = listOf(
            "payments",
            "fees",
            "fee_payments",
            "member_payments",
            "transactions",
            "invoices",
            "receipts",
            "subscriptions",
            "memberships"
        )
        val memberSubCollections = listOf(
            "payments",
            "fees",
            "transactions",
            "invoices",
            "receipts",
            "packages",
            "subscriptions"
        )

        fun streamPayments(
            label: String,
            col: CollectionReference,
            defaultMemberId: String = ""
        ): Flow<List<MemberPaymentEntity>> {
            return col.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        runCatching {
                            mapPaymentSnapshot(
                                doc = doc,
                                fallbackMemberId = defaultMemberId,
                                source = label
                            )
                        }.onFailure { err ->
                            Log.w("StudioRepository", "Skipping payment doc ${doc.id} in $label: ${err.message}")
                        }.getOrNull()
                    }
                }
                .catch { err ->
                    val firestoreError = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && err is CancellationException) throw err
                    emit(emptyList())
                }
                .onStart { emit(emptyList()) }
        }

        val streams = buildList {
            for (name in paymentCollections) {
                add(streamPayments("studios/$workspaceId/$name", subCollection(workspaceId, name)))
                add(streamPayments(name, db.collection(name)))
            }
            if (cleanId.isNotBlank()) {
                val studioMemberDoc = subCollection(workspaceId, "members").document(cleanId)
                val rootMemberDoc = db.collection("members").document(cleanId)
                for (sub in memberSubCollections) {
                    add(streamPayments("studios/$workspaceId/members/$cleanId/$sub", studioMemberDoc.collection(sub), cleanId))
                    add(streamPayments("members/$cleanId/$sub", rootMemberDoc.collection(sub), cleanId))
                }
            }
        }

        return combine(streams) { lists ->
            lists.asSequence()
                .flatMap { it.asSequence() }
                .distinctBy { "${it.source}:${it.id}" }
                .sortedByDescending { it.sortEpochSeconds }
                .toList()
        }
    }

    fun observePackages(workspaceId: String = studioId): Flow<List<PackageEntity>> {
        val packageCollections = listOf("packages", "membership_packages", "plans")

        fun streamPackages(col: CollectionReference): Flow<List<PackageEntity>> {
            return col.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        runCatching { mapPackageSnapshot(doc, workspaceId) }.getOrNull()
                    }
                }
                .catch { err ->
                    if (err is CancellationException) throw err
                    emit(emptyList())
                }
                .onStart { emit(emptyList()) }
        }

        val streams = packageCollections.flatMap { name ->
            listOf(
                streamPackages(subCollection(workspaceId, name)),
                streamPackages(db.collection(name))
            )
        }

        return combine(streams) { lists ->
            lists.asSequence()
                .flatMap { it.asSequence() }
                .distinctBy { it.id.ifBlank { it.name.lowercase(Locale.ENGLISH) } }
                .toList()
        }
    }

    fun observeAttendance(workspaceId: String = studioId): Flow<List<AttendanceEntity>> {
        val path = "studios/$workspaceId/attendance"
        return subCollection(workspaceId, "attendance")
            .orderBy("date", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val base = runCatching {
                        doc.toObject(
                            AttendanceEntity::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.getOrNull() ?: return@mapNotNull null
                    val resolvedPhoto = MemberPhotoUtils.extractBestPhotoSource(doc)
                    if (resolvedPhoto.isNotBlank() && resolvedPhoto != base.photoUri) {
                        base.copy(photoUri = resolvedPhoto)
                    } else {
                        base
                    }
                }
            }
            .handleStreamError(path)
    }

    suspend fun updateAttendanceStatus(
        attendanceId: String,
        newStatus: AttendanceStatus,
        workspaceId: String = studioId
    ): Result<Unit> {
        val cleanId = attendanceId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing attendance record ID"))
        }
        val path = "studios/$workspaceId/attendance/$cleanId"
        return try {
            val docRef = subCollection(workspaceId, "attendance").document(cleanId)
            val existing = docRef.get().await()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.label,
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                if (existing.getString("userId").isNullOrBlank()) updates["userId"] = workspaceId
                if (existing.getString("type").isNullOrBlank()) updates["type"] = "Member"
                if (existing.getString("classType").isNullOrBlank()) updates["classType"] = "Personal Yoga Session"
                if (existing.getString("method").isNullOrBlank()) updates["method"] = "Manual"
                if (existing.getString("time").isNullOrBlank()) updates["time"] = "07:00 AM"
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordParticipantAttendanceStatus(
        member: MemberEntity,
        date: LocalDate,
        status: AttendanceStatus,
        classType: String = member.preferredSlot.ifBlank { "Personal Yoga Session" },
        method: String = "Client Check-In",
        workspaceId: String = studioId
    ): Result<Unit> {
        val safeMemberPart = member.id
            .ifBlank { member.name }
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .take(40)
            .ifBlank { "participant" }
        val dateIso = date.toString()
        val docId = "att_${safeMemberPart}_$dateIso"
        val path = "studios/$workspaceId/attendance/$docId"
        return try {
            val docRef = subCollection(workspaceId, "attendance").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "status" to status.label,
                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
                if (existing.getString("branchId").isNullOrBlank() && member.branchId.isNotBlank()) {
                    updates["branchId"] = member.branchId.trim().take(80)
                }
                docRef.update(updates).await()
            } else {
                val timeLabel = java.time.LocalTime.now()
                    .format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH))
                val entity = AttendanceEntity(
                    id = docId,
                    userId = workspaceId,
                    branchId = member.branchId.ifBlank { "WHITEFIELD" },
                    name = member.name.ifBlank { "Personal Client" },
                    date = dateIso,
                    time = timeLabel,
                    type = "Member",
                    classType = classType.ifBlank { "Personal Yoga Session" },
                    method = method,
                    status = status.label,
                    photoUri = MemberPhotoUtils.toCompactAttendancePhotoUri(member.photoUri)
                )
                docRef.set(entity.toCreateMap(workspaceId)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeStudyMaterials(workspaceId: String = studioId): Flow<List<StudyMaterialEntity>> {
        val path = "studios/$workspaceId/study_materials"
        val subStream = subCollection(workspaceId, "study_materials")
            .snapshots()
            .map { snapshot -> snapshot.documents.mapNotNull { it.toStudyMaterialEntity(workspaceId) } }
            .catch { emit(emptyList()) }

        val rootStream = db.collection("study_materials")
            .snapshots()
            .map { snapshot -> snapshot.documents.mapNotNull { it.toStudyMaterialEntity(workspaceId) } }
            .catch { emit(emptyList()) }

        return combine(subStream, rootStream) { subList, rootList ->
            (subList + rootList)
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<StudyMaterialEntity> { it.featured }
                        .thenBy { if (it.sortOrder > 0) it.sortOrder else Int.MAX_VALUE }
                        .thenByDescending { it.createdAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
                )
        }.handleStreamError(path)
    }

    private fun DocumentSnapshot.toStudyMaterialEntity(
        fallbackStudioId: String
    ): StudyMaterialEntity? {
        fun firstText(vararg keys: String): String {
            for (key in keys) {
                val raw = get(key)
                when (raw) {
                    is String -> if (raw.isNotBlank()) return raw.trim()
                    is Number -> return raw.toString()
                    is Map<*, *> -> {
                        val nestedKeys = listOf(
                            "url", "downloadUrl", "downloadURL", "fileUrl", "mediaUrl",
                            "uri", "src", "link", "href", "dataUri", "path"
                        )
                        for (nk in nestedKeys) {
                            val nested = (raw[nk] as? String)?.trim()
                            if (!nested.isNullOrBlank()) return nested
                        }
                    }
                }
            }
            return ""
        }

        if ((get("published") as? Boolean) == false) return null

        val rawTitle = firstText("title", "name", "headline", "heading", "topic", "subject", "label")
        val subtitle = firstText("subtitle", "tagline", "subheading")
        val rawMediaUrl = firstText(
            "mediaUrl", "media_url", "url", "link", "fileUrl", "file_url",
            "videoUrl", "video_url", "youtubeUrl", "youtube_url", "vimeoUrl", "vimeo_url",
            "audioUrl", "audio_url", "soundcloudUrl", "spotifyUrl",
            "driveUrl", "drive_url", "embedUrl", "embed_url",
            "resourceUrl", "resource_url", "pdfUrl", "pdf_url",
            "articleUrl", "article_url", "documentUrl", "document_url",
            "attachmentUrl", "attachment_url", "downloadUrl", "download_url",
            "streamUrl", "stream_url", "sourceUrl", "source_url",
            "webUrl", "web_url", "uri", "src", "path",
            "media", "file", "attachment", "resource", "asset",
            "imageUrl", "image_url", "image"
        )
        val preliminaryUrl = MemberPhotoUtils.normalizeGeneralMediaSource(rawMediaUrl, isImageMedia = false)
        val rawDescription = firstText(
            "bodyContent", "body_content",
            "description", "notes", "summary", "guidanceScript", "guidance_script",
            "content", "body", "text", "instructions", "details", "subtitle"
        )
        if (rawTitle.isBlank() && preliminaryUrl.isBlank() && rawDescription.isBlank() && subtitle.isBlank()) return null

        val rawType = firstText("mediaType", "media_type", "type", "format", "contentType", "content_type", "kind")
            .uppercase(Locale.ENGLISH)
        val rawMime = firstText("mimeType", "mime_type", "fileType", "file_type", "extension", "ext")
            .lowercase(Locale.ENGLISH)

        var resolvedType = when {
            rawType in listOf("VIDEO", "MP4", "YOUTUBE", "VIMEO", "CLIP", "REEL", "WEBM", "MOV") -> "VIDEO"
            rawType in listOf("IMAGE", "PHOTO", "VISUAL", "CHART", "INFOGRAPHIC", "POSTER", "CARD", "JPG", "PNG") -> "IMAGE"
            rawType in listOf("AUDIO", "SOUND", "VOICE", "TRACK", "MP3", "M4A", "WAV", "SOUNDCLOUD", "SPOTIFY") -> "AUDIO"
            rawType in listOf("ARTICLE", "PDF", "DOC", "DOCUMENT", "READING", "ESSAY", "BLOG", "HANDOUT") -> "ARTICLE"
            rawType in listOf("GUIDE", "SCRIPT", "TEXT", "READ", "NOTES") -> "GUIDE"
            rawMime.startsWith("video/") -> "VIDEO"
            rawMime.startsWith("audio/") -> "AUDIO"
            rawMime.contains("pdf") || rawMime.contains("document") || rawMime.contains("msword") || rawMime.startsWith("text/") -> "ARTICLE"
            rawMime.startsWith("image/") -> "IMAGE"
            else -> inferStudyMediaType(preliminaryUrl, rawDescription)
        }

        // Guard against mislabeled mediaType when the URL clearly identifies a playable video/audio/PDF resource
        val lowerPre = preliminaryUrl.lowercase(Locale.ENGLISH)
        val urlClassification = com.samyukthayoga.studio.ui.components.InAppMediaUrlUtils.classify(preliminaryUrl, "")
        if (resolvedType == "IMAGE" && urlClassification != com.samyukthayoga.studio.ui.components.ResolvedMediaSource.EMBED_GOOGLE_DRIVE) {
            when (urlClassification) {
                com.samyukthayoga.studio.ui.components.ResolvedMediaSource.EMBED_YOUTUBE,
                com.samyukthayoga.studio.ui.components.ResolvedMediaSource.EMBED_VIMEO,
                com.samyukthayoga.studio.ui.components.ResolvedMediaSource.DIRECT_VIDEO -> resolvedType = "VIDEO"
                com.samyukthayoga.studio.ui.components.ResolvedMediaSource.EMBED_SOUNDCLOUD,
                com.samyukthayoga.studio.ui.components.ResolvedMediaSource.EMBED_SPOTIFY,
                com.samyukthayoga.studio.ui.components.ResolvedMediaSource.DIRECT_AUDIO -> resolvedType = "AUDIO"
                com.samyukthayoga.studio.ui.components.ResolvedMediaSource.PDF_DOCUMENT -> resolvedType = "ARTICLE"
                else -> Unit
            }
        } else if (resolvedType == "GUIDE" && lowerPre.isNotBlank() &&
            (urlClassification == com.samyukthayoga.studio.ui.components.ResolvedMediaSource.EMBED_YOUTUBE ||
                urlClassification == com.samyukthayoga.studio.ui.components.ResolvedMediaSource.EMBED_VIMEO ||
                urlClassification == com.samyukthayoga.studio.ui.components.ResolvedMediaSource.DIRECT_VIDEO)
        ) {
            resolvedType = "VIDEO"
        }

        val normalizedMediaUrl = MemberPhotoUtils.normalizeGeneralMediaSource(
            rawMediaUrl,
            isImageMedia = (resolvedType == "IMAGE")
        )
        val extractedCover = MemberPhotoUtils.extractMediaCoverSource(
            doc = this,
            includeGenericImageFields = (resolvedType != "IMAGE")
        )
        val usableCover = if (extractedCover.isNotBlank() && !MemberPhotoUtils.isUnreadableForeignLocalUri(context, extractedCover)) {
            extractedCover
        } else {
            ""
        }
        val normalizedThumbUrl = usableCover.ifBlank {
            if (resolvedType == "VIDEO") {
                com.samyukthayoga.studio.ui.components.InAppMediaUrlUtils.extractYouTubeId(normalizedMediaUrl)
                    ?.let { ytId -> "https://img.youtube.com/vi/$ytId/hqdefault.jpg" }
                    .orEmpty()
            } else {
                ""
            }
        }

        val rawDuration = firstText("durationLabel", "duration_label", "duration", "time", "length")
        val durationLabel = if (rawDuration.isNotBlank()) {
            if (rawDuration.all { it.isDigit() }) "$rawDuration min" else rawDuration
        } else {
            val mins = ((get("durationMinutes") ?: get("duration_minutes")) as? Number)?.toInt()
            if (mins != null && mins > 0) "$mins min" else ""
        }

        val createdTs = parseFlexibleTimestamp("createdAt", "created_at", "timestamp", "date", "uploadDate", "publishedAt")
        val updatedTs = parseFlexibleTimestamp("updatedAt", "updated_at")

        return StudyMaterialEntity(
            id = id,
            userId = firstText("userId", "user_id", "studioId", "studio_id").ifBlank { fallbackStudioId },
            title = rawTitle.ifBlank { "Study Material" },
            subtitle = subtitle,
            description = rawDescription,
            category = firstText("category", "topic", "section", "practiceType", "practice_type", "genre")
                .ifBlank { "Asana Alignment" },
            mediaType = resolvedType,
            mediaUrl = normalizedMediaUrl,
            thumbnailUrl = normalizedThumbUrl,
            durationLabel = durationLabel,
            level = firstText("level", "difficulty", "skillLevel", "skill_level"),
            author = firstText("author", "instructor", "coach", "teacher"),
            branchId = firstText("branchId", "branch_id"),
            published = true,
            featured = (get("featured") as? Boolean) == true,
            sortOrder = ((get("sortOrder") ?: get("sort_order")) as? Number)?.toInt() ?: 0,
            sourceKind = firstText("sourceKind", "source_kind", "source").ifBlank {
                if (normalizedMediaUrl.startsWith("http://") || normalizedMediaUrl.startsWith("https://")) "CLOUD_LINK" else "DEVICE_UPLOAD"
            },
            createdAt = createdTs,
            updatedAt = updatedTs
        )
    }

    private fun inferStudyMediaType(url: String, description: String): String {
        val lower = url.lowercase(Locale.ENGLISH)
        val rawPath = lower.substringBefore("?").substringBefore("#")
        val decodedPath = runCatching {
            java.net.URLDecoder.decode(rawPath, "UTF-8").lowercase(Locale.ENGLISH)
        }.getOrDefault(rawPath)
        fun hasExt(vararg exts: String): Boolean = exts.any { rawPath.endsWith(it) || decodedPath.endsWith(it) }

        return when {
            lower.startsWith("data:video/") ||
                hasExt(".mp4", ".webm", ".m3u8", ".mov", ".mkv", ".m4v", ".3gp") ||
                lower.contains("youtube.com") || lower.contains("youtu.be") ||
                lower.contains("vimeo.com") -> "VIDEO"
            lower.startsWith("data:audio/") ||
                hasExt(".mp3", ".m4a", ".wav", ".ogg", ".aac", ".flac", ".opus") ||
                lower.contains("soundcloud") || lower.contains("spotify") -> "AUDIO"
            lower.startsWith("data:application/pdf") ||
                hasExt(".pdf", ".doc", ".docx", ".txt") ||
                lower.contains("docs.google.com") || lower.contains("drive.google.com") -> "ARTICLE"
            hasExt(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp", ".heic") ||
                lower.startsWith("data:image/") -> "IMAGE"
            url.isBlank() && description.isNotBlank() -> "ARTICLE"
            description.isNotBlank() -> "ARTICLE"
            else -> "IMAGE"
        }
    }

    private fun DocumentSnapshot.parseFlexibleTimestamp(vararg keys: String): com.google.firebase.Timestamp? {
        for (k in keys) {
            when (val raw = get(k)) {
                is com.google.firebase.Timestamp -> return raw
                is java.util.Date -> return com.google.firebase.Timestamp(raw)
                is Number -> {
                    val epoch = raw.toLong()
                    val millis = if (epoch < 10_000_000_000L) epoch * 1000L else epoch
                    return com.google.firebase.Timestamp(java.util.Date(millis))
                }
                is String -> {
                    val parsedDate = parseFlexibleDate(raw)
                    if (parsedDate != null) {
                        val epochSec = parsedDate.atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
                        return com.google.firebase.Timestamp(epochSec, 0)
                    }
                }
            }
        }
        val fallbackKey = keys.firstOrNull() ?: "createdAt"
        return runCatching {
            getTimestamp(fallbackKey, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.getOrNull()
    }

    suspend fun addStudyMaterial(
        entity: StudyMaterialEntity,
        workspaceId: String = studioId
    ): Result<String> {
        val safeId = entity.id.ifBlank {
            "mat_${System.currentTimeMillis()}_${(1000..9999).random()}"
        }.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(80)
        val path = "studios/$workspaceId/study_materials/$safeId"
        return try {
            val docRef = subCollection(workspaceId, "study_materials").document(safeId)
            docRef.set(entity.toCreateMap(workspaceId)).await()
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyMaterial(
        materialId: String,
        workspaceId: String = studioId
    ): Result<Unit> {
        val cleanId = materialId.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing material ID"))
        }
        val path = "studios/$workspaceId/study_materials/$cleanId"
        return try {
            subCollection(workspaceId, "study_materials").document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMindfulnessMaterials(workspaceId: String = studioId): Flow<List<MindfulnessMaterialEntity>> {
        val path = "studios/$workspaceId/mindfulness_materials"
        val collectionNames = listOf(
            "mindfulness_materials",
            "mindfulness",
            "mindfulnessmaterials",
            "mindfulness_sessions",
            "mindfulness_content",
            "mindfulness_library"
        )

        fun streamQuery(label: String, col: com.google.firebase.firestore.CollectionReference): Flow<List<MindfulnessMaterialEntity>> {
            return col.snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        runCatching { doc.toMindfulnessMaterialEntity(workspaceId) }
                            .onFailure { err ->
                                Log.w("StudioRepository", "Skipping malformed mindfulness doc ${doc.id} in $label: ${err.message}")
                            }
                            .getOrNull()
                    }
                }
                .catch { err ->
                    val firestoreError = generateSequence(err) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && err is CancellationException) throw err
                    Log.w("StudioRepository", "Mindfulness stream fallback on $label: ${err.message}")
                    emit(emptyList())
                }
                .onStart { emit(emptyList()) }
        }

        val allStreams = collectionNames.flatMap { name ->
            listOf(
                streamQuery("studios/$workspaceId/$name", subCollection(workspaceId, name)),
                streamQuery(name, db.collection(name))
            )
        }

        return combine(allStreams) { lists ->
            lists.asSequence()
                .flatMap { it.asSequence() }
                .distinctBy { it.id }
                .sortedWith(
                    compareByDescending<MindfulnessMaterialEntity> { it.featured }
                        .thenBy { if (it.sortOrder > 0) it.sortOrder else Int.MAX_VALUE }
                        .thenByDescending { it.createdAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
                )
                .toList()
        }.handleStreamError(path)
    }

    private fun DocumentSnapshot.toMindfulnessMaterialEntity(
        fallbackStudioId: String
    ): MindfulnessMaterialEntity? {
        fun firstText(vararg keys: String): String {
            for (key in keys) {
                val raw = get(key)
                when (raw) {
                    is String -> if (raw.isNotBlank()) return raw.trim()
                    is Number -> return raw.toString()
                    is Map<*, *> -> {
                        val nestedKeys = listOf(
                            "url", "downloadUrl", "downloadURL", "fileUrl", "mediaUrl",
                            "uri", "src", "link", "href", "dataUri", "path"
                        )
                        for (nk in nestedKeys) {
                            val nested = (raw[nk] as? String)?.trim()
                            if (!nested.isNullOrBlank()) return nested
                        }
                    }
                }
            }
            return ""
        }

        if ((get("published") as? Boolean) == false) return null

        val rawTitle = firstText(
            "title", "name", "headline", "heading", "sessionName", "session_name",
            "trackName", "track_name", "label", "topic", "subject"
        )
        val rawMediaUrl = firstText(
            "mediaUrl", "media_url", "url", "audioUrl", "audio_url",
            "videoUrl", "video_url", "youtubeUrl", "youtube_url", "vimeoUrl", "vimeo_url",
            "driveUrl", "drive_url", "embedUrl", "embed_url",
            "resourceUrl", "resource_url", "pdfUrl", "pdf_url",
            "link", "downloadUrl", "download_url",
            "streamUrl", "stream_url", "sourceUrl", "source_url", "webUrl", "web_url",
            "fileUrl", "file_url", "uri", "src", "path",
            "media", "file", "attachment", "resource",
            "imageUrl", "image_url"
        )
        val preliminaryUrl = MemberPhotoUtils.normalizeGeneralMediaSource(rawMediaUrl, isImageMedia = false)
        val guidanceScript = firstText(
            "guidanceScript", "guidance_script", "script", "bodyContent", "body_content",
            "body", "content", "text", "instructions", "guideText", "guide_text", "lyrics", "steps"
        )
        val description = firstText(
            "description", "summary", "benefit", "benefits", "notes", "about", "details", "subtitle"
        )
        if (rawTitle.isBlank() && preliminaryUrl.isBlank() && guidanceScript.isBlank() && description.isBlank()) return null

        val rawType = firstText("mediaType", "media_type", "type", "format", "contentType", "content_type")
            .uppercase(Locale.ENGLISH)
        val rawMime = firstText("mimeType", "mime_type", "fileType", "file_type", "extension", "ext")
            .lowercase(Locale.ENGLISH)
        val resolvedType = when {
            rawType in listOf("AUDIO", "SOUND", "SOUNDSCAPE", "TRACK", "MP3", "M4A", "WAV", "VOICE", "PODCAST", "CHANT", "MUSIC", "SOUNDCLOUD", "SPOTIFY") -> "AUDIO"
            rawType in listOf("VIDEO", "MP4", "CLIP", "YOUTUBE", "VIMEO", "REEL", "WEBM", "MOV") -> "VIDEO"
            rawType in listOf("IMAGE", "PHOTO", "CHART", "VISUAL", "POSTER", "INFOGRAPHIC", "CARD") -> "IMAGE"
            rawType in listOf("ARTICLE", "PDF", "DOC", "DOCUMENT", "ESSAY", "BLOG", "HANDOUT") -> "ARTICLE"
            rawType in listOf("GUIDE", "SCRIPT", "TEXT", "READ", "READING", "NOTE") -> "GUIDE"
            rawMime.startsWith("video/") -> "VIDEO"
            rawMime.startsWith("audio/") -> "AUDIO"
            rawMime.contains("pdf") || rawMime.contains("document") || rawMime.startsWith("text/") -> "ARTICLE"
            rawMime.startsWith("image/") -> "IMAGE"
            else -> inferMindfulnessMediaType(preliminaryUrl, guidanceScript, description)
        }
        val normalizedMediaUrl = MemberPhotoUtils.normalizeGeneralMediaSource(
            rawMediaUrl,
            isImageMedia = (resolvedType == "IMAGE")
        )
        val extractedCover = MemberPhotoUtils.extractMediaCoverSource(
            doc = this,
            includeGenericImageFields = (resolvedType != "IMAGE")
        )
        val usableCover = if (extractedCover.isNotBlank() && !MemberPhotoUtils.isUnreadableForeignLocalUri(context, extractedCover)) {
            extractedCover
        } else {
            ""
        }
        val normalizedThumbUrl = usableCover.ifBlank {
            if (resolvedType == "VIDEO") {
                com.samyukthayoga.studio.ui.components.InAppMediaUrlUtils.extractYouTubeId(normalizedMediaUrl)
                    ?.let { ytId -> "https://img.youtube.com/vi/$ytId/hqdefault.jpg" }
                    .orEmpty()
            } else {
                ""
            }
        }

        val rawDuration = firstText("durationLabel", "duration_label", "duration", "length", "time")
        val durationLabel = if (rawDuration.isNotBlank()) {
            if (rawDuration.all { it.isDigit() }) "$rawDuration min" else rawDuration
        } else {
            val mins = ((get("durationMinutes") ?: get("duration_minutes")) as? Number)?.toInt()
            if (mins != null && mins > 0) "$mins min" else ""
        }

        val createdTs = parseFlexibleTimestamp("createdAt", "created_at", "timestamp", "date", "uploadDate", "publishedAt")
        val updatedTs = parseFlexibleTimestamp("updatedAt", "updated_at")

        return MindfulnessMaterialEntity(
            id = id,
            userId = firstText("userId", "user_id", "studioId", "studio_id").ifBlank { fallbackStudioId },
            title = rawTitle.ifBlank { "Mindfulness Session" },
            subtitle = firstText("subtitle", "tagline", "subheading", "artist"),
            description = description,
            guidanceScript = guidanceScript,
            category = firstText("category", "practiceType", "practice_type", "section", "topic", "genre")
                .ifBlank { "Guided Meditation" },
            mediaType = resolvedType,
            mediaUrl = normalizedMediaUrl,
            thumbnailUrl = normalizedThumbUrl,
            durationLabel = durationLabel,
            instructor = firstText("instructor", "coach", "teacher", "author", "guide", "speaker"),
            postureCue = firstText("postureCue", "posture_cue", "posture", "pose", "position"),
            sanskritTag = firstText("sanskritTag", "sanskrit_tag", "tag", "sanskritName", "sanskrit"),
            level = firstText("level", "difficulty", "skillLevel", "skill_level"),
            branchId = firstText("branchId", "branch_id"),
            published = true,
            featured = (get("featured") as? Boolean) == true,
            sortOrder = ((get("sortOrder") ?: get("sort_order")) as? Number)?.toInt() ?: 0,
            sourceKind = firstText("sourceKind", "source_kind", "source").ifBlank {
                if (resolvedType == "GUIDE" && normalizedMediaUrl.isBlank()) "SCRIPT" else "CLOUD_LINK"
            },
            createdAt = createdTs,
            updatedAt = updatedTs
        )
    }

    private fun inferMindfulnessMediaType(url: String, script: String, description: String = ""): String {
        val lower = url.lowercase(Locale.ENGLISH)
        val rawPath = lower.substringBefore("?").substringBefore("#")
        val decodedPath = runCatching {
            java.net.URLDecoder.decode(rawPath, "UTF-8").lowercase(Locale.ENGLISH)
        }.getOrDefault(rawPath)
        fun hasExt(vararg exts: String): Boolean = exts.any { rawPath.endsWith(it) || decodedPath.endsWith(it) }

        return when {
            lower.isBlank() -> if (script.isNotBlank()) "GUIDE" else "ARTICLE"
            lower.startsWith("data:audio/") ||
                hasExt(".mp3", ".m4a", ".wav", ".ogg", ".aac", ".flac", ".opus") ||
                lower.contains("soundcloud") || lower.contains("spotify") -> "AUDIO"
            lower.startsWith("data:video/") ||
                hasExt(".mp4", ".webm", ".m3u8", ".mov", ".mkv", ".m4v", ".3gp") ||
                lower.contains("youtube.com") || lower.contains("youtu.be") ||
                lower.contains("vimeo.com") -> "VIDEO"
            lower.startsWith("data:application/pdf") ||
                hasExt(".pdf", ".doc", ".docx", ".txt") ||
                lower.contains("docs.google.com") || lower.contains("drive.google.com") -> "ARTICLE"
            hasExt(".jpg", ".jpeg", ".png", ".webp", ".gif", ".bmp", ".heic") ||
                lower.startsWith("data:image/") -> "IMAGE"
            else -> if (script.isNotBlank() || description.isNotBlank()) "ARTICLE" else "AUDIO"
        }
    }

    companion object {
        const val DEFAULT_STUDIO_ID = "samyuktha_studio_default"

        private val MEMBER_NESTED_MAP_KEYS = listOf(
            "recentPackage", "currentPackage", "activePackage", "packageDetails", "packageInfo",
            "membership", "subscription", "payment", "latestPayment", "recentPayment", "lastPayment",
            "feeDetails", "fees", "billing", "invoice", "receipt"
        )

        private val MEMBER_PAYMENT_ARRAY_KEYS = listOf(
            "feeRecords", "fee_records",
            "payments", "paymentHistory", "feeHistory", "feesHistory",
            "transactions", "invoices", "receipts", "packages", "subscriptions",
            "membershipHistory", "renewals"
        )

        private val AMOUNT_KEYS = arrayOf(
            "feesPaid", "feePaid", "paidFees", "paidFee", "fees_paid", "fee_paid",
            "paidAmount", "amountPaid", "paid_amount", "amount_paid",
            "totalPaid", "total_paid", "totalFees", "totalFee", "total_fees", "total_fee",
            "feesAmount", "feeAmount", "fee_amount", "fees_amount",
            "packageFee", "packageFees", "package_fee", "package_fees", "packagePrice", "package_price",
            "membershipFee", "membership_fee", "netAmount", "finalAmount", "payableAmount",
            "lastPaymentAmount", "last_payment_amount", "recentFee", "recentFees",
            "discountedPrice", "discounted_price", "fees", "fee", "amount", "price"
        )

        private val PAID_DATE_KEYS = arrayOf(
            "feesPaidDate", "feePaidDate", "fees_paid_date", "fee_paid_date",
            "paymentDate", "payment_date", "paidDate", "paid_date",
            "paidOn", "paid_on", "paidAt", "paid_at", "datePaid", "date_paid",
            "lastPaymentDate", "last_payment_date", "lastPaidDate", "lastPaidOn",
            "feeDate", "feesDate", "fee_date", "fees_date",
            "transactionDate", "receiptDate", "invoiceDate", "billingDate",
            "renewalDate", "renewedOn", "subscribedAt"
        )

        private val START_DATE_KEYS = arrayOf(
            "startDate", "start_date", "membershipStartDate", "membership_start_date",
            "packageStartDate", "package_start_date", "planStartDate", "plan_start_date",
            "cycleStartDate", "joiningDate", "joining_date", "joinedDate", "joined_date",
            "joinDate", "join_date", "enrolledDate", "enrollmentDate",
            "activationDate", "effectiveFrom", "validFrom", "valid_from",
            "membershipStart", "fromDate", "start"
        )

        private val END_DATE_KEYS = arrayOf(
            "expires", "expiryDate", "expiry_date", "expireDate", "expire_date",
            "expiresAt", "expires_at", "expiresOn", "expires_on",
            "validUntil", "valid_until", "validTill", "valid_till", "validTo", "valid_to",
            "endDate", "end_date", "membershipEndDate", "membership_end_date",
            "packageEndDate", "package_end_date", "planEndDate", "plan_end_date",
            "cycleEndDate", "nextRenewalDate", "renewalDueDate", "dueDate",
            "toDate", "expiry"
        )

        private val PACKAGE_NAME_KEYS = arrayOf(
            "plan", "packageName", "package_name", "packageTitle", "package_title",
            "membershipPlan", "membership_plan", "membershipType", "subscriptionPlan",
            "planName", "plan_name", "package", "membership", "tier"
        )

        private val PAYMENT_METHOD_KEYS = arrayOf(
            "paymentMethod", "payment_method", "paymentMode", "payment_mode",
            "mode", "method", "channel", "paidVia", "paid_via"
        )

        private val PAYMENT_STATUS_KEYS = arrayOf(
            "paymentStatus", "payment_status", "feeStatus", "fee_status", "status", "state"
        )

        private val RECEIPT_KEYS = arrayOf(
            "receiptNumber", "receipt_number", "receiptNo", "receipt_no",
            "invoiceNumber", "invoiceNo", "transactionId", "transaction_id",
            "referenceId", "ref", "paymentNotes", "payment_notes", "notes"
        )

        private val ASSESSMENT_NESTED_MAP_KEYS = listOf(
            "latestAssessment", "recentAssessment", "currentAssessment", "trainerAssessmentDetails",
            "assessmentDetails", "assessmentSummary", "fitnessProfile", "trainerDetails"
        )

        private val TRAINER_NAME_KEYS = arrayOf(
            "trainerName", "trainer_name", "assignedTrainer", "assigned_trainer",
            "coachName", "coach_name", "trainer", "coach", "instructorName", "instructor", "assessedBy"
        )

        private val ASSESSMENT_DATE_KEYS = arrayOf(
            "assessmentDate", "assessment_date", "lastAssessmentDate", "last_assessment_date",
            "evaluatedOn", "evaluatedAt", "assessedOn", "assessedAt", "recordedAt", "date"
        )

        private val FITNESS_GOALS_KEYS = arrayOf(
            "fitnessGoals", "fitness_goals", "fitnessGoal", "fitness_goal",
            "goals", "memberGoals", "wellnessGoals", "goal"
        )

        private val TRAINER_ASSESSMENT_KEYS = arrayOf(
            "trainerAssessment", "trainer_assessment", "assessmentNotes", "assessment_notes",
            "assessmentSummary", "trainerNotes", "trainer_notes", "assessment",
            "clinicalAssessment", "evaluation", "observations"
        )

        private val FITNESS_ACTION_PLAN_KEYS = arrayOf(
            "fitnessActionPlan", "fitness_action_plan", "actionPlan", "action_plan",
            "fitnessPlan", "fitness_plan", "recommendedPlan", "yogaPlan", "workoutPlan", "carePlan"
        )

        private val ASSESSMENT_HISTORY_KEYS = listOf(
            "assessmentHistory", "assessment_history", "assessment History",
            "assessments", "assessmentRecords", "assessment_records",
            "trainerAssessments", "evaluationHistory"
        )

        private fun mergeMemberEntities(primary: MemberEntity, secondary: MemberEntity): MemberEntity {
            return primary.copy(
                name = primary.name.ifBlank { secondary.name },
                mobile = primary.mobile.ifBlank { secondary.mobile },
                plan = primary.plan.ifBlank { secondary.plan },
                packageId = primary.packageId.ifBlank { secondary.packageId },
                startDate = primary.startDate.ifBlank { secondary.startDate },
                expires = primary.expires.ifBlank { secondary.expires },
                feesPaid = primary.feesPaid.ifBlank { secondary.feesPaid },
                feesPaidDate = primary.feesPaidDate.ifBlank { secondary.feesPaidDate },
                paymentStatus = primary.paymentStatus.ifBlank { secondary.paymentStatus },
                paymentMethod = primary.paymentMethod.ifBlank { secondary.paymentMethod },
                paymentNotes = primary.paymentNotes.ifBlank { secondary.paymentNotes },
                preferredSlot = primary.preferredSlot.ifBlank { secondary.preferredSlot },
                branchId = primary.branchId.ifBlank { secondary.branchId },
                branchName = primary.branchName.ifBlank { secondary.branchName },
                trainerName = primary.trainerName.ifBlank { secondary.trainerName },
                assessmentDate = primary.assessmentDate.ifBlank { secondary.assessmentDate },
                fitnessGoals = primary.fitnessGoals.ifBlank { secondary.fitnessGoals },
                trainerAssessment = primary.trainerAssessment.ifBlank { secondary.trainerAssessment },
                fitnessActionPlan = primary.fitnessActionPlan.ifBlank { secondary.fitnessActionPlan },
                assessmentHistory = primary.assessmentHistory.ifEmpty { secondary.assessmentHistory },
                photoUri = primary.photoUri.ifBlank { secondary.photoUri }
            )
        }

        private fun formatFlexibleTextValue(raw: Any?): String {
            return when (raw) {
                null -> ""
                is String -> raw.trim()
                is Number -> raw.toString()
                is Timestamp, is Date -> formatScalarValue(raw)
                is List<*> -> raw.mapNotNull { item ->
                    val text = when (item) {
                        is String -> item.trim()
                        is Map<*, *> -> listOf("text", "title", "goal", "plan", "description", "summary", "value", "note", "name")
                            .firstNotNullOfOrNull { k -> formatScalarValue(item[k]).takeIf { it.isNotBlank() } }
                            .orEmpty()
                        else -> formatScalarValue(item)
                    }
                    text.takeIf { it.isNotBlank() }
                }.joinToString("\n")
                is Map<*, *> -> listOf("text", "summary", "description", "notes", "value", "plan", "goals", "name")
                    .firstNotNullOfOrNull { k -> formatFlexibleTextValue(raw[k]).takeIf { it.isNotBlank() } }
                    .orEmpty()
                else -> ""
            }
        }

        private fun readFlexibleTextFromTree(
            root: Map<String, Any?>,
            nestedMapKeys: List<String>,
            vararg fieldKeys: String
        ): String {
            for (key in fieldKeys) {
                val value = formatFlexibleTextValue(root[key])
                if (value.isNotBlank()) return value
            }
            for (containerKey in nestedMapKeys) {
                val container = root[containerKey] as? Map<*, *> ?: continue
                for (key in fieldKeys) {
                    val value = formatFlexibleTextValue(container[key])
                    if (value.isNotBlank()) return value
                }
            }
            return ""
        }

        private fun parseAssessmentHistory(
            memberId: String,
            data: Map<String, Any?>
        ): List<AssessmentHistoryEntry> {
            val rawContainers = ASSESSMENT_HISTORY_KEYS.mapNotNull { key -> data[key] }
            if (rawContainers.isEmpty()) return emptyList()

            val parsed = mutableListOf<AssessmentHistoryEntry>()
            for (rawContainer in rawContainers) {
                when (rawContainer) {
                    is List<*> -> {
                        rawContainer.forEachIndexed { idx, item ->
                            mapAssessmentHistoryItem(
                                fallbackId = "${memberId}_ah_$idx",
                                item = item,
                                fallbackOrder = (idx + 1).toLong()
                            )?.let { parsed.add(it) }
                        }
                    }
                    is Map<*, *> -> {
                        var idx = 0
                        rawContainer.forEach { (k, v) ->
                            val keyId = (k as? String)?.takeIf { it.isNotBlank() } ?: "${memberId}_ah_map_$idx"
                            mapAssessmentHistoryItem(
                                fallbackId = keyId,
                                item = v,
                                fallbackOrder = (idx + 1).toLong()
                            )?.let { parsed.add(it) }
                            idx++
                        }
                    }
                    is String -> {
                        val cleaned = rawContainer.trim()
                        if (cleaned.isNotBlank()) {
                            parsed.add(
                                AssessmentHistoryEntry(
                                    id = "${memberId}_ah_str",
                                    trainerAssessment = cleaned
                                )
                            )
                        }
                    }
                }
            }

            return parsed
                .distinctBy {
                    listOf(
                        it.date.lowercase(Locale.ENGLISH),
                        it.trainerName.lowercase(Locale.ENGLISH),
                        it.fitnessGoals.lowercase(Locale.ENGLISH),
                        it.trainerAssessment.lowercase(Locale.ENGLISH),
                        it.fitnessActionPlan.lowercase(Locale.ENGLISH),
                        it.notes.lowercase(Locale.ENGLISH)
                    ).joinToString("|")
                }
                .sortedByDescending { it.sortEpochSeconds }
        }

        private fun mapAssessmentHistoryItem(
            fallbackId: String,
            item: Any?,
            fallbackOrder: Long
        ): AssessmentHistoryEntry? {
            return when (item) {
                is String -> {
                    val cleaned = item.trim()
                    if (cleaned.isBlank()) null
                    else AssessmentHistoryEntry(
                        id = fallbackId,
                        trainerAssessment = cleaned,
                        sortEpochSeconds = fallbackOrder
                    )
                }
                is Map<*, *> -> {
                    val map = item.entries
                        .mapNotNull { (k, v) -> (k as? String)?.let { key -> key to v } }
                        .toMap()
                    val rawDate = readFlexibleTextFromTree(map, emptyList(), *ASSESSMENT_DATE_KEYS, "createdAt", "updatedAt", "timestamp")
                    val formattedDate = formatDisplayDate(rawDate)
                    val trainer = readFlexibleTextFromTree(map, emptyList(), *TRAINER_NAME_KEYS)
                    val goals = readFlexibleTextFromTree(map, emptyList(), *FITNESS_GOALS_KEYS)
                    val assessment = readFlexibleTextFromTree(map, emptyList(), *TRAINER_ASSESSMENT_KEYS, "summary")
                    val actionPlan = readFlexibleTextFromTree(map, emptyList(), *FITNESS_ACTION_PLAN_KEYS)
                    val extraNotes = readFlexibleTextFromTree(map, emptyList(), "notes", "remarks", "comment", "details")
                        .takeIf { it.isNotBlank() && it != assessment }
                        .orEmpty()

                    if (formattedDate.isBlank() && trainer.isBlank() && goals.isBlank() &&
                        assessment.isBlank() && actionPlan.isBlank() && extraNotes.isBlank()
                    ) {
                        return null
                    }

                    val epoch = listOf(
                        extractEpochSeconds(map["assessmentDate"]),
                        extractEpochSeconds(map["assessment_date"]),
                        extractEpochSeconds(map["date"]),
                        extractEpochSeconds(map["updatedAt"]),
                        extractEpochSeconds(map["createdAt"]),
                        extractEpochSeconds(map["timestamp"]),
                        extractEpochSeconds(rawDate),
                        fallbackOrder
                    ).firstOrNull { it > 0L } ?: fallbackOrder

                    AssessmentHistoryEntry(
                        id = readFlexibleTextFromTree(map, emptyList(), "id").ifBlank { fallbackId },
                        date = formattedDate,
                        trainerName = trainer,
                        fitnessGoals = goals,
                        trainerAssessment = assessment,
                        fitnessActionPlan = actionPlan,
                        notes = extraNotes,
                        sortEpochSeconds = epoch
                    )
                }
                else -> null
            }
        }

        private fun formatScalarValue(raw: Any?): String {
            return when (raw) {
                is String -> raw.trim()
                is Long -> raw.toString()
                is Int -> raw.toString()
                is Double -> {
                    if (raw.isNaN() || raw.isInfinite()) ""
                    else if (raw % 1.0 == 0.0) raw.toLong().toString()
                    else String.format(Locale.ENGLISH, "%.2f", raw).trimEnd('0').trimEnd('.')
                }
                is Float -> {
                    if (raw.isNaN() || raw.isInfinite()) ""
                    else if (raw % 1f == 0f) raw.toLong().toString()
                    else String.format(Locale.ENGLISH, "%.2f", raw).trimEnd('0').trimEnd('.')
                }
                is Number -> raw.toString()
                is Timestamp -> formatDisplayDate(
                    Instant.ofEpochSecond(raw.seconds, raw.nanoseconds.toLong())
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                )
                is Date -> formatDisplayDate(
                    raw.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
                )
                else -> ""
            }
        }

        private fun extractEpochSeconds(raw: Any?): Long {
            return when (raw) {
                is Timestamp -> raw.seconds
                is Date -> raw.time / 1000L
                is Number -> {
                    val value = raw.toLong()
                    if (value > 10_000_000_000L) value / 1000L else value
                }
                is String -> {
                    val parsed = parseFlexibleDate(raw)
                    parsed?.atStartOfDay(ZoneId.systemDefault())?.toEpochSecond() ?: 0L
                }
                else -> 0L
            }
        }

        private fun readFromMapTree(
            root: Map<String, Any?>,
            nestedMapKeys: List<String>,
            vararg fieldKeys: String,
            default: String = ""
        ): String {
            for (key in fieldKeys) {
                val scalar = formatScalarValue(root[key])
                if (scalar.isNotBlank()) return scalar
            }
            for (containerKey in nestedMapKeys) {
                val container = root[containerKey] as? Map<*, *> ?: continue
                for (key in fieldKeys) {
                    val scalar = formatScalarValue(container[key])
                    if (scalar.isNotBlank()) return scalar
                }
            }
            return default
        }

        fun mapMemberFromRawMap(
            id: String,
            data: Map<String, Any?>,
            fallbackStudioId: String = DEFAULT_STUDIO_ID,
            resolvedPhoto: String = "",
            createdTs: Timestamp? = data["createdAt"] as? Timestamp,
            updatedTs: Timestamp? = data["updatedAt"] as? Timestamp
        ): MemberEntity {
            val embeddedPayments = MEMBER_PAYMENT_ARRAY_KEYS.flatMap { arrayKey ->
                val list = data[arrayKey] as? List<*> ?: return@flatMap emptyList()
                list.mapIndexedNotNull { idx, item ->
                    val entryMap = (item as? Map<*, *>)
                        ?.entries
                        ?.mapNotNull { (k, v) -> (k as? String)?.let { key -> key to v } }
                        ?.toMap()
                        ?: return@mapIndexedNotNull null
                    mapPaymentFromRawMap(
                        id = "${id}_${arrayKey}_$idx",
                        data = entryMap,
                        fallbackMemberId = id,
                        fallbackOrderEpoch = (idx + 1).toLong(),
                        source = "embedded_$arrayKey"
                    )
                }
            }

            val nonVoidEmbedded = embeddedPayments.filterNot { isVoidedPaymentStatus(it.paymentStatus) }
            val latestEmbedded = (nonVoidEmbedded.ifEmpty { embeddedPayments })
                .maxByOrNull { it.sortEpochSeconds }

            val flatOrNestedPlan = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *PACKAGE_NAME_KEYS)
            val flatOrNestedPackageId = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, "packageId", "package_id", "planId", "plan_id")
            val flatOrNestedStartDate = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *START_DATE_KEYS)
            val flatOrNestedExpires = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *END_DATE_KEYS)
            val flatOrNestedFees = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *AMOUNT_KEYS)
            val flatOrNestedFeesDate = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *PAID_DATE_KEYS)
            val flatOrNestedMethod = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *PAYMENT_METHOD_KEYS)
            val flatOrNestedStatus = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, "paymentStatus", "payment_status", "feeStatus", "fee_status")
            val flatOrNestedReceipt = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *RECEIPT_KEYS)

            val memberDocEpoch = maxOf(
                updatedTs?.seconds ?: 0L,
                extractEpochSeconds(flatOrNestedFeesDate),
                createdTs?.seconds ?: 0L
            )
            val useEmbeddedPayment = latestEmbedded != null &&
                latestEmbedded.amountPaid.isNotBlank() &&
                (flatOrNestedFees.isBlank() || shouldPreferExternalPayment(
                    memberFeesPaid = flatOrNestedFees,
                    memberFeesDate = flatOrNestedFeesDate,
                    memberDocEpochSeconds = memberDocEpoch,
                    payment = latestEmbedded
                ))

            val assessmentHistory = parseAssessmentHistory(id, data)
            val latestAssessmentEntry = assessmentHistory.firstOrNull()
            val resolvedTrainerName = readFlexibleTextFromTree(data, ASSESSMENT_NESTED_MAP_KEYS, *TRAINER_NAME_KEYS)
                .ifBlank { latestAssessmentEntry?.trainerName.orEmpty() }
            val resolvedAssessmentDateRaw = readFlexibleTextFromTree(
                data,
                ASSESSMENT_NESTED_MAP_KEYS,
                "assessmentDate", "assessment_date", "lastAssessmentDate", "last_assessment_date",
                "evaluatedOn", "evaluatedAt", "assessedOn", "assessedAt"
            ).ifBlank { latestAssessmentEntry?.date.orEmpty() }
            val resolvedAssessmentDate = formatDisplayDate(resolvedAssessmentDateRaw)
            val resolvedFitnessGoals = readFlexibleTextFromTree(data, ASSESSMENT_NESTED_MAP_KEYS, *FITNESS_GOALS_KEYS)
                .ifBlank { latestAssessmentEntry?.fitnessGoals.orEmpty() }
            val resolvedTrainerAssessment = readFlexibleTextFromTree(data, ASSESSMENT_NESTED_MAP_KEYS, *TRAINER_ASSESSMENT_KEYS)
                .ifBlank { latestAssessmentEntry?.trainerAssessment.orEmpty() }
            val resolvedActionPlan = readFlexibleTextFromTree(data, ASSESSMENT_NESTED_MAP_KEYS, *FITNESS_ACTION_PLAN_KEYS)
                .ifBlank { latestAssessmentEntry?.fitnessActionPlan.orEmpty() }

            return MemberEntity(
                id = id,
                userId = readFromMapTree(data, emptyList(), "userId", "studioId", "ownerUid").ifBlank { fallbackStudioId },
                name = readFromMapTree(data, emptyList(), "name", "fullName", "member_name", "memberName"),
                mobile = readFromMapTree(data, emptyList(), "mobile", "phone", "phoneNumber", "contact"),
                gender = readFromMapTree(data, emptyList(), "gender").ifBlank { "Female" },
                age = readFromMapTree(data, emptyList(), "age"),
                plan = if (useEmbeddedPayment) latestEmbedded!!.packageName.ifBlank { flatOrNestedPlan } else flatOrNestedPlan.ifBlank { latestEmbedded?.packageName.orEmpty() },
                packageId = flatOrNestedPackageId.ifBlank { latestEmbedded?.packageId.orEmpty() },
                status = readFromMapTree(data, emptyList(), "status").ifBlank { "Active" },
                startDate = if (useEmbeddedPayment) latestEmbedded!!.startDate.ifBlank { flatOrNestedStartDate } else flatOrNestedStartDate.ifBlank { latestEmbedded?.startDate.orEmpty() },
                expires = if (useEmbeddedPayment) latestEmbedded!!.endDate.ifBlank { flatOrNestedExpires } else flatOrNestedExpires.ifBlank { latestEmbedded?.endDate.orEmpty() },
                feesPaid = if (useEmbeddedPayment) latestEmbedded!!.amountPaid else flatOrNestedFees,
                feesPaidDate = if (useEmbeddedPayment) latestEmbedded!!.paidDate.ifBlank { flatOrNestedFeesDate } else flatOrNestedFeesDate.ifBlank { latestEmbedded?.paidDate.orEmpty() },
                paymentStatus = if (useEmbeddedPayment) latestEmbedded!!.paymentStatus.ifBlank { flatOrNestedStatus } else flatOrNestedStatus.ifBlank { latestEmbedded?.paymentStatus.orEmpty() },
                paymentMethod = if (useEmbeddedPayment) latestEmbedded!!.paymentMethod.ifBlank { flatOrNestedMethod } else flatOrNestedMethod.ifBlank { latestEmbedded?.paymentMethod.orEmpty() },
                paymentNotes = if (useEmbeddedPayment) latestEmbedded!!.receiptRef.ifBlank { flatOrNestedReceipt } else flatOrNestedReceipt.ifBlank { latestEmbedded?.receiptRef.orEmpty() },
                bodyWeight = readFromMapTree(data, emptyList(), "bodyWeight", "weight"),
                healthConditions = readFromMapTree(data, emptyList(), "healthConditions", "health"),
                yogaExperience = readFromMapTree(data, emptyList(), "yogaExperience", "experience"),
                preferredSlot = readFromMapTree(data, emptyList(), "preferredSlot", "slot", "rhythm"),
                customMessage = readFromMapTree(data, emptyList(), "customMessage", "message"),
                branchId = readFromMapTree(data, emptyList(), "branchId", "branch_id", "branchCode"),
                branchName = readFromMapTree(data, emptyList(), "branchName", "branch_name", "branch"),
                trainerName = resolvedTrainerName,
                assessmentDate = resolvedAssessmentDate,
                fitnessGoals = resolvedFitnessGoals,
                trainerAssessment = resolvedTrainerAssessment,
                fitnessActionPlan = resolvedActionPlan,
                assessmentHistory = assessmentHistory,
                photoUri = resolvedPhoto,
                createdAt = createdTs,
                updatedAt = updatedTs
            )
        }

        fun mapMemberSnapshot(
            doc: DocumentSnapshot,
            fallbackStudioId: String = DEFAULT_STUDIO_ID
        ): MemberEntity? {
            if (!doc.exists()) return null
            val data = doc.data ?: emptyMap()
            val resolvedPhoto = MemberPhotoUtils.extractBestPhotoSource(doc)
            val createdTs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            return mapMemberFromRawMap(
                id = doc.id,
                data = data,
                fallbackStudioId = fallbackStudioId,
                resolvedPhoto = resolvedPhoto,
                createdTs = createdTs,
                updatedTs = updatedTs
            )
        }

        fun mapPaymentFromRawMap(
            id: String,
            data: Map<String, Any?>,
            fallbackMemberId: String = "",
            fallbackOrderEpoch: Long = 0L,
            source: String = ""
        ): MemberPaymentEntity? {
            val amountPaid = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *AMOUNT_KEYS)
            val paidDate = readFromMapTree(
                data,
                MEMBER_NESTED_MAP_KEYS,
                *PAID_DATE_KEYS,
                "date", "createdAt", "timestamp"
            )
            val startDate = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *START_DATE_KEYS)
            val endDate = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *END_DATE_KEYS)
            val packageName = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *PACKAGE_NAME_KEYS)
            val packageId = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, "packageId", "package_id", "planId", "plan_id")

            if (amountPaid.isBlank() && paidDate.isBlank() && endDate.isBlank() && startDate.isBlank()) {
                return null
            }

            val paymentOwnerContainers = listOf("member", "student", "client", "customer", "user") + MEMBER_NESTED_MAP_KEYS
            val docUserId = readFromMapTree(data, emptyList(), "userId")
            val resolvedMemberId = readFromMapTree(
                data,
                paymentOwnerContainers,
                "memberId", "member_id", "studentId", "student_id", "clientId", "client_id", "memberDocId", "id"
            ).ifBlank {
                if (docUserId.isNotBlank() && docUserId != DEFAULT_STUDIO_ID) docUserId else fallbackMemberId
            }

            val sortEpoch = listOf(
                extractEpochSeconds(data["paidAt"]),
                extractEpochSeconds(data["paid_at"]),
                extractEpochSeconds(data["paymentDate"]),
                extractEpochSeconds(data["feesPaidDate"]),
                extractEpochSeconds(data["paidOn"]),
                extractEpochSeconds(data["date"]),
                extractEpochSeconds(data["updatedAt"]),
                extractEpochSeconds(data["createdAt"]),
                extractEpochSeconds(paidDate),
                fallbackOrderEpoch
            ).firstOrNull { it > 0L } ?: fallbackOrderEpoch

            return MemberPaymentEntity(
                id = id,
                memberId = resolvedMemberId,
                memberName = readFromMapTree(data, paymentOwnerContainers, "memberName", "member_name", "studentName", "clientName", "name", "fullName"),
                memberMobile = readFromMapTree(data, paymentOwnerContainers, "memberMobile", "member_mobile", "mobile", "phone", "phoneNumber", "contact"),
                packageId = packageId,
                packageName = packageName,
                amountPaid = amountPaid,
                currency = readFromMapTree(data, emptyList(), "currency", "currencyCode"),
                paidDate = paidDate,
                startDate = startDate,
                endDate = endDate,
                paymentMethod = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *PAYMENT_METHOD_KEYS),
                paymentStatus = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *PAYMENT_STATUS_KEYS),
                receiptRef = readFromMapTree(data, MEMBER_NESTED_MAP_KEYS, *RECEIPT_KEYS),
                sortEpochSeconds = sortEpoch,
                source = source
            )
        }

        fun mapPaymentSnapshot(
            doc: DocumentSnapshot,
            fallbackMemberId: String = "",
            source: String = ""
        ): MemberPaymentEntity? {
            if (!doc.exists()) return null
            val data = doc.data ?: return null
            return mapPaymentFromRawMap(
                id = doc.id,
                data = data,
                fallbackMemberId = fallbackMemberId,
                source = source
            )
        }

        fun mapPackageSnapshot(
            doc: DocumentSnapshot,
            fallbackStudioId: String = DEFAULT_STUDIO_ID
        ): PackageEntity? {
            if (!doc.exists()) return null
            val data = doc.data ?: return null
            val name = readFromMapTree(data, emptyList(), "name", "title", "packageName", "package_name", "planName")
            val price = readFromMapTree(data, emptyList(), "price", "fee", "fees", "amount", "packageFee", "packagePrice").ifBlank { "0" }
            if (name.isBlank()) return null
            return PackageEntity(
                id = doc.id,
                userId = readFromMapTree(data, emptyList(), "userId", "studioId").ifBlank { fallbackStudioId },
                branchId = readFromMapTree(data, emptyList(), "branchId", "branch_id"),
                name = name,
                type = readFromMapTree(data, emptyList(), "type", "category").ifBlank { "Monthly Package" },
                duration = readFromMapTree(data, emptyList(), "duration", "validity", "cycle").ifBlank { "1 Month" },
                price = price,
                discountedPrice = readFromMapTree(data, emptyList(), "discountedPrice", "discounted_price", "offerPrice", "salePrice"),
                description = readFromMapTree(data, emptyList(), "description", "notes"),
                createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        }

        private fun isVoidedPaymentStatus(status: String): Boolean {
            val lower = status.trim().lowercase(Locale.ENGLISH)
            if (lower.isBlank()) return false
            return lower in listOf("cancelled", "canceled", "failed", "refunded", "void", "voided", "declined", "rejected")
        }

        private fun shouldPreferExternalPayment(
            memberFeesPaid: String,
            memberFeesDate: String,
            memberDocEpochSeconds: Long,
            payment: MemberPaymentEntity
        ): Boolean {
            if (payment.amountPaid.isBlank()) return false
            if (memberFeesPaid.isBlank()) return true

            val payDate = parseFlexibleDate(payment.paidDate)
            val memDate = parseFlexibleDate(memberFeesDate)
            if (payDate != null && memDate != null) {
                if (payDate.isAfter(memDate)) return true
                if (payDate.isBefore(memDate)) return false
            } else if (payDate != null && memDate == null) {
                if (memberDocEpochSeconds > 0L && payment.sortEpochSeconds > 0L) {
                    return payment.sortEpochSeconds >= memberDocEpochSeconds
                }
                return true
            }

            return payment.sortEpochSeconds >= memberDocEpochSeconds
        }

        private fun doesPaymentBelongToMember(payment: MemberPaymentEntity, member: MemberEntity): Boolean {
            if (payment.memberId.isNotBlank() && payment.memberId == member.id) return true
            if (payment.memberMobile.isNotBlank() &&
                member.mobile.isNotBlank() &&
                AuthSessionManager.mobilesMatch(payment.memberMobile, member.mobile)
            ) return true
            if (payment.memberName.isNotBlank() &&
                member.name.isNotBlank() &&
                AuthSessionManager.normalizeMemberName(payment.memberName) == AuthSessionManager.normalizeMemberName(member.name)
            ) return true
            return false
        }

        fun formatCurrencyAmount(raw: String, currencyCode: String = "INR"): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            val hasExplicitSymbol = trimmed.any { it == '₹' || it == '$' || it == '€' || it == '£' } ||
                Regex("""^(INR|USD|EUR|GBP|RS\.?)\b""", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)
            if (hasExplicitSymbol) return trimmed

            val cleanedNumeric = trimmed.replace(",", "").trim()
            val number = cleanedNumeric.toDoubleOrNull() ?: return trimmed
            val symbol = when (currencyCode.uppercase(Locale.ENGLISH)) {
                "USD" -> "$"
                "EUR" -> "€"
                "GBP" -> "£"
                else -> "₹"
            }
            val formatter = DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.ENGLISH))
            return "$symbol${formatter.format(number)}"
        }

        fun resolveBranchDisplayName(
            member: MemberEntity,
            branches: List<BranchEntity> = emptyList()
        ): String {
            val cleanId = member.branchId.trim()
            if (cleanId.isNotBlank()) {
                val matched = branches.firstOrNull {
                    it.effectiveBranchId.equals(cleanId, ignoreCase = true) ||
                        it.id.equals(cleanId, ignoreCase = true) ||
                        it.code.equals(cleanId, ignoreCase = true)
                }
                if (matched != null && matched.name.isNotBlank()) return matched.name
            }
            if (member.branchName.isNotBlank()) return member.branchName.trim()
            if (cleanId.isNotBlank() && !cleanId.equals("ALL", ignoreCase = true)) {
                return cleanId.lowercase(Locale.ENGLISH)
                    .split(Regex("[_\\s-]+"))
                    .filter { it.isNotBlank() }
                    .joinToString(" ") { part ->
                        part.replaceFirstChar { ch -> ch.titlecase(Locale.ENGLISH) }
                    }
            }
            return ""
        }

        private fun findMatchingPackage(
            packages: List<PackageEntity>,
            packageId: String,
            packageName: String,
            memberBranchId: String = ""
        ): PackageEntity? {
            if (packages.isEmpty()) return null
            if (packageId.isNotBlank()) {
                packages.firstOrNull { it.id == packageId }?.let { return it }
            }
            val normalizedTarget = packageName.trim().lowercase(Locale.ENGLISH)
            if (normalizedTarget.isBlank()) return null

            val cleanBranch = memberBranchId.trim()
            val exactMatches = packages.filter { it.name.trim().lowercase(Locale.ENGLISH) == normalizedTarget }
            if (exactMatches.isNotEmpty()) {
                if (cleanBranch.isNotBlank()) {
                    exactMatches.firstOrNull { it.branchId.equals(cleanBranch, ignoreCase = true) }?.let { return it }
                    exactMatches.firstOrNull { it.branchId.equals("ALL", ignoreCase = true) || it.branchId.isBlank() }?.let { return it }
                }
                return exactMatches.first()
            }

            val partialMatches = packages.filter { pkg ->
                val pkgName = pkg.name.trim().lowercase(Locale.ENGLISH)
                pkgName.isNotBlank() && (pkgName.contains(normalizedTarget) || normalizedTarget.contains(pkgName))
            }
            if (partialMatches.isNotEmpty() && cleanBranch.isNotBlank()) {
                partialMatches.firstOrNull { it.branchId.equals(cleanBranch, ignoreCase = true) }?.let { return it }
                partialMatches.firstOrNull { it.branchId.equals("ALL", ignoreCase = true) || it.branchId.isBlank() }?.let { return it }
            }
            return partialMatches.firstOrNull()
        }

        private fun inferEndDateFromDuration(startDateStr: String, durationStr: String): String {
            val start = parseFlexibleDate(startDateStr) ?: return ""
            val lower = durationStr.trim().lowercase(Locale.ENGLISH)
            val count = Regex("""\d+""").find(lower)?.value?.toLongOrNull() ?: 1L
            val computed = when {
                lower.contains("year") -> start.plusYears(count)
                lower.contains("quarter") -> start.plusMonths(3L * count)
                lower.contains("half") && lower.contains("year") -> start.plusMonths(6L)
                lower.contains("month") -> start.plusMonths(count)
                lower.contains("week") -> start.plusWeeks(count)
                lower.contains("day") -> start.plusDays(count)
                else -> return ""
            }
            return formatDisplayDate(computed)
        }

        fun resolveMembershipPackageSummary(
            member: MemberEntity,
            memberSubPayments: List<MemberPaymentEntity> = emptyList(),
            studioPayments: List<MemberPaymentEntity> = emptyList(),
            packages: List<PackageEntity> = emptyList(),
            currencyCode: String = "INR"
        ): ResolvedMembershipPackageSummary {
            val matchedPayments = buildList {
                addAll(memberSubPayments)
                addAll(studioPayments.filter { doesPaymentBelongToMember(it, member) })
            }
            val nonVoidPayments = matchedPayments.filterNot { isVoidedPaymentStatus(it.paymentStatus) }
            val latestPayment = (nonVoidPayments.ifEmpty { matchedPayments })
                .sortedWith(
                    compareByDescending<MemberPaymentEntity> { it.sortEpochSeconds }
                        .thenByDescending { parseFlexibleDate(it.paidDate) ?: LocalDate.MIN }
                )
                .firstOrNull()

            val memberDocEpoch = maxOf(
                member.updatedAt?.seconds ?: 0L,
                extractEpochSeconds(member.feesPaidDate),
                member.createdAt?.seconds ?: 0L
            )
            val usePaymentRecord = latestPayment != null && shouldPreferExternalPayment(
                memberFeesPaid = member.feesPaid,
                memberFeesDate = member.feesPaidDate,
                memberDocEpochSeconds = memberDocEpoch,
                payment = latestPayment
            )

            val resolvedPackageName = when {
                usePaymentRecord && latestPayment!!.packageName.isNotBlank() -> latestPayment.packageName
                member.plan.isNotBlank() -> member.plan
                !latestPayment?.packageName.isNullOrBlank() -> latestPayment!!.packageName
                else -> "Studio Membership"
            }

            val matchedPackage = findMatchingPackage(
                packages = packages,
                packageId = member.packageId.ifBlank { latestPayment?.packageId.orEmpty() },
                packageName = resolvedPackageName,
                memberBranchId = member.branchId
            )

            val explicitFeeRaw = if (usePaymentRecord) {
                latestPayment!!.amountPaid.ifBlank { member.feesPaid }
            } else {
                member.feesPaid.ifBlank { latestPayment?.amountPaid.orEmpty() }
            }
            val isFromPackageFallback = explicitFeeRaw.isBlank() && matchedPackage != null && matchedPackage.effectivePriceValue > 0.0
            val resolvedFeeRaw = explicitFeeRaw.ifBlank {
                if (isFromPackageFallback) {
                    val v = matchedPackage!!.effectivePriceValue
                    if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
                } else {
                    ""
                }
            }
            val effectiveCurrency = latestPayment?.currency?.ifBlank { currencyCode } ?: currencyCode
            val feesPaidDisplay = formatCurrencyAmount(resolvedFeeRaw, effectiveCurrency).ifBlank { "Not recorded" }

            val rawPaidDate = if (usePaymentRecord) {
                latestPayment!!.paidDate.ifBlank { member.feesPaidDate }
            } else {
                member.feesPaidDate.ifBlank { latestPayment?.paidDate.orEmpty() }
            }
            val feesPaidDateDisplay = formatDisplayDate(rawPaidDate).ifBlank { "Not recorded" }

            val rawStartDate = if (usePaymentRecord && latestPayment!!.startDate.isNotBlank()) {
                latestPayment.startDate
            } else {
                member.startDate.ifBlank { latestPayment?.startDate.orEmpty() }
            }
            val startDateDisplay = formatDisplayDate(rawStartDate).ifBlank { "Recorded" }

            val explicitEndDate = if (usePaymentRecord && latestPayment!!.endDate.isNotBlank()) {
                val paymentEnd = parseFlexibleDate(latestPayment.endDate)
                val memberEnd = parseFlexibleDate(member.expires)
                when {
                    paymentEnd != null && memberEnd != null && paymentEnd.isAfter(memberEnd) -> latestPayment.endDate
                    member.expires.isBlank() -> latestPayment.endDate
                    else -> member.expires
                }
            } else {
                member.expires.ifBlank { latestPayment?.endDate.orEmpty() }
            }
            val rawEndDate = explicitEndDate.ifBlank {
                if (rawStartDate.isNotBlank() && matchedPackage != null) {
                    inferEndDateFromDuration(rawStartDate, matchedPackage.duration)
                } else {
                    ""
                }
            }
            val endDateDisplay = formatDisplayDate(rawEndDate).ifBlank { "Ongoing" }

            val method = if (usePaymentRecord) {
                latestPayment!!.paymentMethod.ifBlank { member.paymentMethod }
            } else {
                member.paymentMethod.ifBlank { latestPayment?.paymentMethod.orEmpty() }
            }
            val statusLabel = if (usePaymentRecord) {
                latestPayment!!.paymentStatus.ifBlank { member.paymentStatus }
            } else {
                member.paymentStatus.ifBlank { latestPayment?.paymentStatus.orEmpty() }
            }.ifBlank {
                when {
                    explicitFeeRaw.isNotBlank() -> "Paid"
                    isFromPackageFallback -> "Package Rate"
                    else -> ""
                }
            }
            val ref = if (usePaymentRecord) {
                latestPayment!!.receiptRef.ifBlank { member.paymentNotes }
            } else {
                member.paymentNotes.ifBlank { latestPayment?.receiptRef.orEmpty() }
            }

            val detailsParts = buildList {
                if (method.isNotBlank()) add("via $method")
                if (ref.isNotBlank()) add(ref)
            }
            val paymentDetailsDisplay = detailsParts.joinToString(" • ").ifBlank {
                when {
                    isFromPackageFallback -> "Synced from studio package rate"
                    explicitFeeRaw.isNotBlank() -> "Synced with studio records"
                    else -> "Awaiting studio payment entry"
                }
            }

            return ResolvedMembershipPackageSummary(
                packageName = resolvedPackageName,
                feesPaidDisplay = feesPaidDisplay,
                feesPaidDateDisplay = feesPaidDateDisplay,
                startDateDisplay = startDateDisplay,
                endDateDisplay = endDateDisplay,
                rawEndDateForExpiry = rawEndDate,
                paymentDetailsDisplay = paymentDetailsDisplay,
                paymentStatusLabel = statusLabel,
                isFromPackageRateFallback = isFromPackageFallback
            )
        }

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
