// BlockList.kt
package com.focuskey.app.blocker

import android.content.Context
import android.content.SharedPreferences

object BlockList {

    private const val PREFS = "focuskey_blocklist"
    private const val KEY = "blocked_packages"

    private var prefs: SharedPreferences? = null
    private val blockedPackages = mutableSetOf<String>()

    fun init(context: Context) {
        if (prefs != null) return
        prefs = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        blockedPackages.clear()
        blockedPackages.addAll(prefs!!.getStringSet(KEY, emptySet()) ?: emptySet())
    }

    fun block(packageName: String) {
        blockedPackages.add(packageName)
        save()
    }

    fun unblock(packageName: String) {
        if (BlockController.isActive) return
        blockedPackages.remove(packageName)
        save()
    }

    fun isBlocked(packageName: String): Boolean = packageName in blockedPackages

    fun all(): Set<String> = blockedPackages.toSet()

    fun clear() {
        blockedPackages.clear()
        save()
    }

    private fun save() {
        prefs?.edit()?.putStringSet(KEY, blockedPackages.toSet())?.apply()
    }
}
