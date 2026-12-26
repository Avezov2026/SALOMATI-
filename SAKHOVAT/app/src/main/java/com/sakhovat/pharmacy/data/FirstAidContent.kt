package com.sakhovat.pharmacy.data

/**
 * Офлайн-содержимое помощника «SALOMATI AI • Первая помощь».
 *
 * Важно: это базовые инструкции первой помощи, а не замена врачу.
 * При угрозе жизни человек должен немедленно позвонить 103.
 */
data class FirstAidScenario(
    val id: String,
    val title: String,
    val question: String,
    /** Какой ответ считается опасным (требует немедленного вызова 103). */
    val dangerAnswer: Boolean,
    val dangerNote: String,
    val steps: List<String>,
    val keywords: List<String>,
    /** Короткое пояснение от онлайн-ИИ (null для офлайн-инструкций). */
    val summary: String? = null,
    /** Скорая нужна независимо от ответа на уточняющий вопрос. */
    val emergency: Boolean = false
)

object FirstAidContent {

    fun scenarios(language: String): List<FirstAidScenario> = when (language) {
        "tg" -> tajik
        "en" -> english
        else -> russian
    }

    fun findScenario(text: String, language: String): FirstAidScenario? {
        val normalized = text.lowercase().trim()
        if (normalized.isBlank()) return null

        return scenarios(language).firstOrNull { scenario ->
            scenario.keywords.any { keyword ->
                normalized.contains(keyword.lowercase())
            }
        }
    }

