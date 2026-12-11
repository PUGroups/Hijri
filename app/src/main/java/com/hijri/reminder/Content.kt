package com.hijri.reminder

data class Fadl(val title: String, val hadith: String, val benefit: String, val original: String = "")

object Content {
    val INFO_AR = linkedMapOf(
        "white" to Fadl(
            "الأيام البيض (13، 14، 15 من كل شهر هجري)",
            "«صَوْمُ ثَلَاثَةِ أَيَّامٍ مِنْ كُلِّ شَهْرٍ صَوْمُ الدَّهْرِ كُلِّهِ» — متفق عليه. وقال ﷺ لأبي ذر: «إِذَا صُمْتَ مِنَ الشَّهْرِ ثَلَاثَةً فَصُمْ ثَلَاثَ عَشْرَةَ وَأَرْبَعَ عَشْرَةَ وَخَمْسَ عَشْرَةَ» — الترمذي والنسائي",
            "الحسنة بعشر أمثالها، فصيام ثلاثة أيام يعدل أجر صيام الشهر كله، ومن داوم عليها فكأنما صام الدهر. وسُمّيت بيضاً لابيضاض لياليها بنور القمر."
        ),
        "ash" to Fadl(
            "صيام عاشوراء (10 محرم)",
            "«صِيَامُ يَوْمِ عَاشُورَاءَ أَحْتَسِبُ عَلَى اللَّهِ أَنْ يُكَفِّرَ السَّنَةَ الَّتِي قَبْلَهُ» — رواه مسلم",
            "تكفير ذنوب سنة كاملة، وهو اليوم الذي نجّى الله فيه موسى عليه السلام وقومه من فرعون."
        ),
        "tas" to Fadl(
            "صيام تاسوعاء (9 محرم)",
            "«لَئِنْ بَقِيتُ إِلَى قَابِلٍ لَأَصُومَنَّ التَّاسِعَ» — رواه مسلم",
            "يُسنّ صيامه مع عاشوراء اتباعاً للسنة ومخالفةً لأهل الكتاب."
        ),
        "muh" to Fadl(
            "شهر الله المحرّم ورأس السنة",
            "«أَفْضَلُ الصِّيَامِ بَعْدَ رَمَضَانَ شَهْرُ اللَّهِ الْمُحَرَّمُ» — رواه مسلم",
            "أفضل شهر للتطوع بالصيام بعد رمضان، وهو من الأشهر الحرم، فرصة لبداية عام بالتوبة والطاعة."
        ),
        "ram" to Fadl(
            "شهر رمضان",
            "«مَنْ صَامَ رَمَضَانَ إِيمَانًا وَاحْتِسَابًا غُفِرَ لَهُ مَا تَقَدَّمَ مِنْ ذَنْبِهِ» — متفق عليه",
            "مغفرة الذنوب، وفيه أُنزل القرآن، وتُفتح فيه أبواب الجنة وتُغلق أبواب النار."
        ),
        "last" to Fadl(
            "العشر الأواخر من رمضان",
            "«تَحَرَّوْا لَيْلَةَ الْقَدْرِ فِي الْوِتْرِ مِنَ الْعَشْرِ الْأَوَاخِرِ مِنْ رَمَضَانَ» — رواه البخاري",
            "فيها ليلة القدر، خير من ألف شهر، وكان النبي ﷺ يجتهد فيها ويعتكف."
        ),
        "fitr" to Fadl(
            "عيد الفطر",
            "«نَهَى رَسُولُ اللَّهِ ﷺ عَنْ صِيَامِ يَوْمَيْنِ: يَوْمِ الْفِطْرِ وَيَوْمِ النَّحْرِ» — متفق عليه",
            "يوم فرح وشكر لله على إتمام الصيام؛ يحرم صومه، وتُخرج زكاة الفطر قبل صلاة العيد."
        ),
        "six" to Fadl(
            "ستة أيام من شوال",
            "«مَنْ صَامَ رَمَضَانَ ثُمَّ أَتْبَعَهُ سِتًّا مِنْ شَوَّالٍ كَانَ كَصِيَامِ الدَّهْرِ» — رواه مسلم",
            "رمضان بعشرة أشهر، والست بشهرين، فيكون أجر صيام سنة كاملة."
        ),
        "dhul" to Fadl(
            "عشر ذي الحجة",
            "«مَا مِنْ أَيَّامٍ الْعَمَلُ الصَّالِحُ فِيهِنَّ أَحَبُّ إِلَى اللَّهِ مِنْ هَذِهِ الْأَيَّامِ» يعني العشر — رواه البخاري",
            "أفضل أيام الدنيا؛ يُستحب فيها الإكثار من التكبير والتهليل والصيام والصدقة."
        ),
        "arafa" to Fadl(
            "صيام يوم عرفة (9 ذي الحجة)",
            "«صِيَامُ يَوْمِ عَرَفَةَ أَحْتَسِبُ عَلَى اللَّهِ أَنْ يُكَفِّرَ السَّنَةَ الَّتِي قَبْلَهُ وَالسَّنَةَ الَّتِي بَعْدَهُ» — رواه مسلم",
            "تكفير ذنوب سنتين لغير الحاج، وهو يوم يكثر فيه العتق من النار."
        ),
        "adha" to Fadl(
            "عيد الأضحى (يوم النحر)",
            "«إِنَّ أَعْظَمَ الْأَيَّامِ عِنْدَ اللَّهِ تَبَارَكَ وَتَعَالَى يَوْمُ النَّحْرِ» — رواه أبو داود",
            "يوم الأضحية والتقرب إلى الله، يحرم صومه وصوم أيام التشريق بعده."
        ),
        "shaban" to Fadl(
            "شهر شعبان",
            "«ذَلِكَ شَهْرٌ يَغْفُلُ النَّاسُ عَنْهُ بَيْنَ رَجَبٍ وَرَمَضَانَ، وَهُوَ شَهْرٌ تُرْفَعُ فِيهِ الْأَعْمَالُ إِلَى رَبِّ الْعَالَمِينَ» — رواه النسائي",
            "كان النبي ﷺ يكثر فيه الصيام، وهو استعداد لرمضان."
        ),
        "mt" to Fadl(
            "صيام الاثنين والخميس",
            "«تُعْرَضُ الْأَعْمَالُ يَوْمَ الِاثْنَيْنِ وَالْخَمِيسِ، فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ» — رواه الترمذي",
            "تُرفع فيهما الأعمال إلى الله، والاثنين يوم وُلد فيه النبي ﷺ."
        ),
        "haram" to Fadl(
            "الأشهر الحرم",
            "﴿فَلَا تَظْلِمُوا فِيهِنَّ أَنفُسَكُمْ﴾ — التوبة: 36",
            "الذنب فيهن أعظم والعمل الصالح والأجر أعظم، كما قال ابن عباس رضي الله عنهما."
        ),
    )

