package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.ui.SalomatiViewModel
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран авторизации и регистрации с тремя ролевыми сценариями:
 * 1. Клиент
 * 2. Врач (с заявкой на проверку)
 * 3. Владелец аптеки (с заявкой на проверку)
 */
@Composable
fun AuthScreen(
    viewModel: SalomatiViewModel,
    initialIsRegister: Boolean = false,
    onBackClick: () -> Unit,
    onSuccess: () -> Unit
) {
    var isRegister by remember { mutableStateOf(initialIsRegister) }
    var selectedRole by remember { mutableStateOf("client") } // "client", "doctor", "pharmacy"

    // Общие поля
    var phone by remember { mutableStateOf("+992") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Поля Клиента
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }

    // Поля Врача
    var doctorFullName by remember { mutableStateOf("") }
    var specialty by remember { mutableStateOf("Терапевт") }
    var education by remember { mutableStateOf("") }
    var experienceYearsText by remember { mutableStateOf("5") }
    var workplace by remember { mutableStateOf("") }
    var doctorDocuments by remember { mutableStateOf("") }
    var doctorCity by remember { mutableStateOf("Душанбе") }

    // Поля Аптеки
    var pharmacyName by remember { mutableStateOf("") }
    var ownerFullName by remember { mutableStateOf("") }
    var pharmacyCity by remember { mutableStateOf("Душанбе") }
    var pharmacyAddress by remember { mutableStateOf("") }
    var pharmacyLicense by remember { mutableStateOf("") }
    var workingHours by remember { mutableStateOf("08:00 - 22:00") }

    val authError by viewModel.authError.collectAsState()
    val authNotice by viewModel.authNotice.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()

    LaunchedEffect(currentUser) {
        if (currentUser != null && authNotice.isBlank()) {
            onSuccess()
        }
    }

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SalomatiSurface)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back),
                        tint = SalomatiTextPrimary
                    )
                }
                Text(
                    text = if (isRegister) stringResource(R.string.auth_register_title)
                           else stringResource(R.string.auth_login_title),
                    color = SalomatiTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Логотип
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .background(SalomatiGreenDark, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "S",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "SALOMATI",
                color = SalomatiGreen,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )

            Spacer(Modifier.height(20.dp))

            // Переключатель: Вход / Регистрация
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SalomatiCard)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (!isRegister) SalomatiGreen else Color.Transparent)
                        .clickable { isRegister = false }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.auth_btn_login),
                        color = if (!isRegister) Color.White else SalomatiTextSecond,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isRegister) SalomatiGreen else Color.Transparent)
                        .clickable { isRegister = true }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.auth_btn_register),
                        color = if (isRegister) Color.White else SalomatiTextSecond,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ─── ФОРМА РЕГИСТРАЦИИ С ВЫБОРОМ РОЛЕЙ ──────────────
            if (isRegister) {
                // Выбор роли: Клиент / Врач / Аптека
                Text(
                    text = stringResource(R.string.auth_select_role),
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoleSelectChip(
                        label = stringResource(R.string.role_client),
                        icon = Icons.Default.Person,
                        isSelected = selectedRole == "client",
                        onClick = { selectedRole = "client" },
                        modifier = Modifier.weight(1f)
                    )
                    RoleSelectChip(
                        label = stringResource(R.string.role_doctor),
                        icon = Icons.Default.MedicalServices,
                        isSelected = selectedRole == "doctor",
                        onClick = { selectedRole = "doctor" },
                        modifier = Modifier.weight(1f)
                    )
                    RoleSelectChip(
                        label = stringResource(R.string.role_pharmacy),
                        icon = Icons.Default.LocalPharmacy,
                        isSelected = selectedRole == "pharmacy",
                        onClick = { selectedRole = "pharmacy" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(18.dp))

                when (selectedRole) {
                    // ── 1. Сценарий: Клиент ─────────────────────────
                    "client" -> {
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { firstName = it },
                            label = { Text(stringResource(R.string.auth_first_name)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { lastName = it },
                            label = { Text(stringResource(R.string.auth_last_name)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(stringResource(R.string.auth_email)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = birthDate,
                            onValueChange = { birthDate = it },
                            label = { Text(stringResource(R.string.auth_birth_date)) },
                            placeholder = { Text("ДД.ММ.ГГГГ") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    // ── 2. Сценарий: Врач ───────────────────────────
                    "doctor" -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SalomatiCardAlt),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = "ℹ️ После подачи заявки администратор проверит квалификацию и активирует профиль врача.",
                                color = SalomatiGreen,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(12.dp),
                                lineHeight = 16.sp
                            )
                        }

                        OutlinedTextField(
                            value = doctorFullName,
                            onValueChange = { doctorFullName = it },
                            label = { Text("ФИО врача полностью") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = specialty,
                            onValueChange = { specialty = it },
                            label = { Text(stringResource(R.string.auth_specialty)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = education,
                            onValueChange = { education = it },
                            label = { Text(stringResource(R.string.auth_education)) },
                            placeholder = { Text("ТГМУ им. Абуали ибни Сино") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = experienceYearsText,
                                onValueChange = { experienceYearsText = it.filter { ch -> ch.isDigit() } },
                                label = { Text(stringResource(R.string.auth_experience)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = doctorCity,
                                onValueChange = { doctorCity = it },
                                label = { Text(stringResource(R.string.auth_city)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = workplace,
                            onValueChange = { workplace = it },
                            label = { Text(stringResource(R.string.auth_workplace)) },
                            placeholder = { Text("Больница №..., Медцентр...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = doctorDocuments,
                            onValueChange = { doctorDocuments = it },
                            label = { Text(stringResource(R.string.auth_documents)) },
                            placeholder = { Text("Серия и номер лицензии") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(stringResource(R.string.auth_email)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )
                    }

                    // ── 3. Сценарий: Владелец аптеки ────────────────
                    "pharmacy" -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SalomatiCardAlt),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = "ℹ️ После подачи заявки и проверки документов администратором аптека появится в публичном поиске.",
                                color = SalomatiGreen,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(12.dp),
                                lineHeight = 16.sp
                            )
                        }

                        OutlinedTextField(
                            value = pharmacyName,
                            onValueChange = { pharmacyName = it },
                            label = { Text(stringResource(R.string.auth_pharmacy_name)) },
                            placeholder = { Text("Аптека «Саховат» №...") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = ownerFullName,
                            onValueChange = { ownerFullName = it },
                            label = { Text("ФИО владельца / представителя") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = pharmacyCity,
                                onValueChange = { pharmacyCity = it },
                                label = { Text(stringResource(R.string.auth_city)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = workingHours,
                                onValueChange = { workingHours = it },
                                label = { Text(stringResource(R.string.auth_working_hours)) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = pharmacyAddress,
                            onValueChange = { pharmacyAddress = it },
                            label = { Text(stringResource(R.string.auth_pharmacy_address)) },
                            placeholder = { Text("ул. Рудаки, 45") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = pharmacyLicense,
                            onValueChange = { pharmacyLicense = it },
                            label = { Text(stringResource(R.string.auth_license)) },
                            placeholder = { Text("Номер лицензии Минздрава РТ") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(stringResource(R.string.auth_email)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
            }

            // ── Номер телефона (для всех) ─────────────────────────
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(stringResource(R.string.auth_phone)) },
                placeholder = { Text("+992XXXXXXXXX") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            Spacer(Modifier.height(10.dp))

            // ── Пароль (для всех) ─────────────────────────────────
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.auth_password)) },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            tint = SalomatiTextSecond
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )

            if (isRegister) {
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text(stringResource(R.string.auth_confirm_password)) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            }

            // Ошибка авторизации
            if (authError.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                val errorMsg = when (authError) {
                    "err_fill_required" -> stringResource(R.string.err_fill_required)
                    "err_password_short" -> stringResource(R.string.err_password_short)
                    "err_passwords_mismatch" -> stringResource(R.string.err_passwords_mismatch)
                    "err_phone_invalid" -> stringResource(R.string.err_phone_invalid)
                    "err_phone_exists" -> stringResource(R.string.err_phone_exists)
                    "err_wrong_credentials" -> stringResource(R.string.err_wrong_credentials)
                    else -> stringResource(R.string.err_create_account)
                }
                Text(
                    text = errorMsg,
                    color = SalomatiError,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Уведомление о заявке (для врача или аптеки)
            if (authNotice.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = SalomatiCardAlt),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("⏳", fontSize = 28.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (authNotice == "auth_doctor_pending_notice")
                                stringResource(R.string.auth_doctor_pending_notice)
                            else
                                stringResource(R.string.auth_pharmacy_pending_notice),
                            color = SalomatiGreen,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onSuccess,
                            colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
                        ) {
                            Text(stringResource(R.string.btn_continue), color = Color.White)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Кнопка действия (Войти / Зарегистрироваться)
            Button(
                onClick = {
                    if (isRegister) {
                        when (selectedRole) {
                            "client" -> {
                                viewModel.registerClient(
                                    firstName = firstName,
                                    lastName = lastName,
                                    phone = phone,
                                    email = email,
                                    birthDate = birthDate,
                                    password = password,
                                    confirmPassword = confirmPassword
                                )
                            }
                            "doctor" -> {
                                val expYears = experienceYearsText.toIntOrNull() ?: 1
                                viewModel.registerDoctor(
                                    fullName = doctorFullName,
                                    phone = phone,
                                    email = email,
                                    specialty = specialty,
                                    education = education,
                                    experienceYears = expYears,
                                    workplace = workplace,
                                    documents = doctorDocuments,
                                    city = doctorCity,
                                    password = password,
                                    confirmPassword = confirmPassword
                                )
                            }
                            "pharmacy" -> {
                                viewModel.registerPharmacy(
                                    pharmacyName = pharmacyName,
                                    ownerName = ownerFullName,
                                    phone = phone,
                                    email = email,
                                    city = pharmacyCity,
                                    address = pharmacyAddress,
                                    workingHours = workingHours,
                                    licenseNumber = pharmacyLicense,
                                    password = password,
                                    confirmPassword = confirmPassword
                                )
                            }
                        }
                    } else {
                        viewModel.login(phone = phone, password = password)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
            ) {
                Text(
                    text = if (isRegister) stringResource(R.string.auth_btn_register)
                           else stringResource(R.string.auth_btn_login),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RoleSelectChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) SalomatiGreenDark else SalomatiCard)
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else SalomatiTextSecond,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = if (isSelected) Color.White else SalomatiTextPrimary,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )
        }
    }
}
