/*
 * Project     : APK Extractor
 * File        : HomeScreen.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VpnKey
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    installedCount: Int = 64,
    systemCount: Int = 120,
    extractedCount: Int = 10,
    favoritesCount: Int = 5,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenInstalled: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenExtracted: () -> Unit,
    onOpenFavorites: () -> Unit,
    onBackupClick: () -> Unit,
    githubUrl: String = "https://github.com/Dinesh2510",
    youtubeUrl: String = "https://www.youtube.com/@PixeldesignDeveloper",
    websiteUrl: String = "https://pixedev.in",
    linkedinUrl: String = "https://linkedin.com",
    supportEmail: String = "support@example.com",
    onOpenGithub: (() -> Unit)? = null,
    onOpenYoutube: (() -> Unit)? = null,
    onOpenWebsite: (() -> Unit)? = null,
    onOpenLinkedin: (() -> Unit)? = null,
    onOpenSupport: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    // ── Base Theme Colors ──
    val screenBg = MaterialTheme.colorScheme.background
    val cardBg = MaterialTheme.colorScheme.surface
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    val bannerGradStart = if (isDark) Color(0xFF2832C2) else Color(0xFF3843E8)
    val bannerGradEnd = if (isDark) Color(0xFF164CB0) else Color(0xFF1E6BF3)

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
    val githubColor = if (isDark) Color(0xFFE6EDF3) else Color(0xFF0E1010)
    val youtubeColor = Color(0xFFFF0000)
    val websiteColor = Color(0xFF2563EB)
    val linkedinColor = Color(0xFF0A66C2)
    val supportColor = Color(0xFF10B981)

    // ── Banner Animation Setup ──
    val infiniteTransition = rememberInfiniteTransition(label = "bannerAnimation")

    // Smooth vertical float animation
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatAnimation"
    )

    // Subtle glow/alpha pulse animation
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAnimation"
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
                    Text(text = "APK Extractor", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = textPrimary)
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
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Backup Banner ────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(colors = listOf(bannerGradStart, bannerGradEnd)))
                    .clickable(onClick = onBackupClick)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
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
                        Text(text = "Backup Your Apps", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Keep a safe copy of\nyour installed apps.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // ── Animated Logo Box ──
                    Box(
                        modifier = Modifier
                            .offset(y = offsetY.dp) // Applies the float animation
                            .size(76.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF16A34A).copy(alpha = pulseAlpha)), // Applies the pulse animation
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(imageVector = Icons.Filled.Android, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "A", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color.White)
                                Icon(imageVector = Icons.Filled.VpnKey, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(11.dp))
                                Text(text = "K", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = Color.White)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // ── Grid Cards (Row 1) ───────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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

            Spacer(Modifier.height(14.dp))

            // ── Grid Cards (Row 2) ───────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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

            Spacer(Modifier.height(28.dp))

            // ── Connect & Support Section (Single Adaptive Row) ─────────────
            Text(text = "Connect & Support", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textPrimary)
            Spacer(Modifier.height(16.dp))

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
                    onClick = { onOpenGithub?.invoke() ?: openUrl(context, githubUrl) }
                )
                SocialLinkButton(
                    label = "YouTube",
                    icon = Icons.Filled.PlayCircle,
                    brandColor = youtubeColor,
                    textColor = textSecondary,
                    onClick = { onOpenYoutube?.invoke() ?: openUrl(context, youtubeUrl) }
                )
                SocialLinkButton(
                    label = "Website",
                    icon = Icons.Filled.Language,
                    brandColor = websiteColor,
                    textColor = textSecondary,
                    onClick = { onOpenWebsite?.invoke() ?: openUrl(context, websiteUrl) }
                )
                SocialLinkButton(
                    label = "LinkedIn",
                    icon = Icons.Filled.Work,
                    brandColor = linkedinColor,
                    textColor = textSecondary,
                    onClick = { onOpenLinkedin?.invoke() ?: openUrl(context, linkedinUrl) }
                )
                SocialLinkButton(
                    label = "Support",
                    icon = Icons.Filled.Email,
                    brandColor = supportColor,
                    textColor = textSecondary,
                    onClick = { onOpenSupport?.invoke() ?: openSupportEmail(context, supportEmail) }
                )
            }

            Spacer(Modifier.height(24.dp))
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
    val iconShape = if (isDarkTheme) RoundedCornerShape(16.dp) else CircleShape

    Card(
        modifier = modifier
            .height(148.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDarkTheme) 0.dp else 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 18.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(iconShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = textPrimary
            )

            Spacer(Modifier.height(3.dp))

            Text(
                text = "($count)",
                fontSize = 12.sp,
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
                .size(48.dp)
                .clip(CircleShape)
                .background(brandColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = brandColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = label,
            fontSize = 10.sp,
            color = textColor,
            fontWeight = FontWeight.Medium
        )
    }
}

private fun openUrl(context: Context, url: String) {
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