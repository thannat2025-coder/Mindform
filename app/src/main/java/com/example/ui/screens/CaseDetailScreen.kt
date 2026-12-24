package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ClinicalCaseRecord
import com.example.data.FormulationResult
import com.example.export.ExportReportType
import com.example.ui.AiTaskState
import com.example.ui.components.Bps5PsMatrixView
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.DynamicChainVisualizer
import com.example.ui.components.EncryptionBadge
import com.example.ui.components.LabeledDetailBlock
import com.example.ui.components.MalanTrianglesCard
import com.example.ui.components.VoiceCaptureController
import com.example.ui.components.WorkflowRibbon
import com.example.ui.theme.AlertContainer
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.IndigoPlan
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PlumTertiary
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageProtective
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TealReview
import com.example.ui.theme.TerracottaSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaseDetailScreen(
    record: ClinicalCaseRecord,
    aiTaskState: AiTaskState,
    streamingChatReply: String?,
    isChatSending: Boolean,
    onSuppressNextAutoLock: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismissAiError: () -> Unit,
    onAnalyzeDraft: () -> Unit,
    onBack: () -> Unit,
    onExport: (ExportReportType) -> Unit,
    onDelete: () -> Unit,
    onUpdateFormulation: (FormulationResult) -> Unit,
    onAskQuestion: (String) -> Unit,
    onAddFollowUpAndRefine: (scaleName: String, score: String, observation: String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var workflowStep by remember { mutableIntStateOf(0) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showFollowUpDialog by remember { mutableStateOf(false) }

    val formulation = record.payload.formulation
    val tabs = listOf("ภาพรวม", "4 ขั้นตอน", "กลไกจิต", "BPS×5Ps", "ถามต่อ & Loop")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("case_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "กลับไปหน้ารายการเคส")
                    }
                },
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = record.caseCode,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• ${record.ageBand.labelTh}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = record.payload.input.pseudonym.ifBlank { "เคสผู้ป่วยเด็ก/วัยรุ่น" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (formulation != null) {
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_formulation_button")) {
                            Icon(Icons.Filled.Edit, contentDescription = "แก้ไขสมมติฐาน")
                        }
                    }
                    IconButton(onClick = { showExportSheet = true }, modifier = Modifier.testTag("export_report_button")) {
                        Icon(Icons.Filled.Share, contentDescription = "ส่งออกรายงาน")
                    }
                    IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.testTag("delete_case_button")) {
                        Icon(Icons.Filled.Delete, contentDescription = "ลบเคสนี้", tint = AlertCrimson)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("detail_tab_$idx")
                    )
                }
            }

            if (aiTaskState is AiTaskState.Working) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = if (aiTaskState.receivedChars > 0) {
                                "${aiTaskState.statusLabel} (${aiTaskState.receivedChars} ตัวอักษร)"
                            } else {
                                aiTaskState.statusLabel
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (aiTaskState is AiTaskState.Error) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = AlertContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = aiTaskState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissAiError) {
                            Icon(Icons.Filled.Close, contentDescription = "ปิดแจ้งเตือน", tint = AlertCrimson)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 800.dp)
                    .fillMaxWidth()
            ) {
                when {
                    selectedTab == 4 -> AskAndLoopTab(
                        record = record,
                        streamingReply = streamingChatReply,
                        isSending = isChatSending,
                        onSuppressNextAutoLock = onSuppressNextAutoLock,
                        onSendQuestion = onAskQuestion,
                        onOpenFollowUpDialog = { showFollowUpDialog = true }
                    )
                    formulation == null -> DraftCaseOverview(
                        record = record,
                        isBusy = aiTaskState is AiTaskState.Working,
                        onAnalyzeDraft = onAnalyzeDraft
                    )
                    selectedTab == 0 -> OverviewTab(
                        record = record,
                        formulation = formulation,
                        onOpenExport = { showExportSheet = true },
                        onShowMessage = onShowMessage
                    )
                    selectedTab == 1 -> WorkflowTab(
                        formulation = formulation,
                        selectedStep = workflowStep,
                        onSelectStep = { workflowStep = it }
                    )
                    selectedTab == 2 -> DynamicTab(formulation = formulation)
                    selectedTab == 3 -> MatrixAndSummersTab(formulation = formulation)
                }
            }
        }
    }

    if (showExportSheet) {
        ExportReportSheet(
            caseCode = record.caseCode,
            onSelectExport = onExport,
            onDismiss = { showExportSheet = false }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("ลบเคส ${record.caseCode} ถาวร?") },
            text = { Text("ข้อมูลที่เข้ารหัสทั้งหมดของเคสนี้รวมถึงประวัติแชทและบันทึกติดตามจะถูกลบออกจากเครื่องและไม่สามารถกู้คืนได้") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    }
                ) {
                    Text("ลบถาวร", color = AlertCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("ยกเลิก") }
            }
        )
    }

    if (showEditDialog && formulation != null) {
        EditFormulationDialog(
            formulation = formulation,
            onSave = { updated ->
                onUpdateFormulation(updated)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showFollowUpDialog) {
        AddFollowUpDialog(
            onConfirm = { scale, score, note ->
                onAddFollowUpAndRefine(scale, score, note)
                showFollowUpDialog = false
            },
            onDismiss = { showFollowUpDialog = false }
        )
    }
}

@Composable
private fun DraftCaseOverview(
    record: ClinicalCaseRecord,
    isBusy: Boolean,
    onAnalyzeDraft: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EncryptionBadge(label = "แบบร่างเข้ารหัส • AES-256-GCM")
        }
        item {
            ClinicalSectionCard(
                title = "เคสแบบร่างรอการวิเคราะห์ด้วย AI",
                subtitle = "ข้อมูลของคุณถูกเข้ารหัสเก็บไว้ในเครื่องอย่างปลอดภัยแล้ว",
                accentColor = TerracottaSecondary
            ) {
                LabeledDetailBlock("มุมมองผู้ปกครอง/ครู", record.payload.input.caregiverComplaint, TerracottaSecondary)
                LabeledDetailBlock("มุมมองเด็ก/วัยรุ่น", record.payload.input.childComplaint, TealPrimary)
                LabeledDetailBlock("ข้อมูลบันทึก", record.payload.input.rawNarrative, TealPrimary)
                LabeledDetailBlock("ข้อความถอดเสียง", record.payload.input.voiceTranscript, TealReview)
                LabeledDetailBlock("บริบทครอบครัว", record.payload.input.familyContext, PlumTertiary)
                LabeledDetailBlock("บริบทโรงเรียน", record.payload.input.schoolContext, TealReview)
                LabeledDetailBlock("ปัจจัยชีวภาพและยา", record.payload.input.medicalAndMedHistory, TealPrimary)
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onAnalyzeDraft,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("analyze_saved_draft_button")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("วิเคราะห์สร้าง Case Formulation ด้วย AI ตอนนี้")
                }
            }
        }
    }
}

