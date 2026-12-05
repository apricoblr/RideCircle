package com.example.firebase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class PreparedMediaUpload(
    val mediaId: String,
    val mediaUri: String,
    val localFile: File,
    val mimeType: String,
    val dataUrl: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Int
)

object MediaStorageManager {
    private const val TAG = "MediaStorage"
    const val SCHEME_PREFIX = "rcmedia://"
    private const val MEDIA_DIR_NAME = "ridecircle_media"
    private const val MAX_LOCAL_EDGE_PX = 1280
    private const val MAX_CLOUD_EDGE_PX = 760
    private const val MAX_CLOUD_BYTES = 180_000

    private val _mediaCacheVersion = MutableStateFlow(0)
    val mediaCacheVersion: StateFlow<Int> = _mediaCacheVersion.asStateFlow()

    fun isManagedMediaUri(url: String): Boolean = url.startsWith(SCHEME_PREFIX)

    fun extractMediaId(url: String): String = url.removePrefix(SCHEME_PREFIX).trim()

    fun mediaDir(context: Context): File {
        val dir = File(context.applicationContext.filesDir, MEDIA_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun resolveLocalFile(context: Context, urlOrId: String): File? {
        val id = if (isManagedMediaUri(urlOrId)) extractMediaId(urlOrId) else urlOrId
        if (id.isBlank()) return null
        val file = File(mediaDir(context), "$id.jpg")
        return if (file.exists() && file.length() > 0L) file else null
    }

    suspend fun prepareAndSavePhoto(
        context: Context,
        sourceUri: Uri
    ): Result<PreparedMediaUpload> = withContext(Dispatchers.IO) {
        try {
            val appCtx = context.applicationContext
            val resolver = appCtx.contentResolver

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            } ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))

            val rawW = boundsOpts.outWidth.coerceAtLeast(1)
            val rawH = boundsOpts.outHeight.coerceAtLeast(1)
            var sampleSize = 1
            while ((rawW / sampleSize) > MAX_LOCAL_EDGE_PX * 2 || (rawH / sampleSize) > MAX_LOCAL_EDGE_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = resolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode image."))

            val localBitmap = scaleDown(decoded, MAX_LOCAL_EDGE_PX)
            if (localBitmap !== decoded) decoded.recycle()

            val mediaId = "m_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val localFile = File(mediaDir(appCtx), "$mediaId.jpg")
            FileOutputStream(localFile).use { out ->
                localBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }

            // Build compressed cloud backup payload safely under Firestore 1MB doc limit
            var cloudBitmap = scaleDown(localBitmap, MAX_CLOUD_EDGE_PX)
            var quality = 72
            var jpegBytes = compressToJpeg(cloudBitmap, quality)
            while (jpegBytes.size > MAX_CLOUD_BYTES && quality > 34) {
                quality -= 10
                jpegBytes = compressToJpeg(cloudBitmap, quality)
            }
            if (jpegBytes.size > MAX_CLOUD_BYTES) {
                val smaller = scaleDown(cloudBitmap, 520)
                if (smaller !== cloudBitmap && cloudBitmap !== localBitmap) cloudBitmap.recycle()
                cloudBitmap = smaller
                jpegBytes = compressToJpeg(cloudBitmap, 55)
            }

            val cloudW = cloudBitmap.width.coerceAtLeast(1)
            val cloudH = cloudBitmap.height.coerceAtLeast(1)
            if (cloudBitmap !== localBitmap) cloudBitmap.recycle()
            localBitmap.recycle()

            val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            val dataUrl = "data:image/jpeg;base64,$base64"

            _mediaCacheVersion.update { it + 1 }

            Result.success(
                PreparedMediaUpload(
                    mediaId = mediaId,
                    mediaUri = "$SCHEME_PREFIX$mediaId",
                    localFile = localFile,
                    mimeType = "image/jpeg",
                    dataUrl = dataUrl,
                    width = cloudW,
                    height = cloudH,
                    sizeBytes = jpegBytes.size
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to prepare media upload: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun restoreFromCloudBackup(
        context: Context,
        mediaId: String,
        dataUrl: String
    ): File? = withContext(Dispatchers.IO) {
        if (mediaId.isBlank() || dataUrl.isBlank()) return@withContext null
        val targetFile = File(mediaDir(context), "$mediaId.jpg")
        if (targetFile.exists() && targetFile.length() > 0L) return@withContext targetFile
        try {
            val base64Part = dataUrl.substringAfter("base64,", dataUrl)
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            if (bytes.isEmpty()) return@withContext null
            FileOutputStream(targetFile).use { out ->
                out.write(bytes)
            }
            _mediaCacheVersion.update { it + 1 }
            targetFile
        } catch (e: Exception) {
            Log.w(TAG, "Failed to restore cloud media $mediaId: ${e.message}")
            null
        }
    }

    fun clearLocalMediaCache(context: Context): Int {
        val dir = File(context.applicationContext.filesDir, MEDIA_DIR_NAME)
        if (!dir.exists()) return 0
        var deleted = 0
        dir.listFiles()?.forEach { file ->
            if (file.deleteRecursively()) deleted++
        }
        if (deleted > 0) {
            _mediaCacheVersion.update { it + 1 }
        }
        return deleted
    }

    private fun scaleDown(src: Bitmap, maxEdge: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = maxOf(w, h)
        if (longest <= maxEdge) return src
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }

    private fun compressToJpeg(bmp: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        return baos.toByteArray()
    }
}
