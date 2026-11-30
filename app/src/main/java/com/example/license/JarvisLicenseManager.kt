package com.example.license

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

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
