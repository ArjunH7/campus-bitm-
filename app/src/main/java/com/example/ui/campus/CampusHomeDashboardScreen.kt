package com.example.ui.campus

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.RunCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.campus.CampusAnnouncementEntity
import com.example.data.campus.CampusBuildingEntity
import com.example.data.campus.CampusEventEntity
import com.example.data.campus.CampusRoomEntity
import com.example.data.campus.LostFoundItemEntity
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatShortDate
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.PriorityUrgent
import com.example.ui.theme.SkyBlue300
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusUnderReview
import com.example.ui.viewmodel.UnifiedRole

@Composable
fun CampusHomeDashboardScreen(
    activeRole: UnifiedRole,
    buildings: List<CampusBuildingEntity>,
    rooms: List<CampusRoomEntity>,
    recentDestinationIds: List<String>,
    frequentVisitCounts: Map<String, Int>,
    events: List<CampusEventEntity>,
    lostFoundItems: List<LostFoundItemEntity>,
    announcements: List<CampusAnnouncementEntity>,
    onOpenMapWithDestination: (String?) -> Unit,
    onOpenSafetyHub: () -> Unit,
    onQuickEmergencyRoute: (findMedical: Boolean) -> Unit,
    onOpenEvents: () -> Unit,
    onOpenLostFound: () -> Unit,
    onOpenAnonymousPortal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buildingMap = remember(buildings) { buildings.associateBy { it.id } }
    val recentBuildings = remember(recentDestinationIds, buildingMap) {
        recentDestinationIds.mapNotNull { buildingMap[it] }
    }
    val frequentBuildings = remember(frequentVisitCounts, buildingMap) {
        frequentVisitCounts.entries
            .sortedByDescending { it.value }
            .take(4)
            .mapNotNull { (id, count) -> buildingMap[id]?.let { it to count } }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Welcome Hero Header + Quick Map & Anonymous Portal Shortcuts
            item(key = "welcome_hero") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth().background(Navy950)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_campus_1796925817033),
                            contentDescription = stringResource(R.string.cd_hero_banner),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Navy950.copy(alpha = 0.96f),
                                            0.62f to Navy900.copy(alpha = 0.88f),
                                            1.0f to Navy900.copy(alpha = 0.55f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = SkyBlue300.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, SkyBlue300.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = if (activeRole == UnifiedRole.STUDENT) {
                                        "Smart Campus Hub"
                                    } else {
                                        "Smart Campus Hub • ${activeRole.label}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Text(
                                text = "Welcome to CampusVoice",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Navigate accessible campus routes, track events & hackathons, recover lost items, reach emergency aid, or submit anonymous academic feedback.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onOpenMapWithDestination(null) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Navy900),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_open_map_shortcut")
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Campus Map")
                                }
                                OutlinedButton(
                                    onClick = onOpenAnonymousPortal,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("home_open_anonymous_portal_shortcut")
                                ) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Anonymous Portal")
                                }
                            }
                        }
                    }
                }
            }

            // 2. Quick Location Search
            item(key = "quick_location_search") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "Quick Campus Search",
                            subtitle = "Jump directly to any building, lab, classroom, or exit on the map.",
                            icon = Icons.Filled.Map
                        )
                        LocationAutocompleteInput(
                            label = "Search buildings, labs, rooms...",
                            selectedBuilding = null,
                            buildings = buildings,
                            rooms = rooms,
                            onSelectBuilding = { id -> onOpenMapWithDestination(id) },
                            testTag = "home_quick_location_search"
                        )
                    }
                }
            }

            // 3. Emergency Quick-Access Card
            item(key = "emergency_quick_access") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PriorityUrgent.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, PriorityUrgent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = PriorityUrgent)
                                Column {
                                    Text("Emergency & Safety Hub", style = MaterialTheme.typography.titleMedium, color = PriorityUrgent)
                                    Text("Instant step-free exit & first-aid routing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            TextButton(onClick = onOpenSafetyHub) {
                                Text("Open Hub")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onQuickEmergencyRoute(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = PriorityUrgent, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_emergency_exit_button")
                            ) {
                                Icon(Icons.Filled.RunCircle, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Nearest Exit", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onQuickEmergencyRoute(true) },
                                border = BorderStroke(1.dp, PriorityUrgent),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PriorityUrgent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_emergency_first_aid_button")
                            ) {
                                Icon(Icons.Filled.LocalHospital, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("First Aid", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // 4. Campus Announcements
            item(key = "announcements") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Campus Announcements",
                        subtitle = "Official notices, accessibility advisories, and live updates.",
                        icon = Icons.Filled.Campaign
                    )
                    if (announcements.isEmpty()) {
                        Text(
                            text = "No active campus announcements right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        announcements.take(3).forEach { ann ->
                            val sevColor = when (ann.severity) {
                                "Emergency" -> PriorityUrgent
                                "Alert" -> StatusUnderReview
                                else -> MaterialTheme.colorScheme.primary
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, sevColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = sevColor.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = ann.severity.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = sevColor,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = formatShortDate(ann.createdAtMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                    Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Recent Destinations & Frequently Visited Places
            item(key = "recent_and_frequent") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Recent & Frequently Visited",
                        subtitle = "Saved locally on your device for instant one-tap routing.",
                        icon = Icons.Filled.History
                    )
                    if (recentBuildings.isEmpty() && frequentBuildings.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Select any destination in the Campus Map to build your personalized Recent Destinations and Frequently Visited shortcuts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        if (recentBuildings.isNotEmpty()) {
                            Text("Recent Destinations", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                recentBuildings.forEach { b ->
                                    QuickPlaceCard(
                                        code = b.code,
                                        name = b.name,
                                        badge = b.category,
                                        onClick = { onOpenMapWithDestination(b.id) }
                                    )
                                }
                            }
                        }
                        if (frequentBuildings.isNotEmpty()) {
                            Text("Frequently Visited", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                frequentBuildings.forEach { (b, count) ->
                                    QuickPlaceCard(
                                        code = b.code,
                                        name = b.name,
                                        badge = "$count visit${if (count == 1) "" else "s"}",
                                        highlightStar = true,
                                        onClick = { onOpenMapWithDestination(b.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Upcoming Events Preview
            item(key = "upcoming_events_preview") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeader(
                            title = "Upcoming Events & Hackathons",
                            icon = Icons.Filled.Event,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenEvents) {
                            Text("See All")
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        events.take(4).forEach { ev ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .width(248.dp)
                                    .clickable(onClick = onOpenEvents)
                            ) {
                                Column {
                                    Box(modifier = Modifier.fillMaxWidth().height(106.dp)) {
                                        if (!ev.posterUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = Uri.parse(ev.posterUri),
                                                contentDescription = ev.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_event_hackathon_1796934547370),
                                                contentDescription = ev.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Navy950.copy(alpha = 0.85f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = ev.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(ev.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${ev.dateLabel} • ${ev.venueLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        TextButton(
                                            onClick = { onOpenMapWithDestination(ev.venueBuildingId) },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Text("Route to Venue", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Lost & Found Highlights
            item(key = "lost_found_highlights") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "Lost & Found Highlights",
                                icon = Icons.Filled.Inventory2,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenLostFound) {
                                Text("Open Portal")
                            }
                        }
                        if (lostFoundItems.isEmpty()) {
                            Text(
                                text = "No lost or found items reported yet. Report a misplaced ID card, bottle, or device anytime with protected handoff requests.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            lostFoundItems.take(3).forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenLostFound)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${item.kind}: ${item.title}", style = MaterialTheme.typography.titleSmall)
                                            Text("${item.category} • ${item.locationLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (item.status == "Returned") StatusResolved.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = item.status,
                                                style = MaterialTheme.typography.labelSmall,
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
private fun QuickPlaceCard(
    code: String,
    name: String,
    badge: String,
    highlightStar: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(code, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (highlightStar) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = StatusUnderReview, modifier = Modifier.size(14.dp))
                }
            }
            Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
