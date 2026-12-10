package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.AssignmentInd
import androidx.compose.material.icons.outlined.Comment
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ai.ComplaintAiAnalysis
import com.example.data.model.AcademicCatalog
import com.example.data.model.AdminComplaintDetails
import com.example.data.model.ComplaintPriority
import com.example.data.model.ComplaintStatus
import com.example.ui.components.FirebaseAiNoticeBanner
import com.example.ui.components.PortalDropdownField
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatDateTime
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PriorityUrgent

@Composable
fun AdminComplaintDetailScreen(
    details: AdminComplaintDetails,
    aiAnalysis: ComplaintAiAnalysis?,
    isAnalyzing: Boolean,
    onBack: () -> Unit,
    onUpdateStatus: (ComplaintStatus, String, String?) -> Unit,
    onUpdateTriage: (ComplaintPriority, String?) -> Unit,
    onAddInternalNote: (String) -> Unit,
    onAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val complaint = details.complaint
    val currentStatus = ComplaintStatus.fromName(complaint.status)
    val currentPriority = ComplaintPriority.fromName(complaint.priority)

    var selectedStatus by remember(complaint.id, complaint.status) { mutableStateOf(currentStatus) }
    var publicUpdateNote by remember(complaint.id) { mutableStateOf("") }
    var resolutionSummary by remember(complaint.id, complaint.resolutionSummary) {
        mutableStateOf(complaint.resolutionSummary.orEmpty())
    }
    var selectedPriority by remember(complaint.id, complaint.priority) { mutableStateOf(currentPriority) }
    var selectedAssignee by remember(complaint.id, complaint.assignedTo) {
        mutableStateOf(complaint.assignedTo ?: "Unassigned")
    }
    var internalNoteDraft by remember(complaint.id) { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("admin_detail_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to queue")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = complaint.referenceCode,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${complaint.department} • ${complaint.semester}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(status = currentStatus, modifier = Modifier.padding(end = 8.dp))
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Full Complaint Body
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PriorityBadge(priority = currentPriority)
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
                            Text(complaint.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = complaint.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            MetaLine("Subject", complaint.subject)
                            MetaLine("Section", complaint.section)
                            MetaLine("Teacher Mentioned", complaint.teacherName ?: "Not specified")
                            MetaLine("Submitted", formatDateTime(complaint.createdAtMillis))

                            if (!complaint.attachmentUri.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Attached Supporting Evidence (${complaint.attachmentName ?: "Image"})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                AsyncImage(
                                    model = Uri.parse(complaint.attachmentUri),
                                    contentDescription = "Complaint attachment evidence",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                }

                // AI Assisted Complaint Analysis Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeader(
                                title = "AI-Assisted Triage Analysis",
                                subtitle = "Advisory categorization, summary, and urgency check for reviewer inspection.",
                                icon = Icons.Filled.AutoAwesome
                            )
                            FirebaseAiNoticeBanner()

                            if (aiAnalysis == null) {
                                OutlinedButton(
                                    onClick = onAnalyze,
                                    enabled = !isAnalyzing,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_run_ai_analysis_button")
                                ) {
                                    if (isAnalyzing) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Analyzing Complaint...")
                                    } else {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Run AI Triage Preview")
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Suggested Category: ${aiAnalysis.suggestedCategory}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = aiAnalysis.shortSummary,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "Urgency Signal: ${aiAnalysis.urgencyAssessment}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (aiAnalysis.isPotentiallyUrgent) PriorityUrgent else MaterialTheme.colorScheme.onSurface
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Text(
                                            text = aiAnalysis.reviewReminder,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Update Public Status & Resolution
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeader(
                                title = "Update Status & Public Resolution",
                                subtitle = "Visible on the student's tracking timeline.",
                                icon = Icons.Outlined.Update
                            )
                            PortalDropdownField(
                                label = "Complaint Status",
                                selectedValue = selectedStatus.label,
                                options = ComplaintStatus.entries.map { it.label },
                                onSelected = { lbl ->
                                    selectedStatus = ComplaintStatus.entries.first { it.label == lbl }
                                },
                                testTag = "admin_status_dropdown"
                            )
                            OutlinedTextField(
                                value = publicUpdateNote,
                                onValueChange = { publicUpdateNote = it.take(600) },
                                label = { Text("Public Timeline Update Note") },
                                placeholder = { Text("Explain the current step to the anonymous student") },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_public_note_input")
                            )
                            OutlinedTextField(
                                value = resolutionSummary,
                                onValueChange = { resolutionSummary = it.take(1000) },
                                label = { Text("Official Resolution Summary (Optional)") },
                                placeholder = { Text("Summarize final corrective action taken") },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_resolution_summary_input")
                            )
                            Button(
                                onClick = {
                                    onUpdateStatus(
                                        selectedStatus,
                                        publicUpdateNote.ifBlank { "Status updated to ${selectedStatus.label}." },
                                        resolutionSummary.ifBlank { null }
                                    )
                                    publicUpdateNote = ""
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_save_status_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Publish Status Update")
                            }
                        }
                    }
                }

                // Triage Priority & Staff Assignment
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SectionHeader(
                                title = "Assign Staff & Priority",
                                icon = Icons.Outlined.AssignmentInd
                            )
                            PortalDropdownField(
                                label = "Priority Level",
                                selectedValue = selectedPriority.label,
                                options = ComplaintPriority.entries.map { it.label },
                                onSelected = { lbl ->
                                    selectedPriority = ComplaintPriority.entries.first { it.label == lbl }
                                },
                                testTag = "admin_priority_dropdown"
                            )
                            PortalDropdownField(
                                label = "Assigned Authorized Staff",
                                selectedValue = selectedAssignee,
                                options = listOf("Unassigned") + AcademicCatalog.authorizedStaff,
                                onSelected = { selectedAssignee = it },
                                testTag = "admin_assignee_dropdown"
                            )
                            OutlinedButton(
                                onClick = {
                                    onUpdateTriage(
                                        selectedPriority,
                                        selectedAssignee.takeUnless { it == "Unassigned" }
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_save_assignment_button")
                            ) {
                                Text("Save Assignment & Priority")
                            }
                        }
                    }
                }

                // Private Internal Notes (CONFIDENTIAL)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Private Internal Notes (Admin Only)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Strictly isolated from the student tracking portal.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = internalNoteDraft,
                                onValueChange = { internalNoteDraft = it.take(1200) },
                                label = { Text("Add confidential reviewer note") },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_internal_note_input")
                            )
                            Button(
                                onClick = {
                                    if (internalNoteDraft.trim().length >= 3) {
                                        onAddInternalNote(internalNoteDraft)
                                        internalNoteDraft = ""
                                    }
                                },
                                enabled = internalNoteDraft.trim().length >= 3,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_add_internal_note_button")
                            ) {
                                Icon(Icons.Outlined.Comment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Save Private Note")
                            }

                            if (details.internalNotes.isEmpty()) {
                                Text(
                                    text = "No internal reviewer notes recorded yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                details.internalNotes.forEach { n ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(n.authorName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    formatDateTime(n.timestampMillis),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(n.note, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Public History Audit
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeader(
                                title = "Published Status Timeline",
                                icon = Icons.Outlined.History
                            )
                            details.statusHistory.forEach { u ->
                                val st = ComplaintStatus.fromName(u.status)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(st.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                            Text(formatDateTime(u.timestampMillis), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(u.publicNote, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
