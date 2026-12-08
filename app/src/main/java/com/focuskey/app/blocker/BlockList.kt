// BlockList.kt
package com.focuskey.app.blocker

object BlockList {

    val defaults = setOf(
        "com.android.chrome",
        "com.instagram.android",
        "com.google.android.youtube"
    )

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

    fun clear() = blockedPackages.clear()
}