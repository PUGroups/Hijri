package com.hijri.reminder

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.zip.GZIPInputStream

/**
 * صفحات المصحف سطراً بسطر كما في المصحف المطبوع (604 صفحة × 15 سطراً).
 * المصدر: إصدار مجمع الملك فهد 3.0 لروايتي حفص وورش، بترتيب الصفحات والأسطر من مشروع quran-ws/quran-text
 * (CC BY 4.0). النص يُعرض بحروفه وعلاماته كما هي — لا يُعاد كتابته — ويُرسم بخط المجمع الخاص بكل رواية.
 */
data class MLine(val type: Char, val juz: Int, val sura: Int, val text: String)

object MushafData {
    const val PAGES = 604
    private val cache = HashMap<String, Array<List<MLine>>>()

    fun pages(ctx: Context, riwaya: String): Array<List<MLine>> = synchronized(cache) {
        cache.getOrPut(riwaya) {
            val out = Array(PAGES) { ArrayList<MLine>(16) }
            GZIPInputStream(ctx.assets.open("mushaf/${if (riwaya == "warsh") "warsh" else "hafs"}.tsv.gz"))
                .bufferedReader(Charsets.UTF_8).useLines { ls ->
                    ls.forEach { l ->
                        val f = l.split('\t')
                        if (f.size >= 5) out[f[0].toInt() - 1] += MLine(f[1][0], f[2].toIntOrNull() ?: 0, f[3].toIntOrNull() ?: 0, f[4])
                    }
                }
            // سورة السطر النصي = آخر سورة بدأت قبله (عمود السورة محفوظ لكل سطر نصي)
            @Suppress("UNCHECKED_CAST")
            (out as Array<List<MLine>>)
        }
    }

    /** الصفحة الأولى لكل سورة في كل رواية */
    private var suraPages: List<IntArray>? = null
    fun suraPage(ctx: Context, sura: Int, riwaya: String): Int {
        val sp = suraPages ?: ctx.assets.open("mushaf/suras.tsv").bufferedReader().readLines().filter { it.isNotBlank() }
            .map { l -> l.split('\t').let { intArrayOf(it[1].toInt(), it[2].toInt()) } }.also { suraPages = it }
        return sp.getOrNull(sura - 1)?.get(if (riwaya == "warsh") 1 else 0) ?: 1
    }

    /** صفحتا سجدتي الانشقاق ٢١ والعلق ٢٠ في مصحف ورش (تحقّق سكربت البناء أن في كلٍّ منهما علامة ۩ واحدة لهذه السورة فقط) */
    val WARSH_NON_MALIKI_SAJDA_PAGES = setOf(589, 598)
    fun lineText(l: MLine, page: Int, riwaya: String, sajda11: Boolean) =
        if (sajda11 && riwaya == "warsh" && page in WARSH_NON_MALIKI_SAJDA_PAGES) l.text.replace("\u06E9", "") else l.text

    private val fonts = HashMap<String, FontFamily>()
    fun font(ctx: Context, riwaya: String): FontFamily = synchronized(fonts) {
        fonts.getOrPut(riwaya) {
            val tf = runCatching {
                androidx.core.content.res.ResourcesCompat.getFont(ctx, if (riwaya == "warsh") R.font.mushaf_warsh else R.font.mushaf_hafs)
            }.getOrNull()
            if (tf != null) FontFamily(androidx.compose.ui.text.font.Typeface(tf)) else FontFamily.Default
        }
    }
}

