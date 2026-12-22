package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ClockSubTab
import com.example.model.CutoutMetrics
import com.example.model.IslandActivityMode
import com.example.model.IslandTab
import com.example.ui.components.DynamicIslandPill
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.DeskClockScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TuneScreen
import com.example.ui.theme.BackgroundObsidian
import com.example.ui.theme.OrbitIslandTheme
import com.example.ui.theme.SurfaceGlass
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.IslandViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: IslandViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Allow drawing cleanly around the physical front-camera cutout
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(BackgroundObsidian.toArgb()),
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            OrbitIslandTheme(accent = state.preferences.accent) {
                ObserveHardwareCutout(onMetrics = viewModel::updateCutoutMetrics)
                OrbitIslandRoot(
                    viewModel = viewModel,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndListener()
    }
}

@Composable
private fun ObserveHardwareCutout(onMetrics: (CutoutMetrics) -> Unit) {
    val view = LocalView.current
    val density = LocalDensity.current.density

    LaunchedEffect(view, density) {
        val parseAndEmit = { insets: WindowInsetsCompat? ->
            val cutout = insets?.displayCutout
            val topRect = cutout?.boundingRects?.firstOrNull { it.top <= view.height / 4 }
            if (topRect != null && view.width > 0) {
                val widthDp = topRect.width() / density
                val heightDp = topRect.height() / density
                val topDp = (topRect.top / density).coerceAtLeast(4f)
                val centerX = topRect.centerX().toFloat()
                val screenCenter = view.width / 2f
                val deltaDp = (centerX - screenCenter) / density
                onMetrics(
                    CutoutMetrics(
                        hasHardwareCutout = true,
                        widthDp = widthDp,
                        heightDp = heightDp,
                        topDp = topDp,
                        centerOffsetFromCenterDp = deltaDp,
                        description = "Cutout %.0f×%.0f dp · top %.0f dp".format(widthDp, heightDp, topDp),
                    )
                )
            } else {
                onMetrics(
                    CutoutMetrics(
                        hasHardwareCutout = false,
                        widthDp = 30f,
                        heightDp = 30f,
                        topDp = 10f,
                        centerOffsetFromCenterDp = 0f,
                        description = "Adaptive top-center camera anchor",
                    )
                )
            }
        }

        parseAndEmit(ViewCompat.getRootWindowInsets(view))
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            parseAndEmit(insets)
            insets
        }
    }
}

