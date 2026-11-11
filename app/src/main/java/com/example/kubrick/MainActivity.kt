
package com.example.kubrick

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.kubrick.ui.AppNavigation

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AppNavigation()
        }
    }
}





//
//package com.example.kubrick
//
//import android.os.Bundle
//import android.util.Log
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.lifecycle.lifecycleScope
//import com.example.kubrick.data.model.streaming.TorrentManager
//import com.example.kubrick.ui.AppNavigation
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.launch
//import java.io.File
//
//class MainActivity : ComponentActivity() {
//
//    private var torrentManager: TorrentManager? = null
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//
//        setContent {
//            AppNavigation()
//        }
//
//        lifecycleScope.launch(Dispatchers.IO) {
//            try {
//                val videoFile = File(filesDir, "sample.mp4")
//
//                if (!videoFile.exists()) {
//                    assets.open("player/sample.mp4").use { input ->
//                        videoFile.outputStream().use { output ->
//                            input.copyTo(output)
//                        }
//                    }
//                }
//
//                val manager = TorrentManager(applicationContext)
//                torrentManager = manager
//
//                val url = manager.startLocalServer(videoFile)
//
//                Log.i("KubrickPlayer", "LOCAL_SERVER_URL = $url")
//
//            } catch (e: Exception) {
//                Log.e("KubrickPlayer", "HTTP server failed", e)
//            }
//        }
//    }
//}

//        val testVideoUrl =
//            "https://lorem.video/cat_480p_h264_30fps_15s_26crf_aac_96kbps.mp4"
//        setContent {
//            MpvPlayerScreen(
//                videoUrl = testVideoUrl,
//                onBack = { finish() }
//            )
//        }




//temp for showing mpv on first screen

//
//package com.example.kubrick
//
//import android.os.Bundle
//import android.util.Log
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.compose.runtime.mutableStateOf
//import androidx.lifecycle.lifecycleScope
//import com.example.kubrick.data.model.streaming.TorrentManager
//import com.example.kubrick.ui.theme.player.MpvPlayerScreen
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.launch
//import kotlinx.coroutines.withContext
//import java.io.File
//
//class MainActivity : ComponentActivity() {
//
//    private val localVideoUrl = mutableStateOf<String?>(null)
//    private var torrentManager: TorrentManager? = null
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//
//        setContent {
//            val url = localVideoUrl.value
//
//            if (url != null) {
//                MpvPlayerScreen(
//                    videoUrl = url,
//                    onBack = { finish() }
//                )
//            }
//        }
//
//        lifecycleScope.launch(Dispatchers.IO) {
//            try {
//                val videoFile = File(filesDir, "sample.mp4")
//
//                if (!videoFile.exists()) {
//                    assets.open("player/sample.mp4").use { input ->
//                        videoFile.outputStream().use { output ->
//                            input.copyTo(output)
//                        }
//                    }
//                }
//
//                val manager = TorrentManager(applicationContext)
//                torrentManager = manager
//
//                val url = manager.startLocalServer(videoFile)
//
//                Log.i("KubrickPlayer", "LOCAL_SERVER_URL = $url")
//
//                withContext(Dispatchers.Main) {
//                    localVideoUrl.value = url
//                }
//
//            } catch (e: Exception) {
//                Log.e("KubrickPlayer", "Playback setup failed", e)
//            }
//        }
//    }
//
//    override fun onDestroy() {
//        torrentManager?.stopLocalServer()
//        super.onDestroy()
//    }
//}
