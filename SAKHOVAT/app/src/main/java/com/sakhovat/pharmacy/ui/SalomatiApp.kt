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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

/**
 * Главный контейнер навигации SALOMATI.
 * Поддерживает открытый просмотр всех разделов без регистрации:
 * Главная, Каталог, Детали лекарства, Врачи, Аптеки, Больницы, Корзина, Избранное.
 */
@Composable
fun SalomatiApp(viewModel: SalomatiViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val allMedicines by viewModel.allMedicines.collectAsState()
    val medicines by viewModel.medicines.collectAsState()
    val doctors by viewModel.doctors.collectAsState()
    val allDoctors by viewModel.allDoctors.collectAsState()
    val pharmacies by viewModel.pharmacies.collectAsState()
    val allPharmacies by viewModel.allPharmacies.collectAsState()
    val allUsers by viewModel.allUsers.collectAsState()
    val hospitals by viewModel.hospitals.collectAsState()
    val userOrders by viewModel.userOrders.collectAsState()
    val allOrders by viewModel.allOrders.collectAsState()
    val allConsultations by viewModel.allConsultations.collectAsState()
    val userConsultations by viewModel.userConsultations.collectAsState()

    val searchQuery by viewModel.query.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()

    val cart by viewModel.cart.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    var showLanguageDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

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

            // ── 3.5 Заказы ─────────────────────────────────────────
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
                    onBackClick = { navController.popBackStack() }
                )
            }

            // ── 3.7 Кабинет аптеки ─────────────────────────────────
            composable("pharmacy_cabinet") {
                val user = currentUser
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
                AdminCabinetScreen(
                    users = allUsers,
                    doctors = allDoctors,
                    pharmacies = allPharmacies,
                    orders = allOrders,
                    consultations = allConsultations,
                    medicinesCount = allMedicines.size,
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
                    onBackClick = { navController.popBackStack() }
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
                        onBackClick = { navController.popBackStack() }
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
                        onSubmitOrder = { summary, total, address, deliveryType, pharmacyName ->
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
                    onBookConsultation = { doctor, date, time, notes ->
                        viewModel.createConsultation(
                            doctor = doctor,
                            date = date,
                            time = time,
                            notes = notes,
                            onSuccess = {}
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
                    onAddToCart = { viewModel.addToCart(it) },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onMedicineClick = { medicine ->
                        navController.navigate("medicine_detail/${medicine.id}")
                    },
                    onBackClick = { navController.popBackStack() }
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

    NavigationBar(
        containerColor = SalomatiSurface,
        contentColor = SalomatiTextPrimary
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route

            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(item.route) },
                icon = {
                    Icon(
                        item.icon,
                        contentDescription = stringResource(item.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(item.labelRes),
                        fontSize = 10.sp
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
