package com.siddiq.gasshop

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.Identity
import com.siddiq.gasshop.data.AutoBackup
import com.siddiq.gasshop.data.DriveClient
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.siddiq.gasshop.ui.LocalDark
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.siddiq.gasshop.data.Db
import com.siddiq.gasshop.data.Entry
import com.siddiq.gasshop.data.OutRecord
import com.siddiq.gasshop.data.Payment
import android.app.backup.BackupManager
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import com.siddiq.gasshop.ui.DetailScreen
import com.siddiq.gasshop.ui.FormScreen
import com.siddiq.gasshop.ui.HomeScreen
import com.siddiq.gasshop.ui.OutScreen
import com.siddiq.gasshop.ui.SettingsScreen
import com.siddiq.gasshop.ui.SplashScreen
import com.siddiq.gasshop.ui.formatFileDate

private val LightScheme = lightColorScheme(primary = Color(0xFFEF6C00))
private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFF8F00), onPrimary = Color.White,
    background = Color(0xFF10151A), onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF1A2128), onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF2A333B), onSurfaceVariant = Color(0xFFB0BEC5),
    secondaryContainer = Color(0xFF5A3A12), onSecondaryContainer = Color(0xFFFFE0B2),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs = remember { getSharedPreferences("settings", Context.MODE_PRIVATE) }
            var themeMode by remember { mutableStateOf(prefs.getInt("theme_mode", 0)) } // 0 phone, 1 light, 2 dark
            val dark = when (themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme) {
                CompositionLocalProvider(LocalDark provides dark) {
                    App(themeMode) {
                        themeMode = it
                        prefs.edit().putInt("theme_mode", it).apply()
                    }
                }
            }
        }
    }
}

private const val SCREEN_SPLASH = "splash"
private const val SCREEN_HOME = "home"
private const val SCREEN_FORM = "form"
private const val SCREEN_DETAIL = "detail"
private const val SCREEN_SETTINGS = "settings"
private const val SCREEN_OUT = "out"

