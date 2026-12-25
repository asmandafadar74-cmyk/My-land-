package com.example.ui.navigation

import android.net.Uri
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

object NavRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val DOWNLOADS = "downloads"
    const val SETTINGS = "settings"
    const val PHOTO_VIEWER = "photo_viewer/{mediaId}"
    const val VIDEO_PLAYER = "video_player/{mediaId}"

    fun photoViewer(mediaId: String): String = "photo_viewer/${Uri.encode(mediaId)}"
    fun videoPlayer(mediaId: String): String = "video_player/${Uri.encode(mediaId)}"
}

enum class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        route = NavRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    EXPLORE(
        route = NavRoutes.EXPLORE,
        labelRes = R.string.nav_explore,
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_tab_explore"
    ),
    DOWNLOADS(
        route = NavRoutes.DOWNLOADS,
        labelRes = R.string.nav_downloads,
        selectedIcon = Icons.Rounded.Download,
        unselectedIcon = Icons.Outlined.Download,
        testTag = "nav_tab_downloads"
    ),
    SETTINGS(
        route = NavRoutes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_tab_settings"
    )
}
