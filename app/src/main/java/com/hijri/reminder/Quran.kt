@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.hijri.reminder

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.zip.GZIPInputStream
import kotlin.math.ceil

/* =====================================================================
   نص القرآن الكريم: مجمع الملك فهد لطباعة المصحف الشريف (حفص v18 وورش v10)
   يُعرض النص كما هو حرفاً بحرف بخط المجمع. المصدر في assets/quran/SOURCE.txt
   ===================================================================== */

data class Aya(val page: Int, val juz: Int, val sura: Int, val aya: Int, val text: String)
data class Sura(val no: Int, val ar: String, val en: String, val pageHafs: Int, val pageWarsh: Int) {
    val name get() = t(ar, en)
    fun page(riwaya: String) = if (riwaya == "warsh") pageWarsh else pageHafs
}

object QuranData {
    private val cache = HashMap<String, List<Aya>>()
    private var suras: List<Sura>? = null
    const val PAGES = 604

    fun ayat(ctx: Context, riwaya: String): List<Aya> = synchronized(cache) {
        cache.getOrPut(riwaya) {
            GZIPInputStream(ctx.assets.open("quran/$riwaya.tsv.gz")).bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.filter { it.isNotBlank() }.map { l ->
                    val p = l.split('\t', limit = 5)
                    Aya(p[0].toInt(), p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4])
                }.toList()
            }
        }
    }

    fun suras(ctx: Context): List<Sura> = suras ?: ctx.assets.open("quran/suras.tsv").bufferedReader(Charsets.UTF_8).useLines { ls ->
        ls.filter { it.isNotBlank() }.map { l -> val p = l.split('\t'); Sura(p[0].toInt(), p[1], p[2], p[3].toInt(), p[4].toInt()) }.toList()
    }.also { suras = it }

    fun page(ctx: Context, riwaya: String, page: Int) = ayat(ctx, riwaya).filter { it.page == page }

    /** نص آية واحدة كما في المصحف */
    fun aya(ctx: Context, sura: Int, aya: Int, riwaya: String = "hafs") = ayat(ctx, riwaya).firstOrNull { it.sura == sura && it.aya == aya }

    /** تحميل خط المجمع بأمان: إن تعذّر على الجهاز يُستعمل الخط الافتراضي بدل توقف التطبيق */
    @Volatile var appCtx: Context? = null
    private val fonts = HashMap<String, FontFamily>()
    fun font(riwaya: String): FontFamily = synchronized(fonts) {
        fonts.getOrPut(riwaya) {
            val ctx = appCtx
            val tf = ctx?.let { runCatching { androidx.core.content.res.ResourcesCompat.getFont(it, if (riwaya == "warsh") R.font.kfgqpc_warsh else R.font.kfgqpc_hafs) }.getOrNull() }
            if (tf != null) FontFamily(androidx.compose.ui.text.font.Typeface(tf)) else FontFamily.Default
        }
    }
}

/* ---------- خطة الختمة ---------- */
object Khatmah {
    fun total() = QuranData.PAGES
    fun perDay(p: Prefs) = ceil(total() / p.khatmahDays.toDouble()).toInt()
    fun dayIndex(p: Prefs) = (LocalDate.now().toEpochDay() - p.khatmahStart).toInt().coerceAtLeast(0)
    /** آخر صفحة ينبغي الوصول إليها اليوم */
    fun targetToday(p: Prefs) = ((dayIndex(p) + 1) * perDay(p)).coerceAtMost(total())
    fun todayFrom(p: Prefs) = (dayIndex(p) * perDay(p) + 1).coerceAtMost(total())
    fun remainingToday(p: Prefs) = (targetToday(p) - p.lastPage).coerceAtLeast(0)
    fun isActive(p: Prefs) = p.khatmahStart > 0

    fun start(p: Prefs, days: Int) { p.khatmahDays = days; p.khatmahStart = LocalDate.now().toEpochDay(); p.lastPage = 0 }

