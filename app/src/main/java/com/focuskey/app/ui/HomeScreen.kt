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
//important for locking the Apps
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.focuskey.app.util.AccessibilityUtil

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

    val context = LocalContext.current
    var isAccessibilityEnabled by remember {
        mutableStateOf(AccessibilityUtil.isAccessibilityServiceEnabled(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isAccessibilityEnabled = AccessibilityUtil.isAccessibilityServiceEnabled(context)
    }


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
            text = if (isLocked) "Blocked apps is locked!" else "All apps is unlocked!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(48.dp))

        // Buttons: Lock & Unlock
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LOCK BUTTON
            Button(
                onClick = {
                    if (!AccessibilityUtil.isAccessibilityServiceEnabled(context)){
                        statusMessage = "Please enable Accessibility Service"
                        AccessibilityUtil.openAccessibilitySettings(context)
                        return@Button
                    }
                    BlockController.activate()
                    isLocked = true
                    statusMessage = "🔒 Apps locked!"
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !isLocked && !isScanning,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lock (Activate)", fontSize = 16.sp)
            }

            // UNLOCK BUTTON (need NFC Scan)
            Button(
                onClick = {
                    if (pairedKey == null) {
                        statusMessage = "⚠️ Please add a NFC tag first under 'keys' in the settings!"
                        return@Button
                    }

                    scope.launch {
                        isScanning = true
                        statusMessage = "📲 Hold the NFC tag near the reader..."
                        try {
                            val scannedTagId = onRequestNfcScan()
                            if (scannedTagId.isNullOrEmpty()) {
                                statusMessage = "Scan cancelled."
                                return@launch
                            }

                            val isValid = securityVault.verifyKey(scannedTagId)
                            if (isValid) {
                                BlockController.deactivate()
                                isLocked = false
                                statusMessage = "🔓 Apps unlocked!"
                            } else {
                                statusMessage = "❌ Invalid key!"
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
                Text(if (isScanning) "Scan NFC..." else "Unlock withs NFC", fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // statusMessage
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
        Spacer(modifier = Modifier.height(24.dp))
        if(!isAccessibilityEnabled){
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ){
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "⚠️ Accessibility Service not activated",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "To use the focus key, you need to activate the focus key service.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { AccessibilityUtil.openAccessibilitySettings(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Now activate in the settings!")
                    }
                }
            }
        }
    }
}
