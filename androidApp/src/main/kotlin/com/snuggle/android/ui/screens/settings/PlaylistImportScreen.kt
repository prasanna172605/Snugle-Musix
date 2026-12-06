@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.snuggle.android.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.snuggle.android.R
import com.snuggle.android.playlistimport.AndroidPlaylistImportTransfer
import com.snuggle.android.spotifyimport.SpotifyLoginScreen
import com.snuggle.android.spotifyimport.SpotifyPlaylistPickerSheet
import com.snuggle.android.spotifyimport.SpotifyPlaylistPreviewSheet
import com.snuggle.android.spotifyimport.androidSpotifyImportManager
import com.snuggle.shared.db.MusicDatabase
import com.snuggle.shared.playlistimport.ImportSourceType
import com.snuggle.shared.playlistimport.ImportedPlaylistData
import com.snuggle.shared.playlistimport.PlaylistImportManager
import com.snuggle.shared.playlistimport.SpotifyUrlPlaylistImporter
import com.snuggle.shared.state.GlobalYouTubeRepository
import com.snuggle.shared.settings.Settings
import com.snuggle.shared.spotifyimport.SpotifyImportManager
import com.snuggle.shared.ui.icons.SnuggleIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import meow.nyx.spotlib.PlaylistMeta
import org.koin.compose.koinInject

