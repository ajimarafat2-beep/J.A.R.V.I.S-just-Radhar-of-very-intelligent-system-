# Muse AI (Meta) — সম্পূর্ণ UI Design

তারিখ: 2026-12-15
কার জন্য: Arafat — Jarvis-এর UI বানানোর reference হিসেবে
ভিত্তি: Muse app-এর আসল screenshot (Arafat-এর নিজের ফোন থেকে, 2026-11-27) + Muse-এর official client documentation (Android / iOS / Web)

> Muse হলো Meta-র personal AI agent। প্রত্যেক user-এর নিজের agent, নিজের computer নিয়ে থাকে। App-এ আছে Android, iOS, Web (muse.ai), Mac app, আর WhatsApp/Instagram-এর ভেতরেও chat করা যায়।

---

## ১. Design language (সামগ্রিক স্টাইল)

- **Chat-first, agent-first:** পুরো app-এর কেন্দ্র হলো একটাই লম্বা conversation — main chat। বাকি সব (Feed, Ideas, Goals, Library) তার চারপাশে সাজানো।
- **Dark mode প্রধান:** screenshot-এ দেখা যায় প্রায় কালো background (#000000–#0A0A0A ধরনের), তার উপর গাঢ় ধূসর কার্ড/বাবল (#1C1C1E–#242426 ধরনের)। Light mode-ও আছে, Settings > Appearance থেকে light/dark বদলানো যায়, chat theme আর avatar size-ও বদলানো যায়।
- **বড় গোল কোণ (rounded corners):** message bubble, composer, বাটন — সবকিছুতেই বড় radius (প্রায় 24–28dp), pill আকৃতির বাটন বেশি।
- **Avatar-কেন্দ্রিক পরিচয়:** agent-এর avatar (default চরিত্রের নাম Jolly — নরম, গোলগাল, headphone পরা চরিত্র) আর নাম সবসময় chat-এর উপরে মাঝখানে থাকে। Avatar বদলানো যায়, নামও বদলানো যায়।
- **কম রং, বেশি contrast:** সাদা text, ধূসর secondary text, একটাই accent — user bubble-এ নীল (#0A84FF ধরনের iMessage-নীল)। Icon গুলো simple outline স্টাইলের।
- **কার্ড-ভিত্তিক:** file, ছবি, link, option, approval — সব chat-এর ভেতরে কার্ড হয়ে আসে, আলাদা screen-এ যেতে হয় না।

## ২. Main Chat screen (Android) — screenshot অনুযায়ী

### উপরের অংশ (Header)
- **বামে:** গোল ধূসর বাটনে hamburger (☰) — চাপলে side panel খোলে (chat list, tabs, spaces)। বাটনের কোণে ছোট নীল dot = নতুন কিছু আছে বোঝায়।
- **মাঝখানে:** agent-এর গোল avatar, তার নিচে গাঢ় pill-কার্ডে **নাম** (বড়, সাদা, bold) আর তার নিচে ছোট ধূসর **status লাইন** — agent এখন কী করছে তা লেখা থাকে (screenshot-এ: "Auditing app")। Avatar-এ tap করলে Status screen খোলে।
- **ডানে:** গোল pill বাটন **"Invite"** — বন্ধুকে invite করার share sheet খোলে।

### Message area
- **User message:** ডানদিকে, নীল bubble, সাদা text, বড় গোল কোণ। Bubble-এর নিচের কোণে ছোট গোল badge-এ reaction (👍) দেখা যেতে পারে।
- **Agent message:** বামে প্রায় পুরো width জুড়ে গাঢ় ধূসর বড় কার্ড, সাদা text। ভেতরে bullet list, **bold** অংশ, emoji — সব markdown স্টাইলে সাজানো।
- **Scroll-to-bottom বাটন:** উপরে scroll করলে মাঝখানে নীল গোল বাটনে ↓ arrow ভেসে ওঠে; চাপলে সর্বশেষ message-এ নেমে যায়।
- **Reaction:** message-এ long-press করলে reaction tray + menu (Reply, Copy, Select, Share, Delete নিজের message-এ)। Android-এ agent message-এ double-tap করলে heart reaction toggle হয়।
- **Swipe to reply:** message swipe করলে reply করা যায়।
- **File/image কার্ড:** ছবি, file, link chat-এ কার্ড আকারে আসে; ছবিতে tap করলে full-screen viewer (Save, Share, Copy, Delete)।

### Composer (নিচে লেখার জায়গা)
- পুরো width জুড়ে লম্বা গাঢ় ধূসর **pill** আকৃতির বাক্স।
- বামে **+** বাটন — ছবি/file attach করা যায়।
- মাঝখানে placeholder text: **"Message"** (ধূসর)।
- ডানে **microphone icon** — dictation (বলে লেখা) / voice note।
- লেখা শুরু করলে send বাটন আসে।

### Bottom navigation bar
Composer-এর নিচে ৫টা icon, label ছাড়া, শুধু icon:
1. **Chat** — speech bubble icon (selected হলে ভরা সাদা)
2. **Feed** — newspaper/list icon
3. **Ideas** — lightbulb icon
4. **Goals** — checkbox/tick icon
5. **Library** — grid/apps icon

Selected tab-এর icon সাদা ভরা, বাকিগুলো ধূসর outline। Tab-এর order বদলানো যায় (side panel-এ long-press করে drag), সর্বোচ্চ ৫টা tab নিচের bar-এ থাকে।

## ৩. Side panel (hamburger চাপলে)

- বাম দিক থেকে slide করে আসে।
- উপরে agent avatar + নাম, পাশে gear icon = Settings।
- **TABS section:** Chat, Feed, Ideas, Goals, Library — drag করে order বদলানো যায়।
- **SPACES section:** user-এর বানানো spaces (ছোট app/page) তালিকা।
- **Chat list:** main chat + side chats (বিষয় অনুযায়ী আলাদা আলাদা conversation), search করা যায়।
- নতুন side chat বানানো, archive করা যায়।

## ৪. বাকি Tab গুলো

- **Feed:** agent-এর লেখা ছোট ছোট editorial post-এর newspaper-স্টাইল তালিকা, schedule অনুযায়ী আসে। Feed prompt বদলে কী ধরনের post চাই তা বলা যায়।
- **Ideas:** agent-এর সাজানো idea কার্ড; পছন্দ হলে tap করলেই agent বানাতে শুরু করে, swipe করে dismiss করা যায়।
- **Goals:** user-এর লক্ষ্যের তালিকা (active/completed), প্রতিটার progress, subgoal বানানো যায়, drag করে সাজানো যায় (Android)।
- **Library:** agent-এর বানানো সব artifact (document, page, app), ছবি, file এক জায়গায়; pin, share, download, delete করা যায়।

## ৫. Status screen (avatar-এ tap করলে)

- **Activity:** agent সম্প্রতি কী কী কাজ করেছে তার log; চলমান কাজ থামানো যায়।
- **Approvals:** permission-এর অপেক্ষায় থাকা request গুলো।
- **Upcoming:** scheduled task/reminder-এর তালিকা ও run history; task মোছা যায়।
- **Identity** (Web/iPhone): avatar আর নাম বদলানো।

## ৬. Settings (Android) — কার্ড-গ্রুপ স্টাইল

Settings খোলে side panel-এর gear থেকে। প্রতিটা row আলাদা গাঢ় কার্ড-গ্রুপে, গোল কোণ, বামে icon + নাম, ডানে arrow। ক্রম অনুযায়ী:

1. Subscription (usage meter + upgrade)
2. Connectors (Gmail, GitHub, Facebook ইত্যাদি connect করার catalog, search সহ)
3. Wallet
4. Secure credentials store (saved login)
5. Permissions
6. Messaging channels (WhatsApp)
7. Devices (paired phone)
8. Notifications
9. Appearance (chat theme, avatar size, light/dark)
10. App lock (biometric)
11. Set as default assistant
12. Add to home screen
13. Data controls (AI training opt-out, import memory, download agent data, Reset)
14. Report an issue
15. Help & support
16. Legal info
17. Accounts Center
18. Log out

## ৭. Chat-এর ভেতরের বিশেষ UI উপাদান

- **Options widget:** agent প্রশ্ন করলে নিচে tap করার মতো pill বাটন আসে (যেমন "হ্যাঁ, করো" / "না") — এক tap-এ উত্তর।
- **Approval card:** agent কোনো গুরুত্বপূর্ণ কাজের আগে অনুমতি চাইলে কার্ড আসে; user Allow/Deny করে। Notification থেকেও Allow/Deny করা যায়।
- **Secure entry card:** password/API key দেওয়ার জন্য নিরাপদ ফর্ম — chat-এ password লিখতে হয় না।
- **Artifact কার্ড:** agent document/app বানালে chat-এ কার্ড আসে, tap করলে খোলে।
- **Voice note:** agent voice message পাঠাতে পারে, play বাটনসহ।
- **Thinking/status লাইন:** কাজ চলার সময় header-এর status লাইনে লেখা বদলায় (যেমন "Auditing app", "Working…")।
- **Reaction:** agent user-এর message-এ emoji reaction দিতে পারে।

## ৮. Gesture

- Long-press message = reaction + menu
- Swipe message = reply
- Double-tap agent message (Android) = heart
- Pinch/double-tap ছবি = zoom; pan করে dismiss
- ফোন shake = bug report
- Screenshot annotation করা যায়

## ৯. Web version (muse.ai)

- বামে সরু **icon rail**: উপরে Chat + Search, তার নিচে বাকি tab, তারপর Spaces। Search = Cmd+K quick palette।
- Chat column-এর উপরে মাঝখানে avatar + নাম; click করলে ডানদিকে Status panel খোলে।
- Settings একটা dialog, বাম rail-এর নিচের menu থেকে খোলে; ভেতরে General, Connectors, Wallet, Permissions, Data Controls ইত্যাদি pane।
- ছোট window-তে rail লুকিয়ে নিচে icon bar আসে (mobile-এর মতো)।

## ১০. Jarvis-এ এই UI কীভাবে বসবে (mapping)

| Muse AI | Jarvis |
|---|---|
| মাঝখানে avatar + নাম + status | ছোট golden orb + "Jarvis" + status ("Listening…", "Working, Sir") |
| বামে hamburger, ডানে Invite | বামে hamburger (chat list), ডানে orb/settings |
| নীল user bubble | Cyan (#00E5FF) বা gold user bubble, navy background (#04101F) |
| গাঢ় ধূসর agent কার্ড | গাঢ় navy কার্ড, সাদা text |
| Composer pill (+ / Message / mic) | একই, placeholder "Message Jarvis" |
| Bottom ৫ icon (Chat/Feed/Ideas/Goals/Library) | Chat / Agent / Mic (মাঝখানে বড়) / Goals / Settings — বা Muse-এর মতোই ৫টা |
| Feed / Ideas / Goals / Library tab | Jarvis-এ: Updates / Ideas / Tasks / Library |
| Status screen (Activity/Approvals/Upcoming) | Agent Mode-এর task + schedule panel |
| Settings কার্ড-গ্রুপ | একই স্টাইল, ভেতরে API keys, License, Voice, Wake word |
| Options pill বাটন | একই — এক tap-এ সিদ্ধান্ত |
| Approval card | Jarvis-এর ক্ষেত্রে Arafat-এর নিয়ম: permission না চেয়ে সরাসরি কাজ (white-hat সীমার ভেতরে) |

## ১১. AI Studio / Stitch-এ দেওয়ার মতো prompt (English)

```
Design a dark-mode Android AI agent app UI exactly in the style of Meta's Muse AI app:
- Near-black background, dark gray rounded cards (24dp corners), white text, gray secondary text, one blue accent.
- Chat screen: top-left circular hamburger button with a small blue dot; center top a circular avatar with a dark pill card under it showing the agent name in bold white and a small gray status line ("Working…"); top-right a pill "Invite" button.
- User messages: right-aligned blue bubbles with white text and large rounded corners, small reaction badge on the corner.
- Agent messages: full-width dark gray cards with markdown text, bullet lists and bold parts.
- A blue circular scroll-to-bottom button with a down arrow floating above the composer.
- Composer: full-width dark pill with a "+" button on the left, gray "Message" placeholder, microphone icon on the right.
- Bottom navigation: 5 icon-only tabs (chat bubble, feed, lightbulb, checkbox, grid); selected icon filled white, others gray outline.
- Side panel sliding from the left: avatar + name + gear icon, TABS and SPACES sections, chat list with search.
- Settings screen: grouped dark cards, each row with icon + label + chevron.
- In-chat elements: tappable option pills, approval cards, file/image cards, voice-note player.
Replace the avatar with a glowing golden particle orb, the name with "Jarvis", the background with deep navy #04101F, and the accent with cyan #00E5FF.
```

---

*নোট: রঙের hex মানগুলো screenshot থেকে আন্দাজ করা কাছাকাছি মান, Meta-র official design token নয়। Screen আর control-এর তালিকা Muse-এর official documentation অনুযায়ী; app version অনুযায়ী কিছু বদলাতে পারে।*

---

## ১২. Jarvis-এর জন্য Settings / Option পরিবর্তন (2026-12-15, Arafat-এর ফাইল অনুযায়ী)

> নিয়ম (Arafat, 2026-12-15): **রং আর মূল design বদলাবে না** — উপরের Muse AI design-ই থাকবে (কালো background, গাঢ় ধূসর কার্ড, সাদা text, নীল accent, pill composer, ৫ icon tab)। বদলাবে শুধু **settings, option আর screen-এর ভেতরের জিনিস** — Arafat-এর দেওয়া ফাইলগুলো (Master Prompt, AI Studio A-to-Z prompt, Autonomous AI Assistant code, বাংলা আপডেট পরিকল্পনা) অনুযায়ী।

### ১২.১ Bottom tab (৫টা icon, Muse-এর মতোই — শুধু কাজ বদলাবে)
1. **Chat** — speech bubble (Chat Mode)
2. **Agent** — lightbulb-এর জায়গায় Agent Mode (Live Voice + কাজের ধাপ)
3. **Wearable** — fit band / smart watch HUD hub
4. **Tasks** — checkbox icon (Tasks & Schedule, reminder, routine)
5. **Library** — grid icon (বানানো app/document/ছবি, Media Studio)

### ১২.২ Header option বদল
- বামে hamburger (side panel) — একই
- মাঝখানে avatar-এর জায়গায় **golden orb + "Jarvis" + status লাইন** (Ready, Sir / Listening… / Speaking… / Working… / Offline)
- ডানে Invite-এর জায়গায় **License tier badge** (Normal / Premium / Admin) — Admin হলে "Admin License Active" badge

### ১২.৩ Side panel option বদল
- Chat list + New Chat
- Agent Mode, Chat Mode (bottom slider দিয়েও বদলানো যায়)
- Family Identity Guard
- Wearable Hub
- Admin Dashboard (শুধু Admin license-এ দেখা যাবে)
- Settings (gear)

### ১২.৪ Composer option বদল
- Placeholder: "Message Jarvis"
- **+ বাটনের tools sheet:** Camera Vision (product/object scan), Family Identity Guard, Image/PDF Reader, App/Web Builder, Media Studio (ছবি/ভিডিও/অডিও)
- Mic = dictation (Bangla/Hindi/English auto-detect, কোনো language button নয়)
- পাশে **Live Voice waveform বাটন** — চাপলে Agent Mode

### ১২.৫ নতুন screen (Muse-এ নেই, Jarvis-এ আসবে)
1. **Setup Wizard** — orb logo + পুরো নাম, "Setup your Jarvis, please setup your Jarvis" voice, Get Start → mic → camera → notification → call screening → accessibility permission, একটা একটা করে, progress dotsসহ। শেষে: কী বলে ডাকবে (Sir/Boss/Arafat/custom) + wake word সেট করা।
2. **License Hard Gate** — ৬ অক্ষরের license key + API key ছাড়া app কাজ করবে না। ৩ tier: Normal (free), Premium (monthly/yearly/lifetime), Admin (শুধু Arafat)। Key দিলেই memory/backup ফিরে আসবে (key = recovery)।
3. **Agent Mode** — বড় orb, Plan → Tool Use → Verify → Re-plan ধাপের tracker, Tasks & Schedule কার্ড, দুই পাশে live caption, session timer, barge-in (কথার মাঝে বললে থামবে)।
4. **Family Identity Guard** — প্রতিজনের ৫টা তথ্য: ছবি, পুরো নাম, বয়স, সম্পর্ক, Jarvis কী বলে ডাকবে। চেনা মুখ হলে সেই নামে সালাম/সম্বোধন, অচেনা হলে (Guard Mode চালু থাকলে) লাল alert + alarm + voice warning। Alarm Guard toggle।
5. **Wearable Hub** — যেকোনো brand-এর fit band/smart watch connect, heart rate, steps, sleep, calories, battery, watch face, notification mirror, voice command দিয়ে watch control।
6. **Vision Scanner** — camera দিয়ে product/object/food/medicine scan → নাম, দাম, কাজ, উপাদান, স্বাস্থ্য/নিরাপত্তা report।
7. **Admin Dashboard** (শুধু Admin) — ৪ tab: Overview (stat কার্ড, system health), Users & Licenses (user তালিকা, tier বদল, ৬ অক্ষরের key generate/reissue), System Config & AI Skills (toggle গুলো), Activity & Security Logs।

### ১২.৬ Settings screen-এর নতুন option তালিকা (কার্ড-গ্রুপ স্টাইল একই থাকবে)
1. **License** — tier, key status, Premium কেনা (monthly/yearly/lifetime)
2. **Multi-AI Keys (BYOK)** — Gemini (main brain), ChatGPT, Claude, Groq — নিজের key নিজে বসাবে, encrypted থাকবে
3. **Voice** — Fish Audio (API key + Voice ID + model), ElevenLabs, device TTS fallback, voice speed
4. **Wake Word** — custom wake word, clap-to-wake toggle, edge light toggle
5. **Persona** — কী বলে ডাকবে (Sir/Boss/নাম), butler tone slider (calm ↔ witty)
6. **Memory Manager** — saved memory দেখা/যোগ/বদল/মোছা
7. **Family Identity Guard** — লোক যোগ করা, Alarm Guard toggle
8. **Wearable** — band/watch connect, sync, কোন data দেখাবে
9. **Security Guard** — notification guard, call screening guard (call-waitingসহ), link/OTP scam alert toggle
10. **Offline Mode** — offline core, offline task queue, internet ফিরলে auto-run
11. **Privacy Bar** — network-এ কী যাচ্ছে তার live হিসাব
12. **App Lock** — PIN/biometric
13. **Appearance** — light/dark, avatar/orb size (রং বদলানোর option নয়)
14. **Permissions** — mic, camera, notification, call, accessibility-র অবস্থা
15. **Data Controls** — backup/restore (license key দিয়ে), export, reset
16. **Admin Dashboard** — শুধু Admin license-এ
17. **Help & Support, Legal, Log out**

### ১২.৭ Chat-এর ভেতরের option বদল
- Quick suggestion chips: Family Guard, Admin Dashboard, Scan Object, Call & Link Security, Smart Reminder
- Source citation কার্ড [1] [2] (live search হলে)
- "Thought Process / Steps" collapsible কার্ড (agent কাজের ধাপ)
- Artifact/Canvas preview কার্ড (code/app/document বানালে)
- Security alert কার্ড (phishing/OTP scam/call সতর্কতা) — লাল accent শুধু এখানে
- Options pill বাটন — একই থাকবে
- Approval কার্ডের বদলে Jarvis সরাসরি কাজ করবে আর জানিয়ে দেবে (Arafat-এর নিয়ম), শুধু white-hat সীমা থাকবে

### ১২.৮ একটা অমিল — সিদ্ধান্ত বাকি
- বাংলা আপডেট পরিকল্পনার ৪ নম্বর পয়েন্টে **"Call Jarvis" call screen চাওয়া হয়েছে**, কিন্তু Master Prompt / AI Studio prompt-এ বলা হয়েছে এই version-এ **Call Jarvis বন্ধ/বাদ** থাকবে। কোনটা শেষ সিদ্ধান্ত, Arafat বললে সেই অনুযায়ী বসবে।
