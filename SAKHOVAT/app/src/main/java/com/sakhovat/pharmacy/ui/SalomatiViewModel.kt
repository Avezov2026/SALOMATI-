package com.sakhovat.pharmacy.ui

import android.content.Context
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.ConsultationDao
import com.sakhovat.pharmacy.data.Doctor
import com.sakhovat.pharmacy.data.DoctorDao
import com.sakhovat.pharmacy.data.Hospital
import com.sakhovat.pharmacy.data.HospitalDao
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.MedicineRepository
import com.sakhovat.pharmacy.data.Order
import com.sakhovat.pharmacy.data.OrderDao
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.data.PharmacyDao
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.data.UserDao
import com.sakhovat.pharmacy.network.SalomatiApiClient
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

/**
 * ViewModel платформы SALOMATI.
 * Управляет: каталогом лекарств, категориями, врачами, аптеками,
 * больницами, заказами, консультациями, корзиной, избранным, сессией пользователя и языком.
 */
class SalomatiViewModel(
    private val repository: MedicineRepository,
    private val userDao: UserDao,
    private val doctorDao: DoctorDao,
    private val pharmacyDao: PharmacyDao,
    private val hospitalDao: HospitalDao,
    private val orderDao: OrderDao,
    private val consultationDao: ConsultationDao,
    private val context: Context
) : ViewModel() {

    private val prefs = context.getSharedPreferences("salomati_prefs", Context.MODE_PRIVATE)

    // ── Поиск и фильтры ──────────────────────────────────────────
    val query            = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("all") // "all", "Лекарства", "Витамины", etc.

    // ── Корзина и избранное ──────────────────────────────────────
    val cart      = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val favorites = MutableStateFlow<Set<Int>>(emptySet())

    // ── Пользователь и авторизация ───────────────────────────────
    val currentUser  = MutableStateFlow<User?>(null)
    val authLoading  = MutableStateFlow(true)
    val authError    = MutableStateFlow("")
    val authNotice   = MutableStateFlow("")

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

    val allUsers: StateFlow<List<User>> =
        userDao.getAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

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
        onSuccess: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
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
                SalomatiApiClient.syncOrder(
                    baseUrl = getApiBaseUrl(),
                    botToken = getTelegramBotToken(),
                    chatId = getTelegramChatId(),
                    order = order.copy(id = orderId.toInt())
                )
            }
        }
    }

    // ── Запись к врачу (Этап 5 + 10) ─────────────────────────────
    fun createConsultation(
        doctor: Doctor,
        date: String,
        time: String,
        notes: String,
        onSuccess: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val consultation = Consultation(
                userId     = user.id,
                doctorId   = doctor.id,
                doctorName = doctor.fullName,
                specialty  = doctor.specialtyRu,
                date       = date,
                time       = time,
                status     = "pending",
                notes      = notes
            )
            val id = consultationDao.insert(consultation)
            onSuccess(id)
            launch {
                SalomatiApiClient.syncConsultation(
                    baseUrl = getApiBaseUrl(),
                    botToken = getTelegramBotToken(),
                    chatId = getTelegramChatId(),
                    consultation = consultation.copy(id = id.toInt())
                )
            }
        }
    }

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
            if (userDao.getByPhone(normalizedPhone) != null) {
                authError.value = "err_phone_exists"
                return@launch
            }

            try {
                val user = User(
                    firstName    = firstName.trim(),
                    lastName     = lastName.trim(),
                    phone        = normalizedPhone,
                    email        = email.trim(),
                    birthDate    = birthDate.trim(),
                    passwordHash = hashPassword(password),
                    role         = "client",
                    status       = "approved"
                )
                val id = userDao.register(user).toInt()
                val saved = userDao.getById(id)
                if (saved != null) {
                    prefs.edit().putInt("user_id", id).apply()
                    currentUser.value = saved
                }
            } catch (e: Exception) {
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

            if (fullName.isBlank() || phone.isBlank() || specialty.isBlank() || workplace.isBlank()) {
                authError.value = "err_fill_required"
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
            if (userDao.getByPhone(normalizedPhone) != null) {
                authError.value = "err_phone_exists"
                return@launch
            }

            try {
                val parts = fullName.trim().split(" ", limit = 2)
                val firstName = parts.getOrNull(0) ?: fullName.trim()
                val lastName = parts.getOrNull(1) ?: ""

                val user = User(
                    firstName    = firstName,
                    lastName     = lastName,
                    phone        = normalizedPhone,
                    email        = email.trim(),
                    birthDate    = "",
                    passwordHash = hashPassword(password),
                    role         = "doctor",
                    status       = "pending" // На проверке администратором
                )
                val userId = userDao.register(user).toInt()

                val doctor = Doctor(
                    fullName        = fullName.trim(),
                    phone           = normalizedPhone,
                    email           = email.trim(),
                    specialtyRu     = specialty.trim(),
                    specialtyTj     = specialty.trim(),
                    education       = education.trim(),
                    experienceYears = experienceYears,
                    workplace       = workplace.trim(),
                    documents       = documents.trim(),
                    city            = if (city.isBlank()) "Душанбе" else city.trim(),
                    status          = "pending",
                    userId          = userId
                )
                doctorDao.insert(doctor)

                val savedUser = userDao.getById(userId)
                if (savedUser != null) {
                    prefs.edit().putInt("user_id", userId).apply()
                    currentUser.value = savedUser
                    authNotice.value = "auth_doctor_pending_notice"
                }
            } catch (e: Exception) {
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

            if (pharmacyName.isBlank() || ownerName.isBlank() || phone.isBlank() || address.isBlank()) {
                authError.value = "err_fill_required"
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
            if (userDao.getByPhone(normalizedPhone) != null) {
                authError.value = "err_phone_exists"
                return@launch
            }

            try {
                val parts = ownerName.trim().split(" ", limit = 2)
                val firstName = parts.getOrNull(0) ?: ownerName.trim()
                val lastName = parts.getOrNull(1) ?: ""

                val user = User(
                    firstName    = firstName,
                    lastName     = lastName,
                    phone        = normalizedPhone,
                    email        = email.trim(),
                    birthDate    = "",
                    passwordHash = hashPassword(password),
                    role         = "pharmacy",
                    status       = "pending" // На проверке администратором
                )
                val userId = userDao.register(user).toInt()

                val pharmacy = Pharmacy(
                    name          = pharmacyName.trim(),
                    ownerName     = ownerName.trim(),
                    phone         = normalizedPhone,
                    email         = email.trim(),
                    city          = if (city.isBlank()) "Душанбе" else city.trim(),
                    address       = address.trim(),
                    workingHours  = if (workingHours.isBlank()) "08:00 - 22:00" else workingHours.trim(),
                    licenseNumber = licenseNumber.trim(),
                    status        = "pending",
                    userId        = userId
                )
                pharmacyDao.insert(pharmacy)

                val savedUser = userDao.getById(userId)
                if (savedUser != null) {
                    prefs.edit().putInt("user_id", userId).apply()
                    currentUser.value = savedUser
                    authNotice.value = "auth_pharmacy_pending_notice"
                }
            } catch (e: Exception) {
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

            // Демо-аккаунт администратора платформы
            if (normalizedPhone == "+992900000000" && password == "admin123") {
                var admin = userDao.getByPhone("+992900000000")
                if (admin == null) {
                    val adminUser = User(
                        firstName    = "Администратор",
                        lastName     = "SALOMATI",
                        phone        = "+992900000000",
                        email        = "admin@salomati.tj",
                        passwordHash = hashPassword("admin123"),
                        role         = "admin",
                        status       = "approved"
                    )
                    val id = userDao.register(adminUser).toInt()
                    admin = userDao.getById(id)
                }
                if (admin != null) {
                    prefs.edit().putInt("user_id", admin.id).apply()
                    currentUser.value = admin
                    return@launch
                }
            }

            val user = userDao.getByPhone(normalizedPhone)
            if (user == null || !verifyPassword(password, user.passwordHash)) {
                authError.value = "err_wrong_credentials"
                return@launch
            }
            prefs.edit().putInt("user_id", user.id).apply()
            currentUser.value = user
        }
    }

    fun logout() {
        prefs.edit().remove("user_id").apply()
        currentUser.value = null
        authError.value   = ""
        authNotice.value  = ""
        cart.value        = emptyMap()
        favorites.value   = emptySet()
    }

    fun updateUserPhoto(photoPath: String?) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val updated = user.copy(photoUri = photoPath)
            userDao.update(updated)
            currentUser.value = updated
        }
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
            orderDao.updateStatus(orderId, newStatus)
            onDone()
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
            consultationDao.updateStatus(consultationId, newStatus)
            onDone()
        }
    }

    // ── Администрирование (Этап 12) ────────────────────────────────
    fun updateUserRole(userId: Int, newRole: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            userDao.updateRole(userId, newRole)
            if (currentUser.value?.id == userId) {
                currentUser.value = userDao.getById(userId)
            }
            onDone()
        }
    }

    fun updateDoctorStatus(doctorId: Int, newStatus: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            doctorDao.updateStatus(doctorId, newStatus)
            onDone()
        }
    }

    fun updatePharmacyStatus(pharmacyId: Int, newStatus: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            pharmacyDao.updateStatus(pharmacyId, newStatus)
            onDone()
        }
    }

    // ── Язык ──────────────────────────────────────────────────────
    fun getSavedLanguage(): String? =
        prefs.getString("language", null)

    fun saveLanguage(lang: String) {
        prefs.edit().putString("language", lang).apply()
    }

    // ── Серверный API и Telegram-бот (Этап 15) ───────────────────
    fun getApiBaseUrl(): String = prefs.getString("api_base_url", "") ?: ""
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
            val apiOk = if (baseUrl.isNotBlank()) SalomatiApiClient.checkHealth(baseUrl) else false
            val tgOk = if (botToken.isNotBlank() && chatId.isNotBlank()) {
                SalomatiApiClient.sendTelegramMessage(botToken, chatId, "✅ Тест интеграции SALOMATI")
            } else false
            onResult(apiOk || tgOk)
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
                    context.applicationContext
                ) as T
            }
        }
    }
}
