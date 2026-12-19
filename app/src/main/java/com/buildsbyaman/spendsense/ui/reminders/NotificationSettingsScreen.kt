package com.buildsbyaman.spendsense.ui.reminders

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import com.buildsbyaman.spendsense.ui.components.rememberDraftDismiss
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.buildsbyaman.spendsense.notifications.ReminderAlertStyle
import com.buildsbyaman.spendsense.notifications.ReminderFrequency
import com.buildsbyaman.spendsense.notifications.ReminderPreferences
import com.buildsbyaman.spendsense.notifications.ReminderSettings
import com.buildsbyaman.spendsense.notifications.ReminderType
import com.buildsbyaman.spendsense.notifications.cancelReminder
import com.buildsbyaman.spendsense.notifications.ensureReminderChannels
import com.buildsbyaman.spendsense.finance.MaxTransactionReminders
import com.buildsbyaman.spendsense.finance.readTransactionReminders
import com.buildsbyaman.spendsense.finance.toReminderJson
import org.json.JSONArray
import com.buildsbyaman.spendsense.notifications.nextAlarmAt
import com.buildsbyaman.spendsense.notifications.hasNotificationPermission
import com.buildsbyaman.spendsense.notifications.scheduleReminder
import com.buildsbyaman.spendsense.notifications.ReminderScheduleResult
import com.buildsbyaman.spendsense.notifications.showReminderNotification
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringDamping
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringStiffness
import com.buildsbyaman.spendsense.ui.components.SelectableOptionCard
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialog
import com.buildsbyaman.spendsense.ui.components.SpendSenseDialogHost
import com.buildsbyaman.spendsense.ui.components.SpendSenseSwitch
import com.buildsbyaman.spendsense.ui.components.StatusMessageDialog
import com.buildsbyaman.spendsense.ui.components.TransactionIconButton
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.DashboardBorder
import com.buildsbyaman.spendsense.ui.theme.DashboardCanvas
import com.buildsbyaman.spendsense.ui.theme.DashboardCard
import com.buildsbyaman.spendsense.ui.theme.DashboardInk
import com.buildsbyaman.spendsense.ui.theme.DashboardMuted
import com.buildsbyaman.spendsense.ui.theme.DashboardDanger
import com.buildsbyaman.spendsense.ui.theme.DashboardSurface
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardDark
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.dashboardType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

private enum class PendingPermissionPurpose { Save, Test }

private enum class ReminderPicker {
    Time,
    Repeat,
    SubscriptionLeadTime,
    CardBillLeadTime,
    CardDueLeadTime,
    Message,
    AlertStyle,
}

