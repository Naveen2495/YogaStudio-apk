package com.samyukthayoga.studio

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.samyukthayoga.studio.data.model.UserRole
import com.samyukthayoga.studio.ui.navigation.StudioAppShell
import com.samyukthayoga.studio.ui.screens.login.LoginScreen
import com.samyukthayoga.studio.ui.theme.SamyukthaYogaTheme

class MainActivity : ComponentActivity() {

    companion object {
        private const val PREFS_NAME = "samyuktha_auth_prefs"
        private const val KEY_IS_LOGGED_IN = "key_is_logged_in"
        private const val KEY_USER_ROLE = "key_user_role"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SamyukthaYogaApplication
        val authPrefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val savedLoggedIn = authPrefs.getBoolean(KEY_IS_LOGGED_IN, false)
        val savedRoleName = authPrefs.getString(KEY_USER_ROLE, UserRole.ADMIN.name) ?: UserRole.ADMIN.name
        val savedRole = runCatching { UserRole.valueOf(savedRoleName) }.getOrDefault(UserRole.ADMIN)

        setContent {
            SamyukthaYogaTheme {
                var isLoggedIn by rememberSaveable { mutableStateOf(savedLoggedIn) }
                var currentRole by rememberSaveable { mutableStateOf(savedRole) }

                if (!isLoggedIn) {
                    LoginScreen(
                        onLoginSuccess = { role ->
                            authPrefs.edit()
                                .putBoolean(KEY_IS_LOGGED_IN, true)
                                .putString(KEY_USER_ROLE, role.name)
                                .apply()
                            currentRole = role
                            isLoggedIn = true
                        }
                    )
                } else {
                    StudioAppShell(
                        repository = app.repository,
                        initialRole = currentRole,
                        onLogout = {
                            authPrefs.edit()
                                .putBoolean(KEY_IS_LOGGED_IN, false)
                                .apply()
                            isLoggedIn = false
                        }
                    )
                }
            }
        }
    }
}
