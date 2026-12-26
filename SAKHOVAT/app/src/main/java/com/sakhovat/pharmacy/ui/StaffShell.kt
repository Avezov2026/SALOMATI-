package com.sakhovat.pharmacy.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.Doctor
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.ui.screens.AdminCabinetScreen
import com.sakhovat.pharmacy.ui.screens.ChatScreen
import com.sakhovat.pharmacy.ui.screens.DoctorCabinetScreen
import com.sakhovat.pharmacy.ui.screens.PharmacyCabinetScreen
import com.sakhovat.pharmacy.ui.theme.SalomatiGreen

/**
 * Оболочка приложения для сотрудников: врач, аптека и администратор.
 *
 * Полностью заменяет клиентскую навигацию (главная, каталог, корзина, врачи и т.д.).
 * Каждая роль видит только собственный кабинет и свои рабочие разделы.
 */
@Composable
fun StaffCabinetShell(
    role: String,
    viewModel: SalomatiViewModel,
    initialScreen: String? = null,
    onInitialScreenConsumed: () -> Unit = {}
) {
    // Пуш-уведомления для сотрудников всегда ведут в их кабинет
    LaunchedEffect(initialScreen) {
        if (!initialScreen.isNullOrBlank()) {
            onInitialScreenConsumed()
        }
    }

    when (role) {
        "doctor" -> DoctorStaffCabinet(
            viewModel = viewModel,
            initialScreen = initialScreen,
            onInitialScreenConsumed = onInitialScreenConsumed
        )
        "pharmacy" -> {
            LaunchedEffect(initialScreen) {
                if (!initialScreen.isNullOrBlank()) {
                    onInitialScreenConsumed()
                }
            }
            PharmacyStaffCabinet(viewModel)
        }
        "admin" -> {
            LaunchedEffect(initialScreen) {
                if (!initialScreen.isNullOrBlank()) {
                    onInitialScreenConsumed()
                }
            }
            AdminStaffCabinet(viewModel)
        }
    }
}

@Composable
private fun DoctorStaffCabinet(
    viewModel: SalomatiViewModel,
    initialScreen: String? = null,
    onInitialScreenConsumed: () -> Unit = {}
) {
    val currentUser by viewModel.currentUser.collectAsState()
    val consultations by viewModel.allConsultations.collectAsState()
    val doctors by viewModel.doctors.collectAsState()

    var userDoctor by remember { mutableStateOf<Doctor?>(null) }
    var activeChat by remember { mutableStateOf<Consultation?>(null) }
    var startWithRecommendation by remember { mutableStateOf(false) }

    val pendingChatId = remember(initialScreen) {
        if (initialScreen != null && initialScreen.startsWith("chat:")) {
            initialScreen.removePrefix("chat:").toIntOrNull()
        } else {
            null
        }
    }

    LaunchedEffect(currentUser?.id, doctors) {
        val user = currentUser ?: return@LaunchedEffect
        val found = viewModel.getDoctorForUser(user.id)
            ?: doctors.firstOrNull { it.userId == user.id }
        userDoctor = found
            ?: userDoctor
            ?: Doctor(
                fullName = "${user.firstName} ${user.lastName}".trim(),
                phone = user.phone,
                specialtyRu = "Терапевт",
                education = "Таджикский Государственный Медицинский Университет",
                experienceYears = 8,
                workplace = "Городская больница №1",
                userId = user.id
            )
    }

    val currentDoctor = userDoctor
    val chatConsultation = activeChat

    if (currentDoctor == null) {
        StaffLoading()
        return
    }

    // Врач видит только свои записи, пациентов и консультации
    val myConsultations = remember(consultations, currentDoctor) {
        consultations.filter { item ->
            item.doctorName.trim().equals(currentDoctor.fullName.trim(), ignoreCase = true) ||
                (item.doctorName.isBlank() && item.doctorId == currentDoctor.id)
        }
    }

    LaunchedEffect(pendingChatId, myConsultations, userDoctor, initialScreen) {
        if (userDoctor == null) return@LaunchedEffect
        if (pendingChatId != null) {
            val found = myConsultations.firstOrNull { it.serverId == pendingChatId }
            if (found != null) {
                activeChat = found
                startWithRecommendation = false
                onInitialScreenConsumed()
            }
        } else if (!initialScreen.isNullOrBlank()) {
            onInitialScreenConsumed()
        }
    }

    if (chatConsultation != null) {
        ChatScreen(
            viewModel = viewModel,
            consultation = chatConsultation,
            role = "doctor",
            doctorName = currentDoctor.fullName,
            onBack = {
                activeChat = null
                startWithRecommendation = false
            },
            startWithRecommendation = startWithRecommendation
        )
        return
    }

    DoctorCabinetScreen(
        doctor = currentDoctor,
        consultations = myConsultations,
        onUpdateDoctor = { updated ->
            userDoctor = updated
            viewModel.updateDoctorInfo(updated)
        },
        onUpdateConsultationStatus = { id, status ->
            viewModel.updateConsultationStatus(id, status)
        },
        onBackClick = {},
        showBackButton = false,
        onLogout = { viewModel.logout() },
        onOpenChat = { consultation ->
            startWithRecommendation = false
            activeChat = consultation
        },
        onAddMedicines = { consultation ->
            startWithRecommendation = true
            activeChat = consultation
        }
    )
}

