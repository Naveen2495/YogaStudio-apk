package com.samyukthayoga.studio.ui.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.auth.AuthSessionManager
import com.samyukthayoga.studio.data.model.UserRole
import com.samyukthayoga.studio.ui.components.BookTrialScreenGradient
import com.samyukthayoga.studio.ui.components.StudioLogoImage
import com.samyukthayoga.studio.ui.components.bookTrialOutlinedFieldColors
import com.samyukthayoga.studio.ui.theme.BookTrialBorder
import com.samyukthayoga.studio.ui.theme.BookTrialCardSurface
import com.samyukthayoga.studio.ui.theme.BookTrialClay
import com.samyukthayoga.studio.ui.theme.BookTrialClayDark
import com.samyukthayoga.studio.ui.theme.BookTrialCream
import com.samyukthayoga.studio.ui.theme.BookTrialError
import com.samyukthayoga.studio.ui.theme.BookTrialInk
import com.samyukthayoga.studio.ui.theme.BookTrialInkMuted
import com.samyukthayoga.studio.ui.theme.BookTrialInkSoft
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    firestore: FirebaseFirestore? = null,
    onSignInAttempt: () -> Unit = {},
    onSignInCancelledOrFailed: () -> Unit = {},
    onLoginSuccess: (UserRole) -> Unit
) {
    val context = LocalContext.current
    val resolvedDb = remember(firestore, context) {
        firestore ?: FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    var identifier by remember { mutableStateOf("") }
    var secretOrMobile by remember { mutableStateOf("") }
    var secretVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val isStaffLogin = AuthSessionManager.isStaffIdentifier(identifier)

    fun submitLogin() {
        if (isLoading) return
        val firstField = identifier.trim()
        val secondField = secretOrMobile
        if (firstField.isEmpty() || secondField.trim().isEmpty()) {
            errorMsg = if (isStaffLogin) {
                "Please enter both your staff username and password."
            } else {
                "Please enter your full name and mobile number."
            }
            return
        }

        isLoading = true
        errorMsg = null
        onSignInAttempt()

        scope.launch {
            if (isStaffLogin) {
                val result = AuthSessionManager.signInWithVerifiedCredentials(
                    context = context,
                    rawUsernameOrEmail = firstField,
                    rawPassword = secondField,
                    db = resolvedDb
                )
                result.fold(
                    onSuccess = { session ->
                        isLoading = false
                        onLoginSuccess(session.role)
                    },
                    onFailure = { error ->
                        isLoading = false
                        onSignInCancelledOrFailed()
                        errorMsg = error.message ?: "Verification failed. Please check your credentials."
                    }
                )
            } else {
                val result = AuthSessionManager.signInMemberWithNameAndMobile(
                    context = context,
                    db = resolvedDb,
                    rawName = firstField,
                    rawMobile = secondField
                )
                result.fold(
                    onSuccess = {
                        isLoading = false
                        onLoginSuccess(UserRole.MEMBER)
                    },
                    onFailure = { error ->
                        isLoading = false
                        onSignInCancelledOrFailed()
                        errorMsg = error.message ?: "Unable to verify member name and mobile number."
                    }
                )
            }
        }
    }

    val fieldColors = bookTrialOutlinedFieldColors()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = BookTrialCream
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(BookTrialScreenGradient)
                .padding(24.dp)
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .border(1.5.dp, BookTrialBorder, RoundedCornerShape(24.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(BookTrialClayDark, BookTrialClay)))
                    ) {
                        StudioLogoImage(logoUri = "", size = 48.dp)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Samyuktha Yoga Academy",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = BookTrialInk
                        )
                        Text(
                            text = "Studio Management & Member Portal",
                            style = MaterialTheme.typography.bodySmall,
                            color = BookTrialClayDark
                        )
                    }

                    // Username / Email or Member Name Field
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            identifier = it
                            errorMsg = null
                        },
                        enabled = !isLoading,
                        label = { Text("Username, Email or Member Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (isStaffLogin) KeyboardType.Text else KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = BookTrialClay) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )

                    // Password or Mobile Number Field
                    val showPlainText = secretVisible || (!isStaffLogin && identifier.isNotBlank())
                    OutlinedTextField(
                        value = secretOrMobile,
                        onValueChange = {
                            secretOrMobile = it
                            errorMsg = null
                        },
                        enabled = !isLoading,
                        label = {
                            Text(
                                when {
                                    isStaffLogin -> "Password *"
                                    identifier.isNotBlank() -> "Mobile Number *"
                                    else -> "Password or Mobile Number *"
                                }
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        visualTransformation = if (showPlainText) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = when {
                                isStaffLogin -> KeyboardType.Password
                                identifier.isNotBlank() -> KeyboardType.Phone
                                else -> KeyboardType.Text
                            },
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                        leadingIcon = {
                            Icon(
                                imageVector = if (!isStaffLogin && identifier.isNotBlank()) Icons.Default.Phone else Icons.Default.Lock,
                                contentDescription = null,
                                tint = BookTrialClay
                            )
                        },
                        trailingIcon = {
                            if (isStaffLogin || identifier.isBlank()) {
                                val icon = if (secretVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility
                                IconButton(onClick = { secretVisible = !secretVisible }) {
                                    Icon(icon, contentDescription = "Toggle password visibility", tint = BookTrialInkSoft)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Text(
                        text = "Members: Name & Mobile Number • Staff: Email & Password",
                        style = MaterialTheme.typography.labelSmall,
                        color = BookTrialInkMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    errorMsg?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = BookTrialError,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_error_text")
                        )
                    }

                    // Login Button
                    Button(
                        onClick = { submitLogin() },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BookTrialClay,
                            contentColor = BookTrialOnClay
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("login_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = BookTrialOnClay,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Verifying...",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "Login to Workspace",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
