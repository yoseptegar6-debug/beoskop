package com.beoskop.player.ui.detail

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.beoskop.player.ui.components.GlassActionButton
import com.beoskop.player.ui.components.GradientActionButton
import com.beoskop.player.ui.theme.BeoskopBlack
import com.beoskop.player.ui.theme.BeoskopBlue
import com.beoskop.player.ui.theme.BeoskopDanger
import com.beoskop.player.ui.theme.BeoskopPrimaryGradient
import com.beoskop.player.ui.theme.BeoskopSky
import com.beoskop.player.ui.theme.BeoskopSurface
import com.beoskop.player.ui.theme.BeoskopSurfaceBorder
import com.beoskop.player.ui.theme.BeoskopSurfaceElevated
import com.beoskop.player.ui.theme.BeoskopTextPrimary
import com.beoskop.player.ui.theme.BeoskopTextSecondary
import com.beoskop.player.util.Formatters
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onPlayVideo: (Long) -> Unit,
    viewModel: DetailViewModel = hiltViewModel()
) {
    val item by viewModel.videoState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.updatePoster(uri)
        }
    }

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
        val current = item
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BeoskopBlack)
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Memuat detail video...", color = BeoskopTextSecondary)
            }
            return@Scaffold
        }

        val video = current.video
        val artworkPath = current.displayArtworkPath
        val hasProgress = (current.progress?.posisiMs ?: 0L) > 0L && current.progress?.selesai != true

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BeoskopBlack)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            // Top immersive backdrop + centered rounded-xl 2:3 poster
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(370.dp)
            ) {
                if (!artworkPath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(artworkPath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(0.35f)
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

                // Frosted glass back button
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
                        contentDescription = "Kembali",
                        tint = BeoskopTextPrimary
                    )
                }

                // Centered 2:3 Poster
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .width(176.dp)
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
                            imageVector = Icons.Rounded.Movie,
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
                    MetadataPill(Formatters.formatExtension(video.namaFile), accent = true)
                    if (video.durasiMs > 0L) {
                        MetadataPill(Formatters.formatDuration(video.durasiMs))
                    }
                    if (video.lebar > 0 && video.tinggi > 0) {
                        MetadataPill(Formatters.formatResolution(video.lebar, video.tinggi))
                    }
                    if (video.ukuranByte > 0L) {
                        MetadataPill(Formatters.formatFileSize(video.ukuranByte))
                    }
                }

                if (!video.fileTersedia) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BeoskopDanger.copy(alpha = 0.14f))
                            .border(1.dp, BeoskopDanger.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = BeoskopDanger
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "File tidak ditemukan atau sudah dipindahkan. Hapus dari library jika tidak diperlukan lagi.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BeoskopTextPrimary
                        )
                    }
                }

                if (hasProgress && current.progress != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Terakhir ditonton di ${Formatters.formatDuration(current.progress.posisiMs)}" +
                            if (video.durasiMs > 0L) " dari ${Formatters.formatDuration(video.durasiMs)}" else "",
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

                Spacer(modifier = Modifier.height(22.dp))

                // Gradient Primary CTA Button
                GradientActionButton(
                    text = if (hasProgress) "Lanjutkan Menonton" else "Tonton Sekarang",
                    icon = Icons.Rounded.PlayArrow,
                    enabled = video.fileTersedia,
                    onClick = { onPlayVideo(video.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Glass Secondary Actions
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassActionButton(
                        text = "Ganti Poster",
                        icon = Icons.Rounded.Image,
                        onClick = {
                            posterPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )

                    GlassActionButton(
                        text = "Ganti Nama",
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
                        onClick = { viewModel.resetPosterToThumbnail() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = BeoskopTextSecondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gunakan Thumbnail Video Asli")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BeoskopDanger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hapus dari Library")
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = BeoskopSurface,
            title = { Text("Ganti Nama Video", color = BeoskopTextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Judul") },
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
                ) {
                    Text("Simpan", color = BeoskopSky, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Batal", color = BeoskopTextSecondary)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BeoskopSurface,
            title = { Text("Hapus dari Library?", color = BeoskopTextPrimary) },
            text = {
                Text(
                    "Video ini hanya akan dihapus dari daftar BEOSKOP. File video asli di penyimpanan HP kamu tidak akan dihapus.",
                    color = BeoskopTextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteFromLibrary(onDeleted = onBack)
                    }
                ) {
                    Text("Hapus", color = BeoskopDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Batal", color = BeoskopTextSecondary)
                }
            }
        )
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
