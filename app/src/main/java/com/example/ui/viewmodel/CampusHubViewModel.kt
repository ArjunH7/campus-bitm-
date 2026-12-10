package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.campus.CampusAnnouncementEntity
import com.example.data.campus.CampusBuildingEntity
import com.example.data.campus.CampusDataRepository
import com.example.data.campus.CampusEventEntity
import com.example.data.campus.CampusPathwayEntity
import com.example.data.campus.CampusRoomEntity
import com.example.data.campus.CampusRoutingEngine
import com.example.data.campus.ComputedRoute
import com.example.data.campus.EmergencyContactEntity
import com.example.data.campus.GpsStatus
import com.example.data.campus.LiveGpsState
import com.example.data.campus.LiveLocationTracker
import com.example.data.campus.LostFoundItemEntity
import com.example.data.campus.OrganizerQaEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class UnifiedRole(val label: String, val subtitle: String) {
    STUDENT("Student", "Zero-login navigation, events, Q&A, Lost & Found, and anonymous reporting"),
    ORGANIZER("Event Organizer", "Manage campus events & hackathons and reply/resolve student Q&A"),
    ADMIN("Administrator", "Full access: complaints, floor plans, pathway blocks, emergency info, moderation & announcements")
}

data class NavigationUiState(
    val startBuildingId: String = "bldg_gate",
    val endBuildingId: String = "bldg_labs",
    val accessibilityMode: Boolean = false,
    val selectedRouteIndex: Int = 0,
    val selectedBuildingForIndoor: String = "bldg_cse",
    val selectedRoomCategory: String = "All",
    val roomSearchQuery: String = "",
    val autoRerouteCount: Int = 0,
    val lastDeviationMessage: String? = null,
    val recalculateNonce: Int = 0
)

