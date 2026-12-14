package com.yousufjamil.myjquran.featurescreens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yousufjamil.myjquran.accessories.LiquidGlassColumn
import com.yousufjamil.myjquran.data.AuthAndSyncAPI
import com.yousufjamil.myjquran.data.DataSource
import com.yousufjamil.myjquran.data.PendingVerification
import com.yousufjamil.myjquran.data.clearGoogleCredentialState
import com.yousufjamil.myjquran.data.dataStore
import com.yousufjamil.myjquran.data.getGoogleIdToken
import com.yousufjamil.myjquran.data.restoreData
import com.yousufjamil.myjquran.data.updateData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AccountsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val context = LocalContext.current
            val dataStore = context.dataStore
            val coroutineScope = rememberCoroutineScope()
            val sessionKey = remember { stringPreferencesKey("sessionID") }

            var sessionID by remember { mutableStateOf("") }
            var pendingVerification by remember { mutableStateOf<PendingVerification?>(null) }
            var isLoading by remember { mutableStateOf(false) }
            var statusMessage by remember { mutableStateOf<String?>(null) }
            var errorMessage by remember { mutableStateOf("") }

            LaunchedEffect(Unit) {
                sessionID = dataStore.data
                    .map { it[sessionKey] ?: "" }
                    .first()
                // Silently wake Render up as soon as the screen opens
                launch { AuthAndSyncAPI.pingWarmup() }
                restoreData(context)
            }

            Text(
                text = "Account",
                color = MaterialTheme.colorScheme.primary,
                fontFamily = DataSource.alKalamiFont,
                fontSize = 60.sp,
                textAlign = TextAlign.Center
            )

            if (sessionID.isNotEmpty()) {
                SignedInContent(
                    isLoading = isLoading,
                    onLogout = {
                        coroutineScope.launch {
                            isLoading = true
                            updateData(context)
                            AuthAndSyncAPI.logout(sessionID)
                            clearGoogleCredentialState(context)
                            dataStore.edit { preferences ->
                                preferences[sessionKey] = ""
                            }
                            sessionID = ""
                            pendingVerification = null
                            isLoading = false
                        }
                    }
                )
            } else if (pendingVerification != null) {
                VerificationCodeContent(
                    email = pendingVerification!!.email,
                    isLoading = isLoading,
                    statusMessage = statusMessage,
                    errorMessage = errorMessage,
                    onVerifyCode = { code ->
                        val currentPending = pendingVerification ?: return@VerificationCodeContent
                        coroutineScope.launch {
                            isLoading = true
                            errorMessage = ""
                            statusMessage = null
                            AuthAndSyncAPI.verify(
                                pending = currentPending,
                                code = code,
                                onStatusUpdate = { statusMessage = it }
                            ).onSuccess { newSession ->
                                dataStore.edit { preferences ->
                                    preferences[sessionKey] = newSession
                                }
                                restoreData(context)
                                sessionID = newSession
                                pendingVerification = null
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Verification failed"
                            }
                            statusMessage = null
                            isLoading = false
                        }
                    },
                    onBack = {
                        pendingVerification = null
                        errorMessage = ""
                        statusMessage = null
                    }
                )
            } else {
                LoginFormContent(
                    isLoading = isLoading,
                    statusMessage = statusMessage,
                    errorMessage = errorMessage,
                    onEmailLogin = { email, pswd ->
                        coroutineScope.launch {
                            isLoading = true
                            errorMessage = ""
                            statusMessage = null
                            AuthAndSyncAPI.login(
                                email = email,
                                password = pswd,
                                onStatusUpdate = { statusMessage = it }
                            ).onSuccess { pending ->
                                pendingVerification = pending
                            }.onFailure { err ->
                                errorMessage = err.message ?: "Login failed"
                            }
                            statusMessage = null
                            isLoading = false
                        }
                    },
                    onGoogleLogin = {
                        coroutineScope.launch {
                            isLoading = true
                            errorMessage = ""
                            statusMessage = null

                            getGoogleIdToken(
                                context = context,
                                webClientId = "32014107631-vf06952n1nk7d11goct9g0727b24qf5a.apps.googleusercontent.com"
                            ).fold(
                                onSuccess = { idToken ->
                                    AuthAndSyncAPI.loginWithGoogle(
                                        idToken = idToken,
                                        onStatusUpdate = { statusMessage = it }
                                    ).onSuccess { newSession ->
                                        dataStore.edit { preferences ->
                                            preferences[sessionKey] = newSession
                                        }
                                        restoreData(context)
                                        sessionID = newSession
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Google login failed"
                                    }
                                },
                                onFailure = { err ->
                                    if (err.message != "Google sign-in cancelled") {
                                        errorMessage = err.message ?: "Google sign-in failed"
                                    }
                                }
                            )

                            statusMessage = null
                            isLoading = false
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LoginFormContent(
    isLoading: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onEmailLogin: (String, String) -> Unit,
    onGoogleLogin: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    val passwordState = rememberTextFieldState()
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current

    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
        cursorColor = MaterialTheme.colorScheme.primary
    )

    Text(
        text = "Sign in to sync your progress across MYJ World",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
        textAlign = TextAlign.Center
    )

    Text(
        text = "Warning: Signing in may clear previous data.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center
    )

    OutlinedTextField(
        value = email,
        onValueChange = { email = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Email") },
        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
        singleLine = true,
        shape = fieldShape,
        colors = fieldColors,
        enabled = !isLoading,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) }
        )
    )

    OutlinedSecureTextField(
        state = passwordState,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Password") },
        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
        trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                )
            }
        },
        shape = fieldShape,
        colors = fieldColors,
        enabled = !isLoading,
        textObfuscationMode = if (passwordVisible) {
            TextObfuscationMode.Visible
        } else {
            TextObfuscationMode.RevealLastTyped
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        onKeyboardAction = {
            focusManager.clearFocus()
            if (email.isNotBlank() && passwordState.text.isNotBlank()) {
                onEmailLogin(email.trim(), passwordState.text.toString())
            }
        }
    )

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        TextButton(
            onClick = {
                uriHandler.openUri("https://myj-world.onrender.com/account/forgot-password")
            },
            enabled = !isLoading,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
        ) {
            Text(
                text = "Forgot password?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    WakeupStatusBanner(statusMessage)

    if (!errorMessage.isNullOrBlank()) {
        Text(
            text = errorMessage,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Button(
        onClick = {
            focusManager.clearFocus()
            onEmailLogin(email.trim(), passwordState.text.toString())
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = fieldShape,
        enabled = !isLoading && email.isNotBlank() && passwordState.text.isNotBlank()
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(
                text = "Sign In",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
        )
        Text(
            text = "  OR  ",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f)
        )
    }

    OutlinedButton(
        onClick = onGoogleLogin,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = fieldShape,
        enabled = !isLoading,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        )
    ) {
        Text(
            text = "Continue with Google",
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Don't have an account?",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
        )
        TextButton(
            onClick = {
                uriHandler.openUri("https://myj-world.onrender.com/account/signup")
            },
            enabled = !isLoading,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
        ) {
            Text(
                text = "Sign up",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun VerificationCodeContent(
    email: String,
    isLoading: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onVerifyCode: (String) -> Unit,
    onBack: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val fieldShape = RoundedCornerShape(14.dp)

    Text(
        text = "Enter the verification code sent to\n$email",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
        textAlign = TextAlign.Center
    )

    OutlinedTextField(
        value = code,
        onValueChange = { input ->
            if (input.length <= 6 && input.all { it.isDigit() }) {
                code = input
            }
        },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("6-Digit Code") },
        leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null) },
        singleLine = true,
        shape = fieldShape,
        enabled = !isLoading,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f),
            cursorColor = MaterialTheme.colorScheme.primary
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                if (code.length == 6) onVerifyCode(code)
            }
        )
    )

    WakeupStatusBanner(statusMessage)

    if (!errorMessage.isNullOrBlank()) {
        Text(
            text = errorMessage,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }

    Button(
        onClick = {
            focusManager.clearFocus()
            onVerifyCode(code)
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = fieldShape,
        enabled = !isLoading && code.length == 6
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(
                text = "Verify & Sign In",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }

    TextButton(
        onClick = onBack,
        enabled = !isLoading
    ) {
        Text("Use a different email")
    }
}

@Composable
private fun WakeupStatusBanner(statusMessage: String?) {
    if (!statusMessage.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = statusMessage,
                modifier = Modifier.padding(10.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SignedInContent(
    isLoading: Boolean,
    onLogout: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Text(
        text = "You're signed in to MYJ World",
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        color = MaterialTheme.colorScheme.onBackground
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Data is auto-synced. Internet connectivity will be required to sync any changes. Changes without an internet connection may be lost.",
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
    }

    OutlinedButton(
        onClick = {
            uriHandler.openUri("https://myj-world.onrender.com/account/dashboard")
        },
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Text("Manage Account via Dashboard", fontWeight = FontWeight.Medium)
    }

    OutlinedButton(
        onClick = onLogout,
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.error
        )
    ) {
        Text(if (isLoading) "Signing Out…" else "Sign Out", fontWeight = FontWeight.Medium)
    }
}