package com.example.kubrick.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kubrick.data.model.Movie
import com.example.kubrick.data.model.MovieDetails
import com.example.kubrick.data.model.CastMember
import com.example.kubrick.data.remote.TmdbClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.kubrick.data.model.DirectorDetails
import com.hitsuthar.june.utils.torrentProviders.getTorrentio

data class MovieDetailState(
    val initialMovie: Movie? = null,
    val movie: MovieDetails? = null,
    val cast: List<CastMember> = emptyList(),

    val director: DirectorDetails? = null,

    val imdbId: String? = null,

    val loading: Boolean = true,
    val castLoading: Boolean = true,
    val directorLoading: Boolean = true,
    val error: String? = null,

    val imdbLoading: Boolean = false
)
class MovieDetailViewModel : ViewModel() {


//IMDB ID implement

    private fun loadImdbId(movieId: Int) {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                imdbLoading = true,
                imdbId = null
            )

            try {
                val result = api.getMovieExternalIds(movieId)

                _state.value = _state.value.copy(
                    imdbId = result.imdbId,
                    imdbLoading = false
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    imdbLoading = false
                )
            }
        }
    }

    private val api = TmdbClient.api

    private val _state = MutableStateFlow(MovieDetailState())
    val state = _state.asStateFlow()

    private var detailsJob: Job? = null
    private var castJob: Job? = null

    fun loadMovie(movieId: Int, initialMovie: Movie?) {
        detailsJob?.cancel()
        castJob?.cancel()

        _state.value = MovieDetailState(
            initialMovie = initialMovie,
            loading = true,
            castLoading = true
        )
        loadImdbId(movieId)

        // Request 1: full movie details
        detailsJob = viewModelScope.launch {
            try {
                val details = api.getMovieDetails(movieId)

                _state.value = _state.value.copy(
                    movie = details,
                    loading = false,
                    error = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message ?: "Unable to load movie details"
                )
            }
        }

        // Request 2: cast, independently
        castJob = viewModelScope.launch {
            try {
                val credits = api.getMovieCredits(movieId)


                val directorMember = credits.crew.firstOrNull {
                    it.job == "Director"
                }

                val directorDetails = directorMember?.let {
                    api.getDirectorDetails(it.id)
                }

                _state.value = _state.value.copy(
                    cast = credits.cast,
                    castLoading = false,
                    director = directorDetails,
                    directorLoading = false
                )

            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    castLoading = false,
                    directorLoading = false
                )
            }
        }
    }
}