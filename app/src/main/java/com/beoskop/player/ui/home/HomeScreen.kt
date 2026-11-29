package com.beoskop.player.ui.home

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.beoskop.player.BuildConfig
import com.beoskop.player.R
import com.beoskop.player.data.db.GenreEntity
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.ui.components.BeoskopBottomNavBar
import com.beoskop.player.ui.components.BeoskopLogoLockup
import com.beoskop.player.ui.components.GenrePickerSheet
import com.beoskop.player.ui.components.GlassActionButton
import com.beoskop.player.ui.components.GradientActionButton
import com.beoskop.player.ui.components.HomeSkeletonLoading
import com.beoskop.player.ui.components.KoleksiCard
import com.beoskop.player.ui.components.MainTab
import com.beoskop.player.ui.components.PosterCard
import com.beoskop.player.ui.components.SerialPosterCard
import com.beoskop.player.ui.settings.SettingsContent
import com.beoskop.player.ui.settings.SettingsViewModel
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
import com.beoskop.player.ui.theme.BeoskopDanger
import com.beoskop.player.ui.theme.BeoskopPrimaryGradient
import com.beoskop.player.ui.theme.BeoskopSky
import com.beoskop.player.ui.theme.BeoskopSurface
import com.beoskop.player.ui.theme.BeoskopSurfaceBorder
import com.beoskop.player.ui.theme.BeoskopSurfaceElevated
import com.beoskop.player.ui.theme.BeoskopSurfaceGlass
import com.beoskop.player.ui.theme.BeoskopTextMuted
import com.beoskop.player.ui.theme.BeoskopTextPrimary
import com.beoskop.player.ui.theme.BeoskopTextSecondary
import com.beoskop.player.util.Formatters
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenDetail: (Long) -> Unit,
    onOpenSerial: (Long) -> Unit,
    onOpenKoleksi: (Long) -> Unit,
    onPlayVideo: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenWatchlist: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDriveBrowser: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settingsMessage by settingsViewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showAddSheet by remember { mutableStateOf(false) }
    var showCreateKoleksiDialog by remember { mutableStateOf(false) }
    var newKoleksiName by remember { mutableStateOf("") }
    var isBulkSelecting by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab) {
        isBulkSelecting = false
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importVideos(uris)
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.addFolder(treeUri)
        }
    }

    val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) viewModel.scanMediaStoreAfterPermission()
    }

    fun triggerMediaStoreScan() {
        if (viewModel.hasMediaStorePermission()) {
            viewModel.scanMediaStoreAfterPermission()
        } else {
            permissionLauncher.launch(mediaPermission)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(settingsMessage) {
        if (settingsMessage != null) {
            snackbarHostState.showSnackbar(settingsMessage!!)
            settingsViewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = BeoskopBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BeoskopBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it }
            )
        },
        floatingActionButton = {
            if (selectedTab != MainTab.MORE && !isBulkSelecting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = BeoskopBlue, spotColor = BeoskopBlue)
                        .clip(RoundedCornerShape(16.dp))
                        .background(BeoskopPrimaryGradient)
                        .border(1.dp, BeoskopSky.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .clickable { showAddSheet = true }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.action_add),
                        tint = BeoskopTextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_add),
                        style = MaterialTheme.typography.labelLarge,
                        color = BeoskopTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BeoskopBlack)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (selectedTab) {
                MainTab.HOME -> {
                    BerandaTab(
                        uiState = uiState,
                        onOpenDetail = onOpenDetail,
                        onPlayVideo = onPlayVideo,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenSearch = onOpenSearch,
                        onOpenMovies = { selectedTab = MainTab.MOVIES },
                        onOpenFavorites = onOpenFavorites,
                        onPickFiles = {
                            videoPickerLauncher.launch(arrayOf("video/*", "application/octet-stream"))
                        },
                        onPickFolder = { folderPickerLauncher.launch(null) },
                        onScanDevice = { triggerMediaStoreScan() },
                        onOpenDriveBrowser = onOpenDriveBrowser
                    )
                }

                MainTab.MOVIES -> {
                    MoviesTab(
                        uiState = uiState,
                        onOpenDetail = onOpenDetail,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenSearch = onOpenSearch,
                        onSelectionModeChanged = { isBulkSelecting = it },
                        onUpdateFilter = viewModel::updateFilmFilter,
                        onCreateCustomGenre = viewModel::createCustomGenre,
                        onBulkApplyGenres = viewModel::bulkAddGenresToFilms
                    )
                }

                MainTab.SERIES -> {
                    SeriesTab(
                        uiState = uiState,
                        onOpenSerial = onOpenSerial,
                        onOpenSearch = onOpenSearch,
                        onSelectionModeChanged = { isBulkSelecting = it },
                        onUpdateFilter = viewModel::updateSerialFilter,
                        onCreateCustomGenre = viewModel::createCustomGenre,
                        onBulkApplyGenres = viewModel::bulkAddGenresToSerials
                    )
                }

                MainTab.COLLECTIONS -> {
                    CollectionsTab(
                        uiState = uiState,
                        onOpenKoleksi = onOpenKoleksi,
                        onOpenSearch = onOpenSearch,
                        onCreateNewClick = {
                            newKoleksiName = ""
                            showCreateKoleksiDialog = true
                        }
                    )
                }

                MainTab.MORE -> {
                    MoreTab(
                        uiState = uiState,
                        settingsViewModel = settingsViewModel,
                        onOpenWatchlist = onOpenWatchlist,
                        onOpenFavorites = onOpenFavorites,
                        onOpenHistory = onOpenHistory,
                        onPickFiles = {
                            videoPickerLauncher.launch(arrayOf("video/*", "application/octet-stream"))
                        },
                        onPickFolder = { folderPickerLauncher.launch(null) },
                        onScanDevice = { triggerMediaStoreScan() },
                        onRescanAll = { viewModel.rescanLibrary(silent = false) },
                        onOpenDriveBrowser = onOpenDriveBrowser
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = BeoskopSurface,
            contentColor = BeoskopTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.add_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = BeoskopTextPrimary
                )
                Text(
                    text = stringResource(R.string.add_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                AddActionRow(
                    icon = Icons.Rounded.VideoFile,
                    title = stringResource(R.string.add_pick_videos_title),
                    subtitle = stringResource(R.string.add_pick_videos_sub),
                    onClick = {
                        showAddSheet = false
                        videoPickerLauncher.launch(arrayOf("video/*", "application/octet-stream"))
                    }
                )
                AddActionRow(
                    icon = Icons.Rounded.CreateNewFolder,
                    title = stringResource(R.string.add_folder_title),
                    subtitle = stringResource(R.string.add_folder_sub),
                    onClick = {
                        showAddSheet = false
                        folderPickerLauncher.launch(null)
                    }
                )
                AddActionRow(
                    icon = Icons.Rounded.VideoLibrary,
                    title = stringResource(R.string.add_mediastore_title),
                    subtitle = stringResource(R.string.add_mediastore_sub),
                    onClick = {
                        showAddSheet = false
                        triggerMediaStoreScan()
                    }
                )
                if (uiState.isDriveConnected) {
                    AddActionRow(
                        icon = Icons.Rounded.Cloud,
                        title = stringResource(R.string.drive_add_from_title),
                        subtitle = stringResource(R.string.drive_add_from_sub),
                        onClick = {
                            showAddSheet = false
                            onOpenDriveBrowser()
                        }
                    )
                }
            }
        }
    }

    if (showCreateKoleksiDialog) {
        AlertDialog(
            onDismissRequest = { showCreateKoleksiDialog = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.collections_new), color = BeoskopTextPrimary) },
            text = {
                OutlinedTextField(
                    value = newKoleksiName,
                    onValueChange = { newKoleksiName = it },
                    placeholder = { Text(stringResource(R.string.collections_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newKoleksiName.isNotBlank()) {
                            viewModel.createKoleksi(newKoleksiName)
                            showCreateKoleksiDialog = false
                        }
                    }
                ) {
                    Text(stringResource(R.string.action_save), color = BeoskopSky, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateKoleksiDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StandardTopBar(
    title: String,
    isScanning: Boolean,
    onOpenSearch: () -> Unit,
    extraAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = BeoskopTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isScanning) {
                CircularProgressIndicator(
                    color = BeoskopSky,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            }
            extraAction?.invoke()
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.09f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.action_search),
                    tint = BeoskopTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BerandaTab(
    uiState: HomeUiState,
    onOpenDetail: (Long) -> Unit,
    onPlayVideo: (Long) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMovies: () -> Unit,
    onOpenFavorites: () -> Unit,
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onScanDevice: () -> Unit,
    onOpenDriveBrowser: () -> Unit
) {
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 90
        }
    }
    val headerBg by animateColorAsState(
        targetValue = if (isScrolled) BeoskopSurfaceGlass else Color.Transparent,
        label = "headerBg"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (uiState.allVideos.isEmpty()) {
            if (uiState.isScanning) {
                HomeSkeletonLoading()
            } else {
                EmptyLibraryState(
                    isDriveConnected = uiState.isDriveConnected,
                    onOpenDriveBrowser = onOpenDriveBrowser,
                    onPickFiles = onPickFiles,
                    onPickFolder = onPickFolder,
                    onScanDevice = onScanDevice
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 88.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (uiState.featuredVideos.isNotEmpty()) {
                    item(key = "hero_carousel") {
                        FeaturedHeroCarousel(
                            items = uiState.featuredVideos,
                            onPlay = onPlayVideo,
                            onDetail = onOpenDetail
                        )
                    }
                }

                if (uiState.continueWatching.isNotEmpty()) {
                    item(key = "sec_continue") {
                        PosterCarouselSection(
                            title = stringResource(R.string.home_continue_watching),
                            items = uiState.continueWatching,
                            onItemClick = onOpenDetail,
                            onToggleFavorite = onToggleFavorite,
                            onSeeAll = onOpenMovies
                        )
                    }
                }

                if (uiState.recentlyAdded.isNotEmpty()) {
                    item(key = "sec_recent") {
                        PosterCarouselSection(
                            title = stringResource(R.string.home_recently_added),
                            items = uiState.recentlyAdded,
                            onItemClick = onOpenDetail,
                            onToggleFavorite = onToggleFavorite,
                            onSeeAll = onOpenMovies
                        )
                    }
                }

                if (uiState.favorites.isNotEmpty()) {
                    item(key = "sec_favorites") {
                        PosterCarouselSection(
                            title = stringResource(R.string.home_favorites),
                            items = uiState.favorites,
                            onItemClick = onOpenDetail,
                            onToggleFavorite = onToggleFavorite,
                            onSeeAll = onOpenFavorites
                        )
                    }
                }

                // Dynamic Genre rows (only genres with >= 3 videos per PRD v1.1)
                items(
                    items = uiState.genreShelves,
                    key = { "genre_shelf_${it.genre.id}" }
                ) { shelf ->
                    PosterCarouselSection(
                        title = shelf.genre.nama,
                        items = shelf.videos,
                        onItemClick = onOpenDetail,
                        onToggleFavorite = onToggleFavorite,
                        onSeeAll = onOpenMovies
                    )
                }

                item(key = "footer") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp)
                    ) {
                        BeoskopLogoLockup(compact = true)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.home_footer),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BeoskopTextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Floating Translucent Top Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    if (isScrolled) {
                        Brush.verticalGradient(listOf(headerBg, headerBg))
                    } else {
                        Brush.verticalGradient(listOf(BeoskopBlack.copy(alpha = 0.78f), Color.Transparent))
                    }
                )
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BeoskopLogoLockup()

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (uiState.isScanning) {
                            CircularProgressIndicator(
                                color = BeoskopSky,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.action_search),
                                tint = BeoskopTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (isScrolled) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(BeoskopSurfaceBorder.copy(alpha = 0.6f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MoviesTab(
    uiState: HomeUiState,
    onOpenDetail: (Long) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onSelectionModeChanged: (Boolean) -> Unit,
    onUpdateFilter: ((FilterState) -> FilterState) -> Unit,
    onCreateCustomGenre: (String) -> Unit,
    onBulkApplyGenres: (Set<Long>, Set<Long>) -> Unit
) {
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showBulkGenreSheet by remember { mutableStateOf(false) }

    LaunchedEffect(selectionMode) {
        onSelectionModeChanged(selectionMode)
    }

    Box(modifier = Modifier.fillMaxSize().background(BeoskopBlack)) {
        Column(modifier = Modifier.fillMaxSize()) {
            StandardTopBar(
                title = "${stringResource(R.string.movies_title)} (${uiState.filteredFilms.size})",
                isScanning = uiState.isScanning,
                onOpenSearch = onOpenSearch,
                extraAction = {
                    IconButton(
                        onClick = {
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedIds = emptySet()
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (selectionMode) BeoskopBlue else Color.White.copy(alpha = 0.09f)
                            )
                    ) {
                        Icon(
                            imageVector = if (selectionMode) Icons.Rounded.Close else Icons.Rounded.Checklist,
                            contentDescription = stringResource(R.string.bulk_edit_genres),
                            tint = BeoskopTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )

            MediaFilterBar(
                filter = uiState.filmFilter,
                genres = uiState.allGenres,
                years = uiState.availableFilmYears,
                countries = uiState.availableFilmCountries,
                onUpdateFilter = onUpdateFilter
            )

            if (uiState.filteredFilms.isEmpty()) {
                TypeEmptyState(
                    icon = Icons.Rounded.Movie,
                    title = stringResource(R.string.movies_empty_title),
                    subtitle = stringResource(R.string.type_detection_hint)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 8.dp,
                        bottom = 88.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.filteredFilms,
                        key = { "film_${it.video.id}" }
                    ) { item ->
                        val isSel = item.video.id in selectedIds
                        PosterCard(
                            item = item,
                            onClick = {
                                if (selectionMode) {
                                    selectedIds = if (isSel) selectedIds - item.video.id else selectedIds + item.video.id
                                } else {
                                    onOpenDetail(item.video.id)
                                }
                            },
                            onToggleFavorite = { onToggleFavorite(item.video.id, item.video.favorit) },
                            selectionMode = selectionMode,
                            isSelected = isSel,
                            onLongClick = {
                                selectionMode = true
                                selectedIds = selectedIds + item.video.id
                            },
                            isOnline = uiState.isOnline
                        )
                    }
                }
            }
        }

        if (selectionMode) {
            BulkEditBar(
                selectedCount = selectedIds.size,
                onApplyGenres = { showBulkGenreSheet = true },
                onCancel = {
                    selectionMode = false
                    selectedIds = emptySet()
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showBulkGenreSheet) {
        GenrePickerSheet(
            title = stringResource(R.string.bulk_edit_genres),
            allGenres = uiState.allGenres,
            initialSelectedIds = emptySet(),
            onCreateCustomGenre = onCreateCustomGenre,
            onConfirm = { genreIds ->
                onBulkApplyGenres(selectedIds, genreIds)
                showBulkGenreSheet = false
                selectionMode = false
                selectedIds = emptySet()
            },
            onDismiss = { showBulkGenreSheet = false }
        )
    }
}

@Composable
private fun SeriesTab(
    uiState: HomeUiState,
    onOpenSerial: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onSelectionModeChanged: (Boolean) -> Unit,
    onUpdateFilter: ((FilterState) -> FilterState) -> Unit,
    onCreateCustomGenre: (String) -> Unit,
    onBulkApplyGenres: (Set<Long>, Set<Long>) -> Unit
) {
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var showBulkGenreSheet by remember { mutableStateOf(false) }

    LaunchedEffect(selectionMode) {
        onSelectionModeChanged(selectionMode)
    }

    Box(modifier = Modifier.fillMaxSize().background(BeoskopBlack)) {
        Column(modifier = Modifier.fillMaxSize()) {
            StandardTopBar(
                title = "${stringResource(R.string.series_title)} (${uiState.filteredSerials.size})",
                isScanning = uiState.isScanning,
                onOpenSearch = onOpenSearch,
                extraAction = {
                    IconButton(
                        onClick = {
                            selectionMode = !selectionMode
                            if (!selectionMode) selectedIds = emptySet()
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (selectionMode) BeoskopBlue else Color.White.copy(alpha = 0.09f)
                            )
                    ) {
                        Icon(
                            imageVector = if (selectionMode) Icons.Rounded.Close else Icons.Rounded.Checklist,
                            contentDescription = stringResource(R.string.bulk_edit_genres),
                            tint = BeoskopTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )

            MediaFilterBar(
                filter = uiState.serialFilter,
                genres = uiState.allGenres,
                years = uiState.availableSerialYears,
                countries = uiState.availableSerialCountries,
                onUpdateFilter = onUpdateFilter
            )

            if (uiState.filteredSerials.isEmpty()) {
                TypeEmptyState(
                    icon = Icons.Rounded.Tv,
                    title = stringResource(R.string.series_empty_title),
                    subtitle = stringResource(R.string.type_detection_hint)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 8.dp,
                        bottom = 88.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.filteredSerials,
                        key = { "serial_${it.serial.id}" }
                    ) { item ->
                        val isSel = item.serial.id in selectedIds
                        SerialPosterCard(
                            item = item,
                            onClick = {
                                if (selectionMode) {
                                    selectedIds = if (isSel) selectedIds - item.serial.id else selectedIds + item.serial.id
                                } else {
                                    onOpenSerial(item.serial.id)
                                }
                            },
                            selectionMode = selectionMode,
                            isSelected = isSel,
                            onLongClick = {
                                selectionMode = true
                                selectedIds = selectedIds + item.serial.id
                            }
                        )
                    }
                }
            }
        }

        if (selectionMode) {
            BulkEditBar(
                selectedCount = selectedIds.size,
                onApplyGenres = { showBulkGenreSheet = true },
                onCancel = {
                    selectionMode = false
                    selectedIds = emptySet()
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    if (showBulkGenreSheet) {
        GenrePickerSheet(
            title = stringResource(R.string.bulk_edit_genres),
            allGenres = uiState.allGenres,
            initialSelectedIds = emptySet(),
            onCreateCustomGenre = onCreateCustomGenre,
            onConfirm = { genreIds ->
                onBulkApplyGenres(selectedIds, genreIds)
                showBulkGenreSheet = false
                selectionMode = false
                selectedIds = emptySet()
            },
            onDismiss = { showBulkGenreSheet = false }
        )
    }
}

@Composable
private fun CollectionsTab(
    uiState: HomeUiState,
    onOpenKoleksi: (Long) -> Unit,
    onOpenSearch: () -> Unit,
    onCreateNewClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
    ) {
        StandardTopBar(
            title = stringResource(R.string.collections_title),
            isScanning = uiState.isScanning,
            onOpenSearch = onOpenSearch
        )

        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            GradientActionButton(
                text = stringResource(R.string.collections_new),
                icon = Icons.Rounded.Add,
                onClick = onCreateNewClick,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (uiState.allKoleksi.isEmpty()) {
            TypeEmptyState(
                icon = Icons.Rounded.CollectionsBookmark,
                title = stringResource(R.string.collections_empty_title),
                subtitle = stringResource(R.string.collections_empty_sub)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.allKoleksi,
                    key = { "kol_${it.koleksi.id}" }
                ) { item ->
                    KoleksiCard(
                        item = item,
                        onClick = { onOpenKoleksi(item.koleksi.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreTab(
    uiState: HomeUiState,
    settingsViewModel: SettingsViewModel,
    onOpenWatchlist: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenHistory: () -> Unit,
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onScanDevice: () -> Unit,
    onRescanAll: () -> Unit,
    onOpenDriveBrowser: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Library Summary Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(listOf(BeoskopBlue.copy(alpha = 0.2f), BeoskopSurface))
                )
                .border(1.dp, BeoskopBlue.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BeoskopLogoLockup()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BeoskopBlue.copy(alpha = 0.22f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    val versionLabel = "v${BuildConfig.VERSION_NAME.removeSuffix("-debug")}"
                    Text(
                        text = if (uiState.isDriveConnected) "$versionLabel • DRIVE" else versionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = BeoskopSky,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatPill("Video", "${uiState.allVideos.size}")
                StatPill("Storage", Formatters.formatFileSize(uiState.totalSizeBytes))
                StatPill("Durasi", Formatters.formatDuration(uiState.totalDurationMs))
            }
        }

        // Personal Lists: Daftar Tonton, Favorit, Riwayat (PRD v1.1 Section 3)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuNavRow(
                icon = Icons.Rounded.Bookmark,
                iconTint = BeoskopSky,
                title = stringResource(R.string.more_watchlist),
                count = uiState.watchlistCount,
                onClick = onOpenWatchlist
            )
            MenuNavRow(
                icon = Icons.Rounded.Favorite,
                iconTint = BeoskopDanger,
                title = stringResource(R.string.more_favorites),
                count = uiState.favorites.size,
                onClick = onOpenFavorites
            )
            MenuNavRow(
                icon = Icons.Rounded.History,
                iconTint = BeoskopSky,
                title = stringResource(R.string.more_history),
                count = uiState.historyCount,
                onClick = onOpenHistory
            )
        }

        // Quick scan / import 2x2 grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickActionTile(
                    icon = Icons.Rounded.VideoFile,
                    label = stringResource(R.string.home_pick_files),
                    onClick = onPickFiles,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.CreateNewFolder,
                    label = stringResource(R.string.home_pick_folder),
                    onClick = onPickFolder,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickActionTile(
                    icon = Icons.Rounded.VideoLibrary,
                    label = stringResource(R.string.home_scan_device),
                    onClick = onScanDevice,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(R.string.action_scan),
                    onClick = onRescanAll,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Full Settings (Drive, TMDB, Folders, Playback, Subtitles, Language, About)
        SettingsContent(
            viewModel = settingsViewModel,
            onOpenDriveBrowser = onOpenDriveBrowser
        )
    }
}

@Composable
private fun MediaFilterBar(
    filter: FilterState,
    genres: List<GenreEntity>,
    years: List<Int>,
    countries: List<String>,
    onUpdateFilter: ((FilterState) -> FilterState) -> Unit
) {
    var showGenreMenu by remember { mutableStateOf(false) }
    var showYearMenu by remember { mutableStateOf(false) }
    var showCountryMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val selectedGenreName = genres.firstOrNull { it.id == filter.genreId }?.nama

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Sort menu chip
        item {
            Box {
                FilterChip(
                    selected = filter.sort != MediaSortOption.NEWEST,
                    onClick = { showSortMenu = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(stringResource(filter.sort.labelRes)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeoskopBlue,
                        selectedLabelColor = BeoskopTextPrimary,
                        containerColor = BeoskopSurfaceElevated,
                        labelColor = BeoskopTextPrimary
                    )
                )
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    containerColor = BeoskopSurface
                ) {
                    MediaSortOption.entries.forEach { opt ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(opt.labelRes),
                                    color = if (filter.sort == opt) BeoskopSky else BeoskopTextPrimary
                                )
                            },
                            onClick = {
                                onUpdateFilter { it.copy(sort = opt) }
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Genre filter chip
        item {
            Box {
                FilterChip(
                    selected = filter.genreId != null,
                    onClick = { showGenreMenu = true },
                    label = { Text(selectedGenreName ?: stringResource(R.string.filter_genre)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeoskopBlue,
                        selectedLabelColor = BeoskopTextPrimary,
                        containerColor = BeoskopSurfaceElevated,
                        labelColor = BeoskopTextSecondary
                    )
                )
                DropdownMenu(
                    expanded = showGenreMenu,
                    onDismissRequest = { showGenreMenu = false },
                    containerColor = BeoskopSurface
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.filter_all), color = BeoskopSky) },
                        onClick = {
                            onUpdateFilter { it.copy(genreId = null) }
                            showGenreMenu = false
                        }
                    )
                    genres.forEach { g ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = g.nama,
                                    color = if (filter.genreId == g.id) BeoskopSky else BeoskopTextPrimary
                                )
                            },
                            onClick = {
                                onUpdateFilter { it.copy(genreId = g.id) }
                                showGenreMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Year filter chip
        item {
            Box {
                FilterChip(
                    selected = filter.year != null,
                    onClick = { showYearMenu = true },
                    label = { Text(filter.year?.toString() ?: stringResource(R.string.filter_year)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeoskopBlue,
                        selectedLabelColor = BeoskopTextPrimary,
                        containerColor = BeoskopSurfaceElevated,
                        labelColor = BeoskopTextSecondary
                    )
                )
                DropdownMenu(
                    expanded = showYearMenu,
                    onDismissRequest = { showYearMenu = false },
                    containerColor = BeoskopSurface
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.filter_all), color = BeoskopSky) },
                        onClick = {
                            onUpdateFilter { it.copy(year = null) }
                            showYearMenu = false
                        }
                    )
                    years.forEach { y ->
                        DropdownMenuItem(
                            text = { Text("$y", color = if (filter.year == y) BeoskopSky else BeoskopTextPrimary) },
                            onClick = {
                                onUpdateFilter { it.copy(year = y) }
                                showYearMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Country filter chip
        item {
            Box {
                FilterChip(
                    selected = filter.country != null,
                    onClick = { showCountryMenu = true },
                    label = { Text(filter.country ?: stringResource(R.string.filter_country)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeoskopBlue,
                        selectedLabelColor = BeoskopTextPrimary,
                        containerColor = BeoskopSurfaceElevated,
                        labelColor = BeoskopTextSecondary
                    )
                )
                DropdownMenu(
                    expanded = showCountryMenu,
                    onDismissRequest = { showCountryMenu = false },
                    containerColor = BeoskopSurface
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.filter_all), color = BeoskopSky) },
                        onClick = {
                            onUpdateFilter { it.copy(country = null) }
                            showCountryMenu = false
                        }
                    )
                    countries.forEach { c ->
                        DropdownMenuItem(
                            text = { Text(c, color = if (filter.country == c) BeoskopSky else BeoskopTextPrimary) },
                            onClick = {
                                onUpdateFilter { it.copy(country = c) }
                                showCountryMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BulkEditBar(
    selectedCount: Int,
    onApplyGenres: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopBlue.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = stringResource(R.string.bulk_selected_count, selectedCount),
            style = MaterialTheme.typography.titleSmall,
            color = BeoskopTextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
            }
            GradientActionButton(
                text = stringResource(R.string.bulk_apply_genres),
                icon = Icons.Rounded.LocalOffer,
                enabled = selectedCount > 0,
                onClick = onApplyGenres
            )
        }
    }
}

@Composable
private fun MenuNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    count: Int,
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
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = BeoskopTextPrimary,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(BeoskopSurfaceElevated)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = BeoskopSky
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = BeoskopTextSecondary
        )
    }
}

@Composable
private fun FeaturedHeroCarousel(
    items: List<VideoWithProgress>,
    onPlay: (Long) -> Unit,
    onDetail: (Long) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(pagerState.pageCount, isDragged) {
        if (pagerState.pageCount <= 1 || isDragged) return@LaunchedEffect
        while (true) {
            delay(6_000L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.settledPage + 1) % pagerState.pageCount
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(460.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val item = items[page]
            val video = item.video
            val hasProgress = (item.progress?.posisiMs ?: 0L) > 0L && item.progress?.selesai != true

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { onDetail(video.id) }
            ) {
                if (!item.displayArtworkPath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(item.displayArtworkPath!!),
                        contentDescription = video.judul,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(BeoskopBlue.copy(alpha = 0.35f), BeoskopSurface, BeoskopBlack)
                                )
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to BeoskopBlack.copy(alpha = 0.45f),
                                0.35f to Color.Transparent,
                                0.62f to BeoskopBlack.copy(alpha = 0.55f),
                                0.88f to BeoskopBlack.copy(alpha = 0.94f),
                                1.0f to BeoskopBlack
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 40.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(BeoskopBlue.copy(alpha = 0.25f))
                                .border(1.dp, BeoskopSky.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (hasProgress) R.string.home_hero_continue_badge else R.string.home_hero_featured_badge
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = BeoskopSky,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = Formatters.formatExtension(video.namaFile),
                                style = MaterialTheme.typography.labelSmall,
                                color = BeoskopTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = video.judul,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, lineHeight = 32.sp),
                        color = BeoskopTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val metaParts = buildList {
                        video.tahun?.let { add("$it") }
                        if (video.durasiMs > 0L) add(Formatters.formatDuration(video.durasiMs))
                        if (video.lebar > 0 && video.tinggi > 0) {
                            add(Formatters.formatResolution(video.lebar, video.tinggi).substringBefore(" "))
                        }
                        if (item.genres.isNotEmpty()) add(item.genres.take(2).joinToString(", ") { it.nama })
                    }
                    Text(
                        text = metaParts.joinToString("  •  "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BeoskopTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (hasProgress && item.progressFraction > 0f) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(item.progressFraction)
                                    .height(4.dp)
                                    .background(BeoskopPrimaryGradient)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientActionButton(
                            text = stringResource(if (hasProgress) R.string.action_continue else R.string.action_watch_now),
                            icon = Icons.Rounded.PlayArrow,
                            enabled = video.fileTersedia,
                            onClick = { onPlay(video.id) },
                            modifier = Modifier.weight(1.25f)
                        )
                        GlassActionButton(
                            text = stringResource(R.string.action_detail),
                            icon = Icons.Rounded.Info,
                            onClick = { onDetail(video.id) },
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }
            }
        }

        if (items.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                repeat(items.size) { index ->
                    val active = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(targetValue = if (active) 24.dp else 7.dp, label = "dot")
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(if (active) BeoskopBlue else Color.White.copy(alpha = 0.28f))
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterCarouselSection(
    title: String,
    items: List<VideoWithProgress>,
    onItemClick: (Long) -> Unit,
    onToggleFavorite: (Long, Boolean) -> Unit,
    onSeeAll: () -> Unit,
    isOnline: Boolean = true
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(17.dp)
                        .clip(CircleShape)
                        .background(BeoskopPrimaryGradient)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = BeoskopTextPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = stringResource(R.string.action_see_all),
                    style = MaterialTheme.typography.labelMedium,
                    color = BeoskopSky
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = BeoskopSky,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = items,
                key = { "${title}_${it.video.id}" }
            ) { item ->
                PosterCard(
                    item = item,
                    onClick = { onItemClick(item.video.id) },
                    onToggleFavorite = { onToggleFavorite(item.video.id, item.video.favorit) },
                    isOnline = isOnline,
                    modifier = Modifier.width(126.dp)
                )
            }
        }
    }
}

@Composable
private fun TypeEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(BeoskopSurface)
                .border(1.dp, BeoskopSurfaceBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = BeoskopSky, modifier = Modifier.size(34.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = BeoskopTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = BeoskopTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EmptyLibraryState(
    isDriveConnected: Boolean,
    onOpenDriveBrowser: () -> Unit,
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onScanDevice: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(BeoskopBlue.copy(alpha = 0.16f))
                .border(1.5.dp, BeoskopSky.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Movie,
                contentDescription = null,
                tint = BeoskopSky,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.headlineMedium,
            color = BeoskopTextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_empty_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = BeoskopTextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(26.dp))
        if (isDriveConnected) {
            GradientActionButton(
                text = stringResource(R.string.drive_open_beoskop_folder),
                icon = Icons.Rounded.Cloud,
                onClick = onOpenDriveBrowser,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        GradientActionButton(
            text = stringResource(R.string.home_scan_device),
            icon = Icons.Rounded.VideoLibrary,
            onClick = onScanDevice,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlassActionButton(
                text = stringResource(R.string.home_pick_folder),
                icon = Icons.Rounded.CreateNewFolder,
                onClick = onPickFolder,
                modifier = Modifier.weight(1f)
            )
            GlassActionButton(
                text = stringResource(R.string.home_pick_files),
                icon = Icons.Rounded.VideoFile,
                onClick = onPickFiles,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = BeoskopTextPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = BeoskopTextSecondary
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = BeoskopSky, modifier = Modifier.size(19.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = BeoskopTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AddActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopSurfaceElevated)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(BeoskopBlue.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = BeoskopSky)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = BeoskopTextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = BeoskopTextSecondary
            )
        }
    }
}
