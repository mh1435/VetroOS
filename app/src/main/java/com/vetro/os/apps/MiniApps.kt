package com.vetro.os.apps

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassComponentStyle
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick
import com.vetro.os.island.formatTimer

@Composable
private fun MiniAppHeader(title: String, onBack: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        GlassSurface(
            shape = RoundedCornerShape(999.dp),
            style = GlassComponentStyle.CLEAR,
            modifier = Modifier.align(Alignment.CenterStart).iosBounceClick(onBack)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(16.dp))
                Text("Home", color = VetroPalette.IosBlue, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
        Text(
            text = title,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Center)
        )
        if (trailing != null) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) { trailing() }
        }
    }
}

@Composable
fun CalculatorApp(onBack: () -> Unit) {
    var display by remember { mutableStateOf("0") }
    var stored by remember { mutableDoubleStateOf(0.0) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun formatNum(v: Double): String =
        if (v.isNaN() || v.isInfinite()) "Error"
        else if (v % 1.0 == 0.0 && kotlin.math.abs(v) < 1e12) v.toLong().toString()
        else "%.6f".format(v).trimEnd('0').trimEnd('.')

    fun press(key: String) {
        when (key) {
            "AC" -> { display = "0"; stored = 0.0; pendingOp = null; resetNext = false }
            "+", "-", "×", "÷" -> {
                stored = display.toDoubleOrNull() ?: 0.0
                pendingOp = key
                resetNext = true
            }
            "=" -> {
                val rhs = display.toDoubleOrNull() ?: 0.0
                val result = when (pendingOp) {
                    "+" -> stored + rhs
                    "-" -> stored - rhs
                    "×" -> stored * rhs
                    "÷" -> if (rhs != 0.0) stored / rhs else Double.NaN
                    else -> rhs
                }
                display = formatNum(result)
                pendingOp = null
                resetNext = true
            }
            "%" -> { display = formatNum((display.toDoubleOrNull() ?: 0.0) / 100.0) }
            "+/-" -> { display = if (display.startsWith("-")) display.drop(1) else if (display != "0") "-$display" else "0" }
            else -> {
                if (resetNext || display == "0" || display == "Error") {
                    display = if (key == ".") "0." else key
                    resetNext = false
                } else if (key != "." || !display.contains(".")) {
                    if (display.length < 12) display += key
                }
            }
        }
    }

    val rows = remember {
        listOf(
            listOf("AC", "+/-", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "=")
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        MiniAppHeader("Calculator", onBack)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (display.length > 1 && display != "Error") display = display.dropLast(1)
                        else display = "0"
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = if (pendingOp != null) "${formatNum(stored)} $pendingOp" else "Tap display to backspace",
                    color = if (pendingOp != null) VetroPalette.IosOrange else Color(0x55EBEBF5),
                    fontSize = 15.sp,
                    maxLines = 1
                )
                Text(
                    text = display,
                    color = Color.White,
                    fontSize = if (display.length > 8) 48.sp else 64.sp,
                    fontWeight = FontWeight.Light,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "-", "+", "=")
                        val isFn = key in listOf("AC", "+/-", "%")
                        val isActiveOp = isOp && pendingOp == key && resetNext
                        val bg = when {
                            isActiveOp -> Color.White
                            isOp -> VetroPalette.IosOrange
                            isFn -> Color(0xFFA5A5A5)
                            else -> Color(0xFF262629)
                        }
                        val fg = when {
                            isActiveOp -> VetroPalette.IosOrange
                            isFn -> Color.Black
                            else -> Color.White
                        }
                        Box(
                            modifier = Modifier
                                .weight(if (key == "0") 2.12f else 1f)
                                .then(if (key == "0") Modifier.height(74.dp) else Modifier.aspectRatio(1f))
                                .clip(CircleShape)
                                .background(bg)
                                .iosBounceClick { press(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(key, color = fg, fontSize = 27.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimerApp(secondsLeft: Int, running: Boolean, onStart: (Int) -> Unit, onPause: () -> Unit, onReset: () -> Unit, onBack: () -> Unit) {
    var totalSeconds by remember { mutableIntStateOf(if (secondsLeft > 0) secondsLeft else 60) }
    val rawProgress = if (totalSeconds > 0) (secondsLeft.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f
    val animProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 260f),
        label = "timerRing"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06070B))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 24.dp, start = 18.dp, end = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        MiniAppHeader("Timer", onBack)
        Box(modifier = Modifier.size(256.dp), contentAlignment = Alignment.Center) {
            GlassSurface(shape = CircleShape, style = GlassComponentStyle.REGULAR_LARGE, modifier = Modifier.fillMaxSize()) {}
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                drawArc(
                    color = Color(0x28FFFFFF),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
                if (animProgress > 0.005f) {
                    drawArc(
                        color = if (running) VetroPalette.IosOrange else VetroPalette.IosGreen,
                        startAngle = -90f,
                        sweepAngle = 360f * animProgress,
                        useCenter = false,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(formatTimer(secondsLeft), color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Thin)
                Text(if (running) "Running" else if (secondsLeft > 0) "Paused" else "Ready", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30 to "30s", 60 to "1 min", 300 to "5 min", 900 to "15 min").forEach { (secs, label) ->
                    GlassSurface(
                        shape = RoundedCornerShape(999.dp),
                        style = GlassComponentStyle.CLEAR,
                        modifier = Modifier.iosBounceClick { totalSeconds = secs; onStart(secs) }
                    ) {
                        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                GlassSurface(
                    shape = CircleShape,
                    style = GlassComponentStyle.REGULAR_SMALL,
                    modifier = Modifier.size(82.dp).iosBounceClick { onReset() }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Reset", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
                GlassSurface(
                    shape = CircleShape,
                    style = GlassComponentStyle.CLEAR,
                    modifier = Modifier.size(82.dp).iosBounceClick {
                        if (running) onPause()
                        else {
                            val next = if (secondsLeft > 0) secondsLeft else totalSeconds
                            totalSeconds = maxOf(totalSeconds, next)
                            onStart(next)
                        }
                    }
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (running) "Pause" else "Start",
                            color = if (running) VetroPalette.IosOrange else VetroPalette.IosGreen,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Text("Active timers appear live in the Dynamic Island.", color = VetroPalette.LabelSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
fun NotesApp(onBack: () -> Unit) {
    val initialNote = remember {
        listOf(
            "VetroOS 19.0 — Liquid Glass",
            "",
            "• True continuous iOS squircle shapes",
            "• Real 120Hz springs & parallax pages",
            "• Dynamic Island Quick Launchpad",
            "• App Library filters (All / Core / Hidden)"
        ).joinToString("\n")
    }
    val notesContext = androidx.compose.ui.platform.LocalContext.current
    val notesPrefs = remember { notesContext.getSharedPreferences("vetro_notes", android.content.Context.MODE_PRIVATE) }
    var text by remember { mutableStateOf(notesPrefs.getString("note", null) ?: initialNote) }
    androidx.compose.runtime.LaunchedEffect(text) { notesPrefs.edit().putString("note", text).apply() }
    val wordCount = remember(text) { text.trim().split(Regex("\\s+")).count { it.isNotEmpty() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0F))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MiniAppHeader(
            title = "Notes",
            onBack = onBack,
            trailing = {
                GlassSurface(
                    shape = RoundedCornerShape(999.dp),
                    style = GlassComponentStyle.CLEAR,
                    modifier = Modifier.iosBounceClick { text = "" }
                ) {
                    Text("Clear", color = VetroPalette.IosYellow, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Quick Note", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL) {
                Text("$wordCount words • ${text.length} chars", color = VetroPalette.LabelSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Start typing...", color = Color(0x66EBEBF5)) },
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0x22FFFFFF),
                unfocusedContainerColor = Color(0x16FFFFFF),
                focusedBorderColor = VetroPalette.IosYellow,
                unfocusedBorderColor = Color(0x2EFFFFFF),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )
    }
}
