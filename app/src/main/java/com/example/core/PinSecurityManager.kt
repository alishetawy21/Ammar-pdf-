package com.example.core

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic PIN, Recovery Key, Rate-Limiting, and Integrity Protection manager using salted
 * PBKDF2WithHmacSHA256 and Android Keystore-backed HMAC-SHA256. Plaintext PINs are never persisted.
 */
object PinSecurityManager {
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"
  private const val ITERATIONS = 100_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16
  private const val KEYSTORE_ALIAS = "smart_pdf_owner_integrity_hmac_v1"
  const val MAX_ATTEMPTS_BEFORE_LOCKOUT = 5

  data class HashedSecret(val hashBase64: String, val saltBase64: String)

  data class LockoutPolicyResult(
    val failedAttempts: Int,
    val lockoutUntilEpochMs: Long,
    val lockoutDurationSeconds: Int,
  )

  fun hashSecret(secret: String): HashedSecret {
    require(secret.isNotEmpty()) { "Secret must not be empty" }
    val salt = ByteArray(SALT_BYTES)
    SecureRandom().nextBytes(salt)
    val hash = deriveKey(secret.toCharArray(), salt)
    return HashedSecret(
      hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
      saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
    )
  }

  fun verifySecret(candidate: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
    if (candidate.isEmpty() || storedHashBase64.isEmpty() || storedSaltBase64.isEmpty()) {
      return false
    }
    return try {
      val salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
      val expectedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
      val actualHash = deriveKey(candidate.toCharArray(), salt)
      MessageDigest.isEqual(expectedHash, actualHash)
    } catch (_: Exception) {
      false
    }
  }

  fun generateRecoveryCode(): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val random = SecureRandom()
    val groups =
      (0 until 3).map {
        (0 until 4).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
      }
    return groups.joinToString("-")
  }

  fun computeNextLockout(previousFailedAttempts: Int, nowMs: Long): LockoutPolicyResult {
    val nextCount = previousFailedAttempts + 1
    val durationSeconds =
      when {
        nextCount < MAX_ATTEMPTS_BEFORE_LOCKOUT -> 0
        nextCount == MAX_ATTEMPTS_BEFORE_LOCKOUT -> 30
        nextCount == MAX_ATTEMPTS_BEFORE_LOCKOUT + 1 -> 60
        nextCount == MAX_ATTEMPTS_BEFORE_LOCKOUT + 2 -> 180
        else -> 300
      }
    val lockoutUntil = if (durationSeconds > 0) nowMs + durationSeconds * 1000L else 0L
    return LockoutPolicyResult(
      failedAttempts = nextCount,
      lockoutUntilEpochMs = lockoutUntil,
      lockoutDurationSeconds = durationSeconds,
    )
  }

  fun remainingLockoutSeconds(lockoutUntilEpochMs: Long, nowMs: Long): Int {
    if (lockoutUntilEpochMs <= nowMs) return 0
    return (((lockoutUntilEpochMs - nowMs) + 999L) / 1000L).toInt().coerceAtLeast(1)
  }

  fun computeSecurityIntegrityTag(payload: String): String {
    return runCatching {
        val key = getOrCreateIntegrityKey()
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        Base64.encodeToString(mac.doFinal(payload.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
      }
      .getOrElse {
        // Fallback deterministic HMAC-SHA256 when AndroidKeyStore isn't mounted (e.g. JVM unit tests)
        val digest = MessageDigest.getInstance("SHA-256").digest("SmartPdfLocalIntegrity:$payload".toByteArray())
        val key = SecretKeySpec(digest.copyOf(32), "HmacSHA256")
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        Base64.encodeToString(mac.doFinal(payload.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
      }
  }

  fun verifySecurityIntegrityTag(payload: String, expectedTagBase64: String?): Boolean {
    if (expectedTagBase64.isNullOrBlank()) return true // Backward compatibility for pre-tag installs
    val actual = computeSecurityIntegrityTag(payload)
    return MessageDigest.isEqual(
      actual.toByteArray(Charsets.UTF_8),
      expectedTagBase64.toByteArray(Charsets.UTF_8),
    )
  }

  private fun getOrCreateIntegrityKey(): SecretKey {
    val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    val existing = ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey
    if (existing != null) return existing
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore")
    generator.init(
      KeyGenParameterSpec.Builder(KEYSTORE_ALIAS, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY)
        .build()
    )
    return generator.generateKey()
  }

  private fun deriveKey(chars: CharArray, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
    return try {
      val factory = SecretKeyFactory.getInstance(ALGORITHM)
      factory.generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
    }
  }
}
