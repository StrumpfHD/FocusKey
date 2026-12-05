package com.focuskey.app.security


import android.content.Context
import kotlinx.coroutines.flow.first
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

//using sealed interface on PairKeyResult to determent how succsessfull the reading was.
sealed interface PairKeyResult {
    data object Success : PairKeyResult
    data object AlreadyPaired : PairKeyResult
    data object ConfirmationRequired : PairKeyResult
}
class SecurityVault(private val context: Context) {

    //its a haptic feedback for the user.
    private fun vibrateFeedback(success: Boolean) {
        val vibrator = getVibrator(context) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = if (success) longArrayOf(0, 100, 50, 100) else longArrayOf(0, 300)
            val amplitudes = if (success) intArrayOf(0, 255, 0, 255) else intArrayOf(0, 255)
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(if (success) 150 else 400)
        }
    }

    //used for vibrateFeedback to get the vibrator.
    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }


    val storage = SecureFocusStorage(context)
    val nfcManager = NfcManager(context)

    //pairKey is used to pair a new key.
    suspend fun pairKey(rawTagId: String, overwriteIfExists: Boolean) {
        val hashedTagId = nfcManager.hashTagId(rawTagId)
        storage.setPairedNfcTagId(hashedTagId)
    }

    //verfiyAndUnlock is used to verify the key and unlock the app.
    //but not used right now, due to changed plans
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
    //used for verifing the key. To unlock it.
    suspend fun verifyKey(rawTagId: String): Boolean {
        val pairedHash = storage.pairedNfcTagIdFlow.first() ?: run {
            vibrateFeedback(success = false)
            return false
        }
        val scannedHash = nfcManager.hashTagId(rawTagId)
        val matches = pairedHash.equals(scannedHash, ignoreCase = true)
        vibrateFeedback(success = matches)
        return matches
    }

    //checkPairStatus is only used for the KeyManagement page to see if the Key is already stored or not.
    suspend fun checkPairStatus(rawTagId: String): PairKeyResult {
        val currentHash = storage.pairedNfcTagIdFlow.first() ?:return PairKeyResult.Success
        val newHash = nfcManager.hashTagId(rawTagId)

        return if (currentHash.equals(newHash, ignoreCase = true)) {
            PairKeyResult.AlreadyPaired
        } else {
            PairKeyResult.ConfirmationRequired
        }
    }
    //this is used for the app blocking to check wheater the key is in system or not
    suspend fun pairKeyValidation(rawTagId: String, overwriteIfExists: Boolean = false): PairKeyResult {
        val status = checkPairStatus(rawTagId)
        if (status == PairKeyResult.AlreadyPaired) {
            vibrateFeedback(success = false)
            return PairKeyResult.AlreadyPaired
        }

        if (status == PairKeyResult.ConfirmationRequired && !overwriteIfExists) {
            return PairKeyResult.ConfirmationRequired
        }

        val hashedId = nfcManager.hashTagId(rawTagId)
        storage.setPairedNfcTagId(hashedId)
        vibrateFeedback(success = true)
        return PairKeyResult.Success
    }
    //key deletion
    suspend fun deleteKey() {
        storage.setPairedNfcTagId(null)
        vibrateFeedback(success = true)
    }
}
