package com.blooddonor.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.ui.components.BloodGroupBadge
import com.blooddonor.app.ui.components.CallIconButton
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.components.StatusPill
import com.blooddonor.app.ui.theme.TextSecondary

@Composable
fun ApprovalScreen(
    pendingDonors: List<Donor>,
    canApprove: Boolean,
    findDuplicates: (Donor) -> List<Donor>,
    onApprove: (Donor) -> Unit,
    onReject: (Donor, String) -> Unit,
    onEditBeforeApprove: (Donor) -> Unit
) {
    val context = LocalContext.current
    var editingDonor by remember { mutableStateOf<Donor?>(null) }
    var rejectingDonor by remember { mutableStateOf<Donor?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("အတည်ပြုရန် စောင့်ဆိုင်းနေသူများ", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Web Link မှ စာရင်းပေးသွင်းလာသူ ${pendingDonors.size} ဦး — အတည်ပြုပြီးမှသာ ပင်မစာရင်းသို့ ထည့်သွင်းပါမည်",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }

        if (pendingDonors.isEmpty()) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(44.dp)
                        )
                        Text("အတည်ပြုရန် ကျန်ရှိနေသူ မရှိပါ", fontWeight = FontWeight.Bold)
                        Text("စာရင်းပေးသွင်းမှုအားလုံး စစ်ဆေးပြီးဖြစ်ပါသည်", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            }
        } else {
            items(pendingDonors, key = { it.id }) { donor ->
                val duplicates = findDuplicates(donor)
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BloodGroupBadge(bloodGroup = donor.bloodGroup)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (donor.donorCode.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = donor.donorCode,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(donor.fullName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                Text("${donor.age} နှစ် • ${donor.gender} • ${donor.phone}", fontSize = 13.sp, color = TextSecondary)
                                Text("${donor.township} — ${donor.address}", fontSize = 12.sp, color = TextSecondary)
                            }
                            CallIconButton(phone = donor.phone, context = context)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(status = donor.status)
                            Text(
                                text = "လှူပြီး: ${donor.donationCount} ကြိမ် • ${donor.lastDonationDate ?: "မလှူရသေး"}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }

                        // Duplicate Warning Banner
                        if (duplicates.isNotEmpty()) {
                            Surface(
                                color = Color(0xFFFEF2F2),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = null,
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "အချက်အလက် ထပ်နေနိုင်ပါသည် (${duplicates.size} ဦးတွေ့ရှိ)",
                                            color = Color(0xFF991B1B),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        duplicates.forEach { dup ->
                                            Text(
                                                text = "• ${dup.fullName} (${dup.bloodGroup}) - ${dup.phone} [${dup.status.shortLabelMm}]",
                                                color = Color(0xFFB91C1C),
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (canApprove) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onApprove(donor) },
                                    modifier = Modifier.weight(1.2f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("အတည်ပြု", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { editingDonor = donor },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ပြင်ဆင်", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { rejectingDonor = donor },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ပယ်ချ", fontSize = 12.sp, color = Color(0xFFDC2626))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingDonor?.let { target ->
        AddEditDonorDialog(
            initialDonor = target,
            onSave = { updated ->
                onEditBeforeApprove(updated)
                editingDonor = null
            },
            onDismiss = { editingDonor = null }
        )
    }

    rejectingDonor?.let { target ->
        var reason by remember { mutableStateOf("အချက်အလက်ထပ်နေခြင်း / မပြည့်စုံခြင်း") }
        AlertDialog(
            onDismissRequest = { rejectingDonor = null },
            title = { Text("${target.fullName} အား ပယ်ချမည်လား?") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("ပယ်ချရသည့် အကြောင်းရင်း") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReject(target, reason)
                        rejectingDonor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("ပယ်ချမည်") }
            },
            dismissButton = {
                TextButton(onClick = { rejectingDonor = null }) { Text("မလုပ်တော့ပါ") }
            }
        )
    }
}