    /** تسجيل التقدّم. يعيد true إن اكتملت الختمة الآن */
    fun reached(ctx: Context, page: Int): Boolean {
        val p = Prefs(ctx)
        if (page <= p.lastPage) return false
        p.lastPage = page
        if (page >= total()) {
            p.khatmahCount = p.khatmahCount + 1
            Rewards.check(ctx)
            return true
        }
        return false
    }
}

/* ---------- شاشة القرآن ---------- */
@Composable
fun QuranTab() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    var active by remember { mutableStateOf(Khatmah.isActive(p)) }
    var last by remember { mutableIntStateOf(p.lastPage) }
    var openPage by remember { mutableStateOf<Int?>(null) }
    var riwaya by remember { mutableStateOf(p.riwaya) }
    var suras by remember { mutableStateOf<List<Sura>>(emptyList()) }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { suras = withContext(Dispatchers.IO) { QuranData.suras(ctx) } }

    LazyColumn {
        item {
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MenuBook, null, tint = pal.gold, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("وِرد القرآن والختمة", "Quran reading & khatmah"), color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    if (p.khatmahCount > 0) Text(t("الختمات: ", "Khatmahs: ") + p.khatmahCount, color = pal.gold, fontWeight = FontWeight.Bold)
                }
                if (!active) {
                    Text(t("اختر مدة ختمتك، فيقسّم لك التطبيق الصفحات على الأيام ويذكّرك بوردك كل يوم.",
                        "Choose your khatmah length; the app splits the pages over the days and reminds you daily."),
                        color = pal.ink, lineHeight = 22.sp, modifier = Modifier.padding(vertical = 8.dp))
                    FlowRow {
                        listOf(30 to t("شهر (20 صفحة يومياً)", "1 month (20 pages/day)"), 60 to t("شهران (11 صفحة يومياً)", "2 months (11 pages/day)"),
                            15 to t("نصف شهر", "Half a month"), 90 to t("3 أشهر", "3 months")).forEach { (d, l) ->
                            Choice(l, false) { Khatmah.start(p, d); active = true; last = 0; KhatmahReminder.scheduleNext(ctx) }
                        }
                    }
                } else {
                    val target = Khatmah.targetToday(p); val from = Khatmah.todayFrom(p)
                    val rem = (target - last).coerceAtLeast(0)
                    Text(t("وِرد اليوم: من صفحة $from إلى $target", "Today's portion: pages $from to $target"), color = pal.ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                    Text(
                        when {
                            rem == 0 -> t("أتممت وِرد اليوم، بارك الله فيك.", "You completed today's portion. May Allah bless you.")
                            else -> t("بقي لك $rem صفحة اليوم.", "$rem pages left today.")
                        }, color = if (rem == 0) pal.gold else pal.muted, fontSize = 13.sp
                    )
                    LinearProgressIndicator(progress = { last / Khatmah.total().toFloat() }, color = pal.gold, trackColor = pal.gold.copy(alpha = .12f),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(10.dp))
                    Text(t("التقدّم: $last من ${Khatmah.total()} صفحة", "Progress: $last of ${Khatmah.total()} pages") +
                        "  (${last * 100 / Khatmah.total()}%)", color = pal.gold, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    Button(onClick = { openPage = (last + 1).coerceIn(1, Khatmah.total()) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                        IconLabel(Icons.Filled.AutoStories, if (last == 0) t("ابدأ القراءة", "Start reading") else t("أكمل من صفحة ${last + 1}", "Continue from page ${last + 1}"))
                    }
                    TextButton(onClick = { p.khatmahStart = 0; active = false }) { Text(t("إلغاء الخطة واختيار مدة جديدة", "Cancel plan and choose again"), color = pal.muted, fontSize = 12.sp) }
                }
            }
        }
        item {
            Box2 {
                Text(t("الرواية:", "Narration:"), color = pal.muted)
                FlowRow {
                    Choice(t("حفص عن عاصم", "Hafs 'an 'Asim"), riwaya == "hafs") { riwaya = "hafs"; p.riwaya = "hafs" }
                    Choice(t("ورش عن نافع", "Warsh 'an Nafi'"), riwaya == "warsh") { riwaya = "warsh"; p.riwaya = "warsh" }
                }
                Text(t("النص والخط من مجمع الملك فهد لطباعة المصحف الشريف بالمدينة المنورة.",
                    "Text and font from the King Fahd Glorious Quran Printing Complex, Madinah."), color = pal.muted, fontSize = 12.sp)
            }
        }
        item { Text(t("الفهرس", "Index"), color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) }
        items(suras, key = { it.no }) { s ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).background(pal.card, RoundedCornerShape(12.dp))
                    .clickable { openPage = s.page(riwaya) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${s.no}", color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp))
                Text(s.name, color = pal.ink, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(t("ص ", "p. ") + s.page(riwaya), color = pal.muted, fontSize = 12.sp)
            }
        }
    }
    openPage?.let { start ->
        QuranReader(riwaya, start, onReached = { pg ->
            if (Khatmah.isActive(p) && Khatmah.reached(ctx, pg)) done = true
            last = p.lastPage
        }) { openPage = null; last = p.lastPage }
    }
    if (done) {
        AlertDialog(
            onDismissRequest = { done = false },
            containerColor = if (pal.dark) Color(0xFF17302A) else Color.White,
            icon = { Icon(Icons.Filled.MenuBook, null, tint = pal.gold) },
            title = { Text(t("مبارك! أتممت ختمة القرآن", "Congratulations! You completed the Quran"), color = pal.gold, fontWeight = FontWeight.Bold) },
            text = { Text(t("تقبّل الله منك. هل تبدأ ختمة جديدة بالمدة نفسها؟", "May Allah accept it from you. Start a new khatmah with the same length?"), color = pal.ink) },
            confirmButton = { Button(onClick = { Khatmah.start(p, p.khatmahDays); last = 0; done = false }) { Text(t("ختمة جديدة", "New khatmah"), color = Color.Black) } },
            dismissButton = { TextButton(onClick = { p.khatmahStart = 0; active = false; done = false }) { Text(t("لاحقاً", "Later"), color = pal.muted) } }
        )
    }
}

