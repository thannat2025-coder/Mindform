package com.example.security

import android.content.Context
import android.os.Build
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Manages the clinician vault passcode (salted PBKDF2) and privacy preferences.
 * Falls back safely to PBKDF2WithHmacSHA1 on API 24–25 where SHA-256 PBKDF2 is unavailable.
 * Raw PINs are never persisted on disk.
 */
class VaultAuthManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureRandom = SecureRandom()

    fun isPinConfigured(): Boolean {
        return !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrBlank()
    }

    fun setPin(pin: String) {
        require(pin.length == PIN_LENGTH && pin.all { it.isDigit() }) {
            "รหัสผ่านต้องเป็นตัวเลข $PIN_LENGTH หลัก"
        }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val (algo, hash) = computePbkdf2Compat(pin.toCharArray(), salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .putString(KEY_PIN_ALGO, algo)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .commit()
    }

    fun verifyPin(pin: String): PinVerifyResult {
        val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val now = System.currentTimeMillis()
        if (now < lockoutUntil) {
            val remainingSec = ((lockoutUntil - now + 999L) / 1000L).coerceAtLeast(1L)
            return PinVerifyResult.LockedOut(remainingSec)
        }
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return PinVerifyResult.NotConfigured
        val expectedHashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return PinVerifyResult.NotConfigured
        val algo = prefs.getString(KEY_PIN_ALGO, ALGO_SHA256) ?: ALGO_SHA256
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(expectedHashB64, Base64.NO_WRAP)
        val actualHash = runCatching { pbkdf2(pin.toCharArray(), salt, algo) }
            .getOrElse { pbkdf2(pin.toCharArray(), salt, ALGO_SHA1) }

        return if (MessageDigest.isEqual(expectedHash, actualHash)) {
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .commit()
            PinVerifyResult.Success
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                val until = now + LOCKOUT_DURATION_MS
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL, until)
                    .commit()
                PinVerifyResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
            } else {
                prefs.edit().putInt(KEY_FAILED_ATTEMPTS, attempts).commit()
                PinVerifyResult.Invalid(MAX_FAILED_ATTEMPTS - attempts)
            }
        }
    }

    fun getRemainingLockoutSeconds(): Long {
        val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        val now = System.currentTimeMillis()
        return if (now < lockoutUntil) ((lockoutUntil - now + 999L) / 1000L).coerceAtLeast(1L) else 0L
    }

    fun getAutoLockTimeoutMinutes(): Int = prefs.getInt(KEY_AUTO_LOCK_MINUTES, 2)

    fun setAutoLockTimeoutMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_AUTO_LOCK_MINUTES, minutes).apply()
    }

    fun isAutoScrubEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_SCRUB, true)

    fun setAutoScrubEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SCRUB, enabled).apply()
    }

    fun isScreenProtectionEnabled(): Boolean = prefs.getBoolean(KEY_SCREEN_PROTECTION, true)

    fun setScreenProtectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCREEN_PROTECTION, enabled).apply()
    }

    fun clearAll() {
        prefs.edit().clear().commit()
    }

    private fun computePbkdf2Compat(password: CharArray, salt: ByteArray): Pair<String, ByteArray> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                ALGO_SHA256 to pbkdf2(password, salt, ALGO_SHA256)
            } catch (_: Exception) {
                ALGO_SHA1 to pbkdf2(password, salt, ALGO_SHA1)
            }
        } else {
            ALGO_SHA1 to pbkdf2(password, salt, ALGO_SHA1)
        }
    }

    private fun pbkdf2(password: CharArray, salt: ByteArray, algorithm: String): ByteArray {
        val factory = SecretKeyFactory.getInstance(algorithm)
        val spec = PBEKeySpec(password, salt, ITERATIONS, HASH_BITS)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    sealed interface PinVerifyResult {
        data object Success : PinVerifyResult
        data object NotConfigured : PinVerifyResult
        data class Invalid(val remainingAttempts: Int) : PinVerifyResult
        data class LockedOut(val remainingSeconds: Long) : PinVerifyResult
    }

    companion object {
        const val PIN_LENGTH = 6
        private const val PREFS_NAME = "mindform_vault_security"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_ALGO = "pin_algo"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"
        private const val KEY_AUTO_LOCK_MINUTES = "auto_lock_minutes"
        private const val KEY_AUTO_SCRUB = "auto_scrub_pii"
        private const val KEY_SCREEN_PROTECTION = "screen_protection"
        private const val ALGO_SHA256 = "PBKDF2WithHmacSHA256"
        private const val ALGO_SHA1 = "PBKDF2WithHmacSHA1"
        private const val SALT_BYTES = 16
        private const val ITERATIONS = 100_000
        private const val HASH_BITS = 256
        private const val MAX_FAILED_ATTEMPTS = 5
        private const val LOCKOUT_DURATION_MS = 30_000L
    }
}
