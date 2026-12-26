package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран настроек аккаунта: личные данные и смена пароля.
 */
@Composable
fun AccountSettingsScreen(
    user: User,
    onSaveProfile: (String, String, String, String) -> Unit,
    onChangePassword: (String, String, String, (String) -> Unit, () -> Unit) -> Unit,
    onBackClick: () -> Unit
) {
    var firstName by remember { mutableStateOf(user.firstName) }
    var lastName by remember { mutableStateOf(user.lastName) }
    var email by remember { mutableStateOf(user.email) }
    var birthDate by remember { mutableStateOf(user.birthDate) }

    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    var profileSavedNotice by remember { mutableStateOf(false) }
    var passwordSavedNotice by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        CabinetTopBar(
            title = stringResource(R.string.account_settings_title),
            subtitle = user.phone,
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsSectionLabel("Личные данные")

            SettingsCard {
                CabinetField(
                    label = stringResource(R.string.auth_first_name),
                    value = firstName,
                    onValueChange = { firstName = it },
                    icon = Icons.Rounded.Person
                )
                CabinetField(
                    label = stringResource(R.string.auth_last_name),
                    value = lastName,
                    onValueChange = { lastName = it },
                    icon = Icons.Rounded.Badge
                )
                CabinetField(
                    label = stringResource(R.string.auth_email),
                    value = email,
                    onValueChange = { email = it },
                    icon = Icons.Rounded.Email,
                    keyboardType = KeyboardType.Email
                )
                CabinetField(
                    label = stringResource(R.string.auth_birth_date),
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    icon = Icons.Rounded.CalendarMonth
                )

                if (profileSavedNotice) {
                    SuccessBanner(text = stringResource(R.string.account_settings_saved))
                }

                Button(
                    onClick = {
                        onSaveProfile(firstName, lastName, email, birthDate)
                        profileSavedNotice = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        Icons.Rounded.Save,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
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

            Spacer(Modifier.height(6.dp))

            SettingsSectionLabel(stringResource(R.string.account_change_password))

            SettingsCard {
                SettingsPasswordField(
                    value = oldPassword,
                    onValueChange = { oldPassword = it },
                    label = stringResource(R.string.account_old_password)
                )
                SettingsPasswordField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = stringResource(R.string.account_new_password)
                )
                SettingsPasswordField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = stringResource(R.string.auth_confirm_password)
                )

                if (passwordError.isNotEmpty()) {
                    val errMsg = when (passwordError) {
                        "err_old_password_wrong" -> stringResource(R.string.err_old_password_wrong)
                        "err_password_short" -> stringResource(R.string.err_password_short)
                        "err_passwords_mismatch" -> stringResource(R.string.err_passwords_mismatch)
                        else -> stringResource(R.string.error_generic)
                    }
                    ErrorBanner(text = errMsg)
                }

                if (passwordSavedNotice) {
                    SuccessBanner(text = "Пароль успешно изменён")
                }

                Button(
                    onClick = {
                        passwordError = ""
                        passwordSavedNotice = false
                        onChangePassword(
                            oldPassword,
                            newPassword,
                            confirmPassword,
                            { err -> passwordError = err },
                            {
                                passwordSavedNotice = true
                                oldPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(
                        Icons.Rounded.LockReset,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.account_change_password),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

// ─── Вспомогательные компоненты ───────────────────────────────

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = SalomatiTextSecond,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String
) {
    Column {
        Text(
            text = label,
            color = SalomatiTextSecond,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(6.dp))
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = SalomatiGreen,
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            textStyle = LocalTextStyle.current.copy(color = SalomatiTextPrimary, fontSize = 14.sp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SalomatiCardAlt,
                unfocusedContainerColor = SalomatiCardAlt,
                disabledContainerColor = SalomatiCardAlt,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = SalomatiGreen
            )
        )
    }
}

@Composable
private fun SuccessBanner(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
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
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = SalomatiGreen,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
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
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = SalomatiError,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
