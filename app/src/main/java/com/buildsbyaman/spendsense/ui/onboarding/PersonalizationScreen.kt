package com.buildsbyaman.spendsense.ui.onboarding

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.buildsbyaman.spendsense.R
import com.buildsbyaman.spendsense.platform.matchAppRefreshRate
import com.buildsbyaman.spendsense.preferences.deleteProfileAvatar
import com.buildsbyaman.spendsense.preferences.saveCustomCroppedAvatar
import com.buildsbyaman.spendsense.ui.components.AppBackHandler as BackHandler
import com.buildsbyaman.spendsense.ui.components.CropImageDialog
import com.buildsbyaman.spendsense.ui.components.HomeGlyph
import com.buildsbyaman.spendsense.ui.components.HomeIcon
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringDamping
import com.buildsbyaman.spendsense.ui.components.NavTransitionSpringStiffness
import com.buildsbyaman.spendsense.ui.components.TopSuccessToastHost
import com.buildsbyaman.spendsense.ui.components.TopToastMessage
import com.buildsbyaman.spendsense.ui.components.rememberPressScale
import com.buildsbyaman.spendsense.ui.components.rememberProfileAvatar
import com.buildsbyaman.spendsense.ui.components.rememberReducedMotion
import com.buildsbyaman.spendsense.ui.theme.OnboardingFont
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme
import com.buildsbyaman.spendsense.ui.theme.Typography
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val EntranceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val MaxProfileNameLength = 80

private val OnboardingLightColorScheme = lightColorScheme(
    primary = OnboardingPrimaryBlue,
    onPrimary = Color.White,
    background = OnboardingNavyBase,
    onBackground = OnboardingHeadlineInk,
    surface = OnboardingFieldContainer,
    onSurface = OnboardingHeadlineInk,
    onSurfaceVariant = OnboardingCopyInk,
    outline = OnboardingFieldBorder,
)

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

    MaterialTheme(
        colorScheme = OnboardingLightColorScheme,
        typography = Typography,
    ) {
        Box(modifier.fillMaxSize().background(OnboardingNavyBase)) {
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
                                withContext(NonCancellable) {
                                    stagedPhoto = saveCustomCroppedAvatar(context, uriToCrop, scale, panX, panY)
                                }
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
                    },
                )
            }

            AnimatedContent(
                targetState = showPersonalization,
                modifier = Modifier.fillMaxSize().matchAppRefreshRate(),
                transitionSpec = {
                    if (reducedMotion) {
                        (EnterTransition.None togetherWith ExitTransition.None)
                            .using(SizeTransform(clip = true))
                    } else {
                        val slideSpec = spring<IntOffset>(
                            dampingRatio = NavTransitionSpringDamping,
                            stiffness = NavTransitionSpringStiffness,
                            visibilityThreshold = IntOffset.VisibilityThreshold,
                        )
                        val isPush = targetState
                        val layoutSign = if (layoutDirection == LayoutDirection.Rtl) -1 else 1
                        val dirSign = (if (isPush) 1 else -1) * layoutSign
                        val enter = if (isPush) {
                            slideInHorizontally(slideSpec) { fullWidth -> dirSign * fullWidth }
                        } else {
                            slideInHorizontally(slideSpec) { fullWidth ->
                                (dirSign * fullWidth * 0.24f).roundToInt()
                            }
                        }
                        val exit = if (isPush) {
                            slideOutHorizontally(slideSpec) { fullWidth ->
                                (-dirSign * fullWidth * 0.24f).roundToInt()
                            }
                        } else {
                            slideOutHorizontally(slideSpec) { fullWidth -> -dirSign * fullWidth }
                        }
                        (enter togetherWith exit).apply {
                            targetContentZIndex = if (isPush) 1f else 0f
                        }.using(SizeTransform(clip = true))
                    }
                },
                label = "OnboardingStepTransition",
            ) { onPersonalization ->
                if (onPersonalization) {
                    PersonalizationScreen(
                        onBack = { if (!savingPhoto) onBackFromPersonalization() },
                        onContinue = { name -> onCompletePersonalization(name, draftAvatarFile) },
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
        }
    }
}

