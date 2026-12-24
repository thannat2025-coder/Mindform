/* MindForm Web — Clinical Reference Data & Schemas
 * Grounded directly in the 5-page Chula Child & Adolescent Psychiatry Worksheet:
 * "Case Formulation & Psychodynamic Conceptualization" — อ.นพ.ธันวรุจน์ บูรณสุขสกุล
 * รพ.จุฬาลงกรณ์ สภากาชาดไทย คณะแพทยศาสตร์ จุฬาลงกรณ์มหาวิทยาลัย (25 ธันวาคม 2569)
 */
(function (global) {
  'use strict';

  const AGE_BANDS = [
    {
      id: 'EARLY_0_3',
      labelTh: '0–3 ปี',
      developmentalStage: 'Dyadic: Trust, Attachment & Object Constancy',
      chronologyHint: 'ปัญหาที่เกิดในช่วงนี้มักส่งผลกระทบแบบกว้าง (Global)'
    },
    {
      id: 'PRESCHOOL_3_6',
      labelTh: '3–6 ปี',
      developmentalStage: 'Triadic: Oedipal Conflict, Superego & Identification',
      chronologyHint: 'เริ่มเชื่อมโยงบทบาทพ่อ-แม่-ลูก และการกำกับอารมณ์'
    },
    {
      id: 'SCHOOL_6_12',
      labelTh: '6–12 ปี',
      developmentalStage: 'Industry, School Skills, Peers & Bullying',
      chronologyHint: 'แยกบริบทครอบครัวกับโรงเรียนให้ชัดเจน หากเริ่มเกิดช่วงนี้มักจำกัดเฉพาะจุดมากขึ้น (Circumscribed)'
    },
    {
      id: 'ADOLESCENT_13_18',
      labelTh: '13–18 ปี',
      developmentalStage: 'Identity, Body, Media & Substance Exploration',
      chronologyHint: 'ให้ความสำคัญกับอัตลักษณ์ อิสระ กลุ่มเพื่อน และมุมมองของวัยรุ่นเอง'
    }
  ];

  const RED_FLAG_OPTIONS = [
    'ความคิด/พฤติกรรมทำร้ายตนเอง',
    'เสี่ยงฆ่าตัวตาย',
    'ถูกทารุณกรรม/ล่วงละเมิด',
    'อาการทางจิต (Psychosis)',
    'ปฏิเสธโรงเรียนรุนแรง',
    'ใช้สารเสพติด',
    'ก้าวร้าว/เสี่ยงอันตรายต่อผู้อื่น',
    'ภาวะซึมเศร้ารุนแรง/ไม่นอน'
  ];

  const COMMON_RATING_SCALES = [
    'SDQ (ผู้ปกครอง/ครู)',
    'PSC-17',
    'PHQ-A (วัยรุ่น)',
    'SCARED / GAD-7',
    'SNAP-IV (ADHD/ODD)',
    'CGAS / Functioning',
    'Clinical Observation'
  ];

  // Page 1: Diagnostic Approach / Reporting vs Case & Psychodynamic Formulation
  const COMPARISON_ROWS = [
    {
      dimension: 'รูปแบบและจุดมุ่งหมาย',
      diagnostic: 'Descriptive label ตามเกณฑ์ DSM-5-TR เพื่อจัดกลุ่มโรคและสื่อสาร/เบิกสิทธิ์ (What happened)',
      formulation: 'Explanatory summary เชิงเหตุผลเฉพาะราย เพื่อตอบว่าทำไมจึงเกิดอาการ (Why & How)'
    },
    {
      dimension: 'มุมมองต่อผู้ป่วย',
      diagnostic: 'What is shared มองสิ่งที่เด็กมีร่วมกับเกณฑ์วินิจฉัย อาจเกิดการ Lumping เด็กที่ต่างกัน',
      formulation: 'What is unique มองความเฉพาะตัวของเด็กแต่ละคน ครอบครัว โรงเรียน และวัฒนธรรม ลดการตีตรา'
    },
    {
      dimension: 'การใช้ทฤษฎี',
      diagnostic: 'Theory-neutral / Atheoretical ยึดอาการเป็นหลัก ไม่ต้องอธิบายสาเหตุเชิงลึก',
      formulation: 'Informed by theory ใช้ทฤษฎีพัฒนาการ ชีวภาพ พฤติกรรม ความคิด และจิตพลศาสตร์อย่างสมเหตุสมผล'
    },
    {
      dimension: 'บทบาทต่อการรักษา',
      diagnostic: 'Identifies general treatment (ระบุแนวทางรักษามาตรฐานตามกลุ่มโรค)',
      formulation: 'Informs & tailors treatment (จัดลำดับเทคนิค คาดการณ์ Transference, Resistance และปฏิกิริยาต่อยา)'
    },
    {
      dimension: 'ลักษณะภาษาที่ใช้',
      diagnostic: 'Reporting: "เด็กคลอดก่อนกำหนด แม่ซึมเศร้าหลังคลอด จึงมีอาการกลัวการแยกจาก"',
      formulation: 'Formulating: "เป็นไปได้ว่าภาวะซึมเศร้าของแม่ส่งผลต่อความผูกพันที่มั่นคง ทำให้เด็กแยกตัวได้ยากขึ้น" (ภาษาสมมติฐานที่ปรับแก้ได้)'
    }
  ];

  // Page 2: Master Mindmap (6 Axes)
  const MINDMAP_AXES = [
    {
      number: 1,
      side: 'left',
      color: '#185A8C',
      title: 'แก่นหลัก & ข้อควรระวังเฉพาะในเด็ก',
      subtitle: 'Core Principles & Pediatric Nuances',
      bullets: [
        'Jaspers: Understanding (เข้าใจ) + Explaining (อธิบาย)',
        'Formulating ≠ Reporting: ตั้งสมมติฐานเชื่อมโยงเหตุผล',
        'Two Chief Complaints: ฟังทั้งมุมผู้ใหญ่และมุมเด็ก',
        'หลีกเลี่ยง Adult Jargon • แยก Family & School ชัดเจน',
        'Canary in the Coal Mine: เด็กอาจสะท้อนปัญหาครอบครัว'
      ]
    },
    {
      number: 2,
      side: 'left',
      color: '#1F7A70',
      title: 'โครงสร้าง 5Ps × Biopsychosocial',
      subtitle: 'Contextual Multi-Axis Matrix',
      bullets: [
        'Presenting: แตกปัญหาเป็น 5 มิติ (Cog/Emo/Beh/Phy/Inter)',
        'Predisposing (Why me?): พันธุกรรม พื้นอารมณ์ ปมเดิม',
        'Precipitating (Why now?): ตัวกระตุ้นล่าสุด / ความสูญเสีย',
        'Perpetuating (Why continue?): ปัจจัยคงอาการ / อุปสรรค',
        'Protective (What can I rely on?): จุดแข็ง & แหล่งสนับสนุน'
      ]
    },
    {
      number: 3,
      side: 'left',
      color: '#6343A8',
      title: 'ทฤษฎีพัฒนาการ & บริบทระบบนิเวศ',
      subtitle: 'Nature × Nurture Across Ages',
      bullets: [
        'Prenatal & Temperament: พันธุกรรม, 9 มิติ (Thomas & Chess)',
        '0–3 ปี (Dyadic): Trust, Attachment, Object Constancy',
        '3–6 ปี (Triadic): Oedipal Conflict, Superego, Identification',
        '6–12 ปี: ทักษะ & เพื่อน → 13–18 ปี: Identity',
        'Piaget • Erikson • Mahler • Winnicott • Bronfenbrenner'
      ]
    },
    {
      number: 4,
      side: 'right',
      color: '#A5651A',
      title: 'ทฤษฎีความคิด พฤติกรรม & สังคม',
      subtitle: 'CBT, Learning & Interpersonal',
      bullets: [
        'Cognitive (Beck): Products (AT), Processes, Schemata',
        'Behavioral (ABC): Antecedent → Behavior → Consequence',
        'Social Learning (Bandura): Modeling & Self-Efficacy',
        'Interpersonal (Sullivan): Peer & Chumship',
        'CPS (Greene & Ablon) & Mindful Formulation'
      ]
    },
    {
      number: 5,
      side: 'right',
      color: '#A22C4D',
      title: '4 โมเดลหลักทาง Psychodynamic',
      subtitle: 'Intrapsychic & Relational Lens',
      bullets: [
        'Ego Psychology: Id/Ego/Superego, Conflict, Defenses',
        'Object Relations: Self-Other Representations, Splitting',
        'Self Psychology: Mirroring, Cohesive / Fragile / Fragmented',
        'Attachment & Mentalization: IWM, Secure/Insecure, Empathy',
        "Malan's Triangles: Conflict (D-A-F) & Person (O-T-P)"
      ]
    },
    {
      number: 6,
      side: 'right',
      color: '#2F6F5E',
      title: 'การประยุกต์ใช้ทางคลินิก & การรักษา',
      subtitle: 'Actionable Clinical Integration',
      bullets: [
        'Dynamic (Cross-section) + Genetic (Longitudinal)',
        'Summers 4-Part: บูรณาการ Neurobiology + Central Conflict',
        'Four Perspectives: Cure / Guide / Interrupt / Re-script',
        'Pharmacotherapy Meaning: ความหมายของยา & Adherence',
        'Sharing Formulation & Consultation Letter (รู้กลุ่มผู้อ่าน)'
      ]
    }
  ];

  // Page 3: 4-Step Clinical Workflow
  const WORKFLOW_STEPS = [
    {
      stepNumber: 1,
      code: 'DESCRIBE',
      color: '#185A8C',
      titleTh: 'บรรยายปัญหาและแบบแผน',
      summary: 'สำรวจอาการนำจากทั้งผู้ใหญ่และเด็ก พร้อมภาพรวมบุคลิกภาพ 5 ด้าน',
      keyPoints: [
        'The Problem: Two Chief Complaints (ผู้ใหญ่+เด็ก), แยก 5 มิติ (Cog/Emo/Beh/Phy/Inter), คัดกรอง Red Flags & Setting',
        'The Person (5 ด้าน): Self (Identity/Esteem), Relationships (Trust/Intimacy), Adapting (Defenses/Impulse/Emotion), Cognition (Mentalization/Reality Test), Work & Play'
      ],
      outputLabel: 'ผลลัพธ์: ตั้ง "Focus Question" (เจาะจง 1–2 ประเด็นหลัก)'
    },
    {
      stepNumber: 2,
      code: 'REVIEW',
      color: '#1F7A70',
      titleTh: 'ทบทวนพัฒนาการตามลำดับเวลา',
      summary: 'เชื่อม Nature × Nurture ตั้งแต่ก่อนคลอดจนถึงวัยรุ่นด้วย Chronology Rule',
      keyPoints: [
        'Prenatal/Birth • 0–3 ปี (Dyadic) • 3–6 ปี (Triadic) • 6–12 ปี (ทักษะ/เพื่อน/Bullying) • 13–18 ปี (Identity/ร่างกาย/สารเสพติด/สื่อ)',
        'Chronology Rule: เกิดเร็ว (0–3 ปี) → ผลกระทบกว้าง (Global) | เกิดช้า → เฉพาะจุด (Circumscribed)'
      ],
      outputLabel: 'ผลลัพธ์: Timeline พัฒนาการและรอยแยกที่สัมพันธ์กับอาการ'
    },
    {
      stepNumber: 3,
      code: 'LINK',
      color: '#A22C4D',
      titleTh: 'เชื่อมโยงด้วยทฤษฎี (สมมติฐาน)',
      summary: 'ใช้ 6 Organizing Ideas (Cabaniss) และเชื่อม Nondynamic ↔ Dynamic',
      keyPoints: [
        '1. Trauma & Complex Stress • 2. Early Cognitive/Emotional Difficulties • 3. Conflict & Defense',
        '4. Object Relations • 5. Development of Self • 6. Attachment & Mentalization',
        'เชื่อมชีววิทยา/ADHD ว่าปั่นปมขัดแย้งเดิมอย่างไร ด้วยภาษาสมมติฐาน ("เป็นไปได้ว่า...", "อาจสะท้อนถึง...")'
      ],
      outputLabel: 'ผลลัพธ์: Working Hypothesis ที่อ่อนน้อมและปรับแก้ได้'
    },
    {
      stepNumber: 4,
      code: 'PREDICT & PLAN',
      color: '#2E409A',
      titleTh: 'คาดการณ์และวางแผนการรักษา',
      summary: 'จัดลำดับเทคนิค EBT คาดการณ์อุปสรรคในการบำบัด และการรับรู้ต่อยา',
      keyPoints: [
        'จัดลำดับ Bio/Psy/Soc & Four Perspectives (Cure / Guide / Interrupt / Re-script + ข้อควรระวัง)',
        'คาดการณ์ Transference, Countertransference, Therapy-Interfering Behavior & ความหมายของยา (Adherence)',
        'วางแผน Sharing Formulation & Consultation Letter ให้เหมาะกับกลุ่มผู้อ่าน'
      ],
      outputLabel: 'ผลลัพธ์: Treatment Plan + Prognosis + Consultation Letter'
    }
  ];

  // Page 5: Campbell & Rohrbaugh (2006) 7-Step Matrix Order
  const SEVEN_STEP_MATRIX_GUIDE = [
    { step: 1, title: 'Step 1: Biological (ทั้ง 4 แถว)', cell: 'Nondynamic First', rationale: 'ประเมินชีวภาพก่อนเสมอ: พันธุกรรม โรคทางกาย/สมอง Temperament สารเสพติด การตอบสนองต่อยา' },
    { step: 2, title: 'Step 2: Social & Cultural (ปัจจุบัน)', cell: 'Precipitating / Perpetuating / Protective', rationale: 'บริบทโรงเรียน เพื่อน ครอบครัวปัจจุบัน วัฒนธรรม/สื่อ อุปสรรคการรักษา และแรงสนับสนุนทางสังคม' },
    { step: 3, title: 'Step 3: Social & Cultural (อดีต)', cell: 'Predisposing', rationale: 'ครอบครัวเดิม ความยากจน สภาพแวดล้อมตั้งต้น และเหตุการณ์บอบช้ำในอดีต (Trauma)' },
    { step: 4, title: 'Step 4: Psychological Predisposing', cell: 'Attachment & ปมเดิม', rationale: 'รูปแบบความผูกพัน ความเปราะบางทางอารมณ์ และ Schema ตั้งต้น' },
    { step: 5, title: 'Step 5: Psychological Precipitating', cell: 'Triggering Loss', rationale: 'ความสูญเสียหรือเหตุการณ์ที่ไปกระตุ้นปมความขัดแย้งเดิม' },
    { step: 6, title: 'Step 6: Psychological Perpetuating', cell: 'Defenses & Gains', rationale: 'กลไกป้องกันที่ไม่เหมาะสม (Maladaptive Defenses) และ Primary/Secondary Gain' },
    { step: 7, title: 'Step 7: Psychological Protective', cell: 'Strengths & Resilience', rationale: 'Insight, Ego Strength, Mentalization และความยืดหยุ่นทางใจ' }
  ];

  const CLINICAL_SYSTEM_INSTRUCTION = `คุณคือจิตแพทย์เด็กและวัยรุ่นผู้เชี่ยวชาญด้าน Case Formulation และ Psychodynamic Conceptualization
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
11. ตอบเป็นภาษาไทยเชิงวิชาการที่กระชับ ตรงประเด็น (ช่องละ 1–3 ประโยคที่ทรงคุณค่าทางคลินิก ไม่เยิ่นเย้อ) เพื่อให้โครงสร้าง JSON ครบถ้วนสมบูรณ์ (แทรกศัพท์เทคนิคภาษาอังกฤษมาตรฐานได้ตามเหมาะสม)`;

  function createEmptyFormulation() {
    return {
      focusQuestion: '',
      redFlagsDetected: [],
      twoChiefAdultPerspective: '',
      twoChiefChildPerspective: '',
      canaryInCoalMineNote: '',
      presenting5Dim: { cognitive: '', emotional: '', behavioral: '', physical: '', interpersonal: '' },
      person5Domains: { selfAndEsteem: '', relationships: '', adaptingDefenses: '', cognitionMentalization: '', workAndPlay: '' },
      developmentalReview: {
        prenatalAndTemperament: '',
        stage0To3Dyadic: '',
        stage3To6Triadic: '',
        stage6To12SchoolPeers: '',
        stage13To18Identity: '',
        chronologyInterpretation: ''
      },
      cabaniss6Ideas: {
        traumaAndStress: '',
        earlyCogEmoDifficulties: '',
        conflictAndDefense: '',
        objectRelations: '',
        developmentOfSelf: '',
        attachmentAndMentalization: '',
        nondynamicDynamicLink: ''
      },
      cognitiveBehavioralSocialNotes: '',
      dynamicChain: {
        premorbidAndTriggers: '',
        centralConflictOrDeficit: '',
        signalAnxiety: '',
        defenseMechanisms: '',
        defenseCategory: '',
        healthyAdjustmentPath: '',
        decompensationSymptomAndGains: '',
        dynamicCrossSectional: '',
        geneticLongitudinal: ''
      },
      malansTriangles: {
        conflictDefense: '',
        conflictAnxiety: '',
        conflictHiddenFeeling: '',
        personPastOther: '',
        personTherapist: '',
        personCurrentParent: ''
      },
      psychodynamicModelsSummary: '',
      bps5PsMatrix: {
        bioPredisposing: '',
        bioPrecipitating: '',
        bioPerpetuating: '',
        bioProtective: '',
        socialCurrentPrecipitating: '',
        socialCurrentPerpetuating: '',
        socialCurrentProtective: '',
        socialPastPredisposing: '',
        psychPredisposing: '',
        psychPrecipitating: '',
        psychPerpetuating: '',
        psychProtective: ''
      },
      summers4Part: {
        part1SummarizingStatement: '',
        part2NondynamicFactors: '',
        part3PsychodynamicExplanation: '',
        part4PredictingResponses: ''
      },
      priorityTargets: ['', '', ''],
      treatmentPlan: {
        biologicalPlan: '',
        psychologicalPlan: '',
        socialFamilySchoolPlan: '',
        fourPerspectivesCure: '',
        fourPerspectivesGuide: '',
        fourPerspectivesInterrupt: '',
        fourPerspectivesRescript: '',
        transferenceCountertransference: '',
        therapyInterferingBehaviors: '',
        medicationMeaningAdherence: '',
        prognosis: '',
        sharingConsultationLetter: '',
        followUpMonitoringScales: ''
      },
      hypothesisConfidenceNote: ''
    };
  }

  function createEmptyInput() {
    return {
      caseCode: '',
      pseudonym: '',
      ageYears: '',
      ageBandId: 'SCHOOL_6_12',
      sex: '',
      caregiverComplaint: '',
      childComplaint: '',
      rawNarrative: '',
      voiceTranscript: '',
      developmentalNotes: '',
      familyContext: '',
      schoolContext: '',
      medicalAndMedHistory: '',
      redFlagsSelected: [],
      redFlagsNotes: ''
    };
  }

  function getAgeBand(id) {
    return AGE_BANDS.find(function (b) { return b.id === id; }) || AGE_BANDS[2];
  }

  function buildFormulationResponseSchema() {
    const str = function (desc) { return desc ? { type: 'STRING', description: desc } : { type: 'STRING' }; };
    return {
      type: 'OBJECT',
      properties: {
        focusQuestion: str('1-2 focused clinical questions guiding the formulation in Thai (STEP 1 output)'),
        redFlagsDetected: { type: 'ARRAY', items: { type: 'STRING' } },
        twoChiefAdultPerspective: str(),
        twoChiefChildPerspective: str(),
        canaryInCoalMineNote: str(),
        presenting5Dim: {
          type: 'OBJECT',
          properties: { cognitive: str(), emotional: str(), behavioral: str(), physical: str(), interpersonal: str() },
          required: ['cognitive', 'emotional', 'behavioral', 'physical', 'interpersonal']
        },
        person5Domains: {
          type: 'OBJECT',
          properties: { selfAndEsteem: str(), relationships: str(), adaptingDefenses: str(), cognitionMentalization: str(), workAndPlay: str() },
          required: ['selfAndEsteem', 'relationships', 'adaptingDefenses', 'cognitionMentalization', 'workAndPlay']
        },
        developmentalReview: {
          type: 'OBJECT',
          properties: {
            prenatalAndTemperament: str(),
            stage0To3Dyadic: str(),
            stage3To6Triadic: str(),
            stage6To12SchoolPeers: str(),
            stage13To18Identity: str(),
            chronologyInterpretation: str()
          },
          required: ['prenatalAndTemperament', 'stage0To3Dyadic', 'stage3To6Triadic', 'stage6To12SchoolPeers', 'stage13To18Identity', 'chronologyInterpretation']
        },
        cabaniss6Ideas: {
          type: 'OBJECT',
          properties: {
            traumaAndStress: str(),
            earlyCogEmoDifficulties: str(),
            conflictAndDefense: str(),
            objectRelations: str(),
            developmentOfSelf: str(),
            attachmentAndMentalization: str(),
            nondynamicDynamicLink: str()
          },
          required: ['traumaAndStress', 'earlyCogEmoDifficulties', 'conflictAndDefense', 'objectRelations', 'developmentOfSelf', 'attachmentAndMentalization', 'nondynamicDynamicLink']
        },
        cognitiveBehavioralSocialNotes: str(),
        dynamicChain: {
          type: 'OBJECT',
          properties: {
            premorbidAndTriggers: str(),
            centralConflictOrDeficit: str(),
            signalAnxiety: str(),
            defenseMechanisms: str(),
            defenseCategory: str(),
            healthyAdjustmentPath: str(),
            decompensationSymptomAndGains: str(),
            dynamicCrossSectional: str(),
            geneticLongitudinal: str()
          },
          required: ['premorbidAndTriggers', 'centralConflictOrDeficit', 'signalAnxiety', 'defenseMechanisms', 'defenseCategory', 'healthyAdjustmentPath', 'decompensationSymptomAndGains', 'dynamicCrossSectional', 'geneticLongitudinal']
        },
        malansTriangles: {
          type: 'OBJECT',
          properties: {
            conflictDefense: str(),
            conflictAnxiety: str(),
            conflictHiddenFeeling: str(),
            personPastOther: str(),
            personTherapist: str(),
            personCurrentParent: str()
          },
          required: ['conflictDefense', 'conflictAnxiety', 'conflictHiddenFeeling', 'personPastOther', 'personTherapist', 'personCurrentParent']
        },
        psychodynamicModelsSummary: str(),
        bps5PsMatrix: {
          type: 'OBJECT',
          properties: {
            bioPredisposing: str(), bioPrecipitating: str(), bioPerpetuating: str(), bioProtective: str(),
            socialCurrentPrecipitating: str(), socialCurrentPerpetuating: str(), socialCurrentProtective: str(), socialPastPredisposing: str(),
            psychPredisposing: str(), psychPrecipitating: str(), psychPerpetuating: str(), psychProtective: str()
          },
          required: [
            'bioPredisposing', 'bioPrecipitating', 'bioPerpetuating', 'bioProtective',
            'socialCurrentPrecipitating', 'socialCurrentPerpetuating', 'socialCurrentProtective', 'socialPastPredisposing',
            'psychPredisposing', 'psychPrecipitating', 'psychPerpetuating', 'psychProtective'
          ]
        },
        summers4Part: {
          type: 'OBJECT',
          properties: {
            part1SummarizingStatement: str(),
            part2NondynamicFactors: str(),
            part3PsychodynamicExplanation: str(),
            part4PredictingResponses: str()
          },
          required: ['part1SummarizingStatement', 'part2NondynamicFactors', 'part3PsychodynamicExplanation', 'part4PredictingResponses']
        },
        priorityTargets: { type: 'ARRAY', items: { type: 'STRING' } },
        treatmentPlan: {
          type: 'OBJECT',
          properties: {
            biologicalPlan: str(), psychologicalPlan: str(), socialFamilySchoolPlan: str(),
            fourPerspectivesCure: str(), fourPerspectivesGuide: str(), fourPerspectivesInterrupt: str(), fourPerspectivesRescript: str(),
            transferenceCountertransference: str(), therapyInterferingBehaviors: str(), medicationMeaningAdherence: str(),
            prognosis: str(), sharingConsultationLetter: str(), followUpMonitoringScales: str()
          },
          required: [
            'biologicalPlan', 'psychologicalPlan', 'socialFamilySchoolPlan',
            'fourPerspectivesCure', 'fourPerspectivesGuide', 'fourPerspectivesInterrupt', 'fourPerspectivesRescript',
            'transferenceCountertransference', 'therapyInterferingBehaviors', 'medicationMeaningAdherence',
            'prognosis', 'sharingConsultationLetter', 'followUpMonitoringScales'
          ]
        },
        hypothesisConfidenceNote: str()
      },
      required: [
        'focusQuestion', 'redFlagsDetected', 'twoChiefAdultPerspective', 'twoChiefChildPerspective',
        'presenting5Dim', 'person5Domains', 'developmentalReview', 'cabaniss6Ideas',
        'dynamicChain', 'malansTriangles', 'bps5PsMatrix', 'summers4Part', 'priorityTargets', 'treatmentPlan'
      ]
    };
  }

  function buildInitialPrompt(input, attachedFileNames, hasAudio) {
    const band = getAgeBand(input.ageBandId);
    const lines = [
      'กรุณาวิเคราะห์ข้อมูลผู้ป่วยเด็ก/วัยรุ่นด้านล่าง (และไฟล์/เสียงที่แนบมาหากมี) เพื่อสร้าง Case Formulation, Psychodynamic Formulation และแผนการรักษาฉบับสมบูรณ์ตามโครงสร้าง 4 ขั้นตอน DESCRIBE → REVIEW → LINK → PREDICT & PLAN:',
      '',
      'รหัสเคส: ' + (input.caseCode || 'ไม่ระบุ'),
      'นามแฝง: ' + (input.pseudonym || 'ผู้ป่วยเด็ก/วัยรุ่น') + ' | อายุ: ' + (input.ageYears || 'ไม่ระบุ') + ' ปี (' + band.labelTh + ' - ' + band.developmentalStage + ') | เพศ: ' + (input.sex || 'ไม่ระบุ')
    ];
    if (input.caregiverComplaint) lines.push('อาการนำมุมผู้ปกครอง/ครู: ' + input.caregiverComplaint);
    if (input.childComplaint) lines.push('อาการนำมุมเด็ก/วัยรุ่น: ' + input.childComplaint);
    if (input.rawNarrative) lines.push('ข้อมูลคลินิก/ประวัติที่พิมพ์:\n' + input.rawNarrative);
    if (input.voiceTranscript) lines.push('ข้อความถอดเสียงจากการพูดบันทึก:\n' + input.voiceTranscript);
    if (input.developmentalNotes) lines.push('ประวัติพัฒนาการ/Temperament: ' + input.developmentalNotes);
    if (input.familyContext) lines.push('บริบทครอบครัว: ' + input.familyContext);
    if (input.schoolContext) lines.push('บริบทโรงเรียนและเพื่อน: ' + input.schoolContext);
    if (input.medicalAndMedHistory) lines.push('ปัจจัยชีวภาพ โรคทางกาย และประวัติยา: ' + input.medicalAndMedHistory);
    const redFlags = (input.redFlagsSelected || []).concat(input.redFlagsNotes ? [input.redFlagsNotes] : []);
    if (redFlags.length) lines.push('ข้อมูลสัญญาณอันตราย (Red Flags): ' + redFlags.join(', '));
    if (attachedFileNames && attachedFileNames.length) lines.push('ไฟล์เอกสาร/รูปภาพที่แนบมา: ' + attachedFileNames.join(', '));
    if (hasAudio) lines.push('หมายเหตุ: มีไฟล์เสียงบันทึกการเล่าเคสแนบมาด้วย กรุณาฟังและนำสาระสำคัญทางคลินิกมาร่วมวิเคราะห์ด้วย');
    lines.push('');
    lines.push('กรุณาให้ priorityTargets จำนวน 2–3 ข้อที่เร่งด่วนที่สุด และเขียนทุกช่องด้วยภาษาสมมติฐานที่กระชับแต่ลึกซึ้งครบทุกมิติ');
    return lines.join('\n');
  }

  function buildRefinementPrompt(caseRecord, newFollowUp) {
    const f = caseRecord.formulation || createEmptyFormulation();
    const lines = [
      'นี่คือการทดสอบและปรับปรุงสมมติฐาน (Iterative Working Hypothesis Loop) สำหรับเคส ' + (caseRecord.input.caseCode || 'ไม่ระบุ'),
      'ข้อมูลพื้นฐานเดิม:',
      '- อายุ/ช่วงวัย: ' + (caseRecord.input.ageYears || '-') + ' ปี (' + getAgeBand(caseRecord.input.ageBandId).labelTh + ')',
      '- Focus Question เดิม: ' + (f.focusQuestion || ''),
      '- Summers Part 1 เดิม: ' + ((f.summers4Part && f.summers4Part.part1SummarizingStatement) || ''),
      '- Central Conflict เดิม: ' + ((f.dynamicChain && f.dynamicChain.centralConflictOrDeficit) || ''),
      '- Priority Targets เดิม: ' + ((f.priorityTargets || []).filter(Boolean).join(' | ')),
      '',
      'ประวัติติดตามผลที่ผ่านมา:'
    ];
    (caseRecord.followUps || []).forEach(function (log, i) {
      lines.push((i + 1) + '. Scale: ' + log.scaleName + ' (' + log.scoreText + ') | ข้อสังเกต: ' + log.observationNote);
    });
    lines.push('');
    lines.push('ข้อมูลติดตามใหม่ล่าสุด:');
    lines.push('- Rating Scale: ' + newFollowUp.scaleName + ' คะแนน: ' + newFollowUp.scoreText);
    lines.push('- ข้อสังเกตใหม่/ปฏิกิริยาต่อการรักษา/ยา: ' + newFollowUp.observationNote);
    lines.push('');
    lines.push('กรุณาอัปเดต Case Formulation & Treatment Plan ฉบับปรับปรุงตาม Schema เดิม โดยระบุชัดเจนว่าหลักฐานใหม่นี้สนับสนุนหรือขัดแย้งกับสมมติฐานเดิมอย่างไร (Keep an Open Mind)');
    return lines.join('\n');
  }

  function buildConsultationContext(caseRecord) {
    const f = caseRecord.formulation;
    const lines = [
      'บริบทเคสปัจจุบันสำหรับให้คำปรึกษาเชิงคลินิก (รหัสเคส: ' + (caseRecord.input.caseCode || '-') + ', อายุ ' + (caseRecord.input.ageYears || '-') + ' ปี, ช่วงวัย ' + getAgeBand(caseRecord.input.ageBandId).labelTh + '):'
    ];
    if (f) {
      lines.push('Focus Question: ' + (f.focusQuestion || ''));
      lines.push('Summers Part 1: ' + ((f.summers4Part && f.summers4Part.part1SummarizingStatement) || ''));
      lines.push('Nondynamic (Bio): ' + ((f.summers4Part && f.summers4Part.part2NondynamicFactors) || ''));
      lines.push('Central Conflict & Defenses: ' + ((f.dynamicChain && f.dynamicChain.centralConflictOrDeficit) || '') + ' | Defenses: ' + ((f.dynamicChain && f.dynamicChain.defenseMechanisms) || ''));
      lines.push('Top Priority Targets: ' + ((f.priorityTargets || []).filter(Boolean).join('; ')));
      lines.push('Transference/Resistance Risk: ' + ((f.treatmentPlan && f.treatmentPlan.transferenceCountertransference) || ''));
      lines.push('Medication Meaning: ' + ((f.treatmentPlan && f.treatmentPlan.medicationMeaningAdherence) || ''));
    } else {
      lines.push('ข้อมูลดิบ: ' + (caseRecord.input.rawNarrative || caseRecord.input.voiceTranscript || ''));
    }
    lines.push('กรุณาตอบคำถามของแพทย์/ผู้ดูแลเคสด้วยภาษาไทยที่ชัดเจน อิงหลัก Case Formulation & Psychodynamic Conceptualization ใช้ภาษาสมมติฐาน และเน้นการนำไปใช้ได้จริง');
    return lines.join('\n');
  }

  function normalizeFormulation(raw) {
    const base = createEmptyFormulation();
    if (!raw || typeof raw !== 'object') return base;
    Object.keys(base).forEach(function (key) {
      if (raw[key] === undefined || raw[key] === null) return;
      if (Array.isArray(base[key])) {
        base[key] = Array.isArray(raw[key]) ? raw[key].map(function (v) { return String(v || ''); }) : base[key];
      } else if (typeof base[key] === 'object') {
        Object.keys(base[key]).forEach(function (subKey) {
          if (raw[key][subKey] !== undefined && raw[key][subKey] !== null) {
            base[key][subKey] = String(raw[key][subKey]);
          }
        });
      } else {
        base[key] = String(raw[key]);
      }
    });
    return base;
  }

  global.MindFormData = {
    AGE_BANDS: AGE_BANDS,
    RED_FLAG_OPTIONS: RED_FLAG_OPTIONS,
    COMMON_RATING_SCALES: COMMON_RATING_SCALES,
    COMPARISON_ROWS: COMPARISON_ROWS,
    MINDMAP_AXES: MINDMAP_AXES,
    WORKFLOW_STEPS: WORKFLOW_STEPS,
    SEVEN_STEP_MATRIX_GUIDE: SEVEN_STEP_MATRIX_GUIDE,
    CLINICAL_SYSTEM_INSTRUCTION: CLINICAL_SYSTEM_INSTRUCTION,
    createEmptyFormulation: createEmptyFormulation,
    createEmptyInput: createEmptyInput,
    getAgeBand: getAgeBand,
    buildFormulationResponseSchema: buildFormulationResponseSchema,
    buildInitialPrompt: buildInitialPrompt,
    buildRefinementPrompt: buildRefinementPrompt,
    buildConsultationContext: buildConsultationContext,
    normalizeFormulation: normalizeFormulation
  };
})(window);
