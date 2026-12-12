package com.hijri.reminder

import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.LocalDate
import kotlin.math.*

/* ===================== البيانات ===================== */
enum class Art { SEED, BUD, FLOWER, BOUQUET, GARDEN, SUN, SHIELD, CROWN }

data class PStats(val total: Int, val fullDays: Int, val curStreak: Int, val maxStreak: Int, val fajrMax: Int)

data class Badge(
    val id: String, val ar: String, val en: String, val descAr: String, val descEn: String,
    val art: Art, val color: Color, val target: Int, val metric: (PStats) -> Int
) {
    val title get() = t(ar, en)
    val desc get() = t(descAr, descEn)
    fun progress(s: PStats) = metric(s).coerceAtMost(target)
    fun earned(s: PStats) = metric(s) >= target
}

object Rewards {
    private val ROSE = Color(0xFFE57399); private val PINK = Color(0xFFF2A7C3); private val LILAC = Color(0xFFB79CE8)
    private val SUNC = Color(0xFFF6B93B); private val BRONZE = Color(0xFFCD7F32); private val SILVER = Color(0xFFC9D1D9)
    private val GOLD = Color(0xFFD4AF37); private val EMERALD = Color(0xFF2FA37A)

    val BADGES = listOf(
        Badge("seed", "البذرة الأولى", "The first seed", "سجّلت أول صلاة في وقتها", "You marked your first prayer on time", Art.SEED, EMERALD, 1) { it.total },
        Badge("day", "زهرة اليوم", "Flower of the day", "أدّيت الصلوات الخمس في يوم واحد", "All five prayers in one day", Art.FLOWER, PINK, 1) { it.fullDays },
        Badge("s3", "برعم الثبات", "Bud of steadfastness", "3 أيام متتالية بالصلوات الخمس", "3 days in a row, 5/5", Art.BUD, LILAC, 3) { it.maxStreak },
        Badge("s7", "وردة الأسبوع", "Rose of the week", "7 أيام متتالية بالصلوات الخمس", "7 days in a row, 5/5", Art.FLOWER, ROSE, 7) { it.maxStreak },
        Badge("f7", "نور الفجر", "Light of Fajr", "صلاة الفجر 7 أيام متتالية", "Fajr 7 days in a row", Art.SUN, SUNC, 7) { it.fajrMax },
        Badge("s14", "باقة المحافظة", "Bouquet of devotion", "14 يوماً متتالية بالصلوات الخمس", "14 days in a row, 5/5", Art.BOUQUET, ROSE, 14) { it.maxStreak },
        Badge("t100", "الدرع البرونزي", "Bronze shield", "100 صلاة مسجّلة في وقتها", "100 prayers on time", Art.SHIELD, BRONZE, 100) { it.total },
        Badge("s30", "حديقة الشهر", "Garden of the month", "30 يوماً متتالية بالصلوات الخمس", "30 days in a row, 5/5", Art.GARDEN, PINK, 30) { it.maxStreak },
        Badge("f30", "حارس الفجر", "Guardian of Fajr", "صلاة الفجر 30 يوماً متتالية", "Fajr 30 days in a row", Art.SUN, GOLD, 30) { it.fajrMax },
        Badge("t500", "الدرع الفضي", "Silver shield", "500 صلاة مسجّلة في وقتها", "500 prayers on time", Art.SHIELD, SILVER, 500) { it.total },
        Badge("t1000", "الدرع الذهبي", "Golden shield", "1000 صلاة مسجّلة في وقتها", "1000 prayers on time", Art.SHIELD, GOLD, 1000) { it.total },
        Badge("s100", "تاج المئة يوم", "Crown of 100 days", "100 يوم متتالٍ بالصلوات الخمس", "100 days in a row, 5/5", Art.CROWN, EMERALD, 100) { it.maxStreak },
    )

    fun stats(ctx: Context): PStats {
        val p = Prefs(ctx); val today = LocalDate.now()
        var total = 0; var full = 0; var run = 0; var maxRun = 0; var fRun = 0; var fMax = 0
        for (back in 730 downTo 0) {
            val d = today.minusDays(back.toLong()).toString()
            val c = (0..4).count { p.prayed(d, it) }
            total += c
            if (c == 5) { full++; run++; maxRun = max(maxRun, run) } else if (back != 0) run = 0
            if (p.prayed(d, 0)) { fRun++; fMax = max(fMax, fRun) } else if (back != 0) fRun = 0
        }
        return PStats(total, full, run, maxRun, fMax)
    }

