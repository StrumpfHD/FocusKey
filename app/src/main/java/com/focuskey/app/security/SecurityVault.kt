package com.focuskey.app.security

import android.content.Context
import kotlinx.coroutines.flow.first

class SecurityVault(context: Context) {

    val storage = SecureFocusStorage(context)
    val nfcManager = NfcManager(context)

    suspend fun pairKey(rawTagId: String) {
        val hashedTagId = nfcManager.hashTagId(rawTagId)
        storage.setPairedNfcTagId(hashedTagId)
    }

    suspend fun verifyAndUnlock(rawTagId: String, durationMinutes: Int = 5): Boolean {
        val pairedTagHash = storage.pairedNfcTagIdFlow.first() ?: return false
        val currentTagHash = nfcManager.hashTagId(rawTagId)
        return if (pairedTagHash == currentTagHash) {
            val unlockUntil = System.currentTimeMillis() + (durationMinutes * 60 * 1000L)
            storage.setUnlockUntilTimestamp(unlockUntil)
            true
        } else {
            false
        }
    }
}