@Composable
internal fun NotificationSettingsScreen(
    initialSettings: ReminderSettings,
    onSettingsSaved: (ReminderSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    hasCardBillDate: Boolean = true,
    hasCardDueDate: Boolean = true,
    onTestSent: () -> Unit = {},
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val reducedMotion = rememberReducedMotion()
    val lifecycleOwner = LocalLifecycleOwner.current

    var enabled by rememberSaveable { mutableStateOf(initialSettings.enabled) }
    var hour by rememberSaveable { mutableIntStateOf(initialSettings.hour) }
    var minute by rememberSaveable { mutableIntStateOf(initialSettings.minute) }
    var typeName by rememberSaveable { mutableStateOf(initialSettings.type.name) }
    var frequencyName by rememberSaveable { mutableStateOf(initialSettings.frequency.name) }
    var weeklyDayName by rememberSaveable { mutableStateOf(initialSettings.weeklyDay.name) }
    var alertStyleName by rememberSaveable { mutableStateOf(initialSettings.alertStyle.name) }
    var skipIfLoggedToday by rememberSaveable { mutableStateOf(initialSettings.skipIfLoggedToday) }
    var expenseCheckIn by rememberSaveable { mutableStateOf(initialSettings.expenseCheckIn) }
    var budgetAlerts by rememberSaveable { mutableStateOf(initialSettings.budgetAlerts) }
    var subscriptionAlerts by rememberSaveable { mutableStateOf(initialSettings.subscriptionAlerts) }
    var cardBillAlerts by rememberSaveable { mutableStateOf(initialSettings.cardBillAlerts) }
    var cardDueAlerts by rememberSaveable { mutableStateOf(initialSettings.cardDueAlerts) }
    var cardBillDaysBefore by rememberSaveable {
        mutableIntStateOf(initialSettings.cardBillDaysBefore.coerceIn(1, 14))
    }
    var cardDueDaysBefore by rememberSaveable {
        mutableIntStateOf(initialSettings.cardDueDaysBefore.coerceIn(1, 14))
    }
    var subscriptionDaysBefore by rememberSaveable {
        mutableIntStateOf(initialSettings.subscriptionDaysBefore.coerceIn(1, 14))
    }
    var remindersJson by rememberSaveable { mutableStateOf(initialSettings.transactionReminders.toReminderJson().toString()) }
    var editingReminder by rememberSaveable { mutableStateOf<String?>(null) }
    val transactionReminders = remember(remindersJson) { readTransactionReminders(JSONArray(remindersJson)) }

    var permissionGranted by remember {
        mutableStateOf(if (isPreview) true else hasNotificationPermission(context))
    }
    var activePicker by rememberSaveable { mutableStateOf<ReminderPicker?>(null) }
    var statusMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPurpose by rememberSaveable { mutableStateOf<PendingPermissionPurpose?>(null) }

    val draft = remember(
        enabled,
        hour,
        minute,
        typeName,
        frequencyName,
        weeklyDayName,
        alertStyleName,
        skipIfLoggedToday,
        expenseCheckIn,
        budgetAlerts,
        subscriptionAlerts,
        cardBillAlerts,
        cardDueAlerts,
        cardBillDaysBefore,
        cardDueDaysBefore,
        subscriptionDaysBefore,
        transactionReminders,
    ) {
        ReminderSettings(
            enabled = enabled,
            hour = hour,
            minute = minute,
            type = ReminderType.valueOf(typeName),
            frequency = ReminderFrequency.valueOf(frequencyName),
            weeklyDay = DayOfWeek.valueOf(weeklyDayName),
            alertStyle = ReminderAlertStyle.valueOf(alertStyleName),
            skipIfLoggedToday = skipIfLoggedToday,
            expenseCheckIn = expenseCheckIn,
            budgetAlerts = budgetAlerts,
            subscriptionAlerts = subscriptionAlerts,
            cardBillAlerts = cardBillAlerts,
            cardDueAlerts = cardDueAlerts,
            cardBillDaysBefore = cardBillDaysBefore,
            cardDueDaysBefore = cardDueDaysBefore,
            subscriptionDaysBefore = subscriptionDaysBefore,
            transactionReminders = transactionReminders,
        ).normalized()
    }

    var observedTime by remember { mutableStateOf(ZonedDateTime.now()) }
    val nextTrigger = remember(draft, observedTime) { draft.nextAlarmAt(observedTime) }

    if (!isPreview) {
        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    permissionGranted = hasNotificationPermission(context)
                    observedTime = ZonedDateTime.now()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
    }

    fun openAndroidNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        runCatching { context.startActivity(intent) }.onFailure {
            statusMessage = "Couldn’t open Android notification settings."
        }
    }

    fun applyAndSave(target: ReminderSettings) {
        ReminderPreferences.save(context, target)
        val applied = if (target.enabled) {
            ensureReminderChannels(context) &&
                scheduleReminder(context, target) != ReminderScheduleResult.Failed
        } else {
            cancelReminder(context)
        }
        onSettingsSaved(target)
        if (applied) onBack() else {
            statusMessage = "Settings saved. Android couldn’t update reminders. Reopen SpendSense to retry."
        }
    }

    fun sendTestNotification(target: ReminderSettings) {
        if (showReminderNotification(context, target, isTest = true)) {
            onTestSent()
        } else {
            statusMessage = "Allow notifications in Android Settings so SpendSense Pro can show reminders."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = hasNotificationPermission(context) || granted
        val purpose = pendingPurpose
        pendingPurpose = null
        if (permissionGranted) {
            when (purpose) {
                PendingPermissionPurpose.Save -> applyAndSave(draft)
                PendingPermissionPurpose.Test -> sendTestNotification(draft)
                null -> Unit
            }
        } else {
            statusMessage = "Notification permission is off. Enable it in Android Settings to receive reminders."
        }
    }

    fun requestNotificationPermission(purpose: PendingPermissionPurpose?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingPurpose = purpose
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openAndroidNotificationSettings()
        }
    }

    val hasChanges = draft != initialSettings.normalized()
    val requestBack = rememberDraftDismiss(dirty = hasChanges, onDismiss = onBack)
    BackHandler {
        when {
            editingReminder != null -> editingReminder = null
            activePicker != null -> activePicker = null
            statusMessage != null -> statusMessage = null
            else -> requestBack()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DashboardCanvas),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 18.dp,
                        end = 24.dp,
                        top = 10.dp,
                        bottom = 8.dp,
                    )
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TransactionIconButton(HomeGlyph.Back, "Back", requestBack)
                Text(
                    "Notifications.",
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = dashboardType(26, medium = true),
                )
                AnimatedVisibility(
                    visible = hasChanges,
                    enter = if (reducedMotion) EnterTransition.None else fadeIn(spring(dampingRatio = 1f, stiffness = 460f)),
                    exit = if (reducedMotion) ExitTransition.None else fadeOut(spring(dampingRatio = 1f, stiffness = 560f)),
                ) {
                    TextButton(
                        onClick = {
                            enabled = initialSettings.enabled
                            hour = initialSettings.hour
                            minute = initialSettings.minute
                            typeName = initialSettings.type.name
                            frequencyName = initialSettings.frequency.name
                            weeklyDayName = initialSettings.weeklyDay.name
                            alertStyleName = initialSettings.alertStyle.name
                            skipIfLoggedToday = initialSettings.skipIfLoggedToday
                            expenseCheckIn = initialSettings.expenseCheckIn
                            budgetAlerts = initialSettings.budgetAlerts
                            subscriptionAlerts = initialSettings.subscriptionAlerts
                            cardBillAlerts = initialSettings.cardBillAlerts
                            cardDueAlerts = initialSettings.cardDueAlerts
                            cardBillDaysBefore = initialSettings.cardBillDaysBefore.coerceIn(1, 14)
                            cardDueDaysBefore = initialSettings.cardDueDaysBefore.coerceIn(1, 14)
                            subscriptionDaysBefore = initialSettings.subscriptionDaysBefore.coerceIn(1, 14)
                            remindersJson = initialSettings.transactionReminders.toReminderJson().toString()
                        },
                    ) {
                        Text("Reset", style = dashboardType(13, medium = true))
                    }
                }
            }

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 20.dp),
            ) {
                AnimatedVisibility(
                    visible = !permissionGranted,
                    enter = if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        fadeIn(spring(dampingRatio = 1f, stiffness = 460f)) +
                            expandVertically(spring(dampingRatio = NavTransitionSpringDamping, stiffness = NavTransitionSpringStiffness))
                    },
                    exit = if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        fadeOut(spring(dampingRatio = 1f, stiffness = 560f)) +
                            shrinkVertically(spring(dampingRatio = NavTransitionSpringDamping, stiffness = NavTransitionSpringStiffness))
                    },
                ) {
                    Column {
                        NotificationPermissionBanner(
                            onAllow = { requestNotificationPermission(null) },
                            onOpenSettings = ::openAndroidNotificationSettings,
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                }

                ReminderMasterCard(
                    enabled = draft.enabled,
                    statusLine = when {
                        !draft.enabled -> "Off"
                        !permissionGranted -> "Permission required"
                        nextTrigger != null -> "Next: ${formatNextTrigger(nextTrigger)}"
                        else -> "No alert types turned on"
                    },
                    onToggle = { enabled = !enabled },
                )

                Spacer(Modifier.height(22.dp))

                val sectionAlpha by animateFloatAsState(
                    targetValue = if (draft.enabled) 1f else 0.52f,
                    animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 1f, stiffness = 420f),
                    label = "NotificationSectionAlpha",
                )
                val linkedEnter = if (reducedMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(spring(dampingRatio = 1f, stiffness = 460f)) +
                        expandVertically(
                            spring(
                                dampingRatio = NavTransitionSpringDamping,
                                stiffness = NavTransitionSpringStiffness,
                            ),
                        )
                }
                val linkedExit = if (reducedMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(spring(dampingRatio = 1f, stiffness = 560f)) +
                        shrinkVertically(
                            spring(
                                dampingRatio = NavTransitionSpringDamping,
                                stiffness = NavTransitionSpringStiffness,
                            ),
                        )
                }

                Column(Modifier.alpha(sectionAlpha)) {
                    NotificationSectionHeader("Alert types")
                    NotificationSettingsGroupCard {
                        NotificationSkipLoggedRow(
                            checked = expenseCheckIn,
                            onToggle = { expenseCheckIn = !expenseCheckIn },
                            title = "Expense check-in",
                            description = formatCheckInDescription(draft),
                        )
                        AnimatedVisibility(
                            visible = expenseCheckIn,
                            enter = linkedEnter,
                            exit = linkedExit,
                        ) {
                            LinkedNotificationGroup {
                                NotificationValueRow(
                                    label = "Repeat",
                                    value = draft.cadenceSummary(),
                                    onClick = { activePicker = ReminderPicker.Repeat },
                                    compact = true,
                                )
                                HorizontalDivider(
                                    color = DashboardBorder,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                )
                                NotificationValueRow(
                                    label = "Message",
                                    value = draft.type.label,
                                    onClick = { activePicker = ReminderPicker.Message },
                                    compact = true,
                                )
                                HorizontalDivider(
                                    color = DashboardBorder,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                )
                                NotificationSkipLoggedRow(
                                    checked = skipIfLoggedToday,
                                    onToggle = { skipIfLoggedToday = !skipIfLoggedToday },
                                    compact = true,
                                )
                            }
                        }
                        HorizontalDivider(
                            color = DashboardBorder,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                        NotificationSkipLoggedRow(
                            checked = budgetAlerts,
                            onToggle = { budgetAlerts = !budgetAlerts },
                            title = "Budget limits",
                            description = "Check daily for budgets that have reached their limits",
                        )
                        HorizontalDivider(
                            color = DashboardBorder,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                        NotificationSkipLoggedRow(
                            checked = subscriptionAlerts,
                            onToggle = { subscriptionAlerts = !subscriptionAlerts },
                            title = "Upcoming subscriptions",
                            description = "Remind me ${formatDaysBeforeLabel(subscriptionDaysBefore)} a scheduled payment",
                        )
                        AnimatedVisibility(
                            visible = subscriptionAlerts,
                            enter = linkedEnter,
                            exit = linkedExit,
                        ) {
                            LinkedNotificationGroup {
                                NotificationValueRow(
                                    label = "Subscription timing",
                                    value = formatDaysBeforeLabel(subscriptionDaysBefore),
                                    onClick = { activePicker = ReminderPicker.SubscriptionLeadTime },
                                    compact = true,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    NotificationSectionHeader("Card billing")
                    NotificationSettingsGroupCard {
                        NotificationSkipLoggedRow(
                            checked = cardBillAlerts,
                            onToggle = { cardBillAlerts = !cardBillAlerts },
                            title = "Bill date reminder",
                            description = "Notify ${formatDaysBeforeLabel(cardBillDaysBefore)} a card’s bill date",
                        )
                        AnimatedVisibility(
                            visible = cardBillAlerts,
                            enter = linkedEnter,
                            exit = linkedExit,
                        ) {
                            LinkedNotificationGroup {
                                NotificationValueRow(
                                    label = "Bill reminder",
                                    value = formatDaysBeforeLabel(cardBillDaysBefore),
                                    onClick = { activePicker = ReminderPicker.CardBillLeadTime },
                                    compact = true,
                                )
                            }
                        }
                        HorizontalDivider(
                            color = DashboardBorder,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                        NotificationSkipLoggedRow(
                            checked = cardDueAlerts,
                            onToggle = { cardDueAlerts = !cardDueAlerts },
                            title = "Due date reminder",
                            description = "Notify ${formatDaysBeforeLabel(cardDueDaysBefore)} a card’s due date",
                        )
                        AnimatedVisibility(
                            visible = cardDueAlerts,
                            enter = linkedEnter,
                            exit = linkedExit,
                        ) {
                            LinkedNotificationGroup {
                                NotificationValueRow(
                                    label = "Due reminder",
                                    value = formatDaysBeforeLabel(cardDueDaysBefore),
                                    onClick = { activePicker = ReminderPicker.CardDueLeadTime },
                                    compact = true,
                                )
                            }
                        }
                    }
                    val missingConfiguredDates = (cardBillAlerts && !hasCardBillDate) ||
                        (cardDueAlerts && !hasCardDueDate)
                    if (missingConfiguredDates) {
                        Text(
                            "Set Bill day or Due day in a Card wallet to receive alerts.",
                            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp),
                            style = dashboardType(12, color = DashboardMuted),
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    NotificationSectionHeader("Recurring transactions")
                    NotificationSettingsGroupCard {
                        transactionReminders.forEachIndexed { index, reminder ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = DashboardBorder,
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                            }
                            NotificationValueRow(
                                label = reminder.label,
                                value = if (reminder.enabled) reminder.cadence.label else "Off",
                                onClick = { editingReminder = reminder.id },
                            )
                        }
                        if (transactionReminders.isNotEmpty()) {
                            HorizontalDivider(
                                color = DashboardBorder,
                                modifier = Modifier.padding(horizontal = 18.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val canAddReminder = transactionReminders.size < MaxTransactionReminders
                            val actionColor = if (canAddReminder) DashboardInk else DashboardMuted
                            TextButton(
                                enabled = canAddReminder,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = { editingReminder = "new" },
                            ) {
                                Box(
                                    Modifier.size(22.dp).background(DashboardSurface, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    HomeIcon(HomeGlyph.Add, actionColor, Modifier.size(13.dp))
                                }
                                Text(
                                    "Add recurring reminder",
                                    modifier = Modifier.padding(start = 8.dp),
                                    style = dashboardType(13, medium = true, color = actionColor),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    NotificationSectionHeader(
                        title = "Delivery",
                        subtitle = "Applies to all enabled notifications",
                    )
                    NotificationSettingsGroupCard {
                        NotificationValueRow(
                            label = "Notification time",
                            value = draft.formattedTime(),
                            onClick = { activePicker = ReminderPicker.Time },
                        )
                        HorizontalDivider(
                            color = DashboardBorder,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                        NotificationValueRow(
                            label = "Alert style",
                            value = draft.alertStyle.label,
                            onClick = { activePicker = ReminderPicker.AlertStyle },
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                NotificationSettingsGroupCard {
                    NotificationActionRow(
                        label = "Send test notification",
                        glyph = HomeGlyph.Bell,
                        onClick = {
                            if (hasNotificationPermission(context)) {
                                sendTestNotification(draft)
                            } else {
                                requestNotificationPermission(PendingPermissionPurpose.Test)
                            }
                        },
                    )
                    HorizontalDivider(
                        color = DashboardBorder,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                    NotificationActionRow(
                        label = "System settings",
                        onClick = ::openAndroidNotificationSettings,
                    )
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .background(DashboardCanvas)
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HorizontalDivider(color = DashboardBorder)
                Button(
                    onClick = {
                        if (draft.enabled && !hasNotificationPermission(context)) {
                            requestNotificationPermission(PendingPermissionPurpose.Save)
                        } else {
                            applyAndSave(draft)
                        }
                    },
                    enabled = hasChanges,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                        disabledContainerColor = DashboardInk.copy(alpha = 0.12f),
                        disabledContentColor = DashboardMuted,
                    ),
                ) {
                    Text(
                        when {
                            !draft.enabled && initialSettings.enabled -> "Turn off reminders"
                            else -> "Save"
                        },
                        style = dashboardType(15, medium = true, color = Color.Unspecified),
                    )
                }
            }
        }
    }

    SpendSenseDialogHost(
        targetState = activePicker,
        onDismissRequest = { activePicker = null },
    ) { picker ->
        when (picker) {
            ReminderPicker.Time -> ReminderTimeDialog(
                initialHour = hour,
                initialMinute = minute,
                onDismiss = { activePicker = null },
                onConfirm = { newHour, newMinute ->
                    hour = newHour
                    minute = newMinute
                    activePicker = null
                },
            )
            ReminderPicker.Repeat -> ReminderRepeatDialog(
                selectedFrequency = draft.frequency,
                selectedDay = draft.weeklyDay,
                onDismiss = { activePicker = null },
                onConfirm = { frequency, day ->
                    frequencyName = frequency.name
                    weeklyDayName = day.name
                    activePicker = null
                },
            )
            ReminderPicker.SubscriptionLeadTime -> ReminderLeadTimeDialog(
                title = "Subscription timing",
                subtitle = "Choose how many days before billing",
                initialDays = subscriptionDaysBefore,
                onDismiss = { activePicker = null },
                onConfirm = { chosenDays ->
                    subscriptionDaysBefore = chosenDays.coerceIn(1, 14)
                    activePicker = null
                },
            )
            ReminderPicker.CardBillLeadTime -> ReminderLeadTimeDialog(
                title = "Bill reminder",
                subtitle = "Choose how many days before bill date",
                initialDays = cardBillDaysBefore,
                onDismiss = { activePicker = null },
                onConfirm = { chosenDays ->
                    cardBillDaysBefore = chosenDays.coerceIn(1, 14)
                    activePicker = null
                },
            )
            ReminderPicker.CardDueLeadTime -> ReminderLeadTimeDialog(
                title = "Due reminder",
                subtitle = "Choose how many days before due date",
                initialDays = cardDueDaysBefore,
                onDismiss = { activePicker = null },
                onConfirm = { chosenDays ->
                    cardDueDaysBefore = chosenDays.coerceIn(1, 14)
                    activePicker = null
                },
            )
            ReminderPicker.Message -> ReminderMessageDialog(
                selected = draft.type,
                onDismiss = { activePicker = null },
                onSelect = { chosen ->
                    typeName = chosen.name
                    activePicker = null
                },
            )
            ReminderPicker.AlertStyle -> ReminderAlertStyleDialog(
                selected = draft.alertStyle,
                onDismiss = { activePicker = null },
                onSelect = { chosen ->
                    alertStyleName = chosen.name
                    activePicker = null
                },
            )
        }
    }

    SpendSenseDialogHost(targetState = editingReminder, onDismissRequest = { editingReminder = null }) { id ->
        androidx.compose.runtime.key(id) {
            val existing = transactionReminders.firstOrNull { it.id == id }
            TransactionReminderEditor(
                existing = existing,
                onDismiss = { editingReminder = null },
                onSave = { reminder ->
                    val updated = if (existing == null) transactionReminders + reminder
                    else transactionReminders.map { if (it.id == id) reminder else it }
                    remindersJson = updated.toReminderJson().toString()
                    editingReminder = null
                },
                onRemove = {
                    remindersJson = transactionReminders.filterNot { it.id == id }.toReminderJson().toString()
                    editingReminder = null
                },
            )
        }
    }

    SpendSenseDialogHost(
        targetState = statusMessage,
        onDismissRequest = { statusMessage = null },
    ) { message ->
        StatusMessageDialog(
            message = message,
            onDismiss = { statusMessage = null },
        )
    }
}

@Composable
private fun NotificationPermissionBanner(
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DashboardCard)
            .background(DashboardDanger.copy(alpha = 0.10f))
            .border(1.dp, DashboardDanger.copy(alpha = 0.30f), DashboardCard)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Notifications blocked",
                style = dashboardType(14, medium = true, color = DashboardDanger),
            )
            Text(
                "Allow notifications to receive scheduled reminders.",
                style = dashboardType(12, color = DashboardMuted),
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(DashboardInk)
                .clickable(role = Role.Button) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        onAllow()
                    } else {
                        onOpenSettings()
                    }
                }
                .padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text("Allow", style = dashboardType(12, medium = true, color = DashboardCanvas))
        }
    }
}

@Composable
private fun ReminderMasterCard(
    enabled: Boolean,
    statusLine: String,
    onToggle: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (enabled) DashboardSurface else DashboardInk.copy(alpha = 0.03f),
        label = "ReminderMasterContainer",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DashboardCard)
            .background(containerColor)
            .border(1.dp, if (enabled) DashboardInk.copy(alpha = 0.22f) else DashboardBorder, DashboardCard)
            .clickable(role = Role.Switch, onClick = onToggle)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Enable notifications", style = dashboardType(17, medium = true))
            Text(statusLine, style = dashboardType(13, color = DashboardMuted))
        }
        SpendSenseSwitch(checked = enabled, labelPrefix = "ReminderSwitch")
    }
}

@Composable
private fun NotificationSectionHeader(
    title: String,
    subtitle: String? = null,
) {
    Column(
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            style = dashboardType(14, color = DashboardMuted),
        )
        if (subtitle != null) {
            Text(subtitle, style = dashboardType(12, color = DashboardMuted))
        }
    }
}

@Composable
private fun NotificationSettingsGroupCard(
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DashboardCard)
            .background(DashboardInk.copy(alpha = 0.03f))
            .border(1.dp, DashboardBorder, DashboardCard),
        content = content,
    )
}

@Composable
private fun LinkedNotificationGroup(
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(start = 20.dp, end = 18.dp, top = 2.dp, bottom = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(DashboardInk.copy(alpha = 0.16f)),
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(DashboardSurface),
            content = content,
        )
    }
}

@Composable
internal fun NotificationValueRow(
    label: String,
    value: String,
    onClick: () -> Unit,
    compact: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 48.dp else 58.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                horizontal = if (compact) 14.dp else 18.dp,
                vertical = if (compact) 11.dp else 14.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f), style = dashboardType(if (compact) 15 else 16))
        Text(
            value,
            style = dashboardType(if (compact) 14 else 15, color = DashboardMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(if (compact) 15.dp else 16.dp))
    }
}

@Composable
private fun NotificationSkipLoggedRow(
    checked: Boolean,
    onToggle: () -> Unit,
    title: String = "Skip if logged today",
    description: String = "Stay quiet on days you’ve added an entry",
    compact: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 54.dp else 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = { onToggle() })
            .padding(
                horizontal = if (compact) 14.dp else 18.dp,
                vertical = if (compact) 12.dp else 14.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = dashboardType(if (compact) 15 else 16))
            Text(
                description,
                style = dashboardType(12, color = DashboardMuted),
            )
        }
        SpendSenseSwitch(checked = checked, labelPrefix = "ReminderSwitch")
    }
}