/** قارئ المصحف صفحةً صفحة */
@Composable
fun QuranReader(riwaya: String, startPage: Int, onReached: (Int) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    var ayat by remember { mutableStateOf<List<Aya>?>(null) }
    var suras by remember { mutableStateOf<List<Sura>>(emptyList()) }
    var basmala by remember { mutableStateOf("") }
    LaunchedEffect(riwaya) { withContext(Dispatchers.IO) {
        ayat = QuranData.ayat(ctx, riwaya); suras = QuranData.suras(ctx)
        // البسملة بنصّها من مصحف المجمع (الفاتحة 1 برواية حفص) دون رقم الآية
        basmala = QuranData.aya(ctx, 1, 1, "hafs")?.text?.substringBeforeLast('\u00A0') ?: ""
    } }
    val font = remember(riwaya) { QuranData.font(riwaya) }
    val hafsFont = remember { QuranData.font("hafs") }
    val pager = rememberPagerState(initialPage = startPage - 1) { QuranData.PAGES }
    LaunchedEffect(pager.currentPage) { p.readerPage = pager.currentPage + 1 }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(if (pal.dark) Color(0xFF0E1C17) else Color(0xFFFBF7EC))) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val pg = pager.currentPage + 1
                val first = ayat?.firstOrNull { it.page == pg }
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, t("إغلاق", "Close"), tint = pal.ink) }
                    Text(first?.let { a -> (suras.getOrNull(a.sura - 1)?.name ?: "") + "  ·  " + t("الجزء ${a.juz}", "Juz ${a.juz}") } ?: "",
                        color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text("$pg", color = pal.muted)
                    IconButton(onClick = {
                        Review.report(ctx, RItem("quran-page-$riwaya-$pg", RType.QURAN, t("صفحة $pg", "Page $pg"),
                            ayat?.filter { it.page == pg }?.joinToString("\n") { it.text } ?: "", t("مصحف المجمع، رواية ", "KFGQPC Mushaf, ") + riwaya),
                            t("خطأ في صفحة المصحف", "Mushaf page error"), t("(اكتب موضع الخطأ)", "(describe the error)"))
                    }) { Icon(Icons.Filled.Flag, t("إبلاغ عن خطأ", "Report an error"), tint = pal.muted) }
                }
                // الصفحات من اليمين إلى اليسار كالمصحف
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 1) { index ->
                        val list = ayat?.filter { it.page == index + 1 }.orEmpty()
                        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                            items(list.size) { i ->
                                val a = list[i]
                                if (a.aya == 1) {
                                    Text(t("سُورَةُ ", "Surah ") + (suras.getOrNull(a.sura - 1)?.ar ?: ""), color = pal.gold, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp)
                                            .background(pal.gold.copy(alpha = .12f), RoundedCornerShape(12.dp)).padding(8.dp))
                                    // البسملة تُعرض بخط المجمع قبل كل سورة عدا الفاتحة (هي آيتها الأولى) والتوبة
                                    if (a.sura != 9 && !(a.sura == 1 && riwaya == "hafs")) Text(basmala,
                                        fontFamily = hafsFont, fontSize = (24 * p.quranScale).sp, color = pal.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                                }
                                Text(a.text, fontFamily = font, fontSize = (24 * p.quranScale).sp, lineHeight = (46 * p.quranScale).sp, color = pal.ink,
                                    textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { onReached(pager.currentPage + 1) }, modifier = Modifier.weight(1f)) {
                        IconLabel(Icons.Filled.Bookmark, t("وصلتُ إلى هنا (ص ${pager.currentPage + 1})", "I reached here (p. ${pager.currentPage + 1})"))
                    }
                }
            }
        }
    }
}

