package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.example.ai.AttachedDocumentPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DocumentPickerHelper {
    private const val MAX_FILE_BYTES = 14 * 1024 * 1024L // Safe margin below 20MB inline limit
    private const val MAX_IMAGE_DIM = 1600

    suspend fun loadAttachment(context: Context, uri: Uri): Result<AttachedDocumentPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri) ?: "application/octet-stream"
                val displayName = resolveDisplayName(context, uri)
                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("ไม่สามารถอ่านไฟล์ที่เลือกได้")
                require(rawBytes.size <= MAX_FILE_BYTES) {
                    "ไฟล์มีขนาดใหญ่เกิน 14 MB กรุณาเลือกไฟล์ขนาดเล็กลง"
                }

                when {
                    mimeType.startsWith("image/") -> {
                        val bmp = decodeSampledBitmap(rawBytes, MAX_IMAGE_DIM)
                            ?: error("ไม่สามารถเปิดไฟล์รูปภาพได้")
                        AttachedDocumentPayload(
                            displayName = displayName,
                            mimeType = mimeType,
                            bitmap = bmp
                        )
                    }
                    mimeType.startsWith("text/") || displayName.endsWith(".txt", true) || displayName.endsWith(".md", true) -> {
                        val fullText = String(rawBytes, Charsets.UTF_8).removePrefix("\uFEFF")
                        val cappedText = if (fullText.length > 60_000) {
                            fullText.take(60_000) + "\n\n[หมายเหตุ: ตัดทอนเนื้อหาบางส่วนเนื่องจากไฟล์มีขนาดยาวมาก]"
                        } else {
                            fullText
                        }
                        AttachedDocumentPayload(
                            displayName = displayName,
                            mimeType = "text/plain",
                            extractedText = cappedText
                        )
                    }
                    mimeType == "application/pdf" || displayName.endsWith(".pdf", true) -> {
                        AttachedDocumentPayload(
                            displayName = displayName,
                            mimeType = "application/pdf",
                            bytes = rawBytes
                        )
                    }
                    mimeType.startsWith("audio/") || displayName.endsWith(".m4a", true) || displayName.endsWith(".mp3", true) || displayName.endsWith(".wav", true) -> {
                        val normalizedMime = if (mimeType.startsWith("audio/")) mimeType else "audio/mp4"
                        AttachedDocumentPayload(
                            displayName = displayName,
                            mimeType = normalizedMime,
                            bytes = rawBytes
                        )
                    }
                    else -> {
                        AttachedDocumentPayload(
                            displayName = displayName,
                            mimeType = mimeType,
                            bytes = rawBytes
                        )
                    }
                }
            }
        }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        val cursor = context.contentResolver.query(uri, null, null, null, null) ?: return "document"
        return cursor.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && idx >= 0) c.getString(idx) ?: "document" else "document"
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, maxDim: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        var sample = 1
        while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }
}
