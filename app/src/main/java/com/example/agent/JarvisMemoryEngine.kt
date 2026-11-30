package com.example.agent

import android.content.Context
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException

/**
 * Memory engine for Jarvis: capture facts the user asked to be remembered,
 * compress them, and inject the relevant ones into a prompt (RAG-lite).
 * Storage lives in [MemoryStore] (Room, on this phone only).
 */
class JarvisMemoryEngine(context: Context) {

    private val store = MemoryStore(context.applicationContext)

    /** Save a fact. Returns true when it was stored. */
    suspend fun captureFact(fact: String): Boolean {
        return store.remember(fact) != null
    }

    /** All stored facts, newest first. */
    suspend fun getAllFacts(): List<String> {
        return store.memories.first().map { it.fact }
    }

    /**
     * Dedupe facts case-insensitively and drop facts shorter than 3 chars.
     * Returns short lines (trimmed, capped at 200 chars).
     */
    suspend fun compressMemories(): List<String> {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<String>()
        for (fact in getAllFacts()) {
            val clean = fact.trim()
            if (clean.length < 3) continue
            if (!seen.add(clean.lowercase())) continue
            out.add(if (clean.length > 200) clean.take(197) + "..." else clean)
        }
        return out
    }

    /** Facts relevant to [prompt], best match first. */
    suspend fun injectRelevant(prompt: String, limit: Int = 3): List<String> {
        return store.findRelevant(prompt, limit).map { it.fact }
    }

    /** Facts as a JSON array of strings. */
    fun exportFactsJson(facts: List<String>): String {
        val array = JSONArray()
        facts.forEach { array.put(it) }
        return array.toString()
    }

    /** Facts in the facts.md backup format: one "- fact" line each. */
    fun exportFactsMarkdown(facts: List<String>): String {
        return facts.joinToString("\n") { "- $it" }
    }

    /**
     * Import facts from a JSON array of strings. Facts already stored
     * (case-insensitive) are skipped. Returns the number imported,
     * or -1 when the JSON cannot be parsed.
     */
    suspend fun importFactsJson(json: String): Int {
        val existing = getAllFacts().map { it.trim().lowercase() }.toMutableSet()
        return try {
            val array = JSONArray(json)
            var imported = 0
            for (i in 0 until array.length()) {
                val fact = array.optString(i).trim()
                if (fact.isBlank()) continue
                if (!existing.add(fact.lowercase())) continue
                if (store.remember(fact) != null) imported++
            }
            imported
        } catch (e: JSONException) {
            -1
        }
    }

    /** Keyword-based topic, English + Bangla. */
    fun topicOf(fact: String): String {
        val text = fact.lowercase()
        return when {
            containsAny(text, WORK) -> "work"
            containsAny(text, MONEY) -> "money"
            containsAny(text, HEALTH) -> "health"
            containsAny(text, FAMILY) -> "family"
            containsAny(text, TECH) -> "tech"
            containsAny(text, FOOD) -> "food"
            else -> "personal"
        }
    }

    data class RagMetrics(
        val retrievedCount: Int,
        val faithfulnessPct: Int,
        val relevancePct: Int
    )

    /**
     * Retrieval quality for one Q&A pair. Faithfulness = % of retrieved-fact
     * keywords present in the answer; relevance = % of prompt keywords
     * present in the retrieved facts. Both are 100 when nothing was retrieved.
     */
    suspend fun retrievalMetrics(prompt: String, answer: String): RagMetrics {
        val retrieved = store.findRelevant(prompt)
        if (retrieved.isEmpty()) return RagMetrics(0, 100, 100)
        val factKeywords = retrieved.flatMap { tokenize(it.fact) }.toSet()
        val answerTokens = tokenize(answer)
        val promptTokens = tokenize(prompt)
        val retrievedTokens = factKeywords
        val faithfulness = if (factKeywords.isEmpty()) 100
            else factKeywords.count { it in answerTokens } * 100 / factKeywords.size
        val relevance = if (promptTokens.isEmpty()) 100
            else promptTokens.count { it in retrievedTokens } * 100 / promptTokens.size
        return RagMetrics(retrieved.size, faithfulness, relevance)
    }

    private fun tokenize(text: String): Set<String> =
        text.lowercase()
            .split(Regex("[^\\p{L}0-9]+"))
            .filter { it.length >= 2 }
            .toSet()

    private fun containsAny(text: String, keywords: List<String>): Boolean =
        keywords.any { it in text }

    companion object {
        private val WORK = listOf(
            "work", "job", "office", "boss", "meeting", "project", "deadline",
            "কাজ", "চাকরি", "অফিস", "মিটিং", "প্রজেক্ট"
        )
        private val MONEY = listOf(
            "money", "taka", "salary", "price", "bank", "payment", "bill",
            "টাকা", "বেতন", "দাম", "ব্যাংক", "বিল"
        )
        private val HEALTH = listOf(
            "health", "doctor", "medicine", "sick", "gym", "exercise", "sleep",
            "স্বাস্থ্য", "ডাক্তার", "ঔষধ", "ওষুধ", "জিম", "ঘুম"
        )
        private val FAMILY = listOf(
            "family", "mother", "father", "brother", "sister", "wife",
            "son", "daughter", "friend",
            "মা", "বাবা", "ভাই", "বোন", "পরিবার", "বন্ধু"
        )
        private val TECH = listOf(
            "phone", "app", "computer", "wifi", "password", "jarvis",
            "ফোন", "অ্যাপ", "কম্পিউটার", "পাসওয়ার্ড"
        )
        private val FOOD = listOf(
            "food", "eat", "restaurant", "cook", "recipe",
            "খাবার", "রেস্টুরেন্ট", "রান্না"
        )
    }
}
