package com.example.data

/**
 * Curated Thai reference content grounded directly in the attached 5-page worksheet:
 * "Case Formulation & Psychodynamic Conceptualization" — อ.นพ.ธันวรุจน์ บูรณสุขสกุล
 * รพ.จุฬาลงกรณ์ สภากาชาดไทย คณะแพทยศาสตร์ จุฬาลงกรณ์มหาวิทยาลัย (25 ธันวาคม 2569)
 */
object ClinicalWorksheetData {

    data class ComparisonRow(
        val dimension: String,
        val diagnosticApproach: String,
        val formulationApproach: String
    )

    data class MindmapAxis(
        val number: Int,
        val title: String,
        val subtitle: String,
        val bullets: List<String>
    )

    data class WorkflowStepGuide(
        val stepNumber: Int,
        val code: String,
        val titleTh: String,
        val summary: String,
        val keyPoints: List<String>,
        val outputLabel: String
    )

    data class MatrixStepGuide(
        val step: Int,
        val title: String,
        val targetCell: String,
        val rationale: String
    )

    val comparisonRows = listOf(
        ComparisonRow(
            dimension = "รูปแบบและจุดมุ่งหมาย",
            diagnosticApproach = "Descriptive label ตามเกณฑ์ DSM-5-TR เพื่อจัดกลุ่มโรคและสื่อสาร/เบิกสิทธิ์ (What happened)",
            formulationApproach = "Explanatory summary เชิงเหตุผลเฉพาะราย เพื่อตอบว่าทำไมจึงเกิดอาการ (Why & How)"
        ),
        ComparisonRow(
            dimension = "มุมมองต่อผู้ป่วย",
            diagnosticApproach = "What is shared มองสิ่งที่เด็กมีร่วมกับเกณฑ์วินิจฉัย อาจเกิดการ Lumping เด็กที่ต่างกัน",
            formulationApproach = "What is unique มองความเฉพาะตัวของเด็กแต่ละคน ครอบครัว โรงเรียน และวัฒนธรรม ลดการตีตรา"
        ),
        ComparisonRow(
            dimension = "การใช้ทฤษฎี",
            diagnosticApproach = "Theory-neutral / Atheoretical ยึดอาการเป็นหลัก ไม่ต้องอธิบายสาเหตุเชิงลึก",
            formulationApproach = "Informed by theory ใช้ทฤษฎีพัฒนาการ ชีวภาพ พฤติกรรม ความคิด และจิตพลศาสตร์อย่างสมเหตุสมผล"
        ),
        ComparisonRow(
            dimension = "บทบาทต่อการรักษา",
            diagnosticApproach = "Identifies general treatment (ระบุแนวทางรักษามาตรฐานตามกลุ่มโรค)",
            formulationApproach = "Informs & tailors treatment (จัดลำดับเทคนิค คาดการณ์ Transference, Resistance และปฏิกิริยาต่อยา)"
        ),
        ComparisonRow(
            dimension = "ลักษณะภาษาที่ใช้",
            diagnosticApproach = "Reporting: \"เด็กคลอดก่อนกำหนด แม่ซึมเศร้าหลังคลอด จึงมีอาการกลัวการแยกจาก\"",
            formulationApproach = "Formulating: \"เป็นไปได้ว่าภาวะซึมเศร้าของแม่ส่งผลต่อความผูกพันที่มั่นคง ทำให้เด็กแยกตัวได้ยากขึ้น\" (ภาษาสมมติฐานที่ปรับแก้ได้)"
        )
    )

