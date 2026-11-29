package com.beoskop.player.ui.search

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import com.beoskop.player.R
import com.beoskop.player.data.db.KoleksiWithVideos
import com.beoskop.player.data.db.SerialWithEpisodes
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
import com.beoskop.player.ui.theme.BeoskopSky
import com.beoskop.player.ui.theme.BeoskopSurface
import com.beoskop.player.ui.theme.BeoskopSurfaceBorder
import com.beoskop.player.ui.theme.BeoskopSurfaceElevated
import com.beoskop.player.ui.theme.BeoskopTextMuted
import com.beoskop.player.ui.theme.BeoskopTextPrimary
import com.beoskop.player.ui.theme.BeoskopTextSecondary
import com.beoskop.player.util.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val recentSearches: List<String> = emptyList(),
    val matchedFilms: List<VideoWithProgress> = emptyList(),
    val matchedSerials: List<SerialWithEpisodes> = emptyList(),
    val matchedKoleksi: List<KoleksiWithVideos> = emptyList()
) {
    val hasAnyResult: Boolean
        get() = matchedFilms.isNotEmpty() || matchedSerials.isNotEmpty() || matchedKoleksi.isNotEmpty()
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: VideoRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")

    val uiState: StateFlow<SearchUiState> = combine(
        queryFlow,
        repository.films,
        repository.serials,
        repository.koleksi,
        repository.settings
    ) { query, films, serials, koleksi, settings ->
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) {
            SearchUiState(
                query = query,
                recentSearches = settings.recentSearches
            )
        } else {
            // Map videoId -> collection names so searching by collection name also surfaces its films
            val koleksiNamesByVideo = mutableMapOf<Long, MutableList<String>>()
            for (k in koleksi) {
                for (v in k.videos) {
                    koleksiNamesByVideo.getOrPut(v.video.id) { mutableListOf() }.add(k.koleksi.nama)
                }
            }

            val matchedFilms = films.filter { item ->
                item.video.judul.lowercase(Locale.US).contains(q) ||
                    item.video.namaFile.lowercase(Locale.US).contains(q) ||
                    item.genres.any { it.nama.lowercase(Locale.US).contains(q) } ||
                    (item.video.negara?.lowercase(Locale.US)?.contains(q) == true) ||
                    (item.video.tahun?.toString()?.contains(q) == true) ||
                    (koleksiNamesByVideo[item.video.id]?.any { it.lowercase(Locale.US).contains(q) } == true)
            }

            val matchedSerials = serials
                .filter { it.episodes.isNotEmpty() }
                .filter { s ->
                    s.serial.judul.lowercase(Locale.US).contains(q) ||
                        s.genres.any { it.nama.lowercase(Locale.US).contains(q) } ||
                        s.episodes.any { ep ->
                            ep.video.judul.lowercase(Locale.US).contains(q) ||
                                ep.genres.any { it.nama.lowercase(Locale.US).contains(q) }
                        }
                }

            val matchedKoleksi = koleksi.filter { k ->
                k.koleksi.nama.lowercase(Locale.US).contains(q) ||
                    k.videos.any { it.video.judul.lowercase(Locale.US).contains(q) }
            }

            SearchUiState(
                query = query,
                recentSearches = settings.recentSearches,
                matchedFilms = matchedFilms,
                matchedSerials = matchedSerials,
                matchedKoleksi = matchedKoleksi
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SearchUiState()
    )

    fun updateQuery(query: String) {
        queryFlow.value = query
    }

    fun submitSearch() {
        val q = queryFlow.value.trim()
        if (q.length >= 2) {
            viewModelScope.launch { repository.addRecentSearch(q) }
        }
    }

    fun removeRecentSearch(term: String) {
        viewModelScope.launch { repository.removeRecentSearch(term) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { repository.clearRecentSearches() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onOpenSerial: (Long) -> Unit,
    onOpenKoleksi: (Long) -> Unit,
    onPlayVideo: (Long) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top search bar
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
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text(stringResource(R.string.search_placeholder), color = BeoskopTextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = BeoskopSky) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateQuery("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = null, tint = BeoskopTextSecondary)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = BeoskopSurface,
                    unfocusedContainerColor = BeoskopSurface,
                    focusedBorderColor = BeoskopBlue,
                    unfocusedBorderColor = BeoskopSurfaceBorder,
                    focusedTextColor = BeoskopTextPrimary,
                    unfocusedTextColor = BeoskopTextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            )
        }

        if (state.query.isBlank()) {
            // Recent searches (up to 10)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                if (state.recentSearches.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = BeoskopSky,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.search_recent),
                                style = MaterialTheme.typography.titleSmall,
                                color = BeoskopTextPrimary
                            )
                        }
                        TextButton(onClick = viewModel::clearRecentSearches) {
                            Text(stringResource(R.string.action_clear_all), color = BeoskopSky)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.recentSearches.forEach { term ->
                            InputChip(
                                selected = false,
                                onClick = { viewModel.updateQuery(term) },
                                label = { Text(term) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { viewModel.removeRecentSearch(term) }
                                    )
                                },
                                colors = InputChipDefaults.inputChipColors(
                                    containerColor = BeoskopSurfaceElevated,
                                    labelColor = BeoskopTextPrimary,
                                    trailingIconColor = BeoskopTextSecondary
                                )
                            )
                        }
                    }
                }
            }
        } else if (!state.hasAnyResult) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.search_no_results, state.query),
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
                // 1. Film group
                if (state.matchedFilms.isNotEmpty()) {
                    item(key = "hdr_films") {
                        SearchGroupHeader("${stringResource(R.string.search_group_movies)} (${state.matchedFilms.size})")
                    }
                    items(state.matchedFilms, key = { "sf_${it.video.id}" }) { item ->
                        SearchFilmRow(
                            item = item,
                            onDetail = {
                                viewModel.submitSearch()
                                onOpenDetail(item.video.id)
                            },
                            onPlay = {
                                viewModel.submitSearch()
                                onPlayVideo(item.video.id)
                            }
                        )
                    }
                }

                // 2. Serial group
                if (state.matchedSerials.isNotEmpty()) {
                    item(key = "hdr_serials") {
                        SearchGroupHeader("${stringResource(R.string.search_group_series)} (${state.matchedSerials.size})")
                    }
                    items(state.matchedSerials, key = { "ss_${it.serial.id}" }) { s ->
                        SearchSerialRow(
                            item = s,
                            onClick = {
                                viewModel.submitSearch()
                                onOpenSerial(s.serial.id)
                            }
                        )
                    }
                }

                // 3. Koleksi group
                if (state.matchedKoleksi.isNotEmpty()) {
                    item(key = "hdr_koleksi") {
                        SearchGroupHeader("${stringResource(R.string.search_group_collections)} (${state.matchedKoleksi.size})")
                    }
                    items(state.matchedKoleksi, key = { "sk_${it.koleksi.id}" }) { k ->
                        SearchKoleksiRow(
                            item = k,
                            onClick = {
                                viewModel.submitSearch()
                                onOpenKoleksi(k.koleksi.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchGroupHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = BeoskopSky,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
    )
}

@Composable
private fun SearchFilmRow(
    item: VideoWithProgress,
    onDetail: () -> Unit,
    onPlay: () -> Unit
) {
    val video = item.video
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onDetail)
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
            val meta = buildList {
                video.tahun?.let { add("$it") }
                if (video.durasiMs > 0L) add(Formatters.formatDuration(video.durasiMs))
                if (item.genres.isNotEmpty()) add(item.genres.take(2).joinToString(", ") { it.nama })
            }.joinToString(" • ")
            if (meta.isNotEmpty()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(meta, style = MaterialTheme.typography.bodyMedium, color = BeoskopTextSecondary, maxLines = 1)
            }
        }
        IconButton(
            onClick = onPlay,
            enabled = video.fileTersedia,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(BeoskopBlue.copy(alpha = 0.2f))
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BeoskopSky)
        }
    }
}

@Composable
private fun SearchSerialRow(
    item: SerialWithEpisodes,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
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
            if (!item.displayPosterPath.isNullOrBlank()) {
                AsyncImage(
                    model = File(item.displayPosterPath!!),
                    contentDescription = item.serial.judul,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.Tv, contentDescription = null, tint = BeoskopSky)
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.serial.judul,
                style = MaterialTheme.typography.titleSmall,
                color = BeoskopTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.episode_count_fmt, item.episodes.size) +
                    if (item.genres.isNotEmpty()) " • ${item.genres.take(2).joinToString(", ") { it.nama }}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = BeoskopTextSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SearchKoleksiRow(
    item: KoleksiWithVideos,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BeoskopBlue.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.CollectionsBookmark, contentDescription = null, tint = BeoskopSky)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.koleksi.nama, style = MaterialTheme.typography.titleSmall, color = BeoskopTextPrimary)
            Text(
                text = stringResource(R.string.collections_video_count, item.videos.size),
                style = MaterialTheme.typography.bodyMedium,
                color = BeoskopTextSecondary
            )
        }
    }
}
