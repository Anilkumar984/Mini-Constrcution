package com.example.core.network

import com.example.core.domain.AuditLogRecord
import com.example.core.domain.AuthSession
import com.example.core.domain.BackupLogRecord
import com.example.core.domain.BackupSchedule
import com.example.core.domain.BusinessGroup
import com.example.core.domain.BusinessSettings
import com.example.core.domain.ExpenseRecord
import com.example.core.domain.GroupMember
import com.example.core.domain.Invitation
import com.example.core.domain.PaymentMethod
import com.example.core.domain.PaymentRecord
import com.example.core.domain.PaymentType
import com.example.core.domain.PricingMethod
import com.example.core.domain.RefundRecord
import com.example.core.domain.RentalSession
import com.example.core.domain.RoundingModeType
import com.example.core.domain.SessionEvent
import com.example.core.domain.SessionStatus
import com.example.core.domain.Toy
import com.example.core.domain.ToyStatus
import com.example.core.domain.UserRole
import com.example.core.security.SupabaseConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.Instant
import java.util.concurrent.TimeUnit

class SupabaseException(message: String, val code: Int = 0) : Exception(message)

/**
 * Direct REST + RPC client for Supabase Auth & PostgREST.
 * Uses only the publishable/anon key + user JWT Bearer token (never service_role).
 */
