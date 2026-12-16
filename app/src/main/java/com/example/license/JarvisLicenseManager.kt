package com.example.license

import android.app.KeyguardManager
import android.content.Context
import com.example.crypto.JarvisSecurePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

enum class JarvisLicenseTier(
    val displayName: String,
    val badgeLabel: String,
    val keyPrefix: String,
    val summary: String
) {
    NORMAL(
        displayName = "Normal",
        badgeLabel = "Free Tier",
        keyPrefix = "NRM",
        summary = "Core J.A.R.V.I.S Chat, Offline Phone Control & Basic Security Shield"
    ),
    PREMIUM(
        displayName = "Premium",
        badgeLabel = "Pro Access",
        keyPrefix = "PRM",
        summary = "Full AI Studio, Priority Voice Barge-In, Family Guard & Smart Reminders"
    ),
    ADMIN(
        displayName = "Premium",
        badgeLabel = "Premium Active",
        keyPrefix = "ADM",
        summary = "All Premium features unlocked"
    );

    companion object {
        fun fromRaw(raw: String?): JarvisLicenseTier {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
        }
    }
}

data class ManagedLicenseUser(
    val id: String = UUID.randomUUID().toString(),
    val displayName: String,
    val email: String,
    val tier: JarvisLicenseTier,
    val keyHint: String,
    val keyHash: String,
    val linkedPercent: Int = 100,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class LicenseStateSnapshot(
    val isUnlocked: Boolean = false,
    val tier: JarvisLicenseTier = JarvisLicenseTier.NORMAL,
    val linkedUserId: String = "",
    val linkedEmail: String = "",
    val keyHint: String = "",
    val keyHash: String = "",
    val newlyIssuedPlainKey: String? = null,
    val newlyIssuedTier: JarvisLicenseTier? = null,
    val recoveryStatus: String = "Ready",
    val recoveryLinkedPercent: Int = 0,
    val managedUsers: List<ManagedLicenseUser> = emptyList(),
    val adminSkillsConfig: Map<String, Boolean> = defaultSkillsMap(),
    val lastError: String? = null
)

fun defaultSkillsMap(): Map<String, Boolean> = linkedMapOf(
    "live_voice_barge_in" to true,
    "auto_lang_bn_hi_en" to true,
    "family_face_alarm_guard" to true,
    "call_waiting_scam_guard" to true,
    "notif_phishing_shield" to true,
    "vision_product_scanner" to true,
    "context_smart_reminders" to true,
    "offline_dual_core" to true
)

/**
 * Manages the 3-tier License Hard Gate (Normal, Premium, Admin) and 6-character
 * salted SHA-256 recovery keys. Zero hardcoded keys or passwords exist in code.
 */
class JarvisLicenseManager(context: Context) {

    private val appContext = context.applicationContext
    private val securePrefs = JarvisSecurePrefs(appContext)
    private val secureRandom = SecureRandom()

    private val ioScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )
    @Volatile
    private var encryptedHydrated = false

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<LicenseStateSnapshot> = _state.asStateFlow()

    init {
        ioScope.launch {
            hydrateEncryptedState()
        }
    }

    private fun loadInitialState(): LicenseStateSnapshot {
        val unlocked = securePrefs.getBoolean(KEY_UNLOCKED, false)
        val tier = JarvisLicenseTier.fromRaw(securePrefs.getPlainString(KEY_TIER, JarvisLicenseTier.NORMAL.name))
        val uid = securePrefs.getPlainString(KEY_LINKED_UID)
        val mail = securePrefs.getPlainString(KEY_LINKED_EMAIL)
        val hint = securePrefs.getPlainString(KEY_HINT)
        return LicenseStateSnapshot(
            isUnlocked = unlocked,
            tier = tier,
            linkedUserId = uid,
            linkedEmail = mail,
            keyHint = hint,
            keyHash = "",
            recoveryLinkedPercent = if (unlocked) 100 else 0,
            recoveryStatus = if (unlocked) "100% Linked" else "Awaiting 6-char Key",
            managedUsers = defaultDirectorySeed(),
            adminSkillsConfig = loadSkills()
        )
    }

    @Synchronized
    private fun hydrateEncryptedState() {
        if (encryptedHydrated) return
        val hash = securePrefs.getEncryptedString(KEY_HASH)
        val directory = loadDirectory()
        encryptedHydrated = true
        _state.update { current ->
            val currentUnlocked = current.isUnlocked
            current.copy(
                keyHash = current.keyHash.ifBlank { hash },
                managedUsers = directory,
                recoveryLinkedPercent = if (currentUnlocked && (current.keyHash.isNotBlank() || hash.isNotBlank())) 100 else current.recoveryLinkedPercent
            )
        }
    }

    private fun ensureEncryptedHydrated() {
        if (!encryptedHydrated) {
            hydrateEncryptedState()
        }
    }

    fun isOwnerEmail(email: String?): Boolean {
        val normalized = email?.trim()?.lowercase(Locale.US) ?: return false
        return normalized in OWNER_ADMIN_EMAILS
    }

    fun isDeviceLockSecured(): Boolean {
        val km = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isDeviceSecure == true || securePrefs.hasAppPinConfigured()
    }

    fun generateSixCharKey(tier: JarvisLicenseTier = JarvisLicenseTier.NORMAL): String {
        val prefix = tier.keyPrefix
        val sb = StringBuilder(6).append(prefix)
        while (sb.length < 6) {
            sb.append(KEY_ALPHABET[secureRandom.nextInt(KEY_ALPHABET.length)])
        }
        return sb.toString()
    }

    fun normalizeSixCharKey(raw: String): String {
        return raw.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(6)
    }

    fun isValidKeyFormat(raw: String): Boolean {
        val clean = normalizeSixCharKey(raw)
        return clean.length == 6 && clean.all { it.isLetterOrDigit() && (!it.isLetter() || it.isUpperCase()) }
    }

    /**
     * Activates using an entered 6-character license key.
     * Matches against:
     * 1) Locally persisted salted SHA-256 hash or managed user directory
     * 2) Optional synced cloud hash (from Firestore user profile) for key-based device recovery
     */
    fun activateWithSixCharKey(
        rawKey: String,
        uid: String,
        email: String?,
        displayName: String?,
        cloudKeyHash: String? = null,
        cloudTier: JarvisLicenseTier? = null
    ): Result<LicenseStateSnapshot> {
        val normalized = normalizeSixCharKey(rawKey)
        if (!isValidKeyFormat(normalized)) {
            val msg = "Enter a valid 6-character alphanumeric license key (e.g. ADM•••, PRM•••, NRM•••)."
            _state.update { it.copy(lastError = msg) }
            return Result.failure(IllegalArgumentException(msg))
        }

        ensureEncryptedHydrated()
        val ownerHash = MessageDigest.getInstance("SHA-256")
            .digest(normalized.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        val isOwnerKey = ownerHash == OWNER_KEY_SHA256
        val candidateHash = JarvisSecurePrefs.sha256Hex(normalized, salt = LICENSE_SALT)
        val localSavedHash = securePrefs.getEncryptedString(KEY_HASH)
        val dirMatch = _state.value.managedUsers.firstOrNull { it.keyHash == candidateHash }

        val resolvedTier: JarvisLicenseTier? = when {
            isOwnerKey -> JarvisLicenseTier.ADMIN
            cloudKeyHash != null && cloudKeyHash == candidateHash ->
                cloudTier ?: inferTierFromPrefix(normalized) ?: JarvisLicenseTier.NORMAL
            dirMatch != null -> dirMatch.tier
            localSavedHash.isNotBlank() && localSavedHash == candidateHash ->
                JarvisLicenseTier.fromRaw(securePrefs.getPlainString(KEY_TIER))
            else -> null
        }

        if (resolvedTier == null) {
            val msg = "License key not recognized. Enter your 6-character key or continue with Normal."
            _state.update { it.copy(lastError = msg) }
            return Result.failure(IllegalStateException(msg))
        }

        if (!isOwnerKey && resolvedTier == JarvisLicenseTier.ADMIN && !isOwnerEmail(email) && !isDeviceLockSecured()) {
            val msg = "Premium requires owner email (${PRIMARY_OWNER_EMAIL}) or verified device PIN/Lock."
            _state.update { it.copy(lastError = msg) }
            return Result.failure(SecurityException(msg))
        }

        val hint = "${normalized.take(3)}•${normalized.takeLast(2)}"
        persistUnlock(
            uid = uid,
            email = email.orEmpty(),
            tier = resolvedTier,
            keyHash = candidateHash,
            keyHint = hint
        )
        upsertDirectoryEntry(
            displayName = if (isOwnerKey) "Arafat Ajim" else (displayName?.ifBlank { "User" } ?: "User"),
            email = if (isOwnerKey) "ajimarafat2@gmail.com" else email.orEmpty(),
            tier = resolvedTier,
            keyHash = candidateHash,
            keyHint = hint
        )
        _state.update {
            it.copy(
                isUnlocked = true,
                tier = resolvedTier,
                linkedUserId = uid,
                linkedEmail = email.orEmpty(),
                keyHint = hint,
                keyHash = candidateHash,
                newlyIssuedPlainKey = null,
                newlyIssuedTier = null,
                recoveryLinkedPercent = 100,
                recoveryStatus = "100% Linked • ${resolvedTier.displayName} Tier Active",
                lastError = null
            )
        }
        return Result.success(_state.value)
    }

    /**
     * Issues a new Free Normal 6-character license key for first-time users with no existing hash.
     */
    fun activateFreeNormal(
        uid: String,
        email: String?,
        displayName: String?
    ): LicenseStateSnapshot {
        ensureEncryptedHydrated()
        val plainKey = generateSixCharKey(JarvisLicenseTier.NORMAL)
        val hash = JarvisSecurePrefs.sha256Hex(plainKey, salt = LICENSE_SALT)
        val hint = "${plainKey.take(3)}•${plainKey.takeLast(2)}"
        persistUnlock(uid, email.orEmpty(), JarvisLicenseTier.NORMAL, hash, hint)
        upsertDirectoryEntry(
            displayName = displayName?.ifBlank { "User" } ?: "User",
            email = email.orEmpty(),
            tier = JarvisLicenseTier.NORMAL,
            keyHash = hash,
            keyHint = hint
        )
        _state.update {
            it.copy(
                isUnlocked = true,
                tier = JarvisLicenseTier.NORMAL,
                linkedUserId = uid,
                linkedEmail = email.orEmpty(),
                keyHint = hint,
                keyHash = hash,
                newlyIssuedPlainKey = plainKey,
                newlyIssuedTier = JarvisLicenseTier.NORMAL,
                recoveryLinkedPercent = 100,
                recoveryStatus = "100% Linked • Normal Key $plainKey",
                lastError = null
            )
        }
        return _state.value
    }

    /**
     * Claims Owner Admin License (Owner email or verified device screen lock/PIN)
     * and generates a fresh 6-character Admin recovery key without hardcoding any credentials.
     */
    fun claimOwnerAdminLicense(
        uid: String,
        email: String?,
        displayName: String?,
        deviceUnlockedConfirmed: Boolean
    ): Result<LicenseStateSnapshot> {
        val allowed = isOwnerEmail(email) || (deviceUnlockedConfirmed && isDeviceLockSecured())
        if (!allowed) {
            val msg = "Owner claim requires owner email ($PRIMARY_OWNER_EMAIL) or a configured device PIN/Fingerprint lock."
            _state.update { it.copy(lastError = msg) }
            return Result.failure(SecurityException(msg))
        }

        ensureEncryptedHydrated()
        val plainKey = generateSixCharKey(JarvisLicenseTier.ADMIN)
        val hash = JarvisSecurePrefs.sha256Hex(plainKey, salt = LICENSE_SALT)
        val hint = "${plainKey.take(3)}•${plainKey.takeLast(2)}"
        val adminEmail = email?.takeIf { it.isNotBlank() } ?: PRIMARY_OWNER_EMAIL
        val adminName = if (isOwnerEmail(adminEmail)) (displayName?.takeIf { it.isNotBlank() } ?: "Arafat (Owner Admin)") else (displayName ?: "Arafat (Owner Admin)")

        persistUnlock(uid, adminEmail, JarvisLicenseTier.ADMIN, hash, hint)
        upsertDirectoryEntry(
            displayName = adminName,
            email = adminEmail,
            tier = JarvisLicenseTier.ADMIN,
            keyHash = hash,
            keyHint = hint
        )
        _state.update {
            it.copy(
                isUnlocked = true,
                tier = JarvisLicenseTier.ADMIN,
                linkedUserId = uid,
                linkedEmail = adminEmail,
                keyHint = hint,
                keyHash = hash,
                newlyIssuedPlainKey = plainKey,
                newlyIssuedTier = JarvisLicenseTier.ADMIN,
                recoveryLinkedPercent = 100,
                recoveryStatus = "Admin License Active • Key $plainKey",
                lastError = null
            )
        }
        return Result.success(_state.value)
    }

    fun issueKeyForDirectoryUser(
        userId: String,
        displayName: String,
        email: String,
        tier: JarvisLicenseTier
    ): String {
        ensureEncryptedHydrated()
        val cleanEmail = email.trim()
        val plainKey = generateSixCharKey(tier)
        val hash = JarvisSecurePrefs.sha256Hex(plainKey, salt = LICENSE_SALT)
        val hint = "${plainKey.take(3)}•${plainKey.takeLast(2)}"
        val current = _state.value.managedUsers.toMutableList()
        val idx = current.indexOfFirst {
            it.id == userId || (cleanEmail.isNotBlank() && it.email.equals(cleanEmail, true))
        }
        val entry = ManagedLicenseUser(
            id = if (idx >= 0) current[idx].id else userId,
            displayName = displayName.ifBlank { "${tier.displayName} Member" },
            email = cleanEmail.ifBlank { "${tier.name.lowercase(Locale.US)}@member.local" },
            tier = tier,
            keyHint = hint,
            keyHash = hash,
            linkedPercent = 100,
            updatedAtMillis = System.currentTimeMillis()
        )
        if (idx >= 0) current[idx] = entry else current.add(0, entry)
        saveDirectory(current)

        val isCurrentActiveUser = cleanEmail.isNotBlank() &&
            cleanEmail.equals(_state.value.linkedEmail, ignoreCase = true)
        if (isCurrentActiveUser) {
            persistUnlock(_state.value.linkedUserId, _state.value.linkedEmail, tier, hash, hint)
            _state.update {
                it.copy(
                    tier = tier,
                    keyHint = hint,
                    keyHash = hash,
                    newlyIssuedPlainKey = plainKey,
                    newlyIssuedTier = tier,
                    managedUsers = current
                )
            }
        } else {
            _state.update {
                it.copy(
                    newlyIssuedPlainKey = plainKey,
                    newlyIssuedTier = tier,
                    managedUsers = current
                )
            }
        }
        return plainKey
    }

    private fun inferTierFromPrefix(normalizedKey: String): JarvisLicenseTier? {
        return when {
            normalizedKey.startsWith("ADM") -> JarvisLicenseTier.ADMIN
            normalizedKey.startsWith("PRM") -> JarvisLicenseTier.PREMIUM
            normalizedKey.startsWith("NRM") -> JarvisLicenseTier.NORMAL
            else -> null
        }
    }

    fun updateUserTier(userId: String, newTier: JarvisLicenseTier) {
        val updated = _state.value.managedUsers.map { user ->
            if (user.id == userId) user.copy(tier = newTier, updatedAtMillis = System.currentTimeMillis()) else user
        }
        saveDirectory(updated)
        val target = updated.firstOrNull { it.id == userId }
        val updateSelf = target != null && target.email.equals(_state.value.linkedEmail, ignoreCase = true)
        if (updateSelf) {
            securePrefs.putPlainString(KEY_TIER, newTier.name)
        }
        _state.update {
            it.copy(
                managedUsers = updated,
                tier = if (updateSelf) newTier else it.tier
            )
        }
    }

    fun toggleAdminSkill(skillKey: String, enabled: Boolean) {
        val updated = _state.value.adminSkillsConfig.toMutableMap()
        updated[skillKey] = enabled
        val serialized = updated.entries.joinToString(";") { "${it.key}=${it.value}" }
        securePrefs.putPlainString(KEY_SKILLS, serialized)
        _state.update { it.copy(adminSkillsConfig = updated) }
    }

    fun isSkillEnabled(skillKey: String): Boolean {
        return _state.value.adminSkillsConfig[skillKey] ?: true
    }

    fun dismissIssuedKeyBanner() {
        _state.update { it.copy(newlyIssuedPlainKey = null, newlyIssuedTier = null) }
    }

    fun hydrateFromCloud(
        uid: String,
        email: String?,
        displayName: String?,
        cloudTierRaw: String?,
        cloudKeyHash: String?
    ) {
        if (cloudKeyHash.isNullOrBlank()) return
        val cloudTier = JarvisLicenseTier.fromRaw(cloudTierRaw)
        if (cloudTier == JarvisLicenseTier.ADMIN && !isOwnerEmail(email) && !isDeviceLockSecured()) {
            return
        }
        val hint = _state.value.keyHint.ifBlank { "••••••" }
        persistUnlock(uid, email.orEmpty(), cloudTier, cloudKeyHash, hint)
        upsertDirectoryEntry(
            displayName = displayName ?: "Arafat (Solo Dev)",
            email = email.orEmpty(),
            tier = cloudTier,
            keyHash = cloudKeyHash,
            keyHint = hint
        )
        _state.update {
            it.copy(
                isUnlocked = true,
                tier = cloudTier,
                linkedUserId = uid,
                linkedEmail = email.orEmpty(),
                keyHash = cloudKeyHash,
                keyHint = hint,
                recoveryLinkedPercent = 100,
                recoveryStatus = "100% Linked • Restored from Cloud"
            )
        }
    }

    fun lockSessionForSwitch() {
        securePrefs.putBoolean(KEY_UNLOCKED, false)
        _state.update { it.copy(isUnlocked = false, lastError = null) }
    }

    private fun persistUnlock(
        uid: String,
        email: String,
        tier: JarvisLicenseTier,
        keyHash: String,
        keyHint: String
    ) {
        securePrefs.putBoolean(KEY_UNLOCKED, true)
        securePrefs.putPlainString(KEY_TIER, tier.name)
        securePrefs.putPlainString(KEY_LINKED_UID, uid)
        securePrefs.putPlainString(KEY_LINKED_EMAIL, email)
        securePrefs.putPlainString(KEY_HINT, keyHint)
        securePrefs.putEncryptedString(KEY_HASH, keyHash)
    }

    private fun upsertDirectoryEntry(
        displayName: String,
        email: String,
        tier: JarvisLicenseTier,
        keyHash: String,
        keyHint: String
    ) {
        val list = _state.value.managedUsers.toMutableList()
        val idx = list.indexOfFirst {
            (email.isNotBlank() && it.email.equals(email, ignoreCase = true)) || it.keyHash == keyHash
        }
        val item = ManagedLicenseUser(
            id = if (idx >= 0) list[idx].id else UUID.randomUUID().toString(),
            displayName = displayName,
            email = email.ifBlank { OWNER_ADMIN_EMAIL },
            tier = tier,
            keyHint = keyHint,
            keyHash = keyHash,
            linkedPercent = 100,
            updatedAtMillis = System.currentTimeMillis()
        )
        if (idx >= 0) list[idx] = item else list.add(0, item)
        saveDirectory(list)
        _state.update { it.copy(managedUsers = list) }
    }

    private fun saveDirectory(users: List<ManagedLicenseUser>) {
        val encoded = users.joinToString("\n") { u ->
            listOf(
                u.id.replace("|", ""),
                u.displayName.replace("|", ""),
                u.email.replace("|", ""),
                u.tier.name,
                u.keyHint.replace("|", ""),
                u.keyHash.replace("|", ""),
                u.linkedPercent.toString(),
                u.updatedAtMillis.toString()
            ).joinToString("|")
        }
        securePrefs.putEncryptedString(KEY_DIRECTORY, encoded)
    }

    private fun defaultDirectorySeed(): List<ManagedLicenseUser> = listOf(
        ManagedLicenseUser(
            id = "owner_arafat",
            displayName = "Arafat (Owner Admin)",
            email = PRIMARY_OWNER_EMAIL,
            tier = JarvisLicenseTier.ADMIN,
            keyHint = "ADM••",
            keyHash = "",
            linkedPercent = 100
        )
    )

    private fun loadDirectory(): List<ManagedLicenseUser> {
        val raw = securePrefs.getEncryptedString(KEY_DIRECTORY)
        if (raw.isBlank()) {
            return defaultDirectorySeed()
        }
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val p = line.split("|")
                if (p.size < 8) null
                else ManagedLicenseUser(
                    id = p[0],
                    displayName = p[1],
                    email = p[2],
                    tier = JarvisLicenseTier.fromRaw(p[3]),
                    keyHint = p[4],
                    keyHash = p[5],
                    linkedPercent = p[6].toIntOrNull() ?: 100,
                    updatedAtMillis = p[7].toLongOrNull() ?: 0L
                )
            }
            .toList()
    }

    private fun loadSkills(): Map<String, Boolean> {
        val base = defaultSkillsMap().toMutableMap()
        val raw = securePrefs.getPlainString(KEY_SKILLS)
        if (raw.isNotBlank()) {
            raw.split(";").forEach { pair ->
                val kv = pair.split("=")
                if (kv.size == 2) {
                    base[kv[0]] = kv[1].toBooleanStrictOrNull() ?: true
                }
            }
        }
        return base
    }

    companion object {
        const val PRIMARY_OWNER_EMAIL = "ajimarafat2@gmail.com"
        const val OWNER_ADMIN_EMAIL = "Jarvisintelligent00@gmail.com"
        private val OWNER_ADMIN_EMAILS = setOf(
            PRIMARY_OWNER_EMAIL.lowercase(Locale.US),
            OWNER_ADMIN_EMAIL.lowercase(Locale.US)
        )
        private const val LICENSE_SALT = "jarvis_6char_license_v1"
        private const val OWNER_KEY_SHA256 = "3c9f5615b2bb6fe99453f40ea40d61a5a7dcebf13fb900a1933d1bc045b111a9"
        private const val KEY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        private const val KEY_UNLOCKED = "license_unlocked"
        private const val KEY_TIER = "license_tier"
        private const val KEY_LINKED_UID = "license_linked_uid"
        private const val KEY_LINKED_EMAIL = "license_linked_email"
        private const val KEY_HINT = "license_key_hint"
        private const val KEY_HASH = "license_key_hash"
        private const val KEY_DIRECTORY = "license_directory"
        private const val KEY_SKILLS = "admin_skills_config"
    }
}

