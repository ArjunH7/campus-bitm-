package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.campus.CampusAnnouncementEntity
import com.example.data.campus.CampusBuildingEntity
import com.example.data.campus.CampusPathwayEntity
import com.example.data.campus.CampusRoomEntity
import com.example.data.campus.CampusSeedData
import com.example.data.campus.EmergencyContactEntity
import com.example.data.campus.LostFoundItemEntity
import com.example.ui.components.PortalDropdownField
import com.example.ui.components.SectionHeader
import com.example.ui.theme.PriorityUrgent

@Composable
fun AdminCampusControlsTab(
    buildings: List<CampusBuildingEntity>,
    rooms: List<CampusRoomEntity>,
    pathways: List<CampusPathwayEntity>,
    announcements: List<CampusAnnouncementEntity>,
    emergencyContacts: List<EmergencyContactEntity>,
    lostFoundItems: List<LostFoundItemEntity>,
    onUpdateFloorPlan: (buildingId: String, uri: String?) -> Unit,
    onSaveRoom: (CampusRoomEntity) -> Unit,
    onDeleteRoom: (Long) -> Unit,
    onTogglePathwayBlocked: (CampusPathwayEntity, Boolean, String?) -> Unit,
    onPublishAnnouncement: (String, String, String) -> Unit,
    onDeleteAnnouncement: (Long) -> Unit,
    onSaveEmergencyContact: (EmergencyContactEntity) -> Unit,
    onDeleteEmergencyContact: (Long) -> Unit,
    onModerateLostFound: (Long, String) -> Unit
) {
    var selectedBldgId by remember(buildings) { mutableStateOf(buildings.firstOrNull()?.id.orEmpty()) }
    val selectedBuilding = buildings.firstOrNull { it.id == selectedBldgId } ?: buildings.firstOrNull()
    val buildingMap = remember(buildings) { buildings.associateBy { it.id } }

    // Floor plan Photo Picker
    val floorPlanPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && selectedBuilding != null) {
            onUpdateFloorPlan(selectedBuilding.id, uri.toString())
        }
    }

    // Room label form
    var roomCode by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("") }
    var roomFloor by remember { mutableStateOf("1") }
    var roomCategory by remember { mutableStateOf("Classrooms") }
    var roomAccessible by remember { mutableStateOf(true) }

    // Announcement form
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annSeverity by remember { mutableStateOf("Info") }

    // Emergency contact form
    var ecLabel by remember { mutableStateOf("") }
    var ecPhone by remember { mutableStateOf("") }
    var ecRole by remember { mutableStateOf("") }
    var ecLocation by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Custom Floor Plans & Indoor Room Labels
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Admin Floor Plans & Room Labels",
                            subtitle = "Upload custom floor plan imagery and manage indoor rooms for any building.",
                            icon = Icons.Filled.Layers
                        )
                        if (selectedBuilding != null) {
                            PortalDropdownField(
                                label = "Target Building",
                                selectedValue = selectedBuilding.name,
                                options = buildings.map { it.name },
                                onSelected = { name ->
                                    buildings.firstOrNull { it.name == name }?.let { selectedBldgId = it.id }
                                },
                                testTag = "admin_floorplan_building_dropdown"
                            )

                            if (!selectedBuilding.customFloorPlanUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = Uri.parse(selectedBuilding.customFloorPlanUri),
                                    contentDescription = "Configured floor plan",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        floorPlanPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).testTag("admin_upload_floorplan_button")
                                ) {
                                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (selectedBuilding.customFloorPlanUri != null) "Replace Floor Plan" else "Upload Floor Plan")
                                }
                                if (selectedBuilding.customFloorPlanUri != null) {
                                    OutlinedButton(
                                        onClick = { onUpdateFloorPlan(selectedBuilding.id, null) },
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("Clear") }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text("Add Custom Room Label (${selectedBuilding.code})", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = roomCode,
                                    onValueChange = { roomCode = it.take(16) },
                                    label = { Text("Room Code") },
                                    placeholder = { Text("A-301") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                                OutlinedTextField(
                                    value = roomFloor,
                                    onValueChange = { roomFloor = it.filter { c -> c.isDigit() }.take(2) },
                                    label = { Text("Floor") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.5f)
                                )
                            }
                            OutlinedTextField(
                                value = roomName,
                                onValueChange = { roomName = it.take(80) },
                                label = { Text("Room Name / Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            PortalDropdownField(
                                label = "Room Directory Category",
                                selectedValue = roomCategory,
                                options = CampusSeedData.roomCategories.filter { it != "All" },
                                onSelected = { roomCategory = it },
                                testTag = "admin_room_category_dropdown"
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = roomAccessible, onCheckedChange = { roomAccessible = it })
                                Text("Step-free wheelchair accessible room", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = {
                                    onSaveRoom(
                                        CampusRoomEntity(
                                            buildingId = selectedBuilding.id,
                                            name = roomName,
                                            roomCode = roomCode,
                                            floor = roomFloor.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                                            category = roomCategory,
                                            isAccessible = roomAccessible
                                        )
                                    )
                                    roomCode = ""
                                    roomName = ""
                                },
                                enabled = roomCode.trim().isNotBlank() && roomName.trim().length >= 3,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().testTag("admin_add_room_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Room to ${selectedBuilding.code}")
                            }

                            val bldgRooms = rooms.filter { it.buildingId == selectedBuilding.id }
                            bldgRooms.forEach { r ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${r.roomCode} • ${r.name} (Fl ${r.floor}, ${r.category})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteRoom(r.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete room", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Pathway Maintenance Blocks (Live Impact on Routing)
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
                        SectionHeader(
                            title = "Pathway Blocks & Rerouting",
                            subtitle = "Blocking a corridor immediately redirects campus map routes around it.",
                            icon = Icons.Filled.Block
                        )
                        pathways.take(10).forEach { p ->
                            val from = buildingMap[p.fromBuildingId]?.code ?: p.fromBuildingId
                            val to = buildingMap[p.toBuildingId]?.code ?: p.toBuildingId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$from ↔ $to (${p.distanceMeters}m)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (p.isBlocked) "BLOCKED: ${p.blockReason ?: "Maintenance"}" else if (p.hasStairs) "Open (Stairs)" else "Open (Step-Free)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (p.isBlocked) PriorityUrgent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = p.isBlocked,
                                    onCheckedChange = { blocked ->
                                        onTogglePathwayBlocked(p, blocked, "Admin maintenance closure")
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 3. Campus Announcements Publisher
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
                        SectionHeader(
                            title = "Campus Announcements & Safety Alerts",
                            icon = Icons.Filled.Campaign
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Info", "Alert", "Emergency").forEach { sev ->
                                FilterChip(selected = annSeverity == sev, onClick = { annSeverity = sev }, label = { Text(sev) })
                            }
                        }
                        OutlinedTextField(value = annTitle, onValueChange = { annTitle = it.take(120) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = annBody, onValueChange = { annBody = it.take(600) }, label = { Text("Announcement Details") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onPublishAnnouncement(annTitle, annBody, annSeverity)
                                annTitle = ""
                                annBody = ""
                            },
                            enabled = annTitle.trim().length >= 4 && annBody.trim().length >= 10,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_publish_announcement_button")
                        ) { Text("Publish $annSeverity Notice") }

                        announcements.forEach { a ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("[${a.severity}] ${a.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteAnnouncement(a.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete announcement", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 4. Emergency Contacts Editor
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
                        SectionHeader(
                            title = "Emergency Contact Directory",
                            subtitle = "Manage verified institutional emergency and SOS numbers.",
                            icon = Icons.Filled.HealthAndSafety
                        )
                        OutlinedTextField(value = ecLabel, onValueChange = { ecLabel = it.take(80) }, label = { Text("Service Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ecPhone, onValueChange = { ecPhone = it.take(30) }, label = { Text("Verified Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ecRole, onValueChange = { ecRole = it.take(100) }, label = { Text("Role / Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = ecLocation, onValueChange = { ecLocation = it.take(100) }, label = { Text("Campus Location") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                onSaveEmergencyContact(
                                    EmergencyContactEntity(
                                        label = ecLabel,
                                        roleDescription = ecRole.ifBlank { "Verified Campus Emergency Desk" },
                                        phoneNumber = ecPhone,
                                        locationNote = ecLocation.ifBlank { "Main Academic Block" },
                                        isSamplePlaceholder = false
                                    )
                                )
                                ecLabel = ""
                                ecPhone = ""
                                ecRole = ""
                                ecLocation = ""
                            },
                            enabled = ecLabel.trim().length >= 3 && ecPhone.trim().length >= 3,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Verified Emergency Contact") }

                        emergencyContacts.forEach { c ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${c.label} • ${c.phoneNumber}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteEmergencyContact(c.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete contact", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // 5. Lost & Found Moderation Queue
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
                        SectionHeader(
                            title = "Lost & Found Moderation",
                            subtitle = "Verify reported items and mark returned upon desk handoff.",
                            icon = Icons.Filled.Inventory2
                        )
                        if (lostFoundItems.isEmpty()) {
                            Text("No Lost & Found items pending moderation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            lostFoundItems.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${item.kind}: ${item.title}", style = MaterialTheme.typography.titleSmall)
                                            Text("${item.status} • ${item.locationLabel}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (item.status == "Pending Verification") {
                                                IconButton(onClick = { onModerateLostFound(item.id, "Verified") }) {
                                                    Icon(Icons.Filled.Verified, contentDescription = "Verify item", tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                            if (item.status != "Returned") {
                                                IconButton(onClick = { onModerateLostFound(item.id, "Returned") }) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Mark returned", tint = MaterialTheme.colorScheme.secondary)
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
    }
}
