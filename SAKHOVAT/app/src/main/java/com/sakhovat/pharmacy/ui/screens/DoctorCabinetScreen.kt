package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

/**
 * Личный кабинет врача (Этап 9).
 * Записи пациентов и редактирование профиля в современном оформлении.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoctorCabinetScreen(
    doctor: Doctor,
    consultations: List<Consultation>,
    onUpdateDoctor: (Doctor) -> Unit,
    onUpdateConsultationStatus: (consultationId: Int, newStatus: String) -> Unit,
    onBackClick: () -> Unit,
    showBackButton: Boolean = true,
    onLogout: (() -> Unit)? = null,
    onOpenChat: (Consultation) -> Unit = {},
    onAddMedicines: (Consultation) -> Unit = {}
) {
    // 0: Пациенты, 1: Записи, 2: Расписание, 3: Профиль врача
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            Column {
                CabinetTopBar(
                    title = stringResource(R.string.doctor_cabinet_title),
                    subtitle = doctor.fullName,
                    onBackClick = onBackClick,
                    showBackButton = showBackButton,
                    onLogout = onLogout
                )
                CabinetTabSwitch(
                    tabs = listOf(
                        stringResource(R.string.doctor_tab_patients),
                        stringResource(R.string.doctor_tab_appointments),
                        stringResource(R.string.doctor_tab_schedule),
                        stringResource(R.string.doctor_tab_profile)
                    ),
                    selectedTab = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> DoctorPatientsTab(consultations = consultations)
                1 -> DoctorAppointmentsTab(
                    consultations = consultations,
                    onUpdateStatus = onUpdateConsultationStatus,
                    onOpenChat = onOpenChat,
                    onAddMedicines = onAddMedicines
                )
                2 -> DoctorScheduleTab(consultations = consultations)
                3 -> DoctorProfileTab(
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
    onUpdateStatus: (Int, String) -> Unit,
    onOpenChat: (Consultation) -> Unit,
    onAddMedicines: (Consultation) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault()) }

    if (consultations.isEmpty()) {
        CabinetEmptyState(
            icon = Icons.Rounded.MedicalServices,
            title = "Записей пациентов пока нет",
            subtitle = "Записи на онлайн-приём и консультации появятся в этом списке"
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(consultations) { item ->
                var expandedStatus by remember { mutableStateOf(false) }

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Запись #${if (item.serverId > 0) item.serverId else item.id}",
                                color = SalomatiTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )

                            StatusPill(
                                text = doctorStatusLabel(item.status),
                                color = doctorStatusColor(item.status)
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SalomatiCardAlt,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(SalomatiGreen.copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = SalomatiGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "${item.date} • ${item.time}",
                                    color = SalomatiTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (item.notes.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Жалобы",
                                color = SalomatiTextSecond,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.notes,
                                color = SalomatiTextPrimary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }

                        HorizontalDivider(
                            color = SalomatiDivider,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )

                        // Действия врача после общения с клиентом
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenChat(item) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SalomatiGreen),
                                border = androidx.compose.foundation.BorderStroke(1.dp, SalomatiGreen.copy(alpha = 0.5f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Открыть чат",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }

                            Button(
                                onClick = { onAddMedicines(item) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1.1f)
                            ) {
                                Icon(
                                    Icons.Rounded.Medication,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Добавить лекарства",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        if (item.status != "completed" && item.status != "cancelled") {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onUpdateStatus(item.id, "completed") },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SalomatiGreen),
                                border = androidx.compose.foundation.BorderStroke(1.dp, SalomatiDivider),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Завершить консультацию",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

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
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SalomatiGreen),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, SalomatiDivider)
                                ) {
                                    Text(
                                        "Статус: ${formatDoctorStatusName(item.status)}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Icon(Icons.Rounded.ArrowDropDown, null, modifier = Modifier.size(16.dp))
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
                                            text = {
                                                Text(
                                                    name,
                                                    color = if (code == item.status) SalomatiGreen else SalomatiTextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (code == item.status) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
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

// ── Вкладка 0: Пациенты ───────────────────────────────────────

private data class DoctorPatientSummary(
    val key: String,
    val name: String,
    val phone: String,
    val visits: List<Consultation>
)

@Composable
private fun DoctorPatientsTab(consultations: List<Consultation>) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

    val patients = remember(consultations) {
        consultations
            .groupBy { c ->
                when {
                    c.userId != 0 -> "u:${c.userId}"
                    c.patientPhone.isNotBlank() -> "p:${c.patientPhone}"
                    c.patientName.isNotBlank() -> "n:${c.patientName.lowercase()}"
                    else -> "c:${c.serverId}:${c.id}"
                }
            }
            .map { (key, visits) ->
                val sortedVisits = visits.sortedWith(
                    compareBy({ parseConsultationDate(it.date) ?: LocalDate.MAX }, { it.time })
                )
                val first = sortedVisits.first()
                DoctorPatientSummary(
                    key = key,
                    name = first.patientName.ifBlank {
                        val fallbackId = when {
                            first.userId != 0 -> first.userId
                            first.serverId > 0 -> first.serverId
                            else -> first.id
                        }
                        "Пациент #$fallbackId"
                    },
                    phone = first.patientPhone,
                    visits = sortedVisits
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    if (patients.isEmpty()) {
        CabinetEmptyState(
            icon = Icons.Rounded.People,
            title = "Пациентов пока нет",
            subtitle = "Пациенты появятся здесь после записи на консультацию"
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(patients, key = { it.key }) { patient ->
                val lastVisit = patient.visits.lastOrNull() ?: patient.visits.first()

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(SalomatiGreen.copy(alpha = 0.14f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = SalomatiGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = patient.name,
                                    color = SalomatiTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (patient.phone.isNotBlank()) {
                                    Text(
                                        text = patient.phone,
                                        color = SalomatiTextSecond,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            StatusPill(
                                text = "Приёмов: ${patient.visits.size}",
                                color = SalomatiGreen
                            )
                        }

                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = SalomatiDivider)
                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Последний приём",
                                    color = SalomatiTextSecond,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "${lastVisit.date} • ${lastVisit.time}",
                                    color = SalomatiTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            StatusPill(
                                text = doctorStatusLabel(lastVisit.status),
                                color = doctorStatusColor(lastVisit.status)
                            )
                        }

                        if (lastVisit.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = lastVisit.notes,
                                color = SalomatiTextSecond,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                maxLines = 3
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Вкладка 2: Расписание ─────────────────────────────────────

@Composable
private fun DoctorScheduleTab(consultations: List<Consultation>) {
    val grouped = remember(consultations) {
        consultations
            .sortedWith(compareBy({ parseConsultationDate(it.date) ?: LocalDate.MAX }, { it.time }))
            .groupBy { it.date }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(SalomatiGreen.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = SalomatiGreen,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "График приёма",
                                color = SalomatiTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Часы консультаций: 09:00 – 18:00",
                                color = SalomatiTextSecond,
                                fontSize = 12.sp
                            )
                        }
                    }
                    HorizontalDivider(color = SalomatiDivider)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Всего записей: ${consultations.size}",
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Дней с приёмом: ${grouped.size}",
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                CabinetEmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = "Расписание пусто",
                    subtitle = "Записи пациентов появятся здесь по датам приёма"
                )
            }
        } else {
            grouped.forEach { (date, visits) ->
                item(key = "date_$date") {
                    val parsed = parseConsultationDate(date)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = date,
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (parsed != null) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = dayOfWeekRu(parsed),
                                color = SalomatiGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "• ${visits.size} зап.",
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )
                    }
                }
                items(visits, key = { "visit_${it.serverId}_${it.id}_${it.time}" }) { visit ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SalomatiGreen.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = visit.time,
                                    color = SalomatiGreen,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = visit.patientName.ifBlank { "Пациент" },
                                    color = SalomatiTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (visit.notes.isNotBlank()) {
                                    Text(
                                        text = visit.notes,
                                        color = SalomatiTextSecond,
                                        fontSize = 11.sp,
                                        maxLines = 2
                                    )
                                }
                            }
                            StatusPill(
                                text = doctorStatusLabel(visit.status),
                                color = doctorStatusColor(visit.status)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseConsultationDate(date: String): LocalDate? = try {
    LocalDate.parse(date, DateTimeFormatter.ofPattern("dd.MM.yyyy"))
} catch (_: Exception) {
    null
}

private fun dayOfWeekRu(date: LocalDate): String = when (date.dayOfWeek.value) {
    1 -> "Пн"
    2 -> "Вт"
    3 -> "Ср"
    4 -> "Чт"
    5 -> "Пт"
    6 -> "Сб"
    else -> "Вс"
}

// ── Вкладка 3: Профиль врача ──────────────────────────────────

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
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SalomatiGreen.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.pharmacy_save_success),
                        color = SalomatiGreen,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = SalomatiCard),
            elevation = CardDefaults.cardElevation(
                defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CabinetField(
                    label = "ФИО врача",
                    value = fullName,
                    onValueChange = { fullName = it },
                    icon = Icons.Rounded.Person
                )
                CabinetField(
                    label = "Специализация",
                    value = specialtyRu,
                    onValueChange = { specialtyRu = it },
                    icon = Icons.Rounded.MedicalServices
                )
                CabinetField(
                    label = stringResource(R.string.doctor_experience_label),
                    value = experienceYears,
                    onValueChange = { experienceYears = it },
                    icon = Icons.Rounded.WorkHistory,
                    keyboardType = KeyboardType.Number
                )
                CabinetField(
                    label = stringResource(R.string.doctor_workplace_label),
                    value = workplace,
                    onValueChange = { workplace = it },
                    icon = Icons.Rounded.Business
                )
                CabinetField(
                    label = stringResource(R.string.doctor_education_label),
                    value = education,
                    onValueChange = { education = it },
                    icon = Icons.Rounded.School
                )
                CabinetField(
                    label = "Телефон для связи",
                    value = phone,
                    onValueChange = { phone = it },
                    icon = Icons.Rounded.Phone,
                    keyboardType = KeyboardType.Phone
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
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                Icons.Rounded.Save,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.btn_save),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

private fun doctorStatusColor(status: String): Color = when (status) {
    "confirmed" -> Color(0xFF14B8A6)
    "completed" -> Color(0xFF16A34A)
    "cancelled" -> Color(0xFFEF4444)
    else -> Color(0xFFEAB308)
}

@Composable
private fun doctorStatusLabel(status: String): String = when (status) {
    "confirmed" -> stringResource(R.string.doctor_appointment_status_confirmed)
    "completed" -> stringResource(R.string.doctor_appointment_status_completed)
    "cancelled" -> stringResource(R.string.doctor_appointment_status_cancelled)
    else -> stringResource(R.string.status_pending)
}

private fun formatDoctorStatusName(code: String): String = when (code) {
    "pending"   -> "Ожидает"
    "confirmed" -> "Подтверждена"
    "completed" -> "Завершена"
    "cancelled" -> "Отменена"
    else        -> code
}
