package com.qabsi.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object CoverStorage {
    private const val MAX_DIM = 800

    fun saveCoverFromUri(context: Context, bookTitle: String, uri: Uri): String {
        val dir = File(context.filesDir, "book_covers").apply { mkdirs() }
        val safeName = "cover_${bookTitle.trim().hashCode().toUInt()}_${System.currentTimeMillis()}.jpg"
        val outFile = File(dir, safeName)

        // Decode bounds first to avoid OOM on large gallery photos
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }

        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > MAX_DIM * 2 ||
            boundsOpts.outHeight / sampleSize > MAX_DIM * 2
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Cannot decode image")

        val ratio = minOf(
            MAX_DIM.toFloat() / bitmap.width.coerceAtLeast(1),
            MAX_DIM.toFloat() / bitmap.height.coerceAtLeast(1),
            1f
        )
        val finalBitmap = if (ratio < 1f) {
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
            bitmap.recycle()
            scaled
        } else {
            bitmap
        }

        FileOutputStream(outFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        finalBitmap.recycle()

        return outFile.absolutePath
    }

    fun deleteCoverFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            File(path).takeIf { it.exists() }?.delete()
        } catch (_: Exception) {
        }
    }
}
