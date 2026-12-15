package com.example.family

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PointF
import android.media.AudioManager
import android.media.FaceDetector
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import com.example.data.FamilyIdentityEntity
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

sealed interface FaceScanOutcome {
    data class Matched(
        val identity: FamilyIdentityEntity,
        val confidencePercent: Int
    ) : FaceScanOutcome

    data class UnknownIntruder(
        val bestConfidencePercent: Int,
        val alarmTriggered: Boolean,
        val reason: String
    ) : FaceScanOutcome
}

/**
 * Offline-first Family & Known Contacts Identity Guard Engine.
 * Works 100% offline & online across Android 8.0+ (API 26–36) without requiring external ML downloads:
 * - Detects face bounds via [android.media.FaceDetector]
 * - Computes a normalized 64-feature spatial luminance, gradient, and skin-chroma signature vector
 * - Matches live frames against enrolled [FamilyIdentityEntity] records using cosine similarity
 * - Triggers audible & visual security alarm when Alarm Guard Mode is armed and an unknown person appears
 */
object FamilyFaceGuardEngine {

    private const val FEATURE_GRID = 4 // 4x4 cells * 4 features = 64 floats
    const val MATCH_THRESHOLD = 0.885f

    private var activeToneGenerator: ToneGenerator? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun saveEnrolledPhoto(context: Context, bitmap: Bitmap, identityId: String): String {
        val dir = File(context.applicationContext.filesDir, "family_faces").apply { mkdirs() }
        val file = File(dir, "$identityId.jpg")
        val scaled = scaleForStorage(bitmap, 480)
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        return file.absolutePath
    }

    /**
     * Extracts a deterministic 64-float normalized embedding CSV from the detected face region
     * (or central portrait crop if no bounding box is returned on static photos).
     */
    fun extractFaceEmbeddingCsv(bitmap: Bitmap): String {
        val vector = extractFaceVector(bitmap)
        return vector.joinToString(",") { String.format(Locale.US, "%.4f", it) }
    }

    fun hasDetectableFace(bitmap: Bitmap): Boolean {
        val rgb565 = toEvenRgb565(scaleForStorage(bitmap, 320))
        val detector = FaceDetector(rgb565.width, rgb565.height, 1)
        val faces = arrayOfNulls<FaceDetector.Face>(1)
        val count = detector.findFaces(rgb565, faces)
        return count > 0
    }

    fun evaluateLiveFrame(
        bitmap: Bitmap,
        enrolled: List<FamilyIdentityEntity>,
        alarmGuardArmed: Boolean,
        requireFacePresence: Boolean = true
    ): FaceScanOutcome {
        val hasFace = hasDetectableFace(bitmap)
        if (enrolled.isEmpty()) {
            return FaceScanOutcome.UnknownIntruder(
                bestConfidencePercent = 0,
                alarmTriggered = alarmGuardArmed,
                reason = if (hasFace) {
                    "Unknown person detected — family directory is empty."
                } else {
                    "No enrolled family member matched."
                }
            )
        }

        if (requireFacePresence && !hasFace && enrolled.isNotEmpty()) {
            // Still compute center-crop similarity as fallback for angled faces on low-end cameras
            val probe = extractFaceVector(bitmap)
            val (best, sim) = findBestMatch(probe, enrolled)
            if (best != null && sim >= 0.92f) {
                return FaceScanOutcome.Matched(best, (sim * 100f).toInt().coerceIn(50, 99))
            }
            return FaceScanOutcome.UnknownIntruder(
                bestConfidencePercent = (sim * 100f).toInt().coerceIn(0, 99),
                alarmTriggered = alarmGuardArmed,
                reason = "Unrecognized subject or unclear face — not matched in known list."
            )
        }

        val probe = extractFaceVector(bitmap)
        val (bestMatch, bestSim) = findBestMatch(probe, enrolled)
        val confidencePct = (bestSim * 100f).toInt().coerceIn(0, 99)

        return if (bestMatch != null && bestSim >= MATCH_THRESHOLD) {
            FaceScanOutcome.Matched(
                identity = bestMatch,
                confidencePercent = confidencePct
            )
        } else {
            FaceScanOutcome.UnknownIntruder(
                bestConfidencePercent = confidencePct,
                alarmTriggered = alarmGuardArmed,
                reason = "Unknown individual (similarity $confidencePct% < ${(MATCH_THRESHOLD * 100).toInt()}%)."
            )
        }
    }

