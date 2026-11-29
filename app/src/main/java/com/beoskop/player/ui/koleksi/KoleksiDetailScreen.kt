package com.beoskop.player.ui.koleksi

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.beoskop.player.R
import com.beoskop.player.data.db.KoleksiWithVideos
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.ui.components.GradientActionButton
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopDanger
import com.beoskop.player.ui.theme.BeoskopSky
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
class KoleksiDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VideoRepository
) : ViewModel() {

    val koleksiId: Long = checkNotNull(savedStateHandle.get<Long>("koleksiId"))

    val koleksiState: StateFlow<KoleksiWithVideos?> = repository.observeKoleksiById(koleksiId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    val allVideos: StateFlow<List<VideoWithProgress>> = repository.allVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    fun rename(newName: String) {
        viewModelScope.launch { repository.renameKoleksi(koleksiId, newName) }
    }

    fun deleteKoleksi(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteKoleksi(koleksiId)
            onDeleted()
        }
    }

    fun addVideos(videoIds: Set<Long>) {
        viewModelScope.launch { repository.addVideosToKoleksi(koleksiId, videoIds) }
    }

    fun removeVideo(videoId: Long) {
        viewModelScope.launch { repository.removeVideoFromKoleksi(koleksiId, videoId) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KoleksiDetailScreen(
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onPlayVideo: (Long) -> Unit,
    viewModel: KoleksiDetailViewModel = hiltViewModel()
) {
    val koleksi by viewModel.koleksiState.collectAsStateWithLifecycle()
    val allVideos by viewModel.allVideos.collectAsStateWithLifecycle()

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddVideosSheet by remember { mutableStateOf(false) }

    val current = koleksi

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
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
            Text(
                text = current?.koleksi?.nama ?: stringResource(R.string.collections_title),
                style = MaterialTheme.typography.headlineSmall,
                color = BeoskopTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    renameText = current?.koleksi?.nama.orEmpty()
                    showRenameDialog = true
                },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_rename), tint = BeoskopTextPrimary)
            }
            IconButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.action_delete), tint = BeoskopDanger)
            }
        }

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            GradientActionButton(
                text = stringResource(R.string.collections_add_videos),
                icon = Icons.Rounded.Add,
                onClick = { showAddVideosSheet = true },
                modifier = Modifier.fillMaxWidth()
            )
        }

        val videos = current?.videos.orEmpty()
        if (videos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.collections_empty_sub),
                    style = MaterialTheme.typography.bodyLarge,
                    color = BeoskopTextSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(videos, key = { "kv_${it.video.id}" }) { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BeoskopSurface)
                            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
                            .clickable { onOpenDetail(item.video.id) }
                            .padding(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(BeoskopSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!item.displayArtworkPath.isNullOrBlank()) {
                                AsyncImage(
                                    model = File(item.displayArtworkPath!!),
                                    contentDescription = item.video.judul,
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
                                text = item.video.judul,
                                style = MaterialTheme.typography.titleSmall,
                                color = BeoskopTextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.video.durasiMs > 0L) {
                                Text(
                                    text = Formatters.formatDuration(item.video.durasiMs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BeoskopTextSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = { onPlayVideo(item.video.id) },
                            enabled = item.video.fileTersedia,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BeoskopSky)
                        }
                        IconButton(
                            onClick = { viewModel.removeVideo(item.video.id) },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RemoveCircleOutline,
                                contentDescription = stringResource(R.string.collections_remove_from),
                                tint = BeoskopDanger
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddVideosSheet) {
        val existingIds = current?.videos?.map { it.video.id }?.toSet().orEmpty()
        var picked by remember(existingIds) { mutableStateOf(emptySet<Long>()) }

        ModalBottomSheet(
            onDismissRequest = { showAddVideosSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = BeoskopSurface,
            contentColor = BeoskopTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.collections_add_videos),
                    style = MaterialTheme.typography.titleLarge,
                    color = BeoskopTextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                val candidates = allVideos.filter { it.video.id !in existingIds }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    items(candidates, key = { "cand_${it.video.id}" }) { item ->
                        val checked = item.video.id in picked
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BeoskopSurfaceElevated)
                                .clickable {
                                    picked = if (checked) picked - item.video.id else picked + item.video.id
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    picked = if (checked) picked - item.video.id else picked + item.video.id
                                }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.video.judul,
                                style = MaterialTheme.typography.bodyMedium,
                                color = BeoskopTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                GradientActionButton(
                    text = "${stringResource(R.string.action_add)} (${picked.size})",
                    icon = Icons.Rounded.Check,
                    enabled = picked.isNotEmpty(),
                    onClick = {
                        viewModel.addVideos(picked)
                        showAddVideosSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.action_rename), color = BeoskopTextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.rename(renameText)
                        showRenameDialog = false
                    }
                ) { Text(stringResource(R.string.action_save), color = BeoskopSky, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.collections_delete_title), color = BeoskopTextPrimary) },
            text = { Text(stringResource(R.string.collections_delete_msg), color = BeoskopTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteKoleksi(onDeleted = onBack)
                    }
                ) { Text(stringResource(R.string.action_delete), color = BeoskopDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }
}
