package com.samyukthayoga.studio.ui.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.samyukthayoga.studio.R
import com.samyukthayoga.studio.data.auth.AuthSessionManager
import com.samyukthayoga.studio.data.auth.VerifiedMemberSession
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
import com.samyukthayoga.studio.ui.theme.BookTrialOnClay
import com.samyukthayoga.studio.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    firestore: FirebaseFirestore? = null,
    onSignInAttempt: () -> Unit = {},
    onSignInCancelledOrFailed: () -> Unit = {},
    onLoginSuccess: (VerifiedMemberSession) -> Unit = {}
) {
    val context = LocalContext.current
    val resolvedDb = remember(firestore, context) {
        firestore ?: FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    var fullName by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submitLogin() {
        if (isLoading) return
        val cleanName = fullName.trim()
        val cleanMobile = mobileNumber.trim()
        if (cleanName.isEmpty() || cleanMobile.isEmpty()) {
            errorMsg = "Please enter your registered full name and mobile number."
            return
        }

        isLoading = true
        errorMsg = null
        onSignInAttempt()

        scope.launch {
            val result = AuthSessionManager.signInMemberWithNameAndMobile(
                context = context,
                db = resolvedDb,
                rawName = cleanName,
                rawMobile = cleanMobile
            )
            result.fold(
                onSuccess = { session ->
                    isLoading = false
                    onLoginSuccess(session)
                },
                onFailure = { error ->
                    isLoading = false
                    onSignInCancelledOrFailed()
                    errorMsg = error.message ?: "Unable to verify your client profile. Please check your details."
                }
            )
        }
    }

    val fieldColors = bookTrialOutlinedFieldColors()
    val cardShape = remember { RoundedCornerShape(24.dp) }
    val logoShape = remember { RoundedCornerShape(20.dp) }
    val fieldShape = remember { RoundedCornerShape(14.dp) }
    val logoBrush = remember { Brush.linearGradient(listOf(BookTrialClayDark, BookTrialClay)) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = BookTrialCream
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(BookTrialScreenGradient)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
        ) {
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = BookTrialCardSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .border(1.5.dp, BookTrialBorder, cardShape)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(28.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(logoShape)
                            .background(logoBrush)
                    ) {
                        StudioLogoImage(logoUri = "", size = 48.dp)
                    }

                    Text(
                        text = "Samyuktha Yoga Members Login",
                        fontFamily = PlayfairDisplayFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = BookTrialInk,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it
                            errorMsg = null
                        },
                        enabled = !isLoading,
                        label = { Text("Registered Full Name *") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        leadingIcon = {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = BookTrialClay
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )

                    OutlinedTextField(
                        value = mobileNumber,
                        onValueChange = {
                            mobileNumber = it
                            errorMsg = null
                        },
                        enabled = !isLoading,
                        label = { Text("Registered Mobile Number *") },
                        singleLine = true,
                        shape = fieldShape,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = BookTrialClay
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Text(
                        text = "Sign in with the same name & mobile registered in the Samyuktha Members app.",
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

                    Button(
                        onClick = { submitLogin() },
                        enabled = !isLoading,
                        shape = fieldShape,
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
                                text = "Syncing Profile...",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "Enter Member Profile",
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
