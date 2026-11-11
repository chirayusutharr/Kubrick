
package com.example.kubrick.ui.theme.player

import android.content.Context
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.jdtech.mpv.MPVLib
import androidx.compose.runtime.*
import android.app.Activity

import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect


@Composable
fun MpvPlayerScreen(
    videoUrl: String,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current

    val activity = remember(context) {
        var current = context
        while (current !is Activity && current is ContextWrapper) {
            current = current.baseContext
        }
        current as? Activity
    }

    DisposableEffect(activity) {
        val previousOrientation = activity?.requestedOrientation

        activity?.requestedOrientation =
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        onDispose {
            if (previousOrientation != null) {
                activity?.requestedOrientation = previousOrientation
            }
        }
    }

    var playerView by remember {
        mutableStateOf<MpvPlayerView?>(null)
    }

    var isPlaying by remember {
        mutableStateOf(true)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                MpvPlayerView(context, videoUrl).also {
                    playerView = it
                }
            },
            onRelease = { view ->
                view.release()
                playerView = null
            }
        )

        PlayerControls(
            title = videoUrl.substringAfterLast("/").substringBefore("?"),
            isPlaying = isPlaying,
            currentTime = "00:00",
            duration = "00:00",
            progress = 0f,
            onBack = onBack,
            onPlayPause = {
                playerView?.togglePause()
                isPlaying = !isPlaying
            },
            onRewind = {
                playerView?.seekBy(-10)
            },
            onForward = {
                playerView?.seekBy(10)
            },
            onSeek = { progress ->
                playerView?.seekToProgress(progress)
            },
            onSettings = {
                Log.d("mpv", "Settings clicked")
            }
        )
    }
}



private class MpvPlayerView(
    context: Context,
    private val videoUrl: String
) : SurfaceView(context), SurfaceHolder.Callback {

    private var mpv: MPVLib? = null
    private var released = false
    private var surfaceAttached = false

    init {
        mpv = MPVLib.create(context.applicationContext)

        val player = requireNotNull(mpv)

        player.setOptionString("config", "no")
        player.setOptionString("vo", "gpu")
        player.setOptionString("gpu-context", "android")
        player.setOptionString("hwdec", "auto-safe")
        player.setOptionString("force-window", "no")
        player.setOptionString("idle", "once")

        player.init()

        holder.addCallback(this)

        Log.d("mpv", "MPV initialized")
    }


    fun togglePause() {
        mpv?.command(arrayOf("cycle", "pause"))
    }

    fun seekBy(seconds: Int) {
        mpv?.command(
            arrayOf("seek", seconds.toString(), "relative")
        )
    }

    fun seekToProgress(progress: Float) {
        val player = mpv ?: return

        val duration = player.getPropertyDouble("duration") ?: return

        if (duration <= 0.0) return

        val target = duration * progress.coerceIn(0f, 1f)

        player.command(
            arrayOf("seek", target.toString(), "absolute", "exact")
        )
    }


    override fun surfaceCreated(holder: SurfaceHolder) {
        val player = mpv ?: return
        if (released) return

        Log.d("mpv", "Surface created: ${holder.surface.isValid}")

        player.attachSurface(holder.surface)
        surfaceAttached = true

        player.setOptionString("force-window", "yes")

        Log.d("mpv", "Loading: $videoUrl")

        player.command(arrayOf("loadfile", videoUrl))
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int
    ) {
        mpv?.setPropertyString(
            "android-surface-size",
            "${width}x$height"
        )
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        val player = mpv ?: return

        Log.d("mpv", "Surface destroyed")

        player.setPropertyString("vo", "null")
        player.setPropertyString("force-window", "no")

        if (surfaceAttached) {
            player.detachSurface()
            surfaceAttached = false
        }
    }

    fun release() {
        if (released) return
        released = true

        holder.removeCallback(this)

        mpv?.let { player ->
            if (surfaceAttached) {
                player.detachSurface()
                surfaceAttached = false
            }

            player.destroy()
        }

        mpv = null

        Log.d("mpv", "MPV destroyed")
    }
}
