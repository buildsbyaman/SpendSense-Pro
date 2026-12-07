package com.buildsbyaman.spendsense.ui.onboarding

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.buildsbyaman.spendsense.preferences.deleteProfileAvatar
import com.buildsbyaman.spendsense.preferences.saveProfileAvatar
import com.buildsbyaman.spendsense.preferences.saveCustomCroppedAvatar
import com.buildsbyaman.spendsense.ui.components.CropImageDialog
import com.buildsbyaman.spendsense.ui.components.TopSuccessToastHost
import com.buildsbyaman.spendsense.ui.components.TopToastMessage
import androidx.compose.ui.zIndex
import com.buildsbyaman.spendsense.ui.components.rememberProfileAvatar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.ui.components.applePushContentTransform
import com.buildsbyaman.spendsense.ui.components.rememberPressScale
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.LightInk
import com.buildsbyaman.spendsense.ui.theme.LocalDashboardTheme
import com.buildsbyaman.spendsense.ui.theme.OnboardingDisabledContainer
import com.buildsbyaman.spendsense.ui.theme.OnboardingDisabledContent
import com.buildsbyaman.spendsense.ui.theme.OnboardingFieldBorder
import com.buildsbyaman.spendsense.ui.theme.OnboardingFont
import com.buildsbyaman.spendsense.R
import com.buildsbyaman.spendsense.ui.theme.OnboardingHeadline
import com.buildsbyaman.spendsense.ui.theme.OnboardingMuted
import com.buildsbyaman.spendsense.ui.theme.OnboardingPaper
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme

private val Paper = OnboardingPaper
private val Muted = OnboardingMuted
private val DisabledContainer = OnboardingDisabledContainer
private val DisabledContent = OnboardingDisabledContent
private val FieldUnfocusedBorder = OnboardingFieldBorder
private val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val MaxProfileNameLength = 80

@Composable
internal fun OnboardingFlow(
    showPersonalization: Boolean,
    onGetStarted: () -> Unit,
    onBackFromPersonalization: () -> Unit,
    onCompletePersonalization: (String, String?) -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = rememberReducedMotion()
    val layoutDirection = LocalLayoutDirection.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draftAvatarFile by rememberSaveable { mutableStateOf<String?>(null) }
    var stagingCropUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var savingPhoto by remember { mutableStateOf(false) }
    var photoError by rememberSaveable { mutableStateOf<String?>(null) }
    var activeToast by remember { mutableStateOf<TopToastMessage?>(null) }
    var nextToastId by remember { mutableLongStateOf(1L) }
    fun showToast(message: String) {
        activeToast = TopToastMessage(id = nextToastId++, text = message)
    }
    val avatarBitmap = rememberProfileAvatar(draftAvatarFile)

    fun removeDraftPhoto() {
        val previous = draftAvatarFile
        draftAvatarFile = null
        photoError = null
        scope.launch(Dispatchers.IO) { deleteProfileAvatar(context, previous) }
        showToast("Profile photo removed")
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && !savingPhoto && showPersonalization) {
            stagingCropUri = uri
        }
    }
    var hasVisitedPersonalization by rememberSaveable { mutableStateOf(showPersonalization) }
    LaunchedEffect(showPersonalization) {
        if (showPersonalization) {
            hasVisitedPersonalization = true
        }
    }

    val handleBackFromTopBar = {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        if (!savingPhoto) onBackFromPersonalization()
    }

    Box(modifier.fillMaxSize().background(Paper)) {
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
                        var stagedPhoto: String? = null
                        try {
                            withContext(NonCancellable) { stagedPhoto = saveCustomCroppedAvatar(context, uriToCrop, scale, panX, panY) }
                            ensureActive()
                            val previous = draftAvatarFile
                            draftAvatarFile = stagedPhoto
                            stagedPhoto = null
                            withContext(NonCancellable + Dispatchers.IO) { deleteProfileAvatar(context, previous) }
                            showToast("Profile photo saved")
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            photoError = "Couldn’t crop that photo. Choose a different image."
                        } finally {
                            withContext(NonCancellable + Dispatchers.IO) { deleteProfileAvatar(context, stagedPhoto) }
                            savingPhoto = false
                        }
                    }
                }
            )
        }

        AnimatedContent(
            targetState = showPersonalization,
            modifier = Modifier.fillMaxSize().matchAppRefreshRate(),
            transitionSpec = {
                applePushContentTransform(
                    isPush = targetState,
                    layoutDirection = layoutDirection,
                    reducedMotion = reducedMotion,
                    incomingRatio = if (targetState) 0.30f else 0.14f,
                    outgoingRatio = if (targetState) 0.14f else 0.30f,
                    clip = true,
                )
            },
            label = "OnboardingStepTransition",
        ) { onPersonalization ->
            if (onPersonalization) {
                PersonalizationScreen(
                    onBack = { if (!savingPhoto) onBackFromPersonalization() },
                    onContinue = { name -> onCompletePersonalization(name, draftAvatarFile) },
                    showTopBar = false,
                    avatarBitmap = avatarBitmap,
                    onPickPhoto = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onRemovePhoto = if (draftAvatarFile == null) null else ::removeDraftPhoto,
                    savingPhoto = savingPhoto,
                    photoError = photoError,
                )
            } else {
                OnboardingScreen(
                    onGetStarted = onGetStarted,
                    onRestore = {
                        removeDraftPhoto()
                        onRestore()
                    },
                    animateEntrance = !hasVisitedPersonalization,
                )
            }
        }

        TopSuccessToastHost(
            toast = activeToast,
            onDismiss = { activeToast = null },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .padding(top = 8.dp)
                .zIndex(10f),
        )

        OnboardingTopBar(
            step = if (showPersonalization) 2 else 1,
            reducedMotion = reducedMotion,
            onBack = handleBackFromTopBar,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
        )
    }
}

