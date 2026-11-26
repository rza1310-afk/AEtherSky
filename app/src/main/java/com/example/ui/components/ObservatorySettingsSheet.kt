package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.astronomy.ObserverLocation
import com.example.astronomy.SkyEngine
import com.example.data.ObservatorySettings
import com.example.sensors.PositioningTelemetry
import com.example.ui.theme.LocalAstroColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ObservatorySettingsSheet(
    settings: ObservatorySettings,
    currentObserver: ObserverLocation,
    telemetry: PositioningTelemetry,
    onDismiss: () -> Unit,
    onToggleNightVision: () -> Unit,
    onToggleConstellationLines: (Boolean) -> Unit,
    onToggleConstellationLabels: (Boolean) -> Unit,
    onToggleDeepSky: (Boolean) -> Unit,
    onToggleGrid: (Boolean) -> Unit,
    onToggleEcliptic: (Boolean) -> Unit,
    onEnableAutoStandingLocation: () -> Unit,
    onResetDeadReckoning: () -> Unit,
    onSelectPresetLocation: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val astroColors = LocalAstroColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.observatory_settings),
                style = MaterialTheme.typography.headlineSmall
            )

            // Night Vision Red Mode Highlight Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleNightVision)
                    .testTag("night_vision_row")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NightlightRound,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Telescope Night Vision",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Red-spectrum UI preserves dark-adapted night vision at the eyepiece.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.nightVisionMode,
                        onCheckedChange = { onToggleNightVision() },
                        modifier = Modifier.testTag("night_vision_switch")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Standing Site & Multi-Source Hybrid Positioning Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OBSERVER SITE",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "${currentObserver.name} (${"%.4f".format(currentObserver.latitudeDeg)}°, ${"%.4f".format(currentObserver.longitudeDeg)}°)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onEnableAutoStandingLocation,
                    modifier = Modifier.testTag("use_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.location_permission_btn))
                }
            }

            // Live Hybrid Sensor & Positioning Telemetry Panel
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = telemetry.activeProviderLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        telemetry.accuracyMeters?.let { acc ->
                            Text(
                                text = "±${acc.toInt()}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = astroColors.visibleGreen
                            )
                        }
                    }

                    TelemetrySourceRow(
                        icon = Icons.Filled.SatelliteAlt,
                        title = "GPS / GNSS",
                        status = if (telemetry.hasFineLocation) {
                            "${telemetry.gnssSatellitesUsed}/${telemetry.gnssSatellitesVisible} satellites in fix"
                        } else {
                            "Grant Fine Location for GNSS"
                        },
                        active = telemetry.hasFineLocation && telemetry.gnssSatellitesUsed > 0
                    )

                    TelemetrySourceRow(
                        icon = Icons.Filled.CellTower,
                        title = "Cell Tower Triangulation",
                        status = if (telemetry.hasFineLocation) {
                            "${telemetry.cellTowerCount} cell towers detected"
                        } else {
                            "Network provider fallback"
                        },
                        active = telemetry.cellTowerCount > 0
                    )

                    TelemetrySourceRow(
                        icon = Icons.Filled.Wifi,
                        title = "Wi-Fi Positioning",
                        status = buildString {
                            append(if (telemetry.wifiEnabled) "${telemetry.wifiApCount} APs visible" else "Wi-Fi off")
                            if (telemetry.wifiRttSupported) append(" • RTT ready")
                        },
                        active = telemetry.wifiEnabled
                    )

                    TelemetrySourceRow(
                        icon = Icons.Filled.Bluetooth,
                        title = "Bluetooth & UWB",
                        status = buildString {
                            append(if (telemetry.bluetoothEnabled) "BLE Fusion On" else "Bluetooth Off")
                            append(" • ")
                            append(if (telemetry.uwbSupported) "UWB Hardware Ready" else "UWB N/A")
                        },
                        active = telemetry.bluetoothEnabled || telemetry.uwbSupported
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TelemetrySourceRow(
                            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                            title = "Inner Sensor Dead Reckoning",
                            status = if (telemetry.deadReckoningAvailable) {
                                "${telemetry.deadReckoningSteps} steps • ${"%.1fm".format(telemetry.deadReckoningOffsetMeters)} drift"
                            } else {
                                "IMU unavailable"
                            },
                            active = telemetry.deadReckoningAvailable,
                            modifier = Modifier.weight(1f)
                        )
                        if (telemetry.deadReckoningAvailable) {
                            TextButton(
                                onClick = onResetDeadReckoning,
                                modifier = Modifier.testTag("reset_dr_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Re-anchor Dead Reckoning",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Re-anchor", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = settings.autoDetectLocation,
                    onClick = onEnableAutoStandingLocation,
                    label = { Text("Where I Stand (Auto)", style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.testTag("preset_loc_auto")
                )
                SkyEngine.presetLocations.forEach { preset ->
                    FilterChip(
                        selected = !settings.autoDetectLocation && settings.presetLocationId == preset.id,
                        onClick = { onSelectPresetLocation(preset.id) },
                        label = { Text(preset.name, style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier.testTag("preset_loc_${preset.id}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "SKY OVERLAY LAYERS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            SettingSwitchRow(
                title = "Constellation Lines",
                checked = settings.showConstellationLines,
                onCheckedChange = onToggleConstellationLines,
                testTag = "toggle_constellation_lines"
            )
            SettingSwitchRow(
                title = "Constellation Labels",
                checked = settings.showConstellationLabels,
                onCheckedChange = onToggleConstellationLabels,
                testTag = "toggle_constellation_labels"
            )
            SettingSwitchRow(
                title = "Deep-Sky Objects (Messier / NGC)",
                checked = settings.showDeepSky,
                onCheckedChange = onToggleDeepSky,
                testTag = "toggle_deep_sky"
            )
            SettingSwitchRow(
                title = "Alt-Az Coordinate Grid",
                checked = settings.showGrid,
                onCheckedChange = onToggleGrid,
                testTag = "toggle_grid"
            )
            SettingSwitchRow(
                title = "Ecliptic Solar Path",
                checked = settings.showEcliptic,
                onCheckedChange = onToggleEcliptic,
                testTag = "toggle_ecliptic"
            )
        }
    }
}

@Composable
private fun TelemetrySourceRow(
    icon: ImageVector,
    title: String,
    status: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val astroColors = LocalAstroColors.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) astroColors.visibleGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
