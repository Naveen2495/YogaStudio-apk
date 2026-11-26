package com.samyukthayoga.studio.data.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.model.UserRole
import com.samyukthayoga.studio.data.repository.ExternalLeadsRemoteHelper
import com.samyukthayoga.studio.data.repository.StudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

data class VerifiedAuthSession(
    val uid: String,
    val email: String,
    val role: UserRole
)

data class VerifiedMemberSession(
    val memberId: String,
    val memberName: String,
    val memberMobile: String
) {
    val sessionKey: String get() = "member_$memberId"
}

private data class ExternalAuthProjectConfig(
    val projectId: String,
    val apiKey: String,
    val appId: String = ""
)

object AuthSessionManager {

    private const val TAG = "AuthSession"
    private const val MEMBER_PREFS_NAME = "samyuktha_member_session_prefs"
    private const val KEY_MEMBER_ID = "key_member_id"
    private const val KEY_MEMBER_NAME = "key_member_name"
    private const val KEY_MEMBER_MOBILE = "key_member_mobile"

    private const val EXT_AUTH_PREFS_NAME = "samyuktha_ext_auth_prefs"
    private const val KEY_EXT_PROJECT_ID = "key_ext_project_id"
    private const val KEY_EXT_API_KEY = "key_ext_api_key"
    private const val KEY_EXT_APP_ID = "key_ext_app_id"
    private const val KEY_EXT_AUTH_ACTIVE = "key_ext_auth_active"

    private const val AUTH_STATE_PREFS_NAME = "samyuktha_auth_session_prefs"
    private const val KEY_AUTO_SELECT_DISABLED = "key_auto_select_disabled"
    private const val WORKSPACE_PREFS_NAME = "samyuktha_workspace_prefs"

    private const val TOKEN_REFRESH_BUFFER_MS = 5 * 60 * 1000L
    private const val MAX_REFRESH_DELAY_MS = 45 * 60 * 1000L
    private const val RETRY_REFRESH_DELAY_MS = 60 * 1000L

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    private val KNOWN_ADMIN_EMAILS = setOf(
        "samyukthayoga@gmail.com",
        "admin@samyukthayoga.com",
        "contact@samyukthayoga.com"
    )

    private val _memberSession = MutableStateFlow<VerifiedMemberSession?>(null)
    @Volatile
    private var memberSessionInitialized = false

    private val _activeExternalAuth = MutableStateFlow<FirebaseAuth?>(null)
    private val externalAuthLock = Any()

