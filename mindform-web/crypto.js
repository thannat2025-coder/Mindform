/* MindForm Web — Real Client-Side Encryption (Web Crypto API) & Thai PII Scrubber
 * Uses PBKDF2-SHA256 (210,000 iterations) + AES-256-GCM (random 16B salt + 12B IV).
 * Zero plaintext patient records are persisted to localStorage.
 */
(function (global) {
  'use strict';

  const PBKDF2_ITERATIONS = 210000;
  const BACKUP_MAGIC = 'MFENC1:';
  const MAX_FAILED_ATTEMPTS = 5;
  const LOCKOUT_DURATION_MS = 60 * 1000; // 60s lockout after 5 failures

  const META_KEY = 'mindform_web_vault_meta_v1';
  const VAULT_KEY = 'mindform_web_vault_cipher_v1';

  const textEncoder = new TextEncoder();
  const textDecoder = new TextDecoder();

  function escapeHtml(value) {
    return String(value === undefined || value === null ? '' : value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function isCryptoAvailable() {
    return !!(global.crypto && global.crypto.subtle && global.crypto.getRandomValues);
  }

  function bytesToBase64(bytes) {
    let bin = '';
    for (let i = 0; i < bytes.length; i++) {
      bin += String.fromCharCode(bytes[i]);
    }
    return btoa(bin);
  }

  function base64ToBytes(b64) {
    const bin = atob(b64);
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) {
      bytes[i] = bin.charCodeAt(i);
    }
    return bytes;
  }

  async function deriveAesKey(passphrase, saltBytes) {
    const rawKey = await crypto.subtle.importKey(
      'raw',
      textEncoder.encode(passphrase),
      { name: 'PBKDF2' },
      false,
      ['deriveKey']
    );
    return crypto.subtle.deriveKey(
      {
        name: 'PBKDF2',
        salt: saltBytes,
        iterations: PBKDF2_ITERATIONS,
        hash: 'SHA-256'
      },
      rawKey,
      { name: 'AES-GCM', length: 256 },
      false,
      ['encrypt', 'decrypt']
    );
  }

  async function encryptString(plaintext, passphrase) {
    if (!isCryptoAvailable()) {
      throw new Error('เบราว์เซอร์ไม่รองรับ Web Crypto API ในโหมดนี้ กรุณาเปิดผ่าน localhost หรือ https');
    }
    const salt = crypto.getRandomValues(new Uint8Array(16));
    const iv = crypto.getRandomValues(new Uint8Array(12));
    const key = await deriveAesKey(passphrase, salt);
    const cipherBuf = await crypto.subtle.encrypt(
      { name: 'AES-GCM', iv: iv },
      key,
      textEncoder.encode(plaintext)
    );
    return BACKUP_MAGIC + JSON.stringify({
      v: 1,
      alg: 'AES-256-GCM',
      kdf: 'PBKDF2-SHA256',
      iter: PBKDF2_ITERATIONS,
      salt: bytesToBase64(salt),
      iv: bytesToBase64(iv),
      ct: bytesToBase64(new Uint8Array(cipherBuf))
    });
  }

  async function decryptString(encoded, passphrase) {
    if (!isCryptoAvailable()) {
      throw new Error('เบราว์เซอร์ไม่รองรับ Web Crypto API ในโหมดนี้ กรุณาเปิดผ่าน localhost หรือ https');
    }
    if (!encoded || !encoded.startsWith(BACKUP_MAGIC)) {
      throw new Error('รูปแบบข้อมูลเข้ารหัสไม่ถูกต้อง');
    }
    const envelope = JSON.parse(encoded.slice(BACKUP_MAGIC.length));
    const salt = base64ToBytes(envelope.salt);
    const iv = base64ToBytes(envelope.iv);
    const ct = base64ToBytes(envelope.ct);
    const key = await deriveAesKey(passphrase, salt);
    const plainBuf = await crypto.subtle.decrypt(
      { name: 'AES-GCM', iv: iv },
      key,
      ct
    );
    return textDecoder.decode(plainBuf);
  }

  async function hashPin(pin, saltBytes) {
    const rawKey = await crypto.subtle.importKey(
      'raw',
      textEncoder.encode(pin),
      { name: 'PBKDF2' },
      false,
      ['deriveBits']
    );
    const bits = await crypto.subtle.deriveBits(
      {
        name: 'PBKDF2',
        salt: saltBytes,
        iterations: PBKDF2_ITERATIONS,
        hash: 'SHA-256'
      },
      rawKey,
      256
    );
    return bytesToBase64(new Uint8Array(bits));
  }

  function constantTimeEqual(a, b) {
    if (typeof a !== 'string' || typeof b !== 'string' || a.length !== b.length) return false;
    let diff = 0;
    for (let i = 0; i < a.length; i++) {
      diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
    }
    return diff === 0;
  }

  function loadMeta() {
    try {
      const raw = localStorage.getItem(META_KEY);
      if (!raw) return null;
      return JSON.parse(raw);
    } catch (_e) {
      return null;
    }
  }

  function saveMeta(meta) {
    localStorage.setItem(META_KEY, JSON.stringify(meta));
  }

  function hasPinSetup() {
    const meta = loadMeta();
    return !!(meta && meta.pinHash && meta.pinSalt);
  }

  function getRemainingLockoutSeconds() {
    const meta = loadMeta();
    if (!meta || !meta.lockoutUntil) return 0;
    const rem = Math.ceil((meta.lockoutUntil - Date.now()) / 1000);
    return rem > 0 ? rem : 0;
  }

  function getAutoLockMinutes() {
    const meta = loadMeta();
    if (!meta || typeof meta.autoLockMinutes !== 'number') return 5;
    return meta.autoLockMinutes;
  }

  function setAutoLockMinutes(minutes) {
    const meta = loadMeta() || {};
    meta.autoLockMinutes = minutes;
    saveMeta(meta);
  }

  function getVaultSettings() {
    const meta = loadMeta() || {};
    return {
      autoLockMinutes: typeof meta.autoLockMinutes === 'number' ? meta.autoLockMinutes : 5,
      modelName: meta.modelName || 'gemini-2.5-flash',
      persistApiKeyEncrypted: meta.persistApiKeyEncrypted !== false
    };
  }

  function updateVaultSettings(partial) {
    const meta = loadMeta() || {};
    Object.assign(meta, partial);
    saveMeta(meta);
  }

  async function setupPin(pin) {
    if (!/^\d{6,12}$/.test(pin)) {
      throw new Error('กรุณาตั้งรหัส PIN เป็นตัวเลข 6–12 หลัก');
    }
    const salt = crypto.getRandomValues(new Uint8Array(16));
    const pinHash = await hashPin(pin, salt);
    const meta = {
      pinSalt: bytesToBase64(salt),
      pinHash: pinHash,
      failedAttempts: 0,
      lockoutUntil: 0,
      autoLockMinutes: 5,
      modelName: 'gemini-2.5-flash',
      persistApiKeyEncrypted: true
    };
    saveMeta(meta);
    const emptyVault = { cases: [], apiKey: '' };
    await saveVaultData(emptyVault, pin);
    return emptyVault;
  }

  async function verifyPinAndUnlock(pin) {
    const meta = loadMeta();
    if (!meta) throw new Error('ยังไม่ได้ตั้งค่า PIN');
    const lockoutSec = getRemainingLockoutSeconds();
    if (lockoutSec > 0) {
      throw new Error('ล็อกชั่วคราว กรุณารอ ' + lockoutSec + ' วินาที');
    }
    const salt = base64ToBytes(meta.pinSalt);
    const candidate = await hashPin(pin, salt);
    if (!constantTimeEqual(candidate, meta.pinHash)) {
      meta.failedAttempts = (meta.failedAttempts || 0) + 1;
      if (meta.failedAttempts >= MAX_FAILED_ATTEMPTS) {
        meta.lockoutUntil = Date.now() + LOCKOUT_DURATION_MS;
        meta.failedAttempts = 0;
        saveMeta(meta);
        throw new Error('ใส่รหัสผิดเกิน 5 ครั้ง ล็อกระบบ 60 วินาที');
      }
      saveMeta(meta);
      throw new Error('รหัส PIN ไม่ถูกต้อง (เหลือโอกาส ' + (MAX_FAILED_ATTEMPTS - meta.failedAttempts) + ' ครั้ง)');
    }
    meta.failedAttempts = 0;
    meta.lockoutUntil = 0;
    saveMeta(meta);
    return loadVaultData(pin);
  }

  async function saveVaultData(vaultObj, pin) {
    const json = JSON.stringify(vaultObj);
    const cipher = await encryptString(json, pin);
    localStorage.setItem(VAULT_KEY, cipher);
  }

  async function loadVaultData(pin) {
    const cipher = localStorage.getItem(VAULT_KEY);
    if (!cipher) return { cases: [], apiKey: '' };
    const json = await decryptString(cipher, pin);
    const parsed = JSON.parse(json);
    return {
      cases: Array.isArray(parsed.cases) ? parsed.cases : [],
      apiKey: typeof parsed.apiKey === 'string' ? parsed.apiKey : ''
    };
  }

  async function changePin(oldPin, newPin, currentVault) {
    if (!/^\d{6,12}$/.test(newPin)) {
      throw new Error('PIN ใหม่ต้องเป็นตัวเลข 6–12 หลัก');
    }
    const meta = loadMeta();
    if (!meta) throw new Error('ยังไม่ได้ตั้งค่า PIN');
    const oldSalt = base64ToBytes(meta.pinSalt);
    const oldCandidate = await hashPin(oldPin, oldSalt);
    if (!constantTimeEqual(oldCandidate, meta.pinHash)) {
      throw new Error('รหัส PIN เดิมไม่ถูกต้อง');
    }
    const newSalt = crypto.getRandomValues(new Uint8Array(16));
    const newHash = await hashPin(newPin, newSalt);
    await saveVaultData(currentVault, newPin);
    meta.pinSalt = bytesToBase64(newSalt);
    meta.pinHash = newHash;
    meta.failedAttempts = 0;
    meta.lockoutUntil = 0;
    saveMeta(meta);
  }

  function wipeVault() {
    localStorage.removeItem(VAULT_KEY);
    localStorage.removeItem(META_KEY);
  }

  // Thai PII De-identifier / Scrubber
  const PII_RULES = [
    {
      label: 'เลขบัตรประชาชน (13 หลัก)',
      regex: /(?<!\d)\d{1}-?\d{4}-?\d{5}-?\d{2}-?\d{1}(?!\d)/g,
      replacement: '[REDACTED_ID]'
    },
    {
      label: 'หมายเลข HN',
      regex: /(?<![A-Za-z0-9])HN\s*[:#-]?\s*[A-Za-z0-9\/-]{4,14}(?![A-Za-z0-9])/gi,
      replacement: '[REDACTED_HN]'
    },
    {
      label: 'เบอร์โทรศัพท์ไทย',
      regex: /(?<!\d)0[689]\d{1}-?\d{3}-?\d{4}(?!\d)|(?<!\d)0[2-57]\d{1}-?\d{3}-?\d{3,4}(?!\d)/g,
      replacement: '[REDACTED_PHONE]'
    },
    {
      label: 'อีเมล',
      regex: /[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}/g,
      replacement: '[REDACTED_EMAIL]'
    },
    {
      label: 'คำนำหน้าชื่อ-นามสกุลไทย',
      regex: /(?:ด\.ช\.|ด\.ญ\.|เด็กชาย|เด็กหญิง|นาย|นางสาว|น\.ส\.|นาง)\s*[ก-๙]{2,20}(?:\s+[ก-๙]{2,25})?/g,
      replacement: '[REDACTED_NAME]'
    }
  ];

  function scanPii(text) {
    const src = String(text || '');
    const findings = [];
    PII_RULES.forEach(function (rule) {
      const matches = src.match(rule.regex);
      if (matches && matches.length) {
        findings.push({ label: rule.label, count: matches.length, samples: matches.slice(0, 3) });
      }
    });
    return findings;
  }

  function scrubPii(text) {
    let out = String(text || '');
    let totalReplaced = 0;
    PII_RULES.forEach(function (rule) {
      out = out.replace(rule.regex, function () {
        totalReplaced++;
        return rule.replacement;
      });
    });
    return { text: out, count: totalReplaced };
  }

  global.MindFormCrypto = {
    escapeHtml: escapeHtml,
    isCryptoAvailable: isCryptoAvailable,
    encryptString: encryptString,
    decryptString: decryptString,
    hasPinSetup: hasPinSetup,
    getRemainingLockoutSeconds: getRemainingLockoutSeconds,
    getAutoLockMinutes: getAutoLockMinutes,
    setAutoLockMinutes: setAutoLockMinutes,
    getVaultSettings: getVaultSettings,
    updateVaultSettings: updateVaultSettings,
    setupPin: setupPin,
    verifyPinAndUnlock: verifyPinAndUnlock,
    saveVaultData: saveVaultData,
    loadVaultData: loadVaultData,
    changePin: changePin,
    wipeVault: wipeVault,
    scanPii: scanPii,
    scrubPii: scrubPii
  };
})(window);
