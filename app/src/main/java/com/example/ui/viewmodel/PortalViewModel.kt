package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.ChatMessage
import com.example.data.ai.ComplaintAiAnalysis
import com.example.data.ai.InstitutionalAiInsights
import com.example.data.local.AuditLogEntity
import com.example.data.local.ComplaintEntity
import com.example.data.local.FaqEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.PortalPreferences
import com.example.data.model.AcademicCatalog
import com.example.data.model.AdminAccount
import com.example.data.model.AdminComplaintDetails
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.ComplaintDraft
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.data.model.ComplaintSubmissionResult
import com.example.data.model.ThemeMode
import com.example.data.model.TrackedComplaintDetails
import com.example.data.repository.PortalRepository
import com.example.data.security.SecurityUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface SubmissionUiState {
    data object Editing : SubmissionUiState
    data object Submitting : SubmissionUiState
    data class Submitted(val result: ComplaintSubmissionResult) : SubmissionUiState
    data class Error(val message: String) : SubmissionUiState
}

data class AdminFilterState(
    val searchQuery: String = "",
    val department: String = "All",
    val semester: String = "All",
    val section: String = "All",
    val subject: String = "All",
    val category: String = "All",
    val status: String = "All"
)

data class ChatbotUiState(
    val isOpen: Boolean = false,
    val isThinking: Boolean = false,
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "welcome",
            isUser = false,
            text = "Hello! I'm the CampusVoice Student Assistant. Ask me how to submit an anonymous complaint, pick a category, protect your privacy, or track your report."
        )
    )
)

