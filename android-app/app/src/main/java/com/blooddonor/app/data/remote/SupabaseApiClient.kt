package com.blooddonor.app.data.remote

import com.blooddonor.app.config.AppConfig
import com.blooddonor.app.data.model.AuditLog
import com.blooddonor.app.data.model.DonationRecord
import com.blooddonor.app.data.model.Donor
import com.blooddonor.app.data.model.DonorStatus
import com.blooddonor.app.data.model.EmergencyRequest
import com.blooddonor.app.data.model.RequestStatus
import com.blooddonor.app.data.model.UrgencyLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class CloudSyncBundle(
    val donors: List<Donor>,
    val donations: List<DonationRecord>,
    val emergencyRequests: List<EmergencyRequest>,
    val auditLogs: List<AuditLog>
)

/**
 * Full 2-way PostgREST client with Automatic Multi-Gateway Failover
 * with Google Apps Script as the primary gateway.
 */
class SupabaseApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var preferredEndpoint: String? = null

    private fun orderedEndpoints(): List<String> {
        val all = AppConfig.CLOUD_ENDPOINTS
        val primary = AppConfig.GOOGLE_SCRIPT_GATEWAY_URL
        val preferred = preferredEndpoint
        return if (preferred != null && preferred != primary && preferred in all) {
            listOf(primary, preferred) + all.filterNot { it == primary || it == preferred }
        } else all
    }

    private fun authHeaders(builder: Request.Builder, prefer: String = "return=representation"): Request.Builder {
        builder
            .addHeader("apikey", AppConfig.CLOUD_PUBLIC_TOKEN)
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", prefer)
        if (AppConfig.CLOUD_PUBLIC_TOKEN.startsWith("eyJ")) {
            builder.addHeader("Authorization", "Bearer ${AppConfig.CLOUD_PUBLIC_TOKEN}")
        }
        return builder
    }

    /**
     * Executes an HTTP request across all configured gateways until one succeeds.
     * Supports both standard PostgREST gateways and Google Apps Script (script.google.com) VPN-free proxy.
     * Remembers the last working fallback for subsequent requests.
     */
    private fun executeWithFailover(
        pathAndQuery: String,
        method: String = "GET",
        body: RequestBody? = null,
        prefer: String = "return=representation",
        rawJsonBody: String? = null
    ): String {
        val endpoints = orderedEndpoints()
        var lastError: Throwable = IOException("No cloud endpoint configured")
        val textPlainMediaType = "text/plain; charset=utf-8".toMediaType()

        for (base in endpoints) {
            try {
                if (base.contains("script.google.com", ignoreCase = true)) {
                    val request = if (method == "GET") {
                        val encoded = java.net.URLEncoder.encode(pathAndQuery, "UTF-8")
                        Request.Builder().url("$base?path=$encoded").get().build()
                    } else {
                        val envelope = buildJsonObject {
                            put("method", method)
                            put("path", pathAndQuery)
                            put("prefer", prefer)
                            if (rawJsonBody != null) put("payload", rawJsonBody)
                        }.toString()
                        Request.Builder()
                            .url(base)
                            .post(envelope.toRequestBody(textPlainMediaType))
                            .build()
                    }
                    client.newCall(request).execute().use { response ->
                        val respText = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            lastError = IOException("Google Script gateway HTTP ${response.code}")
                            return@use
                        }
                        if (method == "GET") {
                            if (respText.trimStart().startsWith("[")) {
                                preferredEndpoint = base
                                return respText
                            }
                            lastError = IOException("Google Script GET returned non-array: ${respText.take(120)}")
                        } else {
                            val obj = runCatching { json.parseToJsonElement(respText).jsonObject }.getOrNull()
                            val ok = obj?.get("ok")?.jsonPrimitive?.contentOrNull == "true"
                            val status = obj?.get("status")?.jsonPrimitive?.intOrNull ?: 500
                            val innerBody = obj?.get("body")?.jsonPrimitive?.contentOrNull.orEmpty()
                            if (ok) {
                                preferredEndpoint = base
                                return innerBody
                            }
                            val isJsonValidation = status in setOf(400, 409, 422) && innerBody.trimStart().startsWith("{")
                            if (isJsonValidation) {
                                error("HTTP $status: $innerBody")
                            }
                            lastError = IOException("Google Script POST failed HTTP $status")
                        }
                    }
                    continue
                }

                val builder = Request.Builder().url("$base$pathAndQuery")
                when (method) {
                    "POST" -> builder.post(body ?: (rawJsonBody ?: "").toRequestBody(jsonMediaType))
                    "PATCH" -> builder.patch(body ?: (rawJsonBody ?: "").toRequestBody(jsonMediaType))
                    else -> builder.get()
                }
                val request = authHeaders(builder, prefer).build()
                client.newCall(request).execute().use { response ->
                    val respText = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        preferredEndpoint = base
                        return respText
                    }
                    // Fail immediately only on genuine PostgREST validation errors (400/409/422 JSON)
                    // Fail over to next gateway on 401/403/404/5xx (e.g., blocked or misconfigured proxy)
                    val isJsonValidation = response.code in setOf(400, 409, 422) && respText.trimStart().startsWith("{")
                    if (isJsonValidation) {
                        error("HTTP ${response.code}: $respText")
                    }
                    lastError = IOException("Gateway $base returned HTTP ${response.code}")
                }
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError
    }

    suspend fun fetchAllCloudData(): Result<CloudSyncBundle> = withContext(Dispatchers.IO) {
        if (!AppConfig.isCloudConfigured) {
            return@withContext Result.failure(IllegalStateException("Cloud not configured"))
        }
        runCatching {
            val donors = fetchDonorsInternal()
            val donations = fetchDonationsInternal(donors)
            val emergencies = fetchEmergenciesInternal()
            val logs = fetchAuditLogsInternal()
            CloudSyncBundle(donors, donations, emergencies, logs)
        }
    }

    private fun fetchDonorsInternal(): List<Donor> {
        val body = executeWithFailover("/rest/v1/donors?is_deleted=eq.false&order=created_at.desc")
        val arr: JsonArray = json.parseToJsonElement(body).jsonArray
        return arr.map { el ->
            val o: JsonObject = el.jsonObject
            Donor(
                id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                donorCode = o["donor_code"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                fullName = o["full_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                age = o["age"]?.jsonPrimitive?.intOrNull ?: 20,
                gender = o["gender"]?.jsonPrimitive?.contentOrNull ?: "ကျား",
                bloodGroup = o["blood_group"]?.jsonPrimitive?.contentOrNull ?: "O+",
                phone = o["phone"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                township = o["township"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                address = o["address"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                weightLbs = o["weight_lbs"]?.jsonPrimitive?.intOrNull ?: 120,
                lastDonationDate = o["last_donation_date"]?.jsonPrimitive?.contentOrNull,
                donationCount = o["donation_count"]?.jsonPrimitive?.intOrNull ?: 0,
                status = runCatching {
                    DonorStatus.valueOf(o["status"]?.jsonPrimitive?.contentOrNull ?: "PENDING")
                }.getOrDefault(DonorStatus.PENDING),
                healthNotes = o["health_notes"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                consentAccepted = o["consent_accepted"]?.jsonPrimitive?.contentOrNull == "true",
                registeredVia = o["registered_via"]?.jsonPrimitive?.contentOrNull ?: "WEB_LINK",
                registeredAt = o["created_at"]?.jsonPrimitive?.contentOrNull?.take(10).orEmpty()
            )
        }
    }

    private fun fetchDonationsInternal(donors: List<Donor>): List<DonationRecord> {
        val donorMap = donors.associateBy { it.id }
        val body = runCatching {
            executeWithFailover("/rest/v1/donation_history?order=donation_date.desc")
        }.getOrNull() ?: return emptyList()
        val arr = json.parseToJsonElement(body).jsonArray
        return arr.map { el ->
            val o = el.jsonObject
            val dId = o["donor_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val donor = donorMap[dId]
            DonationRecord(
                id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                donorId = dId,
                donorName = donor?.fullName ?: "သွေးလှူရှင်",
                bloodGroup = donor?.bloodGroup ?: "-",
                donationDate = o["donation_date"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                hospitalName = o["hospital_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                location = o["location"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                units = o["units"]?.jsonPrimitive?.intOrNull ?: 1,
                notes = o["notes"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                recordedBy = o["recorded_by_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            )
        }
    }

    private fun fetchEmergenciesInternal(): List<EmergencyRequest> {
        val body = runCatching {
            executeWithFailover("/rest/v1/emergency_requests?order=created_at.desc")
        }.getOrNull() ?: return emptyList()
        val arr = json.parseToJsonElement(body).jsonArray
        return arr.map { el ->
            val o = el.jsonObject
            val assigned = runCatching {
                o["assigned_donor_ids"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()
            }.getOrDefault(emptyList())
            EmergencyRequest(
                id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                bloodGroup = o["blood_group"]?.jsonPrimitive?.contentOrNull ?: "O+",
                unitsNeeded = o["units_needed"]?.jsonPrimitive?.intOrNull ?: 1,
                unitsFulfilled = o["units_fulfilled"]?.jsonPrimitive?.intOrNull ?: 0,
                hospitalName = o["hospital_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                neededBy = o["needed_by"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                patientName = o["patient_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                contactPhone = o["contact_phone"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                urgency = runCatching {
                    UrgencyLevel.valueOf(o["urgency"]?.jsonPrimitive?.contentOrNull ?: "HIGH")
                }.getOrDefault(UrgencyLevel.HIGH),
                status = runCatching {
                    RequestStatus.valueOf(o["status"]?.jsonPrimitive?.contentOrNull ?: "OPEN")
                }.getOrDefault(RequestStatus.OPEN),
                notes = o["notes"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                assignedDonorIds = assigned,
                createdBy = o["created_by_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                createdAt = o["created_at"]?.jsonPrimitive?.contentOrNull?.take(16)?.replace("T", " ").orEmpty()
            )
        }
    }

    private fun fetchAuditLogsInternal(): List<AuditLog> {
        val body = runCatching {
            executeWithFailover("/rest/v1/audit_logs?order=created_at.desc&limit=50")
        }.getOrNull() ?: return emptyList()
        val arr = json.parseToJsonElement(body).jsonArray
        return arr.map { el ->
            val o = el.jsonObject
            AuditLog(
                id = o["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                adminName = o["admin_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                adminRole = o["admin_role"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                action = o["action"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                targetType = o["target_type"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                targetName = o["target_name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                details = o["details"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                timestamp = o["created_at"]?.jsonPrimitive?.contentOrNull?.take(16)?.replace("T", " ").orEmpty()
            )
        }
    }

    suspend fun upsertDonor(donor: Donor): Result<Unit> = withContext(Dispatchers.IO) {
        if (!AppConfig.isCloudConfigured) return@withContext Result.success(Unit)
        runCatching {
            val isUuid = donor.id.matches(Regex("^[0-9a-fA-F-]{36}$"))
            val payload = buildJsonObject {
                if (isUuid) put("id", donor.id)
                if (donor.donorCode.isNotBlank()) put("donor_code", donor.donorCode)
                put("full_name", donor.fullName)
                put("age", donor.age)
                put("gender", donor.gender)
                put("blood_group", donor.bloodGroup)
                put("phone", donor.phone)
                put("township", donor.township)
                put("address", donor.address)
                put("weight_lbs", donor.weightLbs)
                if (donor.lastDonationDate != null) put("last_donation_date", donor.lastDonationDate)
                put("donation_count", donor.donationCount)
                put("status", donor.status.name)
                put("health_notes", donor.healthNotes)
                put("consent_accepted", donor.consentAccepted)
                put("registered_via", donor.registeredVia)
            }.toString()

            executeWithFailover(
                pathAndQuery = "/rest/v1/donors",
                method = "POST",
                body = payload.toRequestBody(jsonMediaType),
                prefer = "resolution=merge-duplicates,return=minimal",
                rawJsonBody = payload
            )
            Unit
        }
    }

    suspend fun softDeleteDonor(donorId: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!AppConfig.isCloudConfigured || !donorId.matches(Regex("^[0-9a-fA-F-]{36}$"))) {
            return@withContext Result.success(Unit)
        }
        runCatching {
            val payload = buildJsonObject { put("is_deleted", true) }.toString()
            executeWithFailover(
                pathAndQuery = "/rest/v1/donors?id=eq.$donorId",
                method = "PATCH",
                body = payload.toRequestBody(jsonMediaType),
                prefer = "return=minimal",
                rawJsonBody = payload
            )
            Unit
        }
    }

    suspend fun insertDonation(record: DonationRecord): Result<Unit> = withContext(Dispatchers.IO) {
        if (!AppConfig.isCloudConfigured || !record.donorId.matches(Regex("^[0-9a-fA-F-]{36}$"))) {
            return@withContext Result.success(Unit)
        }
        runCatching {
            val payload = buildJsonObject {
                put("donor_id", record.donorId)
                put("donation_date", record.donationDate)
                put("hospital_name", record.hospitalName)
                put("location", record.location)
                put("units", record.units)
                put("notes", record.notes)
                put("recorded_by_name", record.recordedBy)
            }.toString()
            executeWithFailover(
                pathAndQuery = "/rest/v1/donation_history",
                method = "POST",
                body = payload.toRequestBody(jsonMediaType),
                prefer = "return=minimal",
                rawJsonBody = payload
            )
            Unit
        }
    }

    suspend fun upsertEmergencyRequest(req: EmergencyRequest): Result<Unit> = withContext(Dispatchers.IO) {
        if (!AppConfig.isCloudConfigured) return@withContext Result.success(Unit)
        runCatching {
            val isUuid = req.id.matches(Regex("^[0-9a-fA-F-]{36}$"))
            val payload = buildJsonObject {
                if (isUuid) put("id", req.id)
                put("blood_group", req.bloodGroup)
                put("units_needed", req.unitsNeeded)
                put("units_fulfilled", req.unitsFulfilled)
                put("hospital_name", req.hospitalName)
                put("needed_by", req.neededBy)
                put("patient_name", req.patientName)
                put("contact_phone", req.contactPhone)
                put("urgency", req.urgency.name)
                put("status", req.status.name)
                put("notes", req.notes)
                put("assigned_donor_ids", buildJsonArray {
                    req.assignedDonorIds
                        .filter { it.matches(Regex("^[0-9a-fA-F-]{36}$")) }
                        .forEach { add(JsonPrimitive(it)) }
                })
                put("created_by_name", req.createdBy)
            }.toString()
            executeWithFailover(
                pathAndQuery = "/rest/v1/emergency_requests",
                method = "POST",
                body = payload.toRequestBody(jsonMediaType),
                prefer = "resolution=merge-duplicates,return=minimal",
                rawJsonBody = payload
            )
            Unit
        }
    }

    suspend fun insertAuditLog(log: AuditLog): Result<Unit> = withContext(Dispatchers.IO) {
        if (!AppConfig.isCloudConfigured) return@withContext Result.success(Unit)
        runCatching {
            val payload = buildJsonObject {
                put("admin_name", log.adminName)
                put("admin_role", log.adminRole)
                put("action", log.action)
                put("target_type", log.targetType)
                put("target_name", log.targetName)
                put("details", log.details)
            }.toString()
            executeWithFailover(
                pathAndQuery = "/rest/v1/audit_logs",
                method = "POST",
                body = payload.toRequestBody(jsonMediaType),
                prefer = "return=minimal",
                rawJsonBody = payload
            )
            Unit
        }
    }
}
