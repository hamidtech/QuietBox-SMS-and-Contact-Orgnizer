package com.example.data.local

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned authenticated format: magic | salt(16) | nonce(12) | AES-GCM ciphertext/tag.
 * PBKDF2-HMAC-SHA1 is used for compatibility with Android API 24; HMAC-SHA1 is not
 * a collision-based signature. The fixed high iteration count is part of format v1.
 */
internal object BackupCipher {
    private val magic = "QBENC1\n".toByteArray(Charsets.US_ASCII)
    private const val ITERATIONS = 1_300_000
    private const val SALT = 16
    private const val NONCE = 12

    fun encrypted(bytes: ByteArray): Boolean = bytes.size >= magic.size &&
        magic.indices.all { bytes[it] == magic[it] }

    private fun key(password: CharArray, salt: ByteArray): ByteArray {
        require(password.isNotEmpty()) { "Enter the backup password." }
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
    }

    private fun crypt(mode: Int, bytes: ByteArray, password: CharArray, salt: ByteArray,
        nonce: ByteArray, header: ByteArray): ByteArray {
        val raw = key(password, salt)
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").run {
                init(mode, SecretKeySpec(raw, "AES"), GCMParameterSpec(128, nonce))
                updateAAD(header)
                doFinal(bytes)
            }
        } finally { raw.fill(0) }
    }

    fun seal(plain: ByteArray, password: CharArray): ByteArray {
        require(password.size >= 8) { "Use at least eight characters for the backup password." }
        val random = SecureRandom()
        val salt = ByteArray(SALT).also(random::nextBytes)
        val nonce = ByteArray(NONCE).also(random::nextBytes)
        val header = magic + salt + nonce
        return header + crypt(Cipher.ENCRYPT_MODE, plain, password, salt, nonce, header)
    }

    fun open(bytes: ByteArray, password: CharArray): ByteArray {
        val offset = magic.size + SALT + NONCE
        require(encrypted(bytes) && bytes.size >= offset + 16) { "Invalid encrypted backup." }
        return try {
            crypt(Cipher.DECRYPT_MODE, bytes.copyOfRange(offset, bytes.size), password,
                bytes.copyOfRange(magic.size, magic.size + SALT),
                bytes.copyOfRange(magic.size + SALT, offset), bytes.copyOfRange(0, offset))
        } catch (_: java.security.GeneralSecurityException) {
            throw IllegalArgumentException("Incorrect password or damaged backup.")
        }
    }
}
