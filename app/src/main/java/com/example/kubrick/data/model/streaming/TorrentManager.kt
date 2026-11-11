//
//package com.example.kubrick.data.model.streaming
//
//import android.content.Context
//import com.frostwire.jlibtorrent.SessionManager
//import com.frostwire.jlibtorrent.TorrentInfo
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.withContext
//import java.io.File
//import com.frostwire.jlibtorrent.Priority
//import com.frostwire.jlibtorrent.TorrentHandle
//import com.frostwire.jlibtorrent.swig.torrent_flags_t
//import com.frostwire.jlibtorrent.alerts.AddTorrentAlert
//import com.frostwire.jlibtorrent.alerts.Alert
//import com.frostwire.jlibtorrent.AlertListener
//import com.frostwire.jlibtorrent.alerts.AlertType
//import kotlinx.coroutines.CompletableDeferred
//import kotlinx.coroutines.withTimeout
////import com.frostwire.jlibtorrent.PeerRequest
//
//import kotlinx.coroutines.delay
//
//data class TorrentFile(
//    val index: Int,
//    val name: String,
//    val size: Long
//)
//
//class TorrentManager(context: Context) {
//
//    private val httpServer = LocalHttpServer()
//    fun startLocalServer(videoFile: File): String {
//        val torrentInfo = activeTorrentInfo
//            ?: throw IllegalStateException("Torrent metadata unavailable")
//
//        val fileIndex = activeFileIndex
//            ?: throw IllegalStateException("No selected file")
//
//        val fileSize = torrentInfo.files().fileSize(fileIndex)
//
//        return httpServer.start(
//            videoFile = videoFile,
//            totalFileSize = fileSize,
//            waitForRange = { offset, length ->
//                waitForFileRange(offset, length)
//            }
//        )
//    }
//    fun stopLocalServer() {
//        httpServer.stop()
//    }
//
//
//    private suspend fun addTorrentAndAwaitHandle(
//        torrentInfo: TorrentInfo,
//        saveDirectory: File,
//        priorities: Array<Priority>
//    ): TorrentHandle = withTimeout(30_000L) {
//
//        val infoHash = torrentInfo.infoHashV1()
//        val infoHashHex = infoHash.toHex()
//
//        // Reuse only a valid existing handle.
//        val existingHandle = sessionManager.find(infoHash)
//
//        if (existingHandle != null && existingHandle.isValid) {
//            return@withTimeout existingHandle
//        }
//
//        val result = CompletableDeferred<TorrentHandle>()
//
//        val listener = object : AlertListener {
//
//            override fun types(): IntArray {
//                return intArrayOf(AlertType.ADD_TORRENT.swig())
//            }
//
//            override fun alert(alert: Alert<*>) {
//                if (alert is AddTorrentAlert) {
//                    val handle = alert.handle()
//
//                    if (
//                        handle.isValid &&
//                        handle.infoHash().toHex()
//                            .equals(infoHashHex, ignoreCase = true)
//                    ) {
//                        result.complete(handle)
//                    }
//                }
//            }
//        }
//
//        sessionManager.addListener(listener)
//
//        try {
//            sessionManager.download(
//                torrentInfo,
//                saveDirectory,
//                null,
//                priorities,
//                null,
//                torrent_flags_t()
//            )
//
//            // Check again, but never accept an invalid handle.
//            val addedHandle = sessionManager.find(infoHash)
//
//            if (addedHandle != null && addedHandle.isValid) {
//                result.complete(addedHandle)
//            }
//
//            result.await()
//
//        } finally {
//            sessionManager.removeListener(listener)
//        }
//    }
//
////    private suspend fun addTorrentAndAwaitHandle(
////        torrentInfo: TorrentInfo,
////        saveDirectory: File,
////        priorities: Array<Priority>
////    ): TorrentHandle = withTimeout(30_000L) {
////
////        val infoHash = torrentInfo.infoHashV1()
////        val infoHashHex = infoHash.toHex()
////
////        // Reuse an existing torrent if it is already in the session.
////        sessionManager.find(infoHash)?.let {
////            return@withTimeout it
////        }
////
////        val result = CompletableDeferred<TorrentHandle>()
////
////        val listener = object : AlertListener {
////
////            override fun types(): IntArray {
////                return intArrayOf(AlertType.ADD_TORRENT.swig())
////            }
////
////            override fun alert(alert: Alert<*>) {
////                if (alert is AddTorrentAlert) {
////                    val handle = alert.handle()
////
////                    if (
////                        handle.isValid &&
////                        handle.infoHash().toHex().equals(infoHashHex, ignoreCase = true)
////                    ) {
////                        result.complete(handle)
////                    }
////                }
////            }
////        }
////
////        sessionManager.addListener(listener)
////
////        try {
////            // This operation is asynchronous.
////            sessionManager.download(
////                torrentInfo,
////                saveDirectory,
////                null,
////                priorities,
////                null,
////                torrent_flags_t()
////            )
////
////            // Check again in case it was added immediately.
////            sessionManager.find(infoHash)?.let {
////                result.complete(it)
////            }
////
////            result.await()
////        } finally {
////            sessionManager.removeListener(listener)
////        }
////    }
//
//    private val sessionManager = SessionManager()
//
//
//    private var activeHandle: TorrentHandle? = null
//
////    Suppose MPV requests data covering pieces 10, 11 and 12.
////- The method checks piece 10.
////- It waits until piece 10 is complete.
////- It checks piece 11, then 12.
////- It returns when all three are available.
//
//    suspend fun waitForPieces(
//        pieces: List<Int>,
//        timeoutMillis: Long = 120_000L
//    ) = withContext(Dispatchers.IO) {
//
//        val handle = activeHandle
//            ?: throw IllegalStateException("No active torrent")
//
//        require(pieces.isNotEmpty()) {
//            "No pieces requested"
//        }
//
//        val torrentInfo = handle.torrentFile()
//            ?: throw IllegalStateException("Torrent metadata unavailable")
//
//        val uniquePieces = pieces.distinct()
//
//        // Validate and prioritize requested pieces.
//        uniquePieces.forEach { piece ->
//
//            require(piece in 0 until torrentInfo.numPieces()) {
//                "Invalid piece index: $piece"
//            }
//
//            handle.piecePriority(piece, Priority.SEVEN)
//        }
//
//        // Wait only for the requested pieces.
//        withTimeout(timeoutMillis) {
//
//            for (piece in uniquePieces) {
//
//                while (!handle.havePiece(piece)) {
//
//                    if (!handle.isValid) {
//                        throw IllegalStateException(
//                            "Torrent handle is invalid"
//                        )
//                    }
//
//                    delay(250)
//                }
//            }
//        }
//
//    }
//
//    suspend fun waitForFileRange(
//        fileOffset: Long,
//        byteCount: Long
//    ) {
//        val pieces = getPiecesForFileRange(
//            fileOffset = fileOffset,
//            byteCount = byteCount
//        )
//
//        waitForPieces(pieces)
//    }
//    private var activeFile: File? = null
//    private var activeTorrentInfo: TorrentInfo? = null
//    private var activeFileIndex: Int? = null
//
//    suspend fun startSelectedFile(
//        magnetLink: String,
//        fileIndex: Int,
//        saveDirectory: File
//    ): TorrentHandle = withContext(Dispatchers.IO) {
//
//        require(fileIndex >= 0) {
//            "Invalid file index"
//        }
//
//        saveDirectory.mkdirs()
//
//        val metadata = sessionManager.fetchMagnet(
//            magnetLink,
//            60,
//            metadataDirectory
//        ) ?: throw Exception("Torrent metadata unavailable")
//
//        val torrentInfo = TorrentInfo(metadata)
//        activeTorrentInfo = torrentInfo
//        activeFileIndex = fileIndex
//
//        require(fileIndex < torrentInfo.numFiles().toInt()) {
//            "Selected file does not exist"
//        }
//        val selectedFilePath = torrentInfo.files().filePath(fileIndex)
//        activeFile = File(saveDirectory, selectedFilePath)
//
//        val priorities = Priority.array(
//            Priority.IGNORE,
//            torrentInfo.numFiles().toInt()
//        )
//
//        priorities[fileIndex] = Priority.SEVEN
//
//        val handle = addTorrentAndAwaitHandle(
//            torrentInfo = torrentInfo,
//            saveDirectory = saveDirectory,
//            priorities = priorities
//        )
//
//        activeHandle = handle
//        handle
//    }
//
//    fun getSelectedFileSize(): Long {
//        val info = activeTorrentInfo
//            ?: throw IllegalStateException("Torrent metadata unavailable")
//
//        val index = activeFileIndex
//            ?: throw IllegalStateException("No selected file")
//
//        return info.files().fileSize(index)
//    }
//
//
////    if MPV requests bytes from 1 MB to 5 MB, the function identifies every torrent piece covering that range.
////It does not download anything yet. It only maps the requested bytes to piece indexes.
//
//    fun getPiecesForFileRange(
//        fileOffset: Long,
//        byteCount: Long
//    ): List<Int> {
//        val info = activeTorrentInfo
//            ?: throw IllegalStateException("Torrent metadata is unavailable")
//
//        val index = activeFileIndex
//            ?: throw IllegalStateException("No selected file")
//
//        val fileSize = info.files().fileSize(index)
//
//        require(fileOffset >= 0L && byteCount > 0L) {
//            "Invalid byte range"
//        }
//
//        require(fileOffset <= fileSize - byteCount) {
//            "Requested range exceeds file size"
//        }
//
//        val pieces = linkedSetOf<Int>()
//
//        var currentOffset = fileOffset
//        var remaining = byteCount
//
//        while (remaining > 0L) {
//            // Map the next byte in the selected file to its torrent piece.
//            val request = info.mapFile(index, currentOffset, 1)
//
//            val pieceIndex = request.piece()
//            val offsetInPiece = request.start()
//
//            require(pieceIndex in 0 until info.numPieces()) {
//                "Invalid torrent piece index"
//            }
//
//            pieces.add(pieceIndex)
//
//            // Find how many bytes remain in this piece.
//            val bytesUntilPieceEnd =
//                info.pieceLength().toLong() - offsetInPiece
//
//            val chunkSize = minOf(remaining, bytesUntilPieceEnd)
//
//            currentOffset += chunkSize
//            remaining -= chunkSize
//        }
//
//        return pieces.toList()
//    }
//
//
//    suspend fun waitForDownloadAndStartServer(): String =
//        withContext(Dispatchers.IO) {
//
//            val handle = activeHandle
//                ?: throw IllegalStateException("No active torrent")
//
//            val file = activeFile
//                ?: throw IllegalStateException("No selected file")
//
//            val torrentInfo = activeTorrentInfo
//                ?: throw IllegalStateException("Torrent metadata unavailable")
//
//            val fileIndex = activeFileIndex
//                ?: throw IllegalStateException("No selected file index")
//
//            val fileSize = torrentInfo.files().fileSize(fileIndex)
//
//            httpServer.start(
//                videoFile = file,
//                totalFileSize = fileSize,
//                waitForRange = { offset, length ->
//                    waitForFileRange(offset, length)
//                }
//            )
//        }
//
//    private val metadataDirectory =
//        File(context.cacheDir, "torrent-metadata").apply {
//            mkdirs()
//        }
//
//    init {
//        sessionManager.start()
//    }
//
//    suspend fun fetchMetadata(
//        magnetLink: String
//    ): List<TorrentFile> = withContext(Dispatchers.IO) {
//
//        require(magnetLink.startsWith("magnet:?")) {
//            "Invalid magnet link"
//        }
//
//        val metadata = sessionManager.fetchMagnet(
//            magnetLink,
//            60,
//            metadataDirectory
//        ) ?: throw Exception("Could not retrieve torrent metadata")
//
//        val torrentInfo = TorrentInfo(metadata)
//        val files = torrentInfo.files()
//
//        (0 until files.numFiles().toInt()).map { index ->
//            TorrentFile(
//                index = index,
//                name = files.fileName(index),
//                size = files.fileSize(index)
//            )
//        }
//    }
//
////    suspend fun close() = withContext(Dispatchers.IO) {
////        sessionManager.stop()
////    }
//}




