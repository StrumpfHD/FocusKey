// BlockList.kt
package com.focuskey.app.blocker

object BlockList {

    private val blockedPackages = mutableSetOf<String>()

    fun block(packageName: String) {
        blockedPackages.add(packageName)
    }

    fun unblock(packageName: String) {
        blockedPackages.remove(packageName)
    }

    fun isBlocked(packageName: String): Boolean {
        return packageName in blockedPackages
    }

    fun all(): Set<String> = blockedPackages.toSet()
}