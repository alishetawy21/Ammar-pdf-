package com.example.core

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic PIN and Recovery Key manager using salted PBKDF2WithHmacSHA256.
 * Plaintext PINs are never persisted.
 */
object PinSecurityManager {
  private const val ALGORITHM = "PBKDF2WithHmacSHA256"
  private const val ITERATIONS = 100_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16

  data class HashedSecret(val hashBase64: String, val saltBase64: String)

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
