package com.example.data.campus

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "campus_buildings")
data class CampusBuildingEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String,
    val category: String, // Academic, Labs, Admin, Food, Medical, Exit, Auditorium
    val latitude: Double,
    val longitude: Double,
    val mapX: Float, // 0f..1f normalized campus layout X
    val mapY: Float, // 0f..1f normalized campus layout Y
    val hasRamp: Boolean,
    val hasElevator: Boolean,
    val isEmergencyExit: Boolean,
    val isMedicalStation: Boolean,
    val isFireAssembly: Boolean,
    val floorCount: Int,
    val customFloorPlanUri: String? = null,
    val description: String
)

@Entity(
    tableName = "campus_rooms",
    indices = [Index(value = ["buildingId"]), Index(value = ["category"])]
)
data class CampusRoomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val buildingId: String,
    val name: String,
    val roomCode: String,
    val floor: Int,
    val category: String, // Classrooms, Labs, Restrooms, Food, Admin, Exits
    val isAccessible: Boolean
)

@Entity(tableName = "campus_pathways")
data class CampusPathwayEntity(
    @PrimaryKey val id: String,
    val fromBuildingId: String,
    val toBuildingId: String,
    val distanceMeters: Int,
    val hasStairs: Boolean,
    val hasRampOrElevator: Boolean,
    val isBlocked: Boolean = false,
    val blockReason: String? = null
)

@Entity(tableName = "campus_events")
data class CampusEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String, // Hackathon, Workshop, Seminar, Cultural Fest
    val status: String, // Upcoming, Registration Open, Live Now, Completed
    val dateLabel: String,
    val timeLabel: String,
    val venueBuildingId: String,
    val venueLabel: String,
    val organizerName: String,
    val description: String,
    val posterUri: String? = null,
    val createdAtMillis: Long
)

@Entity(tableName = "organizer_qa")
data class OrganizerQaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // Question, Suggestion, Issue Report
    val authorLabel: String,
    val subject: String,
    val message: String,
    val status: String, // Open, Resolved
    val organizerReply: String? = null,
    val repliedBy: String? = null,
    val createdAtMillis: Long,
    val repliedAtMillis: Long? = null
)

@Entity(tableName = "lost_found_items")
data class LostFoundItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String, // Lost, Found
    val title: String,
    val category: String, // ID cards, Electronics, Books, Bags, Bottles, Stationery, Other
    val description: String,
    val locationLabel: String,
    val dateLabel: String,
    val photoUri: String? = null,
    val status: String, // Pending Verification, Verified, Returned
    val contactRequestsCount: Int = 0,
    val createdAtMillis: Long
)

@Entity(
    tableName = "lost_found_requests",
    indices = [Index(value = ["itemId"])]
)
data class LostFoundContactRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val requesterAlias: String,
    val handoffNote: String,
    val createdAtMillis: Long
)

@Entity(tableName = "campus_announcements")
data class CampusAnnouncementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val severity: String, // Info, Alert, Emergency
    val authorName: String,
    val createdAtMillis: Long
)

@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val roleDescription: String,
    val phoneNumber: String,
    val locationNote: String,
    val isSamplePlaceholder: Boolean = true
)
