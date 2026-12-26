package com.sakhovat.pharmacy.network

import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class SalomatiApiResult(
    val success: Boolean,
    val data: JSONObject?,
    val error: String?
)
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
    fun buildConsultationJson(consultation: Consultation, doctorPhone: String = ""): String =
        JSONObject().apply {
            put("id", consultation.id)
            put("userId", consultation.userId)
            put("doctorId", consultation.doctorId)
            put("doctorName", consultation.doctorName)
            put("doctorPhone", doctorPhone)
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
        order: Order,
        authToken: String
    ): SalomatiApiResult? {
        if (baseUrl.isBlank()) return null

        val cleanBase = baseUrl.trimEnd('/')
        val data = JSONObject(buildOrderJson(order))

        return requestJson(
            "$cleanBase/api/orders",
            "POST",
            data,
            authToken
        )
    }

    suspend fun syncConsultation(
        baseUrl: String,
        botToken: String,
        chatId: String,
        consultation: Consultation,
        authToken: String,
        doctorPhone: String = ""
    ): SalomatiApiResult? {
        if (baseUrl.isBlank()) return null

        val cleanBase = baseUrl.trimEnd('/')
        val data = JSONObject(buildConsultationJson(consultation, doctorPhone))

        return requestJson(
            "$cleanBase/api/consultations",
            "POST",
            data,
            authToken
        )
    }


        // Регистрация клиента, врача или аптеки
    suspend fun register(
        baseUrl: String,
        registrationData: JSONObject
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/auth/register",
            "POST",
            registrationData
        )
    }

    // Вход по телефону и паролю
    suspend fun login(
        baseUrl: String,
        phone: String,
        password: String
    ): SalomatiApiResult {
        val data = JSONObject().apply {
            put("phone", phone)
            put("password", password)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/auth/login",
            "POST",
            data
        )
    }

    // Получение информации о текущем пользователе
    suspend fun getCurrentUser(
        baseUrl: String,
        token: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/auth/me",
            "POST",
            JSONObject(),
            token
        )
    }

    // Получение уведомлений администратора
    suspend fun getAdminNotifications(
        baseUrl: String,
        token: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/notifications",
            "GET",
            token = token
        )
    }

    // Отметить все уведомления администратора прочитанными
    suspend fun markAdminNotificationsRead(
        baseUrl: String,
        token: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/notifications/read",
            "POST",
            JSONObject(),
            token
        )
    }

    // Удаление клиента администратором
    suspend fun deleteAdminClient(
        baseUrl: String,
        userId: Int,
        token: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/users/$userId/delete",
            "POST",
            JSONObject(),
            token
        )
    }

    // Получение пользователей для панели администратора
    suspend fun getAdminUsers(
        baseUrl: String,
        token: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/users",
            "GET",
            token = token
        )
    }

    // Получение заявок врачей
    suspend fun getAdminDoctors(
        baseUrl: String,
        token: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/doctors",
            "GET",
            token = token
        )
    }

    // Получение аптек
    suspend fun getAdminPharmacies(
        baseUrl: String,
        token: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/pharmacies",
            "GET",
            token = token
        )
    }
        // Одобрение или отклонение врача
    suspend fun updateAdminDoctorStatus(
        baseUrl: String,
        userId: Int,
        status: String,
        token: String
    ): SalomatiApiResult {
        val body = JSONObject().apply {
            put("status", status)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/doctors/$userId/status",
            "POST",
            body,
            token
        )
    }

    // Одобрение или отклонение аптеки
    suspend fun updateAdminPharmacyStatus(
        baseUrl: String,
        userId: Int,
        status: String,
        token: String
    ): SalomatiApiResult {
        val body = JSONObject().apply {
            put("status", status)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/pharmacies/$userId/status",
            "POST",
            body,
            token
        )
    }

    // Профиль врача или аптеки с сервера (точное имя/название для изоляции данных)
    suspend fun getStaffProfile(
        baseUrl: String,
        token: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/staff/profile",
            "GET",
            token = token
        )
    }

    // Обновление статуса пользователя-врача или пользователя-аптеки
    suspend fun updateAdminUserStatus(
        baseUrl: String,
        userId: Int,
        status: String,
        token: String
    ): SalomatiApiResult {
        val body = JSONObject().apply {
            put("status", status)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/admin/users/$userId/status",
            "POST",
            body,
            token
        )
    }

    // Онлайн-помощник SALOMATI AI: понимает любой симптом, отвечает на языке пользователя
    suspend fun askFirstAidAi(
        baseUrl: String,
        text: String,
        language: String
    ): SalomatiApiResult {
        val data = JSONObject().apply {
            put("text", text)
            put("language", language)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/first-aid/ai",
            "POST",
            data,
            readTimeoutMs = 55000
        )
    }

        // Регистрация FCM-токена устройства администратора
    suspend fun registerDeviceToken(
        baseUrl: String,
        fcmToken: String,
        authToken: String
    ): SalomatiApiResult {
        val data = JSONObject().apply {
            put("token", fcmToken)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/device-token",
            "POST",
            data,
            authToken
        )
    }

    // Удаление FCM-токена при выходе из аккаунта
    suspend fun unregisterDeviceToken(
        baseUrl: String,
        fcmToken: String,
        authToken: String
    ): SalomatiApiResult {
        val data = JSONObject().apply {
            put("token", fcmToken)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/device-token/remove",
            "POST",
            data,
            authToken
        )
    }

    // Смена статуса заказа (админ или аптека) — сервер отправит push клиенту
    suspend fun updateOrderStatus(
        baseUrl: String,
        serverOrderId: Int,
        status: String,
        authToken: String
    ): SalomatiApiResult {
        val data = JSONObject().apply {
            put("status", status)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/orders/$serverOrderId/status",
            "POST",
            data,
            authToken
        )
    }

    // Смена статуса записи к врачу — сервер отправит push пациенту
    suspend fun updateConsultationStatus(
        baseUrl: String,
        serverConsultationId: Int,
        status: String,
        authToken: String
    ): SalomatiApiResult {
        val data = JSONObject().apply {
            put("status", status)
        }

        return requestJson(
            "${baseUrl.trimEnd('/')}/api/consultations/$serverConsultationId/status",
            "POST",
            data,
            authToken
        )
    }

    // Заказы для администратора или аптеки
    suspend fun getStaffOrders(
        baseUrl: String,
        authToken: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/staff/orders",
            "GET",
            token = authToken
        )
    }

    // Записи к врачу для администратора или врача
    suspend fun getStaffConsultations(
        baseUrl: String,
        authToken: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/staff/consultations",
            "GET",
            token = authToken
        )
    }

    // Свои заказы клиента (для обновления статусов)
    suspend fun getMyOrders(
        baseUrl: String,
        authToken: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/orders",
            "GET",
            token = authToken
        )
    }

    // Свои записи к врачу (для обновления статусов)
    suspend fun getMyConsultations(
        baseUrl: String,
        authToken: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/my-consultations",
            "GET",
            token = authToken
        )
    }

    // ── Защищённый чат клиента и врача ───────────────────────────
    suspend fun getChatMessages(
        baseUrl: String,
        consultationServerId: Int,
        authToken: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/chats/$consultationServerId/messages",
            "GET",
            token = authToken
        )
    }

    suspend fun sendChatMessage(
        baseUrl: String,
        consultationServerId: Int,
        payload: JSONObject,
        authToken: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/chats/$consultationServerId/messages",
            "POST",
            payload,
            authToken,
            readTimeoutMs = 40000
        )
    }

    suspend fun getChatAttachment(
        baseUrl: String,
        consultationServerId: Int,
        messageServerId: Int,
        authToken: String
    ): SalomatiApiResult {
        return requestJson(
            "${baseUrl.trimEnd('/')}/api/chats/$consultationServerId/messages/$messageServerId/attachment",
            "GET",
            token = authToken,
            readTimeoutMs = 40000
        )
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
                        } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            } finally {
                conn?.disconnect()
            }
        }

    private suspend fun requestJson(
        urlString: String,
        method: String,
        body: JSONObject? = null,
        token: String? = null,
        readTimeoutMs: Int = 20000
    ): SalomatiApiResult = withContext(Dispatchers.IO) {

        var conn: HttpURLConnection? = null

        try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 15000
                readTimeout = readTimeoutMs

                setRequestProperty(
                    "Content-Type",
                    "application/json; charset=UTF-8"
                )

                if (!token.isNullOrBlank()) {
                    setRequestProperty(
                        "Authorization",
                        "Bearer $token"
                    )
                }

                if (method == "POST") {
                    doOutput = true
                }
            }

            if (method == "POST" && body != null) {
                OutputStreamWriter(
                    conn.outputStream,
                    Charsets.UTF_8
                ).use { writer ->
                    writer.write(body.toString())
                }
            }

            val statusCode = conn.responseCode

            val stream = if (statusCode in 200..299) {
                conn.inputStream
            } else {
                conn.errorStream
            }

            val responseText = stream?.bufferedReader()?.use {
                it.readText()
            } ?: "{}"

            val response = JSONObject(responseText)

            val success = statusCode in 200..299

            SalomatiApiResult(
                success = success,
                data = response,
                error = if (success) null else
                    response.optString("error", "Ошибка сервера")
            )

        } catch (e: kotlinx.coroutines.CancellationException) {
    throw e
        } catch (e: Exception) {
    SalomatiApiResult(
        success = false,
        data = null,
        error = e.message ?: "Ошибка подключения"
    )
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
            } catch (e: kotlinx.coroutines.CancellationException) {
    throw e
            } catch (_: Exception) {
                false
            } finally {
                conn?.disconnect()
            }
        }
}
