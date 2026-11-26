package com.samyukthayoga.studio.data.repository

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.Timestamp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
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
import com.samyukthayoga.studio.data.repository.ExternalLeadsRemoteHelper.safeTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

sealed interface ExternalLeadsDbStatus {
    data object NotConfigured : ExternalLeadsDbStatus
    data class Connecting(
        val projectId: String,
        val databaseId: String,
        val collectionName: String
    ) : ExternalLeadsDbStatus
    data class Connected(
        val projectId: String,
        val databaseId: String,
        val collectionName: String,
        val leadCount: Int
    ) : ExternalLeadsDbStatus
    data class Error(
        val projectId: String,
        val databaseId: String,
        val collectionName: String,
        val code: String,
        val message: String
    ) : ExternalLeadsDbStatus
}

private data class ExternalLeadsConfigKey(
    val projectId: String,
    val apiKey: String,
    val databaseId: String,
    val collectionName: String
)

private data class ResolvedExternalLeadsTarget(
    val firestore: FirebaseFirestore,
    val projectId: String,
    val databaseId: String,
    val collectionName: String
)

class StudioRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val studioId: String = DEFAULT_STUDIO_ID,
    private val leadsDb: FirebaseFirestore = db
) {
    constructor(context: Context) : this(
        context = context.applicationContext,
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        studioId = DEFAULT_STUDIO_ID,
        leadsDb = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.leads_firestore_database_id)
        )
    )

    private val externalAppLock = Any()
    private val leadDocRefs = ConcurrentHashMap<String, DocumentReference>()
    private val discoveredAppIdMap = ConcurrentHashMap<String, String>()
    private val externalRecoveryAttemptedKeys = ConcurrentHashMap.newKeySet<ExternalLeadsConfigKey>()
    private val collectionGroupAttemptedKeys = ConcurrentHashMap.newKeySet<ExternalLeadsConfigKey>()
    private val resolvedConfigKeys = ConcurrentHashMap.newKeySet<ExternalLeadsConfigKey>()
    private val recoveryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val restFallbackLeads = MutableStateFlow<Pair<ExternalLeadsConfigKey, List<LeadEntity>>?>(null)
    @Volatile
    private var preferredLeadsCollection: CollectionReference? = null
    @Volatile
    private var lastExternalTarget: ResolvedExternalLeadsTarget? = null

    private val _externalLeadsDbStatus = MutableStateFlow<ExternalLeadsDbStatus>(ExternalLeadsDbStatus.NotConfigured)
    val externalLeadsDbStatus: StateFlow<ExternalLeadsDbStatus> = _externalLeadsDbStatus.asStateFlow()

    private fun studioDoc(workspaceId: String = studioId): DocumentReference =
        db.collection("studios").document(workspaceId)

    private fun subCollection(workspaceId: String = studioId, name: String) =
        studioDoc(workspaceId).collection(name)

    private fun leadsSubCollection(workspaceId: String = studioId): CollectionReference =
        leadsDb.collection("studios").document(workspaceId).collection("leads")

    private fun <T> Flow<T>.handleStreamError(path: String, operationType: OperationType = OperationType.LIST): Flow<T> = catch { error ->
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
                ) ?: SeedDataProvider.defaultSettings.copy(id = workspaceId, userId = workspaceId)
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

    private sealed interface LeadCandidateResult {
        data object Pending : LeadCandidateResult
        data class Success(
            val collection: CollectionReference,
            val entries: List<Pair<DocumentReference, LeadEntity>>
        ) : LeadCandidateResult
        data class Failure(
            val path: String,
            val error: Throwable
        ) : LeadCandidateResult
    }

    private fun observeLeadCandidate(
        collection: CollectionReference,
        workspaceId: String
    ): Flow<LeadCandidateResult> {
        return collection.snapshots(MetadataChanges.INCLUDE)
            .map<QuerySnapshot, LeadCandidateResult> { snapshot ->
                if (snapshot.metadata.isFromCache && snapshot.isEmpty) {
                    LeadCandidateResult.Pending
                } else {
                    val mapped = snapshot.documents.map { doc ->
                        doc.reference to doc.toFlexibleLeadEntity(workspaceId)
                    }
                    LeadCandidateResult.Success(collection, mapped)
                }
            }
            .onStart { emit(LeadCandidateResult.Pending) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(LeadCandidateResult.Failure(collection.path, firestoreError ?: error))
            }
    }

    private fun toExternalConfigKey(settings: StudioSettingsEntity): ExternalLeadsConfigKey {
        val defaultDbId = runCatching {
            context.getString(R.string.leads_firestore_database_id)
        }.getOrDefault("ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb")
        val defaultCol = runCatching {
            context.getString(R.string.default_leads_collection)
        }.getOrDefault("trial_bookings")
        return ExternalLeadsConfigKey(
            projectId = settings.externalLeadsProjectId.trim(),
            apiKey = settings.externalLeadsApiKey.trim(),
            databaseId = settings.externalLeadsDatabaseId.trim().ifBlank { defaultDbId },
            collectionName = settings.externalLeadsCollection.trim().ifBlank { defaultCol }
        )
    }

    private fun resolveExternalLeadsTarget(config: ExternalLeadsConfigKey): Result<ResolvedExternalLeadsTarget> {
        return runCatching {
            val defaultApp = FirebaseApp.getInstance()
            val defaultOptions = defaultApp.options
            val defaultProjectId = defaultOptions.projectId.orEmpty()
            val targetProjectId = config.projectId.ifBlank { defaultProjectId }
            val defaultLeadsDbId = runCatching {
                context.getString(R.string.leads_firestore_database_id)
            }.getOrDefault("ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb")

            val firestore = if (config.projectId.isBlank() || config.projectId == defaultProjectId) {
                if (config.databaseId == defaultLeadsDbId) {
                    leadsDb
                } else {
                    FirebaseFirestore.getInstance(defaultApp, config.databaseId)
                }
            } else {
                val resolvedAppId = discoveredAppIdMap[config.projectId]?.takeIf { it.isNotBlank() }
                    ?: defaultOptions.applicationId
                val credentialHash = "${config.apiKey}|$resolvedAppId".hashCode().toUInt()
                val safeName = "external_leads_${config.projectId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_$credentialHash"
                val secondaryApp = synchronized(externalAppLock) {
                    FirebaseApp.getApps(context).firstOrNull { it.name == safeName }
                        ?: FirebaseApp.initializeApp(
                            context,
                            FirebaseOptions.Builder()
                                .setProjectId(config.projectId)
                                .setApiKey(config.apiKey.ifBlank { defaultOptions.apiKey })
                                .setApplicationId(resolvedAppId)
                                .build(),
                            safeName
                        )
                }
                FirebaseFirestore.getInstance(secondaryApp, config.databaseId)
            }

            ResolvedExternalLeadsTarget(
                firestore = firestore,
                projectId = targetProjectId,
                databaseId = config.databaseId,
                collectionName = config.collectionName
            ).also { lastExternalTarget = it }
        }
    }

    private fun buildExternalErrorStatus(
        projectId: String,
        databaseId: String,
        collectionName: String,
        error: Throwable
    ): ExternalLeadsDbStatus.Error {
        val firestoreError = generateSequence<Throwable>(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        val code = firestoreError?.code?.name ?: "ERROR"
        val hint = when (firestoreError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Permission denied reading '$collectionName' in '$databaseId' (project: $projectId). Allow read access on '/$collectionName' in that database's Firestore rules or verify Project ID."
            FirebaseFirestoreException.Code.NOT_FOUND ->
                "Database '$databaseId' was not found in project '$projectId'. Tap Auto-Detect or set the booking app's Firebase Project ID."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Unable to reach Firestore right now. Check network connectivity."
            else ->
                firestoreError?.localizedMessage ?: error.localizedMessage ?: "Failed to connect to external leads database."
        }
        return ExternalLeadsDbStatus.Error(
            projectId = projectId,
            databaseId = databaseId,
            collectionName = collectionName,
            code = code,
            message = hint
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeLeads(workspaceId: String = studioId): Flow<List<LeadEntity>> {
        val primaryStudioCol = db.collection("studios").document(workspaceId).collection("leads")
        if (leadsDb === db) {
            val path = "studios/$workspaceId/leads"
            return primaryStudioCol
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.map { doc ->
                        val lead = doc.toFlexibleLeadEntity(workspaceId)
                        leadDocRefs[lead.id] = doc.reference
                        lead
                    }
                }
                .handleStreamError(path)
        }

        val settingsFlow = observeSettings(workspaceId)
            .catch { err ->
                val firestoreError = generateSequence<Throwable>(err) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && err is CancellationException) throw err
                emit(SeedDataProvider.defaultSettings.copy(id = workspaceId, userId = workspaceId))
            }

        val configFlow = settingsFlow
            .map { settings -> settings to toExternalConfigKey(settings) }
            .distinctUntilChanged { old, new -> old.second == new.second }

        return configFlow.flatMapLatest { (settings, config) ->
            val targetResult = resolveExternalLeadsTarget(config)
            val target = targetResult.getOrNull()
            if (target == null) {
                val initErr = targetResult.exceptionOrNull() ?: IllegalStateException("Invalid Firebase configuration")
                _externalLeadsDbStatus.value = buildExternalErrorStatus(
                    projectId = config.projectId.ifBlank { "(default)" },
                    databaseId = config.databaseId,
                    collectionName = config.collectionName,
                    error = initErr
                )
                return@flatMapLatest primaryStudioCol
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.map { doc ->
                            val lead = doc.toFlexibleLeadEntity(workspaceId)
                            leadDocRefs[lead.id] = doc.reference
                            lead
                        }
                    }
                    .catch { emit(emptyList()) }
            }

            _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connecting(
                projectId = target.projectId,
                databaseId = target.databaseId,
                collectionName = target.collectionName
            )

            val primaryFlow = observeLeadCandidate(primaryStudioCol, workspaceId)
            val configuredExternalCol = target.firestore.collection(target.collectionName)
            val externalPrimaryFlow = observeLeadCandidate(configuredExternalCol, workspaceId)

            val secondaryFlow = if (target.collectionName == "trial_bookings") {
                observeLeadCandidate(target.firestore.collection("leads"), workspaceId)
            } else {
                flowOf(LeadCandidateResult.Success(configuredExternalCol, emptyList()))
            }

            val pendingWatchdog = recoveryScope.launch {
                delay(1_800L)
                if (!resolvedConfigKeys.contains(config) && externalRecoveryAttemptedKeys.add(config)) {
                    launchExternalRecovery(workspaceId, settings, config, target)
                }
            }

            combine(primaryFlow, externalPrimaryFlow, secondaryFlow, restFallbackLeads) { primaryRes, extRes, altRes, restPair ->
                QuadCandidate(primaryRes, extRes, altRes, restPair)
            }.map { (primaryRes, extRes, altRes, restPair) ->
                val activeRestLeads = if (
                    restPair != null &&
                    (restPair.first == config ||
                        (restPair.first.databaseId == config.databaseId &&
                            restPair.first.collectionName == config.collectionName))
                ) restPair.second else emptyList()

                when (extRes) {
                    is LeadCandidateResult.Pending -> {
                        if (activeRestLeads.isNotEmpty()) {
                            resolvedConfigKeys.add(config)
                            pendingWatchdog.cancel()
                            _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connected(
                                projectId = restPair?.first?.projectId?.ifBlank { target.projectId } ?: target.projectId,
                                databaseId = target.databaseId,
                                collectionName = target.collectionName,
                                leadCount = activeRestLeads.size
                            )
                        } else if (altRes is LeadCandidateResult.Success && altRes.entries.isNotEmpty()) {
                            preferredLeadsCollection = altRes.collection
                            resolvedConfigKeys.add(config)
                            pendingWatchdog.cancel()
                            _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connected(
                                projectId = target.projectId,
                                databaseId = target.databaseId,
                                collectionName = altRes.collection.path,
                                leadCount = altRes.entries.size
                            )
                        }
                    }
                    is LeadCandidateResult.Success -> {
                        preferredLeadsCollection = extRes.collection
                        val totalExternalCount = extRes.entries.size.coerceAtLeast(activeRestLeads.size)
                        if (totalExternalCount > 0) {
                            resolvedConfigKeys.add(config)
                            pendingWatchdog.cancel()
                        }
                        _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connected(
                            projectId = target.projectId,
                            databaseId = target.databaseId,
                            collectionName = target.collectionName,
                            leadCount = totalExternalCount
                        )
                        if (extRes.entries.isEmpty() && activeRestLeads.isEmpty() && collectionGroupAttemptedKeys.add(config)) {
                            launchCollectionGroupFallback(target, config, workspaceId)
                        }
                    }
                    is LeadCandidateResult.Failure -> {
                        pendingWatchdog.cancel()
                        val ex = extRes.error as? Exception
                        if (ex != null) {
                            handleFirestoreError(ex, OperationType.LIST, extRes.path)
                        }
                        if (altRes is LeadCandidateResult.Success && altRes.entries.isNotEmpty()) {
                            preferredLeadsCollection = altRes.collection
                            resolvedConfigKeys.add(config)
                            _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connected(
                                projectId = target.projectId,
                                databaseId = target.databaseId,
                                collectionName = altRes.collection.path,
                                leadCount = altRes.entries.size
                            )
                        } else if (activeRestLeads.isNotEmpty()) {
                            resolvedConfigKeys.add(config)
                            _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connected(
                                projectId = restPair?.first?.projectId?.ifBlank { target.projectId } ?: target.projectId,
                                databaseId = target.databaseId,
                                collectionName = target.collectionName,
                                leadCount = activeRestLeads.size
                            )
                        } else {
                            _externalLeadsDbStatus.value = buildExternalErrorStatus(
                                projectId = target.projectId,
                                databaseId = target.databaseId,
                                collectionName = target.collectionName,
                                error = extRes.error
                            )
                            if (externalRecoveryAttemptedKeys.add(config)) {
                                launchExternalRecovery(workspaceId, settings, config, target)
                            }
                        }
                    }
                }

                val deduped = LinkedHashMap<String, LeadEntity>()
                listOf(extRes, altRes, primaryRes)
                    .filterIsInstance<LeadCandidateResult.Success>()
                    .forEach { result ->
                        result.entries.forEach { (ref, lead) ->
                            leadDocRefs[lead.id] = ref
                            deduped.putIfAbsent(lead.id, lead)
                        }
                    }
                activeRestLeads.forEach { lead ->
                    deduped.putIfAbsent(lead.id, lead)
                }
                deduped.values.toList()
            }
        }
    }

    private fun launchCollectionGroupFallback(
        target: ResolvedExternalLeadsTarget,
        config: ExternalLeadsConfigKey,
        workspaceId: String
    ) {
        recoveryScope.launch {
            val sdkMapped = runCatching {
                val cgSnap = target.firestore.collectionGroup(target.collectionName).get(Source.SERVER).await()
                cgSnap.documents.map { doc ->
                    val lead = doc.toFlexibleLeadEntity(workspaceId)
                    leadDocRefs[lead.id] = doc.reference
                    lead
                }
            }.getOrNull().orEmpty()

            if (sdkMapped.isNotEmpty()) {
                resolvedConfigKeys.add(config)
                restFallbackLeads.value = config to sdkMapped
                _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connected(
                    projectId = target.projectId,
                    databaseId = target.databaseId,
                    collectionName = target.collectionName,
                    leadCount = sdkMapped.size
                )
                return@launch
            }

            val restCg = ExternalLeadsRemoteHelper.runCollectionGroupRestQuery(
                projectId = target.projectId,
                apiKey = config.apiKey,
                databaseId = target.databaseId,
                collectionName = target.collectionName,
                defaultWorkspaceId = workspaceId
            )
            if (restCg is FirestoreRestResult.Success && restCg.leads.isNotEmpty()) {
                resolvedConfigKeys.add(config)
                restFallbackLeads.value = config to restCg.leads
                _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connected(
                    projectId = target.projectId,
                    databaseId = target.databaseId,
                    collectionName = target.collectionName,
                    leadCount = restCg.leads.size
                )
            }
        }
    }

    private fun launchExternalRecovery(
        workspaceId: String,
        settings: StudioSettingsEntity,
        config: ExternalLeadsConfigKey,
        target: ResolvedExternalLeadsTarget
    ) {
        recoveryScope.launch {
            var effectiveProjectId = target.projectId
            var effectiveApiKey = config.apiKey
            var effectiveDbId = config.databaseId
            val bookingUrl = settings.trialBookingUrl.ifBlank { PUBLIC_BOOKING_URL }

            if (config.projectId.isBlank()) {
                val discovered = ExternalLeadsRemoteHelper.discoverFirebaseConfigFromBookingUrl(
                    bookingUrl = bookingUrl,
                    targetDatabaseId = config.databaseId
                )
                if (discovered != null && discovered.projectId.isNotBlank()) {
                    if (discovered.appId.isNotBlank()) {
                        discoveredAppIdMap[discovered.projectId] = discovered.appId
                    }
                    effectiveProjectId = discovered.projectId
                    effectiveApiKey = discovered.apiKey.ifBlank { effectiveApiKey }
                    effectiveDbId = discovered.databaseId.ifBlank { effectiveDbId }
                    if (discovered.projectId != target.projectId) {
                        val updatedSettings = settings.copy(
                            externalLeadsProjectId = effectiveProjectId,
                            externalLeadsApiKey = effectiveApiKey,
                            externalLeadsDatabaseId = effectiveDbId
                        )
                        runCatching { saveSettings(updatedSettings) }
                    }
                }
            }

            val resolvedConfig = config.copy(
                projectId = if (config.projectId.isBlank() && effectiveProjectId != target.projectId) effectiveProjectId else config.projectId,
                apiKey = effectiveApiKey,
                databaseId = effectiveDbId
            )

            when (val rest = ExternalLeadsRemoteHelper.fetchFirestoreRestLeads(
                projectId = effectiveProjectId,
                apiKey = effectiveApiKey,
                databaseId = effectiveDbId,
                collectionName = config.collectionName,
                defaultWorkspaceId = workspaceId,
                refererUrl = bookingUrl
            )) {
                is FirestoreRestResult.Success -> {
                    resolvedConfigKeys.add(config)
                    resolvedConfigKeys.add(resolvedConfig)
                    restFallbackLeads.value = resolvedConfig to rest.leads
                    _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connected(
                        projectId = effectiveProjectId,
                        databaseId = effectiveDbId,
                        collectionName = config.collectionName,
                        leadCount = rest.leads.size
                    )
                }
                is FirestoreRestResult.Failure -> {
                    if (restFallbackLeads.value?.second.isNullOrEmpty()) {
                        _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Error(
                            projectId = effectiveProjectId,
                            databaseId = effectiveDbId,
                            collectionName = config.collectionName,
                            code = rest.code,
                            message = rest.message
                        )
                    }
                }
            }
        }
    }

    suspend fun autoDetectAndConnectExternalDb(
        workspaceId: String = studioId,
        bookingUrlOverride: String? = null
    ): ExternalLeadsDbStatus = withContext(Dispatchers.IO) {
        val currentSettings = runCatching {
            studioDoc(workspaceId).get().await().toObject(
                StudioSettingsEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        }.getOrNull() ?: SeedDataProvider.defaultSettings.copy(id = workspaceId, userId = workspaceId)

        val config = toExternalConfigKey(currentSettings)
        val bookingUrl = bookingUrlOverride?.takeIf { it.isNotBlank() }
            ?: currentSettings.trialBookingUrl.ifBlank { PUBLIC_BOOKING_URL }

        restFallbackLeads.value = null
        externalRecoveryAttemptedKeys.remove(config)
        collectionGroupAttemptedKeys.remove(config)

        val discovered = ExternalLeadsRemoteHelper.discoverFirebaseConfigFromBookingUrl(
            bookingUrl = bookingUrl,
            targetDatabaseId = config.databaseId
        )

        if (discovered != null && discovered.projectId.isNotBlank()) {
            if (discovered.appId.isNotBlank()) {
                discoveredAppIdMap[discovered.projectId] = discovered.appId
            }
            val updatedSettings = currentSettings.copy(
                trialBookingUrl = bookingUrl,
                externalLeadsProjectId = discovered.projectId,
                externalLeadsApiKey = discovered.apiKey.ifBlank { currentSettings.externalLeadsApiKey },
                externalLeadsDatabaseId = discovered.databaseId.ifBlank { config.databaseId }
            )
            runCatching { saveSettings(updatedSettings) }
            return@withContext testExternalLeadsConnection(workspaceId, updatedSettings)
        }

        return@withContext testExternalLeadsConnection(workspaceId, currentSettings)
    }

    suspend fun testExternalLeadsConnection(
        workspaceId: String = studioId,
        settingsOverride: StudioSettingsEntity? = null
    ): ExternalLeadsDbStatus = withContext(Dispatchers.IO) {
        var settings = settingsOverride ?: runCatching {
            studioDoc(workspaceId).get().await().toObject(
                StudioSettingsEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        }.getOrNull() ?: SeedDataProvider.defaultSettings.copy(id = workspaceId, userId = workspaceId)

        var config = toExternalConfigKey(settings)
        externalRecoveryAttemptedKeys.remove(config)
        collectionGroupAttemptedKeys.remove(config)
        resolvedConfigKeys.remove(config)
        restFallbackLeads.value = null

        var target = resolveExternalLeadsTarget(config).getOrElse { err ->
            val errStatus = buildExternalErrorStatus(
                projectId = config.projectId.ifBlank { "(default)" },
                databaseId = config.databaseId,
                collectionName = config.collectionName,
                error = err
            )
            _externalLeadsDbStatus.value = errStatus
            return@withContext errStatus
        }

        _externalLeadsDbStatus.value = ExternalLeadsDbStatus.Connecting(
            projectId = target.projectId,
            databaseId = target.databaseId,
            collectionName = target.collectionName
        )

        try {
            var snap = target.firestore.collection(target.collectionName).get(Source.SERVER).await()
            if (snap.isEmpty) {
                val cgSnap = runCatching {
                    target.firestore.collectionGroup(target.collectionName).get(Source.SERVER).await()
                }.getOrNull()
                if (cgSnap != null && !cgSnap.isEmpty) {
                    snap = cgSnap
                    val mapped = cgSnap.documents.map { doc ->
                        val lead = doc.toFlexibleLeadEntity(workspaceId)
                        leadDocRefs[lead.id] = doc.reference
                        lead
                    }
                    restFallbackLeads.value = config to mapped
                }
            }
            if (snap.isEmpty) {
                val rest = ExternalLeadsRemoteHelper.fetchFirestoreRestLeads(
                    projectId = target.projectId,
                    apiKey = config.apiKey,
                    databaseId = target.databaseId,
                    collectionName = target.collectionName,
                    defaultWorkspaceId = workspaceId,
                    refererUrl = settings.trialBookingUrl.ifBlank { PUBLIC_BOOKING_URL }
                )
                if (rest is FirestoreRestResult.Success && rest.leads.isNotEmpty()) {
                    restFallbackLeads.value = config to rest.leads
                    resolvedConfigKeys.add(config)
                    val ok = ExternalLeadsDbStatus.Connected(
                        projectId = target.projectId,
                        databaseId = target.databaseId,
                        collectionName = target.collectionName,
                        leadCount = rest.leads.size
                    )
                    _externalLeadsDbStatus.value = ok
                    return@withContext ok
                }
            } else {
                val mapped = snap.documents.map { doc ->
                    val lead = doc.toFlexibleLeadEntity(workspaceId)
                    leadDocRefs[lead.id] = doc.reference
                    lead
                }
                restFallbackLeads.value = config to mapped
                resolvedConfigKeys.add(config)
            }
            val ok = ExternalLeadsDbStatus.Connected(
                projectId = target.projectId,
                databaseId = target.databaseId,
                collectionName = target.collectionName,
                leadCount = snap.size()
            )
            _externalLeadsDbStatus.value = ok
            ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, target.collectionName)
            if (config.projectId.isBlank()) {
                val discovered = ExternalLeadsRemoteHelper.discoverFirebaseConfigFromBookingUrl(
                    bookingUrl = settings.trialBookingUrl.ifBlank { PUBLIC_BOOKING_URL },
                    targetDatabaseId = config.databaseId
                )
                if (discovered != null && discovered.projectId.isNotBlank()) {
                    if (discovered.appId.isNotBlank()) {
                        discoveredAppIdMap[discovered.projectId] = discovered.appId
                    }
                    settings = settings.copy(
                        externalLeadsProjectId = discovered.projectId,
                        externalLeadsApiKey = discovered.apiKey.ifBlank { settings.externalLeadsApiKey },
                        externalLeadsDatabaseId = discovered.databaseId.ifBlank { config.databaseId }
                    )
                    config = toExternalConfigKey(settings)
                    runCatching { saveSettings(settings) }
                    target = resolveExternalLeadsTarget(config).getOrNull() ?: target
                }
            }

            when (val rest = ExternalLeadsRemoteHelper.fetchFirestoreRestLeads(
                projectId = target.projectId,
                apiKey = config.apiKey,
                databaseId = target.databaseId,
                collectionName = config.collectionName,
                defaultWorkspaceId = workspaceId
            )) {
                is FirestoreRestResult.Success -> {
                    restFallbackLeads.value = config to rest.leads
                    val ok = ExternalLeadsDbStatus.Connected(
                        projectId = target.projectId,
                        databaseId = target.databaseId,
                        collectionName = target.collectionName,
                        leadCount = rest.leads.size
                    )
                    _externalLeadsDbStatus.value = ok
                    ok
                }
                is FirestoreRestResult.Failure -> {
                    val errStatus = buildExternalErrorStatus(
                        projectId = target.projectId,
                        databaseId = target.databaseId,
                        collectionName = target.collectionName,
                        error = e
                    )
                    _externalLeadsDbStatus.value = errStatus
                    errStatus
                }
            }
        }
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
        val profileSnap = try {
            profileRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, profileRef.path)
            throw e
        }

        try {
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

            if (leadsDb === db && subCollection(workspaceId, "leads").limit(1).get().await().isEmpty) {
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
        val targetCol = preferredLeadsCollection ?: leadsSubCollection(studioId)
        val existingRef = lead.id.takeIf { it.isNotBlank() }?.let { leadDocRefs[it] }
        val ref = existingRef ?: if (lead.id.isBlank()) targetCol.document() else targetCol.document(lead.id)
        return try {
            writeLeadToRef(ref, lead, isExistingHint = existingRef != null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreError = generateSequence<Throwable>(e) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            val canFallbackToPrimaryDb = leadsDb !== db &&
                ref.firestore === leadsDb &&
                firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            if (canFallbackToPrimaryDb) {
                val fallbackCol = subCollection(studioId, "leads")
                val fallbackRef = if (lead.id.isBlank()) fallbackCol.document() else fallbackCol.document(lead.id)
                return writeLeadToRef(fallbackRef, lead, isExistingHint = false)
            }
            handleFirestoreError(e, if (lead.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, ref.path)
            throw e
        }
    }

    private suspend fun writeLeadToRef(
        ref: DocumentReference,
        lead: LeadEntity,
        isExistingHint: Boolean
    ): String {
        var isCreate = lead.id.isBlank()
        if (!isCreate && !isExistingHint && lead.createdAt == null) {
            isCreate = !ref.get().await().exists()
        }
        if (isCreate) {
            ref.set(lead.toCreateMap(studioId)).await()
        } else if (ref.path.startsWith("studios/$studioId/leads/")) {
            ref.update(lead.toUpdateMap()).await()
        } else {
            ref.update(
                mapOf(
                    "status" to lead.status.ifBlank { "Pending" }.take(40),
                    "priority" to lead.priority.coerceIn(0, 5),
                    "notes" to lead.notes.take(50).map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        leadDocRefs[ref.id] = ref
        return ref.id
    }

    suspend fun deleteLead(id: String) {
        val ref = leadDocRefs[id] ?: (preferredLeadsCollection ?: leadsSubCollection(studioId)).document(id)
        try {
            ref.delete().await()
            leadDocRefs.remove(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            throw e
        }
    }

    suspend fun importLeadsBatch(
        parsedLeads: List<LeadEntity>,
        workspaceId: String = studioId
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        if (parsedLeads.isEmpty()) return@withContext 0 to 0

        val existingKeys = HashSet<String>()
        val targetCollectionsToCheck = buildList {
            preferredLeadsCollection?.let { add(it) }
            add(subCollection(workspaceId, "leads"))
        }.distinctBy { "${it.firestore.app.name}:${it.path}" }

        for (col in targetCollectionsToCheck) {
            runCatching {
                col.get().await().documents.forEach { doc ->
                    val existing = doc.toFlexibleLeadEntity(workspaceId)
                    existingKeys += leadDedupeKeys(existing)
                }
            }
        }

        val uniqueNewLeads = mutableListOf<LeadEntity>()
        var skipped = 0
        for (lead in parsedLeads) {
            val keys = leadDedupeKeys(lead)
            if (keys.any { it in existingKeys }) {
                skipped++
            } else {
                existingKeys += keys
                uniqueNewLeads += lead
            }
        }

        if (uniqueNewLeads.isEmpty()) {
            return@withContext 0 to skipped
        }

        suspend fun commitToCollection(targetCol: CollectionReference) {
            uniqueNewLeads.chunked(400).forEach { chunk ->
                val batch = targetCol.firestore.batch()
                chunk.forEach { lead ->
                    val docId = lead.id.takeIf { it.isNotBlank() } ?: targetCol.document().id
                    val ref = targetCol.document(docId)
                    batch.set(ref, lead.toCreateMap(workspaceId))
                    leadDocRefs[docId] = ref
                }
                batch.commit().await()
            }
        }

        val preferred = preferredLeadsCollection
        if (preferred != null && preferred.path == "studios/$workspaceId/leads") {
            try {
                commitToCollection(preferred)
                return@withContext uniqueNewLeads.size to skipped
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val firestoreError = generateSequence<Throwable>(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (leadsDb === db || firestoreError?.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    handleFirestoreError(e, OperationType.WRITE, preferred.path)
                    throw e
                }
            }
        }

        val primaryLeadsCol = subCollection(workspaceId, "leads")
        try {
            commitToCollection(primaryLeadsCol)
            uniqueNewLeads.size to skipped
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, primaryLeadsCol.path)
            throw e
        }
    }

    suspend fun syncTrialLeadsFromUrl(
        url: String,
        workspaceId: String = studioId
    ): TrialLeadSyncOutcome = withContext(Dispatchers.IO) {
        when (val fetched = TrialLeadsSyncHelper.fetchAndParseUrl(url, sourceLabel = "samyukthayoga.com")) {
            is RemoteLeadFetchResult.LeadsParsed -> {
                if (fetched.leads.isEmpty()) {
                    TrialLeadSyncOutcome.Imported(
                        addedCount = 0,
                        skippedDuplicates = 0,
                        totalParsed = 0,
                        sourceFormat = fetched.formatLabel
                    )
                } else {
                    val (added, skipped) = importLeadsBatch(fetched.leads, workspaceId)
                    TrialLeadSyncOutcome.Imported(
                        addedCount = added,
                        skippedDuplicates = skipped,
                        totalParsed = fetched.leads.size,
                        sourceFormat = fetched.formatLabel
                    )
                }
            }
            is RemoteLeadFetchResult.HtmlBookingPage -> {
                TrialLeadSyncOutcome.PublicFormPageDetected(
                    pageUrl = fetched.resolvedUrl,
                    pageTitle = fetched.pageTitle,
                    formProvider = fetched.formProvider,
                    embeddedFormUrl = fetched.embeddedFormUrl
                )
            }
            is RemoteLeadFetchResult.Failure -> {
                TrialLeadSyncOutcome.Error(fetched.message)
            }
        }
    }

    private fun leadDedupeKeys(lead: LeadEntity): List<String> = buildList {
        val cleanBookingId = lead.bookingId.trim().lowercase(Locale.ROOT)
        if (cleanBookingId.isNotEmpty()) {
            add("bid:$cleanBookingId")
        }
        val cleanDigits = lead.mobile.filter { it.isDigit() }.takeLast(10)
        val cleanDate = lead.trialDate.trim().lowercase(Locale.ROOT)
        val cleanName = lead.firstName.trim().lowercase(Locale.ROOT)
        if (cleanDigits.isNotEmpty()) {
            add("mob:$cleanDigits|$cleanDate|$cleanName")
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
        val startDate = formatDisplayDate(LocalDate.now())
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
        val start = parseFlexibleDate(startDateIso) ?: LocalDate.now()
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
        return formatDisplayDate(expiry)
    }

    companion object {
        const val DEFAULT_STUDIO_ID = "samyuktha_studio_default"
        const val PUBLIC_BOOKING_URL = "https://samyukthayoga.com/book-a-free-trial/"

        fun daysUntilExpiry(expires: String): Int? {
            if (expires.isBlank() || expires.contains("Session", ignoreCase = true) || expires == "Unknown" || expires.equals("Ongoing", ignoreCase = true)) {
                return null
            }
            val parsed = parseFlexibleDate(expires) ?: return null
            return ChronoUnit.DAYS.between(LocalDate.now(), parsed).toInt()
        }

        fun parseFlexibleDate(dateStr: String): LocalDate? =
            ExternalLeadsRemoteHelper.parseFlexibleDate(dateStr)

        fun formatDisplayDate(date: LocalDate): String =
            ExternalLeadsRemoteHelper.formatDisplayDate(date)

        fun formatDisplayDate(dateStr: String): String =
            ExternalLeadsRemoteHelper.formatDisplayDate(dateStr)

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

private data class QuadCandidate(
    val primaryRes: Any?,
    val extRes: Any?,
    val altRes: Any?,
    val restPair: Pair<ExternalLeadsConfigKey, List<LeadEntity>>?
)

private fun DocumentSnapshot.toFlexibleLeadEntity(defaultWorkspaceId: String): LeadEntity {
    val typed = runCatching {
        toObject(LeadEntity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }.getOrNull()
    val raw = data.orEmpty()
    return ExternalLeadsRemoteHelper.mapRawDocToLeadEntity(
        id = id,
        rawInput = raw,
        typed = typed,
        createTimeFallback = safeTimestamp("createdAt"),
        updateTimeFallback = safeTimestamp("updatedAt"),
        defaultWorkspaceId = defaultWorkspaceId
    )
}
