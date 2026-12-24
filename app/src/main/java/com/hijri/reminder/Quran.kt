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