@Composable
internal fun PersonalizationScreen(
    onBack: () -> Unit,
    onContinue: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialDraftName: String = "",
    showTopBar: Boolean = true,
    avatarBitmap: ImageBitmap? = null,
    onPickPhoto: (() -> Unit)? = null,
    onRemovePhoto: (() -> Unit)? = null,
    savingPhoto: Boolean = false,
    photoError: String? = null,
) {
    val theme = LocalDashboardTheme.current
    val reducedMotion = rememberReducedMotion()
    val haptic = LocalHapticFeedback.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var draftName by rememberSaveable { mutableStateOf(initialDraftName) }
    var submitted by remember { mutableStateOf(false) }

    val trimmedName = draftName.trim()
    val canContinue = trimmedName.isNotEmpty() && !savingPhoto
    val firstInitial = trimmedName.firstOrNull()?.uppercaseChar()?.toString()

    val handleBack = {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        onBack()
    }

    val submit = {
        if (canContinue && !submitted) {
            submitted = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            onContinue(trimmedName)
        }
    }

    BackHandler(onBack = handleBack)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Paper)
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind
                val maxDim = maxOf(w, h)
                // Atmospheric primary-tinted glow near the upper section fading seamlessly into Paper.
                drawRect(
                    brush = Brush.radialGradient(
                        0.00f to theme.lightPrimarySurface.copy(alpha = 0.56f),
                        0.36f to theme.lightHeroSoftTint.copy(alpha = 0.42f),
                        0.72f to theme.lightHeroSoftTint.copy(alpha = 0.16f),
                        1.00f to Color.Transparent,
                        center = Offset(x = w * 0.50f, y = h * 0.15f),
                        radius = maxDim * 0.66f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        0.00f to Color.White.copy(alpha = 0.42f),
                        1.00f to Color.Transparent,
                        center = Offset(x = w * 0.24f, y = h * 0.08f),
                        radius = maxDim * 0.42f,
                    ),
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showTopBar) {
                OnboardingTopBar(
                    step = 2,
                    reducedMotion = reducedMotion,
                    onBack = handleBack,
                    modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                )
            } else {
                Spacer(Modifier.height(60.dp))
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val viewport = maxHeight
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .heightIn(min = viewport)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        PersonalizationEntrance(
                            delayMillis = 60,
                            reducedMotion = reducedMotion,
                            includeScale = true,
                        ) {
                            PersonalizationAvatar(
                                firstInitial = firstInitial,
                                reducedMotion = reducedMotion,
                                bitmap = avatarBitmap,
                            )
                        }

                        if (onPickPhoto != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = onPickPhoto,
                                    enabled = !savingPhoto && !submitted,
                                ) {
                                    Text(
                                        when {
                                            savingPhoto -> "Loading photo…"
                                            onRemovePhoto != null -> "Change photo"
                                            else -> "Add photo"
                                        },
                                        color = Muted,
                                        fontFamily = OnboardingFont,
                                    )
                                }
                                if (onRemovePhoto != null) {
                                    TextButton(onClick = onRemovePhoto, enabled = !savingPhoto && !submitted) {
                                        Text("Remove photo", color = Muted, fontFamily = OnboardingFont)
                                    }
                                }
                            }
                        }
                        photoError?.let { message -> Text(message, color = Muted, fontFamily = OnboardingFont) }

                        Spacer(Modifier.height(26.dp))

                        PersonalizationEntrance(
                            delayMillis = 120,
                            reducedMotion = reducedMotion,
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        append("Let's make ")
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                                            append("it yours.")
                                        }
                                    },
                                    style = OnboardingHeadline.copy(
                                        fontSize = 32.sp,
                                        lineHeight = 40.sp,
                                        letterSpacing = (-0.8).sp,
                                        textAlign = TextAlign.Center,
                                    ),
                                    color = Color.Black,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Give your private finance space a personal touch.",
                                    style = TextStyle(
                                        color = Muted,
                                        fontFamily = OnboardingFont,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                        textAlign = TextAlign.Center,
                                    ),
                                )
                            }
                        }

                        Spacer(Modifier.height(32.dp))

                        PersonalizationEntrance(
                            delayMillis = 180,
                            reducedMotion = reducedMotion,
                        ) {
                            val focusRequester = remember { FocusRequester() }
                            LaunchedEffect(Unit) {
                                delay(150)
                                focusRequester.requestFocus()
                            }
                            PersonalizationNameField(
                                value = draftName,
                                onValueChange = { draftName = it.take(MaxProfileNameLength) },
                                enabled = !submitted,
                                onDone = submit,
                                focusRequester = focusRequester,
                            )
                        }
                    }

                    PersonalizationEntrance(
                        delayMillis = 220,
                        reducedMotion = reducedMotion,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 28.dp, bottom = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PrivacyNotice()
                            Spacer(Modifier.height(14.dp))
                            ContinueButton(
                                enabled = canContinue && !submitted,
                                reducedMotion = reducedMotion,
                                onClick = submit,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingTopBar(
    step: Int,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backInteraction = remember { MutableInteractionSource() }
    val backScale = rememberPressScale(backInteraction, pressedScale = 0.92f)
    val showBack = step > 1

    Row(
        modifier = modifier
            .padding(start = 12.dp, end = 24.dp, top = 8.dp, bottom = 4.dp)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showBack,
                enter = if (reducedMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(tween(durationMillis = 220, delayMillis = 60)) +
                        scaleIn(
                            initialScale = 0.86f,
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 400f),
                        )
                },
                exit = if (reducedMotion) {
                    ExitTransition.None
                } else {
                    fadeOut(tween(durationMillis = 150)) +
                        scaleOut(
                            targetScale = 0.86f,
                            animationSpec = tween(durationMillis = 150),
                        )
                },
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            scaleX = backScale
                            scaleY = backScale
                        }
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = backInteraction,
                            indication = ripple(bounded = true, radius = 24.dp),
                            role = Role.Button,
                            onClick = onBack,
                        )
                        .semantics { contentDescription = "Back" },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(20.dp)) {
                        val unit = size.minDimension / 24f
                        val strokeWidth = 1.85f * unit
                        drawLine(
                            color = Color.Black,
                            start = Offset(19f * unit, 12f * unit),
                            end = Offset(5.5f * unit, 12f * unit),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.Black,
                            start = Offset(11.5f * unit, 6f * unit),
                            end = Offset(5.5f * unit, 12f * unit),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.Black,
                            start = Offset(11.5f * unit, 18f * unit),
                            end = Offset(5.5f * unit, 12f * unit),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }

        OnboardingStepIndicator(
            step = step,
            reducedMotion = reducedMotion,
        )
    }
}

