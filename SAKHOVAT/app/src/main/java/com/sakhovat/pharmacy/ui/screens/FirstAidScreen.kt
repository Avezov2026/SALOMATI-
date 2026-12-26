package com.sakhovat.pharmacy.ui.screens

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.FirstAidContent
import com.sakhovat.pharmacy.data.FirstAidScenario
import com.sakhovat.pharmacy.ui.theme.*
import com.sakhovat.pharmacy.util.EmergencyDialer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume

/**
 * SALOMATI AI • Первая помощь.
 *
 * Сначала пытается получить инструкцию у онлайн-ИИ, а при отсутствии
 * сети или ошибке переключается на встроенные офлайн-сценарии.
 * В обоих случаях показывает уточняющий вопрос, пошаговую инструкцию
 * и озвучивает её (в том числе по-русски).
 */
@Composable
fun FirstAidScreen(
    onBack: () -> Unit,
    language: String = "ru",
    onAskAi: suspend (String, String) -> FirstAidScenario? = { _, _ -> null }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember {
        context.getSharedPreferences("salomati_prefs", Context.MODE_PRIVATE)
    }

    // Язык материалов и озвучки: "ru" — русский (по умолчанию),
    // "auto" — язык приложения. Русская озвучка включена по умолчанию.
    var voiceMode by remember {
        mutableStateOf(
            prefs.getString("first_aid_voice_language_v2", "ru") ?: "ru"
        )
    }

    val contentLanguage = if (voiceMode == "ru") "ru" else language
    val speaker = rememberFirstAidSpeaker(contentLanguage)
    val scenarios = remember(contentLanguage) {
        FirstAidContent.scenarios(contentLanguage)
    }

    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<FirstAidScenario?>(null) }
    var notFound by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var resultSource by remember { mutableStateOf("builtin") }

    val onVoiceModeChange: (String) -> Unit = { mode ->
        val nextLanguage = if (mode == "ru") "ru" else language

        // Если меняется язык материалов, возвращаемся к списку,
        // чтобы инструкция и озвучка совпадали по языку.
        if (nextLanguage != contentLanguage) {
            speaker.stop()
            selected = null
            notFound = false
        }

        voiceMode = mode
        prefs.edit()
            .putString("first_aid_voice_language_v2", mode)
            .apply()
    }

    val onCallEmergency: () -> Unit = {
        speaker.stop()
        EmergencyDialer.call(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        CabinetTopBar(
            title = stringResource(R.string.first_aid_ai_badge),
            subtitle = stringResource(R.string.first_aid_title),
            onBackClick = onBack
        )

        val current = selected

        if (current == null) {
            FirstAidHome(
                scenarios = scenarios,
                query = query,
                notFound = notFound,
                loading = loading,
                onQueryChange = {
                    query = it
                    notFound = false
                },
                onSubmit = {
                    val text = query.trim()

                    if (text.isNotEmpty() && !loading) {
                        scope.launch {
                            loading = true
                            notFound = false

                            val online = onAskAi(text, contentLanguage)

                            loading = false

                            if (online != null) {
                                speaker.stop()
                                resultSource = "ai"
                                selected = online
                            } else {
                                val offline = FirstAidContent.findScenario(
                                    text,
                                    contentLanguage
                                )

                                if (offline != null) {
                                    speaker.stop()
                                    resultSource = "fallback"
                                    selected = offline
                                } else {
                                    resultSource = "fallback"
                                    notFound = true
                                }
                            }
                        }
                    }
                },
                onSelect = { scenario ->
                    speaker.stop()
                    resultSource = "builtin"
                    selected = scenario
                },
                onCallEmergency = onCallEmergency
            )
        } else {
            FirstAidDetail(
                scenario = current,
                language = contentLanguage,
                speaker = speaker,
                resultSource = resultSource,
                voiceMode = voiceMode,
                onVoiceModeChange = onVoiceModeChange,
                onBackToList = {
                    speaker.stop()
                    selected = null
                },
                onCallEmergency = onCallEmergency
            )
        }
    }
}

