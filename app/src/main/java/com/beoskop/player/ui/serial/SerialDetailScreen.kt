package com.beoskop.player.ui.serial

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.beoskop.player.R
import com.beoskop.player.data.db.GenreEntity
import com.beoskop.player.data.db.SerialWithEpisodes
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.ui.components.GenrePickerSheet
import com.beoskop.player.ui.components.GlassActionButton
import com.beoskop.player.ui.components.GradientActionButton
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
class SerialDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: VideoRepository
) : ViewModel() {

    val serialId: Long = checkNotNull(savedStateHandle.get<Long>("serialId"))

    val serialState: StateFlow<SerialWithEpisodes?> = repository.observeSerialById(serialId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    val allSerials: StateFlow<List<SerialWithEpisodes>> = repository.serials
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val allGenres: StateFlow<List<GenreEntity>> = repository.genres
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    fun rename(newTitle: String) {
        viewModelScope.launch { repository.renameSerial(serialId, newTitle) }
    }

    fun updatePoster(uri: Uri) {
        viewModelScope.launch { repository.updateSerialPoster(serialId, uri) }
    }

    fun updateYearCountry(year: Int?, country: String?) {
        viewModelScope.launch { repository.updateSerialYearAndCountry(serialId, year, country) }
    }

    fun setGenres(genreIds: Set<Long>) {
        viewModelScope.launch { repository.setSerialGenres(serialId, genreIds) }
    }

    fun createCustomGenre(name: String) {
        viewModelScope.launch { repository.createCustomGenre(name) }
    }

    fun mergeInto(targetSerialId: Long, onMerged: () -> Unit) {
        viewModelScope.launch {
            repository.mergeSerials(serialId, targetSerialId)
            onMerged()
        }
    }

    fun splitToFilms(onSplit: () -> Unit) {
        viewModelScope.launch {
            repository.splitSerialToFilms(serialId)
            onSplit()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SerialDetailScreen(
    onBack: () -> Unit,
    onPlayVideo: (Long) -> Unit,
    onOpenVideoDetail: (Long) -> Unit,
    viewModel: SerialDetailViewModel = hiltViewModel()
) {
    val serial by viewModel.serialState.collectAsStateWithLifecycle()
    val allSerials by viewModel.allSerials.collectAsStateWithLifecycle()
    val allGenres by viewModel.allGenres.collectAsStateWithLifecycle()

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var showGenreSheet by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var showSplitDialog by remember { mutableStateOf(false) }

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.updatePoster(uri)
    }

    val current = serial
    if (current == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(BeoskopBlack),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.detail_loading), color = BeoskopTextSecondary)
        }
        return
    }

    val seasons = current.seasonNumbers.ifEmpty { listOf(1) }
    var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.first()) }
    val episodesInSeason = current.sortedEpisodes.filter { (it.video.musim ?: 1) == selectedSeason }
    val nextToPlay = current.nextUnfinishedEpisode

    LazyColumn(
        contentPadding = PaddingValues(bottom = 32.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .navigationBarsPadding()
    ) {
        // Backdrop + 2:3 Series Poster + Main Controls
        item(key = "serial_header") {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    if (!current.displayPosterPath.isNullOrBlank()) {
                        AsyncImage(
                            model = File(current.displayPosterPath!!),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().alpha(0.35f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to BeoskopBlack.copy(alpha = 0.55f),
                                    0.5f to BeoskopBlack.copy(alpha = 0.55f),
                                    1f to BeoskopBlack
                                )
                            )
                    )
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(14.dp)
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = BeoskopTextPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .width(164.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(BeoskopSurface)
                            .border(1.5.dp, BeoskopSky.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!current.displayPosterPath.isNullOrBlank()) {
                            AsyncImage(
                                model = File(current.displayPosterPath!!),
                                contentDescription = current.serial.judul,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.Tv, contentDescription = null, tint = BeoskopSky, modifier = Modifier.size(44.dp))
                        }
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        text = current.serial.judul,
                        style = MaterialTheme.typography.headlineMedium,
                        color = BeoskopTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val meta = buildList {
                        add(stringResource(R.string.season_count_fmt, seasons.size))
                        add(stringResource(R.string.episode_count_fmt, current.episodes.size))
                        current.resolvedYear?.let { add("$it") }
                        current.resolvedCountry?.let { add(it) }
                    }.joinToString("  •  ")
                    Text(meta, style = MaterialTheme.typography.bodyMedium, color = BeoskopTextSecondary)

                    if (current.genres.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            current.genres.forEach { g ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BeoskopBlue.copy(alpha = 0.2f))
                                        .border(1.dp, BeoskopSky.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(g.nama, style = MaterialTheme.typography.labelSmall, color = BeoskopSky)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Play last unfinished episode (PRD v1.1 Section 3)
                    GradientActionButton(
                        text = if (nextToPlay != null) {
                            val epTag = "S%02dE%02d".format(nextToPlay.video.musim ?: 1, nextToPlay.video.episode ?: 1)
                            "${stringResource(R.string.action_play)} $epTag"
                        } else {
                            stringResource(R.string.action_play)
                        },
                        icon = Icons.Rounded.PlayArrow,
                        enabled = nextToPlay?.video?.fileTersedia == true,
                        onClick = { nextToPlay?.let { onPlayVideo(it.video.id) } },
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassActionButton(
                            text = stringResource(R.string.detail_change_poster),
                            icon = Icons.Rounded.Image,
                            onClick = {
                                posterPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        GlassActionButton(
                            text = stringResource(R.string.detail_genres_label),
                            icon = Icons.Rounded.LocalOffer,
                            onClick = { showGenreSheet = true },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                renameText = current.serial.judul
                                showRenameDialog = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_rename), maxLines = 1)
                        }
                        if (allSerials.count { it.serial.id != current.serial.id } > 0) {
                            OutlinedButton(
                                onClick = { showMergeDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Merge, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Gabung", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { showSplitDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.CallSplit, contentDescription = null, tint = BeoskopDanger, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pisah", color = BeoskopDanger, maxLines = 1)
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Season selector chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(seasons) { sNum ->
                            FilterChip(
                                selected = selectedSeason == sNum,
                                onClick = { selectedSeason = sNum },
                                label = { Text(stringResource(R.string.season_label, sNum)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BeoskopBlue,
                                    selectedLabelColor = BeoskopTextPrimary,
                                    containerColor = BeoskopSurfaceElevated,
                                    labelColor = BeoskopTextSecondary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // Episodes list
        items(episodesInSeason, key = { "ep_${it.video.id}" }) { ep ->
            EpisodeRow(
                item = ep,
                onPlay = { onPlayVideo(ep.video.id) },
                onDetail = { onOpenVideoDetail(ep.video.id) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
            )
        }
    }

    if (showGenreSheet) {
        GenrePickerSheet(
            title = stringResource(R.string.detail_genres_label),
            allGenres = allGenres,
            initialSelectedIds = current.genres.map { it.id }.toSet(),
            onCreateCustomGenre = viewModel::createCustomGenre,
            onConfirm = { ids ->
                viewModel.setGenres(ids)
                showGenreSheet = false
            },
            onDismiss = { showGenreSheet = false }
        )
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

    if (showMergeDialog) {
        val otherSerials = allSerials.filter { it.serial.id != current.serial.id }
        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.detail_serial_merge), color = BeoskopTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    otherSerials.forEach { target ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BeoskopSurfaceElevated)
                                .clickable {
                                    showMergeDialog = false
                                    viewModel.mergeInto(target.serial.id, onMerged = onBack)
                                }
                                .padding(12.dp)
                        ) {
                            Text(target.serial.judul, color = BeoskopTextPrimary)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMergeDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }

    if (showSplitDialog) {
        AlertDialog(
            onDismissRequest = { showSplitDialog = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.detail_serial_split), color = BeoskopTextPrimary) },
            text = { Text(stringResource(R.string.detail_serial_split_msg), color = BeoskopTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSplitDialog = false
                        viewModel.splitToFilms(onSplit = onBack)
                    }
                ) { Text(stringResource(R.string.action_save), color = BeoskopDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showSplitDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun EpisodeRow(
    item: VideoWithProgress,
    onPlay: () -> Unit,
    onDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = item.video
    val finished = item.progress?.selesai == true
    val epLabel = stringResource(R.string.episode_label, video.episode ?: 1)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(104.dp)
                .aspectRatio(16f / 9f)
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
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BeoskopSky)
            }
            if (item.progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                        .background(BeoskopSurfaceBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(item.progressFraction)
                            .height(3.dp)
                            .background(BeoskopPrimaryGradient)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = epLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = BeoskopSky,
                    fontWeight = FontWeight.Bold
                )
                if (finished) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = stringResource(R.string.watched_badge),
                        tint = BeoskopSuccess,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = video.judul,
                style = MaterialTheme.typography.titleSmall,
                color = BeoskopTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (video.durasiMs > 0L) {
                Text(
                    text = Formatters.formatDuration(video.durasiMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = BeoskopTextSecondary
                )
            }
        }

        IconButton(onClick = onDetail, modifier = Modifier.size(44.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_detail), tint = BeoskopTextSecondary)
        }
    }
}
