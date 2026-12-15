package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.agent.JarvisAgentUiState
import com.example.license.JarvisLicenseManager
import com.example.license.JarvisLicenseTier
import com.example.ui.theme.JarvisAdminDeepNavy
import com.example.ui.theme.JarvisAdminSurface
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisBrightCyan
import com.example.ui.theme.JarvisCrimsonAlarm
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisCyanDim
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisLiquidGold
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import java.util.Calendar
import java.util.UUID

private data class IssuedKeyRecord(
    val plainKey: String,
    val tier: JarvisLicenseTier,
    val label: String
)

@Composable
fun JarvisAdminDashboardScreen(
    uiState: JarvisAgentUiState,
    onUpdateUserTier: (userId: String, tier: JarvisLicenseTier) -> Unit,
    onIssueUserKey: (userId: String, displayName: String, email: String, tier: JarvisLicenseTier) -> String,
    onToggleSkill: (skillKey: String, enabled: Boolean) -> Unit,
    onClearGuardLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var newMemberName by rememberSaveable { mutableStateOf("") }
    var newMemberEmail by rememberSaveable { mutableStateOf("") }
    var memberSearchQuery by rememberSaveable { mutableStateOf("") }
    var newMemberTier by rememberSaveable { mutableStateOf(JarvisLicenseTier.PREMIUM) }
    var lastIssuedPlainKey by remember { mutableStateOf(uiState.licenseState.newlyIssuedPlainKey) }
    var lastIssuedTier by remember { mutableStateOf(uiState.licenseState.newlyIssuedTier ?: uiState.licenseState.tier) }
    var copiedMessage by remember { mutableStateOf<String?>(null) }
    val sessionIssuedKeys = remember { mutableStateListOf<IssuedKeyRecord>() }

    val ownerEmail = uiState.licenseState.linkedEmail.ifBlank {
        uiState.signedInEmail ?: JarvisLicenseManager.PRIMARY_OWNER_EMAIL
    }
    val adminGreeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning, Admin"
            in 12..16 -> "Good afternoon, Admin"
            in 17..20 -> "Good evening, Admin"
            else -> "Command Center, Admin"
        }
    }

    val issueQuickKey: (JarvisLicenseTier, String, String, String) -> Unit = { tier, id, name, email ->
        val plain = onIssueUserKey(id, name, email, tier)
        lastIssuedPlainKey = plain
        lastIssuedTier = tier
        copiedMessage = null
        sessionIssuedKeys.removeAll { it.plainKey == plain }
        sessionIssuedKeys.add(0, IssuedKeyRecord(plainKey = plain, tier = tier, label = name))
    }

    val tabs = remember {
        listOf(
            GlassyNavTabItem("Overview", Icons.Filled.Dashboard, "admin_tab_overview"),
            GlassyNavTabItem("Keys & Users", Icons.Filled.Group, "admin_tab_users"),
            GlassyNavTabItem("Skills", Icons.Filled.Tune, "admin_tab_skills"),
            GlassyNavTabItem("Logs", Icons.Filled.Security, "admin_tab_logs")
        )
    }

    val adminCount = uiState.licenseState.managedUsers.count { it.tier == JarvisLicenseTier.ADMIN }
    val premiumCount = uiState.licenseState.managedUsers.count { it.tier == JarvisLicenseTier.PREMIUM }
    val normalCount = uiState.licenseState.managedUsers.count { it.tier == JarvisLicenseTier.NORMAL }
    val shieldScore = uiState.shieldState.report.overallScore
    val guardAlertCount = uiState.guardState.recentAlerts.size
    val enabledSkillsCount = uiState.licenseState.adminSkillsConfig.values.count { it }
    val totalSkillsCount = uiState.licenseState.adminSkillsConfig.size.coerceAtLeast(1)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(JarvisAdminDeepNavy)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Image 4-inspired Analytics Command Header
        Surface(
            color = JarvisAdminSurface,
            border = BorderStroke(1.dp, JarvisBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .background(JarvisCyanDim.copy(alpha = 0.20f), CircleShape)
                ) {
                    Text(
                        text = "JA",
                        style = MaterialTheme.typography.titleSmall,
                        color = JarvisCyanDim,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = adminGreeting,
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisTextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "J.A.R.V.I.S • $ownerEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    color = JarvisCyanDim,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Admin Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisAdminDeepNavy,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        GlassyNavTabBar(
            items = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            accentColor = JarvisCyanDim
        )

        lastIssuedPlainKey?.let { key ->
            val keyAccent = tierAccentColor(lastIssuedTier)
            Surface(
                color = keyAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, keyAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Key, contentDescription = null, tint = keyAccent)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${lastIssuedTier.displayName} License Key${copiedMessage?.let { " • $it" } ?: ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = keyAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = key,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Monospace,
                            color = keyAccent,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(key))
                            copiedMessage = "Copied"
                        },
                        modifier = Modifier.size(48.dp).testTag("admin_copy_generated_key_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy key", tint = keyAccent)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // 2-Column Sparkline KPI Cards (Image 4 Metric Cards)
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminSparkMetricCard(
                                title = "Admin Keys",
                                value = "$adminCount",
                                deltaLabel = "+Owner",
                                positive = true,
                                icon = Icons.Filled.AdminPanelSettings,
                                accent = JarvisLiquidGold,
                                sparkPoints = listOf(0.4f, 0.45f, 0.6f, 0.55f, 0.78f, 0.85f, 1.0f),
                                modifier = Modifier.weight(1f)
                            )
                            AdminSparkMetricCard(
                                title = "Premium Keys",
                                value = "$premiumCount",
                                deltaLabel = "+Pro Tier",
                                positive = true,
                                icon = Icons.Filled.Star,
                                accent = JarvisCyanDim,
                                sparkPoints = listOf(0.3f, 0.5f, 0.45f, 0.7f, 0.75f, 0.9f, 0.96f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminSparkMetricCard(
                                title = "Normal Keys",
                                value = "$normalCount",
                                deltaLabel = "Standard",
                                positive = true,
                                icon = Icons.Filled.Person,
                                accent = JarvisEmerald,
                                sparkPoints = listOf(0.35f, 0.42f, 0.5f, 0.48f, 0.65f, 0.72f, 0.88f),
                                modifier = Modifier.weight(1f)
                            )
                            AdminSparkMetricCard(
                                title = "Guard Alerts",
                                value = "$guardAlertCount",
                                deltaLabel = if (guardAlertCount == 0) "0% Risk" else "+$guardAlertCount Log",
                                positive = guardAlertCount == 0,
                                icon = Icons.Filled.NotificationsActive,
                                accent = if (guardAlertCount > 0) JarvisAlertRed else JarvisEmerald,
                                sparkPoints = if (guardAlertCount > 0) listOf(0.2f, 0.4f, 0.7f, 0.5f, 0.85f, 0.9f, 0.95f) else listOf(0.8f, 0.6f, 0.45f, 0.35f, 0.25f, 0.2f, 0.15f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminSparkMetricCard(
                                title = "Family Guard",
                                value = "${uiState.familyIdentities.size}",
                                deltaLabel = "${uiState.reminders.size} Reminders",
                                positive = true,
                                icon = Icons.Filled.Face,
                                accent = JarvisEmerald,
                                sparkPoints = listOf(0.25f, 0.45f, 0.6f, 0.58f, 0.76f, 0.84f, 0.92f),
                                modifier = Modifier.weight(1f)
                            )
                            AdminSparkMetricCard(
                                title = "Memories",
                                value = "${uiState.memories.size}",
                                deltaLabel = "$enabledSkillsCount/$totalSkillsCount Skills",
                                positive = true,
                                icon = Icons.Filled.Layers,
                                accent = JarvisBrightCyan,
                                sparkPoints = listOf(0.3f, 0.38f, 0.52f, 0.68f, 0.74f, 0.88f, 0.98f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Image 4 Stacked Bar Chart Card: License & Security Activity Pulse
                    item {
                        AdminActivityBarChartCard(
                            adminCount = adminCount,
                            premiumCount = premiumCount,
                            normalCount = normalCount,
                            memoriesCount = uiState.memories.size,
                            shieldScore = shieldScore
                        )
                    }

                    // 3 License Key Types — Instant Generator (Preserved)
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JarvisAdminSurface),
                            border = BorderStroke(1.dp, JarvisLiquidGold.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "3 License Key Types — Instant Generator",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = JarvisLiquidGold,
                                    fontWeight = FontWeight.Bold
                                )
                                LicenseTierGeneratorRow(
                                    title = "Admin Key (For Me)",
                                    prefixHint = "ADM•••",
                                    description = "Full owner control, user key issuance, skills & logs ($ownerEmail)",
                                    icon = Icons.Filled.AdminPanelSettings,
                                    accent = JarvisLiquidGold,
                                    buttonLabel = "Generate Admin",
                                    buttonTag = "admin_gen_admin_key_button",
                                    onClick = {
                                        issueQuickKey(
                                            JarvisLicenseTier.ADMIN,
                                            "owner_arafat",
                                            uiState.signedInDisplayName ?: "Arafat (Owner Admin)",
                                            ownerEmail
                                        )
                                    }
                                )
                                LicenseTierGeneratorRow(
                                    title = "Premium Key (Pro)",
                                    prefixHint = "PRM•••",
                                    description = "AI Studio, Live Voice Barge-In, Family Guard & Smart Reminders",
                                    icon = Icons.Filled.Star,
                                    accent = JarvisCyanDim,
                                    buttonLabel = "Generate Premium",
                                    buttonTag = "admin_gen_premium_key_button",
                                    onClick = {
                                        issueQuickKey(
                                            JarvisLicenseTier.PREMIUM,
                                            UUID.randomUUID().toString(),
                                            "Premium Member #${premiumCount + 1}",
                                            "premium${premiumCount + 1}@jarvis.local"
                                        )
                                    }
                                )
                                LicenseTierGeneratorRow(
                                    title = "Normal Key (Standard)",
                                    prefixHint = "NRM•••",
                                    description = "Core J.A.R.V.I.S Chat, Offline Phone Control & Basic Shield",
                                    icon = Icons.Filled.Person,
                                    accent = JarvisEmerald,
                                    buttonLabel = "Generate Normal",
                                    buttonTag = "admin_gen_normal_key_button",
                                    onClick = {
                                        issueQuickKey(
                                            JarvisLicenseTier.NORMAL,
                                            UUID.randomUUID().toString(),
                                            "Normal Member #${normalCount + 1}",
                                            "normal${normalCount + 1}@jarvis.local"
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Image 4 Shield Pulse Arc Gauge + Needs Attention Card
                    item {
                        AdminShieldPulseCard(
                            shieldScore = shieldScore,
                            linkedPercent = uiState.licenseState.recoveryLinkedPercent,
                            recoveryStatus = uiState.licenseState.recoveryStatus,
                            aiProvider = uiState.activeByokAiProvider.displayName,
                            ttsProvider = uiState.activeByokTtsProvider.displayName
                        )
                    }

                    item {
                        AdminNeedsAttentionCard(
                            threatCount = uiState.shieldState.report.highRiskApps.size,
                            guardAlertCount = guardAlertCount,
                            disabledSkills = totalSkillsCount - enabledSkillsCount,
                            onInspectLogs = { selectedTab = 3 },
                            onInspectSkills = { selectedTab = 2 },
                            onInspectUsers = { selectedTab = 1 }
                        )
                    }
                }

                1 -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JarvisAdminSurface),
                            border = BorderStroke(1.dp, JarvisCyanDim.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Issue Custom 6-Char License Key", style = MaterialTheme.typography.titleSmall, color = JarvisLiquidGold)
                                OutlinedTextField(
                                    value = newMemberName,
                                    onValueChange = { newMemberName = it },
                                    label = { Text("Member Name (leave blank for auto)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = newMemberEmail,
                                    onValueChange = { newMemberEmail = it },
                                    label = { Text("Google Email (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    JarvisLicenseTier.entries.forEach { t ->
                                        val chipAccent = tierAccentColor(t)
                                        FilterChip(
                                            selected = newMemberTier == t,
                                            onClick = { newMemberTier = t },
                                            label = {
                                                Text(
                                                    if (t == JarvisLicenseTier.ADMIN) "Admin (Me)" else t.displayName
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = chipAccent.copy(alpha = 0.22f),
                                                selectedLabelColor = chipAccent
                                            )
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        val resolvedName = newMemberName.ifBlank {
                                            if (newMemberTier == JarvisLicenseTier.ADMIN) "Arafat (Owner Admin)" else "${newMemberTier.displayName} Member"
                                        }
                                        val resolvedEmail = newMemberEmail.ifBlank {
                                            if (newMemberTier == JarvisLicenseTier.ADMIN) ownerEmail else ""
                                        }
                                        issueQuickKey(
                                            newMemberTier,
                                            if (newMemberTier == JarvisLicenseTier.ADMIN && resolvedEmail.equals(ownerEmail, true)) "owner_arafat" else UUID.randomUUID().toString(),
                                            resolvedName,
                                            resolvedEmail
                                        )
                                        newMemberName = ""
                                        newMemberEmail = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = JarvisCyanDim, contentColor = JarvisNavy),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_issue_new_key_button")
                                ) {
                                    Text("Generate ${newMemberTier.keyPrefix}••• ${newMemberTier.displayName} Key", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (sessionIssuedKeys.isNotEmpty()) {
                        item {
                            Text(
                                text = "Recently Issued Keys (Tap Copy)",
                                style = MaterialTheme.typography.titleSmall,
                                color = JarvisLiquidGold
                            )
                        }
                        items(sessionIssuedKeys, key = { it.plainKey }) { issued ->
                            val accent = tierAccentColor(issued.tier)
                            Surface(
                                color = accent.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${issued.tier.displayName.uppercase()} • ${issued.label}", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                                        Text(issued.plainKey, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace, color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(issued.plainKey)) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${issued.plainKey}", tint = accent)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Managed Users & Tier Directory (${uiState.licenseState.managedUsers.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = JarvisCyanDim
                            )
                            OutlinedTextField(
                                value = memberSearchQuery,
                                onValueChange = { memberSearchQuery = it },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = JarvisTextMuted) },
                                placeholder = { Text("Search member, email or key hint...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    val filteredMembers = uiState.licenseState.managedUsers.filter { member ->
                        val q = memberSearchQuery.trim()
                        q.isEmpty() ||
                            member.displayName.contains(q, ignoreCase = true) ||
                            member.email.contains(q, ignoreCase = true) ||
                            member.keyHint.contains(q, ignoreCase = true) ||
                            member.tier.displayName.contains(q, ignoreCase = true)
                    }

                    items(filteredMembers, key = { it.id }) { member ->
                        val memberAccent = tierAccentColor(member.tier)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = JarvisAdminSurface),
                            border = BorderStroke(1.dp, memberAccent.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = memberAccent)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(member.displayName, style = MaterialTheme.typography.titleSmall, color = JarvisTextPrimary)
                                        Text("${member.email} • Key ${member.keyHint}", style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
                                    }
                                    Surface(
                                        color = memberAccent.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, memberAccent.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = member.tier.displayName.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = memberAccent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    JarvisLicenseTier.entries.forEach { tier ->
                                        FilterChip(
                                            selected = member.tier == tier,
                                            onClick = { onUpdateUserTier(member.id, tier) },
                                            label = { Text(tier.displayName) }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        issueQuickKey(member.tier, member.id, member.displayName, member.email)
                                    },
                                    border = BorderStroke(1.dp, memberAccent),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp)
                                ) {
                                    Text("Regenerate ${member.tier.displayName} Key (${member.tier.keyPrefix}•••)", color = memberAccent)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val labels = mapOf(
                        "live_voice_barge_in" to "Live Voice Barge-In & Orb Pulse",
                        "auto_lang_bn_hi_en" to "Auto-Detect Bangla • Hindi • English",
                        "family_face_alarm_guard" to "Family Face Identity & Intruder Alarm",
                        "call_waiting_scam_guard" to "Call & Call-Waiting Scam Guard",
                        "notif_phishing_shield" to "Notification Phishing Shield",
                        "vision_product_scanner" to "Product & Health Vision Scanner",
                        "context_smart_reminders" to "Context-Aware Smart Reminders",
                        "offline_dual_core" to "Offline Dual-Core NLP Engine"
                    )
                    items(uiState.licenseState.adminSkillsConfig.entries.toList(), key = { it.key }) { (key, enabled) ->
                        Surface(
                            color = JarvisAdminSurface,
                            border = BorderStroke(1.dp, JarvisBorder),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = labels[key] ?: key,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { onToggleSkill(key, it) },
                                    modifier = Modifier.testTag("admin_skill_$key")
                                )
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Security & Threat Audit Feed (${uiState.guardState.recentAlerts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = JarvisCyanDim
                            )
                            OutlinedButton(
                                onClick = onClearGuardLogs,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Clear Feed", color = JarvisCrimsonAlarm)
                            }
                        }
                    }
                    if (uiState.guardState.recentAlerts.isEmpty()) {
                        item {
                            Surface(color = JarvisAdminSurface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = JarvisEmerald)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("All monitored channels clear. No active guard incidents.", style = MaterialTheme.typography.bodySmall, color = JarvisEmerald)
                                }
                            }
                        }
                    } else {
                        items(uiState.guardState.recentAlerts, key = { it.id }) { alert ->
                            Surface(
                                color = JarvisAdminSurface,
                                border = BorderStroke(1.dp, JarvisCrimsonAlarm.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${alert.sourceType} • ${alert.riskLevel}", style = MaterialTheme.typography.labelMedium, color = JarvisGold, fontWeight = FontWeight.Bold)
                                    Text(alert.senderOrNumber, style = MaterialTheme.typography.bodySmall, color = JarvisBrightCyan)
                                    Text(alert.summary, style = MaterialTheme.typography.bodySmall, color = JarvisTextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun tierAccentColor(tier: JarvisLicenseTier): Color {
    return when (tier) {
        JarvisLicenseTier.ADMIN -> JarvisLiquidGold
        JarvisLicenseTier.PREMIUM -> JarvisCyanDim
        JarvisLicenseTier.NORMAL -> JarvisEmerald
    }
}

@Composable
private fun AdminSparkMetricCard(
    title: String,
    value: String,
    deltaLabel: String,
    positive: Boolean,
    icon: ImageVector,
    accent: Color,
    sparkPoints: List<Float>,
    modifier: Modifier = Modifier
) {
    val badgeColor = if (positive) JarvisEmerald else JarvisAlertRed
    Surface(
        color = JarvisAdminSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = JarvisTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(JarvisSurfaceElevated, RoundedCornerShape(8.dp))
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
            }

            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = JarvisTextPrimary,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = deltaLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .width(56.dp)
                        .height(22.dp)
                ) {
                    if (sparkPoints.size >= 2) {
                        val stepX = size.width / (sparkPoints.size - 1)
                        val path = Path()
                        sparkPoints.forEachIndexed { i, v ->
                            val x = i * stepX
                            val y = size.height * (1f - v.coerceIn(0.05f, 0.95f))
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = badgeColor,
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminActivityBarChartCard(
    adminCount: Int,
    premiumCount: Int,
    normalCount: Int,
    memoriesCount: Int,
    shieldScore: Int
) {
    val barLabels = remember { listOf("ADM", "PRM", "NRM", "MEM", "SHD", "NOW") }
    val primaryBars = remember(adminCount, premiumCount, normalCount, memoriesCount, shieldScore) {
        listOf(
            (adminCount * 0.25f).coerceIn(0.25f, 0.72f),
            (premiumCount * 0.22f + 0.28f).coerceIn(0.25f, 0.75f),
            (normalCount * 0.18f + 0.22f).coerceIn(0.22f, 0.70f),
            (memoriesCount * 0.08f + 0.30f).coerceIn(0.26f, 0.76f),
            (shieldScore / 130f).coerceIn(0.30f, 0.80f),
            0.55f
        )
    }
    val stackedBars = remember(adminCount, premiumCount, normalCount) {
        listOf(0.20f, 0.26f, 0.22f, 0.18f, 0.16f, 0.24f)
    }

    Surface(
        color = JarvisAdminSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "License Tiers & Security Pulse",
                        style = MaterialTheme.typography.titleSmall,
                        color = JarvisTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Primary: Core Activity • Muted: Tier Capacity",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }
                Surface(
                    color = JarvisCyanDim,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "Live Telemetry",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisAdminDeepNavy,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            val chartGridColor = JarvisBorder.copy(alpha = 0.55f)
            val chartTopStackColor = JarvisCyanDim
            val chartBottomStackColor = JarvisEmerald
            val chartTrendColor = JarvisTextPrimary.copy(alpha = 0.85f)
            val chartDotBg = JarvisAdminDeepNavy
            val chartDotFg = JarvisTextPrimary

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                val count = barLabels.size
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.42f).coerceAtMost(28.dp.toPx())
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                for (g in 1..3) {
                    val y = size.height * (g / 4f)
                    drawLine(chartGridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                }

                val trendPath = Path()
                for (i in 0 until count) {
                    val cx = slotWidth * i + slotWidth / 2f
                    val baseH = size.height * primaryBars[i]
                    val topH = size.height * stackedBars[i]
                    val totalTop = (size.height - baseH - topH).coerceAtLeast(6.dp.toPx())

                    // Top stack
                    drawRoundRect(
                        color = chartTopStackColor,
                        topLeft = Offset(cx - barWidth / 2f, totalTop),
                        size = Size(barWidth, topH + 6.dp.toPx()),
                        cornerRadius = corner
                    )
                    // Bottom stack
                    drawRoundRect(
                        color = chartBottomStackColor,
                        topLeft = Offset(cx - barWidth / 2f, size.height - baseH),
                        size = Size(barWidth, baseH),
                        cornerRadius = corner
                    )

                    val dotY = (size.height - baseH * 0.7f).coerceIn(12f, size.height - 10f)
                    if (i == 0) trendPath.moveTo(cx, dotY) else trendPath.lineTo(cx, dotY)
                }
                drawPath(trendPath, color = chartTrendColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                for (i in 0 until count) {
                    val cx = slotWidth * i + slotWidth / 2f
                    val baseH = size.height * primaryBars[i]
                    val dotY = (size.height - baseH * 0.7f).coerceIn(12f, size.height - 10f)
                    drawCircle(color = chartDotBg, radius = 4.dp.toPx(), center = Offset(cx, dotY))
                    drawCircle(color = chartDotFg, radius = 2.5.dp.toPx(), center = Offset(cx, dotY))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                barLabels.forEach { lbl ->
                    Text(
                        text = lbl,
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminShieldPulseCard(
    shieldScore: Int,
    linkedPercent: Int,
    recoveryStatus: String,
    aiProvider: String,
    ttsProvider: String
) {
    Surface(
        color = JarvisAdminSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Shield & Engine Pulse", style = MaterialTheme.typography.titleSmall, color = JarvisTextPrimary, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(110.dp, 76.dp)
                ) {
                    val pulseTrackColor = JarvisSurfaceElevated
                    val pulseFillColor = JarvisEmerald
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 11.dp.toPx()
                        val arcSize = Size(size.width - stroke, (size.width - stroke))
                        val topLeft = Offset(stroke / 2f, stroke / 2f)
                        drawArc(
                            color = pulseTrackColor,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = pulseFillColor,
                            startAngle = 180f,
                            sweepAngle = 180f * (shieldScore.coerceIn(0, 100) / 100f),
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$shieldScore%",
                        style = MaterialTheme.typography.titleLarge,
                        color = JarvisTextPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 24.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = JarvisCyanDim,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Text(
                                text = "Healthy • $linkedPercent% Cloud Linked",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisAdminDeepNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = recoveryStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = JarvisAdminDeepNavy.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text("AI: $aiProvider • Voice: $ttsProvider", style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted)
                }
            }
        }
    }
}

@Composable
private fun AdminNeedsAttentionCard(
    threatCount: Int,
    guardAlertCount: Int,
    disabledSkills: Int,
    onInspectLogs: () -> Unit,
    onInspectSkills: () -> Unit,
    onInspectUsers: () -> Unit
) {
    Surface(
        color = JarvisAdminSurface,
        border = BorderStroke(1.dp, JarvisBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Needs attention",
                style = MaterialTheme.typography.titleSmall,
                color = JarvisTextPrimary,
                fontWeight = FontWeight.Bold
            )
            AttentionRow(
                icon = Icons.Filled.Warning,
                tint = if (threatCount > 0 || guardAlertCount > 0) JarvisAlertRed else JarvisEmerald,
                title = if (threatCount + guardAlertCount > 0) "${threatCount + guardAlertCount} Security Events Flagged" else "No Active Threat Alerts",
                subtitle = "Tap to inspect Call, Notification & APK Guard feed",
                onClick = onInspectLogs
            )
            AttentionRow(
                icon = Icons.Filled.Tune,
                tint = if (disabledSkills > 0) JarvisGold else JarvisCyanDim,
                title = if (disabledSkills > 0) "$disabledSkills Skill Module(s) Paused" else "All 8 Agent Skills Active",
                subtitle = "Manage Voice, Family Guard & Offline Dual-Core",
                onClick = onInspectSkills
            )
            AttentionRow(
                icon = Icons.Filled.Key,
                tint = JarvisLiquidGold,
                title = "3-Tier License Key Vault Ready",
                subtitle = "ADM (Owner) • PRM (Pro) • NRM (Standard)",
                onClick = onInspectUsers
            )
        }
    }
}

@Composable
private fun AttentionRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .background(tint.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = JarvisTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = JarvisTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = JarvisTextMuted, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun LicenseTierGeneratorRow(
    title: String,
    prefixHint: String,
    description: String,
    icon: ImageVector,
    accent: Color,
    buttonLabel: String,
    buttonTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
                    Text(prefixHint, style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, color = JarvisTextMuted)
                }
                Text(description, style = MaterialTheme.typography.bodySmall, color = JarvisTextMuted)
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = JarvisNavy),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.height(48.dp).testTag(buttonTag)
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

