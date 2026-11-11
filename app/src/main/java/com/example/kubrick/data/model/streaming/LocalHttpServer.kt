
package com.example.kubrick.data.model.streaming

import android.util.Log
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class LocalHttpServer {

    private var serverSocket: ServerSocket? = null
    private val executor = Executors.newCachedThreadPool()

    @Volatile
    private var running = false

    companion object {
        private const val TAG = "LocalHttpServer"
        private const val CHUNK_SIZE = 256 * 1024
    }

    fun start(
        videoFile: File,
        totalFileSize: Long,
        waitForRange: suspend (Long, Long) -> Unit
    ): String {

        require(totalFileSize > 0L) {
            "Invalid video file size"
        }

        if (running) {
            stop()
        }

        val socket = ServerSocket(
            0,
            10,
            InetAddress.getByName("127.0.0.1")
        )

        serverSocket = socket
        running = true

        executor.execute {
            while (running) {
                try {
                    val client = socket.accept()

                    executor.execute {
                        handleClient(
                            client,
                            videoFile,
                            totalFileSize,
                            waitForRange
                        )
                    }

                } catch (e: Exception) {
                    if (!running) break
                    Log.e(TAG, "Accept error", e)
                }
            }
        }

        return "http://127.0.0.1:${socket.localPort}/video"
    }

    private fun handleClient(
        socket: Socket,
        file: File,
        totalFileSize: Long,
        waitForRange: suspend (Long, Long) -> Unit
    ) {

        socket.use { client ->

            try {
                client.soTimeout = 10_000

                val reader = BufferedReader(
                    InputStreamReader(
                        client.getInputStream(),
                        StandardCharsets.US_ASCII
                    )
                )

                val request = reader.readLine() ?: return
                val parts = request.split(" ")

                if (parts.size < 2) return

                val method = parts[0]
                val headers = mutableMapOf<String, String>()

                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break

                    val separator = line.indexOf(':')

                    if (separator > 0) {
                        headers[
                            line.substring(0, separator).trim().lowercase()
                        ] = line.substring(separator + 1).trim()
                    }
                }

                if (method != "GET" && method != "HEAD") {
                    sendResponse(client, 405, "Method Not Allowed")
                    return
                }

                val fileLength = totalFileSize

                var start = 0L
                var end = fileLength - 1
                var status = "200 OK"

                // Parse HTTP Range header.
                val range = headers["range"]

                if (range != null) {

                    if (!range.startsWith("bytes=")) {
                        sendResponse(client, 416, "Invalid Range")
                        return
                    }

                    try {
                        val value = range.removePrefix("bytes=")
                        val values = value.split("-", limit = 2)

                        if (values.size != 2) {
                            sendResponse(client, 416, "Invalid Range")
                            return
                        }

                        if (values[0].isEmpty()) {

                            val suffixLength = values[1].toLong()

                            if (suffixLength <= 0L) {
                                sendResponse(client, 416, "Invalid Range")
                                return
                            }

                            start = (fileLength - suffixLength).coerceAtLeast(0L)

                        } else {

                            start = values[0].toLong()

                            if (values[1].isNotEmpty()) {
                                end = values[1].toLong()
                            }
                        }

                        if (start >= fileLength || end < start) {
                            sendResponse(client, 416, "Invalid Range")
                            return
                        }

                        end = end.coerceAtMost(fileLength - 1)
                        status = "206 Partial Content"

                    } catch (e: Exception) {
                        sendResponse(client, 416, "Invalid Range")
                        return
                    }
                }

                val contentLength = end - start + 1

                // HEAD requests only return headers.
                if (method == "HEAD") {
                    sendHeaders(
                        client,
                        status,
                        contentLength,
                        start,
                        end,
                        fileLength,
                        file
                    )
                    return
                }

                // Load the first chunk BEFORE sending HTTP headers.
                // This allows us to return 504 if the first chunk times out.
                val firstChunkSize = minOf(
                    CHUNK_SIZE.toLong(),
                    contentLength
                ).toInt()

                val firstChunk = try {
                    loadChunk(
                        file,
                        start,
                        firstChunkSize,
                        waitForRange
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Could not load first chunk", e)
                    sendResponse(client, 504, "Gateway Timeout")
                    return
                }

                val output = BufferedOutputStream(
                    client.getOutputStream()
                )

                // Send response headers.
                sendHeaders(
                    output,
                    status,
                    contentLength,
                    start,
                    end,
                    fileLength,
                    file
                )

                // Send first chunk.
                output.write(firstChunk)
                output.flush()

                var currentOffset = start + firstChunkSize
                var remaining = contentLength - firstChunkSize

                Log.d(
                    TAG,
                    "Streaming started: offset=$start, length=$contentLength"
                )

                // Progressively load and send remaining chunks.
                while (remaining > 0L) {

                    val chunkSize = minOf(
                        CHUNK_SIZE.toLong(),
                        remaining
                    ).toInt()

                    val chunk = loadChunk(
                        file,
                        currentOffset,
                        chunkSize,
                        waitForRange
                    )

                    output.write(chunk)
                    output.flush()

                    currentOffset += chunkSize
                    remaining -= chunkSize

                    Log.d(
                        TAG,
                        "Chunk sent: offset=$currentOffset, remaining=$remaining"
                    )
                }

                Log.d(TAG, "HTTP request completed")

            } catch (e: Exception) {
                // MPV may disconnect when seeking or changing playback.
                Log.e(TAG, "Client connection ended", e)
            }
        }
    }

    private fun loadChunk(
        file: File,
        offset: Long,
        length: Int,
        waitForRange: suspend (Long, Long) -> Unit
    ): ByteArray {

        // Wait only for torrent pieces needed by this chunk.
        runBlocking(Dispatchers.IO) {
            waitForRange(offset, length.toLong())
        }

        if (!file.exists()) {
            throw IllegalStateException("Video file does not exist")
        }

        // Read exactly the requested bytes after they are available.
        val buffer = ByteArray(length)

        RandomAccessFile(file, "r").use { input ->
            input.seek(offset)
            input.readFully(buffer)
        }

        return buffer
    }

    private fun sendHeaders(
        socket: Socket,
        status: String,
        contentLength: Long,
        start: Long,
        end: Long,
        fileLength: Long,
        file: File
    ) {
        val output = BufferedOutputStream(socket.getOutputStream())

        sendHeaders(
            output,
            status,
            contentLength,
            start,
            end,
            fileLength,
            file
        )

        output.flush()
    }

    private fun sendHeaders(
        output: BufferedOutputStream,
        status: String,
        contentLength: Long,
        start: Long,
        end: Long,
        fileLength: Long,
        file: File
    ) {

        val extension = file.extension.lowercase()

        val contentType = when (extension) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            "ts" -> "video/mp2t"
            "mpg", "mpeg" -> "video/mpeg"
            else -> "application/octet-stream"
        }

        val responseHeaders = buildString {

            append("HTTP/1.1 $status\r\n")
            append("Content-Type: $contentType\r\n")
            append("Accept-Ranges: bytes\r\n")
            append("Content-Length: $contentLength\r\n")

            if (status.startsWith("206")) {
                append("Content-Range: bytes $start-$end/$fileLength\r\n")
            }

            append("Connection: close\r\n")
            append("\r\n")
        }

        output.write(
            responseHeaders.toByteArray(StandardCharsets.US_ASCII)
        )
    }

    private fun sendResponse(
        socket: Socket,
        code: Int,
        message: String
    ) {

        val body = message.toByteArray(StandardCharsets.UTF_8)

        val response = buildString {

            append("HTTP/1.1 $code $message\r\n")
            append("Content-Type: text/plain\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }

        socket.getOutputStream().use { output ->
            output.write(
                response.toByteArray(StandardCharsets.US_ASCII)
            )
            output.write(body)
            output.flush()
        }
    }

    fun stop() {

        running = false

        try {
            serverSocket?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing server", e)
        }

        serverSocket = null
    }
}
