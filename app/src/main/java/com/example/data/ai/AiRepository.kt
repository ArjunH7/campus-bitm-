package com.example.data.ai

import com.example.data.local.ComplaintEntity
import com.example.data.local.FaqEntity
import com.example.data.model.AcademicCatalog
import kotlinx.coroutines.delay
import java.util.Locale

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class ComplaintAiAnalysis(
    val suggestedCategory: String,
    val shortSummary: String,
    val urgencyAssessment: String,
    val isPotentiallyUrgent: Boolean,
    val reviewReminder: String,
    val isSamplePreview: Boolean
)

data class InstitutionalAiInsights(
    val recurringThemes: List<String>,
    val departmentInsights: List<String>,
    val governanceNotice: String,
    val isSamplePreview: Boolean
)

/**
 * Single AI abstraction interface for Student Assistant chat and Admin Complaint Analysis.
 * Can be backed by Firebase AI Logic (`Firebase.ai`) once Firebase setup is enabled.
 */
interface AiRepository {
    val isFirebaseAiEnabled: Boolean

    suspend fun askStudentAssistant(
        userMessage: String,
        faqs: List<FaqEntity>
    ): String

    suspend fun analyzeComplaint(
        complaint: ComplaintEntity
    ): ComplaintAiAnalysis

    suspend fun generateInstitutionalInsights(
        complaints: List<ComplaintEntity>
    ): InstitutionalAiInsights
}

/**
 * Placeholder implementation used when Firebase setup was declined.
 * Returns clearly labeled sample preview responses grounded in the institutional FAQ knowledge base
 * without inventing college policies, claiming complaint resolution, or independently accusing faculty.
 */
class PlaceholderAiRepository : AiRepository {
    override val isFirebaseAiEnabled: Boolean = false

    override suspend fun askStudentAssistant(
        userMessage: String,
        faqs: List<FaqEntity>
    ): String {
        delay(350)
        val q = userMessage.lowercase(Locale.US)

        // Match against live FAQ knowledge base first
        val matchedFaq = faqs.maxByOrNull { faq ->
            val words = q.split(Regex("\\W+")).filter { it.length > 3 }
            val haystack = "${faq.question} ${faq.answer} ${faq.category}".lowercase(Locale.US)
            words.count { it in haystack }
        }
        val matchScore = matchedFaq?.let { faq ->
            val words = q.split(Regex("\\W+")).filter { it.length > 3 }
            val haystack = "${faq.question} ${faq.answer} ${faq.category}".lowercase(Locale.US)
            words.count { it in haystack }
        } ?: 0

        val body = when {
            "submit" in q || "report" in q || "how to" in q ->
                "To submit an anonymous report, open the Report tab, choose your department, semester, section, subject, and complaint category, then write a clear title and description. You do not need to enter your name, USN, email, or phone number. After confirming, copy and safely store your generated tracking code."

            "track" in q || "status" in q || "code" in q || "resolved" in q ->
                "Open the Track tab and enter the secret tracking code shown when you submitted your complaint (format: TRK-XXXX-XXXX-XXXX). You will see your submission date, reference number, current status timeline, and any official resolution notes. Note: I cannot verify or claim that a specific complaint has been resolved."

            "categor" in q || "which" in q || "type" in q ->
                "CampusVoice supports 8 academic complaint categories: ${AcademicCatalog.categories.joinToString(", ") { it.name }}. Pick the category closest to your core issue — administrators can also review categorization during triage."

            "anonym" in q || "privacy" in q || "identity" in q || "safe" in q ->
                "No student login, name, USN, email, or phone number is requested. Tracking codes are stored only as SHA-256 hashes. Please remember not to include your own name, roll number, or identifying personal details inside your description or uploaded screenshots."

            matchedFaq != null && matchScore >= 2 ->
                "Based on our institutional FAQ (${matchedFaq.category}):\n${matchedFaq.answer}"

            else ->
                "I can help explain how to submit an anonymous complaint, choose the right complaint category, protect your privacy, or track your report using your tracking code. For official policy questions outside this portal's FAQs, please consult your institution's Student Handbook or Academic Grievance Office."
        }

        return "[Sample Preview — Enable Firebase AI Logic for live Gemini responses]\n\n$body"
    }

