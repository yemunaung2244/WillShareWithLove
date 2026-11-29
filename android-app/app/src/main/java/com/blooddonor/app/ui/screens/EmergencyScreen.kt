package com.blooddonor.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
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
import com.blooddonor.app.data.model.EmergencyRequest
import com.blooddonor.app.data.model.RequestStatus
import com.blooddonor.app.data.model.UrgencyLevel
import com.blooddonor.app.ui.components.BloodGroupBadge
import com.blooddonor.app.ui.components.CallIconButton
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.theme.TextSecondary

@Composable
fun EmergencyScreen(
    requests: List<EmergencyRequest>,
    canManage: Boolean,
    onFindMatchingDonors: (EmergencyRequest) -> Unit,
    onUpdateStatus: (EmergencyRequest, RequestStatus) -> Unit,
    onCreateRequest: (String, Int, String, String, String, String, UrgencyLevel, String) -> Unit
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (canManage) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = Color(0xFFDC2626),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "အရေးပေါ်တောင်းဆိုမှုအသစ်")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("အရေးပေါ်သွေးလိုအပ်မှု စီမံခန့်ခွဲခြင်း", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "လိုအပ်သည့်သွေးအုပ်စုအလိုက် သွေးလှူရှင်များ ချက်ချင်းရှာဖွေဆက်သွယ်နိုင်ပါသည်",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            items(requests, key = { it.id }) { req ->
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BloodGroupBadge(bloodGroup = req.bloodGroup, sizeDp = 50)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = req.status.containerColor,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = req.status.labelMm,
                                            color = req.status.accentColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = req.urgency.labelMm,
                                        color = req.urgency.accentColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = "${req.bloodGroup} သွေး ${req.unitsNeeded} လုံး လိုအပ်သည်",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                if (req.patientName.isNotBlank()) {
                                    Text("လူနာ: ${req.patientName} • ${req.contactPhone}", fontSize = 12.sp, color = TextSecondary)
                                }
                            }
                            CallIconButton(phone = req.contactPhone, context = context)
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LocalHospital, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Text(req.hospitalName, fontSize = 13.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Text("လိုအပ်ချိန်: ${req.neededBy}", fontSize = 12.sp, color = TextSecondary)
                        }

                        if (req.notes.isNotBlank()) {
                            Text(req.notes, fontSize = 12.sp, color = TextSecondary)
                        }

                        if (req.assignedDonorIds.isNotEmpty()) {
                            Text(
                                text = "တွဲဖက်ထားသော သွေးလှူရှင်: ${req.assignedDonorIds.size} ဦး",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF7C3AED)
                            )
                        }

                        if (canManage && req.status != RequestStatus.FULFILLED && req.status != RequestStatus.CANCELLED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onFindMatchingDonors(req) },
                                    modifier = Modifier.weight(1.2f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.PersonSearch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("သွေးလှူရှင်ရှာရန်", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onUpdateStatus(req, RequestStatus.FULFILLED) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ပြီးစီးပြီ", fontSize = 12.sp, color = Color(0xFF16A34A))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateEmergencyDialog(
            onCreate = { bg, units, hospital, neededBy, patient, phone, urgency, notes ->
                onCreateRequest(bg, units, hospital, neededBy, patient, phone, urgency, notes)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@Composable
private fun CreateEmergencyDialog(
    onCreate: (String, Int, String, String, String, String, UrgencyLevel, String) -> Unit,
    onDismiss: () -> Unit
) {
    var bloodGroup by remember { mutableStateOf("O+") }
    var units by remember { mutableStateOf("1") }
    var hospital by remember { mutableStateOf("") }
    var neededBy by remember { mutableStateOf("ယနေ့ အမြန်ဆုံး") }
    var patient by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var urgency by remember { mutableStateOf(UrgencyLevel.HIGH) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("အရေးပေါ်သွေးလိုအပ်မှု ထည့်သွင်းရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("လိုအပ်သည့် သွေးအုပ်စု", fontSize = 12.sp, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BloodGroups.ALL) { bg ->
                        FilterChip(selected = bloodGroup == bg, onClick = { bloodGroup = bg }, label = { Text(bg, fontWeight = FontWeight.Bold) })
                    }
                }

                Text("အရေးကြီးမှုအဆင့်", fontSize = 12.sp, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UrgencyLevel.entries.forEach { u ->
                        FilterChip(selected = urgency == u, onClick = { urgency = u }, label = { Text(u.labelMm, fontSize = 11.sp) })
                    }
                }

                OutlinedTextField(
                    value = units,
                    onValueChange = { units = it.filter(Char::isDigit) },
                    label = { Text("လိုအပ်သည့် ပမာဏ (လုံး)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = hospital, onValueChange = { hospital = it }, label = { Text("ဆေးရုံအမည် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = neededBy, onValueChange = { neededBy = it }, label = { Text("လိုအပ်သည့်အချိန်") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = patient, onValueChange = { patient = it }, label = { Text("လူနာအမည်") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ဆက်သွယ်ရန် ဖုန်းနံပါတ် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("မှတ်ချက်") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = hospital.isNotBlank() && phone.isNotBlank(),
                onClick = {
                    onCreate(bloodGroup, units.toIntOrNull() ?: 1, hospital.trim(), neededBy.trim(), patient.trim(), phone.trim(), urgency, notes.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
            ) { Text("ထည့်သွင်းမည်") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("မလုပ်တော့ပါ") }
        }
    )
}