    // ── Русский ───────────────────────────────────────────────────
    private val russian = listOf(
        FirstAidScenario(
            id = "choking",
            title = "Удушье",
            question = "Человек может говорить или кашлять?",
            dangerAnswer = false,
            dangerNote = "Если человек не может дышать — немедленно звоните 103.",
            steps = listOf(
                "Спросите: «Вы подавились?». Если человек кашляет и говорит — поощряйте кашель, не бейте по спине.",
                "Если не может говорить, дышать или кашлять — наклоните его вперёд и нанесите 5 резких ударов основанием ладони между лопатками.",
                "Если не помогло — сделайте 5 толчков в живот (приём Геймлиха): кулак чуть выше пупка, резко потяните внутрь и вверх.",
                "Чередуйте 5 ударов по спине и 5 толчков, пока предмет не выйдет или не приедет скорая.",
                "Если человек потерял сознание — вызовите 103, осторожно опустите на пол и начните СЛР.",
                "Не давайте пить и не пытайтесь достать предмет пальцами, если его не видно."
            ),
            keywords = listOf(
                "удушье", "подавился", "подавилась", "задыхается",
                "инородное тело", "не может дышать", "choking", "choked",
                "can't breathe", "нафастангӣ", "гирифтани нафас"
            )
        ),
        FirstAidScenario(
            id = "fainting",
            title = "Обморок",
            question = "Человек дышит?",
            dangerAnswer = false,
            dangerNote = "Если человек не дышит — немедленно звоните 103 и начинайте СЛР.",
            steps = listOf(
                "Убедитесь, что место безопасно. Проверьте сознание и дыхание.",
                "Уложите человека на спину и поднимите ноги на 20–30 см.",
                "Ослабьте тесную одежду и обеспечьте доступ свежего воздуха.",
                "Если человек не приходит в себя больше минуты или не дышит — звоните 103 и начинайте СЛР.",
                "После пробуждения не давайте резко вставать. Дайте воды и наблюдайте.",
                "Не оставляйте человека одного до полного восстановления."
            ),
            keywords = listOf(
                "обморок", "потерял сознание", "потеряла сознание",
                "упал в обморок", "fainted", "fainting", "unconscious",
                "беҳушӣ", "беҳуш шуд", "ҳуш аз даст дод"
            )
        ),
        FirstAidScenario(
            id = "bleeding",
            title = "Кровотечение",
            question = "Кровь льётся сильно или пульсирующей струёй?",
            dangerAnswer = true,
            dangerNote = "При сильном кровотечении звоните 103 немедленно.",
            steps = listOf(
                "Наденьте перчатки или используйте чистый пакет. Убедитесь, что вам ничего не угрожает.",
                "Прижмите рану чистой тканью или бинтом и давите сильно и непрерывно.",
                "Не убирайте пропитанную кровью ткань — накладывайте новую сверху.",
                "При сильном кровотечении из руки или ноги наложите жгут выше раны и запишите время.",
                "Вызовите 103, уложите человека, согрейте и следите за дыханием.",
                "Не промывайте глубокую рану и не извлекайте инородные предметы."
            ),
            keywords = listOf(
                "кровотечение", "кровь", "рана", "порез", "bleeding",
                "blood", "wound", "хунравӣ", "хун", "ҷароҳат"
            )
        ),
        FirstAidScenario(
            id = "burns",
            title = "Ожоги",
            question = "Ожог большой или находится на лице, шее, руках?",
            dangerAnswer = true,
            dangerNote = "При большом ожоге или ожоге лица и шеи звоните 103.",
            steps = listOf(
                "Прекратите воздействие: уберите горячее, выключите источник, смойте химикат большим количеством воды.",
                "Охлаждайте ожог прохладной водой 20 минут. Не используйте лёд.",
                "Снимите кольца и часы, пока не появился отёк. Прилипшую одежду не отрывайте.",
                "Накройте ожог чистой нелипкой повязкой или пищевой плёнкой.",
                "Не наносите масло, крем, зубную пасту и не вскрывайте пузыри.",
                "При большой площади, ожоге лица или дыхательных путей, электрическом и химическом ожоге звоните 103."
            ),
            keywords = listOf(
                "ожог", "обжёгся", "обжегся", "обожглась", "кипяток",
                "burn", "burns", "сӯхтагӣ", "сӯхт", "оби ҷӯш"
            )
        ),
        FirstAidScenario(
            id = "seizure",
            title = "Судороги",
            question = "Судороги длятся больше 5 минут?",
            dangerAnswer = true,
            dangerNote = "Если судороги длятся больше 5 минут — звоните 103.",
            steps = listOf(
                "Уберите опасные предметы и подложите под голову что-то мягкое.",
                "Не удерживайте человека и не вставляйте ничего в рот.",
                "Засеките время начала судорог.",
                "После окончания поверните человека на бок, чтобы он не задохнулся.",
                "Проверьте дыхание, ослабьте одежду и оставайтесь рядом.",
                "Звоните 103, если судороги длятся больше 5 минут, повторяются, есть травма или человек не приходит в сознание."
            ),
            keywords = listOf(
                "судороги", "приступ", "эпилепсия", "convulsion",
                "seizure", "fit", "ташаннуҷ", "қайс", "эпилепсия"
            )
        ),
        FirstAidScenario(
            id = "not_breathing",
            title = "Нет нормального дыхания",
            question = "Человек без сознания и не дышит?",
            dangerAnswer = true,
            dangerNote = "Это состояние угрожает жизни — звоните 103 и начинайте СЛР немедленно.",
            steps = listOf(
                "Убедитесь, что место безопасно. Громко окликните и осторожно встряхните человека.",
                "Позвоните 103 на громкую связь и попросите кого-то принести аптечку и АНД.",
                "Запрокиньте голову, поднимите подбородок и проверьте дыхание 10 секунд.",
                "Если дыхания нет — начните компрессии грудной клетки: 30 нажатий на глубину 5–6 см с частотой 100–120 в минуту.",
                "Если умеете — сделайте 2 вдоха и продолжайте циклы 30:2. Если нет — не прерывайте компрессии.",
                "Продолжайте до приезда скорой, появления дыхания или пока не устанете. Используйте АНД, если он доступен."
            ),
            keywords = listOf(
                "не дышит", "нет дыхания", "остановка сердца", "без сознания",
                "not breathing", "cardiac arrest", "cpr", "нафас намекашад",
                "дил истод"
            )
        )
    )

