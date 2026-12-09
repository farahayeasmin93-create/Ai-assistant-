package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object ImageEncodingUtil {

    suspend fun encodeUriToDataUrl(context: Context, uri: Uri, maxDimension: Int = 1024): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
                val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null

                val scale = minOf(
                    maxDimension.toFloat() / original.width.coerceAtLeast(1),
                    maxDimension.toFloat() / original.height.coerceAtLeast(1),
                    1f
                )
                val targetWidth = (original.width * scale).toInt().coerceAtLeast(1)
                val targetHeight = (original.height * scale).toInt().coerceAtLeast(1)

                val resized = if (scale < 1f) {
                    Bitmap.createScaledBitmap(original, targetWidth, targetHeight, true)
                } else {
                    original
                }

                val output = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.JPEG, 82, output)
                if (resized !== original) {
                    resized.recycle()
                }
                original.recycle()

                val base64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                "data:image/jpeg;base64,$base64"
            }.getOrNull()
        }
}
