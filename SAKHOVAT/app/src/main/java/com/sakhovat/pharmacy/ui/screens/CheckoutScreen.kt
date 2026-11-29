package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Store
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
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.Pharmacy
import com.sakhovat.pharmacy.data.User
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран оформления заказа (Checkout).
 * Позволяет выбрать способ получения (курьер / самовывоз), аптеку, способ оплаты
 * и подтвердить размещение заказа.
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
    onBackClick: () -> Unit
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
    var selectedPharmacy by remember { mutableStateOf(defaultPharmacyName) }
    var paymentMethod by remember { mutableStateOf("cash") } // "cash", "card", "qr"

    var errorMessage by remember { mutableStateOf("") }

    val deliveryFee = if (deliveryType == "delivery") 15.0 else 0.0
    val totalToPay = goodsTotal + deliveryFee

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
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
                    text = stringResource(R.string.checkout_title),
                    color = SalomatiTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        bottomBar = {
            Surface(
                color = SalomatiSurface,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.checkout_total_to_pay),
                            color = SalomatiTextSecond,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "${"%.2f".format(totalToPay)} $somoniStr",
                            color = SalomatiGreen,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (errorMessage.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SalomatiError.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        color = SalomatiError,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // ── 1. Способ получения ────────────────────────────────
            Text(
                text = stringResource(R.string.checkout_delivery_type),
                color = SalomatiTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DeliveryOptionCard(
                    title = stringResource(R.string.checkout_type_courier),
                    icon = Icons.Default.LocalShipping,
                    isSelected = deliveryType == "delivery",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        deliveryType = "delivery"
                        errorMessage = ""
                    }
                )

                DeliveryOptionCard(
                    title = stringResource(R.string.checkout_type_pickup),
                    icon = Icons.Default.Store,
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.checkout_address_label),
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = address,
                            onValueChange = {
                                address = it
                                errorMessage = ""
                            },
                            placeholder = {
                                Text(stringResource(R.string.checkout_address_hint), color = SalomatiTextSecond, fontSize = 13.sp)
                            },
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

                        Text(
                            text = stringResource(R.string.checkout_comment_label),
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = comment,
                            onValueChange = { comment = it },
                            placeholder = {
                                Text(stringResource(R.string.checkout_comment_hint), color = SalomatiTextSecond, fontSize = 13.sp)
                            },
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
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.checkout_select_pharmacy),
                            color = SalomatiTextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        val list = if (pharmacies.isNotEmpty()) pharmacies.map { it.name } else listOf("Аптека SAKHOVAT №1 (пр. Рудаки, 45)", "Аптека «Маркази Шифо» (ул. Айни, 12)")
                        list.forEach { pharm ->
                            val isChosen = selectedPharmacy == pharm
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isChosen) SalomatiCardAlt else Color.Transparent)
                                    .clickable { selectedPharmacy = pharm }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = pharm,
                                    color = if (isChosen) SalomatiGreen else SalomatiTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal
                                )
                                if (isChosen) {
                                    Icon(Icons.Default.Check, null, tint = SalomatiGreen)
                                }
                            }
                        }
                    }
                }
            }

            // ── 3. Контактный телефон ─────────────────────────────
            Card(
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.checkout_phone_label),
                        color = SalomatiTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it
                            errorMessage = ""
                        },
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

            // ── 4. Способ оплаты ──────────────────────────────────
            Text(
                text = stringResource(R.string.checkout_payment_method),
                color = SalomatiTextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    val methods = listOf(
                        "cash" to stringResource(R.string.checkout_payment_cash),
                        "card" to stringResource(R.string.checkout_payment_card),
                        "qr"   to stringResource(R.string.checkout_payment_qr)
                    )

                    methods.forEach { (key, label) ->
                        val isChosen = paymentMethod == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isChosen) SalomatiCardAlt else Color.Transparent)
                                .clickable { paymentMethod = key }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                color = if (isChosen) SalomatiGreen else SalomatiTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal
                            )
                            if (isChosen) {
                                Icon(Icons.Default.Check, null, tint = SalomatiGreen)
                            }
                        }
                    }
                }
            }

            // ── 5. Состав и стоимость ─────────────────────────────
            Card(
                colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.checkout_order_summary),
                        color = SalomatiTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )

                    cartItems.forEach { med ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${med.nameRu} × ${cart[med.id]}",
                                color = SalomatiTextSecond,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${"%.2f".format(med.price * (cart[med.id] ?: 0))} $somoniStr",
                                color = SalomatiTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    HorizontalDivider(color = SalomatiDivider, modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.checkout_delivery_fee),
                            color = SalomatiTextSecond,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (deliveryFee == 0.0) stringResource(R.string.checkout_delivery_free) else "${"%.2f".format(deliveryFee)} $somoniStr",
                            color = if (deliveryFee == 0.0) SalomatiGreen else SalomatiTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun DeliveryOptionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) SalomatiCardAlt else SalomatiCard
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (isSelected) SalomatiGreen else SalomatiTextSecond,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                color = if (isSelected) SalomatiGreen else SalomatiTextPrimary,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
