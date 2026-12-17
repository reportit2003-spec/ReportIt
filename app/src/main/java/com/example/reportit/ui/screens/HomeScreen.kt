package com.example.reportit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reportit.data.model.Complaint
import com.example.reportit.data.model.ComplaintStatus
import com.example.reportit.ui.components.ReportItTopAppBar
import com.example.reportit.ui.theme.*
import com.example.reportit.ui.viewmodel.ComplaintViewModel
import com.example.reportit.util.DateUtils

/**
 * Main Complaint Listing Page.
 * Displays list of user complaints with filtering options (All, Pending, In Progress, Resolved).
 * Allows users to tap on a complaint to edit or tap '+' to create a new complaint.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToSubmit: (String?) -> Unit,
    onNavigateToSettings: () -> Unit,
    complaintViewModel: ComplaintViewModel = viewModel()
) {
    // Observe state from ViewModel
    val complaints by complaintViewModel.complaints.collectAsState()
    val isLoading by complaintViewModel.isLoading.collectAsState()
    val selectedFilter by complaintViewModel.selectedStatusFilter.collectAsState()
    val errorMessage by complaintViewModel.errorMessage.collectAsState()
    val isOffline by complaintViewModel.isOffline.collectAsState()

    // Filter complaints based on selected status filter
    val filteredComplaints = remember(complaints, selectedFilter) {
        if (selectedFilter == null) complaints
        else complaints.filter { it.complaintStatus == selectedFilter }
    }

    // Counts for stat chips
    val totalCount = complaints.size
    val pendingCount = complaints.count { it.complaintStatus == ComplaintStatus.PENDING }
    val inProgressCount = complaints.count { it.complaintStatus == ComplaintStatus.IN_PROGRESS }
    val resolvedCount = complaints.count { it.complaintStatus == ComplaintStatus.RESOLVED }

    // Initial load
    LaunchedEffect(Unit) {
        complaintViewModel.loadComplaints()
        complaintViewModel.observeComplaints()
    }

    Scaffold(
        topBar = {
            ReportItTopAppBar(
                title = "ReportIt",
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToSubmit(null) },
                containerColor = Accent,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Complaint")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Offline banner
            if (isOffline && errorMessage == null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = StatusPending.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = null,
                            tint = StatusPending,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Offline Mode - Showing cached complaints",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusPending
                        )
                    }
                }
            }

            // Error banner
            errorMessage?.let { error ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = error,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorRed
                        )
                        TextButton(
                            onClick = { complaintViewModel.clearError() },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = ErrorRed)
                        }
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "Loading complaints...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // ── Stat Filter Row ──────────────────────────────────────────
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        StatFilterCard(
                            count = totalCount,
                            label = "All",
                            icon = Icons.Default.GridView,
                            color = MaterialTheme.colorScheme.primary,
                            isSelected = selectedFilter == null,
                            onClick = { complaintViewModel.setStatusFilter(null) }
                        )
                    }
                    item {
                        StatFilterCard(
                            count = pendingCount,
                            label = "Pending",
                            icon = Icons.Default.Schedule,
                            color = StatusPending,
                            isSelected = selectedFilter == ComplaintStatus.PENDING,
                            onClick = { complaintViewModel.setStatusFilter(ComplaintStatus.PENDING) }
                        )
                    }
                    item {
                        StatFilterCard(
                            count = inProgressCount,
                            label = "In Progress",
                            icon = Icons.Default.Refresh,
                            color = StatusInProgress,
                            isSelected = selectedFilter == ComplaintStatus.IN_PROGRESS,
                            onClick = { complaintViewModel.setStatusFilter(ComplaintStatus.IN_PROGRESS) }
                        )
                    }
                    item {
                        StatFilterCard(
                            count = resolvedCount,
                            label = "Resolved",
                            icon = Icons.Default.CheckCircle,
                            color = StatusResolved,
                            isSelected = selectedFilter == ComplaintStatus.RESOLVED,
                            onClick = { complaintViewModel.setStatusFilter(ComplaintStatus.RESOLVED) }
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                // ── Empty State ──────────────────────────────────────────────
                if (filteredComplaints.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(32.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Inbox,
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp),
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (selectedFilter != null)
                                    "No ${selectedFilter!!.displayName.lowercase()} complaints"
                                else
                                    "No complaints submitted yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap the + button to submit a complaint",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // ── Complaint List ───────────────────────────────────────
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = filteredComplaints,
                            key = { it.id }
                        ) { complaint ->
                            ComplaintCard(
                                complaint = complaint,
                                onClick = { onNavigateToSubmit(complaint.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Stat Filter Chip Component
@Composable
private fun StatFilterCard(
    count: Int,
    label: String,
    icon: ImageVector,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
    val borderColor = if (isSelected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    Surface(
        modifier = Modifier
            .width(92.dp)
            .clickable(onClick = onClick)
            .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        color = bgColor
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (isSelected) color else MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isSelected) color else MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

// Single Complaint Card Component
@Composable
private fun ComplaintCard(
    complaint: Complaint,
    onClick: () -> Unit
) {
    val statusColor = when (complaint.complaintStatus) {
        ComplaintStatus.PENDING -> StatusPending
        ComplaintStatus.IN_PROGRESS -> StatusInProgress
        ComplaintStatus.RESOLVED -> StatusResolved
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Left Status Color Bar
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
                    .background(statusColor)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                // Title and Status Badge Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = complaint.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = statusColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = complaint.complaintStatus.displayName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Complaint Description
                Text(
                    text = complaint.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Meta Info Row (Category and Date)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = complaint.complaintCategory.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Text(
                        text = DateUtils.formatDate(complaint.created_at),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Home Screen Preview")
@Composable
fun HomeScreenPreview() {
    ReportItTheme {
        HomeScreen(onNavigateToSubmit = {}, onNavigateToSettings = {})
    }
}