class CampusHubViewModel(
    private val repository: CampusDataRepository,
    private val locationTracker: LiveLocationTracker
) : ViewModel() {

    // Unified Role-Based Access
    private val _activeRole = MutableStateFlow(UnifiedRole.STUDENT)
    val activeRole: StateFlow<UnifiedRole> = _activeRole.asStateFlow()

    private val _roleAuthError = MutableStateFlow<String?>(null)
    val roleAuthError: StateFlow<String?> = _roleAuthError.asStateFlow()

    // Persisted Campus Entities
    val buildings: StateFlow<List<CampusBuildingEntity>> = repository.buildings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val rooms: StateFlow<List<CampusRoomEntity>> = repository.rooms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pathways: StateFlow<List<CampusPathwayEntity>> = repository.pathways
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val events: StateFlow<List<CampusEventEntity>> = repository.events
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val organizerQa: StateFlow<List<OrganizerQaEntity>> = repository.organizerQa
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lostFoundItems: StateFlow<List<LostFoundItemEntity>> = repository.lostFoundItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val announcements: StateFlow<List<CampusAnnouncementEntity>> = repository.announcements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val emergencyContacts: StateFlow<List<EmergencyContactEntity>> = repository.emergencyContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentDestinationIds: StateFlow<List<String>> = repository.recentDestinations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val frequentVisitCounts: StateFlow<Map<String, Int>> = repository.frequentVisitCounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    // Navigation & Live GPS State
    private val _navState = MutableStateFlow(NavigationUiState())
    val navState: StateFlow<NavigationUiState> = _navState.asStateFlow()

    val gpsState: StateFlow<LiveGpsState> = locationTracker.state

    val computedRoutes: StateFlow<List<ComputedRoute>> = combine(
        buildings,
        pathways,
        _navState
    ) { bldgs, paths, nav ->
        if (bldgs.isEmpty()) emptyList()
        else CampusRoutingEngine.computeRoutes(
            startId = nav.startBuildingId,
            endId = nav.endBuildingId,
            buildings = bldgs,
            pathways = paths,
            accessibilityMode = nav.accessibilityMode
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        // Observe live GPS updates for real off-route auto-rerouting (never simulated)
        viewModelScope.launch {
            gpsState.collect { gps ->
                if (gps.status == GpsStatus.TRACKING && gps.latitude != null && gps.longitude != null) {
                    evaluateLiveGpsDeviation(gps.latitude, gps.longitude)
                }
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    private fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Unified Role-Based Access (Strict PIN Verification) ---
    fun switchRoleWithPin(targetRole: UnifiedRole, pin: String, onSuccess: () -> Unit = {}) {
        if (targetRole == UnifiedRole.STUDENT) {
            _activeRole.value = UnifiedRole.STUDENT
            _roleAuthError.value = null
            postToast("Switched to Student view.")
            onSuccess()
            return
        }
        val cleanedPin = pin.trim()
        if (cleanedPin.length < 4) {
            _roleAuthError.value = "Enter a valid 4–6 digit access PIN for ${targetRole.label}."
            return
        }
        viewModelScope.launch {
            val verified = when (targetRole) {
                UnifiedRole.ORGANIZER -> repository.verifyOrganizerPin(cleanedPin)
                UnifiedRole.ADMIN -> repository.verifyAdminPin(cleanedPin)
                UnifiedRole.STUDENT -> true
            }
            if (verified) {
                _activeRole.value = targetRole
                _roleAuthError.value = null
                postToast("Authenticated as ${targetRole.label}.")
                onSuccess()
            } else {
                _roleAuthError.value = "Invalid access PIN for ${targetRole.label}."
            }
        }
    }

    fun activateVerifiedAdminRole() {
        _activeRole.value = UnifiedRole.ADMIN
        _roleAuthError.value = null
    }

    fun resetToStudentRole() {
        _activeRole.value = UnifiedRole.STUDENT
        _roleAuthError.value = null
    }

    fun clearRoleError() {
        _roleAuthError.value = null
    }

    // --- Smart Campus Routing & Indoor Directory ---
    fun setStartBuilding(buildingId: String) {
        _navState.update { it.copy(startBuildingId = buildingId, selectedRouteIndex = 0, lastDeviationMessage = null) }
    }

    fun setEndBuilding(buildingId: String) {
        _navState.update {
            it.copy(
                endBuildingId = buildingId,
                selectedBuildingForIndoor = buildingId,
                selectedRouteIndex = 0,
                lastDeviationMessage = null
            )
        }
        viewModelScope.launch {
            repository.recordVisit(buildingId)
        }
    }

    fun swapStartAndEnd() {
        _navState.update {
            it.copy(
                startBuildingId = it.endBuildingId,
                endBuildingId = it.startBuildingId,
                selectedRouteIndex = 0
            )
        }
    }

    fun toggleAccessibilityMode(enabled: Boolean) {
        _navState.update { it.copy(accessibilityMode = enabled, selectedRouteIndex = 0) }
        postToast(
            if (enabled) "Accessibility Mode ON: prioritizing step-free ramps & elevators."
            else "Accessibility Mode OFF: showing all campus pathways."
        )
    }

    fun selectRouteIndex(index: Int) {
        _navState.update { it.copy(selectedRouteIndex = index) }
    }

    fun recalculateRoute() {
        val gps = gpsState.value
        if (gps.status == GpsStatus.TRACKING && gps.latitude != null && gps.longitude != null) {
            val nearest = CampusRoutingEngine.findNearestBuildingToGps(gps.latitude, gps.longitude, buildings.value)
            if (nearest != null && nearest.second <= 450.0 && nearest.first.id != _navState.value.endBuildingId) {
                _navState.update {
                    it.copy(
                        startBuildingId = nearest.first.id,
                        selectedRouteIndex = 0,
                        recalculateNonce = it.recalculateNonce + 1,
                        lastDeviationMessage = "Recalculated from nearest landmark: ${nearest.first.name}"
                    )
                }
                postToast("Route recalculated from ${nearest.first.name}.")
                return
            }
        }
        _navState.update {
            it.copy(
                selectedRouteIndex = 0,
                recalculateNonce = it.recalculateNonce + 1,
                lastDeviationMessage = null
            )
        }
        postToast("Route recalculated against live campus pathways.")
    }

    fun selectIndoorBuilding(buildingId: String) {
        _navState.update { it.copy(selectedBuildingForIndoor = buildingId) }
    }

    fun selectRoomCategory(category: String) {
        _navState.update { it.copy(selectedRoomCategory = category) }
    }

    fun updateRoomSearchQuery(q: String) {
        _navState.update { it.copy(roomSearchQuery = q) }
    }

    fun navigateToNearestEmergency(findMedical: Boolean) {
        val bldgs = buildings.value
        val paths = pathways.value
        if (bldgs.isEmpty()) return
        val fromId = _navState.value.startBuildingId
        val result = CampusRoutingEngine.findNearestEmergencyTarget(
            fromBuildingId = fromId,
            buildings = bldgs,
            pathways = paths,
            findMedical = findMedical,
            accessibilityMode = _navState.value.accessibilityMode
        )
        if (result != null) {
            val (target, _) = result
            _navState.update {
                it.copy(
                    endBuildingId = target.id,
                    selectedBuildingForIndoor = target.id,
                    selectedRouteIndex = 0
                )
            }
            viewModelScope.launch { repository.recordVisit(target.id) }
            postToast("Emergency route activated to ${target.name}.")
        } else {
            postToast("No open route found to emergency point. Check blocked pathways.")
        }
    }

    // --- Real GPS Tracking Controls ---
    fun hasLocationPermission(): Boolean = locationTracker.hasLocationPermission()

    fun startGpsNavigation() {
        locationTracker.startTracking()
    }

    fun pauseGpsNavigation() {
        locationTracker.pauseTracking()
        postToast("Live GPS tracking paused.")
    }

    fun stopGpsNavigation() {
        locationTracker.stopTracking()
        _navState.update { it.copy(lastDeviationMessage = null) }
        postToast("Navigation stopped.")
    }

    fun onLocationPermissionDenied() {
        locationTracker.markPermissionDenied()
    }

    private fun evaluateLiveGpsDeviation(lat: Double, lon: Double) {
        val bldgs = buildings.value
        val routes = computedRoutes.value
        val activeRoute = routes.getOrNull(_navState.value.selectedRouteIndex) ?: routes.firstOrNull() ?: return
        val nearestBuilding = CampusRoutingEngine.findNearestBuildingToGps(lat, lon, bldgs) ?: return

        // Only auto-reroute if the user is actually on/near campus (within 600 m) and closer to an off-route landmark
        val onCampus = nearestBuilding.second <= 600.0
        if (!onCampus) return

        val closestOnRouteMeters = activeRoute.buildings.minOfOrNull { b ->
            CampusRoutingEngine.haversineMeters(lat, lon, b.latitude, b.longitude)
        } ?: Double.MAX_VALUE

        if (closestOnRouteMeters > 45.0 &&
            nearestBuilding.first.id !in activeRoute.buildingIds &&
            nearestBuilding.first.id != _navState.value.endBuildingId
        ) {
            _navState.update {
                it.copy(
                    startBuildingId = nearestBuilding.first.id,
                    selectedRouteIndex = 0,
                    autoRerouteCount = it.autoRerouteCount + 1,
                    lastDeviationMessage = "Off-route deviation detected (${closestOnRouteMeters.roundToInt()} m). Auto-rerouted from ${nearestBuilding.first.name}."
                )
            }
        }
    }

    // --- Events & Hackathon Actions (Organizer / Admin) ---
    fun saveEvent(event: CampusEventEntity) {
        if (_activeRole.value != UnifiedRole.ORGANIZER && _activeRole.value != UnifiedRole.ADMIN) {
            postToast("Organizer or Administrator role required to manage events.")
            return
        }
        viewModelScope.launch {
            repository.saveEvent(event).fold(
                onSuccess = { postToast("Event saved to Campus Dashboard.") },
                onFailure = { postToast(it.message ?: "Failed to save event.") }
            )
        }
    }

    fun deleteEvent(eventId: Long) {
        if (_activeRole.value != UnifiedRole.ORGANIZER && _activeRole.value != UnifiedRole.ADMIN) {
            postToast("Organizer or Administrator role required to delete events.")
            return
        }
        viewModelScope.launch {
            repository.deleteEvent(eventId)
            postToast("Event removed.")
        }
    }

    // --- Student Feedback & Organizer Q&A ---
    fun submitQa(type: String, authorLabel: String, subject: String, message: String) {
        viewModelScope.launch {
            repository.submitQa(type, authorLabel, subject, message).fold(
                onSuccess = { postToast("$type submitted to Event Organizers.") },
                onFailure = { postToast(it.message ?: "Could not submit entry.") }
            )
        }
    }

    fun replyQa(item: OrganizerQaEntity, reply: String, markResolved: Boolean) {
        if (_activeRole.value != UnifiedRole.ORGANIZER && _activeRole.value != UnifiedRole.ADMIN) {
            postToast("Only Event Organizers or Administrators can reply to Q&A items.")
            return
        }
        viewModelScope.launch {
            val responder = if (_activeRole.value == UnifiedRole.ADMIN) "Campus Admin" else "Event Organizer"
            repository.replyQa(item, reply, responder, markResolved).fold(
                onSuccess = { postToast(if (markResolved) "Reply posted & marked Resolved." else "Reply posted.") },
                onFailure = { postToast(it.message ?: "Could not post reply.") }
            )
        }
    }

    // --- Lost & Found ---
    fun reportLostFound(
        kind: String,
        title: String,
        category: String,
        description: String,
        locationLabel: String,
        dateLabel: String,
        photoUri: String?
    ) {
        viewModelScope.launch {
            repository.reportLostFound(kind, title, category, description, locationLabel, dateLabel, photoUri).fold(
                onSuccess = { postToast("$kind item report submitted for verification.") },
                onFailure = { postToast(it.message ?: "Could not submit report.") }
            )
        }
    }

    fun submitProtectedContactRequest(itemId: Long, alias: String, handoffNote: String) {
        viewModelScope.launch {
            repository.submitProtectedContactRequest(itemId, alias, handoffNote).fold(
                onSuccess = { postToast("Protected handoff request logged without exposing personal phone/email.") },
                onFailure = { postToast(it.message ?: "Could not send request.") }
            )
        }
    }

    fun moderateLostFoundStatus(itemId: Long, newStatus: String) {
        if (_activeRole.value != UnifiedRole.ADMIN) {
            postToast("Administrator role required for Lost & Found moderation.")
            return
        }
        viewModelScope.launch {
            repository.updateLostFoundStatus(itemId, newStatus)
            postToast("Lost & Found item marked as $newStatus.")
        }
    }

    // --- Admin Campus Infrastructure, Floor Plans, Pathway Blocks, Emergency & Announcements ---
    fun updateBuildingFloorPlan(buildingId: String, uri: String?) {
        if (_activeRole.value != UnifiedRole.ADMIN) {
            postToast("Administrator role required to configure floor plans.")
            return
        }
        viewModelScope.launch {
            repository.updateFloorPlan(buildingId, uri)
            postToast(if (uri != null) "Custom floor plan saved." else "Custom floor plan cleared.")
        }
    }

    fun saveRoomLabel(room: CampusRoomEntity) {
        if (_activeRole.value != UnifiedRole.ADMIN) {
            postToast("Administrator role required to configure room labels.")
            return
        }
        viewModelScope.launch {
            repository.saveRoom(room)
            postToast("Indoor room label saved.")
        }
    }

    fun deleteRoomLabel(roomId: Long) {
        if (_activeRole.value != UnifiedRole.ADMIN) {
            postToast("Administrator role required to remove room labels.")
            return
        }
        viewModelScope.launch {
            repository.deleteRoom(roomId)
            postToast("Indoor room removed.")
        }
    }

    fun togglePathwayBlocked(pathway: CampusPathwayEntity, blocked: Boolean, reason: String?) {
        if (_activeRole.value != UnifiedRole.ADMIN) {
            postToast("Administrator role required to manage pathway blocks.")
            return
        }
        viewModelScope.launch {
            repository.setPathwayBlocked(pathway.id, blocked, if (blocked) reason ?: "Temporary maintenance" else null)
            postToast(if (blocked) "Pathway blocked; map routes updated." else "Pathway reopened.")
        }
    }

    fun publishAnnouncement(title: String, body: String, severity: String) {
        if (_activeRole.value != UnifiedRole.ADMIN) {
            postToast("Administrator role required to publish campus announcements.")
            return
        }
        viewModelScope.launch {
            repository.publishAnnouncement(title, body, severity, "Campus Administration").fold(
                onSuccess = { postToast("Campus announcement published.") },
                onFailure = { postToast(it.message ?: "Failed to publish announcement.") }
            )
        }
    }

    fun deleteAnnouncement(id: Long) {
        if (_activeRole.value != UnifiedRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteAnnouncement(id)
            postToast("Announcement removed.")
        }
    }

    fun saveEmergencyContact(contact: EmergencyContactEntity) {
        if (_activeRole.value != UnifiedRole.ADMIN) {
            postToast("Administrator role required to edit emergency contacts.")
            return
        }
        viewModelScope.launch {
            repository.saveEmergencyContact(contact).fold(
                onSuccess = { postToast("Emergency contact saved.") },
                onFailure = { postToast(it.message ?: "Failed to save contact.") }
            )
        }
    }

    fun deleteEmergencyContact(id: Long) {
        if (_activeRole.value != UnifiedRole.ADMIN) return
        viewModelScope.launch {
            repository.deleteEmergencyContact(id)
            postToast("Emergency contact removed.")
        }
    }

    override fun onCleared() {
        locationTracker.stopTracking()
        super.onCleared()
    }

    companion object {
        fun factory(
            repository: CampusDataRepository,
            locationTracker: LiveLocationTracker
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CampusHubViewModel(repository, locationTracker) as T
            }
        }
    }
}
