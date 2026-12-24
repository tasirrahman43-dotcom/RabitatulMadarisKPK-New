package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.max

data class UploadedDocument(
    val storagePath: String,
    val downloadUrl: String,
    val fileName: String = "",
    val mimeType: String = "image/jpeg"
)

/**
 * Compresses user-selected images off the main thread and uploads images/PDFs to
 * Firebase Storage under either:
 *   - `registrations/{ownerUid}/{regId}/{fileName}` (authenticated madrasa portal)
 *   - `public_registrations/{regId}/{fileName}` (no-login public student registration)
 */
class StorageUploadHelper(
    private val context: Context,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    suspend fun uploadRegistrationImage(
        baseFolder: String,
        fileName: String,
        imageUri: Uri,
        maxDimensionPx: Int = 1280,
        jpegQuality: Int = 82,
        fetchDownloadUrl: Boolean = true
    ): UploadedDocument = withContext(Dispatchers.IO) {
        val compressedBytes = compressUriToJpeg(imageUri, maxDimensionPx, jpegQuality)
            ?: throw IllegalArgumentException("Could not read selected image file.")

        require(compressedBytes.size < MAX_UPLOAD_BYTES) {
            "Image must be smaller than 5 MB even after compression."
        }

        val path = "$baseFolder/$fileName"
        uploadBytes(path, compressedBytes, "image/jpeg", fileName, fetchDownloadUrl)
    }

    suspend fun uploadRegistrationDocument(
        baseFolder: String,
        docUri: Uri,
        fetchDownloadUrl: Boolean = true
    ): UploadedDocument = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(docUri).orEmpty().lowercase()
        val displayName = resolveDisplayName(docUri) ?: docUri.lastPathSegment ?: "document"
        val isPdf = rawMime == "application/pdf" || displayName.lowercase().endsWith(".pdf")

        if (isPdf) {
            val bytes = try {
                resolver.openInputStream(docUri)?.use { it.readBytes() }
            } catch (e: SecurityException) {
                throw IllegalArgumentException("Permission to read the selected PDF expired. Please re-select the file.", e)
            } catch (e: IOException) {
                throw IllegalArgumentException("Could not read selected PDF document.", e)
            } ?: throw IllegalArgumentException("Could not read selected PDF document.")

            require(bytes.size < MAX_UPLOAD_BYTES) {
                "PDF document must be smaller than 5 MB."
            }
            val storageFileName = "required_document.pdf"
            val path = "$baseFolder/$storageFileName"
            uploadBytes(path, bytes, "application/pdf", displayName.take(160), fetchDownloadUrl)
        } else {
            val compressedBytes = compressUriToJpeg(docUri, 1440, 84)
                ?: throw IllegalArgumentException("Could not read selected document image.")
            require(compressedBytes.size < MAX_UPLOAD_BYTES) {
                "Document image must be smaller than 5 MB even after compression."
            }
            val storageFileName = "required_document.jpg"
            val path = "$baseFolder/$storageFileName"
            uploadBytes(path, compressedBytes, "image/jpeg", displayName.take(160), fetchDownloadUrl)
        }
    }

    /**
     * Resolves a Firebase Storage object path to a signed HTTPS download URL.
     * Enforced by storage.rules: only the verified central admin (for public_registrations/)
     * or the uploading madrasa owner / admin (for registrations/) can read files.
     */
    suspend fun resolveDownloadUrl(storagePath: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPath = storagePath.trim().trimStart('/')
            require(cleanPath.isNotBlank() && !cleanPath.contains("..")) {
                "Invalid storage path."
            }
            require(
                cleanPath.startsWith("public_registrations/") || cleanPath.startsWith("registrations/")
            ) {
                "Unauthorized storage path."
            }
            storage.reference.child(cleanPath).downloadUrl.await().toString()
        }
    }

    private suspend fun uploadBytes(
        path: String,
        bytes: ByteArray,
        mimeType: String,
        displayName: String,
        fetchDownloadUrl: Boolean
    ): UploadedDocument {
        val ref = storage.reference.child(path)
        val metadata = StorageMetadata.Builder()
            .setContentType(mimeType)
            .build()

        return try {
            ref.putBytes(bytes, metadata).await()
            // Do NOT call downloadUrl on unauthenticated public_registrations/ uploads:
            // storage.rules strictly restricts read access on public uploads to verified admins.
            val url = if (fetchDownloadUrl) ref.downloadUrl.await().toString() else ""
            UploadedDocument(
                storagePath = path,
                downloadUrl = url,
                fileName = displayName,
                mimeType = mimeType
            )
        } catch (e: StorageException) {
            Log.e(TAG, "Storage upload failed for $path (code=${e.errorCode})", e)
            val hint = when (e.errorCode) {
                StorageException.ERROR_BUCKET_NOT_FOUND,
                StorageException.ERROR_PROJECT_NOT_FOUND ->
                    "Firebase Storage bucket is not enabled yet in Firebase Console."
                StorageException.ERROR_NOT_AUTHORIZED ->
                    "Storage permission denied. Verify storage.rules is deployed in Firebase Console."
                else -> e.localizedMessage ?: "Firebase Storage upload failed."
            }
            throw IllegalStateException(hint, e)
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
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

    private fun compressUriToJpeg(uri: Uri, maxDim: Int, quality: Int): ByteArray? {
        val resolver = context.contentResolver

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            } ?: return null
        } catch (e: SecurityException) {
            throw IllegalArgumentException("Permission to read the selected image expired. Please re-select the image.", e)
        } catch (e: IOException) {
            throw IllegalArgumentException("Could not read selected image file.", e)
        }

        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sampleSize = 1
        while (max(srcW / sampleSize, srcH / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = try {
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null
        } catch (e: SecurityException) {
            throw IllegalArgumentException("Permission to read the selected image expired. Please re-select the image.", e)
        } catch (e: IOException) {
            throw IllegalArgumentException("Could not decode selected image file.", e)
        }

        val longest = max(decoded.width, decoded.height)
        val scaled = if (longest > maxDim) {
            val scale = maxDim.toFloat() / longest.toFloat()
            val matrix = Matrix().apply { postScale(scale, scale) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        scaled.recycle()
        return out.toByteArray()
    }

    private companion object {
        const val TAG = "StorageUploadHelper"
        const val MAX_UPLOAD_BYTES = 5 * 1024 * 1024
    }
}
