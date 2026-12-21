package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

object LogoStorageHelper {

    private const val LOGO_DIR_NAME = "institution_logos"
    private const val MAX_DIM_PX = 512

    suspend fun saveLogoFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val baseDir = File(context.filesDir, LOGO_DIR_NAME).apply { mkdirs() }
            val resolver = context.contentResolver

            // 1. Read bounds first to avoid decoding huge multi-megapixel images into RAM
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid image"))
            }

            val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxSide / (sampleSize * 2) >= MAX_DIM_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalStateException("Could not decode image"))

            // 2. Scale cleanly to fit within MAX_DIM_PX preserving aspect ratio
            val scale = minOf(
                MAX_DIM_PX.toFloat() / rawBitmap.width.toFloat(),
                MAX_DIM_PX.toFloat() / rawBitmap.height.toFloat(),
                1f
            )
            val targetW = max(1, (rawBitmap.width * scale).toInt())
            val targetH = max(1, (rawBitmap.height * scale).toInt())
            val finalBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            // 3. Save strictly inside app's internal filesDir/institution_logos
            val outFile = File(baseDir, "logo_${UUID.randomUUID()}.png")
            val canonicalBase = baseDir.canonicalPath + File.separator
            if (!outFile.canonicalPath.startsWith(canonicalBase)) {
                finalBitmap.recycle()
                return@withContext Result.failure(SecurityException("Invalid logo file path"))
            }

            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.PNG, 92, fos)
            }
            finalBitmap.recycle()
            Result.success(outFile.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun loadBitmapIfExists(logoPath: String): Bitmap? {
        if (logoPath.isBlank()) return null
        return try {
            val file = File(logoPath)
            if (file.exists() && file.isFile && file.canRead()) {
                BitmapFactory.decodeFile(file.absolutePath)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
