package com.samyukthayoga.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.samyukthayoga.studio.data.auth.AuthSessionManager
import com.samyukthayoga.studio.data.model.UserRole
import com.samyukthayoga.studio.ui.navigation.StudioAppShell
import com.samyukthayoga.studio.ui.screens.breathing.BreathingSessionManager
import com.samyukthayoga.studio.ui.screens.login.LoginScreen
import com.samyukthayoga.studio.ui.theme.SamyukthaYogaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SamyukthaYogaApplication

        setContent {
            SamyukthaYogaTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val sessionScope = rememberCoroutineScope()
                val auth = remember { Firebase.auth }
                val currentUser by remember(auth) { AuthSessionManager.staffAuthUserFlow(auth) }
                    .collectAsStateWithLifecycle(initialValue = AuthSessionManager.currentStaffUser(auth))
                val tokenClaims by remember(auth) { AuthSessionManager.staffClaimsFlow(auth) }
                    .collectAsStateWithLifecycle(initialValue = emptyMap())
                val memberSession by remember(context) { AuthSessionManager.memberSessionFlow(context) }
                    .collectAsStateWithLifecycle()

                var isFreshInteractiveLogin by remember { mutableStateOf(false) }

                // Silently refresh expiring tokens or re-verify member record whenever app returns to foreground
                DisposableEffect(lifecycleOwner, currentUser?.uid, memberSession?.memberId) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            val activeUser = currentUser
                            if (activeUser != null) {
                                sessionScope.launch {
                                    AuthSessionManager.refreshStaffTokenSilently(activeUser)
                                }
                            } else if (memberSession != null) {
                                sessionScope.launch {
                                    AuthSessionManager.verifyPersistedMemberSession(
                                        context = context,
                                        db = app.firestore
                                    )
                                }
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                // Background silent token refresh loop while staff session stays active
                LaunchedEffect(currentUser?.uid) {
                    val activeUser = currentUser ?: return@LaunchedEffect
                    while (isActive) {
                        val nextCheckDelayMs = AuthSessionManager.refreshStaffTokenSilently(activeUser)
                        delay(nextCheckDelayMs)
                    }
                }

                LaunchedEffect(memberSession?.memberId, currentUser?.uid) {
                    if (currentUser == null && memberSession != null) {
                        AuthSessionManager.verifyPersistedMemberSession(
                            context = context,
                            db = app.firestore
                        )
                    }
                }

                val user = currentUser
                val activeMember = memberSession

                when {
                    user != null -> {
                        key(user.uid) {
                            var claimResolvedRole by remember(user.uid, user.email) {
                                mutableStateOf(AuthSessionManager.resolveAccountRole(user.email))
                            }
                            LaunchedEffect(user.uid, tokenClaims) {
                                val claims = tokenClaims.ifEmpty {
                                    runCatching { user.getIdToken(false).await().claims }
                                        .getOrDefault(emptyMap())
                                }
                                claimResolvedRole = AuthSessionManager.resolveAccountRole(user.email, claims)
                            }

                            StudioAppShell(
                                repository = app.repository,
                                currentUserId = user.uid,
                                currentUserEmail = user.email.orEmpty(),
                                accountRole = claimResolvedRole,
                                verifiedMemberId = null,
                                isFreshLogin = isFreshInteractiveLogin,
                                onFreshLoginConsumed = { isFreshInteractiveLogin = false },
                                onLogout = {
                                    isFreshInteractiveLogin = false
                                    BreathingSessionManager.getInstance(context).stopFromNotification()
                                    AuthSessionManager.signOutCleanly(
                                        context = context,
                                        scope = sessionScope,
                                        auth = auth
                                    )
                                }
                            )
                        }
                    }

                    activeMember != null -> {
                        key(activeMember.sessionKey) {
                            StudioAppShell(
                                repository = app.repository,
                                currentUserId = activeMember.sessionKey,
                                currentUserEmail = "${activeMember.memberName} (${activeMember.memberMobile})",
                                accountRole = UserRole.MEMBER,
                                verifiedMemberId = activeMember.memberId,
                                isFreshLogin = isFreshInteractiveLogin,
                                onFreshLoginConsumed = { isFreshInteractiveLogin = false },
                                onLogout = {
                                    isFreshInteractiveLogin = false
                                    BreathingSessionManager.getInstance(context).stopFromNotification()
                                    AuthSessionManager.signOutCleanly(
                                        context = context,
                                        scope = sessionScope,
                                        auth = auth
                                    )
                                }
                            )
                        }
                    }

                    else -> {
                        LoginScreen(
                            firestore = app.firestore,
                            onSignInAttempt = {
                                isFreshInteractiveLogin = true
                            },
                            onSignInCancelledOrFailed = {
                                isFreshInteractiveLogin = false
                            },
                            onLoginSuccess = {
                                isFreshInteractiveLogin = true
                            }
                        )
                    }
                }
            }
        }
    }
}