    fun earnedIds(ctx: Context): Set<String> { val s = stats(ctx); return BADGES.filter { it.earned(s) }.map { it.id }.toSet() }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("rewards", Context.MODE_PRIVATE)

    /** الأوسمة الجديدة التي لم يرها المستخدم بعد، وتُعلَّم كمُشاهَدة */
    fun takeNew(ctx: Context): List<Badge> {
        val seen = prefs(ctx).getStringSet("seen", emptySet())!!
        val new = earnedIds(ctx) - seen
        if (new.isNotEmpty()) prefs(ctx).edit().putStringSet("seen", seen + new).apply()
        return BADGES.filter { it.id in new }
    }

    /** يُستدعى من زر «نعم، أدّيتها» في الإشعار: إشعار بوسام جديد دون تعليمه كمُشاهَد */
    fun notifyIfNew(ctx: Context) {
        Lang.load(Prefs(ctx))
        val pr = prefs(ctx)
        val seen = pr.getStringSet("seen", emptySet())!! + pr.getStringSet("notified", emptySet())!!
        val new = BADGES.filter { it.id in (earnedIds(ctx) - seen) }
        if (new.isEmpty()) return
        pr.edit().putStringSet("notified", pr.getStringSet("notified", emptySet())!! + new.map { it.id }).apply()
        runCatching {
            NotificationManagerCompat.from(ctx).notify(7000, NotificationCompat.Builder(ctx, Notifier.CH)
                .setSmallIcon(R.drawable.ic_notification).setColor(0xFFD4AF37.toInt())
                .setContentTitle(t("مبارك! وسام جديد: ", "Congratulations! New badge: ") + new.last().title)
                .setContentText(new.last().desc).setAutoCancel(true).build())
        }
    }

    /** إشارة لعرض الاحتفال داخل التطبيق */
    val celebrate = mutableStateOf<List<Badge>>(emptyList())
    fun check(ctx: Context) { val n = takeNew(ctx); if (n.isNotEmpty()) celebrate.value = n }
}

/* ===================== الرسوم ===================== */
private fun DrawScope.petal(c: Offset, len: Float, w: Float, angle: Float, color: Color) {
    rotate(angle, c) {
        drawOval(color, Offset(c.x - w / 2, c.y - len), Size(w, len))
    }
}

private fun DrawScope.flower(c: Offset, r: Float, color: Color, petals: Int = 8) {
    val dark = Color(color.red * .8f, color.green * .8f, color.blue * .8f)
    for (i in 0 until petals) petal(c, r, r * .62f, i * 360f / petals + 360f / petals / 2, dark)
    for (i in 0 until petals) petal(c, r * .9f, r * .52f, i * 360f / petals, color)
    drawCircle(Color(0xFFF6D365), r * .32f, c)
    drawCircle(Color(0xFFE0A526), r * .32f, c, style = Stroke(r * .06f))
}

private fun DrawScope.leaf(base: Offset, len: Float, angle: Float) {
    rotate(angle, base) { drawOval(Color(0xFF3FA66B), Offset(base.x - len * .22f, base.y - len), Size(len * .44f, len)) }
}

private fun DrawScope.stem(from: Offset, to: Offset, w: Float) = drawLine(Color(0xFF2F8A57), from, to, strokeWidth = w)

private fun DrawScope.shieldPath(c: Offset, w: Float, h: Float) = Path().apply {
    moveTo(c.x, c.y - h / 2)
    cubicTo(c.x + w * .25f, c.y - h * .42f, c.x + w * .45f, c.y - h * .45f, c.x + w / 2, c.y - h * .38f)
    cubicTo(c.x + w / 2, c.y + h * .05f, c.x + w * .3f, c.y + h * .35f, c.x, c.y + h / 2)
    cubicTo(c.x - w * .3f, c.y + h * .35f, c.x - w / 2, c.y + h * .05f, c.x - w / 2, c.y - h * .38f)
    cubicTo(c.x - w * .45f, c.y - h * .45f, c.x - w * .25f, c.y - h * .42f, c.x, c.y - h / 2)
    close()
}

