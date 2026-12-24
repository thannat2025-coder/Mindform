package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AttachedDocumentPayload
import com.example.ai.ClinicalAiService
import com.example.data.AppDatabase
import com.example.data.CaseRepository
import com.example.data.ChatMessage
import com.example.data.ClinicalCasePayload
import com.example.data.ClinicalCaseRecord
import com.example.data.ClinicalInputData
import com.example.data.FollowUpLog
import com.example.data.FormulationResult
import com.example.export.ExportReportType
import com.example.export.ReportExporter
import com.example.security.CryptoManager
import com.example.security.PiiDeidentifier
import com.example.security.VaultAuthManager
import com.example.ui.components.DocumentPickerHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "MindFormViewModel"

enum class MainTab(val labelTh: String) {
    CASES("เคสผู้ป่วย"),
    CAPTURE("วิเคราะห์ใหม่"),
    GUIDE("คู่มือ"),
    SECURITY("ความปลอดภัย")
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Working(val statusLabel: String, val receivedChars: Int = 0) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

data class VaultUiState(
    val isPinConfigured: Boolean = false,
    val isUnlocked: Boolean = false,
    val pinError: String? = null,
    val lockoutSeconds: Long = 0L,
    val autoLockMinutes: Int = 2,
    val autoScrubEnabled: Boolean = true,
    val screenProtectionEnabled: Boolean = true,
    val encryptionStatus: String = "AES-256-GCM • Android Keystore"
)

data class MindFormUiState(
    val activeTab: MainTab = MainTab.CASES,
    val selectedCaseId: String? = null,
    val searchQuery: String = "",
    val filterRedFlagOnly: Boolean = false,
    val vault: VaultUiState = VaultUiState(),
    val aiTaskState: AiTaskState = AiTaskState.Idle,
    val streamingChatReply: String? = null,
    val isChatSending: Boolean = false,
    val pendingAttachments: List<AttachedDocumentPayload> = emptyList(),
    val snackbarMessage: String? = null,
    val isExporting: Boolean = false
)

class MindFormViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val repository = CaseRepository(database.caseDao())
    private val aiService = ClinicalAiService()
    private val authManager = VaultAuthManager(application)

    private var lastBackgroundTimestamp: Long = 0L
    private var suppressAutoLockOnce: Boolean = false

    val allCases: StateFlow<List<ClinicalCaseRecord>> = repository.observeAllDecryptedCases()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(
        MindFormUiState(
            vault = VaultUiState(
                isPinConfigured = authManager.isPinConfigured(),
                isUnlocked = false,
                lockoutSeconds = authManager.getRemainingLockoutSeconds(),
                autoLockMinutes = authManager.getAutoLockTimeoutMinutes(),
                autoScrubEnabled = authManager.isAutoScrubEnabled(),
                screenProtectionEnabled = authManager.isScreenProtectionEnabled(),
                encryptionStatus = CryptoManager.getKeystoreStatusLabel()
            )
        )
    )
    val uiState: StateFlow<MindFormUiState> = _uiState.asStateFlow()

    /**
     * Prevents premature vault locking when launching trusted system UIs
     * (file picker, microphone permission prompt, or report share sheet).
     */
    fun suppressNextAutoLock() {
        suppressAutoLockOnce = true
    }

    // --- Vault Lock & Security ---

    fun setupNewPin(pin: String) {
        try {
            authManager.setPin(pin)
            _uiState.update {
                it.copy(
                    vault = it.vault.copy(
                        isPinConfigured = true,
                        isUnlocked = true,
                        pinError = null,
                        lockoutSeconds = 0L
                    ),
                    snackbarMessage = "ตั้งค่ารหัสผ่าน Vault สำเร็จแล้ว"
                )
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(vault = it.vault.copy(pinError = e.localizedMessage ?: "ตั้งค่ารหัสผ่านไม่สำเร็จ"))
            }
        }
    }

