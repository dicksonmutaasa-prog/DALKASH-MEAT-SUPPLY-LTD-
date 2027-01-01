package com.example.data

import android.content.Context
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

enum class MobileMoneyProvider(
    val label: String,
    val codePrefix: String,
    val eventNamespace: String
) {
    MPESA("M-Pesa", "MP", "vodacom.mpesa"),
    TIGO_PESA("Tigo Pesa", "TP", "tigo.pesatz"),
    AIRTEL_MONEY("Airtel Money", "AM", "airtel.money");

    companion object {
        fun fromRaw(raw: String?): MobileMoneyProvider =
            entries.firstOrNull { it.name == raw } ?: MPESA
    }
}

enum class TxTrackStatus(
    val labelEn: String,
    val labelSw: String,
    val isTerminal: Boolean
) {
    INITIATED("Initiated", "Imeanzishwa", false),
    PENDING_PIN("Awaiting PIN", "Inasubiri PIN", false),
    CONFIRMED("Confirmed", "Imethibitishwa", true),
    FAILED("Failed", "Imeshindikana", true),
    TIMEOUT("Timed Out", "Muda Umeisha", true),
    REVERSED("Reversed", "Imerudishwa", true);

    companion object {
        fun fromRaw(raw: String?): TxTrackStatus =
            entries.firstOrNull { it.name == raw } ?: INITIATED
    }
}

data class WebhookEvent(
    val eventId: String,
    val provider: MobileMoneyProvider,
    val eventType: String,
    val status: TxTrackStatus,
    val timestampMs: Long,
    val httpStatus: Int,
    val payloadJson: String,
    val signaturePreview: String,
    val note: String,
    val isDuplicateIgnored: Boolean = false
)

data class MobileMoneyTx(
    val id: String,
    val orderNumber: String,
    val provider: MobileMoneyProvider,
    val phoneTz: String,
    val amountTzs: Long,
    val reference: String,
    val status: TxTrackStatus,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val events: List<WebhookEvent>
)

object MobileMoneyWebhookEngine {

    fun createTransaction(
        orderNumber: String,
        provider: MobileMoneyProvider,
        phoneTz: String,
        amountTzs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): MobileMoneyTx {
        val cleanPhone = TanzaniaData.normalizeTzPhone(phoneTz)
        val cleanOrder = orderNumber.trim().ifBlank { "TEST-ORDER" }
        val suffix = (nowMs % 100_000L).toString().padStart(5, '0')
        val ref = "${provider.codePrefix}-$suffix"
        val eventId = "evt_${provider.codePrefix.lowercase()}_${nowMs}_init"
        val eventType = "${provider.eventNamespace}.stk_initiated"
        val payload = buildPayloadJson(
            eventId = eventId,
            provider = provider,
            eventType = eventType,
            orderNumber = cleanOrder,
            phoneTz = cleanPhone,
            amountTzs = amountTzs,
            reference = ref,
            status = TxTrackStatus.INITIATED,
            timestampMs = nowMs
        )
        val initEvent = WebhookEvent(
            eventId = eventId,
            provider = provider,
            eventType = eventType,
            status = TxTrackStatus.INITIATED,
            timestampMs = nowMs,
            httpStatus = 202,
            payloadJson = payload,
            signaturePreview = computeSignaturePreview(payload),
            note = "Simulated STK/USSD push request queued (test mode)."
        )
        return MobileMoneyTx(
            id = "mm_${nowMs}_${provider.codePrefix}",
            orderNumber = cleanOrder,
            provider = provider,
            phoneTz = cleanPhone,
            amountTzs = amountTzs,
            reference = ref,
            status = TxTrackStatus.INITIATED,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
            events = listOf(initEvent)
        )
    }