@Composable
private fun OnboardingStepIndicator(
    step: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val widthSpec = if (reducedMotion) snap() else spring<Dp>(dampingRatio = 0.86f, stiffness = 360f)
    val colorSpec = if (reducedMotion) snap() else tween<Color>(durationMillis = 280)

    val step1Width by animateDpAsState(
        targetValue = if (step == 1) 24.dp else 14.dp,
        animationSpec = widthSpec,
        label = "OnboardingStep1Width",
    )
    val step2Width by animateDpAsState(
        targetValue = if (step == 2) 24.dp else 14.dp,
        animationSpec = widthSpec,
        label = "OnboardingStep2Width",
    )
    val step1Color by animateColorAsState(
        targetValue = if (step == 1) Color.Black else Color.Black.copy(alpha = 0.16f),
        animationSpec = colorSpec,
        label = "OnboardingStep1Color",
    )
    val step2Color by animateColorAsState(
        targetValue = if (step == 2) Color.Black else Color.Black.copy(alpha = 0.16f),
        animationSpec = colorSpec,
        label = "OnboardingStep2Color",
    )

    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Step $step of 2"
        },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = step1Width, height = 5.dp)
                .background(step1Color, CircleShape),
        )
        Box(
            Modifier
                .size(width = step2Width, height = 5.dp)
                .background(step2Color, CircleShape),
        )
    }
}

