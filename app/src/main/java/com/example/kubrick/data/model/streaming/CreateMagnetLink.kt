//package com.example.kubrick.data.model.streaming
//
//fun createMagnetLink(infoHash: String, trackers: List<String>): String {
//    val base = "magnet:?xt=urn:btih:$infoHash"
//    val trackersParam = trackers.joinToString("&tr=") { it.removePrefix("tracker:") }
//    return "$base&tr=$trackersParam"
//}

package com.example.kubrick.data.model.streaming

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

fun createMagnetLink(
    infoHash: String,
    trackers: List<String>
): String {
    require(infoHash.isNotBlank()) {
        "InfoHash is missing"
    }

    val base = "magnet:?xt=urn:btih:${infoHash.trim()}"

    val trackersParam = trackers
        .map { it.removePrefix("tracker:").trim() }
        .filter { it.isNotBlank() }
        .joinToString("") { tracker ->
            "&tr=" + URLEncoder.encode(
                tracker,
                StandardCharsets.UTF_8.toString()
            )
        }

    return base + trackersParam
}