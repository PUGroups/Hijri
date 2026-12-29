@file:OptIn(ExperimentalLayoutApi::class)

package com.hijri.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import java.io.File
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/* =====================================================================
   الجمعة، رمضان، قيام الليل، الصدقة، آية وحديث اليوم، المشاركة، الصيام، مناسباتي
   ===================================================================== */

object Texts {
    /* أحاديث الجمعة ورمضان (نصوص مشهورة بمصادرها؛ تظهر في تبويب المراجعة) */
    val KAHF = "«مَنْ قَرَأَ سُورَةَ الْكَهْفِ فِي يَوْمِ الْجُمُعَةِ أَضَاءَ لَهُ مِنَ النُّورِ مَا بَيْنَ الْجُمُعَتَيْنِ» — رواه الحاكم والبيهقي، وصححه الألباني (صحيح الجامع 6470)" to
        "“Whoever reads Surat al-Kahf on Friday, a light will shine for him between the two Fridays.” — al-Hakim, al-Bayhaqi; graded Sahih by al-Albani"
    val SALAWAT = "«إِنَّ مِنْ أَفْضَلِ أَيَّامِكُمْ يَوْمَ الْجُمُعَةِ... فَأَكْثِرُوا عَلَيَّ مِنَ الصَّلَاةِ فِيهِ، فَإِنَّ صَلَاتَكُمْ مَعْرُوضَةٌ عَلَيَّ» — رواه أبو داود (1047)، وصححه الألباني" to
        "“Among the best of your days is Friday… so send much prayer upon me on it, for your prayers are presented to me.” — Abu Dawud 1047; Sahih per al-Albani"
    val LAST_HOUR = "«يَوْمُ الْجُمُعَةِ ثِنْتَا عَشْرَةَ سَاعَةً... فَالْتَمِسُوهَا آخِرَ سَاعَةٍ بَعْدَ الْعَصْرِ» — رواه أبو داود (1048) والنسائي (1389)، وصححه الألباني" to
        "“Friday is twelve hours… seek it (the hour of response) in the last hour after 'Asr.” — Abu Dawud 1048, an-Nasa'i 1389; Sahih per al-Albani"
    val IFTAR_DUA = "«ذَهَبَ الظَّمَأُ، وَابْتَلَّتِ الْعُرُوقُ، وَثَبَتَ الْأَجْرُ إِنْ شَاءَ اللَّهُ» — رواه أبو داود (2357)، وحسّنه الألباني" to
        "“The thirst is gone, the veins are moistened, and the reward is confirmed, if Allah wills.” — Abu Dawud 2357; Hasan per al-Albani"

    val SUHOOR = "«تَسَحَّرُوا فَإِنَّ فِي السَّحُورِ بَرَكَةً» — متفق عليه: البخاري (1923)، مسلم (1095)" to
        "“Take suhoor, for in suhoor there is blessing.” — Agreed upon: al-Bukhari 1923, Muslim 1095"
    val SADAQAH = "«وَالصَّدَقَةُ تُطْفِئُ الْخَطِيئَةَ كَمَا يُطْفِئُ الْمَاءُ النَّارَ» — رواه الترمذي (2616) وقال: حسن صحيح" to
        "“Charity extinguishes sin as water extinguishes fire.” — at-Tirmidhi 2616 (Hasan Sahih)"
    val PRAYER_ON_TIME = "سُئل النبي ﷺ: أيّ العمل أحب إلى الله؟ قال: «الصَّلَاةُ عَلَى وَقْتِهَا» — متفق عليه: البخاري (527)، مسلم (85)" to
        "The Prophet ﷺ was asked which deed is dearest to Allah. He said: “Prayer at its time.” — Agreed upon: al-Bukhari 527, Muslim 85"
    val CONSISTENT = "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ» — متفق عليه: البخاري (6464)، مسلم (783)" to
        "“The most beloved deeds to Allah are the most consistent, even if small.” — Agreed upon: al-Bukhari 6464, Muslim 783"

    fun dayIndex() = LocalDate.now().toEpochDay().toInt()
}

