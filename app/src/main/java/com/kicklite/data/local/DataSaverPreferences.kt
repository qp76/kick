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
}
