package com.hijri.reminder

data class Fadl(val title: String, val hadith: String, val benefit: String, val original: String = "")

object Content {
    /* نصوص الأحاديث وأرقامها وأحكامها مُراجَعة على sunnah.com و dorar.net */
    val INFO_AR = linkedMapOf(
        "white" to Fadl(
            "الأيام البيض (13، 14، 15 من كل شهر هجري)",
            "عن عبد الله بن عمرو رضي الله عنهما قال: قال رسول الله ﷺ: «صَوْمُ ثَلَاثَةِ أَيَّامٍ مِنْ كُلِّ شَهْرٍ صَوْمُ الدَّهْرِ كُلِّهِ».\n— متفق عليه: البخاري (1979)، مسلم (1159). [صحيح]\n\nوعن أبي ذر رضي الله عنه قال: قال رسول الله ﷺ: «يَا أَبَا ذَرٍّ، إِذَا صُمْتَ مِنَ الشَّهْرِ ثَلَاثَةَ أَيَّامٍ فَصُمْ ثَلَاثَ عَشْرَةَ، وَأَرْبَعَ عَشْرَةَ، وَخَمْسَ عَشْرَةَ».\n— رواه الترمذي (761) وقال: حديث حسن، والنسائي (2424)، وصححه ابن حبان. [حسن]",
            "الحسنة بعشر أمثالها، فصيام ثلاثة أيام يعدل أجر صيام الشهر كله، ومن داوم عليها فكأنما صام الدهر. وسُمّيت بيضاً لابيضاض لياليها بنور القمر."
        ),
        "ash" to Fadl(
            "صيام عاشوراء (10 محرم)",
            "عن أبي قتادة الأنصاري رضي الله عنه أن رسول الله ﷺ قال: «...وَصِيَامُ يَوْمِ عَاشُورَاءَ أَحْتَسِبُ عَلَى اللَّهِ أَنْ يُكَفِّرَ السَّنَةَ الَّتِي قَبْلَهُ».\n— رواه مسلم (1162). [صحيح]",
            "تكفير ذنوب سنة كاملة، وهو اليوم الذي نجّى الله فيه موسى عليه السلام وقومه من فرعون."
        ),
        "tas" to Fadl(
            "صيام تاسوعاء (9 محرم)",
            "عن عبد الله بن عباس رضي الله عنهما قال: قال رسول الله ﷺ: «لَئِنْ بَقِيتُ إِلَى قَابِلٍ لَأَصُومَنَّ التَّاسِعَ».\n— رواه مسلم (1134). [صحيح]",
            "يُسنّ صيامه مع عاشوراء اتباعاً للسنة ومخالفةً لأهل الكتاب."
        ),
        "muh" to Fadl(
            "شهر الله المحرّم ورأس السنة",
            "عن أبي هريرة رضي الله عنه قال: قال رسول الله ﷺ: «أَفْضَلُ الصِّيَامِ بَعْدَ رَمَضَانَ شَهْرُ اللَّهِ الْمُحَرَّمُ، وَأَفْضَلُ الصَّلَاةِ بَعْدَ الْفَرِيضَةِ صَلَاةُ اللَّيْلِ».\n— رواه مسلم (1163). [صحيح]",
            "أفضل شهر للتطوع بالصيام بعد رمضان، وهو من الأشهر الحرم، فرصة لبداية عام بالتوبة والطاعة."
        ),
        "ram" to Fadl(
            "شهر رمضان",
            "عن أبي هريرة رضي الله عنه قال: قال رسول الله ﷺ: «مَنْ صَامَ رَمَضَانَ إِيمَانًا وَاحْتِسَابًا غُفِرَ لَهُ مَا تَقَدَّمَ مِنْ ذَنْبِهِ».\n— متفق عليه: البخاري (38)، مسلم (760). [صحيح]",
            "مغفرة الذنوب، وفيه أُنزل القرآن، وتُفتح فيه أبواب الجنة وتُغلق أبواب النار."
        ),
        "last" to Fadl(
            "العشر الأواخر من رمضان",
            "عن عائشة رضي الله عنها أن رسول الله ﷺ قال: «تَحَرَّوْا لَيْلَةَ الْقَدْرِ فِي الْوِتْرِ مِنَ الْعَشْرِ الْأَوَاخِرِ مِنْ رَمَضَانَ».\n— رواه البخاري (2017). [صحيح]",
            "فيها ليلة القدر، خير من ألف شهر، وكان النبي ﷺ يجتهد فيها ويعتكف."
        ),
        "fitr" to Fadl(
            "عيد الفطر",
            "عن أبي سعيد الخدري رضي الله عنه: «أَنَّ رَسُولَ اللَّهِ ﷺ نَهَى عَنْ صِيَامِ يَوْمَيْنِ: يَوْمِ الْفِطْرِ، وَيَوْمِ النَّحْرِ».\n— متفق عليه: البخاري (1991)، مسلم (827)، واللفظ لمسلم. [صحيح]",
            "يوم فرح وشكر لله على إتمام الصيام؛ يحرم صومه، وتُخرج زكاة الفطر قبل صلاة العيد."
        ),
        "six" to Fadl(
            "ستة أيام من شوال",
            "عن أبي أيوب الأنصاري رضي الله عنه أن رسول الله ﷺ قال: «مَنْ صَامَ رَمَضَانَ ثُمَّ أَتْبَعَهُ سِتًّا مِنْ شَوَّالٍ كَانَ كَصِيَامِ الدَّهْرِ».\n— رواه مسلم (1164). [صحيح]",
            "رمضان بعشرة أشهر، والست بشهرين، فيكون أجر صيام سنة كاملة."
        ),
        "dhul" to Fadl(
            "عشر ذي الحجة",
            "عن ابن عباس رضي الله عنهما قال: قال رسول الله ﷺ: «مَا مِنْ أَيَّامٍ الْعَمَلُ الصَّالِحُ فِيهِنَّ أَحَبُّ إِلَى اللَّهِ مِنْ هَذِهِ الْأَيَّامِ الْعَشْرِ»، فقالوا: يا رسول الله، ولا الجهاد في سبيل الله؟ فقال: «وَلَا الْجِهَادُ فِي سَبِيلِ اللَّهِ، إِلَّا رَجُلٌ خَرَجَ بِنَفْسِهِ وَمَالِهِ فَلَمْ يَرْجِعْ مِنْ ذَلِكَ بِشَيْءٍ».\n— رواه الترمذي (757)، وأصله في البخاري (969). [صحيح]",
            "أفضل أيام الدنيا؛ يُستحب فيها الإكثار من التكبير والتهليل والصيام والصدقة."
        ),
        "arafa" to Fadl(
            "صيام يوم عرفة (9 ذي الحجة)",
            "عن أبي قتادة الأنصاري رضي الله عنه أن رسول الله ﷺ قال: «صِيَامُ يَوْمِ عَرَفَةَ أَحْتَسِبُ عَلَى اللَّهِ أَنْ يُكَفِّرَ السَّنَةَ الَّتِي قَبْلَهُ وَالسَّنَةَ الَّتِي بَعْدَهُ، وَصِيَامُ يَوْمِ عَاشُورَاءَ أَحْتَسِبُ عَلَى اللَّهِ أَنْ يُكَفِّرَ السَّنَةَ الَّتِي قَبْلَهُ».\n— رواه مسلم (1162). [صحيح]",
            "تكفير ذنوب سنتين لغير الحاج، وهو يوم يكثر فيه العتق من النار."
        ),
        "adha" to Fadl(
            "عيد الأضحى (يوم النحر)",
            "عن عبد الله بن قُرط رضي الله عنه عن النبي ﷺ قال: «إِنَّ أَعْظَمَ الْأَيَّامِ عِنْدَ اللَّهِ تَبَارَكَ وَتَعَالَى يَوْمُ النَّحْرِ، ثُمَّ يَوْمُ الْقَرِّ».\n— رواه أبو داود (1765)، وصححه الألباني. [صحيح]",
            "يوم الأضحية والتقرب إلى الله، يحرم صومه وصوم أيام التشريق بعده. ويوم القَرّ هو الحادي عشر من ذي الحجة."
        ),
        "shaban" to Fadl(
            "شهر شعبان",
            "عن أسامة بن زيد رضي الله عنهما قال: قلت: يا رسول الله، لم أرك تصوم شهراً من الشهور ما تصوم من شعبان، قال: «ذَلِكَ شَهْرٌ يَغْفُلُ النَّاسُ عَنْهُ بَيْنَ رَجَبٍ وَرَمَضَانَ، وَهُوَ شَهْرٌ تُرْفَعُ فِيهِ الْأَعْمَالُ إِلَى رَبِّ الْعَالَمِينَ، فَأُحِبُّ أَنْ يُرْفَعَ عَمَلِي وَأَنَا صَائِمٌ».\n— رواه النسائي (2357). [حسن]",
            "كان النبي ﷺ يكثر فيه الصيام، وهو استعداد لرمضان."
        ),
        "mt" to Fadl(
            "صيام الاثنين والخميس",
            "عن أبي هريرة رضي الله عنه أن رسول الله ﷺ قال: «تُعْرَضُ الْأَعْمَالُ يَوْمَ الِاثْنَيْنِ وَالْخَمِيسِ، فَأُحِبُّ أَنْ يُعْرَضَ عَمَلِي وَأَنَا صَائِمٌ».\n— رواه الترمذي (747) وقال: حسن، وصححه الألباني. [صحيح]",
            "تُرفع فيهما الأعمال إلى الله، والاثنين يوم وُلد فيه النبي ﷺ كما في صحيح مسلم (1162)."
        ),
        "haram" to Fadl(
            "الأشهر الحرم",
            "﴿إِنَّ عِدَّةَ الشُّهُورِ عِندَ اللَّهِ اثْنَا عَشَرَ شَهْرًا فِي كِتَابِ اللَّهِ يَوْمَ خَلَقَ السَّمَاوَاتِ وَالْأَرْضَ مِنْهَا أَرْبَعَةٌ حُرُمٌ ۚ ذَٰلِكَ الدِّينُ الْقَيِّمُ ۚ فَلَا تَظْلِمُوا فِيهِنَّ أَنفُسَكُمْ ۚ وَقَاتِلُوا الْمُشْرِكِينَ كَافَّةً كَمَا يُقَاتِلُونَكُمْ كَافَّةً ۚ وَاعْلَمُوا أَنَّ اللَّهَ مَعَ الْمُتَّقِينَ﴾\n— سورة التوبة: 36",
            "الذنب فيهن أعظم والعمل الصالح والأجر أعظم، كما قال ابن عباس رضي الله عنهما."
        ),
    )

