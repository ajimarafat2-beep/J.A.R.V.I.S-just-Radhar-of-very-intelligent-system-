package com.example.license

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JarvisLicenseManagerTest {

    private lateinit var context: Context
    private lateinit var manager: JarvisLicenseManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("jarvis_secure_vault", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        manager = JarvisLicenseManager(context)
    }

    @Test
    fun generateSixCharKey_returnsTypedPrefixesForAllThreeTiers() {
        val adminKey = manager.generateSixCharKey(JarvisLicenseTier.ADMIN)
        val premiumKey = manager.generateSixCharKey(JarvisLicenseTier.PREMIUM)
        val normalKey = manager.generateSixCharKey(JarvisLicenseTier.NORMAL)

        assertEquals(6, adminKey.length)
        assertTrue(adminKey.startsWith("ADM"))
        assertTrue(manager.isValidKeyFormat(adminKey))

        assertEquals(6, premiumKey.length)
        assertTrue(premiumKey.startsWith("PRM"))
        assertTrue(manager.isValidKeyFormat(premiumKey))

        assertEquals(6, normalKey.length)
        assertTrue(normalKey.startsWith("NRM"))
        assertTrue(manager.isValidKeyFormat(normalKey))
    }

    @Test
    fun activateFreeNormal_issuesHashedKeyAndUnlocksNormalTier() {
        val snap = manager.activateFreeNormal(
            uid = "user_001",
            email = "member@example.com",
            displayName = "Test Member"
        )
        val plain = snap.newlyIssuedPlainKey
        assertNotNull(plain)
        assertEquals(6, plain!!.length)
        assertTrue(plain.startsWith("NRM"))
        assertTrue(snap.isUnlocked)
        assertEquals(JarvisLicenseTier.NORMAL, snap.tier)
        assertTrue(snap.keyHash.isNotBlank())
        assertNotEquals(plain, snap.keyHash)
    }

    @Test
    fun activateWithSixCharKey_recoversOnValidKeyAndFailsOnInvalidKey() {
        val initial = manager.activateFreeNormal(
            uid = "user_002",
            email = "recover@example.com",
            displayName = "Recover User"
        )
        val issuedKey = initial.newlyIssuedPlainKey!!

        manager.lockSessionForSwitch()
        assertFalse(manager.state.value.isUnlocked)

        val invalidAttempt = manager.activateWithSixCharKey(
            rawKey = "ZZZZ99",
            uid = "user_002",
            email = "recover@example.com",
            displayName = "Recover User"
        )
        assertTrue(invalidAttempt.isFailure)
        assertFalse(manager.state.value.isUnlocked)

        val validAttempt = manager.activateWithSixCharKey(
            rawKey = issuedKey.lowercase(),
            uid = "user_002",
            email = "recover@example.com",
            displayName = "Recover User"
        )
        assertTrue(validAttempt.isSuccess)
        assertTrue(validAttempt.getOrThrow().isUnlocked)
        assertEquals(JarvisLicenseTier.NORMAL, validAttempt.getOrThrow().tier)
    }

    @Test
    fun claimOwnerAdminLicense_recognizesPrimaryAndSecondaryOwnerEmails() {
        assertTrue(manager.isOwnerEmail(JarvisLicenseManager.PRIMARY_OWNER_EMAIL))
        assertTrue(manager.isOwnerEmail(JarvisLicenseManager.OWNER_ADMIN_EMAIL))
        assertFalse(manager.isOwnerEmail("random@example.com"))

        val denied = manager.claimOwnerAdminLicense(
            uid = "other_uid",
            email = "intruder@example.com",
            displayName = "Unauthorized",
            deviceUnlockedConfirmed = false
        )
        assertTrue(denied.isFailure)
        assertFalse(manager.state.value.isUnlocked)

        val granted = manager.claimOwnerAdminLicense(
            uid = "owner_uid",
            email = JarvisLicenseManager.PRIMARY_OWNER_EMAIL,
            displayName = "Arafat",
            deviceUnlockedConfirmed = false
        )
        assertTrue(granted.isSuccess)
        val state = granted.getOrThrow()
        assertTrue(state.isUnlocked)
        assertEquals(JarvisLicenseTier.ADMIN, state.tier)
        assertEquals(JarvisLicenseManager.PRIMARY_OWNER_EMAIL, state.linkedEmail)
        assertTrue(state.newlyIssuedPlainKey!!.startsWith("ADM"))
    }

    @Test
    fun adminIssuingPremiumAndNormalKeys_preservesAdminSessionAndActivatesTargetTiers() {
        val adminGrant = manager.claimOwnerAdminLicense(
            uid = "owner_uid",
            email = JarvisLicenseManager.PRIMARY_OWNER_EMAIL,
            displayName = "Arafat",
            deviceUnlockedConfirmed = true
        )
        assertTrue(adminGrant.isSuccess)

        val premiumKey = manager.issueKeyForDirectoryUser(
            userId = "prem_1",
            displayName = "Premium Friend",
            email = "friend.pro@example.com",
            tier = JarvisLicenseTier.PREMIUM
        )
        val normalKey = manager.issueKeyForDirectoryUser(
            userId = "norm_1",
            displayName = "Normal Friend",
            email = "friend.std@example.com",
            tier = JarvisLicenseTier.NORMAL
        )

        assertTrue(premiumKey.startsWith("PRM"))
        assertTrue(normalKey.startsWith("NRM"))
        // Active Admin session must remain ADMIN
        assertEquals(JarvisLicenseTier.ADMIN, manager.state.value.tier)

        val premActivation = manager.activateWithSixCharKey(
            rawKey = premiumKey,
            uid = "prem_1",
            email = "friend.pro@example.com",
            displayName = "Premium Friend"
        )
        assertTrue(premActivation.isSuccess)
        assertEquals(JarvisLicenseTier.PREMIUM, premActivation.getOrThrow().tier)

        val normActivation = manager.activateWithSixCharKey(
            rawKey = normalKey,
            uid = "norm_1",
            email = "friend.std@example.com",
            displayName = "Normal Friend"
        )
        assertTrue(normActivation.isSuccess)
        assertEquals(JarvisLicenseTier.NORMAL, normActivation.getOrThrow().tier)
    }
}
