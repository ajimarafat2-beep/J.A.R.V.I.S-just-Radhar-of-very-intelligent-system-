package com.example.agent

import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.util.Calendar
import java.util.Locale

/**
 * Slice C — phone-tool catalog (P1-5 first 10 + P2-1 expansion).
 *
 * Every tool here works only on the user's own phone and only does what the
 * user asked for in that message (debug-31 rule). Tools that Android no
 * longer lets an app do directly (Wi-Fi / Bluetooth toggle on Android 10+)
 * open the matching system panel instead of pretending they worked — the
 * answer string always says what actually happened.
 *
 * No tool sends, calls, deletes or shares anything without the user asking
 * for exactly that in the message. Nothing here leaves the phone except
 * through the apps the user named (SMS / WhatsApp / dialer).
 */
object JarvisPhoneTools {

    fun allTools(context: Context): List<ToolDefinition> {
        val appContext = context.applicationContext
        return listOf(
            ToolDefinition(
                name = "open_settings",
                description = "Open the phone Settings app.",
                keywords = listOf("open settings", "phone settings", "সেটিংস খোলো", "settings"),
                run = {
                    openIntent(appContext, Intent(Settings.ACTION_SETTINGS))
                    "Opening Settings, Sir."
                }
            ),
            ToolDefinition(
                name = "send_sms",
                description = "Send an SMS from the user's own messaging app.",
                keywords = listOf("send sms", "send a text", "send text", "sms", "মেসেজ পাঠাও"),
                run = { args -> sendSms(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "make_call",
                description = "Open the dialer with a number or a contact to call.",
                keywords = listOf("call ", "phone ", "কল করো", "dial "),
                run = { args -> makeCall(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "whatsapp",
                description = "Open WhatsApp, optionally to a number with a message.",
                keywords = listOf("whatsapp", "হোয়াটসঅ্যাপ"),
                run = { args -> openWhatsApp(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "open_map",
                description = "Open the map for a place or directions.",
                keywords = listOf("open map", "show map", "directions", "navigate", "ম্যাপ"),
                run = { args -> openMap(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "take_screenshot",
                description = "Take a screenshot of the current screen.",
                keywords = listOf("screenshot", "take a screenshot", "স্ক্রিনশট"),
                run = {
                    if (JarvisAccessibilityActions.takeScreenshot()) {
                        "Screenshot taken, Sir."
                    } else {
                        "I could not take a screenshot from here, Sir — Jarvis's accessibility " +
                            "service is off. Turn it on in Settings, or press Power + Volume Down."
                    }
                }
            ),
            ToolDefinition(
                name = "find_file",
                description = "Open the file manager to find a file by name.",
                keywords = listOf("find file", "search file", "find my file", "ফাইল খুঁজো"),
                run = { args -> findFile(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "set_alarm",
                description = "Set an alarm at a spoken time.",
                keywords = listOf("set an alarm", "set alarm", "alarm", "অ্যালার্ম"),
                run = { args -> setAlarm(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "calendar_event",
                description = "Add a calendar event from a spoken description.",
                keywords = listOf("add calendar", "add event", "schedule", "calendar event", "ক্যালেন্ডার"),
                run = { args -> addCalendarEvent(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "find_contact",
                description = "Find a contact by name.",
                keywords = listOf("find contact", "contact ", "কন্ট্যাক্ট"),
                run = { args -> findContact(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "set_brightness",
                description = "Set the screen brightness to a percentage.",
                keywords = listOf("brightness", "ব্রাইটনেস"),
                run = { args -> setBrightness(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "toggle_torch",
                description = "Turn the flashlight (torch) on or off.",
                keywords = listOf("torch", "flashlight", "টর্চ", "turn on the light"),
                run = { args -> toggleTorch(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "set_volume",
                description = "Set the media or ring volume to a percentage.",
                keywords = listOf("volume", "ভলিউম"),
                run = { args -> setVolume(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "do_not_disturb",
                description = "Turn Do Not Disturb on or off.",
                keywords = listOf("do not disturb", "dnd", "silent mode", "quiet mode"),
                run = { args -> toggleDnd(appContext, args["text"] ?: "") }
            ),
            ToolDefinition(
                name = "toggle_wifi",
                description = "Open Wi-Fi settings (Android does not let apps switch Wi-Fi directly).",
                keywords = listOf("wi-fi", "wifi", "ওয়াইফাই"),
                run = { toggleWifi(appContext) }
            ),
            ToolDefinition(
                name = "toggle_bluetooth",
                description = "Open Bluetooth settings (Android does not let apps switch Bluetooth directly).",
                keywords = listOf("bluetooth", "ব্লুটুথ"),
                run = { toggleBluetooth(appContext) }
            )
        )
    }

    // ---- helpers ----

    private fun openIntent(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /** Text after the first matching keyword, or the whole text. */
    private fun argAfter(text: String, vararg keywords: String): String {
        val lower = text.lowercase(Locale.US)
        for (keyword in keywords) {
            val idx = lower.indexOf(keyword.lowercase(Locale.US))
            if (idx >= 0) {
                return text.substring(idx + keyword.length).trim().trimStart(':', ',', '-', '—').trim()
            }
        }
        return text.trim()
    }

    private fun firstNumber(text: String): Int? =
        Regex("\\d+").find(text)?.value?.toIntOrNull()

    private fun sendSms(context: Context, text: String): String {
        // "send sms to 017... hello there" / "text Arafat saying hello"
        val rest = argAfter(text, "send sms to", "send sms", "send a text to", "send text to", "text ")
        val to = rest.substringBefore(" saying ").substringBefore(':').trim()
        val body = when {
            " saying " in rest.lowercase(Locale.US) -> rest.substringAfter(" saying ", "").trim()
            ':' in rest -> rest.substringAfter(':').trim()
            else -> ""
        }
        if (to.isBlank()) return "Who should I text, Sir? Tell me the number or name and the message."
        val uri = Uri.parse("smsto:" + Uri.encode(to))
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            if (body.isNotBlank()) putExtra("sms_body", body)
        }
        return if (openIntent(context, intent)) {
            "Opening your messaging app to text $to, Sir."
        } else {
            "Sorry, Sir — I could not open the messaging app."
        }
    }

    private fun makeCall(context: Context, text: String): String {
        val rest = argAfter(text, "call ", "phone ", "dial ", "কল করো ")
        val target = rest.substringBefore(" and ").trim()
        if (target.isBlank()) return "Who should I call, Sir?"
        val number = resolveContactNumber(context, target) ?: target
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))
        return if (openIntent(context, intent)) {
            "Opening the dialer for $target, Sir."
        } else {
            "Sorry, Sir — I could not open the dialer."
        }
    }

    /** Best-effort contact lookup; null when no permission or no match. */
    private fun resolveContactNumber(context: Context, name: String): String? {
        if (name.any { it.isDigit() }) return name.filter { it.isDigit() || it == '+' }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS)
            != PackageManager.PERMISSION_GRANTED
        ) return null
        return runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI, Uri.encode(name)
            )
            context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    private fun openWhatsApp(context: Context, text: String): String {
        val rest = argAfter(text, "whatsapp ")
        val digits = rest.filter { it.isDigit() || it == '+' }
        val pm = context.packageManager
        val launch = pm.getLaunchIntentForPackage("com.whatsapp")
            ?: return "WhatsApp is not installed on this phone, Sir."
        if (digits.length >= 8) {
            val body = rest.substringAfter(digits, "").trim()
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$digits")).apply {
                setPackage("com.whatsapp")
                if (body.isNotBlank()) putExtra("sms_body", body)
            }
            if (openIntent(context, intent)) return "Opening WhatsApp for $digits, Sir."
        }
        return if (openIntent(context, launch)) {
            "Opening WhatsApp, Sir."
        } else {
            "Sorry, Sir — I could not open WhatsApp."
        }
    }

    private fun openMap(context: Context, text: String): String {
        val place = argAfter(text, "open map", "show map", "directions to", "navigate to", "map ")
            .ifBlank { "" }
        val uri = if (place.isNotBlank()) {
            Uri.parse("geo:0,0?q=" + Uri.encode(place))
        } else {
            Uri.parse("geo:0,0?q=")
        }
        return if (openIntent(context, Intent(Intent.ACTION_VIEW, uri))) {
            if (place.isNotBlank()) "Opening the map for $place, Sir." else "Opening the map, Sir."
        } else {
            "Sorry, Sir — I could not open the map."
        }
    }

    private fun findFile(context: Context, text: String): String {
        val name = argAfter(text, "find file", "search file", "find my file", "ফাইল খুঁজো ")
        val pm = context.packageManager
        val filesApp = pm.getLaunchIntentForPackage("com.google.android.apps.nbu.files")
            ?: pm.getLaunchIntentForPackage("com.android.documentsui")
        if (filesApp != null && openIntent(context, filesApp)) {
            return if (name.isNotBlank()) {
                "Opening your files to look for \"$name\", Sir."
            } else {
                "Opening your files, Sir — tell me the file name to search for."
            }
        }
        return if (openIntent(context, Intent(android.provider.Settings.ACTION_SETTINGS))) {
            "I could not open the file manager directly, Sir — opening Settings instead."
        } else {
            "Sorry, Sir — I could not open the file manager."
        }
    }

    private fun setAlarm(context: Context, text: String): String {
        val lower = text.lowercase(Locale.US)
        // "in 10 minutes" -> relative alarm via AlarmManager is not user-visible;
        // use the system alarm clock intent for absolute times.
        val timeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(lower)
        val hour24: Int
        val minute: Int
        val inMinutes = Regex("in\\s+(\\d+)\\s*(min|minute)").find(lower)?.groupValues?.get(1)?.toIntOrNull()
        if (inMinutes != null) {
            val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, inMinutes) }
            hour24 = cal.get(Calendar.HOUR_OF_DAY)
            minute = cal.get(Calendar.MINUTE)
        } else if (timeMatch != null) {
            var hour = timeMatch.groupValues[1].toInt()
            minute = timeMatch.groupValues[2].toIntOrNull() ?: 0
            when (timeMatch.groupValues[3]) {
                "pm" -> if (hour < 12) hour += 12
                "am" -> if (hour == 12) hour = 0
            }
            hour24 = hour
        } else {
            return "What time should the alarm be, Sir? For example: \"set an alarm for 7 am\"."
        }
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour24)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, "Jarvis alarm")
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return if (openIntent(context, intent)) {
            "Opening the alarm clock for %02d:%02d, Sir.".format(hour24, minute)
        } else {
            "Sorry, Sir — I could not open the alarm clock."
        }
    }

    private fun addCalendarEvent(context: Context, text: String): String {
        val title = argAfter(text, "add calendar event", "add event", "add calendar", "schedule ")
            .substringBefore(" tomorrow").substringBefore(" at ").ifBlank { "Jarvis event" }
        val lower = text.lowercase(Locale.US)
        val cal = Calendar.getInstance()
        if ("tomorrow" in lower) cal.add(Calendar.DAY_OF_YEAR, 1)
        val timeMatch = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)").find(lower)
        if (timeMatch != null) {
            var hour = timeMatch.groupValues[1].toInt()
            val minute = timeMatch.groupValues[2].toIntOrNull() ?: 0
            when (timeMatch.groupValues[3]) {
                "pm" -> if (hour < 12) hour += 12
                "am" -> if (hour == 12) hour = 0
            }
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
        } else {
            cal.add(Calendar.HOUR_OF_DAY, 1)
        }
        cal.set(Calendar.SECOND, 0)
        val begin = cal.timeInMillis
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, begin + 60 * 60 * 1000L)
        }
        return if (openIntent(context, intent)) {
            "Opening your calendar to add \"$title\", Sir."
        } else {
            "Sorry, Sir — I could not open the calendar."
        }
    }

    private fun findContact(context: Context, text: String): String {
        val name = argAfter(text, "find contact", "contact ", "কন্ট্যাক্ট ")
        if (name.isBlank()) {
            return if (openIntent(context, Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))) {
                "Opening your contacts, Sir."
            } else {
                "Sorry, Sir — I could not open your contacts."
            }
        }
        val uri = Uri.withAppendedPath(
            ContactsContract.Contacts.CONTENT_FILTER_URI, Uri.encode(name)
        )
        return if (openIntent(context, Intent(Intent.ACTION_VIEW, uri))) {
            "Looking up $name in your contacts, Sir."
        } else {
            "Sorry, Sir — I could not open your contacts."
        }
    }

    private fun setBrightness(context: Context, text: String): String {
        val percent = (firstNumber(text) ?: return "What brightness, Sir? For example: \"brightness 50%\".")
            .coerceIn(5, 100)
        if (!Settings.System.canWrite(context)) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:" + context.packageName)
            }
            openIntent(context, intent)
            return "To change brightness I need the \"modify system settings\" permission, Sir — " +
                "I opened that settings page for you. Allow it once and I can do it directly."
        }
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                (percent * 255 / 100).coerceIn(1, 255)
            )
            "Brightness set to $percent%, Sir."
        }.getOrElse { "Sorry, Sir — I could not change the brightness." }
    }

    @Volatile
    private var torchOn = false

    private fun toggleTorch(context: Context, text: String): String {
        val lower = text.lowercase(Locale.US)
        val wantOn = when {
            "off" in lower || "বন্ধ" in lower -> false
            "on" in lower || "জ্বালাও" in lower -> true
            else -> !torchOn
        }
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull()
                ?: return "This phone has no flashlight, Sir."
            cameraManager.setTorchMode(cameraId, wantOn)
            torchOn = wantOn
            if (wantOn) "Torch on, Sir." else "Torch off, Sir."
        }.getOrElse {
            "Sorry, Sir — I could not control the torch. The camera permission may be off."
        }
    }

    private fun setVolume(context: Context, text: String): String {
        val percent = (firstNumber(text) ?: return "What volume, Sir? For example: \"volume 50%\".")
            .coerceIn(0, 100)
        return runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val stream = if ("ring" in text.lowercase(Locale.US)) {
                AudioManager.STREAM_RING
            } else {
                AudioManager.STREAM_MUSIC
            }
            val max = audio.getStreamMaxVolume(stream)
            audio.setStreamVolume(stream, (percent * max / 100), 0)
            "Volume set to $percent%, Sir."
        }.getOrElse { "Sorry, Sir — I could not change the volume." }
    }

    private fun toggleDnd(context: Context, text: String): String {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            openIntent(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            return "To switch Do Not Disturb I need notification-policy access, Sir — " +
                "I opened that settings page for you. Allow it once and I can do it directly."
        }
        val lower = text.lowercase(Locale.US)
        val wantOn = when {
            "off" in lower -> false
            "on" in lower -> true
            else -> nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_NONE
        }
        return runCatching {
            nm.setInterruptionFilter(
                if (wantOn) NotificationManager.INTERRUPTION_FILTER_NONE
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            if (wantOn) "Do Not Disturb is on, Sir." else "Do Not Disturb is off, Sir."
        }.getOrElse { "Sorry, Sir — I could not change Do Not Disturb." }
    }

    private fun toggleWifi(context: Context): String {
        // Android 10+ forbids apps from toggling Wi-Fi directly; the panel is
        // the honest path, and the user taps once.
        runCatching {
            @Suppress("DEPRECATION")
            val wifi = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            if (wifi.setWifiEnabled(!wifi.isWifiEnabled)) {
                return "Wi-Fi switched, Sir."
            }
        }
        val panel = Intent(Settings.Panel.ACTION_WIFI)
        return if (openIntent(context, panel)) {
            "Android does not let apps switch Wi-Fi directly, Sir — I opened the Wi-Fi panel for you."
        } else {
            "Sorry, Sir — I could not open the Wi-Fi settings."
        }
    }

    private fun toggleBluetooth(context: Context): String {
        runCatching {
            @Suppress("DEPRECATION")
            val adapter = BluetoothAdapter.getDefaultAdapter()
            if (adapter != null) {
                if (adapter.isEnabled) {
                    @Suppress("DEPRECATION")
                    if (adapter.disable()) return "Bluetooth off, Sir."
                } else {
                    @Suppress("DEPRECATION")
                    if (adapter.enable()) return "Bluetooth on, Sir."
                }
            }
        }
        val panel = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
        return if (openIntent(context, panel)) {
            "Android does not let apps switch Bluetooth directly, Sir — I opened the Bluetooth settings for you."
        } else {
            "Sorry, Sir — I could not open the Bluetooth settings."
        }
    }
}
