package com.blooddonor.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blooddonor.app.data.model.AdminRole
import com.blooddonor.app.ui.screens.AdminSettingsScreen
import com.blooddonor.app.ui.screens.ApprovalScreen
import com.blooddonor.app.ui.screens.DashboardScreen
import com.blooddonor.app.ui.screens.DonorDetailScreen
import com.blooddonor.app.ui.screens.DonorsScreen
import com.blooddonor.app.ui.screens.EmergencyScreen
import com.blooddonor.app.ui.theme.CardWhite
import com.blooddonor.app.ui.theme.SurfaceCanvas
import com.blooddonor.app.viewmodel.BloodDonorViewModel

private enum class AppTab(val labelMm: String, val icon: ImageVector) {
    DASHBOARD("ပင်မ", Icons.Rounded.Dashboard),
    DONORS("သွေးလှူရှင်", Icons.Rounded.Groups),
    APPROVALS("အတည်ပြု", Icons.Rounded.FactCheck),
    EMERGENCY("အရေးပေါ်", Icons.Rounded.Emergency),
    SETTINGS("စီမံရန်", Icons.Rounded.AdminPanelSettings)
}

@Composable
fun BloodDonorMainScreen(viewModel: BloodDonorViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var selectedDetailDonorId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val detailDonor = selectedDetailDonorId?.let { id -> state.donors.firstOrNull { it.id == id } }
    if (detailDonor != null) {
        DonorDetailScreen(
            donor = detailDonor,
            history = state.donations.filter { it.donorId == detailDonor.id },
            adminRole = state.currentAdmin?.role ?: AdminRole.SUPERVISOR,
            onBack = { selectedDetailDonorId = null },
            onUpdateStatus = { newStatus -> viewModel.updateDonorStatus(detailDonor, newStatus) },
            onUpdateDonor = { updated -> viewModel.addOrUpdateDonor(updated, isNew = false) },
            onDeleteDonor = {
                viewModel.deleteDonor(detailDonor)
                selectedDetailDonorId = null
            },
            onRecordDonation = { date, hospital, location, units, notes ->
                viewModel.recordDonation(detailDonor, date, hospital, location, units, notes)
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 600.dp

        val tabContent: @Composable (Modifier) -> Unit = { contentModifier ->
            Box(modifier = contentModifier) {
                when (activeTab) {
                    AppTab.DASHBOARD -> DashboardScreen(
                        state = state,
                        registrationLink = viewModel.buildRegistrationLink(),
                        onSyncClick = { viewModel.syncCloudNow() },
                        onShareRegistrationFormFile = { viewModel.shareStandaloneRegistrationForm() },
                        onNavigateToApprovals = { activeTab = AppTab.APPROVALS },
                        onNavigateToEmergency = { activeTab = AppTab.EMERGENCY },
                        onFilterByStatus = { st ->
                            viewModel.resetFilters()
                            viewModel.selectStatusFilter(st)
                            activeTab = AppTab.DONORS
                        },
                        onFilterByBloodGroup = { bg ->
                            viewModel.resetFilters()
                            viewModel.selectBloodGroupFilter(bg)
                            activeTab = AppTab.DONORS
                        },
                        onExportCsv = { viewModel.exportDonorsCsv(null) },
                        onExportPdf = { viewModel.exportDonorsPdf(null) },
                        onExportDonationsCsv = { label, yr -> viewModel.exportDonationsReportCsv(label, yr) }
                    )

                    AppTab.DONORS -> DonorsScreen(
                        state = state,
                        onSearchChange = viewModel::updateSearchQuery,
                        onBloodGroupSelect = viewModel::selectBloodGroupFilter,
                        onTownshipSelect = viewModel::selectTownshipFilter,
                        onStatusFilterSelect = viewModel::selectStatusFilter,
                        onDonationDateFilterSelect = viewModel::selectDonationDateFilter,
                        onResetFilters = viewModel::resetFilters,
                        onToggleSelectDonor = viewModel::toggleDonorSelection,
                        onClearSelection = viewModel::clearDonorSelection,
                        onBulkStatusChange = viewModel::bulkUpdateStatus,
                        onAssignToEmergency = viewModel::assignSelectedDonorsToActiveEmergency,
                        onOpenDonorDetail = { donor -> selectedDetailDonorId = donor.id },
                        onChangeSingleStatus = viewModel::updateDonorStatus,
                        onAddDonor = { newDonor -> viewModel.addOrUpdateDonor(newDonor, isNew = true) },
                        onEditDonor = { updated -> viewModel.addOrUpdateDonor(updated, isNew = false) },
                        onDeleteDonor = viewModel::deleteDonor,
                        onDonateToday = { donor, hospital, notes ->
                            viewModel.recordDonation(
                                donor = donor,
                                donationDate = com.blooddonor.app.data.repository.BloodDonorRepository.nowDateString(),
                                hospitalName = hospital,
                                location = donor.township,
                                units = 1,
                                notes = notes
                            )
                        },
                        onExportFilteredCsv = viewModel::exportDonorsCsv
                    )

                    AppTab.APPROVALS -> ApprovalScreen(
                        pendingDonors = state.pendingDonors,
                        canApprove = state.currentAdmin?.role?.canApprove == true,
                        findDuplicates = viewModel::findDuplicates,
                        onApprove = viewModel::approveDonor,
                        onReject = viewModel::rejectDonor,
                        onEditBeforeApprove = { updated -> viewModel.addOrUpdateDonor(updated, isNew = false) }
                    )

                    AppTab.EMERGENCY -> EmergencyScreen(
                        requests = state.emergencyRequests,
                        canManage = state.currentAdmin?.role?.canEdit == true,
                        onFindMatchingDonors = { req ->
                            viewModel.filterForEmergency(req)
                            activeTab = AppTab.DONORS
                        },
                        onUpdateStatus = viewModel::updateEmergencyStatus,
                        onCreateRequest = viewModel::createEmergencyRequest
                    )

                    AppTab.SETTINGS -> AdminSettingsScreen(
                        state = state,
                        onExportDonorsCsv = viewModel::exportDonorsCsv,
                        onExportDonorsPdf = viewModel::exportDonorsPdf,
                        onExportDonationsCsv = viewModel::exportDonationsReportCsv,
                        onBackupJson = viewModel::createLocalBackupAndShare,
                        onAddAdmin = viewModel::addAdminAccount,
                        onToggleAdminActive = viewModel::toggleAdminActive,
                        onSaveBranding = viewModel::updateOrgBranding,
                        onLogout = viewModel::logout
                    )
                }
            }
        }

        if (isTablet) {
            Scaffold(
                containerColor = SurfaceCanvas,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(containerColor = CardWhite, modifier = Modifier.fillMaxHeight()) {
                        AppTab.entries.forEach { tab ->
                            val badgeCount = when (tab) {
                                AppTab.APPROVALS -> state.pendingDonors.size
                                AppTab.EMERGENCY -> state.openEmergencyCount
                                else -> 0
                            }
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { TabIconWithBadge(tab.icon, badgeCount) },
                                label = { Text(tab.labelMm, fontSize = 11.sp) }
                            )
                        }
                    }
                    tabContent(Modifier.weight(1f).fillMaxHeight())
                }
            }
        } else {
            Scaffold(
                containerColor = SurfaceCanvas,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(containerColor = CardWhite, tonalElevation = 2.dp) {
                        AppTab.entries.forEach { tab ->
                            val badgeCount = when (tab) {
                                AppTab.APPROVALS -> state.pendingDonors.size
                                AppTab.EMERGENCY -> state.openEmergencyCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { TabIconWithBadge(tab.icon, badgeCount) },
                                label = { Text(tab.labelMm, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                tabContent(Modifier.fillMaxSize().padding(innerPadding))
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(icon: ImageVector, count: Int) {
    if (count > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                    Text(text = if (count > 99) "99+" else "$count", fontSize = 10.sp)
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = null)
        }
    } else {
        Icon(imageVector = icon, contentDescription = null)
    }
}
