package com.focuskey.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.focuskey.app.ui.theme.FocusKeyTheme
import com.focuskey.app.blocker.BlockList
import com.focuskey.app.blocker.BlockController
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.focuskey.app.security.NfcManager
import com.focuskey.app.security.SecurityVault
import com.focuskey.app.ui.security.KeyManagementScreen
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {

    private lateinit var securityVault: SecurityVault
    private lateinit var nfcManager: NfcManager
    private var pendingScanDeferred: CompletableDeferred<String?>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BlockController.activate()
        enableEdgeToEdge()
        securityVault = SecurityVault(this)
        nfcManager = securityVault.nfcManager

        lifecycleScope.launch {
            val currentBlocked = securityVault.storage.blockedPackagesFlow.first()
            if (currentBlocked.isEmpty()) {
                securityVault.storage.setBlockedPackages(
                    setOf(
                        "com.instagram.android",
                        "com.zhiliaoapp.musically",
                        "com.google.android.youtube"
                    )
                )
                securityVault.storage.setFocusActive(true)
            }
        }

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF090B10)
                ) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        modifier = Modifier.fillMaxSize()
                    ) { innerPadding ->
                        KeyManagementScreen(
                            securityVault = securityVault,
                            onRequestNfcScan = { requestNextNfcScan() },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }

    private suspend fun requestNextNfcScan(timeoutMs: Long = 15_000L): String? {
        pendingScanDeferred?.cancel()
        val deferred = CompletableDeferred<String?>()
        pendingScanDeferred = deferred
        return try {
            withTimeoutOrNull(timeoutMs) {
                deferred.await()
            }
        } finally {
            if (pendingScanDeferred === deferred) {
                pendingScanDeferred = null
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfcManager.enableReaderMode(this) { tagIdHex ->
            handleScannedNfcTag(tagIdHex)
        }
    }

    override fun onPause() {
        super.onPause()
        pendingScanDeferred?.complete(null)
        nfcManager.disableReaderMode(this)
    }

    private fun handleScannedNfcTag(tagIdHex: String) {
        // If KeyManagementScreen is active and waiting for the scan, complete it.
        val activeScan = pendingScanDeferred
        if (activeScan != null && !activeScan.isCompleted) {
            activeScan.complete(tagIdHex)
            return
        }

        lifecycleScope.launch {
            val pairedTag = securityVault.storage.pairedNfcTagIdFlow.first()
            if (pairedTag == null) {
                securityVault.pairKey(tagIdHex,)
                Toast.makeText(this@MainActivity, "NFC Key erfolgreich angelernt!", Toast.LENGTH_LONG).show()
            } else {
                val success = securityVault.verifyAndUnlock(tagIdHex)
                val msg = if (success) "FocusKey Entsperrt (5 Min frei)!" else "Falscher NFC Key!"
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }
}