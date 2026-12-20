package com.eyecare.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Safely persists gallery-picked and camera-captured medication images inside app-private storage
 * so image URIs stay valid across restarts and photo picker permission revocation.
 */
class ImageStorageManager(private val context: Context) {

    private val imagesDir: File
        get() = File(context.filesDir, "medication_images").apply { if (!exists()) mkdirs() }

    private val cameraCacheDir: File
        get() = File(context.cacheDir, "camera_captures").apply { if (!exists()) mkdirs() }

    fun createCameraCaptureUri(): Pair<Uri, File> {
        val file = File(cameraCacheDir, "capture_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    suspend fun persistImageFromUri(sourceUri: Uri, maxDimensionPx: Int = 1024): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val inputBounds = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null
                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                inputBounds.use { BitmapFactory.decodeStream(it, null, boundsOptions) }

                val sampleSize = calculateInSampleSize(
                    boundsOptions.outWidth,
                    boundsOptions.outHeight,
                    maxDimensionPx
                )

                val inputBitmap = context.contentResolver.openInputStream(sourceUri) ?: return@withContext null
                val decoded = inputBitmap.use {
                    BitmapFactory.decodeStream(
                        it,
                        null,
                        BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    )
                } ?: return@withContext null

                val rotationDegrees = readExifRotation(sourceUri)
                val oriented = rotateIfNeeded(decoded, rotationDegrees)
                val scaled = scaleDownIfNeeded(oriented, maxDimensionPx)

                val destFile = File(imagesDir, "med_${UUID.randomUUID()}.jpg")
                FileOutputStream(destFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }

                if (scaled !== oriented) scaled.recycle()
                if (oriented !== decoded) oriented.recycle()
                decoded.recycle()

                Uri.fromFile(destFile).toString()
            }.getOrNull()
        }

    fun deleteLocalImageIfOwned(imageUriString: String?) {
        if (imageUriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(imageUriString)
            if (uri.scheme == "file") {
                val path = uri.path ?: return
                val file = File(path)
                if (file.canonicalPath.startsWith(imagesDir.canonicalPath) && file.exists()) {
                    file.delete()
                }
            }
        }
    }

    fun clearAllImages() {
        runCatching {
            imagesDir.listFiles()?.forEach { it.delete() }
            cameraCacheDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun readExifRotation(uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (
                    exif.getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                ) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / largest.toFloat()
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var inSampleSize = 1
        while (maxOf(width / inSampleSize, height / inSampleSize) > maxDimension * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }
}