@Composable
fun App(themeMode: Int, onThemeMode: (Int) -> Unit) {
    val context = LocalContext.current
    val db = remember { Db(context) }
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }

    var entries by remember { mutableStateOf(db.all()) }
    fun reload() { entries = db.all() }

    var screen by rememberSaveable { mutableStateOf(SCREEN_SPLASH) }
    var selectedId by rememberSaveable { mutableStateOf(0L) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var searchByMobile by remember { mutableStateOf(prefs.getBoolean("search_mobile", false)) }
    var lastBackup by remember { mutableStateOf(prefs.getLong("last_backup", 0L)) }
    var driveEnabled by remember { mutableStateOf(prefs.getBoolean("drive_enabled", false)) }

    val selected: Entry? = entries.firstOrNull { it.id == selectedId }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(db.exportJson().toByteArray(Charsets.UTF_8)) }
                lastBackup = System.currentTimeMillis()
                prefs.edit().putLong("last_backup", lastBackup).apply()
                Toast.makeText(context, "Backup saved", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Backup failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: throw IllegalStateException("Cannot read file")
                val n = db.importJson(text)
                reload()
                Toast.makeText(context, "Restored $n entries", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Restore failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    fun shareBackup() {
        try {
            val dir = File(context.cacheDir, "backups").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "siddiq-gas-backup-${formatFileDate(System.currentTimeMillis())}.json")
            file.writeText(db.exportJson())
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, "Send backup to Google Drive"))
        } catch (e: Exception) {
            Toast.makeText(context, "Could not share backup: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_LONG).show()

    val driveAuthLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            AutoBackup.enableDrive(context)
            driveEnabled = true
            toast("Google Drive connected. Your first backup will upload shortly.")
        } else {
            toast("Google Drive was not connected")
        }
    }

    fun connectDrive() {
        Identity.getAuthorizationClient(context).authorize(DriveClient.authRequest())
            .addOnSuccessListener { res ->
                val pi = res.pendingIntent
                if (res.hasResolution() && pi != null) {
                    driveAuthLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                } else {
                    AutoBackup.enableDrive(context)
                    driveEnabled = true
                    toast("Google Drive connected. Your first backup will upload shortly.")
                }
            }
            .addOnFailureListener { e -> toast("Could not connect Google Drive: ${e.message}") }
    }

    fun restoreFromDrive() {
        toast("Restoring from Google Drive...")
        Thread {
            val main = Handler(Looper.getMainLooper())
            try {
                val token = DriveClient.token(context) ?: throw IllegalStateException("Connect Google Drive first")
                val text = DriveClient.download(token) ?: throw IllegalStateException("No backup found in your Google Drive")
                val n = db.importJson(text)
                main.post { reload(); toast("Restored $n entries from Google Drive") }
            } catch (e: Exception) {
                main.post { toast("Restore failed: ${e.message}") }
            }
        }.start()
    }

    BackHandler(enabled = screen != SCREEN_HOME && screen != SCREEN_SPLASH) {
        screen = when (screen) {
            SCREEN_FORM -> if (editing && selected != null) SCREEN_DETAIL else SCREEN_HOME
            SCREEN_OUT -> SCREEN_DETAIL
            else -> SCREEN_HOME
        }
    }

    when (screen) {
        SCREEN_SPLASH -> SplashScreen { screen = SCREEN_HOME }

        SCREEN_HOME -> HomeScreen(
            entries = entries,
            searchByMobile = searchByMobile,
            onAdd = { editing = false; screen = SCREEN_FORM },
            onOpen = { selectedId = it.id; screen = SCREEN_DETAIL },
            onSettings = { screen = SCREEN_SETTINGS },
        )

        SCREEN_FORM -> FormScreen(
            initial = if (editing) selected else null,
            onSave = { e ->
                if (editing && e.id != 0L) {
                    db.update(e)
                    screen = SCREEN_DETAIL
                } else {
                    db.insert(e)
                    screen = SCREEN_HOME
                }
                reload()
            },
            onBack = { screen = if (editing && selected != null) SCREEN_DETAIL else SCREEN_HOME },
        )

        SCREEN_DETAIL -> {
            if (selected == null) {
                screen = SCREEN_HOME
            } else {
                DetailScreen(
                    entry = selected,
                    onBack = { screen = SCREEN_HOME },
                    onEdit = { editing = true; screen = SCREEN_FORM },
                    onInventoryOut = { screen = SCREEN_OUT },
                    onUndoOut = { idx ->
                        db.update(selected.copy(items = selected.items.mapIndexed { i, it -> if (i == idx) it.copy(outs = it.outs.dropLast(1)) else it }))
                        reload()
                    },
                    onDelete = { db.delete(selected.id); reload(); screen = SCREEN_HOME },
                    onAddPayment = { amount ->
                        db.update(selected.copy(payments = selected.payments + Payment(amount, System.currentTimeMillis())))
                        reload()
                    },
                )
            }
        }

        SCREEN_OUT -> {
            if (selected == null) {
                screen = SCREEN_HOME
            } else {
                OutScreen(
                    entry = selected,
                    onConfirm = { qtys, outAt, paid ->
                        db.update(
                            selected.copy(
                                payments = if (paid > 0) selected.payments + Payment(paid, outAt) else selected.payments,
                                items = selected.items.mapIndexed { i, it ->
                                    val q = qtys.getOrElse(i) { 0 }
                                    if (q > 0) it.copy(outs = it.outs + OutRecord(q.coerceAtMost(it.remaining), outAt)) else it
                                }
                            )
                        )
                        reload()
                        screen = SCREEN_DETAIL
                    },
                    onBack = { screen = SCREEN_DETAIL },
                )
            }
        }

        SCREEN_SETTINGS -> SettingsScreen(
            themeMode = themeMode,
            onThemeMode = onThemeMode,
            searchByMobile = searchByMobile,
            onSearchByMobile = {
                searchByMobile = it
                prefs.edit().putBoolean("search_mobile", it).apply()
            },
            entryCount = entries.size,
            lastBackup = lastBackup,
            onShare = { shareBackup() },
            autoLocalLast = prefs.getLong("auto_local_last", 0L),
            driveEnabled = driveEnabled,
            driveLast = prefs.getLong("drive_last", 0L),
            driveError = prefs.getString("drive_error", null),
            onConnectDrive = { connectDrive() },
            onDisconnectDrive = { AutoBackup.disableDrive(context); driveEnabled = false },
            onRestoreDrive = { restoreFromDrive() },
            onExport = { exportLauncher.launch("siddiq-gas-backup-${formatFileDate(System.currentTimeMillis())}.json") },
            onImportConfirmed = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) },
            onBack = { screen = SCREEN_HOME },
        )
    }
}
