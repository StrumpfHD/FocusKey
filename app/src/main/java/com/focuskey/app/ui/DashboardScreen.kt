package com.focuskey.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focuskey.app.blocker.BlockList
import com.focuskey.app.data.AppUsage
import com.focuskey.app.data.UsageRepository
import com.focuskey.app.data.hasUsageAccess
import com.focuskey.app.data.startOfToday
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class DashboardData(
    val blocked: List<AppUsage>,
    val mostUsed: List<AppUsage>
)

@Composable
fun DashboardScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var granted by remember { mutableStateOf(hasUsageAccess(context)) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf<DashboardData?>(null) } // null = loading

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = hasUsageAccess(context)
                refreshKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(granted, refreshKey) {
        if (granted) {
            data = withContext(Dispatchers.IO) {
                val repo = UsageRepository(context)
                val start = startOfToday()
                DashboardData(
                    blocked = repo.getUsageForPackages(BlockList.all(), start),
                    mostUsed = repo.getUsageSince(start)
                )
            }
        }
    }

    Box(modifier.fillMaxSize()) {
        when {
            !granted -> PermissionPrompt(
                onGrantClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            )
            data == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            else -> DashboardContent(data!!)
        }
    }
}

@Composable
private fun BoxScope.PermissionPrompt(onGrantClick: () -> Unit) {
    Column(
        Modifier.align(Alignment.Center).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Usage access needed", style = MaterialTheme.typography.titleMedium)
        Text("Allow FocusKey in the Usage Access settings to see how long you use each app.")
        Button(onClick = onGrantClick) { Text("Open settings") }
    }
}

@Composable
private fun DashboardContent(data: DashboardData) {
    val totalMs = data.mostUsed.sumOf { it.foregroundMs }
    val blockedMax = (data.blocked.maxOfOrNull { it.foregroundMs } ?: 1L).coerceAtLeast(1L)
    val usedMax = (data.mostUsed.maxOfOrNull { it.foregroundMs } ?: 1L).coerceAtLeast(1L)

    Column(Modifier.fillMaxSize().padding(16.dp)) {

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Screen time today", style = MaterialTheme.typography.labelLarge)
                Text(formatDuration(totalMs), style = MaterialTheme.typography.headlineLarge)
            }
        }

        Spacer(Modifier.height(16.dp))

        // --- Blocked apps: scrollable, capped height ---
        Text("Blocked apps", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        if (data.blocked.isEmpty()) {
            Text("No apps are blocked yet.", style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(data.blocked, key = { it.packageName }) { app ->
                    AppUsageRow(app, progress = app.foregroundMs.toFloat() / blockedMax)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider()
        Spacer(Modifier.height(16.dp))

        // --- Most used apps: fills the remaining space and scrolls ---
        Text("Most used apps", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        if (data.mostUsed.isEmpty()) {
            Text("No app usage recorded yet today.", style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(data.mostUsed, key = { it.packageName }) { app ->
                    AppUsageRow(app, progress = app.foregroundMs.toFloat() / usedMax)
                }
            }
        }
    }
}

@Composable
private fun AppUsageRow(app: AppUsage, progress: Float) {
    val icon = remember(app.packageName) { app.icon?.toBitmap()?.asImageBitmap() }

    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Image(icon, contentDescription = null, modifier = Modifier.size(40.dp))
        } else {
            Spacer(Modifier.size(40.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(app.label, style = MaterialTheme.typography.bodyLarge)
                Text(formatDuration(app.foregroundMs), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalMin = ms / 60_000
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        totalMin > 0 -> "${m}m"
        else -> "<1m"
    }
}