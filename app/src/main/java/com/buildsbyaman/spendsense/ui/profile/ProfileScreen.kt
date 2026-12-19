package com.buildsbyaman.spendsense.ui.profile

import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.provider.Settings
import com.buildsbyaman.spendsense.preferences.saveCustomCroppedAvatar
import com.buildsbyaman.spendsense.ui.components.CropImageDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import com.buildsbyaman.spendsense.R
import com.buildsbyaman.spendsense.support.SupportDialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.buildsbyaman.spendsense.demo.DemoDataSupport
import com.buildsbyaman.spendsense.finance.Ledger
import com.buildsbyaman.spendsense.platform.isDeviceLockConfigured
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.preferences.ProfileSettings
import com.buildsbyaman.spendsense.preferences.deleteProfileAvatar
import com.buildsbyaman.spendsense.preferences.saveProfileAvatar
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.ProfileAvatar
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.SpendSenseSwitch
import com.buildsbyaman.spendsense.ui.components.StatusMessageDialog
import com.buildsbyaman.spendsense.ui.components.TransactionIconButton
import com.buildsbyaman.spendsense.ui.components.ordinalDay
import com.buildsbyaman.spendsense.ui.components.rememberProfileAvatar
import com.buildsbyaman.spendsense.ui.guide.GuideAnchor
import com.buildsbyaman.spendsense.ui.guide.guideAnchor
import com.buildsbyaman.spendsense.ui.home.LocalFloatingNavClearance
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardTheme
import com.buildsbyaman.spendsense.ui.theme.ProfileLightCanvas
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ProfileAction(val title: String, val glyph: HomeGlyph) {
    Edit("Edit profile", HomeGlyph.Edit),
    Currency("Currency", HomeGlyph.Money),
    Appearance("Appearance", HomeGlyph.Appearance),
    ThemeColors("Theme colors", HomeGlyph.Palette),
    RefreshRate("Refresh rate", HomeGlyph.RefreshRate),
    Month("Start of month", HomeGlyph.Calendar),
    Notifications("Notifications", HomeGlyph.Bell),
    Backup("Backup", HomeGlyph.Download),
    Restore("Restore", HomeGlyph.Database),
    Lock("App lock", HomeGlyph.Lock),
    Guide("App guide", HomeGlyph.Compass),
    Support("", HomeGlyph.Money),
    Help("Help & feedback", HomeGlyph.Help),
    Privacy("Privacy policy", HomeGlyph.Shield)
}

