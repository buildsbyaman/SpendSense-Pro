package com.buildsbyaman.spendsense.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.buildsbyaman.spendsense.ui.theme.OnboardingFont
import com.buildsbyaman.spendsense.ui.theme.SpendsenseTheme

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") animateEntrance: Boolean = true,
) {
    val latestGetStarted by rememberUpdatedState(onGetStarted)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onboardingDarkBackground(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)),
        ) {
            val viewport = maxHeight
            val isCompactWidth = maxWidth < 380.dp
            val maxIllustrationHeight = (viewport * 0.605f).coerceAtLeast(190.dp)
            val illustrationHeight = (viewport - 252.dp).coerceIn(190.dp, maxIllustrationHeight)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewport),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                OnboardingOrbitalIllustration(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(illustrationHeight),
                )

                Box(
                    modifier = Modifier
                        .widthIn(max = OnboardingMaxContentWidth)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Take Control of\nYour Money",
                        style = TextStyle(
                            color = OnboardingHeadlineInk,
                            fontFamily = OnboardingFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSynthesis = FontSynthesis.None,
                            fontSize = if (isCompactWidth) 42.sp else 46.sp,
                            lineHeight = if (isCompactWidth) 49.sp else 53.sp,
                            letterSpacing = if (isCompactWidth) (-1.1).sp else (-1.3).sp,
                            textAlign = TextAlign.Center,
                        ),
                        modifier = Modifier.semantics { heading() },
                    )
                }

                Column(
                    modifier = Modifier
                        .widthIn(max = OnboardingMaxContentWidth)
                        .fillMaxWidth()
                        .padding(start = OnboardingHorizontalPadding, end = OnboardingHorizontalPadding, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    OnboardingPrimaryButton(
                        text = "Get Started",
                        onClick = { latestGetStarted() },
                    )

                    Spacer(Modifier.height(4.dp))

                    TextButton(
                        onClick = onRestore,
                        modifier = Modifier.heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = OnboardingRestoreMuted, fontWeight = FontWeight.Normal)) {
                                    append("Already have a backup? ")
                                }
                                withStyle(SpanStyle(color = OnboardingRestoreBright, fontWeight = FontWeight.SemiBold)) {
                                    append("Restore")
                                }
                            },
                            style = TextStyle(
                                fontFamily = OnboardingFont,
                                fontSynthesis = FontSynthesis.None,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Onboarding standard", widthDp = 393, heightDp = 852, showBackground = true, backgroundColor = 0xFFF7F9FD)
@Composable
private fun OnboardingScreenPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        OnboardingScreen(
            onGetStarted = {},
            onRestore = {},
            animateEntrance = false,
        )
    }
}

@Preview(name = "Onboarding compact", widthDp = 360, heightDp = 640, showBackground = true, backgroundColor = 0xFFF7F9FD)
@Composable
private fun OnboardingScreenCompactPreview() {
    SpendsenseTheme(darkTheme = false, dynamicColor = false) {
        OnboardingScreen(
            onGetStarted = {},
            onRestore = {},
            animateEntrance = false,
        )
    }
}
