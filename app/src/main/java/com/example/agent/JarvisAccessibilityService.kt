package com.example.agent

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.control.JarvisAccessibilityService as ControlAccessibilityService

/**
 * Slice C — agent-facing Accessibility actions (P2-2 / P2-3).
 *
 * NOTE: the real AccessibilityService already exists and is already declared
 * in AndroidManifest.xml as `.control.JarvisAccessibilityService` — it does
 * the tap / swipe / number-overlay / form-fill work and exposes a static
 * companion API. Declaring a second accessibility service here would put
 * two "J.A.R.V.I.S" entries in the phone's Accessibility settings and fight
 * over the same gestures, so this file deliberately does NOT declare another
 * service. It is the command layer Slice A and the tool registry call:
 * plain-language commands in, one-line answers out.
 *
 * Only the user's own phone, only what the user asked for. If the service
 * is off, every call answers with how to turn it on instead of failing
 * silently.
 */
object JarvisAccessibilityActions {

    fun isEnabled(context: Context): Boolean {
        if (!ControlAccessibilityService.isConnected.value) {
            // Fall back to the system list in case the service has not
            // published its connected state yet.
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
            val want = context.packageName + "/.control.JarvisAccessibilityService"
            return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any { it.resolveInfo.serviceInfo.name == "com.example.control.JarvisAccessibilityService" ||
                    it.id.contains(want, ignoreCase = true) }
        }
        return true
    }

    fun openAccessibilitySettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun needsService(): String? =
        if (ControlAccessibilityService.isConnected.value) null
        else "Jarvis's accessibility service is off, Sir — turn it on in " +
            "Settings > Accessibility > J.A.R.V.I.S Phone Control, then ask again."

    fun showNumberLabels(): String {
        needsService()?.let { return it }
        val count = ControlAccessibilityService.showNumberedTapGrid()
        return if (count > 0) {
            "Showing $count numbered buttons, Sir — say \"Tap 7\" to press one."
        } else {
            "I could not find any tappable buttons on this screen, Sir."
        }
    }

    fun hideNumberLabels(): String {
        ControlAccessibilityService.hideNumberedTapGrid()
        return "Number labels hidden, Sir."
    }

    fun tapNumber(number: Int): String {
        needsService()?.let { return it }
        return if (ControlAccessibilityService.tapNumberedElement(number)) {
            "Tapped $number, Sir."
        } else {
            "I could not find button $number, Sir."
        }
    }

    fun tapText(query: String): String {
        needsService()?.let { return it }
        return if (ControlAccessibilityService.clickElementByText(query)) {
            "Tapped \"$query\", Sir."
        } else {
            "I could not find \"$query\" on this screen, Sir."
        }
    }

    fun tapAt(xFraction: Float, yFraction: Float): Boolean =
        ControlAccessibilityService.performTapAt(xFraction, yFraction)

    fun scrollDown(): String {
        needsService()?.let { return it }
        return if (ControlAccessibilityService.performScroll(true)) {
            "Scrolled down, Sir."
        } else {
            "I could not scroll this screen, Sir."
        }
    }

    fun scrollUp(): String {
        needsService()?.let { return it }
        return if (ControlAccessibilityService.performScroll(false)) {
            "Scrolled up, Sir."
        } else {
            "I could not scroll this screen, Sir."
        }
    }

    fun goBack(): String =
        if (ControlAccessibilityService.performBack()) "Going back, Sir."
        else "I could not go back, Sir."

    fun goHome(): String =
        if (ControlAccessibilityService.performHome()) "Going home, Sir."
        else "I could not go home, Sir."

    fun fillFocusedField(text: String): String {
        needsService()?.let { return it }
        return if (ControlAccessibilityService.inputTextIntoFocusedField(text)) {
            "Typed it in, Sir."
        } else {
            "No text field is focused, Sir — tap the field first, then tell me what to type."
        }
    }

    fun takeScreenshot(): Boolean = ControlAccessibilityService.performTakeScreenshot()

    /**
     * Plain-language accessibility commands, e.g. "Tap 7", "show numbers",
     * "scroll down", "type hello". Returns an answer string, or null when
     * the text is not an accessibility command.
     */
    fun handleCommand(text: String): String? {
        val lower = text.trim().lowercase()
        val tapNumber = Regex("^tap\\s+(\\d{1,3})$").find(lower)
        if (tapNumber != null) {
            return tapNumber.groupValues[1].toIntOrNull()?.let { tapNumber(it) }
        }
        return when {
            lower == "show numbers" || lower == "show number labels" || lower == "number the buttons" ->
                showNumberLabels()
            lower == "hide numbers" || lower == "hide number labels" ->
                hideNumberLabels()
            lower.startsWith("tap ") && lower.length > 4 ->
                tapText(text.trim().substringAfter("tap ", "").trim())
            lower == "scroll down" || lower == "swipe down" -> scrollDown()
            lower == "scroll up" || lower == "swipe up" -> scrollUp()
            lower == "go back" || lower == "back" -> goBack()
            lower == "go home" || lower == "home screen" -> goHome()
            lower.startsWith("type ") ->
                fillFocusedField(text.trim().substringAfter("type ", "").trim())
            else -> null
        }
    }

    /** Tool-registry entries so Slice A can reach these through tryHandle. */
    fun toolDefinitions(context: Context): List<ToolDefinition> = listOf(
        ToolDefinition(
            name = "show_number_labels",
            description = "Show numbered labels on every tappable button (\"Tap 7\").",
            keywords = listOf("show numbers", "show number labels", "number the buttons"),
            run = { showNumberLabels() }
        ),
        ToolDefinition(
            name = "tap_number",
            description = "Tap a numbered button shown by the number labels.",
            keywords = listOf("tap 1", "tap 2", "tap 3", "tap 4", "tap 5", "tap 6", "tap 7",
                "tap 8", "tap 9", "tap 10"),
            run = { args -> handleCommand(args["text"] ?: "") ?: "Which number, Sir?" }
        ),
        ToolDefinition(
            name = "accessibility_scroll",
            description = "Scroll the current screen up or down.",
            keywords = listOf("scroll down", "scroll up", "swipe down", "swipe up"),
            run = { args -> handleCommand(args["text"] ?: "") ?: "Scroll where, Sir?" }
        ),
        ToolDefinition(
            name = "accessibility_type",
            description = "Type text into the focused field.",
            keywords = listOf("type "),
            run = { args -> handleCommand(args["text"] ?: "") ?: "What should I type, Sir?" }
        ),
        ToolDefinition(
            name = "accessibility_back_home",
            description = "Go back or go to the home screen.",
            keywords = listOf("go back", "go home"),
            run = { args -> handleCommand(args["text"] ?: "") ?: "Back or home, Sir?" }
        )
    )
}