//chatgpt cleanup code


package com.example.kubrick.data.model.streaming

import android.content.Context
import android.util.Log
import com.frostwire.jlibtorrent.AlertListener
import com.frostwire.jlibtorrent.Priority
import com.frostwire.jlibtorrent.SessionManager
import com.frostwire.jlibtorrent.TorrentHandle
import com.frostwire.jlibtorrent.TorrentInfo
import com.frostwire.jlibtorrent.alerts.AddTorrentAlert
import com.frostwire.jlibtorrent.alerts.Alert
import com.frostwire.jlibtorrent.alerts.AlertType
import com.frostwire.jlibtorrent.swig.torrent_flags_t
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

data class TorrentFile(
    val index: Int,
    val name: String,
    val size: Long
)

class TorrentManager(context: Context) {

    private val sessionManager = SessionManager()

    private val httpServer = LocalHttpServer()

    private val metadataDirectory =
        File(context.cacheDir, "torrent-metadata").apply {
            mkdirs()
        }

    private var activeHandle: TorrentHandle? = null
    private var activeFile: File? = null
    private var activeTorrentInfo: TorrentInfo? = null
    private var activeFileIndex: Int? = null

    init {
        sessionManager.start()
    }

    // ---------------------------------------------------------
    // ADD TORRENT AND GET VALID HANDLE
    // ---------------------------------------------------------