    fun triggerSecurityAlarmTone() {
        stopSecurityAlarmTone()
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_ALARM, 95)
            activeToneGenerator = tg
            tg.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 4500)
            mainHandler.postDelayed({ stopSecurityAlarmTone() }, 4600L)
        }
    }

    fun stopSecurityAlarmTone() {
        runCatching {
            activeToneGenerator?.stopTone()
            activeToneGenerator?.release()
        }
        activeToneGenerator = null
    }

    internal fun findBestMatch(
        probe: FloatArray,
        enrolled: List<FamilyIdentityEntity>
    ): Pair<FamilyIdentityEntity?, Float> {
        var bestEntity: FamilyIdentityEntity? = null
        var bestSim = -1f
        for (item in enrolled) {
            val stored = parseEmbeddingCsv(item.embeddingCsv) ?: continue
            val sim = cosineSimilarity(probe, stored)
            if (sim > bestSim) {
                bestSim = sim
                bestEntity = item
            }
        }
        return bestEntity to bestSim.coerceIn(0f, 1f)
    }

    internal fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || a.size != b.size) return 0f
        var dot = 0f
        var normA = 0f
        var normB = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            normA += a[i] * a[i]
            normB += b[i] * b[i]
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom <= 1e-6f) 0f else (dot / denom).coerceIn(-1f, 1f)
    }

    private fun parseEmbeddingCsv(csv: String): FloatArray? {
        if (csv.isBlank()) return null
        val parts = csv.split(",")
        if (parts.isEmpty()) return null
        return FloatArray(parts.size) { idx ->
            parts[idx].toFloatOrNull() ?: 0f
        }
    }

    internal fun extractFaceVector(bitmap: Bitmap): FloatArray {
        val scaled = scaleForStorage(bitmap, 256)
        val rgb565 = toEvenRgb565(scaled)
        val detector = FaceDetector(rgb565.width, rgb565.height, 1)
        val faces = arrayOfNulls<FaceDetector.Face>(1)
        val count = detector.findFaces(rgb565, faces)

        val crop = if (count > 0 && faces[0] != null) {
            val face = faces[0]!!
            val mid = PointF()
            face.getMidPoint(mid)
            val eyeDist = face.eyesDistance().coerceAtLeast(scaled.width * 0.12f)
            val halfW = (eyeDist * 1.45f).toInt()
            val topOff = (eyeDist * 1.2f).toInt()
            val botOff = (eyeDist * 1.85f).toInt()
            val left = (mid.x - halfW).toInt().coerceIn(0, (scaled.width - 16).coerceAtLeast(0))
            val top = (mid.y - topOff).toInt().coerceIn(0, (scaled.height - 16).coerceAtLeast(0))
            val right = (mid.x + halfW).toInt().coerceIn(left + 8, scaled.width)
            val bottom = (mid.y + botOff).toInt().coerceIn(top + 8, scaled.height)
            Bitmap.createBitmap(scaled, left, top, (right - left).coerceAtLeast(8), (bottom - top).coerceAtLeast(8))
        } else {
            val marginX = (scaled.width * 0.18f).toInt()
            val marginY = (scaled.height * 0.14f).toInt()
            val cw = (scaled.width - marginX * 2).coerceAtLeast(8)
            val ch = (scaled.height - marginY * 2).coerceAtLeast(8)
            Bitmap.createBitmap(scaled, marginX.coerceAtMost(scaled.width - cw), marginY.coerceAtMost(scaled.height - ch), cw, ch)
        }

        val gridImg = Bitmap.createScaledBitmap(crop, 32, 32, true)
        val vector = FloatArray(FEATURE_GRID * FEATURE_GRID * 4)
        val cellSize = 32 / FEATURE_GRID

        var outIdx = 0
        for (gy in 0 until FEATURE_GRID) {
            for (gx in 0 until FEATURE_GRID) {
                var sumLum = 0f
                var sumGradX = 0f
                var sumGradY = 0f
                var sumWarmth = 0f
                var pixels = 0

                val startY = gy * cellSize
                val startX = gx * cellSize
                for (y in startY until startY + cellSize) {
                    for (x in startX until startX + cellSize) {
                        val p = gridImg.getPixel(x, y)
                        val r = Color.red(p) / 255f
                        val g = Color.green(p) / 255f
                        val b = Color.blue(p) / 255f
                        val lum = 0.299f * r + 0.587f * g + 0.114f * b
                        val pRight = gridImg.getPixel((x + 1).coerceAtMost(31), y)
                        val lumR = (0.299f * Color.red(pRight) + 0.587f * Color.green(pRight) + 0.114f * Color.blue(pRight)) / 255f
                        val pDown = gridImg.getPixel(x, (y + 1).coerceAtMost(31))
                        val lumD = (0.299f * Color.red(pDown) + 0.587f * Color.green(pDown) + 0.114f * Color.blue(pDown)) / 255f

                        sumLum += lum
                        sumGradX += abs(lum - lumR)
                        sumGradY += abs(lum - lumD)
                        sumWarmth += (r - b) * 0.5f + 0.5f
                        pixels++
                    }
                }
                val n = pixels.coerceAtLeast(1).toFloat()
                vector[outIdx++] = sumLum / n
                vector[outIdx++] = (sumGradX / n) * 2.5f
                vector[outIdx++] = (sumGradY / n) * 2.5f
                vector[outIdx++] = sumWarmth / n
            }
        }
        return l2Normalize(vector)
    }

    private fun l2Normalize(vec: FloatArray): FloatArray {
        var sq = 0f
        for (v in vec) sq += v * v
        val norm = sqrt(sq)
        if (norm <= 1e-6f) return vec
        return FloatArray(vec.size) { i -> vec[i] / norm }
    }

    private fun scaleForStorage(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * ratio).toInt().coerceAtLeast(16),
            (h * ratio).toInt().coerceAtLeast(16),
            true
        )
    }

    private fun toEvenRgb565(src: Bitmap): Bitmap {
        val w = if (src.width % 2 == 0) src.width else (src.width - 1).coerceAtLeast(2)
        val h = if (src.height % 2 == 0) src.height else (src.height - 1).coerceAtLeast(2)
        val cropped = if (w != src.width || h != src.height) {
            Bitmap.createBitmap(src, 0, 0, w, h)
        } else {
            src
        }
        return if (cropped.config == Bitmap.Config.RGB_565) {
            cropped
        } else {
            cropped.copy(Bitmap.Config.RGB_565, false)
        }
    }
}
