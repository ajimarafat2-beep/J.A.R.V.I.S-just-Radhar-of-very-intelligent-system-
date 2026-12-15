package com.example.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.license.JarvisLicenseManager
import com.example.license.JarvisLicenseTier
import com.example.license.LicenseStateSnapshot
import com.example.ui.theme.JarvisAdminDeepNavy
import com.example.ui.theme.JarvisAdminSurface
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBrightCyan
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import java.util.Locale

@Composable
fun JarvisLicenseGateScreen(
    licenseState: LicenseStateSnapshot,
    userEmail: String?,
    userDisplayName: String?,
    onActivateWithKey: (String) -> Unit,
    onActivateFreeNormal: () -> Unit,
    onClaimOwnerAdmin: (deviceUnlockedConfirmed: Boolean) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var keyInput by rememberSaveable { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }

    val isOwnerAccount = remember(userEmail) {
        val mail = userEmail?.trim()?.lowercase(Locale.US)
        mail == JarvisLicenseManager.PRIMARY_OWNER_EMAIL.lowercase(Locale.US) ||
            mail == JarvisLicenseManager.OWNER_ADMIN_EMAIL.lowercase(Locale.US)
    }

    val deviceCredentialLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onClaimOwnerAdmin(true)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisAdminDeepNavy)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    JarvisHologramOrb(size = 86.dp, activeGold = true)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "J.A.R.V.I.S License & Recovery Gate",
                        style = MaterialTheme.typography.headlineSmall,
                        color = JarvisGold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Signed in as ${userDisplayName ?: "Member"} • ${userEmail.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisBrightCyan,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JarvisLicenseTier.entries.forEach { tier ->
                            val badgeColor = when (tier) {
                                JarvisLicenseTier.NORMAL -> JarvisEmerald
                                JarvisLicenseTier.PREMIUM -> JarvisCyan
                                JarvisLicenseTier.ADMIN -> JarvisGold
                            }
                            Surface(
                                color = badgeColor.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${tier.displayName} • ${tier.keyPrefix}•••",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisAdminSurface),
                    border = BorderStroke(1.dp, JarvisBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "3 License Key Tiers",
                            style = MaterialTheme.typography.titleSmall,
                            color = JarvisGold,
                            fontWeight = FontWeight.Bold
                        )
                        JarvisLicenseTier.entries.reversed().forEach { tier ->
                            val accent = when (tier) {
                                JarvisLicenseTier.ADMIN -> JarvisGold
                                JarvisLicenseTier.PREMIUM -> JarvisBrightCyan
                                JarvisLicenseTier.NORMAL -> JarvisEmerald
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = accent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (tier == JarvisLicenseTier.ADMIN) "ADMIN (ME)" else tier.displayName.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "${tier.keyPrefix}••• — ${tier.summary}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JarvisTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            licenseState.newlyIssuedPlainKey?.let { issuedKey ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = JarvisEmerald.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, JarvisEmerald),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Issued ${(licenseState.newlyIssuedTier ?: licenseState.tier).displayName} Recovery Key",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = JarvisEmerald
                                )
                                Text(
                                    text = issuedKey,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = JarvisGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(issuedKey))
                                    copiedFeedback = true
                                },
                                modifier = Modifier.size(48.dp).testTag("license_copy_issued_key_button")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy license key", tint = JarvisEmerald)
                            }
                        }
                        if (copiedFeedback) {
                            Text(
                                text = "Copied to clipboard for future device recovery.",
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisEmerald,
                                modifier = Modifier.padding(start = 14.dp, bottom = 10.dp)
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisAdminSurface),
                    border = BorderStroke(1.dp, JarvisBrightCyan.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VpnKey, contentDescription = null, tint = JarvisBrightCyan)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Unlock with 6-Character License Key",
                                style = MaterialTheme.typography.titleMedium,
                                color = JarvisTextPrimary
                            )
                        }
                        Text(
                            text = "Enter your Admin (ADM•••), Premium (PRM•••), or Normal (NRM•••) key to activate or restore cloud memory.",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextMuted
                        )
                        OutlinedTextField(
                            value = keyInput,
                            onValueChange = { raw ->
                                keyInput = raw.uppercase(Locale.US).filter { it.isLetterOrDigit() }.take(6)
                            },
                            label = { Text("6-Char Key (e.g. ADM7K9 / PRM4X2 / NRM8Q5)") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("license_key_input")
                        )

                        licenseState.lastError?.let { err ->
                            Surface(
                                color = JarvisAlertRed.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, JarvisAlertRed),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    color = JarvisAlertRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { onActivateWithKey(keyInput) },
                            enabled = keyInput.length == 6,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisBrightCyan,
                                contentColor = JarvisNavy,
                                disabledContainerColor = JarvisSurfaceElevated
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("license_unlock_key_button")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Unlock & Recover Cloud Memory", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = JarvisAdminSurface),
                    border = BorderStroke(1.dp, JarvisBorder),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "New Device or First-Time Activation",
                            style = MaterialTheme.typography.titleMedium,
                            color = JarvisTextPrimary
                        )
                        Button(
                            onClick = onActivateFreeNormal,
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisEmerald, contentColor = JarvisNavy),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("license_activate_normal_button")
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Activate Free Normal Tier (Issue Key)", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (isOwnerAccount) {
                                    onClaimOwnerAdmin(true)
                                } else {
                                    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                                    @Suppress("DEPRECATION")
                                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && km?.isDeviceSecure == true) {
                                        km.createConfirmDeviceCredentialIntent(
                                            "Verify Owner Device Lock",
                                            "Confirm your device PIN, pattern, or fingerprint to unlock Owner Admin Console"
                                        )
                                    } else null
                                    if (intent != null) {
                                        deviceCredentialLauncher.launch(intent)
                                    } else {
                                        onClaimOwnerAdmin(false)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("license_claim_admin_button")
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isOwnerAccount) {
                                    "Claim Owner Admin License"
                                } else {
                                    "Verify Device Lock for Owner Admin"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, JarvisAlertRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("license_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = JarvisAlertRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Switch Google Account / Sign Out", color = JarvisAlertRed)
                }
            }
        }
    }
}
