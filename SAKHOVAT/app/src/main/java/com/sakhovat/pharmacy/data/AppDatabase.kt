package com.sakhovat.pharmacy.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Medicine::class,
        User::class,
        Doctor::class,
        Pharmacy::class,
        Hospital::class,
        Order::class,
        Consultation::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun medicineDao(): MedicineDao
    abstract fun userDao(): UserDao
    abstract fun doctorDao(): DoctorDao
    abstract fun pharmacyDao(): PharmacyDao
    abstract fun hospitalDao(): HospitalDao
    abstract fun orderDao(): OrderDao
    abstract fun consultationDao(): ConsultationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        firstName TEXT NOT NULL,
                        lastName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        birthDate TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        photoUri TEXT
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_users_phone ON users(phone)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS doctors (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        fullName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        email TEXT NOT NULL,
                        specialtyRu TEXT NOT NULL,
                        specialtyTj TEXT NOT NULL,
                        specialtyEn TEXT NOT NULL,
                        education TEXT NOT NULL,
                        experienceYears INTEGER NOT NULL,
                        workplace TEXT NOT NULL,
                        photoName TEXT NOT NULL,
                        status TEXT NOT NULL,
                        city TEXT NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS pharmacies (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        ownerName TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        email TEXT NOT NULL,
                        city TEXT NOT NULL,
                        address TEXT NOT NULL,
                        workingHours TEXT NOT NULL,
                        photoName TEXT NOT NULL,
                        status TEXT NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS hospitals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        typeRu TEXT NOT NULL,
                        typeTj TEXT NOT NULL,
                        typeEn TEXT NOT NULL,
                        address TEXT NOT NULL,
                        phone TEXT NOT NULL,
                        city TEXT NOT NULL,
                        workingHours TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN role TEXT NOT NULL DEFAULT 'client'")
                db.execSQL("ALTER TABLE users ADD COLUMN email TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN status TEXT NOT NULL DEFAULT 'approved'")
                db.execSQL("ALTER TABLE doctors ADD COLUMN documents TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE doctors ADD COLUMN userId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE pharmacies ADD COLUMN licenseNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE pharmacies ADD COLUMN userId INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS orders (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId INTEGER NOT NULL,
                        itemsSummary TEXT NOT NULL,
                        totalAmount REAL NOT NULL,
                        deliveryAddress TEXT NOT NULL,
                        deliveryType TEXT NOT NULL,
                        status TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        pharmacyName TEXT NOT NULL
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS consultations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        userId INTEGER NOT NULL,
                        doctorId INTEGER NOT NULL,
                        doctorName TEXT NOT NULL,
                        specialty TEXT NOT NULL,
                        date TEXT NOT NULL,
                        time TEXT NOT NULL,
                        status TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sakhovat_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()

                INSTANCE = instance

                CoroutineScope(Dispatchers.IO).launch {
                    val medDao = instance.medicineDao()
                    for (medicine in sampleMedicines) {
                        val existing = medDao.getByName(medicine.nameRu)
                        if (existing == null) {
                            medDao.insertAll(listOf(medicine))
                        } else {
                            medDao.updateImageName(medicine.nameRu, medicine.imageName)
                        }
                    }

                    val docDao = instance.doctorDao()
                    if (docDao.count() == 0) {
                        docDao.insertAll(sampleDoctors)
                    }

                    val pharmDao = instance.pharmacyDao()
                    if (pharmDao.count() == 0) {
                        pharmDao.insertAll(samplePharmacies)
                    }

                    val hospDao = instance.hospitalDao()
                    if (hospDao.count() == 0) {
                        hospDao.insertAll(sampleHospitals)
                    }
                }

                instance
            }
        }

        val sampleMedicines = listOf(
            Medicine(
                nameRu = "Парацетамол 500 мг",
                nameTj = "Парасетамол 500 мг",
                descriptionRu = "Обезболивающее и жаропонижающее средство при простуде и головной боли.",
                descriptionTj = "Дору барои паст кардани таб ва сабук кардани дард.",
                category = "Лекарства",
                price = 8.50,
                imageName = "paracetamol",
                isPopular = true
            ),
            Medicine(
                nameRu = "Ибупрофен 400 мг",
                nameTj = "Ибупрофен 400 мг",
                descriptionRu = "Противовоспалительное, жаропонижающее и обезболивающее средство.",
                descriptionTj = "Доруи зиддиилтиҳобӣ ва сабуккунандаи дард.",
                category = "Лекарства",
                price = 12.00,
                imageName = "ibuprofen",
                isPopular = true
            ),
            Medicine(
                nameRu = "Витамин C 1000 мг",
                nameTj = "Витамини C 1000 мг",
                descriptionRu = "Аскорбиновая кислота для поддержки иммунной системы и энергии.",
                descriptionTj = "Иловаи витаминӣ барои мустаҳкам кардани масуният.",
                category = "Витамины",
                price = 22.00,
                imageName = "vitamin_c",
                isPopular = true
            ),
            Medicine(
                nameRu = "Витамин D3 2000 МЕ",
                nameTj = "Витамини D3 2000 МЕ",
                descriptionRu = "Поддержка костей, зубов и иммунитета для взрослых и детей.",
                descriptionTj = "Барои устухонҳо ва иммунитет.",
                category = "Витамины",
                price = 25.00,
                imageName = "vitamin_d",
                isPopular = true
            ),
            Medicine(
                nameRu = "Антисептик спрей",
                nameTj = "Спрейи антисептикӣ",
                descriptionRu = "Антисептическое средство для гигиенической обработки рук и поверхностей.",
                descriptionTj = "Маҳлул барои коркарди антисептикии дастон.",
                category = "Медтехника",
                price = 15.00,
                imageName = "antiseptic",
                isPopular = false
            ),
            Medicine(
                nameRu = "Термометр электронный",
                nameTj = "Ҳароратсанҷи электронӣ",
                descriptionRu = "Точный цифровой медицинский термометр для всей семьи.",
                descriptionTj = "Ҳароратсанҷи дақиқи электронӣ.",
                category = "Медтехника",
                price = 45.00,
                imageName = "thermometer",
                isPopular = true
            ),
            Medicine(
                nameRu = "Крем увлажняющий Cerave",
                nameTj = "Креми намноккунандаи Cerave",
                descriptionRu = "Увлажняющий крем для лица и тела с керамидами и гиалуроновой кислотой.",
                descriptionTj = "Крем барои пӯсти рӯй ва бадан.",
                category = "Косметика",
                price = 110.00,
                imageName = "antiseptic",
                isPopular = false
            ),
            Medicine(
                nameRu = "Фолиевая кислота 400 мкг",
                nameTj = "Кислотаи фолат 400 мкг",
                descriptionRu = "Необходимый комплекс витаминов B9 для женского здоровья и планирования беременности.",
                descriptionTj = "Барои саломатии занон ва давраи ҳомиладорӣ.",
                category = "Для женщин",
                price = 18.00,
                imageName = "vitamin_c",
                isPopular = true
            ),
            Medicine(
                nameRu = "Капли для глаз Систейн",
                nameTj = "Қатраҳои чашми Систейн",
                descriptionRu = "Увлажняющие офтальмологические капли при усталости и ношении линз.",
                descriptionTj = "Қатраҳо барои намнок кардани чашм.",
                category = "Оптика",
                price = 68.00,
                imageName = "antiseptic",
                isPopular = false
            ),
            Medicine(
                nameRu = "Детский сироп Нурофен",
                nameTj = "Шарбати кӯдаконаи Нурофен",
                descriptionRu = "Жаропонижающий и обезболивающий сироп с клубничным вкусом для детей с 3 месяцев.",
                descriptionTj = "Шарбат барои кӯдакон ҳангоми таб ва дард.",
                category = "Детские товары",
                price = 32.00,
                imageName = "ibuprofen",
                isPopular = true
            )
        )

        val sampleDoctors = listOf(
            Doctor(
                fullName = "Др. Рахимов Сомон Азизович",
                phone = "+992900010101",
                email = "rakhimov@salomati.tj",
                specialtyRu = "Кардиолог",
                specialtyTj = "Кардиолог",
                specialtyEn = "Cardiologist",
                education = "ТГМУ им. Абуали ибни Сино",
                experienceYears = 14,
                workplace = "Национальный медицинский центр «Шифобахш»",
                city = "Душанбе"
            ),
            Doctor(
                fullName = "Др. Каримова Нигина Фарходовна",
                phone = "+992900020202",
                email = "karimova@salomati.tj",
                specialtyRu = "Педиатр",
                specialtyTj = "Педиатр",
                specialtyEn = "Pediatrician",
                education = "ТГМУ им. Абуали ибни Сино",
                experienceYears = 10,
                workplace = "Городская детская клиническая больница №1",
                city = "Душанбе"
            ),
            Doctor(
                fullName = "Др. Умаров Джамшед Бахтиёрович",
                phone = "+992900030303",
                email = "umarov@salomati.tj",
                specialtyRu = "Терапевт",
                specialtyTj = "Терапевт",
                specialtyEn = "Therapist",
                education = "ТГМУ им. Абуали ибни Сино",
                experienceYears = 8,
                workplace = "Медицинский центр «Диамед»",
                city = "Душанбе"
            ),
            Doctor(
                fullName = "Др. Саидова Малика Рустамовна",
                phone = "+992900040404",
                email = "saidova@salomati.tj",
                specialtyRu = "Гинеколог",
                specialtyTj = "Гинеколог",
                specialtyEn = "Gynecologist",
                education = "ТГМУ им. Абуали ибни Сино",
                experienceYears = 16,
                workplace = "Родильный дом №2",
                city = "Душанбе"
            ),
            Doctor(
                fullName = "Др. Назаров Фаридун Алиевич",
                phone = "+992900050505",
                email = "nazarov@salomati.tj",
                specialtyRu = "Невролог",
                specialtyTj = "Невролог",
                specialtyEn = "Neurologist",
                education = "ТГМУ им. Абуали ибни Сино",
                experienceYears = 12,
                workplace = "Областная больница Согдийской области",
                city = "Худжанд"
            )
        )

        val samplePharmacies = listOf(
            Pharmacy(
                name = "Аптека SAKHOVAT №1",
                ownerName = "ООО «Саховат Фарм»",
                phone = "+992446001122",
                email = "sakhovat1@salomati.tj",
                city = "Душанбе",
                address = "проспект Рудаки, 45",
                workingHours = "Круглосуточно (24/7)"
            ),
            Pharmacy(
                name = "Аптека «Маркази Шифо»",
                ownerName = "ЧДММ «Шифо»",
                phone = "+992446003344",
                email = "shifo@salomati.tj",
                city = "Душанбе",
                address = "улица Айни, 12",
                workingHours = "08:00 - 23:00"
            ),
            Pharmacy(
                name = "Аптека «Ориён Фарм»",
                ownerName = "ООО «Ориён»",
                phone = "+992446005566",
                email = "oriyon@salomati.tj",
                city = "Худжанд",
                address = "проспект Исмоили Сомони, 88",
                workingHours = "08:00 - 22:00"
            ),
            Pharmacy(
                name = "Аптека «Сино»",
                ownerName = "ООО «Сино Медикал»",
                phone = "+992446007788",
                email = "sino@salomati.tj",
                city = "Куляб",
                address = "улица Борбад, 15",
                workingHours = "08:00 - 20:00"
            )
        )

        val sampleHospitals = listOf(
            Hospital(
                name = "Национальный медицинский центр «Шифобахш»",
                typeRu = "Многопрофильная клиническая больница",
                typeTj = "Маркази миллии тиббӣ",
                typeEn = "National Medical Center",
                address = "улица Исмоили Сомони, 59",
                phone = "+992372245566",
                city = "Душанбе",
                workingHours = "Круглосуточно"
            ),
            Hospital(
                name = "Городской медицинский комплекс «Истиклол»",
                typeRu = "Медицинский центр и диагностика",
                typeTj = "Маҷмааи тандурустии Истиқлол",
                typeEn = "Medical Complex Istiqlol",
                address = "проспект Борбад, 48",
                phone = "+992372334455",
                city = "Душанбе",
                workingHours = "Круглосуточно"
            ),
            Hospital(
                name = "Согдийская областная клиническая больница",
                typeRu = "Областная многопрофильная больница",
                typeTj = "Беморхонаи клиникии вилояти Суғд",
                typeEn = "Sughd Regional Clinical Hospital",
                address = "улица Гагарина, 102",
                phone = "+992342261122",
                city = "Худжанд",
                workingHours = "Круглосуточно"
            )
        )
    }
}