    /**
     * Simulates an incoming PSP webhook callback with SHA-256 signature preview and
     * event-ID idempotency checking.
     */
    fun applySimulatedWebhook(
        tx: MobileMoneyTx,
        targetStatus: TxTrackStatus,
        note: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        replayLastEventId: Boolean = false
    ): MobileMoneyTx {
        val lastEvent = tx.events.lastOrNull()
        val eventId = if (replayLastEventId && lastEvent != null) {
            lastEvent.eventId
        } else {
            "evt_${tx.provider.codePrefix.lowercase()}_${nowMs}_${targetStatus.name.lowercase()}"
        }

        val duplicate = tx.events.any { it.eventId == eventId }
        val effectiveStatus = if (duplicate) tx.status else targetStatus
        val eventType = "${tx.provider.eventNamespace}.payment_${targetStatus.name.lowercase()}"
        val payload = buildPayloadJson(
            eventId = eventId,
            provider = tx.provider,
            eventType = eventType,
            orderNumber = tx.orderNumber,
            phoneTz = tx.phoneTz,
            amountTzs = tx.amountTzs,
            reference = tx.reference,
            status = targetStatus,
            timestampMs = nowMs
        )
        val callbackNote = when {
            duplicate -> "Duplicate event_id detected — callback acknowledged (200 OK) and ignored (idempotent)."
            !note.isNullOrBlank() -> note
            else -> defaultNoteFor(targetStatus, tx.provider)
        }
        val event = WebhookEvent(
            eventId = eventId,
            provider = tx.provider,
            eventType = eventType,
            status = targetStatus,
            timestampMs = nowMs,
            httpStatus = 200,
            payloadJson = payload,
            signaturePreview = computeSignaturePreview(payload),
            note = callbackNote,
            isDuplicateIgnored = duplicate
        )
        return tx.copy(
            status = effectiveStatus,
            updatedAtMs = nowMs,
            events = tx.events + event
        )
    }

    private fun defaultNoteFor(status: TxTrackStatus, provider: MobileMoneyProvider): String = when (status) {
        TxTrackStatus.INITIATED -> "Push request sent to ${provider.label}."
        TxTrackStatus.PENDING_PIN -> "Customer prompted to enter ${provider.label} PIN on handset."
        TxTrackStatus.CONFIRMED -> "Simulated ${provider.label} payment confirmed (no real funds moved)."
        TxTrackStatus.FAILED -> "Simulated failure (e.g. insufficient balance or cancelled PIN)."
        TxTrackStatus.TIMEOUT -> "Simulated prompt timeout — customer did not respond within window."
        TxTrackStatus.REVERSED -> "Simulated reversal/refund callback received from ${provider.label}."
    }

    fun buildPayloadJson(
        eventId: String,
        provider: MobileMoneyProvider,
        eventType: String,
        orderNumber: String,
        phoneTz: String,
        amountTzs: Long,
        reference: String,
        status: TxTrackStatus,
        timestampMs: Long
    ): String = buildString {
        append("{\n")
        append("  \"event_id\": \"").append(escapeJson(eventId)).append("\",\n")
        append("  \"event_type\": \"").append(escapeJson(eventType)).append("\",\n")
        append("  \"provider\": \"").append(escapeJson(provider.label)).append("\",\n")
        append("  \"tx_reference\": \"").append(escapeJson(reference)).append("\",\n")
        append("  \"order_number\": \"").append(escapeJson(orderNumber)).append("\",\n")
        append("  \"msisdn\": \"").append(escapeJson(phoneTz)).append("\",\n")
        append("  \"amount_tzs\": ").append(amountTzs).append(",\n")
        append("  \"currency\": \"TZS\",\n")
        append("  \"status\": \"").append(escapeJson(status.name)).append("\",\n")
        append("  \"timestamp_ms\": ").append(timestampMs).append(",\n")
        append("  \"simulation_mode\": true\n")
        append("}")
    }

