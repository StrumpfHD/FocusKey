// HomeScreen.kt
package com.focuskey.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.focuskey.app.blocker.BlockController
import com.focuskey.app.blocker.LockType
import com.focuskey.app.security.SecurityVault
import com.focuskey.app.util.AccessibilityUtil
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun HomeScreen(
    securityVault: SecurityVault,
    onRequestNfcScan: suspend () -> String?,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val isLocked = BlockController.isActive
    val currentLockType = BlockController.currentLockType
    val remainingMillis = BlockController.remainingTimeMillis

    var selectedMode by remember { mutableStateOf(LockType.TIMER) }
    var timerMinutes by remember { mutableIntStateOf(25) }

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
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Status Icon
        Icon(
            imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = if (isLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Status Title & Subtitle
        Text(
            text = if (isLocked) "Focus Mode ACTIVE" else "Apps UNLOCKED",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = if (isLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        )

        if (isLocked) {
            if (currentLockType == LockType.TIMER) {
                Spacer(modifier = Modifier.height(16.dp))
                // Timer Countdown Display
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Remaining Time",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = formatTime(remainingMillis),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Apps will be unlocked automatically when the timer ends",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            } else {
                Text(
                    text = "Blocked until unlocked with NFC tag!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                text = "Choose your lock mode and start your focus session.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Mode Configuration (when unlocked)
        if (!isLocked) {
            // Mode Selector (Timer vs NFC)
            SingleChoiceSegmentedControl(
                selectedMode = selectedMode,
                onModeSelected = { selectedMode = it }
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (selectedMode == LockType.TIMER) {
                // Timer duration settings
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Duration: $timerMinutes Minutes",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Plus / Minus Buttons
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            IconButton(
                                onClick = { if (timerMinutes > 5) timerMinutes -= 5 },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Minus 5 min")
                            }

                            Text(
                                text = "${timerMinutes}m",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )

                            IconButton(
                                onClick = { if (timerMinutes < 300) timerMinutes += 5 },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Plus 5 min")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Quick Select Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf(15, 25, 45, 60).forEach { mins ->
                                FilterChip(
                                    selected = timerMinutes == mins,
                                    onClick = { timerMinutes = mins },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }
                }
            } else {
                // NFC lock description
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "💳 NFC Lock Mode",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Apps will stay locked until you scan your registered NFC card.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // LOCK BUTTON
            Button(
                onClick = {
                    if (!AccessibilityUtil.isAccessibilityServiceEnabled(context)) {
                        statusMessage = "Please enable Accessibility Service"
                        AccessibilityUtil.openAccessibilitySettings(context)
                        return@Button
                    }
                    if (selectedMode == LockType.TIMER) {
                        BlockController.activateTimer(timerMinutes)
                        statusMessage = "🔒 Timer started for $timerMinutes minutes!"
                    } else {
                        BlockController.activateNfc()
                        statusMessage = "🔒 Apps locked in NFC mode!"
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedMode == LockType.TIMER) "Start Timer ($timerMinutes min)" else "Lock with Card",
                    fontSize = 16.sp
                )
            }
        }

        // UNLOCK BUTTON (when locked: emergency unlock for timer or regular unlock for NFC)
        if (isLocked) {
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
                                statusMessage = "🔓 Apps successfully unlocked!"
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
                enabled = !isScanning,
                colors = if (currentLockType == LockType.TIMER) {
                    ButtonDefaults.outlinedButtonColors()
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Icon(Icons.Default.CreditCard, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isScanning -> "Scanning NFC..."
                        currentLockType == LockType.TIMER -> "Emergency Unlock with NFC"
                        else -> "Unlock with NFC"
                    },
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Status Message Card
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
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Accessibility Warning Card
        if (!isAccessibilityEnabled) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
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

@Composable
private fun SingleChoiceSegmentedControl(
    selectedMode: LockType,
    onModeSelected: (LockType) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val timerSelected = selectedMode == LockType.TIMER
        Button(
            onClick = { onModeSelected(LockType.TIMER) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (timerSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (timerSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Timer")
        }

        val nfcSelected = selectedMode == LockType.NFC
        Button(
            onClick = { onModeSelected(LockType.NFC) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (nfcSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (nfcSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
        ) {
            Icon(Icons.Default.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Card (NFC)")
        }
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}