/* ---------- أثلاث الليل: الليل من أذان المغرب إلى أذان الفجر التالي، يُقسم ثلاثة أقسام متساوية ---------- */
object NightThirds {
    data class Night(val maghrib: LocalDateTime, val t2: LocalDateTime, val t3: LocalDateTime, val midnight: LocalDateTime, val fajr: LocalDateTime)

    /** ليلة تبدأ بمغرب اليوم المعطى */
    fun of(ctx: Context, date: LocalDate): Night {
        val m = date.atTime(Prayer.todayTimes(ctx, date)[3])
        val f = date.plusDays(1).atTime(Prayer.todayTimes(ctx, date.plusDays(1))[0])
        val len = Duration.between(m, f)
        return Night(m, m.plus(len.dividedBy(3)), m.plus(len.multipliedBy(2).dividedBy(3)), m.plus(len.dividedBy(2)), f)
    }

    /** الليلة الحالية أو القادمة: قبل فجر اليوم تُعدّ ليلة الأمس */
    fun current(ctx: Context, now: LocalDateTime = LocalDateTime.now()): Night {
        val fajrToday = now.toLocalDate().atTime(Prayer.todayTimes(ctx, now.toLocalDate())[0])
        return of(ctx, if (now.isBefore(fajrToday)) now.toLocalDate().minusDays(1) else now.toLocalDate())
    }
}

/* ---------- تذكيرات الجمعة ورمضان وقيام الليل والصدقة والقضاء ---------- */
object SeasonReminder {
    data class Slot(val at: LocalDateTime, val kind: String)
    /** كل أنواع هذه التذكيرات: رقم إشعار ثابت لكل نوع حتى لا يحلّ أحدها محل الآخر */
    val KINDS = listOf("kahf", "jumua_hour", "sadaqah", "suhoor", "iftar", "witr_nights", "zakat_fitr", "qada", "third1", "third2", "midnight", "qiyam")

    private fun slots(ctx: Context, date: LocalDate): List<Slot> {
        val p = Prefs(ctx); val tm = Prayer.todayTimes(ctx, date); val h = HijriEngine.hijri(date, p.adj)
        val out = mutableListOf<Slot>()
        if (date.dayOfWeek == DayOfWeek.FRIDAY && p.fridayOn) {
            out += Slot(date.atTime(9, 0), "kahf")
            out += Slot(date.atTime(tm[3]).minusMinutes(60), "jumua_hour")
        }
        if (date.dayOfWeek == DayOfWeek.FRIDAY && p.sadaqahOn) out += Slot(date.atTime(11, 30), "sadaqah")
        if (h.month == 9 && p.ramadanOn) {
            out += Slot(date.atTime(tm[0]).minusMinutes(45), "suhoor")
            out += Slot(date.atTime(tm[3]), "iftar")
            if (h.day in listOf(20, 22, 24, 26, 28)) out += Slot(date.atTime(tm[4]).plusMinutes(15), "witr_nights")
            if (h.day == 27) out += Slot(date.atTime(20, 30), "zakat_fitr")
        }
        if (h.month == 8 && h.day == 1 && p.qadaDays > 0) out += Slot(date.atTime(20, 0), "qada")
        if (p.third1On || p.third2On || p.midnightOn || p.qiyamOn) {
            val n = NightThirds.of(ctx, date)
            if (p.third1On) out += Slot(n.maghrib.plusMinutes(1), "third1")
            if (p.third2On) out += Slot(n.t2, "third2")
            if (p.midnightOn) out += Slot(n.midnight, "midnight")
            if (p.qiyamOn) out += Slot(n.t3, "qiyam")
        }
        return out
    }

