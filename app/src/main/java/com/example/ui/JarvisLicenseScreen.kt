package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.license.LicenseManager
import com.example.license.LicenseTier
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary

/**
 * License gate (2026-11-30 spec, sections 10–11).
 *
 * HARD GATE: without a license key the app does nothing — this screen is
 * the whole app until a key is entered. Without BOTH a license key AND an
 * API key, Jarvis does no work (free users included).
 *
 * - Enter a 6-character key (Normal / Premium / Admin).
 * - No key? Get a free Normal key (name + country) — issued on this phone.
 * - Premium (monthly / yearly / lifetime) is bought through the Telegram
 *   channel/bot; the key arrives after payment and is entered here.
 * - First run: Arafat sets HIS admin key here (stored hashed only, never
 *   shown, never in code). The admin key unlocks the Admin Dashboard and
 *   every Premium feature instantly.
 * - The license key is the recovery: a key with a saved backup restores it.
 */
@Composable
fun JarvisLicenseEntryScreen(
    licenseManager: LicenseManager,
    onLicenseActivated: (LicenseTier) -> Unit,
    modifier: Modifier = Modifier
) {
    var keyInput by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var showFreeForm by remember { mutableStateOf(false) }
    var showAdminSetup by remember { mutableStateOf(false) }
    var issuedFreeKey by remember { mutableStateOf<String?>(null) }

    fun activate(key: String) {
        val tier = licenseManager.activateKey(key)
        if (tier == null) {
            message = "Unknown key, Sir — check the 6 characters and try again."
            return
        }
        val restored = licenseManager.restoreBackup()
        message = if (restored) "Welcome back, Sir — your backup is restored." else null
        onLicenseActivated(tier)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisNavy)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        JarvisHologramOrb(size = 120.dp, activeGold = true, animate = true)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Jarvis",
            style = MaterialTheme.typography.headlineLarge,
            color = JarvisGold,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "J.A.R.V.I.S. — Just A Rather Very Intelligent System",
            style = MaterialTheme.typography.bodyMedium,
            color = JarvisTextMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))

        Surface(
            color = JarvisSurface,
            border = BorderStroke(1.dp, JarvisBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Enter your license key",
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your license key is 6 characters. It is also your recovery — entering it restores your memory and all previous data.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextMuted
                )
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                    label = { Text("License key", color = JarvisTextMuted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = JarvisTextPrimary,
                        unfocusedTextColor = JarvisTextPrimary,
                        focusedBorderColor = JarvisCyan,
                        unfocusedBorderColor = JarvisBorder,
                        cursorColor = JarvisCyan
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { activate(keyInput) },
                    enabled = keyInput.length == LicenseManager.KEY_LENGTH,
                    colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text("Activate", fontWeight = FontWeight.Bold)
                }
                message?.let {
                    Text(text = it, color = JarvisGold, style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showFreeForm = !showFreeForm; showAdminSetup = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Get a free key", color = JarvisCyan)
                    }
                    OutlinedButton(
                        onClick = { showAdminSetup = !showAdminSetup; showFreeForm = false },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("I am the admin", color = JarvisCyan)
                    }
                }
            }
        }

        if (showFreeForm) {
            Spacer(modifier = Modifier.height(16.dp))
            var name by remember { mutableStateOf("") }
            var country by remember { mutableStateOf("") }
            var email by remember { mutableStateOf("") }
            Surface(
                color = JarvisSurface,
                border = BorderStroke(1.dp, JarvisBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Free Normal license",
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "A free license key is issued after your name and country. Keep the key safe — it is your recovery.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = JarvisTextMuted
                    )
                    LicenseField("Your name", name) { name = it }
                    LicenseField("Country", country) { country = it }
                    LicenseField("Email (optional)", email) { email = it }
                    Button(
                        onClick = {
                            if (name.isBlank() || country.isBlank()) {
                                message = "Name and country are required, Sir."
                                return@Button
                            }
                            val (_, key) = licenseManager.issueKey(
                                name = name, country = country, email = email,
                                links = "", tier = LicenseTier.NORMAL
                            )
                            issuedFreeKey = key
                            licenseManager.activateKey(key)
                            onLicenseActivated(LicenseTier.NORMAL)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = JarvisCyan, contentColor = JarvisNavy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Generate my free key", fontWeight = FontWeight.Bold)
                    }
                    issuedFreeKey?.let {
                        Text(
                            text = "Your free license key: $it — write it down, Sir.",
                            color = JarvisGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (showAdminSetup) {
            Spacer(modifier = Modifier.height(16.dp))
            var adminKey by remember { mutableStateOf("") }
            Surface(
                color = JarvisSurface,
                border = BorderStroke(1.dp, JarvisGold),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Admin setup — for Arafat only",
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisGold,
                        fontWeight = FontWeight.Bold
                    )
                    if (!licenseManager.hasAdminKey()) {
                        Text(
                            text = "First run: set your 6-character admin key here. It is stored hashed only and never shown again. It unlocks the Admin Dashboard and every Premium feature.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisTextMuted
                        )
                        OutlinedTextField(
                            value = adminKey,
                            onValueChange = { adminKey = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(6) },
                            label = { Text("Your admin key", color = JarvisTextMuted) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = JarvisTextPrimary,
                                unfocusedTextColor = JarvisTextPrimary,
                                focusedBorderColor = JarvisGold,
                                unfocusedBorderColor = JarvisBorder,
                                cursorColor = JarvisGold
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                if (licenseManager.setAdminKey(adminKey)) {
                                    activate(adminKey)
                                } else {
                                    message = "That did not work, Sir — the key must be 6 characters, and an admin key is already set."
                                }
                            },
                            enabled = adminKey.length == LicenseManager.KEY_LENGTH,
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("Set admin key", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = "An admin key is already set on this phone. Enter it in the key field above to unlock the Admin Dashboard.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisTextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Premium — monthly / yearly / lifetime — is bought through the Telegram channel and bot. After payment you receive a key; enter it here.",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisTextMuted,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Without a license key the app does nothing. Without a license key and an API key, Jarvis does no work.",
            style = MaterialTheme.typography.bodySmall,
            color = JarvisTextMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun LicenseField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, color = JarvisTextMuted) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = JarvisTextPrimary,
            unfocusedTextColor = JarvisTextPrimary,
            focusedBorderColor = JarvisCyan,
            unfocusedBorderColor = JarvisBorder,
            cursorColor = JarvisCyan
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
