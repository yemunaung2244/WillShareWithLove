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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoveToInbox
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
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
import com.blooddonor.app.ui.components.CallIconButton
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.components.StatusPickerDialog
import com.blooddonor.app.ui.components.StatusPill
import com.blooddonor.app.ui.components.shareText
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
    onEditDonor: (Donor) -> Unit,
    onDeleteDonor: (Donor) -> Unit,
    onDonateToday: (Donor, String, String) -> Unit,
    onExportFilteredCsv: (String?) -> Unit
) {
    val context = LocalContext.current
    var showTownshipMenu by remember { mutableStateOf(false) }
    var statusDialogDonor by remember { mutableStateOf<Donor?>(null) }
    var showBulkStatusDialog by remember { mutableStateOf(false) }
    var showAddDonorDialog by remember { mutableStateOf(false) }
    var editingDonor by remember { mutableStateOf<Donor?>(null) }
    var deletingDonor by remember { mutableStateOf<Donor?>(null) }
    var donatingTodayDonor by remember { mutableStateOf<Donor?>(null) }

    val canEdit = state.currentAdmin?.role?.canEdit == true
    val canDelete = state.currentAdmin?.role?.canDelete == true
    val canExport = state.currentAdmin?.role?.canExport == true

    Scaffold(containerColor = Color.Transparent) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Admin Action Bar: သွင်းမည် / ထုတ်မည် (Matching Reference UI)
            if (canEdit || canExport) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    color = Color(0xFFFFFBEB),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (canEdit) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showAddDonorDialog = true },
                                color = Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFFCD34D))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "သွင်းမည်",
                                        color = Color(0xFF78350F),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                        if (canExport) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onExportFilteredCsv(state.selectedBloodGroup) },
                                color = Color(0xFF16A34A),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoveToInbox,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ထုတ်မည်",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search & Filter Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("ID (BDV-0001)၊ အမည်၊ ဖုန်း၊ မြို့နယ်ဖြင့် ရှာဖွေပါ...", fontSize = 13.sp) },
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

                // Township, 120-Day Eligibility, & Color Status Filters
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

                    items(DonationDateFilter.entries) { df ->
                        FilterChip(
                            selected = state.donationDateFilter == df,
                            onClick = { onDonationDateFilterSelect(df) },
                            label = { Text(df.labelMm, fontSize = 12.sp) }
                        )
                    }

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
                    if (state.selectedBloodGroup != null || state.selectedTownship != null ||
                        state.selectedStatusFilter != null || state.donationDateFilter != DonationDateFilter.ALL
                    ) {
                        TextButton(onClick = onResetFilters) {
                            Text("စစ်ထုတ်မှုရှင်းရန်", fontSize = 12.sp)
                        }
                    }
                }
            }

            // Multi-Select Action Bar (when assigning to Emergency or bulk changing status)
            if (canEdit && state.selectedDonorIds.isNotEmpty()) {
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
                                        "• ${it.donorCode} ${it.fullName} (${it.bloodGroup}) - ${it.phone} [${it.township}]"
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

            // Reference-Style Clean Donor Cards List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.filteredDonors, key = { it.id }) { donor ->
                    val isSelected = donor.id in state.selectedDonorIds
                    val remainingDays = BloodDonorRepository.remainingRecoveryDays(donor.lastDonationDate)
                    val isEligible = remainingDays == 0L

                    CleanCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenDonorDetail(donor) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Top Row: ID + Name + Phone/Township on Left, Soft Pink Blood Badge on Right
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (canEdit && state.activeEmergencyForAssignment != null) {
                                            Checkbox(
                                                checked = isSelected,
                                                onCheckedChange = { onToggleSelectDonor(donor.id) },
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        if (donor.donorCode.isNotBlank()) {
                                            Text(
                                                text = donor.donorCode,
                                                color = Color(0xFF6B7280),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp
                                            )
                                        }
                                        Text(
                                            text = donor.fullName,
                                            color = Color(0xFF111827),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${donor.phone} • ${donor.township}",
                                            color = Color(0xFF4B5563),
                                            fontSize = 14.sp,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Soft Blush Blood Group Badge (Matching Screenshot)
                                    Surface(
                                        color = Color(0xFFFFF1F2),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFFE4E6))
                                    ) {
                                        Text(
                                            text = donor.bloodGroup,
                                            color = Color(0xFFB91C1C),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                    CallIconButton(phone = donor.phone, context = context)
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                            // Middle Row: 120-Day Eligibility Pill + Color Status + Donation Count
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // 120-Day Recovery Pill
                                    Surface(
                                        color = if (isEligible) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (isEligible) {
                                                "လှူနိုင်သည်"
                                            } else {
                                                "မရသေးပါ ($remainingDays ရက်လိုသေးသည်)"
                                            },
                                            color = if (isEligible) Color(0xFF15803D) else Color(0xFFB91C1C),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }

                                    StatusPill(
                                        status = donor.status,
                                        modifier = Modifier.clickable {
                                            if (canEdit) statusDialogDonor = donor
                                        }
                                    )
                                }

                                Text(
                                    text = "အကြိမ်: ${donor.donationCount}",
                                    color = Color(0xFF4B5563),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }

                            // Bottom Row (Admin Only): ယနေ့လှူမည် | ပြင် | ဖျက် (Exact Reference Style)
                            if (canEdit) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // ယနေ့လှူမည် (Soft Sky-Blue Button — Enforces 120-Day Rule)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1.7f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (isEligible) {
                                                    donatingTodayDonor = donor
                                                } else {
                                                    onDonateToday(donor, "", "")
                                                }
                                            },
                                        color = if (isEligible) Color(0xFFEFF6FF) else Color(0xFFF3F4F6),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isEligible) Color(0xFFBFDBFE) else Color(0xFFE5E7EB)
                                        )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CardGiftcard,
                                                contentDescription = null,
                                                tint = if (isEligible) Color(0xFFDC2626) else Color(0xFF9CA3AF),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "ယနေ့လှူမည်",
                                                color = if (isEligible) Color(0xFF1D4ED8) else Color(0xFF9CA3AF),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }

                                    // ပြင် (Soft Cream-Yellow Button)
                                    Surface(
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { editingDonor = donor },
                                        color = Color(0xFFFEFCE8),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFDE68A))
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = null,
                                                tint = Color(0xFFD97706),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "ပြင်",
                                                color = Color(0xFF92400E),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }

                                    // ဖျက် (Soft Rose Button)
                                    if (canDelete) {
                                        Surface(
                                            modifier = Modifier
                                                .weight(0.95f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { deletingDonor = donor },
                                            color = Color(0xFFFEF2F2),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, Color(0xFFFECACA))
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = Color(0xFFDC2626),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "ဖျက်",
                                                    color = Color(0xFFB91C1C),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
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

    editingDonor?.let { target ->
        AddEditDonorDialog(
            initialDonor = target,
            onSave = { updated ->
                onEditDonor(updated)
                editingDonor = null
            },
            onDismiss = { editingDonor = null }
        )
    }

    deletingDonor?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingDonor = null },
            title = { Text("သွေးလှူရှင် ဖျက်မည်လား?") },
            text = { Text("${target.donorCode} ${target.fullName} ၏ အချက်အလက်ကို စာရင်းမှ ဖျက်မည်ဖြစ်ပါသည်။") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDonor(target)
                        deletingDonor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("ဖျက်မည်") }
            },
            dismissButton = {
                TextButton(onClick = { deletingDonor = null }) { Text("မလုပ်တော့ပါ") }
            }
        )
    }

    donatingTodayDonor?.let { target ->
        var hospital by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { donatingTodayDonor = null },
            title = { Text("ယနေ့ သွေးလှူဒါန်းမှု မှတ်တမ်းတင်ရန်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${target.donorCode} ${target.fullName} (${target.bloodGroup})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "မှတ်တမ်းတင်ပြီးနောက် ရက်ပေါင်း ၁၂၀ ပြည့်မှ ထပ်မံသွေးလှူနိုင်မည်ဖြစ်ပါသည်။",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = hospital,
                        onValueChange = { hospital = it },
                        label = { Text("ဆေးရုံ / နေရာ") },
                        placeholder = { Text("ဥပမာ - ရန်ကုန်ပြည်သူ့ဆေးရုံကြီး") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("မှတ်ချက် (ရှိပါက)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDonateToday(target, hospital.trim().ifBlank { "သွေးလှူဒါန်းပြီး" }, notes.trim())
                        donatingTodayDonor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                ) { Text("ယနေ့လှူပြီး မှတ်မည်") }
            },
            dismissButton = {
                TextButton(onClick = { donatingTodayDonor = null }) { Text("မလုပ်တော့ပါ") }
            }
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
    var bloodGroup by remember { mutableStateOf(initialDonor?.bloodGroup ?: "O+") }
    var phone by remember { mutableStateOf(initialDonor?.phone ?: "") }
    var township by remember { mutableStateOf(initialDonor?.township ?: "") }
    var lastDate by remember { mutableStateOf(initialDonor?.lastDonationDate ?: "") }
    var donationCount by remember { mutableStateOf(initialDonor?.donationCount?.toString() ?: "0") }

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
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("အမည် *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it.filter(Char::isDigit) },
                    label = { Text("အသက် (၁၈ - ၆၅)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("သွေးအုပ်စု", fontSize = 12.sp, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BloodGroups.ALL) { bg ->
                        FilterChip(
                            selected = bloodGroup == bg,
                            onClick = { bloodGroup = bg },
                            label = { Text(bg, fontWeight = FontWeight.Bold) }
                        )
                    }
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("ဖုန်းနံပါတ် *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = township,
                    onValueChange = { township = it },
                    label = { Text("မြို့နယ် *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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
            }
        },
        confirmButton = {
            Button(
                enabled = fullName.isNotBlank() && phone.isNotBlank(),
                onClick = {
                    val resolvedTownship = township.trim().ifBlank { "ရန်ကုန်" }
                    val result = (initialDonor ?: Donor(
                        id = "",
                        fullName = "",
                        age = 25,
                        gender = "အခြား",
                        bloodGroup = "O+",
                        phone = "",
                        township = "",
                        address = "",
                        status = DonorStatus.APPROVED,
                        registeredVia = "ADMIN_APP"
                    )).copy(
                        fullName = fullName.trim(),
                        age = age.toIntOrNull()?.coerceIn(18, 65) ?: 25,
                        gender = initialDonor?.gender?.ifBlank { "အခြား" } ?: "အခြား",
                        bloodGroup = bloodGroup,
                        phone = phone.trim(),
                        township = resolvedTownship,
                        address = resolvedTownship,
                        weightLbs = initialDonor?.weightLbs ?: 120,
                        lastDonationDate = lastDate.trim().ifBlank { null },
                        donationCount = donationCount.toIntOrNull() ?: 0,
                        healthNotes = ""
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
