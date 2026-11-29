package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Doctor
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Каталог квалифицированных врачей.
 * Доступен для открытого поиска и просмотра информации без регистрации.
 * При попытке записи к врачу предлагается войти или создать аккаунт.
 */
@Composable
fun DoctorsScreen(
    doctors: List<Doctor>,
    isLoggedIn: Boolean,
    onBackClick: () -> Unit,
    onAuthRequired: () -> Unit,
    onBookConsultation: (doctor: Doctor, date: String, time: String, notes: String) -> Unit = { _, _, _, _ -> }
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSpecialty by remember { mutableStateOf("Все") }
    var showAuthDialog by remember { mutableStateOf(false) }
    var selectedDoctor by remember { mutableStateOf<Doctor?>(null) }
    var showSuccessSnackbar by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val specialties = listOf("Все", "Терапевт", "Педиатр", "Кардиолог", "Гинеколог", "Невролог")

    val filteredDoctors = doctors.filter { doc ->
        val matchesQuery = searchQuery.isBlank() ||
                doc.fullName.contains(searchQuery, ignoreCase = true) ||
                doc.specialtyRu.contains(searchQuery, ignoreCase = true) ||
                doc.workplace.contains(searchQuery, ignoreCase = true)
        val matchesSpecialty = selectedSpecialty == "Все" ||
                doc.specialtyRu.equals(selectedSpecialty, ignoreCase = true)
        matchesQuery && matchesSpecialty
    }

    // Показ snackbar при успешной записи
    LaunchedEffect(showSuccessSnackbar) {
        if (showSuccessSnackbar) {
            snackbarHostState.showSnackbar(
                message = "Вы успешно записаны к врачу!",
                duration = SnackbarDuration.Short
            )
            showSuccessSnackbar = false
        }
    }

    Scaffold(
        containerColor = SalomatiBg,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SalomatiGreen,
                    contentColor = Color.White
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SalomatiBg)
        ) {
            // Шапка
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SalomatiSurface)
                    .padding(horizontal = 12.dp, vertical = 14.dp),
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
                    text = stringResource(R.string.category_doctors),
                    color = SalomatiTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }

            // Поиск врача
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                placeholder = {
                    Text(
                        stringResource(R.string.doctor_search_hint),
                        color = SalomatiTextSecond,
                        fontSize = 14.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = SalomatiGreen)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = SalomatiTextSecond)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SalomatiTextPrimary,
                    unfocusedTextColor = SalomatiTextPrimary,
                    focusedBorderColor = SalomatiGreen,
                    unfocusedBorderColor = SalomatiDivider,
                    cursorColor = SalomatiGreen,
                    focusedContainerColor = SalomatiCard,
                    unfocusedContainerColor = SalomatiCard
                )
            )

            // Чипсы специализаций
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                items(specialties) { specialty ->
                    val isSelected = selectedSpecialty == specialty
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) SalomatiGreen else SalomatiCard)
                            .clickable { selectedSpecialty = specialty }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = specialty,
                            color = if (isSelected) Color.White else SalomatiTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Список врачей
            if (filteredDoctors.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Врачи не найдены",
                        color = SalomatiTextSecond,
                        fontSize = 16.sp
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredDoctors) { doctor ->
                        DoctorCard(
                            doctor = doctor,
                            onConsultClick = {
                                if (!isLoggedIn) {
                                    showAuthDialog = true
                                } else {
                                    selectedDoctor = doctor
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    // Диалог: войти/зарегистрироваться
    if (showAuthDialog) {
        AuthRequiredDialog(
            message = stringResource(R.string.auth_required_consultation),
            onLoginClick = {
                showAuthDialog = false
                onAuthRequired()
            },
            onRegisterClick = {
                showAuthDialog = false
                onAuthRequired()
            },
            onDismiss = { showAuthDialog = false }
        )
    }

    // Диалог записи к врачу
    selectedDoctor?.let { doctor ->
        BookConsultationDialog(
            doctor = doctor,
            onDismiss = { selectedDoctor = null },
            onConfirm = { date, time, notes ->
                onBookConsultation(doctor, date, time, notes)
                selectedDoctor = null
                showSuccessSnackbar = true
            }
        )
    }
}

// ─── Диалог записи на консультацию ─────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookConsultationDialog(
    doctor: Doctor,
    onDismiss: () -> Unit,
    onConfirm: (date: String, time: String, notes: String) -> Unit
) {
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    var timeMenuExpanded by remember { mutableStateOf(false) }

    val timeSlots = listOf("09:00", "10:00", "11:00", "12:00", "13:00",
                           "14:00", "15:00", "16:00", "17:00", "18:00")

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SalomatiSurface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                // Заголовок
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(SalomatiGreenDark.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = SalomatiGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.book_consult_title),
                            color = SalomatiTextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = doctor.fullName,
                            color = SalomatiGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = doctor.specialtyRu,
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                HorizontalDivider(color = SalomatiDivider)
                Spacer(Modifier.height(16.dp))

                // Поле: Дата
                Text(
                    text = stringResource(R.string.book_consult_date_label),
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = date,
                    onValueChange = {
                        date = it
                        showError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            stringResource(R.string.book_consult_date_hint),
                            color = SalomatiTextSecond,
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.DateRange, contentDescription = null, tint = SalomatiGreen)
                    },
                    singleLine = true,
                    isError = showError && date.isBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        cursorColor = SalomatiGreen,
                        focusedContainerColor = SalomatiCard,
                        unfocusedContainerColor = SalomatiCard,
                        errorBorderColor = Color(0xFFE53935)
                    )
                )

                Spacer(Modifier.height(14.dp))

                // Поле: Время (выпадающий список)
                Text(
                    text = stringResource(R.string.book_consult_time_label),
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                ExposedDropdownMenuBox(
                    expanded = timeMenuExpanded,
                    onExpandedChange = { timeMenuExpanded = !timeMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = time,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true),
                        placeholder = {
                            Text("Выберите время", color = SalomatiTextSecond, fontSize = 13.sp)
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = SalomatiGreen)
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = timeMenuExpanded)
                        },
                        isError = showError && time.isBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = SalomatiTextPrimary,
                            unfocusedTextColor = SalomatiTextPrimary,
                            focusedBorderColor = SalomatiGreen,
                            unfocusedBorderColor = SalomatiDivider,
                            cursorColor = SalomatiGreen,
                            focusedContainerColor = SalomatiCard,
                            unfocusedContainerColor = SalomatiCard,
                            errorBorderColor = Color(0xFFE53935)
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = timeMenuExpanded,
                        onDismissRequest = { timeMenuExpanded = false },
                        modifier = Modifier.background(SalomatiSurface)
                    ) {
                        timeSlots.forEach { slot ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        slot,
                                        color = if (time == slot) SalomatiGreen else SalomatiTextPrimary,
                                        fontWeight = if (time == slot) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    time = slot
                                    timeMenuExpanded = false
                                    showError = false
                                },
                                leadingIcon = {
                                    if (time == slot) {
                                        Icon(Icons.Default.Check, contentDescription = null,
                                            tint = SalomatiGreen, modifier = Modifier.size(16.dp))
                                    }
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Поле: Симптомы/заметки
                Text(
                    text = stringResource(R.string.book_consult_notes_label),
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    placeholder = {
                        Text(
                            stringResource(R.string.book_consult_notes_hint),
                            color = SalomatiTextSecond,
                            fontSize = 13.sp
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        cursorColor = SalomatiGreen,
                        focusedContainerColor = SalomatiCard,
                        unfocusedContainerColor = SalomatiCard
                    )
                )

                // Сообщение об ошибке
                if (showError) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.book_consult_fill_fields),
                        color = Color(0xFFE53935),
                        fontSize = 12.sp
                    )
                }

                Spacer(Modifier.height(20.dp))

                // Кнопки
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SalomatiTextSecond),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SalomatiDivider)
                    ) {
                        Text(
                            stringResource(R.string.book_consult_cancel),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Button(
                        onClick = {
                            if (date.isBlank() || time.isBlank()) {
                                showError = true
                            } else {
                                onConfirm(date, time, notes)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.book_consult_btn),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ─── Карточка врача ─────────────────────────────────────────────────────────

@Composable
private fun DoctorCard(
    doctor: Doctor,
    onConsultClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Аватар врача
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(SalomatiGreenDark.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = doctor.fullName,
                        color = SalomatiTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = doctor.specialtyRu,
                        color = SalomatiGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Опыт и образование
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WorkOutline, contentDescription = null, tint = SalomatiTextSecond, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Стаж: ${doctor.experienceYears} лет",
                        color = SalomatiTextSecond,
                        fontSize = 12.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = SalomatiTextSecond, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = doctor.city,
                        color = SalomatiTextSecond,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Место работы
            Row(verticalAlignment = Alignment.Top) {
                Icon(Icons.Default.LocalHospital, contentDescription = null, tint = SalomatiTextSecond, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = doctor.workplace,
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = onConsultClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.doctor_consult_btn),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
