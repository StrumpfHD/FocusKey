package com.focuskey.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.focuskey.app.blocker.BlockConfigScreen
import com.focuskey.app.blocker.BlockList
import com.focuskey.app.security.NfcManager
import com.focuskey.app.security.SecurityVault
import com.focuskey.app.ui.HomeScreen
import com.focuskey.app.ui.security.KeyManagementScreen
import com.focuskey.app.ui.DashboardScreen
import kotlinx.coroutines.CompletableDeferred
import com.focuskey.app.ui.LoginScreen
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue



class MainActivity : ComponentActivity() {

    private lateinit var securityVault: SecurityVault
    private lateinit var nfcManager: NfcManager

    // Haltepunkt für die asynchrone NFC-Scananfrage
    private var scanDeferred: CompletableDeferred<String?>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BlockList.init(this)

        securityVault = SecurityVault(this)
        nfcManager = securityVault.nfcManager

        setContent {
            MaterialTheme {
                var isLoggedIn by remember { mutableStateOf(false) }
                if (!isLoggedIn){
                    LoginScreen(
                        onLoginSuccess = { token, email ->
                            isLoggedIn = true
                        }
                    )
                    return@MaterialTheme
                } else {
                    MainAppScreen(
                        securityVault = securityVault,
                        onRequestNfcScan = { triggerNfcScan() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // NFC Reader aktivieren
        nfcManager.enableReaderMode(this) { tagId ->
            scanDeferred?.complete(tagId)
            scanDeferred = null
        }
    }

    override fun onPause() {
        super.onPause()
        nfcManager.disableReaderMode(this)
        scanDeferred?.complete(null)
        scanDeferred = null
    }

    // Wartet auf den nächsten NFC-Scan
    private suspend fun triggerNfcScan(): String? {
        scanDeferred?.complete(null)
        val deferred = CompletableDeferred<String?>()
        scanDeferred = deferred
        return deferred.await()
    }
}

@Composable
fun MainAppScreen(
    securityVault: SecurityVault,
    onRequestNfcScan: suspend () -> String?
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Key, contentDescription = "Keys") },
                    label = { Text("Keys") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(imageVector = Icons.Default.Settings, contentDescription = "Config") },
                    label = { Text("Config") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(imageVector = Icons.Default.Timelapse, contentDescription = "Dashboard") },
                    label = { Text("Dashboard") }
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> HomeScreen(
                securityVault = securityVault,
                onRequestNfcScan = onRequestNfcScan,
                modifier = Modifier.padding(innerPadding)
            )
            1 -> KeyManagementScreen(
                securityVault = securityVault,
                onRequestNfcScan = onRequestNfcScan,
                modifier = Modifier.padding(innerPadding)
            )
            2 -> BlockConfigScreen(
                modifier = Modifier.padding(innerPadding)
            )
            3 -> DashboardScreen(
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
