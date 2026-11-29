package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран корзины покупок с расчётом суммы и проверкой авторизации при заказе.
 */
@Composable
fun CartScreen(
    cart: Map<Int, Int>,
    medicines: List<Medicine>,
    isLoggedIn: Boolean,
    onAddToCart: (Medicine) -> Unit,
    onRemoveFromCart: (Int) -> Unit,
    onDeleteFromCart: (Int) -> Unit,
    onClearCart: () -> Unit,
    onBackClick: () -> Unit,
    onAuthRequired: () -> Unit,
    onCheckout: () -> Unit
) {
    var showAuthDialog by remember { mutableStateOf(false) }

    val cartMedicines = medicines.filter { it.id in cart.keys }
    val totalSum = cartMedicines.sumOf { it.price * (cart[it.id] ?: 0) }
    val somoniStr = stringResource(R.string.catalog_somoni)

    Scaffold(
        containerColor = SalomatiBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SalomatiSurface)
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = SalomatiTextPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.cart_title),
                        color = SalomatiTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (cartMedicines.isNotEmpty()) {
                    TextButton(onClick = onClearCart) {
                        Text(
                            text = stringResource(R.string.cart_clear),
                            color = SalomatiError,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (cartMedicines.isNotEmpty()) {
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
                                text = stringResource(R.string.cart_total),
                                color = SalomatiTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${"%.2f".format(totalSum)} $somoniStr",
                                color = SalomatiGreen,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = {
                                if (!isLoggedIn) {
                                    showAuthDialog = true
                                } else {
                                    onCheckout()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
                        ) {
                            Text(
                                text = stringResource(R.string.cart_checkout),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (cartMedicines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛒", fontSize = 48.sp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.cart_empty),
                        color = SalomatiTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Добавьте лекарства из каталога для заказа",
                        color = SalomatiTextSecond,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cartMedicines) { medicine ->
                    val count = cart[medicine.id] ?: 1

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Иконка препарата
                            Box(
                                modifier = Modifier
                                    .size(65.dp)
                                    .background(SalomatiCardAlt, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                MedicineImage(
                                    imageName = medicine.imageName,
                                    modifier = Modifier
                                        .size(50.dp)
                                        .padding(4.dp)
                                )
                            }

                            Spacer(Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = medicine.nameRu,
                                    color = SalomatiTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${"%.2f".format(medicine.price)} $somoniStr",
                                    color = SalomatiGreen,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Регулятор количества
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { onRemoveFromCart(medicine.id) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(SalomatiCardAlt, CircleShape)
                                ) {
                                    Icon(
                                        Icons.Default.Remove,
                                        contentDescription = null,
                                        tint = SalomatiTextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Text(
                                    text = count.toString(),
                                    color = SalomatiTextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                IconButton(
                                    onClick = { onAddToCart(medicine) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(SalomatiGreen, CircleShape)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteFromCart(medicine.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = null,
                                        tint = SalomatiError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAuthDialog) {
        AuthRequiredDialog(
            message = stringResource(R.string.auth_required_order),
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
}