    const val AYAH_AR = "﴿ مِنْهَا أَرْبَعَةٌ حُرُمٌ ۚ ذَٰلِكَ الدِّينُ الْقَيِّمُ ۚ فَلَا تَظْلِمُوا فِيهِنَّ أَنفُسَكُمْ ﴾\n[التوبة: 36]"
    const val IBN_ABBAS_AR = "قال ابن عباس رضي الله عنهما: خصّ الله أربعة أشهر فجعلهن حرماً وعظّم حرماتهن، وجعل الذنب فيهن أعظم، والعمل الصالح والأجر أعظم."
    val HARAM_TIPS_AR = listOf(
        "أكثِر من الطاعات: الصيام، الصدقة، الذكر، تلاوة القرآن، وصلة الرحم.",
        "احذر الذنوب والمعاصي، فالذنب فيها أشدّ وأعظم إثماً، واجتنب ظلم النفس وظلم الناس.",
        "اغتنمها بالتوبة الصادقة وردّ المظالم إلى أهلها، فهي موسم لتجديد العهد مع الله ومحاسبة النفس."
    )

    val DHIKR = listOf(
        "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
        "لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
        "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
        "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
        "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
        "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ",
        "حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ",
        "رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ",
        "لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
    )

    /* ===== English — translations of meaning:
       Qur'an: Sahih International. Hadith: sunnah.com English translations. ===== */
    private val EN = linkedMapOf(
        "white" to Fadl("The White Days (13th, 14th, 15th of each Hijri month)",
            "“Fasting three days of every month is (equal to) fasting the whole of time.” — Sahih al-Bukhari & Muslim. He ﷺ said to Abu Dharr: “If you fast three days of the month, then fast the 13th, 14th and 15th.” — at-Tirmidhi, an-Nasa'i",
            "Each good deed is rewarded tenfold, so three days equal the reward of fasting the whole month; whoever keeps it up is as if he fasted all his life. They are called “white” because their nights are lit by the full moon."),
        "ash" to Fadl("Fasting 'Ashura (10 Muharram)",
            "“Fasting the day of 'Ashura, I hope that Allah will expiate thereby for the year that came before it.” — Sahih Muslim",
            "Expiation of a whole year's sins. It is the day Allah saved Musa (Moses) and his people from Pharaoh."),
        "tas" to Fadl("Fasting Tasu'a (9 Muharram)",
            "“If I live until next year, I will certainly fast the ninth.” — Sahih Muslim",
            "It is Sunnah to fast it together with 'Ashura, following the Prophet ﷺ and differing from the People of the Book."),
        "muh" to Fadl("Allah's month of Muharram & the New Year",
            "“The best fasting after Ramadan is (fasting in) Allah's month of Muharram.” — Sahih Muslim",
            "The best month for voluntary fasting after Ramadan, and one of the sacred months: a chance to begin the year with repentance and obedience."),
        "ram" to Fadl("The month of Ramadan",
            "“Whoever fasts Ramadan out of faith and hoping for reward, his previous sins will be forgiven.” — Sahih al-Bukhari & Muslim",
            "Forgiveness of sins; the Qur'an was revealed in it, the gates of Paradise are opened and the gates of Hell are closed."),
        "last" to Fadl("The last ten nights of Ramadan",
            "“Seek Laylat al-Qadr in the odd nights of the last ten nights of Ramadan.” — Sahih al-Bukhari",
            "Laylat al-Qadr is among them, better than a thousand months. The Prophet ﷺ strove hardest in them and observed i'tikaf."),
        "fitr" to Fadl("Eid al-Fitr",
            "“The Messenger of Allah ﷺ forbade fasting on two days: the day of al-Fitr and the day of an-Nahr (sacrifice).” — Sahih al-Bukhari & Muslim",
            "A day of joy and gratitude for completing the fast; fasting on it is forbidden, and Zakat al-Fitr is given before the Eid prayer."),
        "six" to Fadl("Six days of Shawwal",
            "“Whoever fasts Ramadan and follows it with six days of Shawwal, it will be as if he fasted for a lifetime.” — Sahih Muslim",
            "Ramadan counts as ten months and the six days as two months: the reward of a full year."),
        "dhul" to Fadl("The first ten days of Dhu al-Hijjah",
            "“There are no days in which righteous deeds are more beloved to Allah than these days,” meaning the ten days. — Sahih al-Bukhari",
            "The best days of this world: increase in takbir, tahlil, fasting and charity."),
        "arafa" to Fadl("Fasting the Day of 'Arafah (9 Dhu al-Hijjah)",
            "“Fasting the day of 'Arafah, I hope that Allah will expiate thereby for the year before it and the year after it.” — Sahih Muslim",
            "Expiation of two years' sins for those not performing Hajj; a day on which many are freed from the Fire."),
        "adha" to Fadl("Eid al-Adha (Day of Sacrifice)",
            "“The greatest of days before Allah, Blessed and Exalted is He, is the Day of Sacrifice.” — Sunan Abi Dawud",
            "The day of the udhiyah (sacrifice) and drawing near to Allah; fasting on it and the days of Tashriq is forbidden."),
        "shaban" to Fadl("The month of Sha'ban",
            "“That is a month to which people pay little attention, between Rajab and Ramadan, and it is a month in which deeds are raised up to the Lord of the worlds.” — Sunan an-Nasa'i",
            "The Prophet ﷺ used to fast much of it; it is a preparation for Ramadan."),
        "mt" to Fadl("Fasting Mondays and Thursdays",
            "“Deeds are presented on Monday and Thursday, and I love that my deeds be presented while I am fasting.” — Jami' at-Tirmidhi",
            "Deeds are raised to Allah on these days, and Monday is the day the Prophet ﷺ was born."),
        "haram" to Fadl("The Sacred Months",
            "“…so do not wrong yourselves during them.” — Qur'an 9:36 (Sahih International)",
            "Sin in them is graver, and righteous deeds and their reward are greater, as Ibn 'Abbas (may Allah be pleased with him) said."),
    )

