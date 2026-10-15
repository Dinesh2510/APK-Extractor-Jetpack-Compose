/*
 * Project     : APK Extractor
 * File        : HomeScreen.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.app.apkextractor.R
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.ui.theme.scaledDp
import com.app.apkextractor.ui.theme.scaledSp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    installedCount: Int = 64,
    systemCount: Int = 120,
    extractedCount: Int = 10,
    favoritesCount: Int = 5,
    onOpenDrawer: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenInstalled: () -> Unit = {},
    onOpenSystem: () -> Unit = {},
    onOpenExtracted: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onBackupClick: () -> Unit = {},
    githubUrl: String = "https://github.com/Dinesh2510",
    youtubeUrl: String = "https://www.youtube.com/@PixeldesignDeveloper",
    websiteUrl: String = "https://pixeldev.in",
    linkedinUrl: String = "https://www.linkedin.com/in/dineshchavan2510",
    supportEmail: String = "support@pixeldev.in",
    onOpenGithub: (() -> Unit)? = null,
    onOpenYoutube: (() -> Unit)? = null,
    onOpenWebsite: (() -> Unit)? = null,
    onOpenLinkedin: (() -> Unit)? = null,
    onOpenSupport: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val isPreview = LocalInspectionMode.current
    val scrollState = rememberScrollState()

    // ── Base Theme Colors ──
    val screenBg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    // ── Infinite Pulse Animation ──
    val infinitePulse = rememberInfiniteTransition(label = "ytPulseDot")

    val pulseScale by infinitePulse.animateFloat(
        initialValue = 1f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dotScale"
    )

    val pulseAlpha by infinitePulse.animateFloat(
        initialValue = 0.75f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dotAlpha"
    )

    // Diagonal linear gradient (Start: Top-Left -> End: Bottom-Right)
    val bannerBrush = Brush.linearGradient(
        colors = if (isDark) {
            listOf(
                Color(0xFF2E5BFF),
                Color(0xFF1E40AF),
                Color(0xFF172554)
            )
        } else {
            listOf(
                Color(0xFF3B82F6),
                Color(0xFF2563EB),
                Color(0xFF1D4ED8)
            )
        },
        start = Offset(0f, 0f),
        end = Offset.Infinite
    )

    // ── Dynamic Stat Colors ──
    val installedIconBg = if (isDark) Color(0xFF10B981) else Color(0xFF10B981).copy(alpha = 0.15f)
    val installedIconColor = if (isDark) Color.White else Color(0xFF059669)

    val systemIconBg = if (isDark) Color(0xFF3B82F6) else Color(0xFF3B82F6).copy(alpha = 0.15f)
    val systemIconColor = if (isDark) Color.White else Color(0xFF2563EB)

    val extractedIconBg = if (isDark) Color(0xFFF59E0B) else Color(0xFFF59E0B).copy(alpha = 0.15f)
    val extractedIconColor = if (isDark) Color.White else Color(0xFFD97706)

    val favoriteIconBg = if (isDark) Color(0xFFEF4444) else Color(0xFFEF4444).copy(alpha = 0.15f)
    val favoriteIconColor = if (isDark) Color.White else Color(0xFFDC2626)

    // ── Social Link Colors ──
    val githubColor = Color(0xFFF59E0B)
    val youtubeColor = Color(0xFFFF0000)
    val websiteColor = Color(0xFF2563EB)
    val linkedinColor = Color(0xFF0A66C2)
    val supportColor = Color(0xFF10B981)

    // ── Banner Animation Setup ──
    val infiniteTransition = rememberInfiniteTransition(label = "bannerAnimation")

    val offsetY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatAnimation"
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(imageVector = Icons.Filled.Menu, contentDescription = "Menu", tint = textPrimary)
                    }
                },
                title = {
                    Text(text = "APK Extractor", fontWeight = FontWeight.Bold, fontSize = 18.scaledSp, color = textPrimary)
                },
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = "Search", tint = textPrimary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = screenBg)
            )
        },
        containerColor = screenBg
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 20.scaledDp)
        ) {
            Spacer(Modifier.height(8.scaledDp))

            // ── Backup Banner ────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.scaledDp)
                    .clip(RoundedCornerShape(20.scaledDp))
                    .background(bannerBrush)
                    .clickable(onClick = onBackupClick)
                    .padding(horizontal = 20.scaledDp, vertical = 18.scaledDp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(text = "Backup Your Apps", color = Color.White, fontSize = 17.scaledSp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.scaledDp))
                        Text(
                            text = "Keep a safe copy of\nyour installed apps.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.scaledSp,
                            lineHeight = 18.scaledSp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // ── Animated Logo Box ──
                    val boxShape = RoundedCornerShape(16.scaledDp)

                    Box(
                        modifier = Modifier
                            .offset(y = offsetY.scaledDp)
                            .size(76.scaledDp)
                            .clip(boxShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.app_ic),
                            contentDescription = "App Logo",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(boxShape)
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.scaledDp))

            // ── Grid Cards (Row 1) ───────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.scaledDp)) {
                DashboardStatCard(
                    title = "Installed Apps", count = installedCount, icon = Icons.Filled.Folder,
                    iconBgColor = installedIconBg, iconTint = installedIconColor, cardBgColor = cardBg,
                    textPrimary = textPrimary, textSecondary = textSecondary, isDarkTheme = isDark,
                    modifier = Modifier.weight(1f), onClick = onOpenInstalled
                )
                DashboardStatCard(
                    title = "System Apps", count = systemCount, icon = Icons.Filled.Widgets,
                    iconBgColor = systemIconBg, iconTint = systemIconColor, cardBgColor = cardBg,
                    textPrimary = textPrimary, textSecondary = textSecondary, isDarkTheme = isDark,
                    modifier = Modifier.weight(1f), onClick = onOpenSystem
                )
            }

            Spacer(Modifier.height(14.scaledDp))

            // ── Grid Cards (Row 2) ───────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.scaledDp)) {
                DashboardStatCard(
                    title = "Extracted Files", count = extractedCount, icon = Icons.Filled.Folder,
                    iconBgColor = extractedIconBg, iconTint = extractedIconColor, cardBgColor = cardBg,
                    textPrimary = textPrimary, textSecondary = textSecondary, isDarkTheme = isDark,
                    modifier = Modifier.weight(1f), onClick = onOpenExtracted
                )
                DashboardStatCard(
                    title = "Favorites", count = favoritesCount, icon = Icons.Filled.Favorite,
                    iconBgColor = favoriteIconBg, iconTint = favoriteIconColor, cardBgColor = cardBg,
                    textPrimary = textPrimary, textSecondary = textSecondary, isDarkTheme = isDark,
                    modifier = Modifier.weight(1f), onClick = onOpenFavorites
                )
            }

            Spacer(Modifier.height(28.scaledDp))

            // ── Connect & Support Section (Single Adaptive Row) ─────────────
            Text(text = "Connect & Support", fontWeight = FontWeight.Bold, fontSize = 16.scaledSp, color = textPrimary)
            Spacer(Modifier.height(16.scaledDp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SocialLinkButton(
                    label = "GitHub",
                    icon = Icons.Filled.Code,
                    brandColor = githubColor,
                    textColor = textSecondary,
                    onClick = {
                        if (!isPreview) {
                            onOpenGithub?.invoke() ?: openUrl(context, githubUrl)
                        }
                    }
                )
                Box(contentAlignment = Alignment.TopEnd) {
                    SocialLinkButton(
                        label = "YouTube",
                        icon = Icons.Filled.PlayCircle,
                        brandColor = youtubeColor,
                        textColor = textSecondary,
                        onClick = {
                            if (!isPreview) {
                                onOpenYoutube?.invoke() ?: openUrl(context, youtubeUrl)
                            }
                        }
                    )

                    // Glowing Blinking Beacon Dot
                    Box(
                        modifier = Modifier
                            .offset(x = (-2).scaledDp, y = 2.scaledDp)
                            .size(10.scaledDp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Outer pulsing radar wave
                        Box(
                            modifier = Modifier
                                .size(8.scaledDp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(Color(0xFFFF0000).copy(alpha = pulseAlpha))
                        )
                        // Solid center core dot
                        Box(
                            modifier = Modifier
                                .size(7.scaledDp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF0000))
                        )
                    }
                }
                SocialLinkButton(
                    label = "Website",
                    icon = Icons.Filled.Language,
                    brandColor = websiteColor,
                    textColor = textSecondary,
                    onClick = {
                        if (!isPreview) {
                            onOpenWebsite?.invoke() ?: openUrl(context, websiteUrl)
                        }
                    }
                )
                SocialLinkButton(
                    label = "LinkedIn",
                    icon = Icons.Filled.Work,
                    brandColor = linkedinColor,
                    textColor = textSecondary,
                    onClick = {
                        if (!isPreview) {
                            onOpenLinkedin?.invoke() ?: openUrl(context, linkedinUrl)
                        }
                    }
                )
                SocialLinkButton(
                    label = "Support",
                    icon = Icons.Filled.Email,
                    brandColor = supportColor,
                    textColor = textSecondary,
                    onClick = {
                        if (!isPreview) {
                            onOpenSupport?.invoke() ?: openSupportEmail(context, supportEmail)
                        }
                    }
                )
            }

            // Bottom breathing room for smooth scrolling past gesture/nav bars
            Spacer(Modifier.height(32.scaledDp))
        }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    count: Int,
    icon: ImageVector,
    iconBgColor: Color,
    iconTint: Color,
    cardBgColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val iconShape = if (isDarkTheme) RoundedCornerShape(16.scaledDp) else CircleShape

    Card(
        modifier = modifier
            .height(148.scaledDp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.scaledDp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.scaledDp else 2.scaledDp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 18.scaledDp, horizontal = 12.scaledDp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.scaledDp)
                    .clip(iconShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(24.scaledDp)
                )
            }

            Spacer(Modifier.height(14.scaledDp))

            Text(
                text = title,
                fontSize = 13.scaledSp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary
            )

            Spacer(Modifier.height(3.scaledDp))

            Text(
                text = "($count)",
                fontSize = 12.scaledSp,
                color = textSecondary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SocialLinkButton(
    label: String,
    icon: ImageVector,
    brandColor: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(48.scaledDp)
                .clip(CircleShape)
                .background(brandColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = brandColor,
                modifier = Modifier.size(22.scaledDp)
            )
        }

        Spacer(Modifier.height(6.scaledDp))

        Text(
            text = label,
            fontSize = 10.scaledSp,
            color = textColor,
            fontWeight = FontWeight.Medium
        )
    }
}

fun openUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot open link", Toast.LENGTH_SHORT).show()
    }
}

private fun openSupportEmail(context: Context, email: String) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            putExtra(Intent.EXTRA_SUBJECT, "APK Extractor - Support")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "No email app found", Toast.LENGTH_SHORT).show()
    }
}

// ============================================================================
// DUMMY DATA & PREVIEWS (EASY TO REMOVE IN THE FUTURE)
// Everything below this line can be deleted without breaking the screen.
// ============================================================================

@Preview(name = "1. Phone - Dark Theme", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewHomeDashboardPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        HomeDashboardScreen(
            installedCount = 78,
            systemCount = 145,
            extractedCount = 14,
            favoritesCount = 8,
            onOpenDrawer = {},
            onOpenSearch = {},
            onOpenInstalled = {},
            onOpenSystem = {},
            onOpenExtracted = {},
            onOpenFavorites = {},
            onBackupClick = {}
        )
    }
}

@Preview(name = "2. Phone - Light Theme", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewHomeDashboardPhoneLight() {
    ApkExtractorTheme(darkTheme = false) {
        HomeDashboardScreen(
            installedCount = 78,
            systemCount = 145,
            extractedCount = 14,
            favoritesCount = 8,
            onOpenDrawer = {},
            onOpenSearch = {},
            onOpenInstalled = {},
            onOpenSystem = {},
            onOpenExtracted = {},
            onOpenFavorites = {},
            onBackupClick = {}
        )
    }
}

@Preview(name = "3. Tablet 10-inch", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewHomeDashboardTablet() {
    ApkExtractorTheme(darkTheme = true) {
        HomeDashboardScreen(
            installedCount = 112,
            systemCount = 160,
            extractedCount = 22,
            favoritesCount = 12,
            onOpenDrawer = {},
            onOpenSearch = {},
            onOpenInstalled = {},
            onOpenSystem = {},
            onOpenExtracted = {},
            onOpenFavorites = {},
            onBackupClick = {}
        )
    }
}

@Preview(name = "4. Foldable Device", device = Devices.FOLDABLE, showBackground = true)
@Composable
private fun PreviewHomeDashboardFoldable() {
    ApkExtractorTheme(darkTheme = true) {
        HomeDashboardScreen(
            installedCount = 94,
            systemCount = 150,
            extractedCount = 18,
            favoritesCount = 9,
            onOpenDrawer = {},
            onOpenSearch = {},
            onOpenInstalled = {},
            onOpenSystem = {},
            onOpenExtracted = {},
            onOpenFavorites = {},
            onBackupClick = {}
        )
    }
}

@Preview(name = "5. Android TV 1080p", device = Devices.TV_1080p, showBackground = true)
@Composable
private fun PreviewHomeDashboardTv() {
    ApkExtractorTheme(darkTheme = true) {
        HomeDashboardScreen(
            installedCount = 35,
            systemCount = 88,
            extractedCount = 6,
            favoritesCount = 4,
            onOpenDrawer = {},
            onOpenSearch = {},
            onOpenInstalled = {},
            onOpenSystem = {},
            onOpenExtracted = {},
            onOpenFavorites = {},
            onBackupClick = {}
        )
    }
}