    fun scheduleNext(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val base = PendingIntent.getBroadcast(ctx, 900, Intent(ctx, SeasonReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.cancel(base)
        val now = LocalDateTime.now()
        val all = (0..2).flatMap { slots(ctx, now.toLocalDate().plusDays(it.toLong())) }.filter { it.at.isAfter(now) }
        val next = all.minByOrNull { it.at } ?: return
        // التذكيرات التي تقع في الدقيقة نفسها تُرسل معاً حتى لا يضيع أحدها
        val kinds = all.filter { it.at.withSecond(0).withNano(0) == next.at.withSecond(0).withNano(0) }.map { it.kind }.distinct().joinToString(",")
        val pi = PendingIntent.getBroadcast(ctx, 900, Intent(ctx, SeasonReceiver::class.java).putExtra("kind", kinds),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val ms = next.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
    }

    fun text(ctx: Context, kind: String): Pair<String, String> {
        val p = Prefs(ctx)
        return when (kind) {
            "kahf" -> t("اليوم يوم الجمعة، لا تنسَ سورة الكهف", "It's Friday — don't forget Surat al-Kahf") to t(Texts.KAHF.first, Texts.KAHF.second)
            "jumua_hour" -> t("اقتربت آخر ساعة من يوم الجمعة", "The last hour of Friday is near") to t("أكثر من الدعاء، فهي ساعة إجابة.", "Make plenty of dua; it is an hour of response.")
            "sadaqah" -> t("لا تنسَ الصدقة ولو بشيء يسير", "Don't forget charity, even a little") to t(Texts.SADAQAH.first, Texts.SADAQAH.second)
            "suhoor" -> t("اقترب وقت السحور", "Suhoor is ending soon") to t(Texts.SUHOOR.first, Texts.SUHOOR.second)
            "iftar" -> t("حان وقت الإفطار", "It's time to break your fast") to t(Texts.IFTAR_DUA.first, Texts.IFTAR_DUA.second)
            "witr_nights" -> t("الليلة من ليالي الوتر", "Tonight is one of the odd nights") to t("تحرَّ ليلة القدر بالقيام والدعاء.", "Seek Laylat al-Qadr with prayer and dua.")
            "zakat_fitr" -> t("لا تنسَ زكاة الفطر", "Don't forget Zakat al-Fitr") to t("تُخرج قبل صلاة العيد.", "It is given before the Eid prayer.")
            "qada" -> t("لا تنسَ قضاء ما عليك من رمضان", "Make up your missed Ramadan fasts") to t("عليك ${p.qadaDays} يوم قضاء، ورمضان يقترب.", "You have ${p.qadaDays} days to make up; Ramadan is near.")
            "third1" -> t("دخل الثلث الأول من الليل", "The first third of the night has begun") to
                NightThirds.of(ctx, LocalDate.now()).let { n -> t("يبدأ الثلث الثاني الساعة ${hm(n.t2)}، والأخير الساعة ${hm(n.t3)}.", "The second third begins at ${hm(n.t2)}, the last at ${hm(n.t3)}.") }
            "third2" -> t("دخل الثلث الثاني من الليل", "The second third of the night has begun") to
                NightThirds.current(ctx).let { n -> t("يبدأ الثلث الأخير الساعة ${hm(n.t3)}.", "The last third begins at ${hm(n.t3)}.") }
            "midnight" -> t("انتصف الليل", "It is the middle of the night") to t("هذا آخر وقت صلاة العشاء المختار.", "This is the end of the preferred time for 'Isha.")
            "qiyam" -> t("حان وقت الثلث الأخير من الليل", "The last third of the night has begun") to t(NUZUL.first, NUZUL.second)
            else -> "" to ""
        }
    }
}

class SeasonReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Lang.load(Prefs(c))
        (i.getStringExtra("kind") ?: "").split(',').filter { it.isNotBlank() }.forEach { kind ->
            val (title, body) = SeasonReminder.text(c, kind)
            if (title.isNotEmpty()) {
                if (Remind.notif(c)) Notifier.show(c, 9100 + SeasonReminder.KINDS.indexOf(kind).coerceAtLeast(0), title, body)
                if (Remind.card(c)) Overlay.show(c, "$title\n$body", listOf(Overlay.Action(t("حسناً", "OK"), primary = true) { }), voice = kind)
            }
        }
        SeasonReminder.scheduleNext(c)
    }
}

/* ---------- بطاقة المشاركة كصورة ---------- */
object ShareCard {
    fun share(ctx: Context, title: String, body: String, source: String) {
        runCatching {
            val w = 1080; val h = 1350
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF0F2A22.toInt(), 0xFF0B1A16.toInt(), Shader.TileMode.CLAMP) })
            // نقوش النجمة الثمانية
            val pat = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0x22D4AF37 }
            var y = 0f
            while (y < h + 120) { var x = 0f
                while (x < w + 120) {
                    val path = Path()
                    for (k in 0 until 16) { val a = Math.PI * k / 8; val r = if (k % 2 == 0) 38.0 else 21.0
                        val px = (x + 60 + r * Math.cos(a)).toFloat(); val py = (y + 60 + r * Math.sin(a)).toFloat()
                        if (k == 0) path.moveTo(px, py) else path.lineTo(px, py) }
                    path.close(); c.drawPath(path, pat); x += 120f }
                y += 120f }
            val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = 0xFFD4AF37.toInt() }
            c.drawRoundRect(RectF(48f, 48f, w - 48f, h - 48f), 48f, 48f, gold)
            fun layout(text: String, size: Float, color: Int, tf: Typeface?, width: Int): StaticLayout {
                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = tf }
                return StaticLayout.Builder.obtain(text, 0, text.length, tp, width).setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(0f, 1.25f).build()
            }
            val qf = Typeface.DEFAULT
            val tl = layout(title, 50f, 0xFFD4AF37.toInt(), Typeface.DEFAULT_BOLD, w - 200)
            var bodySize = 50f
            var bl = layout(body, bodySize, 0xFFF3EFE3.toInt(), qf, w - 200)
            while (bl.height > h - 560 && bodySize > 28f) { bodySize -= 4f; bl = layout(body, bodySize, 0xFFF3EFE3.toInt(), qf, w - 200) }
            val sl = layout(source, 34f, 0xFFFFF7D6.toInt(), Typeface.DEFAULT, w - 200)
            val total = tl.height + 50 + bl.height + 50 + sl.height
            var top = ((h - total) / 2f).coerceAtLeast(130f)
            for (l in listOf(tl, bl, sl)) { c.save(); c.translate(100f, top); l.draw(c); c.restore(); top += l.height + 50 }
            val ft = layout(t("التقويم الهجري", "Hijri Calendar"), 32f, 0x99D4AF37.toInt(), Typeface.DEFAULT_BOLD, w - 200)
            c.save(); c.translate(100f, h - 120f); ft.draw(c); c.restore()
            val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
            val f = File(dir, "card.png"); f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
            ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, t("مشاركة", "Share")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

