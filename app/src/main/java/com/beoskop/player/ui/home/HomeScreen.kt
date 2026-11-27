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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.beoskop.player.data.db.VideoWithProgress
import com.beoskop.player.ui.components.BeoskopBottomNavBar
import com.beoskop.player.ui.components.BeoskopLogoLockup
import com.beoskop.player.ui.components.GlassActionButton
import com.beoskop.player.ui.components.GradientActionButton
import com.beoskop.player.ui.components.HomeSkeletonLoading
import com.beoskop.player.ui.components.MainTab
import com.beoskop.player.ui.components.PosterCard
import com.beoskop.player.ui.settings.SettingsContent
import com.beoskop.player.ui.settings.SettingsViewModel
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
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
    onPlayVideo: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settingsMessage by settingsViewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showAddSheet by remember { mutableStateOf(false) }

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
                        onOpenSearch = { selectedTab = MainTab.SEARCH },
                        onOpenAllVideos = { selectedTab = MainTab.LIBRARY },
                        onOpenAddSheet = { showAddSheet = true },
                        onPickFiles = {
                            videoPickerLauncher.launch(arrayOf("video/*", "application/octet-stream"))
                        },
                        onPickFolder = { folderPickerLauncher.launch(null) },
                        onScanDevice = { triggerMediaStoreScan() }
                    )
                }

                MainTab.LIBRARY -> {
                    LibraryTab(
                        uiState = uiState,
                        onOpenDetail = onOpenDetail,
                        onSelectSort = viewModel::setSortOption,
                        onSelectFilter = viewModel::setFilterOption,
                        onOpenAddSheet = { showAddSheet = true }
                    )
                }

                MainTab.SEARCH -> {
                    SearchTab(
                        uiState = uiState,
                        onQueryChange = viewModel::updateSearchQuery,
                        onOpenDetail = onOpenDetail,
                        onPlayVideo = onPlayVideo
                    )
                }

                MainTab.MORE -> {
                    MoreTab(
                        uiState = uiState,
                        settingsViewModel = settingsViewModel,
                        onPickFiles = {
                            videoPickerLauncher.launch(arrayOf("video/*", "application/octet-stream"))
                        },
                        onPickFolder = { folderPickerLauncher.launch(null) },
                        onScanDevice = { triggerMediaStoreScan() },
                        onRescanAll = { viewModel.rescanLibrary(silent = false) }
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
                    text = "Tambah ke BEOSKOP",
                    style = MaterialTheme.typography.titleLarge,
                    color = BeoskopTextPrimary
                )
                Text(
                    text = "File asli tetap di penyimpanan HP dan tidak disalin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                AddActionRow(
                    icon = Icons.Rounded.VideoFile,
                    title = "Pilih Video (Satu atau Banyak)",
                    subtitle = "MP4, MKV, WebM, AVI, MOV, dan lainnya",
                    onClick = {
                        showAddSheet = false
                        videoPickerLauncher.launch(arrayOf("video/*", "application/octet-stream"))
                    }
                )
                AddActionRow(
                    icon = Icons.Rounded.CreateNewFolder,
                    title = "Tambah Folder Otomatis",
                    subtitle = "Dipindai ulang saat dibuka • deteksi subtitle .srt/.vtt",
                    onClick = {
                        showAddSheet = false
                        folderPickerLauncher.launch(null)
                    }
                )
                AddActionRow(
                    icon = Icons.Rounded.VideoLibrary,
                    title = "Pindai Video di HP (MediaStore)",
                    subtitle = "Temukan video di Download, Movies, dan penyimpanan lokal",
                    onClick = {
                        showAddSheet = false
                        triggerMediaStoreScan()
                    }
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
    onOpenSearch: () -> Unit,
    onOpenAllVideos: () -> Unit,
    onOpenAddSheet: () -> Unit,
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onScanDevice: () -> Unit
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
                    onPickFiles = onPickFiles,
                    onPickFolder = onPickFolder,
                    onScanDevice = onScanDevice
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Full-bleed swipeable Hero Carousel (featured-hero)
                if (uiState.featuredVideos.isNotEmpty()) {
                    item(key = "hero_carousel") {
                        FeaturedHeroCarousel(
                            items = uiState.featuredVideos,
                            onPlay = onPlayVideo,
                            onDetail = onOpenDetail
                        )
                    }
                }

                // 2. Baris "Lanjut Menonton"
                if (uiState.continueWatching.isNotEmpty()) {
                    item(key = "sec_continue") {
                        PosterCarouselSection(
                            title = "Lanjut Menonton",
                            items = uiState.continueWatching,
                            onItemClick = onOpenDetail,
                            onSeeAll = onOpenAllVideos
                        )
                    }
                }

                // 3. Baris "Baru Ditambahkan"
                if (uiState.recentlyAdded.isNotEmpty()) {
                    item(key = "sec_recent") {
                        PosterCarouselSection(
                            title = "Baru Ditambahkan",
                            items = uiState.recentlyAdded,
                            onItemClick = onOpenDetail,
                            onSeeAll = onOpenAllVideos
                        )
                    }
                }

                // 4. Baris "Kualitas HD & 4K"
                if (uiState.highDefVideos.isNotEmpty()) {
                    item(key = "sec_hd") {
                        PosterCarouselSection(
                            title = "Kualitas HD & 4K",
                            items = uiState.highDefVideos,
                            onItemClick = onOpenDetail,
                            onSeeAll = onOpenAllVideos
                        )
                    }
                }

                // 5. Semua Video Preview Row + Footer
                item(key = "sec_all_preview") {
                    PosterCarouselSection(
                        title = "Semua Video (${uiState.allVideos.size})",
                        items = uiState.allVideos.take(15),
                        onItemClick = onOpenDetail,
                        onSeeAll = onOpenAllVideos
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
                            text = "BEOSKOP memutar video lokal dari penyimpanan HP kamu. 100% offline, tanpa internet, tanpa akun, dan tanpa iklan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BeoskopTextMuted,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }

        // Floating Translucent Top Header (site-header fixed)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    if (isScrolled) {
                        Brush.verticalGradient(listOf(headerBg, headerBg))
                    } else {
                        Brush.verticalGradient(
                            listOf(BeoskopBlack.copy(alpha = 0.78f), Color.Transparent)
                        )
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
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (uiState.isScanning) {
                            CircularProgressIndicator(
                                color = BeoskopSky,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Cari video",
                                tint = BeoskopTextPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        IconButton(
                            onClick = onOpenAddSheet,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(BeoskopPrimaryGradient)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Tambah video atau folder",
                                tint = BeoskopTextPrimary,
                                modifier = Modifier.size(22.dp)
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
private fun FeaturedHeroCarousel(
    items: List<VideoWithProgress>,
    onPlay: (Long) -> Unit,
    onDetail: (Long) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { items.size })

    // Gentle auto-advance every 6 seconds when multiple items exist
    LaunchedEffect(pagerState.pageCount, pagerState.currentPage) {
        if (pagerState.pageCount > 1) {
            delay(6_000L)
            val next = (pagerState.currentPage + 1) % pagerState.pageCount
            pagerState.animateScrollToPage(next)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(470.dp)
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

                // Cinematic multi-stop vignette fading seamlessly into #000000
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

                // Hero content overlay (hero-copy)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 42.dp)
                ) {
                    // Type badge (hero-type)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(BeoskopBlue.copy(alpha = 0.25f))
                                .border(1.dp, BeoskopSky.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (hasProgress) "LANJUT MENONTON" else "PILIHAN LOKAL",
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

                    // Hero Title
                    Text(
                        text = video.judul,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 27.sp, lineHeight = 33.sp),
                        color = BeoskopTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Hero Meta row
                    val metaParts = buildList {
                        if (video.durasiMs > 0L) add(Formatters.formatDuration(video.durasiMs))
                        if (video.lebar > 0 && video.tinggi > 0) {
                            add(Formatters.formatResolution(video.lebar, video.tinggi).substringBefore(" "))
                        }
                        if (video.ukuranByte > 0L) add(Formatters.formatFileSize(video.ukuranByte))
                    }
                    Text(
                        text = metaParts.joinToString("  •  "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BeoskopTextSecondary
                    )

                    // Optional progress bar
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

                    // Hero Actions: Gradient CTA + Frosted Glass Detail button
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradientActionButton(
                            text = if (hasProgress) "Lanjutkan" else "Tonton Sekarang",
                            icon = Icons.Rounded.PlayArrow,
                            enabled = video.fileTersedia,
                            onClick = { onPlay(video.id) },
                            modifier = Modifier.weight(1.25f)
                        )
                        GlassActionButton(
                            text = "Detail",
                            icon = Icons.Rounded.Info,
                            onClick = { onDetail(video.id) },
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }
            }
        }

        // Hero Pagination Dots (hero-pagination)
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
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 24.dp else 7.dp,
                        label = "heroDot"
                    )
                    Box(
                        modifier = Modifier
                            .width(dotWidth)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) BeoskopBlue else Color.White.copy(alpha = 0.28f)
                            )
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
    onSeeAll: () -> Unit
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
                    text = "Semua",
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
                    modifier = Modifier.width(126.dp)
                )
            }
        }
    }
}

@Composable
private fun LibraryTab(
    uiState: HomeUiState,
    onOpenDetail: (Long) -> Unit,
    onSelectSort: (VideoSortOption) -> Unit,
    onSelectFilter: (VideoFilterOption) -> Unit,
    onOpenAddSheet: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Semua Video",
                    style = MaterialTheme.typography.headlineSmall,
                    color = BeoskopTextPrimary
                )
                Text(
                    text = "${uiState.filteredLibraryVideos.size} dari ${uiState.allVideos.size} video lokal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopTextSecondary
                )
            }

            IconButton(
                onClick = onOpenAddSheet,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BeoskopPrimaryGradient)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Tambah video",
                    tint = BeoskopTextPrimary
                )
            }
        }

        // Filter Chips Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(VideoFilterOption.entries) { filter ->
                FilterChip(
                    selected = uiState.filterOption == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeoskopBlue,
                        selectedLabelColor = BeoskopTextPrimary,
                        containerColor = BeoskopSurfaceElevated,
                        labelColor = BeoskopTextSecondary
                    )
                )
            }
        }

        // Sort Chips Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(VideoSortOption.entries) { sort ->
                val selected = uiState.sortOption == sort
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) BeoskopSky.copy(alpha = 0.16f) else Color.Transparent)
                        .border(
                            1.dp,
                            if (selected) BeoskopSky else BeoskopSurfaceBorder,
                            RoundedCornerShape(20.dp)
                        )
                        .clickable { onSelectSort(sort) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = sort.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) BeoskopSky else BeoskopTextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (uiState.filteredLibraryVideos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Belum ada video untuk filter ini.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = BeoskopTextSecondary
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.filteredLibraryVideos,
                    key = { "lib_${it.video.id}" }
                ) { item ->
                    PosterCard(
                        item = item,
                        onClick = { onOpenDetail(item.video.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchTab(
    uiState: HomeUiState,
    onQueryChange: (String) -> Unit,
    onOpenDetail: (Long) -> Unit,
    onPlayVideo: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .statusBarsPadding()
    ) {
        Text(
            text = "Cari Video Lokal",
            style = MaterialTheme.typography.headlineSmall,
            color = BeoskopTextPrimary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onQueryChange,
            placeholder = {
                Text("Cari judul, nama file, MKV, MP4, 4K...", color = BeoskopTextMuted)
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = BeoskopSky)
            },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Hapus", tint = BeoskopTextSecondary)
                    }
                }
            },
            singleLine = true,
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
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        // Quick filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("MP4", "MKV", "1080p", "4K", "Lanjut")) { tag ->
                val active = uiState.searchQuery.equals(tag, ignoreCase = true)
                FilterChip(
                    selected = active,
                    onClick = { onQueryChange(if (active) "" else tag) },
                    label = { Text(tag) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BeoskopBlue,
                        selectedLabelColor = BeoskopTextPrimary,
                        containerColor = BeoskopSurfaceElevated,
                        labelColor = BeoskopTextSecondary
                    )
                )
            }
        }

        if (uiState.searchResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (uiState.searchQuery.isBlank()) {
                        "Belum ada video di library."
                    } else {
                        "Tidak ditemukan video untuk \"${uiState.searchQuery}\""
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = BeoskopTextSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = uiState.searchResults,
                    key = { "search_${it.video.id}" }
                ) { item ->
                    SearchResultRow(
                        item = item,
                        onOpenDetail = { onOpenDetail(item.video.id) },
                        onPlay = { onPlayVideo(item.video.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    item: VideoWithProgress,
    onOpenDetail: () -> Unit,
    onPlay: () -> Unit
) {
    val video = item.video
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenDetail)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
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
            val meta = buildList {
                add(Formatters.formatExtension(video.namaFile))
                if (video.durasiMs > 0L) add(Formatters.formatDuration(video.durasiMs))
                if (video.ukuranByte > 0L) add(Formatters.formatFileSize(video.ukuranByte))
            }.joinToString(" • ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodyMedium,
                color = BeoskopTextSecondary
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(
            onClick = onPlay,
            enabled = video.fileTersedia,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(BeoskopBlue.copy(alpha = if (video.fileTersedia) 0.22f else 0.08f))
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Putar",
                tint = if (video.fileTersedia) BeoskopSky else BeoskopTextMuted
            )
        }
    }
}

@Composable
private fun MoreTab(
    uiState: HomeUiState,
    settingsViewModel: SettingsViewModel,
    onPickFiles: () -> Unit,
    onPickFolder: () -> Unit,
    onScanDevice: () -> Unit,
    onRescanAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand & Library Stats Card (inspired by account-menu + mobile-nav-grid)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(BeoskopBlue.copy(alpha = 0.2f), BeoskopSurface)
                    )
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
                    Text(
                        text = "100% OFFLINE",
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
                StatPill("Total Video", "${uiState.allVideos.size}")
                StatPill("Total Ukuran", Formatters.formatFileSize(uiState.totalSizeBytes))
                StatPill("Total Durasi", Formatters.formatDuration(uiState.totalDurationMs))
            }
        }

        // 2x2 Quick Action Tiles (mobile-nav-grid)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.VideoFile,
                    label = "Tambah Video",
                    onClick = onPickFiles,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.CreateNewFolder,
                    label = "Tambah Folder",
                    onClick = onPickFolder,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.VideoLibrary,
                    label = "Pindai HP",
                    onClick = onScanDevice,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Refresh,
                    label = "Pindai Ulang",
                    onClick = onRescanAll,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Full Settings embedded seamlessly
        SettingsContent(viewModel = settingsViewModel)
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
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = BeoskopSky,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = BeoskopTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyLibraryState(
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
            text = "Bioskop Pribadimu Siap",
            style = MaterialTheme.typography.headlineMedium,
            color = BeoskopTextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Pindai video di HP atau pilih folder film MP4/MKV kamu untuk tampilan katalog sinematik 100% offline.",
            style = MaterialTheme.typography.bodyLarge,
            color = BeoskopTextSecondary
        )

        Spacer(modifier = Modifier.height(26.dp))

        GradientActionButton(
            text = "Pindai Video di HP",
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
                text = "Pilih Folder",
                icon = Icons.Rounded.CreateNewFolder,
                onClick = onPickFolder,
                modifier = Modifier.weight(1f)
            )
            GlassActionButton(
                text = "Pilih File",
                icon = Icons.Rounded.VideoFile,
                onClick = onPickFiles,
                modifier = Modifier.weight(1f)
            )
        }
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
