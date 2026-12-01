package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.StrmchsrViewModel
import com.example.ui.components.AtmosphericWindowCanvas
import com.example.ui.components.StrmchsrSplashScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.NoaaRadioScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StormTrackerScreen
import com.example.ui.theme.DopplerCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorderHighlight
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.LocalGlassStyle
import com.example.ui.theme.MistSilver
import com.example.ui.theme.StrmchsrTheme

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_RADAR = "radar"
const val ROUTE_TRACKER = "storm_tracker"
const val ROUTE_RADIO = "noaa_radio"
const val ROUTE_SETTINGS = "settings"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

private val StrmchsrDestinations = listOf(
    NavDestination(ROUTE_DASHBOARD, R.string.nav_window, Icons.Default.Window, "nav_tab_window"),
    NavDestination(ROUTE_RADAR, R.string.nav_radar, Icons.Default.Radar, "nav_tab_radar"),
    NavDestination(ROUTE_TRACKER, R.string.nav_storms, Icons.Default.Thunderstorm, "nav_tab_cells"),
    NavDestination(ROUTE_RADIO, R.string.nav_radio, Icons.Default.Radio, "nav_tab_radio"),
    NavDestination(ROUTE_SETTINGS, R.string.nav_settings, Icons.Default.Tune, "nav_tab_config")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            StrmchsrApp()
        }
    }
}

@Composable
fun StrmchsrApp(
    viewModel: StrmchsrViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StrmchsrTheme(
        themePreset = state.preferences.themePreset,
        panelShape = state.preferences.panelShape,
        panelOpacity = state.preferences.panelOpacity
    ) {
        StrmchsrAppContent(state = state, viewModel = viewModel)
    }
}

