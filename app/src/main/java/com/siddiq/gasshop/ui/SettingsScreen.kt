package com.siddiq.gasshop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: Int,
    onThemeMode: (Int) -> Unit,
    searchByMobile: Boolean,
    onSearchByMobile: (Boolean) -> Unit,
    entryCount: Int,
    lastBackup: Long,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onGoogleBackup: () -> Unit,
    onImportConfirmed: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmImport by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Navy, titleContentColor = Color.White, navigationIconContentColor = Color.White
                )
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            // Settings options (scroll if the screen is small)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Search on home screen by", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Choice("Customer name", !searchByMobile) { onSearchByMobile(false) }
                Choice("Mobile number", searchByMobile) { onSearchByMobile(true) }

                HorizontalDivider(Modifier.padding(vertical = 12.dp))

                Text("App theme", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Choice("Light", themeMode == 1) { onThemeMode(1) }
                Choice("Dark", themeMode == 2) { onThemeMode(2) }
                Choice("Same as phone", themeMode == 0) { onThemeMode(0) }
            }

            // Backup section stays at the bottom of the page
            HorizontalDivider()
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Backup & restore", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Google account backup is on: Android saves this app's data to your Google account " +
                        "automatically (needs phone Settings > Google > Backup turned on). " +
                        "For a sure copy, also send a backup file to Google Drive.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                )
                Text(
                    "Entries on this phone: $entryCount   |   Last file backup: " +
                        (if (lastBackup > 0) formatDateTime(lastBackup) else "never"),
                    fontWeight = FontWeight.Medium, fontSize = 13.sp
                )
                Button(
                    onClick = onShare,
                    colors = ButtonDefaults.buttonColors(containerColor = Orange),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Send backup to Google Drive") }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Save file") }
                    OutlinedButton(onClick = { confirmImport = true }, modifier = Modifier.weight(1f)) { Text("Restore") }
                }
                TextButton(onClick = onGoogleBackup, modifier = Modifier.fillMaxWidth()) { Text("Back up to Google account now") }
            }
        }
    }

    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text("Restore backup?") },
            text = { Text("All entries currently on this phone will be replaced by the entries in the backup file.") },
            confirmButton = { TextButton(onClick = { confirmImport = false; onImportConfirmed() }) { Text("Choose file") } },
            dismissButton = { TextButton(onClick = { confirmImport = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Text("  $label", modifier = Modifier.padding(vertical = 6.dp))
    }
}
