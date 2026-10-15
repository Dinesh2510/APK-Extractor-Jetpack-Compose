/*
 * Project     : APK Extractor
 * File        : AppNavGraph.kt
 * Module      : com.app.apkextractor.nav
 *
 * Copyright © 2026 Dinesh. All Rights Reserved.
 * SPDX-License-Identifier: Apache-2.0
 */

package com.app.apkextractor.nav

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.app.apkextractor.data.AppFilterTab
import com.app.apkextractor.data.ExtractionUiState
import com.app.apkextractor.ui.screens.*
import com.app.apkextractor.viewmodel.ApkExtractorViewModel
import kotlinx.coroutines.launch

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val PERMISSION = "permission"
    const val PERMISSION_DENIED = "permission_denied"
    const val HOME = "home"
    const val INSTALLED_APPS = "installed_apps"
    const val APP_DETAILS = "app_details"
    const val EXTRACTION_PROGRESS = "extraction_progress"
    const val EXTRACTED_FILES = "extracted_files"
    const val FAVORITES = "favorites"
    const val HISTORY = "history"
    const val NOTIFICATIONS = "notifications"
    const val PRIVACY = "privacy"
    const val ABOUT = "about"
    const val CHOOSE_FOLDER = "choose_folder"
    const val SETTINGS = "settings"
}

private const val TRANSITION_DURATION = 320

