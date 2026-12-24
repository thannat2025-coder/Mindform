package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.ClinicalCaseRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportReportType(val labelTh: String) {
    FULL_CLINICAL_PDF("รายงานฉบับเต็ม (PDF)"),
    CONSULTATION_LETTER_PDF("ฉบับสื่อสารโรงเรียน/ผู้ปกครอง (PDF)"),
    MARKDOWN_TEXT("รายงานข้อความ (Markdown/TXT)")
}

object ReportExporter {

    private const val PAGE_WIDTH = 595 // A4 @ 72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN * 2).toInt()

    private val colorPrimary = Color.parseColor("#1A4D5C")
    private val colorPrimarySoft = Color.parseColor("#E3F0F3")
    private val colorPlum = Color.parseColor("#5E3852")
    private val colorTealReview = Color.parseColor("#1E645A")
    private val colorIndigo = Color.parseColor("#354580")
    private val colorSage = Color.parseColor("#2E6F52")
    private val colorSageBg = Color.parseColor("#E3F2EA")
    private val colorCrimson = Color.parseColor("#A63434")
    private val colorCrimsonBg = Color.parseColor("#FBEAEA")
    private val colorInk = Color.parseColor("#1A2226")
    private val colorMuted = Color.parseColor("#526066")
    private val colorBorder = Color.parseColor("#D6D0C6")
    private val colorCardBg = Color.parseColor("#FBF9F5")

