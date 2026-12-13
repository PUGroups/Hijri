package com.hijri.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDateTime
import java.time.ZoneId

/** ذكر من أذكار الصباح/المساء. eveningAr = نص المساء إن اختلف. when: 0 كلاهما، 1 صباح فقط، 2 مساء فقط */
data class MDhikr(
    val ar: String, val en: String, val srcAr: String, val srcEn: String,
    val count: Int = 1, val eveningAr: String? = null, val eveningEn: String? = null, val `when`: Int = 0
) {
    fun text(evening: Boolean) = if (evening && eveningAr != null) eveningAr else ar
    fun meaning(evening: Boolean) = if (evening && eveningEn != null) eveningEn else en
}

object MorningEvening {
    private const val BASMALA = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ\n"

    val LIST = listOf(
        MDhikr(
            "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ",
            "Allah – there is no deity except Him, the Ever-Living, the Sustainer of [all] existence. Neither drowsiness overtakes Him nor sleep. To Him belongs whatever is in the heavens and whatever is on the earth. Who is it that can intercede with Him except by His permission? He knows what is [presently] before them and what will be after them, and they encompass not a thing of His knowledge except for what He wills. His Kursi extends over the heavens and the earth, and their preservation tires Him not. And He is the Most High, the Most Great. (Sahih International)",
            "آية الكرسي (البقرة: 255) — من قالها حين يصبح أُجير من الجن حتى يمسي، ومن قالها حين يمسي أُجير حتى يصبح. رواه النسائي في الكبرى والحاكم، وصححه الألباني.",
            "Ayat al-Kursi (2:255) — whoever recites it in the morning is protected from the jinn until evening, and in the evening until morning. an-Nasa'i (al-Kubra), al-Hakim; graded Sahih by al-Albani."
        ),
        MDhikr(
            BASMALA + "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ",
            "Say, “He is Allah, [who is] One, Allah, the Eternal Refuge. He neither begets nor is born, nor is there to Him any equivalent.” (Sahih International)",
            "سورة الإخلاص — مع المعوذتين ثلاث مرات صباحاً ومساءً: «تَكْفِيكَ مِنْ كُلِّ شَيْءٍ». رواه أبو داود (5082) والترمذي (3575) وقال: حسن صحيح.",
            "Al-Ikhlas — with the two Mu'awwidhat, three times morning and evening: “they will suffice you against everything.” Abu Dawud 5082, at-Tirmidhi 3575 (Hasan Sahih).", 3
        ),
        MDhikr(
            BASMALA + "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ۝ مِن شَرِّ مَا خَلَقَ ۝ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ۝ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ۝ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ",
            "Say, “I seek refuge in the Lord of daybreak from the evil of that which He created, and from the evil of darkness when it settles, and from the evil of the blowers in knots, and from the evil of an envier when he envies.” (Sahih International)",
            "سورة الفلق — ثلاث مرات (أبو داود 5082، الترمذي 3575).",
            "Al-Falaq — three times (Abu Dawud 5082, at-Tirmidhi 3575).", 3
        ),
        MDhikr(
            BASMALA + "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ۝ مَلِكِ النَّاسِ ۝ إِلَٰهِ النَّاسِ ۝ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ۝ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ۝ مِنَ الْجِنَّةِ وَالنَّاسِ",
            "Say, “I seek refuge in the Lord of mankind, the Sovereign of mankind, the God of mankind, from the evil of the retreating whisperer – who whispers [evil] into the breasts of mankind – from among the jinn and mankind.” (Sahih International)",
            "سورة الناس — ثلاث مرات (أبو داود 5082، الترمذي 3575).",
            "An-Nas — three times (Abu Dawud 5082, at-Tirmidhi 3575).", 3
        ),
        MDhikr(
            "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
            "We have entered the morning and the dominion belongs to Allah; praise be to Allah. None has the right to be worshipped but Allah alone, without partner; His is the dominion and His is the praise, and He is over all things competent. My Lord, I ask You for the good of this day and the good after it, and I seek refuge in You from the evil of this day and the evil after it. My Lord, I seek refuge in You from laziness and the misery of old age; my Lord, I seek refuge in You from punishment in the Fire and punishment in the grave.",
            "رواه مسلم (2723).", "Sahih Muslim 2723.", 1,
            "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ",
            "We have entered the evening and the dominion belongs to Allah; praise be to Allah. None has the right to be worshipped but Allah alone, without partner; His is the dominion and His is the praise, and He is over all things competent. My Lord, I ask You for the good of this night and the good after it, and I seek refuge in You from the evil of this night and the evil after it. My Lord, I seek refuge in You from laziness and the misery of old age; my Lord, I seek refuge in You from punishment in the Fire and punishment in the grave."
        ),
        MDhikr(
            "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ",
            "O Allah, by You we enter the morning and by You we enter the evening, by You we live and by You we die, and to You is the resurrection.",
            "رواه الترمذي (3391) وقال: حسن، وأبو داود (5068)، وصححه الألباني.",
            "at-Tirmidhi 3391 (Hasan), Abu Dawud 5068; graded Sahih by al-Albani.", 1,
            "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ",
            "O Allah, by You we enter the evening and by You we enter the morning, by You we live and by You we die, and to You is the final return."
        ),
        MDhikr(
            "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ",
            "O Allah, You are my Lord; none has the right to be worshipped but You. You created me and I am Your servant, and I abide by Your covenant and promise as best I can. I seek refuge in You from the evil of what I have done. I acknowledge Your favour upon me and I acknowledge my sin, so forgive me, for none forgives sins but You.",
            "سيّد الاستغفار — من قاله من النهار موقناً به فمات من يومه قبل أن يمسي فهو من أهل الجنة، ومن قاله من الليل كذلك. رواه البخاري (6306).",
            "The master of seeking forgiveness — whoever says it with conviction by day and dies before evening, or by night and dies before morning, is among the people of Paradise. Sahih al-Bukhari 6306."
        ),
        MDhikr(
            "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ، وَهُوَ السَّمِيعُ الْعَلِيمُ",
            "In the name of Allah, with whose name nothing on earth or in the heavens can cause harm, and He is the All-Hearing, the All-Knowing.",
            "ثلاث مرات صباحاً ومساءً: «لَمْ يَضُرَّهُ شَيْءٌ». رواه أبو داود (5088) والترمذي (3388) وقال: حسن صحيح.",
            "Three times morning and evening: “nothing will harm him.” Abu Dawud 5088, at-Tirmidhi 3388 (Hasan Sahih).", 3
        ),
        MDhikr(
            "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي، وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ، وَمِنْ خَلْفِي، وَعَنْ يَمِينِي، وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي",
            "O Allah, I ask You for well-being in this world and the Hereafter. O Allah, I ask You for pardon and well-being in my religion, my worldly affairs, my family and my wealth. O Allah, conceal my faults and calm my fears. O Allah, guard me from before me and behind me, from my right and my left, and from above me; and I seek refuge in Your greatness from being taken unawares from beneath me.",
            "كان النبي ﷺ لا يدعهن حين يمسي وحين يصبح. رواه أبو داود (5074) وابن ماجه (3871)، وصححه الألباني.",
            "The Prophet ﷺ never left these words morning and evening. Abu Dawud 5074, Ibn Majah 3871; graded Sahih by al-Albani."
        ),
        MDhikr(
            "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ، أَصْلِحْ لِي شَأْنِي كُلَّهُ، وَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ",
            "O Ever-Living, O Sustainer, by Your mercy I seek help; set right all my affairs and do not leave me to myself even for the blink of an eye.",
            "أوصى به النبي ﷺ فاطمة رضي الله عنها أن تقوله إذا أصبحت وإذا أمست. رواه النسائي في الكبرى والحاكم، وحسّنه الألباني.",
            "The Prophet ﷺ advised Fatimah to say it morning and evening. an-Nasa'i (al-Kubra), al-Hakim; graded Hasan by al-Albani."
        ),
        MDhikr(
            "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ",
            "I seek refuge in the perfect words of Allah from the evil of what He has created.",
            "قال ﷺ لرجل لدغته عقرب: «أَمَا لَوْ قُلْتَ حِينَ أَمْسَيْتَ: أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ، لَمْ تَضُرَّكَ». رواه مسلم (2709).",
            "He ﷺ told a man stung by a scorpion: “Had you said in the evening: I seek refuge in the perfect words of Allah from the evil of what He created, it would not have harmed you.” Sahih Muslim 2709.",
            1, `when` = 2
        ),
        MDhikr(
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
            "Glory be to Allah and praise be to Him.",
            "«مَنْ قَالَ حِينَ يُصْبِحُ وَحِينَ يُمْسِي: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، مِائَةَ مَرَّةٍ، لَمْ يَأْتِ أَحَدٌ يَوْمَ الْقِيَامَةِ بِأَفْضَلَ مِمَّا جَاءَ بِهِ إِلَّا أَحَدٌ قَالَ مِثْلَ مَا قَالَ أَوْ زَادَ عَلَيْهِ». رواه مسلم (2692).",
            "Whoever says it 100 times morning and evening, none will come on the Day of Resurrection with anything better except one who said the same or more. Sahih Muslim 2692.", 100
        ),
    )

