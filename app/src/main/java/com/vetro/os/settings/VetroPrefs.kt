package com.vetro.os.settings

import android.content.Context
import com.vetro.os.design.IconGlassStyle
import com.vetro.os.design.LiquidGlassConfig

object VetroPrefs {
    private const val PREF_NAME = "vetro_os_prefs"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadGlassConfig(ctx: Context): LiquidGlassConfig {
        val p = sp(ctx)
        val styleName = p.getString("icon_style", IconGlassStyle.DARK.name) ?: IconGlassStyle.DARK.name
        val style = runCatching { IconGlassStyle.valueOf(styleName) }.getOrDefault(IconGlassStyle.DARK)
        return LiquidGlassConfig(
            tintSlider = p.getFloat("tint_slider", 0.38f),
            reduceTransparency = p.getBoolean("reduce_transparency", false),
            increaseContrast = p.getBoolean("increase_contrast", false),
            iconStyle = style
        )
    }

    fun saveGlassConfig(ctx: Context, cfg: LiquidGlassConfig) {
        sp(ctx).edit()
            .putFloat("tint_slider", cfg.tintSlider)
            .putBoolean("reduce_transparency", cfg.reduceTransparency)
            .putBoolean("increase_contrast", cfg.increaseContrast)
            .putString("icon_style", cfg.iconStyle.name)
            .apply()
    }

    fun loadWallpaperIndex(ctx: Context): Int = sp(ctx).getInt("wallpaper_index", 0)
    fun saveWallpaperIndex(ctx: Context, idx: Int) = sp(ctx).edit().putInt("wallpaper_index", idx).apply()

    fun loadStandBy(ctx: Context): Boolean = sp(ctx).getBoolean("standby_enabled", true)
    fun saveStandBy(ctx: Context, enabled: Boolean) = sp(ctx).edit().putBoolean("standby_enabled", enabled).apply()

    fun loadIslandAlwaysOn(ctx: Context): Boolean = sp(ctx).getBoolean("island_always_on", true)
    fun saveIslandAlwaysOn(ctx: Context, enabled: Boolean) = sp(ctx).edit().putBoolean("island_always_on", enabled).apply()

    fun loadIslandX(ctx: Context): Float = sp(ctx).getFloat("island_x_dp", 0f)
    fun saveIslandX(ctx: Context, x: Float) = sp(ctx).edit().putFloat("island_x_dp", x).apply()

    fun loadIslandY(ctx: Context): Float = sp(ctx).getFloat("island_y_dp", 0f)
    fun saveIslandY(ctx: Context, y: Float) = sp(ctx).edit().putFloat("island_y_dp", y).apply()

    fun loadHiddenPackages(ctx: Context): Set<String> =
        sp(ctx).getStringSet("hidden_packages", emptySet())?.toSet() ?: emptySet()

    fun saveHiddenPackages(ctx: Context, pkgs: Set<String>) =
        sp(ctx).edit().putStringSet("hidden_packages", pkgs.toSet()).apply()

    fun loadSortMode(ctx: Context): String = sp(ctx).getString("sort_mode", "AZ") ?: "AZ"
    fun saveSortMode(ctx: Context, mode: String) = sp(ctx).edit().putString("sort_mode", mode).apply()

    fun loadDockPackages(ctx: Context): List<String> {
        val raw = sp(ctx).getString("dock_packages", "").orEmpty()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(4)
    }

    fun saveDockPackages(ctx: Context, pkgs: List<String>) {
        sp(ctx).edit().putString("dock_packages", pkgs.take(4).joinToString(",")).apply()
    }

    fun loadWidgetMode(ctx: Context): Int = sp(ctx).getInt("widget_mode", 0)
    fun saveWidgetMode(ctx: Context, mode: Int) = sp(ctx).edit().putInt("widget_mode", mode).apply()

    fun loadFoldersJson(ctx: Context): String = sp(ctx).getString("app_folders_json", "[]") ?: "[]"
    fun saveFoldersJson(ctx: Context, json: String) = sp(ctx).edit().putString("app_folders_json", json).apply()
}