    override suspend fun analyzeComplaint(complaint: ComplaintEntity): ComplaintAiAnalysis {
        delay(350)
        val combined = "${complaint.title} ${complaint.description}".lowercase(Locale.US)

        val suggestedCategory = when {
            listOf("lab", "equipment", "computer", "software", "machine").any { it in combined } ->
                "Laboratory-related issues"
            listOf("exam", "marks", "grade", "assignment", "paper", "evaluation").any { it in combined } ->
                "Assignment and examination concerns"
            listOf("projector", "fan", "room", "seat", "ac", "noise", "ventilation").any { it in combined } ->
                "Classroom environment"
            listOf("pace", "explain", "slides", "syllabus", "teaching", "lecture").any { it in combined } ->
                "Teaching methodology"
            listOf("understand", "difficult", "doubt", "remedial", "tutorial").any { it in combined } ->
                "Subject understanding difficulties"
            listOf("rude", "behav", "fair", "bias", "respect").any { it in combined } ->
                "Faculty behaviour"
            listOf("mentor", "library", "counsel", "guidance", "support").any { it in combined } ->
                "Academic support"
            else -> complaint.category
        }

        val urgentKeywords = listOf("safety", "hazard", "emergency", "harass", "threat", "shock", "fire", "urgent")
        val isUrgent = urgentKeywords.any { it in combined } || complaint.priority == "URGENT"

        val trimmedDesc = complaint.description.replace("\n", " ").trim()
        val summarySentence = if (trimmedDesc.length > 160) {
            trimmedDesc.take(157).trimEnd() + "..."
        } else {
            trimmedDesc
        }

        return ComplaintAiAnalysis(
            suggestedCategory = suggestedCategory,
            shortSummary = "[Sample Preview] Reported in ${complaint.department} (${complaint.semester}, ${complaint.subject}): \"$summarySentence\"",
            urgencyAssessment = if (isUrgent) {
                "Flagged for prompt human review due to urgency-related keywords or priority metadata."
            } else {
                "Standard academic review queue recommended based on text signals."
            },
            isPotentiallyUrgent = isUrgent,
            reviewReminder = "Advisory only: Human administrators must verify all context before any academic action. AI does not assess misconduct or make disciplinary decisions.",
            isSamplePreview = true
        )
    }

    override suspend fun generateInstitutionalInsights(complaints: List<ComplaintEntity>): InstitutionalAiInsights {
        delay(350)
        if (complaints.isEmpty()) {
            return InstitutionalAiInsights(
                recurringThemes = listOf("No submitted complaints yet. Themes will appear once reports are logged."),
                departmentInsights = listOf("Department-level insights will generate as reports accumulate."),
                governanceNotice = "Advisory preview only. Connect Firebase AI Logic for live Gemini synthesis.",
                isSamplePreview = true
            )
        }

        val topCategories = complaints.groupingBy { it.category }.eachCount()
            .entries.sortedByDescending { it.value }.take(3)
        val recurringThemes = topCategories.map { (cat, count) ->
            "$cat accounts for $count of ${complaints.size} total report(s)."
        }

        val topDepts = complaints.groupingBy { it.department }.eachCount()
            .entries.sortedByDescending { it.value }.take(3)
        val deptInsights = topDepts.map { (dept, count) ->
            val openCount = complaints.count {
                it.department == dept && it.status != "RESOLVED" && it.status != "CLOSED"
            }
            "$dept: $count total report(s), $openCount currently open for review."
        }

        return InstitutionalAiInsights(
            recurringThemes = recurringThemes,
            departmentInsights = deptInsights,
            governanceNotice = "Sample statistical preview (Firebase AI Logic not enabled). All insights require human administrative review and never accuse individuals.",
            isSamplePreview = true
        )
    }
}
