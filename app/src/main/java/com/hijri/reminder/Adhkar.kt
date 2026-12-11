package com.hijri.reminder

/** ذكر/دعاء مع مصدره ودرجته. count = العدد المسنون إن وُجد (0 = بلا عدد) */
data class Dhikr(val ar: String, val en: String, val srcAr: String, val srcEn: String, val count: Int = 0)

enum class DhikrCat(val ar: String, val en: String) {
    TASBIH("تسبيحات", "Glorification"), ISTIGHFAR("استغفار", "Seeking forgiveness"), DUA("أدعية", "Supplications");
    val title get() = t(ar, en)
}

object Adhkar {
    val ALL: Map<DhikrCat, List<Dhikr>> = linkedMapOf(
        DhikrCat.TASBIH to listOf(
            Dhikr("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                "Glory be to Allah and praise be to Him.",
                "«مَنْ قَالَ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، فِي يَوْمٍ مِائَةَ مَرَّةٍ، حُطَّتْ خَطَايَاهُ وَإِنْ كَانَتْ مِثْلَ زَبَدِ الْبَحْرِ» — متفق عليه: البخاري (6405)، مسلم (2691)",
                "Whoever says it 100 times a day, his sins are wiped away even if they were like the foam of the sea. — al-Bukhari 6405, Muslim 2691", 100),
            Dhikr("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                "Glory be to Allah and praise be to Him; glory be to Allah, the Most Great.",
                "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ» — متفق عليه: البخاري (6406)، مسلم (2694)",
                "Two words light on the tongue, heavy on the Scale, beloved to the Most Merciful. — al-Bukhari 6406, Muslim 2694"),
            Dhikr("سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ",
                "Glory be to Allah, praise be to Allah, none has the right to be worshipped but Allah, and Allah is the Greatest.",
                "«أَحَبُّ الْكَلَامِ إِلَى اللَّهِ أَرْبَعٌ...» — رواه مسلم (2137)",
                "The most beloved words to Allah are four. — Sahih Muslim 2137"),
            Dhikr("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ",
                "Glory be to Allah and praise be to Him, as many as His creation, as much as pleases Him, as heavy as His Throne, and as much as the ink of His words.",
                "قالها النبي ﷺ لجويرية رضي الله عنها وأخبر أنها ترجح بما قالته من الصبح إلى الضحى — رواه مسلم (2726)",
                "Taught by the Prophet ﷺ to Juwayriyah; it outweighs hours of dhikr. — Sahih Muslim 2726", 3),
            Dhikr("لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                "None has the right to be worshipped but Allah alone, without partner. His is the dominion and His is the praise, and He is over all things competent.",
                "من قالها في يوم مائة مرة كانت له عدل عشر رقاب، وكُتبت له مائة حسنة، ومُحيت عنه مائة سيئة، وكانت له حرزاً من الشيطان — متفق عليه: البخاري (3293)، مسلم (2691)",
                "100 times a day: like freeing ten slaves, 100 good deeds written, 100 sins erased, and protection from Satan. — al-Bukhari 3293, Muslim 2691", 100),
            Dhikr("لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
                "There is no might nor power except with Allah.",
                "«كَنْزٌ مِنْ كُنُوزِ الْجَنَّةِ» — متفق عليه: البخاري (4205)، مسلم (2704)",
                "A treasure from the treasures of Paradise. — al-Bukhari 4205, Muslim 2704"),
            Dhikr("سُبْحَانَ اللَّهِ الْعَظِيمِ وَبِحَمْدِهِ",
                "Glory is to Allah, the Magnificent, and with His praise.",
                "«مَنْ قَالَ: سُبْحَانَ اللَّهِ الْعَظِيمِ وَبِحَمْدِهِ، غُرِسَتْ لَهُ نَخْلَةٌ فِي الْجَنَّةِ» — رواه الترمذي (3464)، صححه الألباني وضعّف إسناده بعض المحققين",
                "A date-palm is planted for him in Paradise. — Jami' at-Tirmidhi 3464 (graded Sahih by al-Albani; some graded its chain weak)"),
        ),
        DhikrCat.ISTIGHFAR to listOf(
            Dhikr("اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
                "O Allah, You are my Lord; none has the right to be worshipped but You. You created me and I am Your servant, and I abide by Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favour upon me and I acknowledge my sin, so forgive me, for none forgives sins but You.",
                "سيّد الاستغفار: من قاله موقناً به فمات من يومه أو ليلته دخل الجنة — رواه البخاري (6306)",
                "The master of seeking forgiveness: whoever says it with conviction and dies that day or night enters Paradise. — Sahih al-Bukhari 6306"),
            Dhikr("أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
                "I seek Allah's forgiveness and repent to Him.",
                "قال ﷺ: «وَاللَّهِ إِنِّي لَأَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ فِي الْيَوْمِ أَكْثَرَ مِنْ سَبْعِينَ مَرَّةً» — رواه البخاري (6307)",
                "“By Allah, I seek Allah's forgiveness and repent to Him more than seventy times a day.” — Sahih al-Bukhari 6307", 100),
            Dhikr("رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ، إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ",
                "My Lord, forgive me and accept my repentance; You are the Accepter of repentance, the Merciful.",
                "قال ابن عمر: كنا نعدّ لرسول الله ﷺ في المجلس الواحد مائة مرة — رواه أبو داود (1516)، صححه الألباني",
                "Ibn 'Umar: we counted the Prophet ﷺ saying it 100 times in a single sitting. — Sunan Abi Dawud 1516 (Sahih per al-Albani)", 100),
            Dhikr("اللَّهُمَّ إِنِّي ظَلَمْتُ نَفْسِي ظُلْمًا كَثِيرًا، وَلَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ، فَاغْفِرْ لِي مَغْفِرَةً مِنْ عِنْدِكَ، وَارْحَمْنِي، إِنَّكَ أَنْتَ الْغَفُورُ الرَّحِيمُ",
                "O Allah, I have greatly wronged myself, and none forgives sins but You; so grant me forgiveness from You and have mercy on me. You are the Forgiving, the Merciful.",
                "علّمه النبي ﷺ أبا بكر رضي الله عنه ليدعو به في صلاته — متفق عليه: البخاري (834)، مسلم (2705)",
                "Taught by the Prophet ﷺ to Abu Bakr to say in his prayer. — al-Bukhari 834, Muslim 2705"),
        ),
        DhikrCat.DUA to listOf(
            Dhikr("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً، وَفِي الْآخِرَةِ حَسَنَةً، وَقِنَا عَذَابَ النَّارِ",
                "Our Lord, give us good in this world and good in the Hereafter, and protect us from the punishment of the Fire.",
                "البقرة: 201 — وكان أكثر دعاء النبي ﷺ، رواه البخاري (6389)",
                "Qur'an 2:201 — the supplication the Prophet ﷺ made most often. — Sahih al-Bukhari 6389"),
            Dhikr("اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي",
                "O Allah, You are Pardoning and You love pardon, so pardon me.",
                "علّمه النبي ﷺ عائشة رضي الله عنها لليلة القدر — رواه الترمذي (3513) وقال: حسن صحيح",
                "Taught to 'Aishah for Laylat al-Qadr. — Jami' at-Tirmidhi 3513 (Sahih)"),
            Dhikr("اللَّهُمَّ أَعِنِّي عَلَى ذِكْرِكَ، وَشُكْرِكَ، وَحُسْنِ عِبَادَتِكَ",
                "O Allah, help me in remembering You, in giving You thanks, and worshipping You well.",
                "أوصى به النبي ﷺ معاذاً رضي الله عنه دُبر كل صلاة — رواه أبو داود (1522)، صححه الألباني",
                "The Prophet ﷺ advised Mu'adh to say it after every prayer. — Sunan Abi Dawud 1522 (Sahih per al-Albani)"),
            Dhikr("اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى، وَالتُّقَى، وَالْعَفَافَ، وَالْغِنَى",
                "O Allah, I ask You for guidance, piety, chastity and self-sufficiency.",
                "من دعاء النبي ﷺ — رواه مسلم (2721)",
                "From the Prophet's supplications ﷺ. — Sahih Muslim 2721"),
            Dhikr("يَا مُقَلِّبَ الْقُلُوبِ، ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
                "O Turner of hearts, keep my heart firm upon Your religion.",
                "كان النبي ﷺ يُكثر أن يقوله — رواه الترمذي (2140)، صححه الألباني",
                "The Prophet ﷺ said it often. — Jami' at-Tirmidhi 2140 (Sahih per al-Albani)"),
            Dhikr("لَا إِلَهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ",
                "There is no deity except You; glory be to You; indeed I have been of the wrongdoers.",
                "الأنبياء: 87 — دعوة ذي النون، لم يدعُ بها مسلم في شيء قط إلا استجاب الله له، رواه الترمذي (3505)",
                "Qur'an 21:87 — the supplication of Yunus; no Muslim calls with it except that Allah answers him. — Jami' at-Tirmidhi 3505"),
            Dhikr("حَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ، عَلَيْهِ تَوَكَّلْتُ، وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ",
                "Allah is sufficient for me; there is no deity except Him. Upon Him I rely, and He is the Lord of the Great Throne.",
                "التوبة: 129",
                "Qur'an 9:129"),
        ),
    )

    fun random(): Dhikr = ALL.values.flatten().random()
}