@Composable
fun ShareButton(onClick: () -> Unit) {
    val pal = LocalPal.current
    TextButton(onClick = onClick) {
        Icon(Icons.Filled.Share, null, tint = pal.gold, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
        Text(t("مشاركة كصورة", "Share as image"), color = pal.gold, fontSize = 13.sp)
    }
}

/* ---------- آية اليوم وحديث اليوم ---------- */
@Composable
fun DailyCards() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val hadiths = Content.INFO.values.filter { it.hadith.contains("«") || it.hadith.contains("“") }
    val hd = hadiths[Math.floorMod(Texts.dayIndex() * 7, hadiths.size)]
    Box2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.FormatQuote, null, tint = pal.gold, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(t("حديث اليوم", "Hadith of the day"), color = pal.gold, fontWeight = FontWeight.Bold)
        }
        Text(hd.title, color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        FadlBlock(hd)
        ShareButton { ShareCard.share(ctx, t("حديث اليوم", "Hadith of the day"), hd.original.ifEmpty { hd.hadith }, hd.benefit) }
    }
}

/* ---------- بطاقة الجمعة ---------- */
@Composable
fun FridayCard() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    if (LocalDate.now().dayOfWeek != DayOfWeek.FRIDAY) return
    var salawat by remember { mutableIntStateOf(0) }
    val tm = remember { Prayer.todayTimes(ctx) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).background(pal.gold.copy(alpha = .16f), RoundedCornerShape(18.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Mosque, null, tint = pal.gold, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(8.dp))
            Text(t("جمعة مباركة", "Blessed Friday"), color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Text(t(Texts.KAHF.first, Texts.KAHF.second), color = pal.hadith, fontSize = 13.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 6.dp))
        Text(t(Texts.SALAWAT.first, Texts.SALAWAT.second), color = pal.hadith, fontSize = 13.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 10.dp))
        OutlinedButton(onClick = { salawat++ }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
            Text(t("اللهم صلِّ وسلّم على نبينا محمد", "O Allah, send prayers and peace upon our Prophet Muhammad") + "  ($salawat)", color = pal.gold)
        }
        val from = tm[3].minusMinutes(60).format(DateTimeFormatter.ofPattern("HH:mm"))
        Text(t("ساعة الإجابة: آخر ساعة قبل المغرب (من $from)", "Hour of response: the last hour before Maghrib (from $from)"),
            color = pal.ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
        Text(t(Texts.LAST_HOUR.first, Texts.LAST_HOUR.second), color = pal.hadith, fontSize = 13.sp, lineHeight = 21.sp)
    }
}

