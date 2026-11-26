package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.astronomy.AstroMath
import com.example.astronomy.CelestialCategory
import com.example.astronomy.ProjectedCelestialObject
import com.example.ui.SkyUiState
import com.example.ui.theme.LocalAstroColors

@Composable
fun CatalogScreen(
    uiState: SkyUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (CelestialCategory?) -> Unit,
    onInspectObject: (String) -> Unit,
    onLocateObject: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var aboveHorizonOnly by remember { mutableStateOf(false) }
    val astroColors = LocalAstroColors.current

    val filteredObjects = remember(
        uiState.snapshot,
        uiState.searchQuery,
        uiState.selectedCatalogCategory,
        aboveHorizonOnly
    ) {
        val q = uiState.searchQuery.trim().lowercase()
        uiState.snapshot.allObjects
            .filter { obj ->
                val catMatch = uiState.selectedCatalogCategory == null || obj.category == uiState.selectedCatalogCategory
                val horizonMatch = !aboveHorizonOnly || obj.isAboveHorizon
                val queryMatch = q.isEmpty() ||
                    obj.name.lowercase().contains(q) ||
                    obj.subtitle.lowercase().contains(q) ||
                    obj.constellationName.lowercase().contains(q)
                catMatch && horizonMatch && queryMatch
            }
            .sortedWith(
                compareBy<ProjectedCelestialObject> {
                    when (it.category) {
                        CelestialCategory.SUN_MOON -> 0
                        CelestialCategory.PLANET -> 1
                        CelestialCategory.SATELLITE -> 2
                        CelestialCategory.CONSTELLATION -> 3
                        CelestialCategory.DEEP_SKY -> 4
                        CelestialCategory.STAR -> 5
                    }
                }.thenBy { it.magnitude }
            )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Celestial Catalog",
                    style = MaterialTheme.typography.headlineMedium
                )

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text(stringResource(R.string.search_celestial_hint)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(imageVector = Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedCatalogCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = { Text("All") },
                            modifier = Modifier.testTag("filter_all")
                        )
                    }
                    items(
                        listOf(
                            CelestialCategory.PLANET to "Planets",
                            CelestialCategory.SATELLITE to "Satellites",
                            CelestialCategory.CONSTELLATION to "Constellations",
                            CelestialCategory.STAR to "Stars",
                            CelestialCategory.DEEP_SKY to "Deep Sky"
                        )
                    ) { (category, label) ->
                        FilterChip(
                            selected = uiState.selectedCatalogCategory == category,
                            onClick = {
                                onSelectCategory(if (uiState.selectedCatalogCategory == category) null else category)
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("filter_${category.name.lowercase()}")
                        )
                    }
                    item {
                        FilterChip(
                            selected = aboveHorizonOnly,
                            onClick = { aboveHorizonOnly = !aboveHorizonOnly },
                            label = { Text("Visible Now") },
                            modifier = Modifier.testTag("filter_visible_now")
                        )
                    }
                }
            }

            if (filteredObjects.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.StarOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = stringResource(R.string.no_results_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.no_results_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredObjects, key = { it.id }) { obj ->
                        val dotColor = if (astroColors.nightVisionActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            obj.tintColor
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onInspectObject(obj.id) }
                                .testTag("catalog_item_${obj.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(dotColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = obj.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (obj.isAboveHorizon) {
                                                astroColors.visibleGreen.copy(alpha = 0.15f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ) {
                                            Text(
                                                text = "%+.0f°".format(obj.altitudeDeg),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (obj.isAboveHorizon) {
                                                    astroColors.visibleGreen
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = obj.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${AstroMath.formatAzimuth(obj.azimuthDeg)}  •  ${obj.detailSecondary}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                IconButton(
                                    onClick = { onLocateObject(obj.id) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("catalog_locate_${obj.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MyLocation,
                                        contentDescription = "Locate ${obj.name} in sky",
                                        tint = MaterialTheme.colorScheme.primary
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
