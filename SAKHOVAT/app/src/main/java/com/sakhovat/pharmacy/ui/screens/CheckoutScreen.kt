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
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Современное оформление заказа: способ получения, адрес, аптека,
 * оплата и итог — в аккуратных карточках с закреплённой кнопкой заказа.
 */
@Composable
fun CheckoutScreen(
    user: User,
    cart: Map<Int, Int>,
    medicines: List<Medicine>,
    pharmacies: List<Pharmacy>,
    onSubmitOrder: (
        itemsSummary: String,
        totalAmount: Double,
        deliveryAddress: String,
        deliveryType: String,
        pharmacyName: String
    ) -> Unit,
    onBackClick: () -> Unit,
    initialPharmacyName: String? = null
) {
    val somoniStr = stringResource(R.string.catalog_somoni)

    val cartItems = remember(cart, medicines) {
        medicines.filter { it.id in cart.keys }
    }
    val goodsTotal = remember(cartItems, cart) {
        cartItems.sumOf { it.price * (cart[it.id] ?: 0) }
    }

    var deliveryType by remember { mutableStateOf("delivery") } // "delivery" or "pickup"
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(user.phone) }
    var comment by remember { mutableStateOf("") }

    val defaultPharmacyName = pharmacies.firstOrNull()?.name ?: "Аптека SAKHOVAT №1 (пр. Рудаки, 45)"
    var selectedPharmacy by remember(initialPharmacyName) {
        mutableStateOf(
            initialPharmacyName?.takeIf { it.isNotBlank() } ?: defaultPharmacyName
        )
    }
    var paymentMethod by remember { mutableStateOf("cash") } // "cash", "card", "qr"

    var errorMessage by remember { mutableStateOf("") }

    val deliveryFee = if (deliveryType == "delivery") 15.0 else 0.0
    val totalToPay = goodsTotal + deliveryFee

    val pharmacyList = if (pharmacies.isNotEmpty()) {
        pharmacies.map { it.name }
    } else {
        listOf("Аптека SAKHOVAT №1 (пр. Рудаки, 45)", "Аптека «Маркази Шифо» (ул. Айни, 12)")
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
                    text = stringResource(R.string.checkout_title),
                    color = SalomatiTextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        bottomBar = {
            Surface(
                color = SalomatiSurface,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                shadowElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.checkout_total_to_pay),
                            color = SalomatiTextSecond,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${"%.2f".format(totalToPay)} $somoniStr",
                            color = SalomatiGreen,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = {
                            if (deliveryType == "delivery" && address.isBlank()) {
                                errorMessage = "Пожалуйста, укажите адрес доставки"
                                return@Button
                            }
                            if (phone.isBlank()) {
                                errorMessage = "Пожалуйста, укажите контактный телефон"
                                return@Button
                            }

                            val summary = cartItems.joinToString(", ") { med ->
                                "${med.nameRu} x${cart[med.id]}"
                            }

                            val finalAddress = if (deliveryType == "delivery") {
                                address.trim() + if (comment.isNotBlank()) " (коммент: ${comment.trim()})" else ""
                            } else {
                                selectedPharmacy
                            }

                            onSubmitOrder(
                                summary,
                                totalToPay,
                                finalAddress,
                                deliveryType,
                                selectedPharmacy
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.checkout_submit),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (errorMessage.isNotBlank()) {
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
                            text = errorMessage,
                            color = SalomatiError,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // ── 1. Способ получения ────────────────────────────────
            SectionTitle(stringResource(R.string.checkout_delivery_type))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DeliveryOptionCard(
                    title = stringResource(R.string.checkout_type_courier),
                    icon = Icons.Rounded.LocalShipping,
                    isSelected = deliveryType == "delivery",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        deliveryType = "delivery"
                        errorMessage = ""
                    }
                )

                DeliveryOptionCard(
                    title = stringResource(R.string.checkout_type_pickup),
                    icon = Icons.Rounded.Store,
                    isSelected = deliveryType == "pickup",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        deliveryType = "pickup"
                        errorMessage = ""
                    }
                )
            }

            // ── 2. Адрес или выбор аптеки ─────────────────────────
            if (deliveryType == "delivery") {
                CheckoutCard {
                    Text(
                        text = stringResource(R.string.checkout_address_label),
                        color = SalomatiTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    CheckoutTextField(
                        value = address,
                        onValueChange = {
                            address = it
                            errorMessage = ""
                        },
                        placeholder = stringResource(R.string.checkout_address_hint)
                    )

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = stringResource(R.string.checkout_comment_label),
                        color = SalomatiTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    CheckoutTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        placeholder = stringResource(R.string.checkout_comment_hint)
                    )
                }
            }

            // Выбор аптеки доступен и при доставке, и при самовывозе:
            // так клиент сам решает, из какой аптеки заказать лекарства.
            CheckoutCard {
                Text(
                    text = if (deliveryType == "delivery") {
                        "Аптека для заказа"
                    } else {
                        stringResource(R.string.checkout_select_pharmacy)
                    },
                    color = SalomatiTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))

                pharmacyList.forEach { pharm ->
                    val isChosen = selectedPharmacy == pharm
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedPharmacy = pharm }
                            .padding(vertical = 9.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isChosen,
                            onClick = { selectedPharmacy = pharm },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = SalomatiGreen,
                                unselectedColor = SalomatiTextSecond
                            )
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = pharm,
                            color = if (isChosen) SalomatiTextPrimary else SalomatiTextSecond,
                            fontSize = 13.sp,
                            fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // ── 3. Контактный телефон ─────────────────────────────
            CheckoutCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(SalomatiCardAlt, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = SalomatiGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.checkout_phone_label),
                        color = SalomatiTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(10.dp))
                CheckoutTextField(
                    value = phone,
                    onValueChange = {
                        phone = it
                        errorMessage = ""
                    },
                    placeholder = stringResource(R.string.auth_phone_hint),
                    keyboardType = KeyboardType.Phone
                )
            }

            // ── 4. Способ оплаты ──────────────────────────────────
            SectionTitle(stringResource(R.string.checkout_payment_method))

            CheckoutCard {
                val methods = listOf(
                    Triple("cash", stringResource(R.string.checkout_payment_cash), Icons.Rounded.Payments),
                    Triple("card", stringResource(R.string.checkout_payment_card), Icons.Rounded.CreditCard),
                    Triple("qr", stringResource(R.string.checkout_payment_qr), Icons.Rounded.QrCode2)
                )

                methods.forEach { (key, label, icon) ->
                    val isChosen = paymentMethod == key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { paymentMethod = key }
                            .padding(vertical = 7.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    if (isChosen) SalomatiGreen.copy(alpha = 0.14f) else SalomatiCardAlt,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (isChosen) SalomatiGreen else SalomatiTextSecond,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = label,
                            color = if (isChosen) SalomatiTextPrimary else SalomatiTextSecond,
                            fontSize = 14.sp,
                            fontWeight = if (isChosen) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        RadioButton(
                            selected = isChosen,
                            onClick = { paymentMethod = key },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = SalomatiGreen,
                                unselectedColor = SalomatiTextSecond
                            )
                        )
                    }
                }
            }

            // ── 5. Состав и стоимость ─────────────────────────────
            CheckoutCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(SalomatiCardAlt, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Receipt,
                            contentDescription = null,
                            tint = SalomatiGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.checkout_order_summary),
                        color = SalomatiTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(12.dp))

                cartItems.forEach { med ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${med.nameRu} × ${cart[med.id]}",
                            color = SalomatiTextSecond,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${"%.2f".format(med.price * (cart[med.id] ?: 0))} $somoniStr",
                            color = SalomatiTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                HorizontalDivider(
                    color = SalomatiDivider,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                SummaryRow(
                    label = stringResource(R.string.checkout_goods),
                    value = "${"%.2f".format(goodsTotal)} $somoniStr"
                )

                Spacer(Modifier.height(6.dp))

                SummaryRow(
                    label = stringResource(R.string.checkout_delivery_fee),
                    value = if (deliveryFee == 0.0) {
                        stringResource(R.string.checkout_delivery_free)
                    } else {
                        "${"%.2f".format(deliveryFee)} $somoniStr"
                    },
                    valueColor = if (deliveryFee == 0.0) SalomatiGreen else SalomatiTextPrimary
                )

                HorizontalDivider(
                    color = SalomatiDivider,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.cart_total),
                        color = SalomatiTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${"%.2f".format(totalToPay)} $somoniStr",
                        color = SalomatiGreen,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

// ─── Вспомогательные компоненты ───────────────────────────────

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = SalomatiTextPrimary,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun CheckoutCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun CheckoutTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(placeholder, color = SalomatiTextSecond, fontSize = 13.sp)
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        singleLine = true,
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
            unfocusedTextColor = SalomatiTextPrimary
        )
    )
}

@Composable
private fun DeliveryOptionCard(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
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
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        if (isSelected) SalomatiGreen.copy(alpha = 0.14f) else SalomatiCardAlt,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (isSelected) SalomatiGreen else SalomatiTextSecond,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = title,
                color = if (isSelected) SalomatiTextPrimary else SalomatiTextSecond,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = SalomatiTextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = SalomatiTextSecond,
            fontSize = 13.sp
        )
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
