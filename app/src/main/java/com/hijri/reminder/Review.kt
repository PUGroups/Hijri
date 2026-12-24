package com.hijri.reminder

import android.content.Context
import android.content.Intent
import android.os.Build

enum class RType(val ar: String, val en: String) {
    AYAH("آيات", "Verses"), HADITH("أحاديث", "Hadith"), DHIKR("أذكار وأدعية", "Adhkar & duas"),
    MORNING("أذكار الصباح والمساء", "Morning & evening adhkar"),
    QURAN("القرآن الكريم", "The Qur'an");
    val title get() = t(ar, en)
}

data class RItem(val id: String, val type: RType, val title: String, val text: String, val source: String)

object Review {
    /** ضع بريدك هنا ليصل إليه الإبلاغ مباشرة؛ إن تُرك فارغاً يُفتح خيار المشاركة */
    const val DEV_EMAIL = "Toufik.bid2@gmail.com"

    fun items(): List<RItem> {
        val out = mutableListOf<RItem>()
        out += RItem("ayah-9-36", RType.AYAH, t("التوبة 36", "At-Tawbah 9:36"), Content.AYAH_AR,
            if (Lang.en) Content.AYAH else t("سورة التوبة: 36", ""))
        Adhkar.ALL.forEach { (cat, list) ->
            list.forEachIndexed { i, d ->
                val isAyah = d.srcAr.startsWith("البقرة") || d.srcAr.startsWith("الأنبياء") || d.srcAr.startsWith("التوبة")
                out += RItem("dhikr-${cat.name}-$i", if (isAyah) RType.AYAH else RType.DHIKR, cat.title,
                    if (Lang.en) "${d.ar}\n${d.en}" else d.ar, t(d.srcAr, d.srcEn))
            }
        }
        MorningEvening.LIST.forEachIndexed { i, d ->
            val title = when (d.`when`) { 2 -> t("أذكار المساء", "Evening adhkar"); else -> t("أذكار الصباح والمساء", "Morning & evening adhkar") }
            val text = buildString {
                append(d.ar)
                if (d.eveningAr != null) append("\n\n" + t("وفي المساء:", "In the evening:") + "\n" + d.eveningAr)
                if (Lang.en) { append("\n\n" + d.en); if (d.eveningEn != null) append("\n\n" + d.eveningEn) }
            }
            val count = if (d.count > 1) t("  [العدد: ${d.count}]", "  [count: ${d.count}]") else ""
            out += RItem("morning-$i", RType.MORNING, title, text, t(d.srcAr, d.srcEn) + count)
        }
        // القرآن: آيات اليوم وأول آية من كل سورة (النص من مصحف المجمع كما هو)
        runCatching {
            val ctx = QuranData.appCtx
            if (ctx != null) {
                val suras = QuranData.suras(ctx)
                Texts.DAILY_AYAT.forEach { (s, a) ->
                    QuranData.aya(ctx, s, a)?.let { ay -> out += RItem("quran-daily-$s-$a", RType.QURAN, t("آية اليوم", "Verse of the day"), ay.text,
                        t("${suras[s - 1].ar}: $a — مصحف مجمع الملك فهد (حفص)، ص ${ay.page}", "Qur'an $s:$a — KFGQPC Mushaf (Hafs), p. ${ay.page}")) }
                }
                suras.forEach { su ->
                    QuranData.aya(ctx, su.no, 1)?.let { ay -> out += RItem("quran-sura-${su.no}", RType.QURAN, t("سورة ", "Surah ") + su.name, ay.text,
                        t("الآية الأولى — مصحف مجمع الملك فهد (حفص)، ص ${ay.page}", "First verse — KFGQPC Mushaf (Hafs), p. ${ay.page}")) }
                }
            }
        }
        listOf(
            "jumua-kahf" to Texts.KAHF, "jumua-salawat" to Texts.SALAWAT, "jumua-hour" to Texts.LAST_HOUR, "ramadan-iftar" to Texts.IFTAR_DUA
        ).forEach { (id, tx) -> out += RItem(id, RType.HADITH, t("الجمعة ورمضان", "Friday & Ramadan"), if (Lang.en) "${tx.first}\n\n${tx.second}" else tx.first, "") }
        out += RItem("ramadan-suhoor", RType.HADITH, t("الجمعة ورمضان", "Friday & Ramadan"), "«تَسَحَّرُوا فَإِنَّ فِي السَّحُورِ بَرَكَةً» — متفق عليه: البخاري (1923)، مسلم (1095)", "")
        Content.INFO_AR.forEach { (k, f) ->
            if (k == "haram") return@forEach
            val loc = Content.INFO[k] ?: f
            out += RItem("hadith-$k", RType.HADITH, loc.title, if (Lang.en) "${f.hadith}\n\n${loc.hadith}" else f.hadith,
                t("الفائدة: ", "Benefit: ") + loc.benefit)
        }
        return out
    }

    fun report(ctx: Context, item: RItem?, kind: String, note: String) {
        val body = buildString {
            appendLine(t("إبلاغ عن خطأ — تطبيق التقويم الهجري", "Error report — Hijri Calendar app"))
            appendLine(t("نوع الخطأ: ", "Type: ") + kind)
            if (item != null) {
                appendLine(t("العنصر: ", "Item: ") + "${item.id} — ${item.title}")
                appendLine(); appendLine(item.text); appendLine(item.source)
            }
            appendLine(); appendLine(t("ملاحظة المستخدم:", "User note:")); appendLine(note)
            appendLine(); append("App ${BuildConfigLite.version(ctx)} · Android ${Build.VERSION.RELEASE}")
        }
        val subject = t("إبلاغ عن خطأ", "Error report") + (item?.let { " — ${it.id}" } ?: "")
        val intent = if (DEV_EMAIL.isNotEmpty())
            Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:")).apply {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(DEV_EMAIL)); putExtra(Intent.EXTRA_SUBJECT, subject); putExtra(Intent.EXTRA_TEXT, body)
            }
        else Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, subject); putExtra(Intent.EXTRA_TEXT, body)
        }
        ctx.startActivity(Intent.createChooser(intent, t("إرسال الإبلاغ عبر", "Send report via")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

object BuildConfigLite {
    fun version(ctx: Context): String = runCatching {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
    }.getOrDefault("")
}
