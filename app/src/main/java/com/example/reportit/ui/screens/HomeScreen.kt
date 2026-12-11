package com.example.reportit.ui.screens

import androidx.compose.foundation.BorderStroke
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToSubmit: (String?) -> Unit,
    onNavigateToSettings: () -> Unit,
    complaintViewModel: ComplaintViewModel = viewModel()
) {
    val complaints by complaintViewModel.complaints.collectAsState()
    val isLoading by complaintViewModel.isLoading.collectAsState()
    val selectedFilter by complaintViewModel.selectedStatusFilter.collectAsState()
    val errorMessage by complaintViewModel.errorMessage.collectAsState()
    val isOffline by complaintViewModel.isOffline.collectAsState()

    val filteredComplaints = remember(complaints, selectedFilter) {
        if (selectedFilter == null) complaints
        else complaints.filter { it.complaintStatus == selectedFilter }
    }

    // Counts for stat chips
    val totalCount = complaints.size
    val pendingCount = complaints.count { it.complaintStatus == ComplaintStatus.PENDING }
    val inProgressCount = complaints.count { it.complaintStatus == ComplaintStatus.IN_PROGRESS }
    val resolvedCount = complaints.count { it.complaintStatus == ComplaintStatus.RESOLVED }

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
                Icon(Icons.Default.Add, contentDescription = "New complaint")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── Offline info banner (shown when cached data is stale) ─────────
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
                            text = "You're offline — showing cached complaints",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusPending
                        )
                    }
                }
            }

            // ── Error banner (only for failures when there's nothing to show) ─
            errorMessage?.let { error ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = ErrorRed.copy(alpha = 0.08f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WifiOff,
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
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "Dismiss",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                // ── Loading ───────────────────────────────────────────────────
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Loading complaints…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                // ── Stat-filter cards ─────────────────────────────────────────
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

                // ── Empty state ───────────────────────────────────────────────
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
                                modifier = Modifier.size(80.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (selectedFilter != null)
                                            Icons.Default.FilterAlt else Icons.Default.Inbox,
                                        contentDescription = null,
                                        modifier = Modifier.size(36.dp),
                                        tint = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = if (selectedFilter != null)
                                    "No ${selectedFilter!!.displayName.lowercase()} complaints"
                                else
                                    "No complaints yet",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (selectedFilter != null)
                                    "Try a different filter or submit a new complaint"
                                else
                                    "Tap  +  below to submit your first complaint",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // ── Complaint list ────────────────────────────────────────
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 88.dp   // FAB clearance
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

// ── Stat filter card ─────────────────────────────────────────────────────────

@Composable
private fun StatFilterCard(
    count: Int,
    label: String,
    icon: ImageVector,
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) color.copy(alpha = 0.10f)
        else MaterialTheme.colorScheme.surface
    val borderColor = if (isSelected) color.copy(alpha = 0.50f)
        else MaterialTheme.colorScheme.outline
    val borderWidth = if (isSelected) 1.5.dp else 1.dp

    Surface(
        modifier = Modifier
            .width(96.dp)
            .clickable(onClick = onClick)
            .border(borderWidth, borderColor, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        tonalElevation = if (isSelected) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (isSelected) color else MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = if (isSelected) color else MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) color.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

// ── Complaint card ────────────────────────────────────────────────────────────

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
    val statusIcon = when (complaint.complaintStatus) {
        ComplaintStatus.PENDING -> Icons.Default.Schedule
        ComplaintStatus.IN_PROGRESS -> Icons.Default.Refresh
        ComplaintStatus.RESOLVED -> Icons.Default.CheckCircle
        else -> Icons.Default.Circle
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min)
        ) {
            // Status left-edge stripe
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                    .background(statusColor)
            )

            // Card content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                // ── Title row ─────────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = complaint.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Status badge
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = statusColor.copy(alpha = 0.10f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = statusColor
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = complaint.complaintStatus.displayName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = statusColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // ── Description ───────────────────────────────────────────────
                Text(
                    text = complaint.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                )

                Spacer(modifier = Modifier.height(12.dp))

                // ── Meta row ──────────────────────────────────────────────────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Category chip
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Category,
                                contentDescription = null,
                                modifier = Modifier.size(11.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = complaint.complaintCategory.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Date
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = DateUtils.formatDate(complaint.created_at),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                // ── Attachments row ───────────────────────────────────────────
                val hasImage = complaint.image_url != null
                val hasLocation =
                    complaint.location_latitude != null && complaint.location_longitude != null

                if (hasImage || hasLocation) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (hasImage) {
                            AttachmentPill(
                                icon = Icons.Default.Image,
                                label = "Photo",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (hasLocation) {
                            AttachmentPill(
                                icon = Icons.Default.LocationOn,
                                label = "Location",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentPill(
    icon: ImageVector,
    label: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = color.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(11.dp),
                tint = color
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = color
            )
        }
    }
}

// ── Preview data (only used by @Preview functions) ────────────────────────────
// These values are compile-time constants; they have zero effect at runtime.

private val previewComplaints = listOf(
    Complaint(
        id = "p1", user_id = "u1",
        title = "Broken water pipe near Block A",
        description = "The main water pipe burst near Block A entrance, flooding the walkway and making it impassable.",
        category = "INFRASTRUCTURE", status = "PENDING",
        created_at = "2025-01-15T10:30:00.000Z"
    ),
    Complaint(
        id = "p2", user_id = "u1",
        title = "Hostel room not cleaned for over a week",
        description = "Cleaning staff has completely skipped my room. Bins are overflowing.",
        category = "CLEANLINESS", status = "IN_PROGRESS",
        created_at = "2025-01-12T08:00:00.000Z"
    ),
    Complaint(
        id = "p3", user_id = "u1",
        title = "Broken light in parking lot",
        description = "Street lamp next to Bay 12 has been out for several days creating a safety hazard at night.",
        category = "SECURITY", status = "RESOLVED",
        created_at = "2025-01-05T15:00:00.000Z",
        image_url = "https://example.com/img.jpg"
    )
)

// ── Screen-level previews ─────────────────────────────────────────────────────

@Preview(showBackground = true, name = "Home – Empty State", showSystemUi = true)
@Composable
private fun HomeScreenEmptyPreview() {
    // ViewModel starts with an empty list + isLoading=false → shows empty state
    ReportItTheme {
        HomeScreen(onNavigateToSubmit = {}, onNavigateToSettings = {})
    }
}

// ── ComplaintCard previews ────────────────────────────────────────────────────

@Preview(showBackground = true, name = "Complaint Card – Pending")
@Composable
private fun ComplaintCardPendingPreview() {
    ReportItTheme {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            ComplaintCard(complaint = previewComplaints[0], onClick = {})
        }
    }
}

@Preview(showBackground = true, name = "Complaint Card – In Progress")
@Composable
private fun ComplaintCardInProgressPreview() {
    ReportItTheme {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            ComplaintCard(complaint = previewComplaints[1], onClick = {})
        }
    }
}

@Preview(showBackground = true, name = "Complaint Card – Resolved + Photo")
@Composable
private fun ComplaintCardResolvedPreview() {
    ReportItTheme {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            ComplaintCard(complaint = previewComplaints[2], onClick = {})
        }
    }
}

// ── StatFilterCard previews ───────────────────────────────────────────────────

@Preview(showBackground = true, name = "Stat Filter Card – Selected")
@Composable
private fun StatFilterCardSelectedPreview() {
    ReportItTheme {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            StatFilterCard(
                count = 5,
                label = "Pending",
                icon = Icons.Default.Schedule,
                color = StatusPending,
                isSelected = true,
                onClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Stat Filter Card – Unselected")
@Composable
private fun StatFilterCardUnselectedPreview() {
    ReportItTheme {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(16.dp)) {
            StatFilterCard(
                count = 12,
                label = "All",
                icon = Icons.Default.GridView,
                color = MaterialTheme.colorScheme.primary,
                isSelected = false,
                onClick = {}
            )
        }
    }
}