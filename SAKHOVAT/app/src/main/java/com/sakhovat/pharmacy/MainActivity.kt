package com.sakhovat.pharmacy

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sakhovat.pharmacy.data.AppDatabase
import com.sakhovat.pharmacy.data.MedicineRepository
import com.sakhovat.pharmacy.notifications.SalomatiFirebaseMessagingService
import com.sakhovat.pharmacy.ui.SalomatiApp
import com.sakhovat.pharmacy.ui.SalomatiViewModel
import com.sakhovat.pharmacy.ui.screens.LanguageSelectScreen
import com.sakhovat.pharmacy.ui.theme.SalomatiTheme
import com.sakhovat.pharmacy.ui.theme.ThemePreferences
import com.sakhovat.pharmacy.ui.theme.UiSizePreferences
import java.util.Locale
import com.google.firebase.messaging.FirebaseMessaging
import android.util.Log

class MainActivity : ComponentActivity() {

    // Экран, который нужно открыть после нажатия на push-уведомление
    private val pendingScreen = mutableStateOf<String?>(null)

    // ── Применяем сохранённый язык до создания Activity ──────────
    override fun attachBaseContext(newBase: Context) {
        val lang = newBase
            .getSharedPreferences("salomati_prefs", Context.MODE_PRIVATE)
            .getString("language", null)

        if (lang != null) {
            val locale = Locale.forLanguageTag(lang)
            Locale.setDefault(locale)
            val config = Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            super.attachBaseContext(newBase.createConfigurationContext(config))
        } else {
            super.attachBaseContext(newBase)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingScreen.value = intent?.getStringExtra("screen")
        SalomatiFirebaseMessagingService.ensureChannels(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                1001
                )
            }
        }
        FirebaseMessaging.getInstance().token
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("SALOMATI_FCM", "FCM token received successfully")
                } else {
                    Log.e("SALOMATI_FCM", "FCM token error", task.exception)
                }
        }
        val database   = AppDatabase.getDatabase(applicationContext)
        val repository = MedicineRepository(database.medicineDao())

        setContent {
            var themeMode by remember { mutableStateOf(ThemePreferences.load(this@MainActivity)) }
            var uiSize by remember { mutableStateOf(UiSizePreferences.load(this@MainActivity)) }

            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity, uiSize) {
                Density(
                    density = baseDensity.density * uiSize.scale,
                    fontScale = baseDensity.fontScale
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                SalomatiTheme(themeMode = themeMode) {

                    val appViewModel: SalomatiViewModel = viewModel(
                        factory = SalomatiViewModel.factory(
                            repository,
                            database.userDao(),
                            database.doctorDao(),
                            database.pharmacyDao(),
                            database.hospitalDao(),
                            database.orderDao(),
                            database.consultationDao(),
                            database.chatMessageDao(),
                            applicationContext
                        )
                    )

                    val savedLanguage = appViewModel.getSavedLanguage()

                    if (savedLanguage == null) {
                        // ── Первый запуск: выбор языка ───────────────
                        LanguageSelectScreen(
                            onLanguageSelected = { lang ->
                                appViewModel.saveLanguage(lang)
                                // Перезапускаем Activity чтобы применить локаль
                                recreate()
                            }
                        )
                    } else {
                        // ── Язык выбран: главное приложение ──────────
                        SalomatiApp(
                            viewModel = appViewModel,
                            themeMode = themeMode,
                            onThemeModeChange = { newMode ->
                                themeMode = newMode
                                ThemePreferences.save(this@MainActivity, newMode)
                            },
                            uiSize = uiSize,
                            onUiSizeChange = { newSize ->
                                uiSize = newSize
                                UiSizePreferences.save(this@MainActivity, newSize)
                            },
                            initialScreen = pendingScreen.value,
                            onInitialScreenConsumed = {
                                pendingScreen.value = null
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingScreen.value = intent.getStringExtra("screen")
    }
}
