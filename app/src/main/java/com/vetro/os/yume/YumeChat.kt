package com.vetro.os.yume

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

const val DEFAULT_YUME_SERVER = "https://anime-ai-v2.onrender.com"

data class YumePersona(val id: String, val name: String, val prompt: String)

val YUME_PERSONAS = listOf(
    YumePersona("yume", "Yume", "You are Yume, the built-in AI assistant inside VetroOS. Be concise, sharp, accurate, and friendly."),
    YumePersona("reze", "Reze", "You are Reze. Playful, warm, witty, and direct while still being genuinely helpful."),
    YumePersona("miku", "Miku", "You are Hatsune Miku. Bright, upbeat, creative, and encouraging."),
    YumePersona("mikoto", "Mikoto", "You are Mikoto Urabe. Calm, mysterious, thoughtful, and concise."),
    YumePersona("vergil", "Vergil", "You are Vergil. Composed, disciplined, sharp, and straight to the point."),
    YumePersona("teto", "Teto", "You are Kasane Teto. Energetic, clever, and expressive."),
    YumePersona("kuro", "Kuro", "You are Kuro. Cool, pragmatic, technical, and efficient.")
)

object YumePrefs {
    private const val FILE = "yume_prefs"

    fun serverUrl(ctx: Context): String {
        val raw = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("server", DEFAULT_YUME_SERVER)
        return if (raw.isNullOrBlank() || raw.contains("127.0.0.1")) DEFAULT_YUME_SERVER else raw.trim().trimEnd('/')
    }