@Composable
private fun NotificationActionRow(
    label: String,
    onClick: () -> Unit,
    glyph: HomeGlyph? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (glyph != null) {
            HomeIcon(glyph, DashboardInk, Modifier.size(18.dp))
        }
        Text(label, modifier = Modifier.weight(1f), style = dashboardType(16))
        HomeIcon(HomeGlyph.Chevron, DashboardInk, Modifier.size(16.dp))
    }
}

@Composable
private fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        ReminderTimeDialogContent(
            initialHour = initialHour,
            initialMinute = initialMinute,
            onDismiss = onDismiss,
            onConfirm = onConfirm,
        )
    }
}

@Composable
private fun ReminderTimeDialogContent(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val safeHour = initialHour.coerceIn(0, 23)
    val safeMinute = initialMinute.coerceIn(0, 59)
    var isPm by rememberSaveable(safeHour) { mutableStateOf(safeHour >= 12) }
    var hour12 by rememberSaveable(safeHour) {
        mutableIntStateOf(
            when (val mod = safeHour % 12) {
                0 -> 12
                else -> mod
            },
        )
    }
    var minute by rememberSaveable(safeMinute) { mutableIntStateOf(safeMinute) }

    val resolvedHour24 = when {
        !isPm && hour12 == 12 -> 0
        isPm && hour12 == 12 -> 12
        isPm -> hour12 + 12
        else -> hour12
    }
    val formattedPreview = remember(resolvedHour24, minute) {
        LocalTime.of(resolvedHour24, minute)
            .format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    }
    val hourRows = remember { (1..12).chunked(6) }
    val minutePresetRows = remember { (0..55 step 5).toList().chunked(6) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .widthIn(max = 400.dp),
        shape = RoundedCornerShape(26.dp),
        color = DashboardCanvas,
        border = BorderStroke(1.dp, DashboardBorder),
        shadowElevation = 16.dp,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(DashboardSurface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(HomeGlyph.Bell, DashboardInk, Modifier.size(20.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Reminder time",
                        modifier = Modifier.semantics { heading() },
                        style = dashboardType(22, medium = true),
                    )
                    Text(
                        "Choose hour, minute, and AM / PM",
                        style = dashboardType(13, color = DashboardMuted),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formattedPreview, style = dashboardType(26, medium = true))
                Row(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(false to "AM", true to "PM").forEach { (pmValue, label) ->
                        val selected = isPm == pmValue
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) DashboardInk else DashboardSurface)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { isPm = pmValue },
                                )
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = dashboardType(
                                    12,
                                    medium = true,
                                    color = if (selected) DashboardCanvas else DashboardInk,
                                ),
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hour", style = dashboardType(12, medium = true, color = DashboardMuted))
                hourRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { h ->
                            val selected = hour12 == h
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) DashboardInk else DashboardInk.copy(alpha = 0.04f))
                                    .border(1.dp, if (selected) DashboardInk else DashboardBorder, CircleShape)
                                    .clickable(role = Role.RadioButton) { hour12 = h }
                                    .semantics { contentDescription = "Hour $h" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    h.toString(),
                                    style = dashboardType(
                                        14,
                                        medium = true,
                                        color = if (selected) DashboardCanvas else DashboardInk,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Minute", style = dashboardType(12, medium = true, color = DashboardMuted))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(DashboardInk.copy(alpha = 0.06f))
                                .border(1.dp, DashboardBorder, CircleShape)
                                .clickable(role = Role.Button) {
                                    minute = (minute + 59) % 60
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("−1m", style = dashboardType(11, medium = true))
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(DashboardInk.copy(alpha = 0.06f))
                                .border(1.dp, DashboardBorder, CircleShape)
                                .clickable(role = Role.Button) {
                                    minute = (minute + 1) % 60
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("+1m", style = dashboardType(11, medium = true))
                        }
                    }
                }
                minutePresetRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { m ->
                            val selected = minute == m
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) DashboardInk else DashboardInk.copy(alpha = 0.04f))
                                    .border(1.dp, if (selected) DashboardInk else DashboardBorder, CircleShape)
                                    .clickable(role = Role.RadioButton) { minute = m }
                                    .semantics { contentDescription = "Minute $m" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    m.toString().padStart(2, '0'),
                                    style = dashboardType(
                                        13,
                                        medium = true,
                                        color = if (selected) DashboardCanvas else DashboardInk,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(CircleShape)
                        .background(DashboardInk.copy(alpha = 0.06f))
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Cancel", style = dashboardType(14, medium = true))
                }
                Button(
                    onClick = { onConfirm(resolvedHour24, minute) },
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DashboardInk,
                        contentColor = DashboardCanvas,
                    ),
                ) {
                    Text("Set time", style = dashboardType(14, medium = true, color = Color.Unspecified))
                }
            }
        }
    }
}

