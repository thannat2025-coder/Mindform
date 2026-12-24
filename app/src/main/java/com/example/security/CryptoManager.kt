package com.example.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Provides AES-256-GCM encryption backed by the Android Keystore for at-rest storage,
 * passphrase-based AES-256-GCM for portable encrypted backup export (.mfenc),
 * and regex-based de-identification helpers to remove accidental PII before AI analysis.
 */
object CryptoManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "mindform_vault_aes256_master_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val SALT_LENGTH_BYTES = 16
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256
    private const val PAYLOAD_PREFIX = "v1:"
    private const val BACKUP_PREFIX_SHA256 = "MFENC1:"
    private const val BACKUP_PREFIX_SHA1 = "MFENC1S:"

    private val secureRandom = SecureRandom()

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingEntry = runCatching {
            keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        }.getOrNull()
        if (existingEntry != null) {
            return existingEntry.secretKey
        }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_LENGTH_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + cipherBytes.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
        return PAYLOAD_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(encryptedPayload: String): String {
        val encoded = encryptedPayload.removePrefix(PAYLOAD_PREFIX)
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > GCM_IV_LENGTH_BYTES) { "Invalid encrypted payload length" }
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val cipherBytes = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), spec)
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }

    fun encryptWithPassphrase(plainText: String, passphrase: String): String {
        require(passphrase.length >= 6) { "รหัสผ่านต้องมีความยาวอย่างน้อย 6 ตัวอักษร" }
        val salt = ByteArray(SALT_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
        val (key, useSha256) = deriveKeyCompat(passphrase.toCharArray(), salt)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(salt.size + iv.size + cipherBytes.size)
        System.arraycopy(salt, 0, combined, 0, salt.size)
        System.arraycopy(iv, 0, combined, salt.size, iv.size)
        System.arraycopy(cipherBytes, 0, combined, salt.size + iv.size, cipherBytes.size)
        val prefix = if (useSha256) BACKUP_PREFIX_SHA256 else BACKUP_PREFIX_SHA1
        return prefix + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decryptWithPassphrase(encryptedBackup: String, passphrase: String): String {
        val trimmed = encryptedBackup.trim()
        val (useSha256, encoded) = when {
            trimmed.startsWith(BACKUP_PREFIX_SHA256) -> true to trimmed.removePrefix(BACKUP_PREFIX_SHA256)
            trimmed.startsWith(BACKUP_PREFIX_SHA1) -> false to trimmed.removePrefix(BACKUP_PREFIX_SHA1)
            else -> throw IllegalArgumentException("ไฟล์สำรองไม่ถูกต้องหรือไม่ใช่รูปแบบ .mfenc")
        }
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > SALT_LENGTH_BYTES + GCM_IV_LENGTH_BYTES) { "ข้อมูลในไฟล์สำรองเสียหาย" }
        val salt = combined.copyOfRange(0, SALT_LENGTH_BYTES)
        val iv = combined.copyOfRange(SALT_LENGTH_BYTES, SALT_LENGTH_BYTES + GCM_IV_LENGTH_BYTES)
        val cipherBytes = combined.copyOfRange(SALT_LENGTH_BYTES + GCM_IV_LENGTH_BYTES, combined.size)
        val key = deriveKeyWithAlgo(
            passphrase.toCharArray(),
            salt,
            if (useSha256) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1"
        )
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }

    private fun deriveKeyCompat(password: CharArray, salt: ByteArray): Pair<SecretKeySpec, Boolean> {
        val preferSha256 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        return if (preferSha256) {
            try {
                deriveKeyWithAlgo(password, salt, "PBKDF2WithHmacSHA256") to true
            } catch (_: Exception) {
                deriveKeyWithAlgo(password, salt, "PBKDF2WithHmacSHA1") to false
            }
        } else {
            deriveKeyWithAlgo(password, salt, "PBKDF2WithHmacSHA1") to false
        }
    }

    private fun deriveKeyWithAlgo(password: CharArray, salt: ByteArray, algorithm: String): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance(algorithm)
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    fun getKeystoreStatusLabel(): String {
        return try {
            getOrCreateMasterKey()
            "AES-256-GCM • Android Keystore"
        } catch (_: Exception) {
            "AES-256-GCM • ไม่พร้อมใช้งาน"
        }
    }

    fun destroyMasterKey() {
        try {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        } catch (_: Exception) {
            // Ignored during vault wipe fallback
        }
    }
}

data class PiiScanResult(
    val thaiIdCount: Int,
    val phoneCount: Int,
    val emailCount: Int,
    val hnCount: Int
) {
    val totalFindings: Int get() = thaiIdCount + phoneCount + emailCount + hnCount
    val hasFindings: Boolean get() = totalFindings > 0
}

object PiiDeidentifier {
    private val THAI_ID_REGEX = Regex("(?<!\\d)\\d[-\\s]?\\d{4}[-\\s]?\\d{5}[-\\s]?\\d{2}[-\\s]?\\d(?!\\d)")
    private val PHONE_REGEX = Regex("(?<!\\d)(?:0\\d{1,2}[-\\s]?\\d{3,4}[-\\s]?\\d{4}|\\+66[-\\s]?\\d{1,2}[-\\s]?\\d{3,4}[-\\s]?\\d{4})(?!\\d)")
    private val EMAIL_REGEX = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val HN_REGEX = Regex("(?i)(?<![A-Za-z0-9])(?:HN|H\\.N\\.)\\s*[:#]?\\s*[A-Za-z0-9/-]{4,14}")

    fun scan(text: String): PiiScanResult {
        if (text.isBlank()) return PiiScanResult(0, 0, 0, 0)
        return PiiScanResult(
            thaiIdCount = THAI_ID_REGEX.findAll(text).count(),
            phoneCount = PHONE_REGEX.findAll(text).count(),
            emailCount = EMAIL_REGEX.findAll(text).count(),
            hnCount = HN_REGEX.findAll(text).count()
        )
    }

    fun scrub(text: String): String {
        if (text.isBlank()) return text
        var result = THAI_ID_REGEX.replace(text, "[เลขบัตรประชาชนถูกปิดบัง]")
        result = PHONE_REGEX.replace(result, "[เบอร์โทรศัพท์ถูกปิดบัง]")
        result = EMAIL_REGEX.replace(result, "[อีเมลถูกปิดบัง]")
        result = HN_REGEX.replace(result, "[HN ถูกปิดบัง]")
        return result
    }
}
