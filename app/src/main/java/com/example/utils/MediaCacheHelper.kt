package com.example.utils

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class CachedMediaFile(
    val uri: Uri,
    val displayName: String,
    val mimeType: String
)

/**
 * Copies user-selected images and documents from temporary content:// URIs into
 * the app's cacheDir immediately upon selection so temporary Photo Picker / SAF
 * read grants cannot expire or break across Activity recreation before upload.
 */
object MediaCacheHelper {
    private const val CACHE_SUBDIR = "registration_uploads"
    private const val MAX_IMAGE_RAW_BYTES = 20L * 1024L * 1024L
    private const val MAX_DOCUMENT_BYTES = 5L * 1024L * 1024L // Matches storage.rules (< 5 MB)

    suspend fun copyImageToCache(
        context: Context,
        sourceUri: Uri,
        prefix: String
    ): Result<CachedMediaFile> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = resolveDisplayName(context, sourceUri) ?: "${prefix}.jpg"
            val rawMime = resolver.getType(sourceUri).orEmpty().lowercase()
            val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
            val ext = when {
                rawMime.contains("png") -> "png"
                rawMime.contains("webp") -> "webp"
                else -> "jpg"
            }
            val destFile = File(dir, "${prefix}_${UUID.randomUUID()}.$ext")

            var totalBytes = 0L
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_IMAGE_RAW_BYTES) {
                            destFile.delete()
                            error("Selected image exceeds the 20 MB pre-compression limit.")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: error("Could not read selected image from device storage.")

            if (totalBytes <= 0L || !destFile.exists()) {
                destFile.delete()
                error("Selected image file is empty.")
            }

            // Validate the image header immediately so corrupt/unsupported files fail early.
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(destFile.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                destFile.delete()
                error("Selected file is not a supported image format.")
            }

            CachedMediaFile(
                uri = Uri.fromFile(destFile),
                displayName = displayName,
                mimeType = rawMime.ifBlank { "image/jpeg" }
            )
        }
    }

    suspend fun copyDocumentToCache(
        context: Context,
        sourceUri: Uri
    ): Result<CachedMediaFile> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = resolveDisplayName(context, sourceUri) ?: "document"
            val rawMime = resolver.getType(sourceUri).orEmpty().lowercase()
            val isPdf = rawMime == "application/pdf" || displayName.lowercase().endsWith(".pdf")
            val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
            val ext = if (isPdf) "pdf" else "jpg"
            val destFile = File(dir, "doc_${UUID.randomUUID()}.$ext")

            val maxAllowed = if (isPdf) MAX_DOCUMENT_BYTES else MAX_IMAGE_RAW_BYTES
            var totalBytes = 0L
            resolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (isPdf && totalBytes >= maxAllowed) {
                            destFile.delete()
                            error("PDF document must be smaller than 5 MB.")
                        } else if (!isPdf && totalBytes > maxAllowed) {
                            destFile.delete()
                            error("Document image exceeds the 20 MB pre-compression limit.")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: error("Could not read selected document from device storage.")

            if (totalBytes <= 0L || !destFile.exists()) {
                destFile.delete()
                error("Selected document file is empty.")
            }

            if (!isPdf) {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(destFile.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    destFile.delete()
                    error("Selected document is not a valid image or PDF.")
                }
            }

            CachedMediaFile(
                uri = Uri.fromFile(destFile),
                displayName = displayName,
                mimeType = if (isPdf) "application/pdf" else rawMime.ifBlank { "image/jpeg" }
            )
        }
    }

    fun deleteIfCached(uriString: String) {
        if (uriString.isBlank()) return
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                uri.path?.let { path ->
                    val file = File(path)
                    if (file.path.contains(CACHE_SUBDIR)) {
                        file.delete()
                    }
                }
            }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