    suspend fun exportFullClinicalPdf(context: Context, record: ClinicalCaseRecord): File =
        withContext(Dispatchers.IO) {
            val baseFont = loadThaiTypeface(context)
            val boldFont = Typeface.create(baseFont, Typeface.BOLD)
            val pdf = PdfDocument()
            try {
            val writer = PdfPageWriter(pdf, baseFont, boldFont, record.caseCode)

            val f = record.payload.formulation
            val dateStr = formatDate(record.updatedAt)

            // Header Banner
            writer.drawBanner(
                title = "Case & Psychodynamic Formulation Report",
                subtitle = "รหัสเคส: ${record.caseCode}  •  ช่วงวัย: ${record.ageBand.labelTh}  •  วันที่อัปเดต: $dateStr",
                badge = "เอกสารลับทางการแพทย์ • เข้ารหัส AES-256-GCM"
            )

            // De-identified notice
            writer.drawInfoBox(
                "ข้อควรระวังและลักษณะภาษา (Formulating ≠ Reporting)",
                "ข้อมูลฉบับนี้ใช้ภาษาสมมติฐานที่ปรับแก้ได้ (Working Hypothesis) เพื่อทำความเข้าใจผู้ป่วยเฉพาะราย ไม่ใช่ป้ายกำกับวินิจฉัยตายตัว และผ่านการปกปิดข้อมูลระบุตัวตนแล้ว",
                colorPrimarySoft,
                colorPrimary
            )

            if (f != null) {
                if (f.redFlagsDetected.isNotEmpty()) {
                    writer.drawInfoBox(
                        "สัญญาณอันตรายที่ต้องเฝ้าระวัง (Red Flags)",
                        f.redFlagsDetected.joinToString("\n• ", prefix = "• "),
                        colorCrimsonBg,
                        colorCrimson
                    )
                }

                writer.drawSectionHeader("STEP 1 • DESCRIBE & FOCUS QUESTION", colorPrimary)
                writer.drawKeyValue("Focus Question (1–2 ประเด็นหลัก)", f.focusQuestion)
                writer.drawKeyValue("มุมมองผู้ปกครอง/ครู (Adult Chief Complaint)", f.twoChiefAdultPerspective)
                writer.drawKeyValue("มุมมองเด็ก/วัยรุ่น (Child Chief Complaint)", f.twoChiefChildPerspective)
                if (f.canaryInCoalMineNote.isNotBlank()) {
                    writer.drawKeyValue("Canary in the Coal Mine", f.canaryInCoalMineNote)
                }
                writer.drawKeyValue(
                    "ปัญหา 5 มิติ (Presenting Problem)",
                    "ความคิด: ${f.presenting5Dim.cognitive}\nอารมณ์: ${f.presenting5Dim.emotional}\nพฤติกรรม: ${f.presenting5Dim.behavioral}\nร่างกาย: ${f.presenting5Dim.physical}\nสัมพันธภาพ: ${f.presenting5Dim.interpersonal}"
                )
                writer.drawKeyValue(
                    "The Person 5 ด้าน",
                    "Self: ${f.person5Domains.selfAndEsteem}\nRelationships: ${f.person5Domains.relationships}\nAdapting: ${f.person5Domains.adaptingDefenses}\nCognition/Mentalization: ${f.person5Domains.cognitionMentalization}\nWork & Play: ${f.person5Domains.workAndPlay}"
                )

                writer.drawSectionHeader("STEP 2 • REVIEW (พัฒนาการตามลำดับเวลา)", colorTealReview)
                writer.drawKeyValue("Prenatal & Temperament", f.developmentalReview.prenatalAndTemperament)
                writer.drawKeyValue("0–3 ปี (Dyadic)", f.developmentalReview.stage0To3Dyadic)
                writer.drawKeyValue("3–6 ปี (Triadic)", f.developmentalReview.stage3To6Triadic)
                writer.drawKeyValue("6–12 ปี (ทักษะ & เพื่อน)", f.developmentalReview.stage6To12SchoolPeers)
                writer.drawKeyValue("13–18 ปี (Identity & สื่อ)", f.developmentalReview.stage13To18Identity)
                writer.drawKeyValue("Chronology Rule Interpretation", f.developmentalReview.chronologyInterpretation)

                writer.drawSectionHeader("STEP 3 • LINK (6 Organizing Ideas — Cabaniss)", colorPlum)
                writer.drawKeyValue("1. Trauma & Complex Stress", f.cabaniss6Ideas.traumaAndStress)
                writer.drawKeyValue("2. Early Cognitive/Emotional Difficulties", f.cabaniss6Ideas.earlyCogEmoDifficulties)
                writer.drawKeyValue("3. Conflict & Defense", f.cabaniss6Ideas.conflictAndDefense)
                writer.drawKeyValue("4. Object Relations", f.cabaniss6Ideas.objectRelations)
                writer.drawKeyValue("5. Development of Self", f.cabaniss6Ideas.developmentOfSelf)
                writer.drawKeyValue("6. Attachment & Mentalization", f.cabaniss6Ideas.attachmentAndMentalization)
                writer.drawKeyValue("การเชื่อมโยง Nondynamic ↔ Dynamic", f.cabaniss6Ideas.nondynamicDynamicLink)
                if (f.cognitiveBehavioralSocialNotes.isNotBlank()) {
                    writer.drawKeyValue("ทฤษฎีความคิด พฤติกรรม & สังคม (CBT / ABC / CPS)", f.cognitiveBehavioralSocialNotes)
                }

                // Dynamic Adjustment Chain Diagram
                writer.drawSectionHeader("แผนภาพกลไกการปรับตัว (The Dynamic Adjustment Chain)", colorPlum)
                writer.drawDynamicChainDiagram(f.dynamicChain.defenseCategory)
                writer.drawKeyValue("1. พื้นฐาน & ตัวกระตุ้น", f.dynamicChain.premorbidAndTriggers)
                writer.drawKeyValue("2. Central Conflict / Deficit", f.dynamicChain.centralConflictOrDeficit)
                writer.drawKeyValue("3. Signal Anxiety", f.dynamicChain.signalAnxiety)
                writer.drawKeyValue("4. Defense Mechanisms (${f.dynamicChain.defenseCategory})", f.dynamicChain.defenseMechanisms)
                writer.drawKeyValue("✓ Healthy Adjustment", f.dynamicChain.healthyAdjustmentPath)
                writer.drawKeyValue("✗ Decompensation / Primary & Secondary Gain", f.dynamicChain.decompensationSymptomAndGains)
                writer.drawKeyValue("Dynamic (Cross-sectional) vs Genetic (Longitudinal)", "Dynamic: ${f.dynamicChain.dynamicCrossSectional}\nGenetic: ${f.dynamicChain.geneticLongitudinal}")

                // Malan's Triangles summary
                writer.drawSectionHeader("Malan's Triangles & 4 โมเดลจิตพลศาสตร์", colorPlum)
                writer.drawKeyValue(
                    "Triangle of Conflict (D–A–F)",
                    "D (Defense): ${f.malansTriangles.conflictDefense}\nA (Anxiety): ${f.malansTriangles.conflictAnxiety}\nF (Hidden Feeling): ${f.malansTriangles.conflictHiddenFeeling}"
                )
                writer.drawKeyValue(
                    "Triangle of Person (O–T–P)",
                    "O (Past/Other): ${f.malansTriangles.personPastOther}\nT (Therapist): ${f.malansTriangles.personTherapist}\nP (Current/Parent): ${f.malansTriangles.personCurrentParent}"
                )
                if (f.psychodynamicModelsSummary.isNotBlank()) {
                    writer.drawKeyValue("สรุป 4 โมเดลจิตพลศาสตร์", f.psychodynamicModelsSummary)
                }

                // BPS x 5Ps 7-Step Matrix Table
                writer.drawSectionHeader("ตาราง BPS × 5Ps (ลำดับการคิด 7 ขั้น — Campbell & Rohrbaugh)", colorPrimary)
                writer.drawBpsMatrixTable(
                    listOf(
                        Triple("Predisposing\n(Why me?)", "Step 1: ${f.bps5PsMatrix.bioPredisposing}", "Step 4: ${f.bps5PsMatrix.psychPredisposing}"),
                        Triple("Precipitating\n(Why now?)", "Step 1: ${f.bps5PsMatrix.bioPrecipitating}", "Step 5: ${f.bps5PsMatrix.psychPrecipitating}"),
                        Triple("Perpetuating\n(Why continue?)", "Step 1: ${f.bps5PsMatrix.bioPerpetuating}", "Step 6: ${f.bps5PsMatrix.psychPerpetuating}"),
                        Triple("Protective\n(What to rely on?)", "Step 1: ${f.bps5PsMatrix.bioProtective}", "Step 7: ${f.bps5PsMatrix.psychProtective}")
                    ),
                    listOf(
                        "Step 3: ${f.bps5PsMatrix.socialPastPredisposing}",
                        "Step 2: ${f.bps5PsMatrix.socialCurrentPrecipitating}",
                        "Step 2: ${f.bps5PsMatrix.socialCurrentPerpetuating}",
                        "Step 2: ${f.bps5PsMatrix.socialCurrentProtective}"
                    )
                )

                // Summers 4-Part Formulation
                writer.drawSectionHeader("Summers 4-Part Formulation (2003)", colorTealReview)
                writer.drawKeyValue("Part 1: Summarizing Statement", f.summers4Part.part1SummarizingStatement)
                writer.drawKeyValue("Part 2: Nondynamic Factors (Review of Systems)", f.summers4Part.part2NondynamicFactors)
                writer.drawKeyValue("Part 3: Psychodynamic Explanation of Central Conflicts", f.summers4Part.part3PsychodynamicExplanation)
                writer.drawKeyValue("Part 4: Predicting Therapeutic Responses", f.summers4Part.part4PredictingResponses)

                // Top 2-3 Priority Targets & Treatment Plan
                writer.drawSectionHeader("STEP 4 • PREDICT & PLAN และเป้าหมายเร่งด่วน", colorIndigo)
                writer.drawInfoBox(
                    "เป้าหมายการรักษาเร่งด่วน (Top 2–3 Priority Targets)",
                    f.priorityTargets.mapIndexed { i, t -> "${i + 1}) $t" }.joinToString("\n"),
                    colorSageBg,
                    colorSage
                )
                writer.drawKeyValue("แผนด้านชีวภาพ (Biological Plan)", f.treatmentPlan.biologicalPlan)
                writer.drawKeyValue("แผนด้านจิตใจ (Psychological Plan)", f.treatmentPlan.psychologicalPlan)
                writer.drawKeyValue("แผนด้านสังคม/ครอบครัว/โรงเรียน", f.treatmentPlan.socialFamilySchoolPlan)
                writer.drawKeyValue(
                    "Four Perspectives",
                    "Cure: ${f.treatmentPlan.fourPerspectivesCure}\nGuide: ${f.treatmentPlan.fourPerspectivesGuide}\nInterrupt: ${f.treatmentPlan.fourPerspectivesInterrupt}\nRe-script: ${f.treatmentPlan.fourPerspectivesRescript}"
                )
                writer.drawKeyValue("Transference & Countertransference", f.treatmentPlan.transferenceCountertransference)
                writer.drawKeyValue("Therapy-Interfering Behaviors", f.treatmentPlan.therapyInterferingBehaviors)
                writer.drawKeyValue("ความหมายของยา & Adherence", f.treatmentPlan.medicationMeaningAdherence)
                writer.drawKeyValue("พยากรณ์โรค (Prognosis)", f.treatmentPlan.prognosis)
                writer.drawKeyValue("การติดตามผล & Rating Scales", f.treatmentPlan.followUpMonitoringScales)

                if (f.treatmentPlan.sharingConsultationLetter.isNotBlank()) {
                    writer.drawSectionHeader("ร่างจดหมายสื่อสาร (Consultation Letter)", colorSage)
                    writer.drawParagraph(f.treatmentPlan.sharingConsultationLetter)
                }

                if (f.hypothesisConfidenceNote.isNotBlank()) {
                    writer.drawInfoBox(
                        "ข้อจำกัดของข้อมูล & สมมติฐานทางเลือก",
                        f.hypothesisConfidenceNote,
                        colorCardBg,
                        colorMuted
                    )
                }
            } else {
                writer.drawParagraph("ยังไม่มีผลสรุป Case Formulation สำหรับเคสนี้ กรุณากดวิเคราะห์ด้วย AI ก่อนส่งออกรายงานฉบับเต็ม")
                writer.drawKeyValue("ข้อมูลบันทึกตั้งต้น", record.payload.input.rawNarrative.ifBlank { record.payload.input.voiceTranscript })
            }

            if (record.payload.followUps.isNotEmpty()) {
                writer.drawSectionHeader("บันทึก Iterative Working Hypothesis Loop", colorPrimary)
                record.payload.followUps.forEachIndexed { idx, log ->
                    writer.drawKeyValue(
                        "${idx + 1}. ${formatDate(log.timestamp)} — ${log.scaleName} (${log.scoreText})",
                        "ข้อสังเกต: ${log.observationNote}\nการปรับสมมติฐาน: ${log.hypothesisUpdateSummary}"
                    )
                }
            }

            writer.finish()
            val exportFile = createExportFile(context, "MindForm_${record.caseCode}_Full.pdf")
            FileOutputStream(exportFile).use { pdf.writeTo(it) }
            exportFile
            } finally {
                runCatching { pdf.close() }
            }
        }

