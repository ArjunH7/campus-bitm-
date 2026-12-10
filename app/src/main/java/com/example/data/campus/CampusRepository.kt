package com.example.data.campus

import com.example.data.local.PortalPreferences
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.flow.Flow

/**
 * Backend-agnostic Campus Repository interface.
 * Currently backed by local Room + DataStore; cleanly swappable to Supabase or Firebase Firestore.
 */
interface CampusDataRepository {
    val buildings: Flow<List<CampusBuildingEntity>>
    val rooms: Flow<List<CampusRoomEntity>>
    val pathways: Flow<List<CampusPathwayEntity>>
    val events: Flow<List<CampusEventEntity>>
    val organizerQa: Flow<List<OrganizerQaEntity>>
    val lostFoundItems: Flow<List<LostFoundItemEntity>>
    val announcements: Flow<List<CampusAnnouncementEntity>>
    val emergencyContacts: Flow<List<EmergencyContactEntity>>
    val recentDestinations: Flow<List<String>>
    val frequentVisitCounts: Flow<Map<String, Int>>

    suspend fun ensureSeeded()
    suspend fun recordVisit(buildingId: String)
    suspend fun verifyOrganizerPin(inputPin: String): Boolean
    suspend fun verifyAdminPin(inputPin: String): Boolean

    // Admin Map & Infrastructure
    suspend fun updateFloorPlan(buildingId: String, uri: String?)
    suspend fun saveRoom(room: CampusRoomEntity)
    suspend fun deleteRoom(roomId: Long)
    suspend fun setPathwayBlocked(pathwayId: String, blocked: Boolean, reason: String?)

    // Events (Organizer)
    suspend fun saveEvent(event: CampusEventEntity): Result<Unit>
    suspend fun deleteEvent(eventId: Long)

    // Organizer Q&A
    suspend fun submitQa(type: String, authorLabel: String, subject: String, message: String): Result<Unit>
    suspend fun replyQa(item: OrganizerQaEntity, reply: String, organizerName: String, markResolved: Boolean): Result<Unit>

    // Lost & Found
    suspend fun reportLostFound(
        kind: String,
        title: String,
        category: String,
        description: String,
        locationLabel: String,
        dateLabel: String,
        photoUri: String?
    ): Result<Unit>
    suspend fun submitProtectedContactRequest(itemId: Long, alias: String, handoffNote: String): Result<Unit>
    suspend fun updateLostFoundStatus(itemId: Long, status: String)
    fun observeContactRequests(itemId: Long): Flow<List<LostFoundContactRequestEntity>>

    // Announcements & Emergency Contacts (Admin)
    suspend fun publishAnnouncement(title: String, body: String, severity: String, authorName: String): Result<Unit>
    suspend fun deleteAnnouncement(id: Long)
    suspend fun saveEmergencyContact(contact: EmergencyContactEntity): Result<Unit>
    suspend fun deleteEmergencyContact(id: Long)
}

