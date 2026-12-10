package com.example.data.campus

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CampusDao {
    // Buildings
    @Query("SELECT * FROM campus_buildings ORDER BY name ASC")
    fun observeBuildings(): Flow<List<CampusBuildingEntity>>

    @Query("SELECT * FROM campus_buildings")
    suspend fun getAllBuildingsOnce(): List<CampusBuildingEntity>

    @Query("SELECT COUNT(*) FROM campus_buildings")
    suspend fun getBuildingCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuildings(buildings: List<CampusBuildingEntity>)

    @Update
    suspend fun updateBuilding(building: CampusBuildingEntity)

    @Query("UPDATE campus_buildings SET customFloorPlanUri = :uri WHERE id = :buildingId")
    suspend fun updateBuildingFloorPlan(buildingId: String, uri: String?)

    // Rooms
    @Query("SELECT * FROM campus_rooms ORDER BY buildingId ASC, floor ASC, roomCode ASC")
    fun observeRooms(): Flow<List<CampusRoomEntity>>

    @Query("SELECT COUNT(*) FROM campus_rooms")
    suspend fun getRoomCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRooms(rooms: List<CampusRoomEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: CampusRoomEntity): Long

    @Update
    suspend fun updateRoom(room: CampusRoomEntity)

    @Query("DELETE FROM campus_rooms WHERE id = :roomId")
    suspend fun deleteRoom(roomId: Long)

    // Pathways
    @Query("SELECT * FROM campus_pathways ORDER BY id ASC")
    fun observePathways(): Flow<List<CampusPathwayEntity>>

    @Query("SELECT * FROM campus_pathways")
    suspend fun getAllPathwaysOnce(): List<CampusPathwayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPathways(pathways: List<CampusPathwayEntity>)

    @Query("UPDATE campus_pathways SET isBlocked = :blocked, blockReason = :reason WHERE id = :pathwayId")
    suspend fun setPathwayBlocked(pathwayId: String, blocked: Boolean, reason: String?)

    // Events
    @Query("SELECT * FROM campus_events ORDER BY createdAtMillis DESC")
    fun observeEvents(): Flow<List<CampusEventEntity>>

    @Query("SELECT COUNT(*) FROM campus_events")
    suspend fun getEventCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<CampusEventEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: CampusEventEntity): Long

    @Update
    suspend fun updateEvent(event: CampusEventEntity)

    @Query("DELETE FROM campus_events WHERE id = :eventId")
    suspend fun deleteEvent(eventId: Long)

    // Organizer Q&A
    @Query("SELECT * FROM organizer_qa ORDER BY createdAtMillis DESC")
    fun observeOrganizerQa(): Flow<List<OrganizerQaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQa(qa: OrganizerQaEntity): Long

    @Update
    suspend fun updateQa(qa: OrganizerQaEntity)

    // Lost & Found
    @Query("SELECT * FROM lost_found_items ORDER BY createdAtMillis DESC")
    fun observeLostFoundItems(): Flow<List<LostFoundItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLostFoundItem(item: LostFoundItemEntity): Long

    @Update
    suspend fun updateLostFoundItem(item: LostFoundItemEntity)

    @Query("UPDATE lost_found_items SET status = :status WHERE id = :itemId")
    suspend fun updateLostFoundStatus(itemId: Long, status: String)

    @Query("UPDATE lost_found_items SET contactRequestsCount = contactRequestsCount + 1 WHERE id = :itemId")
    suspend fun incrementContactRequestCount(itemId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContactRequest(req: LostFoundContactRequestEntity): Long

    @Query("SELECT * FROM lost_found_requests WHERE itemId = :itemId ORDER BY createdAtMillis DESC")
    fun observeContactRequestsForItem(itemId: Long): Flow<List<LostFoundContactRequestEntity>>

    // Announcements
    @Query("SELECT * FROM campus_announcements ORDER BY createdAtMillis DESC")
    fun observeAnnouncements(): Flow<List<CampusAnnouncementEntity>>

    @Query("SELECT COUNT(*) FROM campus_announcements")
    suspend fun getAnnouncementCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncements(items: List<CampusAnnouncementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(item: CampusAnnouncementEntity): Long

    @Query("DELETE FROM campus_announcements WHERE id = :id")
    suspend fun deleteAnnouncement(id: Long)

    // Emergency Contacts
    @Query("SELECT * FROM emergency_contacts ORDER BY id ASC")
    fun observeEmergencyContacts(): Flow<List<EmergencyContactEntity>>

    @Query("SELECT COUNT(*) FROM emergency_contacts")
    suspend fun getEmergencyContactCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergencyContacts(items: List<EmergencyContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmergencyContact(item: EmergencyContactEntity): Long

    @Update
    suspend fun updateEmergencyContact(item: EmergencyContactEntity)

    @Query("DELETE FROM emergency_contacts WHERE isSamplePlaceholder = 1")
    suspend fun deleteSampleEmergencyContacts()

    @Query("DELETE FROM emergency_contacts WHERE id = :id")
    suspend fun deleteEmergencyContact(id: Long)
}
