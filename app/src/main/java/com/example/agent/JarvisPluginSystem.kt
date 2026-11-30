package com.example.agent

import android.content.Context
import android.content.Intent
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Declarative plugin system (M52 / M29).
 *
 * Plugins are JSON manifests only — no code execution. A plugin declares
 * triggers and one action type ("open_app" | "web_search" | "message" |
 * "http_get"). Enabled plugins are exposed to the agent as [ToolDefinition]s
 * via [JarvisPluginManager.toToolDefinitions].
 */
data class JarvisPlugin(
    val id: String,
    val name: String,
    val description: String,
    val triggers: List<String>,
    val actionType: String,
    val actionValue: String,
    val enabled: Boolean
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("description", description)
        put("triggers", JSONArray(triggers))
        put("actionType", actionType)
        put("actionValue", actionValue)
        put("enabled", enabled)
    }

    companion object {
        fun fromJson(json: JSONObject): JarvisPlugin? = runCatching {
            JarvisPlugin(
                id = json.optString("id", "").ifBlank { UUID.randomUUID().toString() },
                name = json.getString("name"),
                description = json.optString("description", ""),
                triggers = json.optJSONArray("triggers")?.let { arr ->
                    (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
                } ?: emptyList(),
                actionType = json.optString("actionType", "message"),
                actionValue = json.optString("actionValue", ""),
                enabled = json.optBoolean("enabled", true)
            )
        }.getOrNull()
    }
}

class JarvisPluginManager(private val context: Context) {

    private val pluginsDir: File
        get() = File(context.filesDir, "jarvis_plugins").also { if (!it.exists()) it.mkdirs() }

    private fun fileFor(id: String): File {
        val safe = id.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { UUID.randomUUID().toString() }
        return File(pluginsDir, "$safe.json")
    }

    fun loadPlugins(): List<JarvisPlugin> = runCatching {
        val dir = pluginsDir
        if (!dir.exists()) return emptyList()
        dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.mapNotNull { file ->
                runCatching { JarvisPlugin.fromJson(JSONObject(file.readText())) }.getOrNull()
            }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }.getOrElse { emptyList() }

    fun savePlugin(plugin: JarvisPlugin) {
        runCatching {
            fileFor(plugin.id).writeText(plugin.toJson().toString(2))
        }
    }

    fun deletePlugin(id: String) {
        runCatching { fileFor(id).delete() }
    }

    fun addPluginFromJson(json: String): JarvisPlugin? {
        val parsed = runCatching { JarvisPlugin.fromJson(JSONObject(json)) }.getOrNull()
            ?: return null
        if (parsed.name.isBlank() || parsed.triggers.isEmpty()) return null
        val plugin = parsed.copy(id = parsed.id.ifBlank { UUID.randomUUID().toString() })
        savePlugin(plugin)
        return plugin
    }

    fun toToolDefinitions(plugins: List<JarvisPlugin>): List<ToolDefinition> =
        plugins.filter { it.enabled }.map { plugin ->
            ToolDefinition(
                name = "plugin_${plugin.id}",
                description = plugin.description.ifBlank { plugin.name },
                keywords = plugin.triggers,
                run = { executePlugin(plugin) }
            )
        }

    fun executePlugin(plugin: JarvisPlugin): String = runCatching {
        when (plugin.actionType) {
            "open_app" -> openApp(plugin.actionValue)
            "web_search" -> webSearch(plugin.actionValue)
            "message" -> plugin.actionValue.ifBlank { "Yes, Sir." }
            "http_get" -> httpGet(plugin.actionValue)
            else -> "I do not know how to run that plugin action, Sir."
        }
    }.getOrElse { "Sorry, Sir — that plugin failed: ${it.message ?: "unknown error"}" }

    private fun openApp(query: String): String {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = pm.queryIntentActivities(intent, 0)
        val found = matches.firstOrNull { info ->
            info.loadLabel(pm).toString().contains(query, ignoreCase = true)
        } ?: return "I could not find an app named $query, Sir."
        val label = found.loadLabel(pm).toString()
        val launch = pm.getLaunchIntentForPackage(found.activityInfo.packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return "I could not find an app named $query, Sir."
        context.startActivity(launch)
        return "Opening $label, Sir."
    }

    private fun httpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun webSearch(query: String): String {
        val url = "https://html.duckduckgo.com/html/?q=" +
            URLEncoder.encode(query, "UTF-8")
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android) Jarvis")
            .build()
        val html = httpClient().newCall(request).execute().use { response ->
            if (!response.isSuccessful) return "No results found, Sir."
            response.body?.string() ?: return "No results found, Sir."
        }
        val titleRegex = Regex(
            "<a[^>]*class=\"result__a\"[^>]*>(.*?)</a>",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
        )
        val titles = titleRegex.findAll(html)
            .map { it.groupValues[1].replace(Regex("<[^>]+>"), "").trim() }
            .map { it.replace("&amp;", "&").replace("&quot;", "\"").replace("&#x27;", "'") }
            .filter { it.isNotBlank() }
            .take(5)
            .toList()
        if (titles.isEmpty()) return "No results found, Sir."
        return titles.mapIndexed { index, title -> "${index + 1}. $title" }.joinToString("\n")
    }

    private fun httpGet(url: String): String {
        if (!url.startsWith("https://")) {
            return "I can only fetch secure (https) links, Sir."
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android) Jarvis")
            .build()
        return httpClient().newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                "That link returned an error (${response.code}), Sir."
            } else {
                (response.body?.string() ?: "").take(500).ifBlank { "That link returned nothing, Sir." }
            }
        }
    }
}

/**
 * SkillSpector — a simple static safety score for a declarative plugin.
 * No code is ever executed, so this only scores the manifest itself.
 */
object JarvisSkillSpector {

    fun scorePlugin(plugin: JarvisPlugin): Int {
        var score = 100
        if ((plugin.actionType == "http_get" || plugin.actionType == "web_search") &&
            plugin.actionValue.startsWith("http://")
        ) {
            score -= 20
        }
        if (plugin.triggers.size == 1 && plugin.triggers[0].trim().length < 4) score -= 10
        if (plugin.description.isBlank()) score -= 10
        if (plugin.actionValue.isBlank()) score -= 30
        return score.coerceIn(0, 100)
    }

    fun verdict(score: Int): String = when {
        score >= 80 -> "Safe"
        score >= 50 -> "Review"
        else -> "Risky"
    }

    fun scoreReasons(plugin: JarvisPlugin): List<String> {
        val reasons = mutableListOf<String>()
        if ((plugin.actionType == "http_get" || plugin.actionType == "web_search") &&
            plugin.actionValue.startsWith("http://")
        ) {
            reasons += "Uses insecure http:// instead of https (-20)."
        }
        if (plugin.triggers.size == 1 && plugin.triggers[0].trim().length < 4) {
            reasons += "Single very short trigger word — may fire by accident (-10)."
        }
        if (plugin.description.isBlank()) reasons += "No description (-10)."
        if (plugin.actionValue.isBlank()) reasons += "No action value set (-30)."
        if (reasons.isEmpty()) reasons += "No issues found."
        return reasons
    }
}