    val mindmapAxes = listOf(
        MindmapAxis(
            number = 1,
            title = "แก่นหลัก & ข้อควรระวังเฉพาะในเด็ก",
            subtitle = "Core Principles & Pediatric Nuances",
            bullets = listOf(
                "Jaspers: Understanding (เข้าใจ) + Explaining (อธิบาย)",
                "Formulating ≠ Reporting: ตั้งสมมติฐานเชื่อมโยงเหตุผล",
                "Two Chief Complaints: ฟังทั้งมุมผู้ใหญ่และมุมเด็ก",
                "หลีกเลี่ยง Adult Jargon • แยก Family & School ชัดเจน",
                "Canary in the Coal Mine: เด็กอาจสะท้อนปัญหาครอบครัว"
            )
        ),
        MindmapAxis(
            number = 2,
            title = "โครงสร้าง 5Ps × Biopsychosocial",
            subtitle = "Contextual Multi-Axis Matrix",
            bullets = listOf(
                "Presenting: แตกปัญหาเป็น 5 มิติ (Cog/Emo/Beh/Phy/Inter)",
                "Predisposing (Why me?): พันธุกรรม พื้นอารมณ์ ปมเดิม",
                "Precipitating (Why now?): ตัวกระตุ้นล่าสุด / ความสูญเสีย",
                "Perpetuating (Why continue?): ปัจจัยคงอาการ / อุปสรรค",
                "Protective (What can I rely on?): จุดแข็ง & แหล่งสนับสนุน"
            )
        ),
        MindmapAxis(
            number = 3,
            title = "ทฤษฎีพัฒนาการ & บริบทระบบนิเวศ",
            subtitle = "Nature × Nurture Across Ages",
            bullets = listOf(
                "Prenatal & Temperament: พันธุกรรม, 9 มิติ (Thomas & Chess)",
                "0–3 ปี (Dyadic): Trust, Attachment, Object Constancy",
                "3–6 ปี (Triadic): Oedipal Conflict, Superego, Identification",
                "6–12 ปี: ทักษะ & เพื่อน → 13–18 ปี: Identity",
                "Piaget • Erikson • Mahler • Winnicott • Bronfenbrenner"
            )
        ),
        MindmapAxis(
            number = 4,
            title = "ทฤษฎีความคิด พฤติกรรม & สังคม",
            subtitle = "CBT, Learning & Interpersonal",
            bullets = listOf(
                "Cognitive (Beck): Products (AT), Processes, Schemata",
                "Behavioral (ABC): Antecedent → Behavior → Consequence",
                "Social Learning (Bandura): Modeling & Self-Efficacy",
                "Interpersonal (Sullivan): Peer & Chumship",
                "CPS (Greene & Ablon) & Mindful Formulation"
            )
        ),
        MindmapAxis(
            number = 5,
            title = "4 โมเดลหลักทาง Psychodynamic",
            subtitle = "Intrapsychic & Relational Lens",
            bullets = listOf(
                "Ego Psychology: Id/Ego/Superego, Conflict, Defenses",
                "Object Relations: Self-Other Representations, Splitting",
                "Self Psychology: Mirroring, Cohesive / Fragile / Fragmented",
                "Attachment & Mentalization: IWM, Secure/Insecure, Empathy",
                "Malan's Triangles: Conflict (D-A-F) & Person (O-T-P)"
            )
        ),
        MindmapAxis(
            number = 6,
            title = "การประยุกต์ใช้ทางคลินิก & การรักษา",
            subtitle = "Actionable Clinical Integration",
            bullets = listOf(
                "Dynamic (Cross-section) + Genetic (Longitudinal)",
                "Summers 4-Part: บูรณาการ Neurobiology + Central Conflict",
                "Four Perspectives: Cure / Guide / Interrupt / Re-script",
                "Pharmacotherapy Meaning: ความหมายของยา & Adherence",
                "Sharing Formulation & Consultation Letter (รู้กลุ่มผู้อ่าน)"
            )
        )
    )

