/* MindForm Web — Real Gemini REST API Client (User-provided API key only, zero hardcoded secrets)
 * Supports multimodal attachments (audio, image, PDF) + structured JSON formulation output.
 */
(function (global) {
  'use strict';

  const API_BASE = 'https://generativelanguage.googleapis.com/v1beta/models/';
  const MAX_TEXT_CHARS = 60000;
  const MAX_BINARY_BYTES = 15 * 1024 * 1024; // 15 MB inlineData guard
  const REQUEST_TIMEOUT_MS = 90000;

  function detectMimeType(file) {
    if (file.type && file.type !== 'application/octet-stream') return file.type;
    const name = (file.name || '').toLowerCase();
    if (name.endsWith('.pdf')) return 'application/pdf';
    if (name.endsWith('.txt') || name.endsWith('.md') || name.endsWith('.csv')) return 'text/plain';
    if (name.endsWith('.json')) return 'application/json';
    if (name.endsWith('.m4a')) return 'audio/mp4';
    if (name.endsWith('.mp3')) return 'audio/mpeg';
    if (name.endsWith('.wav')) return 'audio/wav';
    if (name.endsWith('.webm')) return 'audio/webm';
    if (name.endsWith('.ogg')) return 'audio/ogg';
    if (name.endsWith('.png')) return 'image/png';
    if (name.endsWith('.jpg') || name.endsWith('.jpeg')) return 'image/jpeg';
    if (name.endsWith('.webp')) return 'image/webp';
    return 'application/octet-stream';
  }

  function isTextMime(mime, name) {
    const lower = (name || '').toLowerCase();
    return (
      mime.startsWith('text/') ||
      mime === 'application/json' ||
      lower.endsWith('.txt') ||
      lower.endsWith('.md') ||
      lower.endsWith('.csv') ||
      lower.endsWith('.json')
    );
  }

  function readFileAsDataUrl(file) {
    return new Promise(function (resolve, reject) {
      const reader = new FileReader();
      reader.onload = function () { resolve(String(reader.result || '')); };
      reader.onerror = function () { reject(new Error('ไม่สามารถอ่านไฟล์ได้: ' + file.name)); };
      reader.readAsDataURL(file);
    });
  }

  function readFileAsText(file) {
    return new Promise(function (resolve, reject) {
      const reader = new FileReader();
      reader.onload = function () {
        let text = String(reader.result || '');
        if (text.charCodeAt(0) === 0xFEFF) text = text.slice(1);
        let truncated = false;
        if (text.length > MAX_TEXT_CHARS) {
          text = text.slice(0, MAX_TEXT_CHARS);
          truncated = true;
        }
        resolve({ text: text, truncated: truncated });
      };
      reader.onerror = function () { reject(new Error('ไม่สามารถอ่านไฟล์ข้อความได้: ' + file.name)); };
      reader.readAsText(file, 'utf-8');
    });
  }

  async function processUploadedFile(file) {
    const mime = detectMimeType(file);
    if (isTextMime(mime, file.name)) {
      const res = await readFileAsText(file);
      return {
        id: 'att_' + Date.now() + '_' + Math.random().toString(36).slice(2, 7),
        name: file.name,
        mimeType: mime,
        size: file.size,
        kind: 'text',
        textContent: res.text,
        truncated: res.truncated
      };
    }
    if (file.size > MAX_BINARY_BYTES) {
      throw new Error('ไฟล์ ' + file.name + ' มีขนาดใหญ่เกิน 15 MB กรุณาย่อขนาดหรือแปลงเป็นข้อความก่อน');
    }
    if (!mime.startsWith('audio/') && !mime.startsWith('image/') && mime !== 'application/pdf') {
      throw new Error('ยังไม่รองรับชนิดไฟล์ ' + file.name + ' (รองรับ .txt, .md, .csv, .pdf, รูปภาพ และไฟล์เสียง)');
    }
    const dataUrl = await readFileAsDataUrl(file);
    const commaIdx = dataUrl.indexOf(',');
    const base64 = commaIdx >= 0 ? dataUrl.slice(commaIdx + 1) : '';
    return {
      id: 'att_' + Date.now() + '_' + Math.random().toString(36).slice(2, 7),
      name: file.name,
      mimeType: mime,
      size: file.size,
      kind: mime.startsWith('audio/') ? 'audio' : mime.startsWith('image/') ? 'image' : 'pdf',
      base64: base64
    };
  }

  async function blobToAudioAttachment(blob, mimeType) {
    const actualMime = mimeType || blob.type || 'audio/webm';
    const ext = actualMime.includes('mp4') ? 'm4a' : actualMime.includes('ogg') ? 'ogg' : 'webm';
    const name = 'voice-note-' + new Date().toISOString().slice(11, 19).replace(/:/g, '') + '.' + ext;
    if (blob.size > MAX_BINARY_BYTES) {
      throw new Error('ไฟล์เสียงยาวเกินขนาด 15 MB');
    }
    const dataUrl = await readFileAsDataUrl(blob);
    const commaIdx = dataUrl.indexOf(',');
    return {
      id: 'aud_' + Date.now(),
      name: name,
      mimeType: actualMime.split(';')[0],
      size: blob.size,
      kind: 'audio',
      base64: commaIdx >= 0 ? dataUrl.slice(commaIdx + 1) : ''
    };
  }

  async function callGemini(apiKey, modelName, bodyObj) {
    if (!apiKey || !apiKey.trim()) {
      throw new Error('ยังไม่ได้ตั้งค่า Gemini API Key — ไปที่เมนู "ความปลอดภัย & ตั้งค่า" เพื่อใส่ API Key ของคุณ หรือคัดลอก Prompt ไปใช้งานภายนอกได้ทันที');
    }
    const safeModel = (modelName || 'gemini-2.5-flash').trim();
    const url = API_BASE + encodeURIComponent(safeModel) + ':generateContent';

    const controller = new AbortController();
    const timer = setTimeout(function () { controller.abort(); }, REQUEST_TIMEOUT_MS);

    let response;
    try {
      response = await fetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-goog-api-key': apiKey.trim()
        },
        body: JSON.stringify(bodyObj),
        signal: controller.signal
      });
    } catch (err) {
      clearTimeout(timer);
      if (err && err.name === 'AbortError') {
        throw new Error('หมดเวลารอการตอบกลับจาก AI (Timeout) กรุณาลองอีกครั้งหรือลดขนาดไฟล์แนบ');
      }
      throw new Error('เชื่อมต่ออินเทอร์เน็ตหรือ Gemini API ไม่สำเร็จ กรุณาตรวจสอบเครือข่าย');
    }
    clearTimeout(timer);

    let data = null;
    try {
      data = await response.json();
    } catch (_e) {
      data = null;
    }

    if (!response.ok) {
      const apiMsg = (data && data.error && data.error.message) ? data.error.message : ('HTTP ' + response.status);
      if (response.status === 401 || response.status === 403) {
        throw new Error('API Key ไม่ถูกต้องหรือไม่มีสิทธิ์ใช้งานโมเดล ' + safeModel + ' (' + apiMsg + ')');
      }
      if (response.status === 429) {
        throw new Error('เกินโควตาการใช้งานชั่วคราว (Rate Limit) กรุณารอสักครู่แล้วลองใหม่');
      }
      throw new Error('เรียก Gemini API ไม่สำเร็จ: ' + apiMsg);
    }

    const candidate = data && data.candidates && data.candidates[0];
    if (!candidate) {
      throw new Error('AI ไม่ส่งผลลัพธ์กลับมา (อาจถูกบล็อกด้วยตัวกรองความปลอดภัย) กรุณาลองปรับถ้อยคำ');
    }
    if (candidate.finishReason === 'MAX_TOKENS') {
      const partialText = extractTextFromCandidate(candidate);
      if (!partialText) {
        throw new Error('ผลลัพธ์ยาวเกินขีดจำกัด (MAX_TOKENS) กรุณาลองสรุปข้อมูลหรือกดวิเคราะห์ใหม่');
      }
      return { text: partialText, truncated: true };
    }
    return { text: extractTextFromCandidate(candidate), truncated: false };
  }

  function extractTextFromCandidate(candidate) {
    const parts = (candidate && candidate.content && candidate.content.parts) || [];
    return parts.map(function (p) { return p.text || ''; }).join('').trim();
  }

  function parseFormulationJson(text) {
    let cleaned = String(text || '').trim();
    if (cleaned.startsWith('```')) {
      cleaned = cleaned.replace(/^```(?:json)?\s*/i, '').replace(/\s*```$/, '').trim();
    }
    const start = cleaned.indexOf('{');
    const end = cleaned.lastIndexOf('}');
    if (start >= 0 && end > start) {
      cleaned = cleaned.slice(start, end + 1);
    }
    try {
      const parsed = JSON.parse(cleaned);
      return MindFormData.normalizeFormulation(parsed);
    } catch (_e) {
      throw new Error('ไม่สามารถแปลงผลลัพธ์ JSON จาก AI ได้ครบถ้วน (ข้อมูลอาจถูกตัดกลางคัน) กรุณากดวิเคราะห์ใหม่อีกครั้ง');
    }
  }

  function buildMultimodalParts(promptText, attachments) {
    const parts = [{ text: promptText }];
    (attachments || []).forEach(function (att) {
      if (att.kind === 'text' && att.textContent) {
        parts.push({
          text: '\n--- เนื้อหาไฟล์แนบ: ' + att.name + (att.truncated ? ' (ตัดเหลือ 60,000 ตัวอักษรแรก)' : '') + ' ---\n' + att.textContent
        });
      } else if (att.base64 && att.mimeType) {
        parts.push({
          inlineData: {
            mimeType: att.mimeType,
            data: att.base64
          }
        });
      }
    });
    return parts;
  }

  async function generateFormulation(apiKey, modelName, input, attachments) {
    const fileNames = (attachments || []).map(function (a) { return a.name; });
    const hasAudio = (attachments || []).some(function (a) { return a.kind === 'audio'; });
    const promptText = MindFormData.buildInitialPrompt(input, fileNames, hasAudio);
    const result = await callGemini(apiKey, modelName, {
      systemInstruction: { parts: [{ text: MindFormData.CLINICAL_SYSTEM_INSTRUCTION }] },
      contents: [{ role: 'user', parts: buildMultimodalParts(promptText, attachments) }],
      generationConfig: {
        temperature: 0.35,
        maxOutputTokens: 8192,
        responseMimeType: 'application/json',
        responseSchema: MindFormData.buildFormulationResponseSchema()
      }
    });
    if (result.truncated) {
      throw new Error('ผลลัพธ์จาก AI ยาวเกินขีดจำกัดและถูกตัดกลางคัน กรุณากดวิเคราะห์ใหม่อีกครั้งหรือลองใช้โมเดล gemini-2.5-pro');
    }
    return parseFormulationJson(result.text);
  }

  async function refineFormulation(apiKey, modelName, caseRecord, newFollowUp) {
    const promptText = MindFormData.buildRefinementPrompt(caseRecord, newFollowUp);
    const result = await callGemini(apiKey, modelName, {
      systemInstruction: { parts: [{ text: MindFormData.CLINICAL_SYSTEM_INSTRUCTION }] },
      contents: [{ role: 'user', parts: [{ text: promptText }] }],
      generationConfig: {
        temperature: 0.35,
        maxOutputTokens: 8192,
        responseMimeType: 'application/json',
        responseSchema: MindFormData.buildFormulationResponseSchema()
      }
    });
    if (result.truncated) {
      throw new Error('ผลลัพธ์การปรับสมมติฐานถูกตัดกลางคัน กรุณาลองอีกครั้ง');
    }
    return parseFormulationJson(result.text);
  }

  async function askCaseConsultation(apiKey, modelName, caseRecord, history, userQuestion) {
    const contextText = MindFormData.buildConsultationContext(caseRecord);
    const contents = [
      { role: 'user', parts: [{ text: contextText }] },
      { role: 'model', parts: [{ text: 'รับทราบข้อมูลเคสแล้ว พร้อมช่วยทบทวนสมมติฐาน วางแผนการรักษา และแลกเปลี่ยนมุมมองตามหลัก Case Formulation & Psychodynamic Conceptualization ครับ' }] }
    ];
    (history || []).slice(-12).forEach(function (msg) {
      contents.push({
        role: msg.role === 'assistant' ? 'model' : 'user',
        parts: [{ text: msg.text }]
      });
    });
    contents.push({ role: 'user', parts: [{ text: userQuestion }] });

    const result = await callGemini(apiKey, modelName, {
      systemInstruction: { parts: [{ text: MindFormData.CLINICAL_SYSTEM_INSTRUCTION }] },
      contents: contents,
      generationConfig: {
        temperature: 0.45,
        maxOutputTokens: 4096
      }
    });
    return result.truncated
      ? result.text + '\n\n(หมายเหตุ: คำตอบอาจถูกตัดบางส่วนเนื่องจากความยาวเกินขีดจำกัด)'
      : result.text;
  }

  global.MindFormAI = {
    MAX_TEXT_CHARS: MAX_TEXT_CHARS,
    processUploadedFile: processUploadedFile,
    blobToAudioAttachment: blobToAudioAttachment,
    generateFormulation: generateFormulation,
    refineFormulation: refineFormulation,
    askCaseConsultation: askCaseConsultation
  };
})(window);