    const val AYAH_AR = "﴿ إِنَّ عِدَّةَ الشُّهُورِ عِندَ اللَّهِ اثْنَا عَشَرَ شَهْرًا فِي كِتَابِ اللَّهِ يَوْمَ خَلَقَ السَّمَاوَاتِ وَالْأَرْضَ مِنْهَا أَرْبَعَةٌ حُرُمٌ ۚ ذَٰلِكَ الدِّينُ الْقَيِّمُ ۚ فَلَا تَظْلِمُوا فِيهِنَّ أَنفُسَكُمْ ۚ وَقَاتِلُوا الْمُشْرِكِينَ كَافَّةً كَمَا يُقَاتِلُونَكُمْ كَافَّةً ۚ وَاعْلَمُوا أَنَّ اللَّهَ مَعَ الْمُتَّقِينَ ﴾\n[التوبة: 36]"
    const val IBN_ABBAS_AR = "قال ابن عباس رضي الله عنهما في قوله تعالى ﴿فَلَا تَظْلِمُوا فِيهِنَّ أَنفُسَكُمْ﴾: في كلهن، ثم اختص من ذلك أربعة أشهر فجعلهن حراماً، وعظّم حرماتهن، وجعل الذنب فيهن أعظم، والعمل الصالح والأجر أعظم. (تفسير الطبري، وذكره ابن كثير)"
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
            "'Abdullah bin 'Amr reported: The Messenger of Allah ﷺ said, “Observing fasting on three days of every month is equivalent to fasting the whole time.”\n— Agreed upon: al-Bukhari 1979, Muslim 1159. [Sahih]\n\nAbu Dharr narrated: The Messenger of Allah ﷺ said, “O Abu Dharr! When you fast three days out of a month, then fast the thirteenth, fourteenth, and fifteenth.”\n— Jami' at-Tirmidhi 761, an-Nasa'i 2424. [Hasan]",
            "Each good deed is rewarded tenfold, so three days equal the reward of fasting the whole month; whoever keeps it up is as if he fasted all his life. They are called “white” because their nights are lit by the full moon."),
        "ash" to Fadl("Fasting 'Ashura (10 Muharram)",
            "Abu Qatadah al-Ansari reported that the Messenger of Allah ﷺ said: “…and I seek from Allah that fasting on the day of 'Ashura may atone for the sins of the preceding year.”\n— Sahih Muslim 1162. [Sahih]",
            "Expiation of a whole year's sins. It is the day Allah saved Musa (Moses) and his people from Pharaoh."),
        "tas" to Fadl("Fasting Tasu'a (9 Muharram)",
            "'Abdullah bin 'Abbas reported that the Messenger of Allah ﷺ said: “If I live till the next (year), I would definitely observe fast on the 9th.”\n— Sahih Muslim 1134. [Sahih]",
            "It is Sunnah to fast it together with 'Ashura, following the Prophet ﷺ and differing from the People of the Book."),
        "muh" to Fadl("Allah's month of Muharram & the New Year",
            "Abu Hurairah reported that the Messenger of Allah ﷺ said: “The most excellent fast after Ramadan is Allah's month al-Muharram, and the most excellent prayer after what is prescribed is prayer during the night.”\n— Sahih Muslim 1163. [Sahih]",
            "The best month for voluntary fasting after Ramadan, and one of the sacred months: a chance to begin the year with repentance and obedience."),
        "ram" to Fadl("The month of Ramadan",
            "Abu Hurairah narrated that Allah's Messenger ﷺ said: “Whoever observes fasts during the month of Ramadan out of sincere faith, and hoping to attain Allah's rewards, then all his past sins will be forgiven.”\n— Agreed upon: al-Bukhari 38, Muslim 760. [Sahih]",
            "Forgiveness of sins; the Qur'an was revealed in it, the gates of Paradise are opened and the gates of Hell are closed."),
        "last" to Fadl("The last ten nights of Ramadan",
            "'Aishah narrated that Allah's Messenger ﷺ said: “Search for the Night of Qadr in the odd nights of the last ten days of Ramadan.”\n— Sahih al-Bukhari 2017. [Sahih]",
            "Laylat al-Qadr is among them, better than a thousand months. The Prophet ﷺ strove hardest in them and observed i'tikaf."),
        "fitr" to Fadl("Eid al-Fitr",
            "Abu Sa'id al-Khudri reported that the Messenger of Allah ﷺ forbade to observe fast on two days: the day of Fitr and the day of Sacrifice ('Id al-Adha).\n— Agreed upon: al-Bukhari 1991, Muslim 827. [Sahih]",
            "A day of joy and gratitude for completing the fast; fasting on it is forbidden, and Zakat al-Fitr is given before the Eid prayer."),
        "six" to Fadl("Six days of Shawwal",
            "Abu Ayyub al-Ansari reported Allah's Messenger ﷺ as saying: “He who observed the fast of Ramadan and then followed it with six (fasts) of Shawwal, it would be as if he fasted perpetually.”\n— Sahih Muslim 1164. [Sahih]",
            "Ramadan counts as ten months and the six days as two months: the reward of a full year."),
        "dhul" to Fadl("The first ten days of Dhu al-Hijjah",
            "Ibn 'Abbas narrated that the Messenger of Allah ﷺ said: “There are no days in which righteous deeds are more beloved to Allah than those ten days.” They said: “O Messenger of Allah! Not even Jihad in Allah's Cause?” He said: “Not even Jihad in Allah's Cause, unless a man were to go out with his self and his wealth and not return from that with anything.”\n— Jami' at-Tirmidhi 757; its origin is in al-Bukhari 969. [Sahih]",
            "The best days of this world: increase in takbir, tahlil, fasting and charity."),
        "arafa" to Fadl("Fasting the Day of 'Arafah (9 Dhu al-Hijjah)",
            "Abu Qatadah al-Ansari reported that the Messenger of Allah ﷺ said: “I seek from Allah that fasting on the day of 'Arafah may atone for the sins of the preceding and the coming years, and I seek from Allah that fasting on the day of 'Ashura may atone for the sins of the preceding year.”\n— Sahih Muslim 1162. [Sahih]",
            "Expiation of two years' sins for those not performing Hajj; a day on which many are freed from the Fire."),
        "adha" to Fadl("Eid al-Adha (Day of Sacrifice)",
            "'Abdullah ibn Qurt narrated that the Prophet ﷺ said: “The greatest day in Allah's sight is the day of sacrifice, and next the day of resting (Yawm al-Qarr).”\n— Sunan Abi Dawud 1765, graded Sahih by al-Albani. [Sahih]",
            "The day of the udhiyah (sacrifice) and drawing near to Allah; fasting on it and the days of Tashriq is forbidden. Yawm al-Qarr is the 11th of Dhu al-Hijjah."),
        "shaban" to Fadl("The month of Sha'ban",
            "Usamah bin Zaid said: “I said: 'O Messenger of Allah, I do not see you fasting any month as much as Sha'ban.' He said: 'That is a month to which people do not pay much attention, between Rajab and Ramadan. It is a month in which the deeds are taken up to the Lord of the worlds, and I like that my deeds be taken up when I am fasting.'”\n— Sunan an-Nasa'i 2357. [Hasan]",
            "The Prophet ﷺ used to fast much of it; it is a preparation for Ramadan."),
        "mt" to Fadl("Fasting Mondays and Thursdays",
            "Abu Hurairah narrated that the Messenger of Allah ﷺ said: “Deeds are presented on Monday and Thursday, and I love that my deeds be presented while I am fasting.”\n— Jami' at-Tirmidhi 747 (Hasan per at-Tirmidhi; Sahih per al-Albani).",
            "Deeds are raised to Allah on these days, and Monday is the day the Prophet ﷺ was born (Sahih Muslim 1162)."),
        "haram" to Fadl("The Sacred Months",
            "“Indeed, the number of months with Allah is twelve [lunar] months in the register of Allah [from] the day He created the heavens and the earth; of these, four are sacred. That is the correct religion, so do not wrong yourselves during them. And fight against the disbelievers collectively as they fight against you collectively. And know that Allah is with the righteous [who fear Him].”\n— Qur'an, at-Tawbah 9:36 (Sahih International)",
            "Sin in them is graver, and righteous deeds and their reward are greater, as Ibn 'Abbas (may Allah be pleased with him) said."),
    )

    val INFO: Map<String, Fadl> get() =
        if (Lang.en) EN.mapValues { (k, v) -> v.copy(original = INFO_AR[k]?.hadith ?: "") } else INFO_AR

    val AYAH get() = if (Lang.en)
        "“Indeed, the number of months with Allah is twelve [lunar] months in the register of Allah [from] the day He created the heavens and the earth; of these, four are sacred. That is the correct religion, so do not wrong yourselves during them. And fight against the disbelievers collectively as they fight against you collectively. And know that Allah is with the righteous [who fear Him].”\n[At-Tawbah 9:36 — Sahih International]"
    else AYAH_AR
    val AYAH_ORIGINAL get() = if (Lang.en) AYAH_AR else ""

    val IBN_ABBAS get() = t(IBN_ABBAS_AR,
        "Ibn 'Abbas (may Allah be pleased with him) said about “so do not wrong yourselves during them”: (this applies) in all of them; then He singled out four months, made them sacred, magnified their sanctity, and made sin in them graver, and righteous deeds and their reward greater. (Tafsir at-Tabari; cited by Ibn Kathir)")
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
        val d = Adhkar.random()
        return if (Lang.en) "${d.ar}\n${d.en}" else d.ar
    }\n${DHIKR_EN[i]}" else "${DHIKR[i]}"
    }
}
