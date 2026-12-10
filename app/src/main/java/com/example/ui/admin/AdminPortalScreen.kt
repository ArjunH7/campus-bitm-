package com.example.ui.admin

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.ai.ComplaintAiAnalysis
import com.example.data.ai.InstitutionalAiInsights
import com.example.data.local.AuditLogEntity
import com.example.data.local.ComplaintEntity
import com.example.data.local.FaqEntity
import com.example.data.local.NotificationEntity
import com.example.data.model.AcademicCatalog
import com.example.data.model.AdminAccount
import com.example.data.model.AdminComplaintDetails
import com.example.data.model.AnalyticsSnapshot
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.ui.components.InfoNoticeCard
import com.example.ui.components.PortalDropdownField
import com.example.ui.components.PriorityBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatShortDate
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.AdminFilterState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
    currentAdmin: AdminAccount?,
    loginError: String?,
    filter: AdminFilterState,
    complaints: List<ComplaintEntity>,
    analytics: AnalyticsSnapshot,
    selectedDetails: AdminComplaintDetails?,
    complaintAnalysis: ComplaintAiAnalysis?,
    isAnalyzingComplaint: Boolean,
    institutionalInsights: InstitutionalAiInsights?,
    isGeneratingInsights: Boolean,
    faqs: List<FaqEntity>,
    adminNotifications: List<NotificationEntity>,
    auditLogs: List<AuditLogEntity>,
    onSignIn: (accountId: String, passcode: String) -> Unit,
    onSignOut: () -> Unit,
    onUpdateFilter: ((AdminFilterState) -> AdminFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onSelectComplaint: (Long?) -> Unit,
    onUpdateStatus: (Long, ComplaintStatus, String, String?) -> Unit,
    onUpdateTriage: (Long, ComplaintPriority, String?) -> Unit,
    onAddInternalNote: (Long, String) -> Unit,
    onAnalyzeComplaint: (ComplaintEntity) -> Unit,
    onGenerateInsights: () -> Unit,
    onSaveFaq: (Long?, String, String, String) -> Unit,
    onDeleteFaq: (FaqEntity) -> Unit,
    onMarkNotificationsRead: () -> Unit,
    onBuildCsvExport: () -> String,
    campusAdminContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (currentAdmin == null) {
        AdminLoginGate(
            error = loginError,
            onSignIn = onSignIn,
            modifier = modifier
        )
        return
    }

    if (selectedDetails != null) {
        AdminComplaintDetailScreen(
            details = selectedDetails,
            aiAnalysis = complaintAnalysis,
            isAnalyzing = isAnalyzingComplaint,
            onBack = { onSelectComplaint(null) },
            onUpdateStatus = { st, note, resolution ->
                onUpdateStatus(selectedDetails.complaint.id, st, note, resolution)
            },
            onUpdateTriage = { prio, assignee ->
                onUpdateTriage(selectedDetails.complaint.id, prio, assignee)
            },
            onAddInternalNote = { note ->
                onAddInternalNote(selectedDetails.complaint.id, note)
            },
            onAnalyze = { onAnalyzeComplaint(selectedDetails.complaint) },
            modifier = modifier
        )
        return
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    val unreadNotifCount = adminNotifications.count { !it.isRead }

    val triggerCsvShare: () -> Unit = {
        val csv = onBuildCsvExport()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "CampusVoice Academic Complaint Report")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "Export Complaints CSV"))
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Admin Identity Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentAdmin.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${currentAdmin.role.displayTitle}${currentAdmin.departmentScope?.let { " • $it" } ?: " • All Departments"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("admin_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = "Sign out administrator",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Complaints") },
                icon = { Icon(Icons.Outlined.Dashboard, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("admin_tab_complaints")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Analytics") },
                icon = { Icon(Icons.Outlined.Analytics, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("admin_tab_analytics")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = {
                    val label = if (unreadNotifCount > 0) "Manage ($unreadNotifCount)" else "Manage"
                    Text(label)
                },
                icon = { Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("admin_tab_manage")
            )
            if (campusAdminContent != null) {
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Campus") },
                    icon = { Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("admin_tab_campus_controls")
                )
            }
        }

        when (selectedTab) {
            0 -> AdminComplaintsOverviewTab(
                admin = currentAdmin,
                filter = filter,
                complaints = complaints,
                analytics = analytics,
                onUpdateFilter = onUpdateFilter,
                onResetFilters = onResetFilters,
                onSelectComplaint = { onSelectComplaint(it.id) },
                onExportCsv = triggerCsvShare
            )

            1 -> AdminAnalyticsTab(
                analytics = analytics,
                insights = institutionalInsights,
                isGeneratingInsights = isGeneratingInsights,
                onGenerateInsights = onGenerateInsights,
                onExportCsv = triggerCsvShare
            )

            2 -> AdminManagementTab(
                admin = currentAdmin,
                faqs = faqs,
                notifications = adminNotifications,
                auditLogs = auditLogs,
                onSaveFaq = onSaveFaq,
                onDeleteFaq = onDeleteFaq,
                onMarkNotificationsRead = onMarkNotificationsRead
            )

            else -> campusAdminContent?.invoke()
        }
    }
}

@Composable
private fun AdminLoginGate(
    error: String?,
    onSignIn: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedAccountId by remember { mutableStateOf(AcademicCatalog.adminAccounts.first().id) }
    var passcode by remember { mutableStateOf("") }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(28.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Administrator Portal",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = "Restricted to authorized institutional reviewers",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = "Select Institutional Role Profile",
                            style = MaterialTheme.typography.titleSmall
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AcademicCatalog.adminAccounts.forEach { acc ->
                                val selected = acc.id == selectedAccountId
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedAccountId = acc.id }
                                        .testTag("admin_profile_${acc.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(acc.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${acc.role.displayTitle} • ${acc.departmentScope ?: "All Departments"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = passcode,
                            onValueChange = { passcode = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("Administrator Access PIN") },
                            placeholder = { Text("Enter 4–6 digit institutional PIN") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            isError = !error.isNullOrBlank(),
                            supportingText = error?.let { msg -> { Text(msg) } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_pin_input")
                        )

                        Button(
                            onClick = { onSignIn(selectedAccountId, passcode) },
                            enabled = passcode.length >= 4,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_sign_in_button")
                        ) {
                            Text("Verify PIN & Sign In", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                InfoNoticeCard(
                    title = "Protected Institutional Access",
                    body = "Administrator and Event Organizer portals require verified institutional PIN credentials stored as SHA-256 hashes on-device. All administrative actions are recorded in the portal audit log."
                )
            }
        }
    }
}

@Composable
private fun AdminComplaintsOverviewTab(
    admin: AdminAccount,
    filter: AdminFilterState,
    complaints: List<ComplaintEntity>,
    analytics: AnalyticsSnapshot,
    onUpdateFilter: ((AdminFilterState) -> AdminFilterState) -> Unit,
    onResetFilters: () -> Unit,
    onSelectComplaint: (ComplaintEntity) -> Unit,
    onExportCsv: () -> Unit
) {
    var showFilters by remember { mutableStateOf(false) }

    val availableDepartments = remember(admin) {
        if (admin.role.canViewAllDepartments) listOf("All") + AcademicCatalog.departments
        else listOf(admin.departmentScope ?: "All")
    }
    val availableSubjects = remember(filter.department) {
        val list = if (filter.department == "All") {
            AcademicCatalog.subjectsByDepartment.values.flatten().distinct().sorted()
        } else {
            AcademicCatalog.subjectsByDepartment[filter.department].orEmpty()
        }
        listOf("All") + list
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // KPI Cards Grid
            item {
                val avgResText = analytics.averageResolutionHours?.let { hrs ->
                    if (hrs < 24.0) String.format(Locale.US, "%.1f hrs", hrs)
                    else String.format(Locale.US, "%.1f days", hrs / 24.0)
                } ?: "—"

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMiniCard("Total", analytics.totalComplaints.toString(), Modifier.weight(1f))
                        KpiMiniCard("New", analytics.newComplaints.toString(), Modifier.weight(1f))
                        KpiMiniCard("Pending", analytics.pendingComplaints.toString(), Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiMiniCard("Under Review", analytics.underReviewComplaints.toString(), Modifier.weight(1f))
                        KpiMiniCard("Resolved", analytics.resolvedComplaints.toString(), Modifier.weight(1f))
                        KpiMiniCard("Avg Resolution", avgResText, Modifier.weight(1f))
                    }
                }
            }

            // Overdue SLA Warning
            if (analytics.overdueComplaints > 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "${analytics.overdueComplaints} open complaint(s) have exceeded the 72-hour review SLA and require attention.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Search + Filter Toggle + CSV Export
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = filter.searchQuery,
                        onValueChange = { q -> onUpdateFilter { it.copy(searchQuery = q) } },
                        placeholder = { Text("Search by reference (CV-...), title, or subject") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_search_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = showFilters,
                            onClick = { showFilters = !showFilters },
                            label = { Text(if (showFilters) "Hide Filters" else "Filters") },
                            leadingIcon = { Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("admin_toggle_filters_chip")
                        )

                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("admin_export_csv_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV (${complaints.size})", style = MaterialTheme.typography.labelMedium)
                        }

                        Spacer(Modifier.weight(1f))
                        if (filter != AdminFilterState()) {
                            TextButton(onClick = onResetFilters) {
                                Text("Reset")
                            }
                        }
                    }

                    AnimatedVisibility(visible = showFilters) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PortalDropdownField(
                                    label = "Department",
                                    selectedValue = filter.department,
                                    options = availableDepartments,
                                    onSelected = { d -> onUpdateFilter { it.copy(department = d, subject = "All") } },
                                    testTag = "filter_department"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PortalDropdownField(
                                        label = "Semester",
                                        selectedValue = filter.semester,
                                        options = listOf("All") + AcademicCatalog.semesters,
                                        onSelected = { s -> onUpdateFilter { it.copy(semester = s) } },
                                        testTag = "filter_semester",
                                        modifier = Modifier.weight(1f)
                                    )
                                    PortalDropdownField(
                                        label = "Section",
                                        selectedValue = filter.section,
                                        options = listOf("All") + AcademicCatalog.sections,
                                        onSelected = { sec -> onUpdateFilter { it.copy(section = sec) } },
                                        testTag = "filter_section",
                                        modifier = Modifier.weight(0.85f)
                                    )
                                }
                                PortalDropdownField(
                                    label = "Subject",
                                    selectedValue = filter.subject,
                                    options = availableSubjects,
                                    onSelected = { sub -> onUpdateFilter { it.copy(subject = sub) } },
                                    testTag = "filter_subject"
                                )
                                PortalDropdownField(
                                    label = "Category",
                                    selectedValue = filter.category,
                                    options = listOf("All") + AcademicCatalog.categories.map { it.name },
                                    onSelected = { c -> onUpdateFilter { it.copy(category = c) } },
                                    testTag = "filter_category"
                                )
                                PortalDropdownField(
                                    label = "Status",
                                    selectedValue = filter.status,
                                    options = listOf("All") + ComplaintStatus.entries.map { it.name },
                                    onSelected = { st -> onUpdateFilter { it.copy(status = st) } },
                                    testTag = "filter_status"
                                )
                            }
                        }
                    }
                }
            }

            if (complaints.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Inbox,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "No Complaints in Queue",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Submitted anonymous student reports matching your department scope and filters will appear here automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(complaints, key = { it.id }) { complaint ->
                    AdminComplaintCard(
                        complaint = complaint,
                        onClick = { onSelectComplaint(complaint) }
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun AdminComplaintCard(
    complaint: ComplaintEntity,
    onClick: () -> Unit
) {
    val status = ComplaintStatus.fromName(complaint.status)
    val priority = ComplaintPriority.fromName(complaint.priority)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("admin_complaint_card_${complaint.referenceCode}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = complaint.referenceCode,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary
                )
                StatusBadge(status = status)
            }
            Text(
                text = complaint.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${complaint.department} • ${complaint.semester} (${complaint.section}) • ${complaint.subject}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PriorityBadge(priority = priority)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = complaint.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = formatShortDate(complaint.createdAtMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