@Composable
internal fun PersonalizationScreen(
    onBack: () -> Unit,
    onContinue: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialDraftName: String = "",
    @Suppress("UNUSED_PARAMETER") showTopBar: Boolean = true,
    avatarBitmap: ImageBitmap? = null,
    onPickPhoto: (() -> Unit)? = null,
    onRemovePhoto: (() -> Unit)? = null,
    savingPhoto: Boolean = false,
    photoError: String? = null,
) {
    val reducedMotion = rememberReducedMotion()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var draftName by rememberSaveable { mutableStateOf(initialDraftName) }
    var hasEditedName by rememberSaveable { mutableStateOf(false) }
    var showEmptyError by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val trimmedName = draftName.trim()
    val canContinue = trimmedName.isNotEmpty() && !savingPhoto
    val showValidationError = showEmptyError || (hasEditedName && trimmedName.isEmpty())

    val handleBack = {
        focusManager.clearFocus(force = true)
        keyboard?.hide()
        onBack()
    }

    val submit = {
        if (canContinue && !submitted) {
            submitted = true
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            onContinue(trimmedName)
        } else if (trimmedName.isEmpty()) {
            showEmptyError = true
        }
    }

    BackHandler(onBack = handleBack)

    MaterialTheme(
        colorScheme = OnboardingLightColorScheme,
        typography = Typography,
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onboardingDarkBackground(
                    upperGlowCenterYFraction = 0.22f,
                    upperGlowRadiusFraction = 0.48f,
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PersonalizationBackBar(
                    onBack = handleBack,
                    modifier = Modifier
                        .widthIn(max = OnboardingMaxContentWidth)
                        .fillMaxWidth(),
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val viewport = maxHeight
                    val scrollState = rememberScrollState()
                    val isCompactHeight = viewport < 520.dp

                    Column(
                        modifier = Modifier
                            .widthIn(max = OnboardingMaxContentWidth)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .heightIn(min = viewport)
                            .padding(horizontal = OnboardingHorizontalPadding),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (isCompactHeight) 4.dp else 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            PersonalizationEntrance(
                                delayMillis = 50,
                                reducedMotion = reducedMotion,
                                includeScale = true,
                            ) {
                                PersonalizationAvatarControl(
                                    bitmap = avatarBitmap,
                                    reducedMotion = reducedMotion,
                                    savingPhoto = savingPhoto,
                                    hasPhoto = onRemovePhoto != null,
                                    enabled = !savingPhoto && !submitted,
                                    onPickPhoto = onPickPhoto,
                                )
                            }

                            if (onPickPhoto != null) {
                                Spacer(Modifier.height(6.dp))
                                PersonalizationPhotoActions(
                                    savingPhoto = savingPhoto,
                                    enabled = !savingPhoto && !submitted,
                                    onPickPhoto = onPickPhoto,
                                    onRemovePhoto = onRemovePhoto,
                                )
                            }

                            photoError?.let { message ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = message,
                                    style = TextStyle(
                                        color = OnboardingValidationInk,
                                        fontFamily = OnboardingFont,
                                        fontSynthesis = FontSynthesis.None,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        textAlign = TextAlign.Center,
                                    ),
                                )
                            }

                            Spacer(Modifier.height(if (isCompactHeight) 14.dp else 20.dp))

                            PersonalizationEntrance(
                                delayMillis = 100,
                                reducedMotion = reducedMotion,
                            ) {
                                Text(
                                    text = "Let's make it yours.",
                                    style = TextStyle(
                                        color = OnboardingHeadlineInk,
                                        fontFamily = OnboardingFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSynthesis = FontSynthesis.None,
                                        fontSize = 32.sp,
                                        lineHeight = 38.sp,
                                        letterSpacing = (-1.0).sp,
                                        textAlign = TextAlign.Center,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { heading() },
                                )
                            }

                            Spacer(Modifier.height(if (isCompactHeight) 20.dp else 28.dp))

                            PersonalizationEntrance(
                                delayMillis = 150,
                                reducedMotion = reducedMotion,
                            ) {
                                PersonalizationNameFieldSection(
                                    value = draftName,
                                    onValueChange = { next ->
                                        draftName = next.take(MaxProfileNameLength)
                                        hasEditedName = true
                                        if (draftName.trim().isNotEmpty()) showEmptyError = false
                                    },
                                    enabled = !submitted,
                                    isError = showValidationError,
                                    onDone = submit,
                                )
                            }
                        }

                        PersonalizationEntrance(
                            delayMillis = 190,
                            reducedMotion = reducedMotion,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp, bottom = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                PrivacyNotice()
                                Spacer(Modifier.height(14.dp))
                                OnboardingPrimaryButton(
                                    text = "Continue",
                                    enabled = canContinue && !submitted,
                                    onClick = submit,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalizationBackBar(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backInteraction = remember { MutableInteractionSource() }
    val backScale = rememberPressScale(backInteraction, pressedScale = 0.92f)

    Row(
        modifier = modifier
            .padding(start = 10.dp, end = OnboardingHorizontalPadding, top = 4.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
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
                    indication = ripple(
                        bounded = true,
                        radius = 24.dp,
                        color = OnboardingHeadlineInk.copy(alpha = 0.30f),
                    ),
                    role = Role.Button,
                    onClick = onBack,
                )
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.Center,
        ) {
            HomeIcon(
                glyph = HomeGlyph.Back,
                color = OnboardingHeadlineInk,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PersonalizationAvatarControl(
    bitmap: ImageBitmap?,
    reducedMotion: Boolean,
    savingPhoto: Boolean,
    hasPhoto: Boolean,
    enabled: Boolean,
    onPickPhoto: (() -> Unit)?,
) {
    val avatarSize = 84.dp
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = if (onPickPhoto != null && enabled) {
        rememberPressScale(interactionSource, pressedScale = 0.95f)
    } else {
        1f
    }

    Box(
        modifier = Modifier.size(124.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Quiet orbital motif: subtle blue radial glow + two low-opacity halos matching Screen 1.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clearAndSetSemantics {},
        ) {
            val avatarRadius = avatarSize.toPx() / 2f
            val haloStroke = 1.dp.toPx()

            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to OnboardingUpperGlowCore.copy(alpha = 0.50f),
                    0.65f to OnboardingUpperGlowMid.copy(alpha = 0.18f),
                    1.00f to Color.Transparent,
                    center = center,
                    radius = size.minDimension * 0.56f,
                ),
            )
            drawCircle(
                color = OnboardingOrbitalHaloColor.copy(alpha = 0.16f),
                radius = avatarRadius + 9.dp.toPx(),
                center = center,
                style = Stroke(width = haloStroke),
            )
            drawCircle(
                color = OnboardingOrbitalRingColor.copy(alpha = 0.10f),
                radius = avatarRadius + 20.dp.toPx(),
                center = center,
                style = Stroke(width = haloStroke),
            )
        }

        Box(
            modifier = Modifier
                .size(avatarSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
            contentAlignment = Alignment.Center,
        ) {
            val actionLabel = when {
                savingPhoto -> "Loading photo"
                hasPhoto -> "Change photo"
                else -> "Add photo, optional"
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(OnboardingAvatarFill, CircleShape)
                    .border(1.dp, OnboardingAvatarBorder, CircleShape)
                    .then(
                        if (onPickPhoto != null) {
                            Modifier
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(
                                        bounded = true,
                                        color = OnboardingHeadlineInk.copy(alpha = 0.28f),
                                    ),
                                    enabled = enabled,
                                    role = Role.Button,
                                    onClick = onPickPhoto,
                                )
                                .semantics { contentDescription = actionLabel }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = bitmap,
                    transitionSpec = {
                        if (reducedMotion) {
                            (EnterTransition.None togetherWith ExitTransition.None)
                                .using(SizeTransform(clip = false))
                        } else {
                            val enter = fadeIn(tween(durationMillis = 200)) +
                                scaleIn(
                                    initialScale = 0.86f,
                                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 400f),
                                )
                            val exit = fadeOut(tween(durationMillis = 130)) +
                                scaleOut(
                                    targetScale = 0.86f,
                                    animationSpec = tween(durationMillis = 130),
                                )
                            (enter togetherWith exit).using(SizeTransform(clip = false))
                        }
                    },
                    label = "PersonalizationAvatarContent",
                ) { selectedBitmap ->
                    if (selectedBitmap != null) {
                        Image(
                            bitmap = selectedBitmap,
                            contentDescription = "Selected profile photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        HomeIcon(
                            glyph = HomeGlyph.Profile,
                            color = OnboardingAvatarIconTint,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }

            if (onPickPhoto != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp)
                        .background(OnboardingPrimaryBlue, CircleShape)
                        .border(2.dp, OnboardingNavyBase, CircleShape)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    HomeIcon(
                        glyph = HomeGlyph.Camera,
                        color = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonalizationPhotoActions(
    savingPhoto: Boolean,
    enabled: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: (() -> Unit)?,
) {
    if (onRemovePhoto == null) {
        TextButton(
            onClick = onPickPhoto,
            enabled = enabled,
            modifier = Modifier.heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (savingPhoto) "Loading photo…" else "Add photo",
                    style = TextStyle(
                        color = OnboardingRestoreBright,
                        fontFamily = OnboardingFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSynthesis = FontSynthesis.None,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                    ),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Optional",
                    style = TextStyle(
                        color = OnboardingCopyInk,
                        fontFamily = OnboardingFont,
                        fontWeight = FontWeight.Normal,
                        fontSynthesis = FontSynthesis.None,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    ),
                )
            }
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onPickPhoto,
                enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = if (savingPhoto) "Loading photo…" else "Change photo",
                    style = TextStyle(
                        color = OnboardingRestoreBright,
                        fontFamily = OnboardingFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSynthesis = FontSynthesis.None,
                        fontSize = 14.sp,
                    ),
                )
            }
            TextButton(
                onClick = onRemovePhoto,
                enabled = enabled,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = "Remove photo",
                    style = TextStyle(
                        color = OnboardingCopyInk,
                        fontFamily = OnboardingFont,
                        fontWeight = FontWeight.Normal,
                        fontSynthesis = FontSynthesis.None,
                        fontSize = 14.sp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PersonalizationNameFieldSection(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    isError: Boolean,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = "What should we call you?",
            style = TextStyle(
                color = OnboardingRestoreBright,
                fontFamily = OnboardingFont,
                fontWeight = FontWeight.Medium,
                fontSynthesis = FontSynthesis.None,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            ),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = true,
            isError = isError,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(
                    text = "Your name",
                    style = TextStyle(
                        color = OnboardingCopyInk.copy(alpha = 0.72f),
                        fontFamily = OnboardingFont,
                        fontWeight = FontWeight.Normal,
                        fontSynthesis = FontSynthesis.None,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                    ),
                )
            },
            textStyle = TextStyle(
                color = OnboardingHeadlineInk,
                fontFamily = OnboardingFont,
                fontWeight = FontWeight.Medium,
                fontSynthesis = FontSynthesis.None,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.sp,
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = OnboardingHeadlineInk,
                unfocusedTextColor = OnboardingHeadlineInk,
                disabledTextColor = OnboardingHeadlineInk.copy(alpha = 0.6f),
                errorTextColor = OnboardingHeadlineInk,
                focusedContainerColor = OnboardingFieldContainerFocused,
                unfocusedContainerColor = OnboardingFieldContainer,
                disabledContainerColor = OnboardingFieldContainer.copy(alpha = 0.65f),
                errorContainerColor = OnboardingFieldContainer,
                focusedBorderColor = OnboardingPrimaryBlue,
                unfocusedBorderColor = OnboardingFieldBorder,
                disabledBorderColor = OnboardingFieldBorder.copy(alpha = 0.5f),
                errorBorderColor = OnboardingValidationInk,
                cursorColor = OnboardingPrimaryBlue,
                errorCursorColor = OnboardingValidationInk,
            ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 20.dp)
                .padding(top = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (isError) {
                Text(
                    text = "Please enter your name to continue.",
                    style = TextStyle(
                        color = OnboardingValidationInk,
                        fontFamily = OnboardingFont,
                        fontWeight = FontWeight.Normal,
                        fontSynthesis = FontSynthesis.None,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun PrivacyNotice() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HomeIcon(
            glyph = HomeGlyph.Lock,
            color = OnboardingCopyInk,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = stringResource(R.string.onboarding_name_explanation),
            style = TextStyle(
                color = OnboardingCopyInk,
                fontFamily = OnboardingFont,
                fontWeight = FontWeight.Normal,
                fontSynthesis = FontSynthesis.None,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            ),
        )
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

@Preview(name = "Personalization empty", widthDp = 393, heightDp = 852, showBackground = true, backgroundColor = 0xFFF7F9FD)
@Composable
private fun PersonalizationEmptyPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        PersonalizationScreen(
            onBack = {},
            onContinue = {},
            onPickPhoto = {},
        )
    }
}

@Preview(name = "Personalization filled", widthDp = 393, heightDp = 852, showBackground = true, backgroundColor = 0xFFF7F9FD)
@Composable
private fun PersonalizationFilledPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        PersonalizationScreen(
            onBack = {},
            onContinue = {},
            initialDraftName = "Aman",
            onPickPhoto = {},
        )
    }
}

@Preview(name = "Personalization compact", widthDp = 360, heightDp = 640, showBackground = true, backgroundColor = 0xFFF7F9FD)
@Composable
private fun PersonalizationCompactPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        PersonalizationScreen(
            onBack = {},
            onContinue = {},
            onPickPhoto = {},
        )
    }
}

@Preview(name = "Personalization large font", widthDp = 393, heightDp = 852, fontScale = 1.3f, showBackground = true, backgroundColor = 0xFFF7F9FD)
@Composable
private fun PersonalizationLargeFontPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        PersonalizationScreen(
            onBack = {},
            onContinue = {},
            onPickPhoto = {},
        )
    }
}
