package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessage
import com.example.data.ClinicalCasePayload
import com.example.data.ClinicalInputData
import com.example.data.ClinicalJsonCodec
import com.example.data.FollowUpLog
import com.example.data.FormulationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONException
import org.json.JSONObject

private const val TAG = "ClinicalAiService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AttachedDocumentPayload(
    val displayName: String,
    val mimeType: String,
    val bytes: ByteArray? = null,
    val bitmap: Bitmap? = null,
    val extractedText: String? = null
)

class ClinicalAiService {

    private fun createStructuredModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(FormulationPromptBuilder.CLINICAL_SYSTEM_INSTRUCTION) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = FormulationSchema.build()
                // Shared with internal thinking tokens; keep generous for full 5-page Thai JSON.
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(FormulationPromptBuilder.CLINICAL_SYSTEM_INSTRUCTION) },
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryStructuredModel by lazy {
        createStructuredModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackStructuredModel by lazy {
        createStructuredModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    suspend fun generateFormulation(
        input: ClinicalInputData,
        attachments: List<AttachedDocumentPayload>,
        audioBytes: ByteArray? = null,
        audioMimeType: String = "audio/mp4",
        onProgressChars: (Int) -> Unit = {}
    ): FormulationResult {
        val promptText = FormulationPromptBuilder.buildInitialFormulationPrompt(
            input = input,
            attachedFileNames = attachments.map { it.displayName },
            hasAudioAttachment = audioBytes != null && audioBytes.isNotEmpty()
        )
        val requestContent = content {
            text(promptText)
            attachments.forEach { doc ->
                when {
                    doc.bitmap != null -> {
                        text("รูปภาพเอกสารคลินิก: ${doc.displayName}")
                        image(doc.bitmap)
                    }
                    doc.extractedText != null -> {
                        text("เนื้อหาไฟล์ ${doc.displayName}:\n${doc.extractedText}")
                    }
                    doc.bytes != null && doc.bytes.isNotEmpty() -> {
                        text("ไฟล์เอกสารแนบ: ${doc.displayName}")
                        inlineData(doc.bytes, doc.mimeType)
                    }
                }
            }
            if (audioBytes != null && audioBytes.isNotEmpty()) {
                text("ไฟล์เสียงบันทึกการเล่าเคสผู้ป่วย:")
                inlineData(audioBytes, audioMimeType)
            }
        }

        val (jsonString, usedModel) = runWithFallback(
            primary = primaryStructuredModel,
            fallback = fallbackStructuredModel
        ) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onProgressChars(buffer.length)
                }
            }
            buffer.toString() to modelName
        }

        return parseFormulationJsonSafely(jsonString, usedModel)
    }

    suspend fun refineFormulation(
        existingPayload: ClinicalCasePayload,
        newFollowUp: FollowUpLog,
        onProgressChars: (Int) -> Unit = {}
    ): FormulationResult {
        val promptText = FormulationPromptBuilder.buildRefinementPrompt(existingPayload, newFollowUp)
        val (jsonString, usedModel) = runWithFallback(
            primary = primaryStructuredModel,
            fallback = fallbackStructuredModel
        ) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onProgressChars(buffer.length)
                }
            }
            buffer.toString() to modelName
        }

        return parseFormulationJsonSafely(jsonString, usedModel)
    }

    private fun parseFormulationJsonSafely(rawJson: String, usedModel: String): FormulationResult {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) {
            throw IllegalStateException("AI ไม่สามารถส่งกลับผลลัพธ์ได้ กรุณาลองใหม่อีกครั้ง")
        }
        return try {
            val obj = JSONObject(trimmed)
            ClinicalJsonCodec.decodeFormulation(obj, fallbackModel = usedModel).copy(
                generatedByModel = usedModel,
                generatedAt = System.currentTimeMillis()
            )
        } catch (e: JSONException) {
            Log.e(TAG, "Malformed structured JSON from $usedModel (${trimmed.length} chars)", e)
            throw IllegalStateException(
                "ผลลัพธ์จาก AI ยาวเกินหรือรูปแบบไม่สมบูรณ์ กรุณาลดความยาวข้อมูลหรือลองกดวิเคราะห์ใหม่อีกครั้ง"
            )
        }
    }

    suspend fun transcribeAudio(audioBytes: ByteArray, mimeType: String = "audio/mp4"): String {
        val req = content {
            text(
                "กรุณาถอดเสียงภาษาไทยและศัพท์ทางการแพทย์จิตเวชเด็กและวัยรุ่นจากไฟล์เสียงนี้อย่างแม่นยำ " +
                    "ส่งกลับเฉพาะข้อความที่ถอดเสียงได้โดยไม่ต้องใส่คำนำหน้าหรือคำอธิบายเพิ่ม"
            )
            inlineData(audioBytes, mimeType)
        }
        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(req).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) buffer.append(delta)
            }
            buffer.toString().trim()
        }
    }

    fun streamCaseConsultation(
        payload: ClinicalCasePayload,
        history: List<ChatMessage>,
        userQuestion: String
    ): Flow<String> = flow {
        val chatHistory = mutableListOf<Content>()
        chatHistory.add(content("user") { text(FormulationPromptBuilder.buildConsultationContextPrompt(payload)) })
        chatHistory.add(content("model") { text("รับทราบข้อมูลเคสแล้วครับ สามารถพิมพ์หรือพูดคำถามเพื่อวิเคราะห์เชิงลึกหรือปรับแผนการรักษาต่อได้เลย") })
        history.takeLast(12).forEach { msg ->
            if (msg.content.isNotBlank()) {
                chatHistory.add(content(msg.role) { text(msg.content) })
            }
        }

        val accumulated = StringBuilder()
        var emittedAnything = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primaryChatModel.startChat(history = chatHistory)
                chat.sendMessageStream(userQuestion).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAnything = true
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAnything) {
                // Keep streamed partial response instead of silently dropping it.
                emit("$accumulated\n\n[หมายเหตุ: การตอบคำถามครบเวลาที่กำหนด สามารถถามต่อได้]")
                return@flow
            }
            Log.w(TAG, "Primary chat timed out; failing over to $FALLBACK_MODEL_NAME", e)
            runFallbackChat(chatHistory, userQuestion, accumulated) { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAnything) {
                emit("$accumulated\n\n[หมายเหตุ: การเชื่อมต่อขัดข้องระหว่างตอบคำถาม]")
                return@flow
            }
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary chat hit transient error; failing over to $FALLBACK_MODEL_NAME", e)
            runFallbackChat(chatHistory, userQuestion, accumulated) { emit(it) }
        }
    }

    private suspend fun runFallbackChat(
        chatHistory: List<Content>,
        userQuestion: String,
        accumulated: StringBuilder,
        onEmit: suspend (String) -> Unit
    ) {
        withTimeout(FALLBACK_TIMEOUT_MS) {
            val chat = fallbackChatModel.startChat(history = chatHistory)
            chat.sendMessageStream(userQuestion).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onEmit(accumulated.toString())
                }
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException || e is ResponseStoppedException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL_NAME) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL_NAME) }
    }
}
