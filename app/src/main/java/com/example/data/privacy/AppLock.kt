package com.example.data.privacy

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal object AppLock {
    val timeouts = listOf(0, 30, 60, 300, 900, 1800, 3600)
    private const val STORE = "quietbox_app_lock"
    private const val PIN = "pin_verifier"
    private const val RECOVERY = "recovery_verifier"
    private const val PEPPER = "quietbox_pin_pepper"
    private const val BIOMETRICS = "biometrics"
    private const val BIO_KEY = "quietbox_lock_biometric"
    private val random = SecureRandom()
    private val credentials = Mutex()
    private val _unlocked = MutableStateFlow(false)
    val unlocked = _unlocked.asStateFlow()
    private var backgroundAt: Long? = null

    fun preferences(context: Context) = context.applicationContext.getSharedPreferences(STORE, Context.MODE_PRIVATE)
    fun enabled(context: Context) = preferences(context).getBoolean("enabled", false)
    fun hasPin(context: Context) = preferences(context).contains(PIN)
    fun biometricEnabled(context: Context) = preferences(context).getBoolean(BIOMETRICS, false)
    fun timeout(context: Context) = preferences(context).getInt("timeout_seconds", 60).takeIf { it in timeouts } ?: 60

    fun setTimeout(context: Context, seconds: Int) {
        require(seconds in timeouts)
        preferences(context).edit().putInt("timeout_seconds", seconds).apply()
    }

    fun background(context: Context) {
        backgroundAt = SystemClock.elapsedRealtime()
        if (timeout(context) == 0) lock()
    }

    fun foreground(context: Context) {
        val start = backgroundAt
        backgroundAt = null
        if (start != null && SystemClock.elapsedRealtime() - start >= timeout(context) * 1000L) lock()
    }

    fun unlock() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
    }

    fun setEnabled(context: Context, enabled: Boolean): Boolean {
        val saved = preferences(context).edit().putBoolean("enabled", enabled).commit()
        if (saved && !enabled) lock()
        return saved
    }

    private fun store() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    private fun pepper(create: Boolean): SecretKey {
        val keys = store()
        (keys.getKey(PEPPER, null) as? SecretKey)?.let { return it }
        check(create) { "Authentication key unavailable" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(PEPPER, KeyProperties.PURPOSE_SIGN).build())
            generateKey()
        }
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun derive(secret: String, salt: ByteArray, create: Boolean): ByteArray {
        // A non-exportable device key prevents offline guesses against copied preferences.
        val mac = Mac.getInstance("HmacSHA256").apply { init(pepper(create)) }
        val input = mac.doFinal(secret.toByteArray(Charsets.UTF_8))
        val chars = encode(input).toCharArray()
        input.fill(0)
        val spec = PBEKeySpec(chars, salt, 210_000, 256)
        chars.fill('\u0000')
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun verifier(secret: String): String {
        val salt = ByteArray(16).also(random::nextBytes)
        return "${encode(salt)}.${encode(derive(secret, salt, create = true))}"
    }

    // Enrollment and PIN changes rotate the recovery code in the same preferences transaction.
    suspend fun setPin(context: Context, pin: String): String = withContext(Dispatchers.IO) {
        require(pin.length == 6 && pin.all { it in '0'..'9' })
        credentials.withLock {
            val recovery = ByteArray(16).also(random::nextBytes).joinToString("") { "%02X".format(it) }
            check(preferences(context).edit().putString(PIN, verifier(pin))
                .putString(RECOVERY, verifier(recovery))
                .remove("failures").remove("retry_at").commit()) { "Could not save App Lock" }
            recovery.chunked(4).joinToString("-")
        }
    }

    enum class Result { VERIFIED, INCORRECT, WAIT, UNAVAILABLE }

    suspend fun verify(context: Context, input: String, recovery: Boolean = false): Result =
        withContext(Dispatchers.IO) {
            credentials.withLock {
                val prefs = preferences(context)
                val now = System.currentTimeMillis()
                if (prefs.getLong("retry_at", 0) > now) return@withLock Result.WAIT
                val parts = prefs.getString(if (recovery) RECOVERY else PIN, null)?.split('.', limit = 2)
                if (parts?.size != 2) return@withLock Result.UNAVAILABLE
                val matches = runCatching {
                    val value = if (recovery) input.filterNot { it == '-' || it.isWhitespace() }.uppercase() else input
                    MessageDigest.isEqual(
                        Base64.decode(parts[1], Base64.NO_WRAP),
                        derive(value, Base64.decode(parts[0], Base64.NO_WRAP), create = false)
                    )
                }.getOrElse { return@withLock Result.UNAVAILABLE }
                if (matches) {
                    prefs.edit().remove("failures").remove("retry_at").commit()
                    Result.VERIFIED
                } else {
                    val failures = (prefs.getInt("failures", 0) + 1).coerceAtMost(10)
                    val pause = if (failures < 5) 0L else (30_000L shl (failures - 5)).coerceAtMost(15 * 60_000L)
                    prefs.edit().putInt("failures", failures).putLong("retry_at", now + pause).commit()
                    if (pause == 0L) Result.INCORRECT else Result.WAIT
                }
            }
        }

    // Only a strong enrolled biometric can authorize this cipher. Enrollment changes invalidate the key.
    fun biometricCipher(enroll: Boolean): Cipher {
        val keys = store()
        val key = if (enroll) {
            KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(BIO_KEY, KeyProperties.PURPOSE_ENCRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setUserAuthenticationRequired(true)
                    .setInvalidatedByBiometricEnrollment(true)
                    .apply {
                        if (Build.VERSION.SDK_INT >= 30) setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                    }
                    .build())
                generateKey()
            }
        } else {
            checkNotNull(keys.getKey(BIO_KEY, null) as? SecretKey)
        }
        return Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
    }

    fun disableBiometric(context: Context) {
        preferences(context).edit().remove(BIOMETRICS).apply()
        runCatching { store().deleteEntry(BIO_KEY) }
    }

    fun finishBiometric(context: Context, cipher: Cipher, enroll: Boolean): Boolean = runCatching {
        cipher.doFinal(byteArrayOf(1))
        if (enroll) preferences(context).edit().putBoolean(BIOMETRICS, true).commit() else true
    }.getOrDefault(false)

    fun removeBiometric(context: Context) {
        check(preferences(context).edit().remove(BIOMETRICS).commit())
        runCatching { store().deleteEntry(BIO_KEY) }
    }
}
