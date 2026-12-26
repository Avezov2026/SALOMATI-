package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.ui.MedicineImage
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Экран избранных товаров в виде современной сетки.
 */
@Composable
fun FavoritesScreen(
    favorites: Set<Int>,
    medicines: List<Medicine>,
    cart: Map<Int, Int> = emptyMap(),
    onAddToCart: (Medicine) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onMedicineClick: (Medicine) -> Unit,
    onBackClick: () -> Unit,
    onCartClick: () -> Unit = {}
) {
    val favoriteMedicines = medicines.filter { it.id in favorites }
    val somoniStr = stringResource(R.string.catalog_somoni)
    val flyState = rememberCartFlyState()

    Box(modifier = Modifier.fillMaxSize().cartFlyRoot(flyState)) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        CabinetTopBar(
            title = stringResource(R.string.more_favorites),
            subtitle = if (favoriteMedicines.isEmpty()) "" else "Сохранено: ${favoriteMedicines.size}",
            onBackClick = onBackClick,
            trailing = {
                CartIconWithBadge(
                    cartCount = cart.values.sum(),
                    onClick = onCartClick,
                    onPositioned = flyState::updateTarget
                )
            }
        )

        if (favoriteMedicines.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(SalomatiCardAlt, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(44.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "В избранном пока ничего нет",
                    color = SalomatiTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Добавляйте понравившиеся лекарства, нажимая на сердечко",
                    color = SalomatiTextSecond,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favoriteMedicines) { medicine ->
                    FavoriteCard(
                        medicine = medicine,
                        somoni = somoniStr,
                        onAddToCart = { position ->
                            onAddToCart(medicine)
                            flyState.launch(position)
                        },
                        onToggleFavorite = { onToggleFavorite(medicine.id) },
                        onClick = { onMedicineClick(medicine) }
                    )
                }
            }
        }
    }

        CartFlyHost(flyState)
    }
}

@Composable
private fun FavoriteCard(
    medicine: Medicine,
    somoni: String,
    onAddToCart: (Offset) -> Unit,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    var addPosition by remember { mutableStateOf(Offset.Zero) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SalomatiCardAlt),
                contentAlignment = Alignment.Center
            ) {
                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .size(88.dp)
                        .padding(4.dp)
                )

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(SalomatiSurface.copy(alpha = 0.92f))
                        .clickable { onToggleFavorite() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFF43F5E),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(9.dp))

            Text(
                text = medicine.nameRu,
                color = SalomatiTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp,
                modifier = Modifier.heightIn(min = 34.dp)
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = medicine.category,
                color = SalomatiTextSecond,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${"%.2f".format(medicine.price)} $somoni",
                    color = SalomatiGreen,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(SalomatiGreen)
                        .onGloballyPositioned { coordinates ->
                            addPosition = coordinates.boundsInRoot().center
                        }
                        .clickable { onAddToCart(addPosition) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.AddShoppingCart,
                        contentDescription = stringResource(R.string.catalog_add_to_cart),
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