@Composable
private fun OrbitIslandRoot(viewModel: IslandViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val accent = state.preferences.accent.primaryColor

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissionsAndListener()
        if (granted) {
            viewModel.sendStatusBarPing()
        }
    }

    val requestOrPingNotification: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.notificationsGranted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.sendStatusBarPing()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    BackHandler(enabled = state.isIslandExpanded) {
        viewModel.setIslandExpanded(false)
    }
    BackHandler(enabled = !state.isIslandExpanded && !state.isDeskClockMode && state.currentTab != IslandTab.STUDIO) {
        viewModel.selectTab(IslandTab.STUDIO)
    }

    val density = LocalDensity.current
    val statusTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }

    val islandTopAnchor = if (state.cutoutMetrics.hasHardwareCutout) {
        state.cutoutMetrics.topDp.dp.coerceAtLeast(6.dp)
    } else {
        (statusTopDp * 0.4f).coerceAtLeast(10.dp)
    }

    val contentTopPadding = maxOf(
        islandTopAnchor + state.preferences.pillHeightDp.dp + state.preferences.offsetYDp.dp.coerceAtLeast(0.dp),
        statusTopDp + 16.dp,
    ) + 18.dp

    if (state.isDeskClockMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            DeskClockScreen(
                state = state,
                onExit = { viewModel.setDeskClockMode(false) },
                onToggleMusic = viewModel::toggleMusicPlayPause,
            )
            // Keep the live Dynamic Island capsule visible around the camera in Desk Clock mode too
            DynamicIslandPill(
                state = state,
                topAnchorDp = islandTopAnchor,
                onToggleExpand = viewModel::toggleIslandExpanded,
                onCollapse = { viewModel.setIslandExpanded(false) },
                onEnterDeskClock = { viewModel.setDeskClockMode(false) },
                onToggleMusic = viewModel::toggleMusicPlayPause,
                onNextTrack = { viewModel.nextTrack() },
                onPrevTrack = viewModel::previousTrack,
                onSeekMusic = viewModel::seekMusicTo,
                onToggleTimer = viewModel::toggleTimer,
                onAddMinuteTimer = { viewModel.adjustTimerSeconds(60) },
                onResetTimer = viewModel::resetTimer,
                onToggleStopwatch = viewModel::toggleStopwatch,
                onLapStopwatch = viewModel::recordStopwatchLap,
                onResetStopwatch = viewModel::resetStopwatch,
                onAnswerCall = viewModel::answerPreviewCall,
                onDeclineOrEndCall = viewModel::declineOrEndPreviewCall,
                onToggleCallMute = viewModel::toggleCallMute,
                onToggleCallSpeaker = viewModel::toggleCallSpeaker,
            )
        }
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        VoidBlack,
                        BackgroundObsidian,
                        BackgroundObsidian,
                    )
                )
            )
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (useRail) navBottomDp else 0.dp),
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = SurfaceGlass.copy(alpha = 0.96f),
                        contentColor = TextPrimary,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        IslandTab.entries.forEach { tab ->
                            val selected = state.currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon() else tab.inactiveIcon(),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VoidBlack,
                                    selectedTextColor = accent,
                                    indicatorColor = accent,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }
            },
        ) { scaffoldPadding ->
            val bottomContentPad = if (useRail) navBottomDp else scaffoldPadding.calculateBottomPadding()

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = SurfaceGlass,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        IslandTab.entries.forEach { tab ->
                            val selected = state.currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.activeIcon() else tab.inactiveIcon(),
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VoidBlack,
                                    selectedTextColor = accent,
                                    indicatorColor = accent,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary,
                                ),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = state.currentTab,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        },
                        label = "tab_content",
                    ) { tab ->
                        when (tab) {
                            IslandTab.STUDIO -> StudioScreen(
                                state = state,
                                topPadding = contentTopPadding,
                                bottomPadding = bottomContentPad,
                                onSelectMode = { mode, expand ->
                                    when (mode) {
                                        IslandActivityMode.MUSIC -> {
                                            viewModel.setActivityMode(mode, expand)
                                            if (!state.music.isPlaying) {
                                                viewModel.toggleMusicPlayPause()
                                            }
                                        }
                                        IslandActivityMode.CALL_RINGING -> {
                                            viewModel.triggerIncomingCallPreview(alsoPostNotification = false)
                                        }
                                        IslandActivityMode.TIMER -> {
                                            viewModel.setActivityMode(mode, expand)
                                            if (!state.timer.isRunning && state.timer.remainingSeconds == 0) {
                                                viewModel.setTimerPreset(300)
                                            }
                                        }
                                        else -> viewModel.setActivityMode(mode, expand)
                                    }
                                },
                                onToggleExpand = viewModel::toggleIslandExpanded,
                                onEnterDeskClock = { viewModel.setDeskClockMode(true) },
                                onNavigateTab = viewModel::selectTab,
                                onRequestOrPingNotification = requestOrPingNotification,
                                onOpenListenerSettings = viewModel::openNotificationListenerSettings,
                            )

                            IslandTab.MUSIC -> MusicScreen(
                                state = state,
                                topPadding = contentTopPadding,
                                bottomPadding = bottomContentPad,
                                onTogglePlay = viewModel::toggleMusicPlayPause,
                                onSelectTrack = { idx -> viewModel.selectTrack(idx, autoPlay = true) },
                                onNextTrack = { viewModel.nextTrack(autoPlay = true) },
                                onPrevTrack = viewModel::previousTrack,
                                onSeek = viewModel::seekMusicTo,
                                onImportAudio = viewModel::importLocalAudio,
                            )

                            IslandTab.CLOCK -> ClockScreen(
                                state = state,
                                topPadding = contentTopPadding,
                                bottomPadding = bottomContentPad,
                                onSelectSubTab = { sub ->
                                    viewModel.selectClockSubTab(sub)
                                    when (sub) {
                                        ClockSubTab.CLOCK -> viewModel.setActivityMode(IslandActivityMode.CLOCK, false)
                                        ClockSubTab.TIMER -> viewModel.setActivityMode(IslandActivityMode.TIMER, false)
                                        ClockSubTab.STOPWATCH -> viewModel.setActivityMode(IslandActivityMode.STOPWATCH, false)
                                    }
                                },
                                onToggle24Hour = { on -> viewModel.updatePreferences { it.copy(use24HourClock = on) } },
                                onToggleSeconds = { on -> viewModel.updatePreferences { it.copy(showSeconds = on) } },
                                onEnterDeskClock = { viewModel.setDeskClockMode(true) },
                                onPinClockToIsland = { viewModel.setActivityMode(IslandActivityMode.CLOCK, true) },
                                onPingNotification = requestOrPingNotification,
                                onSetTimerPreset = viewModel::setTimerPreset,
                                onAdjustTimer = viewModel::adjustTimerSeconds,
                                onToggleTimer = viewModel::toggleTimer,
                                onResetTimer = viewModel::resetTimer,
                                onToggleStopwatch = viewModel::toggleStopwatch,
                                onLapStopwatch = viewModel::recordStopwatchLap,
                                onResetStopwatch = viewModel::resetStopwatch,
                            )

                            IslandTab.CALLS -> CallsScreen(
                                state = state,
                                topPadding = contentTopPadding,
                                bottomPadding = bottomContentPad,
                                onPreviewCall = { contact, postBanner ->
                                    if (postBanner && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.notificationsGranted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        viewModel.triggerIncomingCallPreview(contact, alsoPostNotification = false)
                                    } else {
                                        viewModel.triggerIncomingCallPreview(contact, alsoPostNotification = postBanner)
                                    }
                                },
                                onAddContact = viewModel::addFavoriteContact,
                                onRemoveContact = viewModel::removeFavoriteContact,
                            )

                            IslandTab.SETTINGS -> TuneScreen(
                                state = state,
                                topPadding = contentTopPadding,
                                bottomPadding = bottomContentPad,
                                onOffsetX = viewModel::updateOffsetX,
                                onOffsetY = viewModel::updateOffsetY,
                                onPillHeight = viewModel::updatePillHeight,
                                onWidthScale = viewModel::updateWidthScale,
                                onSelectAccent = viewModel::updateAccent,
                                onSelectIdleStyle = viewModel::updateIdleStyle,
                                onSelectAnchor = viewModel::updateAnchor,
                                onSelectMotion = viewModel::updateMotionStyle,
                                onUpdatePrefs = viewModel::updatePreferences,
                                onOpenListenerSettings = viewModel::openNotificationListenerSettings,
                                onReset = viewModel::resetPreferences,
                            )
                        }
                    }

                    // Gentle tap-outside scrim only when the Island is expanded
                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.isIslandExpanded,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(140)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { viewModel.setIslandExpanded(false) }
                        )
                    }
                }
            }
        }

        // Persistent Front-Camera Dynamic Island Capsule
        DynamicIslandPill(
            state = state,
            topAnchorDp = islandTopAnchor,
            onToggleExpand = viewModel::toggleIslandExpanded,
            onCollapse = { viewModel.setIslandExpanded(false) },
            onEnterDeskClock = { viewModel.setDeskClockMode(true) },
            onToggleMusic = viewModel::toggleMusicPlayPause,
            onNextTrack = { viewModel.nextTrack() },
            onPrevTrack = viewModel::previousTrack,
            onSeekMusic = viewModel::seekMusicTo,
            onToggleTimer = viewModel::toggleTimer,
            onAddMinuteTimer = { viewModel.adjustTimerSeconds(60) },
            onResetTimer = viewModel::resetTimer,
            onToggleStopwatch = viewModel::toggleStopwatch,
            onLapStopwatch = viewModel::recordStopwatchLap,
            onResetStopwatch = viewModel::resetStopwatch,
            onAnswerCall = viewModel::answerPreviewCall,
            onDeclineOrEndCall = viewModel::declineOrEndPreviewCall,
            onToggleCallMute = viewModel::toggleCallMute,
            onToggleCallSpeaker = viewModel::toggleCallSpeaker,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

private fun IslandTab.activeIcon() = when (this) {
    IslandTab.STUDIO -> Icons.Rounded.AutoAwesome
    IslandTab.MUSIC -> Icons.Rounded.GraphicEq
    IslandTab.CLOCK -> Icons.Rounded.Schedule
    IslandTab.CALLS -> Icons.Rounded.Call
    IslandTab.SETTINGS -> Icons.Rounded.Tune
}

private fun IslandTab.inactiveIcon() = when (this) {
    IslandTab.STUDIO -> Icons.Outlined.AutoAwesome
    IslandTab.MUSIC -> Icons.Outlined.GraphicEq
    IslandTab.CLOCK -> Icons.Outlined.Schedule
    IslandTab.CALLS -> Icons.Outlined.Call
    IslandTab.SETTINGS -> Icons.Outlined.Tune
}
