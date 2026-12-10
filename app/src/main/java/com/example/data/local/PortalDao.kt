package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PortalDao {
    // --- Complaints ---
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertComplaint(complaint: ComplaintEntity): Long

    @Update
    suspend fun updateComplaint(complaint: ComplaintEntity)

    @Query("SELECT * FROM complaints ORDER BY createdAtMillis DESC")
    fun observeAllComplaints(): Flow<List<ComplaintEntity>>

    @Query("SELECT * FROM complaints WHERE id = :id LIMIT 1")
    fun observeComplaintById(id: Long): Flow<ComplaintEntity?>

    @Query("SELECT * FROM complaints WHERE id = :id LIMIT 1")
    suspend fun getComplaintById(id: Long): ComplaintEntity?

    @Query("SELECT * FROM complaints WHERE trackingCodeHash = :hash LIMIT 1")
    fun observeComplaintByTrackingHash(hash: String): Flow<ComplaintEntity?>

    @Query("SELECT * FROM complaints WHERE trackingCodeHash = :hash LIMIT 1")
    suspend fun getComplaintByTrackingHash(hash: String): ComplaintEntity?

    // --- Public Status Updates ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatusUpdate(update: ComplaintStatusUpdateEntity): Long

    @Query("SELECT * FROM complaint_status_updates WHERE complaintId = :complaintId ORDER BY timestampMillis ASC")
    fun observeStatusUpdates(complaintId: Long): Flow<List<ComplaintStatusUpdateEntity>>

    // --- Private Admin Internal Notes ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInternalNote(note: ComplaintInternalNoteEntity): Long

    @Query("SELECT * FROM complaint_internal_notes WHERE complaintId = :complaintId ORDER BY timestampMillis DESC")
    fun observeInternalNotes(complaintId: Long): Flow<List<ComplaintInternalNoteEntity>>

    // --- FAQs ---
    @Query("SELECT * FROM faqs ORDER BY id ASC")
    fun observeFaqs(): Flow<List<FaqEntity>>

    @Query("SELECT COUNT(*) FROM faqs")
    suspend fun getFaqCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaq(faq: FaqEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFaqs(faqs: List<FaqEntity>)

    @Update
    suspend fun updateFaq(faq: FaqEntity)

    @Query("DELETE FROM faqs WHERE id = :faqId")
    suspend fun deleteFaq(faqId: Long)

    // --- Notifications ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationEntity): Long

    @Query("SELECT * FROM notifications WHERE audience = 'ADMIN' ORDER BY timestampMillis DESC")
    fun observeAdminNotifications(): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notifications WHERE audience = 'STUDENT' AND trackingCodeHash = :hash ORDER BY timestampMillis DESC")
    fun observeStudentNotificationsByHash(hash: String): Flow<List<NotificationEntity>>

    @Query("UPDATE notifications SET isRead = 1 WHERE audience = :audience")
    suspend fun markAllNotificationsRead(audience: String)

    // --- Audit Logs ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity): Long

    @Query("SELECT * FROM audit_logs ORDER BY timestampMillis DESC LIMIT 200")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>
}
