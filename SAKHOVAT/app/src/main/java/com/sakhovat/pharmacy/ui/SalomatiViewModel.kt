package com.sakhovat.pharmacy.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import android.widget.Toast
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.ChatMessage
import com.sakhovat.pharmacy.data.ChatMessageDao
import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.ConsultationDao
import com.sakhovat.pharmacy.data.Doctor
import com.sakhovat.pharmacy.data.DoctorDao
import com.sakhovat.pharmacy.data.FirstAidScenario
import com.sakhovat.pharmacy.data.Hospital
import com.sakhovat.pharmacy.data.HospitalDao
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.MedicineRepository
import com.sakhovat.pharmacy.data.MedicationRecommendation
import com.sakhovat.pharmacy.data.Order
import com.sakhovat.pharmacy.data.OrderDao
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.data.PharmacyDao
import com.sakhovat.pharmacy.data.PrescriptionInfo
import com.sakhovat.pharmacy.data.RecommendedMedicine
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.data.UserDao
import com.sakhovat.pharmacy.network.SalomatiApiClient
import com.sakhovat.pharmacy.util.SalomatiValidation
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import org.json.JSONObject
import org.json.JSONArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

/**
 * ViewModel платформы SALOMATI.
 * Управляет: каталогом лекарств, категориями, врачами, аптеками,
 * больницами, заказами, консультациями, корзиной, избранным, сессией пользователя и языком.
 */

 data class AdminNotification(
    val id: Long,
    val eventType: String,
    val title: String,
    val message: String,
    val userId: Long?,
    val userRole: String,
    val isRead: Boolean,
    val createdAt: Long
)

