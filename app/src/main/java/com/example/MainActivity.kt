package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.download.DownloadNotifications
import com.example.domain.model.DownloadStatus
import com.example.ui.navigation.NavRoutes
import com.example.ui.navigation.TopTab
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PhotoViewerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.InstaOneTheme
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.InstaOneViewModel
import com.example.ui.viewmodel.UiEvent

class MainActivity : ComponentActivity() {

    private val viewModel: InstaOneViewModel by viewModels {
        val container = (application as InstaOneApp).container
        InstaOneViewModel.Factory(
            mediaRepository = container.mediaRepository,
            downloadRepository = container.downloadRepository,
            oAuthManager = container.oAuthManager,
            settingsPreferences = container.settingsPreferences
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        handleIncomingIntent(intent)

        setContent {
            InstaOneTheme {
                InstaOneRootApp(
                    viewModel = viewModel,
                    openDownloadsOnStart = intent?.getBooleanExtra(
                        DownloadNotifications.EXTRA_OPEN_DOWNLOADS,
                        false
                    ) == true
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme.equals("instaone", ignoreCase = true) &&
            data.host.equals("oauth", ignoreCase = true)
        ) {
            viewModel.handleOAuthCallback(data)
        }
    }
}

@Composable
private fun InstaOneRootApp(
    viewModel: InstaOneViewModel,
    openDownloadsOnStart: Boolean
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allDownloads by viewModel.allDownloads.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val downloadsById = remember(allDownloads) { allDownloads.associateBy { it.mediaId } }
    val activeDownloadCount = remember(allDownloads) {
        allDownloads.count { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
    }

    // Request POST_NOTIFICATIONS gracefully on Android 13+ (API 33+)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* If denied, downloads still run cleanly without system toast interruptions. */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Zero-permission Android Photo Picker for importing user-owned local photos/videos
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalMedia(uri)
        }
    }

    LaunchedEffect(openDownloadsOnStart) {
        if (openDownloadsOnStart) {
            navController.navigate(NavRoutes.DOWNLOADS) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Snackbar -> snackbarHostState.showSnackbar(event.message)
                is UiEvent.OpenMediaViewer -> {
                    val route = if (event.isVideo) {
                        NavRoutes.videoPlayer(event.mediaId)
                    } else {
                        NavRoutes.photoViewer(event.mediaId)
                    }
                    navController.navigate(route)
                }
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = TopTab.entries.any { it.route == currentRoute }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val isWideScreen = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWideScreen && showTopLevelNav) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = TextPrimary,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    TopTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                TabIcon(
                                    tab = tab,
                                    selected = selected,
                                    activeDownloadCount = activeDownloadCount
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = SoftLavender,
                                selectedTextColor = TextPrimary,
                                indicatorColor = ObsidianSurfaceHigh,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = ObsidianVoid,
                contentWindowInsets = WindowInsets.navigationBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isWideScreen && showTopLevelNav) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            tonalElevation = 0.dp
                        ) {
                            TopTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        TabIcon(
                                            tab = tab,
                                            selected = selected,
                                            activeDownloadCount = activeDownloadCount
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SoftLavender,
                                        selectedTextColor = TextPrimary,
                                        indicatorColor = ObsidianSurfaceHigh,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = NavRoutes.HOME,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(NavRoutes.HOME) {
                        HomeScreen(
                            uiState = uiState,
                            downloadsById = downloadsById,
                            onConnectClick = { viewModel.onConnectInstagramClicked(context) },
                            onRefreshClick = { viewModel.refreshFeed() },
                            onDownloadOrOpen = { item, record ->
                                viewModel.onDownloadOrOpenClicked(item, record)
                            },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onMediaTap = { item, record ->
                                if (record?.status == DownloadStatus.COMPLETED) {
                                    navController.navigate(
                                        if (record.isVideo) NavRoutes.videoPlayer(record.mediaId)
                                        else NavRoutes.photoViewer(record.mediaId)
                                    )
                                } else {
                                    navController.navigate(NavRoutes.photoViewer(item.id))
                                }
                            },
                            contentPadding = innerPadding
                        )
                    }

                    composable(NavRoutes.EXPLORE) {
                        ExploreScreen(
                            items = uiState.feedItems,
                            downloadsById = downloadsById,
                            isWideScreen = isWideScreen,
                            onDownloadOrOpen = { item, record ->
                                viewModel.onDownloadOrOpenClicked(item, record)
                            },
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onImportOwnMedia = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            contentPadding = innerPadding
                        )
                    }

                    composable(NavRoutes.DOWNLOADS) {
                        DownloadsScreen(
                            allDownloads = allDownloads,
                            onOpenRecord = { record ->
                                navController.navigate(
                                    if (record.isVideo) NavRoutes.videoPlayer(record.mediaId)
                                    else NavRoutes.photoViewer(record.mediaId)
                                )
                            },
                            onRetryRecord = { viewModel.retryDownload(it) },
                            onCancelRecord = { viewModel.cancelDownload(it) },
                            onDeleteRecord = { viewModel.deleteDownload(it) },
                            onNoGalleryApp = {
                                viewModel.showMessage(context.getString(R.string.status_no_gallery_app))
                            },
                            onBrowseHome = { navigateToTab(NavRoutes.HOME) },
                            contentPadding = innerPadding
                        )
                    }

                    composable(NavRoutes.SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            settings = settings,
                            onConnectClick = { viewModel.onConnectInstagramClicked(context) },
                            onLogoutClick = { viewModel.logout() },
                            onDisconnectClick = { viewModel.requestDisconnectAccount() },
                            onToggleOriginalQuality = { viewModel.setPreserveOriginalQuality(it) },
                            onToggleWifiOnly = { viewModel.setWifiOnly(it) },
                            onTogglePreventDuplicates = { viewModel.setPreventDuplicates(it) },
                            onToggleNotifications = { viewModel.setNotificationsEnabled(it) },
                            contentPadding = innerPadding
                        )
                    }

                    composable(
                        route = NavRoutes.PHOTO_VIEWER,
                        arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
                    ) { entry ->
                        val mediaId = entry.arguments?.getString("mediaId").orEmpty()
                        val record = downloadsById[mediaId]
                        val feedItem = uiState.feedItems.firstOrNull { it.id == mediaId }
                        PhotoViewerScreen(
                            record = record,
                            fallbackDrawableResId = feedItem?.localDrawableResId,
                            titleOverride = feedItem?.creatorUsername?.let { "@$it" },
                            onBack = { navController.popBackStack() },
                            onDelete = { viewModel.deleteDownload(it) },
                            onNoGalleryApp = {
                                viewModel.showMessage(context.getString(R.string.status_no_gallery_app))
                            }
                        )
                    }

                    composable(
                        route = NavRoutes.VIDEO_PLAYER,
                        arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
                    ) { entry ->
                        val mediaId = entry.arguments?.getString("mediaId").orEmpty()
                        val record = downloadsById[mediaId]
                        VideoPlayerScreen(
                            record = record,
                            onBack = { navController.popBackStack() },
                            onDelete = { viewModel.deleteDownload(it) },
                            onNoGalleryApp = {
                                viewModel.showMessage(context.getString(R.string.status_no_gallery_app))
                            }
                        )
                    }
                }
            }
        }
    }

    if (uiState.showOAuthSetupDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissOAuthSetupDialog() },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = stringResource(R.string.auth_setup_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.auth_setup_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissOAuthSetupDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                    modifier = Modifier.testTag("oauth_setup_dismiss_btn")
                ) {
                    Text(stringResource(R.string.action_got_it), color = TextPrimary)
                }
            }
        )
    }

    if (uiState.showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissDisconnectDialog() },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = stringResource(R.string.auth_disconnect_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.auth_disconnect_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.disconnectAccount() },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                    modifier = Modifier.testTag("confirm_disconnect_btn")
                ) {
                    Text("Disconnect", color = TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDisconnectDialog() }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }

    val restrictedItem = uiState.showRestrictedDialogFor
    if (restrictedItem != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestrictedDialog() },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = stringResource(R.string.status_not_downloadable),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = restrictedItem.restrictionReason
                        ?: stringResource(R.string.status_restricted_reason),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissRestrictedDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet)
                ) {
                    Text(stringResource(R.string.action_got_it), color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun TabIcon(
    tab: TopTab,
    selected: Boolean,
    activeDownloadCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == TopTab.DOWNLOADS && activeDownloadCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = ElectricViolet, contentColor = Color.White) {
                    Text(activeDownloadCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
        }
    } else {
        Icon(imageVector = icon, contentDescription = stringResource(tab.labelRes))
    }
}
