package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.PinSecurityManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.smartPdfDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "smart_pdf_prefs")

data class AppPreferencesState(
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  val language: AppLanguage = AppLanguage.EN,
  val penPresets: List<PenPreset> = defaultPenPresets(),
  val highlighterColorArgb: Long = 0x80FDE047,
  val highlighterThicknessDp: Float = 22f,
  val highlighterOpacity: Float = 0.45f,
  val eraserRadiusDp: Float = 24f,
  val stylusOnlyPalmRejection: Boolean = false,
  val ttsVoiceTag: String = "en-GB",
  val ttsSpeechRate: Float = 1.0f,
  val allowCloudAiForMedicalDocs: Boolean = false,
  val hasOwnerPin: Boolean = false,
  val isAppLocked: Boolean = false,
  val lockSettingsWithPin: Boolean = true,
  val authorizedUsers: List<AuthorizedUser> = emptyList(),
  val activeAuthorizedUserName: String? = null,
  val failedPinAttempts: Int = 0,
  val lockoutUntilEpochMs: Long = 0L,
)

data class PinAttemptResult(
  val success: Boolean,
  val matchedUser: String? = null,
  val isLockedOut: Boolean = false,
  val remainingLockoutSeconds: Int = 0,
  val attemptsRemainingBeforeLockout: Int = PinSecurityManager.MAX_ATTEMPTS_BEFORE_LOCKOUT,
)

fun defaultPenPresets(): List<PenPreset> =
  listOf(
    PenPreset(
      slotIndex = 0,
      name = "Pen 1 · Navy",
      colorArgb = 0xFF0F2942,
      thicknessDp = 3.0f,
      opacity = 1.0f,
      penStyle = PenStyle.FOUNTAIN,
    ),
    PenPreset(
      slotIndex = 1,
      name = "Pen 2 · Crimson",
      colorArgb = 0xFFDC2626,
      thicknessDp = 2.5f,
      opacity = 1.0f,
      penStyle = PenStyle.BALLPOINT,
    ),
    PenPreset(
      slotIndex = 2,
      name = "Pen 3 · Cyan",
      colorArgb = 0xFF0284C7,
      thicknessDp = 4.0f,
      opacity = 0.95f,
      penStyle = PenStyle.MARKER,
    ),
    PenPreset(
      slotIndex = 3,
      name = "Pen 4 · Emerald",
      colorArgb = 0xFF059669,
      thicknessDp = 3.5f,
      opacity = 1.0f,
      penStyle = PenStyle.CALLIGRAPHY,
    ),
  )

