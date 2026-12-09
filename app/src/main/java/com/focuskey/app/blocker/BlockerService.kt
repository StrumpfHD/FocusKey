// BlockerService.kt
package com.focuskey.app.blocker

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.content.Intent
import com.focuskey.app.MainActivity

class BlockerService : AccessibilityService() {

    private val ignoredPackages = setOf(
        "com.android.systemui",
        "com.focuskey.app"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName in ignoredPackages) return

        if (BlockController.shouldBlock(packageName)) {
            openFocusKey()
        }
    }

    override fun onInterrupt() {
        // Required by the interface, nothing to clean up
    }

    private fun openFocusKey() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        startActivity(intent)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        BlockList.init(applicationContext)
    }
}