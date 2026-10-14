/*
 * Project     : APK Extractor
 * File        : OnboardingScreens.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.app.apkextractor.R
import com.app.apkextractor.ui.theme.ApkColors
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.ui.theme.scaledDp
import com.app.apkextractor.ui.theme.scaledSp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ────────────────────────────────────────────────────────────────
// 1. SPLASH SCREEN
// ────────────────────────────────────────────────────────────────
@Composable
fun SplashScreen(onFinished: () -> Unit = {}) {
    var startAnimation by remember { mutableStateOf(false) }

    val scaleState by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0.7f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "logoScale"
    )

    val alphaState by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "logoAlpha"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        delay(2000)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .scale(scaleState)
                .alpha(alphaState)
        ) {
            val logoShape = RoundedCornerShape(28.scaledDp)

            Box(
                modifier = Modifier
                    .size(96.scaledDp)
                    .clip(logoShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_ic),
                    contentDescription = "App Logo",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(logoShape)
                )
            }

            Spacer(Modifier.height(24.scaledDp))

            Text(
                text = stringResource(R.string.app_name),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 28.scaledSp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.scaledSp
            )

            Spacer(Modifier.height(6.scaledDp))

            Text(
                text = "Extract • Backup • Share",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.scaledSp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(40.scaledDp))

            val infinite = rememberInfiniteTransition(label = "loading")
            val progress by infinite.animateFloat(
                initialValue = 0.15f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "progress"
            )

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .width(140.scaledDp)
                    .height(4.scaledDp)
                    .clip(RoundedCornerShape(4.scaledDp)),
                color = ApkColors.AccentBlue,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(Modifier.height(12.scaledDp))

            Text(
                text = "Loading...",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.scaledSp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ────────────────────────────────────────────────────────────────
// 2. ONBOARDING (3-page pager)
// ────────────────────────────────────────────────────────────────
private data class OnboardPage(val icon: ImageVector, val title: String, val subtitle: String)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(onDone: () -> Unit = {}) {
    val pages = listOf(
        OnboardPage(Icons.Filled.Backup, "Backup Your Apps\nEasily", "Extract installed apps and save them for offline use."),
        OnboardPage(Icons.Filled.FolderZip, "Organize & Manage", "Keep extracted APKs organized in one dedicated folder."),
        OnboardPage(Icons.Filled.Share, "Share Anywhere", "Send extracted APKs to friends or other devices instantly.")
    )
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TextButton(
                onClick = onDone,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(16.scaledDp)
            ) { Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.scaledSp) }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                val p = pages[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.scaledDp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(180.scaledDp)
                            .clip(CircleShape)
                            .background(ApkColors.AccentBlue.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(p.icon, contentDescription = null, tint = ApkColors.AccentBlue, modifier = Modifier.size(72.scaledDp))
                    }
                    Spacer(Modifier.height(36.scaledDp))
                    Text(p.title, fontSize = 24.scaledSp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.height(12.scaledDp))
                    Text(p.subtitle, fontSize = 14.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.scaledDp),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(pages.size) { i ->
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.scaledDp)
                            .size(width = if (active) 20.scaledDp else 8.scaledDp, height = 8.scaledDp)
                            .clip(RoundedCornerShape(4.scaledDp))
                            .background(if (active) ApkColors.AccentBlue else MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            }

            Button(
                onClick = {
                    if (pagerState.currentPage == pages.lastIndex) onDone()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.scaledDp)
                    .height(52.scaledDp),
                shape = RoundedCornerShape(16.scaledDp),
                colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
            ) {
                Text(
                    text = if (pagerState.currentPage == pages.lastIndex) "Get Started" else "Next",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.scaledSp
                )
            }

            Spacer(Modifier.height(24.scaledDp))
        }
    }
}

// ────────────────────────────────────────────────────────────────
// 3. MANDATORY FOLDER & PERMISSION SETUP SCREEN
// ────────────────────────────────────────────────────────────────
@Composable
fun PermissionScreen(
    folderUri: String?,
    onGrant: () -> Unit = {},
    onProceed: () -> Unit = {}
) {
    var notificationPermissionAsked by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        notificationPermissionAsked = true
    }

    LaunchedEffect(folderUri) {
        if (folderUri != null) {
            onProceed()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(28.scaledDp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.scaledDp))
        Box(
            modifier = Modifier
                .size(92.scaledDp)
                .clip(CircleShape)
                .background(ApkColors.AccentBlue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.FolderSpecial, contentDescription = null, tint = ApkColors.AccentBlue, modifier = Modifier.size(42.scaledDp))
        }
        Spacer(Modifier.height(20.scaledDp))
        Text("Setup Permissions", fontSize = 22.scaledSp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.scaledDp))
        Text(
            "Configure storage to save APK backups and enable notifications to get update alerts.",
            fontSize = 13.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.scaledDp))

        // Storage Access Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.scaledDp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.scaledDp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.scaledDp)
                    .clip(RoundedCornerShape(12.scaledDp))
                    .background(ApkColors.AccentBlue.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Folder, contentDescription = null, tint = ApkColors.AccentBlue, modifier = Modifier.size(18.scaledDp)) }
            Spacer(Modifier.width(12.scaledDp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Storage Folder (Required)", fontWeight = FontWeight.SemiBold, fontSize = 14.scaledSp, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = if (folderUri != null) "Folder Selected ✓" else "Choose where to save extracted APKs.",
                    fontSize = 12.scaledSp,
                    color = if (folderUri != null) ApkColors.Success else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(12.scaledDp))

        // Notifications Card (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.scaledDp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.scaledDp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.scaledDp)
                        .clip(RoundedCornerShape(12.scaledDp))
                        .background(ApkColors.AccentBlue.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Notifications, contentDescription = null, tint = ApkColors.AccentBlue, modifier = Modifier.size(18.scaledDp)) }
                Spacer(Modifier.width(12.scaledDp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Update Alerts", fontWeight = FontWeight.SemiBold, fontSize = 14.scaledSp, color = MaterialTheme.colorScheme.onSurface)
                    Text("Get notified when installed apps get an update.", fontSize = 12.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPermissionAsked) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onGrant()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.scaledDp),
            shape = RoundedCornerShape(16.scaledDp),
            colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
        ) {
            Text("Select Folder & Continue", fontWeight = FontWeight.SemiBold, fontSize = 15.scaledSp)
        }

        Spacer(Modifier.height(24.scaledDp))
    }
}

// ────────────────────────────────────────────────────────────────
// 4. PERMISSION DENIED SCREEN
// ────────────────────────────────────────────────────────────────
@Composable
fun PermissionDeniedScreen(onOpenSettings: () -> Unit = {}, onRetry: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(28.scaledDp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.scaledDp)
                .clip(CircleShape)
                .background(ApkColors.Danger.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Block, contentDescription = null, tint = ApkColors.Danger, modifier = Modifier.size(42.scaledDp))
        }
        Spacer(Modifier.height(24.scaledDp))
        Text("Permission Denied", fontSize = 20.scaledSp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(10.scaledDp))
        Text(
            "APK Extractor needs storage access to work. Please enable it from app settings.",
            fontSize = 13.scaledSp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.scaledDp))
        Button(
            onClick = onOpenSettings,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.scaledDp),
            shape = RoundedCornerShape(16.scaledDp),
            colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
        ) { Text("Open Settings", fontWeight = FontWeight.SemiBold, fontSize = 15.scaledSp) }
        Spacer(Modifier.height(12.scaledDp))
        TextButton(onClick = onRetry) { Text("Try Again", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.scaledSp) }
    }
}

// ============================================================================
// DUMMY DATA & PREVIEWS (EASY TO REMOVE IN THE FUTURE)
// Everything below this line can be deleted without breaking the screens.
// ============================================================================

// ── 1. Splash Screen Previews ─────────────────────────────────
@Preview(name = "1. Splash - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewSplashPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        SplashScreen()
    }
}

@Preview(name = "2. Splash - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewSplashTablet() {
    ApkExtractorTheme(darkTheme = true) {
        SplashScreen()
    }
}

// ── 2. Onboarding Previews ────────────────────────────────────
@Preview(name = "3. Onboarding - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewOnboardingPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        OnboardingScreen()
    }
}

@Preview(name = "4. Onboarding - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewOnboardingTablet() {
    ApkExtractorTheme(darkTheme = true) {
        OnboardingScreen()
    }
}

@Preview(name = "5. Onboarding - Foldable", device = Devices.FOLDABLE, showBackground = true)
@Composable
private fun PreviewOnboardingFoldable() {
    ApkExtractorTheme(darkTheme = true) {
        OnboardingScreen()
    }
}

// ── 3. Permission Screen Previews ─────────────────────────────
@Preview(name = "6. Permission Setup - Not Selected", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewPermissionNotSelected() {
    ApkExtractorTheme(darkTheme = true) {
        PermissionScreen(folderUri = null)
    }
}

@Preview(name = "7. Permission Setup - Selected", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewPermissionSelected() {
    ApkExtractorTheme(darkTheme = true) {
        PermissionScreen(folderUri = "content://com.android.externalstorage.documents/tree/primary%3AExtractedAPKs")
    }
}

@Preview(name = "8. Permission Setup - Tablet", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewPermissionTablet() {
    ApkExtractorTheme(darkTheme = true) {
        PermissionScreen(folderUri = null)
    }
}

// ── 4. Permission Denied Previews ─────────────────────────────
@Preview(name = "9. Permission Denied - Phone Dark", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewPermissionDeniedPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        PermissionDeniedScreen()
    }
}

@Preview(name = "10. Permission Denied - Android TV", device = Devices.TV_1080p, showBackground = true)
@Composable
private fun PreviewPermissionDeniedTv() {
    ApkExtractorTheme(darkTheme = true) {
        PermissionDeniedScreen()
    }
}