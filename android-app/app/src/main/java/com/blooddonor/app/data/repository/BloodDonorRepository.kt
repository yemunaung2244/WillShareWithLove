package com.blooddonor.app.data.repository

import android.content.Context
import com.blooddonor.app.config.AppConfig
import com.blooddonor.app.data.local.SampleData
import com.blooddonor.app.data.model.AppBackupSnapshot
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.data.remote.SupabaseApiClient
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class BloodDonorRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
    }
    private val stateFile = File(context.filesDir, "willsharewithlove_state_v4.json")
    private val authPrefs = context.getSharedPreferences("willsharewithlove_auth", Context.MODE_PRIVATE)
    private val cloudClient = SupabaseApiClient()

    fun getSavedAdminId(): String? = authPrefs.getString("logged_in_admin_id", null)

    fun saveLoggedInAdminId(adminId: String) {
        authPrefs.edit().putString("logged_in_admin_id", adminId).apply()
    }

    fun clearLoggedInAdminId() {
        authPrefs.edit().remove("logged_in_admin_id").apply()
    }

    fun loadLocalState(): AppBackupSnapshot {
        if (stateFile.exists()) {
            runCatching {
                return json.decodeFromString<AppBackupSnapshot>(stateFile.readText(Charsets.UTF_8))
            }
        }
        return AppBackupSnapshot(
            exportedAt = nowDateTimeString(),
            orgBranding = SampleData.defaultBranding,
            donors = SampleData.sampleDonors,
            donations = SampleData.sampleDonations,
            emergencyRequests = SampleData.sampleEmergencyRequests,
            admins = SampleData.sampleAdmins,
            auditLogs = SampleData.sampleAuditLogs
        )
    }

    fun saveLocalState(snapshot: AppBackupSnapshot) {
        runCatching {
            stateFile.writeText(json.encodeToString(snapshot), Charsets.UTF_8)
        }
    }

    suspend fun syncWithCloud() = cloudClient.fetchAllCloudData()

    suspend fun pushDonorToCloud(donor: Donor): Result<Unit> = cloudClient.upsertDonor(donor)

    suspend fun deleteDonorInCloud(donorId: String): Result<Unit> = cloudClient.softDeleteDonor(donorId)

    suspend fun pushDonationToCloud(record: com.blooddonor.app.data.model.DonationRecord): Result<Unit> =
        cloudClient.insertDonation(record)

    suspend fun pushEmergencyToCloud(req: com.blooddonor.app.data.model.EmergencyRequest): Result<Unit> =
        cloudClient.upsertEmergencyRequest(req)

    suspend fun pushAuditLogToCloud(log: com.blooddonor.app.data.model.AuditLog): Result<Unit> =
        cloudClient.insertAuditLog(log)

    companion object {
        fun nowDateString(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun nowDateTimeString(): String =
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        fun normalizePhone(phone: String): String =
            phone.filter { it.isDigit() }

        /**
         * Detects potential duplicate donors by matching phone number or matching (name + blood group).
         */
        fun findDuplicates(target: Donor, allDonors: List<Donor>): List<Donor> {
            val targetPhone = normalizePhone(target.phone)
            return allDonors.filter { other ->
                other.id != target.id && (
                    (targetPhone.length >= 7 && normalizePhone(other.phone) == targetPhone) ||
                        (other.fullName.trim().equals(target.fullName.trim(), ignoreCase = true) &&
                            other.bloodGroup == target.bloodGroup)
                    )
            }
        }

        const val DONATION_RECOVERY_DAYS = 120L

        /**
         * Returns days elapsed since last donation date (yyyy-MM-dd), or null if never donated.
         */
        fun daysSinceDonation(lastDate: String?): Long? {
            if (lastDate.isNullOrBlank()) return null
            return runCatching {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val past = sdf.parse(lastDate) ?: return null
                val diffMs = Date().time - past.time
                TimeUnit.MILLISECONDS.toDays(diffMs).coerceAtLeast(0)
            }.getOrNull()
        }

        /**
         * Returns remaining days until 120-day recovery is complete (0 means eligible to donate).
         */
        fun remainingRecoveryDays(lastDate: String?): Long {
            val elapsed = daysSinceDonation(lastDate) ?: return 0L
            return (DONATION_RECOVERY_DAYS - elapsed).coerceAtLeast(0L)
        }

        fun isEligibleToDonate(lastDate: String?): Boolean = remainingRecoveryDays(lastDate) == 0L

        /**
         * Human-readable elapsed time in Burmese (e.g., "လွန်ခဲ့သော ၄ လ ၁၂ ရက်").
         */
        fun formatElapsedMm(lastDate: String?): String {
            val days = daysSinceDonation(lastDate) ?: return "မလှူဒါန်းရသေးပါ"
            if (days == 0L) return "ယနေ့"
            val months = days / 30
            val remDays = days % 30
            return when {
                months >= 12 -> {
                    val years = months / 12
                    val remMonths = months % 12
                    if (remMonths > 0) "လွန်ခဲ့သော $years နှစ် $remMonths လ" else "လွန်ခဲ့သော $years နှစ်"
                }
                months > 0 -> {
                    if (remDays > 0) "လွန်ခဲ့သော $months လ $remDays ရက်" else "လွန်ခဲ့သော $months လ"
                }
                else -> "လွန်ခဲ့သော $days ရက်"
            }
        }
    }
}
