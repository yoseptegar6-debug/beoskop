package com.beoskop.player.ui.detail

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.beoskop.player.R
import com.beoskop.player.data.db.DownloadStatus
import com.beoskop.player.data.db.MediaJenis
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
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onPlayVideo: (Long) -> Unit,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val item by viewModel.videoState.collectAsStateWithLifecycle()
    val allGenres by viewModel.allGenres.collectAsStateWithLifecycle()
    val allSerials by viewModel.allSerials.collectAsStateWithLifecycle()
    val allKoleksi by viewModel.allKoleksi.collectAsStateWithLifecycle()
    val memberKoleksiIds by viewModel.memberKoleksiIds.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val tmdbUiState by viewModel.tmdbUiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteDownloadDialog by remember { mutableStateOf(false) }
    var showCellularConfirmDialog by remember { mutableStateOf(false) }
    var showGenreSheet by remember { mutableStateOf(false) }
    var showKoleksiSheet by remember { mutableStateOf(false) }
    var showMetadataSheet by remember { mutableStateOf(false) }

    val needInternetText = stringResource(R.string.drive_need_internet)
    val noTmdbKeyText = stringResource(R.string.tmdb_no_key_msg)

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.updatePoster(uri)
    }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            viewModel.clearMessage()
        }
    }

    fun requestDriveDownload() {
        val status = viewModel.currentNetworkStatus()
        when {
            !status.isOnline -> scope.launch { snackbarHostState.showSnackbar(needInternetText) }
            status.isCellular -> showCellularConfirmDialog = true
            else -> viewModel.startDriveDownload(allowCellularOverride = false)
        }
    }

    Scaffold(
        containerColor = BeoskopBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val current = item
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BeoskopBlack)
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.detail_loading), color = BeoskopTextSecondary)
            }
            return@Scaffold
        }

        val video = current.video
        val artworkPath = current.displayArtworkPath
        val hasProgress = (current.progress?.posisiMs ?: 0L) > 0L && current.progress?.selesai != true
        val canPlayNow = if (video.isDrive) {
            video.isDownloadedLocal || networkStatus.isOnline
        } else {
            video.fileTersedia
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BeoskopBlack)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            // Top backdrop + centered 2:3 poster
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(355.dp)
            ) {
                if (!artworkPath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(artworkPath),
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
                                0.48f to BeoskopBlack.copy(alpha = 0.5f),
                                0.85f to BeoskopBlack.copy(alpha = 0.94f),
                                1f to BeoskopBlack
                            )
                        )
                )

                // Back + Heart + Bookmark top bar
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(14.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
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

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = viewModel::toggleFavorite,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (video.favorit) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.detail_favorite),
                                tint = if (video.favorit) BeoskopDanger else BeoskopTextPrimary
                            )
                        }
                        IconButton(
                            onClick = viewModel::toggleWatchlist,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        ) {
                            Icon(
                                imageVector = if (video.daftarTonton) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = stringResource(R.string.detail_watchlist),
                                tint = if (video.daftarTonton) BeoskopSky else BeoskopTextPrimary
                            )
                        }
                    }
                }

                // Centered 2:3 Poster
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .width(172.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BeoskopSurface)
                        .border(1.5.dp, BeoskopSky.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artworkPath.isNullOrBlank()) {
                        AsyncImage(
                            model = File(artworkPath),
                            contentDescription = video.judul,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (video.isDrive) Icons.Rounded.Cloud else Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = BeoskopSky,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = video.judul,
                    style = MaterialTheme.typography.headlineMedium,
                    color = BeoskopTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = video.namaFile,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopTextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetadataPill(
                        if (video.jenis == MediaJenis.SERIAL) stringResource(R.string.detail_kind_serial)
                        else stringResource(R.string.detail_kind_film),
                        accent = true
                    )
                    if (video.isDrive) {
                        MetadataPill(
                            if (video.isDownloadedLocal) stringResource(R.string.drive_status_downloaded)
                            else stringResource(R.string.drive_status_streaming),
                            accent = true
                        )
                    }
                    video.rating?.takeIf { it > 0f }?.let { r ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x33FFD700))
                                .border(1.dp, Color(0x88FFD700), RoundedCornerShape(8.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", r),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFFD700),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    MetadataPill(Formatters.formatExtension(video.namaFile))
                    video.tahun?.let { MetadataPill("$it") }
                    video.negara?.takeIf { it.isNotBlank() }?.let { MetadataPill(it) }
                    if (video.durasiMs > 0L) MetadataPill(Formatters.formatDuration(video.durasiMs))
                    if (video.lebar > 0 && video.tinggi > 0) {
                        MetadataPill(Formatters.formatResolution(video.lebar, video.tinggi))
                    }
                    if (video.ukuranByte > 0L) MetadataPill(Formatters.formatFileSize(video.ukuranByte))
                }

                // Genres
                if (current.genres.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        current.genres.forEach { g -> MetadataPill(g.nama, accent = true) }
                    }
                }

                // Synopsis from TMDB
                if (!video.sinopsis.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BeoskopSurface)
                            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.tmdb_synopsis),
                            style = MaterialTheme.typography.labelLarge,
                            color = BeoskopSky
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = video.sinopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = BeoskopTextSecondary
                        )
                    }
                }

                // Missing local file warning
                if (!video.isDrive && !video.fileTersedia) {
                    Spacer(modifier = Modifier.height(16.dp))
                    WarningBanner(text = stringResource(R.string.detail_missing_warning))
                }

                // Offline Drive warning
                if (video.isDrive && !video.isDownloadedLocal && !networkStatus.isOnline) {
                    Spacer(modifier = Modifier.height(16.dp))
                    WarningBanner(text = stringResource(R.string.drive_need_internet))
                }

                if (hasProgress && current.progress != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "${Formatters.formatDuration(current.progress.posisiMs)} / ${Formatters.formatDuration(video.durasiMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BeoskopSky
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(BeoskopSurfaceBorder)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(current.progressFraction)
                                .height(5.dp)
                                .background(BeoskopPrimaryGradient)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Primary Play Button
                GradientActionButton(
                    text = stringResource(if (hasProgress) R.string.action_continue_watching else R.string.action_watch_now),
                    icon = Icons.Rounded.PlayArrow,
                    enabled = canPlayNow,
                    onClick = { onPlayVideo(video.id) },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                )

                // Google Drive Offline Download Section (F23, F24, F25)
                if (video.isDrive) {
                    Spacer(modifier = Modifier.height(14.dp))
                    DriveDownloadSection(
                        status = video.statusUnduh,
                        downloadedBytes = video.ukuranUnduhByte,
                        totalBytes = video.ukuranByte,
                        errorReason = video.downloadErrorReason,
                        onDownload = { requestDriveDownload() },
                        onPause = viewModel::pauseDriveDownload,
                        onCancel = viewModel::cancelDriveDownload,
                        onDeleteLocal = { showDeleteDownloadDialog = true }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // TMDB Auto-Fill Button (F26)
                GlassActionButton(
                    text = stringResource(R.string.tmdb_autofill),
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = {
                        if (!viewModel.hasTmdbApiKey()) {
                            scope.launch { snackbarHostState.showSnackbar(noTmdbKeyText) }
                        } else if (!networkStatus.isOnline) {
                            scope.launch { snackbarHostState.showSnackbar(needInternetText) }
                        } else {
                            viewModel.triggerTmdbAutoFill()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Koleksi & Genre
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassActionButton(
                        text = stringResource(R.string.detail_add_to_collection),
                        icon = Icons.Rounded.CollectionsBookmark,
                        onClick = { showKoleksiSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    GlassActionButton(
                        text = stringResource(R.string.detail_genres_label),
                        icon = Icons.Rounded.LocalOffer,
                        onClick = { showGenreSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                GlassActionButton(
                    text = stringResource(R.string.detail_edit_metadata),
                    icon = Icons.Rounded.Tune,
                    onClick = { showMetadataSheet = true },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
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
                        text = stringResource(R.string.action_rename),
                        icon = Icons.Rounded.Edit,
                        onClick = {
                            renameText = video.judul
                            showRenameDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!video.pathPoster.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = viewModel::resetPosterToThumbnail,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BeoskopTextSecondary),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.detail_reset_poster))
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BeoskopDanger),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.detail_remove_library))
                }
            }
        }
    }

    // TMDB Searching / Candidate Picker / Not Found Sheets (F26)
    when (val tState = tmdbUiState) {
        is TmdbUiState.Searching -> {
            AlertDialog(
                onDismissRequest = {},
                containerColor = BeoskopSurface,
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        CircularProgressIndicator(color = BeoskopSky, modifier = Modifier.size(28.dp))
                        Text("TMDB…", color = BeoskopTextPrimary)
                    }
                },
                confirmButton = {}
            )
        }

        is TmdbUiState.PickCandidate -> {
            var manualSearch by remember { mutableStateOf("") }
            ModalBottomSheet(
                onDismissRequest = viewModel::dismissTmdbState,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = BeoskopSurface,
                contentColor = BeoskopTextPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.tmdb_pick_candidate), style = MaterialTheme.typography.titleLarge)

                    tState.candidates.forEach { cand ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(BeoskopSurfaceElevated)
                                .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
                                .clickable { viewModel.selectTmdbCandidate(cand) }
                                .padding(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(58.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BeoskopSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!cand.posterUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = cand.posterUrl,
                                        contentDescription = cand.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = BeoskopSky)
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cand.title, style = MaterialTheme.typography.titleSmall, color = BeoskopTextPrimary)
                                val sub = buildList {
                                    cand.year?.let { add("$it") }
                                    cand.rating?.let { add("★ ${String.format(Locale.US, "%.1f", it)}") }
                                }.joinToString(" • ")
                                if (sub.isNotEmpty()) {
                                    Text(sub, style = MaterialTheme.typography.labelMedium, color = BeoskopSky)
                                }
                                if (!cand.overview.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = cand.overview,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = BeoskopTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    ) {
                        OutlinedTextField(
                            value = manualSearch,
                            onValueChange = { manualSearch = it },
                            placeholder = { Text(stringResource(R.string.tmdb_search_manual_hint)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (manualSearch.isNotBlank()) viewModel.triggerTmdbAutoFill(manualSearch)
                            }
                        ) { Text(stringResource(R.string.action_search), color = BeoskopSky) }
                    }
                }
            }
        }

        is TmdbUiState.NotFound -> {
            var retryQuery by remember(tState.lastQuery) { mutableStateOf(tState.lastQuery) }
            AlertDialog(
                onDismissRequest = viewModel::dismissTmdbState,
                containerColor = BeoskopSurface,
                title = { Text(stringResource(R.string.tmdb_autofill), color = BeoskopTextPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(R.string.tmdb_not_found), color = BeoskopTextSecondary)
                        OutlinedTextField(
                            value = retryQuery,
                            onValueChange = { retryQuery = it },
                            placeholder = { Text(stringResource(R.string.tmdb_search_manual_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (retryQuery.isNotBlank()) viewModel.triggerTmdbAutoFill(retryQuery)
                        }
                    ) { Text(stringResource(R.string.action_search), color = BeoskopSky, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissTmdbState) {
                        Text(stringResource(R.string.action_close), color = BeoskopTextSecondary)
                    }
                }
            )
        }

        TmdbUiState.Idle -> Unit
    }

    // Cellular Data Download Confirmation Dialog (User Answer #4!)
    if (showCellularConfirmDialog && item != null) {
        val sizeStr = Formatters.formatFileSize(item!!.video.ukuranByte)
        AlertDialog(
            onDismissRequest = { showCellularConfirmDialog = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.drive_cellular_title), color = BeoskopTextPrimary) },
            text = { Text(stringResource(R.string.drive_cellular_msg, sizeStr), color = BeoskopTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCellularConfirmDialog = false
                        viewModel.startDriveDownload(allowCellularOverride = true)
                    }
                ) { Text(stringResource(R.string.drive_cellular_confirm), color = BeoskopSky, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCellularConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }

    // Delete Local Drive Download Confirmation Dialog (F24)
    if (showDeleteDownloadDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDownloadDialog = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.drive_delete_download_title), color = BeoskopTextPrimary) },
            text = { Text(stringResource(R.string.drive_delete_download_msg), color = BeoskopTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDownloadDialog = false
                        viewModel.deleteLocalDriveDownload()
                    }
                ) { Text(stringResource(R.string.action_delete), color = BeoskopDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDownloadDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }

    // Genre Multi-Select Sheet
    if (showGenreSheet) {
        GenrePickerSheet(
            title = stringResource(R.string.detail_genres_label),
            allGenres = allGenres,
            initialSelectedIds = item?.genres?.map { it.id }?.toSet().orEmpty(),
            onCreateCustomGenre = viewModel::createCustomGenre,
            onConfirm = { ids ->
                viewModel.setGenres(ids)
                showGenreSheet = false
            },
            onDismiss = { showGenreSheet = false }
        )
    }

    // Add to Collections Sheet
    if (showKoleksiSheet) {
        var newColName by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showKoleksiSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = BeoskopSurface,
            contentColor = BeoskopTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.detail_add_to_collection), style = MaterialTheme.typography.titleLarge)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newColName,
                        onValueChange = { newColName = it },
                        placeholder = { Text(stringResource(R.string.collections_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newColName.isNotBlank()) {
                                viewModel.createKoleksiAndAdd(newColName)
                                newColName = ""
                            }
                        },
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(BeoskopBlue)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = BeoskopTextPrimary)
                    }
                }

                allKoleksi.forEach { kol ->
                    val isMember = kol.koleksi.id in memberKoleksiIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(BeoskopSurfaceElevated)
                            .clickable { viewModel.toggleKoleksiMembership(kol.koleksi.id, isMember) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Checkbox(
                            checked = isMember,
                            onCheckedChange = { viewModel.toggleKoleksiMembership(kol.koleksi.id, isMember) }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(kol.koleksi.nama, color = BeoskopTextPrimary, modifier = Modifier.weight(1f))
                        Text("${kol.videos.size}", color = BeoskopTextSecondary)
                    }
                }
            }
        }
    }

    // Metadata & Kind Editor Sheet
    if (showMetadataSheet && item != null) {
        val v = item!!.video
        var isSerial by remember(v) { mutableStateOf(v.jenis == MediaJenis.SERIAL) }
        var selectedSerialId by remember(v) { mutableStateOf(v.serialId) }
        var newSerialTitle by remember(v) { mutableStateOf("") }
        var seasonText by remember(v) { mutableStateOf((v.musim ?: 1).toString()) }
        var episodeText by remember(v) { mutableStateOf((v.episode ?: 1).toString()) }
        var yearText by remember(v) { mutableStateOf(v.tahun?.toString().orEmpty()) }
        var countryText by remember(v) { mutableStateOf(v.negara.orEmpty()) }

        ModalBottomSheet(
            onDismissRequest = { showMetadataSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = BeoskopSurface,
            contentColor = BeoskopTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.detail_edit_metadata), style = MaterialTheme.typography.titleLarge)

                Text(stringResource(R.string.detail_kind_label), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = !isSerial,
                        onClick = { isSerial = false },
                        label = { Text(stringResource(R.string.detail_kind_film)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BeoskopBlue,
                            selectedLabelColor = BeoskopTextPrimary
                        )
                    )
                    FilterChip(
                        selected = isSerial,
                        onClick = { isSerial = true },
                        label = { Text(stringResource(R.string.detail_kind_serial)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BeoskopBlue,
                            selectedLabelColor = BeoskopTextPrimary
                        )
                    )
                }

                if (isSerial) {
                    Text(stringResource(R.string.detail_select_serial), style = MaterialTheme.typography.titleSmall)
                    if (allSerials.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            allSerials.forEach { s ->
                                FilterChip(
                                    selected = selectedSerialId == s.serial.id,
                                    onClick = {
                                        selectedSerialId = if (selectedSerialId == s.serial.id) null else s.serial.id
                                    },
                                    label = { Text(s.serial.judul) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BeoskopBlue,
                                        selectedLabelColor = BeoskopTextPrimary
                                    )
                                )
                            }
                        }
                    }
                    if (selectedSerialId == null) {
                        OutlinedTextField(
                            value = newSerialTitle,
                            onValueChange = { newSerialTitle = it },
                            label = { Text(stringResource(R.string.detail_new_serial_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = seasonText,
                            onValueChange = { seasonText = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.detail_season_hint)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = episodeText,
                            onValueChange = { episodeText = it.filter(Char::isDigit) },
                            label = { Text(stringResource(R.string.detail_episode_hint)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = yearText,
                    onValueChange = { yearText = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.detail_year_hint)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = countryText,
                    onValueChange = { countryText = it },
                    label = { Text(stringResource(R.string.detail_country_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                GradientActionButton(
                    text = stringResource(R.string.action_save),
                    onClick = {
                        viewModel.saveMetadata(
                            year = yearText.toIntOrNull(),
                            country = countryText,
                            isSerial = isSerial,
                            selectedSerialId = selectedSerialId,
                            newSerialTitle = newSerialTitle.ifBlank { v.judul },
                            season = seasonText.toIntOrNull() ?: 1,
                            episode = episodeText.toIntOrNull() ?: 1
                        )
                        showMetadataSheet = false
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
            title = { Text(stringResource(R.string.detail_remove_title), color = BeoskopTextPrimary) },
            text = { Text(stringResource(R.string.detail_remove_msg), color = BeoskopTextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteFromLibrary(onDeleted = onBack)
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

@Composable
private fun DriveDownloadSection(
    status: String,
    downloadedBytes: Long,
    totalBytes: Long,
    errorReason: String?,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onDeleteLocal: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        when (status) {
            DownloadStatus.COMPLETED -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = BeoskopSuccess)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.drive_status_downloaded),
                        style = MaterialTheme.typography.titleSmall,
                        color = BeoskopSuccess
                    )
                }
                OutlinedButton(
                    onClick = onDeleteLocal,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BeoskopDanger),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.drive_delete_download))
                }
            }

            DownloadStatus.DOWNLOADING -> {
                val frac = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                val pct = (frac * 100).toInt()
                Text(
                    text = "${stringResource(R.string.drive_downloading_pct, pct)} (${Formatters.formatFileSize(downloadedBytes)} / ${Formatters.formatFileSize(totalBytes)})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopSky
                )
                LinearProgressIndicator(
                    progress = { frac },
                    color = BeoskopBlue,
                    trackColor = BeoskopSurfaceBorder,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassActionButton(
                        text = stringResource(R.string.drive_pause_download),
                        icon = Icons.Rounded.Pause,
                        onClick = onPause,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BeoskopDanger),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(stringResource(R.string.drive_cancel_download))
                    }
                }
            }

            DownloadStatus.PAUSED -> {
                val frac = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
                Text(
                    text = "${Formatters.formatFileSize(downloadedBytes)} / ${Formatters.formatFileSize(totalBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopTextSecondary
                )
                LinearProgressIndicator(
                    progress = { frac },
                    color = BeoskopSky,
                    trackColor = BeoskopSurfaceBorder,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GradientActionButton(
                        text = stringResource(R.string.drive_resume_download),
                        icon = Icons.Rounded.Download,
                        onClick = onDownload,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onCancel,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BeoskopDanger),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.drive_cancel_download))
                    }
                }
            }

            DownloadStatus.RESTRICTED -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = BeoskopDanger)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = errorReason ?: stringResource(R.string.drive_error_restricted),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BeoskopDanger
                    )
                }
            }

            DownloadStatus.FAILED -> {
                Text(
                    text = errorReason ?: stringResource(R.string.drive_error_generic),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopDanger
                )
                GlassActionButton(
                    text = stringResource(R.string.action_retry),
                    icon = Icons.Rounded.Download,
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            else -> {
                GlassActionButton(
                    text = stringResource(R.string.drive_download_offline),
                    icon = Icons.Rounded.Download,
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WarningBanner(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopDanger.copy(alpha = 0.14f))
            .border(1.dp, BeoskopDanger.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Warning, contentDescription = null, tint = BeoskopDanger)
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = BeoskopTextPrimary)
    }
}

@Composable
private fun MetadataPill(text: String, accent: Boolean = false) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (accent) BeoskopBlue.copy(alpha = 0.22f) else BeoskopSurfaceElevated)
            .border(
                1.dp,
                if (accent) BeoskopSky.copy(alpha = 0.5f) else BeoskopSurfaceBorder,
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (accent) BeoskopSky else BeoskopTextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}