    fun unlockVault(pin: String) {
        when (val result = authManager.verifyPin(pin)) {
            is VaultAuthManager.PinVerifyResult.Success -> {
                _uiState.update {
                    it.copy(vault = it.vault.copy(isUnlocked = true, pinError = null, lockoutSeconds = 0L))
                }
            }
            is VaultAuthManager.PinVerifyResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        vault = it.vault.copy(
                            pinError = "รหัสผ่านไม่ถูกต้อง (เหลือโอกาสอีก ${result.remainingAttempts} ครั้ง)",
                            lockoutSeconds = 0L
                        )
                    )
                }
            }
            is VaultAuthManager.PinVerifyResult.LockedOut -> {
                _uiState.update {
                    it.copy(
                        vault = it.vault.copy(
                            pinError = "กรอกผิดหลายครั้ง กรุณารอ ${result.remainingSeconds} วินาที",
                            lockoutSeconds = result.remainingSeconds
                        )
                    )
                }
            }
            is VaultAuthManager.PinVerifyResult.NotConfigured -> {
                _uiState.update {
                    it.copy(vault = it.vault.copy(isPinConfigured = false, pinError = null, lockoutSeconds = 0L))
                }
            }
        }
    }

    fun refreshLockoutCountdown() {
        val rem = authManager.getRemainingLockoutSeconds()
        _uiState.update {
            it.copy(
                vault = it.vault.copy(
                    lockoutSeconds = rem,
                    pinError = if (rem > 0) "กรอกผิดหลายครั้ง กรุณารอ $rem วินาที" else null
                )
            )
        }
    }

    fun changePin(oldPin: String, newPin: String): String? {
        return when (val verify = authManager.verifyPin(oldPin)) {
            is VaultAuthManager.PinVerifyResult.Success -> {
                try {
                    authManager.setPin(newPin)
                    showMessage("เปลี่ยนรหัสผ่าน Vault เรียบร้อยแล้ว")
                    null
                } catch (e: Exception) {
                    e.localizedMessage ?: "เปลี่ยนรหัสผ่านไม่สำเร็จ"
                }
            }
            is VaultAuthManager.PinVerifyResult.Invalid -> "รหัสผ่านเดิมไม่ถูกต้อง (เหลือโอกาสอีก ${verify.remainingAttempts} ครั้ง)"
            is VaultAuthManager.PinVerifyResult.LockedOut -> "ถูกล็อกชั่วคราว กรุณารอ ${verify.remainingSeconds} วินาที"
            is VaultAuthManager.PinVerifyResult.NotConfigured -> "ยังไม่ได้ตั้งค่ารหัสผ่าน"
        }
    }

    fun lockVault() {
        _uiState.update {
            it.copy(
                vault = it.vault.copy(
                    isUnlocked = false,
                    pinError = null,
                    lockoutSeconds = authManager.getRemainingLockoutSeconds()
                ),
                selectedCaseId = null
            )
        }
    }

    fun clearPinError() {
        _uiState.update { it.copy(vault = it.vault.copy(pinError = null)) }
    }

    fun onAppBackgrounded() {
        lastBackgroundTimestamp = System.currentTimeMillis()
    }

    fun onAppResumed() {
        if (suppressAutoLockOnce) {
            suppressAutoLockOnce = false
            lastBackgroundTimestamp = 0L
            return
        }
        val timeoutMin = _uiState.value.vault.autoLockMinutes
        if (!_uiState.value.vault.isUnlocked || lastBackgroundTimestamp == 0L) return
        val elapsedMs = System.currentTimeMillis() - lastBackgroundTimestamp
        if (timeoutMin == 0 || elapsedMs >= timeoutMin * 60_000L) {
            lockVault()
        }
    }

    fun setAutoLockMinutes(minutes: Int) {
        authManager.setAutoLockTimeoutMinutes(minutes)
        _uiState.update { it.copy(vault = it.vault.copy(autoLockMinutes = minutes)) }
    }

    fun setAutoScrubEnabled(enabled: Boolean) {
        authManager.setAutoScrubEnabled(enabled)
        _uiState.update { it.copy(vault = it.vault.copy(autoScrubEnabled = enabled)) }
    }

    fun setScreenProtectionEnabled(enabled: Boolean) {
        authManager.setScreenProtectionEnabled(enabled)
        _uiState.update { it.copy(vault = it.vault.copy(screenProtectionEnabled = enabled)) }
    }

    fun wipeEntireVault() {
        viewModelScope.launch {
            repository.wipeAllCases()
            CryptoManager.destroyMasterKey()
            authManager.clearAll()
            _uiState.update {
                it.copy(
                    selectedCaseId = null,
                    pendingAttachments = emptyList(),
                    vault = VaultUiState(
                        isPinConfigured = false,
                        isUnlocked = false,
                        encryptionStatus = CryptoManager.getKeystoreStatusLabel()
                    ),
                    snackbarMessage = "ล้างข้อมูลทั้งหมดและรีเซ็ตคีย์เข้ารหัสเรียบร้อยแล้ว"
                )
            }
        }
    }

    // --- Navigation & Filtering ---

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab, selectedCaseId = null) }
    }

    fun openCase(caseId: String) {
        _uiState.update { it.copy(selectedCaseId = caseId, streamingChatReply = null, aiTaskState = AiTaskState.Idle) }
    }

    fun closeCaseDetail() {
        _uiState.update { it.copy(selectedCaseId = null, streamingChatReply = null, aiTaskState = AiTaskState.Idle) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleRedFlagFilter() {
        _uiState.update { it.copy(filterRedFlagOnly = !it.filterRedFlagOnly) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun dismissAiError() {
        _uiState.update { it.copy(aiTaskState = AiTaskState.Idle) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    // --- Attachments & Voice ---

    fun addDocumentUri(uri: Uri) {
        viewModelScope.launch {
            DocumentPickerHelper.loadAttachment(getApplication(), uri)
                .onSuccess { doc ->
                    _uiState.update {
                        it.copy(
                            pendingAttachments = it.pendingAttachments + doc,
                            snackbarMessage = "แนบไฟล์ ${doc.displayName} แล้ว"
                        )
                    }
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "ไม่สามารถแนบไฟล์ได้")
                }
        }
    }

    fun removeAttachment(doc: AttachedDocumentPayload) {
        _uiState.update {
            it.copy(pendingAttachments = it.pendingAttachments.filterNot { item -> item === doc })
        }
    }

    fun clearAttachments() {
        _uiState.update { it.copy(pendingAttachments = emptyList()) }
    }

    fun transcribeRecordedAudio(
        audioBytes: ByteArray,
        onTranscriptReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(aiTaskState = AiTaskState.Working("กำลังถอดเสียงบันทึกด้วย AI..."))
            }
            try {
                val transcript = aiService.transcribeAudio(audioBytes)
                _uiState.update { it.copy(aiTaskState = AiTaskState.Idle) }
                if (transcript.isNotBlank()) {
                    onTranscriptReady(transcript)
                    showMessage("ถอดเสียงเสร็จสิ้นแล้ว")
                } else {
                    showMessage("ไม่พบข้อความเสียงที่ถอดได้ กรุณาลองพูดใหม่อีกครั้ง")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio transcription timed out", e)
                _uiState.update { it.copy(aiTaskState = AiTaskState.Error("การถอดเสียงหมดเวลา กรุณาลองใหม่อีกครั้ง")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio transcription failed", e)
                _uiState.update { it.copy(aiTaskState = AiTaskState.Error(e.localizedMessage ?: "ไม่สามารถถอดเสียงได้")) }
            }
        }
    }

    // --- Draft Save & Case Formulation Generation ---

    private fun scrubIfEnabled(rawInput: ClinicalInputData): ClinicalInputData {
        val shouldScrub = _uiState.value.vault.autoScrubEnabled
        val scrubbed = if (shouldScrub) {
            rawInput.copy(
                caregiverComplaint = PiiDeidentifier.scrub(rawInput.caregiverComplaint),
                childComplaint = PiiDeidentifier.scrub(rawInput.childComplaint),
                rawNarrative = PiiDeidentifier.scrub(rawInput.rawNarrative),
                voiceTranscript = PiiDeidentifier.scrub(rawInput.voiceTranscript),
                familyContext = PiiDeidentifier.scrub(rawInput.familyContext),
                schoolContext = PiiDeidentifier.scrub(rawInput.schoolContext),
                medicalAndMedHistory = PiiDeidentifier.scrub(rawInput.medicalAndMedHistory),
                developmentalNotes = PiiDeidentifier.scrub(rawInput.developmentalNotes),
                redFlagsNotes = PiiDeidentifier.scrub(rawInput.redFlagsNotes)
            )
        } else {
            rawInput
        }
        return scrubbed.copy(caseCode = scrubbed.caseCode.ifBlank { repository.generateCaseCode() })
    }

    fun saveDraftCase(rawInput: ClinicalInputData) {
        val finalInput = scrubIfEnabled(rawInput)
        viewModelScope.launch {
            val saved = repository.saveCase(
                payload = ClinicalCasePayload(
                    input = finalInput,
                    formulation = null,
                    revisionCount = 0
                )
            )
            _uiState.update {
                it.copy(
                    pendingAttachments = emptyList(),
                    activeTab = MainTab.CASES,
                    selectedCaseId = saved.id,
                    snackbarMessage = "บันทึกแบบร่าง ${saved.caseCode} (เข้ารหัสแล้ว) เรียบร้อย"
                )
            }
        }
    }

    fun analyzeSavedDraft(record: ClinicalCaseRecord) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(aiTaskState = AiTaskState.Working("กำลังวิเคราะห์ Case & Psychodynamic Formulation..."))
            }
            try {
                val formulation = aiService.generateFormulation(
                    input = record.payload.input,
                    attachments = emptyList(),
                    audioBytes = null,
                    onProgressChars = { count ->
                        _uiState.update {
                            it.copy(
                                aiTaskState = AiTaskState.Working(
                                    statusLabel = "กำลังสร้างโครงสร้าง 5Ps / Dynamic Chain / แผนการรักษา...",
                                    receivedChars = count
                                )
                            )
                        }
                    }
                )
                val updatedPayload = record.payload.copy(
                    formulation = formulation,
                    revisionCount = record.payload.revisionCount + 1
                )
                repository.saveCase(id = record.id, createdAt = record.createdAt, payload = updatedPayload)
                _uiState.update {
                    it.copy(
                        aiTaskState = AiTaskState.Idle,
                        snackbarMessage = "วิเคราะห์เคส ${record.caseCode} สำเร็จแล้ว"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Draft analysis timed out", e)
                _uiState.update {
                    it.copy(aiTaskState = AiTaskState.Error("การวิเคราะห์หมดเวลา กรุณาลองใหม่อีกครั้ง"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Draft analysis failed", e)
                _uiState.update {
                    it.copy(aiTaskState = AiTaskState.Error(e.localizedMessage ?: "เกิดข้อผิดพลาดในการวิเคราะห์ข้อมูล"))
                }
            }
        }
    }

    fun analyzeAndSaveNewCase(
        rawInput: ClinicalInputData,
        audioBytes: ByteArray? = null
    ) {
        val attachments = _uiState.value.pendingAttachments
        val finalInput = scrubIfEnabled(rawInput)

        viewModelScope.launch {
            _uiState.update {
                it.copy(aiTaskState = AiTaskState.Working("กำลังวิเคราะห์ Case & Psychodynamic Formulation..."))
            }
            try {
                val formulation = aiService.generateFormulation(
                    input = finalInput,
                    attachments = attachments,
                    audioBytes = audioBytes,
                    onProgressChars = { count ->
                        _uiState.update {
                            it.copy(
                                aiTaskState = AiTaskState.Working(
                                    statusLabel = "กำลังสร้างโครงสร้าง 5Ps / Dynamic Chain / แผนการรักษา...",
                                    receivedChars = count
                                )
                            )
                        }
                    }
                )
                val saved = repository.saveCase(
                    payload = ClinicalCasePayload(
                        input = finalInput,
                        formulation = formulation,
                        revisionCount = 1
                    )
                )
                _uiState.update {
                    it.copy(
                        aiTaskState = AiTaskState.Idle,
                        pendingAttachments = emptyList(),
                        activeTab = MainTab.CASES,
                        selectedCaseId = saved.id,
                        snackbarMessage = "สร้างและเข้ารหัสเคส ${saved.caseCode} สำเร็จแล้ว"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Formulation generation timed out", e)
                _uiState.update {
                    it.copy(
                        aiTaskState = AiTaskState.Error("การวิเคราะห์หมดเวลา กรุณากด 'บันทึกแบบร่าง' เพื่อเก็บข้อมูลไว้ หรือกดลองใหม่อีกครั้ง")
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Formulation generation failed", e)
                _uiState.update {
                    it.copy(aiTaskState = AiTaskState.Error(e.localizedMessage ?: "เกิดข้อผิดพลาดในการวิเคราะห์ข้อมูล"))
                }
            }
        }
    }

    fun updateFormulationManually(record: ClinicalCaseRecord, updated: FormulationResult) {
        viewModelScope.launch {
            val newPayload = record.payload.copy(formulation = updated)
            repository.saveCase(id = record.id, createdAt = record.createdAt, payload = newPayload)
            showMessage("บันทึกการแก้ไขและเข้ารหัสข้อมูลเรียบร้อยแล้ว")
        }
    }

    fun deleteCase(id: String) {
        viewModelScope.launch {
            repository.deleteCase(id)
            _uiState.update {
                it.copy(
                    selectedCaseId = if (it.selectedCaseId == id) null else it.selectedCaseId,
                    snackbarMessage = "ลบเคสอย่างถาวรเรียบร้อยแล้ว"
                )
            }
        }
    }

    // --- Iterative Working Hypothesis Loop ---

    fun addFollowUpAndRefine(
        record: ClinicalCaseRecord,
        scaleName: String,
        scoreText: String,
        observationNote: String
    ) {
        val cleanObs = if (_uiState.value.vault.autoScrubEnabled) PiiDeidentifier.scrub(observationNote) else observationNote
        val newLog = FollowUpLog(
            scaleName = scaleName.trim(),
            scoreText = scoreText.trim(),
            observationNote = cleanObs.trim()
        )
        viewModelScope.launch {
            _uiState.update {
                it.copy(aiTaskState = AiTaskState.Working("กำลังทดสอบและปรับปรุงสมมติฐานจากผลติดตามใหม่..."))
            }
            try {
                val refined = aiService.refineFormulation(
                    existingPayload = record.payload,
                    newFollowUp = newLog,
                    onProgressChars = { count ->
                        _uiState.update {
                            it.copy(
                                aiTaskState = AiTaskState.Working(
                                    statusLabel = "กำลังปรับปรุง Working Hypothesis...",
                                    receivedChars = count
                                )
                            )
                        }
                    }
                )
                val loggedWithSummary = newLog.copy(
                    hypothesisUpdateSummary = refined.hypothesisConfidenceNote.ifBlank {
                        refined.summers4Part.part1SummarizingStatement
                    }
                )
                val updatedPayload = record.payload.copy(
                    formulation = refined,
                    followUps = listOf(loggedWithSummary) + record.payload.followUps,
                    revisionCount = record.payload.revisionCount + 1
                )
                repository.saveCase(id = record.id, createdAt = record.createdAt, payload = updatedPayload)
                _uiState.update {
                    it.copy(
                        aiTaskState = AiTaskState.Idle,
                        snackbarMessage = "อัปเดต Working Hypothesis ครั้งที่ ${updatedPayload.revisionCount} สำเร็จ"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Refinement timed out", e)
                _uiState.update { it.copy(aiTaskState = AiTaskState.Error("การปรับปรุงสมมติฐานหมดเวลา กรุณาลองใหม่")) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Refinement failed", e)
                _uiState.update { it.copy(aiTaskState = AiTaskState.Error(e.localizedMessage ?: "ไม่สามารถปรับปรุงสมมติฐานได้")) }
            }
        }
    }

    // --- Interactive Q&A Consultation ---

    fun askConsultationQuestion(record: ClinicalCaseRecord, question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank() || _uiState.value.isChatSending) return
        val safeQuestion = if (_uiState.value.vault.autoScrubEnabled) PiiDeidentifier.scrub(trimmed) else trimmed
        val userMsg = ChatMessage(role = "user", content = safeQuestion)
        val priorHistory = record.payload.chatHistory

        viewModelScope.launch {
            _uiState.update { it.copy(isChatSending = true, streamingChatReply = "") }
            try {
                var finalReply = ""
                aiService.streamCaseConsultation(
                    payload = record.payload,
                    history = priorHistory,
                    userQuestion = safeQuestion
                ).collect { partial ->
                    finalReply = partial
                    _uiState.update { it.copy(streamingChatReply = partial) }
                }
                if (finalReply.isNotBlank()) {
                    val modelMsg = ChatMessage(role = "model", content = finalReply)
                    val updatedPayload = record.payload.copy(
                        chatHistory = priorHistory + userMsg + modelMsg
                    )
                    repository.saveCase(id = record.id, createdAt = record.createdAt, payload = updatedPayload)
                } else {
                    showMessage("ไม่ได้รับคำตอบจาก AI กรุณาลองใหม่อีกครั้ง")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Consultation chat timed out", e)
                showMessage("การตอบคำถามหมดเวลา กรุณาลองใหม่อีกครั้ง")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Consultation chat failed", e)
                showMessage(e.localizedMessage ?: "เกิดข้อผิดพลาดในการสนทนากับ AI")
            } finally {
                _uiState.update { it.copy(isChatSending = false, streamingChatReply = null) }
            }
        }
    }

    // --- Export & Encrypted Backup ---

    fun exportReport(record: ClinicalCaseRecord, type: ExportReportType) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val (file, mime, title) = when (type) {
                    ExportReportType.FULL_CLINICAL_PDF -> Triple(
                        ReportExporter.exportFullClinicalPdf(ctx, record),
                        "application/pdf",
                        "MindForm Report — ${record.caseCode}"
                    )
                    ExportReportType.CONSULTATION_LETTER_PDF -> Triple(
                        ReportExporter.exportConsultationLetterPdf(ctx, record),
                        "application/pdf",
                        "Consultation Summary — ${record.caseCode}"
                    )
                    ExportReportType.MARKDOWN_TEXT -> Triple(
                        ReportExporter.exportMarkdownReport(ctx, record),
                        "text/markdown",
                        "MindForm Summary — ${record.caseCode}"
                    )
                }
                suppressNextAutoLock()
                ReportExporter.shareFile(ctx, file, mime, title)
            } catch (e: Exception) {
                Log.e(TAG, "Export failed", e)
                showMessage(e.localizedMessage ?: "ส่งออกรายงานไม่สำเร็จ")
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun exportEncryptedVaultBackup(passphrase: String) {
        if (passphrase.length < 6) {
            showMessage("กรุณาตั้งรหัสผ่านไฟล์สำรองอย่างน้อย 6 ตัวอักษร")
            return
        }
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val encryptedBundle = repository.exportEncryptedBackup(passphrase)
                val file = ReportExporter.writeEncryptedBackupFile(ctx, encryptedBundle)
                suppressNextAutoLock()
                ReportExporter.shareFile(
                    ctx,
                    file,
                    "application/octet-stream",
                    "MindForm Encrypted Vault Backup (.mfenc)"
                )
            } catch (e: Exception) {
                Log.e(TAG, "Encrypted backup export failed", e)
                showMessage(e.localizedMessage ?: "ส่งออกไฟล์สำรองไม่สำเร็จ")
            } finally {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
    }

    fun importEncryptedVaultBackup(uri: Uri, passphrase: String) {
        if (passphrase.length < 6) {
            showMessage("กรุณากรอกรหัสผ่านอย่างน้อย 6 ตัวอักษร")
            return
        }
        viewModelScope.launch {
            try {
                val text = getApplication<Application>().contentResolver.openInputStream(uri)
                    ?.use { it.readBytes().toString(Charsets.UTF_8) }
                    ?: error("ไม่สามารถอ่านไฟล์สำรองได้")
                val count = repository.importEncryptedBackup(text, passphrase)
                showMessage("นำเข้าเคสที่เข้ารหัสสำเร็จจำนวน $count เคส")
            } catch (e: Exception) {
                Log.e(TAG, "Backup import failed", e)
                showMessage("รหัสผ่านไม่ถูกต้องหรือไฟล์สำรองเสียหาย")
            }
        }
    }
}
