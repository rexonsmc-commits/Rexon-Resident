package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricCar
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FamilyMember
import com.example.data.model.Flat
import com.example.data.model.Society
import com.example.data.model.UserProfile
import com.example.data.model.Vehicle
import com.example.data.model.VehicleType
import com.example.ui.components.EmptyResidentState
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusPaidContainer
import com.example.ui.theme.StatusPaidGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyFlatScreen(
    profile: UserProfile,
    society: Society?,
    flat: Flat?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Flat") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Flat ${flat?.flatNumber?.ifBlank { profile.flatNumber } ?: profile.flatNumber}",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                        FlatDetailRow("Society", society?.name?.ifBlank { profile.societyName } ?: profile.societyName)
                        FlatDetailRow("Tower", flat?.towerName?.ifBlank { profile.towerName } ?: profile.towerName.ifBlank { "Assigned by Admin" })
                        FlatDetailRow("Wing", flat?.wingName?.ifBlank { profile.wingName } ?: profile.wingName.ifBlank { "Assigned by Admin" })
                        FlatDetailRow("Floor", flat?.floor?.takeIf { it > 0 }?.toString() ?: "—")
                        FlatDetailRow("Area", flat?.areaSqFt?.takeIf { it > 0 }?.let { "$it sq. ft." } ?: "—")
                        FlatDetailRow("Occupancy", flat?.occupancyType?.replace('_', ' ')?.replaceFirstChar { it.uppercase() } ?: profile.parsedRole.label)
                        FlatDetailRow("Intercom Ext", flat?.intercomExt?.ifBlank { "—" } ?: "—")
                        FlatDetailRow("Parking Slot(s)", flat?.parkingSlots?.ifBlank { "—" } ?: "—")
                        FlatDetailRow(
                            "Visitor Gate Approval",
                            if (flat?.visitorApprovalEnabled ?: society?.visitorApprovalEnabled ?: true) "Enabled" else "Standard Entry"
                        )
                    }
                }
            }

            if (society != null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Society Office Information",
                                style = MaterialTheme.typography.titleMedium
                            )
                            FlatDetailRow("Address", listOfNotNull(society.address.takeIf { it.isNotBlank() }, society.city.takeIf { it.isNotBlank() }).joinToString(", ").ifBlank { "—" })
                            FlatDetailRow("Office Email", society.officeEmail.ifBlank { "—" })
                            FlatDetailRow("Helpline", society.helplinePhone.ifBlank { "—" })
                            FlatDetailRow("Security Gate", society.securityGatePhone.ifBlank { "—" })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlatDetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyFamilyScreen(
    profile: UserProfile,
    members: List<FamilyMember>,
    isMutating: Boolean,
    onAddMember: (name: String, relation: String, phone: String?, ageGroup: String?, access: Boolean) -> Unit,
    onDeleteMember: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val canManage = profile.parsedRole.canManageFlatMembersAndBilling

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Family") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_family_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Add Family Member")
                }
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
            if (!canManage) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = "Only Flat Owners or Tenants can add or remove family members.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (members.isEmpty()) {
                item {
                    EmptyResidentState(
                        title = "No Family Members Listed",
                        message = if (canManage) "Tap + to register family members residing in Flat ${profile.flatNumber}."
                        else "Family members registered by your Flat Owner or Tenant will appear here."
                    )
                }
            } else {
                items(members, key = { it.id }) { member ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = listOfNotNull(
                                        member.relation,
                                        member.ageGroup.takeIf { it.isNotBlank() },
                                        member.phone.takeIf { it.isNotBlank() }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (member.residentialAccess) {
                                    StatusPill(
                                        label = "App Access Enabled",
                                        containerColor = StatusPaidContainer,
                                        contentColor = StatusPaidGreen
                                    )
                                }
                            }
                            if (canManage) {
                                IconButton(
                                    onClick = { onDeleteMember(member.id) },
                                    enabled = !isMutating
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove ${member.name}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var relation by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var ageGroup by remember { mutableStateOf("Adult") }
        var access by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Family Member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = relation,
                        onValueChange = { relation = it },
                        label = { Text("Relation (e.g. Spouse, Son)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ageGroup,
                        onValueChange = { ageGroup = it },
                        label = { Text("Age Group") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Residential App Access", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = access, onCheckedChange = { access = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddMember(name, relation, phone, ageGroup, access)
                        showAddDialog = false
                    },
                    enabled = name.isNotBlank() && relation.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyVehiclesScreen(
    profile: UserProfile,
    vehicles: List<Vehicle>,
    isMutating: Boolean,
    onAddVehicle: (number: String, type: VehicleType, model: String?, color: String?, slot: String?) -> Unit,
    onDeleteVehicle: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val canManage = profile.parsedRole.canManageFlatMembersAndBilling

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Vehicles") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_vehicle_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Register Vehicle")
                }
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
            if (vehicles.isEmpty()) {
                item {
                    EmptyResidentState(
                        title = "No Vehicles Registered",
                        message = if (canManage) "Register your car, two-wheeler, or EV for Flat ${profile.flatNumber} gate sticker sync."
                        else "Vehicles linked to Flat ${profile.flatNumber} will appear here."
                    )
                }
            } else {
                items(vehicles, key = { it.id }) { vehicle ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val icon = when (vehicle.parsedType) {
                                    VehicleType.CAR -> Icons.Rounded.DirectionsCar
                                    VehicleType.EV -> Icons.Rounded.ElectricCar
                                    VehicleType.BIKE, VehicleType.SCOOTER -> Icons.Rounded.TwoWheeler
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = vehicle.vehicleType,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = vehicle.vehicleNumber,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            vehicle.vehicleType,
                                            vehicle.modelName.takeIf { it.isNotBlank() },
                                            vehicle.color.takeIf { it.isNotBlank() }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (vehicle.parkingSlot.isNotBlank() || vehicle.stickerNumber.isNotBlank()) {
                                        Text(
                                            text = listOfNotNull(
                                                vehicle.parkingSlot.takeIf { it.isNotBlank() }?.let { "Slot: $it" },
                                                vehicle.stickerNumber.takeIf { it.isNotBlank() }?.let { "Sticker: $it" }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (canManage) {
                                IconButton(
                                    onClick = { onDeleteVehicle(vehicle.id) },
                                    enabled = !isMutating
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove ${vehicle.vehicleNumber}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var number by remember { mutableStateOf("") }
        var selectedType by remember { mutableStateOf(VehicleType.CAR) }
        var model by remember { mutableStateOf("") }
        var color by remember { mutableStateOf("") }
        var slot by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Register Vehicle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("Registration Number (e.g. MH12AB1234)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VehicleType.entries.forEach { type ->
                            FilterChip(
                                selected = selectedType == type,
                                onClick = { selectedType = type },
                                label = { Text(type.rawValue) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = model,
                        onValueChange = { model = it },
                        label = { Text("Model (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = color,
                        onValueChange = { color = it },
                        label = { Text("Color (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = slot,
                        onValueChange = { slot = it },
                        label = { Text("Parking Slot (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddVehicle(number, selectedType, model, color, slot)
                        showAddDialog = false
                    },
                    enabled = number.trim().length >= 3
                ) {
                    Text("Register")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