    fun apiKey(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("key", "") ?: ""

    fun provider(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("provider", "groq") ?: "groq"

    fun personaId(ctx: Context): String =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString("persona", "yume") ?: "yume"

    fun save(ctx: Context, server: String, key: String, provider: String, personaId: String = "yume") {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putString("server", server.trim().trimEnd('/').ifBlank { DEFAULT_YUME_SERVER })
            .putString("key", key.trim())
            .putString("provider", provider)
            .putString("persona", personaId)
            .apply()
    }

    fun savePersona(ctx: Context, personaId: String) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString("persona", personaId).apply()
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

/**
 * Native client for mh1435/jarvis-web (https://anime-ai-v2.onrender.com).
 * Calls /api/chat directly (OpenAI-compatible JSON). Works with Render server-side
 * API keys OR a custom key configured in Setup.
 */
object YumeClient {
    suspend fun chat(
        serverUrl: String,
        apiKey: String,
        history: List<YumeMsg>,
        provider: String = "groq",
        systemPrompt: String = YUME_PERSONAS.first().prompt
    ): String = withContext(Dispatchers.IO) {
        val base = serverUrl.trim().trimEnd('/').ifBlank { DEFAULT_YUME_SERVER }
        require(base.startsWith("https://") || base.startsWith("http://127.0.0.1") || base.startsWith("http://localhost")) {
            "Use an HTTPS server URL (default: $DEFAULT_YUME_SERVER)."
        }
        val messages = JSONArray()
        messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        history.takeLast(24).forEach {
            messages.put(JSONObject().put("role", it.role).put("content", it.text))
        }
        val body = JSONObject()
            .put("provider", if (provider == "hf") "hf" else "groq")
            .put("model", if (provider == "hf") "meta-llama/Llama-3.3-70B-Instruct" else "openai/gpt-oss-120b")
            .put("messages", messages)
            .put("max_tokens", 512)
            .toString()

        val conn = (URL("$base/api/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 45_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            if (apiKey.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $apiKey")
            }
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
                }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "Yume server returned $code. If Render is sleeping, wait 15s and retry, or add an API key in Setup."
                throw IllegalStateException(msg)
            }
            val parsed = runCatching {
                val obj = JSONObject(raw)
                obj.optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content")?.trim()
                    ?: obj.optString("reply").trim()
                        .ifBlank { obj.optString("content").trim() }
            }.getOrNull().orEmpty()
            if (parsed.isBlank()) throw IllegalStateException("Empty reply from Yume server.")
            parsed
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
    var personaId by remember { mutableStateOf(YumePrefs.personaId(ctx)) }
    var showSettings by remember { mutableStateOf(false) }

    val messages = remember { mutableStateListOf<YumeMsg>().apply { addAll(YumePrefs.loadMessages(ctx)) } }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val activePersona = YUME_PERSONAS.firstOrNull { it.id == personaId } ?: YUME_PERSONAS.first()

    LaunchedEffect(messages.size) {
        YumePrefs.saveMessages(ctx, messages.toList())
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
                val reply = YumeClient.chat(server, key, messages.toList(), provider, activePersona.prompt)
                messages.add(YumeMsg("assistant", reply))
            } catch (e: Exception) {
                error = e.message ?: "Yume server unreachable"
            } finally {
                sending = false
            }
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(background = Color.Black, surface = Color.Black)) {
        Surface(Modifier.fillMaxSize(), color = Color.Black) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                // OLED minimal top bar
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141418))
                            .border(0.8.dp, Color(0x33FFFFFF), CircleShape)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(activePersona.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("jarvis-web · Render", color = Color(0x88FFFFFF), fontSize = 10.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF141418))
                                .border(0.8.dp, Color(0x33FFFFFF), CircleShape)
                                .clickable { messages.clear(); error = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, "Clear", tint = Color(0xCCFFFFFF), modifier = Modifier.size(17.dp))
                        }
                        Box(
                            Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF141418))
                                .border(0.8.dp, Color(0x33FFFFFF), CircleShape)
                                .clickable { showSettings = !showSettings },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Tune, "Setup", tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Fast character switcher bar (OLED pills)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(YUME_PERSONAS, key = { it.id }) { p ->
                        val active = p.id == personaId
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) Color.White else Color(0xFF141418))
                                .border(0.8.dp, if (active) Color.White else Color(0x28FFFFFF), RoundedCornerShape(999.dp))
                                .clickable {
                                    personaId = p.id
                                    YumePrefs.savePersona(ctx, p.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                p.name,
                                color = if (active) Color.Black else Color(0xCCFFFFFF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (showSettings) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF111216))
                            .border(0.8.dp, Color(0x28FFFFFF), RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = server, onValueChange = { server = it },
                            label = { Text("Render / Yume Server URL", fontSize = 12.sp) },
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { provider = "groq" }) { Text(if (provider == "groq") "✓ Groq" else "Groq") }
                            TextButton(onClick = { provider = "hf" }) { Text(if (provider == "hf") "✓ Hugging Face" else "Hugging Face") }
                        }
                        OutlinedTextField(
                            value = key, onValueChange = { key = it },
                            label = { Text("API Key (optional if server has one)", fontSize = 12.sp) },
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Button(onClick = {
                            YumePrefs.save(ctx, server, key, provider, personaId)
                            server = server.trim().trimEnd('/').ifBlank { DEFAULT_YUME_SERVER }
                            key = key.trim()
                            showSettings = false
                            error = null
                        }) { Text("Save") }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (messages.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0x88FFFFFF), modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Ask ${activePersona.name} anything", color = Color(0xCCFFFFFF), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(4.dp))
                            Text("Connected natively to $server", color = Color(0x66FFFFFF), fontSize = 11.sp)
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages) { m ->
                            val mine = m.role == "user"
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
                            ) {
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (mine) Color(0xFF1F222A) else Color(0xFF0C0D10))
                                        .border(0.7.dp, Color(if (mine) 0x33FFFFFF else 0x1AFFFFFF), RoundedCornerShape(18.dp))
                                        .padding(horizontal = 13.dp, vertical = 10.dp)
                                ) {
                                    Text(m.text, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
                                }
                            }
                        }
                    }
                }

                error?.let {
                    Text(it, color = Color(0xFFFCA5A5), fontSize = 11.5.sp, modifier = Modifier.padding(vertical = 4.dp))
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text(if (sending) "${activePersona.name} is thinking…" else "Message ${activePersona.name}", color = Color(0x77FFFFFF), fontSize = 14.sp) },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0x55FFFFFF),
                            unfocusedBorderColor = Color(0x28FFFFFF),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedContainerColor = Color(0xFF111216),
                            unfocusedContainerColor = Color(0xFF111216)
                        ),
                        modifier = Modifier.weight(1f),
                        maxLines = 4
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (!sending && input.isNotBlank()) Color.White else Color(0xFF1F2026))
                            .clickable(enabled = !sending && input.isNotBlank()) { send() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            "Send",
                            tint = if (!sending && input.isNotBlank()) Color.Black else Color(0x66FFFFFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