    suspend fun exportConsultationLetterPdf(context: Context, record: ClinicalCaseRecord): File =
        withContext(Dispatchers.IO) {
            val baseFont = loadThaiTypeface(context)
            val boldFont = Typeface.create(baseFont, Typeface.BOLD)
            val pdf = PdfDocument()
            try {
            val writer = PdfPageWriter(pdf, baseFont, boldFont, record.caseCode)
            val f = record.payload.formulation

            writer.drawBanner(
                title = "เอกสารสรุปแนวทางดูแลและประสานความร่วมมือ",
                subtitle = "Consultation Summary • รหัสอ้างอิง: ${record.caseCode} • วันที่ ${formatDate(record.updatedAt)}",
                badge = "ฉบับสำหรับครอบครัวและสถานศึกษา (ไม่เปิดเผยรายละเอียดลึกส่วนตัว)"
            )

            writer.drawInfoBox(
                "คำชี้แจงเพื่อความเข้าใจร่วมกัน",
                "เอกสารนี้จัดทำขึ้นเพื่อส่งเสริมความเข้าใจเชิงบวก ลดการตีตรา และช่วยกันออกแบบสภาพแวดล้อมที่สนับสนุนเด็กอย่างเหมาะสม โดยไม่รวมข้อมูลเชิงลึกทางจิตพลศาสตร์ที่เป็นความลับทางการแพทย์",
                colorSageBg,
                colorSage
            )

            if (f != null) {
                writer.drawSectionHeader("สรุปความเข้าใจและจุดแข็งของเด็ก", colorPrimary)
                writer.drawParagraph(f.treatmentPlan.sharingConsultationLetter.ifBlank { f.summers4Part.part1SummarizingStatement })
                writer.drawSectionHeader("เป้าหมายการสนับสนุนร่วมกัน", colorSage)
                writer.drawParagraph(f.priorityTargets.mapIndexed { i, t -> "${i + 1}. $t" }.joinToString("\n"))
                writer.drawSectionHeader("แนวทางช่วยเหลือที่บ้านและโรงเรียน", colorTealReview)
                writer.drawParagraph(f.treatmentPlan.socialFamilySchoolPlan)
                if (f.bps5PsMatrix.bioProtective.isNotBlank() || f.bps5PsMatrix.psychProtective.isNotBlank() || f.bps5PsMatrix.socialCurrentProtective.isNotBlank()) {
                    writer.drawSectionHeader("ปัจจัยปกป้องและแหล่งสนับสนุน (Protective Factors)", colorPrimary)
                    writer.drawParagraph(
                        listOf(
                            f.bps5PsMatrix.bioProtective,
                            f.bps5PsMatrix.psychProtective,
                            f.bps5PsMatrix.socialCurrentProtective
                        ).filter { it.isNotBlank() }.joinToString("\n• ", prefix = "• ")
                    )
                }
            } else {
                writer.drawParagraph("ยังไม่มีข้อมูล Formulation สำหรับสร้างเอกสารสื่อสาร")
            }

            writer.finish()
            val exportFile = createExportFile(context, "MindForm_${record.caseCode}_Consultation.pdf")
            FileOutputStream(exportFile).use { pdf.writeTo(it) }
            exportFile
            } finally {
                runCatching { pdf.close() }
            }
        }

