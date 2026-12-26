
package com.sakhovat.pharmacy.ui

import android.content.Context
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.MedicineRepository
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.data.UserDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class SakhovatViewModel(
    repository: MedicineRepository,
    private val userDao: UserDao,
    context: Context
) : ViewModel() {

    private val preferences = context.getSharedPreferences(
        "sakhovat_session", Context.MODE_PRIVATE
    )

    val query = MutableStateFlow("")
    val language = MutableStateFlow("ru")
    val cart = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val favorites = MutableStateFlow<Set<Int>>(emptySet())

    val currentUser = MutableStateFlow<User?>(null)
    val authLoading = MutableStateFlow(true)
    val authError = MutableStateFlow("")

    val medicines: StateFlow<List<Medicine>> =
        combine(query, repository.getAll()) { text, items ->
            if (text.isBlank()) items else items.filter {
                it.nameRu.contains(text, true) ||
                it.nameTj.contains(text, true)
            }
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    init {
        val userId = preferences.getInt("user_id", -1)

        if (userId != -1) {
            viewModelScope.launch {
                currentUser.value = userDao.getById(userId)
                authLoading.value = false
            }
        } else {
            authLoading.value = false
        }
    }

    fun register(
        firstName: String,
        lastName: String,
        phone: String,
        birthDate: String,
        password: String,
        confirmPassword: String
    ) {
        viewModelScope.launch {
            authError.value = ""

            if (firstName.isBlank() || lastName.isBlank() || phone.isBlank()) {
                authError.value = "Заполните обязательные поля"
                return@launch
            }

            if (password.length < 6) {
                authError.value = "Пароль должен содержать минимум 6 символов"
                return@launch
            }

            if (password != confirmPassword) {
                authError.value = "Пароли не совпадают"
                return@launch
            }

            val normalizedPhone = normalizePhone(phone)

            if (!normalizedPhone.matches(Regex("""\+992\d{9}"""))) {
                authError.value = "Введите правильный номер +992ХХХХХХХХХ"
                return@launch
            }

            if (userDao.getByPhone(normalizedPhone) != null) {
                authError.value = "Этот номер уже зарегистрирован"
                return@launch
            }

            try {
                val user = User(
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    phone = normalizedPhone,
                    birthDate = birthDate.trim(),
                    passwordHash = hashPassword(password)
                )

                val id = userDao.register(user).toInt()
                val savedUser = userDao.getById(id)

                if (savedUser != null) {
                    preferences.edit().putInt("user_id", id).apply()
                    currentUser.value = savedUser
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e("SAKHOVAT_AUTH", "Registration failed", e)
                authError.value = "Не удалось создать аккаунт. Проверьте данные."
            }
        }
    }

    fun login(phone: String, password: String) {
        viewModelScope.launch {
            authError.value = ""

            val normalizedPhone = normalizePhone(phone)
            val user = userDao.getByPhone(normalizedPhone)

            if (user == null || !verifyPassword(password, user.passwordHash)) {
                authError.value = "Неверный номер телефона или пароль"
                return@launch
            }

            preferences.edit().putInt("user_id", user.id).apply()
            currentUser.value = user
        }
    }

    fun logout() {
        preferences.edit().remove("user_id").apply()
        currentUser.value = null
        authError.value = ""
    }

    fun updateUserPhoto(photoPath: String?) {
        viewModelScope.launch {
            val user = currentUser.value ?: return@launch
            val updatedUser = user.copy(photoUri = photoPath)
            userDao.update(updatedUser)
            currentUser.value = updatedUser
        }
    }

    fun changeLanguage() {
        language.value = if (language.value == "ru") "tj" else "ru"
    }

    fun addToCart(medicine: Medicine) {
        cart.value = cart.value.toMutableMap().apply {
            this[medicine.id] = (this[medicine.id] ?: 0) + 1
        }
    }

    fun toggleFavorite(id: Int) {
        favorites.value = favorites.value.toMutableSet().apply {
            if (!add(id)) remove(id)
        }
    }

    private fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }

        return when {
            digits.startsWith("992") -> "+$digits"
            digits.length == 9 -> "+992$digits"
            else -> "+$digits"
        }
    }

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

            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val savedHash = Base64.decode(parts[1], Base64.NO_WRAP)

            val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
            val enteredHash = SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded

            enteredHash.contentEquals(savedHash)
        } catch (e: Exception) {
            false
        }
    }

    companion object {
        fun factory(
            repository: MedicineRepository,
            userDao: UserDao,
            context: Context
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SakhovatViewModel(
                        repository,
                        userDao,
                        context.applicationContext
                    ) as T
                }
            }
    }
}
