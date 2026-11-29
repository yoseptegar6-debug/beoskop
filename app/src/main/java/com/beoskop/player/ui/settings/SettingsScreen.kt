package com.beoskop.player.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.beoskop.player.R
import com.beoskop.player.data.model.SubtitleStyle
import com.beoskop.player.ui.components.GradientActionButton
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
import com.beoskop.player.ui.theme.BeoskopDanger
import com.beoskop.player.ui.theme.BeoskopSky
import com.beoskop.player.ui.theme.BeoskopSurface
import com.beoskop.player.ui.theme.BeoskopSurfaceBorder
import com.beoskop.player.ui.theme.BeoskopSurfaceElevated
import com.beoskop.player.ui.theme.BeoskopTextMuted
import com.beoskop.player.ui.theme.BeoskopTextPrimary
import com.beoskop.player.ui.theme.BeoskopTextSecondary
import com.beoskop.player.util.AppLanguage
import com.beoskop.player.util.Formatters

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDriveBrowser: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(message!!)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        containerColor = BeoskopBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BeoskopBlack)
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = BeoskopTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.more_settings),
                    style = MaterialTheme.typography.headlineSmall,
                    color = BeoskopTextPrimary
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                SettingsContent(
                    viewModel = viewModel,
                    onOpenDriveBrowser = onOpenDriveBrowser
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    viewModel: SettingsViewModel,
    onOpenDriveBrowser: (() -> Unit)? = null
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()
    val savedTmdbKey by viewModel.tmdbApiKey.collectAsStateWithLifecycle()
    val bulkProgress by viewModel.bulkTmdbProgress.collectAsStateWithLifecycle()
    val totalVideoCount by viewModel.totalVideoCount.collectAsStateWithLifecycle()
    val pendingConsent by viewModel.pendingDriveConsent.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? Activity

    var tmdbInput by remember(savedTmdbKey) { mutableStateOf(savedTmdbKey) }
    var showTmdbKey by remember { mutableStateOf(false) }
    var showBulkConfirm by remember { mutableStateOf(false) }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.handleDriveConsentResult(result.data)
    }

    LaunchedEffect(pendingConsent) {
        val pi = pendingConsent ?: return@LaunchedEffect
        viewModel.consumePendingConsent()
        driveConsentLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
    }

    val folderPicker = rememberLauncherForActivityResult(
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
        if (granted) viewModel.rescanNow()
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Google Drive (F20, F23)
        SettingsCard(title = stringResource(R.string.drive_section_title)) {
            if (!settings.isDriveConnected) {
                Text(
                    text = stringResource(R.string.drive_not_connected),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                GradientActionButton(
                    text = stringResource(R.string.drive_connect),
                    icon = Icons.Rounded.Cloud,
                    onClick = viewModel::connectGoogleDrive,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = stringResource(R.string.drive_connected_as, settings.driveAccountEmail.orEmpty()),
                    style = MaterialTheme.typography.titleSmall,
                    color = BeoskopSky
                )
                if (onOpenDriveBrowser != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    GradientActionButton(
                        text = stringResource(R.string.drive_open_beoskop_folder),
                        icon = Icons.Rounded.Folder,
                        onClick = onOpenDriveBrowser,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.drive_wifi_only_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = BeoskopTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.drive_wifi_only_sub),
                            style = MaterialTheme.typography.bodyMedium,
                            color = BeoskopTextSecondary
                        )
                    }
                    Switch(
                        checked = settings.downloadWifiOnly,
                        onCheckedChange = viewModel::setDownloadWifiOnly,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BeoskopTextPrimary,
                            checkedTrackColor = BeoskopBlue
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.drive_legal_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = BeoskopTextMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = viewModel::disconnectGoogleDrive,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BeoskopDanger),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.drive_disconnect))
                }
            }
        }

        // 2. TMDB Metadata (F26, F27)
        SettingsCard(title = stringResource(R.string.tmdb_section_title)) {
            OutlinedTextField(
                value = tmdbInput,
                onValueChange = { tmdbInput = it },
                label = { Text(stringResource(R.string.tmdb_api_key_label)) },
                placeholder = { Text(stringResource(R.string.tmdb_api_key_hint)) },
                visualTransformation = if (showTmdbKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showTmdbKey = !showTmdbKey }) {
                        Icon(
                            imageVector = if (showTmdbKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null
                        )
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { viewModel.saveTmdbApiKey(tmdbInput) },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text(stringResource(R.string.action_save), color = BeoskopSky)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(stringResource(R.string.tmdb_language_label), style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BeoskopChoiceChip(
                    label = stringResource(R.string.language_id),
                    selected = settings.tmdbLanguage == "id-ID",
                    onClick = { viewModel.setTmdbLanguage("id-ID") }
                )
                BeoskopChoiceChip(
                    label = stringResource(R.string.language_en),
                    selected = settings.tmdbLanguage == "en-US",
                    onClick = { viewModel.setTmdbLanguage("en-US") }
                )
            }

            if (savedTmdbKey.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                if (bulkProgress.running) {
                    Text(
                        text = stringResource(R.string.tmdb_bulk_progress, bulkProgress.current, bulkProgress.total),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BeoskopSky
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = {
                            if (bulkProgress.total > 0) bulkProgress.current.toFloat() / bulkProgress.total.toFloat() else 0f
                        },
                        color = BeoskopBlue,
                        trackColor = BeoskopSurfaceBorder,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    GradientActionButton(
                        text = stringResource(R.string.tmdb_bulk_autofill),
                        icon = Icons.Rounded.AutoAwesome,
                        enabled = totalVideoCount > 0,
                        onClick = { showBulkConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3. Folders & Scanning
        SettingsCard(title = stringResource(R.string.settings_folders_title)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_autoscan_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = BeoskopTextPrimary
                    )
                    Text(
                        text = stringResource(R.string.settings_autoscan_sub),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BeoskopTextSecondary
                    )
                }
                Switch(
                    checked = settings.autoScanMediaStore,
                    onCheckedChange = { enabled ->
                        viewModel.setAutoScanMediaStore(enabled)
                        if (enabled && !viewModel.hasMediaPermission()) {
                            permissionLauncher.launch(mediaPermission)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = BeoskopTextPrimary,
                        checkedTrackColor = BeoskopBlue
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (settings.scannedFolderUris.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_no_folders),
                    style = MaterialTheme.typography.bodyMedium,
                    color = BeoskopTextSecondary
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    settings.scannedFolderUris.sorted().forEach { uriStr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BeoskopSurfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Folder, contentDescription = null, tint = BeoskopSky)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = Formatters.readableFolderName(uriStr),
                                style = MaterialTheme.typography.bodyMedium,
                                color = BeoskopTextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.removeFolder(uriStr) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = BeoskopDanger
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GradientActionButton(
                    text = stringResource(R.string.settings_add_folder),
                    icon = Icons.Rounded.CreateNewFolder,
                    onClick = { folderPicker.launch(null) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { viewModel.rescanNow() },
                    enabled = !isScanning,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            color = BeoskopSky,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BeoskopSky, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_scan), color = BeoskopSky)
                }
            }
        }

        // 4. Playback
        SettingsCard(title = stringResource(R.string.settings_playback_title)) {
            Text(stringResource(R.string.settings_seek_step), style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(5, 10, 30).forEach { seconds ->
                    BeoskopChoiceChip(
                        label = stringResource(R.string.settings_seconds_fmt, seconds),
                        selected = settings.seekStepSeconds == seconds,
                        onClick = { viewModel.setSeekStepSeconds(seconds) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(stringResource(R.string.settings_default_speed), style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    BeoskopChoiceChip(
                        label = Formatters.formatSpeed(speed),
                        selected = settings.defaultSpeed == speed,
                        onClick = { viewModel.setDefaultSpeed(speed) }
                    )
                }
            }
        }

        // 5. Subtitles
        SettingsCard(title = stringResource(R.string.settings_subtitle_title)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BeoskopBlack)
                    .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                val textColor = when (settings.subtitleStyle) {
                    SubtitleStyle.HIGH_CONTRAST -> Color(0xFFFFEA00)
                    else -> Color.White
                }
                val bgColor = when (settings.subtitleStyle) {
                    SubtitleStyle.BOX_SEMI -> Color.Black.copy(alpha = 0.65f)
                    SubtitleStyle.HIGH_CONTRAST -> Color.Black.copy(alpha = 0.8f)
                    SubtitleStyle.SHADOW -> Color.Transparent
                }
                Text(
                    text = stringResource(R.string.settings_subtitle_preview),
                    fontSize = settings.subtitleTextSizeSp.sp,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        shadow = if (settings.subtitleStyle == SubtitleStyle.SHADOW) {
                            Shadow(color = Color.Black, blurRadius = 6f)
                        } else null
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(bgColor)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.settings_subtitle_size), style = MaterialTheme.typography.titleSmall)
                Text("${settings.subtitleTextSizeSp.toInt()} sp", color = BeoskopSky)
            }
            Slider(
                value = settings.subtitleTextSizeSp,
                onValueChange = { viewModel.setSubtitleTextSizeSp(it) },
                valueRange = 14f..32f,
                colors = SliderDefaults.colors(
                    thumbColor = BeoskopSky,
                    activeTrackColor = BeoskopBlue,
                    inactiveTrackColor = BeoskopSurfaceBorder
                )
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(stringResource(R.string.settings_subtitle_style), style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SubtitleStyle.entries.forEach { style ->
                    BeoskopChoiceChip(
                        label = style.label,
                        selected = settings.subtitleStyle == style,
                        onClick = { viewModel.setSubtitleStyle(style) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.settings_subtitle_delay), style = MaterialTheme.typography.titleSmall)
                Text(Formatters.formatSubtitleDelay(settings.subtitleDelayMs), color = BeoskopSky)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { viewModel.adjustSubtitleDelay(-500L) },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("-0.5", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = { viewModel.adjustSubtitleDelay(-100L) },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("-0.1", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = { viewModel.resetSubtitleDelay() },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("0", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = { viewModel.adjustSubtitleDelay(100L) },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("+0.1", fontSize = 12.sp) }
                OutlinedButton(
                    onClick = { viewModel.adjustSubtitleDelay(500L) },
                    modifier = Modifier.weight(1f).height(44.dp),
                    shape = RoundedCornerShape(8.dp)
                ) { Text("+0.5", fontSize = 12.sp) }
            }
        }

        // 6. Language (F19)
        SettingsCard(title = stringResource(R.string.settings_language_title)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val options = listOf(
                    AppLanguage.SYSTEM to stringResource(R.string.language_system),
                    AppLanguage.INDONESIAN to stringResource(R.string.language_id),
                    AppLanguage.ENGLISH to stringResource(R.string.language_en)
                )
                options.forEach { (lang, label) ->
                    BeoskopChoiceChip(
                        label = label,
                        selected = settings.appLanguage == lang,
                        onClick = {
                            if (settings.appLanguage != lang) {
                                viewModel.setAppLanguage(lang) { activity?.recreate() }
                            }
                        }
                    )
                }
            }
        }

        // 7. About + TMDB Attribution + Privacy Summary (F27)
        SettingsCard(title = stringResource(R.string.more_about)) {
            Text(
                text = stringResource(R.string.settings_about_version),
                style = MaterialTheme.typography.titleSmall,
                color = BeoskopTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_about_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = BeoskopTextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.privacy_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = BeoskopTextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            // Official TMDB Attribution badge + notice (PRD F27)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(BeoskopSurfaceElevated)
                    .border(1.dp, Color(0xFF01B4E4).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF01B4E4))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "TMDB",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF0D253F),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.tmdb_attribution),
                    style = MaterialTheme.typography.labelSmall,
                    color = BeoskopTextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showBulkConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkConfirm = false },
            containerColor = BeoskopSurface,
            title = { Text(stringResource(R.string.tmdb_bulk_confirm_title), color = BeoskopTextPrimary) },
            text = {
                Text(
                    stringResource(R.string.tmdb_bulk_confirm_msg, totalVideoCount),
                    color = BeoskopTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBulkConfirm = false
                        viewModel.startBulkTmdbAutoFill()
                    }
                ) { Text(stringResource(R.string.action_continue), color = BeoskopSky, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showBulkConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = BeoskopTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(BeoskopSurface)
            .border(1.dp, BeoskopSurfaceBorder, RoundedCornerShape(14.dp))
            .padding(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = BeoskopSky,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun BeoskopChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = BeoskopBlue,
            selectedLabelColor = BeoskopTextPrimary,
            containerColor = BeoskopSurfaceElevated,
            labelColor = BeoskopTextSecondary
        )
    )
}
