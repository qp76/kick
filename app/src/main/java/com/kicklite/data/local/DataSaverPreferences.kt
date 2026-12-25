package com.kicklite.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataSaverPreferences @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences("data_saver", Context.MODE_PRIVATE)
    private val _enabled = MutableStateFlow(prefs.getBoolean("enabled", false))
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _previews = MutableStateFlow(prefs.getBoolean("previews", true))
    val previews: StateFlow<Boolean> = _previews.asStateFlow()
    fun setPreviews(v: Boolean) {
        _previews.value = v
        prefs.edit().putBoolean("previews", v).apply()
    }

    private val _autoHideNavigation = MutableStateFlow(prefs.getBoolean("auto_hide_navigation", true))
    val autoHideNavigation: StateFlow<Boolean> = _autoHideNavigation.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(prefs.getBoolean("keep_screen_on", true))
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean("haptics_enabled", true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    fun setAutoHideNavigation(v: Boolean) {
        _autoHideNavigation.value = v
        prefs.edit().putBoolean("auto_hide_navigation", v).apply()
    }

    fun setKeepScreenOn(v: Boolean) {
        _keepScreenOn.value = v
        prefs.edit().putBoolean("keep_screen_on", v).apply()
    }

    fun setHapticsEnabled(v: Boolean) {
        _hapticsEnabled.value = v
        prefs.edit().putBoolean("haptics_enabled", v).apply()
    }

    fun setEnabled(v: Boolean) {
        _enabled.value = v
        prefs.edit().putBoolean("enabled", v).apply()
    }

    private val _swipeGestures = MutableStateFlow(prefs.getBoolean("swipe_gestures", true))
    val swipeGestures: StateFlow<Boolean> = _swipeGestures.asStateFlow()
    fun setSwipeGestures(v: Boolean) { _swipeGestures.value = v; prefs.edit().putBoolean("swipe_gestures", v).apply() }

    private val _pipEnabled = MutableStateFlow(prefs.getBoolean("pip_enabled", true))
    val pipEnabled: StateFlow<Boolean> = _pipEnabled.asStateFlow()
    fun setPipEnabled(v: Boolean) { _pipEnabled.value = v; prefs.edit().putBoolean("pip_enabled", v).apply() }

    private val _backgroundPlay = MutableStateFlow(prefs.getBoolean("background_play", true))
    val backgroundPlay: StateFlow<Boolean> = _backgroundPlay.asStateFlow()
    fun setBackgroundPlay(v: Boolean) { _backgroundPlay.value = v; prefs.edit().putBoolean("background_play", v).apply() }

    private val _launchAnimation = MutableStateFlow(prefs.getBoolean("launch_animation", true))
    val launchAnimation: StateFlow<Boolean> = _launchAnimation.asStateFlow()
    fun setLaunchAnimation(v: Boolean) { _launchAnimation.value = v; prefs.edit().putBoolean("launch_animation", v).apply() }

    /** 0 = off, 1 = snow, 2 = sakura, 3 = stars */
    private val _backgroundEffect = MutableStateFlow(prefs.getInt("background_effect", 0))
    val backgroundEffect: StateFlow<Int> = _backgroundEffect.asStateFlow()
    fun setBackgroundEffect(v: Int) { _backgroundEffect.value = v; prefs.edit().putInt("background_effect", v).apply() }

    /** Interface size in percent (85..115). */
    private val _uiScale = MutableStateFlow(prefs.getInt("ui_scale", 100))
    val uiScale: StateFlow<Int> = _uiScale.asStateFlow()
    fun setUiScale(v: Int) { _uiScale.value = v; prefs.edit().putInt("ui_scale", v).apply() }

    /** Frosted-glass look for menus and the nav bar. */
    private val _glass = MutableStateFlow(prefs.getBoolean("glass", true))
    val glass: StateFlow<Boolean> = _glass.asStateFlow()
    fun setGlass(v: Boolean) { _glass.value = v; prefs.edit().putBoolean("glass", v).apply() }

    /** Glass strength 0..100. */
    private val _glassStrength = MutableStateFlow(prefs.getInt("glass_strength", 60))
    val glassStrength: StateFlow<Int> = _glassStrength.asStateFlow()
    fun setGlassStrength(v: Int) { _glassStrength.value = v; prefs.edit().putInt("glass_strength", v).apply() }

    private val _liquidGlass = MutableStateFlow(prefs.getBoolean("liquid_glass", false))
    val liquidGlass: StateFlow<Boolean> = _liquidGlass.asStateFlow()
    fun setLiquidGlass(v: Boolean) { _liquidGlass.value = v; prefs.edit().putBoolean("liquid_glass", v).apply() }

    // --- Liquid glass lens options (0..100) ---
    private fun intPref(key: String, def: Int): MutableStateFlow<Int> = MutableStateFlow(prefs.getInt(key, def))
    private val _glassLens = MutableStateFlow(prefs.getBoolean("glass_lens", true))
    val glassLens: StateFlow<Boolean> = _glassLens.asStateFlow()
    fun setGlassLens(v: Boolean) { _glassLens.value = v; prefs.edit().putBoolean("glass_lens", v).apply() }
    private val _glassTilt = MutableStateFlow(prefs.getBoolean("glass_tilt", false))
    val glassTilt: StateFlow<Boolean> = _glassTilt.asStateFlow()
    fun setGlassTilt(v: Boolean) { _glassTilt.value = v; prefs.edit().putBoolean("glass_tilt", v).apply() }
    private val _glassRefraction = intPref("glass_refraction", 50)
    val glassRefraction: StateFlow<Int> = _glassRefraction.asStateFlow()
    fun setGlassRefraction(v: Int) { _glassRefraction.value = v; prefs.edit().putInt("glass_refraction", v).apply() }
    private val _glassThickness = intPref("glass_thickness", 50)
    val glassThickness: StateFlow<Int> = _glassThickness.asStateFlow()
    fun setGlassThickness(v: Int) { _glassThickness.value = v; prefs.edit().putInt("glass_thickness", v).apply() }
    private val _glassBlur = intPref("glass_blur", 30)
    val glassBlur: StateFlow<Int> = _glassBlur.asStateFlow()
    fun setGlassBlur(v: Int) { _glassBlur.value = v; prefs.edit().putInt("glass_blur", v).apply() }
    private val _glassDispersion = intPref("glass_dispersion", 30)
    val glassDispersion: StateFlow<Int> = _glassDispersion.asStateFlow()
    fun setGlassDispersion(v: Int) { _glassDispersion.value = v; prefs.edit().putInt("glass_dispersion", v).apply() }
    private val _glassHighlight = intPref("glass_highlight", 70)
    val glassHighlight: StateFlow<Int> = _glassHighlight.asStateFlow()
    fun setGlassHighlight(v: Int) { _glassHighlight.value = v; prefs.edit().putInt("glass_highlight", v).apply() }
    private val _glassTint = intPref("glass_tint", 35)
    val glassTint: StateFlow<Int> = _glassTint.asStateFlow()
    fun setGlassTint(v: Int) { _glassTint.value = v; prefs.edit().putInt("glass_tint", v).apply() }
    fun resetLiquidGlass() {
        setGlassLens(true); setGlassTilt(false); setGlassRefraction(50); setGlassThickness(50)
        setGlassBlur(30); setGlassDispersion(30); setGlassHighlight(70); setGlassTint(35)
    }

    private val _navSearch = MutableStateFlow(prefs.getBoolean("nav_search", true))
    val navSearch: StateFlow<Boolean> = _navSearch.asStateFlow()
    fun setNavSearch(v: Boolean) { _navSearch.value = v; prefs.edit().putBoolean("nav_search", v).apply() }

    private val _navFollowing = MutableStateFlow(prefs.getBoolean("nav_following", true))
    val navFollowing: StateFlow<Boolean> = _navFollowing.asStateFlow()
    fun setNavFollowing(v: Boolean) { _navFollowing.value = v; prefs.edit().putBoolean("nav_following", v).apply() }

    private val _topRefresh = MutableStateFlow(prefs.getBoolean("top_refresh", true))
    val topRefresh: StateFlow<Boolean> = _topRefresh.asStateFlow()
    fun setTopRefresh(v: Boolean) { _topRefresh.value = v; prefs.edit().putBoolean("top_refresh", v).apply() }

    private val _topLanguage = MutableStateFlow(prefs.getBoolean("top_language", true))
    val topLanguage: StateFlow<Boolean> = _topLanguage.asStateFlow()
    fun setTopLanguage(v: Boolean) { _topLanguage.value = v; prefs.edit().putBoolean("top_language", v).apply() }

    fun resetCustomization() {
        setGlass(true); setGlassStrength(60); setNavSearch(true); setNavFollowing(true); setTopRefresh(true); setTopLanguage(true)
    }
}