@Composable
fun AppNavGraph(
    viewModel: ApkExtractorViewModel,
    onPickFolder: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val allApps by viewModel.allApps.collectAsState()
    val selectedApp by viewModel.selectedApp.collectAsState()
    val extractionState by viewModel.extractionState.collectAsState()
    val extractedFiles by viewModel.extractedFiles.collectAsState()
    val showSystemApps by viewModel.showSystemApps.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val extractionFolderLabel by viewModel.extractionFolderLabel.collectAsState()
    val extractionFolderUri by viewModel.extractionFolderUri.collectAsState()
    val onboardingSeen by viewModel.onboardingSeen.collectAsState()
    val permissionHandled by viewModel.permissionHandled.collectAsState()
    val historyEntities by viewModel.extractionHistory.collectAsState()
    val favoriteApps by viewModel.favoriteApps.collectAsState()

    // Track current route for drawer gestures
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val gesturesEnabled = currentRoute == Routes.HOME

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = {
            AppDrawerContent(selectedRoute = "home") { route ->
                scope.launch { drawerState.close() }
                when (route) {
                    "installed" -> navController.navigate("${Routes.INSTALLED_APPS}?filter=${AppFilterTab.USER.name}")
                    "system" -> navController.navigate("${Routes.INSTALLED_APPS}?filter=${AppFilterTab.SYSTEM.name}")
                    "extracted" -> { viewModel.refreshExtractedFiles(); navController.navigate(Routes.EXTRACTED_FILES) }
                    "favorites" -> navController.navigate(Routes.FAVORITES)
                    "settings" -> navController.navigate(Routes.SETTINGS)
                    "home" -> navController.navigate(Routes.HOME)
                    "rate" -> { /* open Play Store listing */ }
                    "share_app" -> { /* ACTION_SEND app link */ }
                    "more_apps" -> { /* developer's Play Store page */ }
                }
            }
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),

            // Forward: New screen slides in from Right -> Left, old screen slides Left -> offscreen
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(TRANSITION_DURATION, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(TRANSITION_DURATION))
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(TRANSITION_DURATION, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(TRANSITION_DURATION))
            },

            // Backward: Previous screen slides back in from Left -> Right, current screen slides offscreen Right
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(TRANSITION_DURATION, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(TRANSITION_DURATION))
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(TRANSITION_DURATION, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(TRANSITION_DURATION))
            }
        ) {

            composable(
                route = Routes.SPLASH,
                exitTransition = { fadeOut(animationSpec = tween(400)) }
            ) {
                SplashScreen(onFinished = {
                    val next = when {
                        !onboardingSeen -> Routes.ONBOARDING
                        !permissionHandled -> Routes.PERMISSION
                        else -> Routes.HOME
                    }
                    navController.navigate(next) { popUpTo(Routes.SPLASH) { inclusive = true } }
                })
            }

            composable(Routes.ONBOARDING) {
                OnboardingScreen(onDone = {
                    viewModel.setOnboardingSeen()
                    navController.navigate(Routes.PERMISSION) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                })
            }

            composable(Routes.PERMISSION) {
                PermissionScreen(
                    folderUri = extractionFolderUri,
                    onGrant = { onPickFolder() },
                    onProceed = {
                        viewModel.setPermissionHandled()
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.PERMISSION) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.PERMISSION_DENIED) {
                PermissionDeniedScreen(
                    onOpenSettings = {
                        viewModel.setPermissionHandled()
                        navController.navigate(Routes.HOME) { popUpTo(Routes.PERMISSION) { inclusive = true } }
                    },
                    onRetry = { navController.popBackStack() }
                )
            }

            composable(Routes.HOME) {
                HomeDashboardScreen(
                    installedCount = allApps.count { !it.isSystemApp },
                    systemCount = allApps.count { it.isSystemApp },
                    extractedCount = extractedFiles.size,
                    favoritesCount = allApps.count { it.isFavorite },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onOpenSearch = { navController.navigate("${Routes.INSTALLED_APPS}?filter=${AppFilterTab.ALL.name}") },
                    onOpenInstalled = { navController.navigate("${Routes.INSTALLED_APPS}?filter=${AppFilterTab.USER.name}") },
                    onOpenSystem = { navController.navigate("${Routes.INSTALLED_APPS}?filter=${AppFilterTab.SYSTEM.name}") },
                    onOpenExtracted = { viewModel.refreshExtractedFiles(); navController.navigate(Routes.EXTRACTED_FILES) },
                    onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                    onBackupClick = { navController.navigate("${Routes.INSTALLED_APPS}?filter=${AppFilterTab.USER.name}") }
                )
            }

            composable(
                route = "${Routes.INSTALLED_APPS}?filter={filter}",
                arguments = listOf(
                    navArgument("filter") {
                        type = NavType.StringType
                        defaultValue = AppFilterTab.ALL.name
                    }
                )
            ) { backStackEntry ->
                val filterArg = backStackEntry.arguments?.getString("filter") ?: AppFilterTab.ALL.name
                val initialFilter = try {
                    AppFilterTab.valueOf(filterArg)
                } catch (e: Exception) {
                    AppFilterTab.ALL
                }

                InstalledAppsScreen(
                    apps = allApps,
                    sortOption = sortOption,
                    initialFilterTab = initialFilter,
                    onSortOptionChange = { viewModel.setSortOption(it) },
                    onBack = { navController.popBackStack() },
                    onAppClick = { app ->
                        viewModel.selectApp(app)
                        navController.navigate(Routes.APP_DETAILS)
                    },
                    onToggleFavorite = { app ->
                        viewModel.toggleFavorite(app.packageName)
                    },
                    onExtract = { apps ->
                        if (extractionFolderUri == null) {
                            onPickFolder()
                        } else {
                            viewModel.extractApps(apps, android.net.Uri.parse(extractionFolderUri))
                            navController.navigate(Routes.EXTRACTION_PROGRESS)
                        }
                    }
                )
            }

            composable(Routes.APP_DETAILS) {
                selectedApp?.let { app ->
                    AppDetailsScreen(
                        app = app,
                        extractedFiles = extractedFiles, // Live list to check extraction status
                        onBack = { navController.popBackStack() },
                        onExtract = {
                            if (extractionFolderUri == null) {
                                onPickFolder()
                            } else {
                                viewModel.extractApps(listOf(app), android.net.Uri.parse(extractionFolderUri))
                                navController.navigate(Routes.EXTRACTION_PROGRESS)
                            }
                        },
                        onOpenApp = { viewModel.openApp(app.packageName) },
                        onToggleFavorite = { viewModel.toggleFavorite(app.packageName) },
                        onUninstall = { viewModel.uninstallApp(app.packageName); navController.popBackStack() }
                    )
                }
            }

            composable(Routes.EXTRACTION_PROGRESS) {
                when (val state = extractionState) {
                    // ── Single in progress ──
                    is ExtractionUiState.InProgress -> ExtractionProgressScreen(
                        appName = state.currentAppName,
                        versionName = state.currentVersion,
                        progressPercent = state.progressPercent,
                        iconBg = state.iconBg1,
                        packageName = state.packageName ?: selectedApp?.packageName,
                        onCancel = { viewModel.resetExtractionState(); navController.popBackStack() }
                    )

                    // ── Batch in progress (Matches your screenshot) ──
                    is ExtractionUiState.BatchInProgress -> BatchExtractionProgressScreen(
                        state = state,
                        onCancel = { viewModel.resetExtractionState(); navController.popBackStack() }
                    )

                    // ── Single success ──
                    is ExtractionUiState.Success -> ExtractionSuccessScreen(
                        extractedFile = state.extractedApp,
                        folderUri = extractionFolderUri,
                        savedPath = state.savedPath,
                        onOpenFolder = {
                            viewModel.resetExtractionState()
                            navController.navigate(Routes.EXTRACTED_FILES) { popUpTo(Routes.HOME) }
                        },
                        onShare = {
                            val match = extractedFiles.find { it.first.packageName == state.extractedApp.packageName }
                            if (match != null) {
                                viewModel.shareApk(match.second)
                            } else {
                                shareExtractedFile(context, state.extractedApp)
                            }
                        },
                        onDone = {
                            viewModel.resetExtractionState()
                            navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                        }
                    )

                    // ── Batch complete ──
                    is ExtractionUiState.BatchComplete -> BatchExtractionCompleteScreen(
                        state = state,
                        onOpenFolder = {
                            viewModel.resetExtractionState()
                            navController.navigate(Routes.EXTRACTED_FILES) { popUpTo(Routes.HOME) }
                        },
                        onDone = {
                            viewModel.resetExtractionState()
                            navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                        }
                    )

                    // ── Single failed ──
                    is ExtractionUiState.Failed -> ExtractionFailedScreen(
                        appName = state.appName,
                        reason = state.reason,
                        onRetry = { navController.popBackStack() },
                        onCancel = {
                            viewModel.resetExtractionState()
                            navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                        }
                    )
                    ExtractionUiState.Idle -> { }
                }
            }

            composable(Routes.EXTRACTED_FILES) {
                val extractedFiles by viewModel.extractedFiles.collectAsState()
                val isLoadingExtracted by viewModel.isLoadingExtracted.collectAsState()

                ExtractedFilesScreenReal(
                    files = extractedFiles,
                    isLoading = isLoadingExtracted,
                    onBack = { navController.popBackStack() },
                    onShare = { uri -> viewModel.shareApk(uri) },
                    onInstall = { uri, name -> viewModel.installApk(uri, name) },
                    onDelete = { uri -> viewModel.deleteExtractedFile(uri) },
                    onDeleteMultiple = { uris -> viewModel.deleteMultipleExtractedFiles(uris) }
                )
            }

            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    favorites = favoriteApps,
                    onBack = { navController.popBackStack() },
                    onAppClick = { app -> viewModel.selectApp(app); navController.navigate(Routes.APP_DETAILS) },
                    onUnfavorite = { app -> viewModel.toggleFavorite(app.packageName) }
                )
            }

            composable(Routes.HISTORY) {
                ExtractionHistoryScreen(
                    historyEntries = historyEntities.map { "${it.fileName}|${it.appName}|${it.sizeLabel}|${it.dateLabel}" },
                    onBack = { navController.popBackStack() },
                    onClearHistory = { viewModel.clearHistory() }
                )
            }

            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(notifications = emptyList(), onBack = { navController.popBackStack() })
            }

            composable(Routes.PRIVACY) {
                PrivacyPolicyScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.ABOUT) {
                AboutAppScreen(versionName = "1.0.0", onBack = { navController.popBackStack() })
            }

            composable(Routes.CHOOSE_FOLDER) {
                ChooseFolderScreen(
                    currentFolderLabel = extractionFolderLabel,
                    onBack = { navController.popBackStack() },
                    onChooseFolder = onPickFolder
                )
            }

            composable(Routes.SETTINGS) {
                val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
                val notifyVibration by viewModel.notifyVibration.collectAsState()

                SettingsScreen(
                    extractionFolder = extractionFolderLabel,
                    sortOption = sortOption,
                    onSortOptionChange = { viewModel.setSortOption(it) },
                    showSystemApps = showSystemApps,
                    onToggleSystemApps = { viewModel.setShowSystemApps(it) },
                    themeMode = themeMode,
                    onThemeModeChange = { viewModel.setThemeMode(it) },
                    notificationsEnabled = notificationsEnabled,
                    onToggleNotifications = { viewModel.setNotificationsEnabled(it) },
                    notificationVibration = notifyVibration,
                    onToggleNotificationVibration = { viewModel.setNotifyVibration(it) },
                    onBack = { navController.popBackStack() },
                    onChooseFolder = { navController.navigate(Routes.CHOOSE_FOLDER) },
                    onCheckUpdates = { },
                    onPrivacyPolicy = { navController.navigate(Routes.PRIVACY) },
                    onAboutApp = { navController.navigate(Routes.ABOUT) }
                )
            }
        }
    }
}