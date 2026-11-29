package com.beoskop.player.ui.lists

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.beoskop.player.R
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.ui.components.PosterCard
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
import com.beoskop.player.ui.theme.BeoskopDanger
import com.beoskop.player.ui.theme.BeoskopPrimaryGradient
import com.beoskop.player.ui.theme.BeoskopSky
import com.beoskop.player.ui.theme.BeoskopSuccess
import com.beoskop.player.ui.theme.BeoskopSurface
import com.beoskop.player.ui.theme.BeoskopSurfaceBorder
import com.beoskop.player.ui.theme.BeoskopSurfaceElevated
import com.beoskop.player.ui.theme.BeoskopTextPrimary
import com.beoskop.player.ui.theme.BeoskopTextSecondary
import com.beoskop.player.util.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class PersonalListsViewModel @Inject constructor(
    private val repository: VideoRepository
) : ViewModel() {

    val favorites: StateFlow<List<VideoWithProgress>> = repository.favorites.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList()
    )

    val watchlist: StateFlow<List<VideoWithProgress>> = repository.watchlist.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList()
    )

    val history: StateFlow<List<VideoWithProgress>> = repository.history.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList()
    )

    fun toggleFavorite(videoId: Long, current: Boolean) {
        viewModelScope.launch { repository.toggleFavorite(videoId, current) }
    }

    fun removeFromWatchlist(videoId: Long) {
        viewModelScope.launch { repository.toggleWatchlist(videoId, true) }
    }

    fun removeHistoryItem(videoId: Long) {
        viewModelScope.launch { repository.removeHistoryItem(videoId) }
    }

    fun clearAllHistory() {
        viewModelScope.launch { repository.clearAllHistory() }
    }
}

@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    viewModel: PersonalListsViewModel = hiltViewModel()
) {
    val items by viewModel.favorites.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SimpleHeader(title = stringResource(R.string.more_favorites), onBack = onBack)

        if (items.isEmpty()) {
            EmptyListMessage(stringResource(R.string.favorites_empty))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { "fav_${it.video.id}" }) { item ->
                    PosterCard(
                        item = item,
                        onClick = { onOpenDetail(item.video.id) },
                        onToggleFavorite = { viewModel.toggleFavorite(item.video.id, item.video.favorit) }
                    )
                }
            }
        }
    }
}

@Composable
fun WatchlistScreen(
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    viewModel: PersonalListsViewModel = hiltViewModel()
) {
    val items by viewModel.watchlist.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SimpleHeader(title = stringResource(R.string.more_watchlist), onBack = onBack)
        Text(
            text = stringResource(R.string.watchlist_note),
            style = MaterialTheme.typography.bodyMedium,
            color = BeoskopTextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        if (items.isEmpty()) {
            EmptyListMessage(stringResource(R.string.watchlist_empty))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { "wl_${it.video.id}" }) { item ->
                    PosterCard(
                        item = item,
                        onClick = { onOpenDetail(item.video.id) },
                        onToggleFavorite = { viewModel.toggleFavorite(item.video.id, item.video.favorit) }
                    )
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onPlayVideo: (Long) -> Unit,
    viewModel: PersonalListsViewModel = hiltViewModel()
) {
    val items by viewModel.history.collectAsStateWithLifecycle()
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = BeoskopTextPrimary
                    )
                }
                Text(
                    text = stringResource(R.string.more_history),
                    style = MaterialTheme.typography.headlineSmall,
                    color = BeoskopTextPrimary
                )
            }
            if (items.isNotEmpty()) {
                TextButton(onClick = { showClearDialog = true }) {
                    Text(stringResource(R.string.action_clear_all), color = BeoskopDanger)
                }
            }
        }

        if (items.isEmpty()) {
            EmptyListMessage(stringResource(R.string.history_empty))
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items, key = { "hist_${it.video.id}" }) { item ->
                    val video = item.video
                    val progress = item.progress
                    val finished = progress?.selesai == true

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BeoskopSurface)
                            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
                            .clickable { onOpenDetail(video.id) }
                            .padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(54.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BeoskopSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!item.displayArtworkPath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(item.displayArtworkPath!!),
                                    contentDescription = video.judul,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Movie, contentDescription = null, tint = BeoskopSky)
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = video.judul,
                                style = MaterialTheme.typography.titleSmall,
                                color = BeoskopTextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            if (finished) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = BeoskopSuccess,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.watched_badge),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BeoskopSuccess
                                    )
                                }
                            } else if (progress != null) {
                                Text(
                                    text = "${Formatters.formatDuration(progress.posisiMs)} / ${Formatters.formatDuration(video.durasiMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BeoskopSky
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(BeoskopSurfaceBorder)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(item.progressFraction)
                                            .height(4.dp)
                                            .background(BeoskopPrimaryGradient)
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { onPlayVideo(video.id) },
                            enabled = video.fileTersedia,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BeoskopSky)
                        }
                        IconButton(
                            onClick = { viewModel.removeHistoryItem(video.id) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = BeoskopDanger)
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.history_clear_title), color = BeoskopTextPrimary) },
            text = { Text(stringResource(R.string.history_clear_msg), color = BeoskopTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        viewModel.clearAllHistory()
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = BeoskopDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SimpleHeader(title: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = BeoskopTextPrimary
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = title, style = MaterialTheme.typography.headlineSmall, color = BeoskopTextPrimary)
    }
}

@Composable
private fun EmptyListMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = BeoskopTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
