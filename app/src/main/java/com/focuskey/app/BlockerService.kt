// BlockerService.kt
package com.focuskey.app.blocker

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class BlockerService : AccessibilityService() {

    private val ignoredPackages = setOf(
        "com.android.systemui",
        "com.focuskey.app"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName in ignoredPackages) return

        if (BlockList.isBlocked(packageName)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onInterrupt() {
        // Required by the interface, nothing to clean up
    }
}