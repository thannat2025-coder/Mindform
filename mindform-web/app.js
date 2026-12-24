/* MindForm Web — Main Desktop Application Controller
 * All dynamic values rendered via esc() / textContent to prevent XSS.
 */
(function () {
  'use strict';

  const esc = function (v) { return MindFormCrypto.escapeHtml(v); };

  const state = {
    unlocked: false,
    sessionPin: '',
    vault: { cases: [], apiKey: '' },
    settings: MindFormCrypto.getVaultSettings(),
    activeTab: 'cases', // 'cases' | 'capture' | 'detail' | 'guide' | 'security'
    detailSubTab: 'overview', // 'overview' | 'psychodynamic' | 'matrix' | 'plan' | 'loop' | 'export'
    selectedCaseId: null,
    searchQuery: '',
    caseFilter: 'all', // 'all' | 'analyzed' | 'draft'
    draftInput: MindFormData.createEmptyInput(),
    draftAttachments: [],
    isAiBusy: false,
    aiStatusText: '',
    isDictating: false,
    isRecordingAudio: false,
    recordSeconds: 0,
    recordedAudioUrl: null,
    lockoutSeconds: MindFormCrypto.getRemainingLockoutSeconds(),
    lockError: '',
    chatInput: '',
    followUpScale: MindFormData.COMMON_RATING_SCALES[0],
    followUpScore: '',
    followUpNote: '',
    lastActivityAt: Date.now(),
    suppressAutoLock: false
  };

  let speechRecognition = null;
  let mediaRecorder = null;
  let mediaStream = null;
  let recordedChunks = [];
  let recordTimer = null;
  let lockoutTimer = null;
  let idleTimer = null;
  let toastTimer = null;

  function showToast(msg) {
    const el = document.getElementById('toast');
    if (!el) return;
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { el.classList.add('hidden'); }, 3600);
  }

  function touchActivity() {
    state.lastActivityAt = Date.now();
  }

  function startIdleWatcher() {
    clearInterval(idleTimer);
    idleTimer = setInterval(function () {
      if (!state.unlocked || state.suppressAutoLock) return;
      const mins = state.settings.autoLockMinutes;
      if (mins === 0) return; // 'ทันที' locks on blur/visibilitychange
      if (Date.now() - state.lastActivityAt >= mins * 60 * 1000) {
        lockVault('ล็อกระบบอัตโนมัติเนื่องจากไม่มีการใช้งาน');
      }
    }, 5000);
  }

  function startLockoutTicker() {
    clearInterval(lockoutTimer);
    const tick = function () {
      state.lockoutSeconds = MindFormCrypto.getRemainingLockoutSeconds();
      if (state.lockoutSeconds <= 0) {
        clearInterval(lockoutTimer);
        lockoutTimer = null;
      }
      if (!state.unlocked) render();
    };
    tick();
    if (state.lockoutSeconds > 0) {
      lockoutTimer = setInterval(tick, 1000);
    }
  }

  function lockVault(reason) {
    stopVoiceDictation();
    stopAudioRecording(true);
    state.unlocked = false;
    state.sessionPin = '';
    state.vault = { cases: [], apiKey: '' };
    state.selectedCaseId = null;
    state.lockError = '';
    closeModal();
    render();
    if (reason) showToast(reason);
  }

  async function persistVault() {
    if (!state.unlocked || !state.sessionPin) return;
    const toStore = {
      cases: state.vault.cases,
      apiKey: state.settings.persistApiKeyEncrypted ? state.vault.apiKey : ''
    };
    await MindFormCrypto.saveVaultData(toStore, state.sessionPin);
  }

  function getSelectedCase() {
    return state.vault.cases.find(function (c) { return c.id === state.selectedCaseId; }) || null;
  }

  function formatDuration(sec) {
    const m = String(Math.floor(sec / 60)).padStart(2, '0');
    const s = String(sec % 60).padStart(2, '0');
    return m + ':' + s;
  }

  // ---- Voice Dictation (Web Speech API) ----
  function toggleVoiceDictation(targetField) {
    if (state.isDictating) {
      stopVoiceDictation();
      render();
      return;
    }
    const SpeechRec = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (!SpeechRec) {
      showToast('เบราว์เซอร์นี้ไม่รองรับการแปลงเสียงเป็นข้อความ (แนะนำ Chrome หรือ Edge)');
      return;
    }
    try {
      speechRecognition = new SpeechRec();
      speechRecognition.lang = 'th-TH';
      speechRecognition.continuous = true;
      speechRecognition.interimResults = false;
      speechRecognition.onresult = function (event) {
        let added = '';
        for (let i = event.resultIndex; i < event.results.length; i++) {
          if (event.results[i].isFinal) added += event.results[i][0].transcript + ' ';
        }
        if (added.trim()) {
          if (targetField === 'chat') {
            state.chatInput = (state.chatInput ? state.chatInput + ' ' : '') + added.trim();
          } else {
            state.draftInput.voiceTranscript = (state.draftInput.voiceTranscript ? state.draftInput.voiceTranscript + '\n' : '') + added.trim();
          }
          render();
        }
      };
      speechRecognition.onerror = function (ev) {
        state.isDictating = false;
        showToast('การฟังเสียงหยุดทำงาน: ' + (ev.error || 'ตรวจสอบสิทธิ์ไมโครโฟน'));
        render();
      };
      speechRecognition.onend = function () {
        state.isDictating = false;
        render();
      };
      state.suppressAutoLock = true;
      speechRecognition.start();
      state.isDictating = true;
      showToast('กำลังฟังเสียงภาษาไทย... กดอีกครั้งเพื่อหยุด');
      render();
    } catch (e) {
      state.isDictating = false;
      state.suppressAutoLock = false;
      showToast('ไม่สามารถเปิดไมโครโฟนได้: ' + e.message);
      render();
    }
  }

  function stopVoiceDictation() {
    if (speechRecognition) {
      try { speechRecognition.stop(); } catch (_e) { /* noop */ }
      speechRecognition = null;
    }
    state.isDictating = false;
    state.suppressAutoLock = false;
  }

  // ---- Audio Recording (MediaRecorder) ----
  async function toggleAudioRecording() {
    if (state.isRecordingAudio) {
      stopAudioRecording(false);
      return;
    }
    if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia || !window.MediaRecorder) {
      showToast('เบราว์เซอร์นี้ไม่รองรับการอัดเสียง (แนะนำเปิดผ่าน localhost/https ใน Chrome หรือ Edge)');
      return;
    }
    try {
      state.suppressAutoLock = true;
      mediaStream = await navigator.mediaDevices.getUserMedia({ audio: true });
      recordedChunks = [];
      mediaRecorder = new MediaRecorder(mediaStream);
      mediaRecorder.ondataavailable = function (ev) {
        if (ev.data && ev.data.size > 0) recordedChunks.push(ev.data);
      };
      mediaRecorder.onstop = async function () {
        const mime = (mediaRecorder && mediaRecorder.mimeType) || 'audio/webm';
        if (mediaStream) {
          mediaStream.getTracks().forEach(function (t) { t.stop(); });
          mediaStream = null;
        }
        clearInterval(recordTimer);
        state.isRecordingAudio = false;
        state.suppressAutoLock = false;
        if (recordedChunks.length > 0 && !state._discardAudio) {
          const blob = new Blob(recordedChunks, { type: mime });
          if (state.recordedAudioUrl) URL.revokeObjectURL(state.recordedAudioUrl);
          state.recordedAudioUrl = URL.createObjectURL(blob);
          try {
            const att = await MindFormAI.blobToAudioAttachment(blob, mime);
            state.draftAttachments = state.draftAttachments.filter(function (a) { return a.id !== 'latest_rec'; });
            att.id = 'latest_rec';
            state.draftAttachments.push(att);
            showToast('บันทึกเสียงสำเร็จ (' + formatDuration(state.recordSeconds) + ') และแนบไว้สำหรับวิเคราะห์แล้ว');
          } catch (err) {
            showToast(err.message);
          }
        }
        state._discardAudio = false;
        render();
      };
      state.recordSeconds = 0;
      state.isRecordingAudio = true;
      mediaRecorder.start();
      clearInterval(recordTimer);
      recordTimer = setInterval(function () {
        state.recordSeconds++;
        const el = document.getElementById('rec-timer');
        if (el) el.textContent = formatDuration(state.recordSeconds);
      }, 1000);
      render();
    } catch (e) {
      state.suppressAutoLock = false;
      state.isRecordingAudio = false;
      showToast('ไม่สามารถเข้าถึงไมโครโฟนได้: ' + e.message);
      render();
    }
  }

  function stopAudioRecording(discard) {
    state._discardAudio = !!discard;
    clearInterval(recordTimer);
    if (mediaRecorder && mediaRecorder.state !== 'inactive') {
      try { mediaRecorder.stop(); } catch (_e) { /* noop */ }
    } else if (mediaStream) {
      mediaStream.getTracks().forEach(function (t) { t.stop(); });
      mediaStream = null;
      state.isRecordingAudio = false;
      state.suppressAutoLock = false;
    }
  }

  // ---- File Upload Handling ----
  async function handleFileList(fileList) {
    if (!fileList || !fileList.length) return;
    let added = 0;
    for (let i = 0; i < fileList.length; i++) {
      try {
        const att = await MindFormAI.processUploadedFile(fileList[i]);
        state.draftAttachments.push(att);
        added++;
        if (att.truncated) showToast('ไฟล์ ' + att.name + ' ถูกตัดไว้ที่ 60,000 ตัวอักษรแรกเพื่อความปลอดภัย');
      } catch (err) {
        showToast(err.message);
      }
    }
    if (added > 0) showToast('แนบไฟล์เรียบร้อย ' + added + ' ไฟล์');
    render();
  }

  // ---- Core Case Actions ----
  function buildNewRecord(input, formulation, attachmentNames) {
    const now = Date.now();
    return {
      id: 'case_' + now + '_' + Math.random().toString(36).slice(2, 7),
      createdAt: now,
      updatedAt: now,
      input: JSON.parse(JSON.stringify(input)),
      attachmentNames: attachmentNames || [],
      formulation: formulation || null,
      followUps: [],
      chatHistory: []
    };
  }

  async function saveDraftCase() {
    const inp = state.draftInput;
    if (!inp.caseCode.trim() && !inp.pseudonym.trim() && !inp.rawNarrative.trim() && !inp.voiceTranscript.trim() && !inp.caregiverComplaint.trim()) {
      showToast('กรุณากรอกข้อมูลอย่างน้อย 1 ช่องก่อนบันทึกแบบร่าง');
      return;
    }
    if (!inp.caseCode.trim()) {
      inp.caseCode = 'CF-' + new Date().toISOString().slice(2, 10).replace(/-/g, '') + '-' + String(state.vault.cases.length + 1).padStart(2, '0');
    }
    const record = buildNewRecord(inp, null, state.draftAttachments.map(function (a) { return a.name; }));
    state.vault.cases.unshift(record);
    await persistVault();
    state.selectedCaseId = record.id;
    state.activeTab = 'detail';
    state.detailSubTab = 'overview';
    resetDraftForm();
    showToast('บันทึกแบบร่างเข้ารหัส AES-256-GCM เรียบร้อยแล้ว');
    render();
  }

  function resetDraftForm() {
    state.draftInput = MindFormData.createEmptyInput();
    state.draftAttachments = [];
    if (state.recordedAudioUrl) {
      URL.revokeObjectURL(state.recordedAudioUrl);
      state.recordedAudioUrl = null;
    }
  }

  async function runAnalyzeNewCase() {
    const inp = state.draftInput;
    const hasContent = inp.rawNarrative.trim() || inp.voiceTranscript.trim() || inp.caregiverComplaint.trim() || inp.childComplaint.trim() || state.draftAttachments.length > 0;
    if (!hasContent) {
      showToast('กรุณาพิมพ์ประวัติ พูดบันทึก หรือแนบไฟล์ก่อนกดวิเคราะห์');
      return;
    }
    if (!state.vault.apiKey.trim()) {
      showToast('กรุณาใส่ Gemini API Key ที่เมนู "ความปลอดภัย & ตั้งค่า" ก่อน หรือกด "บันทึกแบบร่างเข้ารหัส" ไว้ก่อนได้ครับ');
      return;
    }
    if (!inp.caseCode.trim()) {
      inp.caseCode = 'CF-' + new Date().toISOString().slice(2, 10).replace(/-/g, '') + '-' + String(state.vault.cases.length + 1).padStart(2, '0');
    }
    state.isAiBusy = true;
    state.aiStatusText = 'กำลังวิเคราะห์ข้อมูลตามกรอบ 4 ขั้นตอน DESCRIBE → REVIEW → LINK → PREDICT & PLAN...';
    render();
    try {
      const formulation = await MindFormAI.generateFormulation(
        state.vault.apiKey,
        state.settings.modelName,
        inp,
        state.draftAttachments
      );
      const record = buildNewRecord(inp, formulation, state.draftAttachments.map(function (a) { return a.name; }));
      state.vault.cases.unshift(record);
      await persistVault();
      state.selectedCaseId = record.id;
      state.activeTab = 'detail';
      state.detailSubTab = 'overview';
      resetDraftForm();
      showToast('สร้าง Case & Psychodynamic Formulation สำเร็จและเข้ารหัสเก็บแล้ว');
    } catch (err) {
      showToast(err.message);
    } finally {
      state.isAiBusy = false;
      state.aiStatusText = '';
      render();
    }
  }

  async function runAnalyzeSavedDraft(record) {
    if (!state.vault.apiKey.trim()) {
      showToast('กรุณาใส่ Gemini API Key ที่เมนู "ความปลอดภัย & ตั้งค่า" ก่อนครับ');
      return;
    }
    state.isAiBusy = true;
    state.aiStatusText = 'กำลังวิเคราะห์แบบร่างที่บันทึกไว้...';
    render();
    try {
      const formulation = await MindFormAI.generateFormulation(
        state.vault.apiKey,
        state.settings.modelName,
        record.input,
        []
      );
      record.formulation = formulation;
      record.updatedAt = Date.now();
      await persistVault();
      showToast('วิเคราะห์แบบร่างสำเร็จแล้ว');
    } catch (err) {
      showToast(err.message);
    } finally {
      state.isAiBusy = false;
      state.aiStatusText = '';
      render();
    }
  }

  async function addFollowUp(record, alsoRefine) {
    const score = state.followUpScore.trim();
    const note = state.followUpNote.trim();
    if (!note && !score) {
      showToast('กรุณากรอกคะแนน Rating Scale หรือข้อสังเกตทางคลินิก');
      return;
    }
    const entry = {
      id: 'fu_' + Date.now(),
      timestamp: Date.now(),
      scaleName: state.followUpScale || 'Clinical Observation',
      scoreText: score || '—',
      observationNote: note
    };
    if (alsoRefine) {
      if (!state.vault.apiKey.trim()) {
        showToast('ยังไม่มี Gemini API Key — บันทึกผลติดตามแบบออฟไลน์แทนได้');
        return;
      }
      state.isAiBusy = true;
      state.aiStatusText = 'กำลังทดสอบและปรับปรุงสมมติฐานจากหลักฐานใหม่ (Iterative Loop)...';
      render();
      try {
        const updated = await MindFormAI.refineFormulation(
          state.vault.apiKey,
          state.settings.modelName,
          record,
          entry
        );
        record.followUps = record.followUps || [];
        record.followUps.push(entry);
        record.formulation = updated;
        record.updatedAt = Date.now();
        state.followUpScore = '';
        state.followUpNote = '';
        await persistVault();
        showToast('บันทึกผลติดตามและปรับสมมติฐานเรียบร้อย');
      } catch (err) {
        showToast(err.message);
      } finally {
        state.isAiBusy = false;
        state.aiStatusText = '';
        render();
      }
    } else {
      record.followUps = record.followUps || [];
      record.followUps.push(entry);
      record.updatedAt = Date.now();
      state.followUpScore = '';
      state.followUpNote = '';
      await persistVault();
      showToast('บันทึกข้อมูลติดตามผลเรียบร้อยแล้ว');
      render();
    }
  }

  async function sendChatMessage(record) {
    const q = state.chatInput.trim();
    if (!q) return;
    if (!state.vault.apiKey.trim()) {
      showToast('กรุณาใส่ Gemini API Key ที่เมนู "ความปลอดภัย & ตั้งค่า" เพื่อถาม-ตอบกับ AI');
      return;
    }
    record.chatHistory = record.chatHistory || [];
    record.chatHistory.push({ role: 'user', text: q, timestamp: Date.now() });
    state.chatInput = '';
    state.isAiBusy = true;
    state.aiStatusText = 'กำลังคิดคำตอบเชิงคลินิก...';
    render();
    try {
      const reply = await MindFormAI.askCaseConsultation(
        state.vault.apiKey,
        state.settings.modelName,
        record,
        record.chatHistory.slice(0, -1),
        q
      );
      record.chatHistory.push({ role: 'assistant', text: reply, timestamp: Date.now() });
      record.updatedAt = Date.now();
      await persistVault();
    } catch (err) {
      showToast(err.message);
    } finally {
      state.isAiBusy = false;
      state.aiStatusText = '';
      render();
      const box = document.getElementById('chat-log');
      if (box) box.scrollTop = box.scrollHeight;
    }
  }

  // ---- Modals ----
  function closeModal() {
    const root = document.getElementById('modal-root');
    if (root) root.innerHTML = '';
  }

  function openPiiModal() {
    const inp = state.draftInput;
    const fields = ['caregiverComplaint', 'childComplaint', 'rawNarrative', 'voiceTranscript', 'developmentalNotes', 'familyContext', 'schoolContext', 'medicalAndMedHistory', 'redFlagsNotes'];
    const combined = fields.map(function (k) { return inp[k] || ''; }).join('\n');
    const findings = MindFormCrypto.scanPii(combined);

    const root = document.getElementById('modal-root');
    root.innerHTML =
      '<div class="modal-backdrop" id="modal-bg">' +
        '<div class="modal-box">' +
          '<h3 style="margin-top:0;color:var(--primary)">ตรวจสอบและลบข้อมูลระบุตัวตน (Thai PII Scrubber)</h3>' +
          (findings.length === 0
            ? '<div class="alert alert-success">ไม่พบเลขบัตรประชาชน, HN, เบอร์โทรศัพท์, อีเมล หรือคำนำหน้าชื่อภาษาไทยในข้อมูลที่กรอก</div>'
            : '<div class="alert alert-warn">พบข้อมูลอ่อนไหวที่อาจระบุตัวตนผู้ป่วยได้ ' + findings.length + ' ประเภท</div>' +
              '<ul>' + findings.map(function (f) {
                return '<li><strong>' + esc(f.label) + '</strong>: พบ ' + f.count + ' ตำแหน่ง (ตัวอย่าง: <code>' + esc(f.samples.join(', ')) + '</code>)</li>';
              }).join('') + '</ul>' +
              '<p style="font-size:12.5px;color:var(--ink-muted)">กดปุ่มด้านล่างเพื่อแทนที่ด้วยแท็ก <code>[REDACTED_*]</code> ทันทีในทุกช่องข้อมูลก่อนส่งวิเคราะห์ AI</p>') +
          '<div style="display:flex;justify-content:flex-end;gap:8px;margin-top:16px">' +
            '<button class="btn" id="modal-close">ปิด</button>' +
            (findings.length ? '<button class="btn btn-primary" id="modal-scrub">ลบข้อมูลระบุตัวตนทั้งหมด</button>' : '') +
          '</div>' +
        '</div>' +
      '</div>';

    document.getElementById('modal-close').onclick = closeModal;
    document.getElementById('modal-bg').onclick = function (e) { if (e.target.id === 'modal-bg') closeModal(); };
    const scrubBtn = document.getElementById('modal-scrub');
    if (scrubBtn) {
      scrubBtn.onclick = function () {
        let total = 0;
        fields.forEach(function (k) {
          if (inp[k]) {
            const res = MindFormCrypto.scrubPii(inp[k]);
            inp[k] = res.text;
            total += res.count;
          }
        });
        closeModal();
        showToast('ลบข้อมูลระบุตัวตนแล้ว ' + total + ' ตำแหน่ง');
        render();
      };
    }
  }

  function openEditFormulationModal(record) {
    if (!record.formulation) record.formulation = MindFormData.createEmptyFormulation();
    const f = record.formulation;
    const root = document.getElementById('modal-root');

    const ta = function (id, label, val) {
      return '<div class="field"><label for="' + id + '">' + esc(label) + '</label><textarea id="' + id + '">' + esc(val || '') + '</textarea></div>';
    };

    root.innerHTML =
      '<div class="modal-backdrop" id="modal-bg">' +
        '<div class="modal-box">' +
          '<h3 style="margin-top:0;color:var(--primary)">แก้ไข Case Formulation &amp; แผนการรักษา</h3>' +
          ta('ed-focus', 'Focus Question (STEP 1)', f.focusQuestion) +
          ta('ed-adult', 'มุมมองผู้ปกครอง/ครู', f.twoChiefAdultPerspective) +
          ta('ed-child', 'มุมมองเด็ก/วัยรุ่น', f.twoChiefChildPerspective) +
          ta('ed-s1', 'Summers Part 1: Summarizing Statement', f.summers4Part.part1SummarizingStatement) +
          ta('ed-s2', 'Summers Part 2: Nondynamic Factors', f.summers4Part.part2NondynamicFactors) +
          ta('ed-s3', 'Summers Part 3: Psychodynamic Explanation', f.summers4Part.part3PsychodynamicExplanation) +
          ta('ed-s4', 'Summers Part 4: Predicting Responses', f.summers4Part.part4PredictingResponses) +
          ta('ed-conflict', 'Central Conflict / Deficit', f.dynamicChain.centralConflictOrDeficit) +
          ta('ed-def', 'Defense Mechanisms', f.dynamicChain.defenseMechanisms) +
          ta('ed-bio', 'Biological Treatment Plan', f.treatmentPlan.biologicalPlan) +
          ta('ed-psy', 'Psychological Treatment Plan', f.treatmentPlan.psychologicalPlan) +
          ta('ed-soc', 'Social / Family / School Plan', f.treatmentPlan.socialFamilySchoolPlan) +
          ta('ed-letter', 'Consultation Letter (ผู้ปกครอง/โรงเรียน)', f.treatmentPlan.sharingConsultationLetter) +
          ta('ed-targets', 'Priority Targets (1 บรรทัดต่อ 1 เป้าหมาย สูงสุด 3 ข้อ)', (f.priorityTargets || []).filter(Boolean).join('\n')) +
          '<div style="display:flex;justify-content:flex-end;gap:8px;margin-top:16px">' +
            '<button class="btn" id="modal-close">ยกเลิก</button>' +
            '<button class="btn btn-primary" id="modal-save">บันทึกการแก้ไข</button>' +
          '</div>' +
        '</div>' +
      '</div>';

    document.getElementById('modal-close').onclick = closeModal;
    document.getElementById('modal-bg').onclick = function (e) { if (e.target.id === 'modal-bg') closeModal(); };
    document.getElementById('modal-save').onclick = async function () {
      const val = function (id) { return document.getElementById(id).value; };
      f.focusQuestion = val('ed-focus');
      f.twoChiefAdultPerspective = val('ed-adult');
      f.twoChiefChildPerspective = val('ed-child');
      f.summers4Part.part1SummarizingStatement = val('ed-s1');
      f.summers4Part.part2NondynamicFactors = val('ed-s2');
      f.summers4Part.part3PsychodynamicExplanation = val('ed-s3');
      f.summers4Part.part4PredictingResponses = val('ed-s4');
      f.dynamicChain.centralConflictOrDeficit = val('ed-conflict');
      f.dynamicChain.defenseMechanisms = val('ed-def');
      f.treatmentPlan.biologicalPlan = val('ed-bio');
      f.treatmentPlan.psychologicalPlan = val('ed-psy');
      f.treatmentPlan.socialFamilySchoolPlan = val('ed-soc');
      f.treatmentPlan.sharingConsultationLetter = val('ed-letter');
      f.priorityTargets = val('ed-targets').split('\n').map(function (s) { return s.trim(); }).filter(Boolean).slice(0, 3);
      record.updatedAt = Date.now();
      await persistVault();
      closeModal();
      showToast('บันทึกการแก้ไขและเข้ารหัสเรียบร้อยแล้ว');
      render();
    };
  }

  // ---- View Renderers ----
  function renderLockScreen() {
    const hasSetup = MindFormCrypto.hasPinSetup();
    const cryptoOk = MindFormCrypto.isCryptoAvailable();
    const lockedOut = state.lockoutSeconds > 0;

    return '<div class="lock-overlay">' +
      '<div class="lock-card">' +
        '<div class="lock-badge">MF</div>' +
        '<h1>MindForm Web</h1>' +
        '<p class="lock-sub">Case Formulation &amp; Psychodynamic Conceptualization<br>สำหรับจิตเวชเด็กและวัยรุ่น • เข้ารหัสในเครื่อง AES-256-GCM</p>' +
        (!cryptoOk ? '<div class="lock-warn"><strong>ข้อจำกัดความปลอดภัยของเบราว์เซอร์:</strong> โหมดเปิดไฟล์นี้ไม่รองรับ Web Crypto API กรุณาเปิดผ่าน <code>http://localhost</code> หรือ HTTPS (ดูวิธีในไฟล์ README.md)</div>' : '') +
        (hasSetup
          ? '<div class="lock-note">ใส่รหัส PIN 6–12 หลักเพื่อปลดล็อกแฟ้มเคสที่เข้ารหัสไว้ในคอมพิวเตอร์เครื่องนี้</div>' +
            '<form id="unlock-form">' +
              '<input type="password" inputmode="numeric" maxlength="12" id="pin-field" class="pin-input" placeholder="••••••" autocomplete="off" ' + (lockedOut ? 'disabled' : '') + ' autofocus>' +
              (lockedOut ? '<div class="lock-warn">ล็อกชั่วคราวเนื่องจากใส่ผิด 5 ครั้ง กรุณารอ <strong class="mono">' + state.lockoutSeconds + '</strong> วินาที</div>' : '') +
              (state.lockError && !lockedOut ? '<div class="lock-warn">' + esc(state.lockError) + '</div>' : '') +
              '<button type="submit" class="btn btn-primary btn-block" ' + (!cryptoOk || lockedOut ? 'disabled' : '') + '>ปลดล็อกตู้นิรภัย</button>' +
            '</form>'
          : '<div class="lock-note"><strong>ตั้งค่ารหัส PIN ครั้งแรก:</strong> ข้อมูลผู้ป่วยทั้งหมดจะถูกเข้ารหัสด้วย PBKDF2-SHA256 + AES-256-GCM ไว้ในเบราว์เซอร์นี้เท่านั้น ไม่ส่งเก็บที่เซิร์ฟเวอร์กลาง</div>' +
            '<form id="setup-form">' +
              '<div class="field" style="text-align:left"><label>ตั้งรหัส PIN (ตัวเลข 6–12 หลัก)</label><input type="password" inputmode="numeric" maxlength="12" id="pin-new" class="pin-input" placeholder="••••••" autocomplete="off"></div>' +
              '<div class="field" style="text-align:left"><label>ยืนยันรหัส PIN อีกครั้ง</label><input type="password" inputmode="numeric" maxlength="12" id="pin-confirm" class="pin-input" placeholder="••••••" autocomplete="off"></div>' +
              (state.lockError ? '<div class="lock-warn">' + esc(state.lockError) + '</div>' : '') +
              '<button type="submit" class="btn btn-primary btn-block" ' + (!cryptoOk ? 'disabled' : '') + '>สร้างตู้นิรภัยเข้ารหัสและเริ่มใช้งาน</button>' +
            '</form>') +
        '<p style="font-size:11.5px;color:var(--ink-subtle);margin-top:18px">อ้างอิงโครงสร้าง: Core Lecture จิตเวชเด็กและวัยรุ่น รพ.จุฬาลงกรณ์ฯ (อ.นพ.ธันวรุจน์ บูรณสุขสกุล)</p>' +
      '</div></div>';
  }

  function renderCasesView() {
    const cases = state.vault.cases;
    const analyzed = cases.filter(function (c) { return !!c.formulation; }).length;
    const drafts = cases.length - analyzed;
    const totalFu = cases.reduce(function (sum, c) { return sum + ((c.followUps && c.followUps.length) || 0); }, 0);
    const q = state.searchQuery.trim().toLowerCase();
    const filtered = cases.filter(function (c) {
      if (state.caseFilter === 'analyzed' && !c.formulation) return false;
      if (state.caseFilter === 'draft' && c.formulation) return false;
      if (!q) return true;
      const hay = [c.input.caseCode, c.input.pseudonym, c.formulation && c.formulation.focusQuestion, c.input.caregiverComplaint, c.input.rawNarrative].join(' ').toLowerCase();
      return hay.includes(q);
    });

    return '<div class="page-header">' +
      '<div><h2>แฟ้มเคสผู้ป่วยเข้ารหัส</h2><p>ข้อมูลทั้งหมดถูกเข้ารหัสด้วย AES-256-GCM ภายในเครื่องของคุณ ไม่ส่งขึ้นเซิร์ฟเวอร์อื่น</p></div>' +
      '<div class="header-actions">' +
        '<button class="btn btn-primary" id="btn-go-capture">+ สร้าง / วิเคราะห์เคสใหม่</button>' +
      '</div></div>' +
      '<div class="grid-4" style="margin-bottom:16px">' +
        '<div class="stat-card"><div class="stat-val">' + cases.length + '</div><div class="stat-lbl">เคสทั้งหมด</div></div>' +
        '<div class="stat-card"><div class="stat-val" style="color:var(--sage)">' + analyzed + '</div><div class="stat-lbl">วิเคราะห์ Formulation แล้ว</div></div>' +
        '<div class="stat-card"><div class="stat-val" style="color:var(--amber)">' + drafts + '</div><div class="stat-lbl">แบบร่างเข้ารหัส</div></div>' +
        '<div class="stat-card"><div class="stat-val" style="color:var(--indigo)">' + totalFu + '</div><div class="stat-lbl">บันทึกติดตามผล</div></div>' +
      '</div>' +
      '<div class="card" style="padding:12px 16px;display:flex;flex-wrap:wrap;gap:10px;align-items:center;justify-content:space-between">' +
        '<input type="text" id="case-search" value="' + esc(state.searchQuery) + '" placeholder="ค้นหารหัสเคส, นามแฝง, Focus Question..." style="flex:1;min-width:220px;border:1px solid var(--border-strong);border-radius:8px;padding:8px 12px">' +
        '<div class="chips">' +
          ['all', 'analyzed', 'draft'].map(function (f) {
            const lbl = f === 'all' ? 'ทั้งหมด' : f === 'analyzed' ? 'วิเคราะห์แล้ว' : 'แบบร่าง';
            return '<button class="chip ' + (state.caseFilter === f ? 'active' : '') + '" data-filter="' + f + '">' + lbl + '</button>';
          }).join('') +
        '</div>' +
      '</div>' +
      (filtered.length === 0
        ? '<div class="empty-state"><h3>' + (cases.length === 0 ? 'ยังไม่มีแฟ้มเคสในตู้นิรภัย' : 'ไม่พบเคสที่ตรงกับเงื่อนไข') + '</h3>' +
          '<p>เริ่มต้นพิมพ์ข้อมูล พูดบันทึกเสียงภาษาไทย หรืออัปโหลดไฟล์เพื่อสร้าง Case Formulation &amp; Psychodynamic Conceptualization ฉบับแรก</p>' +
          '<button class="btn btn-primary" id="btn-empty-new">+ เริ่มสร้างเคสแรก</button></div>'
        : '<div class="grid-2">' + filtered.map(function (c) {
          const band = MindFormData.getAgeBand(c.input.ageBandId);
          const rfCount = (c.formulation && c.formulation.redFlagsDetected ? c.formulation.redFlagsDetected.length : 0) + ((c.input.redFlagsSelected && c.input.redFlagsSelected.length) || 0);
          return '<div class="case-card" data-open-case="' + esc(c.id) + '">' +
            '<div class="case-top">' +
              '<span class="case-title">' + esc(c.input.caseCode || 'ไม่ระบุรหัส') + ' — ' + esc(c.input.pseudonym || 'ผู้ป่วยเด็ก/วัยรุ่น') + '</span>' +
              '<div style="display:flex;gap:6px;flex-wrap:wrap">' +
                (c.formulation ? '<span class="badge badge-sage">วิเคราะห์แล้ว</span>' : '<span class="badge badge-amber">แบบร่าง</span>') +
                (rfCount > 0 ? '<span class="badge badge-rose">Red Flag</span>' : '') +
              '</div>' +
            '</div>' +
            '<div class="case-focus">' + esc((c.formulation && c.formulation.focusQuestion) || c.input.caregiverComplaint || c.input.rawNarrative || 'ยังไม่มี Focus Question') + '</div>' +
            '<div class="case-meta">' +
              '<span>อายุ ' + esc(c.input.ageYears || '-') + ' ปี (' + esc(band.labelTh) + ')</span>' +
              '<span>ติดตามผล ' + ((c.followUps && c.followUps.length) || 0) + ' ครั้ง</span>' +
              '<span>อัปเดต ' + esc(MindFormExport.formatDateTh(c.updatedAt)) + '</span>' +
            '</div></div>';
        }).join('') + '</div>');
  }

  function renderCaptureView() {
    const inp = state.draftInput;
    const band = MindFormData.getAgeBand(inp.ageBandId);
    const hasKey = !!state.vault.apiKey.trim();

    return '<div class="page-header">' +
      '<div><h2>บันทึกข้อมูล &amp; วิเคราะห์เคสใหม่</h2><p>รองรับ 3 รูปแบบ: พิมพ์ข้อมูล • พูดบันทึกเสียงภาษาไทย / อัดเสียง • อัปโหลดไฟล์เอกสาร/PDF/รูปภาพ</p></div>' +
      '<div class="header-actions">' +
        '<button class="btn" id="btn-pii-scan">ตรวจสอบ &amp; ลบ PII</button>' +
        '<button class="btn" id="btn-copy-prompt">คัดลอก Prompt</button>' +
      '</div></div>' +
      (!hasKey ? '<div class="alert alert-warn">ยังไม่ได้ใส่ Gemini API Key — คุณยังสามารถ <strong>บันทึกแบบร่างเข้ารหัส</strong>, <strong>แก้ไข Formulation เอง</strong>, หรือ <strong>คัดลอก Prompt</strong> ได้ทันที หรือไปตั้งค่า API Key ที่เมนู <button class="btn btn-sm" id="btn-jump-key">ความปลอดภัย &amp; ตั้งค่า</button> เพื่อวิเคราะห์อัตโนมัติในเว็บ</div>' : '') +
      (state.isAiBusy ? '<div class="alert alert-info"><span class="spinner" style="border-top-color:var(--primary);border-color:rgba(24,77,91,.2);margin-right:8px"></span>' + esc(state.aiStatusText) + '</div>' : '') +

      '<div class="card"><h3>ข้อมูลพื้นฐานผู้ป่วย (ใช้นามแฝงเพื่อความเป็นส่วนตัว)</h3>' +
        '<div class="grid-4">' +
          '<div class="field"><label>รหัสเคส (Case Code)</label><input id="in-caseCode" value="' + esc(inp.caseCode) + '" placeholder="เช่น CF-6901"></div>' +
          '<div class="field"><label>นามแฝง</label><input id="in-pseudonym" value="' + esc(inp.pseudonym) + '" placeholder="เช่น น้องเอ"></div>' +
          '<div class="field"><label>อายุ (ปี)</label><input id="in-ageYears" value="' + esc(inp.ageYears) + '" placeholder="เช่น 11"></div>' +
          '<div class="field"><label>เพศ</label><select id="in-sex">' +
            ['', 'ชาย', 'หญิง', 'อื่นๆ / ไม่ระบุ'].map(function (s) {
              return '<option value="' + esc(s) + '" ' + (inp.sex === s ? 'selected' : '') + '>' + (s || '— เลือก —') + '</option>';
            }).join('') +
          '</select></div>' +
        '</div>' +
        '<div class="field"><label>ช่วงวัยพัฒนาการ (Chronology Rule)</label><div class="chips">' +
          MindFormData.AGE_BANDS.map(function (b) {
            return '<button type="button" class="chip ' + (inp.ageBandId === b.id ? 'active' : '') + '" data-ageband="' + b.id + '">' + esc(b.labelTh) + '</button>';
          }).join('') +
        '</div><div class="field-hint">' + esc(band.developmentalStage) + ' — ' + esc(band.chronologyHint) + '</div></div>' +
      '</div>' +

      '<div class="card"><h3>1) Two Chief Complaints &amp; ประวัติทางคลินิก</h3>' +
        '<div class="grid-2">' +
          '<div class="field"><label>อาการนำมุมผู้ปกครอง / ครู</label><textarea id="in-caregiverComplaint" placeholder="ผู้ใหญ่กังวลเรื่องอะไร พฤติกรรมใดกระทบชีวิตประจำวัน...">' + esc(inp.caregiverComplaint) + '</textarea></div>' +
          '<div class="field"><label>อาการนำมุมเด็ก / วัยรุ่น</label><textarea id="in-childComplaint" placeholder="เด็กหรือวัยรุ่นมองปัญหาอย่างไร อะไรทำให้ไม่สบายใจ...">' + esc(inp.childComplaint) + '</textarea></div>' +
        '</div>' +
        '<div class="field"><label>ประวัติและบริบทคลินิกโดยรวม (Narrative)</label><textarea id="in-rawNarrative" style="min-height:115px" placeholder="พิมพ์ประวัติอาการ เหตุการณ์กระตุ้น ระยะเวลา ความสัมพันธ์ และรูปแบบการตอบสนอง...">' + esc(inp.rawNarrative) + '</textarea></div>' +
        '<div class="grid-2">' +
          '<div class="field"><label>ประวัติพัฒนาการ &amp; Temperament (0–3, 3–6, 6–12, 13–18)</label><textarea id="in-developmentalNotes">' + esc(inp.developmentalNotes) + '</textarea></div>' +
          '<div class="field"><label>ปัจจัยชีวภาพ โรคทางกาย สารเสพติด &amp; ยา (Nondynamic First)</label><textarea id="in-medicalAndMedHistory">' + esc(inp.medicalAndMedHistory) + '</textarea></div>' +
          '<div class="field"><label>บริบทครอบครัว (Family System / Canary in the Coal Mine)</label><textarea id="in-familyContext">' + esc(inp.familyContext) + '</textarea></div>' +
          '<div class="field"><label>บริบทโรงเรียน เพื่อน &amp; สื่อสังคม</label><textarea id="in-schoolContext">' + esc(inp.schoolContext) + '</textarea></div>' +
        '</div>' +
        '<div class="field"><label>คัดกรองสัญญาณอันตราย (Red Flags)</label><div class="chips">' +
          MindFormData.RED_FLAG_OPTIONS.map(function (rf) {
            const act = (inp.redFlagsSelected || []).includes(rf);
            return '<button type="button" class="chip danger ' + (act ? 'active' : '') + '" data-rf="' + esc(rf) + '">' + esc(rf) + '</button>';
          }).join('') +
        '</div></div>' +
        '<div class="field"><label>รายละเอียด Red Flags เพิ่มเติม (ถ้ามี)</label><input id="in-redFlagsNotes" value="' + esc(inp.redFlagsNotes) + '"></div>' +
      '</div>' +

      '<div class="card"><h3>2) พูดบันทึกเสียง &amp; 3) แนบไฟล์เพื่อวิเคราะห์</h3>' +
        '<div class="voice-box">' +
          '<div style="display:flex;flex-wrap:wrap;gap:8px;align-items:center;margin-bottom:10px">' +
            '<button type="button" class="btn ' + (state.isDictating ? 'btn-danger' : '') + '" id="btn-dictate">' + (state.isDictating ? '<span class="recording-dot"></span> หยุดถอดเสียง' : 'พูดแปลงเป็นข้อความ (TH)') + '</button>' +
            '<button type="button" class="btn ' + (state.isRecordingAudio ? 'btn-danger' : '') + '" id="btn-record">' + (state.isRecordingAudio ? '<span class="recording-dot"></span> หยุดอัดเสียง <span id="rec-timer" class="mono">' + formatDuration(state.recordSeconds) + '</span>' : 'อัดเสียงแนบวิเคราะห์') + '</button>' +
            '<label class="btn" style="cursor:pointer">แนบไฟล์ (.pdf/.txt/.md/รูป/เสียง)<input type="file" id="file-upload" multiple accept=".txt,.md,.csv,.json,.pdf,image/*,audio/*" class="hidden"></label>' +
          '</div>' +
          (state.recordedAudioUrl ? '<div style="margin-bottom:10px"><audio controls src="' + esc(state.recordedAudioUrl) + '" style="width:100%;max-width:460px"></audio></div>' : '') +
          '<div class="field" style="margin-bottom:0"><label>ข้อความจากการพูดบันทึก (Voice Transcript)</label><textarea id="in-voiceTranscript" placeholder="กดปุ่มพูดแปลงเป็นข้อความ หรือพิมพ์บันทึกคำพูดเพิ่มเติมที่นี่...">' + esc(inp.voiceTranscript) + '</textarea></div>' +
          (state.draftAttachments.length
            ? '<div class="attachment-list">' + state.draftAttachments.map(function (a, i) {
              return '<span class="att-chip">' + esc(a.name) + ' (' + Math.round((a.size || 0) / 1024) + ' KB)<button type="button" class="att-remove" data-rm-att="' + i + '" title="นำออก">&times;</button></span>';
            }).join('') + '</div>'
            : '<div class="field-hint" style="margin-top:8px">รองรับไฟล์ข้อความสูงสุด 60,000 ตัวอักษร และไฟล์เสียง/รูปภาพ/PDF สูงสุด 15 MB ต่อไฟล์</div>') +
        '</div>' +
        '<div style="display:flex;flex-wrap:wrap;gap:10px;justify-content:flex-end">' +
          '<button type="button" class="btn" id="btn-save-draft" ' + (state.isAiBusy ? 'disabled' : '') + '>บันทึกแบบร่างเข้ารหัส</button>' +
          '<button type="button" class="btn btn-primary" id="btn-analyze" ' + (state.isAiBusy ? 'disabled' : '') + '>' + (state.isAiBusy ? '<span class="spinner"></span> กำลังวิเคราะห์...' : 'วิเคราะห์สร้าง Case Formulation ด้วย AI') + '</button>' +
        '</div>' +
      '</div>';
  }

  function renderMalanTrianglesSvg(m) {
    return '<div class="grid-2">' +
      '<div class="card triangle-card"><h4>Conflict Triangle (D–A–F)</h4>' +
        '<svg class="triangle-svg" viewBox="0 0 360 220" aria-label="Malan Conflict Triangle">' +
          '<polygon points="60,40 300,40 180,190" fill="#F3F8F9" stroke="#184D5B" stroke-width="2.5"/>' +
          '<circle cx="60" cy="40" r="22" fill="#185A8C"/><text x="60" y="45" text-anchor="middle" fill="#fff" font-size="14" font-weight="700">D</text>' +
          '<circle cx="300" cy="40" r="22" fill="#A5651A"/><text x="300" y="45" text-anchor="middle" fill="#fff" font-size="14" font-weight="700">A</text>' +
          '<circle cx="180" cy="190" r="22" fill="#A22C4D"/><text x="180" y="195" text-anchor="middle" fill="#fff" font-size="14" font-weight="700">F</text>' +
          '<text x="60" y="13" text-anchor="middle" fill="#185A8C" font-size="11" font-weight="600">Defense</text>' +
          '<text x="300" y="13" text-anchor="middle" fill="#A5651A" font-size="11" font-weight="600">Anxiety</text>' +
          '<text x="180" y="218" text-anchor="middle" fill="#A22C4D" font-size="11" font-weight="600">Hidden Feeling / Impulse</text>' +
        '</svg>' +
        '<div class="triangle-notes"><div><strong>D:</strong> ' + esc(m.conflictDefense || '—') + '</div><div><strong>A:</strong> ' + esc(m.conflictAnxiety || '—') + '</div><div><strong>F:</strong> ' + esc(m.conflictHiddenFeeling || '—') + '</div></div>' +
      '</div>' +
      '<div class="card triangle-card"><h4>Person Triangle (O–T–P)</h4>' +
        '<svg class="triangle-svg" viewBox="0 0 360 220" aria-label="Malan Person Triangle">' +
          '<polygon points="60,40 300,40 180,190" fill="#F8F5FC" stroke="#6343A8" stroke-width="2.5"/>' +
          '<circle cx="60" cy="40" r="22" fill="#6343A8"/><text x="60" y="45" text-anchor="middle" fill="#fff" font-size="14" font-weight="700">O</text>' +
          '<circle cx="300" cy="40" r="22" fill="#1F7A70"/><text x="300" y="45" text-anchor="middle" fill="#fff" font-size="14" font-weight="700">T</text>' +
          '<circle cx="180" cy="190" r="22" fill="#2E409A"/><text x="180" y="195" text-anchor="middle" fill="#fff" font-size="14" font-weight="700">P</text>' +
          '<text x="60" y="13" text-anchor="middle" fill="#6343A8" font-size="11" font-weight="600">Past Other</text>' +
          '<text x="300" y="13" text-anchor="middle" fill="#1F7A70" font-size="11" font-weight="600">Therapist</text>' +
          '<text x="180" y="218" text-anchor="middle" fill="#2E409A" font-size="11" font-weight="600">Current / Parent</text>' +
        '</svg>' +
        '<div class="triangle-notes"><div><strong>O:</strong> ' + esc(m.personPastOther || '—') + '</div><div><strong>T:</strong> ' + esc(m.personTherapist || '—') + '</div><div><strong>P:</strong> ' + esc(m.personCurrentParent || '—') + '</div></div>' +
      '</div></div>';
  }

  function renderCaseDetailView() {
    const rec = getSelectedCase();
    if (!rec) {
      state.activeTab = 'cases';
      return renderCasesView();
    }
    const inp = rec.input;
    const band = MindFormData.getAgeBand(inp.ageBandId);
    const f = rec.formulation;

    let tabBody = '';
    if (!f && state.detailSubTab !== 'loop' && state.detailSubTab !== 'export') {
      tabBody = '<div class="card"><h3>แบบร่างเข้ารหัส (ยังไม่ได้สร้าง Formulation)</h3>' +
        '<p style="color:var(--ink-muted)">ข้อมูลเคสนี้ถูกเข้ารหัสเก็บไว้เรียบร้อยแล้ว คุณสามารถสั่งวิเคราะห์ด้วย AI หรือกดสร้าง/กรอก Formulation ด้วยตนเองได้ทันที</p>' +
        '<div style="display:flex;flex-wrap:wrap;gap:8px;margin-bottom:14px">' +
          '<button class="btn btn-primary" id="btn-analyze-draft" ' + (state.isAiBusy ? 'disabled' : '') + '>' + (state.isAiBusy ? '<span class="spinner"></span> กำลังวิเคราะห์...' : 'วิเคราะห์สร้าง Formulation ด้วย AI ตอนนี้') + '</button>' +
          '<button class="btn" id="btn-manual-create">กรอก/แก้ไข Formulation เอง</button>' +
          '<button class="btn" id="btn-copy-draft-prompt">คัดลอก Prompt</button>' +
        '</div>' +
        '<div class="grid-2">' +
          '<div><strong>อาการนำมุมผู้ใหญ่:</strong><p>' + esc(inp.caregiverComplaint || '—') + '</p></div>' +
          '<div><strong>อาการนำมุมเด็ก:</strong><p>' + esc(inp.childComplaint || '—') + '</p></div>' +
        '</div>' +
        '<div><strong>ข้อมูลคลินิก:</strong><p style="white-space:pre-wrap">' + esc(inp.rawNarrative || '—') + '</p></div>' +
        (inp.voiceTranscript ? '<div><strong>บันทึกเสียงถอดความ:</strong><p style="white-space:pre-wrap">' + esc(inp.voiceTranscript) + '</p></div>' : '') +
      '</div>';
    } else if (state.detailSubTab === 'overview') {
      const rfs = (f.redFlagsDetected || []).filter(Boolean);
      tabBody =
        (rfs.length ? '<div class="alert alert-danger"><strong>Red Flags ที่ตรวจพบ:</strong> ' + esc(rfs.join(' • ')) + '</div>' : '') +
        '<div class="card" style="border-left:5px solid var(--primary)"><h3>Focus Question (ผลลัพธ์ STEP 1)</h3><p style="font-size:15px;font-weight:600;margin:8px 0 0">' + esc(f.focusQuestion || '—') + '</p></div>' +
        '<div class="grid-2">' +
          '<div class="card"><h3>Two Chief Complaints</h3><p><strong>มุมมองผู้ปกครอง/ครู:</strong><br>' + esc(f.twoChiefAdultPerspective || '—') + '</p><p><strong>มุมมองเด็ก/วัยรุ่น:</strong><br>' + esc(f.twoChiefChildPerspective || '—') + '</p></div>' +
          '<div class="card"><h3>Canary in the Coal Mine</h3><p>' + esc(f.canaryInCoalMineNote || 'ยังไม่มีข้อสังเกตเพิ่มเติม') + '</p></div>' +
        '</div>' +
        '<div class="grid-2">' +
          '<div class="card"><h3>อาการนำ 5 มิติ (Presenting Problem)</h3>' +
            '<p><strong>Cognitive:</strong> ' + esc(f.presenting5Dim.cognitive) + '</p>' +
            '<p><strong>Emotional:</strong> ' + esc(f.presenting5Dim.emotional) + '</p>' +
            '<p><strong>Behavioral:</strong> ' + esc(f.presenting5Dim.behavioral) + '</p>' +
            '<p><strong>Physical:</strong> ' + esc(f.presenting5Dim.physical) + '</p>' +
            '<p><strong>Interpersonal:</strong> ' + esc(f.presenting5Dim.interpersonal) + '</p></div>' +
          '<div class="card"><h3>บุคลิกภาพ 5 ด้าน (The Person)</h3>' +
            '<p><strong>Self &amp; Esteem:</strong> ' + esc(f.person5Domains.selfAndEsteem) + '</p>' +
            '<p><strong>Relationships:</strong> ' + esc(f.person5Domains.relationships) + '</p>' +
            '<p><strong>Adapting / Defenses:</strong> ' + esc(f.person5Domains.adaptingDefenses) + '</p>' +
            '<p><strong>Cognition / Mentalization:</strong> ' + esc(f.person5Domains.cognitionMentalization) + '</p>' +
            '<p><strong>Work &amp; Play:</strong> ' + esc(f.person5Domains.workAndPlay) + '</p></div>' +
        '</div>';
    } else if (state.detailSubTab === 'psychodynamic') {
      tabBody =
        '<div class="card"><h3>STEP 2: REVIEW — พัฒนาการตามลำดับเวลา (Chronology Rule)</h3>' +
          '<div class="grid-2">' +
            '<p><strong>Prenatal &amp; Temperament:</strong> ' + esc(f.developmentalReview.prenatalAndTemperament) + '</p>' +
            '<p><strong>0–3 ปี (Dyadic):</strong> ' + esc(f.developmentalReview.stage0To3Dyadic) + '</p>' +
            '<p><strong>3–6 ปี (Triadic):</strong> ' + esc(f.developmentalReview.stage3To6Triadic) + '</p>' +
            '<p><strong>6–12 ปี (School/Peers):</strong> ' + esc(f.developmentalReview.stage6To12SchoolPeers) + '</p>' +
            '<p><strong>13–18 ปี (Identity):</strong> ' + esc(f.developmentalReview.stage13To18Identity) + '</p>' +
            '<p><strong>Chronology Rule:</strong> ' + esc(f.developmentalReview.chronologyInterpretation) + '</p>' +
          '</div></div>' +
        '<div class="card"><h3>STEP 3: LINK — 6 Organizing Ideas (Cabaniss et al.)</h3>' +
          '<div class="grid-2">' +
            '<p><strong>1. Trauma &amp; Stress:</strong> ' + esc(f.cabaniss6Ideas.traumaAndStress) + '</p>' +
            '<p><strong>2. Early Cog/Emo:</strong> ' + esc(f.cabaniss6Ideas.earlyCogEmoDifficulties) + '</p>' +
            '<p><strong>3. Conflict &amp; Defense:</strong> ' + esc(f.cabaniss6Ideas.conflictAndDefense) + '</p>' +
            '<p><strong>4. Object Relations:</strong> ' + esc(f.cabaniss6Ideas.objectRelations) + '</p>' +
            '<p><strong>5. Development of Self:</strong> ' + esc(f.cabaniss6Ideas.developmentOfSelf) + '</p>' +
            '<p><strong>6. Attachment &amp; Mentalization:</strong> ' + esc(f.cabaniss6Ideas.attachmentAndMentalization) + '</p>' +
          '</div>' +
          '<div class="alert alert-info" style="margin:8px 0 0"><strong>Nondynamic ↔ Dynamic Link:</strong> ' + esc(f.cabaniss6Ideas.nondynamicDynamicLink) + '</div>' +
          (f.cognitiveBehavioralSocialNotes ? '<p style="margin-top:10px"><strong>CBT / ABC / Social / CPS:</strong> ' + esc(f.cognitiveBehavioralSocialNotes) + '</p>' : '') +
          (f.psychodynamicModelsSummary ? '<p><strong>สรุป 4 โมเดลจิตพลศาสตร์:</strong> ' + esc(f.psychodynamicModelsSummary) + '</p>' : '') +
        '</div>' +
        '<div class="card"><h3>Dynamic Adjustment Chain</h3>' +
          '<div class="chain-row">' +
            '<div class="chain-node"><h4>1. พื้นฐาน &amp; ตัวกระตุ้น</h4>' + esc(f.dynamicChain.premorbidAndTriggers) + '</div>' +
            '<div class="chain-node"><h4>2. Central Conflict / Deficit</h4>' + esc(f.dynamicChain.centralConflictOrDeficit) + '</div>' +
            '<div class="chain-node"><h4>3. Signal Anxiety</h4>' + esc(f.dynamicChain.signalAnxiety) + '</div>' +
            '<div class="chain-node"><h4>4. Defense (' + esc(f.dynamicChain.defenseCategory || '-') + ')</h4>' + esc(f.dynamicChain.defenseMechanisms) + '</div>' +
            '<div class="chain-outcomes">' +
              '<div class="outcome-ok"><strong>&#10003; ปรับตัวสำเร็จ:</strong> ' + esc(f.dynamicChain.healthyAdjustmentPath) + '</div>' +
              '<div class="outcome-fail"><strong>&#10007; ล้มเหลว &amp; Gains:</strong> ' + esc(f.dynamicChain.decompensationSymptomAndGains) + '</div>' +
            '</div>' +
          '</div>' +
          '<div class="grid-2" style="margin-top:12px">' +
            '<div class="alert alert-info" style="margin:0"><strong>Dynamic (Cross-sectional):</strong> ' + esc(f.dynamicChain.dynamicCrossSectional) + '</div>' +
            '<div class="alert alert-info" style="margin:0"><strong>Genetic (Longitudinal):</strong> ' + esc(f.dynamicChain.geneticLongitudinal) + '</div>' +
          '</div>' +
        '</div>' +
        renderMalanTrianglesSvg(f.malansTriangles);
    } else if (state.detailSubTab === 'matrix') {
      const m = f.bps5PsMatrix;
      tabBody = '<div class="card"><h3>ตาราง Biopsychosocial × 5Ps (7 ขั้น Campbell &amp; Rohrbaugh, 2006)</h3>' +
        '<p style="font-size:12.5px;color:var(--ink-muted);margin-top:0">ทิศทางการคิด: Step 1 Biological ก่อนเสมอ → Step 2 Social ปัจจุบัน → Step 3 Social อดีต → Steps 4–7 Psychological 4Ps</p>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>ปัจจัย (Ps)</th><th>Biological (Nondynamic First)</th><th>Psychological (Steps 4–7)</th><th>Social &amp; Cultural (Steps 2–3)</th></tr></thead><tbody>' +
          '<tr><th>Predisposing<br><small>(Why me?)</small></th><td><span class="step-pill bio">STEP 1</span><br>' + esc(m.bioPredisposing) + '</td><td><span class="step-pill psy">STEP 4</span><br>' + esc(m.psychPredisposing) + '</td><td><span class="step-pill soc">STEP 3</span><br>' + esc(m.socialPastPredisposing) + '</td></tr>' +
          '<tr><th>Precipitating<br><small>(Why now?)</small></th><td><span class="step-pill bio">STEP 1</span><br>' + esc(m.bioPrecipitating) + '</td><td><span class="step-pill psy">STEP 5</span><br>' + esc(m.psychPrecipitating) + '</td><td><span class="step-pill soc">STEP 2</span><br>' + esc(m.socialCurrentPrecipitating) + '</td></tr>' +
          '<tr><th>Perpetuating<br><small>(Why continue?)</small></th><td><span class="step-pill bio">STEP 1</span><br>' + esc(m.bioPerpetuating) + '</td><td><span class="step-pill psy">STEP 6</span><br>' + esc(m.psychPerpetuating) + '</td><td><span class="step-pill soc">STEP 2</span><br>' + esc(m.socialCurrentPerpetuating) + '</td></tr>' +
          '<tr><th>Protective<br><small>(What to rely on?)</small></th><td><span class="step-pill bio">STEP 1</span><br>' + esc(m.bioProtective) + '</td><td><span class="step-pill psy">STEP 7</span><br>' + esc(m.psychProtective) + '</td><td><span class="step-pill soc">STEP 2</span><br>' + esc(m.socialCurrentProtective) + '</td></tr>' +
        '</tbody></table></div></div>';
    } else if (state.detailSubTab === 'plan') {
      const tp = f.treatmentPlan;
      tabBody =
        '<div class="card"><h3>Summers 4-Part Psychodynamic Formulation (2003)</h3>' +
          '<p><strong>Part 1 (Summarizing Statement):</strong> ' + esc(f.summers4Part.part1SummarizingStatement) + '</p>' +
          '<p><strong>Part 2 (Nondynamic Factors):</strong> ' + esc(f.summers4Part.part2NondynamicFactors) + '</p>' +
          '<p><strong>Part 3 (Psychodynamic Explanation):</strong> ' + esc(f.summers4Part.part3PsychodynamicExplanation) + '</p>' +
          '<p><strong>Part 4 (Predicting Therapeutic Responses):</strong> ' + esc(f.summers4Part.part4PredictingResponses) + '</p>' +
        '</div>' +
        '<div class="card"><h3>เป้าหมายการรักษาเร่งด่วน (Top 2–3 Priority Targets)</h3><ol style="margin:6px 0 0">' +
          (f.priorityTargets || []).filter(Boolean).map(function (t) { return '<li style="margin-bottom:4px"><strong>' + esc(t) + '</strong></li>'; }).join('') +
        '</ol></div>' +
        '<div class="grid-3">' +
          '<div class="card"><h3>Biological Plan</h3><p>' + esc(tp.biologicalPlan) + '</p></div>' +
          '<div class="card"><h3>Psychological Plan</h3><p>' + esc(tp.psychologicalPlan) + '</p></div>' +
          '<div class="card"><h3>Social / Family / School</h3><p>' + esc(tp.socialFamilySchoolPlan) + '</p></div>' +
        '</div>' +
        '<div class="card"><h3>Four Perspectives &amp; การคาดการณ์อุปสรรคในการรักษา</h3>' +
          '<div class="grid-2">' +
            '<p><strong>Cure:</strong> ' + esc(tp.fourPerspectivesCure) + '</p>' +
            '<p><strong>Guide:</strong> ' + esc(tp.fourPerspectivesGuide) + '</p>' +
            '<p><strong>Interrupt:</strong> ' + esc(tp.fourPerspectivesInterrupt) + '</p>' +
            '<p><strong>Re-script:</strong> ' + esc(tp.fourPerspectivesRescript) + '</p>' +
            '<p><strong>Transference / Countertransference:</strong> ' + esc(tp.transferenceCountertransference) + '</p>' +
            '<p><strong>Therapy-Interfering Behaviors:</strong> ' + esc(tp.therapyInterferingBehaviors) + '</p>' +
            '<p><strong>Medication Meaning &amp; Adherence:</strong> ' + esc(tp.medicationMeaningAdherence) + '</p>' +
            '<p><strong>Prognosis &amp; Scales:</strong> ' + esc(tp.prognosis) + '<br><small style="color:var(--ink-muted)">' + esc(tp.followUpMonitoringScales) + '</small></p>' +
          '</div>' +
          (f.hypothesisConfidenceNote ? '<div class="alert alert-warn" style="margin:10px 0 0"><strong>ข้อมูลที่ยังต้องประเมินเพิ่ม:</strong> ' + esc(f.hypothesisConfidenceNote) + '</div>' : '') +
        '</div>' +
        '<div class="card"><div class="card-header"><h3>ร่างจดหมายปรึกษา (Consultation Letter สำหรับผู้ปกครอง/โรงเรียน)</h3><button class="btn btn-sm" id="btn-copy-letter">คัดลอกจดหมาย</button></div>' +
          '<div style="background:var(--sage-soft);border-left:4px solid var(--sage);padding:14px;border-radius:6px;white-space:pre-wrap">' + esc(tp.sharingConsultationLetter || '—') + '</div>' +
        '</div>';
    } else if (state.detailSubTab === 'loop') {
      const chat = rec.chatHistory || [];
      const fus = rec.followUps || [];
      tabBody =
        '<div class="card"><h3>Iterative Working Hypothesis Loop (ติดตามผล &amp; ปรับสมมติฐาน)</h3>' +
          '<div class="grid-3">' +
            '<div class="field"><label>แบบประเมิน / Rating Scale</label><select id="fu-scale">' +
              MindFormData.COMMON_RATING_SCALES.map(function (s) {
                return '<option value="' + esc(s) + '" ' + (state.followUpScale === s ? 'selected' : '') + '>' + esc(s) + '</option>';
              }).join('') +
            '</select></div>' +
            '<div class="field"><label>คะแนน / ระดับ</label><input id="fu-score" value="' + esc(state.followUpScore) + '" placeholder="เช่น 18/30 หรือดีขึ้นปานกลาง"></div>' +
            '<div class="field"><label>ข้อสังเกตใหม่ / ผลข้างเคียงยา</label><input id="fu-note" value="' + esc(state.followUpNote) + '" placeholder="สิ่งที่สนับสนุนหรือขัดแย้งสมมติฐานเดิม..."></div>' +
          '</div>' +
          '<div style="display:flex;gap:8px;flex-wrap:wrap">' +
            '<button class="btn" id="btn-fu-save">บันทึกผลติดตาม (ออฟไลน์)</button>' +
            '<button class="btn btn-primary" id="btn-fu-refine" ' + (state.isAiBusy || !f ? 'disabled' : '') + '>บันทึก &amp; ปรับสมมติฐานด้วย AI</button>' +
          '</div>' +
          (fus.length ? '<div style="margin-top:14px"><h4>ประวัติติดตามผล (' + fus.length + ')</h4>' +
            fus.slice().reverse().map(function (log) {
              return '<div style="border-top:1px solid var(--border);padding:8px 0;font-size:13px"><strong>' + esc(log.scaleName) + ' (' + esc(log.scoreText) + ')</strong> <span style="color:var(--ink-subtle)">• ' + esc(MindFormExport.formatDateTh(log.timestamp)) + '</span><br>' + esc(log.observationNote) + '</div>';
            }).join('') + '</div>' : '') +
        '</div>' +
        '<div class="card"><h3>ถาม-ตอบเจาะลึกเกี่ยวกับเคสนี้ (Clinical Consultation Chat)</h3>' +
          '<div class="chat-log" id="chat-log">' +
            (chat.length === 0 ? '<div style="color:var(--ink-subtle);text-align:center;margin:auto">ลองถาม เช่น "ควรเริ่มสื่อสารกับครูเรื่องความกังวลของเด็กอย่างไร?" หรือ "มีข้อควรระวังเรื่อง Transference ไหม?"</div>' :
              chat.map(function (m) {
                return '<div class="chat-bubble ' + (m.role === 'assistant' ? 'assistant' : 'user') + '">' + esc(m.text) + '</div>';
              }).join('')) +
          '</div>' +
          '<div style="display:flex;gap:8px;flex-wrap:wrap">' +
            '<input id="chat-input" value="' + esc(state.chatInput) + '" placeholder="พิมพ์คำถาม หรือกดปุ่มไมค์เพื่อพูดถาม..." style="flex:1;min-width:220px;border:1px solid var(--border-strong);border-radius:8px;padding:9px 12px">' +
            '<button class="btn ' + (state.isDictating ? 'btn-danger' : '') + '" id="btn-chat-mic">' + (state.isDictating ? 'หยุดฟัง' : 'พูดถาม') + '</button>' +
            '<button class="btn btn-primary" id="btn-chat-send" ' + (state.isAiBusy ? 'disabled' : '') + '>ส่งคำถาม</button>' +
          '</div>' +
        '</div>';
    } else if (state.detailSubTab === 'export') {
      tabBody = '<div class="card"><h3>ส่งออกรายงาน &amp; จัดการเคส</h3>' +
        '<div class="grid-2">' +
          '<div class="card" style="margin:0"><h4>พิมพ์ / บันทึกเป็น PDF (A4 ภาษาไทย)</h4><p style="font-size:12.5px;color:var(--ink-muted)">เปิดหน้ารายงานจัดรูปแบบ A4 พร้อมตาราง BPS × 5Ps และสั่ง Save as PDF จากเบราว์เซอร์ได้ทันที</p><button class="btn btn-primary" id="btn-exp-pdf">พิมพ์ / บันทึก PDF</button></div>' +
          '<div class="card" style="margin:0"><h4>ดาวน์โหลดไฟล์รายงาน HTML</h4><p style="font-size:12.5px;color:var(--ink-muted)">เปิดอ่านแบบออฟไลน์ในเบราว์เซอร์หรือแนบส่งต่อในระบบภายในโรงพยาบาล</p><button class="btn" id="btn-exp-html">ดาวน์โหลด .html</button></div>' +
          '<div class="card" style="margin:0"><h4>ดาวน์โหลดรายงาน Markdown</h4><p style="font-size:12.5px;color:var(--ink-muted)">เหมาะสำหรับวางในเอกสารบันทึกคลินิก Notion หรือ Obsidian</p><button class="btn" id="btn-exp-md">ดาวน์โหลด .md</button></div>' +
          '<div class="card" style="margin:0"><h4>แก้ไขข้อมูล / ลบเคส</h4><p style="font-size:12.5px;color:var(--ink-muted)">ปรับแก้ข้อความสมมติฐานด้วยตนเองได้ทุกส่วน หรือลบเคสนี้ออกจากเครื่องถาวร</p><div style="display:flex;gap:8px;flex-wrap:wrap"><button class="btn" id="btn-open-edit">แก้ไข Formulation</button><button class="btn btn-danger" id="btn-del-case">ลบเคสนี้</button></div></div>' +
        '</div>' +
        '<div class="alert alert-info" style="margin-top:14px">หมายเหตุ: เพื่อความเป็นส่วนตัวสูงสุด เอกสารที่ส่งออกควรเก็บในโฟลเดอร์ปลอดภัยหรือเข้ารหัสก่อนส่งต่อเสมอ</div>' +
      '</div>';
    }

    return '<div class="page-header">' +
      '<div>' +
        '<button class="btn btn-sm" id="btn-back-cases" style="margin-bottom:8px">&larr; กลับไปหน้าแฟ้มเคส</button>' +
        '<h2>' + esc(inp.caseCode || 'ไม่ระบุรหัส') + ' — ' + esc(inp.pseudonym || 'ผู้ป่วยเด็ก/วัยรุ่น') + '</h2>' +
        '<p>อายุ ' + esc(inp.ageYears || '-') + ' ปี (' + esc(band.labelTh) + ' • ' + esc(band.developmentalStage) + ') • อัปเดต ' + esc(MindFormExport.formatDateTh(rec.updatedAt)) + '</p>' +
      '</div>' +
      '<div class="header-actions">' +
        '<button class="btn" id="btn-hdr-edit">แก้ไข</button>' +
        '<button class="btn btn-sage" id="btn-hdr-pdf">พิมพ์ / PDF</button>' +
      '</div></div>' +
      (state.isAiBusy ? '<div class="alert alert-info"><span class="spinner" style="border-top-color:var(--primary);border-color:rgba(24,77,91,.2);margin-right:8px"></span>' + esc(state.aiStatusText) + '</div>' : '') +
      '<div class="tabs">' +
        [
          ['overview', 'ภาพรวม & DESCRIBE'],
          ['psychodynamic', 'REVIEW & LINK'],
          ['matrix', 'ตาราง BPS × 5Ps'],
          ['plan', 'Summers & แผนรักษา'],
          ['loop', 'ถาม-ตอบ & ติดตามผล'],
          ['export', 'ส่งออก & จัดการ']
        ].map(function (t) {
          return '<button class="tab-btn ' + (state.detailSubTab === t[0] ? 'active' : '') + '" data-dtab="' + t[0] + '">' + t[1] + '</button>';
        }).join('') +
      '</div>' + tabBody;
  }

  function renderGuideView() {
    const leftAxes = MindFormData.MINDMAP_AXES.filter(function (a) { return a.side === 'left'; });
    const rightAxes = MindFormData.MINDMAP_AXES.filter(function (a) { return a.side === 'right'; });

    const renderAxis = function (a) {
      return '<div class="axis-box" style="border-left-color:' + a.color + '">' +
        '<h4 style="color:' + a.color + '">' + a.number + '. ' + esc(a.title) + '</h4>' +
        '<div class="axis-sub">' + esc(a.subtitle) + '</div>' +
        '<ul>' + a.bullets.map(function (b) { return '<li>' + esc(b) + '</li>'; }).join('') + '</ul>' +
      '</div>';
    };

    return '<div class="page-header">' +
      '<div><h2>คู่มืออ้างอิงคลินิก (ครบทั้ง 5 หน้าจาก PDF)</h2><p>Core Lecture แพทย์ประจำบ้านจิตเวชเด็กและวัยรุ่น รพ.จุฬาลงกรณ์ สภากาชาดไทย • อ.นพ.ธันวรุจน์ บูรณสุขสกุล (25 ธันวาคม 2569)</p></div></div>' +

      '<div class="card"><h3>หน้า 1: หลักคิดพื้นฐานก่อนเริ่มทำ Formulation</h3>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>มิติ</th><th>Diagnostic Approach / Reporting</th><th>Case &amp; Psychodynamic Formulation</th></tr></thead><tbody>' +
          MindFormData.COMPARISON_ROWS.map(function (r) {
            return '<tr><th>' + esc(r.dimension) + '</th><td>' + esc(r.diagnostic) + '</td><td>' + esc(r.formulation) + '</td></tr>';
          }).join('') +
        '</tbody></table></div></div>' +

      '<div class="card"><h3>หน้า 2: แผนผังความคิดภาพรวม (Master Mindmap 6 แกน)</h3>' +
        '<div class="mindmap-grid">' +
          '<div class="mindmap-col">' + leftAxes.map(renderAxis).join('') + '</div>' +
          '<div class="mindmap-center"><h4>Case &amp; Psychodynamic Formulation</h4><p>Working Hypothesis<br>เพื่อเข้าใจผู้ป่วยอย่างรอบด้าน<br>และวางแผนรักษาเฉพาะราย</p></div>' +
          '<div class="mindmap-col">' + rightAxes.map(renderAxis).join('') + '</div>' +
        '</div></div>' +

      '<div class="card"><h3>หน้า 3: กระบวนการ 4 ขั้นตอน (4-Step Clinical Workflow)</h3>' +
        '<div class="workflow-grid">' +
          MindFormData.WORKFLOW_STEPS.map(function (w) {
            return '<div class="wf-card">' +
              '<div class="wf-head" style="background:' + w.color + '"><small>STEP ' + w.stepNumber + ' • ' + w.code + '</small><h4>' + esc(w.titleTh) + '</h4></div>' +
              '<div class="wf-body"><div>' + esc(w.summary) + '</div><ul>' + w.keyPoints.map(function (k) { return '<li>' + esc(k) + '</li>'; }).join('') + '</ul></div>' +
              '<div class="wf-out">' + esc(w.outputLabel) + '</div>' +
            '</div>';
          }).join('') +
        '</div>' +
        '<div class="alert alert-info" style="margin:12px 0 0"><strong>&#8635; Iterative Working Hypothesis Loop:</strong> เก็บข้อมูลใหม่จากการรักษาและ Rating Scales → ทดสอบสมมติฐานกับผลลัพธ์จริง → หากมีหลักฐานขัดแย้ง ให้กล้าปรับหรือทิ้งสมมติฐานเดิม (Keep an Open Mind)</div>' +
      '</div>' +

      '<div class="card"><h3>หน้า 4: แผนภาพกระบวนการปรับตัวและกลไกการเกิดอาการ (Dynamic Adjustment Chain)</h3>' +
        '<div class="chain-row">' +
          '<div class="chain-node"><h4>1. พื้นฐาน &amp; ตัวกระตุ้น</h4>Premorbid / Temperament<br>+ Predisposing (BPS)<br>+ Precipitating Events</div>' +
          '<div class="chain-node"><h4>2. Central Conflict / Deficit</h4>• Intrapsychic (Id–Ego–Superego)<br>• Extrapsychic (Ego–Env)<br>• Developmental Deficit (Mirroring)</div>' +
          '<div class="chain-node"><h4>3. Signal Anxiety</h4>ความวิตกกังวลเตือนภัย (ระดับจิตไร้สำนึก) กระตุ้นให้ Ego ตอบสนอง</div>' +
          '<div class="chain-node"><h4>4. Defense Mechanisms</h4>Mature / Neurotic / Immature / Narcissistic</div>' +
          '<div class="chain-outcomes">' +
            '<div class="outcome-ok"><strong>&#10003; ปรับตัวสำเร็จ (Healthy Adjustment)</strong><br>Mature Defenses (Humor, Sublimation, Altruism, Suppression) → แก้ไขปัญหาได้</div>' +
            '<div class="outcome-fail"><strong>&#10007; กลไกป้องกันล้มเหลว (Decompensation)</strong><br>Symptom (Compromise Formation) + Primary Gain (ลดกังวล) &amp; Secondary Gain (ได้รับความสนใจ/พ้นภาระ)</div>' +
          '</div>' +
        '</div></div>' +

      '<div class="card"><h3>หน้า 5: ลำดับการกรอกตาราง BPS × 5Ps ทั้ง 7 ขั้น (Campbell &amp; Rohrbaugh, 2006)</h3>' +
        '<div class="table-wrap"><table class="data-table"><thead><tr><th>ลำดับ</th><th>ส่วนที่ประเมิน</th><th>เป้าหมาย</th><th>คำอธิบาย</th></tr></thead><tbody>' +
          MindFormData.SEVEN_STEP_MATRIX_GUIDE.map(function (s) {
            return '<tr><th style="white-space:nowrap">Step ' + s.step + '</th><td><strong>' + esc(s.title) + '</strong></td><td>' + esc(s.cell) + '</td><td>' + esc(s.rationale) + '</td></tr>';
          }).join('') +
        '</tbody></table></div></div>';
  }

  function renderSecurityView() {
    const s = state.settings;
    return '<div class="page-header">' +
      '<div><h2>ความปลอดภัย &amp; ตั้งค่าการเชื่อมต่อ</h2><p>ข้อมูลผู้ป่วยทั้งหมดเข้ารหัส AES-256-GCM ไว้ในเบราว์เซอร์ของคุณเท่านั้น และไม่เคยฝัง API Key ไว้ในโค้ด</p></div></div>' +

      '<div class="card"><h3>การเชื่อมต่อ AI (Gemini API Key ของคุณเอง)</h3>' +
        '<div class="alert alert-info">หากเว้นว่างไว้ แอปยังใช้งานได้เต็มรูปแบบสำหรับการบันทึกเคสเข้ารหัส, กรอก Formulation เอง, คัดลอก Prompt, และส่งออกรายงาน PDF/Markdown</div>' +
        '<div class="grid-2">' +
          '<div class="field"><label>Gemini API Key</label><input type="password" id="set-apikey" value="' + esc(state.vault.apiKey) + '" placeholder="วาง API Key จาก Google AI Studio"></div>' +
          '<div class="field"><label>โมเดลที่ใช้งาน</label><input id="set-model" list="model-options" value="' + esc(s.modelName) + '"><datalist id="model-options"><option value="gemini-2.5-flash"><option value="gemini-2.5-pro"><option value="gemini-2.0-flash"></datalist></div>' +
        '</div>' +
        '<label style="display:flex;align-items:center;gap:8px;margin-bottom:12px;cursor:pointer">' +
          '<input type="checkbox" id="set-persist-key" ' + (s.persistApiKeyEncrypted ? 'checked' : '') + '> เก็บ API Key แบบเข้ารหัสไว้ในตู้นิรภัยเครื่องนี้ (หากไม่ติ๊กจะเก็บไว้เฉพาะตอนเปิดหน้านี้เท่านั้น)' +
        '</label>' +
        '<button class="btn btn-primary" id="btn-save-ai">บันทึกการตั้งค่า AI</button>' +
      '</div>' +

      '<div class="card"><h3>เวลาล็อกตู้นิรภัยอัตโนมัติ (Auto-Lock)</h3>' +
        '<div class="chips">' +
          [
            [0, 'ทันทีเมื่อสลับหน้าต่าง'],
            [1, '1 นาที'],
            [5, '5 นาที'],
            [15, '15 นาที']
          ].map(function (opt) {
            return '<button class="chip ' + (s.autoLockMinutes === opt[0] ? 'active' : '') + '" data-autolock="' + opt[0] + '">' + opt[1] + '</button>';
          }).join('') +
        '</div>' +
      '</div>' +

      '<div class="grid-2">' +
        '<div class="card"><h3>เปลี่ยนรหัส PIN (เข้ารหัสข้อมูลทุกเคสใหม่)</h3>' +
          '<div class="field"><label>PIN เดิม</label><input type="password" inputmode="numeric" maxlength="12" id="cp-old"></div>' +
          '<div class="field"><label>PIN ใหม่ (6–12 หลัก)</label><input type="password" inputmode="numeric" maxlength="12" id="cp-new"></div>' +
          '<div class="field"><label>ยืนยัน PIN ใหม่</label><input type="password" inputmode="numeric" maxlength="12" id="cp-confirm"></div>' +
          '<div id="cp-msg" style="margin-bottom:10px;font-size:12.5px"></div>' +
          '<button class="btn btn-primary" id="btn-change-pin">เปลี่ยนรหัส PIN</button>' +
        '</div>' +

        '<div class="card"><h3>สำรอง &amp; กู้คืนไฟล์เข้ารหัส (.mfenc)</h3>' +
          '<div class="field"><label>รหัสผ่านสำหรับเข้ารหัส/ถอดรหัสไฟล์สำรอง (อย่างน้อย 8 ตัวอักษร)</label><input type="password" id="bk-pass" placeholder="ตั้งรหัสผ่านที่จำได้แม่นยำ"></div>' +
          '<div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:14px">' +
            '<button class="btn btn-sage" id="btn-bk-export">ส่งออกไฟล์สำรอง .mfenc</button>' +
            '<label class="btn" style="cursor:pointer">นำเข้าไฟล์ .mfenc<input type="file" id="bk-import" accept=".mfenc,.txt" class="hidden"></label>' +
          '</div>' +
          '<hr style="border:none;border-top:1px solid var(--border);margin:14px 0">' +
          '<button class="btn btn-danger" id="btn-wipe-vault">ล้างข้อมูลทั้งหมดในเบราว์เซอร์นี้</button>' +
        '</div>' +
      '</div>';
  }

  function renderAppShell() {
    let content = '';
    if (state.activeTab === 'cases') content = renderCasesView();
    else if (state.activeTab === 'capture') content = renderCaptureView();
    else if (state.activeTab === 'detail') content = renderCaseDetailView();
    else if (state.activeTab === 'guide') content = renderGuideView();
    else if (state.activeTab === 'security') content = renderSecurityView();

    const hasKey = !!state.vault.apiKey.trim();

    return '<div class="app-shell">' +
      '<aside class="sidebar">' +
        '<div class="brand">' +
          '<div class="brand-logo">MF</div>' +
          '<div><div class="brand-name">MindForm Web</div><div class="brand-tag">Psychodynamic Workstation</div></div>' +
        '</div>' +
        '<nav class="nav-list">' +
          '<button class="nav-item ' + (state.activeTab === 'cases' || state.activeTab === 'detail' ? 'active' : '') + '" data-nav="cases"><span class="nav-ico">&#128193;</span> แฟ้มเคสเข้ารหัส</button>' +
          '<button class="nav-item ' + (state.activeTab === 'capture' ? 'active' : '') + '" data-nav="capture"><span class="nav-ico">&#10010;</span> บันทึก &amp; วิเคราะห์ใหม่</button>' +
          '<button class="nav-item ' + (state.activeTab === 'guide' ? 'active' : '') + '" data-nav="guide"><span class="nav-ico">&#128214;</span> คู่มือ PDF (5 หน้า)</button>' +
          '<button class="nav-item ' + (state.activeTab === 'security' ? 'active' : '') + '" data-nav="security"><span class="nav-ico">&#128274;</span> ความปลอดภัย &amp; ตั้งค่า</button>' +
        '</nav>' +
        '<div class="sidebar-footer">' +
          '<div class="vault-status-pill ' + (hasKey ? '' : 'warn') + '">' + (hasKey ? '&#9679; AES-256 + AI พร้อมใช้งาน' : '&#9679; โหมดออฟไลน์เข้ารหัส') + '</div>' +
          '<button class="btn btn-sm btn-block" id="btn-lock-now">ล็อกหน้าจอ (Ctrl+L)</button>' +
        '</div>' +
      '</aside>' +
      '<main class="main-area">' + content + '</main>' +
    '</div>';
  }

  function render() {
    const app = document.getElementById('app');
    if (!app) return;
    if (!state.unlocked) {
      app.innerHTML = renderLockScreen();
      bindLockEvents();
    } else {
      app.innerHTML = renderAppShell();
      bindAppEvents();
    }
  }

  // ---- Event Bindings ----
  function bindLockEvents() {
    const unlockForm = document.getElementById('unlock-form');
    if (unlockForm) {
      unlockForm.onsubmit = async function (e) {
        e.preventDefault();
        const pin = (document.getElementById('pin-field').value || '').trim();
        try {
          const vault = await MindFormCrypto.verifyPinAndUnlock(pin);
          state.vault = vault;
          state.sessionPin = pin;
          state.unlocked = true;
          state.lockError = '';
          state.settings = MindFormCrypto.getVaultSettings();
          touchActivity();
          startIdleWatcher();
          render();
        } catch (err) {
          state.lockError = err.message;
          startLockoutTicker();
          render();
        }
      };
    }

    const setupForm = document.getElementById('setup-form');
    if (setupForm) {
      setupForm.onsubmit = async function (e) {
        e.preventDefault();
        const p1 = (document.getElementById('pin-new').value || '').trim();
        const p2 = (document.getElementById('pin-confirm').value || '').trim();
        if (p1 !== p2) {
          state.lockError = 'รหัส PIN ทั้งสองช่องไม่ตรงกัน';
          render();
          return;
        }
        try {
          const vault = await MindFormCrypto.setupPin(p1);
          state.vault = vault;
          state.sessionPin = p1;
          state.unlocked = true;
          state.lockError = '';
          state.settings = MindFormCrypto.getVaultSettings();
          touchActivity();
          startIdleWatcher();
          showToast('สร้างตู้นิรภัยเข้ารหัสเรียบร้อยแล้ว');
          render();
        } catch (err) {
          state.lockError = err.message;
          render();
        }
      };
    }
  }

  function bindInputSync(id, setter) {
    const el = document.getElementById(id);
    if (!el) return;
    el.addEventListener('input', function () { setter(el.value); touchActivity(); });
    el.addEventListener('change', function () { setter(el.value); touchActivity(); });
  }

  function bindAppEvents() {
    document.querySelectorAll('[data-nav]').forEach(function (btn) {
      btn.onclick = function () {
        state.activeTab = btn.getAttribute('data-nav');
        touchActivity();
        render();
      };
    });
    const lockBtn = document.getElementById('btn-lock-now');
    if (lockBtn) lockBtn.onclick = function () { lockVault('ล็อกตู้นิรภัยแล้ว'); };

    if (state.activeTab === 'cases') {
      const goCap = document.getElementById('btn-go-capture');
      if (goCap) goCap.onclick = function () { state.activeTab = 'capture'; render(); };
      const emptyNew = document.getElementById('btn-empty-new');
      if (emptyNew) emptyNew.onclick = function () { state.activeTab = 'capture'; render(); };
      bindInputSync('case-search', function (v) { state.searchQuery = v; });
      const searchEl = document.getElementById('case-search');
      if (searchEl) {
        searchEl.oninput = function () {
          state.searchQuery = searchEl.value;
          const pos = searchEl.selectionStart;
          render();
          const next = document.getElementById('case-search');
          if (next) { next.focus(); try { next.setSelectionRange(pos, pos); } catch (_e) { /* noop */ } }
        };
      }
      document.querySelectorAll('[data-filter]').forEach(function (b) {
        b.onclick = function () { state.caseFilter = b.getAttribute('data-filter'); render(); };
      });
      document.querySelectorAll('[data-open-case]').forEach(function (card) {
        card.onclick = function () {
          state.selectedCaseId = card.getAttribute('data-open-case');
          state.detailSubTab = 'overview';
          state.activeTab = 'detail';
          render();
        };
      });
    }

    if (state.activeTab === 'capture') {
      const inp = state.draftInput;
      ['caseCode', 'pseudonym', 'ageYears', 'sex', 'caregiverComplaint', 'childComplaint', 'rawNarrative', 'voiceTranscript', 'developmentalNotes', 'familyContext', 'schoolContext', 'medicalAndMedHistory', 'redFlagsNotes'].forEach(function (k) {
        bindInputSync('in-' + k, function (v) { inp[k] = v; });
      });
      document.querySelectorAll('[data-ageband]').forEach(function (b) {
        b.onclick = function () { inp.ageBandId = b.getAttribute('data-ageband'); render(); };
      });
      document.querySelectorAll('[data-rf]').forEach(function (b) {
        b.onclick = function () {
          const rf = b.getAttribute('data-rf');
          inp.redFlagsSelected = inp.redFlagsSelected || [];
          const idx = inp.redFlagsSelected.indexOf(rf);
          if (idx >= 0) inp.redFlagsSelected.splice(idx, 1); else inp.redFlagsSelected.push(rf);
          render();
        };
      });
      const jumpKey = document.getElementById('btn-jump-key');
      if (jumpKey) jumpKey.onclick = function () { state.activeTab = 'security'; render(); };
      const piiBtn = document.getElementById('btn-pii-scan');
      if (piiBtn) piiBtn.onclick = openPiiModal;
      const copyPromptBtn = document.getElementById('btn-copy-prompt');
      if (copyPromptBtn) {
        copyPromptBtn.onclick = async function () {
          const prompt = MindFormData.CLINICAL_SYSTEM_INSTRUCTION + '\n\n' +
            MindFormData.buildInitialPrompt(inp, state.draftAttachments.map(function (a) { return a.name; }), state.draftAttachments.some(function (a) { return a.kind === 'audio'; }));
          await MindFormExport.copyToClipboard(prompt);
          showToast('คัดลอก Prompt เชิงคลินิกเรียบร้อยแล้ว');
        };
      }
      const dictateBtn = document.getElementById('btn-dictate');
      if (dictateBtn) dictateBtn.onclick = function () { toggleVoiceDictation('capture'); };
      const recordBtn = document.getElementById('btn-record');
      if (recordBtn) recordBtn.onclick = toggleAudioRecording;
      const fileInput = document.getElementById('file-upload');
      if (fileInput) {
        fileInput.addEventListener('click', function () { state.suppressAutoLock = true; });
        fileInput.onchange = function () {
          state.suppressAutoLock = false;
          handleFileList(fileInput.files);
          fileInput.value = '';
        };
      }
      document.querySelectorAll('[data-rm-att]').forEach(function (b) {
        b.onclick = function () {
          state.draftAttachments.splice(Number(b.getAttribute('data-rm-att')), 1);
          render();
        };
      });
      const saveDraftBtn = document.getElementById('btn-save-draft');
      if (saveDraftBtn) saveDraftBtn.onclick = saveDraftCase;
      const analyzeBtn = document.getElementById('btn-analyze');
      if (analyzeBtn) analyzeBtn.onclick = runAnalyzeNewCase;
    }

    if (state.activeTab === 'detail') {
      const rec = getSelectedCase();
      if (!rec) return;
      const backBtn = document.getElementById('btn-back-cases');
      if (backBtn) backBtn.onclick = function () { state.activeTab = 'cases'; render(); };
      const hdrEdit = document.getElementById('btn-hdr-edit');
      if (hdrEdit) hdrEdit.onclick = function () { openEditFormulationModal(rec); };
      const hdrPdf = document.getElementById('btn-hdr-pdf');
      if (hdrPdf) hdrPdf.onclick = function () { try { MindFormExport.openPrintPdf(rec); } catch (e) { showToast(e.message); } };
      document.querySelectorAll('[data-dtab]').forEach(function (b) {
        b.onclick = function () { state.detailSubTab = b.getAttribute('data-dtab'); render(); };
      });
      const anDraft = document.getElementById('btn-analyze-draft');
      if (anDraft) anDraft.onclick = function () { runAnalyzeSavedDraft(rec); };
      const manCreate = document.getElementById('btn-manual-create');
      if (manCreate) manCreate.onclick = function () { openEditFormulationModal(rec); };
      const copyDraft = document.getElementById('btn-copy-draft-prompt');
      if (copyDraft) {
        copyDraft.onclick = async function () {
          await MindFormExport.copyToClipboard(MindFormData.CLINICAL_SYSTEM_INSTRUCTION + '\n\n' + MindFormData.buildInitialPrompt(rec.input, rec.attachmentNames || [], false));
          showToast('คัดลอก Prompt แล้ว');
        };
      }
      const copyLetter = document.getElementById('btn-copy-letter');
      if (copyLetter) {
        copyLetter.onclick = async function () {
          await MindFormExport.copyToClipboard((rec.formulation && rec.formulation.treatmentPlan.sharingConsultationLetter) || '');
          showToast('คัดลอกจดหมายปรึกษาเรียบร้อยแล้ว');
        };
      }
      bindInputSync('fu-scale', function (v) { state.followUpScale = v; });
      bindInputSync('fu-score', function (v) { state.followUpScore = v; });
      bindInputSync('fu-note', function (v) { state.followUpNote = v; });
      const fuSave = document.getElementById('btn-fu-save');
      if (fuSave) fuSave.onclick = function () { addFollowUp(rec, false); };
      const fuRefine = document.getElementById('btn-fu-refine');
      if (fuRefine) fuRefine.onclick = function () { addFollowUp(rec, true); };
      bindInputSync('chat-input', function (v) { state.chatInput = v; });
      const chatInput = document.getElementById('chat-input');
      if (chatInput) chatInput.onkeydown = function (e) { if (e.key === 'Enter' && !e.shiftKey) { e.preventDefault(); sendChatMessage(rec); } };
      const chatMic = document.getElementById('btn-chat-mic');
      if (chatMic) chatMic.onclick = function () { toggleVoiceDictation('chat'); };
      const chatSend = document.getElementById('btn-chat-send');
      if (chatSend) chatSend.onclick = function () { sendChatMessage(rec); };
      const expPdf = document.getElementById('btn-exp-pdf');
      if (expPdf) expPdf.onclick = function () { try { MindFormExport.openPrintPdf(rec); } catch (e) { showToast(e.message); } };
      const expHtml = document.getElementById('btn-exp-html');
      if (expHtml) expHtml.onclick = function () { MindFormExport.downloadHtmlReport(rec); };
      const expMd = document.getElementById('btn-exp-md');
      if (expMd) expMd.onclick = function () { MindFormExport.downloadMarkdownReport(rec); };
      const openEdit = document.getElementById('btn-open-edit');
      if (openEdit) openEdit.onclick = function () { openEditFormulationModal(rec); };
      const delCase = document.getElementById('btn-del-case');
      if (delCase) {
        delCase.onclick = async function () {
          if (!confirm('ต้องการลบเคส ' + (rec.input.caseCode || '') + ' ออกจากเครื่องอย่างถาวรหรือไม่?')) return;
          state.vault.cases = state.vault.cases.filter(function (c) { return c.id !== rec.id; });
          await persistVault();
          state.selectedCaseId = null;
          state.activeTab = 'cases';
          showToast('ลบเคสเรียบร้อยแล้ว');
          render();
        };
      }
    }

    if (state.activeTab === 'security') {
      const saveAiBtn = document.getElementById('btn-save-ai');
      if (saveAiBtn) {
        saveAiBtn.onclick = async function () {
          state.vault.apiKey = document.getElementById('set-apikey').value.trim();
          state.settings.modelName = document.getElementById('set-model').value.trim() || 'gemini-2.5-flash';
          state.settings.persistApiKeyEncrypted = document.getElementById('set-persist-key').checked;
          MindFormCrypto.updateVaultSettings({
            modelName: state.settings.modelName,
            persistApiKeyEncrypted: state.settings.persistApiKeyEncrypted
          });
          await persistVault();
          showToast('บันทึกการตั้งค่า AI เรียบร้อยแล้ว');
          render();
        };
      }
      document.querySelectorAll('[data-autolock]').forEach(function (b) {
        b.onclick = function () {
          const mins = Number(b.getAttribute('data-autolock'));
          state.settings.autoLockMinutes = mins;
          MindFormCrypto.setAutoLockMinutes(mins);
          showToast('ตั้งเวลาล็อกอัตโนมัติเรียบร้อยแล้ว');
          render();
        };
      });
      const cpBtn = document.getElementById('btn-change-pin');
      if (cpBtn) {
        cpBtn.onclick = async function () {
          const msgEl = document.getElementById('cp-msg');
          const oldP = document.getElementById('cp-old').value.trim();
          const newP = document.getElementById('cp-new').value.trim();
          const conf = document.getElementById('cp-confirm').value.trim();
          if (newP !== conf) {
            msgEl.style.color = 'var(--rose)';
            msgEl.textContent = 'รหัส PIN ใหม่และช่องยืนยันไม่ตรงกัน';
            return;
          }
          try {
            const toStore = {
              cases: state.vault.cases,
              apiKey: state.settings.persistApiKeyEncrypted ? state.vault.apiKey : ''
            };
            await MindFormCrypto.changePin(oldP, newP, toStore);
            state.sessionPin = newP;
            msgEl.style.color = 'var(--sage)';
            msgEl.textContent = 'เปลี่ยนรหัส PIN และเข้ารหัสข้อมูลทุกเคสใหม่เรียบร้อยแล้ว';
            document.getElementById('cp-old').value = '';
            document.getElementById('cp-new').value = '';
            document.getElementById('cp-confirm').value = '';
          } catch (err) {
            msgEl.style.color = 'var(--rose)';
            msgEl.textContent = err.message;
          }
        };
      }
      const bkExp = document.getElementById('btn-bk-export');
      if (bkExp) {
        bkExp.onclick = async function () {
          try {
            const pass = document.getElementById('bk-pass').value;
            await MindFormExport.downloadEncryptedBackup(state.vault.cases, pass);
            showToast('ส่งออกไฟล์สำรองเข้ารหัส .mfenc เรียบร้อยแล้ว');
          } catch (err) {
            showToast(err.message);
          }
        };
      }
      const bkImp = document.getElementById('bk-import');
      if (bkImp) {
        bkImp.addEventListener('click', function () { state.suppressAutoLock = true; });
        bkImp.onchange = async function () {
          state.suppressAutoLock = false;
          const file = bkImp.files && bkImp.files[0];
          bkImp.value = '';
          if (!file) return;
          const pass = document.getElementById('bk-pass').value;
          if (!pass) { showToast('กรุณากรอกรหัสผ่านของไฟล์สำรองในช่องด้านบนก่อนนำเข้า'); return; }
          try {
            const text = await file.text();
            const imported = await MindFormExport.parseEncryptedBackup(text, pass);
            const existingIds = new Set(state.vault.cases.map(function (c) { return c.id; }));
            let added = 0;
            imported.forEach(function (c) {
              if (c && c.id && !existingIds.has(c.id)) {
                state.vault.cases.push(c);
                added++;
              }
            });
            await persistVault();
            showToast('นำเข้าข้อมูลสำเร็จ ' + added + ' เคส (ข้ามเคสที่ซ้ำกัน)');
            render();
          } catch (err) {
            showToast('นำเข้าไม่สำเร็จ: ' + err.message);
          }
        };
      }
      const wipeBtn = document.getElementById('btn-wipe-vault');
      if (wipeBtn) {
        wipeBtn.onclick = function () {
          if (!confirm('คำเตือน: ข้อมูลเคสทั้งหมดและรหัส PIN ในเบราว์เซอร์นี้จะถูกลบถาวร ยืนยันหรือไม่?')) return;
          MindFormCrypto.wipeVault();
          lockVault('ล้างข้อมูลตู้นิรภัยทั้งหมดเรียบร้อย');
        };
      }
    }
  }

  // Global keyboard & visibility security listeners
  ['mousemove', 'keydown', 'click', 'scroll'].forEach(function (evt) {
    document.addEventListener(evt, touchActivity, { passive: true });
  });
  document.addEventListener('keydown', function (e) {
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'l' && state.unlocked) {
      e.preventDefault();
      lockVault('ล็อกหน้าจอด้วยคีย์ลัด Ctrl+L');
    }
  });
  document.addEventListener('visibilitychange', function () {
    if (document.hidden && state.unlocked && state.settings.autoLockMinutes === 0 && !state.suppressAutoLock) {
      lockVault('ล็อกอัตโนมัติเมื่อสลับหน้าต่าง');
    }
  });

  // Boot
  startLockoutTicker();
  render();
})();