class SupabaseClient(
    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun requireConfigured() {
        if (!SupabaseConfig.isConfigured) {
            throw SupabaseException(
                "Supabase is not configured yet. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets or .env."
            )
        }
    }

    private fun parseError(body: String, code: Int): String {
        val parsed = runCatching {
            val obj = JSONObject(body)
            obj.optString("error_description")
                .ifBlank { obj.optString("message") }
                .ifBlank { obj.optString("msg") }
                .ifBlank { obj.optString("error") }
        }.getOrDefault("")
        return parsed.ifBlank { "Request failed ($code)" }
    }

    private suspend fun execute(
        method: String,
        path: String,
        token: String? = null,
        body: String? = null,
        prefer: String? = null
    ): String = withContext(Dispatchers.IO) {
        requireConfigured()
        val reqBuilder = Request.Builder()
            .url("${SupabaseConfig.url}$path")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Content-Type", "application/json")
        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }
        if (!prefer.isNullOrBlank()) {
            reqBuilder.header("Prefer", prefer)
        }
        val reqBody = body?.toRequestBody(jsonMedia)
        when (method) {
            "GET" -> reqBuilder.get()
            "POST" -> reqBuilder.post(reqBody ?: "{}".toRequestBody(jsonMedia))
            "PATCH" -> reqBuilder.patch(reqBody ?: "{}".toRequestBody(jsonMedia))
            "DELETE" -> reqBuilder.delete(reqBody)
        }
        okHttp.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw SupabaseException(parseError(raw, resp.code), resp.code)
            }
            raw
        }
    }

    // ---- AUTH ----

    suspend fun signIn(email: String, password: String): AuthSession {
        val payload = JSONObject()
            .put("email", email.trim())
            .put("password", password)
        val raw = execute("POST", "/auth/v1/token?grant_type=password", body = payload.toString())
        return parseAuthSession(JSONObject(raw))
    }

    suspend fun signUp(fullName: String, email: String, password: String): AuthSession? {
        val payload = JSONObject()
            .put("email", email.trim())
            .put("password", password)
            .put("data", JSONObject().put("full_name", fullName.trim()))
        val raw = execute("POST", "/auth/v1/signup", body = payload.toString())
        val obj = JSONObject(raw)
        return if (obj.has("access_token") && !obj.isNull("access_token")) {
            parseAuthSession(obj)
        } else {
            null // Email confirmation enabled on Supabase
        }
    }

    suspend fun refreshToken(refreshToken: String): AuthSession {
        val payload = JSONObject().put("refresh_token", refreshToken)
        val raw = execute("POST", "/auth/v1/token?grant_type=refresh_token", body = payload.toString())
        return parseAuthSession(JSONObject(raw))
    }

    suspend fun resetPassword(email: String) {
        val payload = JSONObject().put("email", email.trim())
        execute("POST", "/auth/v1/recover", body = payload.toString())
    }

    suspend fun signOut(accessToken: String) {
        runCatching { execute("POST", "/auth/v1/logout", token = accessToken) }
    }

    private fun parseAuthSession(obj: JSONObject): AuthSession {
        val user = obj.getJSONObject("user")
        val meta = user.optJSONObject("user_metadata")
        val expiresIn = obj.optLong("expires_in", 3600L)
        return AuthSession(
            accessToken = obj.getString("access_token"),
            refreshToken = obj.optString("refresh_token"),
            userId = user.getString("id"),
            email = user.optString("email"),
            fullName = meta?.optString("full_name").orEmpty().ifBlank {
                user.optString("email").substringBefore('@')
            },
            expiresAtEpochSec = Instant.now().epochSecond + expiresIn
        )
    }

    // ---- GROUPS, TEAM & INVITATIONS ----

    suspend fun fetchMyGroups(token: String, userId: String): List<BusinessGroup> {
        val rawMembers = execute(
            "GET",
            "/rest/v1/group_members?user_id=eq.${enc(userId)}&is_active=eq.true&select=group_id,role,groups(id,name,created_by,created_at)",
            token = token
        )
        val arr = JSONArray(rawMembers)
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                val g = item.optJSONObject("groups") ?: continue
                add(
                    BusinessGroup(
                        id = g.getString("id"),
                        name = g.optString("name"),
                        createdBy = g.optString("created_by"),
                        createdAt = g.optString("created_at"),
                        myRole = UserRole.from(item.optString("role"))
                    )
                )
            }
        }
    }

    suspend fun createGroup(token: String, name: String, timezone: String = "Asia/Kolkata"): BusinessGroup {
        val payload = JSONObject().put("p_name", name.trim()).put("p_timezone", timezone)
        val raw = execute("POST", "/rest/v1/rpc/create_business_group", token = token, body = payload.toString())
        val g = JSONObject(raw)
        return BusinessGroup(
            id = g.getString("id"),
            name = g.optString("name"),
            createdBy = g.optString("created_by"),
            createdAt = g.optString("created_at"),
            myRole = UserRole.OWNER
        )
    }

    suspend fun acceptInvitation(token: String, inviteCode: String): String {
        val payload = JSONObject().put("p_invite_code", inviteCode.trim().uppercase())
        val raw = execute("POST", "/rest/v1/rpc/accept_invitation", token = token, body = payload.toString())
        return JSONObject(raw).getString("group_id")
    }

    suspend fun createInvitation(
        token: String,
        groupId: String,
        invitedBy: String,
        role: UserRole,
        email: String?,
        inviteCode: String
    ): Invitation {
        val payload = JSONObject()
            .put("group_id", groupId)
            .put("invited_by", invitedBy)
            .put("role", role.name)
            .put("invite_code", inviteCode.uppercase())
        if (!email.isNullOrBlank()) payload.put("email", email.trim())
        val raw = execute(
            "POST",
            "/rest/v1/invitations",
            token = token,
            body = payload.toString(),
            prefer = "return=representation"
        )
        return parseInvitation(JSONArray(raw).getJSONObject(0))
    }

    suspend fun getOrCreateGroupInvite(
        token: String,
        groupId: String,
        invitedBy: String,
        role: UserRole,
        regenerate: Boolean,
        fallbackCode: String
    ): Invitation {
        return try {
            val payload = JSONObject()
                .put("p_group_id", groupId)
                .put("p_role", role.name)
                .put("p_regenerate", regenerate)
            val raw = execute("POST", "/rest/v1/rpc/get_or_create_group_invite", token = token, body = payload.toString())
            parseInvitation(JSONObject(raw))
        } catch (_: SupabaseException) {
            // Fallback when migration 003 hasn't been applied yet: keep only one active invite row
            if (!regenerate) {
                val existing = fetchInvitations(token, groupId).firstOrNull()
                if (existing != null) return existing
            }
            runCatching {
                execute("DELETE", "/rest/v1/invitations?group_id=eq.${enc(groupId)}&accepted_at=is.null", token = token)
            }
            createInvitation(token, groupId, invitedBy, role, null, fallbackCode)
        }
    }

    suspend fun fetchInvitations(token: String, groupId: String): List<Invitation> {
        val raw = execute(
            "GET",
            "/rest/v1/invitations?group_id=eq.${enc(groupId)}&accepted_at=is.null&order=created_at.desc",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { parseInvitation(arr.getJSONObject(it)) }
    }

    suspend fun fetchMembers(token: String, groupId: String): List<GroupMember> {
        val raw = execute(
            "GET",
            "/rest/v1/group_members?group_id=eq.${enc(groupId)}&order=role.asc,display_name.asc",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { parseMember(arr.getJSONObject(it)) }
    }

    suspend fun updateMemberRole(token: String, memberId: String, role: UserRole) {
        val payload = JSONObject().put("role", role.name)
        execute("PATCH", "/rest/v1/group_members?id=eq.${enc(memberId)}", token = token, body = payload.toString())
    }

    suspend fun updateMemberDisplayName(token: String, memberId: String, displayName: String) {
        val payload = JSONObject()
            .put("p_member_id", memberId)
            .put("p_display_name", displayName.trim())
        execute("POST", "/rest/v1/rpc/update_member_display_name", token = token, body = payload.toString())
    }

    suspend fun fetchSettings(token: String, groupId: String): BusinessSettings? {
        val raw = execute("GET", "/rest/v1/business_settings?group_id=eq.${enc(groupId)}&limit=1", token = token)
        val arr = JSONArray(raw)
        if (arr.length() == 0) return null
        val o = arr.getJSONObject(0)
        return BusinessSettings(
            id = o.getString("id"),
            groupId = o.getString("group_id"),
            businessName = o.optString("business_name", "Mini Construction Zone"),
            timezone = o.optString("timezone", "Asia/Kolkata"),
            currencySymbol = o.optString("currency_symbol", "₹"),
            defaultPricingMethod = PricingMethod.from(o.optString("default_pricing_method")),
            defaultRoundingMode = RoundingModeType.from(o.optString("default_rounding_mode")),
            defaultIncrementMinutes = o.optInt("default_increment_minutes", 10),
            defaultGraceMinutes = o.optInt("default_grace_minutes", 0),
            defaultMinimumCharge = o.optDouble("default_minimum_charge", 0.0),
            autoBackupSchedule = BackupSchedule.from(o.optString("auto_backup_schedule")),
            paymentQrUrl = o.optString("payment_qr_url").takeIf { it.isNotBlank() && it != "null" },
            paymentUpiId = o.optString("payment_upi_id").takeIf { it != "null" }.orEmpty(),
            paymentQrLabel = o.optString("payment_qr_label").takeIf { it != "null" }.orEmpty()
        )
    }

    suspend fun updateSettings(token: String, settings: BusinessSettings) {
        val payload = JSONObject()
            .put("business_name", settings.businessName.trim())
            .put("timezone", settings.timezone)
            .put("default_pricing_method", settings.defaultPricingMethod.name)
            .put("default_rounding_mode", settings.defaultRoundingMode.name)
            .put("default_increment_minutes", settings.defaultIncrementMinutes)
            .put("default_grace_minutes", settings.defaultGraceMinutes)
            .put("default_minimum_charge", settings.defaultMinimumCharge)
            .put("auto_backup_schedule", settings.autoBackupSchedule.name)
        execute("PATCH", "/rest/v1/business_settings?group_id=eq.${enc(settings.groupId)}", token = token, body = payload.toString())
    }

    suspend fun updateGroupPaymentQr(
        token: String,
        groupId: String,
        qrUrl: String?,
        upiId: String,
        label: String
    ) {
        val payload = JSONObject()
            .put("p_group_id", groupId)
            .put("p_qr_url", qrUrl?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .put("p_upi_id", upiId.trim())
            .put("p_qr_label", label.trim())
        execute("POST", "/rest/v1/rpc/update_group_payment_qr", token = token, body = payload.toString())
    }

    // ---- TOYS ----

    suspend fun fetchToys(token: String, groupId: String): List<Toy> {
        val raw = execute(
            "GET",
            "/rest/v1/toys?group_id=eq.${enc(groupId)}&is_archived=eq.false&order=toy_code.asc,name.asc",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { parseToy(arr.getJSONObject(it)) }
    }

    suspend fun upsertToy(token: String, toy: Toy, isNew: Boolean): Toy {
        val payload = JSONObject()
            .put("group_id", toy.groupId)
            .put("toy_code", toy.toyCode.trim())
            .put("name", toy.name.trim())
            .put("category", toy.category.trim())
            .put("description", toy.description.trim())
            .put("image_url", toy.imageUrl?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .put("pricing_method", toy.pricingMethod.name)
            .put("rental_rate", toy.rentalRate)
            .put("minimum_charge", toy.minimumCharge)
            .put("billing_increment_minutes", toy.billingIncrementMinutes)
            .put("grace_period_minutes", toy.gracePeriodMinutes)
            .put("rounding_mode", toy.roundingMode.name)
            .put("fixed_package_minutes", toy.fixedPackageMinutes ?: JSONObject.NULL)
            .put("status", toy.status.name)
            .put("maintenance_notes", toy.maintenanceNotes.trim())
        val raw = if (isNew) {
            execute("POST", "/rest/v1/toys", token = token, body = payload.toString(), prefer = "return=representation")
        } else {
            execute("PATCH", "/rest/v1/toys?id=eq.${enc(toy.id)}", token = token, body = payload.toString(), prefer = "return=representation")
        }
        return parseToy(JSONArray(raw).getJSONObject(0))
    }

    suspend fun updateToyStatus(token: String, toyId: String, status: ToyStatus, notes: String = "") {
        val payload = JSONObject()
            .put("status", status.name)
            .put("maintenance_notes", notes.trim())
        execute("PATCH", "/rest/v1/toys?id=eq.${enc(toyId)}", token = token, body = payload.toString())
    }

    // ---- SESSIONS (ATOMIC RPCs) ----

    suspend fun fetchSessions(token: String, groupId: String): List<RentalSession> {
        val raw = execute(
            "GET",
            "/rest/v1/sessions?group_id=eq.${enc(groupId)}&order=started_at.desc&limit=500",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { parseSession(arr.getJSONObject(it)) }
    }

    suspend fun fetchSessionEvents(token: String, sessionId: String): List<SessionEvent> {
        val raw = execute(
            "GET",
            "/rest/v1/session_events?session_id=eq.${enc(sessionId)}&order=event_at.asc",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SessionEvent(
                id = o.getString("id"),
                sessionId = o.getString("session_id"),
                eventType = o.optString("event_type"),
                note = o.optString("note"),
                eventAt = o.optString("event_at")
            )
        }
    }

    suspend fun startSession(
        token: String,
        groupId: String,
        toyId: String,
        customerName: String?,
        customerPhone: String?,
        plannedMinutes: Int?,
        advanceAmount: Double,
        advanceMethod: PaymentMethod,
        idempotencyKey: String
    ): RentalSession {
        val payload = JSONObject()
            .put("p_group_id", groupId)
            .put("p_toy_id", toyId)
            .put("p_customer_name", customerName?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .put("p_customer_phone", customerPhone?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .put("p_planned_minutes", plannedMinutes ?: JSONObject.NULL)
            .put("p_advance_amount", advanceAmount)
            .put("p_advance_method", advanceMethod.name)
            .put("p_idempotency_key", idempotencyKey)
        val raw = execute("POST", "/rest/v1/rpc/start_rental_session", token = token, body = payload.toString())
        return parseSession(JSONObject(raw))
    }

    suspend fun pauseSession(token: String, sessionId: String): RentalSession {
        val payload = JSONObject().put("p_session_id", sessionId)
        val raw = execute("POST", "/rest/v1/rpc/pause_rental_session", token = token, body = payload.toString())
        return parseSession(JSONObject(raw))
    }

    suspend fun resumeSession(token: String, sessionId: String): RentalSession {
        val payload = JSONObject().put("p_session_id", sessionId)
        val raw = execute("POST", "/rest/v1/rpc/resume_rental_session", token = token, body = payload.toString())
        return parseSession(JSONObject(raw))
    }

    suspend fun extendSession(token: String, sessionId: String, extraMinutes: Int): RentalSession {
        val payload = JSONObject().put("p_session_id", sessionId).put("p_extra_minutes", extraMinutes)
        val raw = execute("POST", "/rest/v1/rpc/extend_rental_session", token = token, body = payload.toString())
        return parseSession(JSONObject(raw))
    }

    suspend fun stopSession(
        token: String,
        sessionId: String,
        discountAmount: Double,
        adjustmentAmount: Double,
        adjustmentReason: String
    ): RentalSession {
        val payload = JSONObject()
            .put("p_session_id", sessionId)
            .put("p_discount_amount", discountAmount)
            .put("p_adjustment_amount", adjustmentAmount)
            .put("p_adjustment_reason", adjustmentReason.trim())
        val raw = execute("POST", "/rest/v1/rpc/stop_rental_session", token = token, body = payload.toString())
        return parseSession(JSONObject(raw))
    }

    suspend fun updateSessionDetails(
        token: String,
        sessionId: String,
        customerName: String,
        customerPhone: String?,
        plannedMinutes: Int?,
        notes: String
    ): RentalSession {
        val payload = JSONObject()
            .put("p_session_id", sessionId)
            .put("p_customer_name", customerName.trim())
            .put("p_customer_phone", customerPhone?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .put("p_planned_minutes", plannedMinutes ?: JSONObject.NULL)
            .put("p_notes", notes.trim())
        val raw = execute("POST", "/rest/v1/rpc/update_rental_session_details", token = token, body = payload.toString())
        return parseSession(JSONObject(raw))
    }

    suspend fun adminUpdateClosedSession(
        token: String,
        sessionId: String,
        customerName: String,
        customerPhone: String?,
        billableMinutes: Int,
        subtotalAmount: Double,
        discountAmount: Double,
        adjustmentAmount: Double,
        reason: String
    ): RentalSession {
        val payload = JSONObject()
            .put("p_session_id", sessionId)
            .put("p_customer_name", customerName.trim())
            .put("p_customer_phone", customerPhone?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .put("p_billable_minutes", billableMinutes)
            .put("p_subtotal_amount", subtotalAmount)
            .put("p_discount_amount", discountAmount)
            .put("p_adjustment_amount", adjustmentAmount)
            .put("p_reason", reason.trim())
        val raw = execute("POST", "/rest/v1/rpc/admin_update_closed_session", token = token, body = payload.toString())
        return parseSession(JSONObject(raw))
    }

    suspend fun adminUpdatePayment(
        token: String,
        paymentId: String,
        amount: Double,
        method: PaymentMethod,
        type: PaymentType,
        note: String
    ): PaymentRecord {
        val payload = JSONObject()
            .put("p_payment_id", paymentId)
            .put("p_amount", amount)
            .put("p_payment_method", method.name)
            .put("p_payment_type", type.name)
            .put("p_reference_note", note.trim())
        val raw = execute("POST", "/rest/v1/rpc/admin_update_payment", token = token, body = payload.toString())
        return parsePayment(JSONObject(raw))
    }

    suspend fun adminDeletePayment(
        token: String,
        paymentId: String,
        reason: String
    ) {
        val payload = JSONObject()
            .put("p_payment_id", paymentId)
            .put("p_reason", reason.trim())
        execute("POST", "/rest/v1/rpc/admin_delete_payment", token = token, body = payload.toString())
    }

    suspend fun waiveSessionBalance(
        token: String,
        sessionId: String,
        reason: String
    ): RentalSession {
        val payload = JSONObject()
            .put("p_session_id", sessionId)
            .put("p_reason", reason.trim())
        val raw = execute("POST", "/rest/v1/rpc/waive_session_balance", token = token, body = payload.toString())
        return parseSession(JSONObject(raw))
    }

    // ---- PAYMENTS & REFUNDS ----

    suspend fun fetchPayments(token: String, groupId: String): List<PaymentRecord> {
        val raw = execute(
            "GET",
            "/rest/v1/payments?group_id=eq.${enc(groupId)}&order=paid_at.desc&limit=1000",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { parsePayment(arr.getJSONObject(it)) }
    }

    suspend fun recordPayment(
        token: String,
        sessionId: String,
        amount: Double,
        method: PaymentMethod,
        note: String,
        idempotencyKey: String
    ): PaymentRecord {
        val payload = JSONObject()
            .put("p_session_id", sessionId)
            .put("p_amount", amount)
            .put("p_payment_method", method.name)
            .put("p_reference_note", note.trim())
            .put("p_idempotency_key", idempotencyKey)
        val raw = execute("POST", "/rest/v1/rpc/record_session_payment", token = token, body = payload.toString())
        return parsePayment(JSONObject(raw))
    }

    suspend fun fetchRefunds(token: String, groupId: String): List<RefundRecord> {
        val raw = execute(
            "GET",
            "/rest/v1/refunds?group_id=eq.${enc(groupId)}&order=refunded_at.desc&limit=500",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { parseRefund(arr.getJSONObject(it)) }
    }

    suspend fun recordRefund(
        token: String,
        sessionId: String,
        amount: Double,
        method: PaymentMethod,
        reason: String,
        idempotencyKey: String
    ): RefundRecord {
        val payload = JSONObject()
            .put("p_session_id", sessionId)
            .put("p_amount", amount)
            .put("p_payment_method", method.name)
            .put("p_reason", reason.trim())
            .put("p_idempotency_key", idempotencyKey)
        val raw = execute("POST", "/rest/v1/rpc/record_session_refund", token = token, body = payload.toString())
        return parseRefund(JSONObject(raw))
    }

    // ---- EXPENSES ----

    suspend fun fetchExpenses(token: String, groupId: String): List<ExpenseRecord> {
        val raw = execute(
            "GET",
            "/rest/v1/expenses?group_id=eq.${enc(groupId)}&order=expense_date.desc,created_at.desc&limit=500",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { parseExpense(arr.getJSONObject(it)) }
    }

    suspend fun addExpense(
        token: String,
        groupId: String,
        category: String,
        description: String,
        amount: Double,
        expenseDate: String,
        paymentMethod: PaymentMethod,
        recordedBy: String,
        recordedByName: String,
        receiptImageUrl: String?
    ): ExpenseRecord {
        val payload = JSONObject()
            .put("group_id", groupId)
            .put("category", category.trim())
            .put("description", description.trim())
            .put("amount", amount)
            .put("expense_date", expenseDate)
            .put("payment_method", paymentMethod.name)
            .put("recorded_by", recordedBy)
            .put("recorded_by_name", recordedByName)
            .put("receipt_image_url", receiptImageUrl?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
        val raw = execute(
            "POST",
            "/rest/v1/expenses",
            token = token,
            body = payload.toString(),
            prefer = "return=representation"
        )
        return parseExpense(JSONArray(raw).getJSONObject(0))
    }

    // ---- AUDIT & BACKUP LOGS ----

    suspend fun fetchAuditLogs(token: String, groupId: String): List<AuditLogRecord> {
        val raw = execute(
            "GET",
            "/rest/v1/audit_logs?group_id=eq.${enc(groupId)}&order=created_at.desc&limit=200",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            AuditLogRecord(
                id = o.getString("id"),
                groupId = o.getString("group_id"),
                actorName = o.optString("actor_name"),
                action = o.optString("action"),
                entityType = o.optString("entity_type"),
                entityId = o.optString("entity_id").ifBlank { null },
                detailsJson = o.optJSONObject("details")?.toString() ?: "{}",
                createdAt = o.optString("created_at")
            )
        }
    }

    suspend fun fetchBackupLogs(token: String, groupId: String): List<BackupLogRecord> {
        val raw = execute(
            "GET",
            "/rest/v1/backup_logs?group_id=eq.${enc(groupId)}&order=created_at.desc&limit=100",
            token = token
        )
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            BackupLogRecord(
                id = o.getString("id"),
                groupId = o.getString("group_id"),
                backupType = o.optString("backup_type"),
                status = o.optString("status"),
                fileName = o.optString("file_name"),
                destination = o.optString("destination"),
                errorMessage = o.optString("error_message").ifBlank { null },
                createdAt = o.optString("created_at")
            )
        }
    }

    suspend fun logBackup(
        token: String,
        groupId: String,
        backupType: String,
        status: String,
        fileName: String,
        destination: String,
        errorMessage: String?,
        createdBy: String
    ) {
        val payload = JSONObject()
            .put("group_id", groupId)
            .put("backup_type", backupType)
            .put("status", status)
            .put("file_name", fileName)
            .put("destination", destination)
            .put("error_message", errorMessage?.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
            .put("created_by", createdBy)
        execute("POST", "/rest/v1/backup_logs", token = token, body = payload.toString())
    }

    // ---- PARSERS ----

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun parseInvitation(o: JSONObject) = Invitation(
        id = o.getString("id"),
        groupId = o.getString("group_id"),
        email = o.optString("email").ifBlank { null },
        role = UserRole.from(o.optString("role")),
        inviteCode = o.optString("invite_code"),
        expiresAt = o.optString("expires_at"),
        acceptedAt = o.optString("accepted_at").ifBlank { null }
    )

    private fun parseMember(o: JSONObject) = GroupMember(
        id = o.getString("id"),
        groupId = o.getString("group_id"),
        userId = o.getString("user_id"),
        role = UserRole.from(o.optString("role")),
        displayName = o.optString("display_name"),
        email = o.optString("email"),
        isActive = o.optBoolean("is_active", true),
        joinedAt = o.optString("joined_at")
    )

    private fun parseToy(o: JSONObject) = Toy(
        id = o.getString("id"),
        groupId = o.getString("group_id"),
        toyCode = o.optString("toy_code"),
        name = o.optString("name"),
        category = o.optString("category", "Other"),
        description = o.optString("description"),
        imageUrl = o.optString("image_url").ifBlank { null },
        pricingMethod = PricingMethod.from(o.optString("pricing_method")),
        rentalRate = o.optDouble("rental_rate", 0.0),
        minimumCharge = o.optDouble("minimum_charge", 0.0),
        billingIncrementMinutes = o.optInt("billing_increment_minutes", 10),
        gracePeriodMinutes = o.optInt("grace_period_minutes", 0),
        roundingMode = RoundingModeType.from(o.optString("rounding_mode")),
        fixedPackageMinutes = if (o.isNull("fixed_package_minutes")) null else o.optInt("fixed_package_minutes"),
        status = ToyStatus.from(o.optString("status")),
        maintenanceNotes = o.optString("maintenance_notes"),
        isArchived = o.optBoolean("is_archived", false)
    )

    private fun parseSession(o: JSONObject) = RentalSession(
        id = o.getString("id"),
        groupId = o.getString("group_id"),
        toyId = o.getString("toy_id"),
        customerName = o.optString("customer_name", "Walk-in Customer"),
        customerPhone = o.optString("customer_phone").ifBlank { null },
        operatorId = o.optString("operator_id"),
        operatorName = o.optString("operator_name"),
        status = SessionStatus.from(o.optString("status")),
        startedAt = o.optString("started_at"),
        pausedAt = o.optString("paused_at").ifBlank { null },
        endedAt = o.optString("ended_at").ifBlank { null },
        totalPausedSeconds = o.optInt("total_paused_seconds", 0),
        plannedMinutes = if (o.isNull("planned_minutes")) null else o.optInt("planned_minutes"),
        snapToyName = o.optString("snap_toy_name"),
        snapPricingMethod = PricingMethod.from(o.optString("snap_pricing_method")),
        snapRentalRate = o.optDouble("snap_rental_rate", 0.0),
        snapMinimumCharge = o.optDouble("snap_minimum_charge", 0.0),
        snapIncrementMinutes = o.optInt("snap_increment_minutes", 10),
        snapGraceMinutes = o.optInt("snap_grace_minutes", 0),
        snapRoundingMode = RoundingModeType.from(o.optString("snap_rounding_mode")),
        snapFixedPackageMinutes = if (o.isNull("snap_fixed_package_minutes")) null else o.optInt("snap_fixed_package_minutes"),
        billableMinutes = o.optInt("billable_minutes", 0),
        subtotalAmount = o.optDouble("subtotal_amount", 0.0),
        discountAmount = o.optDouble("discount_amount", 0.0),
        adjustmentAmount = o.optDouble("adjustment_amount", 0.0),
        adjustmentReason = o.optString("adjustment_reason"),
        totalAmount = o.optDouble("total_amount", 0.0),
        paidAmount = o.optDouble("paid_amount", 0.0),
        refundedAmount = o.optDouble("refunded_amount", 0.0),
        balanceAmount = o.optDouble("balance_amount", 0.0),
        idempotencyKey = o.optString("idempotency_key")
    )

    private fun parsePayment(o: JSONObject) = PaymentRecord(
        id = o.getString("id"),
        groupId = o.getString("group_id"),
        sessionId = o.getString("session_id"),
        amount = o.optDouble("amount", 0.0),
        paymentMethod = PaymentMethod.from(o.optString("payment_method")),
        paymentType = PaymentType.from(o.optString("payment_type")),
        referenceNote = o.optString("reference_note"),
        operatorId = o.optString("operator_id"),
        operatorName = o.optString("operator_name"),
        paidAt = o.optString("paid_at"),
        idempotencyKey = o.optString("idempotency_key")
    )

    private fun parseRefund(o: JSONObject) = RefundRecord(
        id = o.getString("id"),
        groupId = o.getString("group_id"),
        sessionId = o.getString("session_id"),
        amount = o.optDouble("amount", 0.0),
        paymentMethod = PaymentMethod.from(o.optString("payment_method")),
        reason = o.optString("reason"),
        operatorId = o.optString("operator_id"),
        operatorName = o.optString("operator_name"),
        refundedAt = o.optString("refunded_at"),
        idempotencyKey = o.optString("idempotency_key")
    )

    private fun parseExpense(o: JSONObject) = ExpenseRecord(
        id = o.getString("id"),
        groupId = o.getString("group_id"),
        category = o.optString("category"),
        description = o.optString("description"),
        amount = o.optDouble("amount", 0.0),
        expenseDate = o.optString("expense_date"),
        paymentMethod = PaymentMethod.from(o.optString("payment_method")),
        recordedBy = o.optString("recorded_by"),
        recordedByName = o.optString("recorded_by_name"),
        receiptImageUrl = o.optString("receipt_image_url").ifBlank { null },
        createdAt = o.optString("created_at")
    )
}