    // ── Тоҷикӣ ────────────────────────────────────────────────────
    private val tajik = listOf(
        FirstAidScenario(
            id = "choking",
            title = "Нафастангӣ",
            question = "Одам гап зада ё сулфа карда метавонад?",
            dangerAnswer = false,
            dangerNote = "Агар одам нафас кашида натавонад — фавран 103 занг занед.",
            steps = listOf(
                "Пурсед: «Шумо чизе фурӯ бурдед?». Агар одам сулфа кунад ва гап занад — ба сулфа кардан ташвиқ кунед, ба пушт назанед.",
                "Агар гап зада, нафас кашида ё сулфа карда натавонад — ӯро ба пеш хам кунед ва бо асоси кафи даст 5 зарбаи қатъӣ байни шонаҳо занед.",
                "Агар кӯмак накард — 5 фишор ба шикам кунед (усули Геймлих): мушт каме болотар аз ноф, бо шитоб ба дарун ва боло кашед.",
                "5 зарбаи пушт ва 5 фишорро навбатӣ кунед, то ки чиз берун ояд ё ёрии таъҷилӣ расад.",
                "Агар одам беҳуш шуд — 103 занг занед, бодиққат ба фарш гузоред ва СЛР-ро оғоз кунед.",
                "Нӯшокӣ надиҳед ва агар чиз дида нашавад, бо ангуштон онро гирифта накушед."
            ),
            keywords = listOf(
                "нафастангӣ", "гирифтани нафас", "нафас намекашад",
                "фурӯ бурд", "choking", "choked", "can't breathe",
                "подавился", "удушье"
            )
        ),
        FirstAidScenario(
            id = "fainting",
            title = "Беҳушӣ",
            question = "Одам нафас мекашад?",
            dangerAnswer = false,
            dangerNote = "Агар одам нафас накашад — фавран 103 занг занед ва СЛР-ро оғоз кунед.",
            steps = listOf(
                "Боварӣ ҳосил кунед, ки ҷой бехатар аст. Ҳуш ва нафаси одамро тафтиш кунед.",
                "Одамро ба пушт хобонед ва пойҳояшро 20–30 см боло бардоред.",
                "Либоси тангро кушоед ва ҳавои тоза таъмин кунед.",
                "Агар одам зиёда аз як дақиқа ба ҳуш наояд ё нафас накашад — 103 занг занед ва СЛР-ро оғоз кунед.",
                "Баъди ба ҳуш омадан нагузоред, ки якбора хезад. Об диҳед ва назорат кунед.",
                "То пурра ба ҳол омадани одам ӯро танҳо нагузоред."
            ),
            keywords = listOf(
                "беҳушӣ", "беҳуш шуд", "ҳуш аз даст дод", "обморок",
                "потерял сознание", "fainted", "fainting", "unconscious"
            )
        ),
        FirstAidScenario(
            id = "bleeding",
            title = "Хунравӣ",
            question = "Хун бисёр ё бо фишор ҷорӣ мешавад?",
            dangerAnswer = true,
            dangerNote = "Ҳангоми хунравии шадид фавран 103 занг занед.",
            steps = listOf(
                "Дастпӯшак пӯшед ё халтаи тоза истифода баред. Боварӣ ҳосил кунед, ки ба шумо хатар нест.",
                "Ҷароҳатро бо матои тоза ё бинт пахш кунед ва қатъӣ ва пайваста фишор диҳед.",
                "Матои аз хун сершударо нагиред — болои он матои нав гузоред.",
                "Ҳангоми хунравии шадид аз даст ё пой, болотар аз ҷароҳат жгут гузоред ва вақтро нависед.",
                "103 занг занед, одамро хобонед, гарм кунед ва нафасашро назорат кунед.",
                "Ҷароҳати амиқро нашӯед ва ашёи бегонаро набароред."
            ),
            keywords = listOf(
                "хунравӣ", "хун", "ҷароҳат", "буриш", "кровотечение",
                "кровь", "bleeding", "blood", "wound"
            )
        ),
        FirstAidScenario(
            id = "burns",
            title = "Сӯхтагӣ",
            question = "Сӯхтагӣ калон аст ё дар рӯй, гардан, дастҳо?",
            dangerAnswer = true,
            dangerNote = "Ҳангоми сӯхтагии калон ё сӯхтагии рӯй ва гардан 103 занг занед.",
            steps = listOf(
                "Таъсирро қатъ кунед: чизҳои гармро дур кунед, манбаъро хомӯш кунед, моддаи кимиёвиро бо оби бисёр шӯед.",
                "Сӯхтагиро бо оби хунук 20 дақиқа хунук кунед. Ях истифода набаред.",
                "Ҳалқа ва соатро пеш аз пайдо шудани варам гиред. Либоси часпидаро накашед.",
                "Сӯхтагиро бо бандини тозаи начаспанда ё плёнкаи хӯрокворӣ пӯшонед.",
                "Равған, крем, хамири дандон нагузоред ва ҳубобҳоро накушоед.",
                "Ҳангоми масоҳати калон, сӯхтагии рӯй ё роҳҳои нафас, сӯхтагии барқӣ ва кимиёвӣ 103 занг занед."
            ),
            keywords = listOf(
                "сӯхтагӣ", "сӯхт", "оби ҷӯш", "ожог", "обжёгся",
                "burn", "burns", "кипяток"
            )
        ),
        FirstAidScenario(
            id = "seizure",
            title = "Ташаннуҷ",
            question = "Ташаннуҷ зиёда аз 5 дақиқа давом мекунад?",
            dangerAnswer = true,
            dangerNote = "Агар ташаннуҷ зиёда аз 5 дақиқа давом кунад — 103 занг занед.",
            steps = listOf(
                "Ашёи хатарнокро дур кунед ва зери сар чизеи нарм гузоред.",
                "Одамро нигоҳ надоред ва чизе ба даҳонаш нагузоред.",
                "Вақти оғози ташаннуҷро нависед.",
                "Баъди тамом шудан одамро ба паҳлӯ гардонед, то нафас нагирад.",
                "Нафасашро тафтиш кунед, либосашро кушоед ва дар паҳлӯяш монад.",
                "Агар ташаннуҷ зиёда аз 5 дақиқа давом кунад, такрор шавад, осеб бошад ё одам ба ҳуш наояд — 103 занг занед."
            ),
            keywords = listOf(
                "ташаннуҷ", "қайс", "эпилепсия", "судороги", "приступ",
                "convulsion", "seizure", "fit"
            )
        ),
        FirstAidScenario(
            id = "not_breathing",
            title = "Нафаси муқаррарӣ нест",
            question = "Одам беҳуш аст ва нафас намекашад?",
            dangerAnswer = true,
            dangerNote = "Ин ҳолат барои ҷон хатарнок аст — 103 занг занед ва фавран СЛР-ро оғоз кунед.",
            steps = listOf(
                "Боварӣ ҳосил кунед, ки ҷой бехатар аст. Бо овози баланд одамро садо занед ва бодиққат такон диҳед.",
                "Ба 103 бо садои баланд занг занед ва аз касе кӯмак пурсед, ки бағоҷи ёрии аввалия ва АНД биёрад.",
                "Сарро ба қафо хам кунед, зонаҳои таҳтро боло бардоред ва 10 сония нафасро тафтиш кунед.",
                "Агар нафас набошад — компрессияи қафаси синаро оғоз кунед: 30 фишор ба амиқии 5–6 см бо суръати 100–120 дар як дақиқа.",
                "Агар тавонед — 2 нафас диҳед ва давраҳои 30:2-ро идома диҳед. Агар натавонед — компрессияро қатъ накунед.",
                "То расидани ёрии таъҷилӣ, пайдо шудани нафас ё хаста шудан идома диҳед. Агар АНД бошад, истифода баред."
            ),
            keywords = listOf(
                "нафас намекашад", "нафас нест", "дил истод", "беҳуш",
                "не дышит", "нет дыхания", "остановка сердца",
                "not breathing", "cardiac arrest", "cpr"
            )
        )
    )