private fun DrawScope.crescentStar(c: Offset, r: Float, color: Color, bg: Color) {
    drawCircle(color, r, c)
    drawCircle(bg, r * .82f, Offset(c.x + r * .38f, c.y - r * .18f))
    val sc = Offset(c.x + r * .55f, c.y - r * .1f); val sr = r * .32f
    val star = Path()
    for (i in 0 until 10) {
        val a = -PI / 2 + i * PI / 5; val rr = if (i % 2 == 0) sr else sr * .45f
        val p = Offset(sc.x + (rr * cos(a)).toFloat(), sc.y + (rr * sin(a)).toFloat())
        if (i == 0) star.moveTo(p.x, p.y) else star.lineTo(p.x, p.y)
    }
    star.close(); drawPath(star, color)
}

@Composable
fun BadgeArt(b: Badge, locked: Boolean, modifier: Modifier = Modifier) {
    val pal = LocalPal.current
    val grey = remember { androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) }) }
    Canvas(modifier.drawWithContent {
        if (!locked) drawContent()
        else drawIntoCanvas { cv ->
            val paint = androidx.compose.ui.graphics.Paint().apply { colorFilter = grey; alpha = .45f }
            cv.saveLayer(androidx.compose.ui.geometry.Rect(Offset.Zero, size), paint)
            drawContent()
            cv.restore()
        }
    }) {
        val c = Offset(size.width / 2, size.height / 2); val r = size.minDimension / 2
        // هالة
        drawCircle(Brush.radialGradient(listOf(b.color.copy(alpha = .35f), Color.Transparent), c, r), r, c)
        val col = b.color
        when (b.art) {
            Art.SEED -> {
                drawOval(Color(0xFF8B5A2B), Offset(c.x - r * .55f, c.y + r * .35f), Size(r * 1.1f, r * .35f))
                stem(Offset(c.x, c.y + r * .45f), Offset(c.x, c.y - r * .1f), r * .08f)
                leaf(Offset(c.x, c.y), r * .5f, -50f); leaf(Offset(c.x, c.y - r * .05f), r * .45f, 55f)
            }
            Art.BUD -> {
                stem(Offset(c.x, c.y + r * .7f), Offset(c.x, c.y - r * .1f), r * .08f)
                leaf(Offset(c.x, c.y + r * .35f), r * .42f, -55f); leaf(Offset(c.x, c.y + r * .45f), r * .38f, 55f)
                drawOval(col, Offset(c.x - r * .22f, c.y - r * .6f), Size(r * .44f, r * .6f))
                drawOval(Color(0xFF3FA66B), Offset(c.x - r * .26f, c.y - r * .22f), Size(r * .52f, r * .22f))
            }
            Art.FLOWER -> {
                stem(Offset(c.x, c.y + r * .85f), c, r * .08f)
                leaf(Offset(c.x, c.y + r * .55f), r * .4f, -55f)
                flower(Offset(c.x, c.y - r * .15f), r * .55f, col)
            }
            Art.BOUQUET -> {
                val base = Offset(c.x, c.y + r * .75f)
                listOf(-28f to Color(0xFFF2A7C3), 28f to Color(0xFFB79CE8), 0f to col).forEach { (ang, fc) ->
                    val a = Math.toRadians(ang.toDouble())
                    val top = Offset(c.x + (r * .55f * sin(a)).toFloat(), c.y - r * .25f - (r * .1f * cos(a)).toFloat())
                    stem(base, top, r * .06f); flower(top, r * .32f, fc, 7)
                }
                drawRect(Color(0xFFE9D8A6), Offset(c.x - r * .16f, c.y + r * .5f), Size(r * .32f, r * .2f))
            }
            Art.GARDEN -> {
                drawArc(Color(0xFF3FA66B), 180f, 180f, true, Offset(c.x - r * .9f, c.y + r * .3f), Size(r * 1.8f, r * .9f))
                listOf(-.55f to Color(0xFFF2A7C3), -.18f to col, .2f to Color(0xFFB79CE8), .55f to Color(0xFFF6B93B)).forEachIndexed { i, (dx, fc) ->
                    val top = Offset(c.x + r * dx, c.y - r * (if (i % 2 == 0) .1f else .3f))
                    stem(Offset(top.x, c.y + r * .5f), top, r * .05f); flower(top, r * .24f, fc, 6)
                }
            }
            Art.SUN -> {
                for (i in 0 until 12) rotate(i * 30f, c) {
                    drawLine(col, Offset(c.x, c.y - r * .55f), Offset(c.x, c.y - r * .8f), strokeWidth = r * .08f)
                }
                drawCircle(col, r * .42f, c)
                drawCircle(Color(0xFFFFE08A), r * .3f, c)
                drawRect(Color(0xFF1D4036).copy(alpha = .7f), Offset(c.x - r, c.y + r * .25f), Size(r * 2, r * .1f))
            }
            Art.SHIELD, Art.CROWN -> {
                val w = r * 1.35f; val h = r * 1.6f
                val sp = shieldPath(c, w, h)
                drawPath(sp, Brush.verticalGradient(listOf(col, Color(col.red * .6f, col.green * .6f, col.blue * .6f)), c.y - h / 2, c.y + h / 2))
                drawPath(sp, Color.White.copy(alpha = .55f), style = Stroke(r * .05f))
                scale(.8f, c) { drawPath(shieldPath(c, w, h), Color.Black.copy(alpha = .15f), style = Stroke(r * .04f)) }
                crescentStar(Offset(c.x - r * .05f, c.y), r * .32f, Color.White.copy(alpha = .92f), Color(col.red * .8f, col.green * .8f, col.blue * .8f))
                if (b.art == Art.CROWN) {
                    val cr = Path().apply {
                        moveTo(c.x - r * .45f, c.y - h / 2 - r * .02f); lineTo(c.x - r * .45f, c.y - h / 2 - r * .32f)
                        lineTo(c.x - r * .22f, c.y - h / 2 - r * .15f); lineTo(c.x, c.y - h / 2 - r * .4f)
                        lineTo(c.x + r * .22f, c.y - h / 2 - r * .15f); lineTo(c.x + r * .45f, c.y - h / 2 - r * .32f)
                        lineTo(c.x + r * .45f, c.y - h / 2 - r * .02f); close()
                    }
                    drawPath(cr, Color(0xFFD4AF37))
                }
            }
        }
        if (locked) {
            // قفل
            drawRoundRect(Color(0xFF555555), Offset(c.x - r * .22f, c.y - r * .02f), Size(r * .44f, r * .34f), androidx.compose.ui.geometry.CornerRadius(r * .06f))
            drawArc(Color(0xFF555555), 180f, 180f, false, Offset(c.x - r * .15f, c.y - r * .25f), Size(r * .3f, r * .46f), style = Stroke(r * .07f))
        }
    }
}

