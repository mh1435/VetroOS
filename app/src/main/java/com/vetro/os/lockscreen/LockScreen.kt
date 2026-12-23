package com.vetro.os.lockscreen

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import com.vetro.os.controlcenter.toggleRealTorch
import com.vetro.os.design.AppleIos27GlassTokens
import com.vetro.os.design.GlassComponentStyle
import com.vetro.os.design.GlassSurface
import com.vetro.os.design.VetroPalette
import com.vetro.os.design.iosBounceClick

enum class LockMode { LOCKED, CAROUSEL, EDIT, STANDBY }

private fun loadBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1440): Bitmap? {
    return runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
        val scale = minOf(maxDim.toFloat() / raw.width.coerceAtLeast(1), maxDim.toFloat() / raw.height.coerceAtLeast(1), 1f)
        if (scale < 1f) {
            Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
        } else raw
    }.getOrNull()
}

private fun segmentForegroundSubject(bitmap: Bitmap, onResult: (Bitmap?) -> Unit) {
    runCatching {
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundBitmap()
            .build()
        val segmenter = SubjectSegmentation.getClient(options)
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        segmenter.process(inputImage)
            .addOnSuccessListener { result ->
                onResult(result.foregroundBitmap)
            }
            .addOnFailureListener {
                onResult(null)
            }
    }.onFailure {
        onResult(null)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LockScreen(
    currentTime: String,
    currentDate: String,
    batteryPercent: Int,
    standByEnabled: Boolean,
    latestNotificationTitle: String? = null,
    latestNotificationText: String? = null,
    onUnlock: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(LockMode.LOCKED) }
    var torchOn by remember { mutableStateOf(false) }
    var clockStyle by remember { mutableIntStateOf(0) } // 0 = Glass Tall, 1 = Frosted, 2 = Solid, 3 = Outline
    var showWidgets by remember { mutableStateOf(false) }
    var depthEnabled by remember { mutableStateOf(true) }
    var bgPhoto by remember { mutableStateOf<ImageBitmap?>(null) }
    var fgCutout by remember { mutableStateOf<ImageBitmap?>(null) }
    var segmentStatus by remember { mutableStateOf("") }
    val carouselState = rememberPagerState(pageCount = { 3 })

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = loadBitmapFromUri(context, uri)
            if (bmp != null) {
                bgPhoto = bmp.asImageBitmap()
                fgCutout = null
                segmentStatus = "Cutting out subject..."
                segmentForegroundSubject(bmp) { fg ->
                    if (fg != null) {
                        fgCutout = fg.asImageBitmap()
                        depthEnabled = true
                        segmentStatus = "Depth effect ready"
                    } else {
                        segmentStatus = "Subject cutout unavailable (downloading ML model)"
                    }
                }
            }
        }
    }

    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.72f))) togetherWith
                (fadeOut(tween(160)) + scaleOut(targetScale = 1.04f))
        },
        label = "lockMode"
    ) { activeMode ->
        when (activeMode) {
            LockMode.STANDBY -> {
                val shiftTransition = rememberInfiniteTransition(label = "aodShift")
                val shiftY by shiftTransition.animateFloat(
                    initialValue = -6f,
                    targetValue = 6f,
                    animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
                    label = "aodY"
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black).clickable { mode = LockMode.LOCKED },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer { translationY = shiftY }
                    ) {
                        Text(currentDate, color = Color(0x66FFFFFF), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(currentTime, color = Color(0xB8FFFFFF), fontSize = 92.sp, fontWeight = FontWeight.Thin, letterSpacing = (-2).sp)
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.BatteryStd, null, tint = Color(0x9934C759), modifier = Modifier.size(18.dp))
                            Text("$batteryPercent%", color = Color(0x88FFFFFF), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        if (!latestNotificationTitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(18.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0x1EFFFFFF))
                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                            ) {
                                Text(latestNotificationTitle, color = Color(0x88FFFFFF), fontSize = 12.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(34.dp))
                        Text("Always-On Display • Tap to wake", color = Color(0x44FFFFFF), fontSize = 11.sp)
                    }
                }
            }

            LockMode.CAROUSEL -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xE6000000))
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Lock Screen Styles", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)

                        HorizontalPager(
                            state = carouselState,
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 18.dp),
                            pageSpacing = 18.dp
                        ) { page ->
                            val bg = when (page) {
                                0 -> Color(0x28FFFFFF)
                                1 -> Color(0xFF141824)
                                else -> Color(0xFF0A0A0C)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 34.dp)
                                    .clip(RoundedCornerShape(34.dp))
                                    .background(bg)
                                    .border(1.2.dp, Color(0x55FFFFFF), RoundedCornerShape(34.dp))
                                    .clickable {
                                        clockStyle = page
                                        mode = LockMode.LOCKED
                                    }
                            ) {
                                if (bgPhoto != null) {
                                    Image(bgPhoto!!, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 42.dp)
                                ) {
                                    Text(currentDate, color = Color(0xE6FFFFFF), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    GlassLockClock(time = currentTime, styleIndex = page, scaleYFactor = 1.48f, fontSizeSp = 70f)
                                }
                                if (depthEnabled && fgCutout != null) {
                                    Image(fgCutout!!, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 18.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0x66000000))
                                        .border(0.8.dp, Color(0x44FFFFFF), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 16.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = when (page) { 0 -> "Glass Depth"; 1 -> "Frosted"; else -> "Solid" },
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                            repeat(3) { i ->
                                val active = carouselState.currentPage == i
                                val w by animateDpAsState(if (active) 20.dp else 7.dp, spring(dampingRatio = 0.65f), label = "lDot$i")
                                Box(
                                    modifier = Modifier
                                        .height(7.dp)
                                        .width(w)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = if (active) 0.95f else 0.35f))
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1C1C1E))
                                    .border(0.8.dp, Color(0x44FFFFFF), CircleShape)
                                    .iosBounceClick {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Image, null, tint = Color.White)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFF1C1C1E))
                                    .border(0.8.dp, Color(0x44FFFFFF), RoundedCornerShape(999.dp))
                                    .iosBounceClick {
                                        clockStyle = carouselState.currentPage
                                        mode = LockMode.EDIT
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Customize", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            LockMode.EDIT -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Layer 1: Background photo
                    if (bgPhoto != null) {
                        Image(bgPhoto!!, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    // Layer 2: Liquid Glass clock (behind subject!)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 84.dp, start = 20.dp, end = 20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(14.dp))
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(currentDate, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .border(1.2.dp, Color(0x88FFFFFF), RoundedCornerShape(24.dp))
                                .clickable { clockStyle = (clockStyle + 1) % 4 }
                                .padding(vertical = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GlassLockClock(time = currentTime, styleIndex = clockStyle, scaleYFactor = 1.66f, fontSizeSp = 90f)
                        }
                    }
                    // Layer 3: Foreground subject cutout ON TOP of the Liquid Glass clock!
                    if (depthEnabled && fgCutout != null) {
                        Image(fgCutout!!, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }

                    // Edit Controls Overlay
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL, modifier = Modifier.iosBounceClick { mode = LockMode.LOCKED }) {
                                Text("Cancel", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                            }
                            GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL, modifier = Modifier.iosBounceClick { mode = LockMode.LOCKED }) {
                                Text("Done", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (segmentStatus.isNotBlank()) {
                                GlassSurface(shape = RoundedCornerShape(999.dp), darkBase = true) {
                                    Text(segmentStatus, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                GlassSurface(
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f).iosBounceClick {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Image, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Photo", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                GlassSurface(
                                    shape = RoundedCornerShape(999.dp),
                                    darkBase = !depthEnabled,
                                    modifier = Modifier.weight(1f).iosBounceClick { depthEnabled = !depthEnabled }
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Layers, null, tint = if (depthEnabled) VetroPalette.IosBlue else Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (depthEnabled) "Depth: ON" else "Depth: OFF", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            GlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().iosBounceClick { showWidgets = !showWidgets }
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (showWidgets) "Widgets Added (Tap to hide)" else "Add Widgets", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                EditShortcutCircle(Icons.Rounded.CameraAlt) {
                                    runCatching { context.startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA")) }
                                }
                                EditShortcutCircle(Icons.Rounded.FlashlightOn) {
                                    torchOn = !torchOn
                                    toggleRealTorch(context, torchOn)
                                }
                            }
                        }
                    }
                }
            }

            LockMode.LOCKED -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .combinedClickable(onClick = {}, onLongClick = { mode = LockMode.CAROUSEL })
                ) {
                    // Layer 1: Background photo (falls back to phone's real live wallpaper behind transparent window)
                    if (bgPhoto != null) {
                        Image(bgPhoto!!, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }

                    // Layer 2: Date & Liquid Glass Clock (BEHIND the character cutout!)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 28.dp, start = 24.dp, end = 24.dp)
                    ) {
                        Text(currentDate, color = Color(0xEBFFFFFF), fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(10.dp))
                        GlassLockClock(time = currentTime, styleIndex = clockStyle, scaleYFactor = 1.20f, fontSizeSp = 84f)
                    }

                    // Layer 3: REAL ML Kit foreground character cutout ON TOP of the Liquid Glass clock!
                    if (depthEnabled && fgCutout != null) {
                        Image(fgCutout!!, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }

                    // Layer 4: Interactive controls & notifications ON TOP
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(bottom = 26.dp, start = 24.dp, end = 24.dp),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!latestNotificationTitle.isNullOrBlank()) {
                            GlassSurface(shape = RoundedCornerShape(24.dp), darkBase = true, style = GlassComponentStyle.REGULAR_MEDIUM, modifier = Modifier.fillMaxWidth().padding(horizontal = AppleIos27GlassTokens.LiveActivityLockMargin)) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(latestNotificationTitle, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    if (!latestNotificationText.isNullOrBlank()) {
                                        Text(latestNotificationText, color = Color(0xBBEBEBF5), fontSize = 12.sp, maxLines = 2)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        if (showWidgets) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL) {
                                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.WbSunny, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Text("22°", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL) {
                                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.BatteryStd, null, tint = VetroPalette.IosGreen, modifier = Modifier.size(16.dp))
                                        Text("$batteryPercent%", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GlassSurface(
                                shape = CircleShape,
                                darkBase = !torchOn,
                                style = GlassComponentStyle.CLEAR,
                                modifier = Modifier
                                    .size(54.dp)
                                    .iosBounceClick {
                                        if (standByEnabled) mode = LockMode.STANDBY
                                        else {
                                            torchOn = !torchOn
                                            toggleRealTorch(context, torchOn)
                                        }
                                    }
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (standByEnabled) Icons.Rounded.Nightlight else Icons.Rounded.FlashlightOn,
                                        null,
                                        tint = if (torchOn) Color.Black else Color.White
                                    )
                                }
                            }

                            GlassSurface(shape = RoundedCornerShape(999.dp), style = GlassComponentStyle.REGULAR_SMALL, modifier = Modifier.iosBounceClick { onUnlock() }) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.LockOpen, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("Unlock", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            GlassSurface(
                                shape = CircleShape,
                                style = GlassComponentStyle.CLEAR,
                                modifier = Modifier
                                    .size(54.dp)
                                    .iosBounceClick {
                                        runCatching { context.startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA")) }
                                    }
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.CameraAlt, null, tint = Color.White)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .width(116.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0x99FFFFFF))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassLockClock(time: String, styleIndex: Int, scaleYFactor: Float, fontSizeSp: Float) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.graphicsLayer { scaleY = scaleYFactor }.padding(vertical = 10.dp)
    ) {
        when (styleIndex) {
            0 -> {
                // Apple iOS 27 "Lock Screen Time" Liquid Glass: #F8F8F8 @ 12% fill + dual specular rim
                Text(
                    text = time,
                    color = AppleIos27GlassTokens.ClearFill.copy(alpha = 0.22f),
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp
                )
                Text(
                    text = time,
                    color = AppleIos27GlassTokens.SideEdgeGlow.copy(alpha = 0.72f),
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp,
                    style = TextStyle.Default.copy(
                        drawStyle = Stroke(width = 4.2f, join = StrokeJoin.Round)
                    )
                )
                Text(
                    text = time,
                    color = Color(0xE6FFFFFF),
                    fontSize = fontSizeSp.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp,
                    style = TextStyle.Default.copy(
                        drawStyle = Stroke(width = 1.6f, join = StrokeJoin.Round)
                    )
                )
            }
            1 -> Text(
                text = time,
                color = Color(0x78FFFFFF),
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Thin,
                letterSpacing = (-2).sp
            )
            2 -> Text(
                text = time,
                color = Color.White,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-2).sp
            )
            else -> Text(
                text = time,
                color = Color(0xCCFFFFFF),
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.ExtraLight,
                letterSpacing = (-2).sp,
                style = TextStyle.Default.copy(
                    drawStyle = Stroke(width = 3.8f, join = StrokeJoin.Round)
                )
            )
        }
    }
}

@Composable
private fun EditShortcutCircle(icon: ImageVector, onClick: () -> Unit) {
    Box(contentAlignment = Alignment.TopEnd) {
        GlassSurface(
            shape = CircleShape,
            style = GlassComponentStyle.CLEAR,
            modifier = Modifier
                .size(56.dp)
                .iosBounceClick(onClick)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White)
            }
        }
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0xFFE5E5EA)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Remove, null, tint = Color.Black, modifier = Modifier.size(14.dp))
        }
    }
}
