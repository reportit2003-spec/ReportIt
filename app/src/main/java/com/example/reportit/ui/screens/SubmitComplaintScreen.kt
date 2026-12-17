package com.example.reportit.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reportit.data.model.ComplaintCategory
import com.example.reportit.data.model.ComplaintStatus
import com.example.reportit.ui.components.ReportItButton
import com.example.reportit.ui.components.ReportItOutlinedButton
import com.example.reportit.ui.components.ReportItTextField
import com.example.reportit.ui.components.ReportItTopAppBar
import com.example.reportit.ui.theme.*
import com.example.reportit.ui.viewmodel.SubmitComplaintViewModel

/**
 * Screen for creating a new complaint or editing an existing one.
 * Simple student-friendly design focused on core text inputs (title, description, category).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitComplaintScreen(
    complaintId: String,
    onNavigateBack: () -> Unit,
    viewModel: SubmitComplaintViewModel = viewModel()
) {
    val context = LocalContext.current

    // UI state values from ViewModel
    val title by viewModel.title.collectAsState()
    val description by viewModel.description.collectAsState()
    val category by viewModel.category.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val operationSuccess by viewModel.operationSuccess.collectAsState()
    val existingComplaint by viewModel.existingComplaint.collectAsState()
    val showDeleteConfirmation by viewModel.showDeleteConfirmation.collectAsState()

    // Edit mode check: if existing complaint is loaded, we are editing
    val isEditMode = existingComplaint != null
    val isEditable = existingComplaint?.complaintStatus == ComplaintStatus.PENDING || !isEditMode

    // Load complaint details if an existing ID was passed
    LaunchedEffect(complaintId) {
        if (complaintId != "new") {
            viewModel.loadComplaintById(complaintId)
        }
    }

    // Go back after successful submission or update
    LaunchedEffect(operationSuccess) {
        if (operationSuccess) {
            Toast.makeText(context, "Complaint saved successfully!", Toast.LENGTH_SHORT).show()
            onNavigateBack()
        }
    }

    // Confirmation dialog when user clicks Delete
    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { viewModel.hideDeleteConfirm() },
            title = { Text("Delete Complaint", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Are you sure you want to delete this complaint?")
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Title: ${existingComplaint?.title ?: title}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Category: $category",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteComplaint(context)
                        viewModel.hideDeleteConfirm()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.hideDeleteConfirm() }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            ReportItTopAppBar(
                title = if (isEditMode) "Edit Complaint" else "Submit Complaint",
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Error Message Display
            errorMessage?.let { error ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ErrorRed.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = error,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed
                        )
                        IconButton(
                            onClick = { viewModel.clearError() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = ErrorRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Loading state while fetching existing complaint
            if (complaintId != "new" && existingComplaint == null && !isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                // 1. Complaint Title Input
                Text(
                    text = "Complaint Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                ReportItTextField(
                    value = title,
                    onValueChange = viewModel::updateTitle,
                    label = "Complaint Title",
                    enabled = isEditable
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Complaint Description Input
                OutlinedTextField(
                    value = description,
                    onValueChange = viewModel::updateDescription,
                    label = { Text("Description") },
                    placeholder = { Text("Describe the issue in detail...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    enabled = isEditable,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Category Selection Dropdown
                var categoryExpanded by remember { mutableStateOf(false) }
                var categoryButtonSize by remember { mutableStateOf(Size.Zero) }

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { if (isEditable) categoryExpanded = it }
                ) {
                    OutlinedTextField(
                        value = ComplaintCategory.fromString(category).displayName,
                        onValueChange = {},
                        label = { Text("Category") },
                        readOnly = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                            .onGloballyPositioned { coordinates ->
                                categoryButtonSize = coordinates.size.toSize()
                            },
                        enabled = isEditable,
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                        modifier = Modifier.width(
                            with(LocalDensity.current) { categoryButtonSize.width.toDp() }
                        )
                    ) {
                        ComplaintCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.displayName) },
                                onClick = {
                                    viewModel.updateCategory(cat.name)
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 4. Mark as Resolved Action (for existing active complaints)
                if (isEditMode && existingComplaint?.complaintStatus != ComplaintStatus.RESOLVED) {
                    Button(
                        onClick = { viewModel.markAsResolved(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusResolved),
                        enabled = !isLoading
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Mark as Resolved",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // If resolved, show resolved banner
                if (isEditMode && existingComplaint?.complaintStatus == ComplaintStatus.RESOLVED) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = StatusResolved.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = StatusResolved,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "This complaint is marked as Resolved.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = StatusResolved
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 5. Primary Submit / Update Button
                ReportItButton(
                    text = if (isEditMode) "Update Complaint" else "Submit Complaint",
                    onClick = {
                        if (isEditMode) viewModel.updateComplaint(context)
                        else viewModel.submitComplaint(context)
                    },
                    isLoading = isLoading,
                    enabled = isEditable
                )

                // 6. Delete Button (For pending editable complaints)
                if (isEditMode && existingComplaint?.complaintStatus == ComplaintStatus.PENDING) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ReportItOutlinedButton(
                        text = "Delete Complaint",
                        onClick = { viewModel.showDeleteConfirm() }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 7. Simple Live Card Preview
                if (title.isNotBlank() || description.isNotBlank()) {
                    Text(
                        text = "Complaint Preview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            if (title.isNotBlank()) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Category: ${ComplaintCategory.fromString(category).displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}

@Preview(showBackground = true, name = "Submit Complaint Screen")
@Composable
fun SubmitComplaintScreenPreview() {
    ReportItTheme {
        SubmitComplaintScreen(complaintId = "new", onNavigateBack = {})
    }
}
