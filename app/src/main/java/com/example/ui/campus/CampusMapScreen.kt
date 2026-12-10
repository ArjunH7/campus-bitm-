package com.example.ui.campus

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Accessible
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.campus.CampusBuildingEntity
import com.example.data.campus.CampusPathwayEntity
import com.example.data.campus.CampusRoomEntity
import com.example.data.campus.CampusRoutingEngine
import com.example.data.campus.CampusSeedData
import com.example.data.campus.ComputedRoute
import com.example.data.campus.GpsStatus
import com.example.data.campus.LiveGpsState
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.PriorityUrgent
import com.example.ui.theme.RoyalBlue600
import com.example.ui.theme.SkyBlue400
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusUnderReview
import com.example.ui.viewmodel.NavigationUiState
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun CampusMapScreen(
    buildings: List<CampusBuildingEntity>,
    rooms: List<CampusRoomEntity>,
    pathways: List<CampusPathwayEntity>,
    navState: NavigationUiState,
    routes: List<ComputedRoute>,
    gpsState: LiveGpsState,
    hasLocationPermission: () -> Boolean,
    onSelectStart: (String) -> Unit,
    onSelectEnd: (String) -> Unit,
    onSwapLocations: () -> Unit,
    onToggleAccessibility: (Boolean) -> Unit,
    onSelectRouteIndex: (Int) -> Unit,
    onRecalculateRoute: () -> Unit,
    onStartGps: () -> Unit,
    onPauseGps: () -> Unit,
    onStopGps: () -> Unit,
    onLocationPermissionDenied: () -> Unit,
    onSelectIndoorBuilding: (String) -> Unit,
    onSelectRoomCategory: (String) -> Unit,
    onRoomSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeRoute = routes.getOrNull(navState.selectedRouteIndex) ?: routes.firstOrNull()
    val startBuilding = buildings.firstOrNull { it.id == navState.startBuildingId }
    val endBuilding = buildings.firstOrNull { it.id == navState.endBuildingId }
    val indoorBuilding = buildings.firstOrNull { it.id == navState.selectedBuildingForIndoor } ?: endBuilding

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) onStartGps() else onLocationPermissionDenied()
    }

    val startNavigationClick: () -> Unit = {
        if (hasLocationPermission()) {
            onStartGps()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Real GPS remaining distance/ETA when live fix is active
    val liveRemainingMeters: Int? = remember(gpsState.latitude, gpsState.longitude, endBuilding) {
        if (gpsState.status == GpsStatus.TRACKING &&
            gpsState.latitude != null &&
            gpsState.longitude != null &&
            endBuilding != null
        ) {
            CampusRoutingEngine.haversineMeters(
                gpsState.latitude,
                gpsState.longitude,
                endBuilding.latitude,
                endBuilding.longitude
            ).roundToInt()
        } else null
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Instant Search-Autocomplete Routing Card + Accessibility Mode
            item(key = "routing_controls") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "Smart Campus Routing",
                                subtitle = "Instant search-autocomplete & accessible corridors.",
                                icon = Icons.Outlined.Route,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onSwapLocations,
                                modifier = Modifier.testTag("map_swap_locations_button")
                            ) {
                                Icon(Icons.Filled.SwapVert, contentDescription = "Swap start and destination")
                            }
                        }

                        LocationAutocompleteInput(
                            label = "Start Location",
                            selectedBuilding = startBuilding,
                            buildings = buildings,
                            rooms = rooms,
                            onSelectBuilding = onSelectStart,
                            testTag = "map_start_autocomplete"
                        )

                        LocationAutocompleteInput(
                            label = "Destination",
                            selectedBuilding = endBuilding,
                            buildings = buildings,
                            rooms = rooms,
                            onSelectBuilding = onSelectEnd,
                            testTag = "map_end_autocomplete"
                        )

                        // Accessibility Mode Toggle
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (navState.accessibilityMode) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (navState.accessibilityMode) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Accessible,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text("Accessibility Mode (Step-Free)", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Prioritizes ramps & elevators while avoiding stairs.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = navState.accessibilityMode,
                                    onCheckedChange = onToggleAccessibility,
                                    modifier = Modifier.testTag("map_accessibility_switch")
                                )
                            }
                        }

                        // Alternative Route Options + Recalculate Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            routes.forEachIndexed { idx, route ->
                                FilterChip(
                                    selected = idx == navState.selectedRouteIndex,
                                    onClick = { onSelectRouteIndex(idx) },
                                    label = {
                                        Text("${route.label} • ${route.totalDistanceMeters}m (${route.estimatedMinutes}m)")
                                    },
                                    modifier = Modifier.testTag("map_route_option_$idx")
                                )
                            }
                            OutlinedButton(
                                onClick = onRecalculateRoute,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("map_recalculate_route_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Recalculate Route", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        if (!navState.lastDeviationMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StatusUnderReview.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = navState.lastDeviationMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Interactive Campus Map Canvas
            item(key = "interactive_map") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Interactive Campus Map", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Center: ${"%.4f".format(CampusRoutingEngine.CAMPUS_CENTER_LAT)}°N, ${"%.4f".format(CampusRoutingEngine.CAMPUS_CENTER_LNG)}°E",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                text = "Tap a landmark to route",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        CampusInteractiveMapCanvas(
                            buildings = buildings,
                            pathways = pathways,
                            activeRoute = activeRoute,
                            alternativeRoute = routes.getOrNull(if (navState.selectedRouteIndex == 0) 1 else 0),
                            startId = navState.startBuildingId,
                            endId = navState.endBuildingId,
                            gpsState = gpsState,
                            onTapBuilding = { bldg ->
                                onSelectEnd(bldg.id)
                                onSelectIndoorBuilding(bldg.id)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )

                        // Map Legend
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MapLegendDot(RoyalBlue600, "Active Route")
                            MapLegendDot(StatusResolved, "Step-Free Path")
                            MapLegendDot(StatusUnderReview, "Stairs")
                            MapLegendDot(PriorityUrgent, "Blocked Path")
                        }
                    }
                }
            }

            // 3. Live Outdoor GPS Navigation Panel (Real Sensor — Never Simulated)
            item(key = "live_gps_panel") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (gpsState.status == GpsStatus.TRACKING) Icons.Filled.GpsFixed else Icons.Filled.MyLocation,
                                    contentDescription = null,
                                    tint = if (gpsState.status == GpsStatus.TRACKING) StatusResolved else MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("Live Outdoor GPS Tracking", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = when (gpsState.status) {
                                            GpsStatus.IDLE -> "Ready — uses real device GPS sensor"
                                            GpsStatus.REQUESTING_FIX -> "Acquiring real GPS satellite fix..."
                                            GpsStatus.TRACKING -> "Active live tracking"
                                            GpsStatus.PAUSED -> "Tracking paused"
                                            GpsStatus.PERMISSION_DENIED -> "Location permission required"
                                            GpsStatus.LOCATION_DISABLED -> "Device GPS is turned off"
                                            GpsStatus.ERROR -> "GPS signal error"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Accuracy Indicator Pill
                            gpsState.accuracyMeters?.let { acc ->
                                val accColor = when {
                                    acc <= 15f -> StatusResolved
                                    acc <= 40f -> StatusUnderReview
                                    else -> PriorityUrgent
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = accColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "GPS ±${acc.roundToInt()}m",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                        color = accColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Remaining Distance & ETA Row
                        val displayDist = liveRemainingMeters ?: activeRoute?.totalDistanceMeters
                        val displayEta = if (liveRemainingMeters != null) {
                            (liveRemainingMeters / 75.0).roundToInt().coerceAtLeast(1)
                        } else {
                            activeRoute?.estimatedMinutes
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Remaining Distance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = displayDist?.let { if (it >= 1000) String.format("%.2f km", it / 1000.0) else "$it m" } ?: "—",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Estimated ETA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = displayEta?.let { "$it min walk" } ?: "—",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (gpsState.latitude != null && gpsState.longitude != null) {
                            Text(
                                text = "Live Coordinates: ${"%.5f".format(gpsState.latitude)}, ${"%.5f".format(gpsState.longitude)} • Auto-reroutes: ${navState.autoRerouteCount}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Error / Denied Permission Handling
                        if (!gpsState.errorMessage.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.GpsOff, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = gpsState.errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    if (gpsState.status == GpsStatus.LOCATION_DISABLED || gpsState.status == GpsStatus.PERMISSION_DENIED) {
                                        TextButton(
                                            onClick = {
                                                val intent = if (gpsState.status == GpsStatus.LOCATION_DISABLED) {
                                                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                                } else {
                                                    Intent(
                                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                        Uri.fromParts("package", context.packageName, null)
                                                    )
                                                }
                                                context.startActivity(intent)
                                            }
                                        ) {
                                            Text("Open Android Settings")
                                        }
                                    }
                                }
                            }
                        }

                        // Start / Pause / Stop Controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val isActive = gpsState.status == GpsStatus.TRACKING || gpsState.status == GpsStatus.REQUESTING_FIX
                            Button(
                                onClick = startNavigationClick,
                                enabled = !isActive,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gps_start_navigation_button")
                            ) {
                                Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (gpsState.status == GpsStatus.PAUSED) "Resume" else "Start")
                            }
                            OutlinedButton(
                                onClick = onPauseGps,
                                enabled = isActive,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("gps_pause_tracking_button")
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pause")
                            }
                            OutlinedButton(
                                onClick = onStopGps,
                                enabled = gpsState.status != GpsStatus.IDLE,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("gps_stop_navigation_button")
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop")
                            }
                        }
                    }
                }
            }

            // 4. Turn-by-Turn Route Instructions
            item(key = "route_steps") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeader(
                            title = activeRoute?.let { "${it.label} Directions" } ?: "Route Directions",
                            subtitle = if (activeRoute == null) {
                                "No open pathway connects the selected landmarks under current filters/blocks."
                            } else {
                                if (activeRoute.isStepFree) "Verified step-free accessible path" else "Contains stairs — enable Accessibility Mode to avoid"
                            },
                            icon = Icons.AutoMirrored.Filled.DirectionsWalk
                        )
                        if (activeRoute == null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(
                                        "Try selecting a different destination or check Admin pathway maintenance blocks.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else {
                            activeRoute.instructions.forEachIndexed { idx, step ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(step, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Indoor Room Directory + Quick-Filter Chips + Custom Admin Floor Plan
            item(key = "indoor_directory") {
                val filteredRooms = remember(rooms, indoorBuilding, navState.selectedRoomCategory, navState.roomSearchQuery) {
                    val q = navState.roomSearchQuery.trim().lowercase()
                    rooms.filter { r ->
                        val matchesBldg = indoorBuilding == null || r.buildingId == indoorBuilding.id
                        val matchesCat = navState.selectedRoomCategory == "All" || r.category == navState.selectedRoomCategory
                        val matchesQ = q.isEmpty() || r.name.lowercase().contains(q) || r.roomCode.lowercase().contains(q)
                        matchesBldg && matchesCat && matchesQ
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Indoor Room Directory & Floor Plans",
                            subtitle = indoorBuilding?.let { "${it.name} (${it.floorCount} floor(s))" } ?: "Select a building",
                            icon = Icons.Outlined.MeetingRoom
                        )

                        // Building switcher chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            buildings.forEach { b ->
                                FilterChip(
                                    selected = b.id == indoorBuilding?.id,
                                    onClick = { onSelectIndoorBuilding(b.id) },
                                    label = { Text(b.code) }
                                )
                            }
                        }

                        // Custom Admin Floor Plan Display (when uploaded)
                        if (!indoorBuilding?.customFloorPlanUri.isNullOrBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                    Text("Configured Building Floor Plan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                }
                                AsyncImage(
                                    model = Uri.parse(indoorBuilding!!.customFloorPlanUri),
                                    contentDescription = "Custom floor plan for ${indoorBuilding.name}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }

                        OutlinedTextField(
                            value = navState.roomSearchQuery,
                            onValueChange = onRoomSearchChange,
                            placeholder = { Text("Search room code or name (e.g., A-101, Lab)") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("indoor_room_search_input")
                        )

                        // Quick-Filter Chips: Classrooms, Labs, Restrooms, Food, Admin, Exits
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CampusSeedData.roomCategories.forEach { cat ->
                                FilterChip(
                                    selected = navState.selectedRoomCategory == cat,
                                    onClick = { onSelectRoomCategory(cat) },
                                    label = { Text(cat) },
                                    modifier = Modifier.testTag("room_filter_${cat.lowercase()}")
                                )
                            }
                        }

                        if (filteredRooms.isEmpty()) {
                            Text(
                                text = "No rooms match \"${navState.selectedRoomCategory}\" in this building. Try selecting 'All' or another building above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            filteredRooms.forEach { room ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = room.roomCode,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text("• Floor ${room.floor}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                if (room.isAccessible) {
                                                    Icon(Icons.Filled.Accessible, contentDescription = "Step-free accessible room", tint = StatusResolved, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            Text(room.name, style = MaterialTheme.typography.titleSmall)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = room.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

@Composable
fun LocationAutocompleteInput(
    label: String,
    selectedBuilding: CampusBuildingEntity?,
    buildings: List<CampusBuildingEntity>,
    rooms: List<CampusRoomEntity>,
    onSelectBuilding: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var query by remember(selectedBuilding?.id) {
        mutableStateOf(selectedBuilding?.let { "${it.name} (${it.code})" }.orEmpty())
    }
    var showSuggestions by remember { mutableStateOf(false) }

    val suggestions = remember(query, buildings, rooms) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            buildings.take(5)
        } else {
            buildings.filter { b ->
                b.name.lowercase().contains(q) ||
                    b.code.lowercase().contains(q) ||
                    b.category.lowercase().contains(q) ||
                    rooms.any { r -> r.buildingId == b.id && (r.name.lowercase().contains(q) || r.roomCode.lowercase().contains(q)) }
            }.take(6)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                showSuggestions = true
            },
            label = { Text(label) },
            leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        query = ""
                        showSuggestions = true
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear location", modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )

        AnimatedVisibility(visible = showSuggestions && suggestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Column {
                    suggestions.forEachIndexed { idx, bldg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    query = "${bldg.name} (${bldg.code})"
                                    showSuggestions = false
                                    onSelectBuilding(bldg.id)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bldg.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${bldg.code} • ${bldg.category}${if (bldg.hasRamp) " • Ramp" else ""}${if (bldg.hasElevator) " • Lift" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (bldg.hasRamp) {
                                Icon(Icons.Filled.Accessible, contentDescription = "Step-free access", tint = StatusResolved, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (idx < suggestions.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampusInteractiveMapCanvas(
    buildings: List<CampusBuildingEntity>,
    pathways: List<CampusPathwayEntity>,
    activeRoute: ComputedRoute?,
    alternativeRoute: ComputedRoute?,
    startId: String,
    endId: String,
    gpsState: LiveGpsState,
    onTapBuilding: (CampusBuildingEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val mapBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    val gridTint = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val activeEdgeIds = remember(activeRoute) { activeRoute?.pathways?.map { it.id }?.toSet().orEmpty() }
    val altEdgeIds = remember(alternativeRoute) { alternativeRoute?.pathways?.map { it.id }?.toSet().orEmpty() }
    val buildingMap = remember(buildings) { buildings.associateBy { it.id } }

    BoxWithConstraints(modifier = modifier.background(mapBg)) {
        val boxMaxW = maxWidth
        val boxMaxH = maxHeight
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(buildings) {
                    detectTapGestures { tapOffset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val tapped = buildings.minByOrNull { b ->
                            hypot(b.mapX * w - tapOffset.x, b.mapY * h - tapOffset.y)
                        }
                        if (tapped != null) {
                            val dist = hypot(tapped.mapX * w - tapOffset.x, tapped.mapY * h - tapOffset.y)
                            if (dist <= 64f) onTapBuilding(tapped)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            // Subtle architectural campus grid
            for (i in 1..4) {
                drawLine(gridTint, Offset(0f, h * i / 5f), Offset(w, h * i / 5f), strokeWidth = 1.dp.toPx())
                drawLine(gridTint, Offset(w * i / 5f, 0f), Offset(w * i / 5f, h), strokeWidth = 1.dp.toPx())
            }

            // Base pathways
            pathways.forEach { p ->
                val a = buildingMap[p.fromBuildingId] ?: return@forEach
                val b = buildingMap[p.toBuildingId] ?: return@forEach
                val pA = Offset(a.mapX * w, a.mapY * h)
                val pB = Offset(b.mapX * w, b.mapY * h)

                val color = when {
                    p.isBlocked -> PriorityUrgent
                    p.id in activeEdgeIds -> RoyalBlue600
                    p.id in altEdgeIds -> SkyBlue400
                    p.hasStairs && !p.hasRampOrElevator -> StatusUnderReview.copy(alpha = 0.7f)
                    else -> StatusResolved.copy(alpha = 0.55f)
                }
                val strokeWidth = when {
                    p.id in activeEdgeIds -> 5.dp.toPx()
                    p.id in altEdgeIds -> 3.dp.toPx()
                    else -> 2.2.dp.toPx()
                }
                val dash = when {
                    p.isBlocked -> PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    p.hasStairs && !p.hasRampOrElevator -> PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    p.id in altEdgeIds && p.id !in activeEdgeIds -> PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    else -> null
                }
                drawLine(
                    color = color,
                    start = pA,
                    end = pB,
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                    pathEffect = dash
                )
            }

            // Building nodes
            buildings.forEach { b ->
                val center = Offset(b.mapX * w, b.mapY * h)
                val isStart = b.id == startId
                val isEnd = b.id == endId
                val nodeColor = when {
                    isStart -> StatusResolved
                    isEnd -> RoyalBlue600
                    b.isMedicalStation -> PriorityUrgent
                    b.isEmergencyExit -> StatusUnderReview
                    else -> Navy800
                }
                val radius = if (isStart || isEnd) 11.dp.toPx() else 8.dp.toPx()
                if (isStart || isEnd) {
                    drawCircle(color = nodeColor.copy(alpha = 0.25f), radius = radius + 6.dp.toPx(), center = center)
                }
                drawCircle(color = Color.White, radius = radius + 2.dp.toPx(), center = center)
                drawCircle(color = nodeColor, radius = radius, center = center)
            }

            // Live GPS real coordinate overlay (projected onto verified campus bounds when user is near campus)
            if (gpsState.status == GpsStatus.TRACKING && gpsState.latitude != null && gpsState.longitude != null) {
                val projected = CampusRoutingEngine.projectGpsToMapNormalized(
                    gpsState.latitude,
                    gpsState.longitude,
                    buildings
                )
                if (projected != null) {
                    val userPt = Offset(projected.first * w, projected.second * h)
                    drawCircle(color = SkyBlue400.copy(alpha = 0.35f), radius = 18.dp.toPx(), center = userPt)
                    drawCircle(color = Navy900, radius = 6.dp.toPx(), center = userPt)
                }
            }
        }

        // Responsive landmark code tags scaled to container width/height
        val usableW = (boxMaxW - 58.dp).coerceAtLeast(16.dp)
        val usableH = (boxMaxH - 28.dp).coerceAtLeast(16.dp)
        buildings.forEach { b ->
            val isHighlighted = b.id == startId || b.id == endId
            val leftPad = (usableW * b.mapX).coerceIn(4.dp, usableW)
            val topPad = (usableH * b.mapY + 10.dp).coerceIn(4.dp, usableH)
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = leftPad, top = topPad)
                    .clickable { onTapBuilding(b) }
            ) {
                Text(
                    text = b.code,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = if (isHighlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun MapLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
