package com.blooddonor.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blooddonor.app.data.model.AdminAccount
import com.blooddonor.app.data.model.AdminRole
import com.blooddonor.app.data.model.BloodGroups
import com.blooddonor.app.data.model.OrgBranding
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.components.MedicalDisclaimerBanner
import com.blooddonor.app.ui.components.SectionHeader
import com.blooddonor.app.ui.theme.BrandAccentOptions
import com.blooddonor.app.ui.theme.TextSecondary
import com.blooddonor.app.viewmodel.BloodDonorUiState

@Composable
fun AdminSettingsScreen(
    state: BloodDonorUiState,
    onExportDonorsCsv: (String?) -> Unit,
    onExportDonorsPdf: (String?) -> Unit,
    onExportDonationsCsv: (String, String?) -> Unit,
    onBackupJson: () -> Unit,
    onAddAdmin: (String, String, String, String, AdminRole) -> Unit,
    onToggleAdminActive: (AdminAccount) -> Unit,
    onSaveBranding: (OrgBranding) -> Unit,
    onLogout: () -> Unit
) {
    val currentRole = state.currentAdmin?.role ?: AdminRole.SUPERVISOR
    var selectedExportBlood by remember { mutableStateOf<String?>(null) }
    var showAddAdminDialog by remember { mutableStateOf(false) }

    var orgName by remember(state.orgBranding.orgName) { mutableStateOf(state.orgBranding.orgName) }
    var regUrl by remember(state.orgBranding.registrationBaseUrl) { mutableStateOf(state.orgBranding.registrationBaseUrl) }
    var hotline by remember(state.orgBranding.hotline) { mutableStateOf(state.orgBranding.hotline) }
    var selectedAccent by remember(state.orgBranding.accentColorHex) { mutableStateOf(state.orgBranding.accentColorHex) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Current Admin Profile Card
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Column {
                            Text(state.currentAdmin?.fullName ?: "", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(state.currentAdmin?.role?.labelMm ?: "", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Text(state.currentAdmin?.email ?: "", fontSize = 12.sp, color = TextSecondary)
                        }
                    }
                    OutlinedButton(onClick = onLogout, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ထွက်မည်", fontSize = 12.sp)
                    }
                }
            }
        }

        // Data Export & Backup Section
        if (currentRole.canExport) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = "အချက်အလက် ထုတ်ယူခြင်းနှင့် Backup")
                        Text("သွေးအုပ်စုအလိုက် ရွေးချယ်ထုတ်ယူရန်", fontSize = 12.sp, color = TextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedExportBlood == null,
                                    onClick = { selectedExportBlood = null },
                                    label = { Text("အားလုံး", fontSize = 12.sp) }
                                )
                            }
                            items(BloodGroups.ALL) { bg ->
                                FilterChip(
                                    selected = selectedExportBlood == bg,
                                    onClick = { selectedExportBlood = bg },
                                    label = { Text(bg, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onExportDonorsCsv(selectedExportBlood) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Excel (CSV)", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onExportDonorsPdf(selectedExportBlood) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF ဖိုင်", fontSize = 12.sp)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onExportDonationsCsv("၂၀၂၆ ခုနှစ် သွေးလှူဒါန်းမှုအစီရင်ခံစာ", "2026") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("နှစ်စဉ်အစီရင်ခံစာ", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onBackupJson,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Backup ဖိုင်", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Organization Branding Settings (Super Admin & Admin)
        if (currentRole.canEdit) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = "အဖွဲ့အစည်း Branding နှင့် Registration Link")
                        OutlinedTextField(
                            value = orgName,
                            onValueChange = { orgName = it },
                            label = { Text("အဖွဲ့အစည်းအမည်") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = regUrl,
                            onValueChange = { regUrl = it },
                            label = { Text("Web Registration Form URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = hotline,
                            onValueChange = { hotline = it },
                            label = { Text("အရေးပေါ် ဆက်သွယ်ရန် ဖုန်းနံပါတ်") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("အဖွဲ့အစည်း ကိုယ်ပိုင်အရောင် (Theme Color)", fontSize = 12.sp, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BrandAccentOptions.forEach { (_, hex) ->
                                val isSel = selectedAccent == hex
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .clickable { selectedAccent = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSel) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onSaveBranding(
                                    state.orgBranding.copy(
                                        orgName = orgName.trim().ifBlank { state.orgBranding.orgName },
                                        registrationBaseUrl = regUrl.trim(),
                                        hotline = hotline.trim(),
                                        accentColorHex = selectedAccent
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Branding ဆက်တင် သိမ်းဆည်းမည်")
                        }
                    }
                }
            }
        }

        // Admin Accounts Management (Super Admin only)
        if (currentRole.canManageAdmins) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(
                            title = "တာဝန်ရှိသူများ စီမံခန့်ခွဲခြင်း (${state.admins.size})",
                            trailing = {
                                TextButton(onClick = { showAddAdminDialog = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("အသစ်ထည့်", fontSize = 12.sp)
                                }
                            }
                        )
                        state.admins.forEach { adm ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(adm.fullName, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("${adm.role.labelMm} • ${adm.email}", fontSize = 12.sp, color = TextSecondary)
                                }
                                if (adm.id != state.currentAdmin?.id) {
                                    Switch(
                                        checked = adm.isActive,
                                        onCheckedChange = { onToggleAdminActive(adm) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Audit Logs Section
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(title = "Admin လုပ်ဆောင်ချက် မှတ်တမ်း (Audit Log)")
                    state.auditLogs.take(15).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${log.action} — ${log.targetName}",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${log.adminName} (${log.adminRole}) • ${log.details}",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                                Text(log.timestamp, fontSize = 10.sp, color = TextSecondary)
                            }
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

    if (showAddAdminDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("super123") }
        var role by remember { mutableStateOf(AdminRole.SUPERVISOR) }

        AlertDialog(
            onDismissRequest = { showAddAdminDialog = false },
            title = { Text("ကြီးကြပ်သူ / Admin အသစ် ထည့်သွင်းရန်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("အမည် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("အီးမေးလ် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ဖုန်းနံပါတ်") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("စကားဝှက် *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminRole.entries.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.labelMm.take(10), fontSize = 11.sp) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && email.isNotBlank() && pass.isNotBlank(),
                    onClick = {
                        onAddAdmin(name.trim(), email.trim(), phone.trim(), pass, role)
                        showAddAdminDialog = false
                    }
                ) { Text("ထည့်သွင်းမည်") }
            },
            dismissButton = {
                TextButton(onClick = { showAddAdminDialog = false }) { Text("မလုပ်တော့ပါ") }
            }
        )
    }
}
