/* MindForm Web — Clinical Report Exporter (Markdown, Printable A4 HTML/PDF, Consultation Letter, .mfenc Encrypted Backup)
 * Strictly escapes all dynamic strings with MindFormCrypto.escapeHtml before rendering into HTML.
 */
(function (global) {
  'use strict';

  const esc = function (v) { return MindFormCrypto.escapeHtml(v); };

  function safeFilename(raw) {
    return String(raw || 'mindform-case')
      .replace(/[^\w\u0E00-\u0E7F-]+/g, '_')
      .slice(0, 60) || 'mindform-case';
  }

  function downloadBlob(content, filename, mimeType) {
    const blob = new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    setTimeout(function () {
      document.body.removeChild(a);
      URL.revokeObjectURL(url);
    }, 200);
  }

  function formatDateTh(ts) {
    try {
      return new Date(ts || Date.now()).toLocaleString('th-TH', {
        dateStyle: 'medium',
        timeStyle: 'short'
      });
    } catch (_e) {
      return new Date(ts || Date.now()).toISOString();
    }
  }

  function generateMarkdown(record) {
    const inp = record.input || {};
    const band = MindFormData.getAgeBand(inp.ageBandId);
    const f = record.formulation;
    const lines = [
      '# รายงาน Case Formulation & Psychodynamic Conceptualization',
      '',
      '- **รหัสเคส:** ' + (inp.caseCode || 'ไม่ระบุ'),
      '- **นามแฝง:** ' + (inp.pseudonym || 'ผู้ป่วยเด็ก/วัยรุ่น'),
      '- **อายุ / ช่วงพัฒนาการ:** ' + (inp.ageYears || '-') + ' ปี (' + band.labelTh + ' — ' + band.developmentalStage + ')',
      '- **เพศ:** ' + (inp.sex || 'ไม่ระบุ'),
      '- **อัปเดตล่าสุด:** ' + formatDateTh(record.updatedAt),
      '- **กรอบอ้างอิง:** Core Lecture แพทย์ประจำบ้านจิตเวชเด็กและวัยรุ่น รพ.จุฬาลงกรณ์ฯ (อ.นพ.ธันวรุจน์ บูรณสุขสกุล)',
      ''
    ];

    if (!f) {
      lines.push('> สถานะ: แบบร่างเข้ารหัส (ยังไม่ได้วิเคราะห์สร้าง Formulation)');
      lines.push('');
      if (inp.caregiverComplaint) lines.push('- **อาการนำมุมผู้ใหญ่:** ' + inp.caregiverComplaint);
      if (inp.childComplaint) lines.push('- **อาการนำมุมเด็ก:** ' + inp.childComplaint);
      if (inp.rawNarrative) lines.push('\n## ข้อมูลคลินิก\n' + inp.rawNarrative);
      if (inp.voiceTranscript) lines.push('\n## บันทึกเสียงถอดความ\n' + inp.voiceTranscript);
      return lines.join('\n');
    }

    lines.push('## STEP 1: DESCRIBE');
    lines.push('- **Focus Question:** ' + (f.focusQuestion || '-'));
    lines.push('- **มุมมองผู้ปกครอง/ครู:** ' + (f.twoChiefAdultPerspective || '-'));
    lines.push('- **มุมมองเด็ก/วัยรุ่น:** ' + (f.twoChiefChildPerspective || '-'));
    if (f.canaryInCoalMineNote) lines.push('- **Canary in the Coal Mine:** ' + f.canaryInCoalMineNote);
    if (f.redFlagsDetected && f.redFlagsDetected.length) {
      lines.push('- **สัญญาณอันตราย (Red Flags):** ' + f.redFlagsDetected.join(', '));
    }
    lines.push('', '### อาการนำ 5 มิติ (Presenting Problem)');
    lines.push('- Cognitive: ' + f.presenting5Dim.cognitive);
    lines.push('- Emotional: ' + f.presenting5Dim.emotional);
    lines.push('- Behavioral: ' + f.presenting5Dim.behavioral);
    lines.push('- Physical: ' + f.presenting5Dim.physical);
    lines.push('- Interpersonal: ' + f.presenting5Dim.interpersonal);

    lines.push('', '### บุคลิกภาพ 5 ด้าน (The Person)');
    lines.push('- Self & Self-esteem: ' + f.person5Domains.selfAndEsteem);
    lines.push('- Relationships: ' + f.person5Domains.relationships);
    lines.push('- Adapting / Defenses: ' + f.person5Domains.adaptingDefenses);
    lines.push('- Cognition / Mentalization: ' + f.person5Domains.cognitionMentalization);
    lines.push('- Work & Play: ' + f.person5Domains.workAndPlay);

    lines.push('', '## STEP 2: REVIEW (พัฒนาการตามลำดับเวลา)');
    lines.push('- **Prenatal & Temperament:** ' + f.developmentalReview.prenatalAndTemperament);
    lines.push('- **0–3 ปี (Dyadic):** ' + f.developmentalReview.stage0To3Dyadic);
    lines.push('- **3–6 ปี (Triadic):** ' + f.developmentalReview.stage3To6Triadic);
    lines.push('- **6–12 ปี (School & Peers):** ' + f.developmentalReview.stage6To12SchoolPeers);
    lines.push('- **13–18 ปี (Identity):** ' + f.developmentalReview.stage13To18Identity);
    lines.push('- **Chronology Rule:** ' + f.developmentalReview.chronologyInterpretation);

    lines.push('', '## STEP 3: LINK (ทฤษฎีและสมมติฐาน)');
    lines.push('### 6 Organizing Ideas (Cabaniss et al.)');
    lines.push('1. Trauma & Complex Stress: ' + f.cabaniss6Ideas.traumaAndStress);
    lines.push('2. Early Cognitive/Emotional Difficulties: ' + f.cabaniss6Ideas.earlyCogEmoDifficulties);
    lines.push('3. Conflict & Defense: ' + f.cabaniss6Ideas.conflictAndDefense);
    lines.push('4. Object Relations: ' + f.cabaniss6Ideas.objectRelations);
    lines.push('5. Development of Self: ' + f.cabaniss6Ideas.developmentOfSelf);
    lines.push('6. Attachment & Mentalization: ' + f.cabaniss6Ideas.attachmentAndMentalization);
    lines.push('- **Nondynamic ↔ Dynamic Link:** ' + f.cabaniss6Ideas.nondynamicDynamicLink);
    if (f.cognitiveBehavioralSocialNotes) lines.push('- **CBT / ABC / Social / CPS:** ' + f.cognitiveBehavioralSocialNotes);
    if (f.psychodynamicModelsSummary) lines.push('- **สรุป 4 โมเดลจิตพลศาสตร์:** ' + f.psychodynamicModelsSummary);

    lines.push('', '### Dynamic Adjustment Chain');
    lines.push('- Premorbid & Triggers: ' + f.dynamicChain.premorbidAndTriggers);
    lines.push('- Central Conflict / Deficit: ' + f.dynamicChain.centralConflictOrDeficit);
    lines.push('- Signal Anxiety: ' + f.dynamicChain.signalAnxiety);
    lines.push('- Defense Mechanisms (' + (f.dynamicChain.defenseCategory || '-') + '): ' + f.dynamicChain.defenseMechanisms);
    lines.push('- Healthy Adjustment: ' + f.dynamicChain.healthyAdjustmentPath);
    lines.push('- Decompensation & Gains: ' + f.dynamicChain.decompensationSymptomAndGains);
    lines.push('- Dynamic (Cross-sectional): ' + f.dynamicChain.dynamicCrossSectional);
    lines.push('- Genetic (Longitudinal): ' + f.dynamicChain.geneticLongitudinal);

    lines.push('', "### Malan's Triangles");
    lines.push('- Conflict Triangle — Defense (D): ' + f.malansTriangles.conflictDefense + ' | Anxiety (A): ' + f.malansTriangles.conflictAnxiety + ' | Hidden Feeling (F): ' + f.malansTriangles.conflictHiddenFeeling);
    lines.push('- Person Triangle — Past Other (O): ' + f.malansTriangles.personPastOther + ' | Therapist (T): ' + f.malansTriangles.personTherapist + ' | Current/Parent (P): ' + f.malansTriangles.personCurrentParent);

    lines.push('', '## ตาราง BPS × 5Ps (7 ขั้น Campbell & Rohrbaugh, 2006)');
    lines.push('| ปัจจัย (Ps) | Biological (Step 1) | Psychological (Steps 4–7) | Social & Cultural (Steps 2–3) |');
    lines.push('| --- | --- | --- | --- |');
    lines.push('| Predisposing | ' + f.bps5PsMatrix.bioPredisposing + ' | ' + f.bps5PsMatrix.psychPredisposing + ' | ' + f.bps5PsMatrix.socialPastPredisposing + ' |');
    lines.push('| Precipitating | ' + f.bps5PsMatrix.bioPrecipitating + ' | ' + f.bps5PsMatrix.psychPrecipitating + ' | ' + f.bps5PsMatrix.socialCurrentPrecipitating + ' |');
    lines.push('| Perpetuating | ' + f.bps5PsMatrix.bioPerpetuating + ' | ' + f.bps5PsMatrix.psychPerpetuating + ' | ' + f.bps5PsMatrix.socialCurrentPerpetuating + ' |');
    lines.push('| Protective | ' + f.bps5PsMatrix.bioProtective + ' | ' + f.bps5PsMatrix.psychProtective + ' | ' + f.bps5PsMatrix.socialCurrentProtective + ' |');

    lines.push('', '## โครงสร้างเขียน 4 ส่วน (Summers, 2003)');
    lines.push('- **Part 1 (Summarizing Statement):** ' + f.summers4Part.part1SummarizingStatement);
    lines.push('- **Part 2 (Nondynamic Factors):** ' + f.summers4Part.part2NondynamicFactors);
    lines.push('- **Part 3 (Psychodynamic Explanation):** ' + f.summers4Part.part3PsychodynamicExplanation);
    lines.push('- **Part 4 (Predicting Therapeutic Responses):** ' + f.summers4Part.part4PredictingResponses);

    lines.push('', '## เป้าหมายการรักษาเร่งด่วน (Top 2–3 Priority Targets)');
    (f.priorityTargets || []).filter(Boolean).forEach(function (t, i) {
      lines.push((i + 1) + '. ' + t);
    });

    lines.push('', '## STEP 4: PREDICT & PLAN (แผนการรักษา)');
    lines.push('- **Biological:** ' + f.treatmentPlan.biologicalPlan);
    lines.push('- **Psychological:** ' + f.treatmentPlan.psychologicalPlan);
    lines.push('- **Social / Family / School:** ' + f.treatmentPlan.socialFamilySchoolPlan);
    lines.push('- **Four Perspectives:** Cure: ' + f.treatmentPlan.fourPerspectivesCure + ' | Guide: ' + f.treatmentPlan.fourPerspectivesGuide + ' | Interrupt: ' + f.treatmentPlan.fourPerspectivesInterrupt + ' | Re-script: ' + f.treatmentPlan.fourPerspectivesRescript);
    lines.push('- **Transference / Countertransference:** ' + f.treatmentPlan.transferenceCountertransference);
    lines.push('- **Therapy-Interfering Behaviors:** ' + f.treatmentPlan.therapyInterferingBehaviors);
    lines.push('- **Medication Meaning & Adherence:** ' + f.treatmentPlan.medicationMeaningAdherence);
    lines.push('- **Prognosis:** ' + f.treatmentPlan.prognosis);
    lines.push('- **Monitoring Scales:** ' + f.treatmentPlan.followUpMonitoringScales);

    if (f.hypothesisConfidenceNote) {
      lines.push('', '### ข้อมูลที่ยังต้องประเมินเพิ่ม & ความมั่นใจของสมมติฐาน', f.hypothesisConfidenceNote);
    }

    lines.push('', '---', '## ร่างจดหมายปรึกษา (Consultation Letter สำหรับผู้ปกครอง/โรงเรียน)', f.treatmentPlan.sharingConsultationLetter || '-');

    if (record.followUps && record.followUps.length) {
      lines.push('', '## บันทึกการติดตามผล (Iterative Working Hypothesis Loop)');
      record.followUps.forEach(function (log, i) {
        lines.push((i + 1) + '. [' + formatDateTh(log.timestamp) + '] ' + log.scaleName + ' (' + log.scoreText + '): ' + log.observationNote);
      });
    }

    lines.push('', '> **ข้อควรระวัง:** เอกสารนี้เป็นสมมติฐานทางคลินิกเพื่อสนับสนุนการทบทวนโดยจิตแพทย์เด็กและวัยรุ่น มิใช่การวินิจฉัยหรือคำสั่งรักษาอัตโนมัติ');
    return lines.join('\n');
  }

  function generatePrintableHtml(record) {
    const inp = record.input || {};
    const band = MindFormData.getAgeBand(inp.ageBandId);
    const f = record.formulation;

    const fieldRow = function (label, val) {
      return '<div class="r-row"><div class="r-label">' + esc(label) + '</div><div class="r-val">' + esc(val || '—').replace(/\n/g, '<br>') + '</div></div>';
    };

    let body = '';
    if (!f) {
      body = '<div class="r-card"><h3>แบบร่างเข้ารหัส (ยังไม่ได้วิเคราะห์)</h3>' +
        fieldRow('อาการนำมุมผู้ใหญ่', inp.caregiverComplaint) +
        fieldRow('อาการนำมุมเด็ก', inp.childComplaint) +
        fieldRow('ข้อมูลคลินิก', inp.rawNarrative) +
        fieldRow('บันทึกเสียงถอดความ', inp.voiceTranscript) + '</div>';
    } else {
      const redFlags = (f.redFlagsDetected || []).filter(Boolean);
      body =
        (redFlags.length ? '<div class="r-alert"><strong>Red Flags ที่ตรวจพบ:</strong> ' + esc(redFlags.join(' • ')) + '</div>' : '') +
        '<div class="r-card"><h3>STEP 1: DESCRIBE — บรรยายปัญหาและแบบแผน</h3>' +
        fieldRow('Focus Question', f.focusQuestion) +
        fieldRow('มุมมองผู้ปกครอง/ครู', f.twoChiefAdultPerspective) +
        fieldRow('มุมมองเด็ก/วัยรุ่น', f.twoChiefChildPerspective) +
        fieldRow('Canary in the Coal Mine', f.canaryInCoalMineNote) +
        '<div class="r-grid-2">' +
        '<div><h4>อาการนำ 5 มิติ</h4>' +
        fieldRow('Cognitive', f.presenting5Dim.cognitive) +
        fieldRow('Emotional', f.presenting5Dim.emotional) +
        fieldRow('Behavioral', f.presenting5Dim.behavioral) +
        fieldRow('Physical', f.presenting5Dim.physical) +
        fieldRow('Interpersonal', f.presenting5Dim.interpersonal) + '</div>' +
        '<div><h4>บุคลิกภาพ 5 ด้าน (The Person)</h4>' +
        fieldRow('Self & Esteem', f.person5Domains.selfAndEsteem) +
        fieldRow('Relationships', f.person5Domains.relationships) +
        fieldRow('Adapting / Defenses', f.person5Domains.adaptingDefenses) +
        fieldRow('Cognition / Mentalization', f.person5Domains.cognitionMentalization) +
        fieldRow('Work & Play', f.person5Domains.workAndPlay) + '</div></div></div>' +

        '<div class="r-card"><h3>STEP 2: REVIEW — พัฒนาการตามลำดับเวลา</h3>' +
        fieldRow('Prenatal & Temperament', f.developmentalReview.prenatalAndTemperament) +
        fieldRow('0–3 ปี (Dyadic)', f.developmentalReview.stage0To3Dyadic) +
        fieldRow('3–6 ปี (Triadic)', f.developmentalReview.stage3To6Triadic) +
        fieldRow('6–12 ปี (School & Peers)', f.developmentalReview.stage6To12SchoolPeers) +
        fieldRow('13–18 ปี (Identity)', f.developmentalReview.stage13To18Identity) +
        fieldRow('Chronology Rule', f.developmentalReview.chronologyInterpretation) + '</div>' +

        '<div class="r-card"><h3>STEP 3: LINK — 6 Organizing Ideas, Dynamic Chain &amp; Malan\'s Triangles</h3>' +
        fieldRow('1. Trauma & Complex Stress', f.cabaniss6Ideas.traumaAndStress) +
        fieldRow('2. Early Cog/Emo Difficulties', f.cabaniss6Ideas.earlyCogEmoDifficulties) +
        fieldRow('3. Conflict & Defense', f.cabaniss6Ideas.conflictAndDefense) +
        fieldRow('4. Object Relations', f.cabaniss6Ideas.objectRelations) +
        fieldRow('5. Development of Self', f.cabaniss6Ideas.developmentOfSelf) +
        fieldRow('6. Attachment & Mentalization', f.cabaniss6Ideas.attachmentAndMentalization) +
        fieldRow('Nondynamic ↔ Dynamic Link', f.cabaniss6Ideas.nondynamicDynamicLink) +
        fieldRow('CBT / ABC / Social / CPS', f.cognitiveBehavioralSocialNotes) +
        fieldRow('Dynamic Adjustment Chain', 'Premorbid/Triggers: ' + f.dynamicChain.premorbidAndTriggers + '\nCentral Conflict: ' + f.dynamicChain.centralConflictOrDeficit + '\nSignal Anxiety: ' + f.dynamicChain.signalAnxiety + '\nDefenses (' + (f.dynamicChain.defenseCategory || '-') + '): ' + f.dynamicChain.defenseMechanisms + '\nHealthy: ' + f.dynamicChain.healthyAdjustmentPath + '\nDecompensation & Gains: ' + f.dynamicChain.decompensationSymptomAndGains) +
        '<div class="r-grid-2">' +
        '<div><h4>Dynamic (Cross-sectional)</h4><p>' + esc(f.dynamicChain.dynamicCrossSectional) + '</p></div>' +
        '<div><h4>Genetic (Longitudinal)</h4><p>' + esc(f.dynamicChain.geneticLongitudinal) + '</p></div></div>' +
        '<div class="r-grid-2">' +
        '<div><h4>Conflict Triangle (D–A–F)</h4><p><strong>D:</strong> ' + esc(f.malansTriangles.conflictDefense) + '<br><strong>A:</strong> ' + esc(f.malansTriangles.conflictAnxiety) + '<br><strong>F:</strong> ' + esc(f.malansTriangles.conflictHiddenFeeling) + '</p></div>' +
        '<div><h4>Person Triangle (O–T–P)</h4><p><strong>O (Past):</strong> ' + esc(f.malansTriangles.personPastOther) + '<br><strong>T (Therapist):</strong> ' + esc(f.malansTriangles.personTherapist) + '<br><strong>P (Current/Parent):</strong> ' + esc(f.malansTriangles.personCurrentParent) + '</p></div></div></div>' +

        '<div class="r-card page-break"><h3>ตาราง Biopsychosocial × 5Ps (7 ขั้น Campbell &amp; Rohrbaugh, 2006)</h3>' +
        '<table class="r-table"><thead><tr><th>ปัจจัย (Ps)</th><th>Biological (Step 1)</th><th>Psychological (Steps 4–7)</th><th>Social &amp; Cultural (Steps 2–3)</th></tr></thead><tbody>' +
        '<tr><th>Predisposing<br><small>(Why me?)</small></th><td>' + esc(f.bps5PsMatrix.bioPredisposing) + '</td><td>' + esc(f.bps5PsMatrix.psychPredisposing) + '</td><td>' + esc(f.bps5PsMatrix.socialPastPredisposing) + '</td></tr>' +
        '<tr><th>Precipitating<br><small>(Why now?)</small></th><td>' + esc(f.bps5PsMatrix.bioPrecipitating) + '</td><td>' + esc(f.bps5PsMatrix.psychPrecipitating) + '</td><td>' + esc(f.bps5PsMatrix.socialCurrentPrecipitating) + '</td></tr>' +
        '<tr><th>Perpetuating<br><small>(Why continue?)</small></th><td>' + esc(f.bps5PsMatrix.bioPerpetuating) + '</td><td>' + esc(f.bps5PsMatrix.psychPerpetuating) + '</td><td>' + esc(f.bps5PsMatrix.socialCurrentPerpetuating) + '</td></tr>' +
        '<tr><th>Protective<br><small>(What to rely on?)</small></th><td>' + esc(f.bps5PsMatrix.bioProtective) + '</td><td>' + esc(f.bps5PsMatrix.psychProtective) + '</td><td>' + esc(f.bps5PsMatrix.socialCurrentProtective) + '</td></tr>' +
        '</tbody></table></div>' +

        '<div class="r-card"><h3>Updated Psychodynamic Formulation (Summers 4-Part)</h3>' +
        fieldRow('Part 1: Summarizing Statement', f.summers4Part.part1SummarizingStatement) +
        fieldRow('Part 2: Nondynamic Factors', f.summers4Part.part2NondynamicFactors) +
        fieldRow('Part 3: Psychodynamic Explanation', f.summers4Part.part3PsychodynamicExplanation) +
        fieldRow('Part 4: Predicting Therapeutic Responses', f.summers4Part.part4PredictingResponses) +
        '<h4>เป้าหมายเร่งด่วน (Top 2–3 Priority Targets)</h4><ol>' +
        (f.priorityTargets || []).filter(Boolean).map(function (t) { return '<li>' + esc(t) + '</li>'; }).join('') + '</ol></div>' +

        '<div class="r-card"><h3>STEP 4: PREDICT &amp; PLAN — แผนการรักษาเฉพาะราย</h3>' +
        fieldRow('Biological Plan', f.treatmentPlan.biologicalPlan) +
        fieldRow('Psychological Plan', f.treatmentPlan.psychologicalPlan) +
        fieldRow('Social / Family / School Plan', f.treatmentPlan.socialFamilySchoolPlan) +
        fieldRow('Four Perspectives', 'Cure: ' + f.treatmentPlan.fourPerspectivesCure + '\nGuide: ' + f.treatmentPlan.fourPerspectivesGuide + '\nInterrupt: ' + f.treatmentPlan.fourPerspectivesInterrupt + '\nRe-script: ' + f.treatmentPlan.fourPerspectivesRescript) +
        fieldRow('Transference / Countertransference', f.treatmentPlan.transferenceCountertransference) +
        fieldRow('Therapy-Interfering Behaviors', f.treatmentPlan.therapyInterferingBehaviors) +
        fieldRow('Medication Meaning & Adherence', f.treatmentPlan.medicationMeaningAdherence) +
        fieldRow('Prognosis', f.treatmentPlan.prognosis) +
        fieldRow('Follow-up Rating Scales', f.treatmentPlan.followUpMonitoringScales) +
        fieldRow('ข้อมูลที่ยังต้องประเมินเพิ่ม', f.hypothesisConfidenceNote) + '</div>' +

        '<div class="r-card"><h3>ร่างจดหมายปรึกษา (Consultation Letter)</h3><div class="r-letter">' + esc(f.treatmentPlan.sharingConsultationLetter || '—').replace(/\n/g, '<br>') + '</div></div>';
    }

    return '<!DOCTYPE html><html lang="th"><head><meta charset="UTF-8"><title>MindForm Report - ' + esc(inp.caseCode || 'Case') + '</title>' +
      '<style>' +
      'body{font-family:"IBM Plex Sans Thai","Noto Sans Thai","Sarabun",system-ui,sans-serif;color:#1A2A2F;background:#fff;margin:0;padding:24px;line-height:1.55;font-size:13px;}' +
      '.r-header{background:#184D5B;color:#fff;padding:18px 22px;border-radius:10px;margin-bottom:16px;}' +
      '.r-header h1{margin:0 0 6px;font-size:19px;}.r-meta{font-size:12px;opacity:.92;}' +
      '.r-card{border:1px solid #CFD9DC;border-radius:8px;padding:14px 16px;margin-bottom:12px;break-inside:avoid;}' +
      '.r-card h3{margin:0 0 10px;color:#184D5B;font-size:15px;border-bottom:1px solid #E3EBEE;padding-bottom:6px;}' +
      '.r-card h4{margin:10px 0 6px;font-size:13px;color:#2E5E6C;}' +
      '.r-row{display:flex;gap:12px;padding:5px 0;border-bottom:1px dashed #EDF2F4;}.r-row:last-child{border-bottom:none;}' +
      '.r-label{flex:0 0 180px;font-weight:600;color:#35515A;}.r-val{flex:1;}' +
      '.r-grid-2{display:grid;grid-template-columns:1fr 1fr;gap:14px;margin-top:8px;}' +
      '.r-table{width:100%;border-collapse:collapse;font-size:12px;}.r-table th,.r-table td{border:1px solid #BFCFD4;padding:8px;vertical-align:top;text-align:left;}' +
      '.r-table thead th{background:#EAF2F4;color:#184D5B;}' +
      '.r-alert{background:#FDF1F2;border:1px solid #E2A8AE;color:#8D2631;padding:10px 14px;border-radius:8px;margin-bottom:12px;}' +
      '.r-letter{background:#F8FAFA;padding:14px;border-left:4px solid #2F6F5E;border-radius:4px;}' +
      '.r-foot{margin-top:16px;font-size:11px;color:#667A81;border-top:1px solid #DCE5E8;padding-top:8px;}' +
      '@media print{body{padding:0;}.page-break{break-before:page;}.r-header{-webkit-print-color-adjust:exact;print-color-adjust:exact;}}' +
      '</style></head><body>' +
      '<div class="r-header"><h1>Case Formulation &amp; Psychodynamic Conceptualization</h1>' +
      '<div class="r-meta">รหัสเคส: ' + esc(inp.caseCode || 'ไม่ระบุ') + ' | นามแฝง: ' + esc(inp.pseudonym || '-') + ' | อายุ: ' + esc(inp.ageYears || '-') + ' ปี (' + esc(band.labelTh) + ') | เพศ: ' + esc(inp.sex || '-') + ' | อัปเดต: ' + esc(formatDateTh(record.updatedAt)) + '</div></div>' +
      body +
      '<div class="r-foot">อ้างอิงโครงสร้าง: Core Lecture แพทย์ประจำบ้านจิตเวชเด็กและวัยรุ่น รพ.จุฬาลงกรณ์ฯ (อ.นพ.ธันวรุจน์ บูรณสุขสกุล) • ข้อควรระวัง: รายงานนี้เป็นสมมติฐานทางคลินิกเพื่อทบทวนโดยแพทย์ มิใช่การวินิจฉัยอัตโนมัติ</div>' +
      '</body></html>';
  }

  function openPrintPdf(record) {
    const html = generatePrintableHtml(record);
    const win = window.open('', '_blank', 'width=980,height=800');
    if (!win) {
      throw new Error('เบราว์เซอร์บล็อกหน้าต่างป๊อปอัป กรุณาอนุญาต Pop-up หรือกดดาวน์โหลดรายงาน HTML แล้วสั่ง Print เป็น PDF');
    }
    win.document.open();
    win.document.write(html);
    win.document.close();
    win.focus();
    setTimeout(function () { win.print(); }, 400);
  }

  function downloadMarkdownReport(record) {
    const md = generateMarkdown(record);
    downloadBlob(md, safeFilename(record.input.caseCode || record.input.pseudonym) + '.md', 'text/markdown;charset=utf-8');
  }

  function downloadHtmlReport(record) {
    const html = generatePrintableHtml(record);
    downloadBlob(html, safeFilename(record.input.caseCode || record.input.pseudonym) + '_report.html', 'text/html;charset=utf-8');
  }

  async function downloadEncryptedBackup(cases, passphrase) {
    if (!passphrase || passphrase.length < 8) {
      throw new Error('รหัสผ่านสำหรับไฟล์สำรองควรมีความยาวอย่างน้อย 8 ตัวอักษร');
    }
    const payload = JSON.stringify({
      app: 'MindForm-Web',
      version: 1,
      exportedAt: Date.now(),
      cases: cases
    });
    const cipher = await MindFormCrypto.encryptString(payload, passphrase);
    const stamp = new Date().toISOString().slice(0, 10);
    downloadBlob(cipher, 'mindform_backup_' + stamp + '.mfenc', 'application/octet-stream');
  }

  async function parseEncryptedBackup(textContent, passphrase) {
    const plain = await MindFormCrypto.decryptString(textContent.trim(), passphrase);
    const parsed = JSON.parse(plain);
    if (!parsed || !Array.isArray(parsed.cases)) {
      throw new Error('ไฟล์สำรองไม่ถูกต้องหรือไม่ใช่รูปแบบ MindForm');
    }
    return parsed.cases;
  }

  async function copyToClipboard(text) {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      try {
        await navigator.clipboard.writeText(text);
        return true;
      } catch (_e) {
        // fallback below
      }
    }
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.style.position = 'fixed';
    ta.style.opacity = '0';
    document.body.appendChild(ta);
    ta.select();
    let ok = false;
    try { ok = document.execCommand('copy'); } catch (_e) { ok = false; }
    document.body.removeChild(ta);
    return ok;
  }

  global.MindFormExport = {
    generateMarkdown: generateMarkdown,
    generatePrintableHtml: generatePrintableHtml,
    openPrintPdf: openPrintPdf,
    downloadMarkdownReport: downloadMarkdownReport,
    downloadHtmlReport: downloadHtmlReport,
    downloadEncryptedBackup: downloadEncryptedBackup,
    parseEncryptedBackup: parseEncryptedBackup,
    downloadBlob: downloadBlob,
    copyToClipboard: copyToClipboard,
    formatDateTh: formatDateTh
  };
})(window);
