package com.sakhovat.pharmacy.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.ui.screens.*
import com.sakhovat.pharmacy.ui.theme.*
import com.sakhovat.pharmacy.util.EmergencyDialer

/**
 * Главный контейнер навигации SALOMATI.
 * Поддерживает открытый просмотр всех разделов без регистрации:
 * Главная, Каталог, Детали лекарства, Врачи, Аптеки, Больницы, Корзина, Избранное.
 */
@Composable
fun SalomatiApp(
    viewModel: SalomatiViewModel,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    uiSize: UiSize = UiSize.STANDARD,
    onUiSizeChange: (UiSize) -> Unit = {},
    initialScreen: String? = null,
    onInitialScreenConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val currentUser by viewModel.currentUser.collectAsState()
    val authLoading by viewModel.authLoading.collectAsState()

    // Пока восстанавливается сессия, не показываем клиентскую оболочку сотруднику
    if (authLoading && currentUser == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SalomatiBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = SalomatiGreen)
        }
        return
    }

    // Сотрудники (врач, аптека, администратор) работают только в своём кабинете.
    // Клиентская навигация и функции клиента для них полностью недоступны.
    val staffRole = currentUser?.role?.takeIf { it in setOf("doctor", "pharmacy", "admin") }
    if (staffRole != null) {
        val staffUser = currentUser!!

        // Врач и аптека получают доступ к кабинету только после одобрения администратора
        if (staffRole != "admin" && staffUser.status != "approved") {
            PendingApprovalScreen(
                user = staffUser,
                onCheckStatus = { viewModel.checkApprovalStatusNow() },
                onLogout = { viewModel.logout() }
            )
            return
        }

        StaffCabinetShell(
            role = staffRole,
            viewModel = viewModel,
            initialScreen = initialScreen,
            onInitialScreenConsumed = onInitialScreenConsumed
        )
        return
    }

    val allMedicines by viewModel.allMedicines.collectAsState()
    val medicines by viewModel.medicines.collectAsState()
    val doctors by viewModel.doctors.collectAsState()
    val allDoctors by viewModel.allDoctors.collectAsState()
    val pharmacies by viewModel.pharmacies.collectAsState()
    val allPharmacies by viewModel.allPharmacies.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val adminRemoteUsers by viewModel.adminRemoteUsers.collectAsState()
    val adminRemoteDoctors by viewModel.adminRemoteDoctors.collectAsState()
    val adminRemotePharmacies by viewModel.adminRemotePharmacies.collectAsState()
    val adminRefreshing by viewModel.adminRefreshing.collectAsState()
    val hospitals by viewModel.hospitals.collectAsState()
    val userOrders by viewModel.userOrders.collectAsState()
    val allOrders by viewModel.allOrders.collectAsState()
    val allConsultations by viewModel.allConsultations.collectAsState()
    val userConsultations by viewModel.userConsultations.collectAsState()

    val searchQuery by viewModel.query.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()

    val cart by viewModel.cart.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val preferredPharmacy by viewModel.preferredPharmacyName.collectAsState()
    val adminNotifications by viewModel.adminNotifications.collectAsState()
    val adminUnreadCount by viewModel.adminUnreadCount.collectAsState()

    // Переход по нажатию на push-уведомление (только клиентская часть)
    LaunchedEffect(initialScreen, userConsultations) {
        val route = initialScreen

        if (!route.isNullOrBlank()) {
            if (route.startsWith("chat:")) {
                val chatId = route.removePrefix("chat:").toIntOrNull()
                if (chatId != null && userConsultations.any { it.serverId == chatId }) {
                    navController.navigate("chat/$chatId") {
                        launchSingleTop = true
                    }
                    onInitialScreenConsumed()
                }
            } else {
                if (
                    route in setOf(
                        "home", "quick_order", "more", "profile",
                        "orders", "consultations", "cart", "favorites",
                        "pharmacy_cabinet", "doctor_cabinet", "admin_cabinet",
                        "first_aid"
                    )
                ) {
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                }
                onInitialScreenConsumed()
            }
        }
    }

    var showLanguageDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val language = remember { viewModel.getSavedLanguage() ?: "ru" }

    val isTopLevelDestination = currentRoute in listOf("home", "quick_order", "more")

    Scaffold(
        containerColor = SalomatiBg,
        bottomBar = {
            if (isTopLevelDestination) {
                SalomatiBottomNav(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->

        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {

            // ── 1. Главный экран ──────────────────────────────────
            composable("home") {
                HomeScreen(
                    medicines = allMedicines,
                    cartCount = cart.values.sum(),
                    favorites = favorites,
                    onSearchClick = {
                        viewModel.selectCategory("all")
                        navController.navigate("catalog")
                    },
                    onSeeAllClick = {
                        viewModel.selectCategory("all")
                        navController.navigate("catalog")
                    },
                    onCategoryClick = { category ->
                        when (category) {
                            "pharmacies" -> navController.navigate("pharmacies")
                            "hospitals"  -> navController.navigate("hospitals")
                            "doctors"    -> navController.navigate("doctors")
                            "women"      -> {
                                viewModel.selectCategory("Для женщин")
                                navController.navigate("catalog")
                            }
                            else -> navController.navigate("catalog")
                        }
                    },
                    onMedicineClick = { medicine ->
                        navController.navigate("medicine_detail/${medicine.id}")
                    },
                    onAddToCart = { medicine ->
                        viewModel.addToCart(medicine)
                    },
                    onToggleFavorite = { id ->
                        viewModel.toggleFavorite(id)
                    },
                    onCartClick = {
                        navController.navigate("cart")
                    },
                    onNotificationsClick = {
                        // Уведомления (Этап 10)
                    },
                    onFirstAidClick = {
                        navController.navigate("first_aid")
                    },
                    onCallEmergency = {
                        EmergencyDialer.call(context)
                    }
                )
            }

            // ── 2. Быстрый заказ ──────────────────────────────────
            composable("quick_order") {
                QuickOrderScreen(
                    medicines = medicines,
                    cart = cart,
                    onAddToCart = { viewModel.addToCart(it) },
                    onRemoveFromCart = { viewModel.removeFromCart(it) },
                    onGoToCart = { navController.navigate("cart") }
                )
            }

            // ── 3. Раздел «Ещё» ───────────────────────────────────
            composable("more") {
                MoreScreen(
                    isLoggedIn = currentUser != null,
                    userRole = currentUser?.role,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    uiSize = uiSize,
                    onUiSizeChange = onUiSizeChange,
                    onNavigate = { destination ->
                        when (destination) {
                            "auth_login"       -> navController.navigate("auth_login")
                            "auth_register"    -> navController.navigate("auth_register")
                            "profile"          -> navController.navigate("profile")
                            "pharmacy_cabinet" -> navController.navigate("pharmacy_cabinet")
                            "doctor_cabinet"   -> navController.navigate("doctor_cabinet")
                            "admin_cabinet"    -> navController.navigate("admin_cabinet")
                            "pharmacies"       -> navController.navigate("pharmacies")
                            "doctors"          -> navController.navigate("doctors")
                            "hospitals"        -> navController.navigate("hospitals")
                            "favorites"        -> navController.navigate("favorites")
                            "orders", "consultations", "settings" -> {
                                if (currentUser == null) {
                                    navController.navigate("auth_login")
                                } else {
                                    val target = if (destination == "settings") "account_settings" else destination
                                    navController.navigate(target)
                                }
                            }
                            "language"         -> showLanguageDialog = true
                            "first_aid"        -> navController.navigate("first_aid")
                            else -> {}
                        }
                    }
                )
            }

            // ── 3.1 Авторизация (Вход) ────────────────────────────
            composable("auth_login") {
                AuthScreen(
                    viewModel = viewModel,
                    initialIsRegister = false,
                    onBackClick = { navController.popBackStack() },
                    onSuccess = { navController.popBackStack() }
                )
            }

            // ── 3.2 Регистрация (Клиент / Врач / Аптека) ──────────
            composable("auth_register") {
                AuthScreen(
                    viewModel = viewModel,
                    initialIsRegister = true,
                    onBackClick = { navController.popBackStack() },
                    onSuccess = { navController.popBackStack() }
                )
            }

            // ── 3.3 Личный кабинет ────────────────────────────────
            composable("profile") {
                val user = currentUser
                if (user != null) {
                    com.sakhovat.pharmacy.ui.screens.ProfileScreen(
                        user = user,
                        favoritesCount = favorites.size,
                        cartCount = cart.values.sum(),
                        onLanguageClick = { showLanguageDialog = true },
                        onOrdersClick = { navController.navigate("orders") },
                        onFavoritesClick = { navController.navigate("favorites") },
                        onConsultationsClick = { navController.navigate("consultations") },
                        onAccountSettingsClick = { navController.navigate("account_settings") },
                        onPharmacyCabinetClick = { navController.navigate("pharmacy_cabinet") },
                        onDoctorCabinetClick = { navController.navigate("doctor_cabinet") },
                        onAdminCabinetClick = { navController.navigate("admin_cabinet") },
                        onUpdatePhoto = { path: String? -> viewModel.updateUserPhoto(path) },
                        onLogout = {
                            viewModel.logout()
                            navController.popBackStack()
                        },
                        onBackClick = { navController.popBackStack() }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        navController.navigate("auth_login") {
                            popUpTo("profile") { inclusive = true }
                        }
                    }
                }
            }

            // ── 3.4 Настройки аккаунта ─────────────────────────────
            composable("account_settings") {
                val user = currentUser
                if (user != null) {
                    AccountSettingsScreen(
                        user = user,
                        onSaveProfile = { firstName, lastName, email, birthDate ->
                            viewModel.updateUserProfile(firstName, lastName, email, birthDate) {}
                        },
                        onChangePassword = { oldPass, newPass, confirmPass, onError, onSuccess ->
                            viewModel.changePassword(oldPass, newPass, confirmPass, onError, onSuccess)
                        },
                        onBackClick = { navController.popBackStack() }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                }
            }

            // ── 3.5 Первая помощь SALOMATI AI ─────────────────────
            composable("first_aid") {
                FirstAidScreen(
                    onBack = { navController.popBackStack() },
                    language = language,
                    onAskAi = { text, lang ->
                        viewModel.askFirstAidAi(text, lang)
                    }
                )
            }

            // ── 3.6 Заказы ─────────────────────────────────────────
            composable("orders") {
                OrdersScreen(
                    orders = userOrders,
                    onCatalogClick = {
                        viewModel.selectCategory("all")
                        navController.navigate("catalog")
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }

            // ── 3.6 Консультации ──────────────────────────────────
            composable("consultations") {
                ConsultationsScreen(
                    consultations = userConsultations,
                    onFindDoctorClick = { navController.navigate("doctors") },
                    onBackClick = { navController.popBackStack() },
                    onOpenChat = { consultation ->
                        if (consultation.serverId > 0) {
                            navController.navigate("chat/${consultation.serverId}")
                        }
                    }
                )
            }

            // ── 3.6.1 Защищённый чат с врачом ─────────────────────
            composable(
                route = "chat/{consultationId}",
                arguments = listOf(navArgument("consultationId") { type = NavType.IntType })
            ) { backStackEntry ->
                val consultationId = backStackEntry.arguments?.getInt("consultationId") ?: 0
                val consultation = userConsultations.firstOrNull { it.serverId == consultationId }
                    ?: allConsultations.firstOrNull {
                        it.serverId == consultationId && it.userId == currentUser?.id
                    }

                if (consultation != null) {
                    ChatScreen(
                        viewModel = viewModel,
                        consultation = consultation,
                        role = "client",
                        onBack = { navController.popBackStack() },
                        onOpenCheckout = { navController.navigate("checkout") }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SalomatiBg)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SalomatiGreen,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Чат недоступен",
                            color = SalomatiTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Возможно, запись ещё синхронизируется. Попробуйте позже.",
                            color = SalomatiTextSecond,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { navController.popBackStack() },
                            colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Назад", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ── 3.7 Кабинет аптеки ─────────────────────────────────
            composable("pharmacy_cabinet") {
                val user = currentUser
                if (user?.role != "pharmacy") {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
                var userPharmacy by remember { mutableStateOf<com.sakhovat.pharmacy.data.Pharmacy?>(null) }

                LaunchedEffect(user) {
                    if (user != null) {
                        val found = viewModel.getPharmacyForUser(user.id)
                        userPharmacy = found ?: pharmacies.firstOrNull() ?: com.sakhovat.pharmacy.data.Pharmacy(
                            name = "Аптека «${user.lastName}»",
                            phone = user.phone,
                            address = "г. Душанбе",
                            userId = user.id
                        )
                    }
                }

                val currentPharm = userPharmacy
                if (currentPharm != null) {
                    PharmacyCabinetScreen(
                        pharmacy = currentPharm,
                        orders = allOrders,
                        medicines = allMedicines,
                        onUpdatePharmacy = { updated ->
                            userPharmacy = updated
                            viewModel.updatePharmacyInfo(updated)
                        },
                        onAddMedicine = { med -> viewModel.addMedicine(med) },
                        onUpdateMedicine = { med -> viewModel.updateMedicine(med) },
                        onDeleteMedicine = { med -> viewModel.deleteMedicine(med) },
                        onUpdateOrderStatus = { id, status -> viewModel.updateOrderStatus(id, status) },
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }

            // ── 3.8 Кабинет врача ──────────────────────────────────
            composable("doctor_cabinet") {
                val user = currentUser
                if (user?.role != "doctor") {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
                var userDoctor by remember { mutableStateOf<com.sakhovat.pharmacy.data.Doctor?>(null) }

                LaunchedEffect(user) {
                    if (user != null) {
                        val found = viewModel.getDoctorForUser(user.id)
                        userDoctor = found ?: doctors.firstOrNull() ?: com.sakhovat.pharmacy.data.Doctor(
                            fullName = "Д-р ${user.firstName} ${user.lastName}",
                            phone = user.phone,
                            specialtyRu = "Терапевт",
                            education = "Таджикский Государственный Медицинский Университет",
                            experienceYears = 8,
                            workplace = "Городская больница №1",
                            userId = user.id
                        )
                    }
                }

                val currentDoc = userDoctor
                if (currentDoc != null) {
                    DoctorCabinetScreen(
                        doctor = currentDoc,
                        consultations = allConsultations,
                        onUpdateDoctor = { updated ->
                            userDoctor = updated
                            viewModel.updateDoctorInfo(updated)
                        },
                        onUpdateConsultationStatus = { id, status ->
                            viewModel.updateConsultationStatus(id, status)
                        },
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }

            // ── Панель администратора (Этап 12) ──────────────────────
            composable("admin_cabinet") {
                if (currentUser?.role != "admin") {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                    return@composable
                }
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
                    onBackClick = { navController.popBackStack() },
                    onUpdateUserRole = { userId, role ->
                        viewModel.updateUserRole(userId, role)
                    },
                    onUpdateDoctorStatus = { doctorId, status ->
                        viewModel.updateDoctorStatus(doctorId, status)
                    },
                    onUpdatePharmacyStatus = { pharmacyId, status ->
                        viewModel.updatePharmacyStatus(pharmacyId, status)
                    },
                    onUpdateOrderStatus = { orderId, status ->
                        viewModel.updateOrderStatus(orderId, status)
                    },
                    initialApiUrl = viewModel.getApiBaseUrl(),
                    initialBotToken = viewModel.getTelegramBotToken(),
                    initialChatId = viewModel.getTelegramChatId(),
                    onSaveServerConfig = { url, token, chat ->
                        viewModel.saveServerConfig(url, token, chat)
                    },
                    onTestServerIntegration = { url, token, chat, onResult ->
                        viewModel.testServerIntegration(url, token, chat, onResult)
                    }
                )
            }

            // ── 4. Полный каталог лекарств ────────────────────────
            composable("catalog") {
                CatalogScreen(
                    medicines = medicines,
                    searchQuery = searchQuery,
                    onSearchChange = { viewModel.query.value = it },
                    selectedCategory = selectedCategory,
                    onCategoryChange = { viewModel.selectCategory(it) },
                    favorites = favorites,
                    cart = cart,
                    onAddToCart = { viewModel.addToCart(it) },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onMedicineClick = { medicine ->
                        navController.navigate("medicine_detail/${medicine.id}")
                    },
                    onBackClick = { navController.popBackStack() },
                    onCartClick = { navController.navigate("cart") }
                )
            }

            // ── 5. Карточка препарата ─────────────────────────────
            composable(
                route = "medicine_detail/{id}",
                arguments = listOf(navArgument("id") { type = NavType.IntType })
            ) { backStackEntry ->
                val medicineId = backStackEntry.arguments?.getInt("id") ?: 0
                val medicine = allMedicines.firstOrNull { it.id == medicineId }

                if (medicine != null) {
                    val analogs = allMedicines.filter {
                        it.category.equals(medicine.category, ignoreCase = true) && it.id != medicine.id
                    }.take(6)

                    MedicineDetailScreen(
                        medicine = medicine,
                        analogs = analogs,
                        isFavorite = medicine.id in favorites,
                        cartCount = cart[medicine.id] ?: 0,
                        onAddToCart = { viewModel.addToCart(medicine) },
                        onToggleFavorite = { viewModel.toggleFavorite(medicine.id) },
                        onMedicineClick = { analog ->
                            navController.navigate("medicine_detail/${analog.id}")
                        },
                        onBackClick = { navController.popBackStack() },
                        onCartClick = { navController.navigate("cart") }
                    )
                }
            }

            // ── 6. Корзина ────────────────────────────────────────
            composable("cart") {
                CartScreen(
                    cart = cart,
                    medicines = allMedicines,
                    isLoggedIn = currentUser != null,
                    onAddToCart = { viewModel.addToCart(it) },
                    onRemoveFromCart = { viewModel.removeFromCart(it) },
                    onDeleteFromCart = { viewModel.deleteFromCart(it) },
                    onClearCart = { viewModel.clearCart() },
                    onBackClick = { navController.popBackStack() },
                    onAuthRequired = {
                        navController.navigate("auth_login")
                    },
                    onCheckout = {
                        navController.navigate("checkout")
                    }
                )
            }

            // ── 6.1 Оформление заказа ─────────────────────────────
            composable("checkout") {
                val user = currentUser
                if (user != null) {
                    CheckoutScreen(
                        user = user,
                        cart = cart,
                        medicines = allMedicines,
                        pharmacies = pharmacies,
                        initialPharmacyName = preferredPharmacy,
                        onSubmitOrder = { summary, total, address, deliveryType, pharmacyName ->
                            viewModel.clearPreferredPharmacy()
                            viewModel.createOrder(
                                itemsSummary = summary,
                                totalAmount = total,
                                deliveryAddress = address,
                                deliveryType = deliveryType,
                                pharmacyName = pharmacyName
                            ) {
                                navController.navigate("orders") {
                                    popUpTo("cart") { inclusive = true }
                                }
                            }
                        },
                        onBackClick = { navController.popBackStack() }
                    )
                } else {
                    LaunchedEffect(Unit) {
                        navController.navigate("auth_login") {
                            popUpTo("checkout") { inclusive = true }
                        }
                    }
                }
            }

            // ── 7. Врачи ──────────────────────────────────────────
            composable("doctors") {
                DoctorsScreen(
                    doctors = doctors,
                    isLoggedIn = currentUser != null,
                    onBackClick = { navController.popBackStack() },
                    onAuthRequired = {
                        navController.navigate("auth_login")
                    },
                    onBookConsultation = { doctor, date, time, notes, onSuccess, onError ->
                        viewModel.createConsultation(
                            doctor = doctor,
                            date = date,
                            time = time,
                            notes = notes,
                            onSuccess = { onSuccess() },
                            onError = onError
                        )
                    }
                )
            }

            // ── 8. Аптеки ─────────────────────────────────────────
            composable("pharmacies") {
                PharmaciesScreen(
                    pharmacies = pharmacies,
                    onBackClick = { navController.popBackStack() }
                )
            }

            // ── 9. Больницы ───────────────────────────────────────
            composable("hospitals") {
                HospitalsScreen(
                    hospitals = hospitals,
                    onBackClick = { navController.popBackStack() }
                )
            }

            // ── 10. Избранное ─────────────────────────────────────
            composable("favorites") {
                FavoritesScreen(
                    favorites = favorites,
                    medicines = allMedicines,
                    cart = cart,
                    onAddToCart = { viewModel.addToCart(it) },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onMedicineClick = { medicine ->
                        navController.navigate("medicine_detail/${medicine.id}")
                    },
                    onBackClick = { navController.popBackStack() },
                    onCartClick = { navController.navigate("cart") }
                )
            }
        }
    }

    // Диалог переключения языка
    if (showLanguageDialog) {
        val currentLang = viewModel.getSavedLanguage() ?: "ru"
        LanguageSwitchDialog(
            currentLang = currentLang,
            onSelect = { lang ->
                viewModel.saveLanguage(lang)
                showLanguageDialog = false
                (context as? Activity)?.recreate()
            },
            onDismiss = { showLanguageDialog = false }
        )
    }
}

// ─── Нижняя навигация ─────────────────────────────────────────

@Composable
private fun SalomatiBottomNav(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        BottomNavItem("home", Icons.Default.Home, R.string.nav_home),
        BottomNavItem("quick_order", Icons.Default.Bolt, R.string.nav_quick_order),
        BottomNavItem("more", Icons.Default.MoreHoriz, R.string.nav_more)
    )

    val isDark = LocalSalomatiPalette.current.isDark
    val navShape = RoundedCornerShape(26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 0.dp else 16.dp,
                    shape = navShape,
                    ambientColor = SalomatiGreen.copy(alpha = 0.20f),
                    spotColor = SalomatiGreen.copy(alpha = 0.20f)
                ),
            shape = navShape,
            color = SalomatiSurface,
            tonalElevation = 0.dp
        ) {
            NavigationBar(
                containerColor = Color.Transparent,
                tonalElevation = 0.dp
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route

                    NavigationBarItem(
                        selected = selected,
                        onClick = { onNavigate(item.route) },
                        icon = {
                            Icon(
                                item.icon,
                                contentDescription = stringResource(item.labelRes),
                                modifier = Modifier.size(23.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(item.labelRes),
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = SalomatiGreen,
                            selectedTextColor = SalomatiGreen,
                            unselectedIconColor = SalomatiTextSecond,
                            unselectedTextColor = SalomatiTextSecond,
                            indicatorColor = SalomatiCardAlt
                        )
                    )
                }
            }
        }
    }
}

private data class BottomNavItem(
    val route: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val labelRes: Int
)

@Composable
private fun LanguageSwitchDialog(
    currentLang: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val languages = listOf(
        Triple("tg", "Тоҷикӣ", "🇹🇯"),
        Triple("ru", "Русский", "🇷🇺"),
        Triple("en", "English", "🇬🇧")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        title = {
            Text(
                text = stringResource(R.string.settings_language),
                color = SalomatiTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                languages.forEach { (code, name, flag) ->
                    val isSelected = currentLang == code
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) SalomatiCardAlt else SalomatiCard)
                            .clickable { onSelect(code) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(flag, fontSize = 20.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = name,
                                color = if (isSelected) SalomatiGreen else SalomatiTextPrimary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 15.sp
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Default.Check, null, tint = SalomatiGreen)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_close), color = SalomatiGreen)
            }
        }
    )
}
