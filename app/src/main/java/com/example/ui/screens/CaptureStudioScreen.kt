package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.AttachedDocumentPayload
import com.example.data.AgeBand
import com.example.data.ClinicalInputData
import com.example.data.InputMode
import com.example.security.PiiDeidentifier
import com.example.ui.AiTaskState
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.EncryptionBadge
import com.example.ui.components.VoiceCaptureController
import com.example.ui.theme.AlertContainer
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AmberCaution
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageProtective

private enum class PendingVoiceAction { DICTATE, RECORD }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptureStudioScreen(
    attachments: List<AttachedDocumentPayload>,
    autoScrubEnabled: Boolean,
    aiTaskState: AiTaskState,
    onSuppressNextAutoLock: () -> Unit,
    onAddDocumentUri: (Uri) -> Unit,
    onRemoveAttachment: (AttachedDocumentPayload) -> Unit,
    onTranscribeAudio: (ByteArray, (String) -> Unit) -> Unit,
    onSaveDraft: (ClinicalInputData) -> Unit,
    onAnalyzeCase: (ClinicalInputData, ByteArray?) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val voiceController = remember(context) { VoiceCaptureController(context) }

    DisposableEffect(Unit) {
        onDispose { voiceController.release() }
    }

    var selectedMode by remember { mutableStateOf(InputMode.TEXT) }
    var caseCode by remember { mutableStateOf("") }
    var pseudonym by remember { mutableStateOf("") }
    var ageYears by remember { mutableStateOf("") }
    var ageBand by remember { mutableStateOf(AgeBand.SCHOOL_6_12) }
    var sex by remember { mutableStateOf("") }
    var caregiverComplaint by remember { mutableStateOf("") }
    var childComplaint by remember { mutableStateOf("") }
    var rawNarrative by remember { mutableStateOf("") }
    var voiceTranscript by remember { mutableStateOf("") }
    var developmentalNotes by remember { mutableStateOf("") }
    var familyContext by remember { mutableStateOf("") }
    var schoolContext by remember { mutableStateOf("") }
    var medicalHistory by remember { mutableStateOf("") }
    var redFlagsNotes by remember { mutableStateOf("") }

    var isDictating by remember { mutableStateOf(false) }
    var partialSpeech by remember { mutableStateOf("") }
    var isRecordingAudio by remember { mutableStateOf(false) }
    var capturedAudioBytes by remember { mutableStateOf<ByteArray?>(null) }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var pendingVoiceAction by remember { mutableStateOf<PendingVoiceAction?>(null) }

    fun startDictationNow() {
        voiceNotice = null
        isDictating = true
        voiceController.startSpeechDictation(
            onPartial = { partialSpeech = it },
            onFinal = { finalText ->
                voiceTranscript = if (voiceTranscript.isBlank()) finalText
                else "$voiceTranscript\n$finalText"
                partialSpeech = ""
            },
            onError = { msg -> voiceNotice = msg },
            onEnd = { isDictating = false }
        )
    }

    fun startRecordingNow() {
        runCatching {
            voiceController.startAudioRecording()
            isRecordingAudio = true
            voiceNotice = "กำลังบันทึกเสียงเล่าเคส... (ไฟล์ชั่วคราวจะถูกลบทิ้งทันทีหลังวิเคราะห์)"
        }.onFailure {
            voiceNotice = "ไม่สามารถเริ่มบันทึกเสียงได้: ${it.localizedMessage}"
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingVoiceAction
        pendingVoiceAction = null
        if (!granted) {
            voiceNotice = "จำเป็นต้องอนุญาตสิทธิ์ไมโครโฟนเพื่อใช้งานการพูดบันทึก"
        } else {
            when (action) {
                PendingVoiceAction.DICTATE -> startDictationNow()
                PendingVoiceAction.RECORD -> startRecordingNow()
                null -> voiceNotice = "ได้รับสิทธิ์ไมโครโฟนแล้ว"
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onAddDocumentUri(uri)
    }

    fun requestMicAndRun(action: PendingVoiceAction) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            when (action) {
                PendingVoiceAction.DICTATE -> startDictationNow()
                PendingVoiceAction.RECORD -> startRecordingNow()
            }
        } else {
            pendingVoiceAction = action
            onSuppressNextAutoLock()
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun buildCurrentInput(): ClinicalInputData = ClinicalInputData(
        caseCode = caseCode.trim(),
        pseudonym = pseudonym.trim(),
        ageYears = ageYears.trim(),
        ageBand = ageBand,
        sex = sex.trim(),
        caregiverComplaint = caregiverComplaint.trim(),
        childComplaint = childComplaint.trim(),
        rawNarrative = rawNarrative.trim(),
        voiceTranscript = voiceTranscript.trim(),
        developmentalNotes = developmentalNotes.trim(),
        familyContext = familyContext.trim(),
        schoolContext = schoolContext.trim(),
        medicalAndMedHistory = medicalHistory.trim(),
        redFlagsNotes = redFlagsNotes.trim(),
        inputMode = selectedMode
    )

    val combinedText = "$caregiverComplaint\n$childComplaint\n$rawNarrative\n$voiceTranscript\n$familyContext\n$schoolContext"
    val piiScan = remember(combinedText) { PiiDeidentifier.scan(combinedText) }

    val hasAnyContent = rawNarrative.isNotBlank() ||
        caregiverComplaint.isNotBlank() ||
        childComplaint.isNotBlank() ||
        voiceTranscript.isNotBlank() ||
        attachments.isNotEmpty() ||
        capturedAudioBytes != null

    val isBusy = aiTaskState is AiTaskState.Working
    val canAnalyze = !isBusy && hasAnyContent
    val canSaveDraft = !isBusy && (
        rawNarrative.isNotBlank() ||
            caregiverComplaint.isNotBlank() ||
            childComplaint.isNotBlank() ||
            voiceTranscript.isNotBlank() ||
            pseudonym.isNotBlank()
        )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "วิเคราะห์เคสใหม่",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "เลือกพิมพ์ข้อมูล พูดบันทึก หรืออัปโหลดเอกสารเพื่อให้ AI สรุปตามแบบฟอร์ม Case & Psychodynamic Formulation",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    EncryptionBadge(label = if (autoScrubEnabled) "ปิดบัง PII อัตโนมัติ + AES-256-GCM" else "เข้ารหัส AES-256-GCM")
                }
            }

            // 3-Mode Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeSelectTab(
                        label = "พิมพ์ข้อมูล",
                        icon = Icons.Filled.Keyboard,
                        selected = selectedMode == InputMode.TEXT,
                        onClick = { selectedMode = InputMode.TEXT },
                        tag = "mode_text_tab",
                        modifier = Modifier.weight(1f)
                    )
                    ModeSelectTab(
                        label = "พูดบันทึก",
                        icon = Icons.Filled.Mic,
                        selected = selectedMode == InputMode.VOICE,
                        onClick = { selectedMode = InputMode.VOICE },
                        tag = "mode_voice_tab",
                        modifier = Modifier.weight(1f)
                    )
                    ModeSelectTab(
                        label = "แนบไฟล์",
                        icon = Icons.Filled.UploadFile,
                        selected = selectedMode == InputMode.FILE,
                        onClick = { selectedMode = InputMode.FILE },
                        tag = "mode_file_tab",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // De-identification Banner if PII found
            if (piiScan.hasFindings) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmberContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberCaution.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = AmberCaution)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "ตรวจพบข้อมูลส่วนบุคคล ${piiScan.totalFindings} รายการ",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmberCaution,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (autoScrubEnabled) "ระบบจะปิดบังเลขบัตร เบอร์โทร อีเมล และ HN อัตโนมัติก่อนส่งวิเคราะห์"
                                    else "แนะนำให้ปิดบังข้อมูลระบุตัวตนก่อนวิเคราะห์",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    rawNarrative = PiiDeidentifier.scrub(rawNarrative)
                                    voiceTranscript = PiiDeidentifier.scrub(voiceTranscript)
                                    caregiverComplaint = PiiDeidentifier.scrub(caregiverComplaint)
                                    childComplaint = PiiDeidentifier.scrub(childComplaint)
                                    familyContext = PiiDeidentifier.scrub(familyContext)
                                    schoolContext = PiiDeidentifier.scrub(schoolContext)
                                }
                            ) {
                                Text("ปิดบังทันที")
                            }
                        }
                    }
                }
            }

            // De-identified patient profile
            item {
                ClinicalSectionCard(
                    title = "ข้อมูลระบุตัวตนแบบปกปิด (De-identified)",
                    subtitle = "หลีกเลี่ยงชื่อ-นามสกุลจริง ใช้รหัสเคสหรือนามแฝงแทน"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = caseCode,
                            onValueChange = { caseCode = it },
                            label = { Text("รหัสเคส (ไม่บังคับ)") },
                            placeholder = { Text("เช่น MF-104") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pseudonym,
                            onValueChange = { pseudonym = it },
                            label = { Text("นามแฝง") },
                            placeholder = { Text("เช่น น้องเอ") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ageYears,
                            onValueChange = { ageYears = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("อายุ (ปี)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sex,
                            onValueChange = { sex = it },
                            label = { Text("เพศ/อัตลักษณ์") },
                            placeholder = { Text("เช่น ชาย / หญิง") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "ช่วงพัฒนาการ (สำหรับ Chronology Rule)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AgeBand.entries.forEach { band ->
                            FilterChip(
                                selected = ageBand == band,
                                onClick = { ageBand = band },
                                label = { Text(band.labelTh, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            // Mode-specific section
            item {
                when (selectedMode) {
                    InputMode.TEXT -> {
                        ClinicalSectionCard(
                            title = "บันทึกข้อมูลคลินิก (Two Chief Complaints & ประวัติ)",
                            subtitle = "แยกมุมมองผู้ใหญ่กับเด็ก และใส่รายละเอียดได้ตามต้องการ"
                        ) {
                            OutlinedTextField(
                                value = caregiverComplaint,
                                onValueChange = { caregiverComplaint = it },
                                label = { Text("อาการนำมุมผู้ปกครอง / ครู (Adult perspective)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("caregiver_complaint_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = childComplaint,
                                onValueChange = { childComplaint = it },
                                label = { Text("อาการนำมุมเด็ก / วัยรุ่น (Child perspective)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth().testTag("child_complaint_input")
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = rawNarrative,
                                onValueChange = { rawNarrative = it },
                                label = { Text("ประวัติการเจ็บป่วย / ข้อสังเกตคลินิกทั้งหมด") },
                                placeholder = { Text("วางบันทึกซักประวัติ อารมณ์ พฤติกรรม เหตุการณ์กระตุ้น ผลการเรียน หรือข้อสังเกตในห้องตรวจ...") },
                                minLines = 5,
                                modifier = Modifier.fillMaxWidth().testTag("raw_narrative_input")
                            )
                        }
                    }

                    InputMode.VOICE -> {
                        VoiceCapturePanel(
                            isDictating = isDictating,
                            isRecordingAudio = isRecordingAudio,
                            partialSpeech = partialSpeech,
                            voiceTranscript = voiceTranscript,
                            hasRecordedAudio = capturedAudioBytes != null,
                            notice = voiceNotice,
                            onTranscriptChange = { voiceTranscript = it },
                            onToggleDictation = {
                                if (isDictating) {
                                    voiceController.stopSpeechDictation()
                                    isDictating = false
                                    partialSpeech = ""
                                } else {
                                    requestMicAndRun(PendingVoiceAction.DICTATE)
                                }
                            },
                            onToggleAudioRecord = {
                                if (isRecordingAudio) {
                                    val bytes = voiceController.stopAudioRecordingAndReadBytes()
                                    isRecordingAudio = false
                                    capturedAudioBytes = bytes
                                    voiceNotice = if (bytes != null) {
                                        "บันทึกเสียงสำเร็จ (${bytes.size / 1024} KB) สามารถกดถอดเสียงหรือส่งวิเคราะห์โดยตรงได้ทันที"
                                    } else {
                                        "ไม่พบข้อมูลเสียงที่บันทึกได้"
                                    }
                                } else {
                                    requestMicAndRun(PendingVoiceAction.RECORD)
                                }
                            },
                            onTranscribeWithAi = {
                                val bytes = capturedAudioBytes ?: return@VoiceCapturePanel
                                onTranscribeAudio(bytes) { text ->
                                    voiceTranscript = if (voiceTranscript.isBlank()) text
                                    else "$voiceTranscript\n$text"
                                }
                            },
                            onDiscardAudio = {
                                capturedAudioBytes = null
                                voiceNotice = "ลบไฟล์เสียงชั่วคราวแล้ว"
                            }
                        )
                    }

                    InputMode.FILE -> {
                        ClinicalSectionCard(
                            title = "อัปโหลดเอกสาร / รูปภาพโน้ตเพื่อวิเคราะห์",
                            subtitle = "รองรับ PDF, TXT, รูปภาพสแกน หรือไฟล์เสียง (สูงสุด 14 MB ต่อไฟล์)"
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSuppressNextAutoLock()
                                    documentPickerLauncher.launch(
                                        arrayOf("application/pdf", "text/plain", "image/*", "audio/*")
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("upload_document_button")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("เลือกไฟล์จากเครื่อง (ไม่ขอสิทธิ์เข้าถึงคลังภาพทั้งหมด)")
                            }

                            if (attachments.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                attachments.forEach { doc ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Description,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    doc.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    doc.mimeType,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onRemoveAttachment(doc) }) {
                                                Icon(Icons.Filled.Close, contentDescription = "ลบไฟล์แนบ")
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = rawNarrative,
                                onValueChange = { rawNarrative = it },
                                label = { Text("คำอธิบายเพิ่มเติม / คำถามที่ต้องการเน้น (ไม่บังคับ)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Optional Structured Context
            item {
                ClinicalSectionCard(
                    title = "บริบทเพิ่มเติม (เสริมความแม่นยำ BPS × 5Ps)",
                    subtitle = "ข้อมูลไม่บังคับ ช่วยให้ AI แยก Nondynamic, Family และ School ชัดเจนขึ้น"
                ) {
                    OutlinedTextField(
                        value = medicalHistory,
                        onValueChange = { medicalHistory = it },
                        label = { Text("ปัจจัยชีวภาพ / โรคทางกาย / ยาที่ใช้ (Bio Step 1)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = developmentalNotes,
                        onValueChange = { developmentalNotes = it },
                        label = { Text("ประวัติพัฒนาการ / Temperament / ครรภ์และคลอด") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = familyContext,
                        onValueChange = { familyContext = it },
                        label = { Text("บริบทครอบครัว (Family & Attachment)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = schoolContext,
                        onValueChange = { schoolContext = it },
                        label = { Text("บริบทโรงเรียน / เพื่อน / Bullying / สื่อ") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = redFlagsNotes,
                        onValueChange = { redFlagsNotes = it },
                        label = { Text("สัญญาณอันตราย (Red Flags) หากพบ") },
                        minLines = 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Attached media summary strip
            if (attachments.isNotEmpty() || capturedAudioBytes != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SageContainer.copy(alpha = 0.7f)
                    ) {
                        val summaryParts = buildList {
                            if (attachments.isNotEmpty()) add("ไฟล์แนบ ${attachments.size} รายการ")
                            if (capturedAudioBytes != null) add("เสียงบันทึก ${(capturedAudioBytes?.size ?: 0) / 1024} KB")
                        }
                        Text(
                            "พร้อมส่งวิเคราะห์ร่วมกัน: ${summaryParts.joinToString(" • ")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SageProtective,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // AI Working / Error state
            item {
                AnimatedVisibility(visible = aiTaskState is AiTaskState.Working) {
                    val state = aiTaskState as? AiTaskState.Working
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
                                strokeWidth = 3.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    state?.statusLabel ?: "กำลังวิเคราะห์...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if ((state?.receivedChars ?: 0) > 0) {
                                    Text(
                                        "รับข้อมูลแล้ว ${state?.receivedChars} ตัวอักษร",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }
                AnimatedVisibility(visible = aiTaskState is AiTaskState.Error) {
                    val state = aiTaskState as? AiTaskState.Error
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = AlertContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state?.message ?: "เกิดข้อผิดพลาด",
                                style = MaterialTheme.typography.bodySmall,
                                color = AlertCrimson,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissError) {
                                Icon(Icons.Filled.Close, contentDescription = "ปิดแจ้งเตือน", tint = AlertCrimson)
                            }
                        }
                    }
                }
            }

            // Actions: Analyze + Save Encrypted Draft
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onAnalyzeCase(buildCurrentInput(), capturedAudioBytes) },
                        enabled = canAnalyze,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("analyze_formulation_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "สร้าง Case & Psychodynamic Formulation",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    OutlinedButton(
                        onClick = { onSaveDraft(buildCurrentInput()) },
                        enabled = canSaveDraft,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_draft_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("บันทึกแบบร่างเข้ารหัสไว้ก่อน (ไม่ต้องใช้อินเทอร์เน็ต)")
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ModeSelectTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VoiceCapturePanel(
    isDictating: Boolean,
    isRecordingAudio: Boolean,
    partialSpeech: String,
    voiceTranscript: String,
    hasRecordedAudio: Boolean,
    notice: String?,
    onTranscriptChange: (String) -> Unit,
    onToggleDictation: () -> Unit,
    onToggleAudioRecord: () -> Unit,
    onTranscribeWithAi: () -> Unit,
    onDiscardAudio: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulseScale"
    )

    ClinicalSectionCard(
        title = "พูดบันทึกประวัติ / เล่าเคส",
        subtitle = "รองรับทั้งการถอดเสียงสดภาษาไทย และการอัดเสียงส่งให้ AI วิเคราะห์โดยตรง"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onToggleDictation,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .then(if (isDictating) Modifier.scale(pulseScale) else Modifier)
                    .testTag("speech_dictation_button")
            ) {
                Icon(if (isDictating) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isDictating) "หยุดพูด" else "พูดแปลงข้อความ")
            }

            OutlinedButton(
                onClick = onToggleAudioRecord,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .then(if (isRecordingAudio) Modifier.scale(pulseScale) else Modifier)
                    .testTag("audio_record_button")
            ) {
                Icon(
                    if (isRecordingAudio) Icons.Filled.Stop else Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = if (isRecordingAudio) AlertCrimson else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(6.dp))
                Text(if (isRecordingAudio) "หยุดอัดเสียง" else "อัดเสียงเล่าเคส")
            }
        }

        if (partialSpeech.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Text(
                    "กำลังฟัง: $partialSpeech",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                )
            }
        }

        if (!notice.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(notice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }

        if (hasRecordedAudio) {
            Spacer(Modifier.height(10.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = SageContainer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "มีไฟล์เสียงพร้อมวิเคราะห์",
                        style = MaterialTheme.typography.labelMedium,
                        color = SageProtective,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = onTranscribeWithAi) {
                        Text("ถอดเสียงด้วย AI")
                    }
                    IconButton(onClick = onDiscardAudio) {
                        Icon(Icons.Filled.Close, contentDescription = "ลบเสียงที่บันทึก")
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = voiceTranscript,
            onValueChange = onTranscriptChange,
            label = { Text("ข้อความจากการพูดบันทึก (แก้ไขเพิ่มเติมได้)") },
            minLines = 4,
            modifier = Modifier.fillMaxWidth().testTag("voice_transcript_input")
        )
    }
}