    private suspend fun addTorrentAndAwaitHandle(
        torrentInfo: TorrentInfo,
        saveDirectory: File,
        priorities: Array<Priority>
    ): TorrentHandle = withContext(Dispatchers.IO) {

        val infoHash = torrentInfo.infoHashV1()

        sessionManager.download(
            torrentInfo,
            saveDirectory,
            null,
            priorities,
            null,
            torrent_flags_t()
        )

        val deadline = System.currentTimeMillis() + 30_000L

        while (System.currentTimeMillis() < deadline) {

            val handle = sessionManager.find(infoHash)

            if (handle != null) {
                android.util.Log.d(
                    "TorrentManager",
                    "Found torrent handle through SessionManager"
                )

                return@withContext handle
            }

            delay(250L)
        }

        throw IllegalStateException(
            "Could not obtain torrent handle from SessionManager"
        )
    }


    // ---------------------------------------------------------
    // START SELECTED TORRENT FILE
    // ---------------------------------------------------------

    suspend fun startSelectedFile(
        magnetLink: String,
        fileIndex: Int,
        saveDirectory: File
    ): TorrentHandle = withContext(Dispatchers.IO) {

        require(fileIndex >= 0) {
            "Invalid file index"
        }

        require(magnetLink.startsWith("magnet:?")) {
            "Invalid magnet link"
        }

        saveDirectory.mkdirs()

        // Fetch torrent metadata.
        val metadata = sessionManager.fetchMagnet(
            magnetLink,
            60,
            metadataDirectory
        ) ?: throw Exception("Torrent metadata unavailable")

        val torrentInfo = TorrentInfo(metadata)

        require(fileIndex < torrentInfo.numFiles()) {
            "Selected file does not exist"
        }

        activeTorrentInfo = torrentInfo
        activeFileIndex = fileIndex

        // Get selected file path.
        val selectedFilePath = torrentInfo.files().filePath(fileIndex)

        activeFile = File(saveDirectory, selectedFilePath).apply {
            parentFile?.mkdirs()
        }

        // Ignore every file except the selected one.
        val priorities = Priority.array(
            Priority.IGNORE,
            torrentInfo.numFiles()
        )

        priorities[fileIndex] = Priority.SEVEN

        // Add torrent to session.
        val handle = addTorrentAndAwaitHandle(
            torrentInfo = torrentInfo,
            saveDirectory = saveDirectory,
            priorities = priorities
        )

        if (!handle.isValid) {
            throw IllegalStateException("Torrent handle is invalid")
        }

        activeHandle = handle

        handle
    }