// ─── Главный экран помощника ──────────────────────────────────

@Composable
private fun FirstAidHome(
    scenarios: List<FirstAidScenario>,
    query: String,
    notFound: Boolean,
    loading: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onSelect: (FirstAidScenario) -> Unit,
    onCallEmergency: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { FirstAidHeroCard() }

        item {
            FirstAidAskCard(
                query = query,
                notFound = notFound,
                loading = loading,
                onQueryChange = onQueryChange,
                onSubmit = onSubmit
            )
        }

        item { FirstAidEmergencyCard(onCallEmergency = onCallEmergency) }

        item {
            Text(
                text = stringResource(R.string.first_aid_categories_title),
                color = SalomatiTextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                scenarios.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { scenario ->
                            ScenarioCard(
                                scenario = scenario,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelect(scenario) }
                            )
                        }

                        if (row.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item { FirstAidDisclaimer() }
    }
}

@Composable
private fun FirstAidHeroCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0F766E), Color(0xFF14B8A6))
                )
            )
            .padding(18.dp)
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .align(Alignment.TopEnd)
                .offset(x = 55.dp, y = (-65).dp)
                .background(Color.White.copy(alpha = 0.10f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(80.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 22.dp, y = 30.dp)
                .background(Color.White.copy(alpha = 0.08f), CircleShape)
        )

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(Color.White.copy(alpha = 0.20f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.first_aid_ai_badge),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.first_aid_hero_title),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.3).sp
            )

            Spacer(Modifier.height(5.dp))

            Text(
                text = stringResource(R.string.first_aid_hero_desc),
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.16f))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(R.string.first_aid_offline),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun FirstAidAskCard(
    query: String,
    notFound: Boolean,
    loading: Boolean,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.first_aid_input_label),
                    color = SalomatiTextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SalomatiGreen.copy(alpha = 0.12f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(SalomatiGreen, CircleShape)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.first_aid_ai_online),
                        color = SalomatiGreen,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = stringResource(R.string.first_aid_input_hint),
                        color = SalomatiTextSecond,
                        fontSize = 13.sp
                    )
                },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SalomatiCardAlt,
                    unfocusedContainerColor = SalomatiCardAlt,
                    focusedBorderColor = SalomatiGreen,
                    unfocusedBorderColor = SalomatiDivider,
                    focusedTextColor = SalomatiTextPrimary,
                    unfocusedTextColor = SalomatiTextPrimary,
                    cursorColor = SalomatiGreen
                )
            )

            if (notFound) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.first_aid_not_recognized),
                    color = Color(0xFFEF4444),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onSubmit,
                enabled = query.isNotBlank() && !loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SalomatiGreen,
                    contentColor = Color.White,
                    disabledContainerColor = SalomatiGreen.copy(alpha = 0.35f),
                    disabledContentColor = Color.White.copy(alpha = 0.75f)
                )
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (loading) R.string.first_aid_searching
                        else R.string.first_aid_get_instruction
                    ),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FirstAidEmergencyCard(onCallEmergency: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color.White.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.PhoneInTalk,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.first_aid_emergency),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.first_aid_emergency_desc),
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }

                Text(
                    text = EmergencyDialer.AMBULANCE_NUMBER,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onCallEmergency,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFFDC2626)
                )
            ) {
                Icon(
                    Icons.Rounded.Call,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.first_aid_call_103),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ScenarioCard(
    scenario: FirstAidScenario,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val visual = scenarioVisual(scenario.id)

    Surface(
        modifier = modifier
            .height(106.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = SalomatiCard,
        shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(visual.color.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    visual.icon,
                    contentDescription = null,
                    tint = visual.color,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = scenario.title,
                color = SalomatiTextPrimary,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FirstAidDisclaimer() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SalomatiCardAlt)
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Rounded.Info,
            contentDescription = null,
            tint = SalomatiGreen,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.first_aid_disclaimer),
            color = SalomatiTextSecond,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
    }
}

// ─── Экран конкретного случая ─────────────────────────────────

@Composable
private fun FirstAidDetail(
    scenario: FirstAidScenario,
    language: String,
    speaker: FirstAidSpeaker,
    resultSource: String,
    voiceMode: String,
    onVoiceModeChange: (String) -> Unit,
    onBackToList: () -> Unit,
    onCallEmergency: () -> Unit
) {
    val visual = scenarioVisual(scenario.id)
    var answer by remember(scenario.id) { mutableStateOf<Boolean?>(null) }

    val dangerous = scenario.emergency ||
        (answer != null && answer == scenario.dangerAnswer)

    val stepWord = when (language) {
        "tg" -> "Қадам"
        "en" -> "Step"
        else -> "Шаг"
    }

    val fullText = remember(scenario.id, language) {
        buildString {
            append(scenario.title).append(". ")
            append(scenario.question).append(". ")
            scenario.steps.forEachIndexed { index, step ->
                append(stepWord).append(' ').append(index + 1).append(". ")
                append(step).append(' ')
            }
        }
    }

    val stepsText = remember(scenario.id, language) {
        buildString {
            scenario.steps.forEachIndexed { index, step ->
                append(stepWord).append(' ').append(index + 1).append(". ")
                append(step).append(' ')
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TextButton(
                onClick = onBackToList,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.first_aid_back_to_list),
                    color = SalomatiGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(visual.color.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        visual.icon,
                        contentDescription = null,
                        tint = visual.color,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column {
                    Text(
                        text = scenario.title,
                        color = SalomatiTextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(
                            if (resultSource == "ai") R.string.first_aid_ai_online
                            else R.string.first_aid_offline_result
                        ),
                        color = SalomatiGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (!scenario.summary.isNullOrBlank()) {
            item {
                Text(
                    text = scenario.summary,
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }

        if (resultSource == "fallback") {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SalomatiCardAlt)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = SalomatiTextSecond,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.first_aid_ai_fallback),
                        color = SalomatiTextSecond,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        if (scenario.emergency) {
            item {
                FirstAidAlertCard(
                    dangerous = true,
                    scenario = scenario,
                    onCallEmergency = onCallEmergency
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SalomatiCard)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.HelpOutline,
                            contentDescription = null,
                            tint = visual.color,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = stringResource(R.string.first_aid_question),
                            color = SalomatiTextSecond,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = scenario.question,
                        color = SalomatiTextPrimary,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { answer = false },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(13.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (answer == false) visual.color else SalomatiDivider
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.first_aid_no),
                                color = if (answer == false) visual.color else SalomatiTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = { answer = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (answer == true) visual.color
                                else visual.color.copy(alpha = 0.80f),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.first_aid_yes),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        if (!scenario.emergency && answer != null) {
            item {
                FirstAidAlertCard(
                    dangerous = dangerous,
                    scenario = scenario,
                    onCallEmergency = onCallEmergency
                )
            }
        }

        item {
            VoiceControlCard(
                speaker = speaker,
                fullText = fullText,
                voiceMode = voiceMode,
                onVoiceModeChange = onVoiceModeChange
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.first_aid_steps),
                    color = SalomatiTextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                    modifier = Modifier.weight(1f)
                )

                FilledTonalButton(
                    onClick = { speaker.speak(stepsText) },
                    enabled = speaker.ready && stepsText.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.first_aid_speak_steps),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        itemsIndexed(scenario.steps) { index, step ->
            StepCard(
                index = index,
                step = step,
                accent = visual.color,
                stepWord = stepWord,
                speaker = speaker
            )
        }

        item { FirstAidDisclaimer() }
    }
}

@Composable
private fun FirstAidAlertCard(
    dangerous: Boolean,
    scenario: FirstAidScenario,
    onCallEmergency: () -> Unit
) {
    val background = if (dangerous) Color(0xFFFEF2F2) else Color(0xFFECFDF5)
    val foreground = if (dangerous) Color(0xFFDC2626) else Color(0xFF059669)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = background)
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (dangerous) Icons.Rounded.Warning
                    else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (dangerous) R.string.first_aid_danger_title
                        else R.string.first_aid_safe_title
                    ),
                    color = foreground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = if (dangerous) scenario.dangerNote
                else stringResource(R.string.first_aid_safe_desc),
                color = Color(0xFF334155),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            if (dangerous) {
                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = onCallEmergency,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        Icons.Rounded.Call,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = stringResource(R.string.first_aid_call_103),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceControlCard(
    speaker: FirstAidSpeaker,
    fullText: String,
    voiceMode: String,
    onVoiceModeChange: (String) -> Unit
) {
    val statusText = when {
        speaker.failed -> stringResource(R.string.first_aid_tts_unavailable)
        speaker.onlineMode -> stringResource(R.string.first_aid_tts_online)
        else -> stringResource(R.string.first_aid_tts_ready)
    }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(SalomatiGreen.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (speaker.speaking) Icons.Rounded.GraphicEq
                        else Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = SalomatiGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.first_aid_voice),
                        color = SalomatiTextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = statusText,
                        color = if (speaker.failed) Color(0xFFEF4444)
                        else SalomatiTextSecond,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (speaker.speaking) {
                            speaker.stop()
                        } else {
                            speaker.speak(fullText)
                        }
                    },
                    enabled = speaker.ready,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        if (speaker.speaking) Icons.Rounded.Stop
                        else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (speaker.speaking) R.string.first_aid_stop
                            else R.string.first_aid_speak
                        ),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (speaker.failed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { speaker.retry() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.first_aid_tts_retry),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp),
                color = SalomatiDivider
            )

            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.first_aid_voice_language),
                    color = SalomatiTextSecond,
                    fontSize = 11.sp,
                    modifier = Modifier.weight(1f)
                )

                FilterChip(
                    selected = voiceMode == "auto",
                    onClick = { onVoiceModeChange("auto") },
                    label = {
                        Text(
                            text = stringResource(R.string.first_aid_voice_auto),
                            fontSize = 10.sp
                        )
                    },
                    shape = RoundedCornerShape(9.dp)
                )

                Spacer(Modifier.width(6.dp))

                FilterChip(
                    selected = voiceMode == "ru",
                    onClick = { onVoiceModeChange("ru") },
                    label = {
                        Text(
                            text = stringResource(R.string.first_aid_voice_russian),
                            fontSize = 10.sp
                        )
                    },
                    shape = RoundedCornerShape(9.dp)
                )
            }
        }
    }
}

@Composable
private fun StepCard(
    index: Int,
    step: String,
    accent: Color,
    stepWord: String,
    speaker: FirstAidSpeaker
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(10.dp))

            Text(
                text = step,
                color = SalomatiTextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp)
            )

            IconButton(
                onClick = {
                    speaker.speak("$stepWord ${index + 1}. $step")
                },
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    Icons.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.first_aid_voice),
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ─── Визуальные акценты случаев ───────────────────────────────

