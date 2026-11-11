package com.example.kubrick.ui

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kubrick.data.model.Movie
import com.example.kubrick.data.model.MovieDetails
import com.example.kubrick.data.model.CastMember
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import coil.compose.AsyncImage
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border

import androidx.compose.ui.draw.clip


import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text

import com.example.kubrick.data.model.DirectorDetails



//10nov
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
//import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.*
import com.hitsuthar.june.utils.torrentProviders.TorrentStream
import com.hitsuthar.june.utils.torrentProviders.getTorrentio

private const val DETAIL_IMAGE =
    "https://image.tmdb.org/t/p/"

private val DetailDark = Color(0xFF101719)
private val DetailAccent = Color(0xFFB8D9D4)

@Composable
fun MovieDetailScreen(
    movieId: Int,
    initialMovie: Movie?,
    onBack: () -> Unit,
    onStreamSelected: (TorrentStream) -> Unit,
    vm: MovieDetailViewModel = viewModel()

) {
    val state by vm.state.collectAsState()

    LaunchedEffect(movieId) {
        vm.loadMovie(movieId, initialMovie)
    }

    val movie = state.movie
    val posterPath = movie?.posterPath ?: state.initialMovie?.posterPath

    val title = movie?.displayTitle
        ?: state.initialMovie?.displayTitle
        ?: "Loading movie..."

    val overview = movie?.overview
        ?: state.initialMovie?.overview
        ?: "Loading synopsis..."

    val rating = movie?.rating
        ?: state.initialMovie?.rating
        ?: 0.0

    val backdrop = rememberLayerBackdrop()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DetailDark)
    ) {

        // BACKGROUND LAYER
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            AsyncImage(
                model = posterPath?.let { DETAIL_IMAGE + "w780" + it },
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Dark fade from bottom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.12f),
                                0.35f to Color.Transparent,
                                0.58f to DetailDark.copy(alpha = 0.45f),
                                1.0f to DetailDark.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
        }

        // BACK BUTTON
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 18.dp, top = 12.dp)
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.38f))
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }

        // BOOKMARK BUTTON
        IconButton(
            onClick = { },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 18.dp, top = 12.dp)
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.38f))
        ) {
            Icon(
                imageVector = Icons.Default.BookmarkBorder,
                contentDescription = "Add to watchlist",
                tint = Color.White
            )
        }

        // GLASS INFORMATION PANEL
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { RoundedCornerShape(28.dp) },
                    effects = {
                        vibrancy()
                        blur(16.dp.toPx())
                        lens(50.dp.toPx(), 32.dp.toPx())
                    },
                    onDrawSurface = {
                        drawRect(Color.DarkGray.copy(alpha = 0.12f))
                    }
                )
//                .border(
//                    width = 1.dp,
//                    color = Color.White.copy(alpha = 0.16f),
//                    shape = RoundedCornerShape(28.dp)
//                )
                .padding(20.dp)
        ) {

            // TITLE
            Text(
                text = title,
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 33.sp
            )

            Spacer(Modifier.height(12.dp))

            // MOVIE METADATA
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Text(
                    text = "★ ${"%.1f".format(rating)}",
                    color = DetailAccent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )


                movie?.releaseDate?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        text = it.take(4),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )
                }

                movie?.runtime?.let {
                    Text(
                        text = "${it / 60}h ${it % 60}m",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )
                }

                if (state.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = DetailAccent,
                        strokeWidth = 2.dp
                    )
                }
            }

            // GENRES
            if (!movie?.genres.isNullOrEmpty()) {
                Spacer(Modifier.height(16.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(movie!!.genres) { genre ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.14f),
                                    CircleShape
                                )
                                .padding(
                                    horizontal = 13.dp,
                                    vertical = 8.dp
                                )
                        ) {
                            Text(
                                text = genre.name,
                                color = Color.White,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // SYNOPSIS
            Text(
                text = "Synopsis",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = overview.ifBlank {
                    "No synopsis available."
                },
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.sp,
                lineHeight = 21.sp
            )

            // CAST
            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cast",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.weight(1f))

                if (state.castLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        color = DetailAccent,
                        strokeWidth = 2.dp
                    )
                }
            }

            Spacer(Modifier.height(13.dp))

            if (state.cast.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = state.cast,
                        key = { it.id }
                    ) { actor ->
                        CastItem(actor)
                    }
                }
            } else if (state.castLoading) {
                Text(
                    text = "Loading cast...",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            } else {
                Text(
                    text = "Cast information unavailable.",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }

            if (state.error != null && movie == null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Some movie information could not be loaded.",
                    color = Color(0xFFFFB4AB),
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(13.dp))

            DirectorGlassContainer(
                director = state.director,
                loading = state.directorLoading
            )
            TorrentioList(
                imdbId = state.imdbId,
                onStreamSelected = onStreamSelected
            )
        }

    }
}