/* ---------- بطاقة رمضان ---------- */
@Composable
fun RamadanCard() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    val h = HijriEngine.hijri(LocalDate.now(), p.adj)
    if (h.month != 9) return
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = LocalDateTime.now() } }
    val tm = remember(now.toLocalDate()) { Prayer.todayTimes(ctx, now.toLocalDate()) }
    val tomorrowFajr = remember(now.toLocalDate()) { now.toLocalDate().plusDays(1).atTime(Prayer.todayTimes(ctx, now.toLocalDate().plusDays(1))[0]) }
    val fajr = now.toLocalDate().atTime(tm[0]); val maghrib = now.toLocalDate().atTime(tm[3])
    val (label, target) = when {
        now.isBefore(fajr) -> t("ينتهي السحور بعد", "Suhoor ends in") to fajr
        now.isBefore(maghrib) -> t("الإفطار بعد", "Iftar in") to maghrib
        else -> t("ينتهي سحور الغد بعد", "Tomorrow's suhoor ends in") to tomorrowFajr
    }
    val d = Duration.between(now, target)
    var fasted by remember { mutableStateOf(p.fasted(LocalDate.now().toString())) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).background(pal.gold.copy(alpha = .16f), RoundedCornerShape(18.dp)).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(t("رمضان كريم — اليوم ${h.day}", "Ramadan Kareem — day ${h.day}"), color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(label, color = pal.muted, modifier = Modifier.padding(top = 6.dp))
        Text(d.seconds.coerceAtLeast(0).let { s -> "%02d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60) }, color = pal.ink, fontSize = 40.sp, fontWeight = FontWeight.Bold)
        Text(t("دعاء الإفطار: ", "Iftar dua: ") + t(Texts.IFTAR_DUA.first, Texts.IFTAR_DUA.second), color = pal.hadith, fontSize = 13.sp, lineHeight = 21.sp, textAlign = TextAlign.Center)
        if (h.day >= 21 && h.day % 2 == 0) Text(t("الليلة من ليالي الوتر — تحرَّ ليلة القدر", "Tonight is an odd night — seek Laylat al-Qadr"), color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
            Checkbox(checked = fasted, onCheckedChange = { fasted = it; p.setFasted(LocalDate.now().toString(), it) })
            Text(t("صمتُ اليوم", "I fasted today"), color = pal.ink)
        }
    }
}

/* ---------- الصيام والقضاء (في الإحصائية) ---------- */
@Composable
fun FastingCard() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    var qada by remember { mutableIntStateOf(p.qadaDays) }
    val month = (0..29).count { p.fasted(LocalDate.now().minusDays(it.toLong()).toString()) }
    Box2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Restaurant, null, tint = pal.gold, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(t("سجلّ الصيام", "Fasting log"), color = pal.gold, fontWeight = FontWeight.Bold)
        }
        Text(t("أيام صمتها في آخر 30 يوماً: $month", "Days fasted in the last 30 days: $month"), color = pal.ink, modifier = Modifier.padding(top = 6.dp))
        Text(t("سجّل صيامك من التقويم: المس اليوم ثم «صمتُ هذا اليوم».", "Log fasts from the calendar: tap a day, then “I fasted this day”."), color = pal.muted, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
            Text(t("أيام القضاء المتبقية من رمضان", "Ramadan days left to make up"), color = pal.ink, modifier = Modifier.weight(1f))
            IconButton(onClick = { qada = (qada - 1).coerceAtLeast(0); p.qadaDays = qada }) { Icon(Icons.Filled.Remove, null, tint = pal.gold) }
            Text("$qada", color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            IconButton(onClick = { qada++; p.qadaDays = qada }) { Icon(Icons.Filled.Add, null, tint = pal.gold) }
        }
        Text(t("يذكّرك التطبيق بالقضاء في أول شعبان.", "You'll be reminded on the 1st of Sha'ban."), color = pal.muted, fontSize = 12.sp)
    }
}

