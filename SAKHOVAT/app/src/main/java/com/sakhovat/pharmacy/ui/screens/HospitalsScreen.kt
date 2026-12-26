package com.sakhovat.pharmacy.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Hospital
import com.sakhovat.pharmacy.ui.theme.*

/**
 * Каталог больниц, поликлиник и медицинских центров.
 */
@Composable
fun HospitalsScreen(
    hospitals: List<Hospital>,
    onBackClick: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf("Все") }
    val context = LocalContext.current

    val cities = listOf("Все", "Душанбе", "Худжанд", "Куляб", "Бохтар")
    val accent = Color(0xFF8B5CF6)

    val filteredHospitals = hospitals.filter { h ->
        val matchesQuery = searchQuery.isBlank() ||
                h.name.contains(searchQuery, ignoreCase = true) ||
                h.typeRu.contains(searchQuery, ignoreCase = true) ||
                h.address.contains(searchQuery, ignoreCase = true)
        val matchesCity = selectedCity == "Все" || h.city.equals(selectedCity, ignoreCase = true)
        matchesQuery && matchesCity
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SalomatiBg)
    ) {
        CabinetTopBar(
            title = stringResource(R.string.category_hospitals),
            subtitle = "Найдено: ${filteredHospitals.size}",
            onBackClick = onBackClick
        )

        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            placeholder = {
                Text(
                    stringResource(R.string.hospital_search_hint),
                    color = SalomatiTextSecond,
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = SalomatiGreen)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = SalomatiTextSecond)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            textStyle = LocalTextStyle.current.copy(color = SalomatiTextPrimary, fontSize = 14.sp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SalomatiCard,
                unfocusedContainerColor = SalomatiCard,
                disabledContainerColor = SalomatiCard,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = SalomatiGreen
            )
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cities) { city ->
                val isSelected = selectedCity == city
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) SalomatiGreen else SalomatiCard,
                    onClick = { selectedCity = city }
                ) {
                    Text(
                        text = city,
                        color = if (isSelected) Color.White else SalomatiTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (filteredHospitals.isEmpty()) {
            CabinetEmptyState(
                icon = Icons.Rounded.SearchOff,
                title = "Медицинские учреждения не найдены",
                subtitle = "Попробуйте изменить запрос или выбрать другой город"
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredHospitals) { hospital ->
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = SalomatiCard),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = if (LocalSalomatiPalette.current.isDark) 0.dp else 1.dp
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .background(accent.copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalHospital,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }

                                Spacer(Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hospital.name,
                                        color = SalomatiTextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = hospital.typeRu,
                                        color = SalomatiGreen,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                IconCircleButton(
                                    icon = Icons.Rounded.Map,
                                    tint = accent,
                                    contentDescription = stringResource(R.string.btn_on_map),
                                    onClick = {
                                        openMapQuery(context, "${hospital.city}, ${hospital.address}")
                                    }
                                )

                                Spacer(Modifier.width(8.dp))

                                IconCircleButton(
                                    icon = Icons.Rounded.Phone,
                                    tint = SalomatiGreen,
                                    contentDescription = null,
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_DIAL).apply {
                                            data = Uri.parse("tel:${hospital.phone}")
                                        }
                                        context.startActivity(intent)
                                    }
                                )
                            }

                            HorizontalDivider(
                                color = SalomatiDivider,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = SalomatiTextSecond,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${hospital.city}, ${hospital.address}",
                                    color = SalomatiTextSecond,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }

                            Spacer(Modifier.height(8.dp))

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SalomatiGreen.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = SalomatiGreen,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = hospital.workingHours,
                                        color = SalomatiGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
