package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
 * Современный экран входа и регистрации (клиент / врач / аптека):
 * крупный бренд-блок, сегментированный переключатель, аккуратные поля
 * и понятные подсказки о проверке документов.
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
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = SalomatiSurface,
                    shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                ) {
                    IconButton(onClick = onBackClick, modifier = Modifier.size(42.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = SalomatiTextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Text(
                    text = if (isRegister) stringResource(R.string.auth_register_title)
                           else stringResource(R.string.auth_login_title),
                    color = SalomatiTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))

            AuthBrandHeader()

            Spacer(Modifier.height(22.dp))

            AuthModeSwitch(
                isRegister = isRegister,
                onChange = { isRegister = it }
            )

            Spacer(Modifier.height(18.dp))

            // ─── Регистрация: выбор роли и поля ─────────────────
            if (isRegister) {
                Text(
                    text = stringResource(R.string.auth_select_role),
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoleChip(
                        label = stringResource(R.string.role_client),
                        icon = Icons.Rounded.Person,
                        isSelected = selectedRole == "client",
                        onClick = { selectedRole = "client" },
                        modifier = Modifier.weight(1f)
                    )
                    RoleChip(
                        label = stringResource(R.string.role_doctor),
                        icon = Icons.Rounded.MedicalServices,
                        isSelected = selectedRole == "doctor",
                        onClick = { selectedRole = "doctor" },
                        modifier = Modifier.weight(1f)
                    )
                    RoleChip(
                        label = stringResource(R.string.role_pharmacy),
                        icon = Icons.Rounded.LocalPharmacy,
                        isSelected = selectedRole == "pharmacy",
                        onClick = { selectedRole = "pharmacy" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(16.dp))

                when (selectedRole) {
                    // ── 1. Клиент ────────────────────────────────
                    "client" -> {
                        AuthField(
                            value = firstName,
                            onValueChange = { firstName = it },
                            label = stringResource(R.string.auth_first_name),
                            icon = Icons.Rounded.Person
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = lastName,
                            onValueChange = { lastName = it },
                            label = stringResource(R.string.auth_last_name),
                            icon = Icons.Rounded.Badge
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = email,
                            onValueChange = { email = it },
                            label = stringResource(R.string.auth_email),
                            icon = Icons.Rounded.Email,
                            keyboardType = KeyboardType.Email
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = birthDate,
                            onValueChange = { birthDate = it },
                            label = stringResource(R.string.auth_birth_date),
                            placeholder = "ДД.ММ.ГГГГ",
                            icon = Icons.Rounded.CalendarMonth
                        )
                    }

                    // ── 2. Врач ──────────────────────────────────
                    "doctor" -> {
                        InfoNotice(
                            text = "После подачи заявки администратор проверит квалификацию и активирует профиль врача."
                        )

                        Spacer(Modifier.height(12.dp))

                        AuthField(
                            value = doctorFullName,
                            onValueChange = { doctorFullName = it },
                            label = "ФИО врача полностью",
                            icon = Icons.Rounded.Person
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = specialty,
                            onValueChange = { specialty = it },
                            label = stringResource(R.string.auth_specialty),
                            icon = Icons.Rounded.MedicalServices
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = education,
                            onValueChange = { education = it },
                            label = stringResource(R.string.auth_education),
                            placeholder = "ТГМУ им. Абуали ибни Сино",
                            icon = Icons.Rounded.School
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AuthField(
                                value = experienceYearsText,
                                onValueChange = { experienceYearsText = it.filter { ch -> ch.isDigit() } },
                                label = stringResource(R.string.auth_experience),
                                icon = Icons.Rounded.WorkHistory,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                            AuthField(
                                value = doctorCity,
                                onValueChange = { doctorCity = it },
                                label = stringResource(R.string.auth_city),
                                icon = Icons.Rounded.LocationOn,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = workplace,
                            onValueChange = { workplace = it },
                            label = stringResource(R.string.auth_workplace),
                            placeholder = "Больница №..., Медцентр...",
                            icon = Icons.Rounded.Business
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = doctorDocuments,
                            onValueChange = { doctorDocuments = it },
                            label = stringResource(R.string.auth_documents),
                            placeholder = "Серия и номер лицензии",
                            icon = Icons.Rounded.Description
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = email,
                            onValueChange = { email = it },
                            label = stringResource(R.string.auth_email),
                            icon = Icons.Rounded.Email,
                            keyboardType = KeyboardType.Email
                        )
                    }

                    // ── 3. Аптека ────────────────────────────────
                    "pharmacy" -> {
                        InfoNotice(
                            text = "После подачи заявки и проверки документов администратором аптека появится в публичном поиске."
                        )

                        Spacer(Modifier.height(12.dp))

                        AuthField(
                            value = pharmacyName,
                            onValueChange = { pharmacyName = it },
                            label = stringResource(R.string.auth_pharmacy_name),
                            placeholder = "Аптека «Саховат» №...",
                            icon = Icons.Rounded.LocalPharmacy
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = ownerFullName,
                            onValueChange = { ownerFullName = it },
                            label = "ФИО владельца / представителя",
                            icon = Icons.Rounded.Person
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AuthField(
                                value = pharmacyCity,
                                onValueChange = { pharmacyCity = it },
                                label = stringResource(R.string.auth_city),
                                icon = Icons.Rounded.LocationOn,
                                modifier = Modifier.weight(1f)
                            )
                            AuthField(
                                value = workingHours,
                                onValueChange = { workingHours = it },
                                label = stringResource(R.string.auth_working_hours),
                                icon = Icons.Rounded.Schedule,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = pharmacyAddress,
                            onValueChange = { pharmacyAddress = it },
                            label = stringResource(R.string.auth_pharmacy_address),
                            placeholder = "ул. Рудаки, 45",
                            icon = Icons.Rounded.Place
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = pharmacyLicense,
                            onValueChange = { pharmacyLicense = it },
                            label = stringResource(R.string.auth_license),
                            placeholder = "Номер лицензии Минздрава РТ",
                            icon = Icons.Rounded.VerifiedUser
                        )
                        Spacer(Modifier.height(10.dp))
                        AuthField(
                            value = email,
                            onValueChange = { email = it },
                            label = stringResource(R.string.auth_email),
                            icon = Icons.Rounded.Email,
                            keyboardType = KeyboardType.Email
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
            }

            // ── Телефон ──────────────────────────────────────────
            AuthField(
                value = phone,
                onValueChange = { phone = it },
                label = stringResource(R.string.auth_phone),
                placeholder = "+992XXXXXXXXX",
                icon = Icons.Rounded.Phone,
                keyboardType = KeyboardType.Phone
            )

            Spacer(Modifier.height(10.dp))

            // ── Пароль ───────────────────────────────────────────
            AuthField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(R.string.auth_password),
                icon = Icons.Rounded.Lock,
                keyboardType = KeyboardType.Password,
                isPassword = true,
                passwordVisible = passwordVisible,
                onToggleVisibility = { passwordVisible = !passwordVisible }
            )

            if (isRegister) {
                Spacer(Modifier.height(10.dp))
                AuthField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = stringResource(R.string.auth_confirm_password),
                    icon = Icons.Rounded.Lock,
                    keyboardType = KeyboardType.Password,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onToggleVisibility = { passwordVisible = !passwordVisible }
                )
            }

            // ── Ошибка ───────────────────────────────────────────
            if (authError.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                val errorMsg = when (authError) {
                    "err_fill_required" -> stringResource(R.string.err_fill_required)
                    "err_password_short" -> stringResource(R.string.err_password_short)
                    "err_passwords_mismatch" -> stringResource(R.string.err_passwords_mismatch)
                    "err_phone_invalid" -> stringResource(R.string.err_phone_invalid)
                    "err_phone_exists" -> stringResource(R.string.err_phone_exists)
                    "err_name_invalid" -> stringResource(R.string.err_name_invalid)
                    "err_pharmacy_name_invalid" -> stringResource(R.string.err_pharmacy_name_invalid)
                    "err_email_invalid" -> stringResource(R.string.err_email_invalid)
                    "err_fields_invalid" -> stringResource(R.string.err_fields_invalid)
                    "err_create_account" -> stringResource(R.string.err_create_account)
                    "err_wrong_credentials" -> stringResource(R.string.err_wrong_credentials)
                    "err_account_removed" -> stringResource(R.string.err_account_removed)
                    else -> authError
                }
                ErrorBanner(text = errorMsg)
            }

            // ── Уведомление о заявке ─────────────────────────────
            if (authNotice.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                PendingNoticeCard(
                    text = if (authNotice == "auth_doctor_pending_notice")
                        stringResource(R.string.auth_doctor_pending_notice)
                    else
                        stringResource(R.string.auth_pharmacy_pending_notice),
                    onContinue = onSuccess
                )
            }

            Spacer(Modifier.height(20.dp))

            // ── Кнопка действия ──────────────────────────────────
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
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
            ) {
                Icon(
                    if (isRegister) Icons.Rounded.PersonAdd else Icons.AutoMirrored.Rounded.Login,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isRegister) stringResource(R.string.auth_btn_register)
                           else stringResource(R.string.auth_btn_login),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            TextButton(
                onClick = { isRegister = !isRegister },
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = if (isRegister) stringResource(R.string.auth_has_account)
                           else stringResource(R.string.auth_no_account),
                    color = SalomatiGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ─── Бренд-блок ───────────────────────────────────────────────

@Composable
private fun AuthBrandHeader() {
    Box(
        modifier = Modifier
            .size(68.dp)
            .background(
                Brush.linearGradient(listOf(SalomatiGreenDark, SalomatiGreen)),
                CircleShape
            ),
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

    Spacer(Modifier.height(2.dp))

    Text(
        text = stringResource(R.string.app_tagline),
        color = SalomatiTextSecond,
        fontSize = 12.sp
    )
}

// ─── Переключатель вход / регистрация ─────────────────────────

@Composable
private fun AuthModeSwitch(
    isRegister: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SalomatiCard)
            .padding(4.dp)
    ) {
        ModeTab(
            title = stringResource(R.string.auth_btn_login),
            selected = !isRegister,
            modifier = Modifier.weight(1f),
            onClick = { onChange(false) }
        )
        ModeTab(
            title = stringResource(R.string.auth_btn_register),
            selected = isRegister,
            modifier = Modifier.weight(1f),
            onClick = { onChange(true) }
        )
    }
}

@Composable
private fun ModeTab(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) SalomatiGreen else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (selected) Color.White else SalomatiTextSecond,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

// ─── Выбор роли ───────────────────────────────────────────────

@Composable
private fun RoleChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) SalomatiCardAlt else SalomatiCard
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) SalomatiGreen else SalomatiDivider
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 11.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isSelected) SalomatiGreen else SalomatiTextSecond,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = if (isSelected) SalomatiTextPrimary else SalomatiTextSecond,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = 13.sp
            )
        }
    }
}

// ─── Поля формы ───────────────────────────────────────────────

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    icon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onToggleVisibility: (() -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    color = SalomatiTextSecond,
                    fontSize = 13.sp
                )
            }
        },
        leadingIcon = icon?.let {
            {
                Icon(
                    it,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(19.dp)
                )
            }
        },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { onToggleVisibility?.invoke() }) {
                    Icon(
                        if (passwordVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = SalomatiTextSecond,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = LocalTextStyle.current.copy(
            color = SalomatiTextPrimary,
            fontSize = 14.sp
        ),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = SalomatiCardAlt,
            unfocusedContainerColor = SalomatiCardAlt,
            disabledContainerColor = SalomatiCardAlt,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            cursorColor = SalomatiGreen,
            focusedTextColor = SalomatiTextPrimary,
            unfocusedTextColor = SalomatiTextPrimary,
            focusedLabelColor = SalomatiGreen,
            unfocusedLabelColor = SalomatiTextSecond,
            focusedLeadingIconColor = SalomatiGreen,
            unfocusedLeadingIconColor = SalomatiTextSecond
        )
    )
}

// ─── Информационные блоки ─────────────────────────────────────

@Composable
private fun InfoNotice(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SalomatiCardAlt,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Rounded.Info,
                contentDescription = null,
                tint = SalomatiGreen,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = SalomatiTextSecond,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun ErrorBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SalomatiError.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = SalomatiError,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = SalomatiError,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PendingNoticeCard(
    text: String,
    onContinue: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCardAlt),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(SalomatiGreen.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = text,
                color = SalomatiTextPrimary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.btn_continue), color = Color.White)
            }
        }
    }
}
