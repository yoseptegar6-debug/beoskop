package com.beoskop.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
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

@Composable
fun PosterCard(
    item: VideoWithProgress,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showProgress: Boolean = true
) {
    val video = item.video
    val artworkPath = item.displayArtworkPath
    val shape = RoundedCornerShape(12.dp) // rounded-xl streaming poster style

    Column(
        modifier = modifier
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(shape)
                .background(BeoskopSurface)
                .border(1.dp, BeoskopSurfaceBorder.copy(alpha = 0.7f), shape)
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

            // Bottom subtle gradient scrim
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

            // Top badges: quality / format pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .align(Alignment.TopStart),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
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
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = resShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = BeoskopSky,
                        fontWeight = FontWeight.Bold
                    )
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

            // Missing file indicator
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
                            contentDescription = "File tidak ditemukan",
                            tint = BeoskopDanger,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "File tidak ditemukan",
                            style = MaterialTheme.typography.labelSmall,
                            color = BeoskopDanger,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2
                        )
                    }
                }
            }

            // Gradient electric-blue progress bar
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

        Spacer(modifier = Modifier.height(7.dp))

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