@Composable
private fun PharmacyStaffCabinet(viewModel: SalomatiViewModel) {
    val currentUser by viewModel.currentUser.collectAsState()
    val orders by viewModel.allOrders.collectAsState()
    val medicines by viewModel.allMedicines.collectAsState()
    val pharmacies by viewModel.pharmacies.collectAsState()

    var userPharmacy by remember { mutableStateOf<Pharmacy?>(null) }

    LaunchedEffect(currentUser?.id, pharmacies) {
        val user = currentUser ?: return@LaunchedEffect
        val found = viewModel.getPharmacyForUser(user.id)
            ?: pharmacies.firstOrNull { it.userId == user.id }
        userPharmacy = found
            ?: userPharmacy
            ?: Pharmacy(
                name = "Аптека «${user.lastName}»",
                phone = user.phone,
                address = "г. Душанбе",
                userId = user.id
            )
    }

    val currentPharmacy = userPharmacy
    if (currentPharmacy == null) {
        StaffLoading()
    } else {
        // Аптека работает только со своими заказами
        val ownOrders = remember(orders, currentPharmacy.name) {
            orders.filter { order ->
                order.pharmacyName.trim()
                    .equals(currentPharmacy.name.trim(), ignoreCase = true)
            }
        }

        PharmacyCabinetScreen(
            pharmacy = currentPharmacy,
            orders = ownOrders,
            medicines = medicines,
            onUpdatePharmacy = { updated ->
                userPharmacy = updated
                viewModel.updatePharmacyInfo(updated)
            },
            onAddMedicine = { med -> viewModel.addMedicine(med) },
            onUpdateMedicine = { med -> viewModel.updateMedicine(med) },
            onDeleteMedicine = { med -> viewModel.deleteMedicine(med) },
            onUpdateOrderStatus = { id, status -> viewModel.updateOrderStatus(id, status) },
            onBackClick = {},
            showBackButton = false,
            onLogout = { viewModel.logout() }
        )
    }
}

@Composable
private fun AdminStaffCabinet(viewModel: SalomatiViewModel) {
    val allUsers by viewModel.allUsers.collectAsState()
    val adminRemoteUsers by viewModel.adminRemoteUsers.collectAsState()
    val adminRemoteDoctors by viewModel.adminRemoteDoctors.collectAsState()
    val adminRemotePharmacies by viewModel.adminRemotePharmacies.collectAsState()
    val adminRefreshing by viewModel.adminRefreshing.collectAsState()
    val allDoctors by viewModel.allDoctors.collectAsState()
    val allPharmacies by viewModel.allPharmacies.collectAsState()
    val allOrders by viewModel.allOrders.collectAsState()
    val allConsultations by viewModel.allConsultations.collectAsState()
    val allMedicines by viewModel.allMedicines.collectAsState()
    val adminNotifications by viewModel.adminNotifications.collectAsState()
    val adminUnreadCount by viewModel.adminUnreadCount.collectAsState()

    AdminCabinetScreen(
        users = allUsers,
        remoteUsers = adminRemoteUsers,
        remoteDoctors = adminRemoteDoctors,
        remotePharmacies = adminRemotePharmacies,
        isRefreshing = adminRefreshing,
        onRefresh = { viewModel.refreshAdminPanel() },
        doctors = allDoctors,
        pharmacies = allPharmacies,
        orders = allOrders,
        consultations = allConsultations,
        medicinesCount = allMedicines.size,
        notifications = adminNotifications,
        unreadCount = adminUnreadCount,
        onBackClick = {},
        onUpdateUserRole = { userId, role ->
            viewModel.updateUserRole(userId, role)
        },
        onUpdateDoctorStatus = { doctorId, status ->
            viewModel.updateDoctorStatus(doctorId, status)
        },
        onUpdatePharmacyStatus = { pharmacyId, status ->
            viewModel.updatePharmacyStatus(pharmacyId, status)
        },
        onUpdateRemoteUserStatus = { userId, status ->
            viewModel.updateRemoteUserStatus(userId, status)
        },
        onDeleteRemoteUser = { userId ->
            viewModel.deleteRemoteUser(userId)
        },
        onDeleteLocalUser = { userId ->
            viewModel.deleteLocalUser(userId)
        },
        onUpdateOrderStatus = { orderId, status ->
            viewModel.updateOrderStatus(orderId, status)
        },
        onRefreshNotifications = {
            viewModel.openAdminNotificationsNow()
        },
        initialApiUrl = viewModel.getApiBaseUrl(),
        initialBotToken = viewModel.getTelegramBotToken(),
        initialChatId = viewModel.getTelegramChatId(),
        onSaveServerConfig = { url, token, chat ->
            viewModel.saveServerConfig(url, token, chat)
        },
        onTestServerIntegration = { url, token, chat, onResult ->
            viewModel.testServerIntegration(url, token, chat, onResult)
        },
        showBackButton = false,
        onLogout = { viewModel.logout() }
    )
}

@Composable
private fun StaffLoading() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = SalomatiGreen)
    }
}
