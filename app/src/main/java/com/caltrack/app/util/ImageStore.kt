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
        val original = context.contentResolver.openInputStream(source).use { stream ->
            BitmapFactory.decodeStream(stream)
                ?: error("Could not read image")
        }
        val scaled = scale(original, 1280)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return out.toByteArray()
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
}
