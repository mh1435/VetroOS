package com.vetro.os.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.xmlpull.v1.XmlPullParser

data class DeviceAppInfo(
    val label: String,
    val packageName: String,
    val className: String,
    val icon: ImageBitmap?,
    val installTimeMs: Long = 0L
)

data class InstalledIconPack(
    val label: String,
    val packageName: String
)

private val ICON_PACK_ACTIONS = listOf(
    "org.adw.launcher.THEMES",
    "com.novalauncher.THEME",
    "com.teslacoilsw.launcher.THEME"
)

fun discoverIconPacks(context: Context): List<InstalledIconPack> {
    val pm = context.packageManager
    val found = linkedMapOf<String, InstalledIconPack>()
    for (action in ICON_PACK_ACTIONS) {
        val intent = Intent(action)
        val results = runCatching { pm.queryIntentActivities(intent, 0) }.getOrDefault(emptyList())
        for (ri in results) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || pkg in found) continue
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            found[pkg] = InstalledIconPack(label = label, packageName = pkg)
        }
    }
    return found.values.sortedBy { it.label.lowercase() }
}

private fun parseAppFilter(res: Resources, pkg: String): Map<String, String> {
    val map = HashMap<String, String>()
    val xmlId = res.getIdentifier("appfilter", "xml", pkg)
    if (xmlId == 0) return map
    runCatching {
        val parser = res.getXml(xmlId)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawableName = parser.getAttributeValue(null, "drawable")
                if (!component.isNullOrBlank() && !drawableName.isNullOrBlank()) {
                    map[component] = drawableName
                    val inside = component.removePrefix("ComponentInfo{").removeSuffix("}")
                    val pkgOnly = inside.substringBefore("/")
                    if (pkgOnly.isNotBlank() && pkgOnly !in map) {
                        map[pkgOnly] = drawableName
                    }
                }
            }
            event = parser.next()
        }
    }
    return map
}

private fun loadPackDrawable(context: Context, packRes: Resources, packPkg: String, filterMap: Map<String, String>, appPkg: String, appClass: String): Drawable? {
    val fullKey = "ComponentInfo{$appPkg/$appClass}"
    val drawableName = filterMap[fullKey] ?: filterMap[appPkg] ?: return null
    val resId = packRes.getIdentifier(drawableName, "drawable", packPkg)
    if (resId == 0) return null
    return runCatching { packRes.getDrawable(resId, null) }.getOrNull()
}

fun loadDeviceApps(context: Context, iconPackPackage: String? = null): List<DeviceAppInfo> {
    val pm = context.packageManager
    val packRes: Resources? = if (!iconPackPackage.isNullOrBlank()) {
        runCatching { pm.getResourcesForApplication(iconPackPackage) }.getOrNull()
    } else null
    val filterMap: Map<String, String> = if (packRes != null && !iconPackPackage.isNullOrBlank()) {
        parseAppFilter(packRes, iconPackPackage)
    } else emptyMap()

    val intent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    return try {
        pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map { resolveInfo ->
                val label = resolveInfo.loadLabel(pm).toString()
                val pkg = resolveInfo.activityInfo.packageName
                val cls = resolveInfo.activityInfo.name
                val customDrawable = if (packRes != null && !iconPackPackage.isNullOrBlank()) {
                    loadPackDrawable(context, packRes, iconPackPackage, filterMap, pkg, cls)
                } else null
                val rawDrawable = customDrawable ?: resolveInfo.loadIcon(pm)
                val bitmap = renderFullBleedBitmap(rawDrawable, sizePx = 192)
                DeviceAppInfo(
                    label = label,
                    packageName = pkg,
                    className = cls,
                    icon = bitmap?.asImageBitmap()
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    } catch (_: Exception) {
        emptyList()
    }
}

fun launchDeviceApp(context: Context, packageName: String, sourceView: android.view.View? = null) {
    runCatching {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (sourceView != null) {
            val opts = ActivityOptionsCompat.makeScaleUpAnimation(
                sourceView,
                sourceView.width / 2,
                sourceView.height / 2,
                sourceView.width / 5,
                sourceView.height / 5
            )
            context.startActivity(launchIntent, opts.toBundle())
        } else {
            context.startActivity(launchIntent)
        }
    }.onFailure {
        runCatching {
            val fallback = context.packageManager.getLaunchIntentForPackage(packageName)
            fallback?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (fallback != null) context.startActivity(fallback)
        }
    }
}

/**
 * Renders AdaptiveIconDrawable & normal Drawables full-bleed with zero ugly black padded borders.
 */
private fun renderFullBleedBitmap(drawable: Drawable?, sizePx: Int = 192): Bitmap? {
    if (drawable == null) return null
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
        val bg = drawable.background
        val fg = drawable.foreground
        val pad = (sizePx * 0.14f).toInt()
        if (bg != null) {
            bg.setBounds(-pad, -pad, sizePx + pad, sizePx + pad)
            bg.draw(canvas)
        } else {
            canvas.drawColor(Color.WHITE)
        }
        if (fg != null) {
            val fgPad = (sizePx * 0.22f).toInt()
            fg.setBounds(-fgPad, -fgPad, sizePx + fgPad, sizePx + fgPad)
            fg.draw(canvas)
        }
        return bitmap
    }

    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
    }

    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    return bitmap
}
