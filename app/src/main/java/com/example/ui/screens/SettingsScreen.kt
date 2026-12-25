package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AuthConnectionState
import com.example.domain.model.DownloadSettings
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PrimaryGradientBrush
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSaved
import com.example.ui.theme.StatusSavedContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VividPurple
import com.example.ui.viewmodel.MainUiState

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    settings: DownloadSettings,
    onConnectClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onToggleOriginalQuality: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onTogglePreventDuplicates: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val isConnected = uiState.authState == AuthConnectionState.CONNECTED

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "settings_header") {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.nav_settings),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Authentication, download engine & privacy",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            item(key = "account_section") {
                SectionLabel(stringResource(R.string.settings_section_account))
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (isConnected) StatusSavedContainer else ObsidianSurfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = if (isConnected) StatusSaved else SoftLavender,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isConnected) {
                                        "@${uiState.connectedProfile?.username ?: "instagram_user"}"
                                    } else {
                                        "Not Connected"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (isConnected) {
                                        stringResource(R.string.auth_connected_label)
                                    } else {
                                        "Official Meta OAuth via Custom Tabs"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isConnected) StatusSaved else TextSecondary
                                )
                            }
                        }

                        if (!isConnected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PrimaryGradientBrush)
                                    .clickable(onClick = onConnectClick)
                                    .testTag("settings_connect_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.auth_connect_cta),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onLogoutClick,
                                    border = BorderStroke(1.dp, ObsidianBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_logout_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = null,
                                        tint = TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.auth_logout), color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = onDisconnectClick,
                                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_disconnect_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LinkOff,
                                        contentDescription = null,
                                        tint = StatusError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Disconnect", color = StatusError)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "downloads_section") {
                SectionLabel(stringResource(R.string.settings_section_downloads))
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        SettingToggleRow(
                            icon = Icons.Rounded.HighQuality,
                            title = stringResource(R.string.settings_original_quality),
                            subtitle = stringResource(R.string.settings_original_quality_desc),
                            checked = settings.preserveOriginalQuality,
                            onCheckedChange = onToggleOriginalQuality,
                            testTag = "toggle_original_quality"
                        )
                        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))
                        SettingToggleRow(
                            icon = Icons.Rounded.Wifi,
                            title = stringResource(R.string.settings_wifi_only),
                            subtitle = stringResource(R.string.settings_wifi_only_desc),
                            checked = settings.wifiOnly,
                            onCheckedChange = onToggleWifiOnly,
                            testTag = "toggle_wifi_only"
                        )
                        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))
                        SettingToggleRow(
                            icon = Icons.Rounded.LayersClear,
                            title = stringResource(R.string.settings_prevent_duplicates),
                            subtitle = stringResource(R.string.settings_prevent_duplicates_desc),
                            checked = settings.preventDuplicates,
                            onCheckedChange = onTogglePreventDuplicates,
                            testTag = "toggle_prevent_duplicates"
                        )
                        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))
                        SettingToggleRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = stringResource(R.string.settings_notifications),
                            subtitle = stringResource(R.string.settings_notifications_desc),
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            testTag = "toggle_notifications"
                        )
                    }
                }
            }

            item(key = "storage_section") {
                SectionLabel(stringResource(R.string.settings_section_storage))
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StorageInfoRow(
                            title = "Photos Destination",
                            path = stringResource(R.string.settings_path_images)
                        )
                        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))
                        StorageInfoRow(
                            title = "Videos & Reels Destination",
                            path = stringResource(R.string.settings_path_videos)
                        )
                    }
                }
            }

            item(key = "security_section") {
                SectionLabel(stringResource(R.string.settings_section_security))
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        PolicyInfoRow(
                            icon = Icons.Rounded.Shield,
                            title = stringResource(R.string.settings_security_pledge),
                            body = stringResource(R.string.settings_security_pledge_desc)
                        )
                        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))
                        PolicyInfoRow(
                            icon = Icons.Rounded.Policy,
                            title = stringResource(R.string.settings_compliance_note),
                            body = stringResource(R.string.settings_compliance_note_desc)
                        )
                    }
                }
            }

            item(key = "version_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${stringResource(R.string.app_full_name)} v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                    Text(
                        text = "Kotlin • Jetpack Compose • MediaStore • WorkManager",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = SoftLavender,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SoftLavender,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = TextPrimary,
                checkedTrackColor = VividPurple,
                uncheckedTrackColor = ObsidianSurfaceHigh
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun StorageInfoRow(title: String, path: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = StatusSaved,
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = path, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

@Composable
private fun PolicyInfoRow(icon: ImageVector, title: String, body: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SoftLavender,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(text = body, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}
