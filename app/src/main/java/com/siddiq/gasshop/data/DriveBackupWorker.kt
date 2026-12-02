package com.siddiq.gasshop.data

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.io.IOException

/** Uploads the backup to Google Drive in the background. */
class DriveBackupWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("drive_enabled", false)) return Result.success()
        return try {
            val token = DriveClient.token(applicationContext)
            if (token == null) {
                prefs.edit().putString("drive_error", "Please connect Google Drive again").apply()
                return Result.failure()
            }
            val db = Db(applicationContext)
            // Never overwrite an existing Drive backup with an empty database (e.g. a new phone before restoring).
            if (db.all().isEmpty() && DriveClient.findFileId(token) != null) return Result.success()
            DriveClient.upload(token, db.exportJson())
            prefs.edit().putLong("drive_last", System.currentTimeMillis()).remove("drive_error").apply()
            Result.success()
        } catch (e: IOException) {
            Result.retry()
        } catch (e: Exception) {
            prefs.edit().putString("drive_error", e.message ?: "Drive backup failed").apply()
            Result.failure()
        }
    }
}
