package com.kicklite.presentation

import androidx.compose.ui.Alignment
import android.annotation.TargetApi
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.Rational
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.kicklite.designsystem.tokens.KdsMotion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import com.kicklite.presentation.home.HomeScreen
import com.kicklite.designsystem.components.KdsFloatingNavBar
import com.kicklite.designsystem.components.glassBackdropSource
import com.kicklite.presentation.player.PlayerScreenWithStream
import com.kicklite.presentation.player.PipModeManager
import com.kicklite.presentation.following.FollowingScreen
import com.kicklite.presentation.search.SearchScreen
import com.kicklite.presentation.channel_profile.ChannelProfileScreen
import com.kicklite.presentation.profile.ProfileScreen
import com.kicklite.presentation.settings.SettingsScreen
import com.kicklite.presentation.settings.ThemeViewModel
import com.kicklite.presentation.settings.DataSaverViewModel
import com.kicklite.presentation.video_player.VideoPlayerScreen
import com.kicklite.presentation.MiniPlayerNew
import com.kicklite.presentation.shared.SharedDataViewModel
import com.kicklite.presentation.shared.MiniPlayerContent
import com.kicklite.domain.model.LiveStream
import com.kicklite.domain.model.ChannelDetails
import com.kicklite.ui.theme.KickLiteTheme
import com.kicklite.R
import dagger.hilt.android.AndroidEntryPoint
import androidx.media3.common.util.UnstableApi
import javax.inject.Inject
import kotlinx.coroutines.launch
import android.Manifest
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.kicklite.presentation.notifications.PlaybackNotificationManager
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.kicklite.domain.model.ThemePreference

@UnstableApi
private val tabOrder = listOf("home", "search", "following", "profile")

private typealias NavScope = androidx.compose.animation.AnimatedContentTransitionScope<androidx.navigation.NavBackStackEntry>

/** +1 / -1 when moving between two bottom tabs (right / left), 0 otherwise. */
private fun tabDirection(scope: NavScope): Int {
    val from = tabOrder.indexOf(scope.initialState.destination.route)
    val to = tabOrder.indexOf(scope.targetState.destination.route)
    return if (from >= 0 && to >= 0 && from != to) (if (to > from) 1 else -1) else 0
}

/** Horizontal slide only (no zoom): tabs slide by position, other screens push from / return to the right. */
private fun slideEnter(scope: NavScope, pop: Boolean): androidx.compose.animation.EnterTransition {
    val d = tabDirection(scope)
    return androidx.compose.animation.slideInHorizontally(KdsMotion.spatial()) { w ->
        if (d != 0) d * w else if (pop) -w / 3 else w
    }
}

private fun slideExit(scope: NavScope, pop: Boolean): androidx.compose.animation.ExitTransition {
    val d = tabDirection(scope)
    return androidx.compose.animation.slideOutHorizontally(KdsMotion.spatial()) { w ->
        if (d != 0) -d * w else if (pop) w else -w / 3
    }
}

/** Plain (non-predictive) back so a swipe always pops exactly one screen, with the slide animation. */
@androidx.compose.runtime.Composable
private fun PlainBack(navController: androidx.navigation.NavController) {
    androidx.activity.compose.BackHandler { navController.popBackStack() }
}