@Composable
private fun OverviewTab(
    record: ClinicalCaseRecord,
    formulation: FormulationResult,
    onOpenExport: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EncryptionBadge(label = "Rev ${record.payload.revisionCount} • AES-256-GCM")
                if (formulation.generatedByModel.isNotBlank()) {
                    Text(
                        formulation.generatedByModel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (formulation.redFlagsDetected.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AlertContainer,
                    border = androidx.compose.foundation.BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(18.dp))
                            Text("สัญญาณอันตราย (Red Flags)", style = MaterialTheme.typography.titleSmall, color = AlertCrimson, fontWeight = FontWeight.Bold)
                        }
                        formulation.redFlagsDetected.forEach { flag ->
                            Text("• $flag", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        item {
            ClinicalSectionCard(
                title = "Focus Question (แก่นหลักของการทำความเข้าใจ)",
                subtitle = "Formulating ≠ Reporting • ภาษาสมมติฐานที่ปรับแก้ได้",
                accentColor = TealPrimary
            ) {
                Text(
                    text = formulation.focusQuestion.ifBlank { "—" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        item {
            ClinicalSectionCard(
                title = "เป้าหมายการรักษาเร่งด่วน (Top 2–3 Priority Targets)",
                accentColor = SageProtective
            ) {
                formulation.priorityTargets.forEachIndexed { idx, target ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SageContainer
                        ) {
                            Text(
                                "${idx + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SageProtective,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = target,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            ClinicalSectionCard(
                title = "Two Chief Complaints & บริบทระบบนิเวศ",
                accentColor = TerracottaSecondary
            ) {
                LabeledDetailBlock("มุมผู้ปกครอง / ครู (Adult Perspective)", formulation.twoChiefAdultPerspective, TerracottaSecondary)
                LabeledDetailBlock("มุมเด็ก / วัยรุ่น (Child Perspective)", formulation.twoChiefChildPerspective, TealPrimary)
                LabeledDetailBlock("Canary in the Coal Mine", formulation.canaryInCoalMineNote, PlumTertiary)
            }
        }

        item {
            ClinicalSectionCard(
                title = "ร่างจดหมายสื่อสาร (Consultation Letter)",
                subtitle = "เหมาะสำหรับประสานงานโรงเรียนหรือผู้ปกครองโดยไม่ตีตรา",
                accentColor = SageProtective
            ) {
                val letter = formulation.treatmentPlan.sharingConsultationLetter.ifBlank { "—" }
                Text(text = letter, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Consultation Letter", letter))
                            onShowMessage("คัดลอกข้อความ Consultation Letter แล้ว")
                        },
                        enabled = formulation.treatmentPlan.sharingConsultationLetter.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("คัดลอก")
                    }
                    OutlinedButton(onClick = onOpenExport, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ส่งออก PDF")
                    }
                }
            }
        }

        if (formulation.hypothesisConfidenceNote.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("ข้อจำกัดข้อมูล & สมมติฐานทางเลือก", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(formulation.hypothesisConfidenceNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun WorkflowTab(
    formulation: FormulationResult,
    selectedStep: Int,
    onSelectStep: (Int) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WorkflowRibbon(selectedStep = selectedStep, onSelectStep = onSelectStep)
        }
        when (selectedStep) {
            0 -> item {
                ClinicalSectionCard(title = "STEP 1: DESCRIBE", subtitle = "แยกปัญหา 5 มิติ & The Person 5 ด้าน", accentColor = TealPrimary) {
                    LabeledDetailBlock("Cognitive (ความคิด)", formulation.presenting5Dim.cognitive, TealPrimary)
                    LabeledDetailBlock("Emotional (อารมณ์)", formulation.presenting5Dim.emotional, TealPrimary)
                    LabeledDetailBlock("Behavioral (พฤติกรรม)", formulation.presenting5Dim.behavioral, TealPrimary)
                    LabeledDetailBlock("Physical (ร่างกาย)", formulation.presenting5Dim.physical, TealPrimary)
                    LabeledDetailBlock("Interpersonal (สัมพันธภาพ)", formulation.presenting5Dim.interpersonal, TealPrimary)
                    Spacer(Modifier.height(8.dp))
                    Text("The Person (5 ด้าน)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LabeledDetailBlock("Self & Esteem", formulation.person5Domains.selfAndEsteem, TealPrimary)
                    LabeledDetailBlock("Relationships", formulation.person5Domains.relationships, TealPrimary)
                    LabeledDetailBlock("Adapting & Defenses", formulation.person5Domains.adaptingDefenses, TealPrimary)
                    LabeledDetailBlock("Cognition / Mentalization", formulation.person5Domains.cognitionMentalization, TealPrimary)
                    LabeledDetailBlock("Work & Play", formulation.person5Domains.workAndPlay, TealPrimary)
                }
            }
            1 -> item {
                ClinicalSectionCard(title = "STEP 2: REVIEW", subtitle = "พัฒนาการตามลำดับเวลา (Nature × Nurture)", accentColor = TealReview) {
                    LabeledDetailBlock("Prenatal & Temperament", formulation.developmentalReview.prenatalAndTemperament, TealReview)
                    LabeledDetailBlock("0–3 ปี (Dyadic)", formulation.developmentalReview.stage0To3Dyadic, TealReview)
                    LabeledDetailBlock("3–6 ปี (Triadic)", formulation.developmentalReview.stage3To6Triadic, TealReview)
                    LabeledDetailBlock("6–12 ปี (ทักษะ & เพื่อน)", formulation.developmentalReview.stage6To12SchoolPeers, TealReview)
                    LabeledDetailBlock("13–18 ปี (Identity & สื่อ)", formulation.developmentalReview.stage13To18Identity, TealReview)
                    LabeledDetailBlock("Chronology Rule (Global vs Circumscribed)", formulation.developmentalReview.chronologyInterpretation, TerracottaSecondary)
                }
            }
            2 -> item {
                ClinicalSectionCard(title = "STEP 3: LINK", subtitle = "6 Organizing Ideas (Cabaniss et al.)", accentColor = PlumTertiary) {
                    LabeledDetailBlock("1. Trauma & Complex Stress", formulation.cabaniss6Ideas.traumaAndStress, PlumTertiary)
                    LabeledDetailBlock("2. Early Cognitive/Emotional Difficulties", formulation.cabaniss6Ideas.earlyCogEmoDifficulties, PlumTertiary)
                    LabeledDetailBlock("3. Conflict & Defense", formulation.cabaniss6Ideas.conflictAndDefense, PlumTertiary)
                    LabeledDetailBlock("4. Object Relations", formulation.cabaniss6Ideas.objectRelations, PlumTertiary)
                    LabeledDetailBlock("5. Development of Self", formulation.cabaniss6Ideas.developmentOfSelf, PlumTertiary)
                    LabeledDetailBlock("6. Attachment & Mentalization", formulation.cabaniss6Ideas.attachmentAndMentalization, PlumTertiary)
                    LabeledDetailBlock("เชื่อม Nondynamic ↔ Dynamic", formulation.cabaniss6Ideas.nondynamicDynamicLink, TealPrimary)
                    LabeledDetailBlock("ทฤษฎี CBT / ABC / Social Learning / CPS", formulation.cognitiveBehavioralSocialNotes, TerracottaSecondary)
                }
            }
            3 -> item {
                ClinicalSectionCard(title = "STEP 4: PREDICT & PLAN", subtitle = "Tailored Treatment Plan & Four Perspectives", accentColor = IndigoPlan) {
                    LabeledDetailBlock("Biological Plan", formulation.treatmentPlan.biologicalPlan, TealPrimary)
                    LabeledDetailBlock("Psychological Plan", formulation.treatmentPlan.psychologicalPlan, PlumTertiary)
                    LabeledDetailBlock("Social / Family / School Plan", formulation.treatmentPlan.socialFamilySchoolPlan, TealReview)
                    Spacer(Modifier.height(6.dp))
                    Text("Four Perspectives", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LabeledDetailBlock("Cure (โรค/ชีววิทยา)", formulation.treatmentPlan.fourPerspectivesCure, IndigoPlan)
                    LabeledDetailBlock("Guide (บุคลิกภาพ/มิติ)", formulation.treatmentPlan.fourPerspectivesGuide, IndigoPlan)
                    LabeledDetailBlock("Interrupt (พฤติกรรม)", formulation.treatmentPlan.fourPerspectivesInterrupt, IndigoPlan)
                    LabeledDetailBlock("Re-script (เรื่องเล่าชีวิต)", formulation.treatmentPlan.fourPerspectivesRescript, IndigoPlan)
                    Spacer(Modifier.height(6.dp))
                    LabeledDetailBlock("Transference & Countertransference", formulation.treatmentPlan.transferenceCountertransference, PlumTertiary)
                    LabeledDetailBlock("Therapy-Interfering Behaviors", formulation.treatmentPlan.therapyInterferingBehaviors, AlertCrimson)
                    LabeledDetailBlock("ความหมายของยา & Adherence", formulation.treatmentPlan.medicationMeaningAdherence, TerracottaSecondary)
                    LabeledDetailBlock("Prognosis", formulation.treatmentPlan.prognosis, SageProtective)
                    LabeledDetailBlock("Rating Scales สำหรับติดตาม", formulation.treatmentPlan.followUpMonitoringScales, TealPrimary)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun DynamicTab(formulation: FormulationResult) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ClinicalSectionCard(
                title = "The Dynamic Adjustment Chain",
                subtitle = "กลไกการปรับตัวจากปมความขัดแย้งสู่การเกิดอาการ",
                accentColor = PlumTertiary
            ) {
                DynamicChainVisualizer(chain = formulation.dynamicChain)
                Spacer(Modifier.height(10.dp))
                LabeledDetailBlock("Dynamic (Cross-sectional)", formulation.dynamicChain.dynamicCrossSectional, PlumTertiary)
                LabeledDetailBlock("Genetic (Longitudinal)", formulation.dynamicChain.geneticLongitudinal, TealPrimary)
            }
        }
        item {
            ClinicalSectionCard(
                title = "Malan's Triangles",
                subtitle = "เชื่อมโยง Triangle of Conflict และ Triangle of Person",
                accentColor = TealPrimary
            ) {
                MalanTrianglesCard(triangles = formulation.malansTriangles)
            }
        }
        if (formulation.psychodynamicModelsSummary.isNotBlank()) {
            item {
                ClinicalSectionCard(
                    title = "สังเคราะห์ 4 โมเดลหลักทาง Psychodynamic",
                    subtitle = "Ego • Object Relations • Self Psychology • Attachment & Mentalization",
                    accentColor = PlumTertiary
                ) {
                    Text(formulation.psychodynamicModelsSummary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun MatrixAndSummersTab(formulation: FormulationResult) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ClinicalSectionCard(
                title = "ตาราง BPS × 5Ps (Campbell & Rohrbaugh, 2006)",
                subtitle = "ลำดับการคิด 7 ขั้นตอน ป้องกัน Reductionism",
                accentColor = TealPrimary
            ) {
                Bps5PsMatrixView(matrix = formulation.bps5PsMatrix)
            }
        }
        item {
            ClinicalSectionCard(
                title = "Summers 4-Part Formulation (2003)",
                subtitle = "บูรณาการ Nondynamic + Central Conflict",
                accentColor = TealReview
            ) {
                LabeledDetailBlock("Part 1: Summarizing Statement", formulation.summers4Part.part1SummarizingStatement, TealReview)
                LabeledDetailBlock("Part 2: Nondynamic Factors (Review of Systems)", formulation.summers4Part.part2NondynamicFactors, TealPrimary)
                LabeledDetailBlock("Part 3: Psychodynamic Explanation of Central Conflicts", formulation.summers4Part.part3PsychodynamicExplanation, PlumTertiary)
                LabeledDetailBlock("Part 4: Predicting Therapeutic Responses", formulation.summers4Part.part4PredictingResponses, IndigoPlan)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AskAndLoopTab(
    record: ClinicalCaseRecord,
    streamingReply: String?,
    isSending: Boolean,
    onSuppressNextAutoLock: () -> Unit,
    onSendQuestion: (String) -> Unit,
    onOpenFollowUpDialog: () -> Unit
) {
    val context = LocalContext.current
    val voiceController = remember(context) { VoiceCaptureController(context) }
    val listState = rememberLazyListState()
    DisposableEffect(Unit) { onDispose { voiceController.release() } }

    var questionText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    val totalItems = record.payload.chatHistory.size + (if (streamingReply != null) 1 else 0) + 2
    LaunchedEffect(totalItems, streamingReply?.length) {
        if (record.payload.chatHistory.isNotEmpty() || streamingReply != null) {
            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            isListening = true
            voiceController.startSpeechDictation(
                onPartial = { questionText = it },
                onFinal = { questionText = it },
                onError = { isListening = false },
                onEnd = { isListening = false }
            )
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ClinicalSectionCard(
                    title = "Iterative Working Hypothesis Loop",
                    subtitle = "บันทึกผลติดตามหรือ Rating Scales ใหม่เพื่อทดสอบและปรับสมมติฐาน",
                    accentColor = SageProtective
                ) {
                    Button(
                        onClick = onOpenFollowUpDialog,
                        enabled = record.payload.formulation != null,
                        modifier = Modifier.fillMaxWidth().testTag("add_followup_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (record.payload.formulation != null) "เพิ่มผลติดตาม & ปรับสมมติฐานใหม่"
                            else "กรุณาวิเคราะห์เคสก่อนเพิ่มผลติดตาม"
                        )
                    }
                    if (record.payload.followUps.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        record.payload.followUps.take(3).forEach { log ->
                            val dateStr = SimpleDateFormat("dd MMM yy", Locale.forLanguageTag("th-TH")).format(Date(log.timestamp))
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = SageContainer.copy(alpha = 0.45f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("$dateStr • ${log.scaleName} (${log.scoreText})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SageProtective)
                                    Text(log.observationNote, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "ถามต่อเชิงคลินิกกับ AI (พิมพ์หรือกดไมค์พูดถาม)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (record.payload.chatHistory.isEmpty() && streamingReply == null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Text(
                            "ตัวอย่างคำถาม:\n• ถ้าเด็กต่อต้านการกินยา ควรตีความและปรับแนวทางอย่างไร?\n• ช่วยปรับ Consultation Letter ให้กระชับขึ้นสำหรับส่งครูประจำชั้น\n• มีสมมติฐานทางเลือกอื่นที่ควรตรวจสอบเพิ่มหรือไม่?",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().padding(14.dp)
                        )
                    }
                }
            }

            items(record.payload.chatHistory, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        modifier = Modifier.widthIn(max = 310.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        tonalElevation = if (isUser) 0.dp else 1.dp
                    ) {
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (streamingReply != null) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                        Surface(
                            modifier = Modifier.widthIn(max = 310.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Text(
                                text = streamingReply.ifBlank { "กำลังคิดและเชื่อมโยงสมมติฐาน..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isListening) {
                            voiceController.stopSpeechDictation()
                            isListening = false
                        } else {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                isListening = true
                                voiceController.startSpeechDictation(
                                    onPartial = { questionText = it },
                                    onFinal = { questionText = it },
                                    onError = { isListening = false },
                                    onEnd = { isListening = false }
                                )
                            } else {
                                onSuppressNextAutoLock()
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    modifier = Modifier.testTag("chat_voice_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "พูดถาม AI",
                        tint = if (isListening) AlertCrimson else MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    placeholder = { Text("ถามต่อจากเคสนี้...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_question_input")
                )
                if (isSending) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                } else {
                    IconButton(
                        onClick = {
                            if (questionText.isNotBlank()) {
                                val q = questionText
                                questionText = ""
                                onSendQuestion(q)
                            }
                        },
                        enabled = questionText.isNotBlank(),
                        modifier = Modifier.testTag("chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ส่งคำถาม",
                            tint = if (questionText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditFormulationDialog(
    formulation: FormulationResult,
    onSave: (FormulationResult) -> Unit,
    onDismiss: () -> Unit
) {
    var focusQuestion by remember { mutableStateOf(formulation.focusQuestion) }
    var target1 by remember { mutableStateOf(formulation.priorityTargets.getOrNull(0).orEmpty()) }
    var target2 by remember { mutableStateOf(formulation.priorityTargets.getOrNull(1).orEmpty()) }
    var target3 by remember { mutableStateOf(formulation.priorityTargets.getOrNull(2).orEmpty()) }
    var consultation by remember { mutableStateOf(formulation.treatmentPlan.sharingConsultationLetter) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("แก้ไขสมมติฐานและเป้าหมายหลัก") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(focusQuestion, { focusQuestion = it }, label = { Text("Focus Question") }, minLines = 2)
                OutlinedTextField(target1, { target1 = it }, label = { Text("Priority Target 1") })
                OutlinedTextField(target2, { target2 = it }, label = { Text("Priority Target 2") })
                OutlinedTextField(target3, { target3 = it }, label = { Text("Priority Target 3") })
                OutlinedTextField(consultation, { consultation = it }, label = { Text("Consultation Letter") }, minLines = 3)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targets = listOf(target1, target2, target3).map { it.trim() }.filter { it.isNotEmpty() }
                    onSave(
                        formulation.copy(
                            focusQuestion = focusQuestion.trim(),
                            priorityTargets = targets,
                            treatmentPlan = formulation.treatmentPlan.copy(sharingConsultationLetter = consultation.trim())
                        )
                    )
                }
            ) { Text("บันทึก") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ยกเลิก") } }
    )
}

@Composable
private fun AddFollowUpDialog(
    onConfirm: (scale: String, score: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var scaleName by remember { mutableStateOf("") }
    var scoreText by remember { mutableStateOf("") }
    var obsNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("เพิ่มข้อมูลติดตาม & ทดสอบสมมติฐาน") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = scaleName,
                    onValueChange = { scaleName = it },
                    label = { Text("แบบประเมิน (เช่น SDQ / PHQ-A / SNAP-IV)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = scoreText,
                    onValueChange = { scoreText = it },
                    label = { Text("คะแนน / แนวโน้ม") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = obsNote,
                    onValueChange = { obsNote = it },
                    label = { Text("ข้อสังเกตใหม่ / การตอบสนองต่อยาหรือการบำบัด") },
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(scaleName, scoreText, obsNote) },
                enabled = obsNote.isNotBlank()
            ) { Text("ปรับสมมติฐานด้วย AI") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ยกเลิก") } }
    )
}
