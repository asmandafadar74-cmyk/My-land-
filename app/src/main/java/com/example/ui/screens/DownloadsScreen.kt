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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.download.MediaStoreHelper
import com.example.domain.model.DownloadRecord
import com.example.domain.model.DownloadStatus
import com.example.ui.components.GlassGradientBorderChip
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PrimaryGradientBrush
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSaved
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VividPurple

enum class DownloadsFilter(val labelRes: Int) {
    ALL(R.string.filter_all),
    PHOTOS(R.string.filter_photos),
    VIDEOS(R.string.filter_videos)
}

@Composable
fun DownloadsScreen(
    allDownloads: List<DownloadRecord>,
    onOpenRecord: (DownloadRecord) -> Unit,
    onRetryRecord: (DownloadRecord) -> Unit,
    onCancelRecord: (String) -> Unit,
    onDeleteRecord: (DownloadRecord) -> Unit,
    onNoGalleryApp: () -> Unit,
    onBrowseHome: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(DownloadsFilter.ALL) }
    var pendingDelete by remember { mutableStateOf<DownloadRecord?>(null) }

    val activeOrFailed = remember(allDownloads) {
        allDownloads.filter {
            it.status == DownloadStatus.QUEUED ||
                it.status == DownloadStatus.DOWNLOADING ||
                it.status == DownloadStatus.FAILED
        }
    }

    val completedAll = remember(allDownloads) {
        allDownloads.filter { it.status == DownloadStatus.COMPLETED }
    }

    val photoCount = remember(completedAll) { completedAll.count { !it.isVideo } }
    val videoCount = remember(completedAll) { completedAll.count { it.isVideo } }

    val filteredCompleted = remember(completedAll, filter) {
        when (filter) {
            DownloadsFilter.ALL -> completedAll
            DownloadsFilter.PHOTOS -> completedAll.filter { !it.isVideo }
            DownloadsFilter.VIDEOS -> completedAll.filter { it.isVideo }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("downloads_list"),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "downloads_header") {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = stringResource(R.string.nav_downloads),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Saved directly in your device Gallery",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            item(key = "storage_summary") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StorageStatCard(
                        icon = Icons.Rounded.Image,
                        label = "InstaOne/Images",
                        count = "$photoCount photos",
                        modifier = Modifier.weight(1f)
                    )
                    StorageStatCard(
                        icon = Icons.Rounded.VideoLibrary,
                        label = "InstaOne/Videos",
                        count = "$videoCount videos",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (activeOrFailed.isNotEmpty()) {
                item(key = "active_header") {
                    Text(
                        text = "ACTIVE & INTERRUPTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftLavender,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(activeOrFailed, key = { "active_${it.mediaId}" }) { record ->
                    ActiveDownloadCard(
                        record = record,
                        onRetry = { onRetryRecord(record) },
                        onCancel = { onCancelRecord(record.mediaId) }
                    )
                }
            }

            item(key = "completed_filters") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    DownloadsFilter.entries.forEach { option ->
                        GlassGradientBorderChip(
                            label = stringResource(option.labelRes),
                            selected = filter == option,
                            onClick = { filter = option },
                            modifier = Modifier.testTag("downloads_filter_${option.name.lowercase()}")
                        )
                    }
                }
            }

            if (filteredCompleted.isEmpty()) {
                item(key = "empty_state") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianSurfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = null,
                                    tint = SoftLavender,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.downloads_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.downloads_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PrimaryGradientBrush)
                                    .clickable(onClick = onBrowseHome)
                                    .padding(horizontal = 24.dp)
                                    .testTag("downloads_browse_home_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Browse Home Feed",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                items(filteredCompleted, key = { it.mediaId }) { record ->
                    CompletedDownloadCard(
                        record = record,
                        onOpen = { onOpenRecord(record) },
                        onShare = { MediaStoreHelper.shareMedia(context, record) },
                        onOpenGallery = {
                            if (!MediaStoreHelper.openInGallery(context, record)) {
                                onNoGalleryApp()
                            }
                        },
                        onDelete = { pendingDelete = record }
                    )
                }
            }
        }
    }

    val deleteTarget = pendingDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = stringResource(R.string.delete_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "${deleteTarget.fileName}\n\n${stringResource(R.string.delete_dialog_body)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDelete = null
                        onDeleteRecord(deleteTarget)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError),
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_confirm_delete), color = TextPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StorageStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    count: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(ObsidianSurfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SoftLavender,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = count,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloadCard(
    record: DownloadRecord,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    val isFailed = record.status == DownloadStatus.FAILED
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isFailed) StatusErrorContainer else ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, if (isFailed) StatusError.copy(alpha = 0.5f) else VividPurple.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isFailed) {
                            record.errorMessage ?: "Interrupted"
                        } else {
                            "${record.progressPercent}%  •  ${MediaStoreHelper.formatBytes(record.bytesDownloaded)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFailed) StatusError else SoftLavender
                    )
                }
                if (isFailed) {
                    IconButton(onClick = onRetry) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_retry),
                            tint = StatusError
                        )
                    }
                } else {
                    IconButton(onClick = onCancel) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = TextSecondary
                        )
                    }
                }
            }
            if (!isFailed) {
                LinearProgressIndicator(
                    progress = { (record.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = VividPurple,
                    trackColor = ObsidianSurfaceHigh
                )
            }
        }
    }
}

@Composable
private fun CompletedDownloadCard(
    record: DownloadRecord,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onOpenGallery: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("download_item_${record.mediaId}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianVoid),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = record.mediaStoreUri ?: record.fallbackDrawableResId,
                        contentDescription = record.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (record.isVideo) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ObsidianVoid.copy(alpha = 0.78f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play video",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = record.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${record.creatorUsername}  •  ${MediaStoreHelper.formatBytes(record.totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = StatusSaved,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = record.relativePath,
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusSaved
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("share_btn_${record.mediaId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.action_share),
                            tint = SoftLavender,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenGallery,
                        modifier = Modifier.testTag("gallery_btn_${record.mediaId}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.action_open_gallery),
                            tint = SoftLavender,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpen) {
                        Text(
                            text = if (record.isVideo) "PLAY" else "VIEW",
                            style = MaterialTheme.typography.labelLarge,
                            color = VividPurple
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_btn_${record.mediaId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = StatusError,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
