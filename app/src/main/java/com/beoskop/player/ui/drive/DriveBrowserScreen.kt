package com.beoskop.player.ui.drive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.beoskop.player.R
import com.beoskop.player.data.drive.DriveApiError
import com.beoskop.player.data.drive.DriveItem
import com.beoskop.player.data.drive.DriveListResult
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.ui.components.GradientActionButton
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
import com.beoskop.player.ui.theme.BeoskopDanger
import com.beoskop.player.ui.theme.BeoskopSky
import com.beoskop.player.ui.theme.BeoskopSurface
import com.beoskop.player.ui.theme.BeoskopSurfaceBorder
import com.beoskop.player.ui.theme.BeoskopTextPrimary
import com.beoskop.player.ui.theme.BeoskopTextSecondary
import com.beoskop.player.util.Formatters
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DriveRootTab {
    MY_DRIVE,
    SHARED_WITH_ME
}

data class FolderBreadcrumb(val id: String, val name: String)

data class DriveBrowserUiState(
    val activeTab: DriveRootTab = DriveRootTab.MY_DRIVE,
    val breadcrumbs: List<FolderBreadcrumb> = emptyList(),
    val items: List<DriveItem> = emptyList(),
    val selectedItems: Map<String, DriveItem> = emptyMap(),
    val isLoading: Boolean = true,
    val isImporting: Boolean = false,
    val error: DriveApiError? = null
)

@HiltViewModel
class DriveBrowserViewModel @Inject constructor(
    private val repository: VideoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriveBrowserUiState())
    val uiState: StateFlow<DriveBrowserUiState> = _uiState.asStateFlow()

    init {
        loadCurrentLocation()
    }

    fun selectTab(tab: DriveRootTab) {
        if (_uiState.value.activeTab == tab && _uiState.value.breadcrumbs.isEmpty()) return
        _uiState.update { it.copy(activeTab = tab, breadcrumbs = emptyList()) }
        loadCurrentLocation()
    }

    fun loadCurrentLocation() {
        val snapshot = _uiState.value
        val currentFolderId = snapshot.breadcrumbs.lastOrNull()?.id
        val tab = snapshot.activeTab
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val res = when {
                currentFolderId != null -> repository.listDriveFolder(currentFolderId)
                tab == DriveRootTab.SHARED_WITH_ME -> repository.listDriveSharedWithMe()
                else -> repository.listDriveFolder("root")
            }
            when (res) {
                is DriveListResult.Success -> {
                    _uiState.update { it.copy(items = res.items, isLoading = false, error = null) }
                }
                is DriveListResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, error = res.error) }
                }
            }
        }
    }

    fun openFolder(folder: DriveItem) {
        _uiState.update { state ->
            state.copy(breadcrumbs = state.breadcrumbs + FolderBreadcrumb(folder.id, folder.name))
        }
        loadCurrentLocation()
    }

    fun navigateUp(onExit: () -> Unit) {
        val currentCrumbs = _uiState.value.breadcrumbs
        if (currentCrumbs.isEmpty()) {
            onExit()
            return
        }
        val popped = currentCrumbs.dropLast(1)
        _uiState.update { it.copy(breadcrumbs = popped) }
        loadCurrentLocation()
    }

    fun toggleSelect(item: DriveItem) {
        _uiState.update { state ->
            val updated = state.selectedItems.toMutableMap()
            if (updated.containsKey(item.id)) updated.remove(item.id) else updated[item.id] = item
            state.copy(selectedItems = updated)
        }
    }

    fun importSelected(onDone: () -> Unit) {
        val selected = _uiState.value.selectedItems.values.toList()
        if (selected.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true) }
            try {
                repository.importDriveVideos(selected)
                onDone()
            } finally {
                _uiState.update { it.copy(isImporting = false) }
            }
        }
    }
}