/* ===================== الشاشة ===================== */
@Composable
fun RewardsTab() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val s = remember { Rewards.stats(ctx) }
    LaunchedEffect(Unit) { Rewards.check(ctx) }
    val earned = Rewards.BADGES.count { it.earned(s) }
    var open by remember { mutableStateOf<Badge?>(null) }
    val next = Rewards.BADGES.firstOrNull { !it.earned(s) }

    LazyColumn {
        item {
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, null, tint = pal.gold, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("أوسمتك", "Your badges"), color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Text("$earned/${Rewards.BADGES.size}", color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Text(t("«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ» — متفق عليه",
                    "“The most beloved deeds to Allah are the most consistent, even if small.” — Agreed upon"),
                    color = pal.hadith, fontSize = 14.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 6.dp))
                if (next != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(t("الوسام القادم: ", "Next badge: ") + next.title, color = pal.ink, fontWeight = FontWeight.Bold)
                    Text(next.desc, color = pal.muted, fontSize = 12.sp)
                    LinearProgressIndicator(progress = { next.progress(s) / next.target.toFloat() }, color = pal.gold, trackColor = pal.gold.copy(alpha = .12f),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(8.dp))
                    Text("${next.progress(s)} / ${next.target}", color = pal.gold, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
        items(Rewards.BADGES.chunked(3).size) { row ->
            Row(Modifier.fillMaxWidth()) {
                Rewards.BADGES.chunked(3)[row].forEach { b ->
                    val got = b.earned(s)
                    Column(
                        Modifier.weight(1f).padding(4.dp).background(pal.card, RoundedCornerShape(16.dp)).clickable { open = b }.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BadgeArt(b, !got, Modifier.size(78.dp))
                        Text(b.title, color = if (got) pal.ink else pal.muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center, maxLines = 2, lineHeight = 15.sp, modifier = Modifier.padding(top = 4.dp))
                        if (!got) Text("${b.progress(s)}/${b.target}", color = pal.muted, fontSize = 11.sp)
                    }
                }
                repeat(3 - Rewards.BADGES.chunked(3)[row].size) { Spacer(Modifier.weight(1f)) }
            }
        }
        item {
            Text(t("الأوسمة للتشجيع على المداومة فقط، والأجر عند الله وحده. أخلص النية، ولا تجعل العدّاد غاية.",
                "Badges are only to encourage consistency; the reward is with Allah alone. Keep your intention sincere."),
                color = pal.muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 10.dp))
        }
    }
    open?.let { b -> BadgeDialog(b, b.earned(s), s, celebrate = false) { open = null } }
}

@Composable
fun BadgeDialog(b: Badge, got: Boolean, s: PStats?, celebrate: Boolean, onClose: () -> Unit) {
    val pal = LocalPal.current
    val inf = rememberInfiniteTransition(label = "c")
    val tm by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "t")
    val pop by animateFloatAsState(if (celebrate) 1f else 1f, tween(500), label = "p")
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = if (pal.dark) Color(0xFF17302A) else Color.White,
        title = null,
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                    if (celebrate && got) Canvas(Modifier.fillMaxSize()) {
                        val colors = listOf(Color(0xFFD4AF37), Color(0xFFE57399), Color(0xFF2FA37A), Color(0xFFB79CE8), Color(0xFFF6B93B))
                        for (i in 0 until 36) {
                            val seed = i * 37.3f
                            val x = (sin(seed) * .5f + .5f) * size.width
                            val y = ((tm + i / 36f) % 1f) * size.height
                            rotate(tm * 360f + seed, Offset(x, y)) {
                                drawRect(colors[i % colors.size], Offset(x, y), Size(10f, 5f))
                            }
                        }
                    }
                    BadgeArt(b, !got, Modifier.size(150.dp * pop))
                }
                if (celebrate && got) Text(t("مبارك! حصلت على وسام جديد", "Congratulations! New badge"), color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(b.title, color = pal.ink, fontWeight = FontWeight.Bold, fontSize = 20.sp, textAlign = TextAlign.Center)
                Text(b.desc, color = pal.muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                if (!got && s != null) {
                    LinearProgressIndicator(progress = { b.progress(s) / b.target.toFloat() }, color = pal.gold, trackColor = pal.gold.copy(alpha = .12f),
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(8.dp))
                    Text("${b.progress(s)} / ${b.target}", color = pal.gold, modifier = Modifier.padding(top = 4.dp))
                }
                if (celebrate && got) Text(t("واصل، فأحب الأعمال إلى الله أدومها وإن قلّ.", "Keep going: the most beloved deeds are the most consistent."),
                    color = pal.hadith, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
            }
        },
        confirmButton = { Button(onClick = onClose) { Text(t("الحمد لله", "Alhamdulillah"), color = Color.Black) } }
    )
}


