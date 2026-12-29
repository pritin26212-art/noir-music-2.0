package com.noir.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.noir.music.audio.NoirEqualizerManager
import com.noir.music.audio.NoirPlayerController
import com.noir.music.data.local.NoirDatabase
import com.noir.music.data.prefs.NoirSettings
import com.noir.music.data.prefs.NoirSettingsStore
import com.noir.music.data.scanner.LocalMusicScanner
import com.noir.music.domain.WaveEngine
import com.noir.music.network.AiChatMessage
import com.noir.music.network.GlobalSearchResult
import com.noir.music.network.MusicBrainzSearchClient
import com.noir.music.network.NoirAiClient
import com.noir.music.ui.ai.NoirAiScreen
import com.noir.music.ui.library.LibraryScreen
import com.noir.music.ui.navigation.NoirRoute
import com.noir.music.ui.player.PlayerScreen
import com.noir.music.ui.search.SearchScreen
import com.noir.music.ui.settings.SettingsScreen
import com.noir.music.ui.theme.NoirColors
import com.noir.music.ui.theme.NoirObsidianTheme
import com.noir.music.ui.wave.WaveScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoirObsidianTheme { NoirAppShell() }
        }
    }
}

@Composable
private fun NoirAppShell() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val db = remember { NoirDatabase.getInstance(context) }
    val dao = remember { db.trackDao() }
    val scanner = remember { LocalMusicScanner(context) }
    val settingsStore = remember { NoirSettingsStore(context) }
    val searchClient = remember { MusicBrainzSearchClient() }
    val aiClient = remember { NoirAiClient() }
    val playerController = remember { NoirPlayerController(context) }
    val eqManager = remember { NoirEqualizerManager.getInstance() }

    val tracks by dao.observeAllTracks().collectAsState(initial = emptyList())
    val folders by dao.observeFolders().collectAsState(initial = emptyList())
    val settings by settingsStore.settings.collectAsState(initial = NoirSettings())
    val playerState by playerController.uiState.collectAsState()
    val eqState by eqManager.state.collectAsState()

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var hasPermission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED) }
    var isScanning by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<GlobalSearchResult>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var aiMessages by remember { mutableStateOf(listOf(AiChatMessage("assistant", "Привет. Я NOIR AI."))) }
    var isAiSending by remember { mutableStateOf(false) }

    fun runScan() {
        scope.launch {
            isScanning = true
            val enabledSet = folders.filter { it.isEnabled }.map { it.path }.toSet().ifEmpty { null }
            val result = scanner.scan(allowedFolders = enabledSet)
            dao.upsertFolders(result.discoveredFolders)
            dao.upsertTracks(result.tracks)
            isScanning = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (granted) runScan()
    }

    LaunchedEffect(playerState.isPlaying) {
        while (playerState.isPlaying) {
            playerController.refreshPosition()
            delay(500L)
        }
    }

    DisposableEffect(Unit) { onDispose { playerController.release() } }

    val enabledPaths = folders.filter { it.isEnabled }.map { it.path }.toSet()
    val visibleTracks = if (enabledPaths.isEmpty()) tracks else tracks.filter { it.folderPath in enabledPaths }
    val waveQueue = remember(visibleTracks, settings.waveAutoMode, settings.wavePrompt) {
        WaveEngine.buildQueue(visibleTracks, settings.waveAutoMode, settings.wavePrompt)
    }
    val bottomItems = NoirRoute.entries.filter { it.showInBottomBar }

    Scaffold(
        containerColor = NoirColors.ObsidianBackground,
        bottomBar = {
            Column {
                NoirMiniPlayer(
                    title = playerState.currentTrack?.title ?: "Готово к воспроизведению",
                    artist = playerState.currentTrack?.let { "${it.artist} • ${it.version.label}" } ?: "NOIR Obsidian",
                    isPlaying = playerState.isPlaying,
                    onTogglePlayPause = { playerController.togglePlayPause() },
                    onOpenPlayer = { navController.navigate(NoirRoute.Player.route) }
                )
                HorizontalDivider(color = NoirColors.HairlineBorder, thickness = 0.5.dp)
                NavigationBar(containerColor = NoirColors.ObsidianBackground, tonalElevation = 0.dp) {
                    bottomItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = { navController.navigate(item.route) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } },
                            icon = { item.icon?.let { Icon(it, contentDescription = item.title) } },
                            label = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = NoirColors.PureAccent, selectedTextColor = NoirColors.PureAccent, unselectedIconColor = NoirColors.MutedText, unselectedTextColor = NoirColors.MutedText, indicatorColor = NoirColors.GraphiteElevated)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(navController = navController, startDestination = NoirRoute.Home.route, modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            composable(NoirRoute.Home.route) {
                HomeHubScreen(
                    trackCount = visibleTracks.size, favoriteCount = visibleTracks.count { it.isFavorite }, waveAutoMode = settings.waveAutoMode,
                    onOpenLibrary = { navController.navigate(NoirRoute.Library.route) },
                    onOpenWave = { navController.navigate(NoirRoute.Wave.route) },
                    onOpenAi = { navController.navigate(NoirRoute.NoirAi.route) },
                    onOpenSearch = { navController.navigate(NoirRoute.Search.route) }
                )
            }
            composable(NoirRoute.Library.route) {
                LibraryScreen(
                    tracks = visibleTracks, folders = folders, isScanning = isScanning, hasPermission = hasPermission,
                    onRequestScan = { if (hasPermission) runScan() else permissionLauncher.launch(audioPermission) },
                    onToggleFolder = { folder -> scope.launch { dao.setFolderEnabled(folder.path, !folder.isEnabled) } },
                    onTrackClick = { list, idx -> playerController.playTracks(list, idx); navController.navigate(NoirRoute.Player.route) },
                    onToggleFavorite = { track -> scope.launch { dao.setFavorite(track.id, !track.isFavorite) } }
                )
            }
            composable(NoirRoute.Search.route) {
                SearchScreen(
                    results = searchResults, isLoading = isSearching,
                    onSearch = { q -> scope.launch { isSearching = true; searchResults = searchClient.search(q, visibleTracks); isSearching = false } },
                    onPlayLocalTrack = { track -> playerController.playTracks(listOf(track), 0); navController.navigate(NoirRoute.Player.route) }
                )
            }
            composable(NoirRoute.Wave.route) {
                WaveScreen(
                    autoMode = settings.waveAutoMode, prompt = settings.wavePrompt, queueSize = waveQueue.size,
                    onModeChange = { auto, prompt -> scope.launch { settingsStore.saveWaveConfig(auto, prompt) } },
                    onStartWave = { if (waveQueue.isNotEmpty()) { playerController.playTracks(waveQueue, 0); navController.navigate(NoirRoute.Player.route) } }
                )
            }
            composable(NoirRoute.Settings.route) {
                SettingsScreen(
                    settings = settings,
                    onSaveAi = { url, model, key -> scope.launch { settingsStore.saveAiConfig(url, model, key) } },
                    onToggleHiFiDefault = { enabled -> scope.launch { settingsStore.setHiFiDefault(enabled) } }
                )
            }
            composable(NoirRoute.Player.route) {
                PlayerScreen(
                    playerState = playerState, eqState = eqState, presets = eqManager.presets.keys.toList(),
                    onTogglePlayPause = { playerController.togglePlayPause() }, onNext = { playerController.skipNext() }, onPrevious = { playerController.skipPrevious() },
                    onSeek = { playerController.seekTo(it) }, onToggleShuffle = { playerController.toggleShuffle() }, onCycleRepeat = { playerController.cycleRepeatMode() },
                    onToggleHiFi = { playerController.toggleHiFiMode() }, onToggleEq = { eqManager.setEnabled(it) }, onSelectPreset = { eqManager.applyPreset(it) },
                    onBandChange = { band, level -> eqManager.setBandLevel(band, level) }
                )
            }
            composable(NoirRoute.NoirAi.route) {
                NoirAiScreen(
                    messages = aiMessages, isSending = isAiSending, hasApiKey = settings.aiApiKey.isNotBlank(),
                    onSend = { text ->
                        val nextHistory = aiMessages + AiChatMessage("user", text)
                        aiMessages = nextHistory
                        scope.launch {
                            isAiSending = true
                            val reply = aiClient.ask(settings.aiBaseUrl, settings.aiModel, settings.aiApiKey, nextHistory, visibleTracks)
                            aiMessages = nextHistory + AiChatMessage("assistant", reply)
                            isAiSending = false
                        }
                    }
                )
            }
            NoirRoute.entries.filter { it !in listOf(NoirRoute.Home, NoirRoute.Library, NoirRoute.Search, NoirRoute.Wave, NoirRoute.Settings, NoirRoute.Player, NoirRoute.NoirAi) }.forEach { route ->
                composable(route.route) {
                    HomeHubScreen(
                        trackCount = visibleTracks.size, favoriteCount = visibleTracks.count { it.isFavorite }, waveAutoMode = settings.waveAutoMode,
                        onOpenLibrary = { navController.navigate(NoirRoute.Library.route) },
                        onOpenWave = { navController.navigate(NoirRoute.Wave.route) },
                        onOpenAi = { navController.navigate(NoirRoute.NoirAi.route) },
                        onOpenSearch = { navController.navigate(NoirRoute.Search.route) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHubScreen(trackCount: Int, favoriteCount: Int, waveAutoMode: Boolean, onOpenLibrary: () -> Unit, onOpenWave: () -> Unit, onOpenAi: () -> Unit, onOpenSearch: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("NOIR MUSIC", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = NoirColors.PureAccent)
        Text("NOIR Obsidian • Единый музыкальный центр", style = MaterialTheme.typography.bodyMedium, color = NoirColors.SilverText)
        Surface(color = NoirColors.GraphiteSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Треков в базе: $trackCount", color = NoirColors.PureAccent, fontWeight = FontWeight.Medium)
                Text("Избранное: $favoriteCount", color = NoirColors.SilverText, style = MaterialTheme.typography.bodySmall)
                Text("Моя волна: ${if (waveAutoMode) "Автоматический режим" else "Ручной режим"}", color = NoirColors.MutedText, style = MaterialTheme.typography.bodySmall)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(onClick = onOpenLibrary, color = NoirColors.GraphiteElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) { Text("Медиатека", color = NoirColors.PureAccent, modifier = Modifier.padding(14.dp)) }
            Surface(onClick = onOpenWave, color = NoirColors.GraphiteElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) { Text("Моя волна", color = NoirColors.PureAccent, modifier = Modifier.padding(14.dp)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(onClick = onOpenSearch, color = NoirColors.GraphiteElevated, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) { Text("Global Search", color = NoirColors.PureAccent, modifier = Modifier.padding(14.dp)) }
            Surface(onClick = onOpenAi, color = NoirColors.PureAccent, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = NoirColors.ObsidianBackground)
                    Text("NOIR AI", color = NoirColors.ObsidianBackground, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun NoirMiniPlayer(title: String, artist: String, isPlaying: Boolean, onTogglePlayPause: () -> Unit, onOpenPlayer: () -> Unit) {
    Surface(onClick = onOpenPlayer, color = NoirColors.GraphiteSurface, shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = NoirColors.PureAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.bodySmall, color = NoirColors.MutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onTogglePlayPause) {
                Icon(imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Outlined.PlayArrow, contentDescription = "Play/Pause", tint = NoirColors.PureAccent)
            }
        }
    }
}
