package com.focuskey.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuskey.app.blocker.BlockController
import com.focuskey.app.security.SecurityVault
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    securityVault: SecurityVault,
    onRequestNfcScan: suspend () -> String?,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isLocked by remember { mutableStateOf(BlockController.isActive) }
    var isScanning by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    val pairedKey by securityVault.storage.pairedNfcTagIdFlow.collectAsState(initial = null)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Status Icon & Text
        Icon(
            imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
            contentDescription = null,
            modifier = Modifier.size(96.dp),
            tint = if (isLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isLocked) "Focus Mode ACTIVE" else "Apps UNLOCKED",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = if (isLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )

        Text(
            text = if (isLocked) "Geblockte Apps sind gesperrt" else "Alle Apps sind frei zugänglich",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Buttons: Lock & Unlock
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LOCK BUTTON (Geht immer sofort)
            Button(
                onClick = {
                    BlockController.activate()
                    isLocked = true
                    statusMessage = "🔒 Apps wurden gesperrt!"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isLocked && !isScanning,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lock (Aktivieren)", fontSize = 16.sp)
            }

            // UNLOCK BUTTON (Verlangt NFC Scan)
            Button(
                onClick = {
                    if (pairedKey == null) {
                        statusMessage = "⚠️ Bitte erst einen NFC-Schlüssel unter 'Keys' hinterlegen!"
                        return@Button
                    }

                    scope.launch {
                        isScanning = true
                        statusMessage = "📲 Halte deinen NFC-Tag an das Handy..."
                        try {
                            val scannedTagId = onRequestNfcScan()
                            if (scannedTagId.isNullOrEmpty()) {
                                statusMessage = "Scan abgebrochen."
                                return@launch
                            }

                            val isValid = securityVault.verifyKey(scannedTagId)
                            if (isValid) {
                                BlockController.deactivate()
                                isLocked = false
                                statusMessage = "🔓 Erfolgreich entsperrt!"
                            } else {
                                statusMessage = "❌ Falscher NFC-Schlüssel!"
                            }
                        } finally {
                            isScanning = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = isLocked && !isScanning
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isScanning) "Scanne NFC..." else "Unlock mit NFC", fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Statusmeldung
        if (statusMessage != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}
