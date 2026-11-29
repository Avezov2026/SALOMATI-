package com.sakhovat.pharmacy.network

import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Сетевой клиент SALOMATI (Этап 15):
 * отправка заказов и записей на консультацию на серверный API
 * и уведомления в Telegram-бот.
 */
object SalomatiApiClient {

    /** Формирует JSON-тело заказа для отправки на backend API. */
    fun buildOrderJson(order: Order): String =
        JSONObject().apply {
            put("id", order.id)
            put("userId", order.userId)
            put("itemsSummary", order.itemsSummary)
            put("totalAmount", order.totalAmount)
            put("deliveryAddress", order.deliveryAddress)
            put("deliveryType", order.deliveryType)
            put("status", order.status)
            put("pharmacyName", order.pharmacyName)
            put("createdAt", order.createdAt)
        }.toString()

    /** Формирует JSON-тело записи на консультацию. */
    fun buildConsultationJson(consultation: Consultation): String =
        JSONObject().apply {
            put("id", consultation.id)
            put("userId", consultation.userId)
            put("doctorId", consultation.doctorId)
            put("doctorName", consultation.doctorName)
            put("specialty", consultation.specialty)
            put("date", consultation.date)
            put("time", consultation.time)
            put("status", consultation.status)
            put("notes", consultation.notes)
        }.toString()

    /** Текст уведомления о новом заказе для Telegram. */
    fun formatOrderTelegramText(order: Order): String = buildString {
        appendLine("🛒 Новый заказ SALOMATI #${order.id}")
        appendLine("🏥 Аптека: ${order.pharmacyName}")
        appendLine("💊 Состав: ${order.itemsSummary}")
        appendLine("💰 Сумма: ${order.totalAmount} сом.")
        appendLine("📍 Адрес (${order.deliveryType}): ${order.deliveryAddress}")
    }.trim()

    /** Текст уведомления о записи к врачу для Telegram. */
    fun formatConsultationTelegramText(consultation: Consultation): String = buildString {
        appendLine("🩺 Новая запись к врачу SALOMATI")
        appendLine("👨‍⚕️ Врач: ${consultation.doctorName} (${consultation.specialty})")
        appendLine("📅 Дата и время: ${consultation.date} в ${consultation.time}")
        if (consultation.notes.isNotBlank()) {
            appendLine("📝 Симптомы: ${consultation.notes}")
        }
    }.trim()

    suspend fun syncOrder(
        baseUrl: String,
        botToken: String,
        chatId: String,
        order: Order
    ) {
        if (baseUrl.isNotBlank()) {
            val cleanBase = baseUrl.trimEnd('/')
            postJson("$cleanBase/api/orders", buildOrderJson(order))
        }
        if (botToken.isNotBlank() && chatId.isNotBlank()) {
            sendTelegramMessage(botToken, chatId, formatOrderTelegramText(order))
        }
    }

    suspend fun syncConsultation(
        baseUrl: String,
        botToken: String,
        chatId: String,
        consultation: Consultation
    ) {
        if (baseUrl.isNotBlank()) {
            val cleanBase = baseUrl.trimEnd('/')
            postJson("$cleanBase/api/consultations", buildConsultationJson(consultation))
        }
        if (botToken.isNotBlank() && chatId.isNotBlank()) {
            sendTelegramMessage(botToken, chatId, formatConsultationTelegramText(consultation))
        }
    }

    suspend fun sendTelegramMessage(botToken: String, chatId: String, text: String): Boolean {
        val body = JSONObject().apply {
            put("chat_id", chatId.trim())
            put("text", text)
        }.toString()
        return postJson("https://api.telegram.org/bot${botToken.trim()}/sendMessage", body)
    }

    suspend fun checkHealth(baseUrl: String): Boolean =
        withContext(Dispatchers.IO) {
            if (baseUrl.isBlank()) return@withContext false
            var conn: HttpURLConnection? = null
            try {
                val url = "${baseUrl.trim().trimEnd('/')}/api/health"
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 4_000
                    readTimeout = 4_000
                }
                conn.responseCode in 200..299
            } catch (_: Exception) {
                false
            } finally {
                conn?.disconnect()
            }
        }

    private suspend fun postJson(urlString: String, jsonBody: String): Boolean =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 5_000
                    readTimeout = 5_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                }
                conn.responseCode in 200..299
            } catch (_: Exception) {
                false
            } finally {
                conn?.disconnect()
            }
        }
}