class LocalCampusRepository(
    private val dao: CampusDao,
    private val preferences: PortalPreferences
) : CampusDataRepository {

    override val buildings = dao.observeBuildings()
    override val rooms = dao.observeRooms()
    override val pathways = dao.observePathways()
    override val events = dao.observeEvents()
    override val organizerQa = dao.observeOrganizerQa()
    override val lostFoundItems = dao.observeLostFoundItems()
    override val announcements = dao.observeAnnouncements()
    override val emergencyContacts = dao.observeEmergencyContacts()
    override val recentDestinations = preferences.recentDestinations
    override val frequentVisitCounts = preferences.frequentVisitCounts

    override suspend fun ensureSeeded() {
        preferences.ensureRolePinHashesInitialized()
        val currentSeedVersion = preferences.getCampusSeedVersion()
        val needsUpgrade = currentSeedVersion < CampusSeedData.SEED_VERSION

        if (dao.getBuildingCount() == 0 || needsUpgrade) {
            val existingFloorPlans = dao.getAllBuildingsOnce().associate { it.id to it.customFloorPlanUri }
            val upgradedBuildings = CampusSeedData.buildings.map { b ->
                b.copy(customFloorPlanUri = existingFloorPlans[b.id] ?: b.customFloorPlanUri)
            }
            dao.insertBuildings(upgradedBuildings)

            val existingPathwayBlocks = dao.getAllPathwaysOnce().associate { it.id to (it.isBlocked to it.blockReason) }
            val upgradedPathways = CampusSeedData.pathways.map { p ->
                val blockInfo = existingPathwayBlocks[p.id]
                if (blockInfo != null) {
                    p.copy(isBlocked = blockInfo.first, blockReason = blockInfo.second)
                } else {
                    p
                }
            }
            dao.insertPathways(upgradedPathways)
        }
        if (dao.getRoomCount() == 0) {
            dao.insertRooms(CampusSeedData.rooms)
        }
        if (dao.getEventCount() == 0) {
            dao.insertEvents(CampusSeedData.starterEvents)
        }
        if (dao.getAnnouncementCount() == 0) {
            dao.insertAnnouncements(CampusSeedData.starterAnnouncements)
        }
        if (needsUpgrade) {
            dao.deleteSampleEmergencyContacts()
        }
        if (dao.getEmergencyContactCount() == 0) {
            dao.insertEmergencyContacts(CampusSeedData.starterEmergencyContacts)
        }
        if (needsUpgrade) {
            preferences.setCampusSeedVersion(CampusSeedData.SEED_VERSION)
        }
    }

    override suspend fun verifyOrganizerPin(inputPin: String): Boolean =
        preferences.verifyOrganizerPin(inputPin)

    override suspend fun verifyAdminPin(inputPin: String): Boolean =
        preferences.verifyAdminPin(inputPin)

    override suspend fun recordVisit(buildingId: String) {
        preferences.recordDestinationVisit(buildingId)
    }

    override suspend fun updateFloorPlan(buildingId: String, uri: String?) {
        dao.updateBuildingFloorPlan(buildingId, uri)
    }

    override suspend fun saveRoom(room: CampusRoomEntity) {
        val clean = room.copy(
            name = SecurityUtils.sanitizeText(room.name, 80),
            roomCode = SecurityUtils.sanitizeText(room.roomCode, 20)
        )
        if (clean.id == 0L) dao.insertRoom(clean) else dao.updateRoom(clean)
    }

    override suspend fun deleteRoom(roomId: Long) {
        dao.deleteRoom(roomId)
    }

    override suspend fun setPathwayBlocked(pathwayId: String, blocked: Boolean, reason: String?) {
        dao.setPathwayBlocked(pathwayId, blocked, reason?.let { SecurityUtils.sanitizeText(it, 120) })
    }

    override suspend fun saveEvent(event: CampusEventEntity): Result<Unit> {
        val cleanTitle = SecurityUtils.sanitizeText(event.title, 120)
        val cleanDesc = SecurityUtils.sanitizeText(event.description, 1200)
        if (cleanTitle.length < 4) return Result.failure(IllegalArgumentException("Event title is too short."))
        if (cleanDesc.length < 10) return Result.failure(IllegalArgumentException("Provide a brief event description."))
        val sanitized = event.copy(
            title = cleanTitle,
            description = cleanDesc,
            organizerName = SecurityUtils.sanitizeText(event.organizerName, 80).ifBlank { "Campus Event Team" },
            dateLabel = SecurityUtils.sanitizeText(event.dateLabel, 40).ifBlank { "TBA" },
            timeLabel = SecurityUtils.sanitizeText(event.timeLabel, 40).ifBlank { "TBA" }
        )
        if (sanitized.id == 0L) dao.insertEvent(sanitized) else dao.updateEvent(sanitized)
        return Result.success(Unit)
    }

    override suspend fun deleteEvent(eventId: Long) {
        dao.deleteEvent(eventId)
    }

    override suspend fun submitQa(
        type: String,
        authorLabel: String,
        subject: String,
        message: String
    ): Result<Unit> {
        val cleanSubj = SecurityUtils.sanitizeText(subject, 120)
        val cleanMsg = SecurityUtils.sanitizeText(message, 1500)
        if (cleanSubj.length < 4 || cleanMsg.length < 10) {
            return Result.failure(IllegalArgumentException("Please enter a clear subject and message (at least 10 characters)."))
        }
        dao.insertQa(
            OrganizerQaEntity(
                type = type,
                authorLabel = SecurityUtils.sanitizeText(authorLabel, 50).ifBlank { "Anonymous Student" },
                subject = cleanSubj,
                message = cleanMsg,
                status = "Open",
                createdAtMillis = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    override suspend fun replyQa(
        item: OrganizerQaEntity,
        reply: String,
        organizerName: String,
        markResolved: Boolean
    ): Result<Unit> {
        val cleanReply = SecurityUtils.sanitizeText(reply, 1200)
        if (cleanReply.length < 3) {
            return Result.failure(IllegalArgumentException("Reply message cannot be empty."))
        }
        dao.updateQa(
            item.copy(
                organizerReply = cleanReply,
                repliedBy = organizerName,
                status = if (markResolved) "Resolved" else "Open",
                repliedAtMillis = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    override suspend fun reportLostFound(
        kind: String,
        title: String,
        category: String,
        description: String,
        locationLabel: String,
        dateLabel: String,
        photoUri: String?
    ): Result<Unit> {
        val cleanTitle = SecurityUtils.sanitizeText(title, 100)
        val cleanDesc = SecurityUtils.sanitizeText(description, 1000)
        val cleanLoc = SecurityUtils.sanitizeText(locationLabel, 100)
        if (cleanTitle.length < 3 || cleanDesc.length < 8 || cleanLoc.isBlank()) {
            return Result.failure(IllegalArgumentException("Please provide item title, description, and approximate campus location."))
        }
        dao.insertLostFoundItem(
            LostFoundItemEntity(
                kind = kind,
                title = cleanTitle,
                category = category,
                description = cleanDesc,
                locationLabel = cleanLoc,
                dateLabel = SecurityUtils.sanitizeText(dateLabel, 40).ifBlank { "Today" },
                photoUri = photoUri,
                status = "Pending Verification",
                createdAtMillis = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    override suspend fun submitProtectedContactRequest(
        itemId: Long,
        alias: String,
        handoffNote: String
    ): Result<Unit> {
        val cleanAlias = SecurityUtils.sanitizeText(alias, 60).ifBlank { "Campus Student" }
        val cleanNote = SecurityUtils.sanitizeText(handoffNote, 500)
        if (cleanNote.length < 8) {
            return Result.failure(IllegalArgumentException("Describe how to identify the item or suggest a campus desk handoff."))
        }
        dao.insertContactRequest(
            LostFoundContactRequestEntity(
                itemId = itemId,
                requesterAlias = cleanAlias,
                handoffNote = cleanNote,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        dao.incrementContactRequestCount(itemId)
        return Result.success(Unit)
    }

    override suspend fun updateLostFoundStatus(itemId: Long, status: String) {
        dao.updateLostFoundStatus(itemId, status)
    }

    override fun observeContactRequests(itemId: Long): Flow<List<LostFoundContactRequestEntity>> =
        dao.observeContactRequestsForItem(itemId)

    override suspend fun publishAnnouncement(
        title: String,
        body: String,
        severity: String,
        authorName: String
    ): Result<Unit> {
        val cleanTitle = SecurityUtils.sanitizeText(title, 120)
        val cleanBody = SecurityUtils.sanitizeText(body, 800)
        if (cleanTitle.length < 4 || cleanBody.length < 10) {
            return Result.failure(IllegalArgumentException("Announcement title and details are required."))
        }
        dao.insertAnnouncement(
            CampusAnnouncementEntity(
                title = cleanTitle,
                body = cleanBody,
                severity = severity,
                authorName = authorName,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    override suspend fun deleteAnnouncement(id: Long) {
        dao.deleteAnnouncement(id)
    }

    override suspend fun saveEmergencyContact(contact: EmergencyContactEntity): Result<Unit> {
        val cleanLabel = SecurityUtils.sanitizeText(contact.label, 80)
        val cleanPhone = SecurityUtils.sanitizeText(contact.phoneNumber, 30)
        if (cleanLabel.length < 3 || cleanPhone.length < 3) {
            return Result.failure(IllegalArgumentException("Emergency contact label and phone number are required."))
        }
        val clean = contact.copy(
            label = cleanLabel,
            phoneNumber = cleanPhone,
            roleDescription = SecurityUtils.sanitizeText(contact.roleDescription, 120),
            locationNote = SecurityUtils.sanitizeText(contact.locationNote, 120)
        )
        if (clean.id == 0L) dao.insertEmergencyContact(clean) else dao.updateEmergencyContact(clean)
        return Result.success(Unit)
    }

    override suspend fun deleteEmergencyContact(id: Long) {
        dao.deleteEmergencyContact(id)
    }
}
