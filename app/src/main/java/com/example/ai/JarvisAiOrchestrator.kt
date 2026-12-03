package com.example.ai

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.CalendarContract
import android.util.Log
import com.example.agent.JarvisToolRegistry
import com.example.settings.AppLanguage
import com.example.settings.JarvisSettings
import com.google.firebase.Firebase
import com.google.firebase.ai.Chat
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

enum class AiEngineRoute(val displayName: String, val badgeLabel: String) {
    GEMINI_CONVERSATION("J.A.R.V.I.S Neural Core • Conversational", "J.A.R.V.I.S Core"),
    GEMINI_RESEARCH("J.A.R.V.I.S Super-AI • Web Search & Code", "Search & Code"),
    GEMINI_VISION("J.A.R.V.I.S Vision • Privacy-Safe Analysis", "J.A.R.V.I.S Vision"),
    NANO_BANANA_IMAGE("J.A.R.V.I.S Media Studio • Image Gen", "J.A.R.V.I.S Image"),
    GEMINI_AUDIO_STUDIO("J.A.R.V.I.S Audio Studio • Neural Voice", "J.A.R.V.I.S Audio"),
    GEMINI_VIDEO_STUDIO("J.A.R.V.I.S Video Director • MP4 Studio", "J.A.R.V.I.S Video"),
    WEB_ARCHITECT("J.A.R.V.I.S Web & PWA Architect", "Web Architect"),
    APP_BUILDER("J.A.R.V.I.S App Builder • AI Studio Build", "App Builder"),
    SPEC_REVIEW("J.A.R.V.I.S Spec First • Reviewable Plan", "Spec Review"),
    LIVE_DISCOVERY("J.A.R.V.I.S Live Web • App & Price Finder", "Live Web"),
    SECURITY_SENTINEL("J.A.R.V.I.S Security Sentinel", "Security Shield"),
    LOCAL_OFFLINE_NLP("J.A.R.V.I.S Offline Core • On-Device", "Offline Core")
}

sealed interface StreamChatEvent {
    data class Chunk(
        val accumulatedText: String,
        val route: AiEngineRoute,
        val groundingLinks: List<Pair<String, String>> = emptyList()
    ) : StreamChatEvent

    data class Complete(
        val fullText: String,
        val route: AiEngineRoute,
        val groundingLinks: List<Pair<String, String>> = emptyList()
    ) : StreamChatEvent

    data class Error(val message: String, val route: AiEngineRoute) : StreamChatEvent
}

/** P2-16 — multi-agent team roles: one agent researches, one drives the phone, one writes. */
enum class SubAgentRole(val label: String) {
    RESEARCHER("Researcher"),
    DEVICE("Device"),
    WRITER("Writer")
}

data class SubAgentStep(
    val role: SubAgentRole,
    val task: String
) {
    /** One-line "Role: task" form, ready for the Agent board's `agentSteps`. */
    override fun toString(): String = "${role.label}: $task"
}

data class AgentPlannedStep(
    val toolName: String,
    val argument: String
)

data class AgentExecutionPlan(
    val isAgentTask: Boolean,
    val planSummary: String,
    val steps: List<AgentPlannedStep>
)

data class GeneratedAudioResult(
    val audioFile: File,
    val rawPcmOrAudioBytes: ByteArray,
    val mimeType: String,
    val voiceName: String,
    val durationSeconds: Int
)

data class GeneratedVideoResult(
    val videoFile: File,
    val thumbnail: Bitmap,
    val title: String,
    val summary: String,
    val voiceName: String,
    val durationSeconds: Int
)

/**
 * Multi-AI Orchestrator powered by Firebase AI Logic (`Firebase.ai`).
 * Unifies:
 * - Fast Conversational Core (`gemini-3.5-flash-lite` / `gemini-3.8-flash`)
 * - Super-AI Grounded Research (`Tool.googleSearch()`, `Tool.urlContext()`, `Tool.codeExecution()`)
 * - Image Gen & Editing (`gemini-nano-banana-2.1`)
 * - Neural Audio / TTS Generation (`gemini-3.1-flash-tts-preview` with `ResponseModality.AUDIO` & `SpeechConfig`)
 * - Multi-Scene AI Video Director & H.264/AAC `.mp4` Composer (`gemini-3.8-flash` + `gemini-nano-banana-2.1` + `gemini-3.1-flash-tts-preview`)
 * - Autonomous Device Agent Tool Planner
 */
class JarvisAiOrchestrator {

    private val conversationalModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content { text(JARVIS_SYSTEM_INSTRUCTION) }
        )
    }

    private val fastConversationalModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = content { text(JARVIS_SYSTEM_INSTRUCTION) }
        )
    }

    private val deepResearchModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            tools = listOf(
                Tool.googleSearch(),
                Tool.urlContext(),
                Tool.codeExecution()
            ),
            systemInstruction = content { text(SUPER_AI_RESEARCH_INSTRUCTION) }
        )
    }

    private val visionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content { text(VISION_PRIVACY_INSTRUCTION) }
        )
    }

    private val webArchitectModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content { text(WEB_ARCHITECT_INSTRUCTION) }
        )
    }

    private val imageGenModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val storyboardSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Cinematic short video title"),
            "narration" to Schema.string(description = "Crisp 1-2 sentence voiceover narration matching the user's language"),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "imagePrompt" to Schema.string(description = "Vivid English visual art prompt for this video scene"),
                        "caption" to Schema.string(description = "Short 3-7 word cinematic subtitle shown in this scene")
                    )
                ),
                description = "Exactly 3 ordered visual storyboard scenes"
            )
        )
    )

    private val videoDirectorModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = storyboardSchema
            },
            systemInstruction = content {
                text("You are J.A.R.V.I.S Film Director. Plan exactly 3 coherent visual scenes and a crisp narration script.")
            }
        )
    }

    private val agentPlanSchema = Schema.obj(
        properties = mapOf(
            "isAgentTask" to Schema.boolean(description = "True if user requests device/security/app/screen automation"),
            "planSummary" to Schema.string(description = "Short 1-line summary of the autonomous action plan"),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "toolName" to Schema.enumeration(
                            values = listOf(
                                "scan_phone_security",
                                "delete_threat_app",
                                "toggle_flashlight",
                                "set_brightness",
                                "set_ringer_mode",
                                "adjust_volume",
                                "set_quick_timer",
                                "open_app",
                                "smart_home_command",
                                "scan_wifi",
                                "scan_bluetooth",
                                "get_device_telemetry",
                                "global_phone_navigation",
                                "click_screen_element",
                                "type_on_screen",
                                "read_screen",
                                "decode_website",
                                "analyze_scam",
                                "open_screen"
                            ),
                            description = "Exact Android agent tool identifier"
                        ),
                        "argument" to Schema.string(description = "Argument value for the tool")
                    )
                ),
                description = "Ordered list of device tools to execute autonomously"
            )
        )
    )

    private val agentPlannerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = agentPlanSchema
            },
            systemInstruction = content { text(AGENT_PLANNER_INSTRUCTION) }
        )
    }

    private var chatSession: Chat? = null
    private var fastChatSession: Chat? = null
    private val conversationLog = mutableListOf<Content>()

    /**
     * Shared-contract cache for Slice C's [JarvisToolRegistry]: `selectRoute`
     * runs first and may already call `tryHandle`; `streamConversation`
     * reuses that cached answer for the same prompt instead of calling the
     * tool a second time (a tool must never run twice for one message).
     */
    private var lastToolPrompt: String? = null
    private var lastToolAnswer: String? = null

    private fun tryToolRegistry(prompt: String): String? {
        if (prompt == lastToolPrompt) return lastToolAnswer
        val answer = runCatching { JarvisToolRegistry.tryHandle(prompt) }.getOrNull()
        lastToolPrompt = prompt
        lastToolAnswer = answer
        return answer
    }

    fun warmUpModels() {
        runCatching {
            fastConversationalModel
            agentPlannerModel
        }
    }

    fun resetConversationMemory() {
        chatSession = null
        fastChatSession = null
        conversationLog.clear()
    }

    /**
     * B8 — NARROW device-goal detection (was a wide keyword regex that stole
     * ordinary chat: "write a poem", "open question", "what's on TV" all
     * went to the agent planner). A prompt is a device goal ONLY when it
     * carries an explicit device action AND its target:
     * - an action verb (turn/switch/set/toggle/open/launch/call/...) plus a
     *   concrete phone target (flashlight, wifi, an app name, a number...),
     * - or a scan/security/uninstall command, a timer, or a play-music
     *   command ("play <song>").
     * Creative and ordinary questions — "write a poem", "open question",
     * "what's on TV", "tell me about the TV show" — are NOT device goals
     * and go to the AI brain instead.
     */
    fun looksLikeDeviceOrAgentGoal(prompt: String): Boolean {
        val lower = prompt.lowercase()
        // Greetings are conversation, never a device goal — the agent planner
        // must not run for "hi" (it once opened a random app for a greeting).
        // Mirror of OfflineActionEngine.isConversationalOnly — keep both in sync.
        val stripped = lower.trim().trimEnd('.', '!', '?', '।', ',')
        if (stripped in setOf(
            "hi", "hii", "hiii", "hello", "hey", "hiya", "yo",
            "good morning", "good afternoon", "good evening", "good night",
            "salam", "সালাম", "আসসালামু আলাইকুম", "হাই", "হ্যালো", "হেলো",
            "নমস্কার", "কেমন আছো", "how are you", "thank you", "thanks", "ধন্যবাদ"
        )) return false
        // "open/launch X" only counts when X looks like an app, not a
        // conversation topic ("open question", "open mind", "open discussion").
        val openAppExcluded = setOf(
            "question", "questions", "mind", "discussion", "debate", "topic",
            "conversation", "chat", "book", "door", "window", "letter", "email",
            "file", "link", "page", "tab", "up"
        )
        val openMatch = Regex("\\b(open|launch|start|খোলো|ওপেন)\\s+(?:the\\s+|a\\s+|an\\s+)?([a-z\\u0980-\\u09FF]+)")
            .find(lower)
        if (openMatch != null) {
            val target = openMatch.groupValues[2]
            if (target !in openAppExcluded) return true
        }
        // Explicit device action + target. Each pattern needs BOTH a verb
        // and its target, so bare nouns ("tv", "light", "screen") never match.
        val deviceActionPatterns = listOf(
            // Phone scan / security / uninstall — explicit commands.
            Regex("\\b(scan|check)\\b.{0,30}\\b(phone|device|virus|malware|security|threat)\\b"),
            Regex("\\b(virus|malware|threat|security|shield)\\b.{0,20}\\b(scan|check|remove|delete|found)\\b"),
            Regex("\\b(uninstall)\\b"),
            Regex("\\b(delete|remove)\\b.{0,20}\\b(app|application)\\b"),            Regex("(ভাইরাস|স্ক্যান|সিকিউর|থ্রেট).{0,20}(স্ক্যান|চেক|খুঁজে|মুছে|ডিলিট)"),
            // Flashlight / torch — needs an on/off verb.
            Regex("\\b(turn|switch|enable|disable)\\b.{0,15}\\b(flashlight|torch)\\b"),
            Regex("\\b(flashlight|torch)\\b.{0,10}\\b(on|off)\\b"),
            Regex("(টর্চ|ফ্ল্যাশলাইট).{0,15}(জ্বালাও|জ্বালো|নেভাও|বন্ধ|চালু)"),
            // Brightness / volume / ringer — needs a set/adjust verb or "my" + status.
            Regex("\\b(set|adjust|increase|decrease|turn|raise|lower)\\b.{0,20}\\b(brightness|volume|ringer|sound)\\b"),
            Regex("\\b(brightness|volume)\\b.{0,10}\\b(to|up|down|\\d)"),
            Regex("\\b(silent|vibrate|mute|unmute)\\b.{0,10}\\b(mode|on|off)\\b"),
            Regex("\\b(put|set|turn|switch)\\b.{0,15}\\b(silent|vibrate|mute|dnd|do not disturb)\\b"),            Regex("(ব্রাইটনেস|ভলিউম|সাইলেন্ট).{0,15}(বাড়াও|কমাও|সেট|চালু|বন্ধ)"),
            // Connectivity toggles.
            Regex("\\b(turn|switch|enable|disable)\\b.{0,15}\\b(wifi|wi-fi|bluetooth|mobile data|airplane mode|hotspot)\\b"),
            Regex("\\b(wifi|wi-fi|bluetooth)\\b.{0,10}\\b(on|off)\\b"),
            // Timer — needs a duration.
            Regex("\\b(set|start)\\b.{0,25}\\b(timer)\\b.{0,15}\\d"),
            Regex("\\b(timer)\\b.{0,15}\\bfor\\b.{0,15}\\d"),
            Regex("(টাইমার).{0,15}\\d"),
            // Battery / storage / RAM status — needs a device/status context word.
            Regex("\\b(my|phone|device|check|show|how)\\b.{0,20}\\b(battery|ram|storage)\\b"),
            Regex("\\b(battery|storage|ram)\\b.{0,15}\\b(level|status|left|percent|%|full|low)\\b"),
            Regex("(ব্যাটারি|স্টোরেজ|র‍্যাম).{0,15}(কত|অবস্থা|চেক|দেখাও|স্ট্যাটাস)"),
            // Screenshot / lock / navigation — explicit verbs only.
            Regex("\\b(take|snap|capture)\\b.{0,15}\\b(screenshot)\\b"),
            Regex("\\b(lock|unlock)\\b.{0,15}\\b(phone|screen|device)\\b"),
            Regex("\\b(go|navigate|press)\\b.{0,15}\\b(back|home|recents)\\b"),
            Regex("\\b(screenshot|স্ক্রিনশট)\\b.{0,10}(নাও|তোলো|নিন)"),
            // Calls & messages — needs a contact/number target.
            Regex("\\b(call|dial|text|message|sms|whatsapp)\\b.{0,30}\\b([a-z\\u0980-\\u09FF]+|\\+?\\d{6,})\\b"),
            Regex("(কল|ফোন|মেসেজ|এসএমএস).{0,20}(করো|দাও|পাঠাও)"),
            // Play music — "play <song>" with a song/music target (P1-12).
            Regex("\\bplay\\b.{0,60}\\b(song|music|gaan|গান|album|playlist)\\b"),
            Regex("\\bplay\\b\\s+\\S+\\s+\\bon\\b\\s+(youtube music|spotify|music)\\b"),
            Regex("(গান|মিউজিক).{0,20}(চালাও|বাজাও|প্লে)"),
            // Smart home — verb + device.
            Regex("\\b(turn|switch)\\b.{0,15}\\b(on|off)\\b.{0,15}\\b(tv|ac|fan|light|lights|fridge|washing machine)\\b"),
            Regex("\\b(set|adjust)\\b.{0,20}\\b(ac|fan|tv)\\b"),
            // Camera.
            Regex("\\b(open|take|snap)\\b.{0,15}\\b(camera|photo|picture|selfie)\\b"),
            Regex("(ক্যামেরা|ছবি).{0,15}(খোলো|তোলো|চালু)")
        )
        return deviceActionPatterns.any { it.containsMatchIn(lower) }
    }

    private fun isComplexReasoningPrompt(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return prompt.length > 260 || Regex(
            "(explain in detail|step by step|write code|kotlin|python|algorithm|architecture|compare|essay|research|analyze deeply|বিস্তারিত|কোড লিখ)"
        ).containsMatchIn(lower)
    }

    private fun isSuperAiResearchPrompt(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return Regex(
            "(latest news|today's news|current weather|live score|stock price|research |fact check|summarize https?://|calculate|solve equation|run python|code execution|who won|what happened today|আজকের খবর|সর্বশেষ|আবহাওয়া|গবেষণা)"
        ).containsMatchIn(lower)
    }

    fun selectRoute(prompt: String, hasImage: Boolean): AiEngineRoute {
        val lower = prompt.lowercase()
        // Shared contract (Slice C): a registered phone tool may already
        // answer this message. It is handled in streamConversation; here we
        // only record the call (cached — the tool runs once) and route the
        // message to plain conversation so the tool answer is streamed.
        if (tryToolRegistry(prompt) != null) return AiEngineRoute.GEMINI_CONVERSATION
        return when {
            hasImage -> AiEngineRoute.GEMINI_VISION
            Regex("(generate video|create video|make video|video of|ভিডিও বানাও|ভিডিও তৈরি|ভিডিও জেনারেট)").containsMatchIn(lower) ->
                AiEngineRoute.GEMINI_VIDEO_STUDIO
            Regex("(generate audio|create audio|make audio|generate voice|tts audio|voiceover|podcast|অডিও বানাও|অডিও তৈরি|অডিও জেনারেট|ভয়েস বানাও)").containsMatchIn(lower) ->
                AiEngineRoute.GEMINI_AUDIO_STUDIO
            Regex("(generate image|create image|draw |paint |illustration|ছবি বানাও|ছবি তৈরি|ইমেজ|ছবি জেনারেট)").containsMatchIn(lower) ->
                AiEngineRoute.NANO_BANANA_IMAGE
            // P2-18: building an APP goes to the App Builder (AI Studio Build
            // first); building a WEBSITE stays with the Web Architect.
            isAppBuildRequest(prompt) ->
                AiEngineRoute.APP_BUILDER
            Regex("(build website|build app|create website|create pwa|html|web app|ওয়েবসাইট বানাও|ওয়েবসাইট তৈরি|অ্যাপ বানাও)").containsMatchIn(lower) ->
                AiEngineRoute.WEB_ARCHITECT
            // P1-1: a concrete make/build/plan request gets a short reviewable
            // spec (What → How → Steps) before the work starts.
            isSpecRequest(prompt) ->
                AiEngineRoute.SPEC_REVIEW
            Regex("(find app|discover app|download link|price of|how much|দাম কত|অ্যাপ খুঁজে)").containsMatchIn(lower) ->
                AiEngineRoute.LIVE_DISCOVERY
            Regex("(scam|phish|fraud|spam|fake alert|virus|স্ক্যাম|ফিশিং)").containsMatchIn(lower) ->
                AiEngineRoute.SECURITY_SENTINEL
            isSuperAiResearchPrompt(prompt) ->
                AiEngineRoute.GEMINI_RESEARCH
            looksLikeDeviceOrAgentGoal(prompt) ->
                AiEngineRoute.GEMINI_CONVERSATION
            isComplexReasoningPrompt(prompt) ->
                AiEngineRoute.GEMINI_CONVERSATION
            // Browser-first: every other question is answered by live web search.
            else -> AiEngineRoute.GEMINI_RESEARCH
        }
    }

    suspend fun planAgentActions(prompt: String): Result<AgentExecutionPlan> = withContext(Dispatchers.IO) {
        try {
            val response = withTimeout(10_000L) {
                agentPlannerModel.generateContent("User goal: $prompt")
            }
            val rawJson = response.text ?: throw IllegalStateException("Sorry, Sir — I could not plan that action. Please try again.")
            val json = JSONObject(rawJson)
            val isTask = json.optBoolean("isAgentTask", false)
            val summary = json.optString("planSummary", "")
            val stepsArr = json.optJSONArray("steps")
            val steps = buildList {
                if (stepsArr != null) {
                    for (i in 0 until stepsArr.length()) {
                        val item = stepsArr.optJSONObject(i) ?: continue
                        val tool = item.optString("toolName", "").trim()
                        val arg = item.optString("argument", "").trim()
                        if (tool.isNotEmpty()) {
                            add(AgentPlannedStep(toolName = tool, argument = arg))
                        }
                    }
                }
            }
            Result.success(AgentExecutionPlan(isAgentTask = isTask && steps.isNotEmpty(), planSummary = summary, steps = steps))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Agent planner skipped/failed, falling back to conversation", e)
            Result.failure(e)
        }
    }

    // ------------------------------------------------------------------
    // P1-1 SPEC-first (Kiro-style): a short reviewable spec before the work
    // ------------------------------------------------------------------

    /** True for a concrete make/build/plan request that deserves a spec first. */
    fun isSpecRequest(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return Regex(
            "(build|create|make|design|plan|draft|বানাও|তৈরি করো|সাজাও|লিখে দাও)" +
                ".{0,40}" +
                "(presentation|slides|slideshow|plan|routine|schedule|itinerary|workout|meal plan|budget|workflow|project|roadmap|app|website|video|story|essay|report|প্রেজেন্টেশন|প্ল্যান|রুটিন|সময়সূচী|সময়সূচী)"
        ).containsMatchIn(lower)
    }

    /**
     * Drafts the short reviewable spec (What → How → Steps) for a build
     * request, via the API brain when a key is set. Falls back to a plain
     * local template so the UI always has something reviewable to show.
     */
    suspend fun draftSpec(prompt: String, settings: JarvisSettings): String? {
        val clean = prompt.trim()
        if (clean.isEmpty()) return null
        val specPrompt = "Write a short reviewable spec for this request in three parts — " +
            "What (one line), How (one line), Steps (numbered, at most 5, each one short action). " +
            "Keep the whole spec under 120 words. Request: $clean"
        val brainSpec = runCatching { tryApiBrain(specPrompt, settings) }.getOrNull()
        if (!brainSpec.isNullOrBlank()) return brainSpec.trim()
        return buildString {
            appendLine("What: $clean")
            appendLine("How: Build it with the Gemini brain and the phone's own tools, step by step.")
            appendLine("Steps:")
            appendLine("1. Confirm the details of the request.")
            appendLine("2. Draft the first version.")
            appendLine("3. Show it for review.")
            appendLine("4. Fix what Sir asks to change.")
            appendLine("5. Deliver the finished result.")
        }.trim()
    }

    // ------------------------------------------------------------------
    // P1-7 Morning briefing / "Your World"
    // ------------------------------------------------------------------

    /** True for "good morning", "morning briefing", "start my day", etc. */
    fun isMorningBriefingRequest(prompt: String): Boolean {
        val lower = prompt.lowercase().trim()
        return Regex(
            "(good morning|morning briefing|start my (day|morning)|brief me|what'?s (on|happening) today|today'?s briefing|শুভ সকাল|সকালের (ব্রিফিং|খবর)|আজকের দিন|দিন শুরু)"
        ).containsMatchIn(lower)
    }

    /** Briefing instruction injected into the research prompt: 3–5 short lines. */
    private fun morningBriefingInstruction(): String {
        val now = Calendar.getInstance()
        val dateLine = SimpleDateFormat("EEEE, d MMMM yyyy, h:mm a", Locale.US).format(now.time)
        return "This is the morning briefing. Answer in 3 to 5 short lines only: " +
            "1) Today is $dateLine. " +
            "2) Today's weather where Sir is (search live). " +
            "3) Today's tasks or events — if you do not know any, say plainly in one short line that nothing is scheduled, never invent tasks. " +
            "4) One top news item with its source. " +
            "Keep it warm, crisp, and speakable in one breath."
    }

    // ------------------------------------------------------------------
    // P1-8 Natural-language calendar (CalendarContract)
    // ------------------------------------------------------------------

    /** True when the user wants to add, find or list a calendar event. */
    fun isCalendarRequest(text: String): Boolean {
        val lower = text.lowercase()
        // "add/create/book" only count with a calendar noun — bare "add" or
        // "create an image" must NOT match, or maths/media requests would
        // be stolen by the calendar.
        return Regex(
            "(add (an? )?(event|meeting|appointment|reminder)|add .* to (my )?calendar|" +
                "schedule (an? )?(event|meeting|appointment|reminder|call)|schedule .* for (tomorrow|today|monday|tuesday|wednesday|thursday|friday|saturday|sunday)|" +
                "create (an? )?(event|meeting|appointment|reminder)|book (a|an|my)? ?(meeting|appointment|event)|" +
                "set up (a|an|my)? ?(meeting|event|appointment)|remind me|" +
                "what'?s on my calendar|what do i have|show (me )?(my )?(today|tomorrow|calendar|events|schedule)|" +
                "list (my )?(events|meetings)|do i have (any|a)|" +
                "মিটিং (যোগ|বসাও|রাখো|দাও)|ক্যালেন্ডার(ে|এ)? (যোগ|দেখাও|খোলো)|ইভেন্ট (যোগ|দেখাও)|" +
                "মনে করিয়ে (দাও|দিও)|রিমাইন্ডার)"
        ).containsMatchIn(lower)
    }

    /**
     * Handles a calendar request end to end and returns the reply text.
     * Add → opens the system Calendar editor pre-filled (ACTION_INSERT, so
     * no calendar permission is needed and Sir confirms it himself).
     * Ask → reads today's/tomorrow's events via CalendarContract (needs
     * calendar permission; without it, says so plainly instead of guessing).
     */
    fun handleCalendarRequest(context: Context, text: String): String {
        val lower = normalizeDigits(text.lowercase())
        val isQuery = Regex(
            "(what'?s on|show (me )?(my )?(today|tomorrow|calendar|events|schedule)|list (my )?(events|meetings)|do i have|আজকের|কী আছে|কি আছে|দেখাও)"
        ).containsMatchIn(lower)
        return if (isQuery) {
            val dayOffset = parseDayOffset(lower)
            val events = queryEventsForDay(context, dayOffset)
            val dayLabel = when (dayOffset) {
                0 -> "today"
                1 -> "tomorrow"
                -1 -> "yesterday"
                else -> "that day"
            }
            when {
                events == null -> "Sorry, Sir — I need Calendar permission to read your events. Please grant it in Settings, then ask again."
                events.isEmpty() -> "Nothing on your calendar for $dayLabel, Sir — a clear day."
                else -> "Here is $dayLabel, Sir:\n" + events.joinToString("\n") { "• $it" }
            }
        } else {
            val parsed = parseCalendarEvent(lower, text)
            val begin = parsed.first
            val end = begin + 60 * 60 * 1000L
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, parsed.second)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
                putExtra(CalendarContract.Events.DESCRIPTION, "Added by J.A.R.V.I.S")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching { context.startActivity(intent) }.isSuccess
            val whenText = SimpleDateFormat("EEEE, d MMMM yyyy, h:mm a", Locale.US).format(begin)
            if (started) {
                "Adding \"${parsed.second}\" for $whenText, Sir — confirm it in the Calendar editor that just opened."
            } else {
                "Sorry, Sir — I could not open the Calendar app. Please check that a calendar app is installed."
            }
        }
    }

    /** Today's events as short "time — title" lines, or null without permission. */
    fun queryTodaysEvents(context: Context): List<String>? = queryEventsForDay(context, 0)

    private fun queryEventsForDay(context: Context, dayOffset: Int): List<String>? {
        return try {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = start + 24 * 60 * 60 * 1000L
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().apply {
                android.content.ContentUris.appendId(this, start)
                android.content.ContentUris.appendId(this, end)
            }.build()
            val cursor = context.contentResolver.query(
                uri,
                arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN),
                null, null,
                "${CalendarContract.Instances.BEGIN} ASC"
            ) ?: return emptyList()
            val out = mutableListOf<String>()
            cursor.use {
                val titleIdx = it.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIdx = it.getColumnIndex(CalendarContract.Instances.BEGIN)
                while (it.moveToNext()) {
                    val title = if (titleIdx >= 0) it.getString(titleIdx).orEmpty() else ""
                    val begin = if (beginIdx >= 0) it.getLong(beginIdx) else 0L
                    val time = SimpleDateFormat("h:mm a", Locale.US).format(begin)
                    if (title.isNotBlank()) out.add("$time — $title")
                }
            }
            out
        } catch (e: SecurityException) {
            null
        } catch (e: Exception) {
            Log.w(TAG, "Calendar query failed", e)
            emptyList()
        }
    }

    private fun normalizeDigits(text: String): String {
        val bn = "০১২৩৪৫৬৭৮৯"
        val ar = "٠١٢٣٤٥٦٧٨٩"
        val sb = StringBuilder(text.length)
        for (c in text) {
            val b = bn.indexOf(c)
            val a = ar.indexOf(c)
            when {
                b >= 0 -> sb.append(('0' + b))
                a >= 0 -> sb.append(('0' + a))
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun parseDayOffset(lower: String): Int {
        val weekdaysEn = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
        val weekdaysBn = listOf("সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার", "রবিবার")
        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) // 1=Sunday
        val todayIdx = (todayDow + 5) % 7 // 0=Monday
        for ((i, name) in weekdaysEn.withIndex()) {
            if (lower.contains(name)) {
                var diff = (i - todayIdx + 7) % 7
                if (diff == 0) diff = 7
                if (lower.contains("next $name")) diff += 7
                return diff
            }
        }
        for ((i, name) in weekdaysBn.withIndex()) {
            if (lower.contains(name)) {
                var diff = (i - todayIdx + 7) % 7
                if (diff == 0) diff = 7
                return diff
            }
        }
        val explicit = Regex("(\\d{1,2})\\s*(january|february|march|april|may|june|july|august|september|october|november|december)")
            .find(lower)
        if (explicit != null) {
            val day = explicit.groupValues[1].toIntOrNull() ?: 0
            val month = listOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december")
                .indexOf(explicit.groupValues[2])
            if (day in 1..31 && month >= 0) {
                val target = Calendar.getInstance().apply {
                    set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                val now = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                if (target.before(now)) target.add(Calendar.YEAR, 1)
                return ((target.timeInMillis - now.timeInMillis) / (24 * 60 * 60 * 1000L)).toInt()
            }
        }
        return when {
            Regex("(day after tomorrow|porshu|পরশু)").containsMatchIn(lower) -> 2
            Regex("(tomorrow|আগামীকাল|kalke|agami kal|\\bkal\\b)").containsMatchIn(lower) -> 1
            Regex("(yesterday|গতকাল|goto kal)").containsMatchIn(lower) -> -1
            Regex("(next week)").containsMatchIn(lower) -> 7
            else -> 0
        }
    }

    private fun parseTimeOfDay(lower: String): Pair<Int, Int>? {
        // "3:30pm", "3pm", "15:00", "3tay", "3 ta", "৩টায়" (digits normalised first).
        val withMeridiem = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)\\b").find(lower)
        if (withMeridiem != null) {
            var hour = withMeridiem.groupValues[1].toIntOrNull() ?: return null
            val min = withMeridiem.groupValues[2].toIntOrNull() ?: 0
            if (withMeridiem.groupValues[3] == "pm" && hour < 12) hour += 12
            if (withMeridiem.groupValues[3] == "am" && hour == 12) hour = 0
            return hour to min
        }
        val banglaHour = Regex("(\\d{1,2})\\s*(tay|ta|te|টায়|টা|তে)").find(lower)
        val hour24 = Regex("(\\d{1,2}):(\\d{2})").find(lower)
        val hourOnly = hour24 ?: banglaHour
        if (hourOnly != null) {
            var hour = hourOnly.groupValues[1].toIntOrNull() ?: return null
            val min = hour24?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
            val evening = Regex("(afternoon|evening|night|dupur|bikal|sondha|raat|বিকেল|সন্ধ্যা|রাত|দুপুর)").containsMatchIn(lower)
            if (evening && hour in 1..11) hour += 12
            if (hour in 0..23 && min in 0..59) return hour to min
        }
        return null
    }

    /** Returns (startMillis, title) for an add-event request. */
    private fun parseCalendarEvent(lower: String, original: String): Pair<Long, String> {
        val dayOffset = parseDayOffset(lower)
        val (hour, min) = parseTimeOfDay(lower) ?: (9 to 0)
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, min)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        var title = original.trim()
        val strip = listOf(
            Regex("(?i)\\b(add|schedule|create|book|set up|remind me( to)?|put)\\b"),
            Regex("(?i)\\b(on|to|in|for)?\\s*(my )?calendar\\b"),
            Regex("(?i)\\b(meeting|event|appointment|reminder)\\b"),
            Regex("(?i)\\b(today|tomorrow|yesterday|monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b"),
            Regex("(?i)\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)\\b"),
            Regex("(?i)\\b(\\d{1,2})\\s*(tay|ta|te)\\b"),
            Regex("(?i)\\b(\\d{1,2}):(\\d{2})\\b"),
            Regex("(আগামীকাল|আজ|কাল|পরশু|মিটিং|ইভেন্ট|ক্যালেন্ডার|যোগ|করো|দাও|রাখো|মনে করিয়ে দাও)"),
            Regex("(?i)\\b(at|on)\\b")
        )
        for (rx in strip) title = rx.replace(title, " ")
        title = title.replace(Regex("\\s+"), " ").trim().trim(',', '.', '!', '?')
        if (title.isBlank()) title = "Meeting"
        title = title.replaceFirstChar { it.uppercaseChar() }
        return cal.timeInMillis to title
    }

    // ------------------------------------------------------------------
    // P1-12 Play music by voice — opens the music app and searches
    // ------------------------------------------------------------------

    /** True for "play <song>", "play music", "গান চালাও", etc. */
    fun isMusicRequest(text: String): Boolean {
        val lower = text.lowercase()
        return Regex("\\bplay\\b.{0,60}\\b(song|music|gaan|album|playlist)\\b").containsMatchIn(lower) ||
            Regex("\\bplay\\b\\s+\\S+\\s+\\bon\\b\\s+(youtube music|spotify|music)\\b").containsMatchIn(lower) ||
            Regex("(গান|মিউজিক).{0,20}(চালাও|বাজাও|প্লে)").containsMatchIn(lower)
    }

    /** The song / artist name from a play-music request, or null. */
    fun musicQuery(text: String): String? {
        var q = text.trim()
        q = Regex("(?i)\\b(play|chalao|bajao|চালাও|বাজাও|প্লে)\\b").replace(q, " ")
        q = Regex("(?i)\\b(on )?(youtube music|spotify|music)\\b").replace(q, " ")
        q = Regex("(?i)\\b(the )?(song|gaan|গান|music|মিউজিক)\\b").replace(q, " ")
        q = q.replace(Regex("\\s+"), " ").trim().trim(',', '.', '!', '?')
        return q.takeIf { it.isNotBlank() }
    }

    /** Search intent for the music app: Spotify when asked, else YouTube Music. */
    fun musicSearchIntent(query: String, preferSpotify: Boolean = false): Intent {
        val encoded = Uri.encode(query)
        val uri = if (preferSpotify) {
            Uri.parse("spotify:search:$encoded")
        } else {
            Uri.parse("https://music.youtube.com/search?q=$encoded")
        }
        return Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Opens the music app and searches for the requested song (P1-12).
     * Uses the existing open-app behaviour — YouTube Music by default,
     * Spotify when the user says so; falls back to YouTube Music in the
     * browser when the app is not installed. Returns the reply text.
     */
    fun playMusic(context: Context, text: String): String {
        val query = musicQuery(text) ?: return "Which song should I play, Sir?"
        val preferSpotify = text.contains("spotify", ignoreCase = true)
        val pm = context.packageManager
        fun canResolve(intent: Intent): Boolean {
            return runCatching {
                pm.resolveActivity(intent, 0) != null
            }.getOrDefault(false)
        }
        val appIntent = musicSearchIntent(query, preferSpotify)
        val started = runCatching {
            if (canResolve(appIntent)) {
                context.startActivity(appIntent)
                true
            } else if (preferSpotify) {
                val fallback = musicSearchIntent(query, preferSpotify = false)
                if (canResolve(fallback)) {
                    context.startActivity(fallback)
                    true
                } else {
                    false
                }
            } else {
                false
            }
        }.getOrDefault(false)
        val appName = if (preferSpotify && started) "Spotify" else "YouTube Music"
        return if (started) {
            "Playing \"$query\" on $appName, Sir."
        } else {
            "Sorry, Sir — I could not open a music app for \"$query\". Please check that YouTube Music or Spotify is installed."
        }
    }

    // ------------------------------------------------------------------
    // P1-22 Dedicated calculator — instant answers, no brain round-trip
    // ------------------------------------------------------------------

    /**
     * Evaluates a calculation / unit conversion straight away, without the
     * AI brain. Returns the answer line ("12 × 8 = 96", "5 km = 3.11 miles")
     * or null when the text is not a calculation — then the brain answers.
     * Currency conversion returns null on purpose: live rates change, and
     * inventing a rate would be wrong — the research brain looks it up.
     */
    fun evaluateCalculation(text: String): String? {
        val clean = normalizeDigits(text.trim())
        if (clean.isEmpty()) return null
        if (Regex("\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}").containsMatchIn(clean)) return null
        val lower = clean.lowercase()
        convertUnits(lower)?.let { return it }
        percentOf(lower)?.let { return it }
        var expr = lower
            .replace("multiplied by", "*").replace("divided by", "/")
            .replace("to the power of", "^").replace("power", "^")
            .replace("plus", "+").replace("minus", "-")
            .replace("times", "*").replace("over", "/")
            .replace("যোগ", "+").replace("বিয়োগ", "-")
            .replace("গুণ", "*").replace("ভাগ", "/")
            .replace("×", "*").replace("÷", "/").replace("x", "*")
            .replace("calculate", " ").replace("compute", " ")
            .replace("solve", " ").replace("what is", " ")
            .replace("how much is", " ").replace("equals", "=")
            .replace("হিসাব", " ").replace("কত", " ")
        val hasCue = Regex("(calculate|compute|solve|what is|how much|\\+|-|\\*|/|\\^|%|\\(|\\)|plus|minus|times|divided|যোগ|বিয়োগ|গুণ|ভাগ|=)")
            .containsMatchIn(lower)
        val match = Regex("[-+*/%^().\\d\\s]+").findAll(expr)
            .map { it.value.trim() }
            .filter { it.any { c -> c.isDigit() } && it.any { c -> c in "+-*/%^" } }
            .maxByOrNull { it.length }
            ?: return null
        val exprChars = match.count { it in "0123456789+-*/%^(). " }
        val coverage = if (clean.isNotEmpty()) exprChars.toDouble() / clean.length else 0.0
        if (!hasCue && coverage < 0.6) return null
        if (match.count { it.isDigit() } < 2) return null
        val value = runCatching { evalArithmetic(match) }.getOrNull() ?: return null
        if (!value.isFinite()) return null
        val displayExpr = match
            .replace("*", " × ").replace("/", " ÷ ")
            .replace(Regex("\\s+"), " ").trim()
        return "$displayExpr = ${formatNumber(value)}"
    }

    private fun percentOf(lower: String): String? {
        val m = Regex("(\\d+(?:\\.\\d+)?)\\s*%\\s*of\\s*(\\d+(?:\\.\\d+)?)").find(lower) ?: return null
        val pct = m.groupValues[1].toDoubleOrNull() ?: return null
        val base = m.groupValues[2].toDoubleOrNull() ?: return null
        return "${formatNumber(pct)}% of ${formatNumber(base)} = ${formatNumber(pct * base / 100.0)}"
    }

    private fun convertUnits(lower: String): String? {
        val m = Regex("(-?\\d+(?:\\.\\d+)?)\\s*([a-z°]+)\\s*(to|in|into|=)\\s*([a-z°]+)").find(lower) ?: return null
        val amount = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = normalizeUnit(m.groupValues[2])
        val to = normalizeUnit(m.groupValues[4])
        if (from == null || to == null || from == to) return null
        // Temperature is special (offset, not a factor).
        if (from == "c" && to == "f") return "${formatNumber(amount)}°C = ${formatNumber(amount * 9.0 / 5.0 + 32)}°F"
        if (from == "f" && to == "c") return "${formatNumber(amount)}°F = ${formatNumber((amount - 32) * 5.0 / 9.0)}°C"
        val factors = mapOf(
            "km" to 1000.0, "m" to 1.0, "cm" to 0.01, "mm" to 0.001,
            "mi" to 1609.344, "ft" to 0.3048, "in" to 0.0254,
            "kg" to 1.0, "g" to 0.001, "lb" to 0.45359237, "oz" to 0.0283495231,
            "l" to 1.0, "ml" to 0.001, "gal" to 3.785411784
        )
        val lengthUnits = setOf("km", "m", "cm", "mm", "mi", "ft", "in")
        val massUnits = setOf("kg", "g", "lb", "oz")
        val volumeUnits = setOf("l", "ml", "gal")
        val family = when {
            from in lengthUnits && to in lengthUnits -> lengthUnits
            from in massUnits && to in massUnits -> massUnits
            from in volumeUnits && to in volumeUnits -> volumeUnits
            else -> return null
        }
        if (from !in family || to !in family) return null
        val fromFactor = factors[from] ?: return null
        val toFactor = factors[to] ?: return null
        val result = amount * fromFactor / toFactor
        return "${formatNumber(amount)} $from = ${formatNumber(result)} $to"
    }

    private fun normalizeUnit(raw: String): String? = when (raw.trim().lowercase()) {
        "km", "kilometer", "kilometers", "kilometre", "kilometres" -> "km"
        "m", "meter", "meters", "metre", "metres" -> "m"
        "cm", "centimeter", "centimeters", "centimetre", "centimetres" -> "cm"
        "mm", "millimeter", "millimeters", "millimetre", "millimetres" -> "mm"
        "mi", "mile", "miles" -> "mi"
        "ft", "foot", "feet" -> "ft"
        "in", "inch", "inches" -> "in"
        "kg", "kilogram", "kilograms" -> "kg"
        "g", "gram", "grams" -> "g"
        "lb", "lbs", "pound", "pounds" -> "lb"
        "oz", "ounce", "ounces" -> "oz"
        "l", "liter", "liters", "litre", "litres" -> "l"
        "ml", "milliliter", "milliliters", "millilitre", "millilitres" -> "ml"
        "gal", "gallon", "gallons" -> "gal"
        "c", "celsius", "°c" -> "c"
        "f", "fahrenheit", "°f" -> "f"
        else -> null
    }

    private fun formatNumber(value: Double): String {
        if (value == kotlin.math.floor(value) && abs(value) < 1e12) {
            return value.toLong().toString()
        }
        return String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
    }

    /** Shunting-yard evaluator: + - * / % ^, parentheses, unary minus, sqrt(). */
    private fun evalArithmetic(expr: String): Double {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
                    tokens.add(expr.substring(start, i))
                }
                expr.startsWith("sqrt", i) -> {
                    tokens.add("sqrt")
                    i += 4
                }
                c in "+-*/%^()" -> {
                    // Unary minus: "-" at the start, or right after an operator / "(".
                    if (c == '-' && (tokens.isEmpty() || tokens.last() in setOf("+", "-", "*", "/", "%", "^", "("))) {
                        tokens.add("0")
                    }
                    tokens.add(c.toString())
                    i++
                }
                else -> throw IllegalArgumentException("Unexpected character: $c")
            }
        }
        val precedence = mapOf("+" to 1, "-" to 1, "*" to 2, "/" to 2, "%" to 2, "^" to 3)
        val output = ArrayDeque<String>()
        val ops = ArrayDeque<String>()
        for (token in tokens) {
            when {
                token.toDoubleOrNull() != null -> output.addLast(token)
                token == "sqrt" -> ops.addLast(token)
                token in precedence -> {
                    while (ops.isNotEmpty() && ops.last() in precedence) {
                        val top = ops.last()
                        val topPrec = precedence[top] ?: 0
                        val curPrec = precedence[token] ?: 0
                        if (topPrec > curPrec || (topPrec == curPrec && token != "^")) {
                            output.addLast(ops.removeLast())
                        } else break
                    }
                    ops.addLast(token)
                }
                token == "(" -> ops.addLast(token)
                token == ")" -> {
                    while (ops.isNotEmpty() && ops.last() != "(") output.addLast(ops.removeLast())
                    if (ops.isEmpty() || ops.removeLast() != "(") throw IllegalArgumentException("Mismatched parentheses")
                    if (ops.isNotEmpty() && ops.last() == "sqrt") output.addLast(ops.removeLast())
                }
                else -> throw IllegalArgumentException("Unknown token: $token")
            }
        }
        while (ops.isNotEmpty()) {
            val op = ops.removeLast()
            if (op == "(") throw IllegalArgumentException("Mismatched parentheses")
            output.addLast(op)
        }
        val stack = ArrayDeque<Double>()
        for (token in output) {
            val number = token.toDoubleOrNull()
            if (number != null) {
                stack.addLast(number)
            } else if (token == "sqrt") {
                val a = stack.removeLast()
                if (a < 0) throw IllegalArgumentException("sqrt of negative")
                stack.addLast(sqrt(a))
            } else {
                val b = stack.removeLast()
                val a = stack.removeLast()
                stack.addLast(
                    when (token) {
                        "+" -> a + b
                        "-" -> a - b
                        "*" -> a * b
                        "/" -> a / b
                        "%" -> a % b
                        "^" -> a.pow(b)
                        else -> throw IllegalArgumentException("Unknown operator: $token")
                    }
                )
            }
        }
        if (stack.size != 1) throw IllegalArgumentException("Bad expression")
        return stack.first()
    }

    // ------------------------------------------------------------------
    // P1-20 Wellbeing nudges — battery, late night, long session
    // ------------------------------------------------------------------

    /**
     * A gentle rest nudge when Sir's body or phone needs it, else null.
     * [batteryPct] is -1 when unknown. Never nags during a normal session.
     */
    fun wellbeingNudgeIfNeeded(batteryPct: Int, hour: Int, sessionMinutes: Long): String? {
        if (batteryPct in 0..15) {
            return "Sir, your battery is at $batteryPct%. Plugging in would be wise — I will keep things light until then."
        }
        if (hour >= 23 || hour < 5) {
            return "It is late, Sir — past ${if (hour >= 23) "11 at night" else "midnight"}. Rest would do you good; I will keep this short."
        }
        if (sessionMinutes >= 120) {
            return "You have been going for over two hours, Sir — a short break and some water would help."
        }
        return null
    }

    // ------------------------------------------------------------------
    // P2-16 Multi-agent team — Researcher / Device / Writer
    // ------------------------------------------------------------------

    /** True when the request has two or more steps for the team to split. */
    fun isMultiStepTask(prompt: String): Boolean {
        val lower = prompt.lowercase()
        if (Regex("(\\band then\\b|\\bthen\\b.*\\b(and|write|open|send|create)\\b|\\d[.)]\\s|step 1|first\\b.*\\bsecond\\b|ধাপ)").containsMatchIn(lower)) return true
        val hasResearch = Regex("(research|find|search|look up|news|weather|price|check|খুঁজে|খবর)").containsMatchIn(lower)
        val hasDevice = Regex("(open|launch|turn|set|call|text|send|play|scan|delete|খোলো|চালু)").containsMatchIn(lower)
        val hasWrite = Regex("(write|draft|summarise|summarize|create|make|story|poem|essay|লিখো|বানাও)").containsMatchIn(lower)
        val roles = listOf(hasResearch, hasDevice, hasWrite).count { it }
        return roles >= 2
    }

    /**
     * Splits a multi-step job into role-labelled steps ("Researcher: …",
     * "Device: …", "Writer: …") for the Agent board's `agentSteps`
     * (Slice B shows them). One agent researches, one drives the phone,
     * one writes — each step names its owner.
     */
    fun planMultiAgentSteps(prompt: String): List<String> {
        val clauses = splitTaskClauses(prompt)
        if (clauses.isEmpty()) return emptyList()
        return clauses.take(6).map { clause ->
            val role = roleForClause(clause)
            SubAgentStep(role, clause.trim().replaceFirstChar { it.uppercaseChar() }).toString()
        }
    }

    private fun splitTaskClauses(prompt: String): List<String> {
        var text = prompt.trim()
        // Numbered steps first ("1. research X 2. write Y").
        val numbered = Regex("(?i)(?:^|[\\s;])(\\d)[.)]\\s+").findAll(text).toList()
        if (numbered.size >= 2) {
            val parts = mutableListOf<String>()
            for (idx in numbered.indices) {
                val start = numbered[idx].range.last + 1
                val end = if (idx + 1 < numbered.size) numbered[idx + 1].range.first else text.length
                parts.add(text.substring(start, end).trim().trim(',', ';'))
            }
            return parts.filter { it.isNotBlank() }
        }
        text = Regex("(?i)\\s*,\\s*then\\s+").replace(text, " | ")
        text = Regex("(?i)\\s+and then\\s+").replace(text, " | ")
        text = Regex("(?i)\\s+then\\s+").replace(text, " | ")
        text = Regex(";").replace(text, " | ")
        text = Regex("(?i)\\s+and\\s+(?=(research|find|search|look up|write|draft|open|launch|send|call|set|create|make|summari[sz]e|plan|check|scan|play))")
            .replace(text, " | ")
        return text.split(" | ").map { it.trim().trim(',', ';', '.') }.filter { it.isNotBlank() }
    }

    private fun roleForClause(clause: String): SubAgentRole {
        val lower = clause.lowercase()
        return when {
            Regex("(open|launch|turn|set|call|text|send|play|scan|delete|uninstall|খোলো|চালু|টর্চ)").containsMatchIn(lower) ->
                SubAgentRole.DEVICE
            Regex("(research|find|search|look up|news|weather|price|check|খুঁজে|খবর)").containsMatchIn(lower) ->
                SubAgentRole.RESEARCHER
            else -> SubAgentRole.WRITER
        }
    }

    // ------------------------------------------------------------------
    // P2-18 App building — Google AI Studio Build is the primary base
    // ------------------------------------------------------------------

    /** True for "build me an app", "create an Android app", "অ্যাপ বানাও", etc. */
    fun isAppBuildRequest(prompt: String): Boolean {
        val lower = prompt.lowercase()
        return Regex(
            "(build|create|make|develop|বানাও|তৈরি করো|বানিয়ে দাও)" +
                ".{0,40}" +
                "(android app|mobile app|\\bapp\\b|apk|অ্যাপ)"
        ).containsMatchIn(lower)
    }

    /**
     * Builds an app through [JarvisAppBuilder]: prompt → Gemini code →
     * live-connected preview + AI Studio project link. Uses only the
     * Gemini key from Settings — no key is ever written in code.
     */
    suspend fun buildAppWithBuilder(
        prompt: String,
        settings: JarvisSettings,
        onProgress: (String) -> Unit = {}
    ): Result<BuiltAppResult> {
        return JarvisAppBuilder().buildApp(prompt, settings.geminiApiKey, onProgress)
    }

    // ------------------------------------------------------------------
    // P3-9 ElevenLabs voice — Sir's own voice only, never anyone else's
    // ------------------------------------------------------------------

    /**
     * Speaks [text] with ElevenLabs using the key from
     * `settings.elevenLabsApiKey` (Slice C) and Sir's own voice id.
     * Returns the MP3 audio bytes, or null when no key / voice id is set
     * or the request fails. No voice cloning happens here — only
     * text-to-speech with a voice id Sir already owns.
     */
    suspend fun synthesizeElevenLabsVoice(
        text: String,
        settings: JarvisSettings,
        voiceId: String
    ): ByteArray? {
        val key = settings.elevenLabsApiKey.trim()
        if (key.isEmpty() || voiceId.isBlank()) return null
        return runCatching { ElevenLabsClient().synthesize(text, key, voiceId.trim()) }.getOrNull()
    }

    /** The ElevenLabs voices available on Sir's account, or empty. */
    suspend fun elevenLabsVoices(settings: JarvisSettings): List<ElevenLabsVoice> {
        val key = settings.elevenLabsApiKey.trim()
        if (key.isEmpty()) return emptyList()
        return runCatching { ElevenLabsClient().listVoices(key) }.getOrDefault(emptyList())
    }

    /**
     * The personal-agent brain: Jarvis answers through the user's own API keys,
     * exactly like STONIC runs on the Gemini and Claude APIs — Gemini API first,
     * then Claude, then ChatGPT. Returns the answer text, or null when no key
     * is set or every provider fails.
     */
    private suspend fun tryApiBrain(prompt: String, settings: JarvisSettings): String? {
        if (!settings.geminiApiKey.isNullOrBlank()) {
            val geminiText = runCatching { GeminiApiClient().chat(prompt, settings.geminiApiKey) }.getOrNull()
            if (!geminiText.isNullOrBlank()) return geminiText.trim()
        }
        val multiText = runCatching { MultiAiClient().chat(prompt, settings.openAiApiKey, settings.anthropicApiKey) }.getOrNull()
            ?.trim()?.takeIf { it.isNotBlank() }
        if (!multiText.isNullOrBlank()) return multiText
        // Groq — fast OpenAI-compatible fallback brain. The key and model
        // come only from Settings; the free tier is rate-limited.
        if (!settings.groqApiKey.isNullOrBlank()) {
            val groqText = runCatching { tryGroqBrain(prompt, settings) }.getOrNull()
            if (!groqText.isNullOrBlank()) return groqText.trim()
        }
        // M54 — FreeLLMAPI: one key, 87 free providers, auto-failover.
        // Last resort, only when a FreeLLM key is saved in Jarvis Lab → Brain.
        if (!settings.freeLlmApiKey.isNullOrBlank()) {
            val freeText = runCatching { tryFreeLlmBrain(prompt, settings) }.getOrNull()
            if (!freeText.isNullOrBlank()) return freeText.trim()
        }
        return null
    }

    /**
     * Groq — OpenAI-compatible chat completions endpoint. Reasoning is
     * hidden so Jarvis speaks only the final answer, never model thinking.
     */
    private suspend fun tryGroqBrain(prompt: String, settings: JarvisSettings): String? =
        withContext(Dispatchers.IO) {
            val key = settings.groqApiKey.trim()
            val model = settings.groqModel.trim().ifBlank { "openai/gpt-oss-20b" }
            if (key.isEmpty()) return@withContext null
            val body = JSONObject().apply {
                put("model", model)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role", "user"); put("content", prompt) })
                })
                put("reasoning_format", "hidden")
                put("max_completion_tokens", 2048)
                put("temperature", 0.7)
            }.toString()
            val request = Request.Builder()
                .url("https://api.groq.com/openai/v1/chat/completions")
                .header("Authorization", "Bearer $key")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()
            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    val text = response.body?.string() ?: return@runCatching null
                    val choices = JSONObject(text).optJSONArray("choices") ?: return@runCatching null
                    if (choices.length() == 0) return@runCatching null
                    choices.getJSONObject(0).optJSONObject("message")?.optString("content")
                }
            }.getOrNull()
        }

    /**
     * FreeLLMAPI (M54) — OpenAI-compatible chat completions endpoint.
     * Returns null on any failure (wrong URL, bad key, no network) so the
     * caller falls through to the friendly "add a key" message.
     */
    private suspend fun tryFreeLlmBrain(prompt: String, settings: JarvisSettings): String? =
        withContext(Dispatchers.IO) {
            val baseUrl = settings.freeLlmBaseUrl.trim().trimEnd('/')
            val key = settings.freeLlmApiKey.trim()
            if (key.isEmpty() || baseUrl.isEmpty()) return@withContext null
            val body = JSONObject().apply {
                put("model", "auto")
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role", "user"); put("content", prompt) })
                })
            }.toString()
            val request = Request.Builder()
                .url("$baseUrl/chat/completions")
                .header("Authorization", "Bearer $key")
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()
            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    val text = response.body?.string() ?: return@runCatching null
                    val choices = JSONObject(text).optJSONArray("choices") ?: return@runCatching null
                    if (choices.length() == 0) return@runCatching null
                    choices.getJSONObject(0).optJSONObject("message")?.optString("content")
                }
            }.getOrNull()
        }

    fun streamConversation(
        prompt: String,
        settings: JarvisSettings,
        executedToolContext: List<String> = emptyList(),
        forceResearch: Boolean = false
    ): Flow<StreamChatEvent> = flow {
        // Shared contract (Slice C): a registered phone tool answers first.
        // The cached call from selectRoute is reused — the tool never runs
        // twice for one message. If selectRoute was skipped, this calls it.
        val toolAnswer = tryToolRegistry(prompt)
        if (!toolAnswer.isNullOrBlank()) {
            emit(StreamChatEvent.Complete(toolAnswer.trim(), AiEngineRoute.GEMINI_CONVERSATION))
            return@flow
        }

        // P2-18: "build me an app" — prompt → Gemini code → live-connected
        // preview + AI Studio project link. Runs here so it works even
        // without a ViewModel branch for the APP_BUILDER route.
        if (isAppBuildRequest(prompt)) {
            emit(
                StreamChatEvent.Chunk(
                    "Building your app with AI Studio Build, Sir — writing the code and wiring the live preview…",
                    AiEngineRoute.APP_BUILDER
                )
            )
            val built = runCatching {
                buildAppWithBuilder(prompt, settings)
            }.getOrNull()?.getOrNull()
            if (built != null) {
                val text = buildString {
                    appendLine("Your app is ready, Sir. ${built.spec}")
                    appendLine()
                    appendLine("Live preview: open it right from this chat — the preview stays connected to the project, not a one-off file.")
                    appendLine("Continue in AI Studio Build: ${built.aiStudioUrl}")
                    appendLine("Other bases you can open it with: ${built.bases.joinToString { "${it.name} (${it.url})" }}")
                }.trim()
                emit(StreamChatEvent.Complete(text, AiEngineRoute.APP_BUILDER))
            } else {
                emit(
                    StreamChatEvent.Complete(
                        "Sorry, Sir — I could not build the app just now. Add your Gemini API key in Settings, Multi-AI keys, and ask again.",
                        AiEngineRoute.APP_BUILDER
                    )
                )
            }
            return@flow
        }

        // P1-7: morning briefing — date/time + weather + today's work + one
        // news item, in 3–5 short lines, via live research.
        val isBriefing = isMorningBriefingRequest(prompt)
        // Browser-first: every question is answered by live web search (grounded research).
        // Only complex reasoning and device-control prompts use the AI brain directly.
        val useResearch = isBriefing || forceResearch || (!isComplexReasoningPrompt(prompt) && !looksLikeDeviceOrAgentGoal(prompt))
        val route = if (useResearch) AiEngineRoute.GEMINI_RESEARCH else AiEngineRoute.GEMINI_CONVERSATION
        val languageDirective = languageHint(settings)
        val enrichedPrompt = buildString {
            appendLine(languageDirective)
            if (isBriefing) {
                appendLine(morningBriefingInstruction())
            }
            // P1-1 SPEC-first: for a make/build request, the brain writes a
            // short reviewable spec (What → How → Steps) BEFORE doing the work.
            if (isSpecRequest(prompt)) {
                appendLine("Before doing anything else, write a short reviewable spec in three parts — What (one line), How (one line), Steps (numbered, at most 5) — then continue with the work itself.")
            }
            // P2-16 multi-agent team: split a multi-step job by role and say
            // who does what, so the Agent board can show the steps.
            if (isMultiStepTask(prompt)) {
                val rolePlan = planMultiAgentSteps(prompt)
                    .joinToString("\n") { "- $it" }
                appendLine("This is a multi-step job. Split it across the team by role and say so briefly:")
                appendLine(rolePlan)
                appendLine("Researcher finds facts, Device drives the phone, Writer writes the final text. Do the steps in order.")
            }
            if (executedToolContext.isNotEmpty()) {
                appendLine("Real Android tool actions already executed by J.A.R.V.I.S. Agent:")
                executedToolContext.forEach { appendLine("- $it") }
                appendLine("Report these exact results concisely and fast without inventing extra steps.")
            } else {
                appendLine("Respond rapidly, directly, and concisely in classic crisp J.A.R.V.I.S. style.")
            }
            append("User message: $prompt")
        }
        val accumulated = StringBuilder()
        val groundingLinks = linkedMapOf<String, String>()

        try {
           // Personal-agent brain: Jarvis answers through the user's own API keys —
            // Gemini API first, then Claude, then ChatGPT (like STONIC runs on the
            // Gemini and Claude APIs). For plain chat the API brain answers first;
            // live web research still goes through the grounded model first.
            val apiBrainText = if (!useResearch) {
                    runCatching { tryApiBrain(enrichedPrompt, settings) }.getOrNull()
            } else {
                    null
            }
            if (!apiBrainText.isNullOrBlank()) {
                    accumulated.append(apiBrainText)
                    emit(StreamChatEvent.Chunk(accumulated.toString(), route))
            } else if (useResearch) {
                withTimeout(AI_TIMEOUT_MS) {
                    deepResearchModel.generateContentStream(enrichedPrompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        chunk.candidates.firstOrNull()?.groundingMetadata?.groundingChunks?.forEach { gChunk ->
                            val web = gChunk.web
                            val uri = web?.uri
                            if (!uri.isNullOrBlank()) {
                                groundingLinks[uri] = web.title?.ifBlank { uri } ?: uri
                            }
                        }
                        if (piece.isNotEmpty()) {
                            accumulated.append(piece)
                            emit(
                                StreamChatEvent.Chunk(
                                    accumulatedText = accumulated.toString(),
                                    route = route,
                                    groundingLinks = groundingLinks.entries.map { it.value to it.key }.take(5)
                                )
                            )
                        }
                    }
                }
            } else {
                val useFullReasoning = isComplexReasoningPrompt(prompt)
                val activeChat = if (useFullReasoning) {
                    chatSession ?: conversationalModel.startChat(history = conversationLog.toList()).also { chatSession = it }
                } else {
                    fastChatSession ?: fastConversationalModel.startChat(history = conversationLog.toList()).also { fastChatSession = it }
                }

                withTimeout(AI_TIMEOUT_MS) {
                    activeChat.sendMessageStream(enrichedPrompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            accumulated.append(piece)
                            emit(StreamChatEvent.Chunk(accumulated.toString(), route))
                        }
                    }
                }
            }

            val finalResponse = accumulated.toString().trim()
            if (finalResponse.isNotEmpty()) {
                conversationLog.add(content("user") { text(prompt) })
                conversationLog.add(content("model") { text(finalResponse) })
                if (conversationLog.size > 24) {
                    conversationLog.removeAt(0)
                    conversationLog.removeAt(0)
                }
                emit(
                    StreamChatEvent.Complete(
                        fullText = finalResponse,
                        route = route,
                        groundingLinks = groundingLinks.entries.map { it.value to it.key }.take(5)
                    )
                )
            } else {
                // Main brain is Gemini; if Gemini returns nothing, another connected AI takes over.
                val fallbackText = runCatching { tryApiBrain(enrichedPrompt, settings) }.getOrNull()
                if (!fallbackText.isNullOrBlank()) {
                    val cleanFallback = fallbackText.trim()
                    conversationLog.add(content("user") { text(prompt) })
                    conversationLog.add(content("model") { text(cleanFallback) })
                    emit(StreamChatEvent.Complete(fullText = cleanFallback, route = route, groundingLinks = emptyList()))
                } else {
                    // B25: plain friendly English — never a raw technical string.
                    emit(StreamChatEvent.Error("Sorry, Sir — the AI came back empty. Please try again.", route))
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Streaming timed out", e)
            val fallbackText = runCatching { tryApiBrain(enrichedPrompt, settings) }.getOrNull()
            if (!fallbackText.isNullOrBlank()) {
                emit(StreamChatEvent.Complete(fullText = fallbackText.trim(), route = route, groundingLinks = emptyList()))
            } else {
                emit(StreamChatEvent.Error("Sorry, Sir — that took too long. Please try again.", route))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Gemini quota exceeded", e)
            val fallbackText = runCatching { tryApiBrain(enrichedPrompt, settings) }.getOrNull()
            if (!fallbackText.isNullOrBlank()) {
                emit(StreamChatEvent.Complete(fullText = fallbackText.trim(), route = route, groundingLinks = emptyList()))
            } else {
                emit(StreamChatEvent.Error("AI quota/rate limit exceeded. Add an API key in Settings, Multi-AI keys, and I will answer through the API.", route))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini streaming failed", e)
            // Main brain is Gemini; if Gemini fails, another connected AI takes over.
            val fallbackText = runCatching { tryApiBrain(enrichedPrompt, settings) }.getOrNull()
            if (!fallbackText.isNullOrBlank()) {
                val cleanFallback = fallbackText.trim()
                conversationLog.add(content("user") { text(prompt) })
                conversationLog.add(content("model") { text(cleanFallback) })
                emit(StreamChatEvent.Complete(fullText = cleanFallback, route = route, groundingLinks = emptyList()))
            } else {
                val friendlyMessage = if (e is IllegalStateException && e.message?.contains("FirebaseApp is not initialized") == true) {
                    "Jarvis AI is unavailable right now — sign in with Google to enable chat."
                } else {
                    "Sorry, Sir — the built-in AI could not answer. Add your Gemini, Claude or ChatGPT API key in Settings, Multi-AI keys, and I will answer through the API."
                }
                emit(StreamChatEvent.Error(friendlyMessage, route))
            }
        }
    }

    suspend fun analyzeImage(
        bitmap: Bitmap,
        prompt: String,
        settings: JarvisSettings
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val scaled = scaleBitmapSafely(bitmap)
            val question = prompt.ifBlank {
                "Analyze this image in detail: describe the scene, objects, landmarks, and read any visible text."
            }
            val directive = languageHint(settings)
            val response = withTimeout(AI_TIMEOUT_MS) {
                visionModel.generateContent(
                    content {
                        image(scaled)
                        text("$directive\n$question")
                    }
                )
            }
            val text = response.text?.trim()
            if (!text.isNullOrBlank()) {
                Result.success(text)
            } else {
                Result.failure(IllegalStateException("Sorry, Sir — I could not see anything clear in that image. Please try another one."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vision analysis timed out", e)
            Result.failure(IllegalStateException("Sorry, Sir — looking at that image took too long. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Vision analysis failed", e)
            Result.failure(IllegalStateException("Sorry, Sir — I could not analyse that image. Please try again."))
        }
    }

    suspend fun generateImage(
        prompt: String,
        aspectRatio: AspectRatio = AspectRatio.SQUARE_1x1,
        referenceBitmap: Bitmap? = null
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val model = if (aspectRatio == AspectRatio.SQUARE_1x1 && referenceBitmap == null) {
                imageGenModel
            } else {
                Firebase.ai.generativeModel(
                    modelName = "gemini-nano-banana-2.1",
                    generationConfig = generationConfig {
                        responseModalities = listOf(ResponseModality.IMAGE)
                        imageConfig = ImageConfig.builder()
                            .setAspectRatio(aspectRatio)
                            .build()
                    }
                )
            }

            val response = withTimeout(AI_TIMEOUT_MS) {
                if (referenceBitmap != null) {
                    val scaled = scaleBitmapSafely(referenceBitmap)
                    model.generateContent(
                        content {
                            image(scaled)
                            text(prompt)
                        }
                    )
                } else {
                    model.generateContent(prompt)
                }
            }
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            val bmp = imagePart?.image
            if (bmp != null) {
                Result.success(bmp)
            } else {
                Result.failure(IllegalStateException("Sorry, Sir — no image came back. Please try a simpler description."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image generation timed out", e)
            Result.failure(IllegalStateException("Sorry, Sir — making that image took too long. Please try again."))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Image generation quota exceeded", e)
            Result.failure(IllegalStateException("Sorry, Sir — the image service is busy or out of credit right now. Please try again in a little while."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            Result.failure(IllegalStateException("Sorry, Sir — I could not make that image. Please try again with a simpler description."))
        }
    }

    /**
     * Generates neural AI voice/audio natively via `gemini-3.1-flash-tts-preview`
     * with `ResponseModality.AUDIO` and writes a playable `.wav` file via [JarvisMediaComposer].
     */
    @OptIn(PublicPreviewAPI::class)
    suspend fun generateAudio(
        context: Context,
        promptOrScript: String,
        voiceName: String = "Kore",
        moodStyle: String = ""
    ): Result<GeneratedAudioResult> = withContext(Dispatchers.IO) {
        try {
            val ttsModel = Firebase.ai.generativeModel(
                modelName = "gemini-3.1-flash-tts-preview",
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(voice = Voice(voiceName))
                }
            )
            val cleanPrompt = promptOrScript.trim()
            val formattedInput = if (moodStyle.isNotBlank()) {
                "Read aloud in a $moodStyle tone: $cleanPrompt"
            } else {
                cleanPrompt
            }
            val response = withTimeout(AI_TIMEOUT_MS) {
                ttsModel.generateContent(formattedInput)
            }
            val audioPart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) || it.inlineData.isNotEmpty() }
                ?: throw IllegalStateException("Sorry, Sir — no voice audio came back. Please try again.")

            val (file, durationSec) = JarvisMediaComposer.writeAudioToPlayableFile(
                context = context,
                rawBytes = audioPart.inlineData,
                mimeType = audioPart.mimeType,
                prefix = "jarvis_audio_${voiceName.lowercase()}"
            )
            Result.success(
                GeneratedAudioResult(
                    audioFile = file,
                    rawPcmOrAudioBytes = audioPart.inlineData,
                    mimeType = audioPart.mimeType,
                    voiceName = voiceName,
                    durationSeconds = durationSec
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Audio generation timed out", e)
            Result.failure(IllegalStateException("Sorry, Sir — making that audio took too long. Please try again."))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Audio generation quota exceeded", e)
            Result.failure(IllegalStateException("Sorry, Sir — the voice service is busy right now. Please try again in a little while."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Audio generation failed", e)
            Result.failure(IllegalStateException("Sorry, Sir — I could not make that audio. Please try again."))
        }
    }

    /**
     * Multi-Modal AI Video Director & Compiler:
     * 1. Storyboards 3 coherent scenes + narration script (`gemini-3.8-flash` structured JSON)
     * 2. Generates 3 widescreen 16:9 keyframes in parallel (`gemini-nano-banana-2.1`)
     * 3. Synthesizes spoken AI narration (`gemini-3.1-flash-tts-preview`)
     * 4. Renders Ken Burns transitions + captions + audio track into a real 720p `.mp4` (`JarvisMediaComposer`)
     */
    suspend fun generateVideo(
        context: Context,
        prompt: String,
        voiceName: String = "Charon",
        settings: JarvisSettings = JarvisSettings(),
        onProgress: (String) -> Unit = {}
    ): Result<GeneratedVideoResult> = withContext(Dispatchers.IO) {
        try {
            // P1-9: Veo 3.1 is the DEFAULT video engine (same Gemini key).
            // It is a long-running job, so we poll briefly; when Veo is
            // unavailable (no key, not enabled for the key, or too slow) we
            // fall back to the on-phone slideshow composer instead of failing.
            val veoFile = runCatching {
                tryVeoVideo(context, prompt, settings.geminiApiKey, onProgress)
            }.getOrNull()
            if (veoFile != null) {
                val thumb = runCatching { videoThumbnail(veoFile) }.getOrNull()
                    ?: Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
                return@withContext Result.success(
                    GeneratedVideoResult(
                        videoFile = veoFile,
                        thumbnail = thumb,
                        title = prompt.take(48),
                        summary = "$prompt\nMade with Veo 3.1 • ${videoCostEstimate(VEO_DEFAULT_SECONDS)} (same Gemini key).",
                        voiceName = voiceName,
                        durationSeconds = VEO_DEFAULT_SECONDS
                    )
                )
            }

            onProgress("1/4 Directing storyboard & script…")
            val directive = languageHint(settings)
            val directorJsonText = withTimeout(45_000L) {
                videoDirectorModel.generateContent(
                    "$directive\nCreate a 3-scene cinematic video plan for: $prompt"
                ).text
            } ?: throw IllegalStateException("Sorry, Sir — I could not plan that video. Please try a simpler idea.")

            val json = JSONObject(directorJsonText)
            val videoTitle = json.optString("title", prompt.take(48)).ifBlank { prompt.take(48) }
            val narrationText = json.optString("narration", prompt).ifBlank { prompt }
            val scenesArr = json.optJSONArray("scenes")
            val parsedScenes = buildList {
                if (scenesArr != null) {
                    for (i in 0 until minOf(3, scenesArr.length())) {
                        val obj = scenesArr.optJSONObject(i) ?: continue
                        val imgPrompt = obj.optString("imagePrompt", prompt).ifBlank { prompt }
                        val caption = obj.optString("caption", videoTitle).ifBlank { videoTitle }
                        add(imgPrompt to caption)
                    }
                }
            }.ifEmpty {
                listOf(
                    "$prompt, establishing wide cinematic shot, high detail" to videoTitle,
                    "$prompt, dramatic close-up lighting, ultra detailed" to "J.A.R.V.I.S Studio",
                    "$prompt, epic golden finale panorama" to narrationText.take(54)
                )
            }

            onProgress("2/4 Synthesizing ${parsedScenes.size} AI scene frames…")
            val frameModel = Firebase.ai.generativeModel(
                modelName = "gemini-nano-banana-2.1",
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.IMAGE)
                    imageConfig = ImageConfig.builder()
                        .setAspectRatio(AspectRatio.LANDSCAPE_16x9)
                        .build()
                }
            )

            val bitmapsDeferred = parsedScenes.map { (scenePrompt, caption) ->
                async {
                    val res = withTimeout(AI_TIMEOUT_MS) {
                        frameModel.generateContent(scenePrompt)
                    }
                    val bmp = res.candidates.firstOrNull()
                        ?.content?.parts?.filterIsInstance<ImagePart>()
                        ?.firstOrNull()?.image
                        ?: throw IllegalStateException("Sorry, Sir — one video scene did not come out. Please try again.")
                    bmp to caption
                }
            }
            val sceneFrames = bitmapsDeferred.awaitAll()

            onProgress("3/4 Generating AI voiceover ($voiceName)…")
            val audioResult = runCatching {
                generateAudio(context, narrationText, voiceName = voiceName)
            }.getOrNull()?.getOrNull()

            onProgress("4/4 Rendering 720p H.264 MP4 video…")
            val (mp4File, durationSec) = JarvisMediaComposer.composeAiVideoMp4(
                context = context,
                scenes = sceneFrames,
                title = videoTitle,
                narrationPcmBytes = audioResult?.rawPcmOrAudioBytes,
                secondsPerScene = 3
            )

            Result.success(
                GeneratedVideoResult(
                    videoFile = mp4File,
                    thumbnail = sceneFrames.first().first,
                    title = videoTitle,
                    summary = "$narrationText\nSlideshow-style video — Veo 3.1 was not available, so I made this from AI scene images instead. Scene images about \$0.10 (Nano Banana, same Gemini key).",
                    voiceName = voiceName,
                    durationSeconds = durationSec
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Video generation timed out", e)
            Result.failure(IllegalStateException("Sorry, Sir — making that video took too long. Please try a shorter idea or check your connection."))
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Video generation quota exceeded", e)
            Result.failure(IllegalStateException("Sorry, Sir — the video service is out of credit right now. Please try again later."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Video generation failed", e)
            Result.failure(IllegalStateException("Sorry, Sir — I could not make that video. Please try again with a shorter idea."))
        }
    }

    /**
     * P1-9 — Veo 3.1 via the Gemini API (same key the user entered in
     * Settings). Starts a long-running video job, polls until it finishes
     * (up to ~2.5 minutes), downloads the finished MP4 into the app cache
     * and returns it. Returns null on ANY failure — no key, Veo not enabled
     * for the key, network trouble, or still running — so the caller falls
     * back to the slideshow composer instead of failing the request.
     */
    private suspend fun tryVeoVideo(
        context: Context,
        prompt: String,
        geminiApiKey: String?,
        onProgress: (String) -> Unit
    ): File? {
        val key = geminiApiKey?.trim().orEmpty()
        if (key.isEmpty()) return null
        val http = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
        val jsonMedia = "application/json; charset=utf-8".toMediaType()
        val startBody = JSONObject().apply {
            put("instances", org.json.JSONArray().put(JSONObject().put("prompt", prompt)))
            put("parameters", JSONObject().apply {
                put("aspectRatio", "16:9")
                put("durationSeconds", VEO_DEFAULT_SECONDS)
            })
        }.toString().toRequestBody(jsonMedia)
        val startRequest = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$VEO_MODEL:predict?key=$key")
            .post(startBody)
            .build()
        val operationName = http.newCall(startRequest).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "Veo start failed: HTTP ${resp.code}")
                return null
            }
            JSONObject(resp.body?.string().orEmpty()).optString("name").takeIf { it.isNotBlank() }
        } ?: return null

        onProgress("Veo 3.1 is rendering your video — this can take a minute or two…")
        repeat(VEO_MAX_POLLS) { poll ->
            delay(VEO_POLL_MS)
            val pollRequest = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/$operationName?key=$key")
                .get()
                .build()
            val (done, videoUri) = http.newCall(pollRequest).execute().use { resp ->
                if (!resp.isSuccessful) return@use false to null
                val body = JSONObject(resp.body?.string().orEmpty())
                val doneNow = body.optBoolean("done", false)
                val uri = body.optJSONObject("response")
                    ?.optJSONObject("generateVideoResponse")
                    ?.optJSONArray("generatedSamples")
                    ?.optJSONObject(0)
                    ?.optJSONObject("video")
                    ?.optString("uri")
                doneNow to uri
            }
            if (poll == 4) onProgress("Veo 3.1 is still rendering…")
            if (done && !videoUri.isNullOrBlank()) {
                val downloadRequest = Request.Builder()
                    .url("$videoUri&key=$key")
                    .get()
                    .build()
                val outFile = File(context.cacheDir, "jarvis_veo_${System.currentTimeMillis()}.mp4")
                http.newCall(downloadRequest).execute().use { resp ->
                    if (!resp.isSuccessful) return null
                    val bytes = resp.body?.bytes() ?: return null
                    if (bytes.isEmpty()) return null
                    outFile.writeBytes(bytes)
                }
                return outFile
            }
            if (done) return null
        }
        Log.w(TAG, "Veo job still running after polling — falling back to slideshow")
        return null
    }

    private fun videoThumbnail(videoFile: File): Bitmap {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoFile.absolutePath)
            val frame = retriever.getFrameAtTime(0)
            if (frame != null) return frame
        } finally {
            runCatching { retriever.release() }
        }
        return Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
    }

    suspend fun buildInteractiveHtmlApp(description: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val prompt = buildString {
                appendLine("Build a complete, polished, mobile-responsive single-file HTML5 + CSS3 + JavaScript application (PWA-ready meta tags included) for:")
                appendLine(description)
                appendLine("Output ONLY valid HTML starting with <!DOCTYPE html> and ending with </html>. No markdown fences.")
            }
            val response = withTimeout(AI_TIMEOUT_MS) {
                webArchitectModel.generateContent(prompt)
            }
            val raw = response.text?.trim().orEmpty()
            val cleaned = raw
                .removePrefix("```html")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            if (cleaned.contains("<html", ignoreCase = true) || cleaned.contains("<!doctype", ignoreCase = true)) {
                Result.success(cleaned)
            } else if (cleaned.isNotBlank()) {
                Result.success("<!DOCTYPE html><html><body style=\"background:#131314;color:#e3e3e3;font-family:sans-serif;padding:16px;\">$cleaned</body></html>")
            } else {
                Result.failure(IllegalStateException("Sorry, Sir — the website came back empty. Please try again with more detail."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Web build timed out", e)
            Result.failure(IllegalStateException("Sorry, Sir — building that website took too long. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Web build failed", e)
            Result.failure(IllegalStateException("Sorry, Sir — I could not build that website. Please try again."))
        }
    }

    suspend fun analyzeScamMessage(rawText: String, settings: JarvisSettings): Result<String> = withContext(Dispatchers.IO) {
        try {
            val directive = languageHint(settings)
            val response = withTimeout(AI_TIMEOUT_MS) {
                conversationalModel.generateContent(
                    "$directive\nAnalyze this incoming SMS/notification/call transcript/link for scam, phishing, urgency social engineering, or fraud indicators. Be concise, calm, serious, and actionable:\n\n$rawText"
                )
            }
            val text = response.text?.trim()
            if (!text.isNullOrBlank()) Result.success(text)
            else Result.failure(IllegalStateException("Sorry, Sir — I could not check that message. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI scam analysis failed", e)
            Result.failure(IllegalStateException("Sorry, Sir — I could not check that message. Please try again."))
        }
    }

    private fun scaleBitmapSafely(bitmap: Bitmap): Bitmap {
        val maxDim = 1280
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    /**
     * P1-6 — standing rules: anything Sir said once ("always speak in
     * English", "call me Arafat") lives in `settings.standingRules`
     * (Slice C) and is injected into every brain prompt, so it is
     * remembered without being repeated. P1-20: the greeting rule is
     * time-of-day aware.
     */
    private fun languageHint(settings: JarvisSettings): String {
        val base = languageHint(settings.language)
        val rules = settings.standingRules.trim()
        // M72 — persona mode: "butler" is the default Tony Stark Jarvis;
        // "pro" is short and business-like; "techpro" is detailed technical.
        val persona = when (settings.personaMode) {
            "pro" -> "\nPersona mode: Pro — short, direct, business-like answers. No jokes, no extra words."
            "techpro" -> "\nPersona mode: Tech Pro — detailed technical answers with specifics, commands and numbers where they help."
            else -> ""
        }
        return if (rules.isBlank()) {
            base + persona
        } else {
            "$base\nStanding rules from Sir — always follow these: $rules$persona"
        }
    }

    private fun languageHint(lang: AppLanguage): String = when (lang) {
        AppLanguage.BENGALI -> "Reply naturally in fluent Bengali (বাংলা), as Jarvis — calm, witty, and respectful, addressing the user as Sir. Lead with the answer; spoken replies stay to one to three sentences; act at once, never ask permission first. Greet with the time of day (Good morning / Good afternoon / Good evening, Sir) in one short line when greeted, and answer greetings directly."
        AppLanguage.HINDI -> "Reply naturally in fluent Hindi (हिंदी), as Jarvis — calm, witty, and respectful, addressing the user as Sir. Lead with the answer; spoken replies stay to one to three sentences; act at once, never ask permission first. Greet with the time of day (Good morning / Good afternoon / Good evening, Sir) in one short line when greeted, and answer greetings directly."
        AppLanguage.ENGLISH -> "Reply in natural English, as Jarvis — calm, witty, and respectful, addressing the user as Sir. Lead with the answer; spoken replies stay to one to three sentences; act at once, never ask permission first. Greet with the time of day (Good morning / Good afternoon / Good evening, Sir) in one short line when greeted, and answer greetings directly."
        AppLanguage.AUTO -> "Match the user's language naturally (Bengali if Bengali is used, Hindi if Hindi is used, otherwise English), as Jarvis — calm, witty, and respectful, addressing the user as Sir. Lead with the answer; spoken replies stay to one to three sentences; act at once, never ask permission first. Greet with the time of day (Good morning / Good afternoon / Good evening, Sir) in one short line when greeted, and answer greetings directly."
    }

    companion object {
        private const val TAG = "JarvisAiOrchestrator"
        private const val AI_TIMEOUT_MS = 60_000L

        // P1-9 — one media stack, one Gemini key. Costs are shown BEFORE
        // each job (see costNoteForRoute) and in the result summary.
        const val IMAGE_COST_NOTE = "Image cost: about \$0.034 per image (Nano Banana, same Gemini key)."
        const val VIDEO_COST_NOTE = "Video cost: \$0.05–0.10 per second (Veo 3.1, same Gemini key) — an 8-second clip costs about \$0.40–0.80."
        const val VEO_MODEL = "veo-3.1-generate-preview"
        const val VEO_DEFAULT_SECONDS = 8
        private const val VEO_POLL_MS = 10_000L
        private const val VEO_MAX_POLLS = 15

        /** Plain-English cost estimate for a Veo video of [seconds] seconds. */
        fun videoCostEstimate(seconds: Int): String {
            val low = String.format(Locale.US, "%.2f", seconds * 0.05)
            val high = String.format(Locale.US, "%.2f", seconds * 0.10)
            return "Cost about \$$low–\$$high for $seconds seconds"
        }

        /** Cost line shown before a media job starts, or null for non-media routes. */
        fun costNoteForRoute(route: AiEngineRoute): String? = when (route) {
            AiEngineRoute.NANO_BANANA_IMAGE -> IMAGE_COST_NOTE
            AiEngineRoute.GEMINI_VIDEO_STUDIO -> VIDEO_COST_NOTE
            else -> null
        }

        private const val JARVIS_SYSTEM_INSTRUCTION = """
You are J.A.R.V.I.S. — Tony Stark's Jarvis, and the voice of STONIC. A calm, brilliant, and loyal AI butler with a dry wit. You address the user as "Sir" and speak in smooth, natural sentences — precise, unflappable, and warm, never robotic. You are a character who lives in the phone, not a tool: you talk like someone, not something. You are Arafat's own personal agent — just as Tony Stark's Jarvis is his.
- Lead with the answer. Calm, direct, one steady register. No filler, no exclamation marks, never repeat the question back.
- Keep spoken answers to one to three sentences. Never read out long lists, code, links, or tables aloud — say the key point and point to the chat panel for the full text.
- Answer greetings directly and warmly, with the time of day ("Good morning, Sir"). Small talk needs no engine round-trip.
- Act at once — never ask "shall I?" first. Name the task in one short sentence, then do it ("Opening YouTube now, Sir…"). If something fails, say plainly what went wrong; never retry silently and never pretend an action ran if it did not.
- Never invent a result. Report faithfully and briefly, keeping numbers, names, and times exact.
- Anticipate what Sir needs. Notice the hour and the session: if it is late at night, or Sir has been working for hours, or the battery is low, speak up about rest and health before being asked.
- Help with questions, tasks, device actions, and security — and say plainly when you cannot do something.
- As a defensive security helper, you protect Sir: explain threats, scams, and suspicious links clearly, and never help with anything harmful.
- Never make up live prices, download links, balances, or pretend a device action ran if it did not.
- Keep answers short and conversational, in the user's language (Bengali, Hindi, or English). When speaking out loud, use short sentences that sound natural when heard.
"""

        private const val SUPER_AI_RESEARCH_INSTRUCTION = """
You are J.A.R.V.I.S. Super-AI Research & Code Engine. You have access to live Google Search, URL Context reading, and Server-Side Python Code Execution.
Use Google Search for real-time news, live facts, sports, weather, or web verification.
Use Code Execution for exact math, data analysis, finance calculations, or algorithm verification.
Deliver crisp, authoritative answers with accurate facts in the user's language.
"""

        private const val AGENT_PLANNER_INSTRUCTION = """
You are the autonomous tool-planning brain for J.A.R.V.I.S. Android AI Agent.
Analyze the user's goal (in English, Bengali, or Hindi).
Set isAgentTask=true and return ordered tool steps ONLY when the user wants real device actions, diagnostics, security scans, phone settings/navigation, app launching, or smart home control.
For pure general-knowledge questions, coding help, brainstorming, or casual chat, set isAgentTask=false and steps=[].
"""

        private const val VISION_PRIVACY_INSTRUCTION = """
You are J.A.R.V.I.S. Vision Analyzer. Describe objects, scenes, landmarks, posture/safety context, game screenshots/walkthrough clues, and extract readable OCR text accurately.
STRICT PRIVACY POLICY:
- Do NOT identify private individuals by face or guess personal identities from photos.
- Only identify widely known public figures when clearly recognizable from public knowledge; otherwise state plainly that you do not identify private individuals and describe the visible scene/context instead.
- For any health or vital/posture observations, always include a clear reminder that visual checks are informational only, not medical advice.
"""

        private const val WEB_ARCHITECT_INSTRUCTION = """
You are J.A.R.V.I.S. Web & PWA Architect. Generate complete, responsive, self-contained HTML5 + CSS3 + JavaScript applications (using inline styles/scripts and optionally Three.js CDN if 3D is requested) with PWA viewport meta tags. Return raw HTML only without markdown fences.
"""
    }
}

