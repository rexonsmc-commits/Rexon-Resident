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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BillStatus
import com.example.data.model.MaintenanceBill
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.UserProfile
import com.example.data.model.Visitor
import com.example.data.model.VisitorPurpose
import com.example.data.model.VisitorStatus
import com.example.ui.components.EmptyResidentState
import com.example.ui.components.StatusPill
import com.example.ui.components.formatCurrencyInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.StatusOverdueContainer
import com.example.ui.theme.StatusOverdueRed
import com.example.ui.theme.StatusPaidContainer
import com.example.ui.theme.StatusPaidGreen
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusPendingContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisitorsScreen(
    profile: UserProfile,
    visitors: List<Visitor>,
    visitorApprovalEnabled: Boolean,
    isMutating: Boolean,
    onPreApproveVisitor: (name: String, phone: String?, purpose: VisitorPurpose, vehicle: String?) -> Unit,
    onRespondVisitor: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPreApproveDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Visitors & Gate Approval") }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showPreApproveDialog = true },
                modifier = Modifier.testTag("pre_approve_visitor_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Pre-approve Visitor")
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!visitorApprovalEnabled) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = "Real-time gate approval prompts are currently disabled by your Society Admin; pre-approved gate passes remain active.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (visitors.isEmpty()) {
                item {
                    EmptyResidentState(
                        title = "No Visitor Records Yet",
                        message = "Tap + to pre-approve expected guests, deliveries, or service staff for Flat ${profile.flatNumber}."
                    )
                }
            } else {
                items(visitors, key = { it.id }) { visitor ->
                    val status = visitor.parsedStatus
                    val (bg, fg) = when (status) {
                        VisitorStatus.PENDING_APPROVAL -> StatusPendingContainer to StatusPendingAmber
                        VisitorStatus.APPROVED, VisitorStatus.CHECKED_IN -> StatusPaidContainer to StatusPaidGreen
                        VisitorStatus.REJECTED -> StatusOverdueContainer to StatusOverdueRed
                        VisitorStatus.CHECKED_OUT -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = visitor.visitorName,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(status.label, bg, fg)
                            }
                            Text(
                                text = listOfNotNull(
                                    visitor.purpose,
                                    visitor.phone.takeIf { it.isNotBlank() },
                                    visitor.vehicleNumber.takeIf { it.isNotBlank() },
                                    visitor.gateName.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (visitor.passCode.isNotBlank()) {
                                Text(
                                    text = "Gate Pass Code: ${visitor.passCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = formatTimestamp(visitor.entryTime ?: visitor.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )

                            if (visitorApprovalEnabled && status == VisitorStatus.PENDING_APPROVAL) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onRespondVisitor(visitor.id, true) },
                                        enabled = !isMutating,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Approve")
                                    }
                                    OutlinedButton(
                                        onClick = { onRespondVisitor(visitor.id, false) },
                                        enabled = !isMutating,
                                        modifier = Modifier.weight(1f)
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
            }
        }
    }

    if (showPreApproveDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var vehicle by remember { mutableStateOf("") }
        var selectedPurpose by remember { mutableStateOf(VisitorPurpose.GUEST) }

        AlertDialog(
            onDismissRequest = { showPreApproveDialog = false },
            title = { Text("Pre-Approve Visitor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Visitor Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VisitorPurpose.entries.forEach { purpose ->
                            FilterChip(
                                selected = selectedPurpose == purpose,
                                onClick = { selectedPurpose = purpose },
                                label = { Text(purpose.rawValue) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = vehicle,
                        onValueChange = { vehicle = it },
                        label = { Text("Vehicle Number (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPreApproveVisitor(name, phone, selectedPurpose, vehicle)
                        showPreApproveDialog = false
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Generate Pass")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPreApproveDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaintenanceAndPaymentsScreen(
    profile: UserProfile,
    bills: List<MaintenanceBill>,
    payments: List<PaymentRecord>,
    isMutating: Boolean,
    onSubmitPayment: (MaintenanceBill, PaymentMethod, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var billToPay by remember { mutableStateOf<MaintenanceBill?>(null) }
    val canPay = profile.parsedRole.canManageFlatMembersAndBilling

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Maintenance & Payments") })
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Maintenance Bills (${bills.size})")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text("Payment History (${payments.size})")
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 0) {
                    if (bills.isEmpty()) {
                        item {
                            EmptyResidentState(
                                title = "No Maintenance Bills",
                                message = "Monthly maintenance invoices generated by your Society Admin will appear here."
                            )
                        }
                    } else {
                        items(bills, key = { it.id }) { bill ->
                            val status = bill.parsedStatus
                            val (bg, fg) = when (status) {
                                BillStatus.PAID -> StatusPaidContainer to StatusPaidGreen
                                BillStatus.UNPAID -> StatusPendingContainer to StatusPendingAmber
                                BillStatus.OVERDUE -> StatusOverdueContainer to StatusOverdueRed
                            }
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = bill.billingPeriod,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        StatusPill(status.label, bg, fg)
                                    }
                                    Text(
                                        text = "Due Date: ${bill.dueDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    HorizontalDivider()
                                    BillLineItem("Base Maintenance", bill.baseAmount)
                                    if (bill.waterCharges > 0) BillLineItem("Water Charges", bill.waterCharges)
                                    if (bill.sinkingFund > 0) BillLineItem("Sinking Fund", bill.sinkingFund)
                                    if (bill.penaltyAmount > 0) BillLineItem("Late Penalty", bill.penaltyAmount)
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Total Amount", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = formatCurrencyInr(bill.totalAmount),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (status != BillStatus.PAID && canPay) {
                                        Button(
                                            onClick = { billToPay = bill },
                                            enabled = !isMutating,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("pay_bill_button_${bill.id}")
                                        ) {
                                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Submit Payment Reference")
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (payments.isEmpty()) {
                        item {
                            EmptyResidentState(
                                title = "No Payment History",
                                message = "Your submitted maintenance payments and verified receipts will appear here."
                            )
                        }
                    } else {
                        items(payments, key = { it.id }) { payment ->
                            val status = payment.parsedStatus
                            val (bg, fg) = when (status) {
                                PaymentStatus.VERIFIED -> StatusPaidContainer to StatusPaidGreen
                                PaymentStatus.PENDING_VERIFICATION -> StatusPendingContainer to StatusPendingAmber
                                PaymentStatus.FAILED -> StatusOverdueContainer to StatusOverdueRed
                            }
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
                                            text = payment.billingPeriod,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        StatusPill(status.label, bg, fg)
                                    }
                                    Text(
                                        text = "${formatCurrencyInr(payment.amountPaid)} • ${payment.paymentMethod}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Ref: ${payment.transactionRef} • Paid by ${payment.paidByName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (payment.receiptNumber.isNotBlank()) {
                                        Text(
                                            text = "Receipt #${payment.receiptNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    Text(
                                        text = formatTimestamp(payment.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val activeBill = billToPay
    if (activeBill != null) {
        var selectedMethod by remember { mutableStateOf(PaymentMethod.UPI) }
        var refText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { billToPay = null },
            title = { Text("Record Maintenance Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${activeBill.billingPeriod} • ${formatCurrencyInr(activeBill.totalAmount)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                label = { Text(method.rawValue) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = refText,
                        onValueChange = { refText = it },
                        label = { Text("Transaction / UTR Reference") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSubmitPayment(activeBill, selectedMethod, refText)
                        billToPay = null
                    },
                    enabled = refText.trim().length >= 3
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { billToPay = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BillLineItem(label: String, amount: Double) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = formatCurrencyInr(amount),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
