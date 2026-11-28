package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

class PhotoStorageHelper(private val context: Context) {

    suspend fun encodePickedImageToBase64(uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.applicationContext.contentResolver
                val originalBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Não foi possível abrir a imagem selecionada.")

                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(originalBytes, 0, originalBytes.size, bounds)

                val maxSide = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (maxSide / sampleSize > 1200) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = BitmapFactory.decodeByteArray(originalBytes, 0, originalBytes.size, decodeOpts)
                    ?: error("Arquivo selecionado não é uma imagem válida.")

                val scaled = scaleDownIfNeeded(decoded, maxDim = 900)
                if (scaled !== decoded) {
                    decoded.recycle()
                }

                var quality = 78
                var encoded: String
                do {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    quality -= 12
                } while (encoded.length > MAX_BASE64_CHARS && quality >= 30)

                scaled.recycle()
                require(encoded.length <= MAX_BASE64_CHARS) {
                    "A imagem selecionada é muito grande mesmo após compressão. Escolha outra foto."
                }
                encoded
            }
        }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    companion object {
        private const val MAX_BASE64_CHARS = 220_000
    }
}
