package com.samyukthayoga.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samyukthayoga.studio.data.auth.AuthSessionManager
import com.samyukthayoga.studio.ui.navigation.StudioAppShell
import com.samyukthayoga.studio.ui.screens.breathing.BreathingSessionManager
import com.samyukthayoga.studio.ui.screens.login.LoginScreen
import com.samyukthayoga.studio.ui.theme.SamyukthaYogaTheme
import kotlinx.coroutines.launch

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
                val memberSession by remember(context) { AuthSessionManager.memberSessionFlow(context) }
                    .collectAsStateWithLifecycle()

                DisposableEffect(lifecycleOwner, memberSession?.memberId) {
                    var skipInitialResume = true
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            if (skipInitialResume) {
                                skipInitialResume = false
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

                LaunchedEffect(memberSession?.memberId) {
                    if (memberSession != null) {
                        AuthSessionManager.verifyPersistedMemberSession(
                            context = context,
                            db = app.firestore
                        )
                    }
                }

                val activeMember = memberSession
                if (activeMember != null) {
                    key(activeMember.sessionKey) {
                        StudioAppShell(
                            repository = app.repository,
                            currentUserId = activeMember.sessionKey,
                            verifiedMemberId = activeMember.memberId,
                            onLogout = {
                                BreathingSessionManager.getInstance(context).stopFromNotification()
                                AuthSessionManager.signOutCleanly(context = context)
                            }
                        )
                    }
                } else {
                    LoginScreen(firestore = app.firestore)
                }
            }
        }
    }
}
