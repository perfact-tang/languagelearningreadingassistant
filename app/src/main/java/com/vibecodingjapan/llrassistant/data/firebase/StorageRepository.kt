package com.vibecodingjapan.llrassistant.data.firebase

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.google.firebase.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import com.vibecodingjapan.llrassistant.data.model.SessionPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class UploadedPageAsset(
    val pageIndex: Int,
    val storagePath: String,
    val imageUrl: String,
    val bitmap: Bitmap
)

class StorageRepository(
    private val context: Context,
    private val storage: FirebaseStorage = Firebase.storage
) {

    suspend fun uploadSessionPage(
        uid: String,
        sessionId: String,
        pageIndex: Int,
        imageUri: Uri
    ): UploadedPageAsset = withContext(Dispatchers.IO) {
        val bitmap = decodeOrientedScaledBitmap(imageUri, maxDimension = 1600)
            ?: error("无法读取第 ${pageIndex + 1} 张图片，请重新选择或拍摄")

        val jpegBytes = ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
            out.toByteArray()
        }

        val storagePath = "users/$uid/sessions/$sessionId/page_$pageIndex.jpg"
        val ref = storage.reference.child(storagePath)
        val metadata = storageMetadata {
            contentType = "image/jpeg"
        }

        ref.putBytes(jpegBytes, metadata).await()
        val downloadUrl = ref.downloadUrl.await().toString()

        UploadedPageAsset(
            pageIndex = pageIndex,
            storagePath = storagePath,
            imageUrl = downloadUrl,
            bitmap = bitmap
        )
    }

    suspend fun deleteSessionPages(pages: List<SessionPage>) = withContext(Dispatchers.IO) {
        pages.forEach { page ->
            if (page.storagePath.isNotBlank()) {
                runCatching {
                    storage.reference.child(page.storagePath).delete().await()
                }
            }
        }
    }

    private fun decodeOrientedScaledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver

        // First decode bounds only (decodeStream returns null when inJustDecodeBounds = true)
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        val boundsStream = resolver.openInputStream(uri) ?: return null
        boundsStream.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        if (srcWidth <= 0 || srcHeight <= 0) return null

        var inSampleSize = 1
        while (max(srcWidth / inSampleSize, srcHeight / inSampleSize) > maxDimension * 2) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }

        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val rotationDegrees = readExifRotation(uri)
        val oriented = if (rotationDegrees != 0) {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val longest = max(oriented.width, oriented.height)
        return if (longest > maxDimension) {
            val scale = maxDimension.toFloat() / longest.toFloat()
            val targetW = (oriented.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (oriented.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(oriented, targetW, targetH, true).also {
                if (it !== oriented) oriented.recycle()
            }
        } else {
            oriented
        }
    }

    private fun readExifRotation(uri: Uri): Int {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }
}
