package com.blooddonor.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.blooddonor.app.config.AppConfig
import com.blooddonor.app.data.export.DataExporter
import com.blooddonor.app.data.model.AdminAccount
import com.blooddonor.app.data.model.AdminRole
import com.blooddonor.app.data.model.AppBackupSnapshot
import com.blooddonor.app.data.model.AuditLog
import com.blooddonor.app.data.model.BloodGroups
import com.blooddonor.app.data.model.DonationDateFilter
import com.blooddonor.app.data.model.DonationRecord
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.data.model.DonorStatus
import com.blooddonor.app.data.model.EmergencyRequest
import com.blooddonor.app.data.model.OrgBranding
import com.blooddonor.app.data.model.RequestStatus
import com.blooddonor.app.data.model.UrgencyLevel
import com.blooddonor.app.data.repository.BloodDonorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.UUID

data class BloodDonorUiState(
    val currentAdmin: AdminAccount? = null,
    val orgBranding: OrgBranding,
    val donors: List<Donor> = emptyList(),
    val donations: List<DonationRecord> = emptyList(),
    val emergencyRequests: List<EmergencyRequest> = emptyList(),
    val admins: List<AdminAccount> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),

    // Search & Filters
    val searchQuery: String = "",
    val selectedBloodGroup: String? = null,
    val selectedTownship: String? = null,
    val selectedStatusFilter: DonorStatus? = null,
    val donationDateFilter: DonationDateFilter = DonationDateFilter.ALL,

    // Multi-selection
    val selectedDonorIds: Set<String> = emptySet(),
    val activeEmergencyForAssignment: String? = null,

    // Sync & Feedback
    val isSyncing: Boolean = false,
    val lastSyncedAt: String = "Local Mode",
    val snackbarMessage: String? = null,
    val loginError: String? = null
) {
    val approvedDonors: List<Donor>
        get() = donors.filter { it.status != DonorStatus.PENDING }

    val pendingDonors: List<Donor>
        get() = donors.filter { it.status == DonorStatus.PENDING }

    val allTownships: List<String>
        get() = donors.map { it.township.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

    val filteredDonors: List<Donor>
        get() = approvedDonors.filter { donor ->
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                donor.donorCode.contains(q, ignoreCase = true) ||
                donor.fullName.contains(q, ignoreCase = true) ||
                donor.phone.contains(q, ignoreCase = true) ||
                donor.township.contains(q, ignoreCase = true) ||
                donor.address.contains(q, ignoreCase = true)

            val matchesBlood = selectedBloodGroup == null || donor.bloodGroup == selectedBloodGroup
            val matchesTownship = selectedTownship == null || donor.township == selectedTownship
            val matchesStatus = selectedStatusFilter == null || donor.status == selectedStatusFilter

            val remaining = BloodDonorRepository.remainingRecoveryDays(donor.lastDonationDate)
            val matchesDate = when (donationDateFilter) {
                DonationDateFilter.ALL -> true
                DonationDateFilter.NEVER_DONATED -> donor.lastDonationDate == null || donor.donationCount == 0
                DonationDateFilter.ELIGIBLE_90_DAYS -> remaining == 0L
                DonationDateFilter.RECENT_90_DAYS -> remaining > 0L
            }

            matchesQuery && matchesBlood && matchesTownship && matchesStatus && matchesDate
        }

    val bloodGroupCounts: Map<String, Int>
        get() = BloodGroups.ALL.associateWith { bg ->
            approvedDonors.count { it.bloodGroup == bg }
        }

    val donatedCount: Int get() = approvedDonors.count { it.status == DonorStatus.DONATED }
    val selectedCount: Int get() = approvedDonors.count { it.status == DonorStatus.SELECTED }
    val openEmergencyCount: Int get() = emergencyRequests.count { it.status == RequestStatus.OPEN || it.status == RequestStatus.IN_PROGRESS }

    val monthlyDonationStats: List<Pair<String, Int>>
        get() = donations
            .groupBy { it.donationDate.take(7) }
            .entries
            .sortedBy { it.key }
            .takeLast(6)
            .map { it.key to it.value.sumOf { r -> r.units } }

    val yearlyDonationStats: List<Pair<String, Int>>
        get() = donations
            .groupBy { it.donationDate.take(4) }
            .entries
            .sortedBy { it.key }
            .map { it.key to it.value.sumOf { r -> r.units } }
}

class BloodDonorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BloodDonorRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(loadInitialUiState())
    val uiState: StateFlow<BloodDonorUiState> = _uiState.asStateFlow()

    init {
        if (AppConfig.isCloudConfigured) {
            syncCloudNow(silent = true)
        }
    }

    private fun loadInitialUiState(): BloodDonorUiState {
        val snap = repository.loadLocalState()
        val savedId = repository.getSavedAdminId()
        val restoredAdmin = savedId?.let { id -> snap.admins.firstOrNull { it.id == id && it.isActive } }
        return BloodDonorUiState(
            currentAdmin = restoredAdmin,
            orgBranding = snap.orgBranding,
            donors = snap.donors,
            donations = snap.donations,
            emergencyRequests = snap.emergencyRequests,
            admins = snap.admins,
            auditLogs = snap.auditLogs,
            lastSyncedAt = if (AppConfig.isCloudConfigured) "Cloud Connected" else "Local Mode (Auto-Saved)"
        )
    }

    private fun persistState() {
        val s = _uiState.value
        repository.saveLocalState(
            AppBackupSnapshot(
                exportedAt = BloodDonorRepository.nowDateTimeString(),
                orgBranding = s.orgBranding,
                donors = s.donors,
                donations = s.donations,
                emergencyRequests = s.emergencyRequests,
                admins = s.admins,
                auditLogs = s.auditLogs
            )
        )
    }

    private fun appendAudit(action: String, targetType: String, targetName: String, details: String) {
        val admin = _uiState.value.currentAdmin
        val log = AuditLog(
            id = UUID.randomUUID().toString(),
            adminName = admin?.fullName ?: "ကိုယ်တိုင်စာရင်းသွင်း",
            adminRole = admin?.role?.labelMm ?: "သွေးလှူရှင်",
            action = action,
            targetType = targetType,
            targetName = targetName,
            details = details,
            timestamp = BloodDonorRepository.nowDateTimeString()
        )
        _uiState.update { it.copy(auditLogs = listOf(log) + it.auditLogs) }
        viewModelScope.launch { repository.pushAuditLogToCloud(log) }
    }

    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }
    fun showMessage(msg: String) = _uiState.update { it.copy(snackbarMessage = msg) }

    // --- Authentication (Separate Admin Login & Supervisor Login) ---
    fun login(email: String, password: String, requiredRole: AdminRole) {
        val matched = _uiState.value.admins.firstOrNull {
            it.email.equals(email.trim(), ignoreCase = true) && it.passwordHash == password && it.isActive
        }
        when {
            matched == null -> {
                _uiState.update { it.copy(loginError = "အီးမေးလ် သို့မဟုတ် စကားဝှက် မှားယွင်းနေပါသည်") }
            }
            matched.role != requiredRole -> {
                val msg = if (requiredRole == AdminRole.ADMIN) {
                    "ဤအကောင့်သည် ကြီးကြပ်သူအကောင့်ဖြစ်ပါသည် — 'ကြီးကြပ်သူ Login' မှ ဝင်ရောက်ပါ"
                } else {
                    "ဤအကောင့်သည် Admin အကောင့်ဖြစ်ပါသည် — 'Admin Login' မှ ဝင်ရောက်ပါ"
                }
                _uiState.update { it.copy(loginError = msg) }
            }
            else -> {
                repository.saveLoggedInAdminId(matched.id)
                _uiState.update { it.copy(currentAdmin = matched, loginError = null) }
                appendAudit("စနစ်ဝင်ရောက်ခြင်း", "ADMIN", matched.fullName, matched.role.labelMm)
                persistState()
                if (AppConfig.isCloudConfigured) syncCloudNow(silent = true)
            }
        }
    }

    fun quickLoginDemo(role: AdminRole) {
        val matched = _uiState.value.admins.firstOrNull { it.role == role && it.isActive }
        if (matched != null) {
            repository.saveLoggedInAdminId(matched.id)
            _uiState.update { it.copy(currentAdmin = matched, loginError = null) }
            appendAudit("စနစ်ဝင်ရောက်ခြင်း", "ADMIN", matched.fullName, matched.role.labelMm)
            persistState()
            if (AppConfig.isCloudConfigured) syncCloudNow(silent = true)
        }
    }

    fun logout() {
        repository.clearLoggedInAdminId()
        _uiState.update { it.copy(currentAdmin = null, selectedDonorIds = emptySet()) }
    }

    // --- Built-in Donor Self-Registration (No Admin Login Required) ---
    fun submitSelfRegisteredDonor(donor: Donor) {
        val created = donor.copy(
            id = UUID.randomUUID().toString(),
            status = DonorStatus.PENDING,
            consentAccepted = true,
            registeredAt = BloodDonorRepository.nowDateString()
        )
        _uiState.update { state ->
            state.copy(
                donors = listOf(created) + state.donors,
                snackbarMessage = "${created.fullName} စာရင်းပေးသွင်းပြီး — အတည်ပြုရန်စာရင်းသို့ ပို့ပြီးပါပြီ"
            )
        }
        appendAudit("သွေးလှူရှင် ကိုယ်တိုင်စာရင်းသွင်းခြင်း", "DONOR", created.fullName, "${created.bloodGroup} • ${created.township}")
        persistState()
        viewModelScope.launch { repository.pushDonorToCloud(created) }
    }

    // --- Search & Filters ---
    fun updateSearchQuery(query: String) = _uiState.update { it.copy(searchQuery = query) }
    fun selectBloodGroupFilter(bg: String?) = _uiState.update { it.copy(selectedBloodGroup = bg) }
    fun selectTownshipFilter(township: String?) = _uiState.update { it.copy(selectedTownship = township) }
    fun selectStatusFilter(status: DonorStatus?) = _uiState.update { it.copy(selectedStatusFilter = status) }
    fun selectDonationDateFilter(filter: DonationDateFilter) = _uiState.update { it.copy(donationDateFilter = filter) }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedBloodGroup = null,
                selectedTownship = null,
                selectedStatusFilter = null,
                donationDateFilter = DonationDateFilter.ALL,
                activeEmergencyForAssignment = null
            )
        }
    }

    fun filterForEmergency(request: EmergencyRequest) {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedBloodGroup = request.bloodGroup,
                selectedTownship = null,
                selectedStatusFilter = DonorStatus.APPROVED,
                donationDateFilter = DonationDateFilter.ALL,
                activeEmergencyForAssignment = request.id
            )
        }
    }

    // --- Multi-Selection ---
    fun toggleDonorSelection(donorId: String) {
        _uiState.update { state ->
            val next = state.selectedDonorIds.toMutableSet()
            if (!next.add(donorId)) next.remove(donorId)
            state.copy(selectedDonorIds = next)
        }
    }

    fun clearDonorSelection() = _uiState.update { it.copy(selectedDonorIds = emptySet()) }

    fun bulkUpdateStatus(newStatus: DonorStatus) {
        val ids = _uiState.value.selectedDonorIds
        if (ids.isEmpty()) return
        val updatedDonors = mutableListOf<Donor>()
        _uiState.update { state ->
            state.copy(
                donors = state.donors.map { d ->
                    if (d.id in ids) {
                        val u = d.copy(status = newStatus)
                        updatedDonors.add(u)
                        u
                    } else d
                },
                selectedDonorIds = emptySet(),
                snackbarMessage = "သွေးလှူရှင် ${ids.size} ဦးအား '${newStatus.shortLabelMm}' အဖြစ် ပြောင်းလဲပြီးပါပြီ"
            )
        }
        appendAudit("အများအပြား အခြေအနေပြောင်းလဲခြင်း", "DONOR", "${ids.size} ဦး", newStatus.labelMm)
        persistState()
        viewModelScope.launch { updatedDonors.forEach { repository.pushDonorToCloud(it) } }
    }

    // --- Donor CRUD & Approval ---
    private fun generateNextDonorCode(existing: List<Donor>): String {
        val maxNum = existing.mapNotNull { d ->
            Regex("^BDV-(\\d+)$", RegexOption.IGNORE_CASE)
                .find(d.donorCode.trim())
                ?.groupValues?.getOrNull(1)?.toIntOrNull()
        }.maxOrNull() ?: 0
        return String.format(java.util.Locale.US, "BDV-%04d", maxNum + 1)
    }

    fun findDuplicates(donor: Donor): List<Donor> =
        BloodDonorRepository.findDuplicates(donor, _uiState.value.donors)

    fun addOrUpdateDonor(donor: Donor, isNew: Boolean) {
        val nextDonor = if (isNew) {
            donor.copy(
                id = UUID.randomUUID().toString(),
                donorCode = donor.donorCode.ifBlank { generateNextDonorCode(_uiState.value.donors) },
                registeredAt = BloodDonorRepository.nowDateString()
            )
        } else donor

        _uiState.update { state ->
            val updatedList = if (isNew) listOf(nextDonor) + state.donors
            else state.donors.map { if (it.id == nextDonor.id) nextDonor else it }
            state.copy(
                donors = updatedList,
                snackbarMessage = if (isNew) "သွေးလှူရှင်အသစ် ထည့်သွင်းပြီးပါပြီ" else "အချက်အလက် ပြင်ဆင်ပြီးပါပြီ"
            )
        }
        appendAudit(
            action = if (isNew) "သွေးလှူရှင်အသစ် ထည့်သွင်းခြင်း" else "သွေးလှူရှင် ပြင်ဆင်ခြင်း",
            targetType = "DONOR",
            targetName = nextDonor.fullName,
            details = "${nextDonor.bloodGroup} • ${nextDonor.township}"
        )
        persistState()
        viewModelScope.launch { repository.pushDonorToCloud(nextDonor) }
    }

    fun approveDonor(donor: Donor) {
        val adminName = _uiState.value.currentAdmin?.fullName ?: "Admin"
        val assignedCode = donor.donorCode.ifBlank { generateNextDonorCode(_uiState.value.donors) }
        val approved = donor.copy(
            donorCode = assignedCode,
            status = DonorStatus.APPROVED,
            approvedBy = adminName
        )
        _uiState.update { state ->
            state.copy(
                donors = state.donors.map { if (it.id == donor.id) approved else it },
                snackbarMessage = "${donor.fullName} အား ပင်မစာရင်းသို့ အတည်ပြုထည့်သွင်းပြီးပါပြီ"
            )
        }
        appendAudit("သွေးလှူရှင် အတည်ပြုခြင်း", "DONOR", donor.fullName, "${donor.bloodGroup} -> အပြာရောင်")
        persistState()
        viewModelScope.launch { repository.pushDonorToCloud(approved) }
    }

    fun rejectDonor(donor: Donor, reason: String) {
        _uiState.update { state ->
            state.copy(
                donors = state.donors.filterNot { it.id == donor.id },
                snackbarMessage = "${donor.fullName} ၏ စာရင်းအား ပယ်ချပြီးပါပြီ"
            )
        }
        appendAudit("သွေးလှူရှင် ပယ်ချခြင်း", "DONOR", donor.fullName, reason.ifBlank { "အချက်အလက်မပြည့်စုံ" })
        persistState()
        viewModelScope.launch { repository.deleteDonorInCloud(donor.id) }
    }

    fun deleteDonor(donor: Donor) {
        if (_uiState.value.currentAdmin?.role?.canDelete != true) {
            showMessage("ဖျက်ပိုင်ခွင့် မရှိပါ (စီမံခန့်ခွဲသူချုပ်သာ ဖျက်နိုင်သည်)")
            return
        }
        _uiState.update { state ->
            state.copy(
                donors = state.donors.filterNot { it.id == donor.id },
                snackbarMessage = "${donor.fullName} အား စာရင်းမှ ဖျက်ပြီးပါပြီ"
            )
        }
        appendAudit("သွေးလှူရှင် ဖျက်ခြင်း", "DONOR", donor.fullName, "${donor.bloodGroup} • ${donor.phone}")
        persistState()
        viewModelScope.launch { repository.deleteDonorInCloud(donor.id) }
    }

    fun updateDonorStatus(donor: Donor, newStatus: DonorStatus) {
        val updated = donor.copy(status = newStatus)
        _uiState.update { state ->
            state.copy(
                donors = state.donors.map { if (it.id == donor.id) updated else it },
                snackbarMessage = "${donor.fullName} အား '${newStatus.shortLabelMm}' အဖြစ် သတ်မှတ်ပြီးပါပြီ"
            )
        }
        appendAudit("အခြေအနေပြောင်းလဲခြင်း", "DONOR", donor.fullName, "${donor.status.shortLabelMm} -> ${newStatus.shortLabelMm}")
        persistState()
        viewModelScope.launch { repository.pushDonorToCloud(updated) }
    }

    // --- Donation History (120-Day Recovery Rule Enforced) ---
    fun recordDonation(
        donor: Donor,
        donationDate: String,
        hospitalName: String,
        location: String,
        units: Int,
        notes: String
    ) {
        val remaining = BloodDonorRepository.remainingRecoveryDays(donor.lastDonationDate)
        if (remaining > 0L) {
            showMessage("${donor.fullName} သည် ရက်ပေါင်း ၁၂၀ မပြည့်သေးပါ ($remaining ရက်လိုသေးသည်)")
            return
        }
        val adminName = _uiState.value.currentAdmin?.fullName ?: "Admin"
        val record = DonationRecord(
            id = UUID.randomUUID().toString(),
            donorId = donor.id,
            donorName = donor.fullName,
            bloodGroup = donor.bloodGroup,
            donationDate = donationDate.ifBlank { BloodDonorRepository.nowDateString() },
            hospitalName = hospitalName,
            location = location,
            units = units.coerceAtLeast(1),
            notes = notes,
            recordedBy = adminName
        )
        val updatedDonor = donor.copy(
            donationCount = donor.donationCount + 1,
            lastDonationDate = record.donationDate,
            status = DonorStatus.DONATED
        )
        _uiState.update { state ->
            state.copy(
                donations = listOf(record) + state.donations,
                donors = state.donors.map { d -> if (d.id == donor.id) updatedDonor else d },
                snackbarMessage = "${donor.fullName} ၏ သွေးလှူဒါန်းမှု မှတ်တမ်းတင်ပြီးပါပြီ"
            )
        }
        appendAudit("သွေးလှူဒါန်းမှု မှတ်တမ်းတင်ခြင်း", "DONATION", donor.fullName, "$hospitalName (${donor.bloodGroup} $units လုံး)")
        persistState()
        viewModelScope.launch {
            repository.pushDonationToCloud(record)
            repository.pushDonorToCloud(updatedDonor)
        }
    }

    // --- Emergency Requests ---
    fun createEmergencyRequest(
        bloodGroup: String,
        unitsNeeded: Int,
        hospitalName: String,
        neededBy: String,
        patientName: String,
        contactPhone: String,
        urgency: UrgencyLevel,
        notes: String
    ) {
        val adminName = _uiState.value.currentAdmin?.fullName ?: "Admin"
        val req = EmergencyRequest(
            id = UUID.randomUUID().toString(),
            bloodGroup = bloodGroup,
            unitsNeeded = unitsNeeded.coerceAtLeast(1),
            unitsFulfilled = 0,
            hospitalName = hospitalName,
            neededBy = neededBy,
            patientName = patientName,
            contactPhone = contactPhone,
            urgency = urgency,
            status = RequestStatus.OPEN,
            notes = notes,
            assignedDonorIds = emptyList(),
            createdBy = adminName,
            createdAt = BloodDonorRepository.nowDateTimeString()
        )
        _uiState.update { state ->
            state.copy(
                emergencyRequests = listOf(req) + state.emergencyRequests,
                snackbarMessage = "အရေးပေါ်သွေးလိုအပ်မှု ($bloodGroup) ထည့်သွင်းပြီးပါပြီ"
            )
        }
        appendAudit("အရေးပေါ်သွေးတောင်းဆိုမှု", "EMERGENCY", "$bloodGroup ($unitsNeeded လုံး)", hospitalName)
        persistState()
        viewModelScope.launch { repository.pushEmergencyToCloud(req) }
    }

    fun assignSelectedDonorsToActiveEmergency() {
        val reqId = _uiState.value.activeEmergencyForAssignment ?: return
        val ids = _uiState.value.selectedDonorIds
        if (ids.isEmpty()) return
        var updatedReq: EmergencyRequest? = null
        val updatedDonors = mutableListOf<Donor>()
        _uiState.update { state ->
            state.copy(
                emergencyRequests = state.emergencyRequests.map { r ->
                    if (r.id == reqId) {
                        val next = r.copy(
                            assignedDonorIds = (r.assignedDonorIds + ids).distinct(),
                            status = if (r.status == RequestStatus.OPEN) RequestStatus.IN_PROGRESS else r.status
                        )
                        updatedReq = next
                        next
                    } else r
                },
                donors = state.donors.map { d ->
                    if (d.id in ids) {
                        val nextD = d.copy(status = DonorStatus.SELECTED)
                        updatedDonors.add(nextD)
                        nextD
                    } else d
                },
                selectedDonorIds = emptySet(),
                activeEmergencyForAssignment = null,
                snackbarMessage = "သွေးလှူရှင် ${ids.size} ဦးအား အရေးပေါ်တောင်းဆိုမှုတွင် တွဲဖက်ပြီးပါပြီ"
            )
        }
        appendAudit("အရေးပေါ်သွေးလှူရှင် တွဲဖက်ခြင်း", "EMERGENCY", "${ids.size} ဦး", "ခရမ်းရောင် (ရွေးချယ်ထားသူ)")
        persistState()
        viewModelScope.launch {
            updatedReq?.let { repository.pushEmergencyToCloud(it) }
            updatedDonors.forEach { repository.pushDonorToCloud(it) }
        }
    }

    fun updateEmergencyStatus(req: EmergencyRequest, newStatus: RequestStatus) {
        val updated = req.copy(
            status = newStatus,
            unitsFulfilled = if (newStatus == RequestStatus.FULFILLED) req.unitsNeeded else req.unitsFulfilled
        )
        _uiState.update { state ->
            state.copy(
                emergencyRequests = state.emergencyRequests.map { r -> if (r.id == req.id) updated else r },
                snackbarMessage = "အရေးပေါ်အခြေအနေအား '${newStatus.labelMm}' ပြောင်းလဲပြီးပါပြီ"
            )
        }
        appendAudit("အရေးပေါ်အခြေအနေ ပြောင်းလဲခြင်း", "EMERGENCY", "${req.bloodGroup} • ${req.hospitalName}", newStatus.labelMm)
        persistState()
        viewModelScope.launch { repository.pushEmergencyToCloud(updated) }
    }

    // --- Admin Management & Branding ---
    fun addAdminAccount(fullName: String, email: String, phone: String, password: String, role: AdminRole) {
        val acc = AdminAccount(
            id = UUID.randomUUID().toString(),
            fullName = fullName,
            email = email.trim(),
            phone = phone.trim(),
            passwordHash = password,
            role = role
        )
        _uiState.update { state ->
            state.copy(
                admins = state.admins + acc,
                snackbarMessage = "တာဝန်ရှိသူအသစ် ($fullName) ထည့်သွင်းပြီးပါပြီ"
            )
        }
        appendAudit("တာဝန်ရှိသူအသစ် ထည့်သွင်းခြင်း", "ADMIN", fullName, role.labelMm)
        persistState()
    }

    fun toggleAdminActive(admin: AdminAccount) {
        _uiState.update { state ->
            state.copy(
                admins = state.admins.map {
                    if (it.id == admin.id) it.copy(isActive = !it.isActive) else it
                }
            )
        }
        appendAudit("တာဝန်ရှိသူ အခြေအနေပြောင်းလဲခြင်း", "ADMIN", admin.fullName, if (admin.isActive) "ပိတ်ထား" else "ဖွင့်ထား")
        persistState()
    }

    fun updateOrgBranding(branding: OrgBranding) {
        _uiState.update { it.copy(orgBranding = branding, snackbarMessage = "အဖွဲ့အစည်း ဆက်တင်များ သိမ်းဆည်းပြီးပါပြီ") }
        appendAudit("အဖွဲ့အစည်း ဆက်တင်ပြင်ဆင်ခြင်း", "SETTINGS", branding.orgName, branding.registrationBaseUrl)
        persistState()
    }

    fun buildRegistrationLink(): String {
        val b = _uiState.value.orgBranding
        val base = b.registrationBaseUrl.trim().ifBlank { AppConfig.DEFAULT_REGISTRATION_URL }
        if (base.isBlank()) return ""
        val encodedOrg = runCatching { URLEncoder.encode(b.orgName, "UTF-8") }.getOrDefault("")
        val sep = if (base.contains("?")) "&" else "?"
        return "${base}${sep}org=$encodedOrg"
    }

    /**
     * Shares a standalone HTML registration form file directly from the Android app (no web hosting required).
     */
    fun shareStandaloneRegistrationForm() {
        val ctx = getApplication<Application>().applicationContext
        val file = DataExporter.exportStandaloneRegistrationHtml(ctx, _uiState.value.orgBranding)
        appendAudit("စာရင်းသွင်း Form ဖိုင် မျှဝေခြင်း", "EXPORT", file.name, "Viber/Telegram မှ ပေးပို့ရန်")
        persistState()
        DataExporter.shareFile(ctx, file, "text/html", "သွေးလှူရှင် စာရင်းသွင်း Form မျှဝေရန်")
    }

    // --- Cloud Sync ---
    fun syncCloudNow(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true) }
            val result = repository.syncWithCloud()
            if (result.isSuccess) {
                val bundle = result.getOrNull()!!
                _uiState.update { state ->
                    state.copy(
                        donors = if (bundle.donors.isNotEmpty()) bundle.donors else state.donors,
                        donations = if (bundle.donations.isNotEmpty()) bundle.donations else state.donations,
                        emergencyRequests = if (bundle.emergencyRequests.isNotEmpty()) bundle.emergencyRequests else state.emergencyRequests,
                        auditLogs = if (bundle.auditLogs.isNotEmpty()) bundle.auditLogs else state.auditLogs,
                        isSyncing = false,
                        lastSyncedAt = "Cloud Synced • ${BloodDonorRepository.nowDateTimeString()}",
                        snackbarMessage = if (silent) state.snackbarMessage else "Cloud Database နှင့် Sync ပြုလုပ်ပြီးပါပြီ"
                    )
                }
                persistState()
            } else {
                _uiState.update { state ->
                    state.copy(
                        isSyncing = false,
                        snackbarMessage = if (silent) state.snackbarMessage else "Cloud ချိတ်ဆက်မှု စစ်ဆေးပါ (Local ဒေတာဖြင့် အသုံးပြုနိုင်ပါသည်)"
                    )
                }
            }
        }
    }

    // --- Exports & Backup ---
    fun exportDonorsCsv(bloodGroup: String? = null) {
        val ctx = getApplication<Application>().applicationContext
        val list = if (bloodGroup == null) _uiState.value.approvedDonors
        else _uiState.value.approvedDonors.filter { it.bloodGroup == bloodGroup }
        val file = DataExporter.exportDonorsToExcelCsv(ctx, list, bloodGroup)
        appendAudit("Excel/CSV ထုတ်ယူခြင်း", "EXPORT", bloodGroup ?: "အားလုံး", "${list.size} ဦး")
        persistState()
        DataExporter.shareFile(ctx, file, "text/csv", "Excel (CSV) ဖိုင် မျှဝေရန်")
    }

    fun exportDonorsPdf(bloodGroup: String? = null) {
        val ctx = getApplication<Application>().applicationContext
        val list = if (bloodGroup == null) _uiState.value.approvedDonors
        else _uiState.value.approvedDonors.filter { it.bloodGroup == bloodGroup }
        val subtitle = if (bloodGroup == null) "သွေးလှူရှင်စာရင်း (အားလုံး)" else "သွေးအုပ်စု ($bloodGroup) သွေးလှူရှင်စာရင်း"
        val file = DataExporter.exportDonorsToPdf(ctx, _uiState.value.orgBranding, list, subtitle)
        appendAudit("PDF အစီရင်ခံစာ ထုတ်ယူခြင်း", "EXPORT", bloodGroup ?: "အားလုံး", "${list.size} ဦး")
        persistState()
        DataExporter.shareFile(ctx, file, "application/pdf", "PDF အစီရင်ခံစာ မျှဝေရန်")
    }

    fun exportDonationsReportCsv(periodLabel: String, yearFilter: String? = null) {
        val ctx = getApplication<Application>().applicationContext
        val list = if (yearFilter == null) _uiState.value.donations
        else _uiState.value.donations.filter { it.donationDate.startsWith(yearFilter) }
        val file = DataExporter.exportDonationsToExcelCsv(ctx, list, periodLabel)
        appendAudit("သွေးလှူဒါန်းမှုအစီရင်ခံစာ ထုတ်ယူခြင်း", "EXPORT", periodLabel, "${list.size} ကြိမ်")
        persistState()
        DataExporter.shareFile(ctx, file, "text/csv", "သွေးလှူဒါန်းမှု အစီရင်ခံစာ မျှဝေရန်")
    }

    fun createLocalBackupAndShare() {
        val ctx = getApplication<Application>().applicationContext
        val s = _uiState.value
        val snapshot = AppBackupSnapshot(
            exportedAt = BloodDonorRepository.nowDateTimeString(),
            orgBranding = s.orgBranding,
            donors = s.donors,
            donations = s.donations,
            emergencyRequests = s.emergencyRequests,
            admins = s.admins,
            auditLogs = s.auditLogs
        )
        val file = DataExporter.exportBackupJson(ctx, snapshot)
        appendAudit("Database Backup သိမ်းဆည်းခြင်း", "EXPORT", file.name, "${s.donors.size} ဦး")
        persistState()
        DataExporter.shareFile(ctx, file, "application/json", "Backup ဖိုင် သိမ်းဆည်း/မျှဝေရန်")
    }
}
