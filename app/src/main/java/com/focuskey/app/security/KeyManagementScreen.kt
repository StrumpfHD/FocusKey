package com.focuskey.app.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.focuskey.app.security.PairKeyResult
import com.focuskey.app.security.SecurityVault
import kotlinx.coroutines.launch

@Composable
fun KeyManagementScreen(
    securityVault: SecurityVault,
    /**
     * deliver the scanned Tag-ID to the SecurityVault.
     */

    onRequestNfcScan: suspend () -> String?,
    modifier: Modifier = Modifier
) {
    val pairedKey by securityVault.storage.pairedNfcTagIdFlow.collectAsState(initial = null)
    val scope = rememberCoroutineScope()

    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var pendingOverwriteTagId by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    fun handleAddKeyClick() {
        if (isScanning) return
        scope.launch {
            isScanning = true
            statusMessage = "Please tap the NFC-Tag..."
            try {
                val scannedId = onRequestNfcScan()?.trim()
                if (scannedId.isNullOrEmpty()) {
                    statusMessage = "Scan canceled or no tag detected."
                    return@launch
                }

                when (securityVault.pairKey(scannedId, overwriteIfExists = false)) {
                    PairKeyResult.Success -> {
                        statusMessage = "New Key added!."
                    }
                    PairKeyResult.AlreadyPaired -> {
                        statusMessage = "That Key is already paired."
                    }
                    PairKeyResult.ConfirmationRequired -> {
                        pendingOverwriteTagId = scannedId
                        statusMessage = "There is already a different Key added. Please confirm."
                    }
                }
            } finally {
                isScanning = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "NFC-KeyManagement",
            style = MaterialTheme.typography.headlineSmall
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null
                    )
                    Text(
                        text = "Saved Key",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (pairedKey != null) {
                    Text(
                        text = "Active: ${maskKey(pairedKey!!)}",
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Saved as hash (AES-256-GCM / DataStore).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "There is no key saved.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { handleAddKeyClick() },
                enabled = !isScanning,
                modifier = Modifier.weight(1f)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text(if (isScanning) "Scan..." else "Adding Key")
            }

            OutlinedButton(
                onClick = { showDeleteConfirmDialog = true },
                enabled = pairedKey != null && !isScanning,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier.weight(1f)
            ) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Deleting Key")
            }
        }

        if (statusMessage != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    // Sicherheitsabfrage, wenn bereits ein anderer Key gespeichert ist
    pendingOverwriteTagId?.let { candidateTagId ->
        AlertDialog(
            onDismissRequest = {
                pendingOverwriteTagId = null
                statusMessage = "Adding canceled – key stays active."
            },
            title = { Text("Override already paired Key?") },
            text = {
                Text(
                    "There is already a saved key. If you continues, the old key would be overwritten."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingOverwriteTagId = null
                        scope.launch {
                            val res = securityVault.pairKey(candidateTagId, overwriteIfExists = true)
                            statusMessage = if (res == PairKeyResult.Success) {
                                "Key replaced."
                            } else {
                                "Key couldn't be replaced."
                            }
                        }
                    }
                ) {
                    Text("Replaced")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingOverwriteTagId = null
                        statusMessage = "Canceled."
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Sicherheitsabfrage vor dem Löschen des Keys
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Deleting Key?") },
            text = {
                Text(
                    "The saved key will be deleted. Without a valid key you won't be able to unlock."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        scope.launch {
                            securityVault.deleteKey()
                            statusMessage = "Deleted saved key!."
                        }
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

private fun maskKey(key: String): String {
    if (key.length <= 10) return key
    return "${key.take(6)}...${key.takeLast(4)}"
}