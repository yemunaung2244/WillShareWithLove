package com.blooddonor.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blooddonor.app.R
import com.blooddonor.app.config.AppConfig
import com.blooddonor.app.data.model.AdminRole
import com.blooddonor.app.data.model.OrgBranding
import com.blooddonor.app.ui.components.CleanCard
import com.blooddonor.app.ui.components.MedicalDisclaimerBanner
import com.blooddonor.app.ui.theme.SurfaceCanvas
import com.blooddonor.app.ui.theme.TextSecondary

@Composable
fun LoginScreen(
    branding: OrgBranding,
    errorMessage: String?,
    onLogin: (String, String, AdminRole) -> Unit
) {
    var selectedLoginRole by remember { mutableStateOf(AdminRole.ADMIN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val primary = MaterialTheme.colorScheme.primary
    val supervisorBlue = Color(0xFF1D4ED8)
    val activeAccent = if (selectedLoginRole == AdminRole.ADMIN) primary else supervisorBlue

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(activeAccent.copy(alpha = 0.08f), SurfaceCanvas, SurfaceCanvas)
                )
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // WillShareWithLove App Logo
            Surface(
                modifier = Modifier.size(88.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_app_logo),
                        contentDescription = AppConfig.APP_NAME,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = branding.orgName,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = AppConfig.APP_NAME,
                    style = MaterialTheme.typography.bodyMedium,
                    color = primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Separate Admin Login vs Supervisor Login Card
            CleanCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LoginRoleTab(
                                title = "Admin Login",
                                selected = selectedLoginRole == AdminRole.ADMIN,
                                activeColor = primary,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedLoginRole = AdminRole.ADMIN }
                            )
                            LoginRoleTab(
                                title = "ကြီးကြပ်သူ Login",
                                selected = selectedLoginRole == AdminRole.SUPERVISOR,
                                activeColor = supervisorBlue,
                                modifier = Modifier.weight(1f),
                                onClick = { selectedLoginRole = AdminRole.SUPERVISOR }
                            )
                        }
                    }

                    Surface(
                        color = activeAccent.copy(alpha = 0.09f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (selectedLoginRole == AdminRole.ADMIN) {
                                    Icons.Rounded.AdminPanelSettings
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = null,
                                tint = activeAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (selectedLoginRole == AdminRole.ADMIN) {
                                    "Admin — စနစ်တစ်ခုလုံး စီမံခန့်ခွဲရန်"
                                } else {
                                    "ကြီးကြပ်သူ — အချက်အလက်များ ကြည့်ရှုရန်သီးသန့်"
                                },
                                color = activeAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("အီးမေးလ်") },
                        placeholder = {
                            Text(
                                if (selectedLoginRole == AdminRole.ADMIN) {
                                    "admin@willsharewithlove.mm"
                                } else {
                                    "supervisor@willsharewithlove.mm"
                                }
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("စကားဝှက်") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                color = Color(0xFFB91C1C),
                                fontSize = 13.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onLogin(email, password, selectedLoginRole) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = activeAccent)
                    ) {
                        Text(
                            text = if (selectedLoginRole == AdminRole.ADMIN) {
                                "Admin အဖြစ် ဝင်ရောက်မည်"
                            } else {
                                "ကြီးကြပ်သူအဖြစ် ဝင်ရောက်မည်"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }

            MedicalDisclaimerBanner()
        }
    }
}

@Composable
private fun LoginRoleTab(
    title: String,
    selected: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        color = if (selected) activeColor else Color.Transparent,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = title,
            color = if (selected) Color.White else TextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        )
    }
}
