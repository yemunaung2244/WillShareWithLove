package com.blooddonor.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blooddonor.app.data.model.AdminRole
import com.blooddonor.app.data.model.DonationRecord
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.data.model.DonorStatus
import com.blooddonor.app.data.repository.BloodDonorRepository
import com.blooddonor.app.ui.components.BloodGroupBadge
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.components.MedicalDisclaimerBanner
import com.blooddonor.app.ui.components.SectionHeader
import com.blooddonor.app.ui.components.StatusPickerDialog
import com.blooddonor.app.ui.components.StatusPill
import com.blooddonor.app.ui.components.dialPhoneNumber
import com.blooddonor.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonorDetailScreen(
    donor: Donor,
    history: List<DonationRecord>,
    adminRole: AdminRole,
    onBack: () -> Unit,
    onUpdateStatus: (DonorStatus) -> Unit,
    onUpdateDonor: (Donor) -> Unit,
    onDeleteDonor: () -> Unit,
    onRecordDonation: (String, String, String, Int, String) -> Unit
) {
    val context = LocalContext.current
    var showStatusDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDonationDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val remainingDays = BloodDonorRepository.remainingRecoveryDays(donor.lastDonationDate)
    val elapsedText = BloodDonorRepository.formatElapsedMm(donor.lastDonationDate)
    val isIntervalReady = remainingDays == 0L

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("သွေးလှူရှင် အသေးစိတ်", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "နောက်သို့")
                    }
                },
                actions = {
                    if (adminRole.canEdit) {
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "ပြင်ဆင်ရန်")
                        }
                    }
                    if (adminRole.canDelete) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "ဖျက်ရန်", tint = Color(0xFFDC2626))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile Summary Card
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            BloodGroupBadge(bloodGroup = donor.bloodGroup, sizeDp = 58)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (donor.donorCode.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = donor.donorCode,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(donor.fullName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${donor.age} နှစ် • ${donor.township}",
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                                StatusPill(status = donor.status, showFullLabel = true)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { dialPhoneNumber(context, donor.phone) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ဖုန်းခေါ်မည်", fontSize = 13.sp)
                            }
                            if (adminRole.canEdit) {
                                OutlinedButton(
                                    onClick = { showStatusDialog = true },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("အရောင်ပြောင်း", fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Donation Eligibility & Stats Card
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = "သွေးလှူဒါန်းမှု အကျဉ်းချုပ်")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("စုစုပေါင်း အကြိမ်ရေ", fontSize = 11.sp, color = TextSecondary)
                                    Text("${donor.donationCount} ကြိမ်", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1.4f),
                                color = if (isIntervalReady) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("၁၂၀ ရက် စစ်ဆေးမှု ($elapsedText)", fontSize = 11.sp, color = TextSecondary)
                                    Text(
                                        text = if (isIntervalReady) "လှူနိုင်သည်" else "မရသေးပါ ($remainingDays ရက်လိုသေးသည်)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isIntervalReady) Color(0xFF15803D) else Color(0xFFB91C1C)
                                    )
                                }
                            }
                        }

                        DetailRow("ဖုန်းနံပါတ်", donor.phone)
                        DetailRow("မြို့နယ်", donor.township)
                        DetailRow("နောက်ဆုံးလှူဒါန်းရက်စွဲ", donor.lastDonationDate ?: "မလှူဒါန်းရသေးပါ")
                        DetailRow("စာရင်းသွင်းနည်းလမ်း", if (donor.registeredVia == "WEB_LINK") "Web Link မှ" else "Admin App မှ")
                    }
                }
            }

            // Donation History Header + Add Button
            item {
                SectionHeader(
                    title = "သွေးလှူဒါန်းမှု မှတ်တမ်းများ (${history.size})",
                    trailing = {
                        if (adminRole.canEdit) {
                            Button(
                                onClick = { showDonationDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("မှတ်တမ်းအသစ်", fontSize = 12.sp)
                            }
                        }
                    }
                )
            }

            if (history.isEmpty()) {
                item {
                    CleanCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "သွေးလှူဒါန်းမှု မှတ်တမ်း မရှိသေးပါ",
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp),
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                items(history, key = { it.id }) { rec ->
                    CleanCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalHospital,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(rec.hospitalName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${rec.donationDate} • ${rec.location} • ${rec.units} လုံး", fontSize = 12.sp, color = TextSecondary)
                                if (rec.notes.isNotBlank()) {
                                    Text(rec.notes, fontSize = 12.sp)
                                }
                                Text("မှတ်တမ်းတင်သူ: ${rec.recordedBy}", fontSize = 11.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            item {
                MedicalDisclaimerBanner()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showStatusDialog) {
        StatusPickerDialog(
            title = "အခြေအနေ ပြောင်းလဲရန်",
            currentStatus = donor.status,
            onSelect = {
                onUpdateStatus(it)
                showStatusDialog = false
            },
            onDismiss = { showStatusDialog = false }
        )
    }

    if (showEditDialog) {
        AddEditDonorDialog(
            initialDonor = donor,
            onSave = {
                onUpdateDonor(it)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showDonationDialog) {
        RecordDonationDialog(
            donorName = donor.fullName,
            onSave = { date, hospital, location, units, notes ->
                onRecordDonation(date, hospital, location, units, notes)
                showDonationDialog = false
            },
            onDismiss = { showDonationDialog = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("သွေးလှူရှင် ဖျက်မည်လား?") },
            text = { Text("${donor.fullName} ၏ အချက်အလက်ကို စာရင်းမှ အပြီးအပိုင် ဖျက်မည်ဖြစ်ပါသည်။") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteDonor()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("ဖျက်မည်") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("မလုပ်တော့ပါ") }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.weight(0.9f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1.3f))
    }
}

@Composable
private fun RecordDonationDialog(
    donorName: String,
    onSave: (String, String, String, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var date by remember { mutableStateOf(BloodDonorRepository.nowDateString()) }
    var hospital by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var units by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("သွေးလှူဒါန်းမှု မှတ်တမ်းတင်ရန်") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("သွေးလှူရှင်: $donorName", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("ရက်စွဲ (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hospital, onValueChange = { hospital = it }, label = { Text("ဆေးရုံအမည် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("နေရာ / မြို့နယ်") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = units,
                    onValueChange = { units = it.filter(Char::isDigit) },
                    label = { Text("သွေးပမာဏ (လုံး)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("မှတ်ချက်") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = hospital.isNotBlank(),
                onClick = { onSave(date.trim(), hospital.trim(), location.trim(), units.toIntOrNull() ?: 1, notes.trim()) }
            ) { Text("မှတ်တမ်းတင်မည်") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("မလုပ်တော့ပါ") }
        }
    )
}
