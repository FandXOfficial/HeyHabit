package com.messenger.heyhabit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalMedia(private val context: Context) {
    private val directory get() = File(context.filesDir, "photos")
    private val storedPhotoSide = 1280

    suspend fun save(source: Uri): String = withContext(Dispatchers.IO) {
        directory.mkdirs()
        val file = File(directory, "${UUID.randomUUID()}.jpg")
        try {
            val bitmap = decode(source, storedPhotoSide)
            try {
                file.outputStream().use { output ->
                    check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
                }
            } finally {
                bitmap.recycle()
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
        file.name
    }

    suspend fun remove(name: String?) {
        if (name == null) return
        withContext(Dispatchers.IO) { File(directory, name).delete() }
    }

    suspend fun load(
        name: String?,
        source: Uri?,
        maxSide: Int = storedPhotoSide,
        crop: AvatarCrop? = null
    ): Bitmap? =
        withContext(Dispatchers.IO) {
            val image = source ?: name?.let { Uri.fromFile(File(directory, it)) }
            image?.let {
                runCatching {
                    if (crop == null) decode(it, maxSide) else loadAvatar(it, crop, maxSide)
                }.getOrNull()
            }
        }

    private fun loadAvatar(uri: Uri, crop: AvatarCrop, maxSide: Int): Bitmap {
        val bitmap = decode(uri, storedPhotoSide)
        var result: Bitmap? = null
        try {
            val (left, top, side) = crop.rectangle(bitmap.width, bitmap.height)
            val scale = maxSide.toFloat() / side
            val matrix = if (scale < 1f) Matrix().apply { setScale(scale, scale) } else null
            result = Bitmap.createBitmap(bitmap, left, top, side, side, matrix, true)
            return result
        } finally {
            if (result !== bitmap) bitmap.recycle()
        }
    }

    private fun decode(uri: Uri, maxSide: Int): Bitmap = ImageDecoder.decodeBitmap(
        ImageDecoder.createSource(context.contentResolver, uri)
    ) { decoder, info, _ ->
        val width = info.size.width
        val height = info.size.height
        val ratio = (maxSide.toFloat() / maxOf(width, height)).coerceAtMost(1f)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.setTargetSize((width * ratio).toInt().coerceAtLeast(1), (height * ratio).toInt().coerceAtLeast(1))
    }
}
