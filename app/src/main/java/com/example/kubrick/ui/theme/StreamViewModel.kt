//package com.example.kubrick.ui.theme
//
//import androidx.lifecycle.ViewModel
//import androidx.lifecycle.viewModelScope
//import com.example.kubrick.data.model.streaming.StreamUiState
//import com.example.kubrick.data.streaming.MockMediaSource
//import com.example.kubrick.data.streaming.StreamingRepository
//import kotlinx.coroutines.CancellationException
//import kotlinx.coroutines.Job
//import kotlinx.coroutines.flow.MutableStateFlow
//import kotlinx.coroutines.flow.asStateFlow
//import kotlinx.coroutines.launch
//
//class StreamViewModel : ViewModel() {
//
//    private val repository = StreamingRepository(
//        MockMediaSource()
//    )
//
//    private val _state = MutableStateFlow(StreamUiState())
//    val state = _state.asStateFlow()
//
//    private var searchJob: Job? = null
//
//    fun loadStreams(imdbId: String?) {
//
//        if (imdbId.isNullOrBlank()) {
//            _state.value = StreamUiState(
//                error = "IMDb ID is unavailable."
//            )
//            return
//        }
//
//        searchJob?.cancel()
//
//        searchJob = viewModelScope.launch {
//
//            _state.value = StreamUiState(
//                loading = true
//            )
//
//            try {
//                val streams = repository.getStreams(imdbId)
//
//                _state.value = StreamUiState(
//                    streams = streams
//                )
//
//            } catch (e: CancellationException) {
//                throw e
//
//            } catch (e: Exception) {
//                _state.value = StreamUiState(
//                    error = e.message ?: "Unable to load sources."
//                )
//            }
//        }
//    }
//}