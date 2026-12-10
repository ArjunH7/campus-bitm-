package com.example.ui.student

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AcademicCatalog
import com.example.data.model.ComplaintDraft
import com.example.data.model.ComplaintSubmissionResult
import com.example.data.security.SecurityUtils
import com.example.ui.components.PortalDropdownField
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatDateTime
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusResolved
import com.example.ui.viewmodel.SubmissionUiState

@Composable
fun ComplaintSubmissionScreen(
    draft: ComplaintDraft,
    submissionState: SubmissionUiState,
    onUpdateDraft: ((ComplaintDraft) -> ComplaintDraft) -> Unit,
    onSubmitConfirmed: (bookmarkCodeLocally: Boolean) -> Unit,
    onResetForm: () -> Unit,
    onTrackGeneratedCode: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    when (submissionState) {
        is SubmissionUiState.Submitted -> {
            SubmissionSuccessReceipt(
                result = submissionState.result,
                onTrackNow = { onTrackGeneratedCode(submissionState.result.trackingCode) },
                onSubmitAnother = onResetForm,
                onCopied = { onShowMessage("Tracking code copied to clipboard.") },
                modifier = modifier
            )
        }

        else -> {
            ComplaintFormContent(
                draft = draft,
                isSubmitting = submissionState is SubmissionUiState.Submitting,
                serverError = (submissionState as? SubmissionUiState.Error)?.message,
                onUpdateDraft = onUpdateDraft,
                onSubmitConfirmed = onSubmitConfirmed,
                onShowMessage = onShowMessage,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ComplaintFormContent(
    draft: ComplaintDraft,
    isSubmitting: Boolean,
    serverError: String?,
    onUpdateDraft: ((ComplaintDraft) -> ComplaintDraft) -> Unit,
    onSubmitConfirmed: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showValidationErrors by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var bookmarkLocally by remember { mutableStateOf(false) }

    val availableSubjects = remember(draft.department) {
        val list = AcademicCatalog.subjectsByDepartment[draft.department].orEmpty()
        if (list.isEmpty()) listOf("General / Other Academic Subject") else list + "Other Subject"
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val (name, size) = queryAttachmentMeta(context, uri)
            val mimeType = context.contentResolver.getType(uri)
            val error = SecurityUtils.validateAttachment(size, mimeType)
            if (error != null) {
                onShowMessage(error)
            } else {
                onUpdateDraft {
                    it.copy(
                        attachmentUri = uri.toString(),
                        attachmentName = name,
                        attachmentSizeBytes = size
                    )
                }
            }
        }
    }

    val departmentInvalid = showValidationErrors && draft.department.isBlank()
    val semesterInvalid = showValidationErrors && draft.semester.isBlank()
    val sectionInvalid = showValidationErrors && draft.section.isBlank()
    val subjectInvalid = showValidationErrors && draft.subject.isBlank()
    val categoryInvalid = showValidationErrors && draft.category.isBlank()
    val titleInvalid = showValidationErrors && draft.title.trim().length < 5
    val descInvalid = showValidationErrors && draft.description.trim().length < 20

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Anonymous Complaint Form",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "No name, USN, email, or phone number is requested or stored.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            if (!serverError.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = serverError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            // Section 1: Academic Context
            item {
                FormCard(title = "1. Academic Information", icon = Icons.Outlined.School) {
                    PortalDropdownField(
                        label = "Department *",
                        selectedValue = draft.department,
                        options = AcademicCatalog.departments,
                        onSelected = { dept ->
                            onUpdateDraft { it.copy(department = dept, subject = "") }
                        },
                        testTag = "form_department_dropdown",
                        isError = departmentInvalid,
                        supportingText = if (departmentInvalid) "Select your academic department" else null
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PortalDropdownField(
                            label = "Semester *",
                            selectedValue = draft.semester,
                            options = AcademicCatalog.semesters,
                            onSelected = { sem -> onUpdateDraft { it.copy(semester = sem) } },
                            testTag = "form_semester_dropdown",
                            isError = semesterInvalid,
                            supportingText = if (semesterInvalid) "Required" else null,
                            modifier = Modifier.weight(1f)
                        )
                        PortalDropdownField(
                            label = "Section *",
                            selectedValue = draft.section,
                            options = AcademicCatalog.sections,
                            onSelected = { sec -> onUpdateDraft { it.copy(section = sec) } },
                            testTag = "form_section_dropdown",
                            isError = sectionInvalid,
                            supportingText = if (sectionInvalid) "Required" else null,
                            modifier = Modifier.weight(0.85f)
                        )
                    }

                    PortalDropdownField(
                        label = "Subject *",
                        selectedValue = draft.subject,
                        options = availableSubjects,
                        onSelected = { subj -> onUpdateDraft { it.copy(subject = subj) } },
                        testTag = "form_subject_dropdown",
                        isError = subjectInvalid,
                        supportingText = if (subjectInvalid) "Select the relevant subject" else null
                    )

                    OutlinedTextField(
                        value = draft.teacherName,
                        onValueChange = { v -> onUpdateDraft { it.copy(teacherName = v.take(80)) } },
                        label = { Text("Teacher Name (Optional)") },
                        placeholder = { Text("Leave blank if not specific to one instructor") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("form_teacher_input")
                    )
                }
            }

            // Section 2: Complaint Details
            item {
                FormCard(title = "2. Complaint Details", icon = Icons.Outlined.Description) {
                    PortalDropdownField(
                        label = "Complaint Category *",
                        selectedValue = draft.category,
                        options = AcademicCatalog.categories.map { it.name },
                        onSelected = { cat -> onUpdateDraft { it.copy(category = cat) } },
                        testTag = "form_category_dropdown",
                        isError = categoryInvalid,
                        supportingText = if (categoryInvalid) "Choose a complaint category" else null
                    )

                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { v -> onUpdateDraft { it.copy(title = v.take(140)) } },
                        label = { Text("Complaint Title *") },
                        placeholder = { Text("Short, objective summary of the issue") },
                        singleLine = true,
                        isError = titleInvalid,
                        supportingText = {
                            Text(
                                if (titleInvalid) "Enter at least 5 characters"
                                else "${draft.title.length}/140 characters"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("form_title_input")
                    )

                    OutlinedTextField(
                        value = draft.description,
                        onValueChange = { v -> onUpdateDraft { it.copy(description = v.take(3000)) } },
                        label = { Text("Detailed Complaint Description *") },
                        placeholder = {
                            Text("Describe what happened, when it occurs, and how it affects learning. Do not include your name, USN, email, or phone number.")
                        },
                        minLines = 5,
                        maxLines = 9,
                        isError = descInvalid,
                        supportingText = {
                            Text(
                                if (descInvalid) "Please write at least 20 characters so reviewers can act effectively"
                                else "${draft.description.length}/3000 characters • Avoid personal identifiers"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("form_description_input")
                    )
                }
            }

            // Section 3: Optional Supporting Evidence
            item {
                FormCard(title = "3. Optional Supporting Image", icon = Icons.Outlined.AttachFile) {
                    Text(
                        text = "Attach a redacted screenshot or photo (max 5 MB) using the zero-permission Android Photo Picker. Remove personal names or student IDs before attaching.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (draft.attachmentUri != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = Uri.parse(draft.attachmentUri),
                                    contentDescription = "Selected attachment preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = draft.attachmentName ?: "Attached Image",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1
                                    )
                                    val kb = (draft.attachmentSizeBytes ?: 0L) / 1024L
                                    Text(
                                        text = if (kb > 0) "${kb} KB • Validated" else "Image selected",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onUpdateDraft {
                                            it.copy(
                                                attachmentUri = null,
                                                attachmentName = null,
                                                attachmentSizeBytes = null
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("form_remove_attachment_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove attachment",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("form_attach_image_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Choose Supporting Image (Optional)")
                        }
                    }
                }
            }

            // Optional local convenience toggle + Submit Button
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Bookmark tracking code on this device",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Optional convenience shortcut on the Track screen. Clearable anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = bookmarkLocally,
                            onCheckedChange = { bookmarkLocally = it },
                            modifier = Modifier.testTag("form_bookmark_code_switch")
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        showValidationErrors = true
                        val valid = draft.department.isNotBlank() &&
                            draft.semester.isNotBlank() &&
                            draft.section.isNotBlank() &&
                            draft.subject.isNotBlank() &&
                            draft.category.isNotBlank() &&
                            draft.title.trim().length >= 5 &&
                            draft.description.trim().length >= 20
                        if (valid) {
                            showConfirmDialog = true
                        } else {
                            onShowMessage("Please complete all required fields highlighted in the form.")
                        }
                    },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("form_review_submit_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Submitting Anonymously...")
                    } else {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Review & Submit Anonymously", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Confirm Anonymous Submission") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Please verify your details before submitting. No personal identity is collected.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("${draft.department} • ${draft.semester} (${draft.section})", style = MaterialTheme.typography.labelMedium)
                            Text("Subject: ${draft.subject}", style = MaterialTheme.typography.bodySmall)
                            Text("Category: ${draft.category}", style = MaterialTheme.typography.bodySmall)
                            Text("Title: ${draft.title.trim()}", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Text(
                        text = "Save the tracking code shown on the next screen—it cannot be recovered if lost.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onSubmitConfirmed(bookmarkLocally)
                    },
                    modifier = Modifier.testTag("confirm_submit_dialog_button")
                ) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_submit_dialog_button")
                ) {
                    Text("Edit Draft")
                }
            }
        )
    }
}

@Composable
private fun FormCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(title = title, icon = icon)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@Composable
private fun SubmissionSuccessReceipt(
    result: ComplaintSubmissionResult,
    onTrackNow: () -> Unit,
    onSubmitAnother: () -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(StatusResolved.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Complaint submitted",
                        tint = StatusResolved,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }

            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Complaint Submitted Anonymously",
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Logged on ${formatDateTime(result.submittedAtMillis)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "YOUR PRIVATE TRACKING CODE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = result.trackingCode,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(vertical = 16.dp, horizontal = 12.dp)
                                    .testTag("generated_tracking_code_text")
                            )
                        }

                        Text(
                            text = "Reference Number: ${result.referenceCode}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText("CampusVoice Tracking Code", result.trackingCode)
                                )
                                onCopied()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("copy_tracking_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_tracking_code),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Copy Tracking Code")
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Save this tracking code now. Only a one-way cryptographic hash is stored in our database—because we do not collect your email or phone number, this code cannot be recovered later.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTrackNow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_track_now_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Track Status")
                    }
                    OutlinedButton(
                        onClick = onSubmitAnother,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("receipt_submit_another_button")
                    ) {
                        Text("New Complaint")
                    }
                }
            }
        }
    }
}

private fun queryAttachmentMeta(context: Context, uri: Uri): Pair<String, Long?> {
    var name = "evidence_image.jpg"
    var size: Long? = null
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
        }
    }
    return name to size
}