    fun forTime(evening: Boolean) = LIST.filter { it.`when` == 0 || it.`when` == (if (evening) 2 else 1) }

    /** المساء من العصر حتى الفجر */
    fun isEveningNow(ctx: Context): Boolean {
        val tm = Prayer.todayTimes(ctx); val now = java.time.LocalTime.now()
        return !now.isBefore(tm[2]) || now.isBefore(tm[0])
    }
}

/* ---------- تذكير أذكار الصباح والمساء ---------- */
object AdhkarReminder {
    const val OPEN_ADHKAR = "open_adhkar"

    /** الصباح: بعد الفجر بـ 20 دقيقة. المساء: بعد العصر بـ 30 دقيقة */
    fun scheduleNext(ctx: Context) {
        val p = Prefs(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val base = Intent(ctx, AdhkarReceiver::class.java)
        am.cancel(PendingIntent.getBroadcast(ctx, 600, base, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        if (!p.adhkarOn) return
        val now = LocalDateTime.now()
        for (off in 0..1) {
            val date = now.toLocalDate().plusDays(off.toLong())
            val tm = Prayer.todayTimes(ctx, date)
            val slots = listOf(false to date.atTime(tm[0]).plusMinutes(20), true to date.atTime(tm[2]).plusMinutes(30))
            for ((evening, at) in slots) if (at.isAfter(now)) {
                val pi = PendingIntent.getBroadcast(ctx, 600, Intent(ctx, AdhkarReceiver::class.java).putExtra("evening", evening),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
                return
            }
        }
    }

    fun notify(ctx: Context, evening: Boolean) {
        val p = Prefs(ctx); Lang.load(p)
        val title = if (evening) t("حان وقت أذكار المساء", "Time for the evening adhkar") else t("حان وقت أذكار الصباح", "Time for the morning adhkar")
        val body = t("«فَاذْكُرُونِي أَذْكُرْكُمْ» — اضغط لقراءتها مع العدّاد", "“So remember Me; I will remember you.” — tap to read with the counter")
        val open = PendingIntent.getActivity(ctx, 610, Intent(ctx, MainActivity::class.java).putExtra(OPEN_ADHKAR, if (evening) 2 else 1)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (Remind.notif(ctx)) runCatching {
            NotificationManagerCompat.from(ctx).notify(6000, NotificationCompat.Builder(ctx, Notifier.CH)
                .setSmallIcon(R.drawable.ic_notification).setColor(0xFFD4AF37.toInt())
                .setContentTitle(title).setContentText(body).setContentIntent(open).setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH).build())
        }
        if (Remind.card(ctx)) Overlay.show(ctx, title, listOf(
            Overlay.Action(t("اقرأها الآن", "Read now"), primary = true) { c ->
                c.startActivity(Intent(c, MainActivity::class.java).putExtra(OPEN_ADHKAR, if (evening) 2 else 1)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP))
                NotificationManagerCompat.from(c).cancel(6000)
            },
            Overlay.Action(t("لاحقاً", "Later")) { }
        ), voice = if (evening) "adhkar_evening" else "adhkar_morning")
    }
}

class AdhkarReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        AdhkarReminder.notify(c, i.getBooleanExtra("evening", false))
        AdhkarReminder.scheduleNext(c)
    }
}