@Composable
private fun CastItem(actor: CastMember) {
    Column(
        modifier = Modifier.width(78.dp),
        horizontalAlignment = Alignment.Start
    ) {
        AsyncImage(
            model = actor.profilePath?.let {
                DETAIL_IMAGE + "w185" + it
            },
            contentDescription = actor.name,
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
            contentScale = ContentScale.Crop
        )

        Spacer(Modifier.height(7.dp))

        Text(
            text = actor.name,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )

        Text(
            text = actor.character.orEmpty(),
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

@Composable
fun DirectorGlassContainer(
    director: DirectorDetails?,
    loading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
//            .heightIn(max = 600.dp)
//            .clip(RoundedCornerShape(24.dp))


             .border(
                1.dp,
                Color.DarkGray.copy(alpha = 0.12f),
                RoundedCornerShape(24.dp)

            )
            .padding(vertical = 15.dp),
//            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "About the Director",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        when {
            loading -> {
                CircularProgressIndicator(
                    color = DetailAccent
                )
            }

            director == null -> {
                Text(
                    text = "Director information is unavailable.",
                    color = Color.LightGray
                )
            }

            else -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AsyncImage(
                        model = director.profilePath?.let {
                            "https://image.tmdb.org/t/p/w185$it"
                        },
                        contentDescription = director.name,
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = director.name,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        director.placeOfBirth?.let {
                            Text(
                                text = it,
                                color = Color.LightGray,
                                fontSize = 12.sp
                            )
                        }

                        director.birthday?.let {
                            Text(
                                text = "Born: $it",
                                color = DetailAccent,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Text(
                    text = director.biography
                        ?.takeIf { it.isNotBlank() }
                        ?: "No biography available.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )
            }
        }
    }
}

@Composable
fun TorrentioList(
    imdbId: String?,
    onStreamSelected: (TorrentStream) -> Unit
) {
    var streams by remember { mutableStateOf<List<TorrentStream>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(imdbId) {
        if (imdbId.isNullOrBlank()) {
            error = "IMDb ID unavailable"
            return@LaunchedEffect
        }

        loading = true
        error = null

        try {
            val response = getTorrentio("movie", imdbId)

            if (response.isSuccessful) {
                streams = response.body().orEmpty()
            } else {
                error = "Unable to load streams"
            }
        } catch (e: Exception) {
            error = e.message ?: "Something went wrong"
        } finally {
            loading = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))

            .background(Color.White.copy(alpha = 0.07f))
            .border(
                1.dp,
                Color.White.copy(alpha = 0.12f),
                RoundedCornerShape(24.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Available Streams",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        when {
            loading -> CircularProgressIndicator(color = DetailAccent)

            error != null -> Text(
                text = error!!,
                color = Color.LightGray
            )

            streams.isEmpty() -> Text(
                text = "No streams found.",
                color = Color.LightGray
            )

            else -> LazyColumn(
modifier = Modifier.heightIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(streams) { stream ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onStreamSelected(stream)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = stream.title ?: stream.name ?: "Unknown stream",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = listOfNotNull(
                                stream.quality,
                                stream.size,
                                stream.seeders?.let { "$it seeders" }
                            ).joinToString(" • "),
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}