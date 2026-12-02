package com.transform.tracker.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import kotlin.math.max

/** Progress photos live in the app's private storage only — never in the gallery or backups. */
class PhotoStore(private val context: Context) {
    private val dir = File(context.filesDir, "photos").apply { mkdirs() }

    fun file(id: String) = File(dir, "$id.jpg")

    /** Copies, rotates upright and downsizes (long edge ≤ 1568 px) an image chosen by the user. */
    fun import(uri: Uri, id: String): Boolean = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1568) sample *= 2
        val raw = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return false
        val rotation = context.contentResolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        save(raw, rotation, id)
    }.getOrDefault(false)

    fun save(bitmap: Bitmap, rotation: Float, id: String): Boolean {
        var b = bitmap
        if (rotation != 0f) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(rotation) }, true)
        val long = max(b.width, b.height)
        if (long > 1568) {
            val s = 1568f / long
            b = Bitmap.createScaledBitmap(b, (b.width * s).toInt(), (b.height * s).toInt(), true)
        }
        file(id).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return true
    }

    fun bytes(id: String): ByteArray? = file(id).takeIf { it.exists() }?.readBytes()

    fun delete(id: String) { file(id).delete() }

    fun load(id: String, maxSize: Int): Bitmap? {
        val f = file(id)
        if (!f.exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var sample = 1
        while (max(o.outWidth, o.outHeight) / (sample * 2) >= maxSize) sample *= 2
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }
}