private data class ScenarioVisual(
    val icon: ImageVector,
    val color: Color
)

private fun scenarioVisual(id: String): ScenarioVisual = when (id) {
    "choking" -> ScenarioVisual(Icons.Rounded.Air, Color(0xFF0EA5E9))
    "fainting" -> ScenarioVisual(Icons.Rounded.PersonOff, Color(0xFF8B5CF6))
    "bleeding" -> ScenarioVisual(Icons.Rounded.WaterDrop, Color(0xFFEF4444))
    "burns" -> ScenarioVisual(Icons.Rounded.LocalFireDepartment, Color(0xFFF97316))
    "seizure" -> ScenarioVisual(Icons.Rounded.Bolt, Color(0xFFF59E0B))
    "not_breathing" -> ScenarioVisual(Icons.Rounded.MonitorHeart, Color(0xFFDC2626))
    else -> ScenarioVisual(Icons.Rounded.MedicalServices, Color(0xFF14B8A6))
}

// ─── Озвучка (Text-To-Speech) ─────────────────────────────────

@Composable
private fun rememberFirstAidSpeaker(language: String): FirstAidSpeaker {
    val context = LocalContext.current
    val speaker = remember(language) { FirstAidSpeaker(context, language) }

    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }

    return speaker
}

private class FirstAidSpeaker(
    context: Context,
    private val language: String
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var engine: TextToSpeech? = null
    private var playJob: Job? = null
    private var player: MediaPlayer? = null

    // Кнопки озвучки доступны сразу: если локального русского голоса нет,
    // звук автоматически идёт через онлайн-синтез речи.
    var ready by mutableStateOf(true)
        private set

    var failed by mutableStateOf(false)
        private set

    var speaking by mutableStateOf(false)
        private set

    var onlineMode by mutableStateOf(false)
        private set

    private var localReady = false

    init {
        initEngine()
    }

    private fun updateOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun initEngine() {
        engine = TextToSpeech(appContext) { status ->
            val tts = engine

            if (status == TextToSpeech.SUCCESS && tts != null) {
                if (configureLanguage(tts)) {
                    // Немного медленнее и чётче — инструкции легче воспринимать.
                    tts.setSpeechRate(0.90f)
                    tts.setPitch(1.0f)

                    tts.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                updateOnMain { speaking = true }
                            }

                            override fun onDone(utteranceId: String?) {
                                updateOnMain { speaking = false }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                updateOnMain { speaking = false }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                updateOnMain { speaking = false }
                            }
                        }
                    )

                    updateOnMain {
                        localReady = true
                        onlineMode = false
                        ready = true
                    }
                } else {
                    // Локального русского голоса нет — включаем онлайн-озвучку.
                    updateOnMain {
                        localReady = false
                        onlineMode = true
                        ready = true
                    }
                }
            } else {
                updateOnMain {
                    localReady = false
                    onlineMode = true
                    ready = true
                }
            }
        }
    }

    /** Повторная попытка (например, после появления интернета или голоса). */
    fun retry() {
        failed = false
        if (localReady) return

        val old = engine
        engine = null

        try {
            old?.stop()
            old?.shutdown()
        } catch (_: Exception) {
            // Игнорируем ошибки старого движка
        }

        initEngine()
    }

    private fun cancelPlayback() {
        playJob?.cancel()
        playJob = null

        val currentPlayer = player
        player = null
        try {
            currentPlayer?.stop()
        } catch (_: Exception) {
            // Игнорируем
        }
        try {
            currentPlayer?.release()
        } catch (_: Exception) {
            // Игнорируем
        }

        try {
            engine?.stop()
        } catch (_: Exception) {
            // Игнорируем
        }

        speaking = false
    }

    /**
     * Подбирает реально поддерживаемый голос. Для русского языка
     * сначала пробует ru-RU, затем ищет любой русский голос среди
     * установленных — это лечит «английскую» озвучку на устройствах,
     * где локаль ru-RU отсутствует или подменяется системной.
     */
    private fun configureLanguage(tts: TextToSpeech): Boolean {
        val preferredLanguage = when (language) {
            "en" -> "en"
            else -> "ru"
        }

        val candidates: List<Locale> = when (language) {
            "en" -> listOf(
                Locale.US,
                Locale.UK,
                Locale.ENGLISH
            )
            "tg" -> listOf(
                Locale.forLanguageTag("ru-RU"),
                Locale("ru", "RU"),
                Locale.forLanguageTag("tg-TJ")
            )
            else -> listOf(
                Locale.forLanguageTag("ru-RU"),
                Locale("ru", "RU"),
                Locale.forLanguageTag("ru")
            )
        }

        for (locale in candidates) {
            val result = tts.setLanguage(locale)
            if (
                result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                val actual = tts.voice?.locale?.language
                    ?: tts.language?.language
                // Если движок принял локаль, но ещё не сообщил её —
                // доверяем результату setLanguage. А вот подмену на
                // английский голос отсекаем.
                if (actual.isNullOrBlank() ||
                    actual.lowercase().startsWith(preferredLanguage)
                ) {
                    return true
                }
            }
        }

        // Резервный поиск среди установленных голосов (сначала офлайн).
        val voices = try {
            tts.voices ?: emptySet()
        } catch (_: Exception) {
            emptySet()
        }

        val voice = voices
            .filter {
                it.locale.language
                    .lowercase()
                    .startsWith(preferredLanguage)
            }
            .sortedBy { if (it.isNetworkConnectionRequired) 1 else 0 }
            .firstOrNull()

        if (voice != null) {
            return try {
                tts.voice = voice
                val actual = tts.voice?.locale?.language
                actual != null &&
                    actual.lowercase().startsWith(preferredLanguage)
            } catch (_: Exception) {
                false
            }
        }

        // Для таджикского допустим русский голос как резерв.
        if (language == "tg") {
            val ruVoice = voices
                .firstOrNull { it.locale.language.equals("ru", ignoreCase = true) }
            if (ruVoice != null) {
                return try {
                    tts.voice = ruVoice
                    true
                } catch (_: Exception) {
                    false
                }
            }
        }

        return false
    }

    fun speak(text: String) {
        if (text.isBlank()) return

        cancelPlayback()
        failed = false

        val tts = engine
        if (localReady && tts != null) {
            speaking = true
            val result = try {
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "salomati_first_aid")
            } catch (_: Exception) {
                TextToSpeech.ERROR
            }

            if (result != TextToSpeech.ERROR) return

            speaking = false
        }

        // Локальный русский голос недоступен — говорим через онлайн-синтез.
        speakOnline(text)
    }

    private fun speakOnline(text: String) {
        val lang = if (language == "en") "en" else "ru"

        playJob = scope.launch {
            speaking = true
            var success = true
            val chunks = splitForTts(text)

            if (chunks.isEmpty()) {
                speaking = false
                return@launch
            }

            for (chunk in chunks) {
                if (!isActive) return@launch

                val file = withContext(Dispatchers.IO) {
                    downloadChunk(chunk, lang)
                }

                if (!isActive) {
                    try {
                        file?.delete()
                    } catch (_: Exception) {
                    }
                    return@launch
                }

                if (file == null) {
                    success = false
                    break
                }

                val played = playFile(file)
                if (!played) {
                    success = false
                    break
                }
            }

            if (isActive) {
                speaking = false
                if (!success) failed = true
            }
        }
    }

    /**
     * Режет длинный текст на короткие фрагменты: онлайн-синтез Google
     * принимает примерно до 200 символов за один запрос.
     */
    private fun splitForTts(text: String, maxLen: Int = 170): List<String> {
        val normalized = text.replace(Regex("\\s+"), " ").trim()
        if (normalized.isEmpty()) return emptyList()
        if (normalized.length <= maxLen) return listOf(normalized)

        val result = mutableListOf<String>()
        var start = 0

        while (start < normalized.length) {
            var end = minOf(start + maxLen, normalized.length)

            if (end < normalized.length) {
                val window = normalized.substring(start, end)
                val separators = listOf(". ", "! ", "? ", "; ", ", ", " ")
                var bestBreak = -1

                for (separator in separators) {
                    val index = window.lastIndexOf(separator)
                    if (index > maxLen / 3) {
                        bestBreak = index + separator.length
                        break
                    }
                }

                if (bestBreak > 0) {
                    end = start + bestBreak
                }
            }

            val chunk = normalized.substring(start, end).trim()
            if (chunk.isNotEmpty()) result.add(chunk)
            start = end

            while (start < normalized.length && normalized[start] == ' ') start++
        }

        return result
    }

    /** Скачивает mp3-фрагмент онлайн-озвучки во временный файл кэша. */
    private fun downloadChunk(text: String, lang: String): File? {
        val encoded = try {
            URLEncoder.encode(text, "UTF-8").replace("+", "%20")
        } catch (_: Exception) {
            return null
        }

        val hosts = listOf(
            "translate.google.com",
            "translate.googleapis.com"
        )

        val dir = File(appContext.cacheDir, "tts").apply { mkdirs() }
        cleanupOldFiles(dir)

        for (host in hosts) {
            val url =
                "https://$host/translate_tts?ie=UTF-8&client=tw-ob&tl=$lang&q=$encoded"
            var connection: HttpURLConnection? = null

            try {
                connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 7000
                    readTimeout = 12000
                    setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                            "AppleWebKit/537.36 (KHTML, like Gecko) " +
                            "Chrome/120.0.0.0 Safari/537.36"
                    )
                    setRequestProperty("Referer", "https://translate.google.com/")
                    setRequestProperty("Accept", "audio/mpeg,*/*")
                }

                if (connection.responseCode !in 200..299) {
                    connection.disconnect()
                    continue
                }

                val bytes = connection.inputStream.use { it.readBytes() }
                connection.disconnect()

                if (!looksLikeAudio(bytes)) continue

                val file = File(dir, "salomati_tts_${System.nanoTime()}.mp3")
                file.outputStream().use { it.write(bytes) }
                return file
            } catch (_: Exception) {
                try {
                    connection?.disconnect()
                } catch (_: Exception) {
                    // Игнорируем
                }
            }
        }

        return null
    }

    private fun looksLikeAudio(bytes: ByteArray): Boolean {
        if (bytes.size < 500) return false

        // ID3-заголовок или MP3-фрейм (0xFF ...)
        if (
            bytes.size >= 3 &&
            bytes[0] == 0x49.toByte() &&
            bytes[1] == 0x44.toByte() &&
            bytes[2] == 0x33.toByte()
        ) {
            return true
        }

        return bytes[0] == 0xFF.toByte()
    }

    private fun cleanupOldFiles(dir: File) {
        try {
            val cutoff = System.currentTimeMillis() - 60L * 60L * 1000L
            dir.listFiles()?.forEach { file ->
                if (
                    file.name.startsWith("salomati_tts_") &&
                    file.lastModified() < cutoff
                ) {
                    file.delete()
                }
            }
        } catch (_: Exception) {
            // Игнорируем
        }
    }

    /** Проигрывает скачанный mp3 и ждёт окончания фрагмента. */
    private suspend fun playFile(file: File): Boolean {
        return suspendCancellableCoroutine { continuation ->
            try {
                val mediaPlayer = MediaPlayer()
                player = mediaPlayer

                mediaPlayer.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                mediaPlayer.setDataSource(file.absolutePath)

                mediaPlayer.setOnCompletionListener { finished ->
                    if (player === finished) player = null
                    try {
                        finished.release()
                    } catch (_: Exception) {
                        // Игнорируем
                    }
                    file.delete()
                    if (continuation.isActive) continuation.resume(true)
                }

                mediaPlayer.setOnErrorListener { failedPlayer, _, _ ->
                    if (player === failedPlayer) player = null
                    try {
                        failedPlayer.release()
                    } catch (_: Exception) {
                        // Игнорируем
                    }
                    file.delete()
                    if (continuation.isActive) continuation.resume(false)
                    true
                }

                continuation.invokeOnCancellation {
                    if (player === mediaPlayer) player = null
                    try {
                        mediaPlayer.stop()
                    } catch (_: Exception) {
                        // Игнорируем
                    }
                    try {
                        mediaPlayer.release()
                    } catch (_: Exception) {
                        // Игнорируем
                    }
                    file.delete()
                }

                mediaPlayer.prepare()
                mediaPlayer.start()
            } catch (_: Exception) {
                val failedPlayer = player
                player = null
                try {
                    failedPlayer?.release()
                } catch (_: Exception) {
                    // Игнорируем
                }
                file.delete()
                if (continuation.isActive) continuation.resume(false)
            }
        }
    }

    fun stop() {
        cancelPlayback()
    }

    fun shutdown() {
        cancelPlayback()
        try {
            engine?.shutdown()
        } catch (_: Exception) {
            // Игнорируем
        }
        engine = null
        scope.cancel()
    }
}
