package com.samyukthayoga.studio.data.auth

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.samyukthayoga.studio.data.model.MemberEntity
import com.samyukthayoga.studio.data.repository.StudioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

data class VerifiedMemberSession(
    val memberId: String,
    val memberName: String,
    val memberMobile: String
) {
    val sessionKey: String get() = "member_$memberId"
}

object AuthSessionManager {

    private const val TAG = "MemberAuthSession"
    private const val MEMBER_PREFS_NAME = "samyuktha_member_session_prefs"
    private const val KEY_MEMBER_ID = "key_member_id"
    private const val KEY_MEMBER_NAME = "key_member_name"
    private const val KEY_MEMBER_MOBILE = "key_member_mobile"

    private const val AUTH_STATE_PREFS_NAME = "samyuktha_auth_session_prefs"
    private const val KEY_AUTO_SELECT_DISABLED = "key_auto_select_disabled"
    private const val WORKSPACE_PREFS_NAME = "samyuktha_workspace_prefs"

    private val _memberSession = MutableStateFlow<VerifiedMemberSession?>(null)
    @Volatile
    private var memberSessionInitialized = false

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
            return
        }

        memberSessionInitialized = true
        _memberSession.value = readSavedMemberSession(appContext)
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
            val studioSnap = withTimeoutOrNull(8_000L) {
                db.collection("studios")
                    .document(studioId)
                    .collection("members")
                    .document(current.memberId)
                    .get(Source.SERVER)
                    .await()
            } ?: return
            val snap = if (studioSnap.exists()) {
                studioSnap
            } else {
                withTimeoutOrNull(5_000L) {
                    db.collection("members")
                        .document(current.memberId)
                        .get(Source.SERVER)
                        .await()
                } ?: studioSnap
            }
            if (!snap.exists()) {
                clearMemberSession(context)
                return
            }
            val member = StudioRepository.mapMemberSnapshot(snap, studioId)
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

    suspend fun signInMemberWithNameAndMobile(
        context: Context,
        db: FirebaseFirestore,
        rawName: String,
        rawMobile: String,
        studioId: String = StudioRepository.DEFAULT_STUDIO_ID
    ): Result<VerifiedMemberSession> {
        val normalizedName = normalizeMemberName(rawName)
        val digits = normalizeMobileDigits(rawMobile)

        if (normalizedName.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your full name."))
        }
        if (digits.length < 8) {
            return Result.failure(
                IllegalArgumentException("Please enter your registered mobile number (at least 8 digits).")
            )
        }

        return try {
            var studioError: Throwable? = null
            val studioMembers = runCatching {
                db.collection("studios")
                    .document(studioId)
                    .collection("members")
                    .get()
                    .await()
                    .documents
                    .mapNotNull { doc -> StudioRepository.mapMemberSnapshot(doc, studioId) }
            }.getOrElse { err ->
                if (err is CancellationException) throw err
                studioError = err
                Log.w(TAG, "Studio members lookup fallback triggered: ${err.message}")
                emptyList()
            }

            var rootError: Throwable? = null
            val rootMembers = runCatching {
                db.collection("members")
                    .get()
                    .await()
                    .documents
                    .mapNotNull { doc -> StudioRepository.mapMemberSnapshot(doc, studioId) }
            }.getOrElse { err ->
                if (err is CancellationException) throw err
                rootError = err
                emptyList()
            }

            if (studioError != null && rootError != null) {
                throw studioError!!
            }

            val members = (studioMembers + rootMembers).distinctBy { it.id }

            if (members.isEmpty()) {
                return Result.failure(
                    IllegalStateException("No enrolled members found in studio records yet. Please contact studio administration.")
                )
            }

            val matched = findMatchingMember(members, rawName, rawMobile)
                ?: return Result.failure(
                    IllegalStateException("No enrolled member matched that name and mobile number. Please check your studio registration details.")
                )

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
        onSignOutComplete: () -> Unit = {}
    ) {
        val appContext = context.applicationContext
        setAutoSelectDisabled(appContext, true)
        clearMemberSession(appContext)
        runCatching {
            appContext.getSharedPreferences(WORKSPACE_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
        onSignOutComplete()
    }
}