    suspend fun exportMarkdownReport(context: Context, record: ClinicalCaseRecord): File =
        withContext(Dispatchers.IO) {
            val f = record.payload.formulation
            val text = buildString {
                appendLine("# Case & Psychodynamic Formulation Report")
                appendLine("- **รหัสเคส:** ${record.caseCode}")
                appendLine("- **ช่วงวัย:** ${record.ageBand.labelTh} (${record.ageBand.developmentalStage})")
                appendLine("- **วันที่อัปเดต:** ${formatDate(record.updatedAt)}")
                appendLine("- **การเข้ารหัสจัดเก็บ:** ${record.encryptionAlgo}")
                appendLine()
                if (f != null) {
                    appendLine("## Focus Question")
                    appendLine(f.focusQuestion)
                    appendLine()
                    appendLine("## Two Chief Complaints")
                    appendLine("- **มุมผู้ใหญ่:** ${f.twoChiefAdultPerspective}")
                    appendLine("- **มุมเด็ก:** ${f.twoChiefChildPerspective}")
                    appendLine()
                    appendLine("## Top Priority Targets")
                    f.priorityTargets.forEachIndexed { idx, t -> appendLine("${idx + 1}. $t") }
                    appendLine()
                    appendLine("## Summers 4-Part Formulation")
                    appendLine("### Part 1: Summarizing Statement\n${f.summers4Part.part1SummarizingStatement}\n")
                    appendLine("### Part 2: Nondynamic Factors\n${f.summers4Part.part2NondynamicFactors}\n")
                    appendLine("### Part 3: Psychodynamic Explanation\n${f.summers4Part.part3PsychodynamicExplanation}\n")
                    appendLine("### Part 4: Predicting Therapeutic Responses\n${f.summers4Part.part4PredictingResponses}\n")
                    appendLine("## Dynamic Adjustment Chain")
                    appendLine("- Premorbid & Triggers: ${f.dynamicChain.premorbidAndTriggers}")
                    appendLine("- Central Conflict / Deficit: ${f.dynamicChain.centralConflictOrDeficit}")
                    appendLine("- Signal Anxiety: ${f.dynamicChain.signalAnxiety}")
                    appendLine("- Defenses (${f.dynamicChain.defenseCategory}): ${f.dynamicChain.defenseMechanisms}")
                    appendLine("- Healthy Adjustment: ${f.dynamicChain.healthyAdjustmentPath}")
                    appendLine("- Decompensation & Gains: ${f.dynamicChain.decompensationSymptomAndGains}")
                    appendLine()
                    appendLine("## Treatment Plan & Consultation Letter")
                    appendLine("- Bio: ${f.treatmentPlan.biologicalPlan}")
                    appendLine("- Psy: ${f.treatmentPlan.psychologicalPlan}")
                    appendLine("- Social/Family/School: ${f.treatmentPlan.socialFamilySchoolPlan}")
                    appendLine("- Transference/Countertransference: ${f.treatmentPlan.transferenceCountertransference}")
                    appendLine("- Medication Meaning: ${f.treatmentPlan.medicationMeaningAdherence}")
                    appendLine()
                    appendLine("### Consultation Letter\n${f.treatmentPlan.sharingConsultationLetter}")
                } else {
                    appendLine(record.payload.input.rawNarrative)
                }
            }
            val file = createExportFile(context, "MindForm_${record.caseCode}_Report.md")
            file.writeText(text, Charsets.UTF_8)
            file
        }

