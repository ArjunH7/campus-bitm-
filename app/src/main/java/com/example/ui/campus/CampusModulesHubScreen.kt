package com.example.ui.campus

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.campus.CampusBuildingEntity
import com.example.data.campus.CampusEventEntity
import com.example.data.campus.CampusSeedData
import com.example.data.campus.LostFoundItemEntity
import com.example.data.campus.OrganizerQaEntity
import com.example.ui.components.PortalDropdownField
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatDateTime
import com.example.ui.theme.Navy950
import com.example.ui.theme.RoyalBlue600
import com.example.ui.theme.StatusResolved
import com.example.ui.theme.StatusUnderReview
import com.example.ui.viewmodel.UnifiedRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusModulesHubScreen(
    initialTab: Int,
    activeRole: UnifiedRole,
    buildings: List<CampusBuildingEntity>,
    events: List<CampusEventEntity>,
    qaItems: List<OrganizerQaEntity>,
    lostFoundItems: List<LostFoundItemEntity>,
    onRouteToBuilding: (String) -> Unit,
    onSaveEvent: (CampusEventEntity) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onSubmitQa: (type: String, author: String, subject: String, msg: String) -> Unit,
    onReplyQa: (OrganizerQaEntity, String, Boolean) -> Unit,
    onReportLostFound: (kind: String, title: String, category: String, desc: String, loc: String, date: String, photoUri: String?) -> Unit,
    onContactRequest: (itemId: Long, alias: String, handoffNote: String) -> Unit,
    onModerateLostFound: (itemId: Long, status: String) -> Unit,
    onOpenRoleSwitcher: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    Column(modifier = modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Events") },
                icon = { Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("campus_tab_events")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Lost & Found") },
                icon = { Icon(Icons.Filled.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("campus_tab_lost_found")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Q&A") },
                icon = { Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("campus_tab_qa")
            )
        }

        when (selectedTab) {
            0 -> EventsHackathonTab(
                activeRole = activeRole,
                buildings = buildings,
                events = events,
                onRouteToVenue = onRouteToBuilding,
                onSaveEvent = onSaveEvent,
                onDeleteEvent = onDeleteEvent,
                onOpenRoleSwitcher = onOpenRoleSwitcher
            )

            1 -> LostAndFoundTab(
                activeRole = activeRole,
                items = lostFoundItems,
                onReportItem = onReportLostFound,
                onSubmitContactRequest = onContactRequest,
                onModerateStatus = onModerateLostFound
            )

            else -> OrganizerQaTab(
                activeRole = activeRole,
                items = qaItems,
                onSubmitQa = onSubmitQa,
                onReplyQa = onReplyQa,
                onOpenRoleSwitcher = onOpenRoleSwitcher
            )
        }
    }
}

@Composable
private fun EventsHackathonTab(
    activeRole: UnifiedRole,
    buildings: List<CampusBuildingEntity>,
    events: List<CampusEventEntity>,
    onRouteToVenue: (String) -> Unit,
    onSaveEvent: (CampusEventEntity) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onOpenRoleSwitcher: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var editingEvent by remember { mutableStateOf<CampusEventEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val canManageEvents = activeRole == UnifiedRole.ORGANIZER || activeRole == UnifiedRole.ADMIN
    val filtered = remember(events, search, selectedCategory) {
        val q = search.trim().lowercase()
        events.filter { ev ->
            val matchesCat = selectedCategory == "All" || ev.category == selectedCategory
            val matchesQ = q.isEmpty() || ev.title.lowercase().contains(q) ||
                ev.organizerName.lowercase().contains(q) || ev.venueLabel.lowercase().contains(q)
            matchesCat && matchesQ
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "Events & Hackathons",
                        subtitle = "Workshops, seminars, hackathons, and fests with venue routing.",
                        icon = Icons.Filled.Event,
                        modifier = Modifier.weight(1f)
                    )
                    if (canManageEvents) {
                        Button(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("events_create_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New")
                        }
                    } else {
                        TextButton(onClick = onOpenRoleSwitcher) {
                            Text("Organizer Mode")
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search hackathons, venues, organizers...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("events_search_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CampusSeedData.eventCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No campus events match your current search or category filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { ev ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().height(145.dp)) {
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
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = Navy950.copy(alpha = 0.88f)) {
                                        Text(
                                            ev.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = RoyalBlue600) {
                                        Text(
                                            ev.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${ev.dateLabel} • ${ev.timeLabel}\nVenue: ${ev.venueLabel} • By ${ev.organizerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(ev.description, style = MaterialTheme.typography.bodyMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onRouteToVenue(ev.venueBuildingId) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("event_route_venue_${ev.id}")
                                    ) {
                                        Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Route to Venue")
                                    }
                                    if (canManageEvents) {
                                        Row {
                                            IconButton(onClick = { editingEvent = ev }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit event")
                                            }
                                            IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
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

    if (showCreateDialog || editingEvent != null) {
        EventEditorDialog(
            initial = editingEvent,
            buildings = buildings,
            onDismiss = {
                showCreateDialog = false
                editingEvent = null
            },
            onSave = { ev ->
                onSaveEvent(ev)
                showCreateDialog = false
                editingEvent = null
            }
        )
    }
}

@Composable
private fun EventEditorDialog(
    initial: CampusEventEntity?,
    buildings: List<CampusBuildingEntity>,
    onDismiss: () -> Unit,
    onSave: (CampusEventEntity) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "Hackathon") }
    var status by remember(initial) { mutableStateOf(initial?.status ?: "Registration Open") }
    var dateLabel by remember(initial) { mutableStateOf(initial?.dateLabel ?: "Dec 20, 2026") }
    var timeLabel by remember(initial) { mutableStateOf(initial?.timeLabel ?: "10:00 AM – 04:00 PM") }
    var organizer by remember(initial) { mutableStateOf(initial?.organizerName ?: "Student Innovation Club") }
    var venueId by remember(initial) { mutableStateOf(initial?.venueBuildingId ?: buildings.firstOrNull()?.id.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var posterUri by remember(initial) { mutableStateOf(initial?.posterUri) }

    val posterPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) posterUri = uri.toString()
    }

    val selectedVenueName = buildings.firstOrNull { it.id == venueId }?.name ?: "Campus Venue"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Campus Event" else "Edit Event") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(120) }, label = { Text("Event Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    PortalDropdownField(
                        label = "Category",
                        selectedValue = category,
                        options = CampusSeedData.eventCategories.filter { it != "All" },
                        onSelected = { category = it },
                        testTag = "event_dialog_category"
                    )
                }
                item {
                    PortalDropdownField(
                        label = "Status",
                        selectedValue = status,
                        options = listOf("Upcoming", "Registration Open", "Live Now", "Completed"),
                        onSelected = { status = it },
                        testTag = "event_dialog_status"
                    )
                }
                item {
                    PortalDropdownField(
                        label = "Campus Venue",
                        selectedValue = selectedVenueName,
                        options = buildings.map { it.name },
                        onSelected = { name -> buildings.firstOrNull { it.name == name }?.let { venueId = it.id } },
                        testTag = "event_dialog_venue"
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it.take(40) }, label = { Text("Date") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it.take(40) }, label = { Text("Time") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(value = organizer, onValueChange = { organizer = it.take(80) }, label = { Text("Organizer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = description, onValueChange = { description = it.take(1200) }, label = { Text("Description *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedButton(
                        onClick = { posterPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (posterUri != null) "Change Poster Image" else "Upload Poster (Optional)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CampusEventEntity(
                            id = initial?.id ?: 0L,
                            title = title,
                            category = category,
                            status = status,
                            dateLabel = dateLabel,
                            timeLabel = timeLabel,
                            venueBuildingId = venueId,
                            venueLabel = selectedVenueName,
                            organizerName = organizer,
                            description = description,
                            posterUri = posterUri,
                            createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = title.trim().length >= 4 && description.trim().length >= 10
            ) { Text("Save Event") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LostAndFoundTab(
    activeRole: UnifiedRole,
    items: List<LostFoundItemEntity>,
    onReportItem: (String, String, String, String, String, String, String?) -> Unit,
    onSubmitContactRequest: (Long, String, String) -> Unit,
    onModerateStatus: (Long, String) -> Unit
) {
    var selectedKind by remember { mutableStateOf("All") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showReportDialog by remember { mutableStateOf(false) }
    var contactTarget by remember { mutableStateOf<LostFoundItemEntity?>(null) }

    val isAdmin = activeRole == UnifiedRole.ADMIN
    val filtered = remember(items, selectedKind, selectedCategory) {
        items.filter { i ->
            (selectedKind == "All" || i.kind == selectedKind) &&
                (selectedCategory == "All" || i.category == selectedCategory)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "Lost & Found Portal",
                        subtitle = "Privacy-safe handoff requests without exposing phone or email.",
                        icon = Icons.Filled.Inventory2,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { showReportDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("lost_found_report_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Report")
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Lost", "Found").forEach { kind ->
                            FilterChip(
                                selected = selectedKind == kind,
                                onClick = { selectedKind = kind },
                                label = { Text(kind) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CampusSeedData.lostFoundCategories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No lost or found items posted yet. Tap Report above to log an item with optional photo upload.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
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
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (item.kind == "Found") StatusResolved.copy(alpha = 0.14f) else StatusUnderReview.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = item.kind.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (item.kind == "Found") StatusResolved else StatusUnderReview,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Text(item.category, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (item.status == "Returned") StatusResolved.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = item.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (!item.photoUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = Uri.parse(item.photoUri),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.description, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = "Location: ${item.locationLabel} • Date: ${item.dateLabel} • Handoff Requests: ${item.contactRequestsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (item.status != "Returned") {
                                    OutlinedButton(
                                        onClick = { contactTarget = item },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Protected Contact", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                if (isAdmin) {
                                    if (item.status == "Pending Verification") {
                                        Button(
                                            onClick = { onModerateStatus(item.id, "Verified") },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Verify")
                                        }
                                    }
                                    if (item.status != "Returned") {
                                        Button(
                                            onClick = { onModerateStatus(item.id, "Returned") },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Returned")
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

    if (showReportDialog) {
        ReportLostFoundDialog(
            onDismiss = { showReportDialog = false },
            onSubmit = { kind, title, cat, desc, loc, date, photo ->
                onReportItem(kind, title, cat, desc, loc, date, photo)
                showReportDialog = false
            }
        )
    }

    contactTarget?.let { target ->
        var alias by remember { mutableStateOf("") }
        var handoffNote by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { contactTarget = null },
            title = { Text("Protected In-App Contact Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Private phone numbers and emails are never displayed. Share an identifying detail and suggest handoff at the Campus Lost & Found Counter (ADM-105).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = alias,
                        onValueChange = { alias = it.take(50) },
                        label = { Text("Display Alias (Optional)") },
                        placeholder = { Text("e.g., CSE 3rd Sem Student") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handoffNote,
                        onValueChange = { handoffNote = it.take(500) },
                        label = { Text("Verification Detail & Desk Handoff Note *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitContactRequest(target.id, alias, handoffNote)
                        contactTarget = null
                    },
                    enabled = handoffNote.trim().length >= 8
                ) { Text("Send Protected Request") }
            },
            dismissButton = { TextButton(onClick = { contactTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ReportLostFoundDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String, String?) -> Unit
) {
    var kind by remember { mutableStateOf("Lost") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("ID cards") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("Dec 10, 2026") }
    var photoUri by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Report Lost or Found Item") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Lost", "Found").forEach { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k) })
                        }
                    }
                }
                item {
                    PortalDropdownField(
                        label = "Item Category",
                        selectedValue = category,
                        options = CampusSeedData.lostFoundCategories.filter { it != "All" },
                        onSelected = { category = it },
                        testTag = "lf_category_dropdown"
                    )
                }
                item {
                    OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Item Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = location, onValueChange = { location = it.take(100) }, label = { Text("Approximate Campus Location *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = date, onValueChange = { date = it.take(40) }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = description, onValueChange = { description = it.take(800) }, label = { Text("Description (omit personal phone/email) *") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (photoUri != null) "Photo Attached (Change)" else "Attach Photo (Optional)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(kind, title, category, description, location, date, photoUri) },
                enabled = title.trim().length >= 3 && location.trim().isNotBlank() && description.trim().length >= 8
            ) { Text("Submit Report") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun OrganizerQaTab(
    activeRole: UnifiedRole,
    items: List<OrganizerQaEntity>,
    onSubmitQa: (String, String, String, String) -> Unit,
    onReplyQa: (OrganizerQaEntity, String, Boolean) -> Unit,
    onOpenRoleSwitcher: () -> Unit
) {
    var selectedType by remember { mutableStateOf("Question") }
    var alias by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var replyingItem by remember { mutableStateOf<OrganizerQaEntity?>(null) }

    val canReply = activeRole == UnifiedRole.ORGANIZER || activeRole == UnifiedRole.ADMIN

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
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
                                title = "Student Feedback & Organizer Q&A",
                                subtitle = "Ask event questions, share suggestions, or report venue issues.",
                                icon = Icons.Filled.Forum,
                                modifier = Modifier.weight(1f)
                            )
                            if (!canReply) {
                                TextButton(onClick = onOpenRoleSwitcher) { Text("Organizer Reply") }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Question", "Suggestion", "Issue Report").forEach { t ->
                                FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text(t) })
                            }
                        }
                        OutlinedTextField(
                            value = alias,
                            onValueChange = { alias = it.take(40) },
                            label = { Text("Name / Alias (Optional)") },
                            placeholder = { Text("Leave blank to post as Anonymous Student") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it.take(120) },
                            label = { Text("Topic / Event Subject *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("qa_subject_input")
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it.take(1500) },
                            label = { Text("Message *") },
                            minLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("qa_message_input")
                        )
                        Button(
                            onClick = {
                                onSubmitQa(selectedType, alias, subject, message)
                                subject = ""
                                message = ""
                            },
                            enabled = subject.trim().length >= 4 && message.trim().length >= 10,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("qa_submit_button")
                        ) {
                            Text("Post $selectedType")
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No questions or suggestions posted yet. Submit one above and Organizers can reply and resolve it live.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(items, key = { it.id }) { qa ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                    text = "${qa.type} • ${qa.authorLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (qa.status == "Resolved") StatusResolved.copy(alpha = 0.14f) else StatusUnderReview.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = qa.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (qa.status == "Resolved") StatusResolved else StatusUnderReview,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(qa.subject, style = MaterialTheme.typography.titleSmall)
                            Text(qa.message, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = formatDateTime(qa.createdAtMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!qa.organizerReply.isNullOrBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = "Reply from ${qa.repliedBy ?: "Organizer"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(qa.organizerReply, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }

                            if (canReply) {
                                OutlinedButton(
                                    onClick = { replyingItem = qa },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.Reply, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (qa.organizerReply == null) "Reply / Resolve" else "Update Reply")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    replyingItem?.let { item ->
        var replyText by remember(item) { mutableStateOf(item.organizerReply.orEmpty()) }
        var markResolved by remember(item) { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { replyingItem = null },
            title = { Text("Organizer Response") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Re: ${item.subject}", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it.take(1200) },
                        label = { Text("Official Reply *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = markResolved, onCheckedChange = { markResolved = it })
                        Text("Mark as Resolved", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReplyQa(item, replyText, markResolved)
                        replyingItem = null
                    },
                    enabled = replyText.trim().length >= 3
                ) { Text("Post Reply") }
            },
            dismissButton = { TextButton(onClick = { replyingItem = null }) { Text("Cancel") } }
        )
    }
}
