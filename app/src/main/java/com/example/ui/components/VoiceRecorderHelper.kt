package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.io.File

/**
 * Provides dual voice capture:
 * 1) Real-time Thai SpeechRecognizer dictation (th-TH)
 * 2) Direct AAC audio recording (.m4a) stored temporarily inside app cache and deleted after AI analysis
 */
class VoiceCaptureController(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaRecorder: MediaRecorder? = null
    private var recordingFile: File? = null

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun startSpeechDictation(
        onPartial: (String) -> Unit,
        onFinal: (String) -> Unit,
        onError: (String) -> Unit,
        onEnd: () -> Unit
    ) {
        stopSpeechDictation()
        if (!isSpeechRecognitionAvailable()) {
            onError("อุปกรณ์นี้ไม่รองรับการแปลงเสียงเป็นข้อความ กรุณาใช้โหมดบันทึกเสียงส่งให้ AI วิเคราะห์แทน")
            onEnd()
            return
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                onEnd()
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "ไม่ได้ยินเสียงพูดชัดเจน กรุณาลองใหม่อีกครั้ง"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "หมดเวลารอเสียงพูด"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "กรุณาอนุญาตการใช้ไมโครโฟน"
                    SpeechRecognizer.ERROR_NETWORK -> "เครือข่ายขัดข้องระหว่างถอดเสียง"
                    else -> "ไม่สามารถถอดเสียงได้ในขณะนี้ (ลองใช้โหมดบันทึกเสียงส่ง AI)"
                }
                onError(msg)
                onEnd()
            }

            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (text.isNotBlank()) onFinal(text)
                onEnd()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (text.isNotBlank()) onPartial(text)
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "th-TH")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer.startListening(intent)
    }

    fun stopSpeechDictation() {
        runCatching { speechRecognizer?.stopListening() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    fun startAudioRecording(): File {
        stopAudioRecordingAndDiscard()
        val voiceDir = File(context.cacheDir, "voice_tmp").apply { mkdirs() }
        val file = File(voiceDir, "rec_${System.currentTimeMillis()}.m4a")
        recordingFile = file

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        recorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(64_000)
            setAudioSamplingRate(16_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        mediaRecorder = recorder
        return file
    }

    fun stopAudioRecordingAndReadBytes(): ByteArray? {
        val file = recordingFile
        runCatching {
            mediaRecorder?.stop()
        }
        runCatching {
            mediaRecorder?.release()
        }
        mediaRecorder = null
        val bytes = file?.takeIf { it.exists() && it.length() > 0L }?.readBytes()
        file?.delete()
        recordingFile = null
        return bytes
    }

    fun stopAudioRecordingAndDiscard() {
        runCatching { mediaRecorder?.stop() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        recordingFile?.delete()
        recordingFile = null
    }

    fun release() {
        stopSpeechDictation()
        stopAudioRecordingAndDiscard()
    }
}
