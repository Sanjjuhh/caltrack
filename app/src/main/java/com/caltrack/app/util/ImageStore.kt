package com.caltrack.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

object ImageStore {
    fun createCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File(dir, "capture_${UUID.randomUUID()}.jpg")
        file.createNewFile()
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun persistJpeg(context: Context, source: Uri): Pair<String, ByteArray> {
        val bytes = readCompressedJpeg(context, source)
        val dir = File(context.filesDir, "meals").apply { mkdirs() }
        val file = File(dir, "meal_${UUID.randomUUID()}.jpg")
        file.writeBytes(bytes)
        return file.toURI().toString() to bytes
    }

    private fun readCompressedJpeg(context: Context, source: Uri): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(source)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: error("Could not read image")

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            error("Could not read image")
        }

        val targetEdge = MAX_IMAGE_EDGE
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, targetEdge)
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = context.contentResolver.openInputStream(source)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: error("Could not read image")

        val scaled = scale(decoded, targetEdge)
        return try {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            out.toByteArray()
        } finally {
            if (scaled !== decoded) decoded.recycle()
            scaled.recycle()
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var sample = 1
        val longest = maxOf(width, height)
        while (longest / (sample * 2) >= maxEdge) {
            sample *= 2
        }
        return sample
    }

    private fun scale(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private const val MAX_IMAGE_EDGE = 768
    private const val JPEG_QUALITY = 75
}