    fun isAutoSelectDisabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(AUTH_STATE_PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_SELECT_DISABLED, false)
    }

    internal fun setAutoSelectDisabled(context: Context, disabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(AUTH_STATE_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_SELECT_DISABLED, disabled)
            .apply()
    }

    fun restorePersistedSession(context: Context) {
        val appContext = context.applicationContext
        if (isAutoSelectDisabled(appContext)) {
            clearMemberSession(appContext)
            setExternalAuthActive(appContext, false)
            _activeExternalAuth.value = null
            return
        }

        memberSessionInitialized = true
        _memberSession.value = readSavedMemberSession(appContext)

        val extPrefs = appContext.getSharedPreferences(EXT_AUTH_PREFS_NAME, Context.MODE_PRIVATE)
        val extActive = extPrefs.getBoolean(KEY_EXT_AUTH_ACTIVE, false)
        if (extActive) {
            val extConfig = readCachedExternalAuthConfig(appContext)
            if (extConfig != null) {
                runCatching {
                    val externalAuth = getOrCreateExternalAuth(appContext, extConfig)
                    if (externalAuth.currentUser != null) {
                        _activeExternalAuth.value = externalAuth
                    } else {
                        setExternalAuthActive(appContext, false)
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Unable to restore external FirebaseAuth session: ${err.message}")
                }
            }
        }
    }

    fun memberSessionFlow(context: Context): StateFlow<VerifiedMemberSession?> {
        if (!memberSessionInitialized) {
            synchronized(this) {
                if (!memberSessionInitialized) {
                    _memberSession.value = if (isAutoSelectDisabled(context.applicationContext)) {
                        null
                    } else {
                        readSavedMemberSession(context.applicationContext)
                    }
                    memberSessionInitialized = true
                }
            }
        }
        return _memberSession.asStateFlow()
    }

    private fun readSavedMemberSession(context: Context): VerifiedMemberSession? {
        val prefs = context.getSharedPreferences(MEMBER_PREFS_NAME, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_MEMBER_ID, "").orEmpty().trim()
        val name = prefs.getString(KEY_MEMBER_NAME, "").orEmpty().trim()
        val mobile = prefs.getString(KEY_MEMBER_MOBILE, "").orEmpty().trim()
        if (id.isBlank() || name.isBlank() || normalizeMobileDigits(mobile).length < 8) return null
        return VerifiedMemberSession(memberId = id, memberName = name, memberMobile = mobile)
    }

    fun persistMemberSession(context: Context, session: VerifiedMemberSession) {
        context.applicationContext.getSharedPreferences(MEMBER_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MEMBER_ID, session.memberId)
            .putString(KEY_MEMBER_NAME, session.memberName)
            .putString(KEY_MEMBER_MOBILE, session.memberMobile)
            .apply()
        memberSessionInitialized = true
        _memberSession.value = session
    }

    fun clearMemberSession(context: Context) {
        context.applicationContext.getSharedPreferences(MEMBER_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
        memberSessionInitialized = true
        _memberSession.value = null
    }

    suspend fun verifyPersistedMemberSession(
        context: Context,
        db: FirebaseFirestore,
        studioId: String = StudioRepository.DEFAULT_STUDIO_ID
    ) {
        val current = _memberSession.value ?: readSavedMemberSession(context.applicationContext) ?: return
        try {
            val snap = withTimeoutOrNull(8_000L) {
                db.collection("studios")
                    .document(studioId)
                    .collection("members")
                    .document(current.memberId)
                    .get(Source.SERVER)
                    .await()
            } ?: return
            if (!snap.exists()) {
                clearMemberSession(context)
                return
            }
            val member = snap.toObject(
                MemberEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            if (member == null || !matchesMemberCredentials(member, current.memberName, current.memberMobile)) {
                clearMemberSession(context)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Preserve persisted session across offline or transient failures so only explicit logout signs out.
            Log.w(TAG, "Skipping member re-verification due to transient error: ${e.message}")
        }
    }

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun idTokenClaimsFlow(auth: FirebaseAuth): Flow<Map<String, Any?>> = callbackFlow {
        val listener = FirebaseAuth.IdTokenListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user == null) {
                trySend(emptyMap())
            } else {
                user.getIdToken(false)
                    .addOnSuccessListener { result -> trySend(result.claims) }
            }
        }
        auth.addIdTokenListener(listener)
        awaitClose { auth.removeIdTokenListener(listener) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun staffAuthUserFlow(defaultAuth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> {
        val externalUserFlow = _activeExternalAuth.flatMapLatest { extAuth ->
            if (extAuth != null) authStateFlow(extAuth) else flowOf(null)
        }
        return combine(authStateFlow(defaultAuth), externalUserFlow) { defaultUser, extUser ->
            extUser ?: defaultUser
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun staffClaimsFlow(defaultAuth: FirebaseAuth = Firebase.auth): Flow<Map<String, Any?>> {
        val externalClaimsFlow = _activeExternalAuth.flatMapLatest { extAuth ->
            if (extAuth != null) idTokenClaimsFlow(extAuth) else flowOf(emptyMap())
        }
        return combine(idTokenClaimsFlow(defaultAuth), externalClaimsFlow) { defaultClaims, extClaims ->
            if (_activeExternalAuth.value != null) extClaims else defaultClaims
        }
    }

    fun currentStaffUser(defaultAuth: FirebaseAuth = Firebase.auth): FirebaseUser? {
        return _activeExternalAuth.value?.currentUser ?: defaultAuth.currentUser
    }

    /**
     * Silently refreshes the active staff ID token when it is close to expiry or when forced.
     * Returns the milliseconds remaining until the next proactive refresh, or [RETRY_REFRESH_DELAY_MS]
     * if offline/transiently unavailable (never signs out the user).
     */
    suspend fun refreshStaffTokenSilently(
        user: FirebaseUser,
        forceRefresh: Boolean = false
    ): Long {
        return try {
            val currentToken = user.getIdToken(false).await()
            val expiresAtMs = currentToken.expirationTimestamp * 1000L
            val remainingMs = expiresAtMs - System.currentTimeMillis()
            val updatedToken = if (forceRefresh || remainingMs <= TOKEN_REFRESH_BUFFER_MS) {
                user.getIdToken(true).await()
            } else {
                currentToken
            }
            val nextRemainingMs = (updatedToken.expirationTimestamp * 1000L) - System.currentTimeMillis()
            (nextRemainingMs - TOKEN_REFRESH_BUFFER_MS).coerceIn(RETRY_REFRESH_DELAY_MS, MAX_REFRESH_DELAY_MS)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Silent token refresh deferred due to transient error: ${e.message}")
            RETRY_REFRESH_DELAY_MS
        }
    }

    fun isValidEmail(rawInput: String): Boolean {
        val trimmed = rawInput.trim()
        return trimmed.isNotEmpty() && EMAIL_REGEX.matches(trimmed)
    }

    fun isStaffIdentifier(rawIdentifier: String): Boolean {
        val trimmed = rawIdentifier.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty()) return false
        if (trimmed.contains("@")) return true
        return trimmed in setOf("admin", "manager", "coach", "staff", "samyuktha", "owner", "root")
    }

    fun resolveStaffEmail(rawIdentifier: String): String {
        val trimmed = rawIdentifier.trim().lowercase(Locale.ROOT)
        if (trimmed.contains("@")) return trimmed
        return when (trimmed) {
            "admin" -> "admin@samyukthayoga.com"
            "samyuktha", "owner", "root" -> "samyukthayoga@gmail.com"
            "manager", "coach", "staff" -> "manager@samyukthayoga.com"
            else -> "$trimmed@samyukthayoga.com"
        }
    }

    fun normalizeMemberName(rawName: String): String =
        rawName.trim()
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.ROOT)

    fun normalizeMobileDigits(rawMobile: String): String =
        rawMobile.filter { it.isDigit() }

    fun mobilesMatch(enteredMobile: String, storedMobile: String): Boolean {
        val enteredDigits = normalizeMobileDigits(enteredMobile)
        val storedDigits = normalizeMobileDigits(storedMobile)
        if (enteredDigits.length < 8 || storedDigits.length < 8) return false
        if (enteredDigits == storedDigits) return true
        if (enteredDigits.length >= 10 && storedDigits.length >= 10) {
            return enteredDigits.takeLast(10) == storedDigits.takeLast(10)
        }
        return false
    }

    fun matchesMemberCredentials(
        member: MemberEntity,
        rawName: String,
        rawMobile: String
    ): Boolean {
        val normalizedInputName = normalizeMemberName(rawName)
        val normalizedMemberName = normalizeMemberName(member.name)
        if (normalizedInputName.isBlank() || normalizedMemberName.isBlank()) return false
        return normalizedInputName == normalizedMemberName && mobilesMatch(rawMobile, member.mobile)
    }

    fun findMatchingMember(
        members: List<MemberEntity>,
        rawName: String,
        rawMobile: String
    ): MemberEntity? = members.firstOrNull { member ->
        matchesMemberCredentials(member, rawName, rawMobile)
    }

    fun resolveAccountRole(
        email: String?,
        claims: Map<String, Any?> = emptyMap(),
        studioAdminEmail: String? = null
    ): UserRole {
        val claimRole = (claims["role"] as? String)?.trim()?.lowercase(Locale.ROOT)
        if (claims["admin"] == true || claimRole == "admin") return UserRole.ADMIN
        if (claimRole == "manager") return UserRole.MANAGER
        if (claimRole == "member") return UserRole.MEMBER

        val normalized = email?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized.isEmpty()) return UserRole.MEMBER

        val localPart = normalized.substringBefore("@")
        val isExplicitMember = localPart == "member" ||
            localPart.startsWith("member.") ||
            localPart.startsWith("member_") ||
            localPart.startsWith("member+") ||
            localPart.endsWith(".member") ||
            localPart.endsWith("_member")
        if (isExplicitMember) return UserRole.MEMBER

        val normalizedStudioEmail = studioAdminEmail?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (normalized in KNOWN_ADMIN_EMAILS ||
            (normalizedStudioEmail.isNotEmpty() && isValidEmail(normalizedStudioEmail) && normalized == normalizedStudioEmail)
        ) {
            return UserRole.ADMIN
        }

        val isExplicitAdmin = localPart == "admin" ||
            localPart.startsWith("admin.") ||
            localPart.startsWith("admin_") ||
            localPart.startsWith("admin+") ||
            localPart == "owner" ||
            localPart.startsWith("owner.")
        if (isExplicitAdmin) return UserRole.ADMIN

        val isExplicitManager = localPart == "manager" ||
            localPart.startsWith("manager.") ||
            localPart.startsWith("manager_") ||
            localPart.startsWith("manager+") ||
            localPart == "coach"
        if (isExplicitManager) return UserRole.MANAGER

        return UserRole.MEMBER
    }

    fun resolveEffectiveWorkspaceRole(
        accountRole: UserRole,
        persistedRoleName: String?,
        fallbackRole: UserRole = accountRole
    ): UserRole {
        val persisted = persistedRoleName?.let { raw ->
            runCatching { UserRole.valueOf(raw.trim().uppercase(Locale.ROOT)) }.getOrNull()
        } ?: fallbackRole

        return when (accountRole) {
            UserRole.ADMIN -> persisted
            UserRole.MANAGER -> if (persisted == UserRole.MEMBER) UserRole.MEMBER else UserRole.MANAGER
            UserRole.MEMBER -> UserRole.MEMBER
        }
    }

    private fun readCachedExternalAuthConfig(context: Context): ExternalAuthProjectConfig? {
        val prefs = context.applicationContext.getSharedPreferences(EXT_AUTH_PREFS_NAME, Context.MODE_PRIVATE)
        val projectId = prefs.getString(KEY_EXT_PROJECT_ID, "").orEmpty().trim()
        val apiKey = prefs.getString(KEY_EXT_API_KEY, "").orEmpty().trim()
        val appId = prefs.getString(KEY_EXT_APP_ID, "").orEmpty().trim()
        if (projectId.isBlank() || apiKey.isBlank()) return null
        return ExternalAuthProjectConfig(projectId = projectId, apiKey = apiKey, appId = appId)
    }

    private fun cacheExternalAuthConfig(context: Context, config: ExternalAuthProjectConfig) {
        context.applicationContext.getSharedPreferences(EXT_AUTH_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXT_PROJECT_ID, config.projectId)
            .putString(KEY_EXT_API_KEY, config.apiKey)
            .putString(KEY_EXT_APP_ID, config.appId)
            .apply()
    }

    private fun setExternalAuthActive(context: Context, active: Boolean) {
        context.applicationContext.getSharedPreferences(EXT_AUTH_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_EXT_AUTH_ACTIVE, active)
            .apply()
    }

    private suspend fun resolveExternalAuthConfig(
        context: Context,
        db: FirebaseFirestore?,
        studioId: String = StudioRepository.DEFAULT_STUDIO_ID
    ): ExternalAuthProjectConfig? {
        var bookingUrl = runCatching {
            context.applicationContext.getString(R.string.default_trial_booking_url)
        }.getOrDefault("https://samyukthayoga.com/book-a-free-trial/")
        var targetDbId = runCatching {
            context.applicationContext.getString(R.string.leads_firestore_database_id)
        }.getOrDefault("ai-studio-6ecf278f-6857-4b47-8777-9b7d0df5b4cb")

        if (db != null) {
            val docSnap = runCatching {
                withTimeoutOrNull(6_000L) {
                    db.collection("studios").document(studioId).get().await()
                }
            }.getOrNull()
            if (docSnap != null && docSnap.exists()) {
                val extProject = docSnap.getString("externalLeadsProjectId").orEmpty().trim()
                val extKey = docSnap.getString("externalLeadsApiKey").orEmpty().trim()
                val docBookingUrl = docSnap.getString("trialBookingUrl").orEmpty().trim()
                val docDbId = docSnap.getString("externalLeadsDatabaseId").orEmpty().trim()
                if (docBookingUrl.isNotBlank()) bookingUrl = docBookingUrl
                if (docDbId.isNotBlank()) targetDbId = docDbId
                if (extProject.isNotBlank() && extKey.isNotBlank()) {
                    return ExternalAuthProjectConfig(projectId = extProject, apiKey = extKey)
                        .also { cacheExternalAuthConfig(context, it) }
                }
            }
        }

        readCachedExternalAuthConfig(context)?.let { return it }

        val discovered = withContext(Dispatchers.IO) {
            runCatching {
                ExternalLeadsRemoteHelper.discoverFirebaseConfigFromBookingUrl(
                    bookingUrl = bookingUrl,
                    targetDatabaseId = targetDbId
                )
            }.getOrNull()
        }
        if (discovered != null && discovered.projectId.isNotBlank() && discovered.apiKey.isNotBlank()) {
            return ExternalAuthProjectConfig(
                projectId = discovered.projectId,
                apiKey = discovered.apiKey,
                appId = discovered.appId
            ).also { cacheExternalAuthConfig(context, it) }
        }

        return null
    }

    private fun getOrCreateExternalAuth(
        context: Context,
        config: ExternalAuthProjectConfig
    ): FirebaseAuth {
        val appContext = context.applicationContext
        val defaultOptions = FirebaseApp.getInstance().options
        val resolvedAppId = config.appId.ifBlank { defaultOptions.applicationId }
        val credentialHash = "${config.apiKey}|$resolvedAppId".hashCode().toUInt()
        val safeName = "studio_external_auth_${config.projectId.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_$credentialHash"
        val secondaryApp = synchronized(externalAuthLock) {
            FirebaseApp.getApps(appContext).firstOrNull { it.name == safeName }
                ?: FirebaseApp.initializeApp(
                    appContext,
                    FirebaseOptions.Builder()
                        .setProjectId(config.projectId)
                        .setApiKey(config.apiKey)
                        .setApplicationId(resolvedAppId)
                        .build(),
                    safeName
                )
        }
        return FirebaseAuth.getInstance(secondaryApp)
    }

    suspend fun signInWithVerifiedCredentials(
        context: Context,
        rawUsernameOrEmail: String,
        rawPassword: String,
        auth: FirebaseAuth = Firebase.auth,
        db: FirebaseFirestore? = null
    ): Result<VerifiedAuthSession> {
        val identifier = rawUsernameOrEmail.trim()
        val password = rawPassword

        if (identifier.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your username."))
        }
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password."))
        }

        val resolvedEmail = resolveStaffEmail(identifier)

        return try {
            val primaryAttempt = runCatching {
                auth.signInWithEmailAndPassword(resolvedEmail, password).await()
            }

            val signedInResult = primaryAttempt.fold(
                onSuccess = { result ->
                    _activeExternalAuth.value?.signOut()
                    _activeExternalAuth.value = null
                    setExternalAuthActive(context, false)
                    result
                },
                onFailure = { primaryError ->
                    if (primaryError is CancellationException) throw primaryError
                    if (primaryError !is FirebaseAuthException) throw primaryError

                    val extConfig = resolveExternalAuthConfig(context, db)
                    val defaultProjectId = runCatching { FirebaseApp.getInstance().options.projectId.orEmpty() }.getOrDefault("")
                    if (extConfig == null || extConfig.projectId == defaultProjectId) {
                        throw primaryError
                    }

                    val externalAuth = getOrCreateExternalAuth(context, extConfig)
                    val externalResult = externalAuth.signInWithEmailAndPassword(resolvedEmail, password).await()
                    if (auth.currentUser != null) {
                        auth.signOut()
                    }
                    _activeExternalAuth.value = externalAuth
                    setExternalAuthActive(context, true)
                    externalResult
                }
            )

            val user = signedInResult.user
                ?: return Result.failure(IllegalStateException("Authentication succeeded but user session is unavailable."))

            setAutoSelectDisabled(context, false)
            clearMemberSession(context)
            val claims = runCatching { user.getIdToken(false).await().claims }.getOrDefault(emptyMap())
            val resolvedRole = resolveAccountRole(user.email ?: resolvedEmail, claims)
            Result.success(
                VerifiedAuthSession(
                    uid = user.uid,
                    email = user.email ?: resolvedEmail,
                    role = resolvedRole
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            Log.w(TAG, "Sign-in rejected: user not found or disabled (${e.errorCode})")
            Result.failure(IllegalStateException("No verified staff account was found for this username.", e))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Log.w(TAG, "Sign-in rejected: invalid credentials (${e.errorCode})")
            Result.failure(IllegalStateException("Invalid username or password. Verified credentials are required.", e))
        } catch (e: FirebaseAuthException) {
            Log.w(TAG, "Firebase auth failed (${e.errorCode}): ${e.message}")
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to verify credentials. Please try again.", e))
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected sign-in error", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Sign-in failed. Please check your connection.", e))
        }
    }

    suspend fun signInMemberWithNameAndMobile(
        context: Context,
        db: FirebaseFirestore,
        rawName: String,
        rawMobile: String,
        studioId: String = StudioRepository.DEFAULT_STUDIO_ID,
        auth: FirebaseAuth = Firebase.auth
    ): Result<VerifiedMemberSession> {
        val normalizedName = normalizeMemberName(rawName)
        val digits = normalizeMobileDigits(rawMobile)

        if (normalizedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        if (digits.length < 8) {
            return Result.failure(
                IllegalArgumentException("Please enter your registered mobile number (at least 8 digits), or sign in with your verified staff username.")
            )
        }

        return try {
            val snapshot = db.collection("studios")
                .document(studioId)
                .collection("members")
                .get()
                .await()

            val members = snapshot.toObjects(
                MemberEntity::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            if (members.isEmpty()) {
                return Result.failure(
                    IllegalStateException("No enrolled members found in studio records yet. Please contact studio administration.")
                )
            }

            val matched = findMatchingMember(members, rawName, rawMobile)
                ?: return Result.failure(
                    IllegalStateException("No enrolled member matched that name and mobile number. Please check your studio registration details.")
                )

            _activeExternalAuth.value?.signOut()
            _activeExternalAuth.value = null
            setExternalAuthActive(context, false)
            if (auth.currentUser != null) {
                auth.signOut()
            }

            setAutoSelectDisabled(context, false)
            val session = VerifiedMemberSession(
                memberId = matched.id,
                memberName = matched.name,
                memberMobile = matched.mobile
            )
            persistMemberSession(context, session)
            Result.success(session)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Member credential verification failed: ${e.message}")
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Unable to verify member details. Please check your connection.",
                    e
                )
            )
        }
    }

    fun signOutCleanly(
        context: Context,
        scope: CoroutineScope,
        auth: FirebaseAuth = Firebase.auth,
        onSignOutComplete: () -> Unit = {}
    ) {
        val appContext = context.applicationContext

        // 1. Disable credential auto-select so the user is never silently re-authenticated
        setAutoSelectDisabled(appContext, true)

        // 2. Clear all local session tokens and cached role state
        clearMemberSession(appContext)
        setExternalAuthActive(appContext, false)
        runCatching {
            appContext.getSharedPreferences(WORKSPACE_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }

        // 3. Revoke active Firebase app sessions (primary + external secondary instances)
        runCatching { _activeExternalAuth.value?.signOut() }
        _activeExternalAuth.value = null
        runCatching { auth.signOut() }
        runCatching {
            FirebaseApp.getApps(appContext).forEach { app ->
                runCatching { FirebaseAuth.getInstance(app).signOut() }
            }
        }
        onSignOutComplete()

        // 4. Clear Credential Manager state & disable provider auto-select asynchronously
        scope.launch {
            withContext(NonCancellable) {
                try {
                    withTimeoutOrNull(3_000L) {
                        val credentialManager = CredentialManager.create(appContext)
                        credentialManager.clearCredentialState(ClearCredentialStateRequest())
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.w(TAG, "Failed to clear Credential Manager state: ${t.message}")
                }
            }
        }
    }
}