    // ---------------------------------------------------------
    // MAP FILE RANGE TO TORRENT PIECES
    // ---------------------------------------------------------

    fun getPiecesForFileRange(
        fileOffset: Long,
        byteCount: Long
    ): List<Int> {

        val info = activeTorrentInfo
            ?: throw IllegalStateException(
                "Torrent metadata is unavailable"
            )

        val index = activeFileIndex
            ?: throw IllegalStateException(
                "No selected file"
            )

        val fileSize = info.files().fileSize(index)

        require(
            fileOffset >= 0L &&
                    byteCount > 0L &&
                    byteCount <= fileSize &&
                    fileOffset <= fileSize - byteCount
        ) {
            "Invalid byte range"
        }

        val pieces = linkedSetOf<Int>()

        var currentOffset = fileOffset
        var remaining = byteCount

        while (remaining > 0L) {

            // Map the next byte to its torrent piece.
            val request = info.mapFile(
                index,
                currentOffset,
                1
            )

            val pieceIndex = request.piece()
            val offsetInPiece = request.start()

            require(pieceIndex in 0 until info.numPieces()) {
                "Invalid torrent piece index"
            }

            pieces.add(pieceIndex)

            // Calculate remaining bytes in this piece.
            val bytesUntilPieceEnd =
                info.pieceLength().toLong() - offsetInPiece

            require(bytesUntilPieceEnd > 0L) {
                "Invalid piece boundary"
            }

            val chunkSize = minOf(
                remaining,
                bytesUntilPieceEnd
            )

            currentOffset += chunkSize
            remaining -= chunkSize
        }

        return pieces.toList()
    }



