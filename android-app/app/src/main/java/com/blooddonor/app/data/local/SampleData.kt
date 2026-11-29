package com.blooddonor.app.data.local

import com.blooddonor.app.config.AppConfig
import com.blooddonor.app.data.model.AdminAccount
import com.blooddonor.app.data.model.AdminRole
import com.blooddonor.app.data.model.AuditLog
import com.blooddonor.app.data.model.DonationRecord
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.data.model.EmergencyRequest
import com.blooddonor.app.data.model.OrgBranding

/**
 * Production Clean Defaults (Real Data Only — No Sample/Demo Donor Records).
 * Includes 1 Admin account (full control) and 1 Supervisor account (read-only).
 */
object SampleData {

    val defaultBranding = OrgBranding(
        orgName = AppConfig.DEFAULT_ORG_NAME,
        orgSubtitle = AppConfig.DEFAULT_ORG_SUBTITLE,
        accentColorHex = 0xFFC81E3A,
        registrationBaseUrl = AppConfig.DEFAULT_REGISTRATION_URL,
        hotline = AppConfig.DEFAULT_HOTLINE
    )

    val sampleAdmins = listOf(
        AdminAccount(
            id = "adm-main-1",
            fullName = "Admin (စီမံခန့်ခွဲသူ)",
            email = "admin@willsharewithlove.mm",
            phone = "",
            passwordHash = "admin123",
            role = AdminRole.ADMIN
        ),
        AdminAccount(
            id = "sup-main-1",
            fullName = "ကြီးကြပ်သူ",
            email = "supervisor@willsharewithlove.mm",
            phone = "",
            passwordHash = "super123",
            role = AdminRole.SUPERVISOR
        )
    )

    val sampleDonors: List<Donor> = emptyList()
    val sampleDonations: List<DonationRecord> = emptyList()
    val sampleEmergencyRequests: List<EmergencyRequest> = emptyList()
    val sampleAuditLogs: List<AuditLog> = emptyList()
}