/** قارئ المصحف: الصفحات من اليمين إلى اليسار، وكل سطر مضبوط على عرض الصفحة كما في المطبوع */
@Composable
fun QuranReader(riwaya: String, startPage: Int, onReached: (Int) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    var pages by remember { mutableStateOf<Array<List<MLine>>?>(null) }
    var suras by remember { mutableStateOf<List<Sura>>(emptyList()) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(riwaya) {
        val r = withContext(Dispatchers.IO) { runCatching { MushafData.pages(ctx, riwaya) to QuranData.suras(ctx) } }
        r.onSuccess { pages = it.first; suras = it.second }.onFailure { failed = true }
    }
    val font = remember(riwaya) { MushafData.font(ctx.applicationContext, riwaya) }
    val pager = rememberPagerState(initialPage = (startPage - 1).coerceIn(0, MushafData.PAGES - 1)) { MushafData.PAGES }
    LaunchedEffect(pager.currentPage) { p.readerPage = pager.currentPage + 1 }
    var sajda11 by remember { mutableStateOf(p.warshSajda11) }
    val paper = if (pal.dark) Color(0xFF0E1C17) else Color(0xFFFBF7EC)
    val ink = if (pal.dark) Color(0xFFEDE6D3) else Color(0xFF1B1B1B)

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(paper)) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val pg = pager.currentPage + 1
                val first = pages?.get(pg - 1)?.firstOrNull { it.type == 'A' }
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, t("إغلاق", "Close"), tint = pal.ink) }
                    Text(first?.let { a -> (suras.getOrNull(a.sura - 1)?.name ?: "") + "  ·  " + t("الجزء ${a.juz}", "Juz ${a.juz}") } ?: "",
                        color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    if (riwaya == "warsh") TextButton(onClick = { sajda11 = !sajda11; p.warshSajda11 = sajda11 }) {
                        Text(if (sajda11) t("السجدات ١١", "Sajdas 11") else t("السجدات ١٣", "Sajdas 13"), color = pal.gold, fontSize = 13.sp)
                    }
                    Text("$pg", color = pal.muted)
                    IconButton(onClick = {
                        val txt = pages?.get(pg - 1)?.filter { it.type != 'S' }?.joinToString("\n") { it.text } ?: ""
                        Review.report(ctx, RItem("quran-page-$riwaya-$pg", RType.QURAN, t("صفحة $pg", "Page $pg"), txt,
                            t("مصحف المجمع، رواية ", "KFGQPC Mushaf, ") + (if (riwaya == "warsh") t("ورش", "Warsh") else t("حفص", "Hafs"))),
                            t("خطأ في صفحة المصحف", "Mushaf page error"), t("(اكتب موضع الخطأ)", "(describe the error)"))
                    }) { Icon(Icons.Filled.Flag, t("إبلاغ عن خطأ", "Report an error"), tint = pal.muted) }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 1) { index ->
                        val lines = pages?.get(index)
                        when {
                            failed -> Text(t("تعذّر فتح المصحف", "Could not open the Mushaf"), color = pal.muted, modifier = Modifier.padding(24.dp))
                            lines == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = pal.gold) }
                            else -> MushafPage(index + 1, lines.map { it.copy(text = MushafData.lineText(it, index + 1, riwaya, sajda11)) }, suras, font, ink, pal.gold)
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

@Composable
private fun MushafPage(page: Int, lines: List<MLine>, suras: List<Sura>, font: FontFamily, ink: Color, gold: Color) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 4.dp)) {
        val wPx = with(density) { maxWidth.toPx() }
        val slotH = maxHeight / 15
        // مقاس خط واحد للصفحة: أعرض سطر يملأ العرض، ولا يتجاوز ارتفاع السطر
        val size = remember(page, wPx, slotH) {
            val base = 40f
            val widest = lines.filter { it.type == 'A' || it.type == 'B' }.maxOfOrNull {
                measurer.measure(it.text, TextStyle(fontFamily = font, fontSize = base.sp), maxLines = 1, softWrap = false).size.width
            } ?: 1
            val byWidth = base * wPx * 0.96f / widest.coerceAtLeast(1)
            val byHeight = with(density) { (slotH * 0.52f).toPx().toSp().value }
            minOf(byWidth, byHeight, if (page <= 2) byWidth * 0.8f else byWidth)
        }
        val centered = page <= 2
        Column(Modifier.fillMaxSize(), verticalArrangement = if (centered) Arrangement.Center else Arrangement.Top) {
            lines.forEach { l ->
                Box(Modifier.fillMaxWidth().height(slotH), contentAlignment = Alignment.Center) {
                    when (l.type) {
                        'S' -> Box(Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.82f).border(1.5.dp, gold, RoundedCornerShape(10.dp))
                            .background(gold.copy(alpha = .10f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                            Text("سُورَةُ " + (suras.getOrNull(l.sura - 1)?.ar ?: ""), color = gold, fontWeight = FontWeight.Bold, fontSize = (size * 0.85f).sp, maxLines = 1)
                        }
                        'B' -> Text(l.text, fontFamily = font, fontSize = size.sp, color = ink, maxLines = 1, softWrap = false)
                        else -> {
                            val words = l.text.split(' ')
                            if (centered || words.size < 2) Text(l.text, fontFamily = font, fontSize = size.sp, color = ink, maxLines = 1, softWrap = false)
                            else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                words.forEach { Text(it, fontFamily = font, fontSize = size.sp, color = ink, maxLines = 1, softWrap = false) }
                            }
                        }
                    }
                }
            }
        }
    }
}
