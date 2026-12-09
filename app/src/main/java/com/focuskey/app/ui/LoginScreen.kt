package com.focuskey.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.focuskey.app.network.AuthApi
import com.focuskey.app.network.AuthRequest
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    onLoginSuccess: (token: String, email: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    var serverUrl by remember { mutableStateOf(AuthApi.DEFAULT_BASE_URL) }
    var showDebugSettings by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("FocusKey Login", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("E-Mail") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        // --- DEBUG IP / URL ---
        TextButton(
            onClick = { showDebugSettings = !showDebugSettings },
            modifier = Modifier.align(Alignment.Start)
        ) {
            Text(if (showDebugSettings) "Hide Debug" else "Debug: Change Server-IP")
        }

        if (showDebugSettings) {
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("Server URL / IP (default: http://10.30.20.130:8000)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (errorMessage != null) {
            Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Row with Login and Register buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LOGIN BUTTON
            Button(
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        try {
                            val authApi = AuthApi.create(serverUrl)
                            val res = authApi.login(AuthRequest(email.trim(), password))
                            onLoginSuccess(res.accessToken, res.userEmail)
                        } catch (e: Exception) {
                            errorMessage = "Login Failed: ${e.localizedMessage}"
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading && email.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isLoading) "Loading..." else "Log in")
            }

            // REGISTER BUTTON
            OutlinedButton(
                onClick = {
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        try {
                            val authApi = AuthApi.create(serverUrl)
                            authApi.register(AuthRequest(email.trim(), password))
                            errorMessage = "Registered! Please click on 'Log in' to login."
                        } catch (e: Exception) {
                            errorMessage = "Registration failed: ${e.localizedMessage}"
                        } finally {
                            isLoading = false
                        }
                    }
                },
                enabled = !isLoading && email.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.weight(1f)
            ) {
                Text("Registration")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- SKIP / TEST MODE BUTTON ---
        TextButton(
            onClick = {
                // Skips login with mock credentials for testing
                onLoginSuccess("dev_test_token", "test@focuskey.dev")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("⚡ Skip Login (Test Mode)")
        }
    }
}
