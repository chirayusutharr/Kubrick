package com.example.kubrick.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.*
import com.example.kubrick.data.model.Movie
import com.hitsuthar.june.utils.torrentProviders.TorrentStream
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.material3.Text
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.CircularProgressIndicator
import com.example.kubrick.data.model.streaming.TorrentManager
import com.example.kubrick.ui.theme.player.MpvPlayerScreen
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AppNavigation() {

    val navController = rememberNavController()
    val backdrop = rememberLayerBackdrop()

    val homeViewModel: HomeViewModel = viewModel()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val torrentManager = remember {
        TorrentManager(context.applicationContext)
    }

    var playerUrl by remember {
        mutableStateOf<String?>(null)
    }

    var isPreparingStream by remember {
        mutableStateOf(false)
    }

    var playbackError by remember {
        mutableStateOf<String?>(null)
    }

    var selectedMovie by remember {
        mutableStateOf<Movie?>(null)
    }
    var selectedStream by remember {
        mutableStateOf<TorrentStream?>(null)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val isDetailScreen = currentRoute?.startsWith("movie/") == true

    val selectedTab = when (currentRoute) {
        "watchlist" -> 1
        "watch-party" -> 2
        else -> 0
    }


    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Dark)
    ) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            composable("home") {
                HomeTabScreen(
                    vm = homeViewModel,
                    onMovieClick = { movie ->
                        selectedMovie = movie
                        navController.navigate("movie/${movie.id}")
                    }
                )
            }

            composable("watchlist") {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Your watchlist", color = Color.White)
                }
            }

            composable("watch-party") {
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Watch Party", color = Color.White)
                }
            }

            composable("player") {

                when {
                    playerUrl != null -> {
                        MpvPlayerScreen(
                            videoUrl = playerUrl!!,
                            onBack = {
                                torrentManager.stopLocalServer()
                                playerUrl = null
                                navController.popBackStack()
                            }
                        )
                    }

                    isPreparingStream -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    playbackError != null -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = playbackError ?: "Playback failed",
                                color = Color.White
                            )
                        }
                    }

                    else -> {
                        Text(
                            text = "No stream selected",
                            color = Color.White
                        )
                    }
                }
            }

            composable(
                route = "movie/{movieId}",
                arguments = listOf(
                    navArgument("movieId") {
                        type = NavType.IntType
                    }
                )
            ) { entry ->

                val movieId = entry.arguments?.getInt("movieId")
                    ?: return@composable

                MovieDetailScreen(
                    movieId = movieId,
                    initialMovie = selectedMovie,
                    onBack = {
                        navController.popBackStack()
                    },
                    onStreamSelected = { stream ->

                        selectedStream = stream
                        playerUrl = null
                        playbackError = null
                        isPreparingStream = true

                        navController.navigate("player")

                        scope.launch {
                            try {

                                val magnet = requireNotNull(stream.magnet) {
                                    "Magnet link is missing"
                                }
                                Log.d("Kubrick", "Magnet: ${stream.magnet}")
                                Log.d("Kubrick", "InfoHash: ${stream.infoHash}")
                                Log.d("Kubrick", "Sources: ${stream.sources}")

                                val fileIndex = requireNotNull(stream.fileIndex) {
                                    "Torrent file index is missing"
                                }

                                val saveDirectory = File(
                                    context.filesDir,
                                    "torrents"
                                )

                                Log.d("Kubrick", "Starting torrent")
                                Log.d("Kubrick", "File index: $fileIndex")

                                torrentManager.startSelectedFile(
                                    magnetLink = magnet,
                                    fileIndex = fileIndex,
                                    saveDirectory = saveDirectory
                                )

                                val url = torrentManager.waitForDownloadAndStartServer()

                                Log.d("Kubrick", "Local video URL: $url")

                                playerUrl = url

                            } catch (e: Exception) {

                                Log.e("Kubrick", "Torrent playback failed", e)

                                playbackError = e.message ?: "Unable to start playback"

                            } finally {
                                isPreparingStream = false
                            }
                        }
                    }
                )
            }
        }

        if (!isDetailScreen && currentRoute != "player")  {
            GlassBottomBar(
                selectedTab = selectedTab,
                backdrop = backdrop,
                onTabSelected = { tab ->
                    val route = when (tab) {
                        1 -> "watchlist"
                        2 -> "watch-party"
                        else -> "home"
                    }

                    navController.navigate(route) {
                        popUpTo("home") {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            )
        }
    }
}