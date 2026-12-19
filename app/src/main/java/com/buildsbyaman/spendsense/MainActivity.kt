package com.buildsbyaman.spendsense

import android.app.UiModeManager
import android.content.Intent
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import com.buildsbyaman.spendsense.support.PlaySupportRepository
import com.buildsbyaman.spendsense.support.SupportReminders
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import com.buildsbyaman.spendsense.finance.LedgerStore
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.buildsbyaman.spendsense.platform.AppEntry
import com.buildsbyaman.spendsense.notifications.ReminderPreferences
import com.buildsbyaman.spendsense.notifications.ensureReminderChannels
import com.buildsbyaman.spendsense.notifications.scheduleReminder
import com.buildsbyaman.spendsense.platform.LocalDisplayRefreshRateMode
import com.buildsbyaman.spendsense.platform.applyWindowRefreshRate
import com.buildsbyaman.spendsense.platform.authenticateWithDevicePrompt
import com.buildsbyaman.spendsense.platform.isDeviceLockConfigured
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.preferences.ProfileAppearance
import com.buildsbyaman.spendsense.preferences.ProfilePreferences
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.ui.backup.finishPendingBackupRestore
import com.buildsbyaman.spendsense.ui.components.AppPredictiveBackHost
import com.buildsbyaman.spendsense.ui.components.TopSuccessToastHost
import com.buildsbyaman.spendsense.ui.components.TopToastMessage
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.home.SpendSenseHome
import com.buildsbyaman.spendsense.ui.lock.AppLockScreen
import com.buildsbyaman.spendsense.ui.onboarding.OnboardingFlow
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Immutable
private sealed interface AppRootStage {
    data object Locked : AppRootStage
    data class Home(
        val fallbackName: String,
        val sessionId: Int,
        val welcomeRestore: Boolean,
    ) : AppRootStage

    data object Onboarding : AppRootStage
}

class MainActivity : ComponentActivity() {
    private val ledgerStore by lazy { LedgerStore.get(applicationContext) }
    private var locked by mutableStateOf(false)
    private var authenticating by mutableStateOf(false)
    private var lockError by mutableStateOf<String?>(null)
    private var pendingEntry by mutableStateOf<AppEntry?>(null)
    private var startupContentReady = false
    private var autoPromptPending = false
    private var promptCancellation: CancellationSignal? = null
    private var pendingCredentialCallback: ((Boolean, String?) -> Unit)? = null
    private var awaitingDeviceCredential = false

    private val credentialFallbackLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            awaitingDeviceCredential = false
            authenticating = false
            val callback = pendingCredentialCallback
            pendingCredentialCallback = null
            if (result.resultCode == RESULT_OK) {
                callback?.invoke(true, null) ?: run {
                    locked = false
                    lockError = null
                }
            } else {
                callback?.invoke(false, "Authentication cancelled.") ?: run {
                    lockError = "Authentication cancelled. Tap Unlock to try again."
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        PlaySupportRepository.get(this).recover()
        enableEdgeToEdge()
        splash.setKeepOnScreenCondition { !startupContentReady }
        pendingEntry = if (savedInstanceState != null) {
            AppEntry.entries.firstOrNull { it.name == savedInstanceState.getString("pendingEntry") }
        } else {
            AppEntry.fromIntent(intent)
        }
        recoverThenShowApp(savedInstanceState)
    }

    private fun recoverThenShowApp(savedInstanceState: Bundle?) {
        lifecycleScope.launch {
            try {
                finishPendingBackupRestore(applicationContext, ledgerStore)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                setContent {
                    SpendsenseTheme {
                        Column(
                            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("SpendSense Pro couldn’t finish applying the restored settings.")
                            TextButton(onClick = { recoverThenShowApp(savedInstanceState) }) { Text("Try again") }
                        }
                    }
                }
                startupContentReady = true
                return@launch
            }
            showApp(savedInstanceState)
            startupContentReady = true
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) promptForAppLock()
        }
    }

