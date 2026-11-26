package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.astronomy.AstroMath
import com.example.astronomy.CelestialCategory
import com.example.astronomy.ProjectedCelestialObject
import com.example.astronomy.SatelliteGroup
import com.example.astronomy.SatellitePassPrediction
import com.example.ui.SkyUiState
import com.example.ui.components.MoonPhaseGraphic
import com.example.ui.theme.LocalAstroColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TonightScreen(
    uiState: SkyUiState,
    onInspectObject: (String) -> Unit,
    onLocateObject: (String) -> Unit,
    onSelectSatelliteGroup: (SatelliteGroup) -> Unit,
    onRefreshSatellites: () -> Unit,
    onTrackSatellitePass: (SatellitePassPrediction) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.snapshot
    val astroColors = LocalAstroColors.current

    val planets = remember(snapshot) { snapshot.allPlanets }
    val visibleConstellations = remember(snapshot) {
        snapshot.allObjects
            .filter { it.category == CelestialCategory.CONSTELLATION && it.altitudeDeg > 5.0 }
            .sortedByDescending { it.altitudeDeg }
    }
    val visibleDeepSky = remember(snapshot) {
        snapshot.allObjects
            .filter { it.category == CelestialCategory.DEEP_SKY && it.altitudeDeg > 5.0 }
            .sortedByDescending { it.altitudeDeg }
    }
    val dateHeader = remember(snapshot.epochMillis) {
        SimpleDateFormat("EEEE, MMM d • HH:mm", Locale.getDefault()).format(Date(snapshot.epochMillis))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tonight's Sky",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clickable(onClick = onOpenSettings)
                                .padding(top = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${snapshot.observer.name}  •  $dateHeader",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tonight_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Observatory Settings"
                        )
                    }
                }
            }

            // Moon Phase & Night Summary Hero Card
            item {
                val moon = snapshot.moon
                val nextVisiblePass = uiState.satelliteFeed.passes.firstOrNull { it.isVisiblePass }
                val nextPassLabel = remember(nextVisiblePass, snapshot.epochMillis) {
                    if (nextVisiblePass != null) {
                        if (nextVisiblePass.isActiveAt(snapshot.epochMillis)) {
                            "LIVE NOW"
                        } else {
                            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nextVisiblePass.riseEpochMs))
                        }
                    } else if (uiState.satelliteFeed.passes.isNotEmpty()) {
                        "${uiState.satelliteFeed.passes.size} tracked"
                    } else {
                        "—"
                    }
                }
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = moon != null) { moon?.let { onInspectObject(it.id) } }
                        .testTag("tonight_moon_card")
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            MoonPhaseGraphic(
                                phaseInfo = snapshot.moonPhase,
                                modifier = Modifier.size(76.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = snapshot.moonPhase.phaseName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${snapshot.moonPhase.illuminationPercent}% illuminated • Day ${snapshot.moonPhase.ageDays} of lunar cycle",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (moon != null) {
                                    Text(
                                        text = if (moon.isAboveHorizon) {
                                            "Above horizon at Alt ${"%+.0f°".format(moon.altitudeDeg)} (${AstroMath.formatAzimuth(moon.azimuthDeg)})"
                                        } else {
                                            "Currently below horizon (${"%+.0f°".format(moon.altitudeDeg)})"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (moon.isAboveHorizon) astroColors.visibleGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TonightMetricPill(
                                label = "PLANETS UP",
                                value = "${planets.count { it.isAboveHorizon }} / ${planets.size}",
                                modifier = Modifier.weight(1f)
                            )
                            TonightMetricPill(
                                label = "CONSTELLATIONS",
                                value = "${visibleConstellations.size} overhead",
                                modifier = Modifier.weight(1f)
                            )
                            TonightMetricPill(
                                label = "NEXT SAT PASS",
                                value = nextPassLabel,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Real-Time Satellite Pass Predictions (ISS, Starlink, Visual)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.satellite_passes_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                            val syncInfo = uiState.satelliteFeed.syncedEpochMs?.let { ts ->
                                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))
                                if (uiState.satelliteFeed.isFromCache) "CelesTrak GP cached • $timeStr" else "CelesTrak GP live • $timeStr"
                            } ?: "Propagated for your GPS coordinates"
                            Text(
                                text = syncInfo,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onRefreshSatellites,
                            enabled = !uiState.satelliteFeed.isLoading,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("refresh_satellites_button")
                        ) {
                            if (uiState.satelliteFeed.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.refresh_satellites)
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SatelliteGroup.entries) { group ->
                            FilterChip(
                                selected = uiState.satelliteFeed.selectedGroup == group,
                                onClick = { onSelectSatelliteGroup(group) },
                                label = { Text(group.displayName) },
                                modifier = Modifier.testTag("sat_group_${group.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (uiState.satelliteFeed.isLoading && uiState.satelliteFeed.passes.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Syncing live NORAD orbital elements from CelesTrak…",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else if (uiState.satelliteFeed.errorMessage != null && uiState.satelliteFeed.passes.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = uiState.satelliteFeed.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onRefreshSatellites,
                                modifier = Modifier.testTag("retry_satellites_button")
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            } else if (uiState.satelliteFeed.passes.isEmpty()) {
                item {
                    EmptySkyCard("No passes above 10° elevation in the next 24h for this group.")
                }
            } else {
                items(uiState.satelliteFeed.passes.take(8), key = { it.id }) { pass ->
                    SatellitePassCard(
                        pass = pass,
                        nowEpochMs = snapshot.epochMillis,
                        onTrackPass = { onTrackSatellitePass(pass) }
                    )
                }
            }

            // Solar System Planets Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Solar System Planets",
                        style = MaterialTheme.typography.titleLarge
                    )
                    val upCount = planets.count { it.isAboveHorizon }
                    Text(
                        text = "$upCount visible now",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(planets, key = { it.id }) { planet ->
                        PlanetTonightCard(
                            planet = planet,
                            onInspect = { onInspectObject(planet.id) },
                            onLocate = { onLocateObject(planet.id) }
                        )
                    }
                }
            }

            // Prime Constellations Overhead
            item {
                Text(
                    text = "Constellations Overhead",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (visibleConstellations.isEmpty()) {
                item {
                    EmptySkyCard("No major catalog constellations above 5° right now.")
                }
            } else {
                items(visibleConstellations.take(6), key = { it.id }) { item ->
                    SkyHighlightRowCard(
                        obj = item,
                        onInspect = { onInspectObject(item.id) },
                        onLocate = { onLocateObject(item.id) }
                    )
                }
            }

            // Deep-Sky Highlights
            item {
                Text(
                    text = "Deep-Sky Targets (Messier & NGC)",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            if (visibleDeepSky.isEmpty()) {
                item {
                    EmptySkyCard("Scrub the sky time ahead to preview rising Messier targets.")
                }
            } else {
                items(visibleDeepSky.take(6), key = { it.id }) { dso ->
                    SkyHighlightRowCard(
                        obj = dso,
                        onInspect = { onInspectObject(dso.id) },
                        onLocate = { onLocateObject(dso.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SatellitePassCard(
    pass: SatellitePassPrediction,
    nowEpochMs: Long,
    onTrackPass: () -> Unit
) {
    val astroColors = LocalAstroColors.current
    val isLiveNow = pass.isActiveAt(nowEpochMs)
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val riseStr = timeFmt.format(Date(pass.riseEpochMs))
    val setStr = timeFmt.format(Date(pass.setEpochMs))
    val durMin = pass.durationSeconds / 60
    val durSec = pass.durationSeconds % 60

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            if (isLiveNow || pass.isVisiblePass) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTrackPass)
            .testTag("sat_pass_card_${pass.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.SatelliteAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = pass.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            isLiveNow -> MaterialTheme.colorScheme.primaryContainer
                            pass.isVisiblePass -> astroColors.visibleGreen.copy(alpha = 0.16f)
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = when {
                                isLiveNow -> "LIVE"
                                pass.isVisiblePass -> "VISIBLE"
                                else -> "DAY/SHADOW"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isLiveNow -> MaterialTheme.colorScheme.primary
                                pass.isVisiblePass -> astroColors.visibleGreen
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "$riseStr → $setStr (${durMin}m ${durSec}s)  •  Max ${"%.0f°".format(pass.maxAltitudeDeg)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${AstroMath.compassCardinal(pass.riseAzimuthDeg)} → ${AstroMath.compassCardinal(pass.peakAzimuthDeg)} → ${AstroMath.compassCardinal(pass.setAzimuthDeg)}  •  NORAD #${pass.noradId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            IconButton(
                onClick = onTrackPass,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("track_sat_pass_${pass.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MyLocation,
                    contentDescription = "Track ${pass.name} trajectory in sky",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun PlanetTonightCard(
    planet: ProjectedCelestialObject,
    onInspect: () -> Unit,
    onLocate: () -> Unit
) {
    val astroColors = LocalAstroColors.current
    val dotColor = if (astroColors.nightVisionActive) MaterialTheme.colorScheme.primary else planet.tintColor

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            if (planet.isAboveHorizon) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onInspect)
            .testTag("planet_card_${planet.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (planet.isAboveHorizon) {
                        astroColors.visibleGreen.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Text(
                        text = if (planet.isAboveHorizon) "UP" else "SET",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (planet.isAboveHorizon) astroColors.visibleGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column {
                Text(
                    text = planet.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "in ${planet.constellationName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Alt ${"%+.0f°".format(planet.altitudeDeg)} • ${planet.detailPrimary}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )

            FilledTonalButton(
                onClick = onLocate,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .testTag("locate_planet_${planet.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Locate", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SkyHighlightRowCard(
    obj: ProjectedCelestialObject,
    onInspect: () -> Unit,
    onLocate: () -> Unit
) {
    val astroColors = LocalAstroColors.current
    val tint = if (astroColors.nightVisionActive) MaterialTheme.colorScheme.primary else obj.tintColor

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
            .testTag("highlight_card_${obj.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (obj.category == CelestialCategory.CONSTELLATION) Icons.Filled.Public else Icons.Filled.NightlightRound,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = obj.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = obj.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Alt ${"%+.0f°".format(obj.altitudeDeg)} • ${AstroMath.formatAzimuth(obj.azimuthDeg)} • ${obj.detailSecondary}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            IconButton(
                onClick = onLocate,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("locate_highlight_${obj.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.MyLocation,
                    contentDescription = "Locate ${obj.name}",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun TonightMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptySkyCard(message: String) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
