package com.vetro.os.apps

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vetro.os.design.GlassComponentStyle
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick
import com.vetro.os.island.formatTimer

@Composable
private fun MiniAppHeader(title: String, onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().clickable { onBack() }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = VetroPalette.IosBlue, modifier = Modifier.size(20.dp))
        Text(" Home", color = VetroPalette.IosBlue, fontSize = 16.sp)
        Spacer(modifier = Modifier.weight(1f))
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun CalculatorApp(onBack: () -> Unit) {
    var display by remember { mutableStateOf("0") }
    var stored by remember { mutableDoubleStateOf(0.0) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun press(key: String) {
        when (key) {
            "AC" -> { display = "0"; stored = 0.0; pendingOp = null; resetNext = false }
            "+", "-", "×", "÷" -> { stored = display.toDoubleOrNull() ?: 0.0; pendingOp = key; resetNext = true }
            "=" -> {
                val rhs = display.toDoubleOrNull() ?: 0.0
                val result = when (pendingOp) {
                    "+" -> stored + rhs
                    "-" -> stored - rhs
                    "×" -> stored * rhs
                    "÷" -> if (rhs != 0.0) stored / rhs else Double.NaN
                    else -> rhs
                }
                display = if (result.isNaN()) "Error" else if (result % 1.0 == 0.0) result.toLong().toString() else "%.4f".format(result).trimEnd('0').trimEnd('.')
                pendingOp = null; resetNext = true
            }
            "%" -> { display = ((display.toDoubleOrNull() ?: 0.0) / 100.0).toString() }
            "+/-" -> { display = if (display.startsWith("-")) display.drop(1) else if (display != "0") "-$display" else "0" }
            else -> {
                if (resetNext || display == "0") { display = if (key == ".") "0." else key; resetNext = false }
                else if (key != "." || !display.contains(".")) display += key
            }
        }
    }

    val rows = listOf(listOf("AC", "+/-", "%", "÷"), listOf("7", "8", "9", "×"), listOf("4", "5", "6", "-"), listOf("1", "2", "3", "+"), listOf("0", ".", "="))

    Column(modifier = Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding().padding(top = 60.dp, bottom = 20.dp, start = 18.dp, end = 18.dp), verticalArrangement = Arrangement.SpaceBetween) {
        MiniAppHeader("Calculator", onBack)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(display, color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp))
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { key ->
                        val isOp = key in listOf("÷", "×", "-", "+", "=")
                        val isFn = key in listOf("AC", "+/-", "%")
                        val bg = when { isOp -> VetroPalette.IosOrange; isFn -> Color(0xFFA5A5A5); else -> Color(0xFF333333) }
                        Box(
                            modifier = Modifier
                                .weight(if (key == "0") 2f else 1f)
                                .then(if (key == "0") Modifier.height(78.dp) else Modifier.aspectRatio(1f))
                                .clip(CircleShape)
                                .background(bg)
                                .iosBounceClick { press(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(key, color = if (isFn) Color.Black else Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimerApp(secondsLeft: Int, running: Boolean, onStart: (Int) -> Unit, onPause: () -> Unit, onReset: () -> Unit, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0C12)).statusBarsPadding().navigationBarsPadding().padding(top = 60.dp, bottom = 24.dp, start = 20.dp, end = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        MiniAppHeader("Timer", onBack)
        GlassSurface(shape = CircleShape, style = GlassComponentStyle.REGULAR_LARGE, modifier = Modifier.size(250.dp)) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(formatTimer(secondsLeft), color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.Thin)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(60 to "1 min", 300 to "5 min", 900 to "15 min").forEach { (secs, label) ->
                    GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL, modifier = Modifier.iosBounceClick { onStart(secs) }) {
                        Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Box(modifier = Modifier.size(82.dp).clip(CircleShape).background(Color(0xFF333333)).iosBounceClick { onReset() }, contentAlignment = Alignment.Center) {
                    Text("Reset", color = Color.White, fontSize = 15.sp)
                }
                Box(modifier = Modifier.size(82.dp).clip(CircleShape).background(if (running) Color(0x44FF9F0A) else Color(0x4430D158)).iosBounceClick { if (running) onPause() else onStart(if (secondsLeft > 0) secondsLeft else 60) }, contentAlignment = Alignment.Center) {
                    Text(if (running) "Pause" else "Start", color = if (running) VetroPalette.IosOrange else VetroPalette.IosGreen, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
            "VetroOS v4 — Liquid Glass",
            "",
            "• True continuous iOS squircle shapes",
            "• Built-in iOS icon pack (20+ apps)",
            "• Real gliding droplet tab bar physics",
            "• Press-bounce & smooth screen transitions"
        ).joinToString("\n")
    }
    var text by remember { mutableStateOf(initialNote) }
    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0E1016)).statusBarsPadding().navigationBarsPadding().padding(top = 60.dp, bottom = 20.dp, start = 18.dp, end = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MiniAppHeader("Notes", onBack)
        Text("Notes", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color(0x22FFFFFF), unfocusedContainerColor = Color(0x18FFFFFF),
                focusedBorderColor = VetroPalette.IosYellow, unfocusedBorderColor = Color(0x28FFFFFF),
                focusedTextColor = Color.White, unfocusedTextColor = Color.White
            )
        )
    }
}
