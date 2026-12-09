// BlockController.kt
package com.focuskey.app.blocker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.*

enum class LockType {
    NFC,
    TIMER
}

object BlockController {

    var isActive by mutableStateOf(false)
        private set

    var currentLockType by mutableStateOf<LockType?>(null)
        private set

    var lockEndTime by mutableLongStateOf(0L)
        private set

    var remainingTimeMillis by mutableLongStateOf(0L)
        private set

    private var countdownJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    /**
     * Activates permanent NFC card lock (only unlocked via NFC scan).
     */
    fun activateNfc() {
        stopTimerJob()
        currentLockType = LockType.NFC
        lockEndTime = 0L
        remainingTimeMillis = 0L
        isActive = true
    }

    /**
     * Activates timer-based lock for a specified duration in minutes.
     */
    fun activateTimer(durationMinutes: Int) {
        val durationMillis = durationMinutes * 60 * 1000L
        activateTimerMillis(durationMillis)
    }

    /**
     * Starts the timer for a specific duration in milliseconds.
     */
    fun activateTimerMillis(durationMillis: Long) {
        stopTimerJob()
        currentLockType = LockType.TIMER
        val end = System.currentTimeMillis() + durationMillis
        lockEndTime = end
        remainingTimeMillis = durationMillis
        isActive = true

        countdownJob = scope.launch {
            while (isActive && System.currentTimeMillis() < lockEndTime) {
                remainingTimeMillis = (lockEndTime - System.currentTimeMillis()).coerceAtLeast(0L)
                delay(1000L)
            }
            if (isActive && System.currentTimeMillis() >= lockEndTime) {
                deactivate()
            }
        }
    }

    /**
     * Deactivates the block mode (whether it was timer or NFC).
     */
    fun deactivate() {
        stopTimerJob()
        isActive = false
        currentLockType = null
        lockEndTime = 0L
        remainingTimeMillis = 0L
    }

    private fun stopTimerJob() {
        countdownJob?.cancel()
        countdownJob = null
    }

    /**
     * Checks if a package should be blocked.
     * Automatically deactivates the lock if the timer has expired.
     */
    fun shouldBlock(packageName: String): Boolean {
        if (!isActive) return false

        // Check if timer has expired
        if (currentLockType == LockType.TIMER && lockEndTime > 0L && System.currentTimeMillis() >= lockEndTime) {
            deactivate()
            return false
        }

        return BlockList.isBlocked(packageName)
    }

    fun reset() {
        deactivate()
        BlockList.clear()
    }
}