    private fun showApp(savedInstanceState: Bundle?) {
        val lockEnabled = ProfilePreferences.isAppLockEnabled(this) && isDeviceLockConfigured(this)
        locked = lockEnabled
        protectRecentApps(lockEnabled)
        // Only the external activity can deliver a result to a recreated activity.
        awaitingDeviceCredential = savedInstanceState?.getBoolean("awaitingDeviceCredential") == true
        authenticating = awaitingDeviceCredential
        autoPromptPending = lockEnabled && !authenticating
        ensureReminderChannels(this)
        val savedReminder = ReminderPreferences.load(this)
        if (savedReminder.enabled) {
            scheduleReminder(this, savedReminder, keepExisting = true)
        }
        if (ProfilePreferences.hasSavedAppearance(this)) {
            val savedAppearance = ProfilePreferences.loadSettings(this).appearance
            if (savedAppearance != ProfileAppearance.System) {
                applyLaunchNightMode(savedAppearance)
            }
        }
        window.isNavigationBarContrastEnforced = false

        setContent {
            AppPredictiveBackHost {
                var profileName by remember { mutableStateOf(ProfilePreferences.loadName(this@MainActivity)) }
                var welcomeRestore by rememberSaveable { mutableStateOf(false) }
                var showProfileSetup by rememberSaveable { mutableStateOf(false) }
                var pendingNewUserGuide by remember {
                    mutableStateOf(ProfilePreferences.isAppGuidePending(this@MainActivity))
                }
                var settings by remember { mutableStateOf(ProfilePreferences.loadSettings(this@MainActivity)) }
                val dark = when (settings.appearance) {
                    ProfileAppearance.System -> isSystemInDarkTheme()
                    ProfileAppearance.Light -> false
                    ProfileAppearance.Dark -> true
                }
                val latestRefreshRate by rememberUpdatedState(settings.refreshRate)
                DisposableEffect(this@MainActivity) {
                    val displayManager = getSystemService(DisplayManager::class.java)
                    val displayListener = object : DisplayManager.DisplayListener {
                        override fun onDisplayAdded(displayId: Int) {
                            applyWindowRefreshRate(this@MainActivity, latestRefreshRate)
                        }

                        override fun onDisplayRemoved(displayId: Int) = Unit

                        override fun onDisplayChanged(displayId: Int) {
                            applyWindowRefreshRate(this@MainActivity, latestRefreshRate)
                        }
                    }
                    displayManager?.registerDisplayListener(displayListener, null)
                    val lifecycleObserver = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            applyWindowRefreshRate(this@MainActivity, latestRefreshRate)
                        }
                    }
                    lifecycle.addObserver(lifecycleObserver)
                    onDispose {
                        displayManager?.unregisterDisplayListener(displayListener)
                        lifecycle.removeObserver(lifecycleObserver)
                    }
                }
                SideEffect {
                    val transparent = android.graphics.Color.TRANSPARENT
                    val bars = if (dark && (profileName != null || welcomeRestore || locked)) {
                        SystemBarStyle.dark(transparent)
                    } else {
                        SystemBarStyle.light(transparent, transparent)
                    }
                    enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                    applyWindowRefreshRate(this@MainActivity, settings.refreshRate)
                }

                fun rename(name: String) {
                    ProfilePreferences.saveName(this@MainActivity, name)
                    profileName = name
                }

                fun saveProfileSettings(next: ProfileSettings) {
                    protectRecentApps(next.appLock && isDeviceLockConfigured(this@MainActivity))
                    val appearanceChanged = next.appearance != settings.appearance
                    ProfilePreferences.saveSettings(this@MainActivity, next)
                    settings = next
                    if (appearanceChanged) {
                        applyLaunchNightMode(next.appearance)
                    }
                }

                SpendsenseTheme(
                    darkTheme = dark,
                    dynamicColor = false,
                    primaryColorArgb = settings.primaryColorArgb,
                    secondaryColorArgb = settings.secondaryColorArgb,
                ) {
                    CompositionLocalProvider(
                        LocalDashboardDark provides dark,
                        LocalDisplayRefreshRateMode provides settings.refreshRate,
                    ) {
                        SpendSenseRootHost(
                            ledgerStore = ledgerStore,
                            profileName = profileName,
                            profileSettings = settings,
                            welcomeRestore = welcomeRestore,
                            showProfileSetup = showProfileSetup,
                            locked = locked,
                            lockBusy = authenticating,
                            lockError = lockError,
                            pendingEntry = pendingEntry,
                            onUnlock = ::requestUnlock,
                            onRename = {
                                rename(it)
                                if (welcomeRestore) {
                                    welcomeRestore = false
                                    pendingNewUserGuide = false
                                    ProfilePreferences.setAppGuidePending(this@MainActivity, false)
                                }
                            },
                            onStartWelcomeRestore = { welcomeRestore = true },
                            onCancelWelcomeRestore = { welcomeRestore = false },
                            showNewUserGuide = pendingNewUserGuide,
                            onNewUserGuideDismissed = {
                                pendingNewUserGuide = false
                                ProfilePreferences.setAppGuidePending(this@MainActivity, false)
                            },
                            onProfileSettingsChange = { next ->
                                if (next.appLock && !settings.appLock && !isDeviceLockConfigured(this@MainActivity)) {
                                    false
                                } else {
                                    saveProfileSettings(next)
                                    true
                                }
                            },
                            onRestoredProfileSettingsChange = { restored ->
                                val appearanceChanged = restored.appearance != settings.appearance
                                settings = restored
                                protectRecentApps(restored.appLock && isDeviceLockConfigured(this@MainActivity))
                                pendingNewUserGuide = false
                                if (appearanceChanged) {
                                    applyLaunchNightMode(restored.appearance)
                                }
                            },
                            onAuthenticateAppLock = authenticate@{ enable, onResult ->
                                if (!enable && !isDeviceLockConfigured(this@MainActivity)) {
                                    onResult(true, null)
                                    return@authenticate
                                }
                                authenticateAction(
                                    title = if (enable) "Turn on App lock" else "Turn off App lock",
                                    subtitle = if (enable) {
                                        "Verify your identity to protect SpendSense Pro"
                                    } else {
                                        "Verify your identity to turn off App lock"
                                    },
                                    onResult = onResult,
                                )
                            },
                            onEntryHandled = { handled -> if (pendingEntry == handled) pendingEntry = null },
                            onAllDataDeleted = {
                                ProfilePreferences.clear(this@MainActivity)
                                settings = ProfileSettings()
                                protectRecentApps(false)
                                profileName = null
                                welcomeRestore = false
                                showProfileSetup = false
                                pendingNewUserGuide = false
                                locked = false
                                lockError = null
                                autoPromptPending = false
                                applyLaunchNightMode(ProfileAppearance.System)
                            },
                            onGetStarted = { showProfileSetup = true },
                            onBackFromPersonalization = { showProfileSetup = false },
                            onCompletePersonalization = { newName, avatarFile ->
                                val next = settings.copy(avatarFile = avatarFile ?: settings.avatarFile)
                                ProfilePreferences.saveNewProfile(this@MainActivity, newName, next)
                                settings = next
                                applyLaunchNightMode(next.appearance)
                                pendingNewUserGuide = true
                                profileName = newName
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AppEntry.fromIntent(intent)?.let { pendingEntry = it }
    }

    private fun protectRecentApps(enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!enabled)
        } else if (enabled) {
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onResume() {
        super.onResume()
        PlaySupportRepository.get(this).recover()
        val reminder = ReminderPreferences.load(this)
        if (reminder.enabled) scheduleReminder(this, reminder, keepExisting = true)
    }

    override fun onStart() {
        super.onStart()
        SupportReminders.start(this)
        promptForAppLock()
    }

    private fun promptForAppLock() {
        if (locked && !isDeviceLockConfigured(this)) {
            locked = false
            lockError = null
            autoPromptPending = false
            return
        }
        if (locked && autoPromptPending && !authenticating) {
            autoPromptPending = false
            requestUnlock()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !authenticating) SupportReminders.stop()
        promptCancellation?.cancel()
        promptCancellation = null
        if (!isChangingConfigurations && !authenticating && ProfilePreferences.isAppLockEnabled(this)) {
            if (isDeviceLockConfigured(this)) {
                locked = true
                lockError = null
                autoPromptPending = true
            }
        } else if (locked && !authenticating) {
            autoPromptPending = true
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("awaitingDeviceCredential", awaitingDeviceCredential)
        outState.putString("pendingEntry", pendingEntry?.name)
    }

    private fun authenticateAction(
        title: String,
        subtitle: String,
        onResult: (Boolean, String?) -> Unit,
    ) {
        if (authenticating) return
        authenticating = true
        promptCancellation = authenticateWithDevicePrompt(
            context = this,
            title = title,
            subtitle = subtitle,
            onSuccess = {
                authenticating = false
                promptCancellation = null
                onResult(true, null)
            },
            onError = { message ->
                authenticating = false
                promptCancellation = null
                onResult(false, message)
            },
            onFallbackCredentialIntent = { intent ->
                pendingCredentialCallback = onResult
                awaitingDeviceCredential = true
                try {
                    credentialFallbackLauncher.launch(intent)
                    true
                } catch (_: android.content.ActivityNotFoundException) {
                    awaitingDeviceCredential = false
                    pendingCredentialCallback = null
                    false
                }
            },
        )
    }

    private fun requestUnlock() {
        if (authenticating) return
        if (!isDeviceLockConfigured(this)) {
            locked = false
            lockError = null
            return
        }
        lockError = null
        authenticateAction(
            title = "Unlock SpendSense Pro",
            subtitle = "Confirm your identity to continue",
        ) { success, message ->
            if (success) {
                locked = false
                lockError = null
            } else {
                lockError = message ?: "Authentication cancelled. Tap Unlock to try again."
            }
        }
    }

    private fun applyLaunchNightMode(appearance: ProfileAppearance) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val uiModeManager = getSystemService(UiModeManager::class.java) ?: return
        val targetMode = when (appearance) {
            ProfileAppearance.System -> UiModeManager.MODE_NIGHT_AUTO
            ProfileAppearance.Light -> UiModeManager.MODE_NIGHT_NO
            ProfileAppearance.Dark -> UiModeManager.MODE_NIGHT_YES
        }
        val currentNight = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val alreadyMatches = when (targetMode) {
            UiModeManager.MODE_NIGHT_YES -> currentNight == Configuration.UI_MODE_NIGHT_YES
            UiModeManager.MODE_NIGHT_NO -> currentNight == Configuration.UI_MODE_NIGHT_NO
            else -> false
        }
        if (!alreadyMatches) {
            uiModeManager.setApplicationNightMode(targetMode)
        }
    }
}

@Composable
internal fun SpendSenseRootHost(
    ledgerStore: LedgerStore,
    profileName: String?,
    profileSettings: ProfileSettings,
    welcomeRestore: Boolean,
    showProfileSetup: Boolean,
    locked: Boolean,
    lockBusy: Boolean,
    lockError: String?,
    pendingEntry: AppEntry?,
    onUnlock: () -> Unit,
    onRename: (String) -> Unit,
    onStartWelcomeRestore: () -> Unit,
    onCancelWelcomeRestore: () -> Unit,
    onProfileSettingsChange: (ProfileSettings) -> Boolean,
    onRestoredProfileSettingsChange: (ProfileSettings) -> Unit,
    onAuthenticateAppLock: (Boolean, (Boolean, String?) -> Unit) -> Unit,
    onEntryHandled: (AppEntry) -> Unit,
    onAllDataDeleted: () -> Unit,
    onGetStarted: () -> Unit,
    onBackFromPersonalization: () -> Unit,
    onCompletePersonalization: (String, String?) -> Unit,
    modifier: Modifier = Modifier,
    showNewUserGuide: Boolean = false,
    onNewUserGuideDismissed: () -> Unit = {},
) {
    val homeState = rememberSaveableStateHolder()
    var homeSessionId by rememberSaveable { mutableIntStateOf(0) }
    var cleanedHomeSessionId by rememberSaveable { mutableIntStateOf(0) }
    var rootToast by remember { mutableStateOf<TopToastMessage?>(null) }
    var nextRootToastId by remember { mutableLongStateOf(1L) }
    fun showRootSuccessToast(message: String) {
        rootToast = TopToastMessage(nextRootToastId++, message)
    }
    val deleteAllDataSuccessText = stringResource(R.string.delete_all_data_success)
    val onboardingSuccessText = stringResource(R.string.onboarding_success)
    val reducedMotion = rememberReducedMotion()
    val rootStage = when {
        locked -> AppRootStage.Locked
        profileName != null -> AppRootStage.Home(
            fallbackName = profileName,
            sessionId = homeSessionId,
            welcomeRestore = false,
        )
        welcomeRestore -> AppRootStage.Home(
            fallbackName = "SpendSense Pro",
            sessionId = homeSessionId,
            welcomeRestore = true,
        )
        else -> AppRootStage.Onboarding
    }
    val rootTransition = updateTransition(targetState = rootStage, label = "AppRootStageTransition")

    LaunchedEffect(rootTransition.isRunning, homeSessionId) {
        if (!rootTransition.isRunning && cleanedHomeSessionId < homeSessionId) {
            for (oldId in cleanedHomeSessionId until homeSessionId) {
                homeState.removeState("home-$oldId")
            }
            cleanedHomeSessionId = homeSessionId
        }
    }

    Box(modifier.fillMaxSize()) {
        rootTransition.AnimatedContent(
            modifier = Modifier.matchAppRefreshRate(),
            contentKey = { stage ->
                when (stage) {
                    AppRootStage.Locked -> "locked"
                    is AppRootStage.Home -> "home-${stage.sessionId}"
                    AppRootStage.Onboarding -> "onboarding"
                }
            },
            transitionSpec = {
                if (reducedMotion) {
                    (EnterTransition.None togetherWith ExitTransition.None)
                        .using(SizeTransform(clip = false))
                } else {
                    val enter = fadeIn(spring(dampingRatio = 1f, stiffness = 420f)) +
                        scaleIn(
                            initialScale = 0.975f,
                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 380f),
                        )
                    val exit = fadeOut(spring(dampingRatio = 1f, stiffness = 540f))
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                }
            },
        ) { stage ->
            when (stage) {
                AppRootStage.Locked -> AppLockScreen(
                    busy = lockBusy,
                    errorMessage = lockError,
                    onUnlock = onUnlock,
                )
                is AppRootStage.Home -> homeState.SaveableStateProvider("home-${stage.sessionId}") {
                    SpendSenseHome(
                        store = ledgerStore,
                        profileName = profileName ?: stage.fallbackName,
                        profileSettings = profileSettings,
                        onRename = onRename,
                        onCancelWelcomeRestore = if (stage.welcomeRestore) ({
                            if (welcomeRestore) {
                                homeSessionId++
                                onCancelWelcomeRestore()
                            }
                        }) else null,
                        onProfileSettingsChange = onProfileSettingsChange,
                        onRestoredProfileSettingsChange = onRestoredProfileSettingsChange,
                        onAuthenticateAppLock = onAuthenticateAppLock,
                        pendingEntry = pendingEntry.takeUnless { locked || stage.welcomeRestore },
                        onEntryHandled = onEntryHandled,
                        showNewUserGuide = showNewUserGuide,
                        onNewUserGuideDismissed = onNewUserGuideDismissed,
                        onAllDataDeleted = {
                            homeSessionId++
                            onAllDataDeleted()
                            showRootSuccessToast(deleteAllDataSuccessText)
                        },
                    )
                }
                AppRootStage.Onboarding -> {
                    OnboardingFlow(
                        showPersonalization = showProfileSetup,
                        onGetStarted = onGetStarted,
                        onBackFromPersonalization = onBackFromPersonalization,
                        onCompletePersonalization = { newName, avatarFile ->
                            onCompletePersonalization(newName, avatarFile)
                            showRootSuccessToast(onboardingSuccessText)
                        },
                        onRestore = onStartWelcomeRestore,
                    )
                }
            }
        }
        TopSuccessToastHost(
            toast = rootToast,
            onDismiss = { rootToast = null },
            modifier = Modifier.align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                    ),
                )
                .padding(horizontal = 20.dp, vertical = 8.dp),
        )
    }
}