    val workflowSteps = listOf(
        WorkflowStepGuide(
            stepNumber = 1,
            code = "DESCRIBE",
            titleTh = "บรรยายปัญหาและแบบแผน",
            summary = "สำรวจอาการนำจากทั้งผู้ใหญ่และเด็ก พร้อมภาพรวมบุคลิกภาพ 5 ด้าน",
            keyPoints = listOf(
                "The Problem: Two Chief Complaints (ผู้ใหญ่+เด็ก), แยก 5 มิติ (Cog/Emo/Beh/Phy/Inter), คัดกรอง Red Flags & Setting",
                "The Person (5 ด้าน): Self, Relationships, Adapting, Cognition (Mentalization/Reality Test), Work & Play"
            ),
            outputLabel = "ผลลัพธ์: ตั้ง \"Focus Question\" (เจาะจง 1–2 ประเด็นหลัก)"
        ),
        WorkflowStepGuide(
            stepNumber = 2,
            code = "REVIEW",
            titleTh = "ทบทวนพัฒนาการตามลำดับเวลา",
            summary = "เชื่อม Nature × Nurture ตั้งแต่ก่อนคลอดจนถึงวัยรุ่นด้วย Chronology Rule",
            keyPoints = listOf(
                "Prenatal/Birth • 0–3 ปี (Dyadic) • 3–6 ปี (Triadic) • 6–12 ปี (ทักษะ/เพื่อน/Bullying) • 13–18 ปี (Identity/สื่อ/สารเสพติด)",
                "Chronology Rule: เกิดเร็ว (0–3 ปี) → ผลกระทบกว้าง (Global) | เกิดช้า → เฉพาะจุด (Circumscribed)"
            ),
            outputLabel = "ผลลัพธ์: Timeline พัฒนาการและรอยแยกที่สัมพันธ์กับอาการ"
        ),
        WorkflowStepGuide(
            stepNumber = 3,
            code = "LINK",
            titleTh = "เชื่อมโยงด้วยทฤษฎี (สมมติฐาน)",
            summary = "ใช้ 6 Organizing Ideas (Cabaniss) และเชื่อม Nondynamic ↔ Dynamic",
            keyPoints = listOf(
                "1. Trauma & Complex Stress  2. Early Cog/Emo Difficulties  3. Conflict & Defense",
                "4. Object Relations  5. Development of Self  6. Attachment & Mentalization",
                "เชื่อมชีววิทยา/ADHD ว่าปั่นปมขัดแย้งเดิมอย่างไร ด้วยภาษาสมมติฐาน (\"เป็นไปได้ว่า...\")"
            ),
            outputLabel = "ผลลัพธ์: Working Hypothesis ที่อ่อนน้อมและปรับแก้ได้"
        ),
        WorkflowStepGuide(
            stepNumber = 4,
            code = "PREDICT & PLAN",
            titleTh = "คาดการณ์และวางแผนการรักษา",
            summary = "จัดลำดับเทคนิค EBT คาดการณ์อุปสรรคในการบำบัด และการรับรู้ต่อยา",
            keyPoints = listOf(
                "จัดลำดับ Bio/Psy/Soc & Four Perspectives (Cure / Guide / Interrupt / Re-script + ข้อควรระวัง)",
                "คาดการณ์ Transference, Countertransference, Therapy-Interfering Behavior & ความหมายของยา",
                "วางแผน Sharing Formulation & Consultation Letter ให้เหมาะกับผู้อ่าน"
            ),
            outputLabel = "ผลลัพธ์: Treatment Plan + Prognosis + Consultation Letter"
        )
    )

    val sevenStepMatrixGuide = listOf(
        MatrixStepGuide(1, "Step 1: Biological (ทั้ง 4 แถว)", "Nondynamic First", "ประเมินชีวภาพก่อนเสมอ: พันธุกรรม โรคทางกาย/สมอง Temperament สารเสพติด การตอบสนองต่อยา"),
        MatrixStepGuide(2, "Step 2: Social & Cultural (ปัจจุบัน)", "Precipitating / Perpetuating / Protective", "บริบทโรงเรียน เพื่อน ครอบครัวปัจจุบัน วัฒนธรรม/สื่อ อุปสรรคการรักษา และแรงสนับสนุน"),
        MatrixStepGuide(3, "Step 3: Social & Cultural (อดีต)", "Predisposing", "ครอบครัวเดิม ภาวะเศรษฐกิจ ความยากจน และเหตุการณ์บอบช้ำในอดีต (Trauma)"),
        MatrixStepGuide(4, "Step 4: Psychological Predisposing", "Attachment & ปมเดิม", "รูปแบบความผูกพัน ความเปราะบางทางอารมณ์ และ Schema ตั้งต้น"),
        MatrixStepGuide(5, "Step 5: Psychological Precipitating", "Triggering Loss", "ความสูญเสียหรือเหตุการณ์ที่ไปกระตุ้นปมความขัดแย้งเดิม"),
        MatrixStepGuide(6, "Step 6: Psychological Perpetuating", "Defenses & Gains", "กลไกป้องกันที่ไม่เหมาะสม (Maladaptive Defenses) และ Primary/Secondary Gain"),
        MatrixStepGuide(7, "Step 7: Psychological Protective", "Strengths & Resilience", "Insight, Ego Strength, Mentalization และความยืดหยุ่นทางใจ")
    )
}
