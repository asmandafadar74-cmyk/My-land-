package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.download.MediaStoreHelper
import com.example.domain.model.DownloadRecord
import com.example.domain.model.DownloadStatus
import com.example.domain.model.InstaMediaItem
import com.example.domain.model.MediaKind
import com.example.ui.theme.CardSheenGradient
import com.example.ui.theme.MediaScrimBottom
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PrimaryGradientBrush
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StatusSaved
import com.example.ui.theme.StatusSavedContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VividPurple

@Composable
fun InstaMediaAsyncImage(
    @DrawableRes localResId: Int?,
    remoteUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current && localResId != null) {
        painterResource(localResId)
    } else {
        null
    }

    AsyncImage(
        model = localResId ?: remoteUrl,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun BrandHeaderBar(
    isConnected: Boolean,
    connectedUsername: String?,
    modifier: Modifier = Modifier,
    onRefresh: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimaryGradientBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "InstaOne logo",
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = "InstaOne",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                Text(
                    text = "DOWNLOADER",
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftLavender
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isConnected) StatusSavedContainer else ObsidianSurfaceElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isConnected) StatusSaved.copy(alpha = 0.5f) else ObsidianBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isConnected) StatusSaved else VividPurple)
                    )
                    Text(
                        text = if (isConnected && !connectedUsername.isNullOrBlank()) {
                            "@$connectedUsername"
                        } else {
                            "Sample"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isConnected) StatusSaved else SoftLavender,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onRefresh != null) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("home_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DownloadActionButton(
    item: InstaMediaItem,
    record: DownloadRecord?,
    onActionClick: () -> Unit,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = record?.status ?: DownloadStatus.NONE
    val progressFraction by animateFloatAsState(
        targetValue = ((record?.progressPercent ?: 0) / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "download_progress_fill"
    )

    if (!item.isDownloadable) {
        Surface(
            onClick = onActionClick,
            modifier = modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("restricted_btn_${item.id}"),
            shape = RoundedCornerShape(16.dp),
            color = ObsidianSurfaceElevated,
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.status_not_downloadable),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
            }
        }
        return
    }

    when (status) {
        DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurfaceHigh)
                    .border(1.dp, VividPurple.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .testTag("progress_btn_${item.id}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progressFraction.coerceAtLeast(0.06f))
                        .background(PrimaryGradientBrush)
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (status == DownloadStatus.QUEUED) "QUEUED" else "DOWNLOADING",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        if (record != null && record.bytesDownloaded > 0L) {
                            Text(
                                text = MediaStoreHelper.formatBytes(record.bytesDownloaded),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${record?.progressPercent ?: 0}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        IconButton(
                            onClick = onCancelClick,
                            modifier = Modifier.testTag("cancel_btn_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_cancel),
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        DownloadStatus.COMPLETED -> {
            Surface(
                onClick = onActionClick,
                modifier = modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("saved_btn_${item.id}"),
                shape = RoundedCornerShape(16.dp),
                color = StatusSavedContainer,
                border = BorderStroke(1.dp, StatusSaved.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatusSaved,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "SAVED  •  OPEN",
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusSaved
                    )
                }
            }
        }

        DownloadStatus.FAILED -> {
            Surface(
                onClick = onActionClick,
                modifier = modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("retry_btn_${item.id}"),
                shape = RoundedCornerShape(16.dp),
                color = StatusErrorContainer,
                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = StatusError,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_retry),
                        style = MaterialTheme.typography.labelLarge,
                        color = StatusError
                    )
                }
            }
        }

        DownloadStatus.NONE, DownloadStatus.CANCELLED -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PrimaryGradientBrush)
                    .clickable(onClick = onActionClick)
                    .testTag("download_btn_${item.id}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_download),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun InstaFeedCard(
    item: InstaMediaItem,
    record: DownloadRecord?,
    onDownloadOrOpen: () -> Unit,
    onCancelDownload: () -> Unit,
    onMediaTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = record?.status ?: DownloadStatus.NONE
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .background(CardSheenGradient)
                .padding(bottom = 16.dp)
        ) {
            // Creator header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(PrimaryGradientBrush)
                            .padding(2.dp)
                    ) {
                        InstaMediaAsyncImage(
                            localResId = item.creatorAvatarResId ?: item.localDrawableResId,
                            remoteUrl = item.remoteThumbnailUrl,
                            contentDescription = "${item.creatorUsername} avatar",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@${item.creatorUsername}",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.creatorSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (item.isDownloadable) ObsidianSurfaceHigh else StatusErrorContainer,
                    border = BorderStroke(
                        1.dp,
                        if (item.isDownloadable) ObsidianBorder else StatusError.copy(alpha = 0.4f)
                    )
                ) {
                    Text(
                        text = item.resolutionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isDownloadable) SoftLavender else StatusError,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Media frame with overlay badges & quick download icon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .aspectRatio(item.aspectRatio.coerceIn(0.72f, 1.65f))
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianVoid)
                    .clickable(onClick = onMediaTap)
            ) {
                InstaMediaAsyncImage(
                    localResId = item.localDrawableResId,
                    remoteUrl = item.remoteThumbnailUrl ?: item.remoteMediaUrl,
                    contentDescription = item.caption.ifBlank { "Media by ${item.creatorUsername}" },
                    modifier = Modifier.fillMaxSize()
                )

                // Bottom scrim
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .align(Alignment.BottomCenter)
                        .background(MediaScrimBottom)
                )

                // Quick download icon overlay (minimum 48dp touch target)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    IconButton(
                        onClick = onDownloadOrOpen,
                        modifier = Modifier.testTag("overlay_download_icon_${item.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !item.isDownloadable -> Color(0xCC1B1226)
                                        status == DownloadStatus.COMPLETED -> StatusSavedContainer.copy(alpha = 0.92f)
                                        else -> Color(0xCC120E21)
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        !item.isDownloadable -> StatusError.copy(alpha = 0.6f)
                                        status == DownloadStatus.COMPLETED -> StatusSaved
                                        else -> VividPurple.copy(alpha = 0.8f)
                                    },
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    !item.isDownloadable -> Icons.Rounded.Lock
                                    status == DownloadStatus.COMPLETED -> Icons.Rounded.CheckCircle
                                    else -> Icons.Rounded.Download
                                },
                                contentDescription = stringResource(R.string.action_download),
                                tint = when {
                                    !item.isDownloadable -> StatusError
                                    status == DownloadStatus.COMPLETED -> StatusSaved
                                    else -> TextPrimary
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Media type badge
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC0D0917),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = when (item.kind) {
                                MediaKind.REEL -> Icons.Rounded.SlowMotionVideo
                                MediaKind.VIDEO -> Icons.Rounded.PlayArrow
                                MediaKind.CAROUSEL -> Icons.Rounded.Collections
                                MediaKind.PHOTO -> Icons.Rounded.VerifiedUser
                            },
                            contentDescription = null,
                            tint = SoftLavender,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when (item.kind) {
                                MediaKind.REEL -> item.durationSeconds?.let { "REEL • 0:${it.toString().padStart(2, '0')}" } ?: "REEL"
                                MediaKind.VIDEO -> "VIDEO"
                                MediaKind.CAROUSEL -> "CAROUSEL"
                                MediaKind.PHOTO -> "PHOTO"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Prominent DOWNLOAD button below every media item
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DownloadActionButton(
                    item = item,
                    record = record,
                    onActionClick = onDownloadOrOpen,
                    onCancelClick = onCancelDownload
                )

                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (item.isDownloadable) {
                            "Saves to ${item.targetSubFolder}"
                        } else {
                            item.restrictionReason ?: stringResource(R.string.status_restricted_reason)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isDownloadable) TextMuted else StatusError.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GlassGradientBorderChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) Color.Transparent else ObsidianSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            brush = if (selected) {
                PrimaryGradientBrush
            } else {
                Brush.linearGradient(listOf(ObsidianBorder, ObsidianBorder))
            }
        ),
        modifier = modifier
            .height(48.dp)
            .then(
                if (selected) {
                    Modifier
                        .clip(CircleShape)
                        .background(PrimaryGradientBrush)
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary
            )
        }
    }
}
