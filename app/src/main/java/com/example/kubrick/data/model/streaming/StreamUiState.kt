package com.example.kubrick.data.model.streaming

data class StreamUiState(
    val streams: List<StreamItem> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)