class PortalViewModel(
    private val repository: PortalRepository,
    private val preferences: PortalPreferences,
    private val aiRepository: AiRepository
) : ViewModel() {

    val isFirebaseAiEnabled: Boolean = aiRepository.isFirebaseAiEnabled

    // Theme & Preferences
    val themeMode: StateFlow<ThemeMode> = preferences.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    val savedTrackingCodes: StateFlow<List<String>> = preferences.savedTrackingCodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Core Database Flows
    val faqs: StateFlow<List<FaqEntity>> = repository.faqs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminNotifications: StateFlow<List<NotificationEntity>> = repository.adminNotifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = repository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Student Complaint Form State
    private val _draft = MutableStateFlow(ComplaintDraft())
    val draft: StateFlow<ComplaintDraft> = _draft.asStateFlow()

    private val _submissionState = MutableStateFlow<SubmissionUiState>(SubmissionUiState.Editing)
    val submissionState: StateFlow<SubmissionUiState> = _submissionState.asStateFlow()

    // Student Tracking State
    private val _trackingQuery = MutableStateFlow("")
    val trackingQuery: StateFlow<String> = _trackingQuery.asStateFlow()

    private val _activeTrackingCode = MutableStateFlow<String?>(null)
    val activeTrackingCode: StateFlow<String?> = _activeTrackingCode.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val trackedComplaint: StateFlow<TrackedComplaintDetails?> = _activeTrackingCode
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(null) else repository.observeTrackedComplaint(code)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val studentNotifications: StateFlow<List<NotificationEntity>> = _activeTrackingCode
        .flatMapLatest { code ->
            if (code.isNullOrBlank()) flowOf(emptyList()) else repository.observeStudentNotifications(code)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Administrator Session & Role-Based Filtering
    private val _currentAdmin = MutableStateFlow<AdminAccount?>(null)
    val currentAdmin: StateFlow<AdminAccount?> = _currentAdmin.asStateFlow()

    private val _adminLoginError = MutableStateFlow<String?>(null)
    val adminLoginError: StateFlow<String?> = _adminLoginError.asStateFlow()

    private val _adminFilter = MutableStateFlow(AdminFilterState())
    val adminFilter: StateFlow<AdminFilterState> = _adminFilter.asStateFlow()

    val roleScopedComplaints: StateFlow<List<ComplaintEntity>> = combine(
        repository.allComplaints,
        _currentAdmin
    ) { all, admin ->
        when {
            admin == null -> emptyList()
            admin.role.canViewAllDepartments || admin.departmentScope == null -> all
            else -> all.filter { it.department == admin.departmentScope }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredAdminComplaints: StateFlow<List<ComplaintEntity>> = combine(
        roleScopedComplaints,
        _adminFilter
    ) { complaints, f ->
        val q = f.searchQuery.trim().lowercase()
        complaints.filter { c ->
            val matchesSearch = q.isEmpty() ||
                c.referenceCode.lowercase().contains(q) ||
                c.title.lowercase().contains(q) ||
                c.subject.lowercase().contains(q)
            val matchesDept = f.department == "All" || c.department == f.department
            val matchesSem = f.semester == "All" || c.semester == f.semester
            val matchesSec = f.section == "All" || c.section == f.section
            val matchesSubj = f.subject == "All" || c.subject == f.subject
            val matchesCat = f.category == "All" || c.category == f.category
            val matchesStatus = f.status == "All" || c.status == f.status
            matchesSearch && matchesDept && matchesSem && matchesSec && matchesSubj && matchesCat && matchesStatus
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val analytics: StateFlow<AnalyticsSnapshot> = roleScopedComplaints
        .map { repository.computeAnalytics(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsSnapshot())

    // Selected Admin Complaint Detail
    private val _selectedAdminComplaintId = MutableStateFlow<Long?>(null)
    val selectedAdminComplaintId: StateFlow<Long?> = _selectedAdminComplaintId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedAdminComplaintDetails: StateFlow<AdminComplaintDetails?> = _selectedAdminComplaintId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else repository.observeAdminComplaintDetails(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // AI States
    private val _chatbotState = MutableStateFlow(ChatbotUiState())
    val chatbotState: StateFlow<ChatbotUiState> = _chatbotState.asStateFlow()

    private val _complaintAiAnalysis = MutableStateFlow<ComplaintAiAnalysis?>(null)
    val complaintAiAnalysis: StateFlow<ComplaintAiAnalysis?> = _complaintAiAnalysis.asStateFlow()

    private val _isAnalyzingComplaint = MutableStateFlow(false)
    val isAnalyzingComplaint: StateFlow<Boolean> = _isAnalyzingComplaint.asStateFlow()

    private val _institutionalInsights = MutableStateFlow<InstitutionalAiInsights?>(null)
    val institutionalInsights: StateFlow<InstitutionalAiInsights?> = _institutionalInsights.asStateFlow()

    private val _isGeneratingInsights = MutableStateFlow(false)
    val isGeneratingInsights: StateFlow<Boolean> = _isGeneratingInsights.asStateFlow()

    // One-shot transient feedback banner
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultFaqsSeeded()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun toggleThemeMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            preferences.setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
        }
    }

    // --- Student Form Actions ---
    fun updateDraft(transform: (ComplaintDraft) -> ComplaintDraft) {
        _draft.update(transform)
        if (_submissionState.value is SubmissionUiState.Error) {
            _submissionState.value = SubmissionUiState.Editing
        }
    }

    fun preselectCategory(categoryName: String) {
        _draft.update { it.copy(category = categoryName) }
        _submissionState.value = SubmissionUiState.Editing
    }

    fun resetSubmissionForm() {
        _draft.value = ComplaintDraft()
        _submissionState.value = SubmissionUiState.Editing
    }

    fun submitComplaint(bookmarkCodeLocally: Boolean) {
        viewModelScope.launch {
            _submissionState.value = SubmissionUiState.Submitting
            val result = repository.submitAnonymousComplaint(_draft.value)
            result.fold(
                onSuccess = { receipt ->
                    if (bookmarkCodeLocally) {
                        preferences.bookmarkTrackingCode(receipt.trackingCode)
                    }
                    _submissionState.value = SubmissionUiState.Submitted(receipt)
                    _draft.value = ComplaintDraft()
                },
                onFailure = { err ->
                    _submissionState.value = SubmissionUiState.Error(
                        err.message ?: "Unable to submit complaint. Please review your fields."
                    )
                }
            )
        }
    }

    // --- Student Tracking Actions ---
    fun updateTrackingQuery(input: String) {
        _trackingQuery.value = input
    }

    fun lookupTrackingCode(code: String = _trackingQuery.value) {
        val cleaned = SecurityUtils.normalizeTrackingCode(code)
        _trackingQuery.value = cleaned
        _activeTrackingCode.value = cleaned.ifBlank { null }
    }

    fun clearSavedTrackingBookmarks() {
        viewModelScope.launch {
            preferences.clearSavedTrackingCodes()
            _snackbarMessage.value = "Local tracking bookmarks cleared from this device."
        }
    }

    // --- Student AI Chatbot Actions ---
    fun setChatbotOpen(open: Boolean) {
        _chatbotState.update { it.copy(isOpen = open) }
    }

    fun sendChatMessage(rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || _chatbotState.value.isThinking) return
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = trimmed)
        _chatbotState.update { state ->
            state.copy(messages = state.messages + userMsg, isThinking = true)
        }
        viewModelScope.launch {
            val reply = aiRepository.askStudentAssistant(trimmed, faqs.value)
            val botMsg = ChatMessage(id = UUID.randomUUID().toString(), isUser = false, text = reply)
            _chatbotState.update { state ->
                state.copy(messages = state.messages + botMsg, isThinking = false)
            }
        }
    }

    // --- Admin Authentication & Dashboard ---
    fun signInAdmin(accountId: String, passcode: String, onAuthenticated: () -> Unit = {}) {
        val account = AcademicCatalog.adminAccounts.firstOrNull { it.id == accountId }
        if (account == null) {
            _adminLoginError.value = "Please select a valid administrator profile."
            return
        }
        viewModelScope.launch {
            val verified = preferences.verifyAdminPin(passcode)
            if (!verified) {
                _adminLoginError.value = "Invalid administrator access PIN."
                return@launch
            }
            _adminLoginError.value = null
            _currentAdmin.value = account
            onAuthenticated()
            repository.recordAdminAction(
                admin = account,
                action = "ADMIN_SIGN_IN",
                target = account.emailLabel,
                details = "Signed in as ${account.role.displayTitle}"
            )
        }
    }

    fun activateVerifiedAdminSession() {
        if (_currentAdmin.value != null) return
        val superAdmin = AcademicCatalog.adminAccounts.first()
        _adminLoginError.value = null
        _currentAdmin.value = superAdmin
        viewModelScope.launch {
            repository.recordAdminAction(
                admin = superAdmin,
                action = "ADMIN_SIGN_IN",
                target = superAdmin.emailLabel,
                details = "Verified institutional PIN sign-in (${superAdmin.role.displayTitle})"
            )
        }
    }

    fun signOutAdmin() {
        val admin = _currentAdmin.value
        _selectedAdminComplaintId.value = null
        _complaintAiAnalysis.value = null
        _institutionalInsights.value = null
        _currentAdmin.value = null
        if (admin != null) {
            viewModelScope.launch {
                repository.recordAdminAction(
                    admin = admin,
                    action = "ADMIN_SIGN_OUT",
                    target = admin.emailLabel,
                    details = "Signed out of administrator dashboard"
                )
            }
        }
    }

    fun updateAdminFilter(transform: (AdminFilterState) -> AdminFilterState) {
        _adminFilter.update(transform)
    }

    fun resetAdminFilters() {
        _adminFilter.value = AdminFilterState()
    }

    fun selectAdminComplaint(complaintId: Long?) {
        _selectedAdminComplaintId.value = complaintId
        _complaintAiAnalysis.value = null
    }

    fun updateComplaintStatus(
        complaintId: Long,
        status: ComplaintStatus,
        publicNote: String,
        resolutionSummary: String?
    ) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            val res = repository.updateComplaintStatus(complaintId, status, publicNote, resolutionSummary, admin)
            res.fold(
                onSuccess = { _snackbarMessage.value = "Complaint status updated to ${status.label}." },
                onFailure = { _snackbarMessage.value = it.message ?: "Failed to update status." }
            )
        }
    }

    fun updateComplaintTriage(complaintId: Long, priority: ComplaintPriority, assignedTo: String?) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            val res = repository.updatePriorityAndAssignment(complaintId, priority, assignedTo, admin)
            res.fold(
                onSuccess = { _snackbarMessage.value = "Priority and staff assignment saved." },
                onFailure = { _snackbarMessage.value = it.message ?: "Failed to save assignment." }
            )
        }
    }

    fun addInternalNote(complaintId: Long, note: String) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            val res = repository.addPrivateInternalNote(complaintId, note, admin)
            res.fold(
                onSuccess = { _snackbarMessage.value = "Private internal note saved." },
                onFailure = { _snackbarMessage.value = it.message ?: "Could not save internal note." }
            )
        }
    }

    fun analyzeSelectedComplaint(complaint: ComplaintEntity) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            _isAnalyzingComplaint.value = true
            val result = aiRepository.analyzeComplaint(complaint)
            _complaintAiAnalysis.value = result
            _isAnalyzingComplaint.value = false
            repository.recordAdminAction(
                admin = admin,
                action = "AI_ANALYSIS_VIEWED",
                target = complaint.referenceCode,
                details = "Requested AI advisory summary (Firebase AI connected=${aiRepository.isFirebaseAiEnabled})"
            )
        }
    }

    fun generateAnalyticsInsights() {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            _isGeneratingInsights.value = true
            val result = aiRepository.generateInstitutionalInsights(roleScopedComplaints.value)
            _institutionalInsights.value = result
            _isGeneratingInsights.value = false
            repository.recordAdminAction(
                admin = admin,
                action = "AI_INSIGHTS_GENERATED",
                target = "ANALYTICS",
                details = "Generated institutional trend preview over ${roleScopedComplaints.value.size} complaints."
            )
        }
    }

    fun saveFaq(id: Long?, question: String, answer: String, category: String) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            val res = repository.saveFaq(id, question, answer, category, admin)
            res.fold(
                onSuccess = { _snackbarMessage.value = "FAQ saved and published to the Student Portal." },
                onFailure = { _snackbarMessage.value = it.message ?: "Failed to save FAQ." }
            )
        }
    }

    fun deleteFaq(faq: FaqEntity) {
        val admin = _currentAdmin.value ?: return
        viewModelScope.launch {
            val res = repository.deleteFaq(faq, admin)
            res.fold(
                onSuccess = { _snackbarMessage.value = "FAQ entry removed." },
                onFailure = { _snackbarMessage.value = it.message ?: "Failed to delete FAQ." }
            )
        }
    }

    fun markAdminNotificationsRead() {
        viewModelScope.launch {
            repository.markAdminNotificationsRead()
        }
    }

    fun buildCsvExport(): String {
        val list = filteredAdminComplaints.value
        val admin = _currentAdmin.value
        if (admin != null) {
            viewModelScope.launch {
                repository.recordAdminAction(
                    admin = admin,
                    action = "CSV_REPORT_EXPORTED",
                    target = "REPORT",
                    details = "Exported ${list.size} complaint record(s) to CSV."
                )
            }
        }
        return SecurityUtils.buildComplaintsCsv(list)
    }

    companion object {
        fun factory(
            repository: PortalRepository,
            preferences: PortalPreferences,
            aiRepository: AiRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PortalViewModel(repository, preferences, aiRepository) as T
            }
        }
    }
}
