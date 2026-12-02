package com.siddiq.gasshop.data

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.io.IOException

/** Uploads the entries to the user's Google Sheet in the background (retries when offline). */
class SheetBackupWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val url = prefs.getString("sheet_url", "") ?: ""
        if (url.isBlank()) return Result.success()
        return try {
            SheetSync.upload(applicationContext, url, Db(applicationContext))
            Result.success()
        } catch (e: IOException) {
            Result.retry()
        } catch (e: Exception) {
            prefs.edit().putString("sheet_error", e.message ?: "Upload failed").apply()
            Result.failure()
        }
    }
}