@Composable
private fun StrmchsrAppContent(
    state: com.example.ui.StrmchsrUiState,
    viewModel: StrmchsrViewModel
) {
    val style = LocalGlassStyle.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        viewModel.onPermissionStatusChanged()
        if (grants.values.any { it }) {
            viewModel.requestCurrentGpsAndRefresh()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.onPermissionStatusChanged()
    }

    // Prompt once for notification permission on Android 13+ so emergency alerts can fire immediately
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Signature Live Weather Window Canvas rendered behind all translucent glass panes
        AtmosphericWindowCanvas(
            skyState = state.skyState,
            windMph = state.telemetry.windMph,
            modifier = Modifier.fillMaxSize()
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = style.panelBaseColor.copy(alpha = (style.panelOpacity + 0.16f).coerceIn(0.35f, 0.94f)),
                        contentColor = FrostWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Spacer(modifier = Modifier.weight(0.5f))
                        StrmchsrDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = style.primaryAccent,
                                    selectedTextColor = FrostWhite,
                                    indicatorColor = style.primaryAccent.copy(alpha = 0.24f),
                                    unselectedIconColor = MistSilver,
                                    unselectedTextColor = MistSilver
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                state = state,
                                onRefresh = { viewModel.refreshTelemetry() },
                                onRequestLocation = {
                                    if (state.hasLocationPermission) {
                                        viewModel.requestCurrentGpsAndRefresh()
                                    } else {
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                                Manifest.permission.ACCESS_FINE_LOCATION
                                            )
                                        )
                                    }
                                },
                                onSearchQueryChange = viewModel::onCitySearchQueryChanged,
                                onSelectCity = viewModel::selectCity,
                                onOpenRadar = { navigateToTab(ROUTE_RADAR) },
                                onOpenStormCells = { navigateToTab(ROUTE_TRACKER) },
                                onOpenRadio = { navigateToTab(ROUTE_RADIO) },
                                onToggleRadioPlayback = viewModel::toggleRadioPlayback,
                                onInspectAlertOnRadar = { alert ->
                                    viewModel.focusAlertOnRadar(alert)
                                    navigateToTab(ROUTE_RADAR)
                                },
                                onDismissBanner = viewModel::dismissBanner,
                                onSelectTheme = viewModel::setThemePreset,
                                onSelectPanelShape = viewModel::setPanelShape,
                                onPanelOpacityChange = viewModel::setPanelOpacity
                            )
                        }

                        composable(ROUTE_RADAR) {
                            RadarScreen(
                                state = state,
                                tileManager = viewModel.tileManager,
                                onSelectLayer = viewModel::selectRadarLayer,
                                onToggleLoop = viewModel::toggleRadarLoop,
                                onSelectFrameIndex = viewModel::setRadarFrameIndex,
                                onOpacityChange = viewModel::setRadarOpacity,
                                onTogglePolygons = viewModel::toggleStormPolygonsOnRadar,
                                onViewportChanged = viewModel::updateRadarViewport,
                                onCenterOnUser = viewModel::centerRadarOnUser,
                                onSelectAlert = viewModel::selectRadarAlert,
                                onDownloadOfflineRegion = viewModel::downloadCurrentRadarRegionOffline
                            )
                        }

                        composable(ROUTE_TRACKER) {
                            StormTrackerScreen(
                                state = state,
                                onSelectFilter = viewModel::setPhenomenonFilter,
                                onTogglePinnedOnly = viewModel::togglePinnedOnly,
                                onTogglePinAlert = viewModel::togglePinAlert,
                                onLocateOnRadar = { alert ->
                                    viewModel.focusAlertOnRadar(alert)
                                    navigateToTab(ROUTE_RADAR)
                                },
                                onRefresh = { viewModel.refreshTelemetry() }
                            )
                        }

                        composable(ROUTE_RADIO) {
                            NoaaRadioScreen(
                                state = state,
                                onTogglePlayback = viewModel::toggleRadioPlayback,
                                onSelectStation = viewModel::selectRadioStation,
                                onSelectMode = viewModel::setRadioMode,
                                onAutoTuneNearest = viewModel::autoTuneNearestRadioStation
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onTogglePhenomenon = viewModel::toggleTrackedPhenomenon,
                                onSetNotificationEventEnabled = viewModel::setNotificationEventEnabled,
                                onSelectAlertTone = viewModel::selectAlertTone,
                                onPreviewAlertTone = viewModel::previewAlertTone,
                                onSelectMinSeverity = viewModel::setMinAlertSeverity,
                                onSelectRadius = viewModel::setAlertRadiusMiles,
                                onSetUseMetric = viewModel::setUseMetric,
                                onSetHapticsEnabled = viewModel::setHapticsEnabled,
                                onSelectHapticIntensity = viewModel::setHapticIntensity,
                                onTestTornadoHaptic = viewModel::triggerTestTornadoHaptic,
                                onTestBarometricHaptic = viewModel::triggerTestBarometricHaptic,
                                onSetBackgroundAlerts = viewModel::setBackgroundAlertsEnabled,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onSendTestEmergencyAlert = viewModel::sendTestEmergencyNotification,
                                onSetOfflineModeOnly = viewModel::setOfflineModeOnly,
                                onDownloadOfflineRegion = viewModel::downloadCurrentRadarRegionOffline,
                                onDeleteOfflineRegion = viewModel::deleteOfflineRegion,
                                onClearOfflineCache = viewModel::clearAllOfflineCache,
                                onSelectTheme = viewModel::setThemePreset,
                                onSelectPanelShape = viewModel::setPanelShape,
                                onPanelOpacityChange = viewModel::setPanelOpacity
                            )
                        }
                    }

                    // Floating Frosted Glass Navigation Bar on Compact Devices
                    if (!useNavigationRail) {
                        GlassBottomNavBar(
                            currentRoute = currentRoute,
                            onSelectRoute = ::navigateToTab,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Animated STRMCHSR Transparent Cutout Thunderstorm Loading Screen
        AnimatedVisibility(
            visible = !state.isSplashFinished,
            exit = fadeOut(animationSpec = tween(durationMillis = 550))
        ) {
            StrmchsrSplashScreen(
                progress = state.splashProgress,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun GlassBottomNavBar(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalGlassStyle.current
    val shape = style.panelShape(1f)
    val navAlpha = (style.panelOpacity + 0.16f).coerceIn(0.28f, 0.94f)
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            style.panelBaseColor.copy(alpha = navAlpha),
            style.panelBottomColor.copy(alpha = (navAlpha + 0.06f).coerceAtMost(0.96f))
        )
    )
    val rimBrush = Brush.linearGradient(
        colors = listOf(style.borderHighlight, style.borderSubtle, style.primaryAccent.copy(alpha = 0.25f))
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush, shape)
            .border(style.borderWidth, rimBrush, shape)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        StrmchsrDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            val itemShape = style.chipShape()
            Column(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 52.dp)
                    .clip(itemShape)
                    .background(if (selected) style.primaryAccent.copy(alpha = 0.24f) else Color.Transparent)
                    .clickable { onSelectRoute(dest.route) }
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .testTag(dest.testTag),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = dest.icon,
                    contentDescription = stringResource(dest.labelRes),
                    tint = if (selected) style.primaryAccent else MistSilver,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(dest.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) FrostWhite else MistSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