@Composable
internal fun ProfileScreen(
    name: String,
    ledger: Ledger,
    settings: ProfileSettings,
    onRename: (String) -> Unit,
    onSettingsChange: (ProfileSettings) -> Boolean,
    modifier: Modifier = Modifier,
    onAuthenticateAppLock: (Boolean, (Boolean, String?) -> Unit) -> Unit = { _, done -> done(true, null) },
    onOpenCurrency: () -> Unit,
    onOpenThemeColors: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenBackup: () -> Unit,
    onOpenRestore: () -> Unit,
    onOpenGuide: () -> Unit = {},
    onLedgerUpdated: (Ledger) -> Unit = {},
    onDeleteAllData: suspend () -> Unit = {},
    onSavedToast: (String) -> Unit = {},
    reminderSummary: String? = null,
    onBack: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val canvas = if (LocalDashboardDark.current) DashboardCanvas else ProfileLightCanvas
    val ink = DashboardInk
    val muted = ink.copy(alpha = 0.68f)
    val border = ink.copy(alpha = 0.16f)
    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    var action by rememberSaveable { mutableStateOf<ProfileAction?>(null) }
    var deleteAllDialogOpen by rememberSaveable { mutableStateOf(false) }
    var developerUnlocked by remember {
        mutableStateOf(if (isPreview) false else DemoDataSupport.isDeveloperUnlocked(context))
    }
    var unlockedAtMs by remember { mutableLongStateOf(0L) }
    var versionTapCount by remember { mutableIntStateOf(0) }
    var lastVersionTapAt by remember { mutableLongStateOf(0L) }
    var deletingAllData by remember { mutableStateOf(false) }
    var stagingCropUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var savingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    val avatarBitmap = rememberProfileAvatar(settings.avatarFile)
    val latestSettings by rememberUpdatedState(settings)

    fun saveSelectedPhoto(uri: Uri?) {
        if (uri == null || savingPhoto) return
        stagingCropUri = uri
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        saveSelectedPhoto(uri)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        saveSelectedPhoto(uri)
    }

    fun launchExternal(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            message = "No app is available to open this action."
        }
    }

    fun openPlayStoreFeedback() {
        val packageId = context.packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, "market://details?id=$packageId".toUri())
        try {
            context.startActivity(marketIntent)
        } catch (_: android.content.ActivityNotFoundException) {
            launchExternal(
                Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$packageId".toUri())
            )
        }
    }

    fun open(row: ProfileAction) {
        when (row) {
            ProfileAction.Currency -> onOpenCurrency()
            ProfileAction.ThemeColors -> onOpenThemeColors()
            ProfileAction.Notifications -> onOpenNotifications()
            ProfileAction.Backup -> onOpenBackup()
            ProfileAction.Restore -> onOpenRestore()
            ProfileAction.Guide -> onOpenGuide()
            ProfileAction.Privacy -> launchExternal(
                Intent(Intent.ACTION_VIEW, "https://spendsense.buildsbyaman.in/privacy.html".toUri())
            )
            else -> action = row
        }
    }

    Box(modifier.fillMaxSize().background(canvas), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (onBack != null) 18.dp else 24.dp,
                        end = 24.dp,
                        top = if (onBack != null) 10.dp else 12.dp,
                        bottom = 8.dp,
                    )
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (onBack != null) {
                    TransactionIconButton(HomeGlyph.Back, "Back", onBack)
                }
                Text(
                    "Profile.",
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = dashboardType(26, medium = true, color = ink),
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().matchAppRefreshRate(),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 20.dp,
                    bottom = 32.dp + LocalFloatingNavClearance.current,
                ),
            ) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .guideAnchor(GuideAnchor.ProfileHeader, cornerRadiusDp = 22f, paddingDp = 6f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .semantics { contentDescription = "Profile picture" }
                        ) {
                            ProfileAvatar(
                                name = name,
                                avatarBitmap = avatarBitmap,
                                size = 80.dp,
                                textSize = 52,
                                modifier = Modifier
                                    .clip(CircleShape),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(name, style = dashboardType(22, true, ink), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Your personal space", style = dashboardType(16, color = muted))
                        }
                        IconButton(
                            onClick = { open(ProfileAction.Edit) },
                            modifier = Modifier.offset(x = 4.dp)
                                .semantics { contentDescription = "Edit profile" },
                        ) {
                            Box(
                                Modifier.size(40.dp).border(1.dp, border, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                HomeIcon(HomeGlyph.Edit, ink, Modifier.size(17.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(44.dp))
                }
            item {
                ProfileSection("Preferences", muted, border) {
                    ProfileRow(ProfileAction.Currency, ink, muted, ledger.unit.label, true, ::open)
                    ProfileRow(ProfileAction.Appearance, ink, muted, settings.appearance.name, true, ::open)
                    ProfileThemeColorsRow(
                        ink = ink,
                        muted = muted,
                        primarySwatch = LocalDashboardTheme.current.primarySwatch,
                        secondarySwatch = LocalDashboardTheme.current.secondarySwatch,
                        value = themePaletteSummary(settings.primaryColorArgb, settings.secondaryColorArgb),
                        onClick = { open(ProfileAction.ThemeColors) },
                    )
                    ProfileRow(
                        action = ProfileAction.RefreshRate,
                        ink = ink,
                        muted = muted,
                        value = settings.refreshRate.shortBadge,
                        enabled = true,
                        onOpen = ::open,
                    )
                    ProfileRow(ProfileAction.Month, ink, muted, ordinalDay(settings.monthStartDay), true, ::open)
                    ProfileRow(ProfileAction.Notifications, ink, muted, reminderSummary, true, ::open)
                    ProfileToggleRow(
                        glyph = HomeGlyph.Wallet,
                        title = "Expand wallets on scroll",
                        subtitle = "Unfold stacked cards as you scroll",
                        ink = ink,
                        muted = muted,
                        checked = settings.expandWalletsOnScroll,
                        onToggle = {
                            val next = !settings.expandWalletsOnScroll
                            if (onSettingsChange(settings.copy(expandWalletsOnScroll = next))) {
                                onSavedToast(
                                    if (next) "Expand wallets on scroll enabled"
                                    else "Expand wallets on scroll turned off",
                                )
                            }
                        },
                    )
                }
            }
            item {
                ProfileSection("Data & privacy", muted, border) {
                    ProfileRow(ProfileAction.Backup, ink, muted, enabled = true, onOpen = ::open)
                    ProfileRow(ProfileAction.Restore, ink, muted, enabled = true, onOpen = ::open)
                    ProfileRow(
                        action = ProfileAction.Lock,
                        ink = ink,
                        muted = muted,
                        value = when {
                            !settings.appLock -> "Off"
                            !isDeviceLockConfigured(context) -> "Screen lock required"
                            else -> "On"
                        },
                        enabled = true,
                        onOpen = ::open
                    )
                }
            }
            item {
                ProfileSection("About", muted, border) {
                    ProfileRow(ProfileAction.Guide, ink, muted, "Interactive tour", true, ::open)
                    ProfileRow(ProfileAction.Support, ink, muted, enabled = true, onOpen = ::open)

                    ProfileRow(ProfileAction.Help, ink, muted, enabled = true, onOpen = ::open)
                    ProfileRow(ProfileAction.Privacy, ink, muted, enabled = true, onOpen = ::open)
                }
            }
            item {
                HorizontalDivider(color = border, modifier = Modifier.padding(horizontal = 10.dp))
                Spacer(Modifier.height(22.dp))
                DeleteAllDataRow(
                    muted = muted,
                    enabled = !deletingAllData,
                    onClick = { deleteAllDialogOpen = true },
                )
                Spacer(Modifier.height(22.dp))
            }
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    HorizontalDivider(color = border)
                    Spacer(Modifier.height(28.dp))
                    Text("SpendSense Pro.", style = dashboardType(18, true, ink))
                    if (version.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Version $version",
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    val nowMs = System.currentTimeMillis()
                                    if (developerUnlocked) {
                                        if (nowMs - unlockedAtMs > 1_200L) {
                                            if (!isPreview) {
                                                DemoDataSupport.setDeveloperUnlocked(context, false)
                                            }
                                            developerUnlocked = false
                                            versionTapCount = 0
                                            onSavedToast("Demo toggle hidden")
                                        }
                                    } else {
                                        val nextCount = if (nowMs - lastVersionTapAt <= 2_500L) {
                                            versionTapCount + 1
                                        } else {
                                            1
                                        }
                                        lastVersionTapAt = nowMs
                                        if (nextCount >= 5) {
                                            versionTapCount = 0
                                            unlockedAtMs = nowMs
                                            if (!isPreview) {
                                                DemoDataSupport.setDeveloperUnlocked(context, true)
                                            }
                                            developerUnlocked = true
                                            onSavedToast("Demo toggle unlocked in Help & feedback")
                                        } else {
                                            versionTapCount = nextCount
                                        }
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            style = dashboardType(15, color = muted),
                        )
                        if (!developerUnlocked && versionTapCount in 3..4) {
                            val remaining = 5 - versionTapCount
                            val stepLabel = if (remaining == 1) "step" else "steps"
                            Text(
                                "$remaining more $stepLabel",
                                style = dashboardType(11, color = muted),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            }
        }
    }

    val close = { action = null }
    val dialogAction = action?.takeIf {
        it == ProfileAction.Edit ||
            it == ProfileAction.Appearance ||
            it == ProfileAction.RefreshRate ||
            it == ProfileAction.Month ||
            it == ProfileAction.Lock ||
            it == ProfileAction.Support ||
            it == ProfileAction.Help
    }
    SpendSenseDialogHost(
        targetState = dialogAction,
        onDismissRequest = close,
    ) { activeAction ->
        when (activeAction) {
            ProfileAction.Edit -> EditProfileDialog(
                currentName = name,
                avatarBitmap = avatarBitmap,
                onDismiss = close,
                onChooseFromPhotos = {
                    close()
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onBrowseFiles = {
                    close()
                    filePickerLauncher.launch(arrayOf("image/*"))
                },
                onRemovePhoto = {
                    val current = latestSettings
                    if (onSettingsChange(current.copy(avatarFile = null))) {
                        scope.launch(Dispatchers.IO) { deleteProfileAvatar(context, current.avatarFile) }
                        close()
                        onSavedToast("Profile photo removed")
                    } else {
                        photoError = "Couldn’t remove the profile photo. Please try again."
                    }
                },
                onSave = { updated ->
                    onRename(updated)
                    close()
                    onSavedToast("Profile updated")
                }
            )
            ProfileAction.Appearance -> AppearanceDialog(
                selected = settings.appearance,
                onDismiss = close,
                onSelect = { chosen ->
                    if (onSettingsChange(settings.copy(appearance = chosen))) {
                        onSavedToast("Appearance updated")
                    }
                    close()
                }
            )
            ProfileAction.RefreshRate -> RefreshRateDialog(
                selected = settings.refreshRate,
                onDismiss = close,
                onSelect = { chosen ->
                    if (onSettingsChange(settings.copy(refreshRate = chosen))) {
                        onSavedToast("Refresh rate set to ${chosen.shortBadge}")
                    }
                    close()
                }
            )
            ProfileAction.Month -> MonthStartDialog(
                selectedDay = settings.monthStartDay,
                onDismiss = close,
                onSelect = { day ->
                    if (onSettingsChange(settings.copy(monthStartDay = day))) {
                        onSavedToast("Start of month saved")
                    }
                    close()
                }
            )
            ProfileAction.Lock -> AppLockDialog(
                enabled = settings.appLock,
                onDismiss = close,
                onOpenSecuritySettings = {
                    close()
                    launchExternal(Intent(Settings.ACTION_SECURITY_SETTINGS))
                },
                onToggle = { nextEnabled, onResult ->
                    onAuthenticateAppLock(nextEnabled) { authenticated, authError ->
                        if (!authenticated) {
                            onResult(false, authError ?: "Authentication cancelled.")
                        } else if (!onSettingsChange(settings.copy(appLock = nextEnabled))) {
                            onResult(false, "Set up an Android screen lock before enabling App lock.")
                        } else {
                            onResult(true, null)
                            close()
                            onSavedToast(if (nextEnabled) "App lock enabled" else "App lock turned off")
                        }
                    }
                }
            )
            ProfileAction.Support -> SupportDialog(onDismiss = close)
            ProfileAction.Help -> HelpFeedbackDialog(
                developerUnlocked = developerUnlocked,
                ledger = ledger,
                onLedgerUpdated = onLedgerUpdated,
                onStatusMessage = { message = it },
                onStartGuide = {
                    close()
                    onOpenGuide()
                },
                onDismiss = close,
                onOpenFeedback = {
                    close()
                    openPlayStoreFeedback()
                },
            )
            else -> Unit
        }
    }

    if (stagingCropUri != null) {
        CropImageDialog(
            uri = stagingCropUri!!,
            busy = savingPhoto,
            onDismiss = { stagingCropUri = null },
            onCrop = { scale, panX, panY ->
                val uriToCrop = stagingCropUri!!
                stagingCropUri = null
                savingPhoto = true
                photoError = null
                scope.launch {
                    try {
                        withContext(NonCancellable) {
                            val savedFile = saveCustomCroppedAvatar(context, uriToCrop, scale, panX, panY)
                            val current = latestSettings
                            var saved = false
                            try {
                                saved = onSettingsChange(current.copy(avatarFile = savedFile))
                                check(saved)
                            } finally {
                                withContext(Dispatchers.IO) {
                                    deleteProfileAvatar(context, if (saved) current.avatarFile else savedFile)
                                }
                            }
                            onSavedToast("Profile photo saved")
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        photoError = "Couldn’t crop that image. Please try another photo."
                    } finally {
                        savingPhoto = false
                    }
                }
            }
        )
    }

    SpendSenseDialogHost(
        visible = deleteAllDialogOpen,
        onDismissRequest = { if (!deletingAllData) deleteAllDialogOpen = false },
    ) {
        DeleteAllDataDialog(
            busy = deletingAllData,
            onDismiss = { if (!deletingAllData) deleteAllDialogOpen = false },
            onConfirm = {
                if (!deletingAllData) {
                    deletingAllData = true
                    scope.launch {
                        try {
                            onDeleteAllData()
                            deleteAllDialogOpen = false
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            deleteAllDialogOpen = false
                            message = "Couldn’t delete your data. Please try again."
                        } finally {
                            deletingAllData = false
                        }
                    }
                }
            },
        )
    }

    SpendSenseDialogHost(
        targetState = message,
        onDismissRequest = { message = null },
    ) { status ->
        StatusMessageDialog(
            message = status,
            onDismiss = { message = null },
        )
    }
}

@Composable
private fun DeleteAllDataRow(
    muted: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(DashboardCard)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(DashboardDanger.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(HomeGlyph.Delete, DashboardDanger, Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Delete all data", style = dashboardType(18, medium = true, color = DashboardDanger))
            Text(
                "Permanently erase wallets, activity, and settings",
                style = dashboardType(12, color = muted),
            )
        }
        HomeIcon(HomeGlyph.Chevron, DashboardDanger, Modifier.size(16.dp))
    }
}

@Composable
internal fun ProfileSection(title: String, muted: Color, border: Color, content: @Composable () -> Unit) {
    HorizontalDivider(color = border, modifier = Modifier.padding(horizontal = 10.dp))
    Spacer(Modifier.height(30.dp))
    Text(
        title,
        Modifier.padding(horizontal = 10.dp).semantics { heading() },
        style = dashboardType(16, color = muted),
    )
    Spacer(Modifier.height(6.dp))
    content()
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun ProfileRow(
    action: ProfileAction,
    ink: Color,
    muted: Color,
    value: String? = null,
    enabled: Boolean,
    onOpen: (ProfileAction) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clip(DashboardCard)
            .clickable(enabled = enabled, role = Role.Button) { onOpen(action) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HomeIcon(action.glyph, ink, Modifier.size(20.dp))
        Text(
            if (action == ProfileAction.Support) stringResource(R.string.support_title) else action.title,
            Modifier.weight(1f),
            style = dashboardType(18, color = ink),
        )
        if (value != null) {
            Box(Modifier.weight(0.8f), contentAlignment = Alignment.CenterEnd) {
                Text(
                    value,
                    style = dashboardType(16, color = muted),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
        }
        HomeIcon(HomeGlyph.Chevron, ink, Modifier.size(16.dp))
    }
}

@Composable
internal fun ProfileToggleRow(
    glyph: HomeGlyph? = null,
    title: String,
    subtitle: String,
    ink: Color,
    muted: Color,
    checked: Boolean,
    labelPrefix: String = "WalletScrollExpand",
    onToggle: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clip(DashboardCard)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { onToggle() },
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (glyph != null) HomeIcon(glyph, ink, Modifier.size(20.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = dashboardType(18, color = ink))
            Text(subtitle, style = dashboardType(12, color = muted))
        }
        SpendSenseSwitch(checked = checked, labelPrefix = labelPrefix)
    }
}

@Composable
private fun ProfileThemeColorsRow(
    ink: Color,
    muted: Color,
    primarySwatch: Color,
    secondarySwatch: Color,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp)
            .clip(DashboardCard)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeIcon(HomeGlyph.Palette, ink, Modifier.size(20.dp))
        Text("Theme colors", Modifier.weight(1f), style = dashboardType(18, color = ink))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.width(30.dp).height(18.dp)) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(primarySwatch)
                        .border(1.dp, DashboardBorder, CircleShape),
                )
                Box(
                    Modifier
                        .offset(x = 12.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(secondarySwatch)
                        .border(1.5.dp, DashboardCanvas, CircleShape),
                )
            }
            Text(
                value,
                style = dashboardType(15, color = muted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        HomeIcon(HomeGlyph.Chevron, ink, Modifier.size(16.dp))
    }
}
