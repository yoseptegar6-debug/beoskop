package com.beoskop.player.ui.drive

import android.app.PendingIntent
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.beoskop.player.R
import com.beoskop.player.data.drive.DriveApiError
import com.beoskop.player.data.drive.DriveAuthManager
import com.beoskop.player.data.drive.DriveAuthOutcome
import com.beoskop.player.data.drive.DriveFolderLookupResult
import com.beoskop.player.data.drive.DriveItem
import com.beoskop.player.data.drive.DriveListResult
import com.beoskop.player.data.repository.VideoRepository
import com.beoskop.player.ui.components.GradientActionButton
import com.beoskop.player.ui.theme.BeoskopBlack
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

data class FolderBreadcrumb(val id: String, val name: String)

data class DriveBrowserUiState(
    val breadcrumbs: List<FolderBreadcrumb> = emptyList(),
    val items: List<DriveItem> = emptyList(),
    val selectedItems: Map<String, DriveItem> = emptyMap(),
    val isLoading: Boolean = true,
    val isImporting: Boolean = false,
    val folderNotFound: Boolean = false,
    val error: DriveApiError? = null
)

@HiltViewModel
class DriveBrowserViewModel @Inject constructor(
    private val repository: VideoRepository,
    private val driveAuthManager: DriveAuthManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(DriveBrowserUiState())
    val uiState: StateFlow<DriveBrowserUiState> = _uiState.asStateFlow()

    private val _pendingConsent = MutableStateFlow<PendingIntent?>(null)
    val pendingConsent: StateFlow<PendingIntent?> = _pendingConsent.asStateFlow()

    private var hasAttemptedAutoReauth = false

    init {
        openBeoskopRoot()
    }

    fun openBeoskopRoot() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, folderNotFound = false, error = null) }
            when (val lookup = repository.findBeoskopDriveFolder()) {
                is DriveFolderLookupResult.Found -> {
                    val rootCrumb = FolderBreadcrumb(lookup.folder.id, lookup.folder.name)
                    _uiState.update { it.copy(breadcrumbs = listOf(rootCrumb), folderNotFound = false) }
                    loadFolder(lookup.folder.id)
                }
                DriveFolderLookupResult.NotFound -> {
                    _uiState.update {
                        it.copy(
                            breadcrumbs = emptyList(),
                            items = emptyList(),
                            isLoading = false,
                            folderNotFound = true,
                            error = null
                        )
                    }
                }
                is DriveFolderLookupResult.Error -> {
                    if (lookup.error is DriveApiError.Unauthorized && !hasAttemptedAutoReauth) {
                        hasAttemptedAutoReauth = true
                        requestReauth()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                folderNotFound = false,
                                error = lookup.error
                            )
                        }
                    }
                }
            }
        }
    }

    fun requestReauth() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val outcome = driveAuthManager.requestAuthorization(useSavedAccount = true)) {
                is DriveAuthOutcome.Authorized -> {
                    outcome.email?.let { repository.setDriveConnectedEmail(it) }
                    retryAfterAuth()
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingConsent.value = outcome.pendingIntent
                }
                is DriveAuthOutcome.Failed -> {
                    _uiState.update { it.copy(isLoading = false, error = DriveApiError.Unauthorized) }
                }
            }
        }
    }

    fun consumePendingConsent() {
        _pendingConsent.value = null
    }

    fun handleConsentResult(data: Intent?) {
        viewModelScope.launch {
            when (val outcome = driveAuthManager.handleConsentResult(data)) {
                is DriveAuthOutcome.Authorized -> {
                    outcome.email?.let { repository.setDriveConnectedEmail(it) }
                    retryAfterAuth()
                }
                else -> {
                    _uiState.update { it.copy(isLoading = false, error = DriveApiError.Unauthorized) }
                }
            }
        }
    }

    private fun retryAfterAuth() {
        val currentFolderId = _uiState.value.breadcrumbs.lastOrNull()?.id
        if (currentFolderId == null) {
            openBeoskopRoot()
        } else {
            loadFolder(currentFolderId)
        }
    }

    fun retry() {
        val currentFolderId = _uiState.value.breadcrumbs.lastOrNull()?.id
        if (currentFolderId == null) {
            openBeoskopRoot()
        } else {
            loadFolder(currentFolderId)
        }
    }

    private fun loadFolder(folderId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = repository.listDriveFolder(folderId)) {
                is DriveListResult.Success -> {
                    _uiState.update { it.copy(items = res.items, isLoading = false, error = null) }
                }
                is DriveListResult.Error -> {
                    if (res.error is DriveApiError.Unauthorized && !hasAttemptedAutoReauth) {
                        hasAttemptedAutoReauth = true
                        requestReauth()
                    } else {
                        _uiState.update { it.copy(isLoading = false, error = res.error) }
                    }
                }
            }
        }
    }

    fun openFolder(folder: DriveItem) {
        _uiState.update { state ->
            state.copy(breadcrumbs = state.breadcrumbs + FolderBreadcrumb(folder.id, folder.name))
        }
        loadFolder(folder.id)
    }

    fun navigateUp(onExit: () -> Unit) {
        val currentCrumbs = _uiState.value.breadcrumbs
        // Locked inside BEOSKOP folder: never navigate above BEOSKOP root into My Drive
        if (currentCrumbs.size <= 1) {
            onExit()
            return
        }
        val popped = currentCrumbs.dropLast(1)
        _uiState.update { it.copy(breadcrumbs = popped) }
        loadFolder(popped.last().id)
    }

    fun toggleSelect(item: DriveItem) {
        _uiState.update { state ->
            val updated = state.selectedItems.toMutableMap()
            if (updated.containsKey(item.id)) updated.remove(item.id) else updated[item.id] = item
            state.copy(selectedItems = updated)
        }
    }

    fun toggleSelectAllVideosInCurrentFolder() {
        _uiState.update { state ->
            val videosInFolder = state.items.filter { !it.isFolder }
            if (videosInFolder.isEmpty()) return@update state
            val allSelected = videosInFolder.all { state.selectedItems.containsKey(it.id) }
            val updated = state.selectedItems.toMutableMap()
            if (allSelected) {
                videosInFolder.forEach { updated.remove(it.id) }
            } else {
                videosInFolder.forEach { updated[it.id] = it }
            }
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
    val pendingConsent by viewModel.pendingConsent.collectAsStateWithLifecycle()

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.handleConsentResult(result.data)
    }

    LaunchedEffect(pendingConsent) {
        val pi = pendingConsent ?: return@LaunchedEffect
        viewModel.consumePendingConsent()
        consentLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
    }

    BackHandler(enabled = state.breadcrumbs.size > 1) {
        viewModel.navigateUp(onExit = onBack)
    }
    val currentTitle = state.breadcrumbs.lastOrNull()?.name ?: stringResource(R.string.drive_beoskop_folder_title)
    val breadcrumbPath = if (state.breadcrumbs.size > 1) {
        state.breadcrumbs.joinToString(" / ") { it.name }
    } else {
        null
    }
    val videosInFolder = state.items.filter { !it.isFolder }
    val allFolderVideosSelected = videosInFolder.isNotEmpty() &&
        videosInFolder.all { state.selectedItems.containsKey(it.id) }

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
            if (!state.isLoading && videosInFolder.isNotEmpty()) {
                TextButton(onClick = viewModel::toggleSelectAllVideosInCurrentFolder) {
                    Text(
                        text = stringResource(
                            if (allFolderVideosSelected) R.string.drive_clear_selection else R.string.drive_select_all
                        ),
                        color = BeoskopSky,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading -> {
                    CircularProgressIndicator(
                        color = BeoskopSky,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                state.folderNotFound -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOff,
                            contentDescription = null,
                            tint = BeoskopSky,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.drive_beoskop_not_found_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = BeoskopTextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.drive_beoskop_not_found_msg),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BeoskopTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(onClick = viewModel::retry) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                }

                state.error != null -> {
                    val isUnauthorized = state.error is DriveApiError.Unauthorized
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
                        Text(
                            text = errText,
                            color = BeoskopDanger,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (isUnauthorized) {
                            GradientActionButton(
                                text = stringResource(R.string.drive_reconnect),
                                icon = Icons.Rounded.Cloud,
                                onClick = viewModel::requestReauth
                            )
                        } else {
                            OutlinedButton(onClick = viewModel::retry) {
                                Text(stringResource(R.string.action_retry))
                            }
                        }
                    }
                }

                state.items.isEmpty() -> {
                    Text(
                        text = stringResource(R.string.drive_browser_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = BeoskopTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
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
                                Icon(
                                    imageVector = if (item.isFolder) Icons.Rounded.Folder else Icons.Rounded.VideoFile,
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
