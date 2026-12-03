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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Badge
import androidx.compose.material3.CenterAlignedTopAppBar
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.agent.JarvisBackgroundWork
import com.example.agent.JarvisPluginManager
import com.example.agent.JarvisToolRegistry
import com.example.license.LicenseManager
import com.example.license.LicenseTier
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.JarvisCreationsRepository
import com.example.permissions.PermissionHelper
import com.example.settings.JarvisSettingsRepository
import com.example.ui.JarvisAdminDashboardScreen
import com.example.ui.JarvisAgentModeScreen
import com.example.ui.JarvisAppLockScreen
import com.example.ui.JarvisBootSequenceOverlay
import com.example.ui.JarvisChatListScreen
import com.example.ui.JarvisAuthScreen
import com.example.ui.JarvisBluetoothScreen
import com.example.ui.JarvisChatScreen
import com.example.ui.JarvisConnectorScreen
import com.example.ui.JarvisCriticalAlertOverlay
import com.example.ui.JarvisDesktopModeScreen
import com.example.ui.JarvisDesktopPlusScreen
import com.example.ui.JarvisEdgeBorderOverlay
import com.example.ui.JarvisHologramOrb
import com.example.ui.JarvisLabScreen
import com.example.ui.JarvisLicenseEntryScreen
import com.example.ui.JarvisNewSetupScreen
import com.example.ui.JarvisPhoneControlScreen
import com.example.ui.JarvisPrivacyBar
import com.example.ui.JarvisSecurityScreen
import com.example.ui.JarvisSettingsScreen
import com.example.ui.JarvisSmartHomeScreen
import com.example.ui.JarvisStatusStrip
import com.example.ui.JarvisStudioScreen
import com.example.ui.JarvisTaskQueueScreen
import com.example.ui.JarvisVoiceTimerOverlay
import com.example.ui.JarvisWifiScreen
import com.example.ui.theme.JarvisAlertRed
import com.example.ui.theme.JarvisBorder
import com.example.ui.theme.JarvisCyan
import com.example.ui.theme.JarvisEmerald
import com.example.ui.theme.JarvisGold
import com.example.ui.theme.JarvisLightBackground
import com.example.ui.theme.JarvisLightBorder
import com.example.ui.theme.JarvisLightSurface
import com.example.ui.theme.JarvisLightSurfaceElevated
import com.example.ui.theme.JarvisLightTextMuted
import com.example.ui.theme.JarvisLightTextPrimary
import com.example.ui.theme.JarvisNavy
import com.example.ui.theme.JarvisSurface
import com.example.ui.theme.JarvisSurfaceElevated
import com.example.voice.JarvisFloatingOrbService
import com.example.voice.JarvisVoiceService
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.voice.VoicePhase
import com.example.ui.theme.JarvisTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var assistTriggerToken by mutableStateOf(0)
    private var wakeTriggerToken by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        // Slice C: the phone-tool registry is ready before any chat happens,
        // so Slice A's brain can call JarvisToolRegistry.tryHandle(text).
        JarvisToolRegistry.init(applicationContext)
        // Complete release (M52): declarative JSON plugin skills join the
        // registry, so "plugin_<id>" tools answer like built-in tools.
        runCatching {
            val pluginManager = JarvisPluginManager(applicationContext)
            pluginManager.toToolDefinitions(pluginManager.loadPlugins())
                .forEach { JarvisToolRegistry.register(it) }
        }
        enableEdgeToEdge()
        if (intent?.action == Intent.ACTION_ASSIST) {
            assistTriggerToken++
        }
        if (intent?.getBooleanExtra(JarvisVoiceService.EXTRA_WAKE_TRIGGERED, false) == true) {
            wakeTriggerToken++
        }
        setContent {
            JarvisAppRoot(
                assistTriggerToken = assistTriggerToken,
                wakeTriggerToken = wakeTriggerToken
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_ASSIST) {
            assistTriggerToken++
        }
        if (intent.getBooleanExtra(JarvisVoiceService.EXTRA_WAKE_TRIGGERED, false)) {
            wakeTriggerToken++
        }
    }
}

