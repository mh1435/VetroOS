package com.vetro.os.drop

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.util.UUID
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

data class DropSharedFile(
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long
)

object VetroDropState {
    private val _activeUrl = MutableStateFlow<String?>(null)
    val activeUrl: StateFlow<String?> = _activeUrl

    private val _statusText = MutableStateFlow("Pick a file to start Tap-to-Share")
    val statusText: StateFlow<String> = _statusText

    private val _sharedFile = MutableStateFlow<DropSharedFile?>(null)
    val sharedFile: StateFlow<DropSharedFile?> = _sharedFile

    private val _receivedCount = MutableStateFlow(0)
    val receivedCount: StateFlow<Int> = _receivedCount

    private val _pulseTrigger = MutableStateFlow(0)
    val pulseTrigger: StateFlow<Int> = _pulseTrigger

    fun setActiveUrl(url: String?) { _activeUrl.value = url }
    fun setStatus(text: String) { _statusText.value = text }
    fun setSharedFile(file: DropSharedFile?) { _sharedFile.value = file }
    fun markActivity(text: String) {
        _statusText.value = text
        _pulseTrigger.value += 1
    }
    fun incrementReceived(fileName: String) {
        _receivedCount.value += 1
        markActivity("Received \"$fileName\" from iPhone")
    }
    fun reset() {
        _activeUrl.value = null
        _sharedFile.value = null
        _statusText.value = "Pick a file to start Tap-to-Share"
    }
}

class VetroDropServer(private val context: Context) {
    private var serverSocket: ServerSocket? = null
    private var executor: ExecutorService? = null
    @Volatile private var running = false
    private var token: String = UUID.randomUUID().toString().take(8)
    private var currentFile: DropSharedFile? = null

    fun start(file: DropSharedFile? = null): String? {
        stop()
        currentFile = file
        VetroDropState.setSharedFile(file)
        token = UUID.randomUUID().toString().take(8)

        val ip = findLocalIpv4() ?: run {
            VetroDropState.setStatus("Connect to Wi-Fi or turn on Hotspot")
            return null
        }

        val socket = try {
            ServerSocket(8088)
        } catch (_: Exception) {
            runCatching { ServerSocket(0) }.getOrNull()
        } ?: run {
            VetroDropState.setStatus("Could not start local server")
            return null
        }

        serverSocket = socket
        running = true
        val url = "http://$ip:${socket.localPort}/d/$token"
        VetroDropState.setActiveUrl(url)
        VetroDropState.setStatus(
            if (file != null) "Ready — tap top of iPhone or scan QR"
            else "Ready — iPhone can send files to you"
        )

        val pool = Executors.newCachedThreadPool()
        executor = pool
        pool.execute {
            while (running && !socket.isClosed) {
                try {
                    val client = socket.accept()
                    pool.execute { handleClient(client) }
                } catch (_: Exception) {
                    if (running) running = false
                }
            }
        }
        return url
    }

    fun updateFile(file: DropSharedFile?) {
        currentFile = file
        VetroDropState.setSharedFile(file)
        if (file != null && VetroDropState.activeUrl.value != null) {
            VetroDropState.markActivity("Ready — tap top of iPhone or scan QR")
        }
    }

    fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { executor?.shutdownNow() }
        executor = null
        VetroDropState.reset()
    }

    private fun handleClient(socket: Socket) {
        socket.use { s ->
            s.soTimeout = 30_000
            val input = BufferedInputStream(s.getInputStream())
            val output = BufferedOutputStream(s.getOutputStream())

            val requestLine = readLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0]
            val rawPath = parts[1].substringBefore("?")

            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = readLine(input) ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
                }
            }

            when {
                method == "GET" && (rawPath == "/" || rawPath == "/d/$token") -> {
                    VetroDropState.markActivity("iPhone opened VetroDrop!")
                    val html = buildLandingHtml(currentFile, token)
                    val bytes = html.toByteArray(Charsets.UTF_8)
                    writeHeader(output, "200 OK", "text/html; charset=utf-8", bytes.size.toLong())
                    output.write(bytes)
                    output.flush()
                }
                method == "GET" && rawPath == "/file/$token" -> {
                    val file = currentFile
                    if (file == null) {
                        sendSimple(output, "404 Not Found", "No file selected.")
                        return
                    }
                    VetroDropState.markActivity("Sending \"${file.name}\"…")
                    val safeName = file.name.replace("\"", "").replace("\n", "")
                    val size = if (file.sizeBytes > 0) file.sizeBytes else -1L
                    val sb = StringBuilder()
                    sb.append("HTTP/1.1 200 OK\r\n")
                    sb.append("Content-Type: ${file.mimeType}\r\n")
                    sb.append("Content-Disposition: attachment; filename=\"$safeName\"\r\n")
                    if (size >= 0) sb.append("Content-Length: $size\r\n")
                    sb.append("Connection: close\r\n\r\n")
                    output.write(sb.toString().toByteArray(Charsets.UTF_8))

                    runCatching {
                        context.contentResolver.openInputStream(file.uri)?.use { stream ->
                            val buf = ByteArray(16 * 1024)
                            while (true) {
                                val read = stream.read(buf)
                                if (read <= 0) break
                                output.write(buf, 0, read)
                            }
                        }
                        output.flush()
                        VetroDropState.markActivity("Sent \"${file.name}\" to iPhone!")
                    }.onFailure {
                        VetroDropState.markActivity("Transfer interrupted")
                    }
                }
                method == "POST" && rawPath.startsWith("/upload") -> {
                    val length = headers["content-length"]?.toLongOrNull() ?: 0L
                    val rawName = rawPath.substringAfter("/upload/", "iphone_drop_${System.currentTimeMillis()}.bin")
                    val decodedName = runCatching { URLDecoder.decode(rawName, "UTF-8") }.getOrDefault(rawName)
                        .replace("/", "_").replace("\\", "_").ifBlank { "iphone_file.bin" }
                    val contentType = headers["content-type"] ?: "application/octet-stream"
                    if (length <= 0 || length > 250L * 1024L * 1024L) {
                        sendSimple(output, "400 Bad Request", "Invalid file size.")
                        return
                    }
                    val saved = saveIncomingStream(decodedName, contentType, input, length)
                    if (saved) {
                        VetroDropState.incrementReceived(decodedName)
                        sendSimple(output, "200 OK", "Saved to Downloads/VetroDrop!")
                    } else {
                        sendSimple(output, "500 Internal Server Error", "Could not save file.")
                    }
                }
                else -> sendSimple(output, "404 Not Found", "VetroDrop link expired.")
            }
        }
    }

    private fun saveIncomingStream(name: String, mime: String, input: InputStream, length: Long): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/VetroDrop")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    copyExact(input, out, length)
                }
                true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "VetroDrop")
                dir.mkdirs()
                FileOutputStream(File(dir, name)).use { out ->
                    copyExact(input, out, length)
                }
                true
            }
        }.getOrDefault(false)
    }

    private fun copyExact(input: InputStream, out: java.io.OutputStream, total: Long) {
        val buf = ByteArray(16 * 1024)
        var remaining = total
        while (remaining > 0) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val read = input.read(buf, 0, toRead)
            if (read <= 0) break
            out.write(buf, 0, read)
            remaining -= read
        }
        out.flush()
    }

    private fun writeHeader(out: BufferedOutputStream, status: String, type: String, length: Long) {
        val h = "HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: $length\r\nConnection: close\r\n\r\n"
        out.write(h.toByteArray(Charsets.UTF_8))
    }

    private fun sendSimple(out: BufferedOutputStream, status: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        writeHeader(out, status, "text/plain; charset=utf-8", bytes.size.toLong())
        out.write(bytes)
        out.flush()
    }

    private fun readLine(input: InputStream): String? {
        val baos = ByteArrayOutputStream()
        var prev = -1
        while (true) {
            val b = input.read()
            if (b == -1) {
                if (baos.size() == 0) return null
                break
            }
            if (b == '\n'.code) break
            if (b != '\r'.code) baos.write(b)
            prev = b
        }
        return baos.toString("UTF-8")
    }

    private fun buildLandingHtml(file: DropSharedFile?, tok: String): String {
        val fileSection = if (file != null) {
            val safeName = file.name.replace("<", "&lt;").replace(">", "&gt;")
            val sizeLabel = formatBytes(file.sizeBytes)
            """
            <div class="file">
              <div class="fname">$safeName</div>
              <div class="fmeta">$sizeLabel · Ready to save</div>
              <a class="btn primary" href="/file/$tok">Save to iPhone</a>
            </div>
            """.trimIndent()
        } else {
            """<div class="fmeta" style="margin:12px 0 18px;">No file selected on Android yet — you can still send one back below.</div>"""
        }

        return """
        <!doctype html>
        <html lang="en"><head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
        <title>VetroDrop</title>
        <style>
          *{box-sizing:border-box;font-family:-apple-system,BlinkMacSystemFont,sans-serif;}
          body{margin:0;min-height:100vh;background:#07080D;color:#fff;display:flex;align-items:center;justify-content:center;padding:24px;
            background-image:radial-gradient(circle at 50% -10%,rgba(56,189,248,.48),transparent 42%),radial-gradient(circle at 18% 12%,rgba(168,85,247,.38),transparent 40%),radial-gradient(circle at 84% 10%,rgba(244,63,94,.34),transparent 36%);}
          .card{width:100%;max-width:380px;background:rgba(28,30,38,.78);border:1px solid rgba(255,255,255,.18);border-radius:30px;padding:26px;backdrop-filter:blur(26px);text-align:center;box-shadow:0 24px 60px rgba(0,0,0,.55);}
          .ring{width:64px;height:64px;margin:0 auto 14px;border-radius:50%;background:linear-gradient(135deg,#38BDF8,#0A84FF,#A855F7,#F43F5E);display:flex;align-items:center;justify-content:center;font-size:28px;box-shadow:0 0 36px rgba(56,189,248,.55);}
          h1{margin:0 0 4px;font-size:22px;font-weight:700;letter-spacing:-.02em;}
          .sub{color:rgba(255,255,255,.65);font-size:13px;margin-bottom:20px;}
          .file{background:rgba(255,255,255,.07);border:1px solid rgba(255,255,255,.12);border-radius:20px;padding:16px;margin-bottom:16px;}
          .fname{font-size:15px;font-weight:600;word-break:break-word;margin-bottom:4px;}
          .fmeta{font-size:12px;color:rgba(255,255,255,.62);margin-bottom:14px;}
          .btn{display:block;width:100%;border:0;border-radius:999px;padding:13px 16px;font-size:15px;font-weight:600;text-decoration:none;cursor:pointer;margin-top:8px;}
          .primary{background:linear-gradient(90deg,#0A84FF,#38BDF8);color:#fff;}
          .ghost{background:rgba(255,255,255,.12);color:#fff;border:1px solid rgba(255,255,255,.16);}
          #msg{margin-top:10px;font-size:12px;color:#7DD3FC;min-height:16px;}
        </style></head>
        <body>
          <div class="card">
            <div class="ring">✦</div>
            <h1>VetroDrop</h1>
            <div class="sub">Direct local Wi-Fi transfer · zero cloud</div>
            $fileSection
            <input id="pick" type="file" style="display:none">
            <button class="btn ghost" onclick="document.getElementById('pick').click()">Send a File Back to Android</button>
            <div id="msg"></div>
          </div>
          <script>
            document.getElementById('pick').addEventListener('change', async (e) => {
              const f = e.target.files[0]; if (!f) return;
              const msg = document.getElementById('msg');
              msg.textContent = 'Sending ' + f.name + '...';
              try {
                const res = await fetch('/upload/' + encodeURIComponent(f.name), {
                  method: 'POST', headers: {'Content-Type': f.type || 'application/octet-stream'}, body: f
                });
                msg.textContent = res.ok ? 'Sent! Saved in Downloads/VetroDrop' : 'Upload failed';
              } catch { msg.textContent = 'Connection error'; }
            });
          </script>
        </body></html>
        """.trimIndent()
    }
}

fun querySharedFileInfo(context: Context, uri: Uri): DropSharedFile {
    var name = "shared_file"
    var size = -1L
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val si = c.getColumnIndex(OpenableColumns.SIZE)
                if (ni >= 0 && !c.isNull(ni)) name = c.getString(ni)
                if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
            }
        }
    }
    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
    return DropSharedFile(uri = uri, name = name, mimeType = mime, sizeBytes = size)
}

fun findLocalIpv4(): String? {
    return runCatching {
        val list = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        val preferred = list.filter { it.isUp && !it.isLoopback && !it.isVirtual }
        val candidates = mutableListOf<String>()
        for (iface in preferred) {
            for (addr in iface.inetAddresses.toList()) {
                if (addr is Inet4Address && !addr.isLoopbackAddress) {
                    val ip = addr.hostAddress ?: continue
                    if (iface.name.contains("wlan", true) || iface.name.contains("ap", true) || iface.name.contains("swlan", true)) {
                        return ip
                    }
                    candidates.add(ip)
                }
            }
        }
        candidates.firstOrNull { it.startsWith("192.168.") || it.startsWith("10.") || it.startsWith("172.") }
    }.getOrNull()
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "Unknown size"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.1f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}
