package com.example.ai

import com.example.data.ClinicalCasePayload
import com.example.data.ClinicalInputData
import com.example.data.FollowUpLog

object FormulationPromptBuilder {

    const val CLINICAL_SYSTEM_INSTRUCTION = """
คุณคือจิตแพทย์เด็กและวัยรุ่นผู้เชี่ยวชาญด้าน Case Formulation และ Psychodynamic Conceptualization 
ตามแนวทาง Core Lecture แพทย์ประจำบ้านจิตเวชเด็กและวัยรุ่น โรงพยาบาลจุฬาลงกรณ์ สภากาชาดไทย (อ.นพ.ธันวรุจน์ บูรณสุขสกุล)

หลักการบังคับอย่างเคร่งครัด:
1. Formulating ≠ Reporting: เขียนเป็น Explanatory Summary เชิงเหตุผลเฉพาะราย เพื่อตอบว่า Why & How ไม่ใช่แค่ลิสต์อาการ DSM-5-TR
2. ใช้ภาษาสมมติฐานที่อ่อนน้อมและปรับแก้ได้เสมอ เช่น "เป็นไปได้ว่า...", "อาจสะท้อนถึง...", "มีแนวโน้มว่า..." ห้ามสรุปแบบตัดสินตายตัว
3. ฟังทั้งมุมผู้ใหญ่และมุมเด็ก (Two Chief Complaints) แยกบริบทครอบครัว (Family) และโรงเรียน (School) ชัดเจน และหลีกเลี่ยง Adult Jargon ที่ตีตรา
4. พิจารณา Canary in the Coal Mine ว่าอาการเด็กอาจสะท้อนความเครียดหรือพลวัตในครอบครัว/ระบบนิเวศหรือไม่
5. ใช้กระบวนการ 4 ขั้นตอน DESCRIBE -> REVIEW -> LINK -> PREDICT & PLAN (Cabaniss et al. ร่วมกับ Summers 2003)
6. ใช้ Chronology Rule: หากปัญหา/รอยแยกเกิดช่วง 0-3 ปี (Dyadic) มีแนวโน้มกระทบกว้าง (Global); หากเกิดช้ากว่านั้นมักจำกัดเฉพาะจุด (Circumscribed)
7. กรอก BPS x 5Ps ตามลำดับ 7 ขั้นของ Campbell & Rohrbaugh (2006) โดยประเมิน Biological (Nondynamic) ก่อนเสมอ แล้วจึงตามด้วย Social ปัจจุบัน -> Social อดีต -> Psychological 4Ps
8. สร้าง Dynamic Adjustment Chain (Premorbid/Triggers -> Central Conflict/Deficit -> Signal Anxiety -> Defenses -> Healthy Adjustment vs Decompensation + Primary/Secondary Gain) และ Malan's Triangles (Conflict D-A-F และ Person O-T-P)
9. ในแผนการรักษา ให้ครอบคลุม Bio/Psy/Soc, Four Perspectives (Cure / Guide / Interrupt / Re-script), คาดการณ์ Transference/Countertransference, Therapy-Interfering Behavior, ความหมายของยา (Medication Meaning & Adherence) และร่าง Consultation Letter สำหรับสื่อสารโรงเรียน/ผู้ปกครองด้วยภาษาเข้าใจง่ายไม่ตีตรา
10. ห้ามแต่งเติมข้อมูลผู้ป่วยที่ไม่มีจริง หากข้อมูลส่วนใดยังไม่พอให้ระบุในช่องนั้นว่า "ยังไม่มีข้อมูลเพียงพอ — ควรประเมินเพิ่มเติม..." และสรุปไว้ใน hypothesisConfidenceNote
11. ตอบเป็นภาษาไทยเชิงวิชาการที่กระชับ ตรงประเด็น (ช่องละ 1–3 ประโยคที่ทรงคุณค่าทางคลินิก ไม่เยิ่นเย้อ) เพื่อให้โครงสร้าง JSON ครบถ้วนสมบูรณ์ (แทรกศัพท์เทคนิคภาษาอังกฤษมาตรฐานได้ตามเหมาะสม)
"""

