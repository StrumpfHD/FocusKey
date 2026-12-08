// BlockController.kt
package com.focuskey.app.blocker

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object BlockController {

    var isActive by mutableStateOf(false)
        private set

    fun activate() {
        isActive = true
    }

    fun deactivate() {
        isActive = false
    }

    fun shouldBlock(packageName: String): Boolean {
        return isActive && BlockList.isBlocked(packageName)
    }

    fun reset() {
        isActive = false
        BlockList.clear()
    }
}