    // ---------------------------------------------------------
    // WAIT FOR REQUESTED TORRENT PIECES
    // ---------------------------------------------------------

    suspend fun waitForPieces(
        pieces: List<Int>,
        timeoutMillis: Long = 120_000L
    ) = withContext(Dispatchers.IO) {

        val handle = activeHandle
            ?: throw IllegalStateException("No active torrent")

        val torrentInfo = activeTorrentInfo
            ?: throw IllegalStateException("Torrent metadata unavailable")

        require(pieces.isNotEmpty()) {
            "No pieces requested"
        }

        val uniquePieces = pieces.distinct()

        android.util.Log.d("TorrentManager", "WAIT START: $uniquePieces")

        uniquePieces.forEach { piece ->

            require(piece in 0 until torrentInfo.numPieces())

            android.util.Log.d("TorrentManager", "Before isValid: $piece")
            val valid = handle.isValid
            android.util.Log.d("TorrentManager", "After isValid: $valid")

            if (!valid) {
                throw IllegalStateException("Invalid torrent handle")
            }

            android.util.Log.d("TorrentManager", "Before piecePriority: $piece")
            handle.piecePriority(piece, Priority.SEVEN)
            android.util.Log.d("TorrentManager", "After piecePriority: $piece")
            val status = handle.status()

            Log.d("TorrentManager", "Torrent valid: ${handle.isValid}")
            Log.d("TorrentManager", "Torrent state: ${status.state()}")
            Log.d("TorrentManager", "Progress: ${status.progress()}")
            Log.d("TorrentManager", "Peers: ${status.numPeers()}")
            Log.d("TorrentManager", "Seeds: ${status.numSeeds()}")
        }

        withTimeout(timeoutMillis) {

            // Wait until libtorrent finishes checking existing files
            while (true) {
                val status = handle.status()

                Log.d(
                    "TorrentManager",
                    "CHECK: State=${status.state()}, " +
                            "Progress=${status.progress()}, " +
                            "Peers=${status.numPeers()}, " +
                            "Seeds=${status.numSeeds()}"
                )

                if (status.state().toString() != "CHECKING_FILES") {
                    break
                }

                delay(1000L)
            }

            withTimeout(timeoutMillis) {
                for (piece in uniquePieces) {

                    val downloaded = handle.havePiece(piece)
                    val status = handle.status()

                    Log.d(
                        "TorrentManager",
                        "Piece=$piece, Have=$downloaded, " +
                                "Progress=${status.progress()}, " +
                                "Rate=${status.downloadRate()} B/s"
                    )

                    if (downloaded) continue

                    delay(250L)
                }
            }
        }
    }

    // ---------------------------------------------------------
    // WAIT FOR A SPECIFIC FILE RANGE
    // ---------------------------------------------------------

    suspend fun waitForFileRange(
        fileOffset: Long,
        byteCount: Long
    ) {

        val pieces = getPiecesForFileRange(
            fileOffset = fileOffset,
            byteCount = byteCount
        )

        waitForPieces(pieces)
    }

    // ---------------------------------------------------------
    // START LOCAL HTTP SERVER
    // ---------------------------------------------------------

    suspend fun waitForDownloadAndStartServer(): String =
        withContext(Dispatchers.IO) {

            if (activeHandle?.isValid != true) {
                throw IllegalStateException(
                    "No valid active torrent"
                )
            }

            val file = activeFile
                ?: throw IllegalStateException(
                    "No selected file"
                )

            val torrentInfo = activeTorrentInfo
                ?: throw IllegalStateException(
                    "Torrent metadata unavailable"
                )

            val fileIndex = activeFileIndex
                ?: throw IllegalStateException(
                    "No selected file index"
                )

            val fileSize = torrentInfo.files().fileSize(fileIndex)

            if (fileSize <= 0L) {
                throw IllegalStateException(
                    "Selected file is empty"
                )
            }

            httpServer.start(
                videoFile = file,
                totalFileSize = fileSize,
                waitForRange = { offset, length ->
                    waitForFileRange(offset, length)
                }
            )
        }

    // ---------------------------------------------------------
    // STOP LOCAL HTTP SERVER
    // ---------------------------------------------------------

    fun stopLocalServer() {
        httpServer.stop()
    }
}

