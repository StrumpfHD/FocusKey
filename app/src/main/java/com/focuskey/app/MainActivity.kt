package com.focuskey.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.focuskey.app.security.NfcManager
import com.focuskey.app.security.SecurityVault
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var securityVault: SecurityVault
    private lateinit var nfcManager: NfcManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = "FocusKey Security Engine Ready \nTap your NFC Tag!",
                            color = Color(0xFF00F0FF),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
        nfcManager.disableReaderMode(this)
    }

    private fun handleScannedNfcTag(tagIdHex: String) {
        lifecycleScope.launch {
            val pairedTag = securityVault.storage.pairedNfcTagIdFlow.first()
            if (pairedTag == null) {
                securityVault.pairKey(tagIdHex)
                Toast.makeText(this@MainActivity, "NFC Key erfolgreich angelernt!", Toast.LENGTH_LONG).show()
            } else {
                val success = securityVault.verifyAndUnlock(tagIdHex)
                val msg = if (success) "FocusKey Entsperrt (5 Min frei)!" else "Falscher NFC Key!"
                Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