@Composable
private fun JarvisAppRoot(assistTriggerToken: Int, wakeTriggerToken: Int = 0) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val onboardingPrefs = remember(context) {
        context.getSharedPreferences("jarvis_onboarding", Context.MODE_PRIVATE)
    }
    // License gate (2026-11-30 spec): without a license key the app does
    // nothing. The gate is the very first branch below. The tier is kept
    // as its name string so rememberSaveable can hold it.
    val licenseManager = remember(context) { LicenseManager(context.applicationContext) }
    var licenseTierName by rememberSaveable { mutableStateOf(licenseManager.currentTier()?.name) }
    var setupCompleted by rememberSaveable {
        mutableStateOf(onboardingPrefs.getBoolean("setup_done", false))
    }
    var guestMode by rememberSaveable {
        mutableStateOf(onboardingPrefs.getBoolean("guest_mode", false))
    }
    // Shell settings live here (not in the ViewModel) so the theme applies
    // on every screen — setup, auth, workspace — before any ViewModel exists.
    // Writes from either repository instance reach the other through the
    // SharedPreferences listener in JarvisSettingsRepository.
    val shellSettingsRepo = remember(context) {
        JarvisSettingsRepository(context.applicationContext)
    }
    val shellSettings by shellSettingsRepo.settings.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (shellSettings.themeMode) {
        "light" -> false
        "auto" -> systemDark
        else -> true
    }
    // Firebase may be unconfigured (no google-services.json yet): Firebase.auth
    // throws when no default FirebaseApp exists. Treat that as signed out so
    // the app opens instead of crashing at launch.
    val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
    val currentUser by remember(firebaseAuth) {
        firebaseAuth?.authStateFlow() ?: kotlinx.coroutines.flow.flowOf(null)
    }.collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

    // B28: auto sign-in no longer fails silently — one plain-language line.
    var authNotice by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (firebaseAuth != null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { authNotice = null },
                onUnauthenticated = {
                    authNotice = "Signed out — sign in with Google, or continue as a guest, Sir."
                },
                scope = scope
            )
        }
    }

    // App Lock: if a PIN is set, Jarvis asks for it every time the app opens.
    val appLockPrefs = remember(context) {
        context.getSharedPreferences("jarvis_ai_settings", Context.MODE_PRIVATE)
    }
    val appLockEnabled = appLockPrefs.getBoolean("app_lock_enabled", false)
    val appLockPin = appLockPrefs.getString("app_lock_pin", "") ?: ""
    var appUnlocked by rememberSaveable { mutableStateOf(false) }

    JarvisTheme(darkTheme = isDarkTheme) {
        when {
            licenseTierName == null -> {
                JarvisLicenseEntryScreen(
                    licenseManager = licenseManager,
                    onLicenseActivated = { tier -> licenseTierName = tier.name }
                )
            }
            !setupCompleted -> {
                JarvisNewSetupScreen(
                    onContinueToSignIn = {
                        onboardingPrefs.edit()
                            .putBoolean("privacy_accepted", true)
                            .putBoolean("setup_done", true)
                            .apply()
                        setupCompleted = true
                    }
                )
            }
            appLockEnabled && appLockPin.isNotBlank() && !appUnlocked -> {
                JarvisAppLockScreen(
                    correctPin = appLockPin,
                    onUnlock = { appUnlocked = true }
                )
            }
            currentUser != null -> {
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
                        wakeTriggerToken = wakeTriggerToken,
                        currentUser = signedInUser,
                        agentViewModel = agentViewModel,
                        settingsRepo = shellSettingsRepo,
                        onReopenSetup = { setupCompleted = false },
                        onSignOut = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeSignOut = {},
                                onSignOutComplete = {
                                    onboardingPrefs.edit().putBoolean("guest_mode", false).apply()
                                    guestMode = false
                                }
                            )
                        }
                    )
                }
            }
            guestMode -> {
                key("guest") {
                    val app = context.applicationContext as Application
                    val creationsRepository = remember("guest") {
                        JarvisCreationsRepository(app)
                    }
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
                        wakeTriggerToken = wakeTriggerToken,
                        currentUser = null,
                        isGuest = true,
                        agentViewModel = agentViewModel,
                        settingsRepo = shellSettingsRepo,
                        onReopenSetup = { setupCompleted = false },
                        onSignOut = {
                            onboardingPrefs.edit().putBoolean("guest_mode", false).apply()
                            guestMode = false
                        }
                    )
                }
            }
            else -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    // B28: the one-line sign-in failure message, above the auth screen.
                    authNotice?.let { notice ->
                        Surface(
                            color = JarvisSurfaceElevated,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = JarvisTextPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                    JarvisAuthScreen(
                        onAuthSuccess = { /* authStateFlow emits signed-in user automatically */ },
                        onBackToSetup = { setupCompleted = false },
                        onContinueAsGuest = {
                            onboardingPrefs.edit().putBoolean("guest_mode", true).apply()
                            guestMode = true
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JarvisWorkspaceApp(
    assistTriggerToken: Int = 0,
    wakeTriggerToken: Int = 0,
    currentUser: FirebaseUser?,
    isGuest: Boolean = false,
    agentViewModel: JarvisAgentViewModel,
    settingsRepo: JarvisSettingsRepository,
    onReopenSetup: () -> Unit,
    onSignOut: () -> Unit
) {
    LaunchedEffect(assistTriggerToken) {
        if (assistTriggerToken > 0) {
            agentViewModel.onSystemAssistInvoked()
        }
    }
    LaunchedEffect(wakeTriggerToken) {
        if (wakeTriggerToken > 0) {
            agentViewModel.onWakeWordTriggeredFromBackground()
        }
    }
    val agentState by agentViewModel.uiState.collectAsStateWithLifecycle()
    val liveVoiceRmsState = agentViewModel.liveVoiceRmsLevel.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var currentRoute by rememberSaveable { mutableStateOf(AgentRoute.CHAT) }
    var showDesktopMode by rememberSaveable { mutableStateOf(false) }
    var toolsExpanded by rememberSaveable { mutableStateOf(false) }
    var floatingOrbEnabled by rememberSaveable { mutableStateOf(false) }
    var pendingFloatingOrbEnable by rememberSaveable { mutableStateOf(false) }

    // Complete release: license tier (drawer + admin nav), sleep mode (M22),
    // boot sequence (M21), Critical Alert (M24), voice timer (M37).
    val licenseManager = remember(context) { LicenseManager(context.applicationContext) }
    val sleepPrefs = remember(context) {
        context.getSharedPreferences("jarvis_sleep_mode", Context.MODE_PRIVATE)
    }
    var sleepMode by remember { mutableStateOf(sleepPrefs.getBoolean("enabled", false)) }
    var bootDone by rememberSaveable { mutableStateOf(false) }
    var criticalAlertDismissed by rememberSaveable { mutableStateOf(false) }
    var timerDismissedAtMillis by rememberSaveable { mutableStateOf(0L) }

    // Light shell (B29, best effort): the shell surfaces follow themeMode;
    // screens that read the hardcoded dark vals directly stay dark.
    val systemDark = isSystemInDarkTheme()
    val isDark = when (agentState.settings.themeMode) {
        "light" -> false
        "auto" -> systemDark
        else -> true
    }
    val shellBackground = if (isDark) JarvisNavy else JarvisLightBackground
    val shellSurface = if (isDark) JarvisSurface else JarvisLightSurface
    val shellSurfaceElevated = if (isDark) JarvisSurfaceElevated else JarvisLightSurfaceElevated
    val shellBorder = if (isDark) JarvisBorder else JarvisLightBorder
    val shellText = if (isDark) JarvisTextPrimary else JarvisLightTextPrimary
    val shellMuted = if (isDark) JarvisTextMuted else JarvisLightTextMuted

    // P3-6: multi-device sync — standing rules, address name and theme follow
    // the user to their other devices when signed in. Best effort and
    // silent: no Firebase app, no account, or no network means "skip".
    val syncSettings = agentState.settings
    LaunchedEffect(
        currentUser?.uid,
        syncSettings.standingRules,
        syncSettings.addressName,
        syncSettings.themeMode
    ) {
        val uid = currentUser?.uid ?: return@LaunchedEffect
        delay(1200)
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) return@runCatching
            FirebaseFirestore.getInstance()
                .collection("users").document(uid)
                .set(
                    mapOf(
                        "standingRules" to syncSettings.standingRules,
                        "addressName" to syncSettings.addressName,
                        "themeMode" to syncSettings.themeMode,
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
        }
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

    // Overlay permission for the floating orb (P2-4): asked once, from the
    // Tools menu. The result is not trusted — permission is re-checked on
    // resume, because the settings page may report before the user decides.
    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { /* re-checked on resume below */ }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                agentViewModel.refreshPermissions()
                agentViewModel.refreshClapListening()
                sleepMode = sleepPrefs.getBoolean("enabled", false)
                JarvisBackgroundWork.enqueuePendingTasks(context)
                if (pendingFloatingOrbEnable && JarvisFloatingOrbService.canDrawOverlays(context)) {
                    if (JarvisFloatingOrbService.start(context)) {
                        floatingOrbEnabled = true
                    }
                    pendingFloatingOrbEnable = false
                }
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

    fun toggleFloatingOrb() {
        if (floatingOrbEnabled) {
            JarvisFloatingOrbService.stop(context)
            floatingOrbEnabled = false
        } else if (JarvisFloatingOrbService.canDrawOverlays(context)) {
            if (JarvisFloatingOrbService.start(context)) {
                floatingOrbEnabled = true
            }
        } else {
            pendingFloatingOrbEnable = true
            overlayPermissionLauncher.launch(
                JarvisFloatingOrbService.overlayPermissionIntent(context)
            )
        }
    }

    fun shareInvite() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "J.A.R.V.I.S — my personal AI agent, built by Arafat. Talk to it, and it works for you."
            )
        }
        runCatching { context.startActivity(Intent.createChooser(send, "Invite")) }
    }

    if (showDesktopMode) {
        BackHandler { showDesktopMode = false }
    } else if (currentRoute != AgentRoute.CHAT) {
        BackHandler { currentRoute = AgentRoute.CHAT }
    }

    // M21 — boot sequence: "INITIATING SYSTEM" → arc reactor → online,
    // once per cold start.
    if (!bootDone) {
        JarvisBootSequenceOverlay(onDone = { bootDone = true })
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = shellSurface,
                drawerContentColor = shellText
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        JarvisHologramOrb(
                            size = 38.dp,
                            activeGold = true,
                            animate = false,
                            voiceRmsProvider = { liveVoiceRmsState.value }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "J.A.R.V.I.S",
                                style = MaterialTheme.typography.titleMedium,
                                color = JarvisGold
                            )
                            Text(
                                text = "Full Phone & Multi-AI Suite",
                                style = MaterialTheme.typography.labelSmall,
                                color = shellMuted
                            )
                        }
                    }

                    HorizontalDivider(color = shellBorder)
                    Spacer(modifier = Modifier.height(4.dp))

                    // History — the drawer is the history drawer now (Slice B's
                    // ChatListScreen is one tap away on "See all chats").
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.titleMedium,
                        color = JarvisCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    val lastMessage = agentState.messages.lastOrNull()
                    val userCount = agentState.messages.count { it.sender == com.example.agent.MessageSender.USER }
                    Surface(
                        color = shellSurfaceElevated,
                        border = BorderStroke(1.dp, shellBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Current chat",
                                style = MaterialTheme.typography.titleMedium,
                                color = shellText
                            )
                            Text(
                                text = lastMessage?.text?.take(80)?.ifBlank { "No messages yet" }
                                    ?: "No messages yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = shellMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (userCount > 0) {
                                Text(
                                    text = "$userCount messages",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = shellMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    currentRoute = AgentRoute.CHAT_LIST
                                    scope.launch { drawerState.close() }
                                },
                                border = BorderStroke(1.dp, JarvisCyan.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .testTag("drawer_see_all_chats_button")
                            ) {
                                Text("See all chats", color = JarvisCyan, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Tools — Studio / Phone Control / Smart Home / Queue /
                    // Connectors / Bluetooth / Wi-Fi / Security live behind
                    // this one menu now, not as primary navigation.
                    Surface(
                        color = shellSurfaceElevated,
                        border = BorderStroke(1.dp, shellBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { toolsExpanded = !toolsExpanded }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("drawer_tools_header")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Widgets,
                                    contentDescription = null,
                                    tint = JarvisGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Tools",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = shellText,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (toolsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = if (toolsExpanded) "Collapse tools" else "Expand tools",
                                    tint = shellMuted
                                )
                            }
                            if (toolsExpanded) {
                                DrawerNavItem(
                                    label = stringResource(R.string.nav_studio),
                                    icon = Icons.Filled.Explore,
                                    selected = currentRoute == AgentRoute.STUDIO,
                                    isDark = isDark,
                                    testTag = "drawer_nav_studio"
                                ) {
                                    currentRoute = AgentRoute.STUDIO
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = stringResource(R.string.nav_phone_control),
                                    icon = Icons.Filled.PhoneAndroid,
                                    selected = currentRoute == AgentRoute.PHONE_CONTROL,
                                    isDark = isDark,
                                    testTag = "drawer_nav_phone_control"
                                ) {
                                    agentViewModel.refreshPermissions()
                                    currentRoute = AgentRoute.PHONE_CONTROL
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = stringResource(R.string.nav_smart_home),
                                    icon = Icons.Filled.Home,
                                    selected = currentRoute == AgentRoute.SMART_HOME,
                                    isDark = isDark,
                                    testTag = "drawer_nav_smart_home"
                                ) {
                                    currentRoute = AgentRoute.SMART_HOME
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = stringResource(R.string.nav_queue),
                                    icon = Icons.Filled.Queue,
                                    selected = currentRoute == AgentRoute.QUEUE,
                                    badgeCount = agentState.pendingTaskCount,
                                    isDark = isDark,
                                    testTag = "drawer_nav_queue"
                                ) {
                                    currentRoute = AgentRoute.QUEUE
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = stringResource(R.string.nav_connectors),
                                    icon = Icons.Filled.AccountBalance,
                                    selected = currentRoute == AgentRoute.CONNECTORS,
                                    isDark = isDark,
                                    testTag = "drawer_nav_connectors"
                                ) {
                                    agentViewModel.refreshConnectors()
                                    currentRoute = AgentRoute.CONNECTORS
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = stringResource(R.string.nav_bluetooth),
                                    icon = Icons.Filled.Bluetooth,
                                    selected = currentRoute == AgentRoute.BLUETOOTH,
                                    isDark = isDark,
                                    testTag = "drawer_nav_bluetooth"
                                ) {
                                    currentRoute = AgentRoute.BLUETOOTH
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = stringResource(R.string.nav_wifi),
                                    icon = Icons.Filled.Wifi,
                                    selected = currentRoute == AgentRoute.WIFI,
                                    isDark = isDark,
                                    testTag = "drawer_nav_wifi"
                                ) {
                                    currentRoute = AgentRoute.WIFI
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = stringResource(R.string.nav_security),
                                    icon = Icons.Filled.Shield,
                                    selected = currentRoute == AgentRoute.SECURITY,
                                    badgeCount = agentState.shieldState.report.highRiskApps.size,
                                    isDark = isDark,
                                    testTag = "drawer_nav_security"
                                ) {
                                    currentRoute = AgentRoute.SECURITY
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = "Desktop Mode",
                                    icon = Icons.Filled.DesktopWindows,
                                    selected = showDesktopMode,
                                    isDark = isDark,
                                    testTag = "drawer_nav_desktop_mode"
                                ) {
                                    showDesktopMode = true
                                    scope.launch { drawerState.close() }
                                }
                                // Complete release: Jarvis Lab (all new hubs)
                                // and Desktop+ (full desktop mode, M59).
                                DrawerNavItem(
                                    label = "Jarvis Lab",
                                    icon = Icons.Filled.Science,
                                    selected = currentRoute == AgentRoute.LAB,
                                    isDark = isDark,
                                    testTag = "drawer_nav_lab"
                                ) {
                                    currentRoute = AgentRoute.LAB
                                    scope.launch { drawerState.close() }
                                }
                                DrawerNavItem(
                                    label = "Desktop+",
                                    icon = Icons.Filled.DesktopWindows,
                                    selected = currentRoute == AgentRoute.DESKTOP_PLUS,
                                    isDark = isDark,
                                    testTag = "drawer_nav_desktop_plus"
                                ) {
                                    currentRoute = AgentRoute.DESKTOP_PLUS
                                    scope.launch { drawerState.close() }
                                }
                                // Admin Dashboard: only the admin key unlocks it.
                                if (licenseManager.isAdmin()) {
                                    DrawerNavItem(
                                        label = "Admin Dashboard",
                                        icon = Icons.Filled.AdminPanelSettings,
                                        selected = currentRoute == AgentRoute.ADMIN_DASHBOARD,
                                        isDark = isDark,
                                        testTag = "drawer_nav_admin"
                                    ) {
                                        currentRoute = AgentRoute.ADMIN_DASHBOARD
                                        scope.launch { drawerState.close() }
                                    }
                                }
                                DrawerNavItem(
                                    label = if (floatingOrbEnabled) "Floating Orb • On" else "Floating Orb",
                                    icon = Icons.Filled.Circle,
                                    selected = floatingOrbEnabled,
                                    isDark = isDark,
                                    testTag = "drawer_nav_floating_orb"
                                ) {
                                    toggleFloatingOrb()
                                    scope.launch { drawerState.close() }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = shellSurfaceElevated,
                        border = BorderStroke(1.dp, shellBorder),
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
                                        text = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: if (isGuest) "Guest" else "Google Account",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = shellText
                                    )
                                    currentUser?.email?.let { mail ->
                                        Text(
                                            text = mail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = shellMuted
                                        )
                                    }
                                    Text(
                                        text = when (licenseManager.currentTier()) {
                                            LicenseTier.ADMIN -> "Admin • All features unlocked"
                                            LicenseTier.PREMIUM -> "Premium • License active"
                                            LicenseTier.NORMAL -> "Normal (Free) • License active"
                                            null -> "Free Full Access • No Subscription"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = JarvisEmerald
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
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                containerColor = shellBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!showDesktopMode) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                            // M25 Privacy Bar + M17 status strip, on the
                            // Agent and Chat screens.
                            if (currentRoute == AgentRoute.AGENT_BOARD || currentRoute == AgentRoute.CHAT) {
                                JarvisPrivacyBar(
                                    offlineIsolationMode = agentState.settings.offlineIsolationMode
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                JarvisStatusStrip(
                                    voicePhase = agentState.voicePhase,
                                    micGranted = agentState.micPermissionGranted,
                                    cameraGranted = agentState.cameraPermissionGranted,
                                    sleepMode = sleepMode,
                                    onNewChat = {
                                        agentViewModel.startNewChat()
                                        currentRoute = AgentRoute.CHAT
                                    },
                                    onToggleSleep = {
                                        val next = !sleepMode
                                        sleepMode = next
                                        sleepPrefs.edit().putBoolean("enabled", next).apply()
                                    }
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            JarvisBottomNavPill(
                                currentRoute = currentRoute,
                                isDark = isDark,
                                onNavigate = { currentRoute = it },
                                onNewChat = {
                                    agentViewModel.startNewChat()
                                    currentRoute = AgentRoute.CHAT
                                }
                            )
                        }
                    }
                },
                topBar = {
                    if (!showDesktopMode) {
                        CenterAlignedTopAppBar(
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = shellBackground,
                                titleContentColor = shellText
                            ),
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("open_drawer_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Menu,
                                        contentDescription = "Open navigation menu",
                                        tint = shellText
                                    )
                                }
                            },
                            title = {
                                val isWorking = agentState.isProcessing ||
                                    agentState.voicePhase == VoicePhase.COMMAND_LISTENING ||
                                    agentState.voicePhase == VoicePhase.SPEAKING
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.testTag("top_jarvis_title")
                                ) {
                                    JarvisHologramOrb(
                                        size = 28.dp,
                                        activeGold = isWorking,
                                        animate = isWorking,
                                        voiceRmsProvider = { liveVoiceRmsState.value }
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Jarvis",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = shellText,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = when {
                                                isWorking && agentState.isProcessing -> "Working…"
                                                agentState.voicePhase == VoicePhase.COMMAND_LISTENING -> "Listening…"
                                                agentState.voicePhase == VoicePhase.SPEAKING -> "Speaking…"
                                                !agentState.isOnline || agentState.settings.offlineIsolationMode -> "Offline"
                                                else -> "Your AI Agent"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = shellMuted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { shareInvite() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("invite_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Invite",
                                        tint = shellText
                                    )
                                }
                                IconButton(
                                    onClick = { currentRoute = AgentRoute.SETTINGS },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("top_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "Settings",
                                        tint = shellText
                                    )
                                }
                            }
                        )
                    }
                }
            ) { innerPadding ->
                val screenModifier = Modifier.padding(innerPadding)
                if (showDesktopMode) {
                    JarvisDesktopModeScreen(
                        onBack = { showDesktopMode = false },
                        onOpenChat = {
                            showDesktopMode = false
                            currentRoute = AgentRoute.CHAT
                        },
                        onOpenAgentBoard = {
                            showDesktopMode = false
                            currentRoute = AgentRoute.AGENT_BOARD
                        },
                        onOpenSettings = {
                            showDesktopMode = false
                            currentRoute = AgentRoute.SETTINGS
                        },
                        onStartVoice = {
                            showDesktopMode = false
                            currentRoute = AgentRoute.AGENT_BOARD
                            agentViewModel.startOrInterruptLiveVoice()
                        },
                        modifier = screenModifier
                    )
                } else {
                    // Agent → Chat switch animation (2026-11-30 spec): the
                    // task box fades away, the orb shrinks and moves up to
                    // the Muse-style top bar.
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(350)) +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(350))) togetherWith
                                (fadeOut(animationSpec = tween(250)) +
                                    scaleOut(targetScale = 0.97f, animationSpec = tween(250)))
                        },
                        label = "route-switch"
                    ) { route ->
                        when (route) {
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
                    onStopGeneration = agentViewModel::stopGeneration,
                    onRegenerate = agentViewModel::regenerateLastReply,
                    onRetryMessage = agentViewModel::retryMessage,
                    onFeedback = agentViewModel::setMessageFeedback,
                    messageFeedback = agentState.messageFeedback,
                    modifier = screenModifier,
                    voiceRmsProvider = { liveVoiceRmsState.value }
                )

                AgentRoute.AGENT_BOARD -> JarvisAgentModeScreen(
                    uiState = agentState,
                    onToggleLiveVoice = agentViewModel::startOrInterruptLiveVoice,
                    onSendCommand = { text -> agentViewModel.sendMessage(text) },
                    onNavigateToChat = { currentRoute = AgentRoute.CHAT },
                    voiceRmsProvider = { liveVoiceRmsState.value },
                    modifier = screenModifier
                )

                AgentRoute.CHAT_LIST -> JarvisChatListScreen(
                    conversations = agentState.conversations,
                    currentConversationId = agentState.currentConversationId,
                    onOpenConversation = { id ->
                        agentViewModel.loadConversation(id)
                        currentRoute = AgentRoute.CHAT
                    },
                    onDeleteConversation = agentViewModel::deleteConversation,
                    onNewChat = {
                        agentViewModel.startNewChat()
                        currentRoute = AgentRoute.CHAT
                    },
                    modifier = screenModifier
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
                    modifier = screenModifier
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
                    modifier = screenModifier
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
                    modifier = screenModifier
                )

                AgentRoute.QUEUE -> JarvisTaskQueueScreen(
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
                    modifier = screenModifier
                )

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
                    modifier = screenModifier
                )

                AgentRoute.BLUETOOTH -> JarvisBluetoothScreen(modifier = screenModifier)

                AgentRoute.WIFI -> JarvisWifiScreen(modifier = screenModifier)

                AgentRoute.SECURITY -> JarvisSecurityScreen(
                    shieldState = agentState.shieldState,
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
                    modifier = screenModifier
                )

                AgentRoute.SETTINGS -> JarvisSettingsScreen(
                    settings = agentState.settings,
                    micPermissionGranted = agentState.micPermissionGranted,
                    voiceDiagnostic = agentState.voiceDiagnostic,
                    onSelectLanguage = agentViewModel::setLanguage,
                    onSaveWakeWord = agentViewModel::setWakeWord,
                    onSaveAddressName = agentViewModel::setAddressName,
                    onSaveGeminiApiKey = agentViewModel::setGeminiApiKey,
                    onSaveOpenAiApiKey = agentViewModel::setOpenAiApiKey,
                    onSaveAnthropicApiKey = agentViewModel::setAnthropicApiKey,
                    onSaveElevenLabsApiKey = settingsRepo::setElevenLabsApiKey,
                    onSaveGroqApiKey = settingsRepo::setGroqApiKey,
                    onSaveGroqModel = settingsRepo::setGroqModel,
                    onSaveFishAudioApiKey = settingsRepo::setFishAudioApiKey,
                    onSaveFishAudioVoiceId = settingsRepo::setFishAudioVoiceId,
                    onSaveFishAudioModel = settingsRepo::setFishAudioModel,
                    onSaveStandingRules = settingsRepo::setStandingRules,
                    onSetThemeMode = settingsRepo::setThemeMode,
                    onSetCharacterStyle = settingsRepo::setCharacterStyle,
                    onToggleMorningBriefing = { enabled ->
                        // Slice B owns the schedule (8:00 default) and the
                        // persisted choice; keep the settings-model copy in
                        // sync too, and cancel the daily work when switched off.
                        agentViewModel.setMorningBriefingEnabled(enabled)
                        if (!enabled) {
                            JarvisBackgroundWork.cancelDaily(context)
                        }
                        settingsRepo.setMorningBriefingEnabled(enabled)
                    },
                    morningBriefingEnabled = agentState.morningBriefingEnabled,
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
                    onToggleOfflineIsolation = agentViewModel::setOfflineIsolationMode,
                    onClearChat = agentViewModel::startNewChat,
                    onResetDefaults = agentViewModel::resetSettings,
                    onToggleAppLock = agentViewModel::setAppLockEnabled,
                    onSaveAppLockPin = agentViewModel::setAppLockPin,
                    onOpenConnectors = { currentRoute = AgentRoute.CONNECTORS },
                    isOnline = agentState.isOnline,
                    modifier = screenModifier
                )

                AgentRoute.ADMIN_DASHBOARD -> JarvisAdminDashboardScreen(
                    licenseManager = licenseManager,
                    settings = agentState.settings,
                    tasks = agentState.tasks,
                    onClose = { currentRoute = AgentRoute.CHAT },
                    modifier = screenModifier
                )

                AgentRoute.LAB -> JarvisLabScreen(
                    uiState = agentState,
                    settingsRepo = settingsRepo,
                    onSendMessage = agentViewModel::sendMessage,
                    onSendMessageWithImage = { text, bmp ->
                        agentViewModel.sendMessage(text, bmp)
                    },
                    onGenerateImage = agentViewModel::generateStudioImage,
                    onRunVoiceCheck = { agentViewModel.runAgentAndVoiceCheck(speakResult = true) },
                    onNavigateRoute = { currentRoute = it },
                    modifier = screenModifier
                )

                AgentRoute.DESKTOP_PLUS -> JarvisDesktopPlusScreen(
                    uiState = agentState,
                    settingsRepo = settingsRepo,
                    onNavigateRoute = { currentRoute = it },
                    onSendMessage = agentViewModel::sendMessage,
                    modifier = screenModifier
                )
                    }
                        }
                }
            }
            // M24 — Critical Alert: Threat Shield found a high-risk app.
            // Shown once per session until dismissed.
            val highRiskApps = agentState.shieldState.report.highRiskApps
            if (!criticalAlertDismissed && highRiskApps.isNotEmpty()) {
                JarvisCriticalAlertOverlay(
                    title = "Threat found, Sir.",
                    body = "Threat Shield flagged ${highRiskApps.size} high-risk app${if (highRiskApps.size > 1) "s" else ""} on this phone. Review it in Security.",
                    onDismiss = { criticalAlertDismissed = true },
                    onOpenSecurity = {
                        criticalAlertDismissed = true
                        currentRoute = AgentRoute.SECURITY
                    }
                )
            }
            // M37 — voice timer big countdown.
            val timerEndsAt = agentState.quickTimerEndsAtMillis
            if (timerEndsAt > System.currentTimeMillis() && timerEndsAt != timerDismissedAtMillis) {
                JarvisVoiceTimerOverlay(
                    endsAtMillis = timerEndsAt,
                    onDismiss = { timerDismissedAtMillis = timerEndsAt }
                )
            }
        }
        }
    }

