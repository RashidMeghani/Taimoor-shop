package com.siddiq.gasshop.ui

import android.os.Build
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
    autoLocalLast: Long,
    driveEnabled: Boolean,
    driveLast: Long,
    driveError: String?,
    onConnectDrive: () -> Unit,
    onDisconnectDrive: () -> Unit,
    onRestoreDrive: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onImportConfirmed: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmImport by remember { mutableStateOf(false) }
    var confirmDrive by remember { mutableStateOf(false) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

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
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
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

            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            // ---- Backup section (bottom of the page) ----
            Text("Backup & restore", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("Entries on this phone: $entryCount", fontWeight = FontWeight.Medium, fontSize = 13.sp)

            Text("Automatic backup to phone", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            if (Build.VERSION.SDK_INT >= 29) {
                Text(
                    "Saved by itself after every change to Downloads/SiddiqGasBackup/siddiq-gas-backup.json. " +
                        "Last: " + (if (autoLocalLast > 0) formatDateTime(autoLocalLast) else "waiting for first change"),
                    color = muted, fontSize = 13.sp
                )
            } else {
                Text("Needs Android 10 or newer. Use \"Send backup\" below instead.", color = muted, fontSize = 13.sp)
            }

            Text("Automatic backup to Google Drive", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            if (driveEnabled) {
                Text(
                    "Connected. A backup is uploaded to your Google Drive after changes and once a day (needs internet). " +
                        "Last upload: " + (if (driveLast > 0) formatDateTime(driveLast) else "not yet"),
                    color = muted, fontSize = 13.sp
                )
                if (!driveError.isNullOrBlank()) Text("Problem: $driveError", color = Color(0xFFD32F2F), fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { confirmDrive = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Orange),
                        modifier = Modifier.weight(1f)
                    ) { Text("Restore from Drive") }
                    OutlinedButton(onClick = onDisconnectDrive, modifier = Modifier.weight(1f)) { Text("Disconnect") }
                }
            } else {
                Text(
                    "Connect once with your Google account. After that, backups upload automatically. " +
                        "On a new phone: connect, then tap Restore from Drive.",
                    color = muted, fontSize = 13.sp
                )
                Button(
                    onClick = onConnectDrive,
                    colors = ButtonDefaults.buttonColors(containerColor = Orange),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Connect Google Drive") }
            }

            Text("Manual backup", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            Text(
                "Last file backup: " + (if (lastBackup > 0) formatDateTime(lastBackup) else "never"),
                color = muted, fontSize = 13.sp
            )
            OutlinedButton(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Send backup (Drive, WhatsApp...)") }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f)) { Text("Save file") }
                OutlinedButton(onClick = { confirmImport = true }, modifier = Modifier.weight(1f)) { Text("Restore file") }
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
    if (confirmDrive) {
        AlertDialog(
            onDismissRequest = { confirmDrive = false },
            title = { Text("Restore from Google Drive?") },
            text = { Text("All entries currently on this phone will be replaced by the backup in your Google Drive.") },
            confirmButton = { TextButton(onClick = { confirmDrive = false; onRestoreDrive() }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { confirmDrive = false }) { Text("Cancel") } }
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