/* ---------- تذكير الوِرد اليومي ---------- */
object KhatmahReminder {
    fun scheduleNext(ctx: Context) {
        val p = Prefs(ctx)
        val am = ctx.getSystemService(android.app.AlarmManager::class.java)
        val pi = android.app.PendingIntent.getBroadcast(ctx, 700, android.content.Intent(ctx, KhatmahReceiver::class.java),
            android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
        am.cancel(pi)
        if (!Khatmah.isActive(p) || !p.wirdOn) return
        var at = java.time.LocalDate.now().atTime(p.wirdHour, 0)
        if (!at.isAfter(java.time.LocalDateTime.now())) at = at.plusDays(1)
        am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, at.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(), pi)
    }
}

class KhatmahReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(c: Context, i: android.content.Intent) {
        val p = Prefs(c); Lang.load(p)
        val rem = Khatmah.remainingToday(p)
        if (Khatmah.isActive(p) && rem > 0) {
            val title = t("حان وقت وِرد القرآن", "Time for your Quran portion")
            val body = t("بقي لك $rem صفحة من وِرد اليوم.", "$rem pages left in today's portion.")
            if (Remind.notif(c)) Notifier.show(c, 7100, title, body)
            if (Remind.card(c)) Overlay.show(c, "$title\n$body", listOf(
                Overlay.Action(t("اقرأ الآن", "Read now"), primary = true) { cx ->
                    cx.startActivity(android.content.Intent(cx, MainActivity::class.java).putExtra(NavReq.OPEN_QURAN, true)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP))
                },
                Overlay.Action(t("لاحقاً", "Later")) { }
            ), voice = "wird_time")
        }
        KhatmahReminder.scheduleNext(c)
    }
}