/**
 * Bottom navigation pill (Muse-style 5-icon bar): Agent | Chat | New Chat
 * (centre, raised) | Chat List | Settings. Chat-first — launching the app
 * always lands on Chat.
 */
@Composable
private fun JarvisBottomNavPill(
    currentRoute: AgentRoute,
    isDark: Boolean = true,
    onNavigate: (AgentRoute) -> Unit,
    onNewChat: () -> Unit
) {
    val barSurface = if (isDark) JarvisSurface else JarvisLightSurface
    val barBorder = if (isDark) JarvisBorder else JarvisLightBorder
    val barMuted = if (isDark) JarvisTextMuted else JarvisLightTextMuted
    Surface(
        color = barSurface,
        border = BorderStroke(1.dp, barBorder),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .testTag("bottom_nav_agent")
                    .clickable { onNavigate(AgentRoute.AGENT_BOARD) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = "Agent mode",
                    tint = if (currentRoute == AgentRoute.AGENT_BOARD) JarvisGold else barMuted,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Agent",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentRoute == AgentRoute.AGENT_BOARD) JarvisGold else barMuted
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .testTag("bottom_nav_chat")
                    .clickable { onNavigate(AgentRoute.CHAT) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Chat,
                    contentDescription = "Chat mode",
                    tint = if (currentRoute == AgentRoute.CHAT) JarvisGold else barMuted,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Chat",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentRoute == AgentRoute.CHAT) JarvisGold else barMuted
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .testTag("bottom_nav_new_chat")
                    .clickable { onNewChat() }
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = JarvisGold,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "New chat",
                            tint = JarvisNavy,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Text(
                    text = "New Chat",
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisGold
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .testTag("bottom_nav_chat_list")
                    .clickable { onNavigate(AgentRoute.CHAT_LIST) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.List,
                    contentDescription = "Chat list",
                    tint = if (currentRoute == AgentRoute.CHAT_LIST) JarvisGold else barMuted,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Chat List",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentRoute == AgentRoute.CHAT_LIST) JarvisGold else barMuted
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .testTag("bottom_nav_settings")
                    .clickable { onNavigate(AgentRoute.SETTINGS) }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = if (currentRoute == AgentRoute.SETTINGS) JarvisGold else barMuted,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentRoute == AgentRoute.SETTINGS) JarvisGold else barMuted
                )
            }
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
    isDark: Boolean = true,
    onClick: () -> Unit
) {
    val container = if (isDark) JarvisSurfaceElevated else JarvisLightSurfaceElevated
    val unselectedContainer = if (isDark) JarvisSurface else JarvisLightSurface
    val unselectedText = if (isDark) JarvisTextPrimary else JarvisLightTextPrimary
    val unselectedIcon = if (isDark) JarvisTextMuted else JarvisLightTextMuted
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
            selectedContainerColor = container,
            selectedIconColor = JarvisCyan,
            selectedTextColor = JarvisCyan,
            unselectedContainerColor = unselectedContainer,
            unselectedIconColor = unselectedIcon,
            unselectedTextColor = unselectedText
        ),
        modifier = Modifier.testTag(testTag)
    )
}
