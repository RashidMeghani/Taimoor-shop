package com.siddiq.gasshop.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Automatic backups, run after every data change:
 *  1. a file in the phone's Downloads/SiddiqGasBackup folder (Android 10+),
 *  2. an upload to Google Drive when the user connected it.
 */
object AutoBackup {
    private const val PREFS = "settings"
    private const val LOCAL_NAME = "siddiq-gas-backup.json"
    private const val LOCAL_DIR = "Download/SiddiqGasBackup/"
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null

    private val netConstraint = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Called whenever data changes. Waits a few seconds so a burst of edits makes one backup. */
    fun onChanged(ctx: Context, db: Db) {
        pending?.let { handler.removeCallbacks(it) }
        val r = Runnable { Thread { runNow(ctx, db) }.start() }
        pending = r
        handler.postDelayed(r, 3000)
    }

    fun runNow(ctx: Context, db: Db) {
        try {
            val saved = saveLocal(ctx, db.exportJson())
            if (saved) ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong("auto_local_last", System.currentTimeMillis()).apply()
        } catch (_: Exception) {
        }
        scheduleDriveUpload(ctx)
    }

    /** Writes (or overwrites) the backup file in Downloads/SiddiqGasBackup. Needs Android 10+. */
    fun saveLocal(ctx: Context, json: String): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        val resolver = ctx.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        var uri = resolver.query(
            collection, arrayOf(MediaStore.Downloads._ID),
            "${MediaStore.Downloads.DISPLAY_NAME}=? AND ${MediaStore.Downloads.RELATIVE_PATH}=?",
            arrayOf(LOCAL_NAME, LOCAL_DIR), null
        )?.use { c -> if (c.moveToFirst()) ContentUris.withAppendedId(collection, c.getLong(0)) else null }
        if (uri == null) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, LOCAL_NAME)
                put(MediaStore.Downloads.MIME_TYPE, "application/json")
                put(MediaStore.Downloads.RELATIVE_PATH, LOCAL_DIR)
            }
            uri = resolver.insert(collection, values)
        }
        if (uri == null) return false
        resolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray(Charsets.UTF_8)) } ?: return false
        return true
    }

    private fun driveEnabled(ctx: Context) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("drive_enabled", false)

    /** Uploads to Drive about 30 seconds from now (when online). A newer change replaces a waiting upload. */
    fun scheduleDriveUpload(ctx: Context) {
        if (!driveEnabled(ctx)) return
        val req = OneTimeWorkRequestBuilder<DriveBackupWorker>()
            .setConstraints(netConstraint)
            .setInitialDelay(30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("drive_backup_now", ExistingWorkPolicy.REPLACE, req)
    }

    fun enableDrive(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("drive_enabled", true).apply()
        val daily = PeriodicWorkRequestBuilder<DriveBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(netConstraint).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("drive_backup_daily", ExistingPeriodicWorkPolicy.KEEP, daily)
        scheduleDriveUpload(ctx)
    }

    fun disableDrive(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("drive_enabled", false).apply()
        WorkManager.getInstance(ctx).cancelUniqueWork("drive_backup_now")
        WorkManager.getInstance(ctx).cancelUniqueWork("drive_backup_daily")
    }
}
