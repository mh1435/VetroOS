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

/** Stored in app-private preferences; the provider key is sent only to the configured Yume server. */
object YumePrefs {
    private const val FILE = "yume_prefs"
    fun serverUrl(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("server", "http://127.0.0.1:3000") ?: "http://127.0.0.1:3000"
    fun apiKey(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("key", "") ?: ""
    fun provider(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("provider", "groq") ?: "groq"
    fun save(ctx: Context, server: String, key: String, provider: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("server", server.trim().trimEnd('/'))
            .putString("key", key.trim())
            .putString("provider", provider)
            .apply()
    }
    fun loadMessages(ctx: Context): List<YumeMsg> = runCatching {
        val json = JSONArray(ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("history", "[]"))
        (0 until json.length()).mapNotNull { i ->
            val item = json.optJSONObject(i) ?: return@mapNotNull null
            val role = item.optString("role")
            val text = item.optString("text")
            if (role !in setOf("user", "assistant") || text.isBlank()) null else YumeMsg(role, text)
        }
    }.getOrDefault(emptyList())
    fun saveMessages(ctx: Context, messages: List<YumeMsg>) {
        val json = JSONArray()
        messages.takeLast(40).forEach { json.put(JSONObject().put("role", it.role).put("text", it.text)) }
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("history", json.toString()).apply()
    }
}

data class YumeMsg(val role: String, val text: String)

/** Calls Yume server /api/chat (OpenAI-compatible body). No extra deps. */
object YumeClient {
    suspend fun chat(serverUrl: String, apiKey: String, history: List<YumeMsg>, provider: String): String =
        withContext(Dispatchers.IO) {
            require(serverUrl.startsWith("https://") || serverUrl.startsWith("http://127.0.0.1") || serverUrl.startsWith("http://localhost")) { "Enter an HTTPS server URL or run the Yume server locally at 127.0.0.1:3000." }
            require(apiKey.isNotBlank()) { "Add your Groq or Hugging Face API key in Yume Setup." }
            val messages = JSONArray()
            messages.put(JSONObject().put("role", "system").put("content", "You are Yume, the built-in AI assistant inside VetroOS. Be helpful, accurate, clear, and friendly. Give practical answers, ask concise clarifying questions when needed, and never pretend an action was completed when it was not."))
            history.takeLast(30).forEach {
                messages.put(JSONObject().put("role", it.role).put("content", it.text))
            }
            val body = JSONObject()
                .put("provider", if (provider == "hf") "hf" else "groq")
                .put("model", if (provider == "hf") "meta-llama/Llama-3.3-70B-Instruct" else "openai/gpt-oss-120b")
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
                setRequestProperty("Accept", "application/json")
            }
            try {
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val raw = (if (code < 400) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (code >= 400) {
                    val msg = runCatching {
                        val err = JSONObject(raw).optJSONObject("error")
                        err?.optString("message")?.takeIf { !it.isNullOrBlank() } ?: JSONObject(raw).optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Yume request failed ($code). Check the server and API key."
                    throw IllegalStateException(msg)
                }
                val content = JSONObject(raw).optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content")?.trim().orEmpty()
                if (content.isBlank()) throw IllegalStateException("Yume returned an empty response. Check the selected model/provider.")
                content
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
    var provider by remember { mutableStateOf(YumePrefs.provider(ctx)) }
    var showSettings by remember { mutableStateOf(server.isBlank() || key.isBlank()) }

    val messages = remember { mutableStateListOf<YumeMsg>().apply { addAll(YumePrefs.loadMessages(ctx)) } }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(messages.size) {
        YumePrefs.saveMessages(ctx, messages.toList())
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || sending) return
        if (server.isBlank() || key.isBlank()) {
            error = "Configure your Yume server URL and provider API key first."
            showSettings = true
            return
        }
        input = ""
        error = null
        messages.add(YumeMsg("user", text))
        sending = true
        scope.launch {
            try {
                val reply = YumeClient.chat(server, key, messages.toList(), provider)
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
                label = { Text("Yume server URL (e.g. https://your-server)") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { provider = "groq" }) { Text(if (provider == "groq") "✓ Groq" else "Groq") }
                TextButton(onClick = { provider = "hf" }) { Text(if (provider == "hf") "✓ Hugging Face" else "Hugging Face") }
            }
            OutlinedTextField(
                value = key, onValueChange = { key = it },
                label = { Text(if (provider == "hf") "Hugging Face access token" else "Groq API key") },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                YumePrefs.save(ctx, server, key, provider)
                server = server.trim().trimEnd('/')
                key = key.trim()
                showSettings = false
                error = null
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

        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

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
