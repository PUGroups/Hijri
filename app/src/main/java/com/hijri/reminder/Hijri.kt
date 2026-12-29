package com.hijri.reminder

import android.icu.util.IslamicCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

/** اللغة الحالية: تُضبط من الإعدادات */
object Lang {
    @Volatile var en = false
    fun load(p: Prefs) { en = p.lang == "en" }
    val locale: Locale get() = if (en) Locale.ENGLISH else Locale.forLanguageTag("ar")
}
fun t(ar: String, en: String) = if (Lang.en) en else ar

data class HDate(val day: Int, val month: Int, val year: Int) {
    override fun toString() = if (Lang.en) "$day ${HijriEngine.month(month)} $year AH"
    else "$day ${HijriEngine.month(month)} $year هـ"
}

enum class Cat(val ar: String, val en: String) {
    BIG("المناسبات الكبرى", "Major occasions"), FAST("أيام الصيام المستحبة", "Recommended fasting days"),
    WHITE("الأيام البيض", "The White Days"), MONTHU("الاثنين والخميس", "Mondays & Thursdays");
    val title get() = t(ar, en)
}

data class Event(val date: LocalDate, val cat: Cat, val ar: String, val en: String, val key: String) {
    val name get() = t(ar, en)
}

object HijriEngine {
    val MONTHS = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    val MONTHS_EN = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Ula", "Jumada al-Akhirah",
        "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'dah", "Dhu al-Hijjah"
    )
    val SACRED = setOf(1, 7, 11, 12)
    fun month(m: Int) = if (Lang.en) MONTHS_EN[m - 1] else MONTHS[m - 1]

    /* ذاكرة مؤقتة: حساب التاريخ الهجري عبر ICU مكلف، فنحسب كل يوم مرة واحدة فقط */
    private val cal by lazy {
        IslamicCalendar().apply { calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA }
    }
    private val hCache = HashMap<Long, HDate>()
    private val eCache = HashMap<Long, List<Event>>()
    private val uCache = HashMap<String, List<Event>>()

    fun hijri(date: LocalDate, adj: Int = 0): HDate {
        val d = date.plusDays(adj.toLong())
        val k = d.toEpochDay()
        synchronized(hCache) {
            hCache[k]?.let { return it }
            cal.time = Date.from(d.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant())
            val h = HDate(cal.get(IslamicCalendar.DAY_OF_MONTH), cal.get(IslamicCalendar.MONTH) + 1, cal.get(IslamicCalendar.YEAR))
            hCache[k] = h
            return h
        }
    }

    fun eventsOn(date: LocalDate, adj: Int): List<Event> {
        val k = date.toEpochDay() * 10 + (adj + 5)
        synchronized(eCache) { eCache[k]?.let { return it } }
        val r = computeEvents(date, adj)
        synchronized(eCache) { eCache[k] = r }
        return r
    }

    private fun computeEvents(date: LocalDate, adj: Int): List<Event> {
        val h = hijri(date, adj)
        val (d, m) = h.day to h.month
        val out = mutableListOf<Event>()
        fun add(c: Cat, ar: String, en: String, k: String) = out.add(Event(date, c, ar, en, k))

        if (m == 1 && d == 1) add(Cat.BIG, "رأس السنة الهجرية", "Islamic New Year", "muh")
        if (m == 1 && d == 9) add(Cat.FAST, "صيام تاسوعاء", "Fasting Tasu'a", "tas")
        if (m == 1 && d == 10) add(Cat.FAST, "صيام عاشوراء", "Fasting 'Ashura", "ash")
        if (m == 8 && d == 1) add(Cat.BIG, "بداية شهر شعبان", "Start of Sha'ban", "shaban")
        if (m == 9 && d == 1) add(Cat.BIG, "بداية شهر رمضان", "Start of Ramadan", "ram")
        if (m == 9 && d == 21) add(Cat.BIG, "بداية العشر الأواخر", "Last ten nights begin", "last")
        if (m == 10 && d == 1) add(Cat.BIG, "عيد الفطر", "Eid al-Fitr", "fitr")
        if (m == 10 && d == 2) add(Cat.FAST, "بداية صيام ست من شوال", "Six days of Shawwal begin", "six")
        if (m == 12 && d == 1) add(Cat.BIG, "بداية عشر ذي الحجة", "First ten days of Dhu al-Hijjah", "dhul")
        if (m == 12 && d == 9) add(Cat.FAST, "صيام يوم عرفة", "Fasting the Day of 'Arafah", "arafa")
        if (m == 12 && d == 10) add(Cat.BIG, "عيد الأضحى", "Eid al-Adha", "adha")
        if (d == 1 && m in SACRED)
            add(Cat.BIG, "بداية شهر ${MONTHS[m - 1]} (من الأشهر الحرم)", "Start of ${MONTHS_EN[m - 1]} (a sacred month)", "haram")
        if (d in 13..15 && m != 9 && !(m == 12 && d == 13))
            add(Cat.WHITE, "الأيام البيض ($d)", "White Day ($d)", "white")
        val w = date.dayOfWeek
        val forbidden = (m == 10 && d == 1) || (m == 12 && d in 10..13)
        if ((w == DayOfWeek.MONDAY || w == DayOfWeek.THURSDAY) && m != 9 && !forbidden) {
            val mon = w == DayOfWeek.MONDAY
            add(Cat.MONTHU, if (mon) "صيام الاثنين" else "صيام الخميس", if (mon) "Monday fast" else "Thursday fast", "mt")
        }
        return out
    }

    fun upcoming(from: LocalDate, days: Int, adj: Int, enabled: Set<Cat>): List<Event> {
        val k = "$from|$days|$adj|${enabled.sorted()}"
        synchronized(uCache) { uCache[k]?.let { return it } }
        val r = (0 until days).flatMap { eventsOn(from.plusDays(it.toLong()), adj) }.filter { it.cat in enabled }
        synchronized(uCache) { if (uCache.size > 20) uCache.clear(); uCache[k] = r }
        return r
    }

    /** يُستدعى عند فتح التطبيق في الخلفية لتجهيز الذاكرة المؤقتة */
    fun warmUp(adj: Int, enabled: Set<Cat>) { upcoming(LocalDate.now(), 400, adj, enabled) }
}
