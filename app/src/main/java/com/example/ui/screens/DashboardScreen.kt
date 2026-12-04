package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BillStatus
import com.example.data.model.ComplaintStatus
import com.example.data.model.NoticePriority
import com.example.data.model.VisitorStatus
import com.example.ui.components.QuickServiceTile
import com.example.ui.components.ResidentHeroCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrencyInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.StatusOverdueContainer
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusPaidContainer
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingContainer
import com.example.ui.viewmodel.ResidentDashboardBundle

@Composable
fun DashboardScreen(
    bundle: ResidentDashboardBundle,
    onNavigateMyFlat: () -> Unit,
    onNavigateMyFamily: () -> Unit,
    onNavigateVehicles: () -> Unit,
    onNavigateVisitors: () -> Unit,
    onNavigateBilling: () -> Unit,
    onNavigateComplaints: () -> Unit,
    onNavigateCommunity: () -> Unit,
    onNavigateNotifications: () -> Unit,
    onNavigateSupport: () -> Unit,
    onRespondVisitor: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val unreadNotifications = bundle.notifications.count { !it.read }
    val pendingVisitors = bundle.visitors.filter { it.parsedStatus == VisitorStatus.PENDING_APPROVAL }
    val pendingBills = bundle.maintenanceBills.filter { it.parsedStatus != BillStatus.PAID }
    val totalPendingDues = pendingBills.sumOf { it.totalAmount }
    val activeComplaints = bundle.complaints.count {
        it.parsedStatus == ComplaintStatus.OPEN || it.parsedStatus == ComplaintStatus.IN_PROGRESS
    }
    val visitorApprovalEnabled = bundle.flat?.visitorApprovalEnabled
        ?: bundle.society?.visitorApprovalEnabled
        ?: true

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rexon Resident",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = bundle.society?.city?.takeIf { it.isNotBlank() }
                            ?: "Central Society Sync Active",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onNavigateNotifications,
                    modifier = Modifier.testTag("open_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotifications > 0) {
                                Badge { Text(unreadNotifications.toString()) }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Notifications,
                            contentDescription = "Notifications"
                        )
                    }
                }
            }
        }

        item {
            ResidentHeroCard(profile = bundle.profile)
        }

        // Pending Visitor Approval Callout (when enabled)
        if (visitorApprovalEnabled && pendingVisitors.isNotEmpty()) {
            item {
                val firstPending = pendingVisitors.first()
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Gate Approval Needed (${pendingVisitors.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            StatusPill(
                                label = firstPending.purpose,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${firstPending.visitorName} is waiting at ${firstPending.gateName.ifBlank { "Main Gate" }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onRespondVisitor(firstPending.id, true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("approve_visitor_button")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Approve")
                            }
                            OutlinedButton(
                                onClick = { onRespondVisitor(firstPending.id, false) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("decline_visitor_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Decline")
                            }
                        }
                    }
                }
            }
        }

        // Maintenance Summary & Pending Dues Card
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Maintenance & Pending Dues",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (pendingBills.isEmpty()) "All society dues are settled"
                                else "${pendingBills.size} pending invoice(s) for Flat ${bundle.profile.flatNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = if (totalPendingDues > 0) "Due" else "Clear",
                            containerColor = if (totalPendingDues > 0) StatusPendingContainer else StatusPaidContainer,
                            contentColor = if (totalPendingDues > 0) StatusPendingAmber else StatusPaidGreen
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = formatCurrencyInr(totalPendingDues),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Button(
                            onClick = onNavigateBilling,
                            modifier = Modifier.testTag("dashboard_billing_button")
                        ) {
                            Text(if (totalPendingDues > 0) "View & Pay" else "History")
                        }
                    }
                }
            }
        }

        // Quick Services Grid (All Resident Features A-M)
        item {
            SectionHeader(title = "Flat & Society Services")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickServiceTile(
                        title = "My Flat",
                        subtitle = "Flat ${bundle.profile.flatNumber}",
                        icon = Icons.Rounded.Apartment,
                        onClick = onNavigateMyFlat,
                        modifier = Modifier.weight(1f)
                    )
                    QuickServiceTile(
                        title = "My Family",
                        subtitle = "${bundle.familyMembers.size} member(s)",
                        icon = Icons.Rounded.Groups,
                        onClick = onNavigateMyFamily,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickServiceTile(
                        title = "My Vehicles",
                        subtitle = "${bundle.vehicles.size} registered",
                        icon = Icons.Rounded.DirectionsCar,
                        onClick = onNavigateVehicles,
                        modifier = Modifier.weight(1f)
                    )
                    QuickServiceTile(
                        title = "Visitors",
                        subtitle = "${bundle.visitors.size} recorded",
                        icon = Icons.Rounded.Visibility,
                        badgeCount = pendingVisitors.size,
                        onClick = onNavigateVisitors,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickServiceTile(
                        title = "Complaints",
                        subtitle = "$activeComplaints active",
                        icon = Icons.Rounded.ReportProblem,
                        badgeCount = activeComplaints,
                        onClick = onNavigateComplaints,
                        modifier = Modifier.weight(1f)
                    )
                    QuickServiceTile(
                        title = "Help & Support",
                        subtitle = "Gate & office desk",
                        icon = Icons.Rounded.SupportAgent,
                        onClick = onNavigateSupport,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Recent Notices
        item {
            SectionHeader(
                title = "Recent Notices",
                actionLabel = "See All",
                onActionClick = onNavigateCommunity
            )
        }

        if (bundle.notices.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "No society notices published yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }
        } else {
            items(bundle.notices.take(2).size) { index ->
                val notice = bundle.notices[index]
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = notice.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            val (bg, fg) = when (notice.parsedPriority) {
                                NoticePriority.URGENT -> StatusOverdueContainer to StatusOverdueRed
                                NoticePriority.IMPORTANT -> StatusPendingContainer to StatusPendingAmber
                                NoticePriority.NORMAL -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
                            }
                            StatusPill(notice.parsedPriority.label, bg, fg)
                        }
                        Text(
                            text = notice.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${notice.issuedBy.ifBlank { "Society Office" }} • ${formatTimestamp(notice.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }

        // Society Announcements Preview
        item {
            SectionHeader(
                title = "Society Announcements",
                actionLabel = "View Board",
                onActionClick = onNavigateCommunity
            )
        }

        if (bundle.announcements.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Community events & society announcements will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(bundle.announcements.take(2).size) { index ->
                val ann = bundle.announcements[index]
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ann.title,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(
                                label = ann.category.ifBlank { "Event" },
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = ann.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ann.eventDateText.isNotBlank() || ann.venue.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    ann.eventDateText.takeIf { it.isNotBlank() },
                                    ann.venue.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Bottom quick shortcut for Bills icon clarity
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Synced in real time with Rexon Management App",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}