/* ---------- مناسباتي بالتاريخ الهجري ---------- */
@Composable
fun PersonalDatesTab() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    var list by remember { mutableStateOf(p.personal) }
    var adding by remember { mutableStateOf(false) }
    LazyColumn {
        item {
            Box2 {
                Text(t("أضف مناسباتك الخاصة بالتاريخ الهجري، فيذكّرك التطبيق بها كل سنة في الليلة السابقة.",
                    "Add your own Hijri dates; you'll be reminded every year the evening before."), color = pal.ink, lineHeight = 22.sp)
                Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { IconLabel(Icons.Filled.Add, t("إضافة مناسبة", "Add a date")) }
            }
        }
        items(list.size) { i ->
            val (d, m, title) = list[i]
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(pal.card, RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Event, null, tint = pal.gold); Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = pal.ink, fontWeight = FontWeight.Bold)
                    Text("$d ${HijriEngine.month(m)}", color = pal.muted, fontSize = 12.sp)
                }
                IconButton(onClick = { list = list.filterIndexed { j, _ -> j != i }; p.personal = list }) { Icon(Icons.Filled.Delete, t("حذف", "Delete"), tint = pal.muted) }
            }
        }
    }
    if (adding) {
        var title by remember { mutableStateOf("") }
        var day by remember { mutableIntStateOf(1) }
        var month by remember { mutableIntStateOf(1) }
        AlertDialog(
            onDismissRequest = { adding = false },
            containerColor = if (pal.dark) Color(0xFF17302A) else Color.White,
            title = { Text(t("مناسبة جديدة", "New date"), color = pal.gold, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    OutlinedTextField(title, { title = it }, singleLine = true, placeholder = { Text(t("العنوان", "Title")) }, modifier = Modifier.fillMaxWidth())
                    Text(t("اليوم: $day", "Day: $day"), color = pal.ink, modifier = Modifier.padding(top = 8.dp))
                    Slider(value = day.toFloat(), onValueChange = { day = it.toInt() }, valueRange = 1f..30f, steps = 28)
                    Text(t("الشهر: ", "Month: ") + HijriEngine.month(month), color = pal.ink)
                    Slider(value = month.toFloat(), onValueChange = { month = it.toInt() }, valueRange = 1f..12f, steps = 10)
                }
            },
            confirmButton = { Button(enabled = title.isNotBlank(), onClick = { list = list + Triple(day, month, title.trim()); p.personal = list; adding = false }) { Text(t("حفظ", "Save"), color = Color.Black) } },
            dismissButton = { TextButton(onClick = { adding = false }) { Text(t("إلغاء", "Cancel"), color = pal.muted) } }
        )
    }
}

/* ---------- إعدادات التذكيرات الموسمية والخط ---------- */
@Composable
fun SeasonSettings() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    fun reschedule() { SeasonReminder.scheduleNext(ctx) }
    SectionTitle(Icons.Filled.EventRepeat, t("تذكيرات الجمعة ورمضان", "Friday & Ramadan reminders"))
    Box2 {
        @Composable fun sw(label: String, get: Boolean, set: (Boolean) -> Unit) {
            var v by remember { mutableStateOf(get) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = pal.ink, modifier = Modifier.weight(1f)); Switch(checked = v, onCheckedChange = { v = it; set(it); reschedule() })
            }
        }
        sw(t("يوم الجمعة: الكهف وساعة الإجابة", "Friday: al-Kahf and the hour of response"), p.fridayOn) { p.fridayOn = it }
        sw(t("تذكير الصدقة يوم الجمعة", "Friday charity reminder"), p.sadaqahOn) { p.sadaqahOn = it }
        sw(t("رمضان: السحور والإفطار وليالي الوتر", "Ramadan: suhoor, iftar, odd nights"), p.ramadanOn) { p.ramadanOn = it }
        Text(t("أثلاث الليل (من المغرب إلى الفجر)", "Thirds of the night (Maghrib to Fajr)"), color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        sw(t("دخول الثلث الأول", "First third begins"), p.third1On) { p.third1On = it }
        sw(t("دخول الثلث الثاني", "Second third begins"), p.third2On) { p.third2On = it }
        sw(t("منتصف الليل", "Middle of the night"), p.midnightOn) { p.midnightOn = it }
        sw(t("قيام الليل (الثلث الأخير)", "Night prayer (last third)"), p.qiyamOn) { p.qiyamOn = it }
    }
    SectionTitle(Icons.Filled.FormatSize, t("حجم الخط", "Text size"))
    Box2 {
        var fs by remember { mutableFloatStateOf(p.fontScale) }
        Text(t("خط التطبيق:", "App text:"), color = pal.muted)
        FlowRow { listOf(.9f to t("صغير", "Small"), 1f to t("عادي", "Normal"), 1.15f to t("كبير", "Large"), 1.3f to t("كبير جداً", "Extra large"))
            .forEach { (v, l) -> Choice(l, fs == v) { fs = v; p.fontScale = v; FontScaleBus.scale.floatValue = v } } }
    }
}

/** حجم الخط يتغيّر فوراً في كل الشاشات */
object FontScaleBus { val scale = mutableFloatStateOf(1f) }


private fun hm(d: LocalDateTime) = "%02d:%02d".format(d.hour, d.minute)

/** بطاقة أثلاث الليل: بداية كل ثلث ونهايته ومنتصف الليل، مع الإشارة إلى الثلث الحالي */
@Composable
fun NightCard() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = LocalDateTime.now() } }
    val n = remember(now.toLocalDate(), now.hour) { NightThirds.current(ctx, now) }
    val cur = when {
        now.isBefore(n.maghrib) || !now.isBefore(n.fajr) -> 0
        now.isBefore(n.t2) -> 1
        now.isBefore(n.t3) -> 2
        else -> 3
    }
    Box2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NightsStay, null, tint = pal.gold)
            Text(if (cur == 0) t("أثلاث الليلة القادمة", "Tonight's thirds") else t("أثلاث الليل", "Thirds of the night"),
                color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }
        listOf(
            Triple(t("الثلث الأول", "First third"), n.maghrib, n.t2),
            Triple(t("الثلث الثاني", "Second third"), n.t2, n.t3),
            Triple(t("الثلث الأخير", "Last third"), n.t3, n.fajr),
        ).forEachIndexed { i, (label, a, b) ->
            val on = cur == i + 1
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)
                .background(if (on) pal.gold.copy(alpha = .18f) else Color.Transparent, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label + if (on) t(" (الآن)", " (now)") else "", color = if (on) pal.gold else pal.ink,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                Text("${hm(a)} - ${hm(b)}", color = pal.ink)
            }
        }
        Text(t("منتصف الليل: ${hm(n.midnight)}", "Middle of the night: ${hm(n.midnight)}"), color = pal.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        if (cur == 3) Text(t(NUZUL.first, NUZUL.second),
            color = pal.hadith, fontSize = 13.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

/** حديث النزول كاملاً بمصدره */
val NUZUL = "«يَنْزِلُ رَبُّنَا تَبَارَكَ وَتَعَالَى كُلَّ لَيْلَةٍ إِلَى السَّمَاءِ الدُّنْيَا حِينَ يَبْقَى ثُلُثُ اللَّيْلِ الآخِرُ، يَقُولُ: مَنْ يَدْعُونِي فَأَسْتَجِيبَ لَهُ، مَنْ يَسْأَلُنِي فَأُعْطِيَهُ، مَنْ يَسْتَغْفِرُنِي فَأَغْفِرَ لَهُ» — متفق عليه (البخاري 1145، مسلم 758)" to
    "“Our Lord, Blessed and Exalted, descends every night to the lowest heaven when the last third of the night remains, saying: Who will call upon Me, that I may answer him? Who will ask of Me, that I may give him? Who will seek My forgiveness, that I may forgive him?” — Bukhari 1145, Muslim 758"
