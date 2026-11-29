package com.blooddonor.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blooddonor.app.data.model.BloodGroups
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.data.model.DonorStatus
import com.blooddonor.app.data.model.OrgBranding
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.components.MedicalDisclaimerBanner
import com.blooddonor.app.ui.theme.BorderSubtle
import com.blooddonor.app.ui.theme.SurfaceCanvas
import com.blooddonor.app.ui.theme.TextSecondary

/**
 * Built-in Donor Self-Registration Screen (Login မလိုဘဲ App အတွင်းမှ တိုက်ရိုက်စာရင်းပေးသွင်းနိုင်သည်).
 * Submits directly to the Admin Approval Queue with PENDING (Yellow) status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DonorRegistrationScreen(
    branding: OrgBranding,
    onSubmitDonor: (Donor) -> Unit,
    onBack: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("ကျား") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var phone by remember { mutableStateOf("") }
    var township by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var lastDate by remember { mutableStateOf("") }
    var donationCount by remember { mutableStateOf("0") }
    var healthNotes by remember { mutableStateOf("") }
    var consentAccepted by remember { mutableStateOf(false) }

    var errorText by remember { mutableStateOf<String?>(null) }
    var submittedSuccessfully by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = SurfaceCanvas,
        topBar = {
            TopAppBar(
                title = { Text("သွေးလှူရှင် စာရင်းပေးသွင်းရန်", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "နောက်သို့")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (submittedSuccessfully) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDCFCE7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Text(
                            text = "စာရင်းပေးသွင်းမှု အောင်မြင်ပါသည်",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "သင်၏အချက်အလက်များကို တာဝန်ရှိသူ (Admin) ထံသို့ အလိုအလျောက် ပေးပို့ပြီးဖြစ်ပါသည်။ Admin မှ အတည်ပြုပြီးနောက် ပင်မစာရင်းသို့ ထည့်သွင်းပေးပါမည်။",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            color = DonorStatus.PENDING.containerColor,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "အခြေအနေ: အဝါရောင် — ${DonorStatus.PENDING.labelMm}",
                                color = DonorStatus.PENDING.accentColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                fullName = ""
                                age = ""
                                weight = ""
                                phone = ""
                                township = ""
                                address = ""
                                lastDate = ""
                                donationCount = "0"
                                healthNotes = ""
                                consentAccepted = false
                                errorText = null
                                submittedSuccessfully = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("နောက်ထပ် စာရင်းပေးသွင်းမည်")
                        }
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("ပင်မစာမျက်နှာသို့ ပြန်သွားမည်")
                        }
                    }
                }
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = primary
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(branding.orgName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            text = "အချက်အလက်များ ဖြည့်သွင်းပြီးပါက Admin အတည်ပြုစာရင်းသို့ အလိုအလျောက် ပေးပို့ပါမည်",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("၁။ ကိုယ်ရေးအချက်အလက်များ", fontWeight = FontWeight.Bold, color = primary, fontSize = 14.sp)

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("အမည်အပြည့်အစုံ *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = age,
                                onValueChange = { age = it.filter(Char::isDigit) },
                                label = { Text("အသက် (၁၈-၆၅) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = weight,
                                onValueChange = { weight = it.filter(Char::isDigit) },
                                label = { Text("အလေးချိန် (ပေါင်)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("ကျား / မ *", fontSize = 12.sp, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ကျား", "မ", "အခြား").forEach { g ->
                                FilterChip(
                                    selected = gender == g,
                                    onClick = { gender = g },
                                    label = { Text(g) }
                                )
                            }
                        }

                        Text("သွေးအုပ်စု ရွေးချယ်ပါ *", fontSize = 12.sp, color = TextSecondary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BloodGroups.ALL) { bg ->
                                FilterChip(
                                    selected = bloodGroup == bg,
                                    onClick = { bloodGroup = bg },
                                    label = { Text(bg, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                CleanCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("၂။ ဆက်သွယ်ရန်နှင့် သွေးလှူဒါန်းမှုမှတ်တမ်း", fontWeight = FontWeight.Bold, color = primary, fontSize = 14.sp)

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("ဖုန်းနံပါတ် *") },
                            placeholder = { Text("09-xxxxxxxxx") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = township,
                            onValueChange = { township = it },
                            label = { Text("မြို့နယ် / နေရပ်ဒေသ *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("နေရပ်လိပ်စာ အပြည့်အစုံ *") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = lastDate,
                                onValueChange = { lastDate = it },
                                label = { Text("နောက်ဆုံးလှူရက်စွဲ") },
                                placeholder = { Text("2026-06-15") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1.3f)
                            )
                            OutlinedTextField(
                                value = donationCount,
                                onValueChange = { donationCount = it.filter(Char::isDigit) },
                                label = { Text("လှူပြီးအကြိမ်") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = healthNotes,
                            onValueChange = { healthNotes = it },
                            label = { Text("အခြားမှတ်ချက် (ရှိပါက)") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Checkbox(
                            checked = consentAccepted,
                            onCheckedChange = { consentAccepted = it }
                        )
                        Text(
                            text = "ကျွန်ုပ်၏ ကိုယ်ရေးအချက်အလက်များကို သွေးလှူဒါန်းရေး လုပ်ငန်းစဉ်များအတွက် ခွင့်ပြုချက်ရှိသော တာဝန်ရှိသူ (Admin) များမှ သိမ်းဆည်းအသုံးပြုခွင့်ကို သဘောတူပါသည်။ *",
                            fontSize = 12.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            item { MedicalDisclaimerBanner() }

            if (!errorText.isNullOrBlank()) {
                item {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText!!,
                            color = Color(0xFFB91C1C),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val ageInt = age.toIntOrNull()
                        val phoneDigits = phone.filter(Char::isDigit)
                        errorText = when {
                            fullName.trim().length < 2 -> "ကျေးဇူးပြု၍ အမည်အပြည့်အစုံ ဖြည့်သွင်းပါ။"
                            ageInt == null || ageInt !in 18..65 -> "အသက်သည် ၁၈ နှစ်မှ ၆၅ နှစ်အတွင်း ဖြစ်ရပါမည်။"
                            phoneDigits.length < 7 -> "မှန်ကန်သော ဖုန်းနံပါတ် ဖြည့်သွင်းပါ။"
                            township.isBlank() || address.isBlank() -> "မြို့နယ်နှင့် နေရပ်လိပ်စာ ဖြည့်သွင်းပါ။"
                            !consentAccepted -> "ကိုယ်ရေးအချက်အလက် သဘောတူညီချက်ကို အမှန်ခြစ်ပေးပါ။"
                            else -> null
                        }
                        if (errorText == null) {
                            onSubmitDonor(
                                Donor(
                                    id = "",
                                    fullName = fullName.trim(),
                                    age = ageInt!!,
                                    gender = gender,
                                    bloodGroup = bloodGroup,
                                    phone = phone.trim(),
                                    township = township.trim(),
                                    address = address.trim(),
                                    weightLbs = weight.toIntOrNull() ?: 120,
                                    lastDonationDate = lastDate.trim().ifBlank { null },
                                    donationCount = donationCount.toIntOrNull() ?: 0,
                                    status = DonorStatus.PENDING,
                                    healthNotes = healthNotes.trim(),
                                    consentAccepted = true,
                                    registeredVia = "ANDROID_SELF_FORM"
                                )
                            )
                            submittedSuccessfully = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primary)
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("စာရင်းပေးသွင်းမည်", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
