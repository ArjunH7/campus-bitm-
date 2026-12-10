package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AuditLogEntity
import com.example.data.local.FaqEntity
import com.example.data.local.NotificationEntity
import com.example.data.model.AdminAccount
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatDateTime
import com.example.ui.theme.MonoFontFamily

@Composable
fun AdminManagementTab(
    admin: AdminAccount,
    faqs: List<FaqEntity>,
    notifications: List<NotificationEntity>,
    auditLogs: List<AuditLogEntity>,
    onSaveFaq: (Long?, String, String, String) -> Unit,
    onDeleteFaq: (FaqEntity) -> Unit,
    onMarkNotificationsRead: () -> Unit
) {
    var editingFaq by remember { mutableStateOf<FaqEntity?>(null) }
    var showCreateFaqDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Admin Notifications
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "Administrator Notifications",
                                icon = Icons.Outlined.Notifications,
                                modifier = Modifier.weight(1f)
                            )
                            if (notifications.any { !it.isRead }) {
                                TextButton(
                                    onClick = onMarkNotificationsRead,
                                    modifier = Modifier.testTag("admin_mark_notifs_read_button")
                                ) {
                                    Text("Mark Read")
                                }
                            }
                        }

                        if (notifications.isEmpty()) {
                            Text(
                                text = "No notifications yet. New anonymous submissions trigger alerts here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            notifications.take(8).forEach { n ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (n.isRead) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                formatDateTime(n.timestampMillis),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(n.message, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. FAQ Management (Role-Gated to Super Admin)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "FAQ Knowledge Base",
                                subtitle = if (admin.role.canManageFaqs) {
                                    "Changes publish immediately to the Student Portal and AI Assistant."
                                } else {
                                    "Read-only for Department Reviewers (Super Admin permission required)."
                                },
                                icon = Icons.Outlined.HelpOutline,
                                modifier = Modifier.weight(1f)
                            )
                            if (admin.role.canManageFaqs) {
                                Button(
                                    onClick = { showCreateFaqDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("admin_add_faq_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add FAQ")
                                }
                            }
                        }

                        faqs.forEach { faq ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            faq.category.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(faq.question, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            faq.answer,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 3
                                        )
                                    }
                                    if (admin.role.canManageFaqs) {
                                        IconButton(onClick = { editingFaq = faq }) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit FAQ", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteFaq(faq) }) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete FAQ",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Admin Activity Audit Log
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
                            title = "Admin Activity Audit Log",
                            subtitle = "Chronological accountability trail for all administrative actions.",
                            icon = Icons.Outlined.FactCheck
                        )
                        if (auditLogs.isEmpty()) {
                            Text(
                                text = "No audit events recorded yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            auditLogs.take(15).forEach { log ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${log.action} • ${log.targetReference}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = formatDateTime(log.timestampMillis),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${log.adminName}: ${log.details}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.padding(top = 6.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Backend / Firebase Configuration Status
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeader(
                            title = "Cloud Backend & Firebase Status",
                            icon = Icons.Outlined.CloudOff
                        )
                        Text(
                            text = "Firebase setup was declined, so CampusVoice currently runs on local Room SQLite persistence and sample preview AI responses.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Database & Auth: Local Room database + local role PIN gate (enable Firebase to connect Cloud Firestore & Google Sign-In).\n• Gemini AI: Routed through AiRepository placeholder (enable Firebase AI Logic for live Gemini student assistant & complaint analysis).\n• Cloud Storage & Push Notifications (FCM / Cloud Functions): Require configuring Firebase Storage, FCM, and a billing-enabled Firebase project in the Firebase Console.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }

    if (showCreateFaqDialog || editingFaq != null) {
        FaqEditorDialog(
            initial = editingFaq,
            onDismiss = {
                showCreateFaqDialog = false
                editingFaq = null
            },
            onSave = { q, a, c ->
                onSaveFaq(editingFaq?.id, q, a, c)
                showCreateFaqDialog = false
                editingFaq = null
            }
        )
    }
}

@Composable
private fun FaqEditorDialog(
    initial: FaqEntity?,
    onDismiss: () -> Unit,
    onSave: (question: String, answer: String, category: String) -> Unit
) {
    var question by remember(initial) { mutableStateOf(initial?.question.orEmpty()) }
    var answer by remember(initial) { mutableStateOf(initial?.answer.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "General") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Institutional FAQ" else "Edit FAQ") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(50) },
                    label = { Text("Topic Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it.take(220) },
                    label = { Text("Question") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it.take(1200) },
                    label = { Text("Official Answer") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(question, answer, category) },
                enabled = question.trim().length >= 6 && answer.trim().length >= 10
            ) {
                Text("Save FAQ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
