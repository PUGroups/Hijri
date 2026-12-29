package com.hijri.reminder

import android.content.Context
import java.time.LocalDate

/**
 * التسجيلات الصوتية للتذكيرات.
 * الملفات في res/raw باسم: v_ar_<المفتاح>.mp3 للعربية، و v_en_<المفتاح>.mp3 للإنجليزية.
 * إن لم يوجد تسجيل إنجليزي لمفتاح ما يُستعمل العربي.
 *
 * المفاتيح:
 *  الصلاة:       prayer_fajr, prayer_dhuhr, prayer_asr, prayer_maghrib, prayer_isha
 *  الأذكار:      adhkar_morning, adhkar_evening, dhikr_time, benefit_today (فائدة اليوم)
 *  غداً:          ev_muh, ev_tas, ev_ash, ev_shaban, ev_ram, ev_last, ev_fitr, ev_six,
 *                 ev_dhul, ev_arafa, ev_adha, ev_white, ev_mon, ev_thu
 *  الأشهر الحرم: haram_1, haram_7, haram_11, haram_12
 *  الجمعة ورمضان والليل: kahf, jumua_hour, sadaqah, suhoor, iftar, witr_nights, zakat_fitr, qada, third1, third2, midnight, qiyam
 *  مناسباتي: personal
 *  قبل بشهر/20:  near30_<x>, near20_<x>  حيث x: ram, fitr, dhul, arafa, adha, ash, muh, rajab, qaada, hijja
 */
object Voice {
    private val PRAYERS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    fun prayer(i: Int) = "prayer_" + PRAYERS[i]

    /** معرّف المورد للمفتاح حسب لغة التطبيق، أو null إن لم يوجد */
    fun res(ctx: Context, key: String): Int? {
        val r = ctx.resources; val pkg = ctx.packageName
        if (Lang.en) r.getIdentifier("v_en_$key", "raw", pkg).takeIf { it != 0 }?.let { return it }
        return r.getIdentifier("v_ar_$key", "raw", pkg).takeIf { it != 0 }
    }

    /** مفتاح صوت مناسبة الغد */
    fun forEvent(e: Event): String? = when (e.key) {
        "muh", "tas", "ash", "shaban", "ram", "last", "fitr", "six", "dhul", "arafa", "adha", "white" -> "ev_" + e.key
        "mt" -> if (e.date.dayOfWeek == java.time.DayOfWeek.MONDAY) "ev_mon" else "ev_thu"
        "haram" -> null // يُعالج بالشهر في forSacred
        else -> null
    }

    fun forSacred(month: Int): String? = if (month in HijriEngine.SACRED) "haram_$month" else null

    /* ---------- التذكير قبل المناسبات بشهر وبعشرين يوماً ---------- */
    data class Near(val key: String, val ar: String, val en: String)

    /** المناسبات التي يُذكَّر بها قبلها، حسب تاريخها الهجري (شهر، يوم) */
    private val NEAR = listOf(
        Triple(9 to 1, "ram", "رمضان المبارك" to "Ramadan"),
        Triple(10 to 1, "fitr", "عيد الفطر" to "Eid al-Fitr"),
        Triple(12 to 1, "dhul", "عشر ذي الحجة" to "the ten days of Dhu al-Hijjah"),
        Triple(12 to 9, "arafa", "يوم عرفة" to "the Day of 'Arafah"),
        Triple(12 to 10, "adha", "عيد الأضحى" to "Eid al-Adha"),
        Triple(1 to 10, "ash", "عاشوراء" to "'Ashura"),
        Triple(1 to 1, "muh", "شهر محرّم، من الأشهر الحُرُم" to "Muharram, a sacred month"),
        Triple(7 to 1, "rajab", "شهر رجب، من الأشهر الحُرُم" to "Rajab, a sacred month"),
        Triple(11 to 1, "qaada", "شهر ذي القِعدة، من الأشهر الحُرُم" to "Dhu al-Qa'dah, a sacred month"),
    )

    /** ما يقترب بعد 30 أو 20 يوماً من اليوم */
    fun nearOn(today: LocalDate, adj: Int): List<Near> {
        val out = mutableListOf<Near>()
        for (days in listOf(30, 20)) {
            val h = HijriEngine.hijri(today.plusDays(days.toLong()), adj)
            NEAR.filter { it.first == (h.month to h.day) }.forEach { (_, k, names) ->
                val key = "near${days}_$k"
                val ar = if (days == 30) "بَقِيَ شهرٌ على ${names.first}" else "بَقِيَ عشرون يوماً على ${names.first}"
                val en = if (days == 30) "One month left until ${names.second}" else "20 days left until ${names.second}"
                out += Near(key, ar, en)
            }
            // ذو الحجة شهر حرام: «عشر ذي الحجة» تبدأ مع دخوله، فصوته الخاص بالشهر الحرام
            if (h.month == 12 && h.day == 1) out += Near("near${days}_hijja",
                if (days == 30) "بَقِيَ شهرٌ على شهر ذي الحجة، من الأشهر الحُرُم" else "بَقِيَ عشرون يوماً على شهر ذي الحجة، من الأشهر الحُرُم",
                if (days == 30) "One month left until Dhu al-Hijjah, a sacred month" else "20 days left until Dhu al-Hijjah, a sacred month")
        }
        return out
    }
}
