/*
 * Project     : APK Extractor
 * File        : HomeScreen.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Widgets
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
    onBackupClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()

    // Adaptive color palette for Light & Dark mode
    val screenBg = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF6F8FD)
    val cardBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color.White
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val textSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    val bannerGradStart = if (isDark) Color(0xFF2832C2) else Color(0xFF3843E8)
    val bannerGradEnd = if (isDark) Color(0xFF164CB0) else Color(0xFF1E6BF3)

    // Stat Tile Icon Tints & Backgrounds
    val installedIconBg = if (isDark) Color(0xFF064E3B).copy(alpha = 0.5f) else Color(0xFFDFF8EC)
    val installedIconColor = if (isDark) Color(0xFF34D399) else Color(0xFF10B981)

    val systemIconBg = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.5f) else Color(0xFFE4EDFF)
    val systemIconColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF3B82F6)

    val extractedIconBg = if (isDark) Color(0xFF78350F).copy(alpha = 0.5f) else Color(0xFFFFF3DB)
    val extractedIconColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFF59E0B)

    val favoriteIconBg = if (isDark) Color(0xFF881337).copy(alpha = 0.5f) else Color(0xFFFFE8EC)
    val favoriteIconColor = if (isDark) Color(0xFFFB7185) else Color(0xFFF43F5E)

    val actionButtonBg = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFEFF4FE)
    val actionIconColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(
                            imageVector = Icons.Filled.Menu,
                            contentDescription = "Menu",
                            tint = textPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = "APK Extractor",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = textPrimary
                    )
                },
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = screenBg
                )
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
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(bannerGradStart, bannerGradEnd)
                        )
                    )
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
                        Text(
                            text = "Backup Your Apps",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Keep a safe copy of\nyour installed apps.",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Android APK Illustration Box
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF16A34A).copy(alpha = 0.95f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Android,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "A",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                                Icon(
                                    imageVector = Icons.Filled.VpnKey,
                                    contentDescription = null,
                                    tint = Color(0xFFFACC15),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "K",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // ── Grid Cards (Row 1) ───────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DashboardStatCard(
                    title = "Installed Apps",
                    count = installedCount,
                    icon = Icons.Filled.Folder,
                    iconBgColor = installedIconBg,
                    iconTint = installedIconColor,
                    cardBgColor = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenInstalled
                )
                DashboardStatCard(
                    title = "System Apps",
                    count = systemCount,
                    icon = Icons.Filled.Widgets,
                    iconBgColor = systemIconBg,
                    iconTint = systemIconColor,
                    cardBgColor = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSystem
                )
            }

            Spacer(Modifier.height(14.dp))

            // ── Grid Cards (Row 2) ───────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DashboardStatCard(
                    title = "Extracted Files",
                    count = extractedCount,
                    icon = Icons.Filled.Folder,
                    iconBgColor = extractedIconBg,
                    iconTint = extractedIconColor,
                    cardBgColor = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenExtracted
                )
                DashboardStatCard(
                    title = "Favorites",
                    count = favoritesCount,
                    icon = Icons.Filled.Favorite,
                    iconBgColor = favoriteIconBg,
                    iconTint = favoriteIconColor,
                    cardBgColor = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenFavorites
                )
            }

            Spacer(Modifier.height(28.dp))

            // ── Quick Actions Section ────────────────────────────────────────
            Text(
                text = "Quick Actions",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = textPrimary
            )

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickActionButton(
                    label = "Sort",
                    icon = Icons.Filled.SwapVert,
                    buttonBg = actionButtonBg,
                    iconColor = actionIconColor,
                    textColor = textSecondary,
                    onClick = { /* trigger sort */ }
                )
                QuickActionButton(
                    label = "Filter",
                    icon = Icons.Filled.FilterAlt,
                    buttonBg = actionButtonBg,
                    iconColor = actionIconColor,
                    textColor = textSecondary,
                    onClick = onOpenSearch
                )
                QuickActionButton(
                    label = "Multi Select",
                    icon = Icons.Filled.Edit,
                    buttonBg = actionButtonBg,
                    iconColor = actionIconColor,
                    textColor = textSecondary,
                    onClick = onOpenInstalled
                )
                QuickActionButton(
                    label = "Settings",
                    icon = Icons.Filled.Settings,
                    buttonBg = actionButtonBg,
                    iconColor = actionIconColor,
                    textColor = textSecondary,
                    onClick = { /* settings */ }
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(148.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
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
                    .clip(CircleShape)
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
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    buttonBg: Color,
    iconColor: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(buttonBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = label,
            fontSize = 11.sp,
            color = textColor,
            fontWeight = FontWeight.Medium
        )
    }
}