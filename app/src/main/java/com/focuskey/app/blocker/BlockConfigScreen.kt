// BlockConfigScreen.kt
package com.focuskey.app.blocker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun BlockConfigScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val apps = remember { AppCatalog.launchableApps(context) }
    var blocked by remember { mutableStateOf(BlockList.all()) }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        items(apps, key = { it.packageName }) { app ->
            val checked = app.packageName in blocked

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (checked) BlockList.unblock(app.packageName)
                        else BlockList.block(app.packageName)
                        blocked = BlockList.all()
                    }
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Text(
                    text = app.label,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}