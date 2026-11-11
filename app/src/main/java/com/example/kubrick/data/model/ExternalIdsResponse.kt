package com.example.kubrick.data.model

import com.google.gson.annotations.SerializedName

data class ExternalIdsResponse(
    @SerializedName("imdb_id")
    val imdbId: String?
)