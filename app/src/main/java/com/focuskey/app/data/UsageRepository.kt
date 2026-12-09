package com.focuskey.app.data

import android.os.Build
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Process
import java.util.Calendar

data class AppUsage(
    val packageName: String,
    val label: String,
    val icon: Drawable?,
    val foregroundMs: Long
)

fun hasUsageAccess(context: Context): Boolean{
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
    } else {
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
    }
    return mode == AppOpsManager.MODE_ALLOWED
}

fun startOfToday(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

class UsageRepository(private val context: Context) {
    private val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val pm = context.packageManager

    private fun computeTotals(startMs: Long, endMs: Long): Map<String, Long> {
        val events = usm.queryEvents(startMs, endMs)
        val event = UsageEvents.Event()
        val lastResumed = mutableMapOf<String, Long>()
        val totals = mutableMapOf<String, Long>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> lastResumed[pkg] = event.timeStamp
                UsageEvents.Event.ACTIVITY_PAUSED -> lastResumed.remove(pkg)?.let { start ->
                    totals[pkg] = (totals[pkg] ?: 0L) + (event.timeStamp - start)
                }
            }
        }
        lastResumed.forEach { (pkg, start) ->
            totals[pkg] = (totals[pkg] ?: 0L) + (endMs - start)
        }
        return totals
    }

    private fun toAppUsage(pkg: String, ms: Long): AppUsage? = try {
        val info = pm.getApplicationInfo(pkg, 0)
        AppUsage(pkg, pm.getApplicationLabel(info).toString(), pm.getApplicationIcon(info), ms)
    } catch (e: PackageManager.NameNotFoundException) {
        null // app was uninstalled
    }

    // All apps used in the window (what you had before)
    fun getUsageSince(startMs: Long, endMs: Long = System.currentTimeMillis()): List<AppUsage> =
        computeTotals(startMs, endMs)
            .filter { it.value > 0 && it.key != context.packageName }
            .mapNotNull { (pkg, ms) ->
                if (pm.getLaunchIntentForPackage(pkg) == null) null else toAppUsage(pkg, ms)
            }
            .sortedByDescending { it.foregroundMs }

    // Only the given packages, including ones with zero usage
    fun getUsageForPackages(
        packages: Set<String>,
        startMs: Long,
        endMs: Long = System.currentTimeMillis()
    ): List<AppUsage> {
        val totals = computeTotals(startMs, endMs)
        return packages
            .mapNotNull { pkg -> toAppUsage(pkg, totals[pkg] ?: 0L) }
            .sortedByDescending { it.foregroundMs }
    }
}