package com.sakhovat.pharmacy.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.sakhovat.pharmacy.data.ChatMessage
import com.sakhovat.pharmacy.data.Consultation
import com.sakhovat.pharmacy.data.MedicationRecommendation
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.data.PrescriptionInfo
import com.sakhovat.pharmacy.data.RecommendedMedicine
import com.sakhovat.pharmacy.ui.SalomatiViewModel
import com.sakhovat.pharmacy.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Защищённый чат между клиентом и врачом.
 *
 * Возможности:
 *  - текстовые сообщения;
 *  - отправка фотографий и документов (результатов анализов);
 *  - история переписки (локально + синхронизация с сервером);
 *  - рекомендации лекарств от врача с выбором из каталога SALOMATI;
 *  - у клиента — карточка рекомендации и кнопка «Купить в аптеке».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: SalomatiViewModel,
    consultation: Consultation,
    role: String, // "client" или "doctor"
    doctorName: String = "",
    onBack: () -> Unit,
    onOpenCheckout: (() -> Unit)? = null,
    startWithRecommendation: Boolean = false
) {
    val messages by viewModel.chatMessages.collectAsState()
    val medicines by viewModel.allMedicines.collectAsState()
    val pharmacies by viewModel.pharmacies.collectAsState()
    val chatError by viewModel.chatError.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val context = LocalContext.current

    var input by remember { mutableStateOf("") }
    var showBuilder by remember(consultation.id) { mutableStateOf(startWithRecommendation) }
    var pickerRecommendation by remember { mutableStateOf<MedicationRecommendation?>(null) }
    var completed by remember(consultation.id) { mutableStateOf(consultation.status == "completed") }

    LaunchedEffect(consultation.id, consultation.serverId) {
        viewModel.openChat(consultation)
    }

    DisposableEffect(consultation.id, consultation.serverId) {
        onDispose { viewModel.closeChat() }
    }

    LaunchedEffect(chatError) {
        if (chatError.isNotBlank()) {
            delay(5_000)
            viewModel.clearChatError()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.sendChatAttachment(consultation, uri, "image")
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.sendChatAttachment(consultation, uri, "document")
        }
    }

    if (showBuilder && role == "doctor") {
        RecommendationBuilderScreen(
            viewModel = viewModel,
            consultation = consultation,
            doctorName = doctorName.ifBlank {
                "Д-р ${currentUser?.firstName.orEmpty()} ${currentUser?.lastName.orEmpty()}".trim()
            },
            onBack = { showBuilder = false },
            onSent = { showBuilder = false }
        )
        return
    }

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            CabinetTopBar(
                title = "Защищённый чат",
                subtitle = if (role == "doctor") {
                    consultation.patientName
                        .ifBlank { consultation.patientPhone }
                        .ifBlank { "Пациент" }
                } else {
                    consultation.doctorName
                },
                onBackClick = onBack,
                trailing = {
                    StatusPill(text = "Защищено", color = SalomatiGreen)
                }
            )
        },
        bottomBar = {
            ChatInputBar(
                role = role,
                text = input,
                onTextChange = { input = it },
                onSend = {
                    val value = input.trim()
                    if (value.isNotEmpty()) {
                        viewModel.sendChatText(consultation, value)
                        input = ""
                    }
                },
                onPickImage = { imagePicker.launch("image/*") },
                onPickDocument = { documentPicker.launch(arrayOf("*/*")) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            SecurityNoticeBanner()

            if (role == "doctor") {
                DoctorChatActions(
                    completed = completed,
                    onAddMedicines = { showBuilder = true },
                    onComplete = {
                        viewModel.updateConsultationStatus(consultation.id, "completed")
                        completed = true
                    }
                )
            }

            if (chatError.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SalomatiError.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = SalomatiError,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = chatError,
                            color = SalomatiError,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            val listState = rememberLazyListState()
            LaunchedEffect(messages.size, consultation.id) {
                if (messages.isNotEmpty()) {
                    listState.animateScrollToItem(messages.size - 1)
                }
            }

            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .background(SalomatiCardAlt, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = SalomatiGreen,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "История переписки пуста",
                            color = SalomatiTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Напишите сообщение или прикрепите фото / документ",
                            color = SalomatiTextSecond,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        ChatMessageBubble(
                            message = message,
                            isMine = message.senderRole == role,
                            isDoctor = role == "doctor",
                            onOpenAttachment = { openChatAttachment(context, message) },
                            onBuy = { recommendation -> pickerRecommendation = recommendation }
                        )
                    }
                }
            }
        }
    }

    val rec = pickerRecommendation
    if (rec != null && role == "client") {
        PharmacyPickerDialog(
            recommendation = rec,
            medicines = medicines,
            pharmacies = pharmacies,
            onDismiss = { pickerRecommendation = null },
            onConfirm = { pharmacyName ->
                viewModel.buyRecommendation(rec, pharmacyName)
                pickerRecommendation = null
                onOpenCheckout?.invoke()
            }
        )
    }
}