@Composable
private fun PersonalizationAvatar(
    firstInitial: String?,
    reducedMotion: Boolean,
    bitmap: ImageBitmap? = null,
) {
    val theme = LocalDashboardTheme.current
    val containerColor by animateColorAsState(
        targetValue = if (firstInitial != null) theme.lightPrimarySurface else theme.lightHeroSoftTint,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 260),
        label = "AvatarFill",
    )

    Box(
        modifier = Modifier
            .size(92.dp)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = "Selected profile photo", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            return@Box
        }
        AnimatedContent(
            targetState = firstInitial,
            transitionSpec = {
                if (reducedMotion) {
                    (EnterTransition.None togetherWith ExitTransition.None)
                        .using(SizeTransform(clip = false))
                } else {
                    val enter = fadeIn(tween(durationMillis = 200)) +
                        scaleIn(
                            initialScale = 0.72f,
                            animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                        )
                    val exit = fadeOut(tween(durationMillis = 130)) +
                        scaleOut(
                            targetScale = 0.72f,
                            animationSpec = tween(durationMillis = 130),
                        )
                    (enter togetherWith exit).using(SizeTransform(clip = false))
                }
            },
            label = "AvatarContent",
        ) { initial ->
            if (initial == null) {
                Canvas(Modifier.size(34.dp)) {
                    val unit = size.minDimension / 24f
                    val stroke = Stroke(
                        width = 1.6f * unit,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )
                    drawCircle(
                        color = Color.Black,
                        radius = 3.5f * unit,
                        center = Offset(12f * unit, 8f * unit),
                        style = stroke,
                    )
                    drawArc(
                        color = Color.Black,
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(5f * unit, 14f * unit),
                        size = Size(14f * unit, 10f * unit),
                        style = stroke,
                    )
                }
            } else {
                Text(
                    text = initial,
                    style = TextStyle(
                        color = Color.Black,
                        fontFamily = OnboardingFont,
                        fontWeight = FontWeight.Bold,
                        fontSynthesis = FontSynthesis.None,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PersonalizationNameField(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    onDone: () -> Unit,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val accent = LocalDashboardTheme.current.secondaryAccent
    val label = "What should we call you?"
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        enabled = enabled,
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        label = {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = OnboardingFont,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                ),
            )
        },
        textStyle = TextStyle(
            color = Color.Black,
            fontFamily = OnboardingFont,
            fontWeight = FontWeight.Medium,
            fontSynthesis = FontSynthesis.None,
            fontSize = 17.sp,
            letterSpacing = 0.sp,
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.Black,
            unfocusedTextColor = Color.Black,
            disabledTextColor = Color.Black.copy(alpha = 0.6f),
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White.copy(alpha = 0.88f),
            disabledContainerColor = Color.White.copy(alpha = 0.7f),
            focusedBorderColor = Color.Black,
            unfocusedBorderColor = FieldUnfocusedBorder,
            cursorColor = accent,
            focusedLabelColor = Color.Black,
            unfocusedLabelColor = Muted,
        ),
    )
}

@Composable
private fun PrivacyNotice() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(13.dp)) {
            val unit = size.minDimension / 24f
            val stroke = Stroke(1.7f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawRoundRect(
                color = Muted,
                topLeft = Offset(4.5f * unit, 10f * unit),
                size = Size(15f * unit, 10.5f * unit),
                cornerRadius = CornerRadius(2.5f * unit),
                style = stroke,
            )
            drawArc(
                color = Muted,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(7.5f * unit, 3.5f * unit),
                size = Size(9f * unit, 11f * unit),
                style = stroke,
            )
        }
        Text(
            text = stringResource(R.string.onboarding_name_explanation),
            style = TextStyle(
                color = Muted,
                fontFamily = OnboardingFont,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            ),
        )
    }
}

