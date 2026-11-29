package com.beoskop.player.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.beoskop.player.R
import com.beoskop.player.data.db.DownloadStatus
import com.beoskop.player.data.db.KoleksiWithVideos
import com.beoskop.player.data.db.SerialWithEpisodes
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
import com.beoskop.player.ui.theme.BeoskopDanger
import com.beoskop.player.ui.theme.BeoskopPrimaryGradient
import com.beoskop.player.ui.theme.BeoskopSky
import com.beoskop.player.ui.theme.BeoskopSurface
import com.beoskop.player.ui.theme.BeoskopSurfaceBorder
import com.beoskop.player.ui.theme.BeoskopSurfaceElevated
import com.beoskop.player.ui.theme.BeoskopTextPrimary
import com.beoskop.player.ui.theme.BeoskopTextSecondary
import com.beoskop.player.util.Formatters
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PosterCard(
    item: VideoWithProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showProgress: Boolean = true,
    onToggleFavorite: (() -> Unit)? = null,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    isOnline: Boolean = true
) {
    val video = item.video
    val artworkPath = item.displayArtworkPath
    val shape = RoundedCornerShape(12.dp)
    val offlineDriveDimmed = video.isDrive && !video.isDownloadedLocal && !isOnline

    Column(
        modifier = modifier
            .clip(shape)
            .alpha(if (offlineDriveDimmed) 0.55f else 1f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(BeoskopSurface)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) BeoskopSky else BeoskopSurfaceBorder.copy(alpha = 0.7f),
                    shape = shape
                )
        ) {
            if (!artworkPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(artworkPath),
                    contentDescription = video.judul,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(BeoskopSurfaceElevated, BeoskopSurface, BeoskopBlack)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = BeoskopBlue.copy(alpha = 0.65f),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            // Bottom subtle scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, BeoskopBlack.copy(alpha = 0.88f))
                        )
                    )
            )

            // Top row: Quality badge + Heart button (F14) or Selection checkbox (F18)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                val resShort = if (video.lebar > 0 && video.tinggi > 0) {
                    val shortEdge = minOf(video.lebar, video.tinggi)
                    when {
                        shortEdge >= 2160 -> "4K"
                        shortEdge >= 1080 -> "HD"
                        else -> Formatters.formatExtension(video.namaFile)
                    }
                } else {
                    Formatters.formatExtension(video.namaFile)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(BeoskopBlack.copy(alpha = 0.76f))
                        .border(0.7.dp, BeoskopSky.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = resShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = BeoskopSky,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (selectionMode) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) BeoskopBlue else BeoskopBlack.copy(alpha = 0.65f))
                            .border(1.5.dp, if (isSelected) BeoskopSky else Color.White.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = BeoskopTextPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                } else if (onToggleFavorite != null) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(BeoskopBlack.copy(alpha = 0.62f))
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (video.favorit) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(R.string.detail_favorite),
                            tint = if (video.favorit) BeoskopDanger else Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Drive status badge (bottom-start) per PRD v1.2 Section 3
            if (video.isDrive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            horizontal = 6.dp,
                            vertical = if (showProgress && item.progressFraction > 0f) 10.dp else 6.dp
                        )
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(BeoskopBlack.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        offlineDriveDimmed -> Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = stringResource(R.string.drive_need_internet),
                            tint = BeoskopTextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        video.statusUnduh == DownloadStatus.COMPLETED -> Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(R.string.drive_status_downloaded),
                            tint = BeoskopSky,
                            modifier = Modifier.size(16.dp)
                        )
                        video.statusUnduh == DownloadStatus.DOWNLOADING -> CircularProgressIndicator(
                            progress = { video.downloadFraction.coerceIn(0.05f, 1f) },
                            color = BeoskopSky,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        video.statusUnduh == DownloadStatus.PAUSED -> Icon(
                            imageVector = Icons.Rounded.PauseCircle,
                            contentDescription = stringResource(R.string.drive_pause_download),
                            tint = BeoskopSky,
                            modifier = Modifier.size(16.dp)
                        )
                        video.statusUnduh == DownloadStatus.FAILED -> Icon(
                            imageVector = Icons.Rounded.Error,
                            contentDescription = null,
                            tint = BeoskopDanger,
                            modifier = Modifier.size(16.dp)
                        )
                        video.statusUnduh == DownloadStatus.RESTRICTED -> Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.drive_status_restricted),
                            tint = BeoskopDanger,
                            modifier = Modifier.size(15.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Cloud,
                            contentDescription = stringResource(R.string.drive_status_streaming),
                            tint = BeoskopSky,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // Duration pill
            if (video.durasiMs > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            horizontal = 6.dp,
                            vertical = if (showProgress && item.progressFraction > 0f) 10.dp else 6.dp
                        )
                        .clip(RoundedCornerShape(5.dp))
                        .background(BeoskopBlack.copy(alpha = 0.76f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = Formatters.formatDuration(video.durasiMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = BeoskopTextPrimary
                    )
                }
            }

            // Missing file overlay
            if (!video.fileTersedia) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BeoskopBlack.copy(alpha = 0.76f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BrokenImage,
                            contentDescription = stringResource(R.string.file_missing),
                            tint = BeoskopDanger,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.file_missing),
                            style = MaterialTheme.typography.labelSmall,
                            color = BeoskopDanger,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2
                        )
                    }
                }
            }

            // Progress bar
            if (showProgress && item.progressFraction > 0f && video.fileTersedia) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .align(Alignment.BottomCenter)
                        .background(BeoskopSurfaceBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.progressFraction)
                            .height(3.5.dp)
                            .background(BeoskopPrimaryGradient)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = video.judul,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (video.fileTersedia) BeoskopTextPrimary else BeoskopTextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SerialPosterCard(
    item: SerialWithEpisodes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(12.dp)
    val posterPath = item.displayPosterPath
    val episodeCount = item.episodes.size
    val seasonCount = item.seasonNumbers.size

    Column(
        modifier = modifier
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(BeoskopSurface)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) BeoskopSky else BeoskopSurfaceBorder.copy(alpha = 0.7f),
                    shape = shape
                )
        ) {
            if (!posterPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(posterPath),
                    contentDescription = item.serial.judul,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(BeoskopSurfaceElevated, BeoskopSurface, BeoskopBlack))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tv,
                        contentDescription = null,
                        tint = BeoskopSky.copy(alpha = 0.65f),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, BeoskopBlack.copy(alpha = 0.9f)))
                    )
            )

            // Top row: Episode count badge + selection indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(BeoskopBlue.copy(alpha = 0.88f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$episodeCount EP",
                        style = MaterialTheme.typography.labelSmall,
                        color = BeoskopTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (selectionMode) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) BeoskopBlue else BeoskopBlack.copy(alpha = 0.65f))
                            .border(1.5.dp, if (isSelected) BeoskopSky else Color.White.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = BeoskopTextPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (seasonCount > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(BeoskopBlack.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.season_count_fmt, seasonCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = BeoskopSky
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = item.serial.judul,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = BeoskopTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
fun KoleksiCard(
    item: KoleksiWithVideos,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val coverPath = item.coverArtworkPath

    Column(
        modifier = modifier
            .clip(shape)
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .background(BeoskopSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            if (!coverPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(coverPath),
                    contentDescription = item.koleksi.nama,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.CollectionsBookmark,
                    contentDescription = null,
                    tint = BeoskopSky.copy(alpha = 0.6f),
                    modifier = Modifier.size(36.dp)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, BeoskopBlack.copy(alpha = 0.8f)))
                    )
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BeoskopBlue.copy(alpha = 0.88f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stringResource(R.string.collections_video_count, item.videos.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = BeoskopTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = item.koleksi.nama,
                style = MaterialTheme.typography.titleSmall,
                color = BeoskopTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
