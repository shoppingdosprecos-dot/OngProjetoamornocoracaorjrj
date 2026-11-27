package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class PhotoStorageHelper(private val context: Context) {

    private val docsDir: File
        get() = File(context.applicationContext.filesDir, "aid_documents").apply {
            if (!exists()) mkdirs()
        }

    suspend fun copyPickedImageToInternalStorage(uri: Uri, prefix: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.applicationContext.contentResolver
                val extension = when (resolver.getType(uri)) {
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    else -> "jpg"
                }
                val fileName = "${prefix}_${UUID.randomUUID()}.$extension"
                val destFile = File(docsDir, fileName)
                resolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: error("Não foi possível abrir a imagem selecionada.")
                destFile.absolutePath
            }
        }

    suspend fun deletePhotoIfExists(path: String) = withContext(Dispatchers.IO) {
        if (path.isNotBlank()) {
            runCatching {
                val file = File(path)
                if (file.exists()) file.delete()
            }
        }
    }
}