@Composable
private fun ContinueButton(
    enabled: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
) {
    val accent = LocalDashboardTheme.current.secondaryAccent
    val onAccent = if (accent.luminance() > 0.52f) LightInk else Color.White
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = if (enabled) rememberPressScale(interactionSource, pressedScale = 0.975f) else 1f
    val containerColor by animateColorAsState(
        targetValue = if (enabled) accent else DisabledContainer,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 220),
        label = "ContinueContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (enabled) onAccent else DisabledContent,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 220),
        label = "ContinueContentColor",
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
    ) {
        val activeColor = LocalContentColor.current
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Continue",
                style = TextStyle(
                    color = activeColor,
                    fontFamily = OnboardingFont,
                    fontWeight = FontWeight.Bold,
                    fontSynthesis = FontSynthesis.None,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                ),
            )
            Canvas(Modifier.size(18.dp)) {
                val tip = Offset(size.width * 0.84f, center.y)
                val wing = size.width * 0.28f
                val strokeWidth = 1.9.dp.toPx()
                drawLine(activeColor, Offset(size.width * 0.16f, center.y), tip, strokeWidth, StrokeCap.Round)
                for (direction in listOf(-1, 1)) {
                    drawLine(
                        activeColor,
                        tip,
                        tip + Offset(-wing, wing * direction),
                        strokeWidth,
                        StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalizationEntrance(
    delayMillis: Int,
    reducedMotion: Boolean,
    includeScale: Boolean = false,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 420,
                    delayMillis = delayMillis,
                    easing = EntranceEasing,
                ),
            )
        }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            val t = progress.value
            alpha = t
            translationY = (1f - t) * 14.dp.toPx()
            if (includeScale) {
                val s = 0.94f + 0.06f * t
                scaleX = s
                scaleY = s
            }
        },
    ) {
        content()
    }
}

@Preview(name = "Personalization empty", showBackground = true, backgroundColor = 0xFFFAF8F5)
@Composable
private fun PersonalizationEmptyPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        PersonalizationScreen(
            onBack = {},
            onContinue = {},
        )
    }
}

@Preview(name = "Personalization filled", showBackground = true, backgroundColor = 0xFFFAF8F5)
@Composable
private fun PersonalizationFilledPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        PersonalizationScreen(
            onBack = {},
            onContinue = {},
            initialDraftName = "Aman",
        )
    }
}