@OptIn(ExperimentalMaterial3Api::class)
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    
    @Inject
    lateinit var pipModeManager: PipModeManager
    
    @Inject
    lateinit var playerManager: com.kicklite.presentation.player.PlayerManager
    
    @Inject
    lateinit var playbackNotificationManager: PlaybackNotificationManager

    @Inject
    lateinit var dataSaverPrefs: com.kicklite.data.local.DataSaverPreferences

    @Inject
    lateinit var kickOAuthManager: com.kicklite.data.remote.KickOAuthManager

    
    private var isVideoPlaying = false
    private var isOnPlayerScreen = false
    private var isOnVideoPlayerScreen = false
    private var currentVideoPlayerViewModel: com.kicklite.presentation.video_player.VideoPlayerViewModel? = null
    private var currentPlayerViewModel: com.kicklite.presentation.player.PlayerViewModel? = null
    private var navController: androidx.navigation.NavHostController? = null
    var sharedDataViewModel: SharedDataViewModel? = null
        private set
    
    private lateinit var notificationPermissionLauncher: ActivityResultLauncher<String>
    
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { kickOAuthManager.handleCallback(this, it) }
        if (intent.getBooleanExtra("open_now_playing", false)) {
            handleNowPlayingNavigation(navController ?: return, sharedDataViewModel ?: return)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.data?.let { kickOAuthManager.handleCallback(this, it) }
        // If launched from notification, we may need to open the now playing screen
    val openNowPlayingFromIntent = intent?.getBooleanExtra("open_now_playing", false) == true
        // Register runtime permission launcher for Android 13+ notifications
        notificationPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            com.kicklite.util.debugLog("DEBUG: POST_NOTIFICATIONS permission granted = $isGranted")
        }
        enableEdgeToEdge()
        
        setContent {
            val themeViewModel: ThemeViewModel = hiltViewModel()
            val appPreferencesViewModel: DataSaverViewModel = hiltViewModel()
            val autoHideNavigation by appPreferencesViewModel.prefs.autoHideNavigation.collectAsState()
            val keepScreenOn by appPreferencesViewModel.prefs.keepScreenOn.collectAsState()
            val hapticsEnabled by appPreferencesViewModel.prefs.hapticsEnabled.collectAsState()
            val themePreference by themeViewModel.themePreference.collectAsState()
            val systemDarkTheme = isSystemInDarkTheme()
            val useDarkTheme = when (themePreference) {
                ThemePreference.AUTO -> systemDarkTheme
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }
            val paletteId by themeViewModel.paletteId.collectAsState()
            val useDynamicColor by themeViewModel.dynamicColor.collectAsState()
            val amoled by themeViewModel.amoled.collectAsState()

            val cardCornersPref by dataSaverPrefs.cardCorners.collectAsState()
            KickLiteTheme(
                shapeScale = when (cardCornersPref) { 0 -> 0.55f; 2 -> 1.35f; else -> 1f },
                darkTheme = useDarkTheme,
                dynamicColor = useDynamicColor,
                paletteId = paletteId,
                amoled = amoled
            ) {
                val uiScale by dataSaverPrefs.uiScale.collectAsState()
                val baseDensity = androidx.compose.ui.platform.LocalDensity.current
                val glassPref by dataSaverPrefs.glass.collectAsState()
                val reduceTransparency by dataSaverPrefs.reduceTransparency.collectAsState()
                val batteryFallback by dataSaverPrefs.batterySaverFallback.collectAsState()
                val powerCtx = androidx.compose.ui.platform.LocalContext.current
                var powerSave by remember {
                    mutableStateOf((powerCtx.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager)?.isPowerSaveMode == true)
                }
                androidx.compose.runtime.DisposableEffect(powerCtx) {
                    val pm = powerCtx.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager
                    val receiver = object : android.content.BroadcastReceiver() {
                        override fun onReceive(c: android.content.Context?, i: android.content.Intent?) {
                            powerSave = pm?.isPowerSaveMode == true
                        }
                    }
                    powerCtx.registerReceiver(receiver, android.content.IntentFilter(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
                    onDispose { runCatching { powerCtx.unregisterReceiver(receiver) } }
                }
                val effectsPaused = batteryFallback && powerSave
                // Solid surfaces when transparency is reduced or Battery Saver asks for it; no lens, blur or tilt sensor then.
                val glassOn = glassPref && !reduceTransparency && !effectsPaused
                val glassStrength by dataSaverPrefs.glassStrength.collectAsState()
                val liquidGlassPref by dataSaverPrefs.liquidGlass.collectAsState()
                val liquidGlassOn = liquidGlassPref && !reduceTransparency && !effectsPaused
                val gLens by dataSaverPrefs.glassLens.collectAsState()
                val gTilt by dataSaverPrefs.glassTilt.collectAsState()
                val gRefraction by dataSaverPrefs.glassRefraction.collectAsState()
                val gThickness by dataSaverPrefs.glassThickness.collectAsState()
                val gBlur by dataSaverPrefs.glassBlur.collectAsState()
                val gDispersion by dataSaverPrefs.glassDispersion.collectAsState()
                val gHighlight by dataSaverPrefs.glassHighlight.collectAsState()
                val gTint by dataSaverPrefs.glassTint.collectAsState()
                val glassBackdrop = com.kicklite.designsystem.components.rememberGlassBackdrop()
                val glassLight = remember { com.kicklite.designsystem.components.GlassLight() }
                val glassConfig = com.kicklite.designsystem.components.GlassConfig(
                    lens = gLens, refraction = gRefraction / 100f, thickness = gThickness / 100f,
                    blur = gBlur / 100f, dispersion = gDispersion / 100f, highlight = gHighlight / 100f,
                    tint = gTint / 100f, tilt = gTilt
                )
                val sensorCtx = androidx.compose.ui.platform.LocalContext.current
                androidx.compose.runtime.DisposableEffect(liquidGlassOn, gTilt) {
                    val sm = sensorCtx.getSystemService(android.content.Context.SENSOR_SERVICE) as? android.hardware.SensorManager
                    val sensor = sm?.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY)
                    if (liquidGlassOn && gTilt && sm != null && sensor != null) {
                        val l = object : android.hardware.SensorEventListener {
                            override fun onSensorChanged(e: android.hardware.SensorEvent) {
                                // gravity x/y -> light direction: tilting the phone moves the highlight
                                val nx = (-e.values[0] / 9.8f).coerceIn(-1f, 1f)
                                val ny = (e.values[1] / 9.8f).coerceIn(-1f, 1f)
                                glassLight.x = glassLight.x + (-0.2f + nx * -0.8f - glassLight.x) * 0.15f
                                glassLight.y = glassLight.y + (-0.9f + ny * 0.5f - glassLight.y) * 0.15f
                            }
                            override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {}
                        }
                        sm.registerListener(l, sensor, android.hardware.SensorManager.SENSOR_DELAY_UI)
                        onDispose { sm.unregisterListener(l) }
                    } else {
                        glassLight.x = -0.5f; glassLight.y = -0.85f
                        onDispose { }
                    }
                }
                val navSearchOn by dataSaverPrefs.navSearch.collectAsState()
                val navFollowingOn by dataSaverPrefs.navFollowing.collectAsState()
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides
                        androidx.compose.ui.unit.Density(baseDensity.density * uiScale / 100f, baseDensity.fontScale),
                    com.kicklite.designsystem.components.LocalGlassStrength provides
                        (if (glassOn) glassStrength / 100f else 0f),
                    com.kicklite.designsystem.components.LocalLiquidGlass provides liquidGlassOn,
                    com.kicklite.designsystem.components.LocalGlassConfig provides glassConfig,
                    com.kicklite.designsystem.components.LocalGlassLight provides glassLight,
                    com.kicklite.designsystem.components.LocalGlassBackdrop provides (if (liquidGlassOn) glassBackdrop else null)
                ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        var showLaunchSplash by remember { mutableStateOf(savedInstanceState == null && dataSaverPrefs.launchAnimation.value) }
                        if (showLaunchSplash) {
                            com.kicklite.presentation.splash.KickParticleSplash(onFinished = { showLaunchSplash = false })
                        }
                        com.kicklite.presentation.about.UpdatePrompt()
                        val showNotifEdu = remember { mutableStateOf(false) }
                        
                        // Show one-time education sheet on first launch (Android 13+ and permission not granted)
                        LaunchedEffect(Unit) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val prefs = this@MainActivity.getSharedPreferences("onboarding_prefs", android.content.Context.MODE_PRIVATE)
                                val shown = prefs.getBoolean("notif_edu_shown", false)
                                if (!granted && !shown) {
                                    showNotifEdu.value = true
                                }
                            }
                        }
                        
                        val navController = rememberNavController()
                        this@MainActivity.navController = navController
                        val sharedDataViewModel: SharedDataViewModel = hiltViewModel()
                        this@MainActivity.sharedDataViewModel = sharedDataViewModel
                        
                        // Setup PlayerManager callback to update SharedDataViewModel and notification
                        LaunchedEffect(Unit) {
                            playerManager.setPlaybackStateCallback { isPlaying ->
                                if (isPlaying) requestNotificationPermissionIfNeeded()
                                sharedDataViewModel.setVideoState(isPlaying, playerManager.getCurrentStreamUrl())
                                playbackNotificationManager.onPlaybackStateChanged(isPlaying)
                            }
                        }
                        
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = navBackStackEntry?.destination?.route
                        
                        // Mini player state
                        val isMiniPlayerVisible by sharedDataViewModel.isMiniPlayerVisible.collectAsState()
                        val miniPlayerContent = sharedDataViewModel.getMiniPlayerContent()
                        
                        // Track selected tab manually to avoid race conditions
                        // Educational bottom sheet for notification permission (first run)
                        if (showNotifEdu.value) {
                            ModalBottomSheet(
                                onDismissRequest = {
                                    showNotifEdu.value = false
                                    this@MainActivity.getSharedPreferences("onboarding_prefs", android.content.Context.MODE_PRIVATE)
                                        .edit().putBoolean("notif_edu_shown", true).apply()
                                }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.notif_permission_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = stringResource(R.string.notif_permission_message),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        OutlinedButton(onClick = {
                                            showNotifEdu.value = false
                                            this@MainActivity.getSharedPreferences("onboarding_prefs", android.content.Context.MODE_PRIVATE)
                                                .edit().putBoolean("notif_edu_shown", true).apply()
                                        }) {
                                            Text(stringResource(R.string.notif_permission_later))
                                        }
                                        Button(onClick = {
                                            // Trigger permission flow then hide
                                            requestNotificationPermissionIfNeeded()
                                            showNotifEdu.value = false
                                            this@MainActivity.getSharedPreferences("onboarding_prefs", android.content.Context.MODE_PRIVATE)
                                                .edit().putBoolean("notif_edu_shown", true).apply()
                                        }) {
                                            Text(stringResource(R.string.notif_permission_allow))
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                            }
                        }
                        val navAuthViewModel: com.kicklite.presentation.settings.KickAuthViewModel = hiltViewModel()
                        val navSignedIn by navAuthViewModel.signedIn.collectAsState()
                        var selectedTab by remember { mutableStateOf("home") }
                    var navBarVisible by remember { mutableStateOf(true) }
                    var isKickChatFocused by remember { mutableStateOf(false) }
                    
                    // Update selected tab based on current route
                    LaunchedEffect(currentRoute) {
                        Log.d("Navigation", "Current route changed to: $currentRoute")
                        navBarVisible = true
                        when (currentRoute) {
                            "home" -> selectedTab = "home"
                            "following" -> selectedTab = "following"
                            "search" -> selectedTab = "search"
                            "settings" -> selectedTab = "settings"
                            "profile" -> selectedTab = "profile"
                            // Don't change selectedTab for player or other screens
                        }
                    }
                    
                    var isFullscreen by remember { mutableStateOf(false) }
                    
                    // Observe PiP mode state
                    val isPipMode by sharedDataViewModel.isPipMode.collectAsState()
                        // If we were launched from notification, navigate to now playing once
                        LaunchedEffect(openNowPlayingFromIntent) {
                            if (openNowPlayingFromIntent) {
                                handleNowPlayingNavigation(navController, sharedDataViewModel)
                                this@MainActivity.intent?.removeExtra("open_now_playing")
                            }
                        }
                    
                    // Determine if we should show bottom bar
                    val isMainScreen = currentRoute in listOf("home", "following", "search", "profile")
                    val isPlayerScreen = currentRoute == "player"
                    val isChannelProfileScreen = currentRoute?.startsWith("channel_profile") == true
                    val shouldShowMiniPlayer = isMiniPlayerVisible && miniPlayerContent != null && !isPlayerScreen && !isPipMode
                    val shouldShowBottomBar = !isPipMode && !isKickChatFocused && (isMainScreen || (shouldShowMiniPlayer && (isMainScreen || isChannelProfileScreen)))

                    // Keep the display awake only while the user is actively watching media.
                    DisposableEffect(currentRoute, keepScreenOn) {
                        val isWatchingMedia = currentRoute == "player" ||
                            currentRoute?.startsWith("video_player") == true ||
                            currentRoute?.startsWith("clip_player") == true
                        if (keepScreenOn && isWatchingMedia) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                        onDispose {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                    
                    // Debug messages
                    com.kicklite.util.debugLog("DEBUG: Route='$currentRoute', isMainScreen=$isMainScreen, isPlayerScreen=$isPlayerScreen, isChannelProfile=$isChannelProfileScreen, isMiniPlayerVisible=$isMiniPlayerVisible, hasContent=${miniPlayerContent != null}, shouldShowMiniPlayer=$shouldShowMiniPlayer, shouldShowBottomBar=$shouldShowBottomBar, isPipMode=$isPipMode")
                    
                    if (isPipMode && !isPlayerScreen) {
                        // In PiP mode, show minimal UI - just the player content
                        Box(modifier = Modifier.fillMaxSize()) {
                            // The player content is already showing in PiP window
                            // Just need a minimal container
                        }
                    } else {
                        // Normal mode with Scaffold
                        Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                contentColor = MaterialTheme.colorScheme.onBackground,
                                modifier = if (!isFullscreen) Modifier.systemBarsPadding() else Modifier,
                                bottomBar = {
                                    if (shouldShowBottomBar && !isFullscreen) {
                                        Column {
                                        // Navigation Bar - only show on main screens
                                        AnimatedVisibility(
                                            visible = isMainScreen &&
                                                (currentRoute != "home" || !autoHideNavigation || navBarVisible),
                                            enter = fadeIn(KdsMotion.effects()) + slideInVertically(KdsMotion.spatial()) { it / 2 },
                                            exit = fadeOut(KdsMotion.effects()) + slideOutVertically(KdsMotion.spatial()) { it / 2 }
                                        ) {
                                            KdsFloatingNavBar(
                                                selectedTab = selectedTab,
                                                hapticsEnabled = hapticsEnabled,
                                                showSearch = navSearchOn,
                                                showFollowing = navFollowingOn,
                                                onTabSelected = { destination ->
                                                    if (destination == "profile" && !navSignedIn) {
                                                        // Logged out: the Profile tab starts Kick login instead.
                                                        navAuthViewModel.startLogin(this@MainActivity)
                                                    } else if (selectedTab != destination) {
                                                        selectedTab = destination
                                                        navController.navigate(destination) {
                                                            popUpTo("home") { saveState = true }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        }
                                    }
                                },
                            ) { _ ->
                        Box(
                            Modifier.fillMaxSize().let {
                                if (liquidGlassOn && gLens) it.glassBackdropSource(glassBackdrop) else it
                            }
                        ) {
                        val behindEffect by dataSaverPrefs.backgroundEffect.collectAsState()
                        if (!effectsPaused && (currentRoute == "home" || currentRoute == "following" || currentRoute == "search")) {
                            com.kicklite.presentation.shared.AmbientEffect(behindEffect)
                        }
                        NavHost(
                            navController = navController,
                            startDestination = "home",
                            modifier = Modifier.fillMaxSize(),
                            enterTransition = { slideEnter(this, pop = false) },
                            exitTransition = { slideExit(this, pop = false) },
                            popEnterTransition = { slideEnter(this, pop = true) },
                            popExitTransition = { slideExit(this, pop = true) }
                        ) {
                            composable("home") {
                                HomeScreen(
                                    onStreamClick = { stream: LiveStream ->
                                        sharedDataViewModel.setSelectedStream(stream)
                                        navController.navigate("player")
                                    },
                                    onChannelClick = { username: String ->
                                        navController.navigate("channel_profile/$username")
                                    },
                                    onSettingsClick = { navController.navigate("settings") },
                                    onProfileClick = { navController.navigate("profile") },
                                    onAboutClick = { navController.navigate("about") },
                                    onSearchClick = { navController.navigate("search") { launchSingleTop = true } },
                                    modifier = Modifier.fillMaxSize(),
                                    onScrollDirectionChanged = { scrollingDown ->
                                        if (autoHideNavigation) navBarVisible = !scrollingDown
                                    }
                                )
                            }
                            composable("following") {
                                PlainBack(navController)
                                FollowingScreen(
                                    onStreamClick = { stream: LiveStream ->
                                        sharedDataViewModel.setSelectedStream(stream)
                                        navController.navigate("player")
                                    },
                                    onChannelClick = { username: String ->
                                        navController.navigate("channel_profile/$username")
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            composable("search") {
                                PlainBack(navController)
                                SearchScreen(
                                    onChannelClick = { username: String ->
                                        navController.navigate("channel_profile/$username")
                                    },
                                    onCategoryClick = { categorySlug: String ->
                                        // TODO: Navigate to category screen when implemented
                                    }
                                )
                            }
                            composable("profile") {
                                PlainBack(navController)
                                ProfileScreen(
                                    onBack = { navController.popBackStack() },
                                    onOpenChannel = { slug: String ->
                                        navController.navigate("channel_profile/$slug")
                                    },
                                    onOpenFollowing = {
                                        navController.navigate("following") { launchSingleTop = true }
                                    },
                                    onOpenSettings = { navController.navigate("settings") },
                                    onOpenAbout = { navController.navigate("about") }
                                )
                            }
                            composable("about") {
                                PlainBack(navController)
                                com.kicklite.presentation.about.AboutScreen(onBack = { navController.popBackStack() })
                            }
                            composable("settings") {
                                PlainBack(navController)
                                SettingsScreen(
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                            composable("channel_profile/{username}") { backStackEntry ->
                                PlainBack(navController)
                                val username = backStackEntry.arguments?.getString("username") ?: ""
                                ChannelProfileScreen(
                                    username = username,
                                    onNavigateBack = { navController.popBackStack() },
                                    onVideoClick = { videoId ->
                                        navController.navigate("video_player/$username/$videoId") {
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onLiveStreamClick = { channelDetails ->
                                        // Create LiveStream from ChannelDetails and navigate to player
                                        sharedDataViewModel.setSelectedStreamFromChannel(channelDetails)
                                        navController.navigate("player")
                                    }, 
                                    onClipClick = { title, url, views, durationSec, date ->
                                        val encodedTitle = android.net.Uri.encode(title)
                                        val encodedUrl = android.net.Uri.encode(url)
                                        val v = views ?: -1
                                        val d = durationSec ?: -1
                                        val encodedDate = android.net.Uri.encode(date ?: "")
                                        navController.navigate("clip_player?title=$encodedTitle&url=$encodedUrl&views=$v&duration=$d&date=$encodedDate")
                                    }
                                )
                            }
                            composable("video_player/{username}/{videoId}") { backStackEntry ->
                                val username = backStackEntry.arguments?.getString("username") ?: ""
                                val videoId = backStackEntry.arguments?.getString("videoId") ?: ""
                                
                                val videoPlayerViewModel: com.kicklite.presentation.video_player.VideoPlayerViewModel = hiltViewModel()
                                
                                // Track video player screen state
                                DisposableEffect(Unit) {
                                    isOnVideoPlayerScreen = true
                                    currentVideoPlayerViewModel = videoPlayerViewModel
                                    onDispose {
                                        isOnVideoPlayerScreen = false
                                        currentVideoPlayerViewModel = null
                                    }
                                }
                                
                                VideoPlayerScreen(
                                    videoId = videoId,
                                    username = username,
                                    onNavigateBack = { navController.popBackStack() },
                                    onFullscreenChange = { fullscreen ->
                                        isFullscreen = fullscreen
                                        requestedOrientation = if (fullscreen) {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        }
                                        
                                        if (fullscreen) {
                                            enableImmersiveMode()
                                        } else {
                                            disableImmersiveMode()
                                        }
                                    },
                                    viewModel = videoPlayerViewModel
                                )
                            }
                            composable("clip_player?title={title}&url={url}&views={views}&duration={duration}&date={date}") { backStackEntry ->
                                val title = backStackEntry.arguments?.getString("title")
                                val url = backStackEntry.arguments?.getString("url")
                                val views = backStackEntry.arguments?.getString("views")?.toIntOrNull()?.takeIf { it >= 0 }
                                val duration = backStackEntry.arguments?.getString("duration")?.toIntOrNull()?.takeIf { it >= 0 }
                                val date = backStackEntry.arguments?.getString("date")?.ifBlank { null }
                                com.kicklite.presentation.clip.ClipPlayerScreen(
                                    title = title,
                                    url = url,
                                    views = views,
                                    durationSec = duration,
                                    date = date,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable("player") {
                                PlainBack(navController)
                                // Hide mini player when entering full player
                                LaunchedEffect(Unit) {
                                    sharedDataViewModel.hideMiniPlayer()
                                }
                                
                                // Track player screen state
                                val playerViewModel: com.kicklite.presentation.player.PlayerViewModel = hiltViewModel()
                                DisposableEffect(Unit) {
                                    isOnPlayerScreen = true
                                    currentPlayerViewModel = playerViewModel
                                    onDispose {
                                        isOnPlayerScreen = false
                                        currentPlayerViewModel = null
                                    }
                                }
                                
                                // Show mini player again when leaving player screen
                                DisposableEffect(Unit) {
                                    onDispose {
                                        val selectedStream = sharedDataViewModel.getSelectedStream()
                                        if (selectedStream != null) {
                                            sharedDataViewModel.showMiniPlayer(selectedStream)
                                        }
                                    }
                                }
                                
                                val selectedStream = sharedDataViewModel.getSelectedStream()
                                if (selectedStream != null) {
                                    PlayerScreenWithStream(
                                        stream = selectedStream,
                                        viewModel = playerViewModel,
                                        onBackClick = { 
                                            Log.d("Navigation", "Player back clicked")
                                            // Show mini player with current stream
                                            if (selectedStream != null) {
                                                sharedDataViewModel.showMiniPlayer(selectedStream)
                                            }
                                            // Reset orientation when leaving player
                                            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                            // Disable immersive mode
                                            disableImmersiveMode()
                                            // Pop back to previous screen (home or following)
                                            val popResult = navController.popBackStack()
                                            Log.d("Navigation", "PopBackStack result: $popResult")
                                            // Don't clear stream data since mini player needs it
                                        },
                                        onChannelClick = { username ->
                                            navController.navigate("channel_profile/$username")
                                        },
                                        onFullscreenChange = { fullscreen ->
                                            isFullscreen = fullscreen
                                            requestedOrientation = if (fullscreen) {
                                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                            } else {
                                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                            }
                                            
                                            // Enable/disable immersive mode
                                            if (fullscreen) {
                                                enableImmersiveMode()
                                            } else {
                                                disableImmersiveMode()
                                            }
                                        }
                                    )
                                } else {
                                    // Fallback - navigate back to home if no stream selected
                                    LaunchedEffect(Unit) {
                                        navController.navigate("home") {
                                            popUpTo("home") {
                                                inclusive = false
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val bgEffect by dataSaverPrefs.backgroundEffect.collectAsState()
                        // Only on calm pages: never over the player, chat, channel pages or the stream/video cards.
                        if (!effectsPaused && (currentRoute == "settings" || currentRoute == "about" || currentRoute == "profile")) {
                            com.kicklite.presentation.shared.AmbientEffect(bgEffect)
                        }
                        // Floating mini player overlay (above content, bottom-right, above the nav bar)
                        Box(
                            Modifier.fillMaxSize().padding(bottom = if (shouldShowBottomBar) 92.dp else 0.dp),
                            contentAlignment = Alignment.BottomEnd
                        ) {
                                            // Floating mini player
                                            if (shouldShowMiniPlayer) {
                                            FloatingMiniPlayer(
                                                content = miniPlayerContent!!,
                                                isVisible = isMiniPlayerVisible,
                                                onDismiss = {
                                                    sharedDataViewModel.hideMiniPlayer()
                                                    // Stop video when mini player is dismissed
                                                    playerManager.stop()
                                                },
                                                onTap = {
                                                    // Navigate to appropriate player screen based on content type
                                                    when (val content = miniPlayerContent) {
                                                        is MiniPlayerContent.LiveStreamContent -> {
                                                            sharedDataViewModel.setSelectedStream(content.stream)
                                                            sharedDataViewModel.hideMiniPlayer()
                                                            navController.navigate("player")
                                                        }
                                                        is MiniPlayerContent.VideoContent -> {
                                                            sharedDataViewModel.hideMiniPlayer()
                                                            navController.navigate("video_player/${content.username}/${content.video.id}") {
                                                                launchSingleTop = true
                                                                restoreState = true
                                                            }
                                                        }
                                                        is MiniPlayerContent.ClipContent -> {
                                                            sharedDataViewModel.hideMiniPlayer()
                                                            val encodedTitle = android.net.Uri.encode(content.title)
                                                            val encodedUrl = android.net.Uri.encode(content.url)
                                                            val v = content.views ?: 0
                                                            val d = content.durationSec ?: 0
                                                            val encodedDate = android.net.Uri.encode(content.date ?: "")
                                                            navController.navigate("clip_player?title=$encodedTitle&url=$encodedUrl&views=$v&duration=$d&date=$encodedDate")
                                                        }
                                                        null -> {
                                                            // Handle null case - shouldn't happen but required for exhaustive when
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                        
                        }
                        }
                    }
                }
                }
            }
        }
            }
        }
    }

    // onNewIntent is declared above so OAuth deep-links and notification intents share one handler.

    private fun handleNowPlayingNavigation(navController: androidx.navigation.NavController, shared: SharedDataViewModel) {
        // First attempt: existing selected stream
        val selected = shared.getSelectedStream()
        if (selected != null) {
            if (navController.currentDestination?.route != "player") {
                navController.navigate("player") {
                    launchSingleTop = true
                    restoreState = true
                }
            }
            return
        }
        // Second: mini player content
        val mini = shared.getMiniPlayerContent()
        when (mini) {
            is MiniPlayerContent.LiveStreamContent -> {
                shared.setSelectedStream(mini.stream)
                if (navController.currentDestination?.route != "player") {
                    navController.navigate("player") {
                        launchSingleTop = true
                        restoreState = true
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                    }
                }
                return
            }
            is MiniPlayerContent.VideoContent -> {
                if (navController.currentDestination?.route?.startsWith("video_player") != true) {
                    navController.navigate("video_player/${mini.username}/${mini.video.id}") {
                        launchSingleTop = true
                        restoreState = true
                    }
                }
                return
            }
            else -> Unit
        }
        // Third: reconstruct from intent extras (for cold start without ViewModel state yet)
        intent?.let { i ->
            when (i.getStringExtra("np_type")) {
                "live" -> {
                    val stream = try {
                        com.kicklite.domain.model.LiveStream(
                            id = i.getStringExtra("live_id") ?: return,
                            title = i.getStringExtra("live_title") ?: "",
                            viewerCount = i.getIntExtra("live_viewers", 0), // EXPECT Int
                            thumbnail = i.getStringExtra("live_thumbnail")?.takeIf { it.isNotBlank() }?.let { src ->
                                com.kicklite.domain.model.StreamThumbnail(src)
                            },
                            startTime = i.getStringExtra("live_start") ?: "",
                            channel = com.kicklite.domain.model.StreamChannel(
                                id = run {
                                    val direct = i.getLongExtra("live_channel_id", Long.MIN_VALUE)
                                    if (direct != Long.MIN_VALUE) direct else i.getIntExtra("live_channel_id", 0).toLong()
                                },
                                slug = i.getStringExtra("live_channel_slug") ?: "",
                                profilePic = i.getStringExtra("live_channel_profile") ?: "",
                                username = i.getStringExtra("live_channel_username") ?: ""
                            ),
                            category = com.kicklite.domain.model.StreamCategory(
                                id = i.getLongExtra("live_category_id", -1L).let { if (it == -1L) i.getIntExtra("live_category_id", 0).toLong() else it },
                                name = i.getStringExtra("live_category_name") ?: "",
                                slug = i.getStringExtra("live_category_slug") ?: ""
                            ),
                            language = i.getStringExtra("live_language") ?: "",
                            isMature = i.getBooleanExtra("live_is_mature", false),
                            tags = (i.getStringExtra("live_tags") ?: "").split(',').filter { it.isNotBlank() }
                        )
                    } catch (_: Exception) { null }
                    if (stream != null) {
                        shared.setSelectedStream(stream)
                        if (navController.currentDestination?.route != "player") {
                            navController.navigate("player") {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                            }
                        }
                        return
                    }
                }
                "video" -> {
                    val username = i.getStringExtra("video_username") ?: return
                    val videoId = i.getStringExtra("video_id") ?: return
                    if (navController.currentDestination?.route?.startsWith("video_player") != true) {
                        navController.navigate("video_player/$username/$videoId") {
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                    return
                }
            }
        }
        // Fallback: go home
        navController.navigate("home")
    }

    private fun enableImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Use WindowInsetsController for API 30+
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            // Use deprecated flags for older versions
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    )
        }
    }

    private fun disableImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Use WindowInsetsController for API 30+
            window.insetsController?.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
        } else {
            // Use deprecated flags for older versions
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )
        }
    }

    fun setVideoPlayingState(isPlaying: Boolean, isOnPlayer: Boolean) {
        this.isVideoPlaying = isPlaying
        this.isOnPlayerScreen = isOnPlayer
        playbackNotificationManager.onPlaybackStateChanged(isPlaying)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    params.setAutoEnterEnabled(isPlaying && isOnPlayer && dataSaverPrefs.pipEnabled.value)
                }
                setPictureInPictureParams(params.build())
            }
        }
    }

    fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                // Show system dialog; it's okay to request in response to a user action like starting playback
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // "Background play" off: stop audio/video when the app is no longer on screen (PiP excepted).
        if (!dataSaverPrefs.backgroundPlay.value && !isInPictureInPictureMode) {
            runCatching {
                if (playerManager.exoPlayer?.isPlaying == true) pausedByStop = true
                playerManager.pause()
            }
        }
    }

    private var pausedByStop = false

    override fun onStart() {
        super.onStart()
        // Coming back to the app: resume what we paused ourselves so the mini player isn't left frozen.
        if (pausedByStop) {
            pausedByStop = false
            runCatching { playerManager.play() }
        }
    }

    /** Enter system PiP when leaving the app during active live playback. */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            isVideoPlaying && isOnPlayerScreen && !isInPictureInPictureMode &&
            dataSaverPrefs.pipEnabled.value
        ) {
            enterPipModeForLiveStream()
        }
    }

    private fun enterPipModeForVideo() {
        try {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            
            val pipResult = enterPictureInPictureMode(params)
            if (pipResult) {
                currentVideoPlayerViewModel?.onPipModeEntered()
                com.kicklite.util.debugLog("DEBUG: Successfully entered PiP mode for video")
            } else {
                currentVideoPlayerViewModel?.clearPipRequest()
                com.kicklite.util.debugLog("DEBUG: Failed to enter PiP mode for video")
            }
        } catch (e: Exception) {
            currentVideoPlayerViewModel?.clearPipRequest()
            com.kicklite.util.debugLog("DEBUG: Exception entering PiP mode for video: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private fun enterPipModeForLiveStream() {
        try {
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(true)
            }
            val pipResult = enterPictureInPictureMode(builder.build())
            if (pipResult) {
                currentPlayerViewModel?.onPipModeEnter()
                com.kicklite.util.debugLog("DEBUG: Successfully entered PiP mode for live stream")
            } else {
                com.kicklite.util.debugLog("DEBUG: Failed to enter PiP mode for live stream")
            }
        } catch (e: Exception) {
            com.kicklite.util.debugLog("DEBUG: Exception entering PiP mode for live stream: ${e.message}")
            e.printStackTrace()
        }
    }

    @TargetApi(26)
    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        }
        
        if (isInPictureInPictureMode) {
            // Entered PiP mode
            com.kicklite.util.debugLog("DEBUG: Entered Picture-in-Picture mode")
            currentVideoPlayerViewModel?.onPipModeEntered()
            currentPlayerViewModel?.onPipModeEnter()
        } else {
            // Exited PiP mode
            com.kicklite.util.debugLog("DEBUG: Exited Picture-in-Picture mode")
            currentVideoPlayerViewModel?.onPipModeExited()
            currentPlayerViewModel?.onPipModeExit()
        }
        
        sharedDataViewModel?.setPipMode(isInPictureInPictureMode)
        pipModeManager.setPipMode(isInPictureInPictureMode)
    }
}