class AppPreferencesRepository(private val context: Context) {

  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val penListType = Types.newParameterizedType(List::class.java, PenPreset::class.java)
  private val penListAdapter = moshi.adapter<List<PenPreset>>(penListType)
  private val userListType = Types.newParameterizedType(List::class.java, AuthorizedUser::class.java)
  private val userListAdapter = moshi.adapter<List<AuthorizedUser>>(userListType)

  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val LANGUAGE = stringPreferencesKey("app_language")
    val PEN_PRESETS_JSON = stringPreferencesKey("pen_presets_json")
    val HIGHLIGHTER_COLOR = stringPreferencesKey("highlighter_color_hex")
    val HIGHLIGHTER_THICKNESS = floatPreferencesKey("highlighter_thickness")
    val HIGHLIGHTER_OPACITY = floatPreferencesKey("highlighter_opacity")
    val ERASER_RADIUS = floatPreferencesKey("eraser_radius")
    val STYLUS_ONLY_PALM_REJECTION = booleanPreferencesKey("stylus_only_palm_rejection")
    val TTS_VOICE_TAG = stringPreferencesKey("tts_voice_tag")
    val TTS_SPEECH_RATE = floatPreferencesKey("tts_speech_rate")
    val ALLOW_CLOUD_AI_MEDICAL = booleanPreferencesKey("allow_cloud_ai_medical")
    val OWNER_PIN_HASH = stringPreferencesKey("owner_pin_hash")
    val OWNER_PIN_SALT = stringPreferencesKey("owner_pin_salt")
    val RECOVERY_HASH = stringPreferencesKey("recovery_hash")
    val RECOVERY_SALT = stringPreferencesKey("recovery_salt")
    val IS_APP_LOCKED = booleanPreferencesKey("is_app_locked")
    val LOCK_SETTINGS_WITH_PIN = booleanPreferencesKey("lock_settings_with_pin")
    val AUTHORIZED_USERS_JSON = stringPreferencesKey("authorized_users_json")
    val ACTIVE_USER_NAME = stringPreferencesKey("active_user_name")
    val FAILED_PIN_ATTEMPTS = intPreferencesKey("failed_pin_attempts")
    val LOCKOUT_UNTIL_MS = longPreferencesKey("lockout_until_ms")
    val SECURITY_INTEGRITY_MAC = stringPreferencesKey("security_integrity_mac")
  }

  val preferencesFlow: Flow<AppPreferencesState> =
    context.smartPdfDataStore.data.map { prefs ->
      val theme =
        prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
          ?: AppThemeMode.SYSTEM
      val lang =
        prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
          ?: AppLanguage.EN
      val pens =
        prefs[Keys.PEN_PRESETS_JSON]?.let { json ->
          runCatching { penListAdapter.fromJson(json) }.getOrNull()
        }?.takeIf { it.size == 4 } ?: defaultPenPresets()
      val users =
        prefs[Keys.AUTHORIZED_USERS_JSON]?.let { json ->
          runCatching { userListAdapter.fromJson(json) }.getOrNull()
        } ?: emptyList()
      val hasPin = !prefs[Keys.OWNER_PIN_HASH].isNullOrBlank()
      val rawLocked = hasPin && (prefs[Keys.IS_APP_LOCKED] ?: false)
      val rawLockSettings = prefs[Keys.LOCK_SETTINGS_WITH_PIN] ?: true
      val failedAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0
      val lockoutUntil = prefs[Keys.LOCKOUT_UNTIL_MS] ?: 0L
      val macValid =
        !hasPin ||
          PinSecurityManager.verifySecurityIntegrityTag(
            buildSecurityPayload(
              pinHash = prefs[Keys.OWNER_PIN_HASH].orEmpty(),
              isLocked = rawLocked,
              lockSettings = rawLockSettings,
              failedAttempts = failedAttempts,
              lockoutUntil = lockoutUntil,
            ),
            prefs[Keys.SECURITY_INTEGRITY_MAC],
          )

      AppPreferencesState(
        themeMode = theme,
        language = lang,
        penPresets = pens,
        highlighterColorArgb = prefs[Keys.HIGHLIGHTER_COLOR]?.toLongOrNull() ?: 0x80FDE047,
        highlighterThicknessDp = prefs[Keys.HIGHLIGHTER_THICKNESS] ?: 22f,
        highlighterOpacity = prefs[Keys.HIGHLIGHTER_OPACITY] ?: 0.45f,
        eraserRadiusDp = prefs[Keys.ERASER_RADIUS] ?: 24f,
        stylusOnlyPalmRejection = prefs[Keys.STYLUS_ONLY_PALM_REJECTION] ?: false,
        ttsVoiceTag = prefs[Keys.TTS_VOICE_TAG] ?: "en-GB",
        ttsSpeechRate = prefs[Keys.TTS_SPEECH_RATE] ?: 1.0f,
        allowCloudAiForMedicalDocs = prefs[Keys.ALLOW_CLOUD_AI_MEDICAL] ?: false,
        hasOwnerPin = hasPin,
        isAppLocked = if (macValid) rawLocked else true,
        lockSettingsWithPin = if (macValid) rawLockSettings else true,
        authorizedUsers = users,
        activeAuthorizedUserName = prefs[Keys.ACTIVE_USER_NAME],
        failedPinAttempts = failedAttempts,
        lockoutUntilEpochMs = lockoutUntil,
      )
    }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.smartPdfDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.smartPdfDataStore.edit { it[Keys.LANGUAGE] = language.name }
  }

  /**
   * Updates ONLY the targeted independent pen preset slot (0..3), leaving all other pen slots untouched.
   */
  suspend fun updatePenPreset(slotIndex: Int, updated: PenPreset) {
    context.smartPdfDataStore.edit { prefs ->
      val current =
        prefs[Keys.PEN_PRESETS_JSON]?.let { runCatching { penListAdapter.fromJson(it) }.getOrNull() }
          ?.takeIf { it.size == 4 } ?: defaultPenPresets()
      val next =
        current.map { preset ->
          if (preset.slotIndex == slotIndex) updated.copy(slotIndex = slotIndex) else preset
        }
      prefs[Keys.PEN_PRESETS_JSON] = penListAdapter.toJson(next)
    }
  }

  suspend fun updateHighlighter(colorArgb: Long, thicknessDp: Float, opacity: Float) {
    context.smartPdfDataStore.edit { prefs ->
      prefs[Keys.HIGHLIGHTER_COLOR] = colorArgb.toString()
      prefs[Keys.HIGHLIGHTER_THICKNESS] = thicknessDp
      prefs[Keys.HIGHLIGHTER_OPACITY] = opacity
    }
  }

  suspend fun setEraserRadius(radiusDp: Float) {
    context.smartPdfDataStore.edit { it[Keys.ERASER_RADIUS] = radiusDp }
  }

  suspend fun setStylusOnlyPalmRejection(enabled: Boolean) {
    context.smartPdfDataStore.edit { it[Keys.STYLUS_ONLY_PALM_REJECTION] = enabled }
  }

  suspend fun setTtsSettings(voiceTag: String, speechRate: Float) {
    context.smartPdfDataStore.edit {
      it[Keys.TTS_VOICE_TAG] = voiceTag
      it[Keys.TTS_SPEECH_RATE] = speechRate.coerceIn(0.5f, 2.0f)
    }
  }

  suspend fun setAllowCloudAiForMedicalDocs(allowed: Boolean) {
    context.smartPdfDataStore.edit { it[Keys.ALLOW_CLOUD_AI_MEDICAL] = allowed }
  }

  /**
   * Configures or updates the Owner PIN using salted PBKDF2-HMAC-SHA256.
   * Returns a freshly generated Recovery Code if one wasn't already set (or when requested).
   */
  suspend fun setOwnerPin(pin: String, regenerateRecoveryCode: Boolean = true): String? {
    val hashed = PinSecurityManager.hashSecret(pin)
    var generatedRecovery: String? = null
    context.smartPdfDataStore.edit { prefs ->
      prefs[Keys.OWNER_PIN_HASH] = hashed.hashBase64
      prefs[Keys.OWNER_PIN_SALT] = hashed.saltBase64
      prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
      prefs[Keys.LOCKOUT_UNTIL_MS] = 0L
      if (regenerateRecoveryCode || prefs[Keys.RECOVERY_HASH].isNullOrBlank()) {
        val code = PinSecurityManager.generateRecoveryCode()
        val recHash = PinSecurityManager.hashSecret(code)
        prefs[Keys.RECOVERY_HASH] = recHash.hashBase64
        prefs[Keys.RECOVERY_SALT] = recHash.saltBase64
        generatedRecovery = code
      }
      refreshSecurityMac(prefs)
    }
    return generatedRecovery
  }

  suspend fun verifyOwnerPin(candidatePin: String): Boolean =
    verifyOwnerPinWithRateLimit(candidatePin).success

  suspend fun verifyOwnerPinWithRateLimit(
    candidatePin: String,
    nowMs: Long = System.currentTimeMillis(),
  ): PinAttemptResult {
    val prefs = context.smartPdfDataStore.data.first()
    val lockoutUntil = prefs[Keys.LOCKOUT_UNTIL_MS] ?: 0L
    val remaining = PinSecurityManager.remainingLockoutSeconds(lockoutUntil, nowMs)
    if (remaining > 0) {
      return PinAttemptResult(
        success = false,
        isLockedOut = true,
        remainingLockoutSeconds = remaining,
        attemptsRemainingBeforeLockout = 0,
      )
    }

    val hash = prefs[Keys.OWNER_PIN_HASH].orEmpty()
    val salt = prefs[Keys.OWNER_PIN_SALT].orEmpty()
    val ok = PinSecurityManager.verifySecret(candidatePin, hash, salt)
    if (ok) {
      context.smartPdfDataStore.edit { mutable ->
        mutable[Keys.FAILED_PIN_ATTEMPTS] = 0
        mutable[Keys.LOCKOUT_UNTIL_MS] = 0L
        refreshSecurityMac(mutable)
      }
      return PinAttemptResult(success = true, matchedUser = "Owner")
    }

    val prevAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0
    val nextLockout = PinSecurityManager.computeNextLockout(prevAttempts, nowMs)
    context.smartPdfDataStore.edit { mutable ->
      mutable[Keys.FAILED_PIN_ATTEMPTS] = nextLockout.failedAttempts
      mutable[Keys.LOCKOUT_UNTIL_MS] = nextLockout.lockoutUntilEpochMs
      refreshSecurityMac(mutable)
    }
    return PinAttemptResult(
      success = false,
      isLockedOut = nextLockout.lockoutDurationSeconds > 0,
      remainingLockoutSeconds = nextLockout.lockoutDurationSeconds,
      attemptsRemainingBeforeLockout =
        (PinSecurityManager.MAX_ATTEMPTS_BEFORE_LOCKOUT - nextLockout.failedAttempts).coerceAtLeast(0),
    )
  }

  suspend fun recoverAndResetOwnerPin(
    recoveryCode: String,
    newPin: String,
    nowMs: Long = System.currentTimeMillis(),
  ): Boolean {
    val prefs = context.smartPdfDataStore.data.first()
    val lockoutUntil = prefs[Keys.LOCKOUT_UNTIL_MS] ?: 0L
    if (PinSecurityManager.remainingLockoutSeconds(lockoutUntil, nowMs) > 0) {
      return false
    }
    val recHash = prefs[Keys.RECOVERY_HASH].orEmpty()
    val recSalt = prefs[Keys.RECOVERY_SALT].orEmpty()
    if (!PinSecurityManager.verifySecret(recoveryCode.trim().uppercase(), recHash, recSalt)) {
      val nextLockout = PinSecurityManager.computeNextLockout(prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0, nowMs)
      context.smartPdfDataStore.edit { mutable ->
        mutable[Keys.FAILED_PIN_ATTEMPTS] = nextLockout.failedAttempts
        mutable[Keys.LOCKOUT_UNTIL_MS] = nextLockout.lockoutUntilEpochMs
        refreshSecurityMac(mutable)
      }
      return false
    }
    setOwnerPin(newPin, regenerateRecoveryCode = false)
    setAppLocked(false)
    return true
  }

  suspend fun clearOwnerPin(currentPin: String): Boolean {
    if (!verifyOwnerPin(currentPin)) return false
    context.smartPdfDataStore.edit { prefs ->
      prefs.remove(Keys.OWNER_PIN_HASH)
      prefs.remove(Keys.OWNER_PIN_SALT)
      prefs.remove(Keys.RECOVERY_HASH)
      prefs.remove(Keys.RECOVERY_SALT)
      prefs[Keys.IS_APP_LOCKED] = false
      prefs[Keys.FAILED_PIN_ATTEMPTS] = 0
      prefs[Keys.LOCKOUT_UNTIL_MS] = 0L
      prefs.remove(Keys.ACTIVE_USER_NAME)
      prefs.remove(Keys.SECURITY_INTEGRITY_MAC)
    }
    return true
  }

  suspend fun setAppLocked(locked: Boolean) {
    context.smartPdfDataStore.edit { prefs ->
      prefs[Keys.IS_APP_LOCKED] = locked
      refreshSecurityMac(prefs)
    }
  }

  suspend fun setLockSettingsWithPin(enabled: Boolean) {
    context.smartPdfDataStore.edit { prefs ->
      prefs[Keys.LOCK_SETTINGS_WITH_PIN] = enabled
      refreshSecurityMac(prefs)
    }
  }

  suspend fun addAuthorizedUser(displayName: String, passcode: String, canAnnotate: Boolean) {
    val hashed = PinSecurityManager.hashSecret(passcode)
    val newUser =
      AuthorizedUser(
        id = java.util.UUID.randomUUID().toString(),
        displayName = displayName.trim(),
        canAnnotate = canAnnotate,
        pinHash = hashed.hashBase64,
        pinSalt = hashed.saltBase64,
        createdAt = System.currentTimeMillis(),
      )
    context.smartPdfDataStore.edit { prefs ->
      val current =
        prefs[Keys.AUTHORIZED_USERS_JSON]?.let {
          runCatching { userListAdapter.fromJson(it) }.getOrNull()
        } ?: emptyList()
      prefs[Keys.AUTHORIZED_USERS_JSON] = userListAdapter.toJson(current + newUser)
    }
  }

  suspend fun removeAuthorizedUser(userId: String) {
    context.smartPdfDataStore.edit { prefs ->
      val current =
        prefs[Keys.AUTHORIZED_USERS_JSON]?.let {
          runCatching { userListAdapter.fromJson(it) }.getOrNull()
        } ?: emptyList()
      prefs[Keys.AUTHORIZED_USERS_JSON] =
        userListAdapter.toJson(current.filterNot { it.id == userId })
    }
  }

  suspend fun verifyAnyAuthorizedPasscode(candidate: String): Pair<Boolean, String?> {
    val res = verifyAnyAuthorizedPasscodeWithRateLimit(candidate)
    return res.success to res.matchedUser
  }

  suspend fun verifyAnyAuthorizedPasscodeWithRateLimit(
    candidate: String,
    nowMs: Long = System.currentTimeMillis(),
  ): PinAttemptResult {
    val prefs = context.smartPdfDataStore.data.first()
    val lockoutUntil = prefs[Keys.LOCKOUT_UNTIL_MS] ?: 0L
    val remaining = PinSecurityManager.remainingLockoutSeconds(lockoutUntil, nowMs)
    if (remaining > 0) {
      return PinAttemptResult(
        success = false,
        isLockedOut = true,
        remainingLockoutSeconds = remaining,
        attemptsRemainingBeforeLockout = 0,
      )
    }

    val ownerHash = prefs[Keys.OWNER_PIN_HASH].orEmpty()
    val ownerSalt = prefs[Keys.OWNER_PIN_SALT].orEmpty()
    if (PinSecurityManager.verifySecret(candidate, ownerHash, ownerSalt)) {
      context.smartPdfDataStore.edit { mutable ->
        mutable.remove(Keys.ACTIVE_USER_NAME)
        mutable[Keys.FAILED_PIN_ATTEMPTS] = 0
        mutable[Keys.LOCKOUT_UNTIL_MS] = 0L
        refreshSecurityMac(mutable)
      }
      return PinAttemptResult(success = true, matchedUser = "Owner")
    }

    val users =
      prefs[Keys.AUTHORIZED_USERS_JSON]?.let {
        runCatching { userListAdapter.fromJson(it) }.getOrNull()
      } ?: emptyList()
    val matched =
      users.firstOrNull { PinSecurityManager.verifySecret(candidate, it.pinHash, it.pinSalt) }
    if (matched != null) {
      context.smartPdfDataStore.edit { mutable ->
        mutable[Keys.ACTIVE_USER_NAME] = matched.displayName
        mutable[Keys.FAILED_PIN_ATTEMPTS] = 0
        mutable[Keys.LOCKOUT_UNTIL_MS] = 0L
        refreshSecurityMac(mutable)
      }
      return PinAttemptResult(success = true, matchedUser = matched.displayName)
    }

    val prevAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0
    val nextLockout = PinSecurityManager.computeNextLockout(prevAttempts, nowMs)
    context.smartPdfDataStore.edit { mutable ->
      mutable[Keys.FAILED_PIN_ATTEMPTS] = nextLockout.failedAttempts
      mutable[Keys.LOCKOUT_UNTIL_MS] = nextLockout.lockoutUntilEpochMs
      refreshSecurityMac(mutable)
    }
    return PinAttemptResult(
      success = false,
      isLockedOut = nextLockout.lockoutDurationSeconds > 0,
      remainingLockoutSeconds = nextLockout.lockoutDurationSeconds,
      attemptsRemainingBeforeLockout =
        (PinSecurityManager.MAX_ATTEMPTS_BEFORE_LOCKOUT - nextLockout.failedAttempts).coerceAtLeast(0),
    )
  }

  private fun buildSecurityPayload(
    pinHash: String,
    isLocked: Boolean,
    lockSettings: Boolean,
    failedAttempts: Int,
    lockoutUntil: Long,
  ): String = "$pinHash|$isLocked|$lockSettings|$failedAttempts|$lockoutUntil"

  private fun refreshSecurityMac(prefs: MutablePreferences) {
    val pinHash = prefs[Keys.OWNER_PIN_HASH].orEmpty()
    if (pinHash.isBlank()) {
      prefs.remove(Keys.SECURITY_INTEGRITY_MAC)
      return
    }
    val payload =
      buildSecurityPayload(
        pinHash = pinHash,
        isLocked = prefs[Keys.IS_APP_LOCKED] ?: false,
        lockSettings = prefs[Keys.LOCK_SETTINGS_WITH_PIN] ?: true,
        failedAttempts = prefs[Keys.FAILED_PIN_ATTEMPTS] ?: 0,
        lockoutUntil = prefs[Keys.LOCKOUT_UNTIL_MS] ?: 0L,
      )
    prefs[Keys.SECURITY_INTEGRITY_MAC] = PinSecurityManager.computeSecurityIntegrityTag(payload)
  }
}
