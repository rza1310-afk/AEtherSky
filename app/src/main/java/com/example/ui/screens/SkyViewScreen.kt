package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.RectF
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.astronomy.AstroMath
import com.example.ui.SkyUiState
import com.example.ui.components.CameraPreviewOverlay
import com.example.ui.components.SkyCanvas
import com.example.ui.theme.LocalAstroColors
import com.example.utils.CapturedSkyPhoto
import com.example.utils.SkySnapshotCapturer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SkyViewScreen(
    uiState: SkyUiState,
    onToggleArCamera: (Boolean) -> Unit,
    onToggleFullscreen: () -> Unit,
    onToggleSensorTracking: () -> Unit,
    onPan: (Double, Double) -> Unit,
    onZoom: (Float) -> Unit,
    onResetFov: () -> Unit,
    onInspectObject: (String) -> Unit,
    onClearLocate: () -> Unit,
    onToggleTimeScrubber: () -> Unit,
    onTimeOffsetChange: (Long) -> Unit,
    onResetTimeNow: () -> Unit,
    onToggleNightVision: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestLocationAccess: () -> Unit,
    onPhotoCaptured: (CapturedSkyPhoto) -> Unit,
    onPhotoCaptureFailed: (String) -> Unit,
    onDismissCaptureBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val scope = rememberCoroutineScope()
    val astroColors = LocalAstroColors.current

    BackHandler(enabled = uiState.isFullscreen) {
        onToggleFullscreen()
    }

    var viewportWindowBounds by remember { mutableStateOf<RectF?>(null) }
    var isShutterFlashing by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }

    val flashAlpha by animateFloatAsState(
        targetValue = if (isShutterFlashing) 0.55f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "shutterFlash"
    )

    LaunchedEffect(isShutterFlashing) {
        if (isShutterFlashing) {
            delay(170L)
            isShutterFlashing = false
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraNoticeMessage by remember { mutableStateOf<String?>(null) }
    var calibrationTipDismissed by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            cameraNoticeMessage = null
            onToggleArCamera(true)
        } else {
            onToggleArCamera(false)
            cameraNoticeMessage = context.getString(R.string.camera_permission_denied)
        }
    }

    fun snapDisplayPicture() {
        if (isCapturing) return
        isCapturing = true
        isShutterFlashing = true
        scope.launch {
            val result = SkySnapshotCapturer.captureAndSaveSkyDisplay(
                context = context,
                rootView = rootView,
                captureRectInWindow = viewportWindowBounds
            )
            result.onSuccess { photo ->
                onPhotoCaptured(photo)
            }.onFailure { err ->
                onPhotoCaptureFailed(err.localizedMessage ?: "Failed to save snapshot")
            }
            isCapturing = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val b = coords.boundsInWindow()
                viewportWindowBounds = RectF(b.left, b.top, b.right, b.bottom)
            }
    ) {
        // Layer 1: Live CameraX passthrough when AR mode is active and permitted
        if (uiState.isArCameraActive && hasCameraPermission) {
            CameraPreviewOverlay(
                modifier = Modifier.fillMaxSize(),
                onCameraUnavailable = { msg ->
                    cameraNoticeMessage = msg
                    onToggleArCamera(false)
                }
            )
        }

        // Layer 2: Interactive 3D Celestial Projection Canvas
        SkyCanvas(
            snapshot = uiState.snapshot,
            settings = uiState.settings,
            isArCameraActive = uiState.isArCameraActive && hasCameraPermission,
            viewAzimuthDeg = uiState.viewAzimuthDeg,
            viewAltitudeDeg = uiState.viewAltitudeDeg,
            viewRollDeg = uiState.viewRollDeg,
            fovVerticalDeg = uiState.fovVerticalDeg,
            centerTarget = uiState.centerTargetObject,
            locateTarget = uiState.locateTarget,
            onPan = onPan,
            onZoom = onZoom,
            onObjectTapped = onInspectObject,
            modifier = Modifier
                .fillMaxSize()
                .testTag("sky_canvas")
        )

        // Layer 3: Top Observatory Telemetry HUD (minimal in fullscreen mode)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!uiState.isFullscreen) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = astroColors.glassSurface,
                    border = BorderStroke(1.dp, astroColors.glassBorder),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                        .clickable(onClick = onOpenSettings)
                        .testTag("hud_telemetry_chip")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "${AstroMath.formatAzimuth(uiState.viewAzimuthDeg)}  •  ALT ${"%+.0f°".format(uiState.viewAltitudeDeg)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "${uiState.snapshot.observer.name}  •  LST ${AstroMath.formatLst(uiState.snapshot.lstHours)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!uiState.isFullscreen) {
                    Surface(
                        shape = CircleShape,
                        color = if (uiState.settings.nightVisionMode) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            astroColors.glassSurface
                        },
                        border = BorderStroke(1.dp, astroColors.glassBorder)
                    ) {
                        IconButton(
                            onClick = onToggleNightVision,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hud_night_vision_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.settings.nightVisionMode) {
                                    Icons.Filled.NightlightRound
                                } else {
                                    Icons.Outlined.NightlightRound
                                },
                                contentDescription = "Toggle Night Vision Mode",
                                tint = if (uiState.settings.nightVisionMode) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = astroColors.glassSurface,
                        border = BorderStroke(1.dp, astroColors.glassBorder)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hud_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Observatory Controls",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Fullscreen Toggle Button (always visible)
                Surface(
                    shape = CircleShape,
                    color = if (uiState.isFullscreen) {
                        astroColors.glassSurface.copy(alpha = 0.72f)
                    } else {
                        astroColors.glassSurface
                    },
                    border = BorderStroke(1.dp, astroColors.glassBorder)
                ) {
                    IconButton(
                        onClick = onToggleFullscreen,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hud_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = stringResource(
                                if (uiState.isFullscreen) R.string.exit_fullscreen else R.string.enter_fullscreen
                            ),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Top Notification Stack
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 74.dp, start = 16.dp, end = 16.dp)
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = !uiState.isFullscreen && uiState.isStandingLocationPending,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = astroColors.glassSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.standing_site_prompt),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRequestLocationAccess,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("detect_my_sky_button")
                        ) {
                            Text(stringResource(R.string.detect_my_sky))
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !uiState.isFullscreen && uiState.isSensorTracking && uiState.sensorLowAccuracy && !calibrationTipDismissed,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = astroColors.glassSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("compass_calibration_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.compass_calibration_tip),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { calibrationTipDismissed = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss calibration tip",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !uiState.isFullscreen && cameraNoticeMessage != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                cameraNoticeMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = astroColors.glassSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { cameraNoticeMessage = null },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss camera notice",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.lastCapturedPhoto != null || uiState.captureErrorMessage != null,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                val photo = uiState.lastCapturedPhoto
                val err = uiState.captureErrorMessage
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = astroColors.glassSurface,
                    border = BorderStroke(
                        1.dp,
                        if (photo != null) astroColors.visibleGreen.copy(alpha = 0.7f) else MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("snap_result_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (photo != null) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = astroColors.visibleGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.snap_saved_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = astroColors.visibleGreen
                                )
                                Text(
                                    text = photo.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = {
                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(photo.uri, "image/png")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching { context.startActivity(viewIntent) }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("snap_view_button")
                            ) {
                                Text(stringResource(R.string.snap_view))
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, photo.uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Sky Snapshot"))
                                    }
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("snap_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = stringResource(R.string.snap_share),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else if (err != null) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        IconButton(
                            onClick = onDismissCaptureBanner,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Layer 4: Bottom Controls (or minimal corner snap button in Fullscreen mode)
        if (uiState.isFullscreen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(18.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = astroColors.glassSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                ) {
                    IconButton(
                        enabled = !isCapturing,
                        onClick = ::snapDisplayPicture,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("fullscreen_snap_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoCamera,
                            contentDescription = stringResource(R.string.snap_display),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // FOV Reset Pill when pinched away from default 58° AR FOV
                val isZoomedFov = kotlin.math.abs(uiState.fovVerticalDeg - 58.0) > 2.0
                AnimatedVisibility(visible = isZoomedFov) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = astroColors.glassSurface,
                        border = BorderStroke(1.dp, astroColors.glassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onResetFov)
                            .testTag("fov_reset_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "FOV ${"%.0f°".format(uiState.fovVerticalDeg)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "• ${stringResource(R.string.reset_fov)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Active Locate Guidance Banner
                val locateTarget = uiState.locateTarget
                if (locateTarget != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = astroColors.glassSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onInspectObject(locateTarget.id) }
                            .testTag("active_locate_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Locating ${locateTarget.name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Alt ${"%+.1f°".format(locateTarget.altitudeDeg)} • ${AstroMath.formatAzimuth(locateTarget.azimuthDeg)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onClearLocate,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("banner_clear_locate")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Stop locating"
                                )
                            }
                        }
                    }
                } else if (uiState.centerTargetObject != null) {
                    val target = uiState.centerTargetObject
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = astroColors.glassSurface,
                        border = BorderStroke(1.dp, astroColors.reticleLocked.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable { onInspectObject(target.id) }
                            .testTag("center_target_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (astroColors.nightVisionActive) MaterialTheme.colorScheme.primary else target.tintColor
                                    )
                            )
                            Text(
                                text = target.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "• ${target.detailSecondary}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Collapsible Time Travel Scrubber
                AnimatedVisibility(visible = uiState.isTimeScrubberOpen) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = astroColors.glassSurface,
                        border = BorderStroke(1.dp, astroColors.glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val formattedTime = remember(uiState.snapshot.epochMillis) {
                            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                                .format(Date(uiState.snapshot.epochMillis))
                        }
                        val hoursOffset = uiState.timeOffsetMinutes / 60f
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$formattedTime  (${if (uiState.timeOffsetMinutes == 0L) "LIVE" else "%+.1fh".format(hoursOffset)})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = onResetTimeNow,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("reset_time_now_button")
                                ) {
                                    Text(stringResource(R.string.reset_to_now))
                                }
                            }
                            Slider(
                                value = uiState.timeOffsetMinutes.toFloat(),
                                onValueChange = { onTimeOffsetChange(it.toLong()) },
                                valueRange = -720f..720f,
                                modifier = Modifier.testTag("time_travel_slider")
                            )
                        }
                    }
                }

                // Primary Instrument Control Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (uiState.isArCameraActive && hasCameraPermission) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            astroColors.glassSurface
                        },
                        border = BorderStroke(1.dp, astroColors.glassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable {
                                if (uiState.isArCameraActive) {
                                    onToggleArCamera(false)
                                } else if (hasCameraPermission) {
                                    cameraNoticeMessage = null
                                    onToggleArCamera(true)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            }
                            .testTag("ar_camera_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val contentTint = if (uiState.isArCameraActive && hasCameraPermission) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            Icon(
                                imageVector = if (uiState.isArCameraActive && hasCameraPermission) {
                                    Icons.Filled.CameraAlt
                                } else {
                                    Icons.Outlined.CameraAlt
                                },
                                contentDescription = null,
                                tint = contentTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (uiState.isArCameraActive && hasCameraPermission) {
                                    stringResource(R.string.mode_ar_camera)
                                } else {
                                    stringResource(R.string.mode_star_chart)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = contentTint
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    if (uiState.sensorAvailable) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (uiState.isSensorTracking) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                astroColors.glassSurface
                            },
                            border = BorderStroke(1.dp, astroColors.glassBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable(onClick = onToggleSensorTracking)
                                .testTag("sensor_tracking_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val tint = if (uiState.isSensorTracking) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                                Icon(
                                    imageVector = if (uiState.isSensorTracking) Icons.Filled.Explore else Icons.Filled.TouchApp,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (uiState.isSensorTracking) {
                                        stringResource(R.string.sensor_tracking_on)
                                    } else {
                                        stringResource(R.string.sensor_tracking_off)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tint
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (uiState.isTimeScrubberOpen || uiState.timeOffsetMinutes != 0L) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            astroColors.glassSurface
                        },
                        border = BorderStroke(1.dp, astroColors.glassBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable(onClick = onToggleTimeScrubber)
                            .testTag("time_travel_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val tint = if (uiState.isTimeScrubberOpen || uiState.timeOffsetMinutes != 0L) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = "Time Travel Scrubber",
                                tint = tint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (uiState.timeOffsetMinutes == 0L) "Time" else "%+.0fh".format(uiState.timeOffsetMinutes / 60f),
                                style = MaterialTheme.typography.labelLarge,
                                color = tint
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        IconButton(
                            enabled = !isCapturing,
                            onClick = ::snapDisplayPicture,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("snap_sky_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = stringResource(R.string.snap_display),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Shutter Flash Feedback Overlay
        if (flashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = flashAlpha))
            )
        }
    }
}
