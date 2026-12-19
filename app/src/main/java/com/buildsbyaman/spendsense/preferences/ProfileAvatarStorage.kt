package com.buildsbyaman.spendsense.preferences

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.scale
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import java.util.Base64
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val AVATAR_MAX_DIMENSION = 512

internal suspend fun saveProfileAvatar(
    context: Context,
    uri: Uri,
): String = withContext(Dispatchers.IO) {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val width = info.size.width
        val height = info.size.height
        val maxSide = maxOf(width, height)
        val targetLongestSide = AVATAR_MAX_DIMENSION * 2
        if (maxSide > targetLongestSide) {
            val scale = targetLongestSide.toFloat() / maxSide.toFloat()
            val targetWidth = (width * scale).roundToInt().coerceAtLeast(1)
            val targetHeight = (height * scale).roundToInt().coerceAtLeast(1)
            decoder.setTargetSize(targetWidth, targetHeight)
        }
    }

    val square = cropToSquare(decoded)
    val scaled = if (square.width > AVATAR_MAX_DIMENSION) {
        square.scale(AVATAR_MAX_DIMENSION, AVATAR_MAX_DIMENSION).also {
            if (it !== square) square.recycle()
        }
    } else {
        square
    }

    val newFileName = "profile_avatar_${UUID.randomUUID()}.jpg"
    val outFile = File(context.filesDir, newFileName)
    try {
        FileOutputStream(outFile).use { stream ->
            check(scaled.compress(Bitmap.CompressFormat.JPEG, 92, stream)) {
                "Failed to save image."
            }
            stream.fd.sync()
        }
    } catch (error: Throwable) {
        outFile.delete()
        throw error
    } finally {
        if (scaled !== decoded) {
            scaled.recycle()
        }
        decoded.recycle()
    }

    newFileName
}

internal suspend fun encodeProfileAvatarBase64(
    context: Context,
    fileName: String?,
): String? = withContext(Dispatchers.IO) {
    val file = resolveAvatarFile(context, fileName) ?: return@withContext null
    if (!file.exists() || !file.isFile) return@withContext null
    val length = file.length()
    if (length <= 0L || length > 2L * 1024L * 1024L) return@withContext null
    runCatching {
        Base64.getEncoder().encodeToString(file.readBytes())
    }.getOrNull()
}

internal suspend fun restoreProfileAvatarFromBase64(
    context: Context,
    base64: String,
): String? = withContext(Dispatchers.IO) {
    val trimmed = base64.trim()
    if (trimmed.isEmpty()) return@withContext null
    val bytes = runCatching { Base64.getDecoder().decode(trimmed) }.getOrNull()
        ?: return@withContext null
    if (bytes.isEmpty() || bytes.size > 2 * 1024 * 1024) return@withContext null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth !in 1..AVATAR_MAX_DIMENSION || bounds.outHeight !in 1..AVATAR_MAX_DIMENSION) {
        return@withContext null
    }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
    decoded.recycle()

    val newFileName = "profile_avatar_${UUID.randomUUID()}.jpg"
    val outFile = File(context.filesDir, newFileName)
    try {
        FileOutputStream(outFile).use { stream ->
            stream.write(bytes)
            stream.fd.sync()
        }
    } catch (error: Throwable) {
        outFile.delete()
        throw error
    }
    newFileName
}

internal fun deleteProfileAvatar(context: Context, fileName: String?) {
    val file = resolveAvatarFile(context, fileName) ?: return
    try {
        file.delete()
    } catch (_: SecurityException) {
        // A stale avatar should not block a profile update.
    }
}

internal fun deleteAllProfileAvatars(context: Context) {
    try {
        context.filesDir
            .listFiles { _, name -> name.startsWith("profile_avatar_") && name.endsWith(".jpg") }
            ?.forEach { it.delete() }
    } catch (_: SecurityException) {
        // Avatar cleanup is best effort when storage access is restricted.
    }
}

internal fun loadProfileAvatarBitmap(context: Context, fileName: String?): ImageBitmap? {
    val file = resolveAvatarFile(context, fileName) ?: return null
    if (!file.exists()) return null
    return runCatching {
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()
}

private fun resolveAvatarFile(context: Context, fileName: String?): File? {
    if (fileName.isNullOrBlank()) return null
    if (!fileName.startsWith("profile_avatar_") || !fileName.endsWith(".jpg")) return null
    if ('/' in fileName || '\\' in fileName || ".." in fileName) return null
    return File(context.filesDir, fileName)
}

private fun cropToSquare(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width == height) return bitmap
    val side = minOf(width, height)
    val left = (width - side) / 2
    val top = (height - side) / 2
    return Bitmap.createBitmap(bitmap, left, top, side, side)
}

internal suspend fun saveCustomCroppedAvatar(
    context: Context,
    uri: Uri,
    scale: Float,
    panX: Float,
    panY: Float,
): String = withContext(Dispatchers.IO) {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val width = info.size.width
        val height = info.size.height
        val maxSide = maxOf(width, height)
        val targetLongestSide = AVATAR_MAX_DIMENSION * 4
        if (maxSide > targetLongestSide) {
            val ratio = targetLongestSide.toFloat() / maxSide.toFloat()
            decoder.setTargetSize((width * ratio).roundToInt().coerceAtLeast(1), (height * ratio).roundToInt().coerceAtLeast(1))
        }
    }

    val cropped = cropBitmapWithTransform(decoded, scale, panX, panY)
    val scaled = if (cropped.width > AVATAR_MAX_DIMENSION) {
        cropped.scale(AVATAR_MAX_DIMENSION, AVATAR_MAX_DIMENSION).also {
            if (it !== cropped) cropped.recycle()
        }
    } else {
        cropped
    }

    val newFileName = "profile_avatar_${UUID.randomUUID()}.jpg"
    val outFile = File(context.filesDir, newFileName)
    try {
        FileOutputStream(outFile).use { stream ->
            check(scaled.compress(Bitmap.CompressFormat.JPEG, 92, stream)) {
                "Failed to save image."
            }
            stream.fd.sync()
        }
    } catch (error: Throwable) {
        outFile.delete()
        throw error
    } finally {
        if (scaled !== decoded) scaled.recycle()
        if (decoded !== cropped) decoded.recycle()
    }
    newFileName
}

private fun cropBitmapWithTransform(bitmap: Bitmap, scale: Float, panX: Float, panY: Float): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    val minSide = minOf(width, height).toFloat()
    val cropSize = (minSide / scale.coerceAtLeast(0.5f)).coerceAtMost(minSide)
    val centerX = width / 2f - panX
    val centerY = height / 2f - panY
    val left = (centerX - cropSize / 2f).coerceIn(0f, (width - cropSize).coerceAtLeast(0f))
    val top = (centerY - cropSize / 2f).coerceIn(0f, (height - cropSize).coerceAtLeast(0f))
    val size = cropSize.coerceAtMost((width - left)).coerceAtMost((height - top)).toInt()
    return Bitmap.createBitmap(bitmap, left.toInt(), top.toInt(), size.coerceAtLeast(1), size.coerceAtLeast(1))
}