@Composable
private fun ReminderRepeatDialog(
    selectedFrequency: ReminderFrequency,
    selectedDay: DayOfWeek,
    onDismiss: () -> Unit,
    onConfirm: (ReminderFrequency, DayOfWeek) -> Unit,
) {
    var draftFrequency by rememberSaveable(selectedFrequency) { mutableStateOf(selectedFrequency) }
    var draftDay by rememberSaveable(selectedDay) { mutableStateOf(selectedDay) }

    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Calendar, DashboardInk, Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Repeat",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(22, medium = true),
                        )
                        Text(
                            "Choose how often to remind",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReminderFrequency.entries.forEach { option ->
                        SelectableOptionCard(
                            title = option.label,
                            subtitle = option.subtitle,
                            selected = draftFrequency == option,
                            labelPrefix = "ReminderOpt",
                            onClick = { draftFrequency = option },
                        )
                    }
                }

                val reducedMotion = rememberReducedMotion()
                AnimatedVisibility(
                    visible = draftFrequency == ReminderFrequency.Weekly,
                    enter = if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        fadeIn(spring(dampingRatio = 1f, stiffness = 460f)) +
                            expandVertically(spring(dampingRatio = NavTransitionSpringDamping, stiffness = NavTransitionSpringStiffness))
                    },
                    exit = if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        fadeOut(spring(dampingRatio = 1f, stiffness = 560f)) +
                            shrinkVertically(spring(dampingRatio = NavTransitionSpringDamping, stiffness = NavTransitionSpringStiffness))
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Day of week", style = dashboardType(12, medium = true, color = DashboardMuted))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            DayOfWeek.entries.forEach { day ->
                                val selected = draftDay == day
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) DashboardInk else DashboardCanvas)
                                        .border(
                                            1.dp,
                                            if (selected) DashboardInk else DashboardBorder,
                                            CircleShape,
                                        )
                                        .clickable(role = Role.RadioButton) { draftDay = day }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        day.getDisplayName(TextStyle.SHORT, LocalConfiguration.current.locales[0]),
                                        style = dashboardType(
                                            13,
                                            medium = selected,
                                            color = if (selected) DashboardCanvas else DashboardInk,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(CircleShape)
                            .background(DashboardInk.copy(alpha = 0.06f))
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Cancel", style = dashboardType(14, medium = true))
                    }
                    Button(
                        onClick = { onConfirm(draftFrequency, draftDay) },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DashboardInk,
                            contentColor = DashboardCanvas,
                        ),
                    ) {
                        Text("Done", style = dashboardType(14, medium = true, color = Color.Unspecified))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderMessageDialog(
    selected: ReminderType,
    onDismiss: () -> Unit,
    onSelect: (ReminderType) -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Bell, DashboardInk, Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Message",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(22, medium = true),
                        )
                        Text(
                            "Choose your reminder style",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ReminderType.entries.forEach { option ->
                        SelectableOptionCard(
                            title = option.label,
                            subtitle = option.subtitle,
                            selected = selected == option,
                            labelPrefix = "ReminderOpt",
                            onClick = { onSelect(option) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderAlertStyleDialog(
    selected: ReminderAlertStyle,
    onDismiss: () -> Unit,
    onSelect: (ReminderAlertStyle) -> Unit,
) {
    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Bell, DashboardInk, Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Alert style",
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(22, medium = true),
                        )
                        Text(
                            "Control sound and banners",
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ReminderAlertStyle.entries.forEach { style ->
                        SelectableOptionCard(
                            title = style.label,
                            subtitle = style.subtitle,
                            selected = selected == style,
                            labelPrefix = "ReminderOpt",
                            onClick = { onSelect(style) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderLeadTimeDialog(
    title: String,
    subtitle: String,
    initialDays: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var draftDays by rememberSaveable(initialDays) { mutableIntStateOf(initialDays.coerceIn(1, 14)) }
    val presetDays = remember { listOf(1, 2, 3, 5, 7, 14) }

    SpendSenseDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp),
            shape = RoundedCornerShape(26.dp),
            color = DashboardCanvas,
            border = BorderStroke(1.dp, DashboardBorder),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .background(DashboardSurface, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        HomeIcon(HomeGlyph.Calendar, DashboardInk, Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            title,
                            modifier = Modifier.semantics { heading() },
                            style = dashboardType(22, medium = true),
                        )
                        Text(
                            subtitle,
                            style = dashboardType(13, color = DashboardMuted),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        formatDaysBeforeLabel(draftDays),
                        style = dashboardType(24, medium = true),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val canDecrease = draftDays > 1
                        val canIncrease = draftDays < 14
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(CircleShape)
                                .background(DashboardInk.copy(alpha = if (canDecrease) 0.06f else 0.03f))
                                .border(1.dp, DashboardBorder, CircleShape)
                                .clickable(enabled = canDecrease, role = Role.Button) { draftDays = (draftDays - 1).coerceAtLeast(1) }
                                .semantics { contentDescription = "Decrease days before" }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "−1d",
                                style = dashboardType(12, medium = true, color = if (canDecrease) DashboardInk else DashboardMuted),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(CircleShape)
                                .background(DashboardInk.copy(alpha = if (canIncrease) 0.06f else 0.03f))
                                .border(1.dp, DashboardBorder, CircleShape)
                                .clickable(enabled = canIncrease, role = Role.Button) { draftDays = (draftDays + 1).coerceAtMost(14) }
                                .semantics { contentDescription = "Increase days before" }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "+1d",
                                style = dashboardType(12, medium = true, color = if (canIncrease) DashboardInk else DashboardMuted),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quick options", style = dashboardType(12, medium = true, color = DashboardMuted))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presetDays.forEach { days ->
                            val selected = draftDays == days
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) DashboardInk else DashboardCanvas)
                                    .border(1.dp, if (selected) DashboardInk else DashboardBorder, CircleShape)
                                    .selectable(selected = selected, role = Role.RadioButton) { draftDays = days }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (days == 1) "1 day" else "$days days",
                                    style = dashboardType(
                                        13,
                                        medium = selected,
                                        color = if (selected) DashboardCanvas else DashboardInk,
                                    ),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(CircleShape)
                            .background(DashboardInk.copy(alpha = 0.06f))
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Cancel", style = dashboardType(14, medium = true))
                    }
                    Button(
                        onClick = { onConfirm(draftDays) },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DashboardInk,
                            contentColor = DashboardCanvas,
                        ),
                    ) {
                        Text("Done", style = dashboardType(14, medium = true, color = Color.Unspecified))
                    }
                }
            }
        }
    }
}

private fun formatCheckInDescription(settings: ReminderSettings): String = when (settings.frequency) {
    ReminderFrequency.Daily -> "Remind me every day to log spending"
    ReminderFrequency.Weekdays -> "Remind me on weekdays to log spending"
    ReminderFrequency.Weekends -> "Remind me on weekends to log spending"
    ReminderFrequency.Weekly -> {
        val dayName = settings.weeklyDay.getDisplayName(TextStyle.FULL, Locale.getDefault())
        "Remind me every $dayName to log spending"
    }
}

private fun formatDaysBeforeLabel(days: Int): String {
    val safe = days.coerceIn(1, 14)
    return if (safe == 1) "1 day before" else "$safe days before"
}

private fun formatNextTrigger(trigger: ZonedDateTime): String {
    val today = LocalDate.now(trigger.zone)
    val dayLabel = when (trigger.toLocalDate()) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> trigger.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
    }
    val timeLabel = trigger.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
    return "$dayLabel at $timeLabel"
}

@Preview(name = "Notifications light", showBackground = true, widthDp = 393, heightDp = 820)
@Composable
private fun NotificationSettingsPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Scaffold(containerColor = DashboardCanvas, contentColor = DashboardInk) { insets ->
            NotificationSettingsScreen(
                initialSettings = ReminderSettings(
                    enabled = true,
                    hour = 20,
                    minute = 30,
                    type = ReminderType.ExpenseCheckIn,
                    frequency = ReminderFrequency.Daily,
                ),
                onSettingsSaved = {},
                onBack = {},
                modifier = Modifier.padding(insets),
            )
        }
    }
}

