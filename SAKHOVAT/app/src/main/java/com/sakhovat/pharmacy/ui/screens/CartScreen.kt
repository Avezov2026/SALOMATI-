package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Современная корзина: карточки товаров со степпером количества,
 * закреплённая панель итога и аккуратное пустое состояние.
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
    val totalCount = cart.values.sum()
    val somoniStr = stringResource(R.string.catalog_somoni)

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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.cart_title),
                        color = SalomatiTextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    )
                    if (cartMedicines.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.cart_items_count, totalCount),
                            color = SalomatiTextSecond,
                            fontSize = 12.sp
                        )
                    }
                }

                if (cartMedicines.isNotEmpty()) {
                    TextButton(onClick = onClearCart) {
                        Icon(
                            Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = SalomatiError,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.cart_clear),
                            color = SalomatiError,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (cartMedicines.isNotEmpty()) {
                CartBottomBar(
                    totalSum = totalSum,
                    somoni = somoniStr,
                    onCheckout = {
                        if (!isLoggedIn) {
                            showAuthDialog = true
                        } else {
                            onCheckout()
                        }
                    }
                )
            }
        }
    ) { padding ->
        if (cartMedicines.isEmpty()) {
            EmptyCart(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(cartMedicines) { medicine ->
                    val count = cart[medicine.id] ?: 1

                    CartItemCard(
                        medicine = medicine,
                        count = count,
                        somoni = somoniStr,
                        onAdd = { onAddToCart(medicine) },
                        onRemove = { onRemoveFromCart(medicine.id) },
                        onDelete = { onDeleteFromCart(medicine.id) }
                    )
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

// ─── Карточка товара ──────────────────────────────────────────

@Composable
private fun CartItemCard(
    medicine: Medicine,
    count: Int,
    somoni: String,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp)) {

            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SalomatiCardAlt),
                contentAlignment = Alignment.Center
            ) {
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .size(60.dp)
                        .padding(4.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = medicine.nameRu,
                        color = SalomatiTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = null,
                            tint = SalomatiTextSecond,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Text(
                    text = "${"%.2f".format(medicine.price)} $somoni",
                    color = SalomatiTextSecond,
                    fontSize = 11.sp
                )

                Spacer(Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    QuantityStepper(
                        count = count,
                        onAdd = onAdd,
                        onRemove = onRemove
                    )

                    Spacer(Modifier.weight(1f))

                    Text(
                        text = "${"%.2f".format(medicine.price * count)} $somoni",
                        color = SalomatiGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuantityStepper(
    count: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(SalomatiCardAlt)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable { onRemove() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Remove,
                contentDescription = null,
                tint = SalomatiTextPrimary,
                modifier = Modifier.size(15.dp)
            )
        }

        Text(
            text = count.toString(),
            color = SalomatiTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(28.dp)
        )

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(SalomatiGreen)
                .clickable { onAdd() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

// ─── Нижняя панель ────────────────────────────────────────────

@Composable
private fun CartBottomBar(
    totalSum: Double,
    somoni: String,
    onCheckout: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = SalomatiSurface,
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
                    text = stringResource(R.string.cart_total),
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${"%.2f".format(totalSum)} $somoni",
                    color = SalomatiGreen,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onCheckout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SalomatiGreen)
            ) {
                Icon(
                    Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(8.dp))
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

// ─── Пустая корзина ───────────────────────────────────────────

@Composable
private fun EmptyCart(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .background(SalomatiCardAlt, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.ShoppingCart,
                contentDescription = null,
                tint = SalomatiGreen,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.cart_empty),
            color = SalomatiTextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Добавьте лекарства из каталога для заказа",
            color = SalomatiTextSecond,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}
