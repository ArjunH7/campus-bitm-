package com.example.data.repository

import com.example.data.local.AuditLogEntity
import com.example.data.local.ComplaintEntity
import com.example.data.local.ComplaintInternalNoteEntity
import com.example.data.local.ComplaintStatusUpdateEntity
import com.example.data.local.FaqEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PortalDao
import com.example.data.model.AcademicCatalog
import com.example.data.model.AdminAccount
import com.example.data.model.AdminComplaintDetails
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.ComplaintDraft
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.ComplaintSubmissionResult
import com.example.data.model.StatCount
import com.example.data.model.TrackedComplaintDetails
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PortalRepository(private val dao: PortalDao) {

    private val rateLimitMutex = Mutex()
    private val recentSubmissionTimestamps = ArrayDeque<Long>()
    private val maxSubmissionsPerMinute = 5
    private val rateWindowMillis = 60_000L

    val allComplaints: Flow<List<ComplaintEntity>> = dao.observeAllComplaints()
    val faqs: Flow<List<FaqEntity>> = dao.observeFaqs()
    val adminNotifications: Flow<List<NotificationEntity>> = dao.observeAdminNotifications()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.observeAuditLogs()

    suspend fun ensureDefaultFaqsSeeded() {
        if (dao.getFaqCount() == 0) {
            val now = System.currentTimeMillis()
            val seed = AcademicCatalog.defaultFaqs.map { (q, a, cat) ->
                FaqEntity(question = q, answer = a, category = cat, updatedAtMillis = now)
            }
            dao.insertFaqs(seed)
        }
    }

    suspend fun submitAnonymousComplaint(draft: ComplaintDraft): Result<ComplaintSubmissionResult> {
        val now = System.currentTimeMillis()

        // Rate limit & spam protection
        val rateLimited = rateLimitMutex.withLock {
            while (recentSubmissionTimestamps.isNotEmpty() &&
                now - recentSubmissionTimestamps.first() > rateWindowMillis
            ) {
                recentSubmissionTimestamps.removeFirst()
            }
            if (recentSubmissionTimestamps.size >= maxSubmissionsPerMinute) {
                true
            } else {
                recentSubmissionTimestamps.addLast(now)
                false
            }
        }
        if (rateLimited) {
            return Result.failure(
                IllegalStateException("Too many submissions in a short period. Please wait a minute before submitting again.")
            )
        }

        // Server-equivalent validation & sanitization
        val department = SecurityUtils.sanitizeText(draft.department, 120)
        val semester = SecurityUtils.sanitizeText(draft.semester, 40)
        val section = SecurityUtils.sanitizeText(draft.section, 30)
        val subject = SecurityUtils.sanitizeText(draft.subject, 120)
        val teacher = SecurityUtils.sanitizeText(draft.teacherName, 80).ifBlank { null }
        val category = SecurityUtils.sanitizeText(draft.category, 80)
        val title = SecurityUtils.sanitizeText(draft.title, 140)
        val description = SecurityUtils.sanitizeText(draft.description, 3000)

        if (department.isBlank() || semester.isBlank() || section.isBlank() ||
            subject.isBlank() || category.isBlank()
        ) {
            return Result.failure(IllegalArgumentException("Please complete all required academic fields."))
        }
        if (title.length < 5) {
            return Result.failure(IllegalArgumentException("Complaint title must be at least 5 characters."))
        }
        if (description.length < 20) {
            return Result.failure(IllegalArgumentException("Please provide at least 20 characters describing the issue."))
        }

        val attachmentError = SecurityUtils.validateAttachment(draft.attachmentSizeBytes, null)
        if (attachmentError != null) {
            return Result.failure(IllegalArgumentException(attachmentError))
        }

        val rawTrackingCode = SecurityUtils.generateSecureTrackingCode()
        val trackingHash = SecurityUtils.sha256Hex(rawTrackingCode)
        val referenceCode = SecurityUtils.generateReferenceCode()

        val initialPriority = inferInitialPriority(category, title, description)

        val entity = ComplaintEntity(
            referenceCode = referenceCode,
            trackingCodeHash = trackingHash,
            department = department,
            semester = semester,
            section = section,
            subject = subject,
            teacherName = teacher,
            category = category,
            title = title,
            description = description,
            attachmentUri = draft.attachmentUri,
            attachmentName = draft.attachmentName,
            attachmentSizeBytes = draft.attachmentSizeBytes,
            status = ComplaintStatus.SUBMITTED.name,
            priority = initialPriority.name,
            assignedTo = null,
            resolutionSummary = null,
            createdAtMillis = now,
            updatedAtMillis = now,
            resolvedAtMillis = null
        )

        return try {
            val complaintId = dao.insertComplaint(entity)
            dao.insertStatusUpdate(
                ComplaintStatusUpdateEntity(
                    complaintId = complaintId,
                    status = ComplaintStatus.SUBMITTED.name,
                    publicNote = "Complaint received anonymously and queued for academic grievance review.",
                    updatedByRole = "System",
                    timestampMillis = now
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    audience = "ADMIN",
                    trackingCodeHash = null,
                    title = "New Complaint: $referenceCode",
                    message = "$department • $category ($initialPriority priority)",
                    isRead = false,
                    timestampMillis = now
                )
            )
            dao.insertNotification(
                NotificationEntity(
                    audience = "STUDENT",
                    trackingCodeHash = trackingHash,
                    title = "Complaint Submitted ($referenceCode)",
                    message = "Your anonymous report has been logged. Save your tracking code to follow status updates.",
                    isRead = false,
                    timestampMillis = now
                )
            )
            Result.success(
                ComplaintSubmissionResult(
                    referenceCode = referenceCode,
                    trackingCode = rawTrackingCode,
                    submittedAtMillis = now
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeTrackedComplaint(rawTrackingCode: String): Flow<TrackedComplaintDetails?> {
        val normalized = SecurityUtils.normalizeTrackingCode(rawTrackingCode)
        if (normalized.length < 6) return flowOf(null)
        val hash = SecurityUtils.sha256Hex(normalized)
        return dao.observeComplaintByTrackingHash(hash).flatMapLatest { complaint ->
            if (complaint == null) {
                flowOf(null)
            } else {
                dao.observeStatusUpdates(complaint.id).combine(flowOf(complaint)) { updates, c ->
                    TrackedComplaintDetails(complaint = c, statusHistory = updates)
                }
            }
        }
    }

    fun observeStudentNotifications(rawTrackingCode: String): Flow<List<NotificationEntity>> {
        val normalized = SecurityUtils.normalizeTrackingCode(rawTrackingCode)
        if (normalized.length < 6) return flowOf(emptyList())
        return dao.observeStudentNotificationsByHash(SecurityUtils.sha256Hex(normalized))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAdminComplaintDetails(complaintId: Long): Flow<AdminComplaintDetails?> {
        return dao.observeComplaintById(complaintId).flatMapLatest { complaint ->
            if (complaint == null) {
                flowOf(null)
            } else {
                combine(
                    dao.observeStatusUpdates(complaint.id),
                    dao.observeInternalNotes(complaint.id)
                ) { history, notes ->
                    AdminComplaintDetails(
                        complaint = complaint,
                        statusHistory = history,
                        internalNotes = notes
                    )
                }
            }
        }
    }

    suspend fun updateComplaintStatus(
        complaintId: Long,
        newStatus: ComplaintStatus,
        publicUpdateNote: String,
        resolutionSummary: String?,
        admin: AdminAccount
    ): Result<Unit> {
        val existing = dao.getComplaintById(complaintId)
            ?: return Result.failure(IllegalArgumentException("Complaint not found."))
        val now = System.currentTimeMillis()
        val sanitizedNote = SecurityUtils.sanitizeText(publicUpdateNote, 600)
            .ifBlank { "Status updated to ${newStatus.label}." }
        val sanitizedResolution = resolutionSummary?.let { SecurityUtils.sanitizeText(it, 1000) }
            ?.ifBlank { existing.resolutionSummary } ?: existing.resolutionSummary

        val resolvedAt = if (newStatus == ComplaintStatus.RESOLVED || newStatus == ComplaintStatus.CLOSED) {
            existing.resolvedAtMillis ?: now
        } else {
            existing.resolvedAtMillis
        }

        val updated = existing.copy(
            status = newStatus.name,
            resolutionSummary = sanitizedResolution,
            updatedAtMillis = now,
            resolvedAtMillis = resolvedAt
        )
        dao.updateComplaint(updated)
        dao.insertStatusUpdate(
            ComplaintStatusUpdateEntity(
                complaintId = complaintId,
                status = newStatus.name,
                publicNote = sanitizedNote,
                updatedByRole = admin.role.displayTitle,
                timestampMillis = now
            )
        )
        dao.insertNotification(
            NotificationEntity(
                audience = "STUDENT",
                trackingCodeHash = existing.trackingCodeHash,
                title = "Status Update: ${newStatus.label}",
                message = "${existing.referenceCode}: $sanitizedNote",
                isRead = false,
                timestampMillis = now
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                adminName = admin.displayName,
                adminRole = admin.role.displayTitle,
                action = "STATUS_UPDATED",
                targetReference = existing.referenceCode,
                details = "Changed status from ${existing.status} to ${newStatus.name}.",
                timestampMillis = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun updatePriorityAndAssignment(
        complaintId: Long,
        priority: ComplaintPriority,
        assignedTo: String?,
        admin: AdminAccount
    ): Result<Unit> {
        val existing = dao.getComplaintById(complaintId)
            ?: return Result.failure(IllegalArgumentException("Complaint not found."))
        val now = System.currentTimeMillis()
        val cleanAssignee = assignedTo?.let { SecurityUtils.sanitizeText(it, 120) }?.ifBlank { null }

        val shouldMoveToAssigned = cleanAssignee != null &&
            existing.assignedTo != cleanAssignee &&
            existing.status == ComplaintStatus.SUBMITTED.name

        val nextStatus = if (shouldMoveToAssigned) ComplaintStatus.ASSIGNED.name else existing.status

        dao.updateComplaint(
            existing.copy(
                priority = priority.name,
                assignedTo = cleanAssignee,
                status = nextStatus,
                updatedAtMillis = now
            )
        )
        if (shouldMoveToAssigned) {
            dao.insertStatusUpdate(
                ComplaintStatusUpdateEntity(
                    complaintId = complaintId,
                    status = ComplaintStatus.ASSIGNED.name,
                    publicNote = "Assigned to an authorized academic reviewer for follow-up.",
                    updatedByRole = admin.role.displayTitle,
                    timestampMillis = now
                )
            )
        }
        dao.insertAuditLog(
            AuditLogEntity(
                adminName = admin.displayName,
                adminRole = admin.role.displayTitle,
                action = "TRIAGE_ASSIGNED",
                targetReference = existing.referenceCode,
                details = "Priority=${priority.label}, AssignedTo=${cleanAssignee ?: "Unassigned"}",
                timestampMillis = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun addPrivateInternalNote(
        complaintId: Long,
        noteText: String,
        admin: AdminAccount
    ): Result<Unit> {
        val existing = dao.getComplaintById(complaintId)
            ?: return Result.failure(IllegalArgumentException("Complaint not found."))
        val sanitized = SecurityUtils.sanitizeText(noteText, 1200)
        if (sanitized.length < 3) {
            return Result.failure(IllegalArgumentException("Internal note is too short."))
        }
        val now = System.currentTimeMillis()
        dao.insertInternalNote(
            ComplaintInternalNoteEntity(
                complaintId = complaintId,
                authorName = admin.displayName,
                authorRole = admin.role.displayTitle,
                note = sanitized,
                timestampMillis = now
            )
        )
        dao.insertAuditLog(
            AuditLogEntity(
                adminName = admin.displayName,
                adminRole = admin.role.displayTitle,
                action = "INTERNAL_NOTE_ADDED",
                targetReference = existing.referenceCode,
                details = "Added confidential administrative note (${sanitized.length} chars).",
                timestampMillis = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun saveFaq(
        faqId: Long?,
        question: String,
        answer: String,
        category: String,
        admin: AdminAccount
    ): Result<Unit> {
        if (!admin.role.canManageFaqs) {
            return Result.failure(SecurityException("Only Super Administrators can modify institutional FAQs."))
        }
        val cleanQ = SecurityUtils.sanitizeText(question, 220)
        val cleanA = SecurityUtils.sanitizeText(answer, 1200)
        val cleanCat = SecurityUtils.sanitizeText(category, 60).ifBlank { "General" }
        if (cleanQ.length < 6 || cleanA.length < 10) {
            return Result.failure(IllegalArgumentException("FAQ question and answer must be descriptive."))
        }
        val now = System.currentTimeMillis()
        if (faqId == null || faqId == 0L) {
            dao.insertFaq(FaqEntity(question = cleanQ, answer = cleanA, category = cleanCat, updatedAtMillis = now))
        } else {
            dao.updateFaq(FaqEntity(id = faqId, question = cleanQ, answer = cleanA, category = cleanCat, updatedAtMillis = now))
        }
        dao.insertAuditLog(
            AuditLogEntity(
                adminName = admin.displayName,
                adminRole = admin.role.displayTitle,
                action = if (faqId == null) "FAQ_CREATED" else "FAQ_UPDATED",
                targetReference = "FAQ",
                details = cleanQ,
                timestampMillis = now
            )
        )
        return Result.success(Unit)
    }

    suspend fun deleteFaq(faq: FaqEntity, admin: AdminAccount): Result<Unit> {
        if (!admin.role.canManageFaqs) {
            return Result.failure(SecurityException("Only Super Administrators can delete institutional FAQs."))
        }
        dao.deleteFaq(faq.id)
        dao.insertAuditLog(
            AuditLogEntity(
                adminName = admin.displayName,
                adminRole = admin.role.displayTitle,
                action = "FAQ_DELETED",
                targetReference = "FAQ-${faq.id}",
                details = faq.question,
                timestampMillis = System.currentTimeMillis()
            )
        )
        return Result.success(Unit)
    }

    suspend fun markAdminNotificationsRead() {
        dao.markAllNotificationsRead("ADMIN")
    }

    suspend fun recordAdminAction(admin: AdminAccount, action: String, target: String, details: String) {
        dao.insertAuditLog(
            AuditLogEntity(
                adminName = admin.displayName,
                adminRole = admin.role.displayTitle,
                action = action,
                targetReference = target,
                details = details,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    fun computeAnalytics(complaints: List<ComplaintEntity>): AnalyticsSnapshot {
        val now = System.currentTimeMillis()
        val overdueThresholdMs = 72L * 3600L * 1000L // 72 hours
        val newCount = complaints.count { it.status == ComplaintStatus.SUBMITTED.name }
        val underReviewCount = complaints.count { it.status == ComplaintStatus.UNDER_REVIEW.name }
        val resolvedCount = complaints.count {
            it.status == ComplaintStatus.RESOLVED.name || it.status == ComplaintStatus.CLOSED.name
        }
        val pendingCount = complaints.size - resolvedCount
        val overdueCount = complaints.count { c ->
            val open = c.status != ComplaintStatus.RESOLVED.name && c.status != ComplaintStatus.CLOSED.name
            open && (now - c.createdAtMillis) > overdueThresholdMs
        }
        val resolutionDurationsHours = complaints.mapNotNull { c ->
            c.resolvedAtMillis?.let { resolved ->
                ((resolved - c.createdAtMillis).coerceAtLeast(0L)) / 3_600_000.0
            }
        }
        val avgResolutionHours = if (resolutionDurationsHours.isEmpty()) null else resolutionDurationsHours.average()

        val byDept = complaints.groupingBy { it.department }.eachCount()
            .entries.sortedByDescending { it.value }.map { StatCount(it.key, it.value) }

        val byCat = complaints.groupingBy { it.category }.eachCount()
            .entries.sortedByDescending { it.value }.map { StatCount(it.key, it.value) }

        val bySubject = complaints.groupingBy { it.subject }.eachCount()
            .entries.sortedByDescending { it.value }.take(6).map { StatCount(it.key, it.value) }

        val monthFmt = SimpleDateFormat("MMM yy", Locale.US)
        val monthly = complaints
            .sortedBy { it.createdAtMillis }
            .groupBy { monthFmt.format(Date(it.createdAtMillis)) }
            .map { (month, list) -> StatCount(month, list.size) }

        return AnalyticsSnapshot(
            totalComplaints = complaints.size,
            newComplaints = newCount,
            pendingComplaints = pendingCount,
            underReviewComplaints = underReviewCount,
            resolvedComplaints = resolvedCount,
            overdueComplaints = overdueCount,
            averageResolutionHours = avgResolutionHours,
            byDepartment = byDept,
            byCategory = byCat,
            bySubject = bySubject,
            monthlyTrends = monthly
        )
    }

    private fun inferInitialPriority(category: String, title: String, desc: String): ComplaintPriority {
        val text = "$title $desc".lowercase(Locale.US)
        val urgentTerms = listOf("safety", "harass", "threat", "hazard", "emergency", "exam tomorrow", "fire", "shock")
        val highTerms = listOf("exam", "grading", "broken", "bias", "unfair", "lab equipment", "missed syllabus")
        return when {
            urgentTerms.any { it in text } -> ComplaintPriority.URGENT
            category == "Faculty behaviour" || highTerms.any { it in text } -> ComplaintPriority.HIGH
            category == "Laboratory-related issues" || category == "Assignment and examination concerns" -> ComplaintPriority.MEDIUM
            else -> ComplaintPriority.LOW
        }
    }
}