@Composable
fun DriveBrowserScreen(
    onBack: () -> Unit,
    viewModel: DriveBrowserViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    BackHandler(enabled = state.breadcrumbs.isNotEmpty()) {
        viewModel.navigateUp(onExit = onBack)
    }
    val rootLabel = if (state.activeTab == DriveRootTab.SHARED_WITH_ME) {
        stringResource(R.string.drive_tab_shared)
    } else {
        stringResource(R.string.drive_tab_my_drive)
    }
    val currentTitle = state.breadcrumbs.lastOrNull()?.name ?: stringResource(R.string.drive_browser_title)
    val breadcrumbPath = if (state.breadcrumbs.isNotEmpty()) {
        (listOf(rootLabel) + state.breadcrumbs.map { it.name }).joinToString(" / ")
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BeoskopBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            IconButton(
                onClick = { viewModel.navigateUp(onExit = onBack) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = BeoskopTextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = BeoskopTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (breadcrumbPath != null) {
                    Text(
                        text = breadcrumbPath,
                        style = MaterialTheme.typography.labelSmall,
                        color = BeoskopTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // My Drive / Shared with me tabs
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            DriveTabChip(
                label = stringResource(R.string.drive_tab_my_drive),
                icon = Icons.Rounded.Cloud,
                selected = state.activeTab == DriveRootTab.MY_DRIVE,
                onClick = { viewModel.selectTab(DriveRootTab.MY_DRIVE) },
                modifier = Modifier.weight(1f)
            )
            DriveTabChip(
                label = stringResource(R.string.drive_tab_shared),
                icon = Icons.Rounded.FolderShared,
                selected = state.activeTab == DriveRootTab.SHARED_WITH_ME,
                onClick = { viewModel.selectTab(DriveRootTab.SHARED_WITH_ME) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(
                        color = BeoskopSky,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                state.error != null -> {
                    val errText = when (state.error) {
                        is DriveApiError.Unauthorized -> stringResource(R.string.drive_error_reauth)
                        is DriveApiError.RestrictedByOwner -> stringResource(R.string.drive_error_restricted)
                        is DriveApiError.QuotaExceeded -> stringResource(R.string.drive_error_quota)
                        is DriveApiError.FileNotFound -> stringResource(R.string.drive_error_not_found)
                        else -> stringResource(R.string.drive_error_disconnected)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    ) {
                        Text(errText, color = BeoskopDanger, style = MaterialTheme.typography.bodyLarge)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = { viewModel.loadCurrentLocation() }) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }

                state.items.isEmpty() -> {
                    val emptyText = if (state.activeTab == DriveRootTab.SHARED_WITH_ME && state.breadcrumbs.isEmpty()) {
                        stringResource(R.string.drive_browser_shared_empty)
                    } else {
                        stringResource(R.string.drive_browser_empty)
                    }
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = BeoskopTextSecondary,
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp)
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            val isSelected = state.selectedItems.containsKey(item.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BeoskopSurface)
                                    .border(
                                        1.dp,
                                        if (isSelected) BeoskopSky else BeoskopSurfaceBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        if (item.isFolder) viewModel.openFolder(item)
                                        else viewModel.toggleSelect(item)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                val itemIcon = when {
                                    item.isFolder && state.activeTab == DriveRootTab.SHARED_WITH_ME && state.breadcrumbs.isEmpty() ->
                                        Icons.Rounded.FolderShared
                                    item.isFolder -> Icons.Rounded.Folder
                                    else -> Icons.Rounded.VideoFile
                                }
                                Icon(
                                    imageVector = itemIcon,
                                    contentDescription = null,
                                    tint = BeoskopSky,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = BeoskopTextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!item.isFolder) {
                                        val meta = buildList {
                                            if (item.sizeBytes > 0L) add(Formatters.formatFileSize(item.sizeBytes))
                                            if (item.durationMs > 0L) add(Formatters.formatDuration(item.durationMs))
                                        }.joinToString(" • ")
                                        if (meta.isNotEmpty()) {
                                            Text(meta, style = MaterialTheme.typography.labelSmall, color = BeoskopTextSecondary)
                                        }
                                    }
                                }
                                if (!item.isFolder && !item.canDownload) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = stringResource(R.string.drive_status_restricted),
                                        tint = BeoskopDanger,
                                        modifier = Modifier.padding(end = 4.dp).size(18.dp)
                                    )
                                }
                                if (!item.isFolder) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { viewModel.toggleSelect(item) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.selectedItems.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BeoskopSurface)
                    .padding(16.dp)
            ) {
                GradientActionButton(
                    text = stringResource(R.string.drive_add_selected, state.selectedItems.size),
                    icon = Icons.Rounded.Add,
                    enabled = !state.isImporting,
                    onClick = { viewModel.importSelected(onDone = onBack) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun DriveTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BeoskopBlue.copy(alpha = 0.22f) else BeoskopSurface)
            .border(
                width = 1.dp,
                color = if (selected) BeoskopSky else BeoskopSurfaceBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) BeoskopSky else BeoskopTextSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) BeoskopTextPrimary else BeoskopTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
