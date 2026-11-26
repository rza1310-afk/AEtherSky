package com.example

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.SkyViewModel
import com.example.ui.components.CelestialInspectorSheet
import com.example.ui.components.ObservatorySettingsSheet
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.SkyViewScreen
import com.example.ui.screens.TonightScreen
import com.example.ui.theme.AetherSkyTheme
import kotlinx.serialization.Serializable

@Serializable
object SkyRoute

@Serializable
object TonightRoute

@Serializable
object CatalogRoute

private data class TopLevelDestination(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            AetherSkyApp()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AetherSkyApp(providedViewModel: SkyViewModel? = null) {
    val context = LocalContext.current
    val viewModel: SkyViewModel = providedViewModel ?: run {
        val app = (context.findActivity()?.application ?: context.applicationContext) as? Application
        if (app != null) {
            viewModel(factory = SkyViewModel.provideFactory(app))
        } else {
            viewModel()
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.startSensorsAndPositioning()
                Lifecycle.Event.ON_PAUSE -> viewModel.stopSensorsAndPositioning()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopSensorsAndPositioning()
        }
    }

    val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.onLocationPermissionResult()
    }

    var hasPromptedAutoLocation by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.settings.autoDetectLocation) {
        if (uiState.settings.autoDetectLocation && !viewModel.hasAnyLocationPermission() && !hasPromptedAutoLocation) {
            hasPromptedAutoLocation = true
            locationPermissionLauncher.launch(locationPermissions)
        }
    }

    val destinations = listOf(
        TopLevelDestination(
            route = SkyRoute,
            labelRes = R.string.nav_sky,
            selectedIcon = Icons.Filled.Explore,
            unselectedIcon = Icons.Outlined.Explore,
            testTag = "nav_sky"
        ),
        TopLevelDestination(
            route = TonightRoute,
            labelRes = R.string.nav_tonight,
            selectedIcon = Icons.Filled.NightlightRound,
            unselectedIcon = Icons.Outlined.NightlightRound,
            testTag = "nav_tonight"
        ),
        TopLevelDestination(
            route = CatalogRoute,
            labelRes = R.string.nav_catalog,
            selectedIcon = Icons.Filled.AutoAwesome,
            unselectedIcon = Icons.Outlined.AutoAwesome,
            testTag = "nav_catalog"
        )
    )

    AetherSkyTheme(nightVisionMode = uiState.settings.nightVisionMode) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val isOnSkyRoute = currentDestination?.hasRoute(SkyRoute::class) ?: true
        val isImmersiveFullscreen = uiState.isFullscreen && isOnSkyRoute

        // Immersive Fullscreen system bar control
        LaunchedEffect(isImmersiveFullscreen) {
            val window = context.findActivity()?.window ?: return@LaunchedEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isImmersiveFullscreen) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }

        fun navigateTo(route: Any) {
            if (route != SkyRoute && uiState.isFullscreen) {
                viewModel.setFullscreen(false)
            }
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useNavRail && !isImmersiveFullscreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            tonalElevation = 4.dp
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentDestination?.hasRoute(dest.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (useNavRail && !isImmersiveFullscreen) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentDestination?.hasRoute(dest.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        NavHost(
                            navController = navController,
                            startDestination = SkyRoute
                        ) {
                            composable<SkyRoute> {
                                SkyViewScreen(
                                    uiState = uiState,
                                    onToggleArCamera = viewModel::setArCameraActive,
                                    onToggleFullscreen = viewModel::toggleFullscreen,
                                    onToggleSensorTracking = viewModel::toggleSensorTracking,
                                    onPan = viewModel::panView,
                                    onZoom = viewModel::zoomFov,
                                    onResetFov = viewModel::resetFov,
                                    onInspectObject = viewModel::inspectObject,
                                    onClearLocate = viewModel::clearLocateAndTrack,
                                    onToggleTimeScrubber = viewModel::toggleTimeScrubber,
                                    onTimeOffsetChange = viewModel::setTimeOffsetMinutes,
                                    onResetTimeNow = viewModel::resetTimeToNow,
                                    onToggleNightVision = viewModel::toggleNightVision,
                                    onOpenSettings = { viewModel.setSettingsSheetOpen(true) },
                                    onRequestLocationAccess = {
                                        locationPermissionLauncher.launch(locationPermissions)
                                    },
                                    onPhotoCaptured = viewModel::onPhotoCaptured,
                                    onPhotoCaptureFailed = viewModel::onPhotoCaptureFailed,
                                    onDismissCaptureBanner = viewModel::dismissCaptureBanner
                                )
                            }
                            composable<TonightRoute> {
                                TonightScreen(
                                    uiState = uiState,
                                    onInspectObject = viewModel::inspectObject,
                                    onLocateObject = { id ->
                                        viewModel.locateObject(id)
                                        navigateTo(SkyRoute)
                                    },
                                    onSelectSatelliteGroup = viewModel::selectSatelliteGroup,
                                    onRefreshSatellites = viewModel::refreshSatellitePasses,
                                    onTrackSatellitePass = { pass ->
                                        viewModel.trackSatellitePass(pass)
                                        navigateTo(SkyRoute)
                                    },
                                    onOpenSettings = { viewModel.setSettingsSheetOpen(true) }
                                )
                            }
                            composable<CatalogRoute> {
                                CatalogScreen(
                                    uiState = uiState,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onSelectCategory = viewModel::selectCatalogCategory,
                                    onInspectObject = viewModel::inspectObject,
                                    onLocateObject = { id ->
                                        viewModel.locateObject(id)
                                        navigateTo(SkyRoute)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Shared Celestial Object Inspector Sheet
            uiState.inspectedObject?.let { obj ->
                CelestialInspectorSheet(
                    celestialObject = obj,
                    isCurrentlyLocating = uiState.locateTargetId == obj.id,
                    onDismiss = { viewModel.inspectObject(null) },
                    onLocateInSky = { id ->
                        viewModel.locateObject(id)
                        navigateTo(SkyRoute)
                    },
                    onClearLocate = viewModel::clearLocateAndTrack
                )
            }

            // Shared Observatory Settings & Location Sheet
            if (uiState.isSettingsSheetOpen) {
                ObservatorySettingsSheet(
                    settings = uiState.settings,
                    currentObserver = uiState.snapshot.observer,
                    telemetry = uiState.positioningTelemetry,
                    onDismiss = { viewModel.setSettingsSheetOpen(false) },
                    onToggleNightVision = viewModel::toggleNightVision,
                    onToggleConstellationLines = viewModel::setShowConstellationLines,
                    onToggleConstellationLabels = viewModel::setShowConstellationLabels,
                    onToggleDeepSky = viewModel::setShowDeepSky,
                    onToggleGrid = viewModel::setShowGrid,
                    onToggleEcliptic = viewModel::setShowEcliptic,
                    onEnableAutoStandingLocation = {
                        if (viewModel.hasAnyLocationPermission()) {
                            viewModel.enableAutoStandingLocation()
                        } else {
                            locationPermissionLauncher.launch(locationPermissions)
                        }
                    },
                    onResetDeadReckoning = viewModel::resetDeadReckoning,
                    onSelectPresetLocation = viewModel::selectPresetLocation
                )
            }
        }
    }
}