    private fun escapeJson(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u%04x".format(ch.code))
                } else {
                    append(ch)
                }
            }
        }
    }

    fun computeSignaturePreview(payload: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("SIMULATED_WEBHOOK_SECRET:$payload".toByteArray(Charsets.UTF_8))
        return "sha256=" + digest.take(8).joinToString("") { "%02x".format(it) } + "..."
    }
}

object MobileMoneyTrackerStore {
    private const val PREFS_NAME = "dalkash_mm_tracker_prefs"
    private const val KEY_TXS = "simulated_txs_v1"
    private const val MAX_TXS = 25

    fun loadAll(context: Context): List<MobileMoneyTx> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TXS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val eventsArr = obj.optJSONArray("events") ?: JSONArray()
                    val events = buildList {
                        for (j in 0 until eventsArr.length()) {
                            val eo = eventsArr.optJSONObject(j) ?: continue
                            add(
                                WebhookEvent(
                                    eventId = eo.optString("eventId"),
                                    provider = MobileMoneyProvider.fromRaw(eo.optString("provider")),
                                    eventType = eo.optString("eventType"),
                                    status = TxTrackStatus.fromRaw(eo.optString("status")),
                                    timestampMs = eo.optLong("timestampMs", 0L),
                                    httpStatus = eo.optInt("httpStatus", 200),
                                    payloadJson = eo.optString("payloadJson"),
                                    signaturePreview = eo.optString("signaturePreview"),
                                    note = eo.optString("note"),
                                    isDuplicateIgnored = eo.optBoolean("isDuplicateIgnored", false)
                                )
                            )
                        }
                    }
                    add(
                        MobileMoneyTx(
                            id = obj.optString("id"),
                            orderNumber = obj.optString("orderNumber"),
                            provider = MobileMoneyProvider.fromRaw(obj.optString("provider")),
                            phoneTz = obj.optString("phoneTz"),
                            amountTzs = obj.optLong("amountTzs", 0L),
                            reference = obj.optString("reference"),
                            status = TxTrackStatus.fromRaw(obj.optString("status")),
                            createdAtMs = obj.optLong("createdAtMs", 0L),
                            updatedAtMs = obj.optLong("updatedAtMs", 0L),
                            events = events
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun upsert(context: Context, tx: MobileMoneyTx): List<MobileMoneyTx> {
        val list = loadAll(context).toMutableList()
        list.removeAll { it.id == tx.id }
        list.add(0, tx)
        val trimmed = list.take(MAX_TXS)
        persist(context, trimmed)
        return trimmed
    }

    fun delete(context: Context, txId: String): List<MobileMoneyTx> {
        val next = loadAll(context).filterNot { it.id == txId }
        persist(context, next)
        return next
    }

    private fun persist(context: Context, items: List<MobileMoneyTx>) {
        val arr = JSONArray()
        items.forEach { tx ->
            val obj = JSONObject()
                .put("id", tx.id)
                .put("orderNumber", tx.orderNumber)
                .put("provider", tx.provider.name)
                .put("phoneTz", tx.phoneTz)
                .put("amountTzs", tx.amountTzs)
                .put("reference", tx.reference)
                .put("status", tx.status.name)
                .put("createdAtMs", tx.createdAtMs)
                .put("updatedAtMs", tx.updatedAtMs)
            val eventsArr = JSONArray()
            tx.events.forEach { ev ->
                eventsArr.put(
                    JSONObject()
                        .put("eventId", ev.eventId)
                        .put("provider", ev.provider.name)
                        .put("eventType", ev.eventType)
                        .put("status", ev.status.name)
                        .put("timestampMs", ev.timestampMs)
                        .put("httpStatus", ev.httpStatus)
                        .put("payloadJson", ev.payloadJson)
                        .put("signaturePreview", ev.signaturePreview)
                        .put("note", ev.note)
                        .put("isDuplicateIgnored", ev.isDuplicateIgnored)
                )
            }
            obj.put("events", eventsArr)
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TXS, arr.toString())
            .apply()
    }
}
