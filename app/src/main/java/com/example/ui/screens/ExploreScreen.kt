package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DownloadRecord
import com.example.domain.model.DownloadStatus
import com.example.domain.model.InstaMediaItem
import com.example.domain.model.MediaKind
import com.example.ui.components.DownloadActionButton
import com.example.ui.components.GlassGradientBorderChip
import com.example.ui.components.InstaMediaAsyncImage
import com.example.ui.theme.MediaScrimBottom
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSaved
import com.example.ui.theme.StatusSavedContainer
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VividPurple

enum class ExploreFilter(val labelRes: Int) {
    ALL(R.string.filter_all),
    PHOTOS(R.string.filter_photos),
    REELS(R.string.filter_reels),
    CAROUSELS(R.string.filter_carousels),
    SAVED(R.string.filter_saved)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    items: List<InstaMediaItem>,
    downloadsById: Map<String, DownloadRecord>,
    isWideScreen: Boolean,
    onDownloadOrOpen: (InstaMediaItem, DownloadRecord?) -> Unit,
    onCancelDownload: (String) -> Unit,
    onImportOwnMedia: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var selectedFilter by remember { mutableStateOf(ExploreFilter.ALL) }
    var previewItem by remember { mutableStateOf<InstaMediaItem?>(null) }

    val filteredItems = remember(items, downloadsById, selectedFilter) {
        when (selectedFilter) {
            ExploreFilter.ALL -> items
            ExploreFilter.PHOTOS -> items.filter { it.kind == MediaKind.PHOTO }
            ExploreFilter.REELS -> items.filter { it.kind == MediaKind.REEL || it.kind == MediaKind.VIDEO }
            ExploreFilter.CAROUSELS -> items.filter { it.kind == MediaKind.CAROUSEL }
            ExploreFilter.SAVED -> items.filter {
                downloadsById[it.id]?.status == DownloadStatus.COMPLETED
            }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(if (isWideScreen) 3 else 2),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("explore_grid"),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "explore_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.nav_explore),
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Authorized photos, Reels & carousels",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Surface(
                    onClick = onImportOwnMedia,
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("explore_import_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = SoftLavender,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Import",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "explore_filters") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                items(ExploreFilter.entries) { filter ->
                    GlassGradientBorderChip(
                        label = stringResource(filter.labelRes),
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        modifier = Modifier.testTag("explore_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "explore_empty") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Collections,
                            contentDescription = null,
                            tint = SoftLavender,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No matching media",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Try another filter or download an item from Home.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        items(items = filteredItems, key = { it.id }) { item ->
            val record = downloadsById[item.id]
            ExploreGridTile(
                item = item,
                record = record,
                onTileTap = { previewItem = item },
                onDownloadTap = { onDownloadOrOpen(item, record) }
            )
        }
    }

    val activePreview = previewItem
    if (activePreview != null) {
        val record = downloadsById[activePreview.id]
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { previewItem = null },
            sheetState = sheetState,
            containerColor = ObsidianSurface,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(activePreview.aspectRatio.coerceIn(0.8f, 1.6f))
                        .clip(RoundedCornerShape(20.dp))
                        .background(ObsidianVoid)
                ) {
                    InstaMediaAsyncImage(
                        localResId = activePreview.localDrawableResId,
                        remoteUrl = activePreview.remoteThumbnailUrl ?: activePreview.remoteMediaUrl,
                        contentDescription = activePreview.caption,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@${activePreview.creatorUsername}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = activePreview.creatorSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = activePreview.resolutionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftLavender
                    )
                }
                Text(
                    text = activePreview.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                DownloadActionButton(
                    item = activePreview,
                    record = record,
                    onActionClick = { onDownloadOrOpen(activePreview, record) },
                    onCancelClick = { onCancelDownload(activePreview.id) }
                )
            }
        }
    }
}

@Composable
private fun ExploreGridTile(
    item: InstaMediaItem,
    record: DownloadRecord?,
    onTileTap: () -> Unit,
    onDownloadTap: () -> Unit
) {
    val isSaved = record?.status == DownloadStatus.COMPLETED
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.76f)
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianSurfaceElevated)
            .border(1.dp, ObsidianBorder.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .clickable(onClick = onTileTap)
            .testTag("explore_tile_${item.id}")
    ) {
        InstaMediaAsyncImage(
            localResId = item.localDrawableResId,
            remoteUrl = item.remoteThumbnailUrl ?: item.remoteMediaUrl,
            contentDescription = item.caption,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .align(Alignment.BottomCenter)
                .background(MediaScrimBottom)
        )

        IconButton(
            onClick = onDownloadTap,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .testTag("explore_quick_dl_${item.id}")
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            !item.isDownloadable -> Color(0xCC1E1226)
                            isSaved -> StatusSavedContainer.copy(alpha = 0.92f)
                            else -> Color(0xCC110D1E)
                        }
                    )
                    .border(
                        1.dp,
                        when {
                            !item.isDownloadable -> StatusError.copy(alpha = 0.6f)
                            isSaved -> StatusSaved
                            else -> VividPurple.copy(alpha = 0.8f)
                        },
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        !item.isDownloadable -> Icons.Rounded.Lock
                        isSaved -> Icons.Rounded.CheckCircle
                        else -> Icons.Rounded.Download
                    },
                    contentDescription = stringResource(R.string.action_download),
                    tint = when {
                        !item.isDownloadable -> StatusError
                        isSaved -> StatusSaved
                        else -> TextPrimary
                    },
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = when (item.kind) {
                        MediaKind.REEL -> Icons.Rounded.SlowMotionVideo
                        MediaKind.VIDEO -> Icons.Rounded.PlayArrow
                        MediaKind.CAROUSEL -> Icons.Rounded.Collections
                        MediaKind.PHOTO -> Icons.Rounded.Download
                    },
                    contentDescription = null,
                    tint = SoftLavender,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = item.kind.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftLavender
                )
            }
            Text(
                text = "@${item.creatorUsername}",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
