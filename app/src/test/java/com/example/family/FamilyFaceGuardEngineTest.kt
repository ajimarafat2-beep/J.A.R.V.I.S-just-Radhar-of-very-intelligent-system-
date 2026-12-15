package com.example.family

import android.graphics.Bitmap
import android.graphics.Color
import com.example.data.FamilyIdentityEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FamilyFaceGuardEngineTest {

    private fun createPatternBitmap(baseRed: Int, baseGreen: Int, baseBlue: Int, stripe: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) {
            for (x in 0 until 64) {
                val mod = if (stripe) ((x * 3 + y * 5) % 90) else ((64 - x) * 2) % 60
                val r = (baseRed + mod).coerceIn(0, 255)
                val g = (baseGreen + (if (stripe) 0 else mod)).coerceIn(0, 255)
                val b = (baseBlue + (if (x > 32) 80 else 10)).coerceIn(0, 255)
                bmp.setPixel(x, y, Color.rgb(r, g, b))
            }
        }
        return bmp
    }

    @Test
    fun extractFaceEmbeddingCsv_returns64NormalizedFloats() {
        val bmp = createPatternBitmap(160, 110, 80, stripe = true)
        val csv = FamilyFaceGuardEngine.extractFaceEmbeddingCsv(bmp)
        val parts = csv.split(",")
        assertEquals(64, parts.size)

        val floats = parts.map { it.toFloat() }
        val norm = sqrt(floats.sumOf { (it * it).toDouble() })
        assertEquals(1.0, norm, 0.02)
    }

    @Test
    fun evaluateLiveFrame_matchesEnrolledIdentity() {
        val enrolledBmp = createPatternBitmap(180, 120, 70, stripe = true)
        val csv = FamilyFaceGuardEngine.extractFaceEmbeddingCsv(enrolledBmp)
        val enrolled = FamilyIdentityEntity(
            id = "fam_1",
            photoPath = "",
            fullName = "Arafat Rahman",
            age = 27,
            relationship = "Owner",
            callAs = "Boss",
            embeddingCsv = csv
        )

        val outcome = FamilyFaceGuardEngine.evaluateLiveFrame(
            bitmap = enrolledBmp,
            enrolled = listOf(enrolled),
            alarmGuardArmed = true
        )
        assertTrue(outcome is FaceScanOutcome.Matched)
        val matched = outcome as FaceScanOutcome.Matched
        assertEquals("fam_1", matched.identity.id)
        assertEquals("Boss", matched.identity.callAs)
        assertTrue(matched.confidencePercent >= 90)
    }

    @Test
    fun evaluateLiveFrame_triggersAlarmOnlyWhenArmedOnUnknownOrEmpty() {
        val probe = createPatternBitmap(20, 220, 40, stripe = false)
        val emptyArmed = FamilyFaceGuardEngine.evaluateLiveFrame(
            bitmap = probe,
            enrolled = emptyList(),
            alarmGuardArmed = true
        )
        assertTrue(emptyArmed is FaceScanOutcome.UnknownIntruder)
        assertTrue((emptyArmed as FaceScanOutcome.UnknownIntruder).alarmTriggered)

        val emptyStandby = FamilyFaceGuardEngine.evaluateLiveFrame(
            bitmap = probe,
            enrolled = emptyList(),
            alarmGuardArmed = false
        )
        assertTrue(emptyStandby is FaceScanOutcome.UnknownIntruder)
        assertFalse((emptyStandby as FaceScanOutcome.UnknownIntruder).alarmTriggered)

        val knownWarm = createPatternBitmap(220, 40, 30, stripe = true)
        val enrolled = FamilyIdentityEntity(
            id = "fam_2",
            photoPath = "",
            fullName = "Known Member",
            age = 30,
            relationship = "Family",
            callAs = "Sister",
            embeddingCsv = FamilyFaceGuardEngine.extractFaceEmbeddingCsv(knownWarm)
        )
        val unknownContrast = createPatternBitmap(10, 10, 230, stripe = false)
        val intruder = FamilyFaceGuardEngine.evaluateLiveFrame(
            bitmap = unknownContrast,
            enrolled = listOf(enrolled),
            alarmGuardArmed = true
        )
        assertTrue(intruder is FaceScanOutcome.UnknownIntruder)
        assertTrue((intruder as FaceScanOutcome.UnknownIntruder).alarmTriggered)
    }
}
