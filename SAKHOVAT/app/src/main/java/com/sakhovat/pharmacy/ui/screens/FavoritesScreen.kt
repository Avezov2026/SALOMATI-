package com.sakhovat.pharmacy.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * Экран избранных товаров пользователя.
 */
@Composable
fun FavoritesScreen(
    favorites: Set<Int>,
    medicines: List<Medicine>,
    onAddToCart: (Medicine) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onMedicineClick: (Medicine) -> Unit,
    onBackClick: () -> Unit
) {
    val favoriteMedicines = medicines.filter { it.id in favorites }
    val somoniStr = stringResource(R.string.catalog_somoni)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        // Шапка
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
                text = stringResource(R.string.more_favorites),
                color = SalomatiTextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
        }

        if (favoriteMedicines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("❤️", fontSize = 44.sp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "В избранном пока ничего нет",
                        color = SalomatiTextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Добавляйте понравившиеся лекарства, нажимая на сердечко",
                        color = SalomatiTextSecond,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favoriteMedicines) { medicine ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onMedicineClick(medicine) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SalomatiCard)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .background(SalomatiCardAlt, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                MedicineImage(
                                    imageName = medicine.imageName,
                                    modifier = Modifier
                                        .size(55.dp)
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
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            IconButton(
                                onClick = { onAddToCart(medicine) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(SalomatiGreen, CircleShape)
                            ) {
                                Icon(
                                    Icons.Default.AddShoppingCart,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(Modifier.width(4.dp))

                            IconButton(
                                onClick = { onToggleFavorite(medicine.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = Color.Red,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