    val INFO: Map<String, Fadl> get() =
        if (Lang.en) EN.mapValues { (k, v) -> v.copy(original = INFO_AR[k]?.hadith ?: "") } else INFO_AR

    val AYAH get() = if (Lang.en)
        "“…of these, four are sacred. That is the correct religion, so do not wrong yourselves during them.”\n[At-Tawbah 9:36 — Sahih International]"
    else AYAH_AR
    val AYAH_ORIGINAL get() = if (Lang.en) AYAH_AR else ""

    val IBN_ABBAS get() = t(IBN_ABBAS_AR,
        "Ibn 'Abbas (may Allah be pleased with him) said: Allah singled out four months and made them sacred, magnified their sanctity, and made sin in them graver, and righteous deeds and their reward greater. (Tafsir Ibn Kathir)")
    val HARAM_TIPS get() = if (Lang.en) listOf(
        "Increase in good deeds: fasting, charity, dhikr, reciting the Qur'an and keeping family ties.",
        "Beware of sins, for sin in these months is graver; avoid wronging yourself and others.",
        "Seize them with sincere repentance and returning rights to their owners — a season to renew your covenant with Allah."
    ) else HARAM_TIPS_AR

    /** معاني الأذكار بالإنجليزية بنفس ترتيب DHIKR */
    val DHIKR_EN = listOf(
        "Glory and praise be to Allah; glory be to Allah, the Almighty.",
        "None has the right to be worshipped but Allah alone, without partner. His is the dominion and His is the praise, and He is over all things competent.",
        "I seek Allah's forgiveness and repent to Him.",
        "O Allah, send prayers and peace upon our Prophet Muhammad.",
        "There is no might nor power except with Allah.",
        "Glory be to Allah, praise be to Allah, none has the right to be worshipped but Allah, and Allah is the Greatest.",
        "Allah is sufficient for me; there is no deity except Him; upon Him I rely. (Qur'an 9:129)",
        "My Lord, forgive me and accept my repentance; You are the Accepting of repentance, the Merciful.",
        "There is no deity except You; glory be to You; indeed I have been of the wrongdoers. (Qur'an 21:87)",
    )
    fun randomDhikr(): String {
        val i = DHIKR.indices.random()
        return if (Lang.en) "🤍 ${DHIKR[i]}\n${DHIKR_EN[i]}" else "🤍 ${DHIKR[i]}"
    }
}
