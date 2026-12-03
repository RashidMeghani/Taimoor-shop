package com.siddiq.gasshop.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max
import kotlin.math.min

/** Photos of the manual bills, kept (shrunk) in the app's private storage. */
object BillImages {
    private const val MAX_SIDE = 1280
    private const val QUALITY = 75

    fun dir(ctx: Context): File = File(ctx.filesDir, "bills").apply { mkdirs() }
    fun file(ctx: Context, name: String): File = File(dir(ctx), name)

    fun delete(ctx: Context, name: String) {
        if (name.isNotBlank()) file(ctx, name).delete()
    }

    fun clearAll(ctx: Context) {
        dir(ctx).listFiles()?.forEach { it.delete() }
    }

    /** Removes photos no entry uses any more (only files older than a day, so a photo being added is safe). */
    fun cleanup(ctx: Context, keep: Set<String>) {
        val limit = System.currentTimeMillis() - 24L * 60 * 60 * 1000
        dir(ctx).listFiles()?.forEach { if (it.name !in keep && it.lastModified() < limit) it.delete() }
    }

    private fun newName() = "bill_${System.currentTimeMillis()}_${(1000..9999).random()}.jpg"

    fun saveFromUri(ctx: Context, uri: Uri): String? =
        try { save(ctx) { ctx.contentResolver.openInputStream(uri) } } catch (e: Exception) { null }

    fun saveFromFile(ctx: Context, f: File): String? =
        try { save(ctx) { f.inputStream() } } catch (e: Exception) { null }

    /** Decodes the picture, fixes its rotation, shrinks it and stores it as a JPEG. Returns the file name. */
    private fun save(ctx: Context, open: () -> InputStream?): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > MAX_SIDE * 2) sample *= 2
        var bmp = open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: return null
        val orientation = try {
            open()?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
        } catch (e: Exception) { null } ?: ExifInterface.ORIENTATION_NORMAL
        val rotate = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val scale = min(1f, MAX_SIDE.toFloat() / max(bmp.width, bmp.height))
        if (rotate != 0f || scale < 1f) {
            val m = Matrix().apply { postRotate(rotate); postScale(scale, scale) }
            bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        }
        val name = newName()
        FileOutputStream(file(ctx, name)).use { bmp.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        return name
    }

    /** Loads a photo, shrunk so its longest side is about [maxPx]. */
    fun load(ctx: Context, name: String, maxPx: Int): Bitmap? {
        val f = file(ctx, name)
        if (name.isBlank() || !f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    fun toBase64(ctx: Context, name: String): String? {
        val f = file(ctx, name)
        return if (name.isNotBlank() && f.exists()) Base64.encodeToString(f.readBytes(), Base64.NO_WRAP) else null
    }

    fun fromBase64(ctx: Context, data: String): String? = try {
        val name = newName()
        file(ctx, name).writeBytes(Base64.decode(data, Base64.NO_WRAP))
        name
    } catch (e: Exception) { null }
}
