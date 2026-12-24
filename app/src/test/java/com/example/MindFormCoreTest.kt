package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AgeBand
import com.example.data.Bps5PsMatrix7Step
import com.example.data.Cabaniss6Ideas
import com.example.data.ChatMessage
import com.example.data.ClinicalCasePayload
import com.example.data.ClinicalCaseRecord
import com.example.data.ClinicalInputData
import com.example.data.ClinicalJsonCodec
import com.example.data.DevelopmentalReview
import com.example.data.DynamicAdjustmentChain
import com.example.data.FollowUpLog
import com.example.data.FormulationResult
import com.example.data.InputMode
import com.example.data.MalansTriangles
import com.example.data.Person5Domains
import com.example.data.Problem5Dimensions
import com.example.data.Summers4Part
import com.example.data.TreatmentPlanAndPrediction
import com.example.export.ReportExporter
import com.example.security.CryptoManager
import com.example.security.PiiDeidentifier
import com.example.security.VaultAuthManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MindFormCoreTest {

    @Test
    fun pii_deidentifier_scans_and_scrubs_thai_sensitive_data() {
        val raw = "ผู้ป่วย HN: 67-12345 บัตร 1-1002-00345-67-8 โทร 081-234-5678 หรือ 02-123-4567 อีเมล parent@example.com"
        val scan = PiiDeidentifier.scan(raw)
        assertEquals(1, scan.thaiIdCount)
        assertEquals(2, scan.phoneCount)
        assertEquals(1, scan.emailCount)
        assertEquals(1, scan.hnCount)
        assertTrue(scan.hasFindings)

        val scrubbed = PiiDeidentifier.scrub(raw)
        assertFalse(scrubbed.contains("1-1002-00345-67-8"))
        assertFalse(scrubbed.contains("081-234-5678"))
        assertFalse(scrubbed.contains("parent@example.com"))
        assertFalse(scrubbed.contains("67-12345"))
        assertTrue(scrubbed.contains("[เลขบัตรประชาชนถูกปิดบัง]"))
        assertTrue(scrubbed.contains("[เบอร์โทรศัพท์ถูกปิดบัง]"))
    }

    @Test
    fun clinical_json_codec_round_trips_full_payload() {
        val original = sampleRecord().payload
        val encoded = ClinicalJsonCodec.encodePayload(original)
        val decoded = ClinicalJsonCodec.decodePayload(encoded)

        assertEquals(original.revisionCount, decoded.revisionCount)
        assertEquals(original.input.caseCode, decoded.input.caseCode)
        assertEquals(original.input.ageBand, decoded.input.ageBand)
        assertEquals(original.formulation?.focusQuestion, decoded.formulation?.focusQuestion)
        assertEquals(original.formulation?.priorityTargets, decoded.formulation?.priorityTargets)
        assertEquals(
            original.formulation?.dynamicChain?.centralConflictOrDeficit,
            decoded.formulation?.dynamicChain?.centralConflictOrDeficit
        )
        assertEquals(
            original.formulation?.bps5PsMatrix?.bioPredisposing,
            decoded.formulation?.bps5PsMatrix?.bioPredisposing
        )
        assertEquals(
            original.formulation?.summers4Part?.part3PsychodynamicExplanation,
            decoded.formulation?.summers4Part?.part3PsychodynamicExplanation
        )
        assertEquals(original.followUps.size, decoded.followUps.size)
        assertEquals(original.chatHistory.size, decoded.chatHistory.size)
    }

    @Test
    fun passphrase_backup_encryption_round_trips_and_rejects_wrong_password() {
        val secretThai = """{"caseCode":"MF-TEST","note":"ข้อมูลลับทางคลินิก"}"""
        val encrypted = CryptoManager.encryptWithPassphrase(secretThai, "StrongPass123")
        assertFalse(encrypted.contains("MF-TEST"))
        assertFalse(encrypted.contains("ข้อมูลลับ"))

        val decrypted = CryptoManager.decryptWithPassphrase(encrypted, "StrongPass123")
        assertEquals(secretThai, decrypted)

        val wrongResult = runCatching {
            CryptoManager.decryptWithPassphrase(encrypted, "WrongPass999")
        }
        assertTrue("Expected decryption failure for wrong passphrase", wrongResult.isFailure)
    }

    @Test
    fun vault_auth_manager_sets_verifies_and_locks_out() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val auth = VaultAuthManager(context)
        auth.clearAll()
        assertFalse(auth.isPinConfigured())

        auth.setPin("246810")
        assertTrue(auth.isPinConfigured())
        assertTrue(auth.verifyPin("246810") is VaultAuthManager.PinVerifyResult.Success)

        repeat(4) { i ->
            val res = auth.verifyPin("000000")
            assertTrue(res is VaultAuthManager.PinVerifyResult.Invalid)
            assertEquals(4 - i, (res as VaultAuthManager.PinVerifyResult.Invalid).remainingAttempts)
        }
        val fifth = auth.verifyPin("000000")
        assertTrue(fifth is VaultAuthManager.PinVerifyResult.LockedOut)
        assertTrue(auth.getRemainingLockoutSeconds() > 0L)
        auth.clearAll()
    }

    @Test
    fun report_exporter_generates_valid_markdown_and_encrypted_backup() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val record = sampleRecord()

        val mdFile = ReportExporter.exportMarkdownReport(context, record)
        assertTrue(mdFile.exists() && mdFile.length() > 100L)
        val mdText = mdFile.readText(Charsets.UTF_8)
        assertTrue(mdText.contains("MF-901"))
        assertTrue(mdText.contains("Summers 4-Part Formulation"))
        assertTrue(mdText.contains("Consultation Letter"))

        val encodedJson = ClinicalJsonCodec.encodePayload(record.payload)
        val encrypted = CryptoManager.encryptWithPassphrase(encodedJson, "ClinicKey42")
        val backupFile = ReportExporter.writeEncryptedBackupFile(context, encrypted)
        assertTrue(backupFile.exists() && backupFile.name.endsWith(".mfenc"))
        val restoredJson = CryptoManager.decryptWithPassphrase(backupFile.readText(Charsets.UTF_8), "ClinicKey42")
        val restored = ClinicalJsonCodec.decodePayload(restoredJson)
        assertEquals("MF-901", restored.input.caseCode)
        assertEquals("น้องเอ", restored.input.pseudonym)
    }

    private fun sampleRecord(): ClinicalCaseRecord {
        return ClinicalCaseRecord(
            id = "case-test-1",
            caseCode = "MF-901",
            ageBand = AgeBand.SCHOOL_6_12,
            createdAt = 1_700_000_000_000L,
            updatedAt = 1_700_000_000_000L,
            hasRedFlag = true,
            hasFormulation = true,
            followUpCount = 1,
            inputMode = InputMode.TEXT,
            encryptionAlgo = "AES-256-GCM",
            payload = ClinicalCasePayload(
                input = ClinicalInputData(
                    caseCode = "MF-901",
                    pseudonym = "น้องเอ",
                    ageYears = "10",
                    ageBand = AgeBand.SCHOOL_6_12,
                    caregiverComplaint = "ไม่ยอมไปโรงเรียนช่วงเช้า",
                    childComplaint = "กลัวแม่เป็นอะไรไปเวลาห่างกัน"
                ),
                formulation = FormulationResult(
                    focusQuestion = "เป็นไปได้ว่าความวิตกกังวลเมื่อแยกจากสัมพันธ์กับความรู้สึกไม่มั่นคงในช่วง 0–3 ปีหรือไม่",
                    redFlagsDetected = listOf("หยุดเรียนต่อเนื่อง 2 สัปดาห์"),
                    twoChiefAdultPerspective = "ผู้ปกครองกังวลเรื่องผลการเรียน",
                    twoChiefChildPerspective = "เด็กกังวลความปลอดภัยของแม่",
                    canaryInCoalMineNote = "อาจสะท้อนความเครียดในครอบครัว",
                    presenting5Dim = Problem5Dimensions("คิดกังวล", "ตื่นตระหนก", "หลีกเลี่ยง", "ปวดท้อง", "ติดแม่"),
                    person5Domains = Person5Domains("ขาดความมั่นใจ", "พึ่งพิงผู้ดูแล", "Avoidance", "Mentalization พอใช้", "เรียนได้เมื่อสบายใจ"),
                    developmentalReview = DevelopmentalReview("Temperament slow-to-warm-up", "แม่ซึมเศร้าหลังคลอด", "ติดแม่มาก", "เพิ่งย้ายโรงเรียน", "-", "เริ่มกระทบกว้างช่วงต้น"),
                    cabaniss6Ideas = Cabaniss6Ideas("-", "กังวลง่าย", "Conflict: อยากโต vs กลัวเสียแม่", "Object relation เปราะบาง", "Self ต้องการ mirroring", "Insecure attachment", "พื้นอารมณ์ไวเพิ่มปมแยกจาก"),
                    dynamicChain = DynamicAdjustmentChain("พื้นอารมณ์ไว + ย้ายโรงเรียน", "ความขัดแย้งเรื่องการแยกตัว", "กลัวถูกทอดทิ้ง", "Avoidance / Somatization", "Immature", "สื่อสารความกังวลได้", "หยุดเรียนเพื่อลดกังวล (Primary gain)", "Cross-sectional", "Longitudinal"),
                    malansTriangles = MalansTriangles("หลีกเลี่ยง", "กลัวแม่หายไป", "โกรธ/น้อยใจ", "การพรากจากเดิม", "พึ่งพิงแพทย์", "ติดแม่"),
                    bps5PsMatrix = Bps5PsMatrix7Step("พันธุกรรมวิตกกังวล", "นอนน้อย", "ตื่นตัวสูง", "สุขภาพแข็งแรง", "ย้ายโรงเรียน", "แม่ช่วยเลี่ยง", "มีครูใส่ใจ", "แม่ซึมเศร้าหลังคลอด", "Insecure attachment", "กระตุ้นปมแยกจาก", "Somatization", "Insight เริ่มดี"),
                    summers4Part = Summers4Part("สรุป Case", "Nondynamic Bio", "Central Conflict", "คาดการณ์การตอบสนอง"),
                    priorityTargets = listOf("สร้างแผนกลับเข้าโรงเรียนแบบขั้นบันได", "สนับสนุนผู้ปกครองเรื่องการตอบสนองอารมณ์"),
                    treatmentPlan = TreatmentPlanAndPrediction(
                        biologicalPlan = "ปรับสุขอนามัยการนอน",
                        psychologicalPlan = "CBT + Parent work",
                        socialFamilySchoolPlan = "ประสานครูประจำชั้นให้มีจุดพักใจ",
                        sharingConsultationLetter = "เรียนคุณครูประจำชั้น น้องเอกำลังฝึกความมั่นใจในการปรับตัวกับโรงเรียนใหม่"
                    ),
                    generatedByModel = "gemini-4-hydrogen"
                ),
                followUps = listOf(FollowUpLog(scaleName = "SCARED", scoreText = "24", observationNote = "เริ่มเข้าห้องเรียนได้ครึ่งวัน")),
                chatHistory = listOf(ChatMessage(role = "user", content = "ควรประสานครูอย่างไร")),
                revisionCount = 2
            )
        )
    }
}
