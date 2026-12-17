package com.example

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.agent.AgentRoute
import com.example.agent.JarvisAgentViewModel
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.avatar.JarvisAvatarState
import com.example.data.JarvisCreationsRepository
import com.example.license.JarvisLicenseTier
import com.example.permissions.PermissionHelper
import com.example.ui.JarvisAdminDashboardScreen
import com.example.ui.JarvisAuthScreen
import com.example.ui.JarvisBluetoothScreen
import com.example.ui.JarvisChatScreen
import com.example.ui.JarvisGlassNav
import com.example.ui.JarvisConnectionsPluginsScreen
import com.example.ui.JarvisHeadlinesScreen
import com.example.ui.JarvisGuardPanelScreen
import com.example.ui.JarvisAgentBoardPanel
import com.example.ui.JarvisConnectorScreen
import com.example.ui.JarvisSecureStorageScreen
import com.example.ui.JarvisWalletScreen
import com.example.ui.JarvisDevicesScreen
import com.example.ui.JarvisMessagingScreen
import com.example.ui.JarvisBrowserSettingsScreen
import com.example.ui.JarvisDataControlsScreen
import com.example.ui.JarvisEdgeBorderOverlay
import com.example.ui.JarvisFamilyGuardScreen
import com.example.ui.JarvisHologramOrb
import com.example.ui.JarvisLicenseGateScreen
import com.example.ui.JarvisLiveVoiceScreen
import com.example.ui.JarvisMuseBottomNav
import com.example.ui.JarvisPhoneControlScreen
import com.example.ui.JarvisSecurityScreen
import com.example.ui.JarvisSettingsScreen
import com.example.ui.JarvisSetupScreen
import com.example.ui.JarvisSmartHomeScreen
import com.example.ui.JarvisStudioScreen
import com.example.ui.JarvisTaskQueueScreen
import com.example.ui.JarvisUnifiedAvatar
import com.example.ui.JarvisVisionScannerScreen
import com.example.ui.JarvisWatchHubScreen
import com.example.ui.JarvisWifiScreen
import com.example.ui.avatarAccentForState
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisMuseBlue
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisOnAccent
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTheme
import com.example.voice.VoicePhase
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var assistTriggerToken by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { configureAppCheck(this, intent) }
        enableEdgeToEdge()
        if (intent?.action == Intent.ACTION_ASSIST) {
            assistTriggerToken++
        }
        setContent {
            val prefs = remember { getSharedPreferences("jarvis_onboarding", Context.MODE_PRIVATE) }
            val initialModeName = remember {
                prefs.getString("theme_mode", null) ?: if (prefs.contains("dark_mode")) {
                    if (prefs.getBoolean("dark_mode", true)) com.example.settings.AppThemeMode.DARK.name
                    else com.example.settings.AppThemeMode.LIGHT.name
                } else {
                    com.example.settings.AppThemeMode.SYSTEM.name
                }
            }
            var themeModeName by rememberSaveable { mutableStateOf(initialModeName) }
            val themeMode = com.example.settings.AppThemeMode.entries.firstOrNull { it.name == themeModeName }
                ?: com.example.settings.AppThemeMode.SYSTEM
            var orbSizePreset by rememberSaveable { mutableStateOf(prefs.getString("orb_size", "Standard") ?: "Standard") }
            JarvisTheme(themeMode = themeMode) {
                JarvisAppRoot(
                    assistTriggerToken = assistTriggerToken,
                    themeMode = themeMode,
                    orbSizePreset = orbSizePreset,
                    onSelectThemeMode = { mode ->
                        themeModeName = mode.name
                        prefs.edit().putString("theme_mode", mode.name).apply()
                    },
                    onSelectOrbSize = { preset ->
                        orbSizePreset = preset
                        prefs.edit().putString("orb_size", preset).apply()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_ASSIST) {
            assistTriggerToken++
        }
    }
}

@Composable
private fun JarvisAppRoot(
    assistTriggerToken: Int,
    themeMode: com.example.settings.AppThemeMode,
    orbSizePreset: String,
    onSelectThemeMode: (com.example.settings.AppThemeMode) -> Unit,
    onSelectOrbSize: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val onboardingPrefs = remember(context) {
        context.getSharedPreferences("jarvis_onboarding", Context.MODE_PRIVATE)
    }
    var setupCompleted by rememberSaveable {
        mutableStateOf(onboardingPrefs.getBoolean("setup_done", false))
    }
    var guestMode by rememberSaveable {
        mutableStateOf(onboardingPrefs.getBoolean("guest_mode", false))
    }
    // Firebase may be unavailable on some devices; never crash launch for it.
    val authFlow = remember {
        runCatching { Firebase.auth.authStateFlow() }.getOrNull()
            ?: kotlinx.coroutines.flow.flowOf<FirebaseUser?>(null)
    }
    val currentUser by authFlow.collectAsStateWithLifecycle(
        initialValue = runCatching { Firebase.auth.currentUser }.getOrNull()
    )

    LaunchedEffect(setupCompleted) {
        if (!setupCompleted) return@LaunchedEffect
        kotlinx.coroutines.delay(150L)
        val cm = credentialManager ?: return@LaunchedEffect
        runCatching {
            attemptAutoSignIn(
                context = context,
                credentialManager = cm,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    when {
        !setupCompleted -> {
            JarvisSetupScreen(
                initialAgreementAccepted = onboardingPrefs.getBoolean("privacy_accepted", false),
                onContinueToSignIn = {
                    onboardingPrefs.edit()
                        .putBoolean("privacy_accepted", true)
                        .putBoolean("setup_done", true)
                        .apply()
                    setupCompleted = true
                }
            )
        }
        guestMode && currentUser == null -> {
            key("guest") {
                val app = context.applicationContext as Application
                val creationsRepository = remember("guest") { JarvisCreationsRepository(app) }
                val agentViewModel: JarvisAgentViewModel = viewModel(
                    key = "guest",
                    factory = JarvisAgentViewModel.provideFactory(
                        application = app,
                        currentUserId = "guest",
                        creationsRepository = creationsRepository,
                        userDisplayName = "Guest",
                        userEmail = null,
                        userPhotoUrl = null
                    )
                )
                JarvisWorkspaceApp(
                    assistTriggerToken = assistTriggerToken,
                    currentUser = null,
                    agentViewModel = agentViewModel,
                    themeMode = themeMode,
                    orbSizePreset = orbSizePreset,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectOrbSize = onSelectOrbSize,
                    onReopenSetup = { setupCompleted = false },
                    onSignOut = {
                        onboardingPrefs.edit().putBoolean("guest_mode", false).apply()
                        guestMode = false
                    }
                )
            }
        }
        currentUser == null -> {
            JarvisAuthScreen(
                onAuthSuccess = { /* authStateFlow emits signed-in user automatically */ },
                onBackToSetup = { setupCompleted = false },
                onContinueAsGuest = {
                    onboardingPrefs.edit().putBoolean("guest_mode", true).apply()
                    guestMode = true
                }
            )
        }
        else -> {
            val signedInUser = currentUser!!
            key(signedInUser.uid) {
                val app = context.applicationContext as Application
                val creationsRepository = remember(signedInUser.uid) {
                    JarvisCreationsRepository(app)
                }
                val agentViewModel: JarvisAgentViewModel = viewModel(
                    key = signedInUser.uid,
                    factory = JarvisAgentViewModel.provideFactory(
                        application = app,
                        currentUserId = signedInUser.uid,
                        creationsRepository = creationsRepository,
                        userDisplayName = signedInUser.displayName,
                        userEmail = signedInUser.email,
                        userPhotoUrl = signedInUser.photoUrl?.toString()
                    )
                )
                JarvisWorkspaceApp(
                    assistTriggerToken = assistTriggerToken,
                    currentUser = signedInUser,
                    agentViewModel = agentViewModel,
                    themeMode = themeMode,
                    orbSizePreset = orbSizePreset,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectOrbSize = onSelectOrbSize,
                    onReopenSetup = { setupCompleted = false },
                    onSignOut = {
                        val cm = credentialManager
                        if (cm != null) signOut(
                            credentialManager = cm,
                            scope = scope,
                            onBeforeSignOut = {},
                            onSignOutComplete = {}
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JarvisWorkspaceApp(
    assistTriggerToken: Int = 0,
    currentUser: FirebaseUser?,
    agentViewModel: JarvisAgentViewModel,
    themeMode: com.example.settings.AppThemeMode,
    orbSizePreset: String,
    onSelectThemeMode: (com.example.settings.AppThemeMode) -> Unit,
    onSelectOrbSize: (String) -> Unit,
    onReopenSetup: () -> Unit,
    onSignOut: () -> Unit
) {
    LaunchedEffect(assistTriggerToken) {
        if (assistTriggerToken > 0) {
            agentViewModel.onSystemAssistInvoked()
        }
    }
    val agentState by agentViewModel.uiState.collectAsStateWithLifecycle()

    // Mandatory 6-Char License Hard Gate after Google Sign-In
    if (!agentState.licenseState.isUnlocked) {
        JarvisLicenseGateScreen(
            licenseState = agentState.licenseState,
            userEmail = currentUser?.email,
            userDisplayName = currentUser?.displayName,
            onActivateWithKey = agentViewModel::activateLicenseWithKey,
            onActivateFreeNormal = agentViewModel::activateFreeNormalLicense,
            onClaimOwnerAdmin = {},
            onSignOut = onSignOut
        )
        return
    }

    // Optional App Lock PIN Gate
    if (agentState.appLocked) {
        JarvisAppLockGateScreen(
            onVerifyPin = agentViewModel::unlockWithAppPin,
            onSignOut = onSignOut
        )
        return
    }

    val liveVoiceRmsState = agentViewModel.liveVoiceRmsLevel.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var currentRoute by rememberSaveable { mutableStateOf(AgentRoute.CHAT) }
    var tasksSegment by rememberSaveable { mutableStateOf(0) }
    var drawerSearchQuery by rememberSaveable { mutableStateOf("") }
    val isAdminUser = agentState.licenseState.tier == JarvisLicenseTier.ADMIN
    if (currentRoute == AgentRoute.ADMIN_DASHBOARD && !isAdminUser) {
        currentRoute = AgentRoute.CHAT
    }

    var pendingVoiceAfterMic by rememberSaveable { mutableStateOf(false) }
    var pendingWakeAfterMic by rememberSaveable { mutableStateOf(false) }

    val wirelessPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        agentViewModel.refreshPermissions()
    }

    val vaultUnlockLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        agentViewModel.onVaultUnlockedResult(result.resultCode == Activity.RESULT_OK)
    }

    val cameraAndMicLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        agentViewModel.refreshPermissions()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        agentViewModel.refreshPermissions()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                agentViewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[android.Manifest.permission.RECORD_AUDIO] == true ||
            PermissionHelper.hasMicrophonePermission(context)
        val shouldStartVoice = pendingVoiceAfterMic
        val shouldStartWake = pendingWakeAfterMic
        pendingVoiceAfterMic = false
        pendingWakeAfterMic = false
        agentViewModel.onMicPermissionResult(
            granted = granted,
            startListeningIfGranted = shouldStartVoice,
            enableWakeIfGranted = shouldStartWake
        )
    }

    if (currentRoute != AgentRoute.CHAT) {
        BackHandler {
            currentRoute = AgentRoute.CHAT
        }
    }

    val headerOrbSize = when (orbSizePreset) {
        "Compact" -> 24.dp
        "Large" -> 34.dp
        else -> 28.dp
    }
    val alertBadgeTotal = agentState.shieldState.report.highRiskApps.size +
        agentState.guardState.recentAlerts.size

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = JarvisSurface,
                drawerContentColor = JarvisTextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Muse Side Panel Top: Orb + Name + Gear Settings icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        JarvisUnifiedAvatar(
                            state = agentState.avatarState,
                            baseSize = 36.dp,
                            avatarStyle = agentState.settings.avatarStyle,
                            robotShape = agentState.settings.robotHeadShape,
                            animationMode = agentState.settings.avatarAnimationMode,
                            sizeOption = agentState.settings.avatarSize,
                            voiceRmsProvider = { liveVoiceRmsState.value }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Jarvis",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = JarvisTextPrimary
                            )
                            Text(
                                text = "${agentState.licenseState.tier.displayName} • ${agentState.settings.addressName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAdminUser) JarvisGold else JarvisTextMuted
                            )
                        }
                        Surface(
                            color = JarvisSurfaceElevated,
                            border = BorderStroke(1.dp, JarvisBorder),
                            shape = CircleShape,
                            onClick = {
                                currentRoute = AgentRoute.SETTINGS
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("drawer_settings_gear")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "Open Settings",
                                    tint = JarvisTextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // New Chat Pill + Search Filter
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                agentViewModel.startNewChat()
                                currentRoute = AgentRoute.CHAT
                                scope.launch { drawerState.close() }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = JarvisMuseBlue,
                                contentColor = JarvisOnAccent
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("drawer_new_chat_button")
                        ) {
                            Icon(Icons.Filled.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Chat", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    OutlinedTextField(
                        value = drawerSearchQuery,
                        onValueChange = { drawerSearchQuery = it },
                        placeholder = { Text("Search tabs & tools…", color = JarvisTextMuted) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = JarvisTextMuted) },
                        trailingIcon = if (drawerSearchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { drawerSearchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = JarvisTextMuted)
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = JarvisMuseBlue,
                            unfocusedBorderColor = JarvisBorder,
                            focusedContainerColor = JarvisSurfaceElevated,
                            unfocusedContainerColor = JarvisSurfaceElevated,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )

                    val query = drawerSearchQuery.trim().lowercase()
                    fun matchesFilter(label: String): Boolean =
                        query.isEmpty() || label.lowercase().contains(query)

                    Text(
                        text = "TABS",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    if (matchesFilter("Chat Mode")) {
                        DrawerNavItem(
                            label = "Chat Mode",
                            icon = Icons.Filled.ChatBubbleOutline,
                            selected = currentRoute == AgentRoute.CHAT,
                            testTag = "drawer_nav_chat"
                        ) {
                            currentRoute = AgentRoute.CHAT
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Agent Mode Live Voice")) {
                        DrawerNavItem(
                            label = "Agent Mode",
                            icon = Icons.Filled.AutoAwesome,
                            selected = currentRoute == AgentRoute.LIVE_VOICE,
                            testTag = "drawer_nav_live_voice"
                        ) {
                            currentRoute = AgentRoute.LIVE_VOICE
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Wearable Hub Watch Fitband")) {
                        DrawerNavItem(
                            label = "Wearable Hub",
                            icon = Icons.Filled.Watch,
                            selected = currentRoute == AgentRoute.WATCH_HUB,
                            badgeCount = agentState.wearableState.vitals.batteryPercent ?: 0,
                            testTag = "drawer_nav_watch_hub"
                        ) {
                            agentViewModel.refreshWatchBluetooth()
                            currentRoute = AgentRoute.WATCH_HUB
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Tasks Schedule Queue")) {
                        DrawerNavItem(
                            label = "Tasks & Queue",
                            icon = Icons.Filled.CheckCircle,
                            selected = currentRoute == AgentRoute.QUEUE,
                            badgeCount = agentState.pendingTaskCount,
                            testTag = "drawer_nav_queue"
                        ) {
                            currentRoute = AgentRoute.QUEUE
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Library Media Studio")) {
                        DrawerNavItem(
                            label = "Library & Studio",
                            icon = Icons.Filled.GridView,
                            selected = currentRoute == AgentRoute.STUDIO,
                            testTag = "drawer_nav_studio"
                        ) {
                            currentRoute = AgentRoute.STUDIO
                            scope.launch { drawerState.close() }
                        }
                    }

                    HorizontalDivider(color = JarvisBorder, modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = "TOOLS & SECURITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = JarvisTextMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    if (isAdminUser && matchesFilter("Owner Dashboard")) {
                        DrawerNavItem(
                            label = stringResource(R.string.nav_admin_dashboard),
                            icon = Icons.Filled.AdminPanelSettings,
                            selected = currentRoute == AgentRoute.ADMIN_DASHBOARD,
                            testTag = "drawer_nav_admin_dashboard"
                        ) {
                            currentRoute = AgentRoute.ADMIN_DASHBOARD
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Family Identity Guard")) {
                        DrawerNavItem(
                            label = "Family Identity Guard",
                            icon = Icons.Filled.Face,
                            selected = currentRoute == AgentRoute.FAMILY_GUARD,
                            testTag = "drawer_nav_family_guard"
                        ) {
                            currentRoute = AgentRoute.FAMILY_GUARD
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Vision Scanner Product Health")) {
                        DrawerNavItem(
                            label = "Vision Scanner",
                            icon = Icons.Filled.QrCodeScanner,
                            selected = currentRoute == AgentRoute.VISION_SCANNER,
                            testTag = "drawer_nav_vision_scanner"
                        ) {
                            currentRoute = AgentRoute.VISION_SCANNER
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Security Call Notification Guard")) {
                        DrawerNavItem(
                            label = "Security & Call Guard",
                            icon = Icons.Filled.Shield,
                            selected = currentRoute == AgentRoute.SECURITY,
                            badgeCount = alertBadgeTotal,
                            testTag = "drawer_nav_security"
                        ) {
                            currentRoute = AgentRoute.SECURITY
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Phone Control Camera")) {
                        DrawerNavItem(
                            label = stringResource(R.string.nav_phone_control),
                            icon = Icons.Filled.PhoneAndroid,
                            selected = currentRoute == AgentRoute.PHONE_CONTROL,
                            testTag = "drawer_nav_phone_control"
                        ) {
                            agentViewModel.refreshPermissions()
                            currentRoute = AgentRoute.PHONE_CONTROL
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Google Home Smart IoT")) {
                        DrawerNavItem(
                            label = stringResource(R.string.nav_smart_home),
                            icon = Icons.Filled.Home,
                            selected = currentRoute == AgentRoute.SMART_HOME,
                            testTag = "drawer_nav_smart_home"
                        ) {
                            currentRoute = AgentRoute.SMART_HOME
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Airbnb Bank Vault Connectors")) {
                        DrawerNavItem(
                            label = stringResource(R.string.nav_connectors),
                            icon = Icons.Filled.AccountBalance,
                            selected = currentRoute == AgentRoute.CONNECTORS,
                            testTag = "drawer_nav_connectors"
                        ) {
                            agentViewModel.refreshConnectors()
                            currentRoute = AgentRoute.CONNECTORS
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Bluetooth")) {
                        DrawerNavItem(
                            label = stringResource(R.string.nav_bluetooth),
                            icon = Icons.Filled.Bluetooth,
                            selected = currentRoute == AgentRoute.BLUETOOTH,
                            testTag = "drawer_nav_bluetooth"
                        ) {
                            currentRoute = AgentRoute.BLUETOOTH
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Wi-Fi")) {
                        DrawerNavItem(
                            label = stringResource(R.string.nav_wifi),
                            icon = Icons.Filled.Wifi,
                            selected = currentRoute == AgentRoute.WIFI,
                            testTag = "drawer_nav_wifi"
                        ) {
                            currentRoute = AgentRoute.WIFI
                            scope.launch { drawerState.close() }
                        }
                    }

                    if (matchesFilter("Settings")) {
                        DrawerNavItem(
                            label = stringResource(R.string.nav_settings),
                            icon = Icons.Filled.Settings,
                            selected = currentRoute == AgentRoute.SETTINGS,
                            testTag = "drawer_nav_settings"
                        ) {
                            currentRoute = AgentRoute.SETTINGS
                            scope.launch { drawerState.close() }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        color = JarvisSurfaceElevated,
                        border = BorderStroke(1.dp, JarvisBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Camera, Mic & Wireless Access",
                                style = MaterialTheme.typography.labelMedium,
                                color = JarvisCyan
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            (PermissionHelper.cameraAndMicrophonePermissions().toList() +
                                PermissionHelper.allWirelessPermissions().toList()).forEach { perm ->
                                val granted = PermissionHelper.isPermissionGranted(context, perm)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = if (granted) JarvisEmerald else JarvisGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = PermissionHelper.describePermission(perm),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JarvisTextPrimary
                                    )
                                }
                            }

                            if (!agentState.cameraPermissionGranted || !agentState.micPermissionGranted) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        cameraAndMicLauncher.launch(PermissionHelper.cameraAndMicrophonePermissions())
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = JarvisGold,
                                        contentColor = JarvisNavy
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .testTag("drawer_grant_camera_mic_button")
                                ) {
                                    Text("Grant Camera & Mic", fontWeight = FontWeight.Bold)
                                }
                            }

                            if (!agentState.wirelessPermissionsGranted) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        wirelessPermissionLauncher.launch(
                                            PermissionHelper.allWirelessPermissions()
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = JarvisCyan,
                                        contentColor = JarvisNavy
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .testTag("drawer_grant_wireless_button")
                                ) {
                                    Text("Grant Wireless", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = JarvisSurfaceElevated,
                        border = BorderStroke(1.dp, JarvisBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = JarvisEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Guest",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = JarvisTextPrimary
                                    )
                                    currentUser?.email?.let { mail ->
                                        Text(
                                            text = mail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = JarvisTextMuted
                                        )
                                    }
                                    Text(
                                        text = "${agentState.licenseState.tier.badgeLabel} • ${agentState.licenseState.keyHint.ifBlank { "Verified" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAdminUser) JarvisGold else JarvisEmerald
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        onReopenSetup()
                                    },
                                    border = BorderStroke(1.dp, JarvisCyan.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("drawer_reopen_setup_button")
                                ) {
                                    Text("Permissions", color = JarvisCyan, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        onSignOut()
                                    },
                                    border = BorderStroke(1.dp, JarvisAlertRed.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("drawer_sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Sign out",
                                        tint = JarvisAlertRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sign Out", color = JarvisAlertRed, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    ) {
        JarvisEdgeBorderOverlay(
            active = agentState.edgeBorderActive,
            voiceRmsProvider = { liveVoiceRmsState.value }
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = JarvisNavy,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    val currentAvatarState = agentState.avatarState
                    val statusText = when {
                        alertBadgeTotal > 0 -> "Security Alert"
                        currentAvatarState == JarvisAvatarState.ERROR -> "Attention Needed"
                        currentAvatarState == JarvisAvatarState.SPEAKING -> "Speaking…"
                        currentAvatarState == JarvisAvatarState.LISTENING -> "Listening…"
                        currentAvatarState == JarvisAvatarState.WORKING -> "Working, ${agentState.settings.addressName}…"
                        currentAvatarState == JarvisAvatarState.SEARCHING -> "Searching…"
                        currentAvatarState == JarvisAvatarState.THINKING -> "Thinking…"
                        currentAvatarState == JarvisAvatarState.HAPPY -> "Ready!"
                        currentAvatarState == JarvisAvatarState.SLEEPING -> "Sleeping"
                        !agentState.isOnline || agentState.settings.offlineIsolationMode -> "Offline Core"
                        else -> "Ready, ${agentState.settings.addressName}"
                    }
                    val statusTint = when {
                        alertBadgeTotal > 0 -> JarvisAlertRed
                        currentAvatarState == JarvisAvatarState.IDLE -> JarvisCyan
                        else -> avatarAccentForState(currentAvatarState)
                    }
                    val routeSubtitle = when (currentRoute) {
                        AgentRoute.CHAT, AgentRoute.LIVE_VOICE -> null
                        AgentRoute.WATCH_HUB -> "Wearable"
                        AgentRoute.FAMILY_GUARD -> "Face Activation & Family Guard"
                        AgentRoute.VISION_SCANNER -> "Vision"
                        AgentRoute.STUDIO -> "Library"
                        AgentRoute.PHONE_CONTROL -> "Phone"
                        AgentRoute.SMART_HOME -> "Home"
                        AgentRoute.QUEUE -> "Tasks"
                        AgentRoute.CONNECTORS -> "Connectors"
                        AgentRoute.BLUETOOTH -> "Bluetooth"
                        AgentRoute.WIFI -> "Wi-Fi"
                        AgentRoute.SECURITY -> "Security"
                        AgentRoute.SETTINGS -> "Settings"
                        AgentRoute.ADMIN_DASHBOARD -> "Premium"
                        AgentRoute.AGENT_BOARD -> "Agent"
                        AgentRoute.HEADLINES -> "Headlines"
                        AgentRoute.CONNECTIONS_PLUGINS -> "Connections"
                        AgentRoute.GUARD_PANEL -> "Guard"
                        AgentRoute.SECURE_STORAGE -> "Secure Storage"
                        AgentRoute.WALLET -> "Wallet"
                        AgentRoute.DEVICES -> "Devices"
                        AgentRoute.MESSAGING -> "Messaging"
                        AgentRoute.BROWSER_SETTINGS -> "Browser"
                        AgentRoute.DATA_CONTROLS -> "Data Controls"
                    }

                    Surface(
                        color = JarvisNavy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (currentRoute == AgentRoute.CHAT) Arrangement.Center else Arrangement.SpaceBetween
                        ) {
                            // Left: Circular Hamburger Button with Notification Dot
                            Box(contentAlignment = Alignment.TopEnd) {
                                Surface(
                                    color = JarvisSurface,
                                    border = BorderStroke(1.dp, JarvisBorder),
                                    shape = CircleShape,
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier
                                        .size(if (currentRoute == AgentRoute.CHAT) 0.dp else 48.dp)
                                        .testTag("open_drawer_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Menu,
                                            contentDescription = "Open navigation menu",
                                            tint = JarvisTextPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                if (alertBadgeTotal > 0 || agentState.pendingTaskCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .padding(3.dp)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(if (alertBadgeTotal > 0) JarvisAlertRed else JarvisMuseBlue)
                                    )
                                }
                            }

                            // Center: Muse Agent Pill with Golden Particle Orb + "Jarvis" + Live Status
                            Surface(
                                color = JarvisSurface,
                                border = BorderStroke(1.dp, JarvisBorder),
                                shape = RoundedCornerShape(999.dp),
                                onClick = {
                                    currentRoute = if (currentRoute == AgentRoute.LIVE_VOICE) {
                                        AgentRoute.CHAT
                                    } else {
                                        AgentRoute.LIVE_VOICE
                                    }
                                },
                                modifier = Modifier
                                    .padding(horizontal = 8.dp)
                                    .testTag("top_mode_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    JarvisUnifiedAvatar(
                                        state = currentAvatarState,
                                        baseSize = headerOrbSize,
                                        avatarStyle = agentState.settings.avatarStyle,
                                        robotShape = agentState.settings.robotHeadShape,
                                        animationMode = agentState.settings.avatarAnimationMode,
                                        sizeOption = agentState.settings.avatarSize,
                                        voiceRmsProvider = { liveVoiceRmsState.value }
                                    )
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Text(
                                            text = if (routeSubtitle != null) "Jarvis • $routeSubtitle" else "Jarvis",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = JarvisTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusTint,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Right: License Tier Pill (Admin / Premium / Normal) replacing Muse's Invite button
                            val tierLabel = when (agentState.licenseState.tier) {
                                JarvisLicenseTier.ADMIN -> "Premium"
                                JarvisLicenseTier.PREMIUM -> "Premium"
                                JarvisLicenseTier.NORMAL -> "Normal"
                            }
                            val tierBorderColor = when (agentState.licenseState.tier) {
                                JarvisLicenseTier.ADMIN -> JarvisGold.copy(alpha = 0.7f)
                                JarvisLicenseTier.PREMIUM -> JarvisMuseBlue.copy(alpha = 0.7f)
                                JarvisLicenseTier.NORMAL -> JarvisBorder
                            }
                            val tierTextColor = when (agentState.licenseState.tier) {
                                JarvisLicenseTier.ADMIN -> JarvisGold
                                JarvisLicenseTier.PREMIUM -> JarvisCyan
                                JarvisLicenseTier.NORMAL -> JarvisTextPrimary
                            }
                            Surface(
                                color = JarvisSurface,
                                border = BorderStroke(1.dp, tierBorderColor),
                                shape = RoundedCornerShape(999.dp),
                                onClick = {
                                    currentRoute = if (isAdminUser) {
                                        AgentRoute.ADMIN_DASHBOARD
                                    } else {
                                        AgentRoute.SETTINGS
                                    }
                                },
                                modifier = Modifier
                                    .height(if (currentRoute == AgentRoute.CHAT) 0.dp else 44.dp)
                                    .testTag("top_license_pill")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = tierLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tierTextColor
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    JarvisGlassNav(
                        currentRoute = currentRoute,
                        onSelectRoute = { target ->
                            if (target == AgentRoute.WATCH_HUB) agentViewModel.refreshWatchBluetooth()
                            currentRoute = target
                        },
                        onNewChat = { agentViewModel.startNewChat(); currentRoute = AgentRoute.CHAT }
                    )
                }
        ) { innerPadding ->
            val screenModifier = Modifier.padding(innerPadding)
            Column(modifier = screenModifier.fillMaxSize()) {
                agentState.licenseState.newlyIssuedPlainKey?.let { issuedKey ->
                    Surface(
                        color = JarvisEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, JarvisEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Save Recovery Key: $issuedKey (${agentState.licenseState.tier.displayName})",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = FontFamily.Monospace,
                                color = JarvisGold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(issuedKey)) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy key", tint = JarvisEmerald)
                            }
                            IconButton(
                                onClick = agentViewModel::dismissIssuedKeyBanner,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss key banner", tint = JarvisTextMuted)
                            }
                        }
                    }
                }

                val routeContentMod = Modifier.weight(1f).fillMaxWidth()
                when (currentRoute) {
                AgentRoute.CHAT -> JarvisChatScreen(
                    uiState = agentState,
                    onSendMessage = agentViewModel::sendMessage,
                    onSpeakMessage = agentViewModel::speak,
                    onToggleLiveVoice = agentViewModel::startOrInterruptLiveVoice,
                    onToggleWakeWord = agentViewModel::toggleWakeWord,
                    onToggleEdgeBorder = agentViewModel::toggleEdgeBorderMode,
                    onNavigateRoute = { currentRoute = it },
                    onOpenUrl = agentViewModel::openExternalUrl,
                    onRequestWirelessPermissions = {
                        wirelessPermissionLauncher.launch(PermissionHelper.allWirelessPermissions())
                    },
                    onRequestMicPermission = {
                        pendingVoiceAfterMic = true
                        pendingWakeAfterMic = false
                        micPermissionLauncher.launch(PermissionHelper.microphonePermissions())
                    },
                    onRequestCameraAndMicPermission = {
                        cameraAndMicLauncher.launch(PermissionHelper.cameraAndMicrophonePermissions())
                    },
                    onDismissVoiceNotice = agentViewModel::dismissVoiceNotice,
                    onDismissGuardBanner = agentViewModel::dismissGuardBanner,
                    modifier = routeContentMod,
                    voiceRmsProvider = { liveVoiceRmsState.value }
                )

                AgentRoute.LIVE_VOICE -> JarvisLiveVoiceScreen(
                    uiState = agentState,
                    voiceRmsProvider = { liveVoiceRmsState.value },
                    onToggleLiveVoiceOrBargeIn = agentViewModel::startOrInterruptLiveVoice,
                    onRequestMicPermission = {
                        pendingVoiceAfterMic = true
                        pendingWakeAfterMic = false
                        micPermissionLauncher.launch(PermissionHelper.microphonePermissions())
                    },
                    onToggleWakeWord = agentViewModel::toggleWakeWord,
                    onSpeakText = agentViewModel::speak,
                    onAddSmartReminder = agentViewModel::addSmartReminder,
                    onConfirmReminderConflict = agentViewModel::confirmPendingReminderConflict,
                    onDismissReminderConflict = agentViewModel::dismissPendingReminderConflict,
                    onDeleteReminder = agentViewModel::deleteSmartReminder,
                    onNavigateRoute = { currentRoute = it },
                    modifier = routeContentMod
                )

                AgentRoute.WATCH_HUB -> JarvisWatchHubScreen(
                    state = agentState.wearableState,
                    avatarState = agentState.avatarState,
                    robotShape = agentState.settings.robotHeadShape,
                    onSelectTab = agentViewModel::selectWatchTab,
                    onRequestBluetoothPermissions = {
                        wirelessPermissionLauncher.launch(PermissionHelper.bluetoothPermissions())
                    },
                    onStartScan = agentViewModel::startWatchScan,
                    onStopScan = agentViewModel::stopWatchScan,
                    onPairDevice = agentViewModel::pairWatchDevice,
                    onConnectDevice = agentViewModel::connectWatchDevice,
                    onDisconnectDevice = agentViewModel::disconnectWatchDevice,
                    onSyncNow = agentViewModel::syncWatchNow,
                    onFindWatch = agentViewModel::findMyWatch,
                    onStartWorkout = agentViewModel::startWatchWorkout,
                    onStopWorkout = agentViewModel::stopWatchWorkout,
                    onSelectWatchFace = agentViewModel::selectWatchFace,
                    onToggleAlertSetting = agentViewModel::toggleWatchAlertSetting,
                    onRemoteCameraShutter = agentViewModel::triggerWatchRemoteCamera,
                    onRemoteMusicPlayPause = agentViewModel::toggleWatchRemoteMusic,
                    onRemoteMusicNext = agentViewModel::nextWatchRemoteTrack,
                    modifier = routeContentMod
                )

                AgentRoute.FAMILY_GUARD -> JarvisFamilyGuardScreen(
                    alarmGuardArmed = agentState.settings.alarmGuardArmed,
                    identities = agentState.familyIdentities,
                    lastOutcome = agentState.lastFaceScanOutcome,
                    onToggleAlarmGuard = agentViewModel::toggleAlarmGuardArmed,
                    onEnrollMember = agentViewModel::enrollFamilyMember,
                    onDeleteMember = agentViewModel::deleteFamilyMember,
                    onEvaluateFaceFrame = agentViewModel::evaluateFamilyFaceFrame,
                    onSilenceAlarm = agentViewModel::silenceFamilyAlarm,
                    onPermissionUpdated = agentViewModel::refreshPermissions,
                    modifier = routeContentMod
                )

                AgentRoute.VISION_SCANNER -> JarvisVisionScannerScreen(
                    visionState = agentState.productVisionState,
                    onScanBitmap = agentViewModel::scanProductAndHealth,
                    onSpeakReport = agentViewModel::speak,
                    onPermissionUpdated = agentViewModel::refreshPermissions,
                    modifier = routeContentMod
                )

                AgentRoute.STUDIO -> JarvisStudioScreen(
                    mediaGenState = agentState.mediaGenState,
                    audioGenState = agentState.audioGenState,
                    videoGenState = agentState.videoGenState,
                    webBuildState = agentState.webBuildState,
                    visionState = agentState.visionState,
                    selectedAspectRatio = agentState.selectedAspectRatioName,
                    selectedVoiceName = agentState.selectedVoiceName,
                    cloudCreations = agentState.cloudCreations,
                    cloudCreationsError = agentState.cloudCreationsError,
                    discoveryLinks = agentState.discoveryLinks,
                    discoveryLoading = agentState.discoveryLoading,
                    discoverySummary = agentState.discoverySummary,
                    onSelectAspectRatio = agentViewModel::setSelectedAspectRatio,
                    onSelectVoiceName = agentViewModel::setSelectedVoice,
                    onGenerateImage = agentViewModel::generateStudioImage,
                    onGenerateAudio = agentViewModel::generateStudioAudio,
                    onGenerateVideo = agentViewModel::generateStudioVideo,
                    onDeleteCloudCreation = agentViewModel::deleteCloudCreation,
                    onBuildWebsite = agentViewModel::buildStudioWebsite,
                    onAnalyzeImage = agentViewModel::analyzeStudioImage,
                    onRunLiveDiscovery = agentViewModel::runLiveDiscovery,
                    onOpenUrl = agentViewModel::openExternalUrl,
                    modifier = routeContentMod
                )

                AgentRoute.PHONE_CONTROL -> JarvisPhoneControlScreen(
                    controlState = agentState.phoneControlState,
                    onRefreshStatus = agentViewModel::refreshPermissions,
                    onRequestCameraAndMic = {
                        cameraAndMicLauncher.launch(PermissionHelper.cameraAndMicrophonePermissions())
                    },
                    onCapturedCameraFrame = { bmp ->
                        agentViewModel.sendMessage("Analyze what my camera sees right now, Sir.", bmp)
                        currentRoute = AgentRoute.CHAT
                    },
                    onToggleTorch = agentViewModel::togglePhoneTorch,
                    onSetBrightness = agentViewModel::setPhoneBrightness,
                    onToggleAutoBrightness = agentViewModel::setPhoneAutoBrightness,
                    onSetStreamVolume = agentViewModel::setPhoneStreamVolume,
                    onSetRingerMode = agentViewModel::setPhoneRingerMode,
                    onDispatchMediaKey = agentViewModel::dispatchPhoneMediaKey,
                    onGlobalAction = agentViewModel::executeGlobalPhoneAction,
                    onOpenSystemPanel = agentViewModel::openPhoneSystemPanel,
                    onOpenDialer = agentViewModel::openPhoneDialer,
                    onOpenCameraApp = agentViewModel::openPhoneCameraApp,
                    onSetTimerMinutes = agentViewModel::setPhoneQuickTimer,
                    onStartVoiceListening = agentViewModel::startOrInterruptLiveVoice,
                    modifier = routeContentMod
                )

                AgentRoute.SMART_HOME -> JarvisSmartHomeScreen(
                    devices = agentState.smartDevices,
                    lanNodes = agentState.lanSmartNodes,
                    isScanningLan = agentState.isScanningLan,
                    hubConfig = agentState.smartHubConfig,
                    googleHomeInstalled = agentState.googleHomeInstalled,
                    statusMessage = agentState.smartHomeStatusMessage,
                    onOpenGoogleHome = agentViewModel::openGoogleHomeApp,
                    onOpenDeviceControls = agentViewModel::openSystemDeviceControls,
                    onRelayGoogleAssistant = agentViewModel::relayToGoogleAssistant,
                    onScanLan = agentViewModel::scanLanSmartDevices,
                    onSaveHubConfig = agentViewModel::saveSmartHubConfig,
                    onAddDevice = agentViewModel::addSmartDevice,
                    onRemoveDevice = agentViewModel::removeSmartDevice,
                    onTogglePower = agentViewModel::toggleSmartDevicePower,
                    onSetWashingCycle = agentViewModel::setWashingCycle,
                    onAdjustWashingRpm = agentViewModel::adjustWashingRpm,
                    onAdjustTemp = agentViewModel::adjustSmartTemperature,
                    onSetMode = agentViewModel::setSmartMode,
                    onAdjustTvVolume = agentViewModel::adjustTvVolume,
                    onAdjustLevel = agentViewModel::adjustSmartLevel,
                    onToggleDoorLock = agentViewModel::toggleSmartDoorLock,
                    modifier = routeContentMod
                )

                AgentRoute.QUEUE -> Column(modifier = routeContentMod) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { tasksSegment = 0 }, modifier = Modifier.weight(1f)) { Text("Tasks") }
                        OutlinedButton(onClick = { tasksSegment = 1 }, modifier = Modifier.weight(1f)) { Text("Chat List") }
                    }
                    if (tasksSegment == 1) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { agentViewModel.startNewChat(); currentRoute = AgentRoute.CHAT }) { Text("+ New Chat") }
                            val firstUser = agentState.messages.firstOrNull { it.sender.name == "USER" }?.text
                            Surface(shape = RoundedCornerShape(16.dp), onClick = { currentRoute = AgentRoute.CHAT },
                                modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(firstUser?.take(60) ?: "Current chat", fontWeight = FontWeight.Bold)
                                    Text(agentState.messages.lastOrNull()?.text?.take(80) ?: "No messages yet")
                                }
                            }
                        }
                    } else JarvisTaskQueueScreen(
                    tasks = agentState.tasks,
                    metrics = agentState.taskMetrics,
                    nlpStatus = agentState.nlpStatus,
                    isOnline = agentState.isOnline,
                    offlineIsolationMode = agentState.settings.offlineIsolationMode,
                    onSyncPendingNow = agentViewModel::flushQueueNow,
                    onRetryTask = agentViewModel::retryQueueTask,
                    onPromotePriority = agentViewModel::promoteQueueTaskPriority,
                    onCancelTask = agentViewModel::cancelQueueTask,
                    onDeleteTask = agentViewModel::deleteQueueTask,
                    onClearCompleted = agentViewModel::clearCompletedTasks,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }

                AgentRoute.CONNECTORS -> JarvisConnectorScreen(
                    installedApps = agentState.installedApps,
                    connectedWebsites = agentState.connectedWebsites,
                    isOnline = agentState.isOnline,
                    offlineIsolationMode = agentState.settings.offlineIsolationMode,
                    vaultUnlocked = agentState.vaultUnlocked,
                    vaultDeviceSecured = agentState.vaultDeviceSecured,
                    airbnbInstalled = agentState.airbnbInstalled,
                    airbnbIcalUrl = agentState.airbnbIcalUrl,
                    airbnbReservations = agentState.airbnbReservations,
                    airbnbSyncLoading = agentState.airbnbSyncLoading,
                    airbnbStatusMessage = agentState.airbnbStatusMessage,
                    detectedBankApps = agentState.detectedBankApps,
                    bankPortals = agentState.bankPortals,
                    accountStatusMessage = agentState.accountStatusMessage,
                    onRequestVaultUnlock = {
                        val unlockIntent = agentViewModel.createVaultUnlockIntent()
                        if (unlockIntent != null) {
                            vaultUnlockLauncher.launch(unlockIntent)
                        } else {
                            agentViewModel.onVaultUnlockedResult(true)
                        }
                    },
                    onOpenAirbnb = agentViewModel::openAirbnbSection,
                    onSyncAirbnbIcal = agentViewModel::syncAirbnbIcal,
                    onOpenBankPortal = agentViewModel::openBankPortalVerified,
                    onAddBankPortal = agentViewModel::addAndVerifyBankPortal,
                    onRemoveBankPortal = agentViewModel::removeBankPortal,
                    onRefreshApps = agentViewModel::refreshConnectors,
                    onLaunchApp = agentViewModel::launchInstalledApp,
                    onTogglePinApp = agentViewModel::togglePinApp,
                    onAddAndConnectWebsite = agentViewModel::addAndConnectWebsite,
                    onRemoveWebsite = agentViewModel::removeWebsite,
                    onRunWebSearch = { query ->
                        agentViewModel.sendMessage(query)
                        currentRoute = AgentRoute.CHAT
                    },
                    modifier = routeContentMod
                )

                AgentRoute.BLUETOOTH -> JarvisBluetoothScreen(modifier = routeContentMod)

                AgentRoute.WIFI -> JarvisWifiScreen(modifier = routeContentMod)

                AgentRoute.SECURITY -> JarvisSecurityScreen(
                    shieldState = agentState.shieldState,
                    guardState = agentState.guardState,
                    notificationPermissionGranted = agentState.notificationPermissionGranted,
                    onRequestNotificationPermission = {
                        val perms = PermissionHelper.notificationPermissions()
                        if (perms.isNotEmpty()) {
                            notificationPermissionLauncher.launch(perms)
                        }
                    },
                    onToggleContinuousShield = agentViewModel::toggleContinuousShield,
                    onRunDeepScan = agentViewModel::runDeepVirusScan,
                    onDeleteThreat = agentViewModel::deleteThreatPackage,
                    onDeleteNextThreat = agentViewModel::deleteNextThreat,
                    onTrustPackage = agentViewModel::trustAppInShield,
                    onUntrustPackage = agentViewModel::untrustAppInShield,
                    onClearGuardAlerts = agentViewModel::clearGuardAlerts,
                    modifier = routeContentMod
                )

                AgentRoute.SETTINGS -> JarvisSettingsScreen(
                    settings = agentState.settings,
                    licenseState = agentState.licenseState,
                    isOwnerAccount = agentViewModel.isOwnerAccount(),
                    micPermissionGranted = agentState.micPermissionGranted,
                    cameraPermissionGranted = agentState.cameraPermissionGranted,
                    notificationPermissionGranted = agentState.notificationPermissionGranted,
                    voiceDiagnostic = agentState.voiceDiagnostic,
                    memories = agentState.memories,
                    activeAiProvider = agentState.activeByokAiProvider,
                    activeTtsProvider = agentState.activeByokTtsProvider,
                    appLockEnabled = agentState.appLockEnabled,
                    themeMode = themeMode,
                    darkModeEnabled = themeMode == com.example.settings.AppThemeMode.DARK,
                    orbSizePreset = orbSizePreset,
                    avatarState = agentState.avatarState,
                    onSelectThemeMode = { mode ->
                        onSelectThemeMode(mode)
                        agentViewModel.setThemeMode(mode)
                    },
                    onToggleDarkMode = { enabled ->
                        val next = if (enabled) com.example.settings.AppThemeMode.DARK else com.example.settings.AppThemeMode.LIGHT
                        onSelectThemeMode(next)
                        agentViewModel.setThemeMode(next)
                    },
                    onSelectOrbSize = onSelectOrbSize,
                    onSelectAvatarStyle = agentViewModel::setAvatarStyle,
                    onSelectRobotShape = agentViewModel::setRobotHeadShape,
                    onSelectAvatarAnimation = agentViewModel::setAvatarAnimationMode,
                    onSelectAvatarSize = agentViewModel::setAvatarSize,
                    onToggleSleepMode = agentViewModel::setSleepModeEnabled,
                    onSaveAddressName = agentViewModel::setAddressName,
                    onHumorChange = agentViewModel::setButlerHumorLevel,
                    onToggleClapToWake = agentViewModel::setClapToWakeEnabled,
                    onSaveWakeWord = agentViewModel::setWakeWord,
                    onToggleWakeWord = agentViewModel::toggleWakeWord,
                    onRequestMicPermission = {
                        pendingVoiceAfterMic = false
                        pendingWakeAfterMic = true
                        micPermissionLauncher.launch(PermissionHelper.microphonePermissions())
                    },
                    onToggleLiveVoiceChat = agentViewModel::setLiveVoiceChatEnabled,
                    onToggleVoiceReply = agentViewModel::setVoiceReplyEnabled,
                    onSpeechRateChange = agentViewModel::setSpeechRate,
                    onSpeechPitchChange = agentViewModel::setSpeechPitch,
                    onRunVoiceCheck = { agentViewModel.runAgentAndVoiceCheck(speakResult = true) },
                    onApplyCrystalClearPreset = agentViewModel::applyCrystalClearVoicePreset,
                    onSaveByokAi = agentViewModel::setByokAiConfig,
                    onSaveByokTts = agentViewModel::setByokTtsConfig,
                    onSaveMemory = agentViewModel::saveMemory,
                    onDeleteMemory = agentViewModel::deleteMemory,
                    onClearAllMemories = agentViewModel::clearAllMemories,
                    onSetAppPin = agentViewModel::setAppLockPin,
                    onToggleAppLock = agentViewModel::toggleAppLock,
                    onToggleOfflineIsolation = agentViewModel::setOfflineIsolationMode,
                    onActivateLicenseKey = agentViewModel::activateLicenseWithKey,
                    onClaimOwnerAdmin = {},
                    onOpenAdminDashboard = { currentRoute = AgentRoute.ADMIN_DASHBOARD },
                    onOpenLicenseGate = agentViewModel::reopenLicenseGate,
                    onClearChat = agentViewModel::startNewChat,
                    onResetDefaults = agentViewModel::resetSettings,
                    onNavigateRoute = { currentRoute = it },
                    onSignOut = onSignOut,
                    modifier = routeContentMod
                )

                AgentRoute.AGENT_BOARD -> JarvisAgentBoardPanel(
                    taskTitles = agentState.tasks.map { it.prompt },
                    status = "Ready, " + agentState.settings.addressName,
                    modifier = routeContentMod
                )
                AgentRoute.HEADLINES -> JarvisHeadlinesScreen(
                    onAsk = { q -> agentViewModel.sendMessage(q); currentRoute = AgentRoute.CHAT },
                    modifier = routeContentMod
                )
                AgentRoute.CONNECTIONS_PLUGINS -> JarvisConnectionsPluginsScreen(
                    onOpenWearable = { currentRoute = AgentRoute.WATCH_HUB },
                    modifier = routeContentMod
                )
                AgentRoute.GUARD_PANEL -> JarvisGuardPanelScreen(modifier = routeContentMod)
                AgentRoute.SECURE_STORAGE -> JarvisSecureStorageScreen(modifier = routeContentMod)
                AgentRoute.WALLET -> JarvisWalletScreen(modifier = routeContentMod)
                AgentRoute.DEVICES -> JarvisDevicesScreen(onOpenWearable = { currentRoute = AgentRoute.WATCH_HUB }, modifier = routeContentMod)
                AgentRoute.MESSAGING -> JarvisMessagingScreen(modifier = routeContentMod)
                AgentRoute.BROWSER_SETTINGS -> JarvisBrowserSettingsScreen(modifier = routeContentMod)
                AgentRoute.DATA_CONTROLS -> JarvisDataControlsScreen(onClearChat = agentViewModel::startNewChat, onResetDefaults = agentViewModel::resetSettings, modifier = routeContentMod)
                AgentRoute.ADMIN_DASHBOARD -> JarvisAdminDashboardScreen(
                    uiState = agentState,
                    onUpdateUserTier = agentViewModel::updateManagedUserTier,
                    onIssueUserKey = agentViewModel::issueManagedUserKey,
                    onToggleSkill = agentViewModel::toggleAdminSkill,
                    onClearGuardLogs = agentViewModel::clearGuardAlerts,
                    modifier = routeContentMod
                )
            }
            }
        }
        }
    }
}

@Composable
private fun JarvisAppLockGateScreen(
    onVerifyPin: (String) -> Boolean,
    onSignOut: () -> Unit
) {
    var pinInput by rememberSaveable { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(JarvisNavy)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        JarvisHologramOrb(size = 84.dp, activeGold = true)
        Spacer(modifier = Modifier.height(14.dp))
        Icon(Icons.Filled.Lock, contentDescription = null, tint = JarvisGold)
        Spacer(modifier = Modifier.height(6.dp))
        Text("J.A.R.V.I.S App Lock", style = MaterialTheme.typography.headlineSmall, color = JarvisGold, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = pinInput,
            onValueChange = {
                pinInput = it.filter { c -> c.isDigit() }.take(6)
                errorMsg = null
            },
            label = { Text("Enter App PIN") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth().testTag("app_lock_pin_input")
        )
        errorMsg?.let { err ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(err, color = JarvisAlertRed, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = {
                if (!onVerifyPin(pinInput)) {
                    errorMsg = "Incorrect PIN. Try again."
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = JarvisGold, contentColor = JarvisNavy),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("app_lock_unlock_button")
        ) {
            Text("Unlock Workspace", fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Sign Out", color = JarvisAlertRed)
        }
    }
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.titleMedium) },
        icon = { Icon(icon, contentDescription = null) },
        badge = if (badgeCount > 0) {
            {
                Badge(containerColor = JarvisGold, contentColor = JarvisNavy) {
                    Text(badgeCount.toString())
                }
            }
        } else null,
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = JarvisSurfaceElevated,
            selectedIconColor = JarvisCyan,
            selectedTextColor = JarvisCyan,
            unselectedContainerColor = JarvisSurface,
            unselectedIconColor = JarvisTextMuted,
            unselectedTextColor = JarvisTextPrimary
        ),
        modifier = Modifier.testTag(testTag)
    )
}