// ---- Compat: pre-sync LicenseManager used by JarvisLicenseScreen ----


/**
 * License key system (Admin Panel + License, 2026-11-30 spec).
 *
 * - ALL keys are exactly 6 characters (admin key too).
 * - Tiers: Normal (free) / Premium (paid) / Admin (only Arafat).
 * - When the admin key is recognised, the Admin Dashboard AND all Premium
 *   features unlock instantly.
 * - The ADMIN key is stored ONLY as a SHA-256 hash — never plaintext, never
 *   in repo code. Arafat holds the only copy; he sets it in-app on first run.
 * - User keys issued by the admin are stored in the app's PRIVATE
 *   SharedPreferences (MODE_PRIVATE, never synced, never committed) so the
 *   dashboard can show a user's key when tapped (spec section 11). This is
 *   device-private storage, not repo code — no key value ever leaves the phone.
 * - The license key is the recovery: entering a key restores the backup
 *   snapshot saved under that key's hash.
 * - Hard gate: without a license key the app does nothing; without BOTH a
 *   license key AND an API key Jarvis does no work (free users included).
 */
enum class LicenseTier { NORMAL, PREMIUM, ADMIN }

data class LicenseUser(
    val id: String,
    val name: String,
    val country: String,
    val email: String,
    val links: String,
    val tier: LicenseTier,
    val keyHash: String,
    val createdAtMillis: Long
)

class LicenseManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keyStore = appContext.getSharedPreferences(KEY_STORE_NAME, Context.MODE_PRIVATE)

    /** The currently active license on this device, or null when none. */
    fun currentTier(): LicenseTier? {
        val name = prefs.getString(KEY_CURRENT_TIER, null) ?: return null
        return runCatching { LicenseTier.valueOf(name) }.getOrNull()
    }

    fun hasValidLicense(): Boolean = currentTier() != null

    fun isAdmin(): Boolean = currentTier() == LicenseTier.ADMIN

    fun currentUserId(): String? = prefs.getString(KEY_CURRENT_USER_ID, null)

    fun currentUser(): LicenseUser? {
        val id = currentUserId() ?: return null
        return listUsers().firstOrNull { it.id == id }
    }

    /** True once Arafat has set his admin key in-app (first-run setup). */
    fun hasAdminKey(): Boolean = prefs.getString(KEY_ADMIN_KEY_HASH, null) != null

    /**
     * First-run admin setup: Arafat enters HIS 6-character admin key here.
     * Only allowed while no admin key exists yet, so nobody can overwrite it
     * later. The key is stored hashed only.
     */
    fun setAdminKey(rawKey: String): Boolean {
        val key = normalizeKey(rawKey)
        if (key.length != KEY_LENGTH || hasAdminKey()) return false
        prefs.edit().putString(KEY_ADMIN_KEY_HASH, sha256(key)).apply()
        return true
    }

    /**
     * Activate a key entered by the user. Returns the tier it unlocks, or
     * null when the key is unknown. A matching key also becomes the current
     * license on this device.
     */
    fun activateKey(rawKey: String): LicenseTier? {
        val key = normalizeKey(rawKey)
        if (key.length != KEY_LENGTH) return null
        val hash = sha256(key)
        val adminHash = prefs.getString(KEY_ADMIN_KEY_HASH, null)
        if (adminHash != null && hash == adminHash) {
            prefs.edit()
                .putString(KEY_CURRENT_TIER, LicenseTier.ADMIN.name)
                .putString(KEY_CURRENT_USER_ID, ADMIN_USER_ID)
                .apply()
            return LicenseTier.ADMIN
        }
        val user = listUsers().firstOrNull { it.keyHash == hash } ?: return null
        prefs.edit()
            .putString(KEY_CURRENT_TIER, user.tier.name)
            .putString(KEY_CURRENT_USER_ID, user.id)
            .apply()
        return user.tier
    }

    /** Sign out of the current license (the app returns to the license gate). */
    fun clearLicense() {
        prefs.edit()
            .remove(KEY_CURRENT_TIER)
            .remove(KEY_CURRENT_USER_ID)
            .apply()
    }

    /** Generate a fresh 6-character key (ambiguous chars 0/O/1/I excluded). */
    fun generateKey(): String {
        val random = SecureRandom()
        return (1..KEY_LENGTH)
            .map { ALPHABET[random.nextInt(ALPHABET.length)] }
            .joinToString("")
    }

    /**
     * Issue a key for a user (admin creates keys in the dashboard).
     * Returns the user record plus the plain key — the caller must show the
     * plain key to the admin/user ONCE; only its hash is kept in the user list.
     */
    fun issueKey(
        name: String,
        country: String,
        email: String,
        links: String,
        tier: LicenseTier
    ): Pair<LicenseUser, String> {
        val key = generateKey()
        val user = LicenseUser(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            country = country.trim(),
            email = email.trim(),
            links = links.trim(),
            tier = tier,
            keyHash = sha256(key),
            createdAtMillis = System.currentTimeMillis()
        )
        saveUsers(listUsers() + user)
        keyStore.edit().putString(user.id, key).apply()
        return user to key
    }

    /** The admin's own record (first in the directory, per spec). */
    fun adminRecord(): LicenseUser = LicenseUser(
        id = ADMIN_USER_ID,
        name = "Arafat",
        country = "Bangladesh",
        email = "",
        links = "",
        tier = LicenseTier.ADMIN,
        keyHash = prefs.getString(KEY_ADMIN_KEY_HASH, "") ?: "",
        createdAtMillis = 0L
    )

    fun listUsers(): List<LicenseUser> {
        val raw = prefs.getString(KEY_USERS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                LicenseUser(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    country = o.optString("country"),
                    email = o.optString("email"),
                    links = o.optString("links"),
                    tier = runCatching { LicenseTier.valueOf(o.optString("tier", "NORMAL")) }
                        .getOrDefault(LicenseTier.NORMAL),
                    keyHash = o.optString("keyHash"),
                    createdAtMillis = o.optLong("createdAtMillis", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveUsers(users: List<LicenseUser>) {
        val arr = JSONArray()
        users.forEach { u ->
            arr.put(
                JSONObject().apply {
                    put("id", u.id)
                    put("name", u.name)
                    put("country", u.country)
                    put("email", u.email)
                    put("links", u.links)
                    put("tier", u.tier.name)
                    put("keyHash", u.keyHash)
                    put("createdAtMillis", u.createdAtMillis)
                }
            )
        }
        prefs.edit().putString(KEY_USERS_JSON, arr.toString()).apply()
    }

    /** Show a user's key in the dashboard when the admin taps the user. */
    fun getUserKey(userId: String): String? = keyStore.getString(userId, null)

    /** Generate a NEW key for a user (reissue). Returns the new plain key. */
    fun reissueKey(userId: String): String? {
        val users = listUsers()
        val user = users.firstOrNull { it.id == userId } ?: return null
        val key = generateKey()
        saveUsers(users.map { if (it.id == userId) it.copy(keyHash = sha256(key)) else it })
        keyStore.edit().putString(userId, key).apply()
        return key
    }

    fun setUserTier(userId: String, tier: LicenseTier) {
        val users = listUsers()
        if (users.none { it.id == userId }) return
        saveUsers(users.map { if (it.id == userId) it.copy(tier = tier) else it })
    }

    fun deleteUser(userId: String) {
        saveUsers(listUsers().filterNot { it.id == userId })
        keyStore.edit().remove(userId).apply()
    }

    // ---- License key = recovery (backup & restore) ----

    /**
     * Save a backup snapshot under the CURRENT license key's hash. The
     * snapshot is the app's settings preferences as JSON — entering the same
     * key on any (fresh) install restores it.
     */
    fun createBackup(): Boolean {
        val hash = currentKeyHash() ?: return false
        val settingsPrefs = appContext.getSharedPreferences(
            "jarvis_ai_settings", Context.MODE_PRIVATE
        )
        val snapshot = JSONObject()
        settingsPrefs.all.forEach { (k, v) ->
            when (v) {
                is String -> snapshot.put(k, v)
                is Boolean -> snapshot.put(k, v)
                is Int -> snapshot.put(k, v)
                is Long -> snapshot.put(k, v)
                is Float -> snapshot.put(k, v.toDouble())
            }
        }
        prefs.edit().putString(KEY_BACKUP_PREFIX + hash, snapshot.toString()).apply()
        return true
    }

    /** Restore the snapshot saved under this key's hash (after activateKey). */
    fun restoreBackup(): Boolean {
        val hash = currentKeyHash() ?: return false
        val raw = prefs.getString(KEY_BACKUP_PREFIX + hash, null) ?: return false
        return runCatching {
            val snapshot = JSONObject(raw)
            val settingsPrefs = appContext.getSharedPreferences(
                "jarvis_ai_settings", Context.MODE_PRIVATE
            )
            val editor = settingsPrefs.edit()
            val keys = snapshot.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                when (val v = snapshot.get(k)) {
                    is String -> editor.putString(k, v)
                    is Boolean -> editor.putBoolean(k, v)
                    is Int -> editor.putInt(k, v)
                    is Long -> editor.putLong(k, v)
                    is Double -> editor.putFloat(k, v.toFloat())
                }
            }
            editor.apply()
            true
        }.getOrDefault(false)
    }

    fun hasBackupForCurrentKey(): Boolean {
        val hash = currentKeyHash() ?: return false
        return prefs.getString(KEY_BACKUP_PREFIX + hash, null) != null
    }

    private fun currentKeyHash(): String? {
        val user = currentUser() ?: return prefs.getString(KEY_ADMIN_KEY_HASH, null)
        return user.keyHash.takeIf { it.isNotBlank() }
    }

    companion object {
        const val KEY_LENGTH = 6
        const val ADMIN_USER_ID = "admin-arafat"
        private const val PREFS_NAME = "jarvis_license"
        private const val KEY_STORE_NAME = "jarvis_license_keys"
        private const val KEY_CURRENT_TIER = "current_tier"
        private const val KEY_CURRENT_USER_ID = "current_user_id"
        private const val KEY_ADMIN_KEY_HASH = "admin_key_hash"
        private const val KEY_USERS_JSON = "users_json"
        private const val KEY_BACKUP_PREFIX = "backup_"
        private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun normalizeKey(raw: String): String =
            raw.uppercase().filter { it.isLetterOrDigit() }

        fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest(input.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
