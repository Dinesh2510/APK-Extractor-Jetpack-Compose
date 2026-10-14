/*
 * Project     : APK Extractor
 * File        : AppListScreen.kt
 * Module      : com.app.apkextractor.ui.screens
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Deselect
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.app.apkextractor.data.AppFilterTab
import com.app.apkextractor.data.InstalledAppUi
import com.app.apkextractor.data.SortOption
import com.app.apkextractor.ui.components.AppIconImage
import com.app.apkextractor.ui.components.EmptyState
import com.app.apkextractor.ui.theme.ApkColors
import com.app.apkextractor.ui.theme.ApkExtractorTheme
import com.app.apkextractor.ui.theme.scaledDp
import com.app.apkextractor.ui.theme.scaledSp
import com.app.apkextractor.utils.AppHaptic
import com.app.apkextractor.utils.rememberHapticController
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.launch

private val SwipeGreen = Color(0xFF2E7D32)
private val SwipeRed = Color(0xFFE53935)
private val SplitBadgeColor = Color(0xFF8E24AA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstalledAppsScreen(
    apps: ImmutableList<InstalledAppUi>,
    sortOption: SortOption,
    initialFilterTab: AppFilterTab = AppFilterTab.ALL,
    onSortOptionChange: (SortOption) -> Unit,
    onBack: () -> Unit,
    onAppClick: (InstalledAppUi) -> Unit,
    onExtract: (List<InstalledAppUi>) -> Unit,
    onToggleFavorite: (InstalledAppUi) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var filterTab by remember(initialFilterTab) { mutableStateOf(initialFilterTab) }
    var showSortSheet by remember { mutableStateOf(false) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var showSplitNote by remember { mutableStateOf(true) }

    var selectedPackages by remember { mutableStateOf<PersistentSet<String>>(persistentSetOf()) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Intercept back button when multi-select mode is active
    BackHandler(enabled = multiSelectMode) {
        multiSelectMode = false
        selectedPackages = persistentSetOf()
    }

    val filteredApps by remember(apps, searchQuery, filterTab, sortOption) {
        derivedStateOf {
            val queryTrimmed = searchQuery.trim()
            apps
                .asSequence()
                .filter { app ->
                    if (queryTrimmed.isEmpty()) true
                    else app.appName.contains(queryTrimmed, ignoreCase = true) ||
                            app.packageName.contains(queryTrimmed, ignoreCase = true)
                }
                .filter { app ->
                    when (filterTab) {
                        AppFilterTab.ALL -> true
                        AppFilterTab.USER -> !app.isSystemApp
                        AppFilterTab.SYSTEM -> app.isSystemApp
                        AppFilterTab.SPLIT -> app.isSplit
                    }
                }
                .let { seq ->
                    when (sortOption) {
                        SortOption.NAME_ASC -> seq.sortedBy { it.appName.lowercase() }
                        SortOption.NAME_DESC -> seq.sortedByDescending { it.appName.lowercase() }
                        SortOption.SIZE_LARGEST -> seq.sortedByDescending { it.sizeBytes }
                        SortOption.SIZE_SMALLEST -> seq.sortedBy { it.sizeBytes }
                        SortOption.RECENTLY_INSTALLED -> seq
                    }
                }
                .toPersistentList()
        }
    }

    // Determine if all filtered apps are currently selected
    val areAllSelected by remember(filteredApps, selectedPackages) {
        derivedStateOf {
            filteredApps.isNotEmpty() && filteredApps.all { it.packageName in selectedPackages }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = {
                            if (multiSelectMode) {
                                multiSelectMode = false
                                selectedPackages = persistentSetOf()
                            } else {
                                onBack()
                            }
                        }) {
                            Icon(
                                imageVector = if (multiSelectMode) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (multiSelectMode) "Cancel Selection" else "Back"
                            )
                        }
                    },
                    title = {
                        if (showSearch) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search apps...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.scaledDp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                )
                            )
                        } else if (multiSelectMode) {
                            Text(
                                text = "${selectedPackages.size} of ${filteredApps.size} selected",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.scaledSp
                            )
                        } else {
                            val titleText = when (filterTab) {
                                AppFilterTab.USER -> "User Apps (${filteredApps.size})"
                                AppFilterTab.SYSTEM -> "System Apps (${filteredApps.size})"
                                AppFilterTab.SPLIT -> "Split APKs (${filteredApps.size})"
                                AppFilterTab.ALL -> "Installed Apps (${filteredApps.size})"
                            }
                            Text(titleText, fontWeight = FontWeight.Bold, fontSize = 17.scaledSp)
                        }
                    },
                    actions = {
                        // 1. Filter / Sort Icon right at the top bar
                        IconButton(onClick = { showSortSheet = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort and Filter",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Search Toggle Icon
                        IconButton(onClick = {
                            showSearch = !showSearch
                            if (!showSearch) searchQuery = ""
                        }) {
                            Icon(
                                imageVector = if (showSearch) Icons.Filled.Close else Icons.Filled.Search,
                                contentDescription = "Search"
                            )
                        }

                        // 2. Select All / Deselect All Action (When multiSelectMode is active)
                        if (multiSelectMode) {
                            IconButton(onClick = {
                                selectedPackages = if (areAllSelected) {
                                    persistentSetOf()
                                } else {
                                    filteredApps.map { it.packageName }.toPersistentSet()
                                }
                            }) {
                                Icon(
                                    imageVector = if (areAllSelected) Icons.Filled.Deselect else Icons.Filled.SelectAll,
                                    contentDescription = if (areAllSelected) "Deselect All" else "Select All",
                                    tint = ApkColors.AccentBlue
                                )
                            }
                        }

                        // Multi-select Mode toggle
                        IconButton(onClick = {
                            multiSelectMode = !multiSelectMode
                            selectedPackages = persistentSetOf()
                        }) {
                            Icon(
                                imageVector = Icons.Filled.CheckBox,
                                contentDescription = "Multi Select",
                                tint = if (multiSelectMode) ApkColors.AccentBlue else LocalContentColor.current
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )

                // Horizontally scrollable chip row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.scaledDp, vertical = 6.scaledDp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.scaledDp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChipItem("All", filterTab == AppFilterTab.ALL) { filterTab = AppFilterTab.ALL }
                    FilterChipItem("User Apps", filterTab == AppFilterTab.USER) { filterTab = AppFilterTab.USER }
                    FilterChipItem("System Apps", filterTab == AppFilterTab.SYSTEM) { filterTab = AppFilterTab.SYSTEM }
                    FilterChipItem("Split APKs", filterTab == AppFilterTab.SPLIT) { filterTab = AppFilterTab.SPLIT }
                }

                // Split APKs Explanation Banner
                if (filterTab == AppFilterTab.SPLIT && showSplitNote) {
                    SplitInfoNote(onDismiss = { showSplitNote = false })
                }

                if (!multiSelectMode) {
                    Text(
                        text = "Swipe right to add  • Swipe left to remove",
                        fontSize = 11.scaledSp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.scaledDp, vertical = 4.scaledDp)
                    )
                }
            }
        },
        bottomBar = {
            if (multiSelectMode && selectedPackages.isNotEmpty()) {
                Button(
                    onClick = {
                        onExtract(apps.filter { it.packageName in selectedPackages })
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.scaledDp)
                        .height(52.scaledDp),
                    shape = RoundedCornerShape(16.scaledDp),
                    colors = ButtonDefaults.buttonColors(containerColor = ApkColors.AccentBlue)
                ) {
                    Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(18.scaledDp))
                    Spacer(Modifier.width(8.scaledDp))
                    Text("Extract (${selectedPackages.size})", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (filteredApps.isEmpty()) {
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                EmptyState(
                    icon = Icons.Filled.SearchOff,
                    title = "No apps found",
                    subtitle = if (searchQuery.isNotEmpty()) "Try a different search term." else "No apps match this filter."
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                items(
                    items = filteredApps,
                    key = { it.packageName },
                    contentType = { "app_row" }
                ) { app ->
                    val isSelected = app.packageName in selectedPackages

                    SwipeableAppRow(
                        app = app,
                        multiSelectMode = multiSelectMode,
                        isSelected = isSelected,
                        onClick = {
                            if (multiSelectMode) {
                                selectedPackages = if (isSelected) {
                                    selectedPackages.remove(app.packageName)
                                } else {
                                    selectedPackages.add(app.packageName)
                                }
                            } else {
                                onAppClick(app)
                            }
                        },
                        onLongPress = {
                            multiSelectMode = true
                            selectedPackages = selectedPackages.add(app.packageName)
                        },
                        onFavoriteToggled = {
                            onToggleFavorite(app)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = if (!app.isFavorite) "Added ${app.appName} to Favorites"
                                    else "Removed ${app.appName} from Favorites",
                                    actionLabel = "Undo",
                                    withDismissAction = true,
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onToggleFavorite(app)
                                }
                            }
                        }
                    )
                }
                item(key = "bottom_spacer", contentType = "spacer") {
                    Spacer(Modifier.height(80.scaledDp))
                }
            }
        }
    }

    if (showSortSheet) {
        ModalBottomSheet(onDismissRequest = { showSortSheet = false }) {
            Column(modifier = Modifier.padding(16.scaledDp)) {
                Text(
                    text = "Sort Apps By",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.scaledSp,
                    modifier = Modifier.padding(bottom = 12.scaledDp)
                )
                SortOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSortOptionChange(option)
                                showSortSheet = false
                            }
                            .padding(vertical = 12.scaledDp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = sortOption == option,
                            onClick = {
                                onSortOptionChange(option)
                                showSortSheet = false
                            }
                        )
                        Spacer(Modifier.width(8.scaledDp))
                        Text(option.label, fontSize = 14.scaledSp)
                    }
                }
                Spacer(Modifier.height(12.scaledDp))
            }
        }
    }
}

@Composable
private fun SplitInfoNote(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.scaledDp, vertical = 6.scaledDp)
            .clip(RoundedCornerShape(12.scaledDp))
            .background(SplitBadgeColor.copy(alpha = 0.08f))
            .padding(12.scaledDp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.scaledDp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Split info",
                tint = SplitBadgeColor,
                modifier = Modifier.size(20.scaledDp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "What does 'SPLIT' mean?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.scaledSp,
                    color = SplitBadgeColor
                )
                Spacer(Modifier.height(2.scaledDp))
                Text(
                    text = "Split APKs (Android App Bundles) are broken into base and configuration APKs (ABI, density, language). To install or share these apps on another device, all split pieces must be packaged together (.apks / .xapk / .zip).",
                    fontSize = 11.scaledSp,
                    lineHeight = 15.scaledSp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(20.scaledDp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.scaledDp)
                )
            }
        }
    }
}

@Composable
private fun FilterChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.scaledSp) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ApkColors.AccentBlue,
            selectedLabelColor = Color.White
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableAppRow(
    app: InstalledAppUi,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onFavoriteToggled: () -> Unit
) {
    if (multiSelectMode) {
        AppRow(app, multiSelectMode = true, isSelected = isSelected, onClick = onClick, onLongPress = onLongPress)
        return
    }

    val haptics = rememberHapticController()
    val currentApp by rememberUpdatedState(app)
    val currentOnToggle by rememberUpdatedState(onFavoriteToggled)

    var pendingAction by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.StartToEnd && !currentApp.isFavorite) {
                pendingAction = true
            } else if (value == SwipeToDismissBoxValue.EndToStart && currentApp.isFavorite) {
                pendingAction = true
            }
            false
        }
    )

    LaunchedEffect(pendingAction) {
        if (pendingAction) {
            kotlinx.coroutines.delay(250)
            currentOnToggle()
            pendingAction = false
        }
    }

    val willTrigger = dismissState.targetValue != SwipeToDismissBoxValue.Settled
    LaunchedEffect(willTrigger) {
        if (willTrigger) haptics.trigger(AppHaptic.GestureEnd)
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.scaledDp, vertical = 2.scaledDp)
            .clip(RoundedCornerShape(16.scaledDp)),
        backgroundContent = {
            SwipeActionBackground(
                direction = dismissState.dismissDirection,
                willTrigger = willTrigger,
                isFavorite = app.isFavorite
            )
        },
        content = {
            AppRow(
                app = app,
                multiSelectMode = false,
                isSelected = isSelected,
                onClick = onClick,
                onLongPress = onLongPress
            )
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeActionBackground(
    direction: SwipeToDismissBoxValue,
    willTrigger: Boolean,
    isFavorite: Boolean
) {
    val isAdd = direction == SwipeToDismissBoxValue.StartToEnd
    val alignment = if (isAdd) Alignment.CenterStart else Alignment.CenterEnd

    val targetColor = when {
        direction == SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        isAdd && !isFavorite -> SwipeGreen
        !isAdd && isFavorite -> SwipeRed
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }

    val animatedBgColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "SwipeBgColor"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (willTrigger) 1.2f else 0.9f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "SwipeIconScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBgColor)
            .padding(horizontal = 24.scaledDp),
        contentAlignment = alignment
    ) {
        if ((isAdd && !isFavorite) || (!isAdd && isFavorite)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.scaledDp),
                modifier = Modifier.scale(iconScale)
            ) {
                val icon = if (isAdd) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder
                val contentColor = Color.White
                val text = if (isAdd) "Add Favorite" else "Remove"

                if (!isAdd) {
                    Text(text, color = contentColor, fontWeight = FontWeight.Bold, fontSize = 12.scaledSp)
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.scaledDp)
                )
                if (isAdd) {
                    Text(text, color = contentColor, fontWeight = FontWeight.Bold, fontSize = 12.scaledSp)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRow(
    app: InstalledAppUi,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(horizontal = 14.scaledDp, vertical = 12.scaledDp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconImage(
            packageName = app.packageName,
            fallbackLetter = app.iconLetter,
            fallbackColor = app.iconBg1,
            size = 48.scaledDp
        )

        Spacer(Modifier.width(14.scaledDp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.appName,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.scaledSp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.scaledDp))
            Text(
                text = "${app.versionName} • ${app.sizeLabel}",
                fontSize = 12.scaledSp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Split indicator at the end of the item across all tabs
        if (app.isSplit) {
            SplitBadgeIndicator(modifier = Modifier.padding(horizontal = 6.scaledDp))
        }

        // Favorite Heart Icon
        AnimatedVisibility(
            visible = !multiSelectMode && app.isFavorite,
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = fadeOut() + scaleOut(targetScale = 0.6f)
        ) {
            Box(
                modifier = Modifier
                    .padding(start = 6.scaledDp)
                    .size(32.scaledDp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Favorite",
                    tint = ApkColors.FavoriteRed,
                    modifier = Modifier.size(18.scaledDp)
                )
            }
        }

        // Multi-Select Checkbox
        if (multiSelectMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onClick() },
                modifier = Modifier.padding(start = 8.scaledDp)
            )
        }
    }
}

@Composable
private fun SplitBadgeIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.scaledDp))
            .background(Color(0xFF8E24AA).copy(alpha = 0.12f))
            .padding(horizontal = 7.scaledDp, vertical = 3.scaledDp)
    ) {
        Text(
            text = "Split",
            fontSize = 10.scaledSp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF8E24AA),
            letterSpacing = 0.5.scaledSp
        )
    }
}

// ============================================================================
// DUMMY DATA & PREVIEWS (EASY TO REMOVE IN THE FUTURE)
// Everything below this line can be deleted without breaking the screen.
// ============================================================================

private val PreviewDummyApps = persistentListOf(
    InstalledAppUi(
        packageName = "com.whatsapp",
        appName = "WhatsApp Messenger",
        versionName = "v2.24.12.7",
        sizeLabel = "42.8 MB",
        sizeBytes = 44879052L,
        isSystemApp = false,
        isFavorite = true,
        isSplit = false,
        iconBg1 = Color(0xFF25D366),
        iconLetter = "W"
    ),
    InstalledAppUi(
        packageName = "com.spotify.music",
        appName = "Spotify: Music and Podcasts",
        versionName = "v8.9.74",
        sizeLabel = "58.5 MB",
        sizeBytes = 61341696L,
        isSystemApp = false,
        isFavorite = false,
        isSplit = true,
        iconBg1 = Color(0xFF1DB954),
        iconLetter = "S"
    ),
    InstalledAppUi(
        packageName = "com.google.android.youtube",
        appName = "YouTube",
        versionName = "v19.34.42",
        sizeLabel = "132.4 MB",
        sizeBytes = 138831462L,
        isSystemApp = true,
        isFavorite = true,
        isSplit = true,
        iconBg1 = Color(0xFFFF0000),
        iconLetter = "Y"
    ),
    InstalledAppUi(
        packageName = "org.telegram.messenger",
        appName = "Telegram",
        versionName = "v10.14.5",
        sizeLabel = "72.1 MB",
        sizeBytes = 75602944L,
        isSystemApp = false,
        isFavorite = false,
        isSplit = false,
        iconBg1 = Color(0xFF29A9EB),
        iconLetter = "T"
    ),
    InstalledAppUi(
        packageName = "com.android.settings",
        appName = "Settings",
        versionName = "v14.0",
        sizeLabel = "18.3 MB",
        sizeBytes = 19188940L,
        isSystemApp = true,
        isFavorite = false,
        isSplit = false,
        iconBg1 = Color(0xFF607D8B),
        iconLetter = "S"
    )
)

// ── 1. Phone Previews ─────────────────────────────────────────
@Preview(name = "1. Phone - Dark Theme", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewInstalledAppsPhoneDark() {
    ApkExtractorTheme(darkTheme = true) {
        InstalledAppsScreen(
            apps = PreviewDummyApps,
            sortOption = SortOption.NAME_ASC,
            onSortOptionChange = {},
            onBack = {},
            onAppClick = {},
            onExtract = {},
            onToggleFavorite = {}
        )
    }
}

@Preview(name = "2. Phone - Light Theme", device = Devices.PHONE, showBackground = true)
@Composable
private fun PreviewInstalledAppsPhoneLight() {
    ApkExtractorTheme(darkTheme = false) {
        InstalledAppsScreen(
            apps = PreviewDummyApps,
            sortOption = SortOption.NAME_ASC,
            onSortOptionChange = {},
            onBack = {},
            onAppClick = {},
            onExtract = {},
            onToggleFavorite = {}
        )
    }
}

// ── 2. Tablet Preview ─────────────────────────────────────────
@Preview(name = "3. Tablet 10-inch - Dark", device = Devices.TABLET, showBackground = true)
@Composable
private fun PreviewInstalledAppsTabletDark() {
    ApkExtractorTheme(darkTheme = true) {
        InstalledAppsScreen(
            apps = PreviewDummyApps,
            sortOption = SortOption.NAME_ASC,
            onSortOptionChange = {},
            onBack = {},
            onAppClick = {},
            onExtract = {},
            onToggleFavorite = {}
        )
    }
}

// ── 3. Android TV Preview ─────────────────────────────────────
@Preview(name = "4. Android TV 1080p - Dark", device = Devices.TV_1080p, showBackground = true)
@Composable
private fun PreviewInstalledAppsTvDark() {
    ApkExtractorTheme(darkTheme = true) {
        InstalledAppsScreen(
            apps = PreviewDummyApps,
            sortOption = SortOption.NAME_ASC,
            onSortOptionChange = {},
            onBack = {},
            onAppClick = {},
            onExtract = {},
            onToggleFavorite = {}
        )
    }
}

// ── 4. Foldable Preview ───────────────────────────────────────
@Preview(name = "5. Foldable Screen - Dark", device = Devices.FOLDABLE, showBackground = true)
@Composable
private fun PreviewInstalledAppsFoldableDark() {
    ApkExtractorTheme(darkTheme = true) {
        InstalledAppsScreen(
            apps = PreviewDummyApps,
            sortOption = SortOption.NAME_ASC,
            onSortOptionChange = {},
            onBack = {},
            onAppClick = {},
            onExtract = {},
            onToggleFavorite = {}
        )
    }
}