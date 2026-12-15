# J.A.R.V.I.S. — Google AI Studio A-to-Z Complete Master Build Prompt

> **নির্দেশনা:** নিচের **PART 1: COPY-PASTE MASTER PROMPT FOR GOOGLE AI STUDIO** অংশটি একদম শুরু থেকে শেষ পর্যন্ত কপি করে সরাসরি **Google AI Studio (`aistudio.google.com` → Build Mode)**-এ পেস্ট করুন। এতে আপনার শুরু থেকে শেষ পর্যন্ত সব পরিকল্পনা (`debug-45` পর্যন্ত পুরনো মাস্টার প্ল্যান + নতুন PDF আপডেট ১–১০ + রেফারেন্স ছবি + সর্বশেষ UI পরিবর্তন) একসাথে যুক্ত রয়েছে।

---

## PART 1: COPY-PASTE MASTER PROMPT FOR GOOGLE AI STUDIO

```text
Build a complete, production-ready, compile-safe, APK-ready Android AI Assistant application named "J.A.R.V.I.S." (Just A Rather Very Intelligent System) using Kotlin + Jetpack Compose (compileSdk 36, targetSdk 36, minSdk 26, applicationId: "com.aistudio.jarvisai.kxmzqr", namespace: "com.example") with Firebase Firestore, Room local database, OkHttp/Retrofit, On-Device ML Kit Face Detection / Embeddings, CameraX, and Google Gemini API integration.

================================================================================
SECTION 1: IDENTITY, OWNERSHIP & NON-NEGOTIABLE ENGINEERING RULES
================================================================================
1. **Owner & Solo Developer:** Arafat (Bangladesh, mobile-first development).
2. **Default Admin System Email:** `Jarvisintelligent00@gmail.com`
   - Exclusively used for Admin License governance, system/license email dispatch, and official JARVIS social/system operations. Never use any user's or owner's personal Gmail or personal social accounts.
3. **Zero Hallucination & Strict Action Rule (`debug-31` Rule):**
   - Execute ONLY what the user explicitly requests. Saying `"hi"` or `"hello"` must return a warm, polite butler greeting and NEVER open random apps or web browsers.
4. **White-Hat & Privacy Shield Only:**
   - Strictly refuse harmful hacking, unauthorized surveillance, or illegal requests.
   - Never hardcode any API keys, passwords, or license keys in source code or logs (BYOK — Bring Your Own Key in Settings, stored encrypted on device via Android Keystore / EncryptedSharedPreferences).
5. **Latest Release Feature Overrides:**
   - **"Call Jarvis" In-App Phone Dialer/Call Screen:** MUST remain **DISABLED / OMITTED** in this version. Do not generate any "Call Jarvis" phone dialer UI.
   - **No Manual Language Switcher Buttons:** Clean UI without language buttons; automatically detects and responds naturally in **Bangla, Hindi, or English**.
6. **Zero Bugs & Graceful Offline Resilience:**
   - Every screen, service, and tool must compile cleanly with zero missing imports and handle offline states gracefully with honest status indicators and local fallbacks.

================================================================================
SECTION 2: VISUAL DESIGN SYSTEM (GOOGLE GEMINI LAYOUT + JARVIS SIGNATURE THEME)
================================================================================
1. **Layout Philosophy:**
   - Clean, modern, distraction-free **Google Gemini AI-inspired** conversation layout with a floating pill composer (`Ask JARVIS...`), quick suggestion chips, inline source citations, and a slide-out navigation drawer.
2. **Signature Color Palette & Hero 3D Orb:**
   - **Background:** Deep Navy (`#04101F`) and elevated dark glass cards (`#0B192C`) with thin luminous borders.
   - **State Colors:** Cyan (`#00E5FF`) when idle/standby, rich **MCU Liquid Gold (`#FFB800` / `#FFD54F`)** when active/listening/speaking, and Crimson (`#EF4444`) strictly for intruder/security alerts.
   - **Hero Element:** An animated golden/cyan particle & wire-ring **3D-style JARVIS Orb** (inspired by Age of Ultron JARVIS core) that breathes gently in standby, pulses when listening, ripples dynamically with voice amplitude while speaking, and transitions into a glowing **Animated Screen Edge Border** during background wake-word activation (`"Jarvis"` or custom wake word).

================================================================================
SECTION 3: COMPLETE SCREEN-BY-SCREEN ARCHITECTURE (A TO Z)
================================================================================

### SCREEN 1: First-Time Setup Wizard & Guided Permissions
- **Welcome Stage:** Displays the Golden JARVIS Orb logo, full name *"Just A Rather Very Intelligent System"*, and plays spoken greeting: *"Setup your Jarvis, please setup your Jarvis."*
- **Step-by-Step Guided Permissions (One permission per screen with progress dots & morphing orb icon):**
  1. **Microphone Access** (Orb morphs into mic icon)
  2. **Camera Access** (Orb morphs into camera icon)
  3. **Real-Time Notification Listener Access**
  4. **Real-Time Call Screening / Phone State Access**
  5. **Accessibility Service** (with clear step-by-step Android Restricted-Settings unlock guide)
- **Personalization Step:**
  - Ask how JARVIS should address the user (`"Sir"`, `"Boss"`, `"Arafat"`, or custom title).
  - Configure custom Wake Word (default: `"Jarvis"` + optional Clap-to-Wake toggle).

### SCREEN 2: 6-Character License Hard Gate & 3-Tier System
- **Hard Gate Rule:** Core AI execution remains locked until a valid **6-character License Key** + user's API key are verified.
- **Strictly 3 License Tiers (No Extra Paid Tiers):**
  1. `Normal` (Free tier — requires free 6-char key + user's API key): Core chat, voice dictation, offline commands, basic security shield.
  2. `Premium` (Paid subscription — Monthly / Yearly / Lifetime): Full Multi-AI routing, Live Voice & Agent Mode, Smart Vision Scanner, Family & Known Identity Guard, App/Web Builder, Media Studio, priority tasks.
  3. `Admin` (Strictly for Owner Arafat only): Full unlocked access to the **Admin Control Dashboard** + all Premium features (`nothing locked or missing`).
- **Live Admin Verification & Key-Based Memory Recovery:**
  - Verifies the 6-character Admin key via SHA-256 hash + device PIN/Biometric lock, unlocking the Admin Control Dashboard immediately with a live `"Admin License Active"` badge.
  - Entering an existing valid 6-character key restores synced user preferences, memories, and enrolled Family & Known Identity profiles from Firestore.

### SCREEN 3: Main Home & Chat Mode (Google Gemini Style)
- **Top Bar:**
  - Drawer menu button (`≡`), small animated JARVIS Orb + `"JARVIS"` title + live status pill (`Online • Gemini Live` or `Offline Core`), quick **Family Guard** badge, quick **Admin** badge (when Admin unlocked), and toggle to **Live Voice & Agent Mode**.
- **Welcome & Quick Suggestion Chips:**
  - Centered greeting (*"Hello, Boss — আজ কীভাবে সাহায্য করতে পারি?"*) with one-tap suggestion chips (Family Identity Guard, Admin Dashboard, Scan Object & Safety, Call & Link Security, Smart Reminder).
- **Conversation Stream:**
  - Clean message feed (user messages in soft dark pills on right; JARVIS replies clean on left with small glowing orb avatar).
  - Inline **Source Citation Cards** (`[1]`, `[2]`) when live web search is used.
  - Collapsible **"Thought Process / Steps"** card and **Artifacts / Canvas Preview** bottom-sheet/panel when generating code, apps, or documents.
- **Floating Pill Composer (`Ask JARVIS...`):**
  - Rounded input pill at bottom with `+` tools sheet (Camera Vision, Family Identity Guard, Image/PDF Reader, App/Web Builder, Media Studio), Microphone dictation (with Rambler-style filler cleanup for Bangla/Hindi/English), and **Live Voice Waveform** button.

### SCREEN 4: Dedicated Live Voice & Agent Mode (Real-Time + Barge-In)
- **Full-Duplex Live Voice & Barge-In:**
  - Crystal-clear speech output (Fish Audio / ElevenLabs with native Android TTS fallback).
  - If the user speaks or taps the orb while JARVIS is speaking, JARVIS stops immediately (**Barge-in**) and listens.
- **Visual Agent Execution Loop (`Plan → Tool Use → Verify → Re-plan`):**
  - Displays a live 4-step tracker (`Plan`, `Tool Use`, `Verify`, `Re-plan`) alongside a **Tasks & Schedule** card, large centered animated Golden Orb, two-sided live captions, and active session timer.

### SCREEN 5: Family & Known Contacts Identity Guard ("নিজেসহ পরিবারের সবার পরিচিতি ও সম্পর্ক")
- Encrypted local (Room + Keystore) & Firestore-synced identity module where the user enrolls themselves, family members, and trusted people:
- **Required Enrollment Fields (Strictly 5 Fields per Person):**
  1. **Photo (`ছবি`):** Face photo captured via camera or gallery (extracts encrypted on-device facial embedding).
  2. **Full Name (`তার পুরো নাম`):** Complete name of the person.
  3. **Age (`তার বয়স`):** Age in years.
  4. **Relationship to User (`সে ইউজারের কী হয়`):** e.g., `Self / Owner`, `Sister / বোন`, `Mother / মা`, `Father / বাবা`, `Brother / ভাই`, `Friend`.
  5. **How JARVIS Should Call/Address Them (`জারভিস তাকে কী বলে ডাকবে`):** Exact spoken salutation/name JARVIS must use when greeting them (e.g., `"Boss"`, `"আসসালামু আলাইকুম আপু"`, `"মা"`).
- **Live Face Scan & Alarm Trigger Behavior (Works Both Online & Offline):**
  - When a person stands in front of JARVIS's camera (in Vision Guard / Sentry Scan mode or live camera check):
    1. JARVIS scans their face and compares embeddings against the enrolled **Family & Known Identity (`পরিচিতি ও পরিবার`)** database.
    2. **Match Found (`খুঁজে পেলে`):** JARVIS greets them warmly using their exact saved **How JARVIS Should Call Them (`কী বলে ডাকবে`)** name/title, displays their Name, Age, and Relationship on screen, and **DOES NOT trigger any alarm (`অ্যালার্ম ট্রিগার করবে না`)**.
    3. **No Match Found (`খুঁজে না পেলে`):** If the scanned person is NOT found in the enrolled list (and Guard Mode is armed), JARVIS immediately **triggers a security alarm (`অ্যালার্ম ট্রিগার করবে`)** — flashing a Crimson (`#EF4444`) alert overlay, sounding an audible warning tone, logging the event, and speaking a clear warning (*"সতর্কতা! অপরিচিত ব্যক্তি শনাক্ত হয়েছে, পরিচিতি তালিকায় পাওয়া যায়নি।"*).
  - Includes a toggle switch for **Alarm Guard Mode** so the user controls when unknown-person alarm triggering is armed or disarmed.

### SCREEN 6: Settings & Multi-AI Orchestrator (BYOK)
- **Multi-AI Keys & Models:**
  - Google Gemini (Primary Brain), OpenAI ChatGPT, Anthropic Claude, Groq, plus Fish Audio (API Key + Voice ID + Model) and ElevenLabs TTS with native Android TTS fallback.
- **Persona, Memory & Security Controls:**
  - Butler tone slider (Calm/Concise vs. Warm/Witty Stark-style butler), custom Wake Word, Address Name, Memory Manager (view/add/edit/delete saved memories), Privacy Bar (live network transparency), and App Lock (PIN/Biometric).

### SCREEN 7: Admin Control Dashboard (Admin License Only — Matches Reference Designs)
- **Header & Branding:** Deep Navy (`#04101F`) & Cyan (`#00E5FF`) + Gold (`#FFB800`) command interface with Shield `"J" JARVIS` logo, `"Welcome to Command, Admin"` title, `Jarvisintelligent00@gmail.com` badge, and live `"Admin License Active"` indicator.
- **4 Responsive Tabs (Mobile & Wide Screen):**
  1. **Overview:** Stat cards (`Active Agents`, `Current Tasks`, `System Integrity 99.8%`, `Response Latency`), **System Health & Agent Status** (`Core AI Engine`, `Memory Core`, `Communication Matrix`, `Secure Data Vault`), and **Memory Core Index** (`Encrypted Data`, `Offline Task Queue`, `Security Logs`).
  2. **Users & Licenses:** Users Directory (`Arafat (Solo Dev)` + enrolled users), Profile Inspector, **3-Tier Switcher** (`Normal`, `Premium`, `Admin (Owner)` locked strictly to Arafat), and **6-Character License Key Generator & Memory Recovery** (`GENERATE / REISSUE 6-CHAR KEY` + `100% Linked` recovery status).
  3. **System Config & AI Skills Registry:** Global parameters (`AES-256`, `gRPC-TLS`, `Uncapped Admin Rate Limit`) + AI Skills toggles (`Voice & Barge-in`, `Auto Bangla/Hindi/English`, `MCU Gold & Cyan Orb`, `Family Identity & Unknown Alarm`, `Offline Dual-Core`, `Real-Time Call & Link Firewall`).
  4. **Activity & Security Logs:** Real-time audit stream of license events, memory restores, family face scans, and security alerts.

================================================================================
SECTION 4: INTEGRATED CORE INTELLIGENCE MODULES (A TO Z)
================================================================================
1. **Human-Like Butler & Emotional Persona:**
   - Warm, loyal, intelligent, and subtly witty in everyday conversation; shifts immediately to calm, focused, and serious during security alerts or exam/work deadlines.
   - Auto-detects and replies naturally in **Bangla, Hindi, or English**.
2. **Context-Aware Smart Reminders & Proactive Briefing:**
   - Before blindly setting a casual reminder (e.g., *"Remind me tomorrow to book movie tickets"*), JARVIS checks upcoming exams, deadlines, or high-priority tasks. If a conflict exists, JARVIS politely advises the user first and only sets the reminder upon confirmation.
   - Proactive Morning/Daily Briefing summarizing tasks, schedule, and alerts.
3. **Full Online & Offline Dual-Core Engine:**
   - **Online:** Live Google Search grounding (with citations) + Multi-AI routing (Gemini primary, automatic failover to configured models).
   - **Offline:** On-device speech/intent engine, local commands (time, battery, Wi-Fi/Bluetooth/flashlight toggles, opening installed apps), on-device Family Identity face matching & unknown-person alarm trigger, local security rules, and an **Offline Task Queue** with a background `ConnectivityManager` Network Listener that auto-executes queued heavy tasks once internet returns.
4. **Real-Time Call (Including Call-Waiting) & Notification Security Guard:**
   - Uses `NotificationListenerService` and `CallScreeningService` / `TelephonyCallback` in both online and offline modes.
   - Analyzes incoming notifications, incoming calls, and second calls arriving during an active call (call-waiting) to detect phishing links, fake OTP/lottery scams, malware payloads, or suspicious callers, alerting the user immediately via overlay card and voice.
5. **Smart Camera Vision & Global Product/Object Details Scanner:**
   - Identifies any product, food item, medicine, device, or object held in front of the camera (`"দেখো তো এই জিনিসটার ডিটেইলস বের করো"`).
   - Searches live global sources and delivers a structured voice + screen report covering:
     - **Identity & Purpose** (What it is & how it is used)
     - **Live Market Price & Store Links**
     - **Components / Ingredients**
     - **Health & Safety Assessment** (Benefits, side effects, harmful chemicals, or personal safety rating).
6. **App Discovery, App/Website Builder & Media Studio:**
   - **App Discovery & Launcher:** Opens installed Android apps by English or Bangla names via Launch Intent, or discovers apps online with verified official links.
   - **App & Website Builder:** Generates complete responsive HTML/JS/React apps or project scaffolds from a single prompt with live preview and export.
   - **Media Studio:** Connects to Nano Banana (Gemini Image), Veo 3.1 (Video), and TTS audio generation using user keys.
7. **Deep Device Control & Autonomous Workflows:**
   - Executes screen navigation, taps, scrolling, and dictation via Android `AccessibilityService` with safety guardrails, plus scheduled routines and Gmail/Calendar tool actions using `Jarvisintelligent00@gmail.com` or authorized user workspace connectors.

================================================================================
SECTION 5: BUILD & DELIVERABLE OUTPUT REQUIREMENTS
================================================================================
- Generate complete, modular, compile-ready Android Kotlin + Jetpack Compose code with zero syntax errors or placeholder stubs:
  1. `AndroidManifest.xml` (with all permissions, Foreground Service, `NotificationListenerService`, `CallScreeningService`, `AccessibilityService`, FileProvider).
  2. `build.gradle.kts` (app & project level with AGP 9.1.1, Kotlin, Jetpack Compose Material3, Room + KSP, Retrofit/OkHttp, Moshi, CameraX, ML Kit Face Detection, Firebase Firestore).
  3. Room Database & Encrypted Storage (`FamilyIdentityEntity` with `photoUri`, `fullName`, `age`, `relationship`, `callAs`, `faceEmbedding`; `MemoryEntity`; `QueuedTaskEntity`; `SecurityAlertEntity`; `LicenseConfig`).
  4. Core Services & Engines (`MultiAiOrchestrator`, `OfflineTaskQueueWorker`, `FamilyFaceGuardEngine`, `JarvisNotificationGuardService`, `JarvisCallGuardService`, `JarvisAccessibilityService`, `VoiceAndBargeInManager`).
  5. Complete Jetpack Compose UI (`SetupWizardScreen`, `LicenseHardGateScreen`, `GeminiStyleMainChatScreen`, `LiveVoiceAgentScreen`, `FamilyIdentityGuardScreen`, `VisionProductScannerScreen`, `SecurityGuardScreen`, `SettingsByokScreen`, `AdminControlDashboardScreen`).
- Ensure the **"Call Jarvis"** in-app phone dialer/call screen is completely omitted/disabled in this release.
```

---

## PART 2: Google AI Studio-তে অ্যাপটি তৈরি ও APK বের করার ৩টি সহজ ধাপ (ফোন থেকে)

1. **Google AI Studio খুলুন:** ফোনের ব্রাউজারে `aistudio.google.com` ওপেন করে **Build** সেকশনে যান।
2. **Master Prompt পেস্ট করুন:** উপরের **PART 1**-এর সম্পূর্ণ ইংরেজি প্রম্পটটি কপি করে পেস্ট করুন এবং **Run / Build** দিন।
3. **GitHub-এ Push ও APK রিলিজ:** কোড তৈরি হলে **Sync to GitHub** বাটনে ক্লিক করে আপনার রিপোতে (`ajimarafat2-beep/J.A.R.V.I.S-just-Radhar-of-very-intelligent-system-`) পাঠান—GitHub Actions স্বয়ংক্রিয়ভাবে নতুন **APK** তৈরি করে রিলিজ সেকশনে দিয়ে দেবে!