/** صفحة الأوسمة كاملة الشاشة */
@Composable
fun RewardsScreen(onClose: () -> Unit) {
    val pal = LocalPal.current
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize()) {
            IslamicBackground()
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                    Icon(Icons.Filled.EmojiEvents, null, tint = pal.gold, modifier = Modifier.size(26.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("الأوسمة", "Badges"), color = pal.gold, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, t("إغلاق", "Close"), tint = pal.ink) }
                }
                RewardsTab()
            }
        }
    }
}

/** بطاقة صغيرة تفتح صفحة الأوسمة */
@Composable
fun RewardsEntry(onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val s = remember { Rewards.stats(ctx) }
    val earned = Rewards.BADGES.filter { it.earned(s) }
    val next = Rewards.BADGES.firstOrNull { !it.earned(s) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).background(pal.card, RoundedCornerShape(16.dp)).clickable { onOpen() }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BadgeArt(earned.lastOrNull() ?: Rewards.BADGES[0], earned.isEmpty(), Modifier.size(54.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(t("أوسمتك", "Your badges") + "  ${earned.size}/${Rewards.BADGES.size}", color = pal.gold, fontWeight = FontWeight.Bold)
            if (next != null) Text(t("القادم: ", "Next: ") + next.title + "  (${next.progress(s)}/${next.target})", color = pal.muted, fontSize = 12.sp)
        }
        Icon(Icons.Filled.ChevronLeft.takeIf { !Lang.en } ?: Icons.Filled.ChevronRight, null, tint = pal.gold)
    }
}
