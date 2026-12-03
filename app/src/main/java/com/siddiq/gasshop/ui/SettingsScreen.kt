package com.siddiq.gasshop.ui

import android.os.Build
import android.widget.Toast
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import com.siddiq.gasshop.data.SheetSync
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
    sheetUrl: String,
    sheetLast: Long,
    sheetError: String?,
    onSaveSheetUrl: (String) -> Unit,
    onSyncSheet: () -> Unit,
    onRestoreSheet: () -> Unit,
    onDisconnectSheet: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onImportConfirmed: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmImport by remember { mutableStateOf(false) }
    var confirmSheet by remember { mutableStateOf(false) }
    var showSetup by remember { mutableStateOf(false) }
    var urlText by remember { mutableStateOf("") }
    var linkText by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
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
                    "Saved by itself after every change to Downloads/SiddiqGasBackup/siddiq-gas-backup.json (includes bill photos). " +
                        "Last: " + (if (autoLocalLast > 0) formatDateTime(autoLocalLast) else "waiting for first change"),
                    color = muted, fontSize = 13.sp
                )
            } else {
                Text("Needs Android 10 or newer. Use \"Send backup\" below instead.", color = muted, fontSize = 13.sp)
            }

            Text("Automatic backup to Google Sheet", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            if (sheetUrl.isNotBlank()) {
                Text(
                    "Connected. Your entries are copied to your Google Sheet after every change (needs internet), " +
                        "and you can read them there (bill photos stay on the phone and in the backup file). Last upload: " + (if (sheetLast > 0) formatDateTime(sheetLast) else "not yet"),
                    color = muted, fontSize = 13.sp
                )
                if (!sheetError.isNullOrBlank()) Text("Problem: $sheetError", color = Color(0xFFD32F2F), fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onSyncSheet,
                        colors = ButtonDefaults.buttonColors(containerColor = Orange),
                        modifier = Modifier.weight(1f)
                    ) { Text("Sync now") }
                    OutlinedButton(onClick = { confirmSheet = true }, modifier = Modifier.weight(1f)) { Text("Restore") }
                }
                OutlinedButton(onClick = onDisconnectSheet, modifier = Modifier.fillMaxWidth()) { Text("Disconnect Google Sheet") }
            } else {
                Text(
                    "Every entry is copied to a Google Sheet of yours, and you can read your records there too. Bill photos are not copied to the Sheet. " +
                        "One-time setup, about 3 minutes, no API key needed. " +
                        "On a new phone: connect the same Sheet, then tap Restore.",
                    color = muted, fontSize = 13.sp
                )
                Button(
                    onClick = { showSetup = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Orange),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Set up Google Sheet") }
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
    if (confirmSheet) {
        AlertDialog(
            onDismissRequest = { confirmSheet = false },
            title = { Text("Restore from Google Sheet?") },
            text = { Text("All entries currently on this phone will be replaced by the backup saved in your Google Sheet.") },
            confirmButton = { TextButton(onClick = { confirmSheet = false; onRestoreSheet() }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { confirmSheet = false }) { Text("Cancel") } }
        )
    }
    if (showSetup) {
        AlertDialog(
            onDismissRequest = { showSetup = false },
            title = { Text("Set up Google Sheet") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. Open your Google Sheet and copy its link (address bar or Share > Copy link), then paste it in the first box.\n" +
                            "2. Tap Copy script.\n" +
                            "3. In Chrome tap the 3-dot menu, tick Desktop site, open script.google.com and tap New project. " +
                            "(On a computer you can use Sheet > Extensions > Apps Script instead.)\n" +
                            "4. Delete the code there, paste the script and Save.\n" +
                            "5. Tap Deploy > New deployment > Web app. Execute as: Me. Who has access: Anyone. " +
                            "Deploy, then Allow (if Google says unverified: Advanced > Go to project).\n" +
                            "6. Copy the Web app URL and paste it in the second box.",
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = linkText, onValueChange = { linkText = it },
                        label = { Text("Your Google Sheet link") }, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(SheetSync.script(linkText)))
                            Toast.makeText(context, "Script copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Copy script") }
                    OutlinedTextField(
                        value = urlText, onValueChange = { urlText = it },
                        label = { Text("Web app URL") }, modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSetup = false; onSaveSheetUrl(urlText) }) { Text("Connect") }
            },
            dismissButton = { TextButton(onClick = { showSetup = false }) { Text("Cancel") } }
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
