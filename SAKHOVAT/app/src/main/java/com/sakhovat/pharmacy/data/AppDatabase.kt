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
        Consultation::class,
        ChatMessage::class
    ],
    version = 8,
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
    abstract fun chatMessageDao(): ChatMessageDao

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

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE orders ADD COLUMN serverId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE consultations ADD COLUMN serverId INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE consultations ADD COLUMN patientName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE consultations ADD COLUMN patientPhone TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE medicines ADD COLUMN stock INTEGER NOT NULL DEFAULT 10")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medicines ADD COLUMN isPrescription INTEGER NOT NULL DEFAULT 0")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        consultationKey TEXT NOT NULL,
                        senderRole TEXT NOT NULL,
                        messageType TEXT NOT NULL,
                        text TEXT NOT NULL,
                        attachmentName TEXT NOT NULL,
                        attachmentType TEXT NOT NULL,
                        attachmentLocalPath TEXT NOT NULL,
                        recommendationJson TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        serverId INTEGER NOT NULL,
                        isRead INTEGER NOT NULL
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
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

        private fun med(
            nameRu: String,
            nameTj: String,
            descriptionRu: String,
            descriptionTj: String,
            category: String,
            price: Double,
            imageName: String = "",
            isPopular: Boolean = false,
            isPrescription: Boolean = false,
            stock: Int = 10
        ): Medicine = Medicine(
            nameRu = nameRu,
            nameTj = nameTj,
            descriptionRu = descriptionRu,
            descriptionTj = descriptionTj,
            category = category,
            price = price,
            imageName = imageName,
            isPopular = isPopular,
            stock = stock,
            isPrescription = isPrescription
        )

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
            ),
            Medicine(
                nameRu = "Амоксициллин 500 мг",
                nameTj = "Амоксициллин 500 мг",
                descriptionRu = "Антибактериальный препарат широкого спектра действия. Отпускается по рецепту врача.",
                descriptionTj = "Доруи зиддибактериявии васеъ. Танҳо бо ретсепти духтур.",
                category = "Лекарства",
                price = 28.00,
                imageName = "",
                isPopular = false,
                stock = 10,
                isPrescription = true
            ),
            Medicine(
                nameRu = "Азитромицин 500 мг",
                nameTj = "Азитромицин 500 мг",
                descriptionRu = "Антибиотик широкого спектра действия. Отпускается по рецепту врача.",
                descriptionTj = "Антибиотики васеъ. Танҳо бо ретсепти духтур.",
                category = "Лекарства",
                price = 42.00,
                imageName = "",
                isPopular = false,
                stock = 10,
                isPrescription = true
            ),
            med(
                nameRu = "Аспирин 500 мг",
                nameTj = "Аспирин 500 мг",
                descriptionRu = "Обезболивающее и жаропонижающее средство при боли и температуре.",
                descriptionTj = "Аспирин 500 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 9.00,
                imageName = "paracetamol",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Анальгин 500 мг",
                nameTj = "Аналгин 500 мг",
                descriptionRu = "Быстрое обезболивание при головной и зубной боли.",
                descriptionTj = "Аналгин 500 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 7.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Цитрамон П",
                nameTj = "Ситтрамон П",
                descriptionRu = "Комбинированное средство от головной боли и мигрени.",
                descriptionTj = "Ситтрамон П. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 8.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Но-шпа 40 мг",
                nameTj = "Но-шпа 40 мг",
                descriptionRu = "Спазмолитическое средство при болях в животе.",
                descriptionTj = "Но-шпа 40 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 18.00,
                imageName = "paracetamol",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Дротаверин 40 мг",
                nameTj = "Дротаверин 40 мг",
                descriptionRu = "Спазмолитик для снятия мышечных и желудочных спазмов.",
                descriptionTj = "Дротаверин 40 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 11.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Лоперамид 2 мг",
                nameTj = "Лоперамид 2 мг",
                descriptionRu = "Противодиарейное средство при расстройстве стула.",
                descriptionTj = "Лоперамид 2 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 10.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Смекта 3 г",
                nameTj = "Смекта 3 г",
                descriptionRu = "Сорбент при диарее, вздутии и пищевом отравлении.",
                descriptionTj = "Смекта 3 г. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 16.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Регидрон",
                nameTj = "Регидрон",
                descriptionRu = "Порошок для восстановления электролитов при обезвоживании.",
                descriptionTj = "Регидрон. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 14.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Омепразол 20 мг",
                nameTj = "Омепразол 20 мг",
                descriptionRu = "Снижает кислотность желудка при изжоге и гастрите.",
                descriptionTj = "Омепразол 20 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 15.00,
                imageName = "paracetamol",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Мезим форте",
                nameTj = "Мезим форте",
                descriptionRu = "Ферментный препарат для улучшения пищеварения.",
                descriptionTj = "Мезим форте. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 24.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Аллохол",
                nameTj = "Аллохол",
                descriptionRu = "Желчегонное средство при нарушении работы печени.",
                descriptionTj = "Аллохол. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 12.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Лоратадин 10 мг",
                nameTj = "Лоратадин 10 мг",
                descriptionRu = "Антигистаминное средство при аллергии и зуде.",
                descriptionTj = "Лоратадин 10 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 13.00,
                imageName = "paracetamol",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Цетиризин 10 мг",
                nameTj = "Сетиризин 10 мг",
                descriptionRu = "Противоаллергическое средство при крапивнице и насморке.",
                descriptionTj = "Сетиризин 10 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 14.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Супрастин 25 мг",
                nameTj = "Супрастин 25 мг",
                descriptionRu = "Антигистаминный препарат при острых аллергических реакциях.",
                descriptionTj = "Супрастин 25 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 15.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ксилометазолин 0,1% спрей",
                nameTj = "Ксилометазолин 0,1% спрей",
                descriptionRu = "Сосудосуживающий спрей при заложенности носа.",
                descriptionTj = "Ксилометазолин 0,1% спрей. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 16.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Галазолин капли 0,1%",
                nameTj = "Галазолин қатраҳо 0,1%",
                descriptionRu = "Капли от насморка и заложенности носа.",
                descriptionTj = "Галазолин қатраҳо 0,1%. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 13.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Мукалтин 50 мг",
                nameTj = "Мукалтин 50 мг",
                descriptionRu = "Отхаркивающее средство при кашле с трудноотделяемой мокротой.",
                descriptionTj = "Мукалтин 50 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 11.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Амброксол 30 мг",
                nameTj = "Амброксол 30 мг",
                descriptionRu = "Муколитик для облегчения отхождения мокроты.",
                descriptionTj = "Амброксол 30 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 16.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Бромгексин 8 мг",
                nameTj = "Бромгексин 8 мг",
                descriptionRu = "Отхаркивающее средство при бронхите и кашле.",
                descriptionTj = "Бромгексин 8 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 12.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ацетилцистеин 200 мг",
                nameTj = "Атсетилсистеин 200 мг",
                descriptionRu = "Муколитическое средство при вязкой мокроте.",
                descriptionTj = "Атсетилсистеин 200 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 24.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Левомеколь мазь",
                nameTj = "Левомеколь мазь",
                descriptionRu = "Комбинированная мазь для заживления ран и ожогов.",
                descriptionTj = "Левомеколь мазь. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 18.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Йод 5% раствор",
                nameTj = "Йод 5% маҳлул",
                descriptionRu = "Антисептик для обработки краёв ран и ссадин.",
                descriptionTj = "Йод 5% маҳлул. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 5.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Перекись водорода 3%",
                nameTj = "Перекиси гидроген 3%",
                descriptionRu = "Антисептическое средство для промывания ран.",
                descriptionTj = "Перекиси гидроген 3%. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 6.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Хлоргексидин 0,05%",
                nameTj = "Хлоргексидин 0,05%",
                descriptionRu = "Раствор для антисептической обработки кожи и ран.",
                descriptionTj = "Хлоргексидин 0,05%. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 7.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Нитроглицерин 0,5 мг",
                nameTj = "Нитроглисерин 0,5 мг",
                descriptionRu = "Средство для купирования приступов стенокардии.",
                descriptionTj = "Нитроглисерин 0,5 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 14.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Эналаприл 10 мг",
                nameTj = "Эналаприл 10 мг",
                descriptionRu = "Препарат для снижения артериального давления. По рецепту.",
                descriptionTj = "Эналаприл 10 мг. Доруи сифатнок барои истифодаи ҳаррӯза.",
                category = "Лекарства",
                price = 18.00,
                imageName = "paracetamol",
                isPopular = false,
                isPrescription = true
            ),
            med(
                nameRu = "Компливит",
                nameTj = "Компливит",
                descriptionRu = "Комплекс витаминов и минералов для взрослых.",
                descriptionTj = "Компливит. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 35.00,
                imageName = "vitamin_c",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Алфавит Энергия",
                nameTj = "Алфавит Энергия",
                descriptionRu = "Витаминно-минеральный комплекс для активности.",
                descriptionTj = "Алфавит Энергия. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 38.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витрум",
                nameTj = "Витрум",
                descriptionRu = "Полный комплекс витаминов для ежедневной поддержки.",
                descriptionTj = "Витрум. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 48.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Мульти-табс Иммуно",
                nameTj = "Мулти-табс Иммуно",
                descriptionRu = "Витамины для укрепления иммунитета.",
                descriptionTj = "Мулти-табс Иммуно. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 42.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин B1 100 мг",
                nameTj = "Витамини B1 100 мг",
                descriptionRu = "Тиамин для поддержки нервной системы.",
                descriptionTj = "Витамини B1 100 мг. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 14.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин B6 50 мг",
                nameTj = "Витамини B6 50 мг",
                descriptionRu = "Пиридоксин для обмена веществ и нервной системы.",
                descriptionTj = "Витамини B6 50 мг. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 15.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин B12 500 мкг",
                nameTj = "Витамини B12 500 мкг",
                descriptionRu = "Цианокобаламин для кроветворения и нервной системы.",
                descriptionTj = "Витамини B12 500 мкг. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 18.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Комплекс витаминов B",
                nameTj = "Маҷмааи витаминҳои B",
                descriptionRu = "Комплекс B1, B6, B12 для энергии и нервов.",
                descriptionTj = "Маҷмааи витаминҳои B. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 32.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Магний B6",
                nameTj = "Магний B6",
                descriptionRu = "Сочетание магния и витамина B6 для нервной системы.",
                descriptionTj = "Магний B6. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 28.00,
                imageName = "vitamin_c",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Кальций D3",
                nameTj = "Калсий D3",
                descriptionRu = "Кальций с витамином D3 для костей и зубов.",
                descriptionTj = "Калсий D3. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 30.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Железо Феррум",
                nameTj = "Оҳан Феррум",
                descriptionRu = "Препарат железа для профилактики анемии.",
                descriptionTj = "Оҳан Феррум. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 36.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Цинк 25 мг",
                nameTj = "Руҳ 25 мг",
                descriptionRu = "Цинк для иммунитета, кожи и волос.",
                descriptionTj = "Руҳ 25 мг. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 20.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин E 400 МЕ",
                nameTj = "Витамини E 400 МЕ",
                descriptionRu = "Антиоксидант для кожи и защиты клеток.",
                descriptionTj = "Витамини E 400 МЕ. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 24.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин A 5000 МЕ",
                nameTj = "Витамини A 5000 МЕ",
                descriptionRu = "Витамин A для зрения и кожи.",
                descriptionTj = "Витамини A 5000 МЕ. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 18.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин K2",
                nameTj = "Витамини K2",
                descriptionRu = "Поддержка костной ткани и свёртывания крови.",
                descriptionTj = "Витамини K2. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 26.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Биотин 5000 мкг",
                nameTj = "Биотин 5000 мкг",
                descriptionRu = "Витамин для здоровья волос, кожи и ногтей.",
                descriptionTj = "Биотин 5000 мкг. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 32.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Омега-3 1000 мг",
                nameTj = "Омега-3 1000 мг",
                descriptionRu = "Рыбий жир с EPA и DHA для сердца и сосудов.",
                descriptionTj = "Омега-3 1000 мг. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 55.00,
                imageName = "vitamin_d",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Рыбий жир капсулы",
                nameTj = "Чарбии моҳӣ капсулаҳо",
                descriptionRu = "Натуральный рыбий жир для общего укрепления.",
                descriptionTj = "Чарбии моҳӣ капсулаҳо. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 40.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Глюкозамин хондроитин",
                nameTj = "Глюкозамин хондроитин",
                descriptionRu = "Комплекс для поддержки суставов и хрящей.",
                descriptionTj = "Глюкозамин хондроитин. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 75.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Аскорутин",
                nameTj = "Аскорутин",
                descriptionRu = "Витамины C и P для укрепления капилляров.",
                descriptionTj = "Аскорутин. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 16.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ундевит",
                nameTj = "Ундевит",
                descriptionRu = "Поливитаминный комплекс для восполнения дефицита.",
                descriptionTj = "Ундевит. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 18.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ревит",
                nameTj = "Ревит",
                descriptionRu = "Комплекс витаминов A, B, C, PP.",
                descriptionTj = "Ревит. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 15.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Дуовит",
                nameTj = "Дуовит",
                descriptionRu = "Витаминно-минеральный комплекс для женщин и мужчин.",
                descriptionTj = "Дуовит. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 42.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин C 500 мг",
                nameTj = "Витамини C 500 мг",
                descriptionRu = "Аскорбиновая кислота для иммунитета.",
                descriptionTj = "Витамини C 500 мг. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 14.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин D3 1000 МЕ",
                nameTj = "Витамини D3 1000 МЕ",
                descriptionRu = "Поддержка иммунитета и костей в холодный сезон.",
                descriptionTj = "Витамини D3 1000 МЕ. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 18.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Коллаген морской",
                nameTj = "Коллагени баҳрӣ",
                descriptionRu = "Порошок коллагена для кожи, волос и ногтей.",
                descriptionTj = "Коллагени баҳрӣ. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 90.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Линекс Форте",
                nameTj = "Линекс Форте",
                descriptionRu = "Пробиотик для нормальной работы кишечника.",
                descriptionTj = "Линекс Форте. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 65.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Бифидумбактерин",
                nameTj = "Бифидумбактерин",
                descriptionRu = "Пробиотик для восстановления микрофлоры.",
                descriptionTj = "Бифидумбактерин. Маҳсулоти сифатноки категорияи «Витаминҳо».",
                category = "Витамины",
                price = 28.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Крем для лица с гиалуроновой кислотой",
                nameTj = "Креми рӯй бо кислотаи гиалуронӣ",
                descriptionRu = "Интенсивное увлажнение и разглаживание мелких морщин.",
                descriptionTj = "Креми рӯй бо кислотаи гиалуронӣ. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 85.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Крем для рук увлажняющий",
                nameTj = "Креми намноккунандаи дастон",
                descriptionRu = "Питательный крем для сухой и потрескавшейся кожи рук.",
                descriptionTj = "Креми намноккунандаи дастон. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 25.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Лосьон для тела с алоэ",
                nameTj = "Лосьони бадан бо алоэ",
                descriptionRu = "Успокаивающий лосьон для ежедневного ухода за кожей.",
                descriptionTj = "Лосьони бадан бо алоэ. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 45.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Гель для умывания мягкий",
                nameTj = "Гели шустани нарм",
                descriptionRu = "Очищает кожу, не пересушивая и сохраняя баланс.",
                descriptionTj = "Гели шустани нарм. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 48.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Мицеллярная вода 400 мл",
                nameTj = "Оби митселлярӣ 400 мл",
                descriptionRu = "Деликатно очищает лицо и глаза от макияжа.",
                descriptionTj = "Оби митселлярӣ 400 мл. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 52.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Тоник для лица увлажняющий",
                nameTj = "Тоники намноккунандаи рӯй",
                descriptionRu = "Освежает кожу и подготавливает её к нанесению крема.",
                descriptionTj = "Тоники намноккунандаи рӯй. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 40.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Сыворотка с витамином C",
                nameTj = "Серуми бо витамини C",
                descriptionRu = "Выравнивает тон лица и придаёт сияние.",
                descriptionTj = "Серуми бо витамини C. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 110.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пенка для умывания с цинком",
                nameTj = "Кафки шустан бо руҳ",
                descriptionRu = "Подходит для жирной и комбинированной кожи.",
                descriptionTj = "Кафки шустан бо руҳ. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 42.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Шампунь против перхоти",
                nameTj = "Шампунь зидди карахтӣ",
                descriptionRu = "Очищает кожу головы и уменьшает шелушение.",
                descriptionTj = "Шампунь зидди карахтӣ. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 55.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Шампунь для окрашенных волос",
                nameTj = "Шампунь барои мӯи рангшуда",
                descriptionRu = "Бережно очищает волосы и сохраняет цвет.",
                descriptionTj = "Шампунь барои мӯи рангшуда. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 58.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Бальзам-ополаскиватель",
                nameTj = "Балзами обкӯнанда",
                descriptionRu = "Облегчает расчёсывание и питает волосы.",
                descriptionTj = "Балзами обкӯнанда. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 50.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Маска для волос питательная",
                nameTj = "Маскаи мӯи ғизоӣ",
                descriptionRu = "Глубокое восстановление сухих и повреждённых волос.",
                descriptionTj = "Маскаи мӯи ғизоӣ. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 65.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Гель для душа с ромашкой",
                nameTj = "Гели душ бо бобуна",
                descriptionRu = "Мягкое очищение кожи и расслабляющий аромат.",
                descriptionTj = "Гели душ бо бобуна. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 38.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Скраб для тела кофейный",
                nameTj = "Скраби бадан бо қаҳва",
                descriptionRu = "Обновляет кожу и улучшает микроциркуляцию.",
                descriptionTj = "Скраби бадан бо қаҳва. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 55.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Дезодорант-спрей 48 часов",
                nameTj = "Дезодоранти спрей 48 соат",
                descriptionRu = "Надёжная защита от пота и неприятного запаха.",
                descriptionTj = "Дезодоранти спрей 48 соат. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 32.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Дезодорант-крем без алюминия",
                nameTj = "Дезодоранти крем бе алюминий",
                descriptionRu = "Бережный уход за чувствительной кожей подмышек.",
                descriptionTj = "Дезодоранти крем бе алюминий. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 36.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Зубная паста отбеливающая",
                nameTj = "Хамираи дандон сафедкунанда",
                descriptionRu = "Удаляет налёт и бережно отбеливает эмаль.",
                descriptionTj = "Хамираи дандон сафедкунанда. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 24.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Зубная паста для чувствительных зубов",
                nameTj = "Хамираи дандон барои дандонҳои ҳассос",
                descriptionRu = "Защищает эмаль и снижает чувствительность.",
                descriptionTj = "Хамираи дандон барои дандонҳои ҳассос. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 28.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ополаскиватель для полости рта",
                nameTj = "Обкӯнандаи даҳон",
                descriptionRu = "Свежее дыхание и защита от бактерий.",
                descriptionTj = "Обкӯнандаи даҳон. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 30.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Зубная нить вощёная",
                nameTj = "Нахи дандон мумӣ",
                descriptionRu = "Эффективно очищает межзубные промежутки.",
                descriptionTj = "Нахи дандон мумӣ. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 15.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Солнцезащитный крем SPF 50",
                nameTj = "Креми офтобӣ SPF 50",
                descriptionRu = "Защита кожи от ультрафиолета и фотостарения.",
                descriptionTj = "Креми офтобӣ SPF 50. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 95.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Бальзам для губ с пантенолом",
                nameTj = "Балзами лаб бо пантенол",
                descriptionRu = "Смягчает и защищает губы от сухости.",
                descriptionTj = "Балзами лаб бо пантенол. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 18.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Крем от трещин на пятках",
                nameTj = "Креми зидди таркишҳои пошна",
                descriptionRu = "Интенсивно питает и восстанавливает кожу ног.",
                descriptionTj = "Креми зидди таркишҳои пошна. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 30.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Крем после загара",
                nameTj = "Креми баъди офтоб",
                descriptionRu = "Успокаивает кожу после пребывания на солнце.",
                descriptionTj = "Креми баъди офтоб. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 48.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Масло миндальное для тела",
                nameTj = "Равғани бодом барои бадан",
                descriptionRu = "Питает и делает кожу более гладкой и упругой.",
                descriptionTj = "Равғани бодом барои бадан. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 60.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Мыло жидкое антибактериальное",
                nameTj = "Собуни моеи зиддибактериявӣ",
                descriptionRu = "Гигиеническое очищение рук и тела.",
                descriptionTj = "Собуни моеи зиддибактериявӣ. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 22.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пластырь мозольный",
                nameTj = "Гипси мозол",
                descriptionRu = "Защищает и смягчает мозоли и натёртости.",
                descriptionTj = "Гипси мозол. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 14.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Масло для роста бороды и волос",
                nameTj = "Равған барои руиши риш ва мӯй",
                descriptionRu = "Питает фолликулы и улучшает состояние волос.",
                descriptionTj = "Равған барои руиши риш ва мӯй. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 75.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Термальная вода для лица",
                nameTj = "Оби термалӣ барои рӯй",
                descriptionRu = "Освежает и увлажняет кожу в течение дня.",
                descriptionTj = "Оби термалӣ барои рӯй. Маҳсулоти сифатноки категорияи «Косметика».",
                category = "Косметика",
                price = 58.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Увлажняющие капли для глаз",
                nameTj = "Қатраҳои намноккунандаи чашм",
                descriptionRu = "Облегчают сухость и усталость глаз при работе за компьютером.",
                descriptionTj = "Қатраҳои намноккунандаи чашм. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 55.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Капли от покраснения глаз",
                nameTj = "Қатраҳо зидди сурхии чашм",
                descriptionRu = "Сосудосуживающее средство для устранения покраснения.",
                descriptionTj = "Қатраҳо зидди сурхии чашм. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 45.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Капли с витамином B6",
                nameTj = "Қатраҳо бо витамини B6",
                descriptionRu = "Поддержка глаз при повышенных зрительных нагрузках.",
                descriptionTj = "Қатраҳо бо витамини B6. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 52.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Искусственные слёзы",
                nameTj = "Ашкҳои сунъӣ",
                descriptionRu = "Заменяют естественную слезу при синдроме сухого глаза.",
                descriptionTj = "Ашкҳои сунъӣ. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 48.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Раствор для контактных линз 360 мл",
                nameTj = "Майли линзаҳои тамосӣ 360 мл",
                descriptionRu = "Хранение, очищение и дезинфекция мягких линз.",
                descriptionTj = "Майли линзаҳои тамосӣ 360 мл. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 65.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Раствор для линз 120 мл",
                nameTj = "Майли линзаҳо 120 мл",
                descriptionRu = "Удобный дорожный объём для ухода за линзами.",
                descriptionTj = "Майли линзаҳо 120 мл. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 32.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Контейнер для линз",
                nameTj = "Контейнер барои линзаҳо",
                descriptionRu = "Герметичный контейнер с крышками для хранения линз.",
                descriptionTj = "Контейнер барои линзаҳо. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 12.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пинцет для контактных линз",
                nameTj = "Пинтсет барои линзаҳои тамосӣ",
                descriptionRu = "Мягкий пинцет для безопасного надевания линз.",
                descriptionTj = "Пинтсет барои линзаҳои тамосӣ. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 10.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Салфетки для очков 30 шт",
                nameTj = "Дастмолҳо барои айнак 30 дона",
                descriptionRu = "Одноразовые салфетки для очистки стёкол.",
                descriptionTj = "Дастмолҳо барои айнак 30 дона. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 18.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Спрей для очистки очков",
                nameTj = "Спрей барои тоза кардани айнак",
                descriptionRu = "Удаляет загрязнения и следы от пальцев с линз очков.",
                descriptionTj = "Спрей барои тоза кардани айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 28.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Микрофибра для протирки очков",
                nameTj = "Микрофибра барои пок кардани айнак",
                descriptionRu = "Мягкая ткань, не оставляющая разводов.",
                descriptionTj = "Микрофибра барои пок кардани айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 15.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ремешок для очков",
                nameTj = "Банди айнак",
                descriptionRu = "Удерживает очки на голове при спорте и работе.",
                descriptionTj = "Банди айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 20.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Цепочка для очков",
                nameTj = "Занҷираи айнак",
                descriptionRu = "Удобный аксессуар, чтобы очки не терялись.",
                descriptionTj = "Занҷираи айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 25.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Футляр для очков жёсткий",
                nameTj = "Қуттии сахти айнак",
                descriptionRu = "Защищает очки от царапин и ударов.",
                descriptionTj = "Қуттии сахти айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 28.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Футляр для очков мягкий",
                nameTj = "Қуттии нарми айнак",
                descriptionRu = "Компактный чехол для хранения и переноски.",
                descriptionTj = "Қуттии нарми айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 18.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Очки для чтения +1.5",
                nameTj = "Айнаки хониш +1.5",
                descriptionRu = "Готовые очки для чтения и мелкой работы.",
                descriptionTj = "Айнаки хониш +1.5. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 75.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Очки для чтения +2.0",
                nameTj = "Айнаки хониш +2.0",
                descriptionRu = "Удобные очки для чтения книг и экрана.",
                descriptionTj = "Айнаки хониш +2.0. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 75.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Очки для чтения +2.5",
                nameTj = "Айнаки хониш +2.5",
                descriptionRu = "Очки в лёгкой оправе для повседневного чтения.",
                descriptionTj = "Айнаки хониш +2.5. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 78.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Очки защитные от компьютера",
                nameTj = "Айнаки муҳофизатӣ аз компютер",
                descriptionRu = "Линзы с фильтром синего света для работы за экраном.",
                descriptionTj = "Айнаки муҳофизатӣ аз компютер. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 120.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Очки солнцезащитные UV400",
                nameTj = "Айнаки офтобӣ UV400",
                descriptionRu = "Защищают глаза от яркого солнца и ультрафиолета.",
                descriptionTj = "Айнаки офтобӣ UV400. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 140.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Оправы для очков металлические",
                nameTj = "Чаҳорчӯбаи оҳании айнак",
                descriptionRu = "Лёгкая универсальная оправа для коррекции зрения.",
                descriptionTj = "Чаҳорчӯбаи оҳании айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 160.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Оправы для очков пластиковые",
                nameTj = "Чаҳорчӯбаи пластикии айнак",
                descriptionRu = "Прочная современная оправа на каждый день.",
                descriptionTj = "Чаҳорчӯбаи пластикии айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 130.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Линзы для очков поликарбонатные",
                nameTj = "Линзаҳои поликарбонатӣ барои айнак",
                descriptionRu = "Ударопрочные линзы с защитой от царапин.",
                descriptionTj = "Линзаҳои поликарбонатӣ барои айнак. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 90.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Линзы для очков с антибликом",
                nameTj = "Линзаҳои айнак бо антиблик",
                descriptionRu = "Снижают блики и усталость при вождении и работе.",
                descriptionTj = "Линзаҳои айнак бо антиблик. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 110.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Лупа ручная 3x",
                nameTj = "Лупаи дастӣ 3x",
                descriptionRu = "Увеличение мелкого текста и деталей.",
                descriptionTj = "Лупаи дастӣ 3x. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 45.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Лупа настольная с подсветкой",
                nameTj = "Лупаи мизӣ бо равшании иловагӣ",
                descriptionRu = "Удобна для чтения и рукоделия при слабом свете.",
                descriptionTj = "Лупаи мизӣ бо равшании иловагӣ. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 95.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Компресс для глаз гелевый",
                nameTj = "Компресси чашми гелӣ",
                descriptionRu = "Снимает усталость и напряжение после рабочего дня.",
                descriptionTj = "Компресси чашми гелӣ. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 55.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Маска для глаз для сна",
                nameTj = "Маскаи чашм барои хоб",
                descriptionRu = "Создаёт темноту для полноценного отдыха.",
                descriptionTj = "Маскаи чашм барои хоб. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 30.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Салфетки для век",
                nameTj = "Дастмолҳо барои пилкҳо",
                descriptionRu = "Мягкое очищение кожи вокруг глаз.",
                descriptionTj = "Дастмолҳо барои пилкҳо. Маҳсулоти сифатноки категорияи «Оптика».",
                category = "Оптика",
                price = 22.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Тонометр автоматический",
                nameTj = "Тонометри автоматикӣ",
                descriptionRu = "Автоматическое измерение давления и пульса на дому.",
                descriptionTj = "Тонометри автоматикӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 220.00,
                imageName = "thermometer",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Тонометр механический",
                nameTj = "Тонометри механикӣ",
                descriptionRu = "Классический тонометр с манжетой и фонендоскопом.",
                descriptionTj = "Тонометри механикӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 150.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Глюкометр",
                nameTj = "Глюкометр",
                descriptionRu = "Портативный прибор для контроля уровня сахара в крови.",
                descriptionTj = "Глюкометр. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 180.00,
                imageName = "thermometer",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Тест-полоски для глюкометра 50 шт",
                nameTj = "Тест-полосаҳо барои глюкометр 50 дона",
                descriptionRu = "Расходные элементы для измерения глюкозы.",
                descriptionTj = "Тест-полосаҳо барои глюкометр 50 дона. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 95.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Небулайзер компрессорный",
                nameTj = "Небулайзери компрессорӣ",
                descriptionRu = "Прибор для ингаляций при заболеваниях дыхательных путей.",
                descriptionTj = "Небулайзери компрессорӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 320.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пульсоксиметр",
                nameTj = "Пулсоксиметр",
                descriptionRu = "Измеряет насыщение крови кислородом и пульс.",
                descriptionTj = "Пулсоксиметр. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 110.00,
                imageName = "thermometer",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Ингалятор паровой",
                nameTj = "Ингалятори бугӣ",
                descriptionRu = "Домашний ингалятор для облегчения дыхания.",
                descriptionTj = "Ингалятори бугӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 160.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Электронные весы",
                nameTj = "Тарозуи электронӣ",
                descriptionRu = "Точные весы для контроля массы тела.",
                descriptionTj = "Тарозуи электронӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 120.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ростомер напольный",
                nameTj = "Баландсанҷи фаршӣ",
                descriptionRu = "Удобный ростомер для детей и взрослых.",
                descriptionTj = "Баландсанҷи фаршӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 85.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Грелка резиновая",
                nameTj = "Гармкунаки резинӣ",
                descriptionRu = "Тёплая грелка для снятия боли и согревания.",
                descriptionTj = "Гармкунаки резинӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 35.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пузырь для льда",
                nameTj = "Халтача барои ях",
                descriptionRu = "Применяется для охлаждения и снятия отёков.",
                descriptionTj = "Халтача барои ях. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 30.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Бинт стерильный 5 м",
                nameTj = "Бинти стерилӣ 5 м",
                descriptionRu = "Стерильная повязка для перевязки ран.",
                descriptionTj = "Бинти стерилӣ 5 м. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 8.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Бинт эластичный",
                nameTj = "Бинти эластикӣ",
                descriptionRu = "Фиксирующая повязка с умеренной компрессией.",
                descriptionTj = "Бинти эластикӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 18.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Вата стерильная",
                nameTj = "Паҳтаи стерилӣ",
                descriptionRu = "Мягкая стерильная вата для обработки и перевязок.",
                descriptionTj = "Паҳтаи стерилӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 10.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ватные палочки 100 шт",
                nameTj = "Чӯбчаҳои пахтагӣ 100 дона",
                descriptionRu = "Для гигиенической обработки и ухода.",
                descriptionTj = "Чӯбчаҳои пахтагӣ 100 дона. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 8.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пластырь бактерицидный 20 шт",
                nameTj = "Гипси бактеритсидӣ 20 дона",
                descriptionRu = "Защищает мелкие раны и ссадины.",
                descriptionTj = "Гипси бактеритсидӣ 20 дона. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 14.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Салфетки спиртовые 100 шт",
                nameTj = "Дастмолҳои спиртӣ 100 дона",
                descriptionRu = "Одноразовые антисептические салфетки.",
                descriptionTj = "Дастмолҳои спиртӣ 100 дона. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 12.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Перчатки нитриловые 50 шт",
                nameTj = "Дастпӯшакҳои нитрилӣ 50 дона",
                descriptionRu = "Одноразовые перчатки для осмотра и ухода.",
                descriptionTj = "Дастпӯшакҳои нитрилӣ 50 дона. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 45.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Маска медицинская 50 шт",
                nameTj = "Ниқоби тиббӣ 50 дона",
                descriptionRu = "Трёхслойные одноразовые маски.",
                descriptionTj = "Ниқоби тиббӣ 50 дона. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 35.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Шприцы 5 мл 10 шт",
                nameTj = "Шпритсҳо 5 мл 10 дона",
                descriptionRu = "Стерильные одноразовые шприцы.",
                descriptionTj = "Шпритсҳо 5 мл 10 дона. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 22.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Шприцы 2 мл 10 шт",
                nameTj = "Шпритсҳо 2 мл 10 дона",
                descriptionRu = "Стерильные шприцы малого объёма.",
                descriptionTj = "Шпритсҳо 2 мл 10 дона. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 18.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Жгут медицинский",
                nameTj = "Жгути тиббӣ",
                descriptionRu = "Жгут для остановки кровотечения.",
                descriptionTj = "Жгути тиббӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 20.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ножницы медицинские",
                nameTj = "Қайчҳои тиббӣ",
                descriptionRu = "Удобные ножницы для перевязочного материала.",
                descriptionTj = "Қайчҳои тиббӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 35.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пинцет медицинский",
                nameTj = "Пинтсети тиббӣ",
                descriptionRu = "Металлический пинцет для манипуляций.",
                descriptionTj = "Пинтсети тиббӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 28.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Трость регулируемая",
                nameTj = "Асои танзимшаванда",
                descriptionRu = "Лёгкая трость с регулировкой высоты.",
                descriptionTj = "Асои танзимшаванда. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 110.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ходунки складные",
                nameTj = "Ходинкиҳои қатшаванда",
                descriptionRu = "Опорное устройство для безопасного передвижения.",
                descriptionTj = "Ходинкиҳои қатшаванда. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 280.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Костыли подмышечные",
                nameTj = "Костакҳои зеридастӣ",
                descriptionRu = "Регулируемые костыли для разгрузки ног.",
                descriptionTj = "Костакҳои зеридастӣ. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 160.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Кресло-коляска складная",
                nameTj = "Курсии маъюбон қатшаванда",
                descriptionRu = "Удобное складное кресло-коляска для транспортировки.",
                descriptionTj = "Курсии маъюбон қатшаванда. Маҳсулоти сифатноки категорияи «Техникаи тиббӣ».",
                category = "Медтехника",
                price = 950.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Парацетамол сироп для детей",
                nameTj = "Парасетамол шарбат барои кӯдакон",
                descriptionRu = "Жаропонижающий сироп для детей с 3 месяцев.",
                descriptionTj = "Парасетамол шарбат барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 28.00,
                imageName = "ibuprofen",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ибупрофен суспензия детская",
                nameTj = "Ибупрофен суспензия барои кӯдакон",
                descriptionRu = "Обезболивающее и жаропонижающее при температуре у детей.",
                descriptionTj = "Ибупрофен суспензия барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 30.00,
                imageName = "ibuprofen",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Свечи Виферон детские",
                nameTj = "Шамъҳои Виферон барои кӯдакон",
                descriptionRu = "Противовирусные свечи для поддержки иммунитета.",
                descriptionTj = "Шамъҳои Виферон барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 55.00,
                imageName = "ibuprofen",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Капли в нос детские",
                nameTj = "Қатраҳои бинӣ барои кӯдакон",
                descriptionRu = "Мягкие капли для облегчения носового дыхания.",
                descriptionTj = "Қатраҳои бинӣ барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 32.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Спрей для горла детский",
                nameTj = "Спрей барои гулӯ барои кӯдакон",
                descriptionRu = "Смягчает горло и помогает при первых признаках простуды.",
                descriptionTj = "Спрей барои гулӯ барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 38.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин D3 детский 400 МЕ",
                nameTj = "Витамини D3 кӯдакона 400 МЕ",
                descriptionRu = "Профилактика рахита и поддержка иммунитета.",
                descriptionTj = "Витамини D3 кӯдакона 400 МЕ. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 20.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин C детский жевательный",
                nameTj = "Витамини C кӯдакона ҷаванда",
                descriptionRu = "Приятные жевательные витамины для детей.",
                descriptionTj = "Витамини C кӯдакона ҷаванда. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 26.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Мультивитамины детские",
                nameTj = "Мултивитаминҳои кӯдакона",
                descriptionRu = "Комплекс витаминов для роста и развития.",
                descriptionTj = "Мултивитаминҳои кӯдакона. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 42.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пробиотик детский",
                nameTj = "Пробиотики кӯдакона",
                descriptionRu = "Поддержка микрофлоры кишечника у детей.",
                descriptionTj = "Пробиотики кӯдакона. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 48.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Подгузники размер 1 (2-5 кг) 30 шт",
                nameTj = "Подгузникҳо андозаи 1 (2-5 кг) 30 дона",
                descriptionRu = "Мягкие подгузники с дышащей поверхностью.",
                descriptionTj = "Подгузникҳо андозаи 1 (2-5 кг) 30 дона. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 75.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Подгузники размер 2 (3-6 кг) 30 шт",
                nameTj = "Подгузникҳо андозаи 2 (3-6 кг) 30 дона",
                descriptionRu = "Надёжная защита и комфорт для малыша.",
                descriptionTj = "Подгузникҳо андозаи 2 (3-6 кг) 30 дона. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 78.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Подгузники размер 3 (4-9 кг) 30 шт",
                nameTj = "Подгузникҳо андозаи 3 (4-9 кг) 30 дона",
                descriptionRu = "Удобные подгузники для активных малышей.",
                descriptionTj = "Подгузникҳо андозаи 3 (4-9 кг) 30 дона. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 82.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Влажные салфетки детские 120 шт",
                nameTj = "Дастмолҳои тар барои кӯдакон 120 дона",
                descriptionRu = "Нежная очистка кожи с алоэ и пантенолом.",
                descriptionTj = "Дастмолҳои тар барои кӯдакон 120 дона. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 28.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Крем под подгузник",
                nameTj = "Крем таҳти подгузник",
                descriptionRu = "Защищает кожу малыша от раздражения и опрелостей.",
                descriptionTj = "Крем таҳти подгузник. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 32.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Присыпка детская",
                nameTj = "Порошоки кӯдакона",
                descriptionRu = "Впитывает влагу и успокаивает кожу.",
                descriptionTj = "Порошоки кӯдакона. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 18.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Шампунь детский без слёз",
                nameTj = "Шампуни кӯдакона бе ашк",
                descriptionRu = "Мягкое очищение волос и кожи головы ребёнка.",
                descriptionTj = "Шампуни кӯдакона бе ашк. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 35.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пена для купания детская",
                nameTj = "Кафки оббозӣ барои кӯдакон",
                descriptionRu = "Облегчает купание и увлажняет кожу.",
                descriptionTj = "Кафки оббозӣ барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 38.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Масло детское для тела",
                nameTj = "Равғани кӯдакона барои бадан",
                descriptionRu = "Питает и смягчает чувствительную кожу.",
                descriptionTj = "Равғани кӯдакона барои бадан. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 30.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Бутылочка для кормления 250 мл",
                nameTj = "Шишаи ғизо 250 мл",
                descriptionRu = "Безопасная бутылочка с антиколиковой системой.",
                descriptionTj = "Шишаи ғизо 250 мл. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 55.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Соска-пустышка силиконовая",
                nameTj = "Сӯби ҳавои силиконӣ",
                descriptionRu = "Мягкая пустышка для успокоения малыша.",
                descriptionTj = "Сӯби ҳавои силиконӣ. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 22.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Поильник детский 200 мл",
                nameTj = "Ҷомчаи нӯшокӣ 200 мл",
                descriptionRu = "Удобный поильник для обучения питью.",
                descriptionTj = "Ҷомчаи нӯшокӣ 200 мл. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 35.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Нагрудник непромокаемый",
                nameTj = "Пешбанди обногузар",
                descriptionRu = "Защищает одежду во время кормления.",
                descriptionTj = "Пешбанди обногузар. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 18.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Горшок детский",
                nameTj = "Қоғози кӯдакона",
                descriptionRu = "Удобный горшок для приучения к туалету.",
                descriptionTj = "Қоғози кӯдакона. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 65.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Термометр для воды детский",
                nameTj = "Ҳароратсанҷи об барои кӯдакон",
                descriptionRu = "Контроль температуры воды при купании.",
                descriptionTj = "Ҳароратсанҷи об барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 28.00,
                imageName = "thermometer",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Зубная щётка детская",
                nameTj = "Чӯткаи дандон барои кӯдакон",
                descriptionRu = "Мягкая щётка для молочных зубов.",
                descriptionTj = "Чӯткаи дандон барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 22.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Зубная паста детская",
                nameTj = "Хамираи дандон барои кӯдакон",
                descriptionRu = "Бережная защита молочных зубов.",
                descriptionTj = "Хамираи дандон барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 26.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Развивающая пирамидка",
                nameTj = "Пирамидаи инкишофӣ",
                descriptionRu = "Игрушка для развития мелкой моторики.",
                descriptionTj = "Пирамидаи инкишофӣ. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 48.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Крем от опрелостей с цинком",
                nameTj = "Креми зидди қасали пӯст бо руҳ",
                descriptionRu = "Интенсивная защита кожи в складочках.",
                descriptionTj = "Креми зидди қасали пӯст бо руҳ. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 30.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Салфетки для носа детские",
                nameTj = "Дастмолҳо барои бинӣ барои кӯдакон",
                descriptionRu = "Мягкие салфетки для чувствительной кожи.",
                descriptionTj = "Дастмолҳо барои бинӣ барои кӯдакон. Маҳсулоти сифатноки категорияи «Маҳсулоти кӯдакона».",
                category = "Детские товары",
                price = 14.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Фолиевая кислота 800 мкг",
                nameTj = "Кислотаи фолат 800 мкг",
                descriptionRu = "Повышенная доза фолиевой кислоты при планировании беременности.",
                descriptionTj = "Кислотаи фолат 800 мкг. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 24.00,
                imageName = "vitamin_c",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Витамины для беременных",
                nameTj = "Витаминҳо барои ҳомиладорон",
                descriptionRu = "Комплекс витаминов и минералов для будущих мам.",
                descriptionTj = "Витаминҳо барои ҳомиладорон. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 65.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пренатальный комплекс",
                nameTj = "Маҷмааи пренаталӣ",
                descriptionRu = "Сбалансированная поддержка до и во время беременности.",
                descriptionTj = "Маҷмааи пренаталӣ. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 75.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Железо для женщин",
                nameTj = "Оҳан барои занон",
                descriptionRu = "Восполнение железа при усталости и анемии.",
                descriptionTj = "Оҳан барои занон. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 42.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Кальций для женщин",
                nameTj = "Калсий барои занон",
                descriptionRu = "Поддержка костей и зубов в любом возрасте.",
                descriptionTj = "Калсий барои занон. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 38.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Магний для женщин",
                nameTj = "Магний барои занон",
                descriptionRu = "Помогает при усталости и напряжении.",
                descriptionTj = "Магний барои занон. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 36.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин B9",
                nameTj = "Витамини B9",
                descriptionRu = "Фолиевая кислота для женского здоровья.",
                descriptionTj = "Витамини B9. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 18.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин E для женщин",
                nameTj = "Витамини E барои занон",
                descriptionRu = "Антиоксидантная поддержка кожи и гормонального баланса.",
                descriptionTj = "Витамини E барои занон. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 28.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Пробиотик для женщин",
                nameTj = "Пробиотик барои занон",
                descriptionRu = "Специальный комплекс для интимного здоровья.",
                descriptionTj = "Пробиотик барои занон. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 58.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Капсулы с маслом вечерней примулы",
                nameTj = "Капсулаҳо бо равғани примулаи шабона",
                descriptionRu = "Поддержка женского гормонального баланса.",
                descriptionTj = "Капсулаҳо бо равғани примулаи шабона. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 68.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Средство от молочницы",
                nameTj = "Доруи зидди кандидоз",
                descriptionRu = "Противогрибковый препарат для интимного здоровья.",
                descriptionTj = "Доруи зидди кандидоз. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 55.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Гель для интимной гигиены",
                nameTj = "Гели гигиенаи интимӣ",
                descriptionRu = "Мягкое очищение и поддержание естественного pH.",
                descriptionTj = "Гели гигиенаи интимӣ. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 38.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Мыло интимное с ромашкой",
                nameTj = "Собуни интимӣ бо бобуна",
                descriptionRu = "Бережный уход за чувствительной кожей.",
                descriptionTj = "Собуни интимӣ бо бобуна. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 28.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Прокладки гигиенические 10 шт",
                nameTj = "Прокладкаҳои гигиенӣ 10 дона",
                descriptionRu = "Мягкие прокладки с надёжной защитой.",
                descriptionTj = "Прокладкаҳои гигиенӣ 10 дона. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 22.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Прокладки ночные 8 шт",
                nameTj = "Прокладкаҳои шабона 8 дона",
                descriptionRu = "Удлинённые прокладки для комфортного сна.",
                descriptionTj = "Прокладкаҳои шабона 8 дона. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 28.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Ежедневные прокладки 30 шт",
                nameTj = "Прокладкаҳои ҳаррӯза 30 дона",
                descriptionRu = "Поддержка свежести в течение дня.",
                descriptionTj = "Прокладкаҳои ҳаррӯза 30 дона. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 26.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Тампоны 16 шт",
                nameTj = "Тампонҳо 16 дона",
                descriptionRu = "Удобные тампоны с гладкой поверхностью.",
                descriptionTj = "Тампонҳо 16 дона. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 32.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Менструальная чаша",
                nameTj = "Ҷомчаи менструалӣ",
                descriptionRu = "Многоразовая чаша из медицинского силикона.",
                descriptionTj = "Ҷомчаи менструалӣ. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 85.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Тест на беременность",
                nameTj = "Тест барои ҳомиладорӣ",
                descriptionRu = "Быстрый и точный тест для домашнего использования.",
                descriptionTj = "Тест барои ҳомиладорӣ. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 25.00,
                imageName = "antiseptic",
                isPopular = true,
                isPrescription = false
            ),
            med(
                nameRu = "Тест на овуляцию 5 шт",
                nameTj = "Тест барои тухмҷудшавӣ 5 дона",
                descriptionRu = "Определение благоприятных дней для зачатия.",
                descriptionTj = "Тест барои тухмҷудшавӣ 5 дона. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 65.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Крем от растяжек",
                nameTj = "Креми зидди кашишхӯрдани пӯст",
                descriptionRu = "Повышает эластичность кожи и уменьшает растяжки.",
                descriptionTj = "Креми зидди кашишхӯрдани пӯст. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 75.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Крем для груди увлажняющий",
                nameTj = "Креми намноккунандаи сина",
                descriptionRu = "Уход за нежной кожей во время кормления.",
                descriptionTj = "Креми намноккунандаи сина. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 48.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Молокоотсос ручной",
                nameTj = "Ширкаши дастӣ",
                descriptionRu = "Удобный прибор для сцеживания молока.",
                descriptionTj = "Ширкаши дастӣ. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 180.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Прокладки для груди 30 шт",
                nameTj = "Прокладкаҳо барои сина 30 дона",
                descriptionRu = "Впитывают молоко и защищают одежду.",
                descriptionTj = "Прокладкаҳо барои сина 30 дона. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 32.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Комплекс для менопаузы",
                nameTj = "Маҷмаа барои менопауза",
                descriptionRu = "Поддержка организма в период климакса.",
                descriptionTj = "Маҷмаа барои менопауза. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 78.00,
                imageName = "vitamin_c",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Свечи с папаверином",
                nameTj = "Шамъҳо бо папаверин",
                descriptionRu = "Спазмолитическое средство при болезненных месячных.",
                descriptionTj = "Шамъҳо бо папаверин. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 32.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = true
            ),
            med(
                nameRu = "Травяной сбор для женщин",
                nameTj = "Чойи гиёҳӣ барои занон",
                descriptionRu = "Растительный чай для мягкой поддержки организма.",
                descriptionTj = "Чойи гиёҳӣ барои занон. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 35.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Витамин D для женщин",
                nameTj = "Витамини D барои занон",
                descriptionRu = "Поддержка костей и иммунитета.",
                descriptionTj = "Витамини D барои занон. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 30.00,
                imageName = "vitamin_d",
                isPopular = false,
                isPrescription = false
            ),
            med(
                nameRu = "Влагалищные капсулы с пробиотиком",
                nameTj = "Капсулаҳои маҳбалии пробиотикӣ",
                descriptionRu = "Восстановление естественной микрофлоры.",
                descriptionTj = "Капсулаҳои маҳбалии пробиотикӣ. Маҳсулоти сифатноки категорияи «Барои занон».",
                category = "Для женщин",
                price = 62.00,
                imageName = "antiseptic",
                isPopular = false,
                isPrescription = false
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
