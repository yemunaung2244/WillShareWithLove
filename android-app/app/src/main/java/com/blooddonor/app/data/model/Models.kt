package com.blooddonor.app.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

/**
 * 6-Color Status System (သွေးလှူရှင် အခြေအနေသတ်မှတ်ခြင်းစနစ်)
 */
@Serializable
enum class DonorStatus(
    val labelMm: String,
    val shortLabelMm: String,
    val colorHex: Long,
    val bgColorHex: Long
) {
    PENDING(
        labelMm = "အတည်ပြုရန် စောင့်ဆိုင်းနေသူ",
        shortLabelMm = "စောင့်ဆိုင်းဆဲ",
        colorHex = 0xFFD97706, // အဝါရောင်
        bgColorHex = 0xFFFEF3C7
    ),
    APPROVED(
        labelMm = "အတည်ပြုပြီးသော သွေးလှူရှင်",
        shortLabelMm = "အတည်ပြုပြီး",
        colorHex = 0xFF2563EB, // အပြာရောင်
        bgColorHex = 0xFFDBEAFE
    ),
    SELECTED(
        labelMm = "သွေးလှူဒါန်းရန် ရွေးချယ်ထားသူ",
        shortLabelMm = "ရွေးချယ်ထားသူ",
        colorHex = 0xFF7C3AED, // ခရမ်းရောင်
        bgColorHex = 0xFFEDE9FE
    ),
    DONATED(
        labelMm = "သွေးလှူဒါန်းပြီးသူ",
        shortLabelMm = "လှူဒါန်းပြီး",
        colorHex = 0xFF16A34A, // အစိမ်းရောင်
        bgColorHex = 0xFFDCFCE7
    ),
    UNAVAILABLE(
        labelMm = "လတ်တလော သွေးလှူဒါန်းရန် အဆင်မပြေသူ",
        shortLabelMm = "အဆင်မပြေသေး",
        colorHex = 0xFFDC2626, // အနီရောင်
        bgColorHex = 0xFFFEE2E2
    ),
    PAUSED(
        labelMm = "ယာယီရပ်နားထားသူ",
        shortLabelMm = "ယာယီရပ်နား",
        colorHex = 0xFF4B5563, // မီးခိုးရောင်
        bgColorHex = 0xFFF3F4F6
    );

    val accentColor: Color get() = Color(colorHex)
    val containerColor: Color get() = Color(bgColorHex)
}

@Serializable
enum class AdminRole(
    val labelMm: String,
    val canManageAdmins: Boolean,
    val canDelete: Boolean,
    val canApprove: Boolean,
    val canEdit: Boolean,
    val canExport: Boolean
) {
    ADMIN(
        labelMm = "Admin (စီမံခန့်ခွဲသူ)",
        canManageAdmins = true,
        canDelete = true,
        canApprove = true,
        canEdit = true,
        canExport = true
    ),
    SUPERVISOR(
        labelMm = "ကြီးကြပ်သူ (ကြည့်ရှုရန်သီးသန့်)",
        canManageAdmins = false,
        canDelete = false,
        canApprove = false,
        canEdit = false,
        canExport = false
    )
}

@Serializable
enum class RequestStatus(val labelMm: String, val colorHex: Long, val bgHex: Long) {
    OPEN("လိုအပ်နေဆဲ", 0xFFDC2626, 0xFFFEE2E2),
    IN_PROGRESS("ဆက်သွယ်နေဆဲ", 0xFFD97706, 0xFFFEF3C7),
    FULFILLED("ဖြည့်ဆည်းပြီးစီး", 0xFF16A34A, 0xFFDCFCE7),
    CANCELLED("ပယ်ဖျက်ပြီး", 0xFF6B7280, 0xFFF3F4F6);

    val accentColor: Color get() = Color(colorHex)
    val containerColor: Color get() = Color(bgHex)
}

@Serializable
enum class UrgencyLevel(val labelMm: String, val colorHex: Long) {
    CRITICAL("အလွန်အရေးပေါ်", 0xFFB91C1C),
    HIGH("အရေးပေါ်", 0xFFEA580C),
    NORMAL("ပုံမှန်", 0xFF2563EB);

    val accentColor: Color get() = Color(colorHex)
}

@Serializable
data class Donor(
    val id: String,
    val donorCode: String = "", // BDV-0001, BDV-0002, ...
    val fullName: String,
    val age: Int,
    val gender: String, // "ကျား", "မ", "အခြား"
    val bloodGroup: String, // A+, A-, B+, B-, AB+, AB-, O+, O-
    val phone: String,
    val township: String,
    val address: String,
    val weightLbs: Int = 120,
    val lastDonationDate: String? = null, // yyyy-MM-dd
    val donationCount: Int = 0,
    val status: DonorStatus = DonorStatus.PENDING,
    val healthNotes: String = "",
    val consentAccepted: Boolean = true,
    val registeredVia: String = "WEB_LINK", // WEB_LINK or ADMIN_APP
    val registeredAt: String = "",
    val approvedBy: String? = null
)

@Serializable
data class DonationRecord(
    val id: String,
    val donorId: String,
    val donorName: String,
    val bloodGroup: String,
    val donationDate: String, // yyyy-MM-dd
    val hospitalName: String,
    val location: String,
    val units: Int = 1,
    val notes: String = "",
    val recordedBy: String
)

@Serializable
data class EmergencyRequest(
    val id: String,
    val bloodGroup: String,
    val unitsNeeded: Int,
    val unitsFulfilled: Int = 0,
    val hospitalName: String,
    val neededBy: String,
    val patientName: String = "",
    val contactPhone: String,
    val urgency: UrgencyLevel = UrgencyLevel.HIGH,
    val status: RequestStatus = RequestStatus.OPEN,
    val notes: String = "",
    val assignedDonorIds: List<String> = emptyList(),
    val createdBy: String,
    val createdAt: String
)

@Serializable
data class AdminAccount(
    val id: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val passwordHash: String, // Demo local auth; Supabase Auth used in cloud mode
    val role: AdminRole,
    val isActive: Boolean = true
)

@Serializable
data class AuditLog(
    val id: String,
    val adminName: String,
    val adminRole: String,
    val action: String,
    val targetType: String,
    val targetName: String,
    val details: String,
    val timestamp: String
)

@Serializable
data class OrgBranding(
    val orgName: String,
    val orgSubtitle: String,
    val accentColorHex: Long = 0xFFC81E3A,
    val registrationBaseUrl: String,
    val hotline: String
)

@Serializable
data class AppBackupSnapshot(
    val exportedAt: String,
    val orgBranding: OrgBranding,
    val donors: List<Donor>,
    val donations: List<DonationRecord>,
    val emergencyRequests: List<EmergencyRequest>,
    val admins: List<AdminAccount>,
    val auditLogs: List<AuditLog>
)

object BloodGroups {
    val ALL = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
}

enum class DonationDateFilter(val labelMm: String) {
    ALL("အားလုံး"),
    NEVER_DONATED("မလှူရသေးသူ"),
    ELIGIBLE_90_DAYS("၁၂၀ ရက်ပြည့် (လှူနိုင်)"),
    RECENT_90_DAYS("၁၂၀ ရက်မပြည့်သေး")
}
