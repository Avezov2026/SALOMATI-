package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран выбора языка при первом запуске.
 * Показывается один раз — после выбора язык сохраняется и экран больше не появляется.
 */
@Composable
fun LanguageSelectScreen(
    onLanguageSelected: (String) -> Unit
) {
    var selectedLang by remember { mutableStateOf("ru") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        // Декоративный градиент сверху
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SalomatiGreenDark.copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // Логотип / Иконка
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(SalomatiGreen, SalomatiGreenDark)
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "S",
                    color = Color.White,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "SALOMATI",
                color = SalomatiGreen,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = stringResource(R.string.app_tagline),
                color = SalomatiTextSecond,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(44.dp))

            // Заголовок выбора языка
            Text(
                text = stringResource(R.string.select_language),
                color = SalomatiTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.select_language_subtitle),
                color = SalomatiTextSecond,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            Spacer(Modifier.height(32.dp))

            // Карточки языков
            LanguageOption(
                code = "tg",
                label = "Тоҷикӣ",
                flag = "🇹🇯",
                native = "Забони миллӣ",
                selected = selectedLang == "tg",
                onClick = { selectedLang = "tg" }
            )

            Spacer(Modifier.height(12.dp))

            LanguageOption(
                code = "ru",
                label = "Русский",
                flag = "🇷🇺",
                native = "Государственный язык",
                selected = selectedLang == "ru",
                onClick = { selectedLang = "ru" }
            )

            Spacer(Modifier.height(12.dp))

            LanguageOption(
                code = "en",
                label = "English",
                flag = "🇬🇧",
                native = "International language",
                selected = selectedLang == "en",
                onClick = { selectedLang = "en" }
            )

            Spacer(Modifier.height(40.dp))

            // Кнопка «Продолжить»
            Button(
                onClick = { onLanguageSelected(selectedLang) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SalomatiGreen
                )
            ) {
                Text(
                    text = when (selectedLang) {
                        "tg" -> "Идома додан"
                        "en" -> "Continue"
                        else -> "Продолжить"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun LanguageOption(
    code: String,
    label: String,
    flag: String,
    native: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (selected) SalomatiGreen else SalomatiDivider
    val bgColor = if (selected) SalomatiCardAlt else SalomatiCard

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = flag, fontSize = 28.sp)

        Spacer(Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = SalomatiTextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = native,
                color = SalomatiTextSecond,
                fontSize = 12.sp
            )
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(SalomatiGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