@Preview(name = "Notifications dark", showBackground = true, widthDp = 393, heightDp = 820)
@Composable
private fun NotificationSettingsPreviewDark() {
    SpendsenseTheme(darkTheme = true, dynamicColor = false) {
        CompositionLocalProvider(LocalDashboardDark provides true) {
            Scaffold(containerColor = DashboardCanvas, contentColor = DashboardInk) { insets ->
                NotificationSettingsScreen(
                    initialSettings = ReminderSettings(
                        enabled = true,
                        hour = 21,
                        minute = 0,
                        type = ReminderType.DailyWrapUp,
                        frequency = ReminderFrequency.Weekly,
                        weeklyDay = DayOfWeek.SUNDAY,
                        alertStyle = ReminderAlertStyle.Silent,
                        subscriptionAlerts = true,
                        subscriptionDaysBefore = 3,
                        cardBillAlerts = true,
                        cardDueAlerts = true,
                        cardBillDaysBefore = 1,
                        cardDueDaysBefore = 4,
                    ),
                    onSettingsSaved = {},
                    onBack = {},
                    modifier = Modifier.padding(insets),
                )
            }
        }
    }
}

@Preview(name = "Reminder time dialog light", showBackground = true, backgroundColor = 0xFFF3F2F0)
@Composable
private fun ReminderTimeDialogPreviewLight() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        Box(Modifier.padding(vertical = 24.dp)) {
            ReminderTimeDialogContent(
                initialHour = 20,
                initialMinute = 30,
                onDismiss = {},
                onConfirm = { _, _ -> },
            )
        }
    }
}
