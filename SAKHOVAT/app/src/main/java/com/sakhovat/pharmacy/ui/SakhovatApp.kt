
package com.sakhovat.pharmacy.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakhovat.pharmacy.R
import com.sakhovat.pharmacy.data.Medicine
import com.sakhovat.pharmacy.data.User
import java.io.File
import java.io.FileOutputStream

private val Green = Color(0xFF087F5B)
private val PaleGreen = Color(0xFFE8F5EF)

@Composable
fun SakhovatApp(viewModel: SakhovatViewModel) {

    var selectedTab by remember { mutableIntStateOf(0) }

    val language by viewModel.language.collectAsState()
    val medicines by viewModel.medicines.collectAsState()
    val query by viewModel.query.collectAsState()
    val cart by viewModel.cart.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val authLoading by viewModel.authLoading.collectAsState()

    val context = LocalContext.current

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null) {
            selectedTab = 4
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->

        if (uri != null) {
            try {
                val photoFile = File(context.filesDir, "profile_photo.jpg")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(photoFile).use { output ->
                        input.copyTo(output)
                    }
                }

                if (photoFile.exists()) {
                    viewModel.updateUserPhoto(photoFile.absolutePath)
                }

                        } catch (e: Exception) {
                android.util.Log.e(
                    "SALOMATI_PROFILE",
                    "Failed to save profile photo",
                    e
                )
            }
        }
    }

    if (authLoading) {
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Green)
        }
        return
    }

    if (currentUser == null) {
        AuthScreen(viewModel)
        return
    }

    val user = currentUser ?: return

    val labels = if (language == "ru")
        listOf("Главная", "Каталог", "Корзина", "Избранное", "Профиль")
    else
        listOf("Асосӣ", "Доруворӣ", "Сабад", "Дӯстдошта", "Профил")

    Scaffold(
        containerColor = Color(0xFFF8FAF9),
        bottomBar = {
            NavigationBar(containerColor = Color.White) {

                val icons = listOf(
                    Icons.Default.Home,
                    Icons.Default.GridView,
                    Icons.Default.ShoppingCart,
                    Icons.Default.Favorite,
                    Icons.Default.Person
                )

                labels.forEachIndexed { index, label ->

                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            if (index == 2) {
                                BadgedBox(
                                    badge = {
                                        val count = cart.values.sum()
                                        if (count > 0) {
                                            Badge(
                                                containerColor = Green,
                                                contentColor = Color.White
                                            ) {
                                                Text(count.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(icons[index], contentDescription = label)
                                }
                            } else {
                                Icon(icons[index], contentDescription = label)
                            }
                        },
                        label = {
                            Text(label, fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Green,
                            selectedTextColor = Green,
                            indicatorColor = PaleGreen
                        )
                    )
                }
            }
        }
    ) { padding ->

        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {

            when (selectedTab) {

                0 -> HomeScreen(
                    language,
                    query,
                    { viewModel.query.value = it },
                    medicines,
                    favorites,
                    viewModel
                )

                1 -> CatalogScreen(
                    language,
                    query,
                    { viewModel.query.value = it },
                    medicines,
                    favorites,
                    viewModel
                )

                2 -> CartScreen(
                    language,
                    cart,
                    medicines
                )

                3 -> FavoritesScreen(
                    language,
                    medicines.filter { it.id in favorites },
                    viewModel
                )

                else -> ProfileScreen(
                    language = language,
                    user = user,
                    cartCount = cart.size,
                    favoriteCount = favorites.size,
                    onLanguage = {
                        viewModel.changeLanguage()
                    },
                    onChoosePhoto = {
                        photoPicker.launch("image/*")
                    },
                    onDeletePhoto = {
                        user.photoUri?.let {
                            File(it).delete()
                        }
                        viewModel.updateUserPhoto(null)
                    },
                    onLogout = {
                        viewModel.logout()
                    }
                )
            }
        }
    }
}


// РЕГИСТРАЦИЯ И ВХОД

@Composable
private fun AuthScreen(viewModel: SakhovatViewModel) {

    var isLogin by remember { mutableStateOf(false) }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+992") }
    var birthDate by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val error by viewModel.authError.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAF9))
            .padding(22.dp)
            .verticalScroll(rememberScrollState()),

        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Spacer(Modifier.height(25.dp))

        Image(
            painter = painterResource(R.drawable.sakhovat_logo),
            contentDescription = "SAKHOVAT",
            modifier = Modifier.size(90.dp)
        )

        Text(
            "SAKHOVAT",
            color = Green,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Text(
            if (isLogin) "Вход в аккаунт" else "Создание аккаунта",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(20.dp))

        if (!isLogin) {

            OutlinedTextField(
                value = firstName,
                onValueChange = { firstName = it },
                label = { Text("Имя") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = lastName,
                onValueChange = { lastName = it },
                label = { Text("Фамилия") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(10.dp))
        }

        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Номер телефона") },
            placeholder = { Text("+992XXXXXXXXX") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        if (!isLogin) {

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = birthDate,
                onValueChange = { birthDate = it },
                label = { Text("Дата рождения (необязательно)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Пароль") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        if (!isLogin) {

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it },
                label = { Text("Повторите пароль") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        if (error.isNotBlank()) {

            Spacer(Modifier.height(10.dp))

            Text(
                error,
                color = Color.Red,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                if (isLogin) {
                    viewModel.login(phone, password)
                } else {
                    viewModel.register(
                        firstName,
                        lastName,
                        phone,
                        birthDate,
                        password,
                        confirmPassword
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green
            ),
            shape = RoundedCornerShape(14.dp)
        ) {

            Text(
                if (isLogin) "Войти" else "Зарегистрироваться",
                fontSize = 16.sp
            )
        }

        TextButton(
            onClick = {
                isLogin = !isLogin
                viewModel.authError.value = ""
            }
        ) {

            Text(
                if (isLogin)
                    "Нет аккаунта? Зарегистрироваться"
                else
                    "Уже есть аккаунт? Войти",
                color = Green
            )
        }
    }
}


// ШАПКА ПРИЛОЖЕНИЯ

@Composable
private fun Header(language: String, onLanguage: () -> Unit) {

    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 16.dp),

        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Image(
                painter = painterResource(R.drawable.sakhovat_logo),
                contentDescription = "SAKHOVAT Logo",
                modifier = Modifier.size(48.dp)
            )

            Spacer(Modifier.width(10.dp))

            Column {

                Text(
                    "SAKHOVAT",
                    color = Green,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    if (language == "ru")
                        "АПТЕКА ЗДОРОВЬЯ"
                    else
                        "ДОРУХОНАИ САЛОМАТӢ",
                    color = Color.Gray,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
            }
        }

        Text(
            if (language == "ru") "RU | TJ" else "TJ | RU",
            color = Green,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .clickable { onLanguage() }
                .padding(8.dp)
        )
    }
}


// ГЛАВНАЯ СТРАНИЦА

@Composable
private fun HomeScreen(
    language: String,
    query: String,
    onQuery: (String) -> Unit,
    medicines: List<Medicine>,
    favorites: Set<Int>,
    vm: SakhovatViewModel
) {

    Header(language) {
        vm.changeLanguage()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        item {

            Text(
                if (language == "ru")
                    "Здоровье начинается здесь"
                else
                    "Саломатӣ аз ин ҷо оғоз мешавад",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF18352B)
            )

            Text(
                if (language == "ru")
                    "Найдите необходимые товары для здоровья"
                else
                    "Маҳсулоти зарурии саломатиро пайдо кунед",
                color = Color.Gray,
                fontSize = 13.sp
            )
        }

        item {
            SearchField(query, onQuery, language)
        }

        item {

            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Green, RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {

                Text(
                    if (language == "ru")
                        "Забота о здоровье каждый день"
                    else
                        "Ғамхорӣ ба саломатӣ ҳар рӯз",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    if (language == "ru")
                        "SAKHOVAT — ваша аптека рядом"
                    else
                        "SAKHOVAT — дорухонаи шумо",
                    color = Color.White.copy(alpha = .9f)
                )
            }
        }

        item {
            SectionTitle(
                if (language == "ru")
                    "Популярные товары"
                else
                    "Маҳсулоти маъмул"
            )
        }

        items(medicines.filter { it.isPopular }) { medicine ->

            MedicineCard(
                medicine,
                language,
                medicine.id in favorites,
                { vm.addToCart(medicine) },
                { vm.toggleFavorite(medicine.id) }
            )
        }
    }
}


// КАТАЛОГ

@Composable
private fun CatalogScreen(
    language: String,
    query: String,
    onQuery: (String) -> Unit,
    medicines: List<Medicine>,
    favorites: Set<Int>,
    vm: SakhovatViewModel
) {

    Header(language) {
        vm.changeLanguage()
    }

    Column(Modifier.padding(16.dp)) {

        SectionTitle(
            if (language == "ru")
                "Каталог лекарств"
            else
                "Феҳристи доруворӣ"
        )

        Spacer(Modifier.height(12.dp))

        SearchField(query, onQuery, language)

        Spacer(Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            items(medicines) { medicine ->

                MedicineCard(
                    medicine,
                    language,
                    medicine.id in favorites,
                    { vm.addToCart(medicine) },
                    { vm.toggleFavorite(medicine.id) }
                )
            }
        }
    }
}


// ПОИСК

@Composable
private fun SearchField(
    query: String,
    onQuery: (String) -> Unit,
    language: String
) {

    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth(),
        placeholder = {
            Text(
                if (language == "ru")
                    "Поиск лекарств..."
                else
                    "Ҷустуҷӯи дору..."
            )
        },
        leadingIcon = {
            Icon(Icons.Default.Search, null)
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp)
    )
}


// ЗАГОЛОВОК РАЗДЕЛА

@Composable
private fun SectionTitle(title: String) {

    Text(
        title,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF18352B)
    )
}


// КАРТОЧКА ЛЕКАРСТВА

@Composable
private fun MedicineCard(
    medicine: Medicine,
    language: String,
    favorite: Boolean,
    onAdd: () -> Unit,
    onFavorite: () -> Unit
) {

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(18.dp)
    ) {

        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(90.dp)
                    .background(
                        PaleGreen,
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {

                MedicineImage(
                    imageName = medicine.imageName,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(5.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {

                Text(
                    if (language == "ru")
                        medicine.nameRu
                    else
                        medicine.nameTj,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Text(
                    if (language == "ru")
                        medicine.descriptionRu
                    else
                        medicine.descriptionTj,
                    color = Color.Gray,
                    fontSize = 11.sp,
                    maxLines = 2
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    "${"%.2f".format(medicine.price)} сомони",
                    color = Green,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                IconButton(onClick = onFavorite) {

                    Icon(
                        Icons.Default.Favorite,
                        null,
                        tint = if (favorite)
                            Color.Red
                        else
                            Color.LightGray
                    )
                }

                IconButton(onClick = onAdd) {

                    Icon(
                        Icons.Default.AddShoppingCart,
                        null,
                        tint = Green
                    )
                }
            }
        }
    }
}


// КОРЗИНА

@Composable
private fun CartScreen(
    language: String,
    cart: Map<Int, Int>,
    medicines: List<Medicine>
) {

    Header(language) {}

    val entries = medicines.filter { it.id in cart }

    val total = entries.sumOf {
        it.price * (cart[it.id] ?: 0)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        SectionTitle(
            if (language == "ru") "Корзина" else "Сабад"
        )

        Spacer(Modifier.height(12.dp))

        if (entries.isEmpty()) {

            Text(
                if (language == "ru")
                    "Ваша корзина пока пуста"
                else
                    "Сабади шумо ҳоло холӣ аст",
                color = Color.Gray
            )

        } else {

            entries.forEach {

                Text(
                    "${if (language == "ru") it.nameRu else it.nameTj} × ${cart[it.id]} — ${"%.2f".format(it.price * (cart[it.id] ?: 0))} сомони",
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "${if (language == "ru") "Итого" else "Ҳамагӣ"}: ${"%.2f".format(total)} сомони",
                fontWeight = FontWeight.Bold,
                color = Green,
                fontSize = 20.sp
            )

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = {},
                colors = ButtonDefaults.buttonColors(
                    containerColor = Green
                )
            ) {

                Text(
                    if (language == "ru")
                        "Оформить заказ"
                    else
                        "Фармоиш додан"
                )
            }

            Text(
                if (language == "ru")
                    "Демо-версия: оформление заказа подключим следующим этапом."
                else
                    "Нусхаи намоишӣ: фармоишро дар марҳилаи навбатӣ фаъол мекунем.",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
    }
}


// ИЗБРАННОЕ

@Composable
private fun FavoritesScreen(
    language: String,
    items: List<Medicine>,
    vm: SakhovatViewModel
) {

    Header(language) {
        vm.changeLanguage()
    }

    Column(Modifier.padding(16.dp)) {

        SectionTitle(
            if (language == "ru")
                "Избранное"
            else
                "Дӯстдошта"
        )

        Spacer(Modifier.height(12.dp))

        if (items.isEmpty()) {

            Text(
                if (language == "ru")
                    "Пока ничего нет"
                else
                    "Ҳоло чизе нест"
            )
        }

        items.forEach {

            MedicineCard(
                it,
                language,
                true,
                { vm.addToCart(it) },
                { vm.toggleFavorite(it.id) }
            )
        }
    }
}


// ЛИЧНЫЙ КАБИНЕТ

@Composable
private fun ProfileScreen(
    language: String,
    user: User,
    cartCount: Int,
    favoriteCount: Int,
    onLanguage: () -> Unit,
    onChoosePhoto: () -> Unit,
    onDeletePhoto: () -> Unit,
    onLogout: () -> Unit
) {

    val photo = remember(user.photoUri) {
        user.photoUri?.let {
            BitmapFactory.decodeFile(it)?.asImageBitmap()
        }
    }

    Header(language, onLanguage)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),

        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Box(
            Modifier
                .size(116.dp)
                .background(PaleGreen, CircleShape),
            contentAlignment = Alignment.Center
        ) {

            if (photo != null) {

                Image(
                    bitmap = photo,
                    contentDescription = "Фото профиля",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )

            } else {

                Icon(
                    Icons.Default.Person,
                    null,
                    tint = Green,
                    modifier = Modifier.size(65.dp)
                )
            }
        }

        TextButton(onClick = onChoosePhoto) {

            Text(
                "Изменить фотографию",
                color = Green
            )
        }

        if (user.photoUri != null) {

            TextButton(onClick = onDeletePhoto) {

                Text(
                    "Удалить фотографию",
                    color = Color.Red
                )
            }
        }

        SectionTitle(
            if (language == "ru")
                "Личный кабинет"
            else
                "Ҳуҷраи шахсӣ"
        )

        Column(
            Modifier
                .fillMaxWidth()
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(16.dp),

            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Text(
                "${user.firstName} ${user.lastName}",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Green
            )

            HorizontalDivider()

            Text("Телефон: ${user.phone}")

            if (user.birthDate.isNotBlank()) {

                Text("Дата рождения: ${user.birthDate}")
            }
        }

        ProfileRow(
            "Мои заказы",
            Icons.Default.ReceiptLong
        )

        ProfileRow(
            "Избранное: $favoriteCount",
            Icons.Default.Favorite
        )

        ProfileRow(
            "Товаров в корзине: $cartCount",
            Icons.Default.ShoppingBag
        )

        ProfileRow(
            "Настройки",
            Icons.Default.Settings
        )

        OutlinedButton(
            onClick = onLanguage,
            modifier = Modifier.fillMaxWidth()
        ) {

            Text(
                if (language == "ru")
                    "Переключить на таджикский"
                else
                    "Гузариш ба забони русӣ"
            )
        }

        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFB3261E)
            )
        ) {

            Icon(Icons.Default.Logout, null)

            Spacer(Modifier.width(8.dp))

            Text("Выйти из аккаунта")
        }
    }
}


// ЭЛЕМЕНТЫ ПРОФИЛЯ

@Composable
private fun ProfileRow(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {

    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(14.dp))
            .padding(16.dp),

        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            icon,
            null,
            tint = Green
        )

        Spacer(Modifier.width(12.dp))

        Text(text)
    }
}
