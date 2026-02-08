package com.larry.fmradios

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

class MainActivity : ComponentActivity() {

    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Setup the Player to look like a Browser (Crucial for some streams)
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
            .setAllowCrossProtocolRedirects(true)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)

        player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF212121),
                    surface = Color(0xFF303030),
                    primary = Color(0xFF00E676),
                    onSurface = Color.White
                )
            ) {
                RadioDashboard(player)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        player?.release()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioDashboard(player: ExoPlayer?) {
    // STATE VARIABLES
    var stations by remember { mutableStateOf<List<RadioStation>>(emptyList()) }
    var currentStation by remember { mutableStateOf<RadioStation?>(null) }
    var playerStatus by remember { mutableStateOf("Fetching List...") }
    var isPlaying by remember { mutableStateOf(false) }

    // 2. FETCH DATA FROM GITHUB (The Backend Connection)
    LaunchedEffect(Unit) {
        try {
            val response = RetrofitInstance.api.getStations()
            stations = response.stations
            playerStatus = "Select a Station"
        } catch (e: Exception) {
            playerStatus = "Error loading list: ${e.message}"
            Log.e("RadioApp", "Error: ", e)
        }
    }

    // 3. LISTEN TO PLAYER EVENTS (To update the Stop button)
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (playerStatus.contains("Error") && state == Player.STATE_IDLE) return
                playerStatus = when (state) {
                    Player.STATE_BUFFERING -> "Buffering..."
                    Player.STATE_READY -> if (player?.isPlaying == true) "Now Playing" else "Paused"
                    Player.STATE_IDLE -> "Stopped"
                    else -> "Loading..."
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                playerStatus = "Error: ${error.errorCodeName}"
                isPlaying = false
            }
        }
        player?.addListener(listener)
        onDispose { player?.removeListener(listener) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cleveland FM Hub", color = Color(0xFF00E676)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF212121))
            )
        },
        // 4. THE CONTROL BAR (Bottom of Screen)
        bottomBar = {
            if (currentStation != null) {
                ControlBar(
                    station = currentStation!!,
                    isPlaying = isPlaying,
                    statusText = playerStatus,
                    onTogglePlay = {
                        if (isPlaying) {
                            player?.stop()
                        } else {
                            player?.prepare()
                            player?.play()
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF212121))
                .padding(innerPadding)
        ) {
            // STATUS TEXT (Top)
            Text(
                text = playerStatus,
                color = if (playerStatus.contains("Error")) Color.Red else Color.Gray,
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold
            )

            // STATION LIST
            LazyColumn {
                items(stations) { station ->
                    StationRow(
                        station = station,
                        isCurrent = station == currentStation,
                        onClick = {
                            currentStation = station
                            playerStatus = "Connecting..."
                            player?.apply {
                                setMediaItem(MediaItem.fromUri(station.streamUrl))
                                prepare()
                                play()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StationRow(station: RadioStation, isCurrent: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) Color(0xFF424242) else Color(0xFF303030)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = station.display, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E676))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = station.callLetters, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text(text = station.location, fontSize = 14.sp, color = Color.Gray)
            }
        }
    }
}

@Composable
fun ControlBar(station: RadioStation, isPlaying: Boolean, statusText: String, onTogglePlay: () -> Unit) {
    Surface(
        color = Color(0xFF181818),
        tonalElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.callLetters,
                    color = Color(0xFF00E676),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = statusText,
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }

            // THE STOP/START BUTTON
            Button(
                onClick = onTogglePlay,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676))
            ) {
                // Using a simple text label for clarity (or you can use Icons)
                Text(
                    text = if (isPlaying) "STOP" else "PLAY",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}