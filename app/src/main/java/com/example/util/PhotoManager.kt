package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.model.Rental
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object PhotoManager {
    private const val TAG = "PhotoManager"
    private const val MAX_DIMENSION = 480
    private const val JPEG_QUALITY = 75

    fun getPhotosDirectory(context: Context): File {
        val dir = File(context.filesDir, "rental_photos")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    suspend fun saveBitmap(context: Context, originalBitmap: Bitmap): Pair<String, String> = withContext(Dispatchers.IO) {
        val scaled = scaleDownBitmap(originalBitmap, MAX_DIMENSION)
        val filename = "photo_${UUID.randomUUID()}.jpg"
        val file = File(getPhotosDirectory(context), filename)

        val outputStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, outputStream)
        val bytes = outputStream.toByteArray()

        FileOutputStream(file).use { fos ->
            fos.write(bytes)
        }

        val base64String = Base64.encodeToString(bytes, Base64.NO_WRAP)
        Pair(file.absolutePath, base64String)
    }

    suspend fun saveFromUri(context: Context, uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()
            if (originalBitmap != null) {
                saveBitmap(context, originalBitmap)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load bitmap from uri", e)
            null
        }
    }

    suspend fun saveBase64ToFile(context: Context, base64: String): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val filename = "photo_remote_${UUID.randomUUID()}.jpg"
            val file = File(getPhotosDirectory(context), filename)
            FileOutputStream(file).use { fos ->
                fos.write(bytes)
            }
            file.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode base64 photo", e)
            null
        }
    }

    fun deletePhoto(filePath: String?): Boolean {
        if (filePath.isNullOrBlank()) return false
        return try {
            val file = File(filePath)
            if (file.exists()) {
                val deleted = file.delete()
                Log.d(TAG, "Deleted photo file: $filePath, success: $deleted")
                deleted
            } else {
                true
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting photo: $filePath", e)
            false
        }
    }

    fun isRetentionExpired(rental: Rental, retentionMinutes: Int, currentTime: Long = System.currentTimeMillis()): Boolean {
        if (rental.status != "RETURNED") return false
        val returnedTime = rental.returnedAt ?: return false
        val retentionMillis = retentionMinutes * 60_000L
        return (currentTime - returnedTime) >= retentionMillis
    }

    private fun scaleDownBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap

        val ratio = width.toFloat() / height.toFloat()
        val targetWidth: Int
        val targetHeight: Int
        if (width > height) {
            targetWidth = maxDim
            targetHeight = (maxDim / ratio).toInt()
        } else {
            targetHeight = maxDim
            targetWidth = (maxDim * ratio).toInt()
        }

        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
