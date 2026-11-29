package com.blooddonor.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blooddonor.app.data.model.BloodGroups
import com.blooddonor.app.data.model.DonationDateFilter
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.data.model.DonorStatus
import com.blooddonor.app.data.repository.BloodDonorRepository
import com.blooddonor.app.ui.components.BloodGroupBadge
import com.blooddonor.app.ui.components.CallIconButton
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.components.StatusPickerDialog
import com.blooddonor.app.ui.components.StatusPill
import com.blooddonor.app.ui.components.shareText
import com.blooddonor.app.ui.theme.BorderSubtle
import com.blooddonor.app.ui.theme.TextSecondary
import com.blooddonor.app.viewmodel.BloodDonorUiState

@Composable
fun DonorsScreen(
    state: BloodDonorUiState,
    onSearchChange: (String) -> Unit,
    onBloodGroupSelect: (String?) -> Unit,
    onTownshipSelect: (String?) -> Unit,
    onStatusFilterSelect: (DonorStatus?) -> Unit,
    onDonationDateFilterSelect: (DonationDateFilter) -> Unit,
    onResetFilters: () -> Unit,
    onToggleSelectDonor: (String) -> Unit,
    onClearSelection: () -> Unit,
    onBulkStatusChange: (DonorStatus) -> Unit,
    onAssignToEmergency: () -> Unit,
    onOpenDonorDetail: (Donor) -> Unit,
    onChangeSingleStatus: (Donor, DonorStatus) -> Unit,
    onAddDonor: (Donor) -> Unit,
    onExportFilteredCsv: (String?) -> Unit
) {
    val context = LocalContext.current
    var showTownshipMenu by remember { mutableStateOf(false) }
    var statusDialogDonor by remember { mutableStateOf<Donor?>(null) }
    var showBulkStatusDialog by remember { mutableStateOf(false) }
    var showAddDonorDialog by remember { mutableStateOf(false) }

    val canEdit = state.currentAdmin?.role?.canEdit == true

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (canEdit) {
                FloatingActionButton(
                    onClick = { showAddDonorDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "သွေးလှူရှင်အသစ်ထည့်ရန်")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search & Filter Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("အမည်၊ ဖုန်းနံပါတ်၊ မြို့နယ်ဖြင့် ရှာဖွေပါ...", fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "ရှင်းရန်")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Blood Group Filter Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedBloodGroup == null,
                            onClick = { onBloodGroupSelect(null) },
                            label = { Text("သွေးအားလုံး", fontSize = 12.sp) }
                        )
                    }
                    items(BloodGroups.ALL) { bg ->
                        FilterChip(
                            selected = state.selectedBloodGroup == bg,
                            onClick = { onBloodGroupSelect(if (state.selectedBloodGroup == bg) null else bg) },
                            label = { Text(bg, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        )
                    }
                }

                // Secondary Filters: Township, Donation Date, Color Status, Export
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Township Dropdown Chip
                    item {
                        Box {
                            FilterChip(
                                selected = state.selectedTownship != null,
                                onClick = { showTownshipMenu = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(state.selectedTownship ?: "မြို့နယ်", fontSize = 12.sp) }
                            )
                            DropdownMenu(
                                expanded = showTownshipMenu,
                                onDismissRequest = { showTownshipMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("မြို့နယ်အားလုံး") },
                                    onClick = {
                                        onTownshipSelect(null)
                                        showTownshipMenu = false
                                    }
                                )
                                state.allTownships.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text(t) },
                                        onClick = {
                                            onTownshipSelect(t)
                                            showTownshipMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Last Donation Date Filter Chips
                    items(DonationDateFilter.entries) { df ->
                        FilterChip(
                            selected = state.donationDateFilter == df,
                            onClick = { onDonationDateFilterSelect(df) },
                            label = { Text(df.labelMm, fontSize = 12.sp) }
                        )
                    }

                    // Status Filters (excluding Pending)
                    items(DonorStatus.entries.filter { it != DonorStatus.PENDING }) { st ->
                        FilterChip(
                            selected = state.selectedStatusFilter == st,
                            onClick = {
                                onStatusFilterSelect(if (state.selectedStatusFilter == st) null else st)
                            },
                            label = { Text(st.shortLabelMm, fontSize = 12.sp, color = st.accentColor) }
                        )
                    }
                }

                // Result Count & Reset / Export Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "တွေ့ရှိသူ ${state.filteredDonors.size} ဦး",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.selectedBloodGroup != null || state.selectedTownship != null ||
                            state.selectedStatusFilter != null || state.donationDateFilter != DonationDateFilter.ALL
                        ) {
                            TextButton(onClick = onResetFilters) {
                                Text("စစ်ထုတ်မှုရှင်းရန်", fontSize = 12.sp)
                            }
                        }
                        if (state.currentAdmin?.role?.canExport == true) {
                            TextButton(onClick = { onExportFilteredCsv(state.selectedBloodGroup) }) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Excel ထုတ်ရန်", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Multi-Select Action Bar
            if (state.selectedDonorIds.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    color = Color(0xFFEDE9FE),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF7C3AED))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onClearSelection, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = "ပယ်ဖျက်", tint = Color(0xFF5B21B6))
                            }
                            Text(
                                text = "${state.selectedDonorIds.size} ဦး ရွေးထားသည်",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF5B21B6),
                                fontSize = 13.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (state.activeEmergencyForAssignment != null) {
                                Button(
                                    onClick = onAssignToEmergency,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("အရေးပေါ်တွဲဖက်", fontSize = 12.sp)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { showBulkStatusDialog = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("အရောင်ပြောင်း", fontSize = 12.sp)
                                }
                            }
                            IconButton(
                                onClick = {
                                    val selected = state.donors.filter { it.id in state.selectedDonorIds }
                                    val summary = selected.joinToString("\n") {
                                        "• ${it.fullName} (${it.bloodGroup}) - ${it.phone} [${it.township}]"
                                    }
                                    shareText(context, "ရွေးချယ်ထားသော သွေးလှူရှင်များ", summary)
                                }
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "မျှဝေရန်", tint = Color(0xFF5B21B6))
                            }
                        }
                    }
                }
            }

            // Donors List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.filteredDonors, key = { it.id }) { donor ->
                    val isSelected = donor.id in state.selectedDonorIds
                    CleanCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenDonorDetail(donor) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (canEdit) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleSelectDonor(donor.id) }
                                )
                            }
                            BloodGroupBadge(bloodGroup = donor.bloodGroup)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = donor.fullName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "${donor.phone} • ${donor.township}",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    StatusPill(
                                        status = donor.status,
                                        modifier = Modifier.clickable {
                                            if (canEdit) statusDialogDonor = donor
                                        }
                                    )
                                    Text(
                                        text = "${donor.donationCount} ကြိမ် • ${BloodDonorRepository.formatElapsedMm(donor.lastDonationDate)}",
                                        fontSize = 11.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                            CallIconButton(phone = donor.phone, context = context)
                        }
                    }
                }
            }
        }
    }

    statusDialogDonor?.let { target ->
        StatusPickerDialog(
            title = "${target.fullName} — အခြေအနေပြောင်းလဲရန်",
            currentStatus = target.status,
            onSelect = { newStatus ->
                onChangeSingleStatus(target, newStatus)
                statusDialogDonor = null
            },
            onDismiss = { statusDialogDonor = null }
        )
    }

    if (showBulkStatusDialog) {
        StatusPickerDialog(
            title = "ရွေးထားသူ ${state.selectedDonorIds.size} ဦး အခြေအနေပြောင်းရန်",
            currentStatus = null,
            onSelect = { newStatus ->
                onBulkStatusChange(newStatus)
                showBulkStatusDialog = false
            },
            onDismiss = { showBulkStatusDialog = false }
        )
    }

    if (showAddDonorDialog) {
        AddEditDonorDialog(
            initialDonor = null,
            onSave = { newDonor ->
                onAddDonor(newDonor)
                showAddDonorDialog = false
            },
            onDismiss = { showAddDonorDialog = false }
        )
    }
}

