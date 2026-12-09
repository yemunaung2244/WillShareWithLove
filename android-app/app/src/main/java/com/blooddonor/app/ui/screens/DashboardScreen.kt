package com.blooddonor.app.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blooddonor.app.R
import com.blooddonor.app.config.AppConfig
import com.blooddonor.app.data.model.BloodGroups
import com.blooddonor.app.data.model.DonorStatus
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.components.MedicalDisclaimerBanner
import com.blooddonor.app.ui.components.SectionHeader
import com.blooddonor.app.ui.components.shareText
import com.blooddonor.app.ui.theme.TextSecondary
import com.blooddonor.app.viewmodel.BloodDonorUiState

@Composable
fun DashboardScreen(
    state: BloodDonorUiState,
    registrationLink: String,
    onSyncClick: () -> Unit,
    onShareRegistrationFormFile: () -> Unit,
    onNavigateToApprovals: () -> Unit,
    onNavigateToEmergency: () -> Unit,
    onFilterByStatus: (DonorStatus) -> Unit,
    onFilterByBloodGroup: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onExportDonationsCsv: (String, String?) -> Unit
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val canManage = state.currentAdmin?.role?.canEdit == true
    val canExport = state.currentAdmin?.role?.canExport == true
    var showYearlyChart by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = primary
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(primary, primary.copy(alpha = 0.85f))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_app_logo),
                                        contentDescription = AppConfig.APP_NAME,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.orgBranding.orgName,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${AppConfig.APP_NAME} • ${state.currentAdmin?.fullName ?: ""}",
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontSize = 12.sp
                                )
                            }
                            IconButton(
                                onClick = onSyncClick,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
                            ) {
                                if (state.isSyncing) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Sync,
                                        contentDescription = "Sync",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = state.lastSyncedAt,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp
                            )
                        }

                        // Admin-only Donor Registration Link Share CTA
                        if (canManage) {
                            Button(
                                onClick = {
                                    if (registrationLink.isNotBlank()) {
                                        shareText(
                                            context = context,
                                            title = "သွေးအလှူရှင် စာရင်းသွင်းရန် Link",
                                            text = "${state.orgBranding.orgName} (${AppConfig.APP_NAME})\nသွေးလှူရှင်အဖြစ် စာရင်းပေးသွင်းရန် (App ထည့်ရန်မလိုပါ):\n$registrationLink"
                                        )
                                    } else {
                                        onShareRegistrationFormFile()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = primary
                                )
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("သွေးအလှူရှင် Link မျှဝေရန်", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        } else {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "ကြီးကြပ်သူ (ကြည့်ရှုရန်သီးသန့်)",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "စုစုပေါင်း သွေးအလှူရှင်",
                        value = "${state.approvedDonors.size}",
                        icon = Icons.Rounded.Groups,
                        accent = Color(0xFF2563EB),
                        modifier = Modifier.weight(1f),
                        onClick = { onFilterByStatus(DonorStatus.APPROVED) }
                    )
                    KpiCard(
                        title = "အတည်ပြုရန် ကျန်ရှိ",
                        value = "${state.pendingDonors.size}",
                        icon = Icons.Rounded.HourglassTop,
                        accent = Color(0xFFD97706),
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToApprovals
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        title = "သွေးလှူဒါန်းပြီးသူ",
                        value = "${state.donatedCount}",
                        icon = Icons.Rounded.Favorite,
                        accent = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f),
                        onClick = { onFilterByStatus(DonorStatus.DONATED) }
                    )
                    KpiCard(
                        title = "ရွေးချယ်ထားသူ",
                        value = "${state.selectedCount}",
                        icon = Icons.Rounded.VerifiedUser,
                        accent = Color(0xFF7C3AED),
                        modifier = Modifier.weight(1f),
                        onClick = { onFilterByStatus(DonorStatus.SELECTED) }
                    )
                }
            }
        }

        // Emergency Alert Banner if any open
        if (state.openEmergencyCount > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onNavigateToEmergency() },
                    color = Color(0xFFFEF2F2),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Emergency, contentDescription = null, tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "အရေးပေါ်သွေးလိုအပ်မှု ${state.openEmergencyCount} ခု ရှိနေပါသည်",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF991B1B),
                                fontSize = 14.sp
                            )
                            Text(
                                text = "နှိပ်၍ အသေးစိတ်ကြည့်ရှုပါ",
                                color = Color(0xFFB91C1C),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Blood Group Distribution Chart
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(title = "သွေးအုပ်စုအလိုက် စာရင်းအင်း")
                    val maxCount = (state.bloodGroupCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        BloodGroups.ALL.forEach { bg ->
                            val count = state.bloodGroupCounts[bg] ?: 0
                            val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onFilterByBloodGroup(bg) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                Text(
                                    text = "$count",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .height((90 * fraction).dp)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(if (count > 0) primary else Color(0xFFE5E7EB))
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = bg,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Monthly / Yearly Donation Trend Chart
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(
                        title = "သွေးလှူဒါန်းမှု မှတ်တမ်း Graph",
                        trailing = {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !showYearlyChart,
                                    onClick = { showYearlyChart = false },
                                    label = { Text("လစဉ်", fontSize = 12.sp) }
                                )
                                FilterChip(
                                    selected = showYearlyChart,
                                    onClick = { showYearlyChart = true },
                                    label = { Text("နှစ်စဉ်", fontSize = 12.sp) }
                                )
                            }
                        }
                    )

                    val chartData = if (showYearlyChart) state.yearlyDonationStats else state.monthlyDonationStats
                    if (chartData.isEmpty()) {
                        Text("မှတ်တမ်းမရှိသေးပါ", color = TextSecondary, fontSize = 13.sp)
                    } else {
                        val maxUnits = (chartData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            chartData.forEach { (label, units) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.width(66.dp),
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(14.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(Color(0xFFF1F5F9))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((units.toFloat() / maxUnits).coerceIn(0.12f, 1f))
                                                .height(14.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color(0xFF16A34A))
                                        )
                                    }
                                    Text(
                                        text = "$units လုံး",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.width(46.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (canExport) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onExportDonationsCsv("လစဉ်/နှစ်စဉ် သွေးလှူဒါန်းမှုစာရင်း", null) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("အစီရင်ခံစာ ထုတ်မည်", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 6-Color Status System Legend
        item {
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(title = "အရောင်အလိုက် အခြေအနေစနစ်")
                    DonorStatus.entries.forEach { status ->
                        val count = state.donors.count { it.status == status }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    if (status == DonorStatus.PENDING) onNavigateToApprovals()
                                    else onFilterByStatus(status)
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(status.accentColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = status.labelMm,
                                modifier = Modifier.weight(1f),
                                fontSize = 13.sp
                            )
                            Surface(
                                color = status.containerColor,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "$count ဦး",
                                    color = status.accentColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Admin-only Quick Export Card
        if (canExport) {
            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeader(title = "အချက်အလက် ထုတ်ယူရန် (Export)")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onExportCsv,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D))
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Excel (CSV)", fontSize = 13.sp)
                            }
                            Button(
                                onClick = onExportPdf,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = primary)
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF ဖိုင်", fontSize = 13.sp)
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
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    CleanCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = title,
                fontSize = 12.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
