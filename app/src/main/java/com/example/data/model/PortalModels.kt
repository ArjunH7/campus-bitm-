package com.example.data.model

import com.example.data.local.ComplaintEntity
import com.example.data.local.ComplaintInternalNoteEntity
import com.example.data.local.ComplaintStatusUpdateEntity

enum class ComplaintStatus(val label: String, val stepIndex: Int) {
    SUBMITTED("Submitted", 0),
    UNDER_REVIEW("Under Review", 1),
    ASSIGNED("Assigned", 2),
    ACTION_TAKEN("Action Taken", 3),
    RESOLVED("Resolved", 4),
    CLOSED("Closed", 5);

    companion object {
        fun fromName(name: String): ComplaintStatus =
            entries.firstOrNull { it.name == name } ?: SUBMITTED
    }
}

enum class ComplaintPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    URGENT("Urgent");

    companion object {
        fun fromName(name: String): ComplaintPriority =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

enum class AdminRole(val displayTitle: String, val canManageFaqs: Boolean, val canViewAllDepartments: Boolean) {
    SUPER_ADMIN("Chief Academic Officer (Super Admin)", true, true),
    DEPARTMENT_REVIEWER("Department Grievance Reviewer", false, false)
}

data class AdminAccount(
    val id: String,
    val displayName: String,
    val emailLabel: String,
    val role: AdminRole,
    val departmentScope: String? // null means all departments
)

data class ComplaintDraft(
    val department: String = "",
    val semester: String = "",
    val section: String = "",
    val subject: String = "",
    val teacherName: String = "",
    val category: String = "",
    val title: String = "",
    val description: String = "",
    val attachmentUri: String? = null,
    val attachmentName: String? = null,
    val attachmentSizeBytes: Long? = null
)

data class ComplaintSubmissionResult(
    val referenceCode: String,
    val trackingCode: String,
    val submittedAtMillis: Long
)

/**
 * Public-safe student tracking projection.
 * Strictly excludes private internal admin notes and never leaks other complaints.
 */
data class TrackedComplaintDetails(
    val complaint: ComplaintEntity,
    val statusHistory: List<ComplaintStatusUpdateEntity>
)

data class AdminComplaintDetails(
    val complaint: ComplaintEntity,
    val statusHistory: List<ComplaintStatusUpdateEntity>,
    val internalNotes: List<ComplaintInternalNoteEntity>
)

data class CategoryInfo(
    val name: String,
    val shortSummary: String
)

data class StatCount(
    val label: String,
    val count: Int
)

data class AnalyticsSnapshot(
    val totalComplaints: Int = 0,
    val newComplaints: Int = 0,
    val pendingComplaints: Int = 0,
    val underReviewComplaints: Int = 0,
    val resolvedComplaints: Int = 0,
    val overdueComplaints: Int = 0,
    val averageResolutionHours: Double? = null,
    val byDepartment: List<StatCount> = emptyList(),
    val byCategory: List<StatCount> = emptyList(),
    val bySubject: List<StatCount> = emptyList(),
    val monthlyTrends: List<StatCount> = emptyList()
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

object AcademicCatalog {
    val departments = listOf(
        "Computer Science & Engineering",
        "Information Science & Engineering",
        "Electronics & Communication",
        "Mechanical Engineering",
        "Civil Engineering",
        "Electrical & Electronics",
        "Business Administration (MBA)",
        "Applied Sciences & Humanities"
    )

    val semesters = listOf(
        "1st Semester",
        "2nd Semester",
        "3rd Semester",
        "4th Semester",
        "5th Semester",
        "6th Semester",
        "7th Semester",
        "8th Semester"
    )

    val sections = listOf("Section A", "Section B", "Section C", "Section D")

    val subjectsByDepartment: Map<String, List<String>> = mapOf(
        "Computer Science & Engineering" to listOf(
            "Data Structures & Algorithms",
            "Operating Systems",
            "Database Management Systems",
            "Computer Networks",
            "Software Engineering",
            "Machine Learning",
            "Compiler Design"
        ),
        "Information Science & Engineering" to listOf(
            "Web Technologies",
            "Cloud Computing",
            "Information Security",
            "Object-Oriented Programming",
            "Big Data Analytics",
            "Mobile Application Development"
        ),
        "Electronics & Communication" to listOf(
            "Digital Signal Processing",
            "VLSI Design",
            "Embedded Systems",
            "Analog Electronics",
            "Communication Systems",
            "Microcontrollers Lab"
        ),
        "Mechanical Engineering" to listOf(
            "Thermodynamics",
            "Fluid Mechanics",
            "Machine Design",
            "Manufacturing Processes",
            "CAD / CAM Laboratory",
            "Heat Transfer"
        ),
        "Civil Engineering" to listOf(
            "Structural Analysis",
            "Geotechnical Engineering",
            "Concrete Technology",
            "Surveying & Geomatics",
            "Environmental Engineering"
        ),
        "Electrical & Electronics" to listOf(
            "Power Systems",
            "Control Systems",
            "Electrical Machines",
            "Power Electronics",
            "Circuit Theory"
        ),
        "Business Administration (MBA)" to listOf(
            "Financial Management",
            "Organizational Behavior",
            "Operations Research",
            "Business Analytics",
            "Strategic Management"
        ),
        "Applied Sciences & Humanities" to listOf(
            "Engineering Mathematics",
            "Engineering Physics",
            "Engineering Chemistry",
            "Technical Communication",
            "Professional Ethics"
        )
    )

    val categories = listOf(
        CategoryInfo(
            name = "Teaching methodology",
            shortSummary = "Lecture pacing, syllabus coverage, clarity of explanations, and teaching materials."
        ),
        CategoryInfo(
            name = "Subject understanding difficulties",
            shortSummary = "Need for remedial tutorials, worked examples, or extra doubt-clearing sessions."
        ),
        CategoryInfo(
            name = "Faculty behaviour",
            shortSummary = "Professional conduct, respectful communication, fairness, or classroom bias concerns."
        ),
        CategoryInfo(
            name = "Academic support",
            shortSummary = "Mentoring availability, library access, project advising, or academic counseling."
        ),
        CategoryInfo(
            name = "Laboratory-related issues",
            shortSummary = "Equipment malfunction, software licensing, lab safety, or practical scheduling."
        ),
        CategoryInfo(
            name = "Classroom environment",
            shortSummary = "Projectors, seating, ventilation, acoustics, accessibility, or timetable clashes."
        ),
        CategoryInfo(
            name = "Assignment and examination concerns",
            shortSummary = "Grading transparency, evaluation timelines, question paper alignment, or deadlines."
        ),
        CategoryInfo(
            name = "Other academic problems",
            shortSummary = "Any institutional or academic concern not listed in the standard categories."
        )
    )

    val authorizedStaff = listOf(
        "Dr. Meera Subramanian (Dean of Academics)",
        "Prof. Rajesh Kulkarni (CSE Grievance Cell)",
        "Dr. Ananya Nair (ECE Academic Coordinator)",
        "Prof. Vikram Deshmukh (Lab & Infrastructure Officer)",
        "Dr. Kavitha Rao (Examination & Assessment Board)",
        "Institutional Student Welfare Committee"
    )

    val adminAccounts = listOf(
        AdminAccount(
            id = "admin-super-1",
            displayName = "Dr. Meera Subramanian",
            emailLabel = "dean.academics@university.edu",
            role = AdminRole.SUPER_ADMIN,
            departmentScope = null
        ),
        AdminAccount(
            id = "admin-cse-1",
            displayName = "Prof. Rajesh Kulkarni",
            emailLabel = "reviewer.cse@university.edu",
            role = AdminRole.DEPARTMENT_REVIEWER,
            departmentScope = "Computer Science & Engineering"
        ),
        AdminAccount(
            id = "admin-ece-1",
            displayName = "Dr. Ananya Nair",
            emailLabel = "reviewer.ece@university.edu",
            role = AdminRole.DEPARTMENT_REVIEWER,
            departmentScope = "Electronics & Communication"
        )
    )

    val defaultFaqs: List<Triple<String, String, String>> = listOf(
        Triple(
            "Is my identity truly kept anonymous?",
            "Yes. CampusVoice never asks for your name, USN, roll number, email address, phone number, or login credentials. Your tracking code is stored strictly as a one-way SHA-256 cryptographic hash. However, anonymity cannot be guaranteed if you include personally identifying details inside your written description or attached images.",
            "Privacy & Anonymity"
        ),
        Triple(
            "How do I check the status of my complaint later?",
            "Immediately after submitting a complaint, you receive a unique secret tracking code (for example, TRK-XXXX-XXXX-XXXX). Copy and save this code safely. Enter it anytime in the Track tab to view your complaint status timeline and official resolution notes.",
            "Tracking"
        ),
        Triple(
            "What happens if I lose my tracking code?",
            "Because no student identity, email, or phone number is collected, administrators cannot recover a lost tracking code. Your complaint will still be reviewed and addressed by the academic grievance cell, so please store your code securely right after submission.",
            "Tracking"
        ),
        Triple(
            "Who can read my complaint and internal notes?",
            "Only authorized university grievance administrators and designated department reviewers can access submitted complaints. Private administrative notes are never visible publicly, and no student can view another student's complaint.",
            "Security"
        ),
        Triple(
            "Should I name a teacher in my complaint?",
            "Providing a teacher's name is completely optional. Focus on objective, constructive descriptions of academic issues, dates, or specific course modules so the grievance committee can take meaningful corrective action fairly.",
            "Submission"
        ),
        Triple(
            "What file types are accepted as supporting evidence?",
            "You may optionally attach an image (PNG, JPG, WebP) up to 5 MB using the system Photo Picker without granting broad storage permissions. Please crop or redact personal IDs or names from screenshots before attaching.",
            "Submission"
        ),
        Triple(
            "How long does resolution usually take?",
            "New submissions are typically acknowledged within 2 academic working days. Routine classroom or laboratory matters are prioritized for resolution within 5–7 working days; complex academic reviews may take longer and show progress updates on the Track screen.",
            "Process"
        )
    )
}