@Composable
fun AddEditDonorDialog(
    initialDonor: Donor?,
    onSave: (Donor) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf(initialDonor?.fullName ?: "") }
    var age by remember { mutableStateOf(initialDonor?.age?.toString() ?: "25") }
    var gender by remember { mutableStateOf(initialDonor?.gender ?: "ကျား") }
    var bloodGroup by remember { mutableStateOf(initialDonor?.bloodGroup ?: "O+") }
    var phone by remember { mutableStateOf(initialDonor?.phone ?: "") }
    var township by remember { mutableStateOf(initialDonor?.township ?: "") }
    var address by remember { mutableStateOf(initialDonor?.address ?: "") }
    var weight by remember { mutableStateOf(initialDonor?.weightLbs?.toString() ?: "125") }
    var lastDate by remember { mutableStateOf(initialDonor?.lastDonationDate ?: "") }
    var donationCount by remember { mutableStateOf(initialDonor?.donationCount?.toString() ?: "0") }
    var healthNotes by remember { mutableStateOf(initialDonor?.healthNotes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialDonor == null) "သွေးလှူရှင်အသစ် ထည့်သွင်းရန်" else "အချက်အလက် ပြင်ဆင်ရန်",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("အမည် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = age,
                        onValueChange = { age = it.filter(Char::isDigit) },
                        label = { Text("အသက်") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it.filter(Char::isDigit) },
                        label = { Text("အလေးချိန် (ပေါင်)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Gender chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ကျား", "မ", "အခြား").forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                    }
                }

                // Blood Group chips
                Text("သွေးအုပ်စု", fontSize = 12.sp, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BloodGroups.ALL) { bg ->
                        FilterChip(selected = bloodGroup == bg, onClick = { bloodGroup = bg }, label = { Text(bg, fontWeight = FontWeight.Bold) })
                    }
                }

                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ဖုန်းနံပါတ် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = township, onValueChange = { township = it }, label = { Text("မြို့နယ် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("နေရပ်လိပ်စာ") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lastDate,
                        onValueChange = { lastDate = it },
                        label = { Text("နောက်ဆုံးလှူရက်") },
                        placeholder = { Text("2026-06-15") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = donationCount,
                        onValueChange = { donationCount = it.filter(Char::isDigit) },
                        label = { Text("အကြိမ်ရေ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(value = healthNotes, onValueChange = { healthNotes = it }, label = { Text("မှတ်ချက်") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = fullName.isNotBlank() && phone.isNotBlank(),
                onClick = {
                    val result = (initialDonor ?: Donor(
                        id = "",
                        fullName = "",
                        age = 25,
                        gender = "ကျား",
                        bloodGroup = "O+",
                        phone = "",
                        township = "",
                        address = "",
                        status = DonorStatus.APPROVED,
                        registeredVia = "ADMIN_APP"
                    )).copy(
                        fullName = fullName.trim(),
                        age = age.toIntOrNull()?.coerceIn(18, 65) ?: 25,
                        gender = gender,
                        bloodGroup = bloodGroup,
                        phone = phone.trim(),
                        township = township.trim().ifBlank { "ရန်ကုန်" },
                        address = address.trim(),
                        weightLbs = weight.toIntOrNull() ?: 120,
                        lastDonationDate = lastDate.trim().ifBlank { null },
                        donationCount = donationCount.toIntOrNull() ?: 0,
                        healthNotes = healthNotes.trim()
                    )
                    onSave(result)
                }
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("သိမ်းဆည်းမည်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("မလုပ်တော့ပါ") }
        }
    )
}