class SalomatiViewModel(
    private val repository: MedicineRepository,
    private val userDao: UserDao,
    private val doctorDao: DoctorDao,
    private val pharmacyDao: PharmacyDao,
    private val hospitalDao: HospitalDao,
    private val orderDao: OrderDao,
    private val consultationDao: ConsultationDao,
    private val chatMessageDao: ChatMessageDao,
    private val context: Context
) : ViewModel() {

    private val prefs = context.getSharedPreferences("salomati_prefs", Context.MODE_PRIVATE)

    // ── Поиск и фильтры ──────────────────────────────────────────
    val query            = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("all") // "all", "Лекарства", "Витамины", etc.

    // ── Корзина и избранное ──────────────────────────────────────
    val cart      = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val favorites = MutableStateFlow<Set<Int>>(emptySet())

    // Аптека, выбранная клиентом из рекомендации врача (для предзаполнения оформления)
    val preferredPharmacyName = MutableStateFlow<String?>(null)

    // ── Защищённый чат клиента и врача ───────────────────────────
    val activeChatKey = MutableStateFlow<String?>(null)
    val chatError = MutableStateFlow("")
    val chatMessages: StateFlow<List<ChatMessage>> =
        activeChatKey.flatMapLatest { key ->
            if (key != null) chatMessageDao.getByKey(key) else flowOf(emptyList())
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )
    private var chatPollingJob: Job? = null

    // ── Пользователь и авторизация ───────────────────────────────
    val currentUser  = MutableStateFlow<User?>(null)
    val authLoading  = MutableStateFlow(true)
    val authError    = MutableStateFlow("")
    val authNotice   = MutableStateFlow("")
    // Уведомления администратора
    val adminNotifications =
        MutableStateFlow<List<AdminNotification>>(emptyList())

    val adminUnreadCount = MutableStateFlow(0)
    // ── Потоки данных ────────────────────────────────────────────
    val allMedicines: StateFlow<List<Medicine>> =
        repository.getAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val medicines: StateFlow<List<Medicine>> =
        combine(query, selectedCategory, repository.getAll()) { text, cat, items ->
            SalomatiLogic.filterMedicines(items, category = cat, query = text)
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val doctors: StateFlow<List<Doctor>> =
        doctorDao.getAllApproved().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val allDoctors: StateFlow<List<Doctor>> =
        doctorDao.getAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val pharmacies: StateFlow<List<Pharmacy>> =
        pharmacyDao.getAllApproved().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val allPharmacies: StateFlow<List<Pharmacy>> =
        pharmacyDao.getAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )
    data class AdminRemoteUser(
        val id: Int,
        val firstName: String,
        val lastName: String,
        val phone: String,
        val email: String,
        val role: String,
        val status: String,
        val createdAt: String
    )

    val allUsers: StateFlow<List<User>> =
        userDao.getAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )
        // Пользователи, загруженные с сервера для панели администратора
    val adminRemoteUsers = MutableStateFlow<List<AdminRemoteUser>>(emptyList())
    // Заявки врачей и аптек с сервера (null — ещё не загружены)
    val adminRemoteDoctors = MutableStateFlow<List<Doctor>?>(null)
    val adminRemotePharmacies = MutableStateFlow<List<Pharmacy>?>(null)
    val adminRefreshing = MutableStateFlow(false)

    val hospitals: StateFlow<List<Hospital>> =
        hospitalDao.getAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    // ── Заказы и консультации текущего пользователя ──────────────
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val userOrders: StateFlow<List<Order>> =
        currentUser.flatMapLatest { user ->
            if (user != null) orderDao.getByUserId(user.id)
            else flowOf(emptyList())
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val allOrders: StateFlow<List<Order>> =
        orderDao.getAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    val allConsultations: StateFlow<List<Consultation>> =
        consultationDao.getAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val userConsultations: StateFlow<List<Consultation>> =
        currentUser.flatMapLatest { user ->
            if (user != null) consultationDao.getByUserId(user.id)
            else flowOf(emptyList())
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    // ── Инициализация ─────────────────────────────────────────────
    init {
        viewModelScope.launch {
            currentUser.collectLatest { user ->
                if (user == null) {
                    adminNotifications.value = emptyList()
                    adminUnreadCount.value = 0
                    return@collectLatest
                }

                // Токен устройства нужен всем ролям, чтобы получать push
                registerFcmToken()

                val role = user.role

                if (role == "client") {
                    while (true) {
                        // Если администратор удалил клиента, его серверная сессия
                        // становится недействительной — выходим из аккаунта.
                        if (!verifyRemoteSession()) break
                        refreshMyOrders()
                        refreshMyConsultations()
                        delay(30_000)
                    }
                }

                // Врач и аптека до одобрения администратором не работают с данными
                // клиентов и не получают доступ к кабинету — только ждут проверки статуса.
                if ((role == "doctor" || role == "pharmacy") && user.status != "approved") {
                    while (true) {
                        refreshMyApprovalStatus()
                        delay(5_000)
                    }
                }

                if (role == "admin" || role == "pharmacy" || role == "doctor") {
                    while (true) {
                        when (role) {
                            "admin" -> {
                                refreshAdminNotifications()
                                refreshAdminUsers()
                                refreshAdminDoctors()
                                refreshAdminPharmacies()
                                refreshStaffOrders()
                                refreshStaffConsultations()
                            }
                            "pharmacy" -> {
                                refreshStaffProfile()
                                refreshStaffOrders()
                            }
                            "doctor" -> {
                                refreshStaffProfile()
                                refreshStaffConsultations()
                            }
                        }

                        delay(15_000)
                    }
                }
            }
        }
        val userId = prefs.getInt("user_id", -1)
        if (userId != -1) {
            viewModelScope.launch {
                currentUser.value = userDao.getById(userId)
                authLoading.value = false
            }
        } else {
            authLoading.value = false
        }
    }

    // ── Управление категориями ────────────────────────────────────
    fun selectCategory(category: String) {
        selectedCategory.value = category
    }

    // ── Корзина ───────────────────────────────────────────────────
    fun addToCart(medicine: Medicine) {
        cart.value = SalomatiLogic.addToCartMap(cart.value, medicine.id)
    }

    fun removeFromCart(medicineId: Int) {
        cart.value = SalomatiLogic.removeFromCartMap(cart.value, medicineId)
    }

    fun deleteFromCart(medicineId: Int) {
        cart.value = cart.value.toMutableMap().apply {
            remove(medicineId)
        }
    }

    fun clearCart() {
        cart.value = emptyMap()
    }

    // ── Избранное ─────────────────────────────────────────────────
    fun toggleFavorite(id: Int) {
        favorites.value = favorites.value.toMutableSet().apply {
            if (!add(id)) remove(id)
        }
    }

    // ── Оформление заказа (Этап 5 + 7) ───────────────────────────
    fun createOrder(
        itemsSummary: String,
        totalAmount: Double,
        deliveryAddress: String,
        deliveryType: String = "delivery",
        pharmacyName: String = "Аптека SAKHOVAT №1",
        onSuccess: (Long) -> Unit,

    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            if (user.role != "client") return@launch
            val order = Order(
                userId          = user.id,
                itemsSummary    = itemsSummary,
                totalAmount     = totalAmount,
                deliveryAddress = deliveryAddress,
                deliveryType    = deliveryType,
                status          = "new",
                pharmacyName    = pharmacyName
            )
            val orderId = orderDao.insert(order)
            clearCart()
            onSuccess(orderId)
            launch {
                try {
                    val result = SalomatiApiClient.syncOrder(
                        baseUrl = getApiBaseUrl(),
                        botToken = getTelegramBotToken(),
                        chatId = getTelegramChatId(),
                        order = order.copy(id = orderId.toInt()),
                        authToken = prefs.getString("auth_token", "") ?: ""
                    )

                    val serverId = result?.data?.optInt("serverId", 0) ?: 0
                    if (serverId > 0) {
                        orderDao.setServerId(orderId.toInt(), serverId)
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Заказ сохранён локально, синхронизация повторится позже
                }
            }
        }
    }

    // ── Запись к врачу (Этап 5 + 10) ─────────────────────────────
    fun createConsultation(
    doctor: Doctor,
    date: String,
    time: String,
    notes: String,
    onSuccess: (Long) -> Unit,
    onError: (String) -> Unit
) {
    viewModelScope.launch {
        val user = currentUser.value
        if (user == null) {
            onError("Сначала войдите в аккаунт")
            return@launch
        }
        if (user.role != "client") {
            onError("Запись на консультацию доступна только клиентам")
            return@launch
        }

        val selectedDate = try {
            java.time.LocalDate.parse(
                date,
                java.time.format.DateTimeFormatter.ofPattern("d.M.yyyy")
            )
        } catch (e: Exception) {
            onError("Выберите правильную дату")
            return@launch
        }

        val selectedTime = try {
            java.time.LocalTime.parse(time)
        } catch (e: Exception) {
            onError("Выберите правильное время")
            return@launch
        }

        val today = java.time.LocalDate.now()

        if (selectedDate.isBefore(today)) {
            onError("Нельзя записаться на прошедшую дату")
            return@launch
        }

        if (selectedDate.isEqual(today) &&
            !selectedTime.isAfter(java.time.LocalTime.now())
        ) {
            onError("Это время уже прошло. Выберите другое")
            return@launch
        }

        val consultation = Consultation(
            userId = user.id,
            doctorId = doctor.id,
            doctorName = doctor.fullName,
            specialty = doctor.specialtyRu,
            date = date,
            time = time,
            status = "pending",
            notes = notes,
            patientName = "${user.firstName} ${user.lastName}".trim(),
            patientPhone = user.phone
        )

        val id = try {
            consultationDao.insert(consultation)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            onError("Не удалось сохранить запись. Попробуйте ещё раз")
            return@launch
        }

        onSuccess(id)

        launch {
            try {
                val result = SalomatiApiClient.syncConsultation(
                    baseUrl = getApiBaseUrl(),
                    botToken = getTelegramBotToken(),
                    chatId = getTelegramChatId(),
                    consultation = consultation.copy(id = id.toInt()),
                    authToken = prefs.getString("auth_token", "") ?: "",
                    doctorPhone = doctor.phone
                )

                val serverId = result?.data?.optInt("serverId", 0) ?: 0
                if (serverId > 0) {
                    consultationDao.setServerId(id.toInt(), serverId)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                // Ошибка синхронизации не отменяет сохранённую запись
            }
        }
    }
}

    // ── Защищённый чат: открытие, история, сообщения ─────────────
    fun chatKeyFor(consultation: Consultation): String =
        if (consultation.serverId > 0) "srv_${consultation.serverId}" else "loc_${consultation.id}"

    fun openChat(consultation: Consultation) {
        val key = chatKeyFor(consultation)
        chatError.value = ""
        chatPollingJob?.cancel()
        chatPollingJob = viewModelScope.launch {
            if (consultation.serverId > 0) {
                chatMessageDao.moveToKey("loc_${consultation.id}", key)
            }
            activeChatKey.value = key

            while (true) {
                if (consultation.serverId > 0) {
                    syncChatMessages(consultation)
                }
                delay(4_000)
            }
        }
    }

    fun closeChat() {
        chatPollingJob?.cancel()
        chatPollingJob = null
        activeChatKey.value = null
    }

    fun clearChatError() {
        chatError.value = ""
    }

    fun sendChatText(consultation: Consultation, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return

        val role = currentUser.value?.role ?: return
        if (role != "client" && role != "doctor") return

        val key = chatKeyFor(consultation)

        viewModelScope.launch {
            val localId = chatMessageDao.insert(
                ChatMessage(
                    consultationKey = key,
                    senderRole = role,
                    messageType = "text",
                    text = trimmed,
                    createdAt = System.currentTimeMillis(),
                    isRead = true
                )
            ).toInt()

            dispatchChatMessage(
                consultation = consultation,
                localId = localId,
                payload = JSONObject().apply {
                    put("type", "text")
                    put("text", trimmed)
                    put("clientMsgId", localId)
                }
            )
        }
    }

    fun sendChatAttachment(consultation: Consultation, uri: Uri, kind: String) {
        val role = currentUser.value?.role ?: return
        if (role != "client" && role != "doctor") return

        val key = chatKeyFor(consultation)

        viewModelScope.launch {
            try {
                val prepared = withContext(Dispatchers.IO) {
                    prepareChatAttachment(uri, kind)
                }

                if (prepared == null) {
                    chatError.value = "Не удалось прикрепить файл (максимум 5 МБ)"
                    return@launch
                }

                val localId = chatMessageDao.insert(
                    ChatMessage(
                        consultationKey = key,
                        senderRole = role,
                        messageType = kind,
                        attachmentName = prepared.name,
                        attachmentType = prepared.mime,
                        attachmentLocalPath = prepared.file.absolutePath,
                        createdAt = System.currentTimeMillis(),
                        isRead = true
                    )
                ).toInt()

                if (consultation.serverId > 0) {
                    val bytes = withContext(Dispatchers.IO) { prepared.file.readBytes() }
                    if (bytes.size > 6_000_000) {
                        chatError.value = "Файл слишком большой для отправки"
                        return@launch
                    }

                    val payload = JSONObject().apply {
                        put("type", kind)
                        put("attachmentName", prepared.name)
                        put("attachmentType", prepared.mime)
                        put("attachmentData", Base64.encodeToString(bytes, Base64.NO_WRAP))
                        put("clientMsgId", localId)
                    }

                    dispatchChatMessage(consultation, localId, payload)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                chatError.value = "Не удалось прикрепить файл"
            }
        }
    }

    fun sendRecommendation(
        consultation: Consultation,
        recommendation: MedicationRecommendation,
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val user = currentUser.value
        if (user?.role != "doctor") {
            onError("Только врач может отправить рекомендацию")
            return
        }

        if (recommendation.items.isEmpty()) {
            onError("Выберите хотя бы одно лекарство")
            return
        }

        if (recommendation.items.any { it.isPrescription } && recommendation.prescription == null) {
            onError("Заполните данные рецепта")
            return
        }

        val key = chatKeyFor(consultation)
        val now = System.currentTimeMillis()
        val doctorName = recommendation.doctorName.ifBlank {
            "Д-р ${user.firstName} ${user.lastName}".trim()
        }
        val finalRecommendation = recommendation.copy(
            doctorName = doctorName,
            createdAt = now
        )
        val json = finalRecommendation.toJson()

        viewModelScope.launch {
            val localId = chatMessageDao.insert(
                ChatMessage(
                    consultationKey = key,
                    senderRole = "doctor",
                    messageType = "recommendation",
                    text = finalRecommendation.comment,
                    recommendationJson = json,
                    createdAt = now,
                    isRead = true
                )
            ).toInt()

            onDone()

            if (consultation.serverId > 0) {
                val payload = JSONObject().apply {
                    put("type", "recommendation")
                    put("text", finalRecommendation.comment)
                    put("recommendation", JSONObject(json))
                    put("clientMsgId", localId)
                }

                dispatchChatMessage(consultation, localId, payload)
            }
        }
    }

    fun buyRecommendation(recommendation: MedicationRecommendation, pharmacyName: String) {
        val catalog = allMedicines.value
        val updated = cart.value.toMutableMap()

        recommendation.items.forEach { item ->
            val medicine = catalog.firstOrNull { it.id == item.medicineId }
                ?: catalog.firstOrNull { it.nameRu.equals(item.nameRu, ignoreCase = true) }

            if (medicine != null && medicine.stock > 0) {
                val quantity = item.quantity.coerceAtLeast(1)
                updated[medicine.id] = (updated[medicine.id] ?: 0) + quantity
            }
        }

        cart.value = updated
        preferredPharmacyName.value = pharmacyName
    }

    fun clearPreferredPharmacy() {
        preferredPharmacyName.value = null
    }

    private suspend fun dispatchChatMessage(
        consultation: Consultation,
        localId: Int,
        payload: JSONObject
    ) {
        if (consultation.serverId <= 0) return

        val token = prefs.getString("auth_token", "") ?: ""
        if (token.isBlank()) return

        try {
            val result = SalomatiApiClient.sendChatMessage(
                baseUrl = getApiBaseUrl(),
                consultationServerId = consultation.serverId,
                payload = payload,
                authToken = token
            )

            if (!result.success) {
                chatError.value = result.error ?: "Не удалось отправить сообщение"
                return
            }

            val serverId = result.data?.optInt("serverId", 0) ?: 0
            if (serverId > 0) {
                chatMessageDao.setServerId(localId, serverId)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            chatError.value = "Нет соединения с сервером. Сообщение появится после синхронизации"
        }
    }

    private suspend fun syncChatMessages(consultation: Consultation) {
        try {
            if (consultation.serverId <= 0) return

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.getChatMessages(
                baseUrl = getApiBaseUrl(),
                consultationServerId = consultation.serverId,
                authToken = token
            )

            if (!result.success) return

            val key = chatKeyFor(consultation)
            val array = result.data?.optJSONArray("messages") ?: return
            var hasNewMessages = false

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val serverId = item.optInt("id", 0)
                if (serverId <= 0) continue

                if (chatMessageDao.findByServerId(key, serverId) != null) continue

                val clientMsgId = item.optInt("client_msg_id", 0)
                val local = if (clientMsgId > 0) chatMessageDao.getById(clientMsgId) else null
                if (local != null && (local.consultationKey == key || local.serverId == 0)) {
                    val updated = local.copy(
                        consultationKey = key,
                        serverId = serverId
                    )
                    chatMessageDao.insert(updated)
                    continue
                }

                chatMessageDao.insert(
                    ChatMessage(
                        consultationKey = key,
                        senderRole = item.optString("sender_role", "client"),
                        messageType = item.optString("message_type", "text"),
                        text = item.optString("text", ""),
                        attachmentName = item.optString("attachment_name", ""),
                        attachmentType = item.optString("attachment_type", ""),
                        attachmentLocalPath = "",
                        recommendationJson = item.optString("recommendation_json", ""),
                        createdAt = item.optLong("created_at", System.currentTimeMillis()),
                        serverId = serverId,
                        isRead = item.optBoolean("is_read", true)
                    )
                )
                hasNewMessages = true
            }

            if (hasNewMessages) {
                chatError.value = ""
            }

            val missing = chatMessageDao.getMissingAttachments(key)
            missing.forEach { message ->
                downloadChatAttachment(consultation.serverId, message)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Повторим при следующем опросе
        }
    }

    private suspend fun downloadChatAttachment(
        consultationServerId: Int,
        message: ChatMessage
    ) {
        try {
            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank() || message.serverId <= 0) return

            val result = SalomatiApiClient.getChatAttachment(
                baseUrl = getApiBaseUrl(),
                consultationServerId = consultationServerId,
                messageServerId = message.serverId,
                authToken = token
            )

            if (!result.success) return

            val encoded = result.data?.optString("attachmentData", "") ?: ""
            if (encoded.isBlank()) return

            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            val dir = chatAttachmentsDir()
            val fallbackName = if (message.messageType == "image") "photo.jpg" else "document"
            val safeName = sanitizeFileName(message.attachmentName).ifBlank { fallbackName }
            val file = File(dir, "${message.serverId}_$safeName")
            withContext(Dispatchers.IO) {
                file.writeBytes(bytes)
            }

            if (file.exists()) {
                chatMessageDao.setAttachmentPath(message.id, file.absolutePath)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Вложение догрузится при следующем обновлении
        }
    }

    private data class PreparedChatAttachment(
        val file: File,
        val name: String,
        val mime: String
    )

    private fun prepareChatAttachment(uri: Uri, kind: String): PreparedChatAttachment? {
        val resolver = context.contentResolver

        var displayName = if (kind == "image") "photo.jpg" else "document"
        try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        val value = cursor.getString(index)
                        if (!value.isNullOrBlank()) displayName = value
                    }
                }
            }
        } catch (_: Exception) {
            // Оставляем имя по умолчанию
        }

        val mime = resolver.getType(uri)
            ?: if (kind == "image") "image/jpeg" else "application/octet-stream"
        val safeName = sanitizeFileName(displayName).ifBlank {
            if (kind == "image") "photo.jpg" else "document"
        }
        val dir = chatAttachmentsDir()
        val unique = UUID.randomUUID().toString().take(8)

        return try {
            if (kind == "image") {
                val raw = resolver.openInputStream(uri)?.use { readLimited(it, 15_000_000) }
                    ?: return null
                val compressed = compressChatImage(raw)
                val finalBytes = compressed ?: raw
                if (finalBytes.size > 5_800_000) return null

                val outputName = "${unique}_${safeName.substringBeforeLast('.').ifBlank { "photo" }}.jpg"
                val file = File(dir, outputName)
                file.writeBytes(finalBytes)
                PreparedChatAttachment(file, safeName, "image/jpeg")
            } else {
                val raw = resolver.openInputStream(uri)?.use { readLimited(it, 5_500_000) }
                    ?: return null
                val file = File(dir, "${unique}_$safeName")
                file.writeBytes(raw)
                PreparedChatAttachment(file, safeName, mime)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readLimited(input: java.io.InputStream, limit: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun compressChatImage(raw: ByteArray): ByteArray? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (bounds.outWidth / sample > 2400 || bounds.outHeight / sample > 2400) {
                sample *= 2
            }

            val decoded = BitmapFactory.decodeByteArray(
                raw,
                0,
                raw.size,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null

            val maxDim = 1600
            val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height))
            val finalBitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            if (finalBitmap !== decoded) finalBitmap.recycle()
            decoded.recycle()
            out.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    private fun chatAttachmentsDir(): File =
        File(context.filesDir, "chat_attachments").apply { mkdirs() }

    private fun sanitizeFileName(name: String): String =
        name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)

    // ── Обновление профиля ────────────────────────────────────────
    fun updateUserProfile(
        firstName: String,
        lastName: String,
        email: String,
        birthDate: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val updated = user.copy(
                firstName = firstName.trim(),
                lastName  = lastName.trim(),
                email     = email.trim(),
                birthDate = birthDate.trim()
            )
            userDao.update(updated)
            currentUser.value = updated
            onSuccess()
        }
    }

    // ── Смена пароля ──────────────────────────────────────────────
    fun changePassword(
        oldPassword: String,
        newPassword: String,
        confirmPassword: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            if (!verifyPassword(oldPassword, user.passwordHash)) {
                onError("err_old_password_wrong")
                return@launch
            }
            if (newPassword.length < 6) {
                onError("err_password_short")
                return@launch
            }
            if (newPassword != confirmPassword) {
                onError("err_passwords_mismatch")
                return@launch
            }
            val updated = user.copy(passwordHash = hashPassword(newPassword))
            userDao.update(updated)
            currentUser.value = updated
            onSuccess()
        }
    }

    // ── Регистрация Роль 1: Клиент ────────────────────────────────

    fun registerClient(
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        birthDate: String,
        password: String,
        confirmPassword: String
    ) {
        viewModelScope.launch {
            authError.value = ""
            authNotice.value = ""

            if (firstName.isBlank() || lastName.isBlank() || phone.isBlank()) {
                authError.value = "err_fill_required"
                return@launch
            }

            if (!SalomatiValidation.isValidPersonName(firstName) ||
                !SalomatiValidation.isValidPersonName(lastName)
            ) {
                authError.value = "err_name_invalid"
                return@launch
            }

            if (!SalomatiValidation.isValidEmail(email)) {
                authError.value = "err_email_invalid"
                return@launch
            }

            if (password.length < 6) {
                authError.value = "err_password_short"
                return@launch
            }

            if (password != confirmPassword) {
                authError.value = "err_passwords_mismatch"
                return@launch
            }

            val normalizedPhone = normalizePhone(phone)

            if (!normalizedPhone.matches(Regex("""\+992\d{9}"""))) {
                authError.value = "err_phone_invalid"
                return@launch
            }

            try {
                val registrationData = JSONObject().apply {
                    put("firstName", firstName.trim())
                    put("lastName", lastName.trim())
                    put("phone", normalizedPhone)
                    put("email", email.trim())
                    put("birthDate", birthDate.trim())
                    put("password", password)
                    put("role", "client")
                }

                // Регистрация на сервере
                val result = SalomatiApiClient.register(
                    getApiBaseUrl(),
                    registrationData
                )

                if (!result.success) {
                    authError.value =
                        result.data?.optString("error")
                            ?.takeIf { it.isNotBlank() }
                            ?: result.error
                            ?: "err_create_account"
                    return@launch
                }

                val response = result.data ?: run {
                    authError.value = "err_create_account"
                    return@launch
                }

                val token = response.optString("token")
                val serverUserId = response.optInt("userId")

                if (token.isBlank() || serverUserId <= 0) {
                    authError.value = "err_create_account"
                    return@launch
                }

                // Сохраняем серверную сессию
                prefs.edit()
                    .putString("auth_token", token)
                    .putInt("server_user_id", serverUserId)
                    .putString("server_role", "client")
                    .apply()

                // Сохраняем локальную копию пользователя
                val existing = userDao.getByPhone(normalizedPhone)

                val localUser = User(
                    id = existing?.id ?: 0,
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    phone = normalizedPhone,
                    email = email.trim(),
                    birthDate = birthDate.trim(),
                    passwordHash = hashPassword(password),
                    role = "client",
                    status = "approved"
                )

                val localId = if (existing == null) {
                    userDao.register(localUser).toInt()
                } else {
                    userDao.update(localUser)
                    existing.id
                }

                val savedUser = userDao.getById(localId)

                if (savedUser != null) {
                    prefs.edit().putInt("user_id", localId).apply()
                    currentUser.value = savedUser
                }

                        } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_AUTH",
                    "Client registration failed",
                    e
                )
                authError.value = "err_create_account"
            }
        }
    }


    // ── Регистрация Роль 2: Врач ──────────────────────────────────
    fun registerDoctor(
        fullName: String,
        phone: String,
        email: String,
        specialty: String,
        education: String,
        experienceYears: Int,
        workplace: String,
        documents: String,
        city: String,
        password: String,
        confirmPassword: String
    ) {
        viewModelScope.launch {
            authError.value = ""
            authNotice.value = ""

            if (fullName.isBlank() || phone.isBlank() ||
                specialty.isBlank() || workplace.isBlank()
            ) {
                authError.value = "err_fill_required"
                return@launch
            }

            if (!SalomatiValidation.isValidPersonName(fullName)) {
                authError.value = "err_name_invalid"
                return@launch
            }

            if (!SalomatiValidation.hasMeaningfulLetters(specialty) ||
                !SalomatiValidation.hasMeaningfulLetters(workplace) ||
                (education.isNotBlank() &&
                    !SalomatiValidation.hasMeaningfulLetters(education)) ||
                (city.isNotBlank() &&
                    !SalomatiValidation.isValidPlaceName(city))
            ) {
                authError.value = "err_fields_invalid"
                return@launch
            }

            if (!SalomatiValidation.isValidEmail(email)) {
                authError.value = "err_email_invalid"
                return@launch
            }

            if (password.length < 6) {
                authError.value = "err_password_short"
                return@launch
            }

            if (password != confirmPassword) {
                authError.value = "err_passwords_mismatch"
                return@launch
            }

            val normalizedPhone = normalizePhone(phone)

            if (!normalizedPhone.matches(Regex("""\+992\d{9}"""))) {
                authError.value = "err_phone_invalid"
                return@launch
            }

            try {
                val parts = fullName.trim().split(" ", limit = 2)
                val firstName = parts[0]
                val lastName = parts.getOrNull(1) ?: ""

                val registrationData = JSONObject().apply {
                    put("firstName", firstName)
                    put("lastName", lastName)
                    put("phone", normalizedPhone)
                    put("email", email.trim())
                    put("password", password)
                    put("role", "doctor")
                    put("fullName", fullName.trim())
                    put("specialty", specialty.trim())
                    put("education", education.trim())
                    put("experienceYears", experienceYears)
                    put("workplace", workplace.trim())
                    put("documents", documents.trim())
                    put("city", if (city.isBlank()) "Душанбе" else city.trim())
                }

                val result = SalomatiApiClient.register(
                    getApiBaseUrl(),
                    registrationData
                )

                if (!result.success) {
                    authError.value =
                        result.data?.optString("error")
                            ?.takeIf { it.isNotBlank() }
                            ?: result.error
                            ?: "err_create_account"
                    return@launch
                }

                val response = result.data ?: run {
                    authError.value = "err_create_account"
                    return@launch
                }

                val token = response.optString("token")
                val serverUserId = response.optInt("userId")

                if (token.isBlank() || serverUserId <= 0) {
                    authError.value = "err_create_account"
                    return@launch
                }

                val existing = userDao.getByPhone(normalizedPhone)

                val localUser = User(
                    id = existing?.id ?: 0,
                    firstName = firstName,
                    lastName = lastName,
                    phone = normalizedPhone,
                    email = email.trim(),
                    passwordHash = hashPassword(password),
                    role = "doctor",
                    status = "pending"
                )

                val localId = if (existing == null) {
                    userDao.register(localUser).toInt()
                } else {
                    userDao.update(localUser)
                    existing.id
                }

                val doctor = Doctor(
                    fullName = fullName.trim(),
                    phone = normalizedPhone,
                    email = email.trim(),
                    specialtyRu = specialty.trim(),
                    specialtyTj = specialty.trim(),
                    education = education.trim(),
                    experienceYears = experienceYears,
                    workplace = workplace.trim(),
                    documents = documents.trim(),
                    city = if (city.isBlank()) "Душанбе" else city.trim(),
                    status = "pending",
                    userId = localId
                )

                doctorDao.insert(doctor)

                prefs.edit()
                    .putString("auth_token", token)
                    .putInt("server_user_id", serverUserId)
                    .putString("server_role", "doctor")
                    .putInt("user_id", localId)
                    .apply()

                currentUser.value = userDao.getById(localId)
                authNotice.value = "auth_doctor_pending_notice"

                        } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_AUTH",
                    "Doctor registration failed",
                    e
                )
                authError.value = "err_create_account"
            }
        }
    }


    // ── Регистрация Роль 3: Владелец аптеки ────────────────────────
    fun registerPharmacy(
        pharmacyName: String,
        ownerName: String,
        phone: String,
        email: String,
        city: String,
        address: String,
        workingHours: String,
        licenseNumber: String,
        password: String,
        confirmPassword: String
    ) {
        viewModelScope.launch {
            authError.value = ""
            authNotice.value = ""

            if (pharmacyName.isBlank() || ownerName.isBlank() ||
                phone.isBlank() || address.isBlank()
            ) {
                authError.value = "err_fill_required"
                return@launch
            }

            if (!SalomatiValidation.isValidEntityName(pharmacyName)) {
                authError.value = "err_pharmacy_name_invalid"
                return@launch
            }

            if (!SalomatiValidation.isValidPersonName(ownerName)) {
                authError.value = "err_name_invalid"
                return@launch
            }

            if (!SalomatiValidation.hasMeaningfulLetters(address) ||
                (city.isNotBlank() &&
                    !SalomatiValidation.isValidPlaceName(city))
            ) {
                authError.value = "err_fields_invalid"
                return@launch
            }

            if (!SalomatiValidation.isValidEmail(email)) {
                authError.value = "err_email_invalid"
                return@launch
            }

            if (password.length < 6) {
                authError.value = "err_password_short"
                return@launch
            }

            if (password != confirmPassword) {
                authError.value = "err_passwords_mismatch"
                return@launch
            }

            val normalizedPhone = normalizePhone(phone)

            if (!normalizedPhone.matches(Regex("""\+992\d{9}"""))) {
                authError.value = "err_phone_invalid"
                return@launch
            }

            try {
                val parts = ownerName.trim().split(" ", limit = 2)
                val firstName = parts[0]
                val lastName = parts.getOrNull(1) ?: ""

                val registrationData = JSONObject().apply {
                    put("firstName", firstName)
                    put("lastName", lastName)
                    put("phone", normalizedPhone)
                    put("email", email.trim())
                    put("password", password)
                    put("role", "pharmacy")
                    put("pharmacyName", pharmacyName.trim())
                    put("ownerName", ownerName.trim())
                    put("city", if (city.isBlank()) "Душанбе" else city.trim())
                    put("address", address.trim())
                    put(
                        "workingHours",
                        if (workingHours.isBlank()) "08:00 - 22:00"
                        else workingHours.trim()
                    )
                    put("licenseNumber", licenseNumber.trim())
                }

                val result = SalomatiApiClient.register(
                    getApiBaseUrl(),
                    registrationData
                )

                if (!result.success) {
                    authError.value =
                        result.data?.optString("error")
                            ?.takeIf { it.isNotBlank() }
                            ?: result.error
                            ?: "err_create_account"
                    return@launch
                }

                val response = result.data ?: run {
                    authError.value = "err_create_account"
                    return@launch
                }

                val token = response.optString("token")
                val serverUserId = response.optInt("userId")

                if (token.isBlank() || serverUserId <= 0) {
                    authError.value = "err_create_account"
                    return@launch
                }

                val existing = userDao.getByPhone(normalizedPhone)

                val localUser = User(
                    id = existing?.id ?: 0,
                    firstName = firstName,
                    lastName = lastName,
                    phone = normalizedPhone,
                    email = email.trim(),
                    passwordHash = hashPassword(password),
                    role = "pharmacy",
                    status = "pending"
                )

                val localId = if (existing == null) {
                    userDao.register(localUser).toInt()
                } else {
                    userDao.update(localUser)
                    existing.id
                }

                val pharmacy = Pharmacy(
                    name = pharmacyName.trim(),
                    ownerName = ownerName.trim(),
                    phone = normalizedPhone,
                    email = email.trim(),
                    city = if (city.isBlank()) "Душанбе" else city.trim(),
                    address = address.trim(),
                    workingHours = if (workingHours.isBlank()) {
                        "08:00 - 22:00"
                    } else {
                        workingHours.trim()
                    },
                    licenseNumber = licenseNumber.trim(),
                    status = "pending",
                    userId = localId
                )

                pharmacyDao.insert(pharmacy)

                prefs.edit()
                    .putString("auth_token", token)
                    .putInt("server_user_id", serverUserId)
                    .putString("server_role", "pharmacy")
                    .putInt("user_id", localId)
                    .apply()

                currentUser.value = userDao.getById(localId)
                authNotice.value = "auth_pharmacy_pending_notice"

                        } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_AUTH",
                    "Pharmacy registration failed",
                    e
                )
                authError.value = "err_create_account"
            }
        }
    }


    // ── Авторизация / Вход ────────────────────────────────────────
    fun login(phone: String, password: String) {
        viewModelScope.launch {
            authError.value = ""
            authNotice.value = ""

            val normalizedPhone = normalizePhone(phone)

            if (normalizedPhone.isBlank() || password.isBlank()) {
                authError.value = "err_fill_required"
                return@launch
            }

            try {
                // Проверяем логин и пароль на сервере
                val result = SalomatiApiClient.login(
                    getApiBaseUrl(),
                    normalizedPhone,
                    password
                )

                if (!result.success) {
                    authError.value =
                        result.data?.optString("error")
                            ?.takeIf { it.isNotBlank() }
                            ?: result.error
                            ?: "err_wrong_credentials"
                    return@launch
                }

                val response = result.data ?: run {
                    authError.value = "err_wrong_credentials"
                    return@launch
                }

                val token = response.optString("token")
                val serverUserId = response.optInt("userId")
                val role = response.optString("role")
                val status = response.optString("status")

                if (token.isBlank() || serverUserId <= 0 || role.isBlank()) {
                    authError.value = "err_wrong_credentials"
                    return@launch
                }

                // Получаем локального пользователя
                val existing = userDao.getByPhone(normalizedPhone)

                val localUser = User(
                    id = existing?.id ?: 0,
                    firstName = existing?.firstName
                        ?: if (role == "admin") "Администратор" else "Пользователь",
                    lastName = existing?.lastName ?: "",
                    phone = normalizedPhone,
                    email = existing?.email ?: "",
                    birthDate = existing?.birthDate ?: "",
                    passwordHash = hashPassword(password),
                    photoUri = existing?.photoUri,
                    role = role,
                    status = status
                )

                val localId = if (existing == null) {
                    userDao.register(localUser).toInt()
                } else {
                    userDao.update(localUser)
                    existing.id
                }

                val savedUser = userDao.getById(localId)

                if (savedUser == null) {
                    authError.value = "err_wrong_credentials"
                    return@launch
                }

                // Сохраняем серверную сессию
                prefs.edit()
                    .putString("auth_token", token)
                    .putInt("server_user_id", serverUserId)
                    .putString("server_role", role)
                    .putInt("user_id", localId)
                    .apply()

                currentUser.value = savedUser

                if (status == "pending") {
                    authNotice.value = when (role) {
                        "doctor" -> "auth_doctor_pending_notice"
                        "pharmacy" -> "auth_pharmacy_pending_notice"
                        else -> ""
                    }
                }

                        } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_AUTH",
                    "Login failed",
                    e
                )
                authError.value = "err_wrong_credentials"
            }
        }
    }

    // ── Выход из аккаунта ─────────────────────────────
    fun logout() {
        val authToken = prefs.getString("auth_token", "") ?: ""
        val fcmToken = prefs.getString("fcm_token", "") ?: ""

        if (authToken.isNotBlank() && fcmToken.isNotBlank()) {
            viewModelScope.launch {
                try {
                    SalomatiApiClient.unregisterDeviceToken(
                        getApiBaseUrl(),
                        fcmToken,
                        authToken
                    )
                } catch (_: Exception) {
                    // Токен всё равно перезапишется при следующем входе
                }
            }
        }

        prefs.edit()
            .remove("user_id")
            .remove("auth_token")
            .remove("server_user_id")
            .remove("server_role")
            .apply()

        currentUser.value = null
        authError.value = ""
        authNotice.value = ""
        cart.value = emptyMap()
        favorites.value = emptySet()
        closeChat()
        preferredPharmacyName.value = null
        chatError.value = ""
        adminRemoteUsers.value = emptyList()
        adminRemoteDoctors.value = null
        adminRemotePharmacies.value = null
        adminRefreshing.value = false
    }

    // ── Управление аптекой (Этап 8) ────────────────────────────────
    suspend fun getPharmacyForUser(userId: Int): Pharmacy? {
        return pharmacyDao.getByUserId(userId)
    }

    fun updatePharmacyInfo(pharmacy: Pharmacy, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            pharmacyDao.update(pharmacy)
            onDone()
        }
    }

    fun addMedicine(medicine: Medicine, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.insert(medicine)
            onDone()
        }
    }

    fun updateMedicine(medicine: Medicine, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.update(medicine)
            onDone()
        }
    }

    fun deleteMedicine(medicine: Medicine, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.delete(medicine)
            onDone()
        }
    }

    fun updateOrderStatus(orderId: Int, newStatus: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val order = orderDao.getById(orderId) ?: return@launch

            // Аптека может менять статус только своих заказов
            if (user.role == "pharmacy") {
                if (user.status != "approved") return@launch
                val own = pharmacyDao.getByUserId(user.id) ?: return@launch
                if (own.status != "approved") return@launch
                if (!order.pharmacyName.trim().equals(own.name.trim(), ignoreCase = true)) {
                    return@launch
                }
            } else if (user.role != "admin") {
                return@launch
            }

            orderDao.updateStatus(orderId, newStatus)
            onDone()

            val serverId = order.serverId
            if (serverId > 0) {
                val authToken = prefs.getString("auth_token", "") ?: ""
                if (authToken.isNotBlank()) {
                    try {
                        SalomatiApiClient.updateOrderStatus(
                            getApiBaseUrl(),
                            serverId,
                            newStatus,
                            authToken
                        )
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Статус сохранён локально, повторная синхронизация
                        // произойдёт при следующем обновлении списка
                    }
                }
            }
        }
    }

    // ── Управление врачом (Этап 9) ─────────────────────────────────
    suspend fun getDoctorForUser(userId: Int): Doctor? {
        return doctorDao.getByUserId(userId)
    }

    fun updateDoctorInfo(doctor: Doctor, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            doctorDao.update(doctor)
            onDone()
        }
    }

    fun updateConsultationStatus(consultationId: Int, newStatus: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val consultation = consultationDao.getById(consultationId) ?: return@launch

            // Врач может менять статус только своих консультаций
            if (user.role == "doctor") {
                if (user.status != "approved") return@launch
                val doctor = doctorDao.getByUserId(user.id) ?: return@launch
                if (doctor.status != "approved") return@launch
                val owns = consultation.doctorName.trim()
                    .equals(doctor.fullName.trim(), ignoreCase = true) ||
                    (consultation.doctorName.isBlank() && consultation.doctorId == doctor.id)
                if (!owns) return@launch
            } else if (user.role != "admin") {
                return@launch
            }

            consultationDao.updateStatus(consultationId, newStatus)
            onDone()

            val serverId = consultation.serverId
            if (serverId > 0) {
                val authToken = prefs.getString("auth_token", "") ?: ""
                if (authToken.isNotBlank()) {
                    try {
                        SalomatiApiClient.updateConsultationStatus(
                            getApiBaseUrl(),
                            serverId,
                            newStatus,
                            authToken
                        )
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Локальный статус уже обновлён
                    }
                }
            }
        }
    }
        // Регистрация FCM-токена устройства (для всех ролей)
    private fun registerFcmToken() {
        val authToken = prefs.getString("auth_token", "") ?: ""
        if (authToken.isBlank()) return

        FirebaseMessaging.getInstance().token
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    android.util.Log.e(
                        "SALOMATI_FCM",
                        "FCM token error",
                        task.exception
                    )
                    return@addOnCompleteListener
                }

                val fcmToken = task.result ?: return@addOnCompleteListener
                prefs.edit().putString("fcm_token", fcmToken).apply()

                viewModelScope.launch {
                    try {
                        val result = SalomatiApiClient.registerDeviceToken(
                            getApiBaseUrl(),
                            fcmToken,
                            authToken
                        )

                        if (result.success) {
                            android.util.Log.d(
                                "SALOMATI_FCM",
                                "Device token registered"
                            )
                        } else {
                            android.util.Log.e(
                                "SALOMATI_FCM",
                                "Device token registration failed: ${result.error}"
                            )
                        }
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.e(
                            "SALOMATI_FCM",
                            "Device token registration error",
                            e
                        )
                    }
                }
            }
    }
    // Загрузка уведомлений администратора с сервера
    suspend fun refreshAdminNotifications() {
        try {
            val user = currentUser.value ?: return
            if (user.role != "admin") return

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.getAdminNotifications(
                getApiBaseUrl(),
                token
            )

            if (!result.success) return

            val response = result.data ?: return
            val array = response.optJSONArray("notifications") ?: JSONArray()

            val notifications = mutableListOf<AdminNotification>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue

                val rawCreatedAt = item.optLong("created_at")
                val createdAtMillis = if (
                    rawCreatedAt in 1L until 10_000_000_000L
                ) {
                    // Сервер хранит время в секундах, а Date/SimpleDateFormat ждут миллисекунды.
                    rawCreatedAt * 1000L
                } else {
                    rawCreatedAt
                }

                notifications.add(
                    AdminNotification(
                        id = item.optLong("id"),
                        eventType = item.optString("event_type"),
                        title = item.optString("title"),
                        message = item.optString("message"),
                        userId = if (item.isNull("user_id")) null else item.optLong("user_id"),
                        userRole = item.optString("user_role"),
                        isRead = item.optBoolean("is_read"),
                        createdAt = createdAtMillis
                    )
                )
            }

            adminNotifications.value = notifications

            // Счётчик непрочитанных: учитываем только уведомления,
            // появившиеся после последнего открытия колокольчика.
            // Так бейдж гарантированно сбрасывается после просмотра
            // и снова появляется при новом событии (даже если сервер
            // ещё не успел обновить флаг is_read).
            val lastSeenId = prefs.getLong("admin_last_seen_notification_id", 0L)
            val serverUnread = response.optInt("unreadCount").coerceAtLeast(0)
            val localUnread = notifications.count { !it.isRead && it.id > lastSeenId }
            adminUnreadCount.value = if (serverUnread == 0) 0 else localUnread
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(
                "SALOMATI_ADMIN",
                "Failed to refresh admin notifications",
                e
            )
        }
    }

    // Загрузка заказов с сервера для администратора и аптек
    suspend fun refreshStaffOrders() {
        try {
            val user = currentUser.value ?: return
            if (user.role != "admin" && user.role != "pharmacy") return

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.getStaffOrders(
                getApiBaseUrl(),
                token
            )

            if (!result.success) return

            val array = result.data?.optJSONArray("orders") ?: return

            val orders = mutableListOf<Order>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val serverId = item.optInt("id", 0)
                if (serverId <= 0) continue

                orders.add(
                    Order(
                        id = -serverId,
                        userId = 0,
                        itemsSummary = item.optString("items_summary"),
                        totalAmount = item.optDouble("total_amount", 0.0),
                        deliveryAddress = item.optString("delivery_address"),
                        deliveryType = item.optString("delivery_type", "delivery"),
                        status = item.optString("status", "new"),
                        createdAt = item.optLong("created_at", 0L),
                        pharmacyName = item.optString("pharmacy_name"),
                        serverId = serverId
                    )
                )
            }

            if (user.role == "admin") {
                orderDao.deleteServerOrders()
            }
            if (orders.isNotEmpty()) {
                orderDao.insertAll(orders)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(
                "SALOMATI_STAFF",
                "Failed to refresh staff orders",
                e
            )
        }
    }

    // Загрузка записей к врачу с сервера для администратора и врачей
    suspend fun refreshStaffConsultations() {
        try {
            val user = currentUser.value ?: return
            if (user.role != "admin" && user.role != "doctor") return

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.getStaffConsultations(
                getApiBaseUrl(),
                token
            )

            if (!result.success) return

            val array = result.data?.optJSONArray("consultations") ?: return

            val consultations = mutableListOf<Consultation>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val serverId = item.optInt("id", 0)
                if (serverId <= 0) continue

                consultations.add(
                    Consultation(
                        id = -serverId,
                        userId = item.optInt("user_id", 0),
                        doctorId = item.optInt("doctor_id", 0),
                        doctorName = item.optString("doctor_name"),
                        specialty = item.optString("specialty"),
                        date = item.optString("date"),
                        time = item.optString("time"),
                        status = item.optString("status", "pending"),
                        notes = item.optString("notes"),
                        createdAt = System.currentTimeMillis(),
                        patientName = item.optString("client_name"),
                        patientPhone = item.optString("client_phone"),
                        serverId = serverId
                    )
                )
            }

            if (user.role == "admin") {
                consultationDao.deleteServerConsultations()
            }
            if (consultations.isNotEmpty()) {
                consultationDao.insertAll(consultations)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(
                "SALOMATI_STAFF",
                "Failed to refresh staff consultations",
                e
            )
        }
    }

    // Обновление статусов своих заказов у клиента
    suspend fun refreshMyOrders() {
        try {
            val user = currentUser.value ?: return
            if (user.role != "client") return

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.getMyOrders(getApiBaseUrl(), token)
            if (!result.success) return

            val array = result.data?.optJSONArray("orders") ?: return

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue

                val localId = item.optInt("client_order_id", 0)
                if (localId <= 0) continue

                orderDao.updateStatus(
                    localId,
                    item.optString("status", "new")
                )

                val serverId = item.optInt("id", 0)
                if (serverId > 0) {
                    orderDao.setServerId(localId, serverId)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Повторим при следующем опросе
        }
    }

    // Обновление статусов своих записей к врачу у клиента
    suspend fun refreshMyConsultations() {
        try {
            val user = currentUser.value ?: return
            if (user.role != "client") return

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.getMyConsultations(
                getApiBaseUrl(),
                token
            )
            if (!result.success) return

            val array = result.data?.optJSONArray("consultations") ?: return

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue

                val localId = item.optInt("client_consult_id", 0)
                if (localId <= 0) continue

                consultationDao.updateStatus(
                    localId,
                    item.optString("status", "pending")
                )

                val serverId = item.optInt("id", 0)
                if (serverId > 0) {
                    consultationDao.setServerId(localId, serverId)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Повторим при следующем опросе
        }
    }

    // Проверка статуса одобрения врача/аптеки на сервере.
    // Пока аккаунт не одобрен администратором, кабинет и данные клиентов недоступны.
    suspend fun refreshMyApprovalStatus() {
        try {
            val user = currentUser.value ?: return
            if (user.role != "doctor" && user.role != "pharmacy") return

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.getCurrentUser(
                getApiBaseUrl(),
                token
            )
            if (!result.success) return

            val data = result.data ?: return
            val remoteStatus = data.optString("status", "")
            val remoteRole = data.optString("role", user.role)

            if (remoteStatus.isBlank()) return

            if (remoteStatus != user.status || remoteRole != user.role) {
                userDao.updateStatus(user.id, remoteStatus)
                if (remoteRole != user.role) {
                    userDao.updateRole(user.id, remoteRole)
                }

                if (user.role == "doctor") {
                    doctorDao.getByUserId(user.id)?.let { doctor ->
                        doctorDao.update(doctor.copy(status = remoteStatus))
                    }
                } else if (user.role == "pharmacy") {
                    pharmacyDao.getByUserId(user.id)?.let { pharmacy ->
                        pharmacyDao.update(pharmacy.copy(status = remoteStatus))
                    }
                }

                currentUser.value = userDao.getById(user.id)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Повторим при следующем опросе
        }
    }

    fun checkApprovalStatusNow() {
        viewModelScope.launch {
            refreshMyApprovalStatus()
        }
    }

    // Синхронизация профиля врача/аптеки с сервера.
    // Нужна после одобрения на другом устройстве: точное ФИО/название аптеки
    // используется для строгой фильтрации записей и заказов.
    suspend fun refreshStaffProfile() {
        try {
            val user = currentUser.value ?: return
            if (user.role != "doctor" && user.role != "pharmacy") return
            if (user.status != "approved") return

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.getStaffProfile(
                getApiBaseUrl(),
                token
            )
            if (!result.success) return

            val data = result.data ?: return
            val role = data.optString("role", user.role)
            val profile = data.optJSONObject("profile") ?: return
            val status = profile.optString("status", "approved").ifBlank { "approved" }

            if (role == "doctor") {
                val existing = doctorDao.getByUserId(user.id)
                val doctor = Doctor(
                    id = existing?.id ?: 0,
                    fullName = profile.optString("full_name", existing?.fullName ?: ""),
                    phone = profile.optString("phone", existing?.phone ?: user.phone),
                    email = profile.optString("email", existing?.email ?: ""),
                    specialtyRu = profile.optString("specialty", existing?.specialtyRu ?: ""),
                    specialtyTj = existing?.specialtyTj ?: "",
                    specialtyEn = existing?.specialtyEn ?: "",
                    education = profile.optString("education", existing?.education ?: ""),
                    experienceYears = profile.optInt("experience_years", existing?.experienceYears ?: 0),
                    workplace = profile.optString("workplace", existing?.workplace ?: ""),
                    documents = profile.optString("documents", existing?.documents ?: ""),
                    photoName = existing?.photoName ?: "",
                    status = status,
                    city = profile.optString("city", existing?.city ?: "Душанбе"),
                    userId = user.id
                )
                if (existing == null) {
                    doctorDao.insert(doctor)
                } else if (existing != doctor) {
                    doctorDao.update(doctor)
                }
            } else if (role == "pharmacy") {
                val existing = pharmacyDao.getByUserId(user.id)
                val pharmacy = Pharmacy(
                    id = existing?.id ?: 0,
                    name = profile.optString("name", existing?.name ?: ""),
                    ownerName = profile.optString("owner_name", existing?.ownerName ?: ""),
                    phone = profile.optString("phone", existing?.phone ?: user.phone),
                    email = profile.optString("email", existing?.email ?: ""),
                    city = profile.optString("city", existing?.city ?: "Душанбе"),
                    address = profile.optString("address", existing?.address ?: ""),
                    workingHours = profile.optString("working_hours", existing?.workingHours ?: "08:00 - 22:00"),
                    licenseNumber = profile.optString("license_number", existing?.licenseNumber ?: ""),
                    photoName = existing?.photoName ?: "",
                    status = status,
                    userId = user.id
                )
                if (existing == null) {
                    pharmacyDao.insert(pharmacy)
                } else if (existing != pharmacy) {
                    pharmacyDao.update(pharmacy)
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Повторим при следующем опросе
        }
    }

    fun refreshAdminNotificationsNow() {
        viewModelScope.launch {
            refreshAdminNotifications()
        }
    }

    /**
     * Открытие диалога уведомлений: сразу убираем красный счётчик
     * непрочитанных, отмечаем уведомления прочитанными на сервере
     * и обновляем список. Новые события снова увеличат счётчик.
     */
    fun openAdminNotificationsNow() {
        viewModelScope.launch {
            // Если список ещё не успел загрузиться, сначала получаем его,
            // чтобы запомнить самый свежий просмотренный ID.
            if (adminNotifications.value.isEmpty()) {
                refreshAdminNotifications()
            }
            markAdminNotificationsRead()
            refreshAdminNotifications()
        }
    }

    suspend fun markAdminNotificationsRead() {
        try {
            val user = currentUser.value ?: return
            if (user.role != "admin") return

            // Оптимистично очищаем бейдж и статус «Новое» в интерфейсе.
            val notifications = adminNotifications.value
            adminNotifications.value = notifications.map {
                if (it.isRead) it else it.copy(isRead = true)
            }
            adminUnreadCount.value = 0

            // Запоминаем самый свежий просмотренный ID: все события
            // до него считаются просмотренными, новые — снова дадут бейдж.
            val newestId = notifications.maxOfOrNull { it.id } ?: 0L
            val lastSeenId = prefs.getLong("admin_last_seen_notification_id", 0L)
            if (newestId > lastSeenId) {
                prefs.edit()
                    .putLong("admin_last_seen_notification_id", newestId)
                    .apply()
            }

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return

            val result = SalomatiApiClient.markAdminNotificationsRead(
                getApiBaseUrl(),
                token
            )

            if (!result.success) {
                android.util.Log.e(
                    "SALOMATI_ADMIN",
                    "Failed to mark admin notifications as read: ${result.error}"
                )
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(
                "SALOMATI_ADMIN",
                "Failed to mark admin notifications as read",
                e
            )
        }
    }

    // Загрузка пользователей с сервера для панели администратора
    suspend fun refreshAdminUsers(): Boolean {
        try {
            val user = currentUser.value ?: return false
            if (user.role != "admin") return false

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return false

            val result = SalomatiApiClient.getAdminUsers(
                getApiBaseUrl(),
                token
            )

            if (!result.success) return false

            val response = result.data ?: return false
            val array = response.optJSONArray("users") ?: JSONArray()

            val users = mutableListOf<AdminRemoteUser>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue

                users.add(
                    AdminRemoteUser(
                        id = item.optInt("id"),
                        firstName = item.optString("first_name"),
                        lastName = item.optString("last_name"),
                        phone = item.optString("phone"),
                        email = item.optString("email"),
                        role = item.optString("role"),
                        status = item.optString("status"),
                        createdAt = item.optString("created_at")
                    )
                )
            }

            adminRemoteUsers.value = users
            return true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(
                "SALOMATI_ADMIN",
                "Failed to refresh admin users",
                e
            )
            return false
        }
    }

    // Загрузка заявок врачей с сервера для панели администратора
    suspend fun refreshAdminDoctors(): Boolean {
        try {
            val user = currentUser.value ?: return false
            if (user.role != "admin") return false

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return false

            val result = SalomatiApiClient.getAdminDoctors(
                getApiBaseUrl(),
                token
            )
            if (!result.success) return false

            val response = result.data ?: return false
            val array = response.optJSONArray("doctors") ?: JSONArray()
            val doctors = mutableListOf<Doctor>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val remoteUserId = item.optInt("user_id", 0)
                if (remoteUserId <= 0) continue

                doctors.add(
                    Doctor(
                        id = remoteUserId,
                        fullName = item.optString("full_name"),
                        phone = item.optString("phone"),
                        email = item.optString("email"),
                        specialtyRu = item.optString("specialty"),
                        specialtyTj = "",
                        specialtyEn = "",
                        education = item.optString("education"),
                        experienceYears = item.optInt("experience_years", 0),
                        workplace = item.optString("workplace"),
                        documents = item.optString("documents"),
                        status = item.optString("status").ifBlank { "pending" },
                        city = item.optString("city").ifBlank { "Душанбе" },
                        userId = remoteUserId
                    )
                )
            }

            adminRemoteDoctors.value = doctors
            return true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(
                "SALOMATI_ADMIN",
                "Failed to refresh admin doctors",
                e
            )
            return false
        }
    }

    // Загрузка заявок аптек с сервера для панели администратора
    suspend fun refreshAdminPharmacies(): Boolean {
        try {
            val user = currentUser.value ?: return false
            if (user.role != "admin") return false

            val token = prefs.getString("auth_token", "") ?: ""
            if (token.isBlank()) return false

            val result = SalomatiApiClient.getAdminPharmacies(
                getApiBaseUrl(),
                token
            )
            if (!result.success) return false

            val response = result.data ?: return false
            val array = response.optJSONArray("pharmacies") ?: JSONArray()
            val pharmacies = mutableListOf<Pharmacy>()

            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val remoteUserId = item.optInt("user_id", 0)
                if (remoteUserId <= 0) continue

                pharmacies.add(
                    Pharmacy(
                        id = remoteUserId,
                        name = item.optString("name"),
                        ownerName = item.optString("owner_name"),
                        phone = item.optString("phone"),
                        email = item.optString("email"),
                        city = item.optString("city").ifBlank { "Душанбе" },
                        address = item.optString("address"),
                        workingHours = item.optString("working_hours")
                            .ifBlank { "08:00 - 22:00" },
                        licenseNumber = item.optString("license_number"),
                        status = item.optString("status").ifBlank { "pending" },
                        userId = remoteUserId
                    )
                )
            }

            adminRemotePharmacies.value = pharmacies
            return true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(
                "SALOMATI_ADMIN",
                "Failed to refresh admin pharmacies",
                e
            )
            return false
        }
    }

    // Обновление всех данных админ-панели по свайпу (Pull-to-Refresh)
    fun refreshAdminPanel() {
        if (adminRefreshing.value) return

        viewModelScope.launch {
            adminRefreshing.value = true
            try {
                val startedAt = System.currentTimeMillis()

                coroutineScope {
                    awaitAll(
                        async { refreshAdminNotifications() },
                        async { refreshAdminUsers() },
                        async { refreshAdminDoctors() },
                        async { refreshAdminPharmacies() },
                        async { refreshStaffOrders() },
                        async { refreshStaffConsultations() }
                    )
                }

                // Небольшая задержка, чтобы индикатор не мигал при быстром ответе
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < 450L) {
                    delay(450L - elapsed)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_ADMIN",
                    "Failed to refresh admin panel",
                    e
                )
            } finally {
                adminRefreshing.value = false
            }
        }
    }

    // ── Администрирование (Этап 12) ────────────────────────────────
    fun updateUserRole(userId: Int, newRole: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                userDao.updateRole(userId, newRole)

                if (currentUser.value?.id == userId) {
                    currentUser.value = userDao.getById(userId)
                }

                onDone()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_ADMIN",
                    "Failed to update user role",
                    e
                )
            }
        }
    }

    fun updateUserPhoto(path: String?) {
        viewModelScope.launch {
            try {
                val userId = currentUser.value?.id ?: return@launch

                userDao.updatePhoto(userId, path)

                currentUser.value = userDao.getById(userId)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_PROFILE",
                    "Failed to update user photo",
                    e
                )
            }
        }
    }

    private fun resolveRemoteUserId(phone: String): Int {
        val digits = phone.filter { it.isDigit() }
        if (digits.isBlank()) return 0
        return adminRemoteUsers.value.firstOrNull { remote ->
            remote.phone.filter { it.isDigit() } == digits
        }?.id ?: 0
    }

    fun updateDoctorStatus(doctorId: Int, newStatus: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val doctor = doctorDao.getById(doctorId)
                doctorDao.updateStatus(doctorId, newStatus)

                if (doctor != null) {
                    if (doctor.userId > 0) {
                        userDao.updateStatus(doctor.userId, newStatus)
                    }

                    val localUser = if (doctor.userId > 0) {
                        userDao.getById(doctor.userId)
                    } else {
                        null
                    }
                    val phone = localUser?.phone ?: doctor.phone
                    val token = prefs.getString("auth_token", "") ?: ""

                    if (token.isNotBlank()) {
                        var remoteId = resolveRemoteUserId(phone)
                        if (remoteId <= 0) {
                            refreshAdminUsers()
                            remoteId = resolveRemoteUserId(phone)
                        }
                        if (remoteId > 0) {
                            val baseUrl = getApiBaseUrl()
                            val result = SalomatiApiClient.updateAdminDoctorStatus(
                                baseUrl,
                                remoteId,
                                newStatus,
                                token
                            )
                            if (!result.success) {
                                SalomatiApiClient.updateAdminUserStatus(
                                    baseUrl,
                                    remoteId,
                                    newStatus,
                                    token
                                )
                            }
                        }
                    }
                }

                onDone()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_ADMIN",
                    "Failed to update doctor status",
                    e
                )
            }
        }
    }

    fun updatePharmacyStatus(pharmacyId: Int, newStatus: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val pharmacy = pharmacyDao.getById(pharmacyId)
                pharmacyDao.updateStatus(pharmacyId, newStatus)

                if (pharmacy != null) {
                    if (pharmacy.userId > 0) {
                        userDao.updateStatus(pharmacy.userId, newStatus)
                    }

                    val localUser = if (pharmacy.userId > 0) {
                        userDao.getById(pharmacy.userId)
                    } else {
                        null
                    }
                    val phone = localUser?.phone ?: pharmacy.phone
                    val token = prefs.getString("auth_token", "") ?: ""

                    if (token.isNotBlank()) {
                        var remoteId = resolveRemoteUserId(phone)
                        if (remoteId <= 0) {
                            refreshAdminUsers()
                            remoteId = resolveRemoteUserId(phone)
                        }
                        if (remoteId > 0) {
                            val baseUrl = getApiBaseUrl()
                            val result = SalomatiApiClient.updateAdminPharmacyStatus(
                                baseUrl,
                                remoteId,
                                newStatus,
                                token
                            )
                            if (!result.success) {
                                SalomatiApiClient.updateAdminUserStatus(
                                    baseUrl,
                                    remoteId,
                                    newStatus,
                                    token
                                )
                            }
                        }
                    }
                }

                onDone()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_ADMIN",
                    "Failed to update pharmacy status",
                    e
                )
            }
        }
    }

    // Разрешение неоднозначного совпадения телефона с удалённым пользователем
    private suspend fun findLocalUserByPhone(phone: String): User? {
        val digits = phone.filter { it.isDigit() }
        if (digits.isBlank()) return null
        return userDao.getByPhone(phone)
            ?: allUsers.value.firstOrNull { user ->
                val userDigits = user.phone.filter { it.isDigit() }
                userDigits.isNotEmpty() && (userDigits == digits || userDigits.endsWith(digits) || digits.endsWith(userDigits))
            }
    }

    fun updateRemoteUserStatus(userId: Int, newStatus: String) {
        viewModelScope.launch {
            try {
                val token = prefs.getString("auth_token", "") ?: ""
                if (token.isBlank()) return@launch

                val remote = adminRemoteUsers.value.firstOrNull { it.id == userId }
                val baseUrl = getApiBaseUrl()

                // Сначала пробуем общий эндпоинт, затем резервный по роли
                // (на случай, если сервер ещё не обновлён до новой версии API).
                var result = SalomatiApiClient.updateAdminUserStatus(
                    baseUrl,
                    userId,
                    newStatus,
                    token
                )

                if (!result.success && remote != null) {
                    result = when (remote.role) {
                        "doctor" -> SalomatiApiClient.updateAdminDoctorStatus(
                            baseUrl,
                            userId,
                            newStatus,
                            token
                        )
                        "pharmacy" -> SalomatiApiClient.updateAdminPharmacyStatus(
                            baseUrl,
                            userId,
                            newStatus,
                            token
                        )
                        else -> result
                    }
                }

                if (!result.success) {
                    android.util.Log.e(
                        "SALOMATI_ADMIN",
                        "Failed to update remote user status: ${result.error} / ${result.data}"
                    )
                    return@launch
                }

                // Сразу обновляем карточку в интерфейсе, не дожидаясь следующего опроса
                adminRemoteUsers.value = adminRemoteUsers.value.map { item ->
                    if (item.id == userId) item.copy(status = newStatus) else item
                }
                adminRemoteDoctors.value = adminRemoteDoctors.value?.map { item ->
                    if (item.id == userId) item.copy(status = newStatus) else item
                }
                adminRemotePharmacies.value = adminRemotePharmacies.value?.map { item ->
                    if (item.id == userId) item.copy(status = newStatus) else item
                }

                val local = remote?.let { findLocalUserByPhone(it.phone) }
                if (local != null) {
                    userDao.updateStatus(local.id, newStatus)
                    if (local.role == "doctor") {
                        doctorDao.getByUserId(local.id)?.let { doctor ->
                            doctorDao.update(doctor.copy(status = newStatus))
                        }
                    } else if (local.role == "pharmacy") {
                        pharmacyDao.getByUserId(local.id)?.let { pharmacy ->
                            pharmacyDao.update(pharmacy.copy(status = newStatus))
                        }
                    }
                    if (currentUser.value?.id == local.id) {
                        currentUser.value = userDao.getById(local.id)
                    }
                }

                refreshAdminUsers()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_ADMIN",
                    "Failed to update remote user status",
                    e
                )
            }
        }
    }

    private fun phoneDigits(phone: String): String = phone.filter { it.isDigit() }

    private fun phonesMatch(first: String, second: String): Boolean {
        val a = phoneDigits(first)
        val b = phoneDigits(second)
        if (a.isBlank() || b.isBlank()) return false
        if (a == b) return true
        return a.length >= 9 && b.length >= 9 &&
            (a.endsWith(b) || b.endsWith(a))
    }

    private fun showAdminToast(messageRes: Int) {
        try {
            Toast.makeText(
                context,
                context.getString(messageRes),
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            // Уведомление не критично
        }
    }

    private suspend fun deleteLocalClientCopies(phone: String) {
        val matches = userDao.getAllOnce().filter { user ->
            user.role == "client" && phonesMatch(user.phone, phone)
        }
        matches.forEach { deleteLocalClientData(it.id) }
    }

    // Удаление клиента администратором (удалённый пользователь с сервера)
    fun deleteRemoteUser(userId: Int) {
        viewModelScope.launch {
            try {
                val token = prefs.getString("auth_token", "") ?: ""
                if (token.isBlank()) {
                    showAdminToast(R.string.admin_delete_client_failed)
                    return@launch
                }

                val remote = adminRemoteUsers.value.firstOrNull { it.id == userId }
                if (remote != null && remote.role != "client") return@launch

                val result = SalomatiApiClient.deleteAdminClient(
                    getApiBaseUrl(),
                    userId,
                    token
                )

                val errorText = result.data
                    ?.optString("error")
                    ?.takeIf { it.isNotBlank() }
                    ?: result.error

                // "User not found" означает, что клиент уже удалён на сервере —
                // просто убираем его из списка.
                if (!result.success && errorText != "User not found") {
                    android.util.Log.e(
                        "SALOMATI_ADMIN",
                        "Failed to delete client: $errorText / ${result.data}"
                    )
                    showAdminToast(
                        if (errorText == "Not found") R.string.admin_delete_server_not_updated
                        else R.string.admin_delete_client_failed
                    )
                    refreshAdminUsers()
                    return@launch
                }

                adminRemoteUsers.value =
                    adminRemoteUsers.value.filterNot { it.id == userId }

                if (remote != null && remote.phone.isNotBlank()) {
                    deleteLocalClientCopies(remote.phone)
                }

                showAdminToast(R.string.admin_delete_client_success)
                refreshAdminUsers()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_ADMIN",
                    "Failed to delete remote user",
                    e
                )
                showAdminToast(R.string.admin_delete_client_failed)
            }
        }
    }

    // Удаление локального клиента (когда список пользователей взят из Room)
    fun deleteLocalUser(userId: Int) {
        viewModelScope.launch {
            try {
                val local = userDao.getById(userId) ?: return@launch
                if (local.role != "client") return@launch

                val token = prefs.getString("auth_token", "") ?: ""
                val phone = local.phone

                if (token.isNotBlank() && phone.isNotBlank()) {
                    var remote = adminRemoteUsers.value.firstOrNull {
                        it.role == "client" && phonesMatch(it.phone, phone)
                    }

                    if (remote == null) {
                        val refreshed = refreshAdminUsers()
                        remote = adminRemoteUsers.value.firstOrNull {
                            it.role == "client" && phonesMatch(it.phone, phone)
                        }
                        if (remote == null && !refreshed) {
                            showAdminToast(R.string.admin_delete_client_failed)
                            return@launch
                        }
                    }

                    val remoteUser = remote
                    if (remoteUser != null) {
                        val result = SalomatiApiClient.deleteAdminClient(
                            getApiBaseUrl(),
                            remoteUser.id,
                            token
                        )
                        val errorText = result.data
                            ?.optString("error")
                            ?.takeIf { it.isNotBlank() }
                            ?: result.error

                        if (!result.success && errorText != "User not found") {
                            android.util.Log.e(
                                "SALOMATI_ADMIN",
                                "Failed to delete local client on server: $errorText"
                            )
                            showAdminToast(
                                if (errorText == "Not found") R.string.admin_delete_server_not_updated
                                else R.string.admin_delete_client_failed
                            )
                            refreshAdminUsers()
                            return@launch
                        }

                        val remoteId = remoteUser.id
                        adminRemoteUsers.value =
                            adminRemoteUsers.value.filterNot { it.id == remoteId }
                    }
                }

                deleteLocalClientCopies(phone)
                val remaining = userDao.getById(local.id)
                if (remaining != null) {
                    deleteLocalClientData(local.id)
                }

                showAdminToast(R.string.admin_delete_client_success)
                refreshAdminUsers()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_ADMIN",
                    "Failed to delete local user",
                    e
                )
                showAdminToast(R.string.admin_delete_client_failed)
            }
        }
    }

    private suspend fun deleteLocalClientData(
        localUserId: Int,
        clearChats: Boolean = false
    ) {
        orderDao.deleteByUserId(localUserId)
        consultationDao.deleteByUserId(localUserId)
        userDao.deleteById(localUserId)
        if (clearChats) {
            chatMessageDao.deleteAll()
        }
    }

    // Проверка, что серверная сессия клиента ещё действительна.
    // Если администратор удалил клиента, сервер вернёт 401 — выходим из аккаунта
    // и очищаем локальные данные, чтобы можно было зарегистрироваться заново.
    private suspend fun verifyRemoteSession(): Boolean {
        val user = currentUser.value ?: return false
        if (user.role != "client") return true

        val token = prefs.getString("auth_token", "") ?: ""
        if (token.isBlank()) return true

        return try {
            val result = SalomatiApiClient.getCurrentUser(
                getApiBaseUrl(),
                token
            )
            if (result.success) return true

            val errorText = result.data
                ?.optString("error")
                ?.takeIf { it.isNotBlank() }
                ?: result.error

            if (
                result.data != null &&
                (errorText == "Unauthorized" || errorText == "User not found")
            ) {
                handleRevokedClientSession(user)
                false
            } else {
                // Нет связи с сервером — не выходим из аккаунта офлайн.
                true
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            true
        }
    }

    private suspend fun handleRevokedClientSession(user: User) {
        deleteLocalClientData(user.id, clearChats = true)
        logout()
        authError.value = "err_account_removed"
    }

    // ── Язык ──────────────────────────────────────────────────────
    fun getSavedLanguage(): String? =
        prefs.getString("language", null)

    fun saveLanguage(lang: String) {
        prefs.edit().putString("language", lang).apply()
    }

    // ── Серверный API и Telegram-бот (Этап 15) ───────────────────
    fun getApiBaseUrl(): String =
    "https://salomati-backend.onrender.com"

    // ── Онлайн-помощник SALOMATI AI ─────────────────────────────
    // Отправляет описание симптомов на backend, где ответ формирует
    // языковая модель. При ошибке возвращает null — экран перейдёт
    // на офлайн-инструкции.
    suspend fun askFirstAidAi(
        text: String,
        language: String
    ): FirstAidScenario? {
        return try {
            val result = SalomatiApiClient.askFirstAidAi(
                getApiBaseUrl(),
                text,
                language
            )

            if (!result.success) return null

            val json = result.data ?: return null
            if (!json.optBoolean("ok", false)) return null

            val stepsArray = json.optJSONArray("steps") ?: return null
            val steps = mutableListOf<String>()

            for (i in 0 until stepsArray.length()) {
                val step = stepsArray.optString(i).trim()
                if (step.isNotEmpty()) {
                    steps.add(step)
                }
            }

            if (steps.isEmpty()) return null

            FirstAidScenario(
                id = json.optString("category", "ai").ifBlank { "ai" },
                title = json.optString("title", "")
                    .ifBlank { "Первая помощь" },
                question = json.optString("question", "")
                    .ifBlank { "Есть ли признаки угрозы жизни?" },
                dangerAnswer = json.optBoolean("yesIsDanger", false),
                dangerNote = json.optString("dangerNote", "")
                    .ifBlank { "При ухудшении состояния немедленно звоните 103." },
                steps = steps,
                keywords = emptyList(),
                summary = json.optString("summary", "")
                    .ifBlank { null },
                emergency = json.optBoolean("emergency", false)
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun getTelegramBotToken(): String = prefs.getString("tg_bot_token", "") ?: ""
    fun getTelegramChatId(): String = prefs.getString("tg_chat_id", "") ?: ""

    fun saveServerConfig(baseUrl: String, botToken: String, chatId: String) {
        prefs.edit()
            .putString("api_base_url", baseUrl.trim())
            .putString("tg_bot_token", botToken.trim())
            .putString("tg_chat_id", chatId.trim())
            .apply()
    }

    fun testServerIntegration(
        baseUrl: String,
        botToken: String,
        chatId: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val apiOk = if (baseUrl.isNotBlank()) {
                    SalomatiApiClient.checkHealth(baseUrl)
                } else {
                    false
                }

                onResult(apiOk)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_SERVER",
                    "Server integration test failed",
                    e
                )
                onResult(false)
            }
        }
    }

    // ── Вспомогательные ───────────────────────────────────────────
    private fun normalizePhone(phone: String): String =
        SalomatiLogic.normalizePhone(phone)

    private fun hashPassword(password: String): String {
        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        val hash = SecretKeyFactory
            .getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        return Base64.encodeToString(salt, Base64.NO_WRAP) + ":" +
               Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    private fun verifyPassword(password: String, stored: String): Boolean {
        return try {
            val parts = stored.split(":")
            if (parts.size != 2) return false
            val salt        = Base64.decode(parts[0], Base64.NO_WRAP)
            val savedHash   = Base64.decode(parts[1], Base64.NO_WRAP)
            val spec        = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
            val enteredHash = SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            enteredHash.contentEquals(savedHash)
        } catch (e: Exception) {
            false
        }
    }

    // ── Фабрика ───────────────────────────────────────────────────
    companion object {
        fun factory(
            repository: MedicineRepository,
            userDao: UserDao,
            doctorDao: DoctorDao,
            pharmacyDao: PharmacyDao,
            hospitalDao: HospitalDao,
            orderDao: OrderDao,
            consultationDao: ConsultationDao,
            chatMessageDao: ChatMessageDao,
            context: Context
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SalomatiViewModel(
                    repository,
                    userDao,
                    doctorDao,
                    pharmacyDao,
                    hospitalDao,
                    orderDao,
                    consultationDao,
                    chatMessageDao,
                    context.applicationContext
                ) as T
            }
        }
    }
}
