package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Stores anonymous student complaints.
 * Intentionally omits all student identity fields (no name, USN, email, phone, IP, or device ID).
 * Only a SHA-256 hash of the student's secret tracking code is stored.
 */
@Entity(
    tableName = "complaints",
    indices = [
        Index(value = ["referenceCode"], unique = true),
        Index(value = ["trackingCodeHash"], unique = true),
        Index(value = ["department"]),
        Index(value = ["status"])
    ]
)
data class ComplaintEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val referenceCode: String,
    val trackingCodeHash: String,
    val department: String,
    val semester: String,
    val section: String,
    val subject: String,
    val teacherName: String?,
    val category: String,
    val title: String,
    val description: String,
    val attachmentUri: String?,
    val attachmentName: String?,
    val attachmentSizeBytes: Long?,
    val status: String,
    val priority: String,
    val assignedTo: String?,
    val resolutionSummary: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val resolvedAtMillis: Long?
)

@Entity(
    tableName = "complaint_status_updates",
    foreignKeys = [
        ForeignKey(
            entity = ComplaintEntity::class,
            parentColumns = ["id"],
            childColumns = ["complaintId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["complaintId"])]
)
data class ComplaintStatusUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val complaintId: Long,
    val status: String,
    val publicNote: String,
    val updatedByRole: String,
    val timestampMillis: Long
)

/**
 * Strictly private internal admin notes. Never queried or returned to the student tracking view.
 */
@Entity(
    tableName = "complaint_internal_notes",
    foreignKeys = [
        ForeignKey(
            entity = ComplaintEntity::class,
            parentColumns = ["id"],
            childColumns = ["complaintId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["complaintId"])]
)
data class ComplaintInternalNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val complaintId: Long,
    val authorName: String,
    val authorRole: String,
    val note: String,
    val timestampMillis: Long
)

@Entity(tableName = "faqs")
data class FaqEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val question: String,
    val answer: String,
    val category: String,
    val updatedAtMillis: Long
)

@Entity(
    tableName = "notifications",
    indices = [Index(value = ["audience"]), Index(value = ["trackingCodeHash"])]
)
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val audience: String, // "ADMIN" or "STUDENT"
    val trackingCodeHash: String?,
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val timestampMillis: Long
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val adminName: String,
    val adminRole: String,
    val action: String,
    val targetReference: String,
    val details: String,
    val timestampMillis: Long
)
