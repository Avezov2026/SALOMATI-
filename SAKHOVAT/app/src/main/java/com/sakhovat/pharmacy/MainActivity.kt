package com.sakhovat.pharmacy

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sakhovat.pharmacy.data.AppDatabase
import com.sakhovat.pharmacy.data.MedicineRepository
import com.sakhovat.pharmacy.ui.SalomatiApp
import com.sakhovat.pharmacy.ui.SalomatiViewModel
import com.sakhovat.pharmacy.ui.screens.LanguageSelectScreen
import com.sakhovat.pharmacy.ui.theme.SalomatiTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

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

        val database   = AppDatabase.getDatabase(applicationContext)
        val repository = MedicineRepository(database.medicineDao())

        setContent {
            SalomatiTheme {

                val appViewModel: SalomatiViewModel = viewModel(
                    factory = SalomatiViewModel.factory(
                        repository,
                        database.userDao(),
                        database.doctorDao(),
                        database.pharmacyDao(),
                        database.hospitalDao(),
                        database.orderDao(),
                        database.consultationDao(),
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
                    SalomatiApp(viewModel = appViewModel)
                }
            }
        }
    }
}