@Composable
fun PlaylistImportScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val database: MusicDatabase = koinInject()
    val spotifyManager = remember { androidSpotifyImportManager }
    val importManager = remember(database) { PlaylistImportManager(database, GlobalYouTubeRepository.instance) }

    var showSpotifyLogin by remember { mutableStateOf(false) }
    var isAuthenticating by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var isLoadingPlaylists by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var playlistMetas by remember { mutableStateOf<List<PlaylistMeta>?>(null) }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showPicker by remember { mutableStateOf(false) }

    var loadedPlaylists by remember { mutableStateOf<List<SpotifyImportManager.LoadedPlaylist>?>(null) }
    var previewSelectedUri by remember { mutableStateOf<String?>(null) }
    var showPreview by remember { mutableStateOf(false) }

    var showUrlDialog by remember { mutableStateOf(false) }
    var urlInput by remember { mutableStateOf("") }

    LaunchedEffect(spotifyManager) {
        withContext(Dispatchers.IO) {
            runCatching { spotifyManager.restorePersistedSession() }
        }
    }

    val isConnected = spotifyManager.isAuthenticated || Settings.shared.spotifySession.isNotBlank()
    val connectedName = Settings.shared.spotifyUserName.ifBlank { "Spotify account" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Spotify Connect & Import") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(SnuggleIcons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(R.drawable.ic_spotify),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isConnected) "Connected to Spotify" else "Connect Spotify",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (isConnected) {
                                        "Signed in as $connectedName"
                                    } else {
                                        "Sign in to sync your Spotify playlists and recommendations"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { showSpotifyLogin = true },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (isConnected) "Reconnect" else "Sign in with Spotify")
                            }
                            if (isConnected) {
                                OutlinedButton(
                                    onClick = {
                                        Settings.shared.spotifySession = ""
                                        Settings.shared.spotifyUserName = ""
                                        Settings.shared.flush()
                                        playlistMetas = null
                                        loadedPlaylists = null
                                        statusMessage = "Disconnected Spotify account"
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Text("Disconnect")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Import Playlists",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Choose playlists from your connected Spotify library or paste a public Spotify playlist link.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalButton(
                                enabled = !isLoadingPlaylists,
                                onClick = {
                                    if (!isConnected) {
                                        showSpotifyLogin = true
                                        return@FilledTonalButton
                                    }
                                    scope.launch {
                                        isLoadingPlaylists = true
                                        statusMessage = "Loading Spotify playlists..."
                                        runCatching {
                                            withContext(Dispatchers.IO) { spotifyManager.loadPlaylists() }
                                        }.onSuccess { metas ->
                                            playlistMetas = metas
                                            selectedUris = metas.map { it.uri }.toSet()
                                            showPicker = true
                                            statusMessage = null
                                        }.onFailure { err ->
                                            statusMessage = err.message ?: "Failed to load Spotify playlists"
                                        }
                                        isLoadingPlaylists = false
                                    }
                                },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.weight(1f),
                            ) {
                                if (isLoadingPlaylists) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text("Choose Playlists")
                            }
                            OutlinedButton(
                                onClick = { showUrlDialog = true },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text("By Link")
                            }
                        }
                        if (!statusMessage.isNullOrBlank()) {
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSpotifyLogin) {
        SpotifyLoginScreen(
            isAuthenticating = isAuthenticating,
            authenticationError = authError,
            onClearAuthenticationError = { authError = null },
            onSessionCookie = { cookie ->
                if (!isAuthenticating) {
                    isAuthenticating = true
                    authError = null
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                spotifyManager.authenticate(cookie)
                                spotifyManager.loadPlaylists()
                            }
                        }.onSuccess { metas ->
                            isAuthenticating = false
                            showSpotifyLogin = false
                            playlistMetas = metas
                            selectedUris = metas.map { it.uri }.toSet()
                            if (metas.isNotEmpty()) {
                                showPicker = true
                            }
                            Toast.makeText(context, "Spotify connected", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            isAuthenticating = false
                            authError = err.message ?: "Spotify authentication failed"
                        }
                    }
                }
            },
            onNavigateBack = {
                showSpotifyLogin = false
                isAuthenticating = false
                authError = null
            },
        )
    }

    val metas = playlistMetas
    if (showPicker && metas != null) {
        SpotifyPlaylistPickerSheet(
            playlists = metas,
            selectedUris = selectedUris,
            onSelectionChange = { selectedUris = it },
            onReview = {
                showPicker = false
                val chosen = metas.filter { it.uri in selectedUris }
                scope.launch {
                    isLoadingPlaylists = true
                    statusMessage = "Loading tracks for ${chosen.size} playlist(s)..."
                    runCatching {
                        withContext(Dispatchers.IO) {
                            spotifyManager.loadPlaylistsForImport(playlists = chosen)
                        }
                    }.onSuccess { loadedResult ->
                        loadedPlaylists = loadedResult.playlists
                        previewSelectedUri = loadedResult.playlists.firstOrNull()?.uri
                        showPreview = loadedResult.playlists.isNotEmpty()
                        statusMessage = null
                    }.onFailure { err ->
                        statusMessage = err.message ?: "Failed to load tracks"
                    }
                    isLoadingPlaylists = false
                }
            },
            onDismiss = { showPicker = false },
        )
    }

    val loaded = loadedPlaylists
    if (showPreview && loaded != null && loaded.isNotEmpty()) {
        SpotifyPlaylistPreviewSheet(
            playlists = loaded,
            selectedPlaylistUri = previewSelectedUri,
            onPlaylistSelected = { previewSelectedUri = it },
            onBack = {
                showPreview = false
                showPicker = true
            },
            onContinue = {
                showPreview = false
                val importData = loaded.map { pl ->
                    ImportedPlaylistData(
                        title = pl.name,
                        source = "Spotify",
                        provider = ImportSourceType.SPOTIFY,
                        tracks = pl.tracks.map { t ->
                            PlaylistImportManager.CsvTrack(
                                title = t.title,
                                artist = t.artist,
                                videoId = null,
                            )
                        },
                    )
                }
                scope.launch {
                    statusMessage = "Importing ${importData.size} playlist(s)..."
                    val result = if (importData.size > 1) {
                        AndroidPlaylistImportTransfer.startBatch(context, importManager, importData)
                    } else {
                        val single = importData.first()
                        AndroidPlaylistImportTransfer.start(
                            context = context,
                            manager = importManager,
                            data = single,
                            title = single.title,
                            destination = PlaylistImportManager.Destination.NewLocal,
                        )
                    }
                    result.onSuccess {
                        statusMessage = "Imported ${importData.size} playlist(s) successfully"
                        Toast.makeText(context, "Spotify import complete", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        statusMessage = err.message ?: "Spotify import failed"
                    }
                }
            },
        )
    }

    if (showUrlDialog) {
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("Import from Spotify Link") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Spotify playlist URL") },
                    placeholder = { Text("https://open.spotify.com/playlist/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val url = urlInput.trim()
                        showUrlDialog = false
                        if (url.isNotEmpty()) {
                            scope.launch {
                                isLoadingPlaylists = true
                                statusMessage = "Fetching Spotify playlist..."
                                runCatching {
                                    withContext(Dispatchers.IO) {
                                        SpotifyUrlPlaylistImporter.loadPlaylist(url).getOrThrow()
                                    }
                                }.onSuccess { data ->
                                    AndroidPlaylistImportTransfer.start(
                                        context = context,
                                        manager = importManager,
                                        data = data,
                                        title = data.title,
                                        destination = PlaylistImportManager.Destination.NewLocal,
                                    ).onSuccess {
                                        statusMessage = "Imported \"${data.title}\""
                                    }.onFailure { err ->
                                        statusMessage = err.message ?: "Import failed"
                                    }
                                }.onFailure { err ->
                                    statusMessage = err.message ?: "Invalid or private Spotify URL"
                                }
                                isLoadingPlaylists = false
                            }
                        }
                    },
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) { Text("Cancel") }
            },
        )
    }
}