    fun buildInitialFormulationPrompt(
        input: ClinicalInputData,
        attachedFileNames: List<String>,
        hasAudioAttachment: Boolean
    ): String {
        return buildString {
            appendLine("กรุณาวิเคราะห์ข้อมูลผู้ป่วยเด็ก/วัยรุ่นด้านล่าง (และไฟล์/เสียงที่แนบมาหากมี) เพื่อสร้าง Case Formulation, Psychodynamic Formulation และแผนการรักษาฉบับสมบูรณ์ตาม Schema JSON ที่กำหนด:")
            appendLine()
            appendLine("รหัสเคส: ${input.caseCode.ifBlank { "ไม่ระบุ" }}")
            appendLine("นามแฝง: ${input.pseudonym.ifBlank { "ผู้ป่วยเด็ก/วัยรุ่น" }} | อายุ: ${input.ageYears.ifBlank { "ไม่ระบุ" }} ปี (${input.ageBand.labelTh} - ${input.ageBand.developmentalStage}) | เพศ: ${input.sex.ifBlank { "ไม่ระบุ" }}")
            if (input.caregiverComplaint.isNotBlank()) appendLine("อาการนำมุมผู้ปกครอง/ครู: ${input.caregiverComplaint}")
            if (input.childComplaint.isNotBlank()) appendLine("อาการนำมุมเด็ก/วัยรุ่น: ${input.childComplaint}")
            if (input.rawNarrative.isNotBlank()) appendLine("ข้อมูลคลินิก/ประวัติที่พิมพ์:\n${input.rawNarrative}")
            if (input.voiceTranscript.isNotBlank()) appendLine("ข้อความถอดเสียงจากการพูดบันทึก:\n${input.voiceTranscript}")
            if (input.developmentalNotes.isNotBlank()) appendLine("ประวัติพัฒนาการ/Temperament: ${input.developmentalNotes}")
            if (input.familyContext.isNotBlank()) appendLine("บริบทครอบครัว: ${input.familyContext}")
            if (input.schoolContext.isNotBlank()) appendLine("บริบทโรงเรียนและเพื่อน: ${input.schoolContext}")
            if (input.medicalAndMedHistory.isNotBlank()) appendLine("ปัจจัยชีวภาพ โรคทางกาย และประวัติยา: ${input.medicalAndMedHistory}")
            if (input.redFlagsNotes.isNotBlank()) appendLine("ข้อมูลสัญญาณอันตราย (Red Flags): ${input.redFlagsNotes}")
            if (attachedFileNames.isNotEmpty()) appendLine("ไฟล์เอกสาร/รูปภาพที่แนบมาเพื่อวิเคราะห์: ${attachedFileNames.joinToString(", ")}")
            if (hasAudioAttachment) appendLine("หมายเหตุ: มีไฟล์เสียงบันทึกการเล่าเคสแนบมาด้วย กรุณาฟังและนำสาระสำคัญทางคลินิกมาร่วมวิเคราะห์ด้วย")
            appendLine()
            appendLine("กรุณาให้ priorityTargets จำนวน 2-3 ข้อที่เร่งด่วนที่สุด และเขียนทุกช่องด้วยภาษาสมมติฐานที่กระชับแต่ลึกซึ้งครบทุกมิติ")
        }
    }

    fun buildRefinementPrompt(
        existingPayload: ClinicalCasePayload,
        newFollowUp: FollowUpLog
    ): String {
        val prev = existingPayload.formulation
        return buildString {
            appendLine("นี่คือการทดสอบและปรับปรุงสมมติฐาน (Iterative Working Hypothesis Loop) สำหรับเคส ${existingPayload.input.caseCode}")
            appendLine("ข้อมูลพื้นฐานเดิม:")
            appendLine("- อายุ/ช่วงวัย: ${existingPayload.input.ageYears} ปี (${existingPayload.input.ageBand.labelTh})")
            appendLine("- Focus Question เดิม: ${prev?.focusQuestion.orEmpty()}")
            appendLine("- Summers Part 1 เดิม: ${prev?.summers4Part?.part1SummarizingStatement.orEmpty()}")
            appendLine("- Central Conflict เดิม: ${prev?.dynamicChain?.centralConflictOrDeficit.orEmpty()}")
            appendLine("- Priority Targets เดิม: ${prev?.priorityTargets?.joinToString(" | ").orEmpty()}")
            appendLine()
            appendLine("ประวัติติดตามผลที่ผ่านมา:")
            existingPayload.followUps.forEachIndexed { idx, log ->
                appendLine("${idx + 1}. Scale: ${log.scaleName} (${log.scoreText}) | ข้อสังเกต: ${log.observationNote}")
            }
            appendLine()
            appendLine("ข้อมูลติดตามใหม่ล่าสุดที่ต้องนำมาทดสอบและปรับสมมติฐาน:")
            appendLine("- Rating Scale / แบบประเมิน: ${newFollowUp.scaleName} คะแนน: ${newFollowUp.scoreText}")
            appendLine("- ข้อสังเกตใหม่/ปฏิกิริยาต่อการรักษา/ยา: ${newFollowUp.observationNote}")
            appendLine()
            appendLine("กรุณาอัปเดต Case Formulation & Treatment Plan ฉบับปรับปรุงในรูปแบบ JSON ตาม Schema เดิม โดยระบุชัดเจนว่าหลักฐานใหม่นี้สนับสนุนหรือขัดแย้งกับสมมติฐานเดิมอย่างไร (Keep an Open Mind)")
        }
    }

    fun buildConsultationContextPrompt(payload: ClinicalCasePayload): String {
        val f = payload.formulation
        return buildString {
            appendLine("บริบทเคสปัจจุบันสำหรับให้คำปรึกษาเชิงคลินิก (รหัสเคส: ${payload.input.caseCode}, อายุ ${payload.input.ageYears} ปี, ช่วงวัย ${payload.input.ageBand.labelTh}):")
            if (f != null) {
                appendLine("Focus Question: ${f.focusQuestion}")
                appendLine("Summers Part 1: ${f.summers4Part.part1SummarizingStatement}")
                appendLine("Nondynamic (Bio): ${f.summers4Part.part2NondynamicFactors}")
                appendLine("Central Conflict & Defenses: ${f.dynamicChain.centralConflictOrDeficit} | Defenses: ${f.dynamicChain.defenseMechanisms}")
                appendLine("Top Priority Targets: ${f.priorityTargets.joinToString("; ")}")
                appendLine("Transference/Resistance Risk: ${f.treatmentPlan.transferenceCountertransference}")
                appendLine("Medication Meaning: ${f.treatmentPlan.medicationMeaningAdherence}")
            } else {
                appendLine("ข้อมูลดิบ: ${payload.input.rawNarrative.ifBlank { payload.input.voiceTranscript }}")
            }
            appendLine("กรุณาตอบคำถามของแพทย์/ผู้ดูแลเคสด้วยภาษาไทยที่ชัดเจน อิงหลัก Case Formulation & Psychodynamic Conceptualization ใช้ภาษาสมมติฐาน และเน้นการนำไปใช้ได้จริง")
        }
    }
}
