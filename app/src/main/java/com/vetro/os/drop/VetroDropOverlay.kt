package com.vetro.os.drop

import android.content.Intent
import android.graphics.Bitmap
import android.nfc.NfcAdapter
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.math.PI
import kotlin.math.sin

/**
 * Full-screen iOS NameDrop / AirDrop-inspired Tap-to-Share overlay.
 * Combines:
 *  - Iridescent top-of-screen light bands & concentric radar glow
 *  - Real NFC Forum Type 4 Tag HCE broadcasting the local drop URL
 *  - Embedded local HTTP server (bidirectional: send & receive from Safari)
 *  - Scannable ZXing QR Code fallback
 *  - Native Android Quick Share shortcut
 */
@Composable
fun VetroDropOverlay(
    onDismiss: () -> Unit,
    initialUri: android.net.Uri? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val server = remember { VetroDropServer(context.applicationContext) }

    val activeUrl by VetroDropState.activeUrl.collectAsState()
    val statusText by VetroDropState.statusText.collectAsState()
    val sharedFile by VetroDropState.sharedFile.collectAsState()
    val pulseTrigger by VetroDropState.pulseTrigger.collectAsState()
    val receivedCount by VetroDropState.receivedCount.collectAsState()

    val nfcAdapter = remember { runCatching { NfcAdapter.getDefaultAdapter(context) }.getOrNull() }
    val hasNfc = nfcAdapter != null
    val nfcEnabled = nfcAdapter?.isEnabled == true

    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val info = querySharedFileInfo(context, uri)
            if (activeUrl == null) {
                server.start(info)
            } else {
                server.updateFile(info)
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(initialUri) {
        val initFile = initialUri?.let { querySharedFileInfo(context, it) }
        server.start(initFile)
    }

    LaunchedEffect(activeUrl) {
        qrBitmap = activeUrl?.let { generateQrBitmap(it, 520) }
    }

    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger > 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    DisposableEffect(Unit) {
        onDispose { server.stop() }
    }

    // iOS NameDrop / AirDrop iridescent light-band animation
    val inf = rememberInfiniteTransition(label = "vetroDropAura")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val bandShift by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bandShift"
    )
    val burstScale by animateFloatAsState(
        targetValue = if (pulseTrigger > 0) 1.04f else 1f,
        animationSpec = tween(260, easing = CubicBezierEasing(0.22f, 1.3f, 0.36f, 1f)),
        label = "burstScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xE804060C))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        // Real NameDrop / AirDrop iridescent light bands rippling from top edge
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topCenter = Offset(size.width / 2f, 0f)
            val swayX = sin(bandShift.toDouble()).toFloat() * size.width * 0.14f

            // Layer 1: Wide electric-blue / cyan glow cone from top edge
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x9938BDF8),
                        Color(0x550A84FF),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f + swayX, -size.height * 0.04f),
                    radius = size.width * 1.15f
                ),
                center = Offset(size.width * 0.5f + swayX, -size.height * 0.04f),
                radius = size.width * 1.15f
            )

            // Layer 2: Violet / magenta ribbon band
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x88A855F7),
                        Color(0x44F43F5E),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.36f - swayX, size.height * 0.02f),
                    radius = size.width * 0.92f
                ),
                center = Offset(size.width * 0.36f - swayX, size.height * 0.02f),
                radius = size.width * 0.92f
            )

            // Layer 3: Warm gold / peach shimmer band on opposite side
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x66FBBF24),
                        Color(0x33F97316),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.68f + swayX * 0.6f, size.height * 0.01f),
                    radius = size.width * 0.78f
                ),
                center = Offset(size.width * 0.68f + swayX * 0.6f, size.height * 0.01f),
                radius = size.width * 0.78f
            )

            // Top specular bright crescent right at the phone's top edge (NameDrop flare)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xCCFFFFFF),
                        Color(0x8867E8F9),
                        Color(0x44A855F7),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.24f
                ),
                size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.24f)
            )

            // Concentric expanding AirDrop / NameDrop light rings
            for (i in 0..3) {
                val progress = (wavePhase + i * 0.25f) % 1f
                val radius = progress * size.width * 0.95f + 26f
                val alpha = (1f - progress) * 0.52f
                val ringColor = when (i % 4) {
                    0 -> Color(0xFF38BDF8)
                    1 -> Color(0xFFA855F7)
                    2 -> Color(0xFFF43F5E)
                    else -> Color(0xFFFBBF24)
                }
                drawCircle(
                    color = ringColor.copy(alpha = alpha),
                    radius = radius,
                    center = topCenter,
                    style = Stroke(width = 4.dp.toPx() * (1f - progress * 0.5f))
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x44FFFFFF))
                        .border(0.8.dp, Color(0x66FFFFFF), RoundedCornerShape(999.dp))
                        .clickable {
                            if (hasNfc && !nfcEnabled) {
                                runCatching { context.startActivity(Intent(Settings.ACTION_NFC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (hasNfc) Icons.Rounded.Nfc else Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = if (nfcEnabled) Color(0xFF7DD3FC) else Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = when {
                            nfcEnabled -> "NFC Tap Ready"
                            hasNfc -> "Turn On NFC"
                            else -> "QR Drop Ready"
                        },
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x44FFFFFF))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(26.dp))

            Text(
                text = "VetroDrop",
                color = Color.White,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = statusText,
                color = Color(0xFFE0F2FE),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            if (receivedCount > 0) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x5534D399))
                        .border(0.8.dp, Color(0x9934D399), RoundedCornerShape(999.dp))
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("$receivedCount file(s) saved · Open Downloads", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(16.dp))

            // Frosted Liquid Glass drop card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { scaleX = burstScale; scaleY = burstScale }
                    .clip(RoundedCornerShape(30.dp))
                    .background(Color(0xB8181A24))
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(Color(0x88FFFFFF), Color(0x28FFFFFF))),
                        RoundedCornerShape(30.dp)
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // QR Code (always visible so ANY iPhone can scan immediately)
                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = qrBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "VetroDrop QR Code",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Wifi, null, tint = Color(0xFF334155), modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Connect to Wi-Fi\nor Hotspot",
                                color = Color(0xFF334155),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = sharedFile?.name ?: "Tap 'Choose File' or scan on iPhone to send back",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (sharedFile != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatBytes(sharedFile!!.sizeBytes),
                        color = Color(0xB3FFFFFF),
                        fontSize = 12.sp
                    )
                }
                if (activeUrl != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = activeUrl!!,
                        color = Color(0xFF7DD3FC),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Primary Choose File button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0A84FF), Color(0xFF38BDF8), Color(0xFFA855F7))
                            )
                        )
                        .clickable { filePicker.launch(arrayOf("*/*")) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.UploadFile, null, tint = Color.White, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (sharedFile == null) "Choose File to Drop" else "Change File",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Secondary Native Quick Share button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x28FFFFFF))
                        .border(0.8.dp, Color(0x44FFFFFF), RoundedCornerShape(999.dp))
                        .clickable {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                val f = sharedFile
                                if (f != null) {
                                    type = f.mimeType
                                    putExtra(Intent.EXTRA_STREAM, f.uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                } else {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, activeUrl ?: "Shared from VetroOS")
                                }
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(share, "Quick Share").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Quick Share", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = "Hold top of phone near an unlocked iPhone (XS+) or point iPhone Camera at the QR code. Both phones must share the same Wi-Fi or Hotspot.",
                color = Color(0x99FFFFFF),
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? {
    return runCatching {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) 0xFF0A0C12.toInt() else 0xFFFFFFFF.toInt()
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }.getOrNull()
}