    // ── English ───────────────────────────────────────────────────
    private val english = listOf(
        FirstAidScenario(
            id = "choking",
            title = "Choking",
            question = "Can the person speak or cough?",
            dangerAnswer = false,
            dangerNote = "If the person cannot breathe, call 103 immediately.",
            steps = listOf(
                "Ask: “Are you choking?”. If the person can cough and speak, encourage coughing. Do not hit the back.",
                "If they cannot speak, breathe or cough, lean them forward and give 5 sharp back blows between the shoulder blades with the heel of your hand.",
                "If that does not help, give 5 abdominal thrusts (Heimlich): fist just above the navel, pull sharply inwards and upwards.",
                "Alternate 5 back blows and 5 thrusts until the object comes out or help arrives.",
                "If the person becomes unconscious, call 103, lower them carefully to the floor and start CPR.",
                "Do not give water and do not try to remove the object with your fingers if you cannot see it."
            ),
            keywords = listOf(
                "choking", "choked", "can't breathe", "cannot breathe",
                "airway", "удушье", "подавился", "нафастангӣ"
            )
        ),
        FirstAidScenario(
            id = "fainting",
            title = "Fainting",
            question = "Is the person breathing?",
            dangerAnswer = false,
            dangerNote = "If the person is not breathing, call 103 immediately and start CPR.",
            steps = listOf(
                "Make sure the area is safe. Check consciousness and breathing.",
                "Lay the person on their back and raise the legs 20–30 cm.",
                "Loosen tight clothing and ensure fresh air.",
                "If they do not wake up within a minute or are not breathing, call 103 and start CPR.",
                "After waking, do not let them stand up suddenly. Give water and keep watching.",
                "Do not leave the person alone until fully recovered."
            ),
            keywords = listOf(
                "fainted", "fainting", "unconscious", "passed out",
                "обморок", "потерял сознание", "беҳушӣ"
            )
        ),
        FirstAidScenario(
            id = "bleeding",
            title = "Bleeding",
            question = "Is blood pouring out heavily or in a pulsing stream?",
            dangerAnswer = true,
            dangerNote = "For severe bleeding, call 103 immediately.",
            steps = listOf(
                "Put on gloves or use a clean plastic bag. Make sure you are safe.",
                "Press a clean cloth or bandage firmly and continuously on the wound.",
                "Do not remove the blood-soaked cloth — add a new layer on top.",
                "For severe bleeding from an arm or leg, apply a tourniquet above the wound and note the time.",
                "Call 103, lay the person down, keep them warm and monitor breathing.",
                "Do not wash deep wounds and do not remove embedded objects."
            ),
            keywords = listOf(
                "bleeding", "blood", "wound", "cut", "кровотечение",
                "кровь", "рана", "хунравӣ"
            )
        ),
        FirstAidScenario(
            id = "burns",
            title = "Burns",
            question = "Is the burn large or on the face, neck or hands?",
            dangerAnswer = true,
            dangerNote = "For a large burn or a burn on the face or neck, call 103.",
            steps = listOf(
                "Stop the exposure: remove the heat source, turn it off, rinse a chemical with plenty of water.",
                "Cool the burn with cool running water for 20 minutes. Do not use ice.",
                "Remove rings and watches before swelling starts. Do not pull off stuck clothing.",
                "Cover the burn with a clean non-stick dressing or cling film.",
                "Do not apply oil, cream or toothpaste and do not burst blisters.",
                "Call 103 for large burns, burns to the face or airway, and electrical or chemical burns."
            ),
            keywords = listOf(
                "burn", "burns", "scald", "ожог", "обжёгся", "сӯхтагӣ"
            )
        ),
        FirstAidScenario(
            id = "seizure",
            title = "Seizure",
            question = "Has the seizure lasted longer than 5 minutes?",
            dangerAnswer = true,
            dangerNote = "If the seizure lasts longer than 5 minutes, call 103.",
            steps = listOf(
                "Move dangerous objects away and place something soft under the head.",
                "Do not restrain the person and do not put anything in their mouth.",
                "Note the time the seizure started.",
                "After it ends, turn the person onto their side to keep the airway clear.",
                "Check breathing, loosen clothing and stay with them.",
                "Call 103 if the seizure lasts over 5 minutes, repeats, involves injury, or the person does not regain consciousness."
            ),
            keywords = listOf(
                "convulsion", "seizure", "fit", "epilepsy",
                "судороги", "приступ", "ташаннуҷ"
            )
        ),
        FirstAidScenario(
            id = "not_breathing",
            title = "Not breathing normally",
            question = "Is the person unconscious and not breathing?",
            dangerAnswer = true,
            dangerNote = "This is life-threatening — call 103 and start CPR immediately.",
            steps = listOf(
                "Make sure the area is safe. Shout at the person and gently shake them.",
                "Call 103 on speakerphone and ask someone to bring a first-aid kit and an AED.",
                "Tilt the head back, lift the chin and check breathing for 10 seconds.",
                "If there is no breathing, start chest compressions: 30 pushes 5–6 cm deep at 100–120 per minute.",
                "If trained, give 2 rescue breaths and continue 30:2 cycles. If not, do not stop compressions.",
                "Continue until help arrives, breathing returns, or you are exhausted. Use an AED if available."
            ),
            keywords = listOf(
                "not breathing", "cardiac arrest", "cpr", "no pulse",
                "не дышит", "нет дыхания", "остановка сердца", "нафас намекашад"
            )
        )
    )
}
