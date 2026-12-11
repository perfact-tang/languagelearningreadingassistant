package com.vibecodingjapan.llrassistant.data.security

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts user-provided Gemini API keys using AES-256-GCM
 * with a per-user key derived via PBKDF2-HMAC-SHA256 and a random 96-bit IV per write.
 *
 * Stored ciphertext format: "v1:<base64url-iv>:<base64url-ciphertext-and-tag>"
 */
object ApiKeyCipher {

    private const val FORMAT_VERSION = "v1"
    private const val APP_PEPPER = "com.vibecodingjapan.llrassistant#gemini-key-vault-2026"
    private const val SALT_PREFIX = "llr_gemini_salt_v1:"
    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    private val secureRandom = SecureRandom()

    fun encrypt(plainApiKey: String, uid: String): String {
        val cleanKey = plainApiKey.trim()
        require(cleanKey.isNotEmpty()) { "API Key 不能为空" }
        require(uid.isNotBlank()) { "用户 UID 不能为空" }

        val secretKey = deriveAesKey(uid)
        val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val cipherBytes = cipher.doFinal(cleanKey.toByteArray(StandardCharsets.UTF_8))

        val encoder = Base64.getUrlEncoder().withoutPadding()
        return "$FORMAT_VERSION:${encoder.encodeToString(iv)}:${encoder.encodeToString(cipherBytes)}"
    }

    fun decrypt(encryptedPayload: String, uid: String): String? {
        if (encryptedPayload.isBlank() || uid.isBlank()) return null
        return runCatching {
            val parts = encryptedPayload.split(":")
            if (parts.size != 3 || parts[0] != FORMAT_VERSION) return null

            val decoder = Base64.getUrlDecoder()
            val iv = decoder.decode(parts[1])
            val cipherBytes = decoder.decode(parts[2])
            if (iv.size != GCM_IV_LENGTH_BYTES || cipherBytes.isEmpty()) return null

            val secretKey = deriveAesKey(uid)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val plainBytes = cipher.doFinal(cipherBytes)
            String(plainBytes, StandardCharsets.UTF_8)
        }.getOrNull()
    }

    fun maskApiKey(plainApiKey: String): String {
        val clean = plainApiKey.trim()
        return when {
            clean.isEmpty() -> ""
            clean.length <= 8 -> "${clean.take(2)}••••${clean.takeLast(2)}"
            else -> "${clean.take(6)}••••••${clean.takeLast(4)}"
        }
    }

    private fun deriveAesKey(uid: String): SecretKeySpec {
        val passwordChars = "$uid:$APP_PEPPER".toCharArray()
        val saltBytes = MessageDigest.getInstance("SHA-256")
            .digest("$SALT_PREFIX$uid".toByteArray(StandardCharsets.UTF_8))

        val spec = PBEKeySpec(passwordChars, saltBytes, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }
}
