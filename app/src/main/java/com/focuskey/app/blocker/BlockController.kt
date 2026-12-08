// BlockController.kt
package com.focuskey.app.blocker

object BlockController {

    var isActive: Boolean = false
        private set

    fun activate(packages: Set<String> = BlockList.defaults) {
        packages.forEach { BlockList.block(it) }
        isActive = true
    }

    fun deactivate() {
        isActive = false
        BlockList.clear()
    }

    fun shouldBlock(packageName: String): Boolean {
        return isActive && BlockList.isBlocked(packageName)
    }

    fun reset() {
        isActive = false
        BlockList.clear()
    }
}
