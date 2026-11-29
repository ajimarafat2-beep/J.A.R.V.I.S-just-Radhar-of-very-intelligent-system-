package com.example.agent

import android.content.Context

/**
 * Slice C — MCP-style tool registry (P1-3).
 *
 * The single place where "Jarvis can do X on this phone" lives. Slice A calls
 * [init] once at app start and [tryHandle] for every user message before (or
 * instead of) the AI brain: if the text matches a tool keyword, the tool runs
 * and its answer string is returned; otherwise null and the brain answers.
 *
 * Contract (exact — Slice A calls these):
 * - `JarvisToolRegistry.init(appContext)`
 * - `JarvisToolRegistry.tryHandle(text): String?`
 *
 * Rules: only the user's own phone, only what the user asked for, white-hat
 * only. Tools never run on their own — only from an explicit user message.
 */
data class ToolDefinition(
    val name: String,
    val description: String,
    val keywords: List<String>,
    val run: (Map<String, String>) -> String
)

object JarvisToolRegistry {

    @Volatile
    private var appContext: Context? = null

    private val tools = mutableListOf<ToolDefinition>()

    fun init(appContext: Context) {
        this.appContext = appContext.applicationContext
        tools.clear()
        tools += JarvisPhoneTools.allTools(appContext.applicationContext)
        tools += JarvisAccessibilityActions.toolDefinitions(appContext.applicationContext)
    }

    fun register(tool: ToolDefinition) {
        if (tools.none { it.name == tool.name }) {
            tools += tool
        }
    }

    fun allTools(): List<ToolDefinition> = tools.toList()

    /**
     * If [text] matches a tool keyword, runs that tool and returns its answer.
     * Returns null when no tool matches, so the caller falls through to the
     * AI brain. A matched tool that fails returns a short plain-language
     * failure message (not null) — the failure itself is the answer.
     */
    fun tryHandle(text: String): String? {
        val clean = text.trim()
        if (clean.isEmpty()) return null
        val lower = clean.lowercase()
        // Longest keyword first so "send sms to" beats a bare "sms".
        val match = tools
            .flatMap { tool -> tool.keywords.map { keyword -> keyword to tool } }
            .filter { (keyword, _) -> keyword.isNotBlank() && lower.contains(keyword.lowercase()) }
            .maxByOrNull { (keyword, _) -> keyword.length }
            ?.second
            ?: return null
        return runCatching {
            match.run(mapOf("text" to clean, "query" to clean))
        }.getOrElse {
            "Sorry, Sir — I tried to do that but it did not work. ${it.message ?: ""}".trim()
        }
    }
}