// ── Вспомогательные блоки чата ────────────────────────────────

@Composable
private fun SecurityNoticeBanner() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SalomatiCardAlt,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                tint = SalomatiGreen,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Переписка доступна только вам и врачу. Не отправляйте пароли и платёжные данные.",
                color = SalomatiTextSecond,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun DoctorChatActions(
    completed: Boolean,
    onAddMedicines: () -> Unit,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Button(
            onClick = onAddMedicines,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
        ) {
            Icon(
                Icons.Rounded.Medication,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Добавить лекарства",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        OutlinedButton(
            onClick = onComplete,
            enabled = !completed,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, if (completed) SalomatiDivider else SalomatiGreen),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = SalomatiGreen,
                disabledContentColor = SalomatiTextSecond
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
        ) {
            Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (completed) "Консультация завершена" else "Завершить консультацию",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    isDoctor: Boolean,
    onOpenAttachment: () -> Unit,
    onBuy: (MedicationRecommendation) -> Unit
) {
    val time = remember(message.createdAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAt))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.widthIn(max = 320.dp),
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            if (!isMine) {
                Text(
                    text = if (isDoctor) "Пациент" else "Врач",
                    color = SalomatiTextSecond,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
            }

            when (message.messageType) {
                "recommendation" -> RecommendationBubble(
                    message = message,
                    isMine = isMine,
                    time = time,
                    onBuy = onBuy
                )
                "image" -> ImageAttachmentBubble(
                    message = message,
                    isMine = isMine,
                    time = time,
                    onOpenAttachment = onOpenAttachment
                )
                "document" -> DocumentAttachmentBubble(
                    message = message,
                    isMine = isMine,
                    time = time,
                    onOpenAttachment = onOpenAttachment
                )
                else -> TextMessageBubble(
                    message = message,
                    isMine = isMine,
                    time = time
                )
            }

            if (isMine && message.serverId == 0) {
                Text(
                    text = "Ожидает отправки…",
                    color = SalomatiTextSecond,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 2.dp, end = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun TextMessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    time: String
) {
    Surface(
        shape = RoundedCornerShape(
            topStart = if (isMine) 18.dp else 6.dp,
            topEnd = if (isMine) 6.dp else 18.dp,
            bottomStart = 18.dp,
            bottomEnd = 18.dp
        ),
        color = if (isMine) SalomatiGreen else SalomatiCard
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = message.text,
                color = if (isMine) Color.White else SalomatiTextPrimary,
                fontSize = 14.sp,
                lineHeight = 19.sp
            )
            Text(
                text = time,
                color = if (isMine) Color.White.copy(alpha = 0.78f) else SalomatiTextSecond,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun ImageAttachmentBubble(
    message: ChatMessage,
    isMine: Boolean,
    time: String,
    onOpenAttachment: () -> Unit
) {
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = message.attachmentLocalPath) {
        value = withContext(Dispatchers.IO) {
            if (message.attachmentLocalPath.isNotBlank()) {
                BitmapFactory.decodeFile(message.attachmentLocalPath)
            } else {
                null
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isMine) SalomatiGreen.copy(alpha = 0.18f) else SalomatiCard
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = message.attachmentName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 240.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenAttachment() },
                    contentScale = ContentScale.Crop
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SalomatiCardAlt, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.PhotoCamera,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (message.attachmentLocalPath.isBlank()) "Фото загружается…" else "Фото",
                        color = SalomatiTextPrimary,
                        fontSize = 13.sp
                    )
                }
            }

            Text(
                text = time,
                color = if (isMine) SalomatiTextSecond else SalomatiTextSecond,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
private fun DocumentAttachmentBubble(
    message: ChatMessage,
    isMine: Boolean,
    time: String,
    onOpenAttachment: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isMine) SalomatiGreen else SalomatiCard
    ) {
        Row(
            modifier = Modifier
                .clickable(enabled = message.attachmentLocalPath.isNotBlank()) { onOpenAttachment() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Description,
                contentDescription = null,
                tint = if (isMine) Color.White else SalomatiGreen,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = message.attachmentName.ifBlank { "Документ" },
                    color = if (isMine) Color.White else SalomatiTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (message.attachmentLocalPath.isBlank()) "Загружается…" else "Нажмите, чтобы открыть",
                    color = if (isMine) Color.White.copy(alpha = 0.8f) else SalomatiTextSecond,
                    fontSize = 10.sp
                )
                Text(
                    text = time,
                    color = if (isMine) Color.White.copy(alpha = 0.78f) else SalomatiTextSecond,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun RecommendationBubble(
    message: ChatMessage,
    isMine: Boolean,
    time: String,
    onBuy: (MedicationRecommendation) -> Unit
) {
    val recommendation = remember(message.recommendationJson) {
        MedicationRecommendation.fromJson(message.recommendationJson)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        border = BorderStroke(1.dp, SalomatiGreen.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (recommendation == null) {
            Text(
                text = "Рекомендация недоступна",
                color = SalomatiTextSecond,
                fontSize = 13.sp,
                modifier = Modifier.padding(14.dp)
            )
        } else {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(SalomatiGreen.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Medication,
                                contentDescription = null,
                                tint = SalomatiGreen,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Рекомендация врача",
                                color = SalomatiTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isMine) "Отправлена клиенту" else "Получена",
                                color = SalomatiGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    StatusPill(
                        text = if (isMine) "Отправлена" else "Получена",
                        color = SalomatiGreen
                    )
                }

                if (!isMine) {
                    Text(
                        text = "Врач отправил вам рекомендацию после консультации",
                        color = SalomatiTextSecond,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }

                HorizontalDivider(color = SalomatiDivider)

                recommendation.items.forEachIndexed { index, item ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.nameRu,
                                    color = SalomatiTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.nameTj.isNotBlank()) {
                                    Text(
                                        text = item.nameTj,
                                        color = SalomatiTextSecond,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${"%.2f".format(item.price * item.quantity)} сомони",
                                    color = SalomatiGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "× ${item.quantity}",
                                    color = SalomatiTextSecond,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (item.isPrescription) {
                            StatusPill("Рецептурный препарат", Color(0xFFEAB308))
                        }

                        if (item.usage.isNotBlank()) {
                            RecommendationDetailRow("Способ применения", item.usage)
                        }
                        if (item.duration.isNotBlank()) {
                            RecommendationDetailRow("Продолжительность", item.duration)
                        }
                        if (item.comment.isNotBlank()) {
                            RecommendationDetailRow("Комментарий", item.comment)
                        }

                        if (index < recommendation.items.lastIndex) {
                            HorizontalDivider(
                                color = SalomatiDivider,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }

                recommendation.prescription?.let { prescription ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SalomatiCardAlt,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = Color(0xFFEAB308),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Рецепт № ${prescription.number}",
                                    color = SalomatiTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (prescription.diagnosis.isNotBlank()) {
                                Text(
                                    text = "Диагноз: ${prescription.diagnosis}",
                                    color = SalomatiTextPrimary,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = "Срок действия: ${prescription.validityDays} дн.",
                                color = SalomatiTextSecond,
                                fontSize = 11.sp
                            )
                            if (prescription.doctorName.isNotBlank()) {
                                Text(
                                    text = "Врач: ${prescription.doctorName}",
                                    color = SalomatiTextSecond,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                if (recommendation.comment.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Комментарий врача",
                            color = SalomatiTextSecond,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = recommendation.comment,
                            color = SalomatiTextPrimary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }

                if (!isMine) {
                    Button(
                        onClick = { onBuy(recommendation) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalPharmacy,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Купить в аптеке",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = time,
                    color = SalomatiTextSecond,
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun RecommendationDetailRow(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "$label:",
            color = SalomatiTextSecond,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = SalomatiTextPrimary,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

// ── Выбор аптеки для рекомендации ─────────────────────────────

@Composable
private fun PharmacyPickerDialog(
    recommendation: MedicationRecommendation,
    medicines: List<Medicine>,
    pharmacies: List<Pharmacy>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val availability = remember(recommendation, medicines, pharmacies) {
        pharmacies.map { pharmacy ->
            val missing = recommendation.items.filter { item ->
                val medicine = medicines.firstOrNull { it.id == item.medicineId }
                    ?: medicines.firstOrNull { it.nameRu.equals(item.nameRu, ignoreCase = true) }
                medicine == null || medicine.stock <= 0
            }
            pharmacy.name to missing
        }
    }

    val availableNames = availability.filter { it.second.isEmpty() }.map { it.first }
    var selected by remember(recommendation, pharmacies) {
        mutableStateOf(availableNames.firstOrNull() ?: pharmacies.firstOrNull()?.name.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SalomatiSurface,
        title = {
            Text(
                text = "Выберите аптеку",
                color = SalomatiTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Лекарства из рекомендации будут добавлены в корзину. Выберите аптеку, где они есть в наличии.",
                    color = SalomatiTextSecond,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                if (pharmacies.isEmpty()) {
                    Text(
                        text = "Нет доступных аптек",
                        color = SalomatiError,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                pharmacies.forEach { pharmacy ->
                    val missing = availability.firstOrNull { it.first == pharmacy.name }?.second.orEmpty()
                    val allAvailable = missing.isEmpty()
                    val isChosen = selected == pharmacy.name

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isChosen) SalomatiGreen.copy(alpha = 0.10f) else SalomatiCard,
                        border = BorderStroke(
                            1.dp,
                            if (isChosen) SalomatiGreen else SalomatiDivider
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selected = pharmacy.name }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(
                                selected = isChosen,
                                onClick = { selected = pharmacy.name },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = SalomatiGreen,
                                    unselectedColor = SalomatiTextSecond
                                )
                            )
                            Spacer(Modifier.width(4.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = pharmacy.name,
                                    color = SalomatiTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${pharmacy.address} • ${pharmacy.workingHours}",
                                    color = SalomatiTextSecond,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                StatusPill(
                                    text = if (allAvailable) {
                                        "Все препараты в наличии"
                                    } else {
                                        "Нет в наличии: " + missing.joinToString { it.nameRu }
                                    },
                                    color = if (allAvailable) SalomatiGreen else SalomatiError
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (selected.isNotBlank()) onConfirm(selected) },
                enabled = selected.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
            ) {
                Text(
                    text = "Заказать",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Отмена",
                    color = SalomatiTextSecond,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

// ── Поле ввода сообщений ──────────────────────────────────────

@Composable
private fun ChatInputBar(
    role: String,
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onPickImage: () -> Unit,
    onPickDocument: () -> Unit
) {
    Surface(
        color = SalomatiSurface,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            IconButton(
                onClick = onPickImage,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    Icons.Rounded.PhotoCamera,
                    contentDescription = "Прикрепить фото",
                    tint = SalomatiGreen,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onPickDocument,
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    Icons.Rounded.Description,
                    contentDescription = "Прикрепить документ",
                    tint = SalomatiGreen,
                    modifier = Modifier.size(22.dp)
                )
            }

            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = if (role == "doctor") "Сообщение пациенту…" else "Сообщение врачу…",
                        color = SalomatiTextSecond,
                        fontSize = 13.sp
                    )
                },
                maxLines = 4,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SalomatiGreen,
                    unfocusedBorderColor = SalomatiDivider,
                    focusedContainerColor = SalomatiCardAlt,
                    unfocusedContainerColor = SalomatiCardAlt,
                    cursorColor = SalomatiGreen,
                    focusedTextColor = SalomatiTextPrimary,
                    unfocusedTextColor = SalomatiTextPrimary
                )
            )

            IconButton(
                onClick = onSend,
                enabled = text.isNotBlank(),
                modifier = Modifier.size(42.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Отправить",
                    tint = if (text.isNotBlank()) SalomatiGreen else SalomatiTextSecond,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

// ── Конструктор рекомендации лекарств (кабинет врача) ─────────

@Composable
private fun RecommendationBuilderScreen(
    viewModel: SalomatiViewModel,
    consultation: Consultation,
    doctorName: String,
    onBack: () -> Unit,
    onSent: () -> Unit
) {
    val medicines by viewModel.allMedicines.collectAsState()
    val selected = remember { mutableStateListOf<RecommendedMedicine>() }

    var search by remember { mutableStateOf("") }
    var doctorComment by remember { mutableStateOf("") }
    var diagnosis by remember { mutableStateOf("") }
    var validityDays by remember { mutableStateOf("30") }
    var error by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }

    val filtered = remember(medicines, search) {
        if (search.isBlank()) {
            medicines
        } else {
            medicines.filter { medicine ->
                medicine.nameRu.contains(search, ignoreCase = true) ||
                    medicine.nameTj.contains(search, ignoreCase = true) ||
                    medicine.category.contains(search, ignoreCase = true)
            }
        }
    }
    val hasPrescription = selected.any { it.isPrescription }

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            CabinetTopBar(
                title = "Рекомендация лекарств",
                subtitle = consultation.patientName.ifBlank { "Пациент" },
                onBackClick = onBack
            )
        },
        bottomBar = {
            Surface(
                color = SalomatiSurface,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (error.isNotBlank()) {
                        Text(
                            text = error,
                            color = SalomatiError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Выбрано лекарств",
                                color = SalomatiTextSecond,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${selected.size}",
                                color = SalomatiTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.width(12.dp))

                        Button(
                            onClick = {
                                if (selected.isEmpty()) {
                                    error = "Выберите хотя бы одно лекарство"
                                    return@Button
                                }
                                if (hasPrescription && diagnosis.isBlank()) {
                                    error = "Укажите диагноз для рецептурного препарата"
                                    return@Button
                                }

                                val days = validityDays.toIntOrNull()?.coerceIn(1, 365) ?: 30
                                val now = System.currentTimeMillis()
                                val prescription = if (hasPrescription) {
                                    PrescriptionInfo(
                                        number = "RX-${consultation.serverId.coerceAtLeast(1)}-${(now / 1000) % 100000}",
                                        diagnosis = diagnosis.trim(),
                                        validityDays = days,
                                        doctorName = doctorName,
                                        issuedAt = now
                                    )
                                } else {
                                    null
                                }

                                val recommendation = MedicationRecommendation(
                                    items = selected.toList(),
                                    comment = doctorComment.trim(),
                                    doctorName = doctorName,
                                    prescription = prescription,
                                    createdAt = now
                                )

                                sending = true
                                viewModel.sendRecommendation(
                                    consultation = consultation,
                                    recommendation = recommendation,
                                    onDone = {
                                        sending = false
                                        onSent()
                                    },
                                    onError = { message ->
                                        sending = false
                                        error = message
                                    }
                                )
                            },
                            enabled = !sending && selected.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (sending) "Отправка…" else "Отправить клиенту",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selected.isNotEmpty()) {
                item(key = "selected_header") {
                    Text(
                        text = "Выбранные лекарства",
                        color = SalomatiTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                itemsIndexed(
                    items = selected,
                    key = { _, item -> "sel_${item.medicineId}" }
                ) { index, item ->
                    SelectedMedicineEditor(
                        index = index,
                        item = item,
                        onUpdate = { updated -> selected[index] = updated },
                        onRemove = {
                            if (index in selected.indices) {
                                selected.removeAt(index)
                            }
                        }
                    )
                }
            }

            item(key = "catalog_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Каталог SALOMATI",
                        color = SalomatiTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Выберите лекарства из каталога — название вручную не вводится",
                        color = SalomatiTextSecond,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = {
                            Text(
                                text = "Поиск лекарства…",
                                color = SalomatiTextSecond,
                                fontSize = 13.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = null,
                                tint = SalomatiGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SalomatiGreen,
                            unfocusedBorderColor = SalomatiDivider,
                            focusedContainerColor = SalomatiCard,
                            unfocusedContainerColor = SalomatiCard,
                            cursorColor = SalomatiGreen,
                            focusedTextColor = SalomatiTextPrimary,
                            unfocusedTextColor = SalomatiTextPrimary
                        )
                    )
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty_catalog") {
                    Text(
                        text = "Лекарства не найдены",
                        color = SalomatiTextSecond,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            items(filtered, key = { it.id }) { medicine ->
                val isSelected = selected.any { it.medicineId == medicine.id }
                CatalogMedicineSelectCard(
                    medicine = medicine,
                    selected = isSelected,
                    onToggle = {
                        val idx = selected.indexOfFirst { it.medicineId == medicine.id }
                        if (idx >= 0) {
                            selected.removeAt(idx)
                        } else {
                            selected.add(
                                RecommendedMedicine(
                                    medicineId = medicine.id,
                                    nameRu = medicine.nameRu,
                                    nameTj = medicine.nameTj,
                                    price = medicine.price,
                                    imageName = medicine.imageName,
                                    quantity = 1,
                                    usage = "",
                                    duration = "",
                                    comment = "",
                                    isPrescription = medicine.isPrescription
                                )
                            )
                        }
                    }
                )
            }

            item(key = "comment_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Комментарий врача",
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        ChatField(
                            value = doctorComment,
                            onValueChange = { doctorComment = it },
                            placeholder = "Пояснение по выбранным лекарствам",
                            singleLine = false
                        )
                    }
                }
            }

            if (hasPrescription) {
                item(key = "prescription_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                        border = BorderStroke(1.dp, Color(0xFFEAB308).copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = Color(0xFFEAB308),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Оформление рецепта",
                                    color = SalomatiTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "В рекомендации есть рецептурные препараты. Укажите диагноз и срок действия рецепта.",
                                color = SalomatiTextSecond,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            )
                            ChatField(
                                value = diagnosis,
                                onValueChange = { diagnosis = it },
                                placeholder = "Диагноз",
                                singleLine = true
                            )
                            ChatField(
                                value = validityDays,
                                onValueChange = { input ->
                                    validityDays = input.filter { it.isDigit() }.take(3)
                                },
                                placeholder = "Срок действия рецепта (дней)",
                                singleLine = true,
                                keyboardType = KeyboardType.Number
                            )
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun SelectedMedicineEditor(
    index: Int,
    item: RecommendedMedicine,
    onUpdate: (RecommendedMedicine) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .background(SalomatiGreen.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        color = SalomatiGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.nameRu,
                        color = SalomatiTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (item.isPrescription) {
                        Text(
                            text = "Рецептурный препарат",
                            color = Color(0xFFEAB308),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Убрать",
                        tint = SalomatiTextSecond,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Количество",
                    color = SalomatiTextSecond,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        onUpdate(item.copy(quantity = (item.quantity - 1).coerceAtLeast(1)))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "${item.quantity}",
                    color = SalomatiTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                IconButton(
                    onClick = {
                        onUpdate(item.copy(quantity = (item.quantity + 1).coerceAtMost(99)))
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            ChatField(
                value = item.usage,
                onValueChange = { onUpdate(item.copy(usage = it)) },
                placeholder = "Способ применения (например, 1 таблетка 2 раза в день)"
            )
            ChatField(
                value = item.duration,
                onValueChange = { onUpdate(item.copy(duration = it)) },
                placeholder = "Продолжительность (например, 7 дней)"
            )
            ChatField(
                value = item.comment,
                onValueChange = { onUpdate(item.copy(comment = it)) },
                placeholder = "Комментарий к препарату"
            )
        }
    }
}

@Composable
private fun CatalogMedicineSelectCard(
    medicine: Medicine,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) SalomatiCardAlt else SalomatiCard
        ),
        border = BorderStroke(
            1.dp,
            if (selected) SalomatiGreen else SalomatiDivider
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(SalomatiGreen.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Medication,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = medicine.nameRu,
                    color = SalomatiTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${medicine.category} • ${"%.2f".format(medicine.price)} сомони",
                    color = SalomatiTextSecond,
                    fontSize = 11.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (medicine.isPrescription) {
                        Text(
                            text = "По рецепту",
                            color = Color(0xFFEAB308),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = if (medicine.stock > 0) "В наличии: ${medicine.stock} шт." else "Нет в наличии",
                        color = if (medicine.stock > 0) SalomatiGreen else SalomatiError,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            OutlinedButton(
                onClick = onToggle,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (selected) SalomatiError else SalomatiGreen
                ),
                border = BorderStroke(
                    1.dp,
                    if (selected) SalomatiError.copy(alpha = 0.5f) else SalomatiGreen.copy(alpha = 0.5f)
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    text = if (selected) "Убрать" else "Выбрать",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ChatField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                color = SalomatiTextSecond,
                fontSize = 12.sp
            )
        },
        modifier = Modifier.fillMaxWidth(),
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 5,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = LocalTextStyle.current.copy(
            color = SalomatiTextPrimary,
            fontSize = 13.sp
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = SalomatiGreen,
            unfocusedBorderColor = SalomatiDivider,
            focusedContainerColor = SalomatiCardAlt,
            unfocusedContainerColor = SalomatiCardAlt,
            cursorColor = SalomatiGreen,
            focusedTextColor = SalomatiTextPrimary,
            unfocusedTextColor = SalomatiTextPrimary
        )
    )
}

// ── Открытие вложений ─────────────────────────────────────────

private fun openChatAttachment(context: Context, message: ChatMessage) {
    if (message.attachmentLocalPath.isBlank()) return
    val file = File(message.attachmentLocalPath)
    if (!file.exists()) return

    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, message.attachmentType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(
            Intent.createChooser(intent, "Открыть файл").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: Exception) {
        // Нет приложения для просмотра — молча пропускаем
    }
}