    suspend fun writeEncryptedBackupFile(context: Context, encryptedData: String): File =
        withContext(Dispatchers.IO) {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val file = createExportFile(context, "MindForm_Vault_Backup_$stamp.mfenc")
            file.writeText(encryptedData, Charsets.UTF_8)
            file
        }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            clipData = android.content.ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(chooser)
        } catch (_: android.content.ActivityNotFoundException) {
            error("ไม่พบแอปสำหรับเปิดหรือแชร์ไฟล์นี้บนอุปกรณ์")
        }
    }

    private fun createExportFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(dir, safeName)
        require(file.canonicalPath.startsWith(dir.canonicalPath + File.separator)) {
            "Invalid export path"
        }
        return file
    }

    private fun loadThaiTypeface(context: Context): Typeface {
        return ResourcesCompat.getFont(context, R.font.ibm_plex_sans_thai) ?: Typeface.SANS_SERIF
    }

    private fun formatDate(timestamp: Long): String {
        return SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("th-TH")).format(Date(timestamp))
    }

    private class PdfPageWriter(
        private val pdf: PdfDocument,
        private val regularTypeface: Typeface,
        private val boldTypeface: Typeface,
        private val caseCode: String
    ) {
        private var pageNumber = 0
        private lateinit var currentPage: PdfDocument.Page
        private lateinit var canvas: Canvas
        private var y = MARGIN

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = colorBorder
        }
        private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            color = colorInk
            textSize = 9.5f
        }
        private val boldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = boldTypeface
            color = colorInk
            textSize = 9.5f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            if (pageNumber > 0) finishCurrentPage()
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = pdf.startPage(info)
            canvas = currentPage.canvas
            y = MARGIN
            // Subtle footer line
            val footPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularTypeface
                color = colorMuted
                textSize = 7.5f
            }
            canvas.drawLine(MARGIN, PAGE_HEIGHT - 28f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 28f, strokePaint)
            canvas.drawText("MindForm Confidential • รหัสเคส $caseCode", MARGIN, PAGE_HEIGHT - 16f, footPaint)
            canvas.drawText("หน้า $pageNumber", PAGE_WIDTH - MARGIN - 36f, PAGE_HEIGHT - 16f, footPaint)
        }

        private fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - 44f) {
                startNewPage()
            }
        }

        fun drawBanner(title: String, subtitle: String, badge: String) {
            val innerWidth = CONTENT_WIDTH - 28
            val pTitle = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldTypeface
                color = Color.WHITE
                textSize = 14.5f
            }
            val pSub = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = regularTypeface
                color = Color.parseColor("#D5E9EE")
                textSize = 8.8f
            }
            val pBadge = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = boldTypeface
                color = Color.parseColor("#F5E4DC")
                textSize = 7.6f
            }
            val lBadge = buildLayout(badge, pBadge, innerWidth)
            val lTitle = buildLayout(title, pTitle, innerWidth)
            val lSub = buildLayout(subtitle, pSub, innerWidth)
            val bannerH = (12 + lBadge.height + 4 + lTitle.height + 4 + lSub.height + 12).toFloat()

            fillPaint.color = colorPrimary
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + bannerH)
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)

            var curY = y + 12f
            canvas.save()
            canvas.translate(MARGIN + 14f, curY)
            lBadge.draw(canvas)
            canvas.restore()
            curY += lBadge.height + 4f

            canvas.save()
            canvas.translate(MARGIN + 14f, curY)
            lTitle.draw(canvas)
            canvas.restore()
            curY += lTitle.height + 4f

            canvas.save()
            canvas.translate(MARGIN + 14f, curY)
            lSub.draw(canvas)
            canvas.restore()

            y += bannerH + 12f
        }

        fun drawSectionHeader(title: String, accentColor: Int) {
            val headerPaint = TextPaint(boldPaint).apply {
                color = accentColor
                textSize = 10.5f
            }
            val layout = buildLayout(title, headerPaint, CONTENT_WIDTH - 14)
            ensureSpace(layout.height + 16f)
            y += 8f
            fillPaint.color = accentColor
            canvas.drawRect(MARGIN, y, MARGIN + 4f, y + layout.height + 2f, fillPaint)
            canvas.save()
            canvas.translate(MARGIN + 10f, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 10f
        }

        fun drawInfoBox(title: String, body: String, bgColor: Int, accentColor: Int) {
            if (body.isBlank()) return
            val layout = buildLayout(body, textPaint, CONTENT_WIDTH - 24)
            val height = layout.height + 28f
            ensureSpace(height + 6f)
            fillPaint.color = bgColor
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + height)
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            strokePaint.color = accentColor
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
            strokePaint.color = colorBorder

            boldPaint.color = accentColor
            boldPaint.textSize = 9f
            canvas.drawText(title, MARGIN + 12f, y + 15f, boldPaint)
            canvas.save()
            canvas.translate(MARGIN + 12f, y + 21f)
            layout.draw(canvas)
            canvas.restore()
            boldPaint.color = colorInk
            boldPaint.textSize = 9.5f
            y += height + 8f
        }

        fun drawKeyValue(label: String, value: String) {
            if (value.isBlank()) return
            val layout = buildLayout(value, textPaint, CONTENT_WIDTH - 12)
            ensureSpace(layout.height + 22f)
            boldPaint.color = colorInk
            boldPaint.textSize = 9f
            canvas.drawText(label, MARGIN + 4f, y + 10f, boldPaint)
            y += 14f
            canvas.save()
            canvas.translate(MARGIN + 8f, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 8f
        }

        fun drawParagraph(text: String) {
            if (text.isBlank()) return
            val layout = buildLayout(text, textPaint, CONTENT_WIDTH - 8)
            ensureSpace(layout.height + 10f)
            canvas.save()
            canvas.translate(MARGIN + 4f, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + 10f
        }

        fun drawDynamicChainDiagram(defenseCategory: String) {
            ensureSpace(74f)
            val boxes = listOf(
                "1. Triggers" to "#1A4D5C",
                "2. Conflict" to "#9C5A3C",
                "3. Anxiety" to "#8C6218",
                "4. Defense\n($defenseCategory)" to "#5E3852",
                "✓ / ✗ Result" to "#2E6F52"
            )
            val gap = 10f
            val boxW = (CONTENT_WIDTH - gap * (boxes.size - 1)) / boxes.size
            val boxH = 44f
            boxes.forEachIndexed { idx, (label, hex) ->
                val left = MARGIN + idx * (boxW + gap)
                fillPaint.color = Color.parseColor(hex)
                canvas.drawRoundRect(RectF(left, y, left + boxW, y + boxH), 6f, 6f, fillPaint)
                val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = boldTypeface
                    color = Color.WHITE
                    textSize = 7.5f
                }
                val l = buildLayout(label, p, (boxW - 6).toInt(), Layout.Alignment.ALIGN_CENTER)
                canvas.save()
                canvas.translate(left + 3f, y + (boxH - l.height) / 2f)
                l.draw(canvas)
                canvas.restore()
                if (idx < boxes.lastIndex) {
                    val arrowX = left + boxW + 2f
                    val midY = y + boxH / 2f
                    canvas.drawLine(arrowX, midY, arrowX + gap - 4f, midY, strokePaint)
                }
            }
            y += boxH + 14f
        }

        fun drawBpsMatrixTable(
            bioAndPsychRows: List<Triple<String, String, String>>,
            socialCells: List<String>
        ) {
            val colWidths = listOf(88f, 145f, 145f, CONTENT_WIDTH - 378f)
            val headers = listOf("5Ps", "Biological (Step 1)", "Psychological (4–7)", "Social/Cultural (2–3)")

            ensureSpace(40f)
            var x = MARGIN
            val headerH = 22f
            headers.forEachIndexed { idx, h ->
                fillPaint.color = colorPrimary
                canvas.drawRect(x, y, x + colWidths[idx], y + headerH, fillPaint)
                val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = boldTypeface
                    color = Color.WHITE
                    textSize = 8f
                }
                canvas.drawText(h, x + 5f, y + 14f, p)
                x += colWidths[idx]
            }
            y += headerH

            val smallText = TextPaint(textPaint).apply { textSize = 7.6f }
            val smallBold = TextPaint(boldPaint).apply { textSize = 7.8f }

            bioAndPsychRows.forEachIndexed { rIdx, (pName, bioText, psychText) ->
                val socText = socialCells.getOrNull(rIdx).orEmpty()
                val l0 = buildLayout(pName, smallBold, (colWidths[0] - 8).toInt())
                val l1 = buildLayout(bioText, smallText, (colWidths[1] - 8).toInt())
                val l2 = buildLayout(psychText, smallText, (colWidths[2] - 8).toInt())
                val l3 = buildLayout(socText, smallText, (colWidths[3] - 8).toInt())
                val rowH = maxOf(l0.height, l1.height, l2.height, l3.height).toFloat() + 12f
                ensureSpace(rowH + 6f)

                var cx = MARGIN
                val layouts = listOf(l0, l1, l2, l3)
                layouts.forEachIndexed { cIdx, layout ->
                    fillPaint.color = if (cIdx == 0) colorPrimarySoft else if (rIdx % 2 == 0) Color.WHITE else colorCardBg
                    canvas.drawRect(cx, y, cx + colWidths[cIdx], y + rowH, fillPaint)
                    canvas.drawRect(cx, y, cx + colWidths[cIdx], y + rowH, strokePaint)
                    canvas.save()
                    canvas.translate(cx + 4f, y + 6f)
                    layout.draw(canvas)
                    canvas.restore()
                    cx += colWidths[cIdx]
                }
                y += rowH
            }
            y += 12f
        }

        private fun buildLayout(
            text: String,
            paint: TextPaint,
            width: Int,
            align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
        ): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
                .setAlignment(align)
                .setLineSpacing(2f, 1.15f)
                .build()
        }

        private fun finishCurrentPage() {
            pdf.finishPage(currentPage)
        }

        fun finish() {
            finishCurrentPage()
        }
    }
}
