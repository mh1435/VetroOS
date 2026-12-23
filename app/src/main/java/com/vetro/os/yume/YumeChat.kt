package com.vetro.os.yume

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Saved locally on device. Keys never leave the phone except to your own Yume server. */
object YumePrefs {
    private const val FILE = "yume_prefs"
    fun serverUrl(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("server", "") ?: ""
    fun apiKey(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("key", "") ?: ""
    fun save(ctx: Context, server: String, key: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("server", server.trim().trimEnd('/'))
            .putString("key", key.trim())
            .apply()
    }
}

data class YumeMsg(val role: String, val text: String)

/** Calls Yume server /api/chat (OpenAI-compatible body). No extra deps. */
object YumeClient {
    private const val MODEL = "llama-3.1-8b-instant"

    suspend fun chat(serverUrl: String, apiKey: String, history: List<YumeMsg>): String =
        withContext(Dispatchers.IO) {
            val messages = JSONArray()
            history.forEach {
                messages.put(JSONObject().put("role", it.role).put("content", it.text))
            }
            val body = JSONObject()
                .put("model", MODEL)
                .put("messages", messages)
                .put("max_tokens", 512)
                .toString()

            val conn = (URL("$serverUrl/api/chat").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 10_000
                readTimeout = 35_000
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
            try {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val raw = (if (code < 400) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code >= 400) {
                    val msg = runCatching { JSONObject(raw).getJSONObject("error").getString("message") }
                        .getOrDefault("Request failed ($code)")
                    throw IllegalStateException(msg)
                }
                JSONObject(raw).getJSONArray("choices")
                    .getJSONObject(0).getJSONObject("message").getString("content").trim()
            } finally {
                conn.disconnect()
            }
        }
}

@Composable
fun YumeScreen(onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var server by remember { mutableStateOf(YumePrefs.serverUrl(ctx)) }
    var key by remember { mutableStateOf(YumePrefs.apiKey(ctx)) }
    var showSettings by remember { mutableStateOf(server.isBlank()) }

    val messages = remember { mutableStateListOf<YumeMsg>() }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || sending) return
        input = ""
        error = null
        messages.add(YumeMsg("user", text))
        sending = true
        scope.launch {
            try {
                val reply = YumeClient.chat(server, key, messages.toList())
                messages.add(YumeMsg("assistant", reply))
            } catch (e: Exception) {
                error = e.message ?: "Yume unreachable"
            } finally {
                sending = false
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
    Surface(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Text("Yume", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { showSettings = !showSettings }) { Text("Setup") }
        }

        if (showSettings) {
            OutlinedTextField(
                value = server, onValueChange = { server = it },
                label = { Text("Yume server URL (https://...)") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = key, onValueChange = { key = it },
                label = { Text("Groq API key") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                YumePrefs.save(ctx, server, key)
                server = server.trim().trimEnd('/')
                showSettings = false
            }) { Text("Save") }
            Spacer(Modifier.height(12.dp))
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { m ->
                val mine = m.role == "user"
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 2.dp,
                        color = if (mine) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(m.text, Modifier.padding(12.dp))
                    }
                }
            }
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                placeholder = { Text(if (sending) "Yume is thinking…" else "Ask Yume") },
                modifier = Modifier.weight(1f),
                maxLines = 4
            )
            Spacer(Modifier.height(0.dp))
            Button(onClick = { send() }, enabled = !sending && input.isNotBlank(),
                modifier = Modifier.padding(start = 8.dp)) { Text("Send") }
        }
    }
    }
    }
}
