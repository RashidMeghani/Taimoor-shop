package com.siddiq.gasshop.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
    searchByMobile: Boolean,
    onSearchByMobile: (Boolean) -> Unit,
    entryCount: Int,
    lastBackup: Long,
    onExport: () -> Unit,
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
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Search on home screen by", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Row(
                Modifier.fillMaxWidth().clickable { onSearchByMobile(false) },
                verticalAlignment = Alignment.CenterVertically
            ) { RadioButton(selected = !searchByMobile, onClick = null); Text("  Customer name") }
            Row(
                Modifier.fillMaxWidth().clickable { onSearchByMobile(true) },
                verticalAlignment = Alignment.CenterVertically
            ) { RadioButton(selected = searchByMobile, onClick = null); Text("  Mobile number") }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            Text("Backup & restore", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                "Your data is stored only on this phone. Save a backup file regularly, " +
                    "and keep a copy somewhere safe (Google Drive, WhatsApp to yourself, USB). " +
                    "On a new phone, install the app and tap Restore.",
                color = Color(0xFF455A64)
            )
            Text(
                "Entries on this phone: $entryCount\nLast backup: " +
                    (if (lastBackup > 0) formatDateTime(lastBackup) else "never"),
                fontWeight = FontWeight.Medium
            )
            Button(
                onClick = onExport,
                colors = ButtonDefaults.buttonColors(containerColor = Orange),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save backup file", modifier = Modifier.padding(vertical = 6.dp)) }
            OutlinedButton(onClick = { confirmImport = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Restore from backup file", modifier = Modifier.padding(vertical = 6.dp))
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
