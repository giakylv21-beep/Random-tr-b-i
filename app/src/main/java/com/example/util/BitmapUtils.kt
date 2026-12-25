package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object BitmapUtils {
    private const val MAX_ANALYSIS_EDGE_PX = 1280
    private const val AVATAR_SIZE_PX = 256

    suspend fun loadAndNormalizeFromUri(context: Context, uri: Uri): Bitmap? =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver

            // 1. Read bounds only first
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return@withContext null

            val maxDim = max(bounds.outWidth, bounds.outHeight)
            if (maxDim <= 0) return@withContext null

            var sampleSize = 1
            while (maxDim / (sampleSize * 2) >= MAX_ANALYSIS_EDGE_PX) {
                sampleSize *= 2
            }

            // 2. Decode downsampled bitmap
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            // 3. Apply EXIF orientation
            val orientation = resolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            val rotated = rotateByExif(decoded, orientation)
            downscaleIfNeeded(rotated, MAX_ANALYSIS_EDGE_PX)
        }

    fun decodeCameraJpegWithExif(
        bytes: ByteArray,
        fallbackRotationDegrees: Int,
        mirrorHorizontal: Boolean
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        if (maxDim <= 0) return null

        var sampleSize = 1
        while (maxDim / (sampleSize * 2) >= MAX_ANALYSIS_EDGE_PX) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null

        val exifOrientation = runCatching {
            ExifInterface(java.io.ByteArrayInputStream(bytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_UNDEFINED
            )
        }.getOrDefault(ExifInterface.ORIENTATION_UNDEFINED)

        val rotationDegrees = when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            ExifInterface.ORIENTATION_NORMAL -> 0
            else -> fallbackRotationDegrees
        }

        return rotateAndMirror(decoded, rotationDegrees, mirrorHorizontal)
    }

    fun rotate90Clockwise(bitmap: Bitmap): Bitmap {
        val matrix = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun rotateAndMirror(bitmap: Bitmap, rotationDegrees: Int, mirrorHorizontal: Boolean): Bitmap {
        if (rotationDegrees == 0 && !mirrorHorizontal) return downscaleIfNeeded(bitmap, MAX_ANALYSIS_EDGE_PX)
        val matrix = Matrix().apply {
            if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
            if (mirrorHorizontal) postScale(-1f, 1f)
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) {
            bitmap.recycle()
        }
        return downscaleIfNeeded(transformed, MAX_ANALYSIS_EDGE_PX)
    }

    fun downscaleIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun rotateByExif(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    fun cropPersonPortrait(
        source: Bitmap,
        yMinNorm: Int,
        xMinNorm: Int,
        yMaxNorm: Int,
        xMaxNorm: Int,
        paddingRatio: Float = 0.14f
    ): Bitmap {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val rawLeft = (xMinNorm / 1000f) * w
        val rawTop = (yMinNorm / 1000f) * h
        val rawRight = (xMaxNorm / 1000f) * w
        val rawBottom = (yMaxNorm / 1000f) * h

        val padX = (rawRight - rawLeft) * paddingRatio
        val padY = (rawBottom - rawTop) * paddingRatio

        val left = (rawLeft - padX).roundToInt().coerceIn(0, source.width - 1)
        val top = (rawTop - padY).roundToInt().coerceIn(0, source.height - 1)
        val right = (rawRight + padX).roundToInt().coerceIn(left + 1, source.width)
        val bottom = (rawBottom + padY).roundToInt().coerceIn(top + 1, source.height)

        return Bitmap.createBitmap(source, left, top, right - left, bottom - top)
    }

    suspend fun saveAvatarToInternal(context: Context, avatar: Bitmap): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "avatars").apply { if (!exists()) mkdirs() }
                val file = File(dir, "pick_${System.currentTimeMillis()}_${avatar.hashCode()}.jpg")
                val scaled = downscaleIfNeeded(avatar, AVATAR_SIZE_PX)
                FileOutputStream(file).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                file.absolutePath
            }.getOrNull()
        }
}
