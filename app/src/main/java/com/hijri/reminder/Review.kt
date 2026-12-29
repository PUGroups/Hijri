package com.hijri.reminder

import android.content.Context
import android.content.Intent
import android.os.Build

enum class RType(val ar: String, val en: String) {
    AYAH("آيات", "Verses"), HADITH("أحاديث", "Hadith"), DHIKR("أذكار وأدعية", "Adhkar & duas"),
    MORNING("أذكار الصباح والمساء", "Morning & evening adhkar");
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
        out += RItem("athar-ibn-abbas", RType.HADITH, t("الأشهر الحرم", "Sacred months"), if (Lang.en) "${Content.IBN_ABBAS_AR}\n\n${Content.IBN_ABBAS}" else Content.IBN_ABBAS_AR,
            t("أثر عن ابن عباس رضي الله عنهما في تفسير التوبة 36", "Narration from Ibn 'Abbas on 9:36"))
        // نصوص التذكيرات والبطاقات: (المعرّف، العنوان، النص، أين يظهر)
        listOf(
            Triple("jumua-kahf", Texts.KAHF, t("بطاقة الجمعة وتذكير الكهف", "Friday card, al-Kahf reminder")),
            Triple("jumua-salawat", Texts.SALAWAT, t("بطاقة الجمعة", "Friday card")),
            Triple("jumua-hour", Texts.LAST_HOUR, t("بطاقة الجمعة", "Friday card")),
            Triple("jumua-sadaqah", Texts.SADAQAH, t("تذكير الصدقة يوم الجمعة", "Friday charity reminder")),
            Triple("ramadan-iftar", Texts.IFTAR_DUA, t("وضع رمضان وتذكير الإفطار", "Ramadan card, iftar reminder")),
            Triple("ramadan-suhoor", Texts.SUHOOR, t("تذكير السحور", "Suhoor reminder")),
            Triple("night-nuzul", NUZUL, t("بطاقة أثلاث الليل وتذكير الثلث الأخير", "Night thirds card, last third reminder")),
            Triple("prayer-on-time", Texts.PRAYER_ON_TIME, t("إشعار «هل أدّيت الصلاة في وقتها؟»", "“Have you prayed on time?” notification")),
            Triple("badges-consistent", Texts.CONSISTENT, t("صفحة الأوسمة", "Badges page")),
        ).forEach { (id, tx, where) ->
            out += RItem(id, RType.HADITH, t("نصوص التذكيرات", "Reminder texts"), if (Lang.en) "${tx.first}\n\n${tx.second}" else tx.first, t("يظهر في: ", "Shown in: ") + where)
        }
        Content.INFO_AR.forEach { (k, f) ->
            if (k == "haram") return@forEach // نصّه آية التوبة 36، وهي في أول القائمة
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
