package com.blooddonor.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blooddonor.app.ui.BloodDonorMainScreen
import com.blooddonor.app.ui.screens.LoginScreen
import com.blooddonor.app.ui.theme.BloodDonorTheme
import com.blooddonor.app.viewmodel.BloodDonorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BloodDonorViewModel = viewModel()
            val state by viewModel.uiState.collectAsState()

            BloodDonorTheme(accentColorHex = state.orgBranding.accentColorHex) {
                if (state.currentAdmin == null) {
                    LoginScreen(
                        branding = state.orgBranding,
                        errorMessage = state.loginError,
                        onLogin = { email, pass, role -> viewModel.login(email, pass, role) }
                    )
                } else {
                    BloodDonorMainScreen(viewModel = viewModel)
                }
            }
        }
    }
}
