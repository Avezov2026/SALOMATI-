package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.Doctor
import com.sakhovat.pharmacy.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Личный кабинет врача (Этап 9).
 * Позволяет:
 * 1. Просматривать записи и консультации пациентов.
 * 2. Подтверждать приём, завершать консультацию или отменять запись.
 * 3. Редактировать профиль врача (специализация, стаж, место работы, образование).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorCabinetScreen(
    doctor: Doctor,
    consultations: List<Consultation>,
    onUpdateDoctor: (Doctor) -> Unit,
    onUpdateConsultationStatus: (consultationId: Int, newStatus: String) -> Unit,
    onBackClick: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Записи, 1: Профиль врача

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            Column(modifier = Modifier.background(SalomatiSurface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.doctor_cabinet_title),
                            color = SalomatiTextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = doctor.fullName,
                            color = SalomatiGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = SalomatiSurface,
                    contentColor = SalomatiGreen
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                stringResource(R.string.doctor_tab_appointments),
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                stringResource(R.string.doctor_tab_profile),
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> DoctorAppointmentsTab(
                    consultations = consultations,
                    onUpdateStatus = onUpdateConsultationStatus
                )
                1 -> DoctorProfileTab(
                    doctor = doctor,
                    onSave = onUpdateDoctor
                )
            }
        }
    }
}

// ── Вкладка 1: Записи пациентов ───────────────────────────────

@Composable
private fun DoctorAppointmentsTab(
    consultations: List<Consultation>,
    onUpdateStatus: (Int, String) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault()) }

    if (consultations.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🩺", fontSize = 44.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Записей пациентов пока нет",
                    color = SalomatiTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Записи на онлайн-приём и консультации появятся в этом списке",
                    color = SalomatiTextSecond,
                    fontSize = 13.sp
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(consultations) { item ->
                var expandedStatus by remember { mutableStateOf(false) }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Запись #${item.id}",
                                color = SalomatiTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )

                            val (statusLabel, statusColor) = when (item.status) {
                                "confirmed" -> stringResource(R.string.doctor_appointment_status_confirmed) to Color(0xFF26A69A)
                                "completed" -> stringResource(R.string.doctor_appointment_status_completed) to Color(0xFF4CAF50)
                                "cancelled" -> stringResource(R.string.doctor_appointment_status_cancelled) to SalomatiError
                                else        -> stringResource(R.string.status_pending) to Color(0xFFFFCA28)
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(statusColor.copy(alpha = 0.2f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = statusLabel,
                                    color = statusColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Дата и время приёма: ${item.date} в ${item.time}",
                            color = SalomatiGreen,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (item.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Жалобы: ${item.notes}",
                                color = SalomatiTextPrimary,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = SalomatiDivider)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Создано: ${dateFormat.format(Date(item.createdAt))}",
                                color = SalomatiTextSecond,
                                fontSize = 11.sp
                            )

                            Box {
                                OutlinedButton(
                                    onClick = { expandedStatus = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SalomatiGreen)
                                ) {
                                    Text("Статус: ${formatDoctorStatusName(item.status)}", fontSize = 12.sp)
                                    Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(16.dp))
                                }

                                DropdownMenu(
                                    expanded = expandedStatus,
                                    onDismissRequest = { expandedStatus = false },
                                    modifier = Modifier.background(SalomatiSurface)
                                ) {
                                    val statuses = listOf(
                                        "pending"   to "Ожидает подтверждения",
                                        "confirmed" to "Подтвердить приём",
                                        "completed" to "Приём завершён",
                                        "cancelled" to "Отменить приём"
                                    )
                                    statuses.forEach { (code, name) ->
                                        DropdownMenuItem(
                                            text = { Text(name, color = SalomatiTextPrimary, fontSize = 13.sp) },
                                            onClick = {
                                                onUpdateStatus(item.id, code)
                                                expandedStatus = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Вкладка 2: Профиль врача ──────────────────────────────────

@Composable
private fun DoctorProfileTab(
    doctor: Doctor,
    onSave: (Doctor) -> Unit
) {
    var fullName by remember { mutableStateOf(doctor.fullName) }
    var specialtyRu by remember { mutableStateOf(doctor.specialtyRu) }
    var experienceYears by remember { mutableStateOf(doctor.experienceYears.toString()) }
    var workplace by remember { mutableStateOf(doctor.workplace) }
    var education by remember { mutableStateOf(doctor.education) }
    var phone by remember { mutableStateOf(doctor.phone) }
    var savedNotice by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (savedNotice) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SalomatiGreen.copy(alpha = 0.15f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.pharmacy_save_success),
                    color = SalomatiGreen,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SalomatiCard)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ФИО врача", color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )

                Text("Специализация", color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = specialtyRu,
                    onValueChange = { specialtyRu = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )

                Text(stringResource(R.string.doctor_experience_label), color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = experienceYears,
                    onValueChange = { experienceYears = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )

                Text(stringResource(R.string.doctor_workplace_label), color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = workplace,
                    onValueChange = { workplace = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )

                Text(stringResource(R.string.doctor_education_label), color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = education,
                    onValueChange = { education = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )

                Text("Телефон для связи", color = SalomatiTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = SalomatiTextPrimary,
                        unfocusedTextColor = SalomatiTextPrimary,
                        focusedBorderColor = SalomatiGreen,
                        unfocusedBorderColor = SalomatiDivider,
                        focusedContainerColor = SalomatiCardAlt,
                        unfocusedContainerColor = SalomatiCardAlt
                    )
                )
            }
        }

        Button(
            onClick = {
                val exp = experienceYears.toIntOrNull() ?: doctor.experienceYears
                onSave(
                    doctor.copy(
                        fullName = fullName.trim(),
                        specialtyRu = specialtyRu.trim(),
                        experienceYears = exp,
                        workplace = workplace.trim(),
                        education = education.trim(),
                        phone = phone.trim()
                    )
                )
                savedNotice = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(stringResource(R.string.btn_save), color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatDoctorStatusName(code: String): String = when (code) {
    "pending"   -> "Ожидает"
    "confirmed" -> "Подтверждена"
    "completed" -> "Завершена"
    "cancelled" -> "Отменена"
    else        -> code
}
