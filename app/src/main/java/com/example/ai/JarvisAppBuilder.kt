package com.example.ai

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log

/**
 * P2-18 — App building, full flow (Arafat's priority).
 *
 * Flow: prompt → Gemini API writes the code → **live-connected preview**
 * (the generated app loads live in the app's WebView, and the AI Studio
 * project link stays attached so the work continues in AI Studio Build —
 * never a detached one-off file) → deploy link via the builder bases.
 *
 * Google AI Studio Build is the PRIMARY base. v0, Bolt, Lovable and Replit
 * are connected bases Sir can open the same idea with.
 *
 * No API key is written in code: the Gemini key comes from Settings only.
 * A native Android APK is NOT produced here — AI Studio Build is the only
 * path to a real Android output, and it happens in AI Studio itself
 * (see [AI_STUDIO_BUILD_URL]).
 */
data class BuilderBase(
    val name: String,
    val url: String,
    val note: String
)

data class BuiltAppResult(
    /** Complete single-file HTML for the live in-app preview. */
    val html: String,
    /** Short reviewable spec (What → How → Steps) shown before the preview. */
    val spec: String,
    /** Google AI Studio Build — continue / deploy the project here. */
    val aiStudioUrl: String,
    /** All connected builder bases, AI Studio Build first. */
    val bases: List<BuilderBase>,
    /** One-line note explaining how the preview stays connected. */
    val previewNote: String
)

class JarvisAppBuilder {

    /**
     * Builds an app from a plain-language prompt.
     * 1) Asks Gemini (user's own key) for a short spec + the full code.
     * 2) Returns the code for the live-connected WebView preview together
     *    with the AI Studio Build project link and the other builder bases.
     */
    suspend fun buildApp(
        prompt: String,
        geminiApiKey: String?,
        onProgress: (String) -> Unit = {}
    ): Result<BuiltAppResult> {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            return Result.failure(
                IllegalStateException("Sorry, Sir — tell me what app to build first.")
            )
        }
        val key = geminiApiKey?.trim().orEmpty()
        if (key.isEmpty()) {
            return Result.failure(
                IllegalStateException(
                    "Sorry, Sir — building apps needs your Gemini API key. Add it in Settings, Multi-AI keys, and ask again."
                )
            )
        }
        return try {
            onProgress("Writing the app spec…")
            val ask = buildString {
                appendLine("You are an expert app builder. The user wants this app:")
                appendLine(cleanPrompt)
                appendLine()
                appendLine("Reply in exactly two parts, in this order:")
                appendLine("PART 1 — a short spec: What (one line), How (one line), Steps (numbered, at most 5).")
                appendLine("PART 2 — on its own line write exactly: ---CODE---")
                appendLine("PART 3 — the COMPLETE single-file HTML5 + CSS3 + JavaScript app (mobile-responsive, PWA meta tags included), starting with <!DOCTYPE html> and ending with </html>. No markdown fences, no extra text after the code.")
            }
            val reply = GeminiApiClient().chat(ask, key)
                ?: return Result.failure(
                    IllegalStateException("Sorry, Sir — the app builder did not answer. Please check your connection and try again.")
                )
            onProgress("Wiring the live preview…")
            val marker = "---CODE---"
            val markerIdx = reply.indexOf(marker)
            val spec = if (markerIdx >= 0) reply.substring(0, markerIdx).trim() else ""
            var code = if (markerIdx >= 0) reply.substring(markerIdx + marker.length).trim() else reply.trim()
            code = code
                .removePrefix("```html")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            if (!code.contains("<html", ignoreCase = true) && !code.contains("<!doctype", ignoreCase = true)) {
                return Result.failure(
                    IllegalStateException("Sorry, Sir — the app code came back empty. Please try again with a little more detail.")
                )
            }
            val finalSpec = spec.ifBlank {
                "What: $cleanPrompt\nHow: Single-file web app built with the Gemini brain.\nSteps:\n1. Preview it live here.\n2. Continue it in AI Studio Build.\n3. Tell me what to change."
            }
            Result.success(
                BuiltAppResult(
                    html = code,
                    spec = finalSpec,
                    aiStudioUrl = AI_STUDIO_BUILD_URL,
                    bases = ALL_BUILDER_BASES,
                    previewNote = "Live preview stays connected: it runs in this app and the AI Studio Build project link stays attached, so you can keep building it there."
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "App build failed", e)
            Result.failure(
                IllegalStateException("Sorry, Sir — I could not build that app. Please try again.")
            )
        }
    }

    /** Opens one of the builder bases in the browser. */
    fun openBuilderIntent(context: Context, base: BuilderBase): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse(base.url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        private const val TAG = "JarvisAppBuilder"

        /** Google AI Studio Build — the primary base for building apps. */
        const val AI_STUDIO_BUILD_URL = "https://aistudio.google.com/apps"

        /** All connected bases, primary first. */
        val ALL_BUILDER_BASES: List<BuilderBase> = listOf(
            BuilderBase(
                name = "Google AI Studio Build",
                url = AI_STUDIO_BUILD_URL,
                note = "Primary base — prompt to app, preview, and deploy; the only path to a real Android output."
            ),
            BuilderBase(
                name = "v0",
                url = "https://v0.dev",
                note = "Vercel's prompt-to-UI builder — polished web apps from a description."
            ),
            BuilderBase(
                name = "Bolt",
                url = "https://bolt.new",
                note = "StackBlitz's in-browser builder — full-stack web apps with live preview."
            ),
            BuilderBase(
                name = "Lovable",
                url = "https://lovable.dev",
                note = "Prompt-to-web-app builder with live preview and one-click deploy."
            ),
            BuilderBase(
                name = "Replit",
                url = "https://replit.com",
                note = "Online IDE + AI Agent — build, run and host apps from the browser."
            )
        )
    }
}
