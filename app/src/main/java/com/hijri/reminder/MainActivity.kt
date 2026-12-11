@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hijri.reminder

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/* ---------- الألوان والأوضاع ---------- */
data class Pal(
    val dark: Boolean, val gold: Color, val ink: Color, val muted: Color, val card: Color,
    val bg: List<Color>, val pattern: Color, val hadith: Color, val haramTint: Color
)

val DarkPal = Pal(
    true, Color(0xFFD4AF37), Color(0xFFF3EFE3), Color(0xFF9FB5AB), Color(0xD917302A),
    listOf(Color(0xFF0B1A16), Color(0xFF0F2A22), Color(0xFF0B1A16)), Color(0x1FD4AF37), Color(0xFFFFF7D6), Color(0x8C781E1E)
)
val LightPal = Pal(
    false, Color(0xFF9C7A14), Color(0xFF14261F), Color(0xFF5B6F66), Color(0xE6FFFFFF),
    listOf(Color(0xFFF8F4E8), Color(0xFFEDE5CF), Color(0xFFF8F4E8)), Color(0x1A1F5A46), Color(0xFF3B2F05), Color(0x26A83232)
)
val LocalPal = staticCompositionLocalOf { DarkPal }
val Gold: Color @Composable get() = LocalPal.current.gold
val Ink: Color @Composable get() = LocalPal.current.ink
val Muted: Color @Composable get() = LocalPal.current.muted
val Card: Color @Composable get() = LocalPal.current.card

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifier.createChannel(this)
        ReminderWorker.schedule(this)
        DhikrWorker.schedule(this)
        Widgets.updateAll(this)
        val prefs = Prefs(this)
        Lang.load(prefs)
        setContent {
            var theme by remember { mutableIntStateOf(prefs.theme) }
            var lang by remember { mutableStateOf(prefs.lang) }
            val dark = when (theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
            val pal = if (dark) DarkPal else LightPal
            val scheme = if (dark) darkColorScheme(primary = pal.gold, surface = pal.card)
            else lightColorScheme(primary = pal.gold, surface = pal.card)
            val dir = if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
            CompositionLocalProvider(LocalLayoutDirection provides dir, LocalPal provides pal) {
                MaterialTheme(colorScheme = scheme) {
                    key(lang) {
                        App(prefs, theme, { theme = it; prefs.theme = it }, lang) {
                            lang = it; prefs.lang = it; Lang.load(prefs)
                            Notifier.createChannel(this@MainActivity); Widgets.updateAll(this@MainActivity)
                        }
                    }
                }
            }
        }
    }
}

/** خلفية بنقوش هندسية إسلامية (نجمة ثمانية) */
@Composable
fun IslamicBackground() {
    val pal = LocalPal.current
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(pal.bg))
        drawRect(Brush.radialGradient(listOf(pal.gold.copy(alpha = .18f), Color.Transparent), Offset(size.width / 2, 0f), size.width))
        val step = 80.dp.toPx()
        var y = 0f
        while (y < size.height + step) {
            var x = 0f
            while (x < size.width + step) {
                val cx = x + step / 2; val cy = y + step / 2; val r = step * .32f
                val p = Path()
                for (i in 0 until 16) {
                    val a = Math.PI * i / 8
                    val rr = if (i % 2 == 0) r else r * .55f
                    val px = cx + (rr * Math.cos(a)).toFloat(); val py = cy + (rr * Math.sin(a)).toFloat()
                    if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                }
                p.close()
                drawPath(p, pal.pattern, style = Stroke(1.2f))
                drawCircle(pal.pattern, step * .12f, Offset(cx, cy), style = Stroke(1f))
                x += step
            }
            y += step
        }
    }
}

@Composable
fun ThemeIcon(icon: ImageVector, desc: String, selected: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp).background(if (selected) Gold.copy(alpha = .25f) else Color.Transparent, CircleShape)
    ) { Icon(icon, contentDescription = desc, tint = if (selected) Gold else Muted) }
}

@Composable
fun App(prefs: Prefs, theme: Int, onTheme: (Int) -> Unit, lang: String, onLang: (String) -> Unit) {
    val ctx = LocalContext.current
    var adj by remember { mutableIntStateOf(prefs.adj) }
    var enabled by remember { mutableStateOf(prefs.enabled()) }
    var tab by remember { mutableIntStateOf(0) }
    var canOverlay by remember { mutableStateOf(Overlay.allowed(ctx)) }
    var showIntro by remember { mutableStateOf(!Overlay.allowed(ctx) && !prefs.overlayAsked) }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) canOverlay = Overlay.allowed(ctx) }
        owner.lifecycle.addObserver(o)
        onDispose { owner.lifecycle.removeObserver(o) }
    }

    val today = LocalDate.now()
    val h = HijriEngine.hijri(today, adj)

    Box(Modifier.fillMaxSize()) {
        IslamicBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp)) {
            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_crescent), null, tint = Color.Unspecified, modifier = Modifier.size(30.dp).padding(end = 6.dp))
                Text(t("التقويم الهجري", "Hijri Calendar"), color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = { onLang(if (lang == "en") "ar" else "en") }) {
                    Text(if (lang == "en") "ع" else "EN", color = Gold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                ThemeIcon(Icons.Filled.BrightnessAuto, t("النظام", "System"), theme == 0) { onTheme(0) }
                ThemeIcon(Icons.Filled.LightMode, t("فاتح", "Light"), theme == 1) { onTheme(1) }
                ThemeIcon(Icons.Filled.DarkMode, t("داكن", "Dark"), theme == 2) { onTheme(2) }
            }
            ScrollableTabRow(selectedTabIndex = tab, containerColor = Color.Transparent, contentColor = Gold, edgePadding = 0.dp) {
                listOf(t("اليوم", "Today"), t("التقويم", "Calendar"), t("القادم", "Upcoming"), t("الفضائل", "Virtues"), t("الإعدادات", "Settings")).forEachIndexed { i, t ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
                }
            }
            Spacer(Modifier.height(8.dp))
            when (tab) {
                0 -> TodayTab(today, h, adj, enabled)
                1 -> CalendarTab(today, adj, enabled)
                2 -> UpcomingTab(today, adj, enabled)
                3 -> FadailTab()
                4 -> SettingsTab(prefs, adj, { adj = it; prefs.adj = it; Widgets.updateAll(ctx) }, enabled,
                    { c, on -> prefs.set(c, on); enabled = prefs.enabled(); Widgets.updateAll(ctx) }, canOverlay)
            }
        }
    }

    if (showIntro) OverlayIntroDialog(
        onOpen = { prefs.overlayAsked = true; showIntro = false; ctx.startActivity(Overlay.permissionIntent(ctx)) },
        onLater = { prefs.overlayAsked = true; showIntro = false }
    )
}

@Composable
fun OverlayIntroDialog(onOpen: () -> Unit, onLater: () -> Unit) {
    AlertDialog(
        onDismissRequest = onLater,
        containerColor = if (LocalPal.current.dark) Color(0xFF17302A) else Color.White,
        icon = { Icon(Icons.Filled.AutoAwesome, null, tint = Gold) },
        title = { Text(t("تذكير فوق التطبيقات", "Reminder over other apps"), color = Gold, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(t("يعرض التطبيق شريطاً رقيقاً أعلى الشاشة فيه ذكر أو تذكير بالأيام الفاضلة وفائدتها، كل مدة تحددها أنت. يختفي بلمسة أو تلقائياً بعد ثوانٍ.", "The app shows a slim bar at the top of the screen with a dhikr or a reminder of virtuous days and their benefit, at an interval you choose. It disappears with a tap or automatically after a few seconds."), color = Ink, lineHeight = 24.sp)
                Spacer(Modifier.height(10.dp))
                Text(t("طريقة التفعيل:", "How to enable:"), color = Gold, fontWeight = FontWeight.Bold)
                listOf(
                    t("1. اضغط «فتح الإعدادات».", "1. Tap “Open settings”."),
                    t("2. اختر «التقويم الهجري» من القائمة إن ظهرت.", "2. Choose “Hijri Calendar” from the list if shown."),
                    t("3. فعّل «السماح بالظهور فوق التطبيقات».", "3. Turn on “Allow display over other apps”."),
                    t("4. ارجع إلى التطبيق، ومن «الإعدادات» حدّد المدة ونوع التذكير، وجرّب الشريط.", "4. Return to the app, choose the interval and content in Settings, and try the bar.")
                ).forEach { Text(it, color = Ink, lineHeight = 24.sp) }
            }
        },
        confirmButton = { Button(onClick = onOpen) { Text(t("فتح الإعدادات", "Open settings"), color = Color.Black) } },
        dismissButton = { TextButton(onClick = onLater) { Text(t("لاحقاً", "Later"), color = Muted) } }
    )
}

@Composable
fun Box2(content: @Composable ColumnScope.() -> Unit) =
    Column(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .background(Card, RoundedCornerShape(16.dp)).padding(14.dp), content = content
    )

@Composable
fun SectionTitle(icon: ImageVector, title: String) =
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)) {
        Icon(icon, null, tint = Gold, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, color = Gold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }

@Composable
fun IconLabel(icon: ImageVector, text: String, color: Color = Color.Black) {
    Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text(text, color = color)
}

@Composable
fun TodayTab(today: LocalDate, h: HDate, adj: Int, enabled: Set<Cat>) {
    val g = today.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Lang.locale))
    LazyColumn {
        item {
            Box2 {
                Text(h.toString(), color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(g, color = Muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                HijriEngine.eventsOn(today, adj).filter { it.cat in enabled }.forEach {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                        Icon(Icons.Filled.EventAvailable, null, tint = Gold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(it.name, color = Ink)
                    }
                }
            }
        }
        item { HaramCard(today, h, adj) }
    }
}

@Composable
fun HaramCard(today: LocalDate, h: HDate, adj: Int) {
    val pal = LocalPal.current
    val inS = h.month in HijriEngine.SACRED
    val next = if (inS) null else (1..200).firstNotNullOfOrNull { i ->
        val x = HijriEngine.hijri(today.plusDays(i.toLong()), adj)
        if (x.day == 1 && x.month in HijriEngine.SACRED) t("يبدأ شهر ${HijriEngine.month(x.month)} بعد $i يوم", "${HijriEngine.month(x.month)} begins in $i days") else null
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp)
            .background(Brush.linearGradient(listOf(pal.haramTint, pal.card)), RoundedCornerShape(18.dp))
            .border(1.dp, pal.gold, RoundedCornerShape(18.dp)).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(if (inS) Icons.Filled.Warning else Icons.Filled.Mosque, null, tint = pal.gold, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
        Text(
                if (inS) t("نحن الآن في شهر ${HijriEngine.month(h.month)} — من الأشهر الحرم", "We are now in ${HijriEngine.month(h.month)} — a sacred month")
                else t("الأشهر الحرم: ذو القعدة، ذو الحجة، محرم، رجب", "Sacred months: Dhu al-Qa'dah, Dhu al-Hijjah, Muharram, Rajab"),
                color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 17.sp
            )
        }
        Text(Content.AYAH, color = pal.ink, fontSize = 18.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), lineHeight = 30.sp)
        if (Content.AYAH_ORIGINAL.isNotEmpty())
            Text(Content.AYAH_ORIGINAL, color = pal.ink, fontSize = 18.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), lineHeight = 30.sp)
        Text(Content.IBN_ABBAS, color = pal.ink, lineHeight = 26.sp)
        Content.HARAM_TIPS.forEach { Text("• $it", color = pal.ink, lineHeight = 26.sp, modifier = Modifier.padding(top = 6.dp)) }
        next?.let { Text(it, color = pal.muted, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
fun FadlBlock(f: Fadl) {
    val pal = LocalPal.current
    Column(Modifier.padding(top = 8.dp).background(pal.gold.copy(alpha = .10f), RoundedCornerShape(10.dp)).padding(10.dp)) {
        if (f.original.isNotEmpty())
            Text(f.original, color = pal.hadith, fontSize = 16.sp, lineHeight = 28.sp,
                style = LocalTextStyle.current.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Rtl),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
        Text(f.hadith, color = pal.hadith, fontSize = if (f.original.isNotEmpty()) 14.sp else 16.sp, lineHeight = 26.sp)
        Text(t("الفائدة: ", "Benefit: ") + f.benefit, color = pal.ink, lineHeight = 26.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun UpcomingTab(today: LocalDate, adj: Int, enabled: Set<Cat>) {
    val list = remember(adj, enabled) { HijriEngine.upcoming(today, 400, adj, enabled).take(60) }
    LazyColumn {
        item { Text(t("المس أي مناسبة لعرض الحديث والفائدة.", "Tap an occasion to see its hadith and benefit."), color = Muted) }
        items(list) { e ->
            var open by remember { mutableStateOf(false) }
            val days = ChronoUnit.DAYS.between(today, e.date)
            Box2 {
                Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.name, color = Ink, fontWeight = FontWeight.Bold)
                        Text("${HijriEngine.hijri(e.date, adj)} — ${e.date.format(DateTimeFormatter.ofPattern("EEE d MMM", Lang.locale))}",
                            color = Muted, fontSize = 13.sp)
                    }
                    Text(when (days) { 0L -> t("اليوم", "Today"); 1L -> t("غداً", "Tomorrow"); else -> t("بعد $days يوم", "in $days days") }, color = Gold, fontWeight = FontWeight.Bold)
                }
                if (open) Content.INFO[e.key]?.let { FadlBlock(it) }
            }
        }
    }
}

@Composable
fun FadailTab() {
    LazyColumn {
        items(Content.INFO.values.toList()) { f ->
            Box2 { Text(f.title, color = Gold, fontWeight = FontWeight.Bold); FadlBlock(f) }
        }
    }
}

@Composable
fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(label) },
        modifier = Modifier.padding(end = 6.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Gold, selectedLabelColor = Color.Black, labelColor = Ink
        )
    )
}

@Composable
fun SettingsTab(
    prefs: Prefs, adj: Int, onAdj: (Int) -> Unit, enabled: Set<Cat>,
    onCat: (Cat, Boolean) -> Unit, canOverlay: Boolean
) {
    val ctx = LocalContext.current
    var hour by remember { mutableIntStateOf(prefs.hour) }
    var ovOn by remember { mutableStateOf(prefs.overlayOn) }
    var ovMin by remember { mutableIntStateOf(prefs.overlayMin) }
    var ovMode by remember { mutableIntStateOf(prefs.overlayMode) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) ReminderWorker.testNow(ctx)
    }
    LazyColumn {
        /* ---- شريط الذكر فوق التطبيقات ---- */
        item {
            SectionTitle(Icons.Filled.AutoAwesome, t("شريط الذكر فوق التطبيقات", "Dhikr bar over apps"))
            Box2 {
                if (!canOverlay) {
                    Text(t("لم يُمنح إذن الظهور فوق التطبيقات بعد. افتح الإعدادات وفعّل «السماح بالظهور فوق التطبيقات» للتقويم الهجري.", "Display-over-apps permission is not granted yet. Open settings and turn on “Allow display over other apps” for Hijri Calendar."),
                        color = Ink, lineHeight = 24.sp)
                    Button(onClick = { ctx.startActivity(Overlay.permissionIntent(ctx)) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { IconLabel(Icons.Filled.Layers, t("منح الإذن", "Grant permission")) }
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    IconLabel(Icons.Filled.CheckCircle, t("الإذن مفعّل", "Permission granted"), Gold)
                }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text(t("تفعيل الشريط", "Enable bar"), color = Ink, modifier = Modifier.weight(1f))
                    Switch(checked = ovOn, onCheckedChange = { ovOn = it; prefs.overlayOn = it; DhikrWorker.schedule(ctx) })
                }
                Text(t("يظهر كل:", "Show every:"), color = Muted, modifier = Modifier.padding(top = 6.dp))
                FlowRow {
                    listOf(15 to t("15 دقيقة", "15 min"), 30 to t("30 دقيقة", "30 min"), 60 to t("ساعة", "1 hour"), 120 to t("ساعتين", "2 hours"), 180 to t("3 ساعات", "3 hours"), 360 to t("6 ساعات", "6 hours")).forEach { (m, l) ->
                        Choice(l, ovMin == m) { ovMin = m; prefs.overlayMin = m; DhikrWorker.schedule(ctx) }
                    }
                }
                Text(t("المحتوى:", "Content:"), color = Muted, modifier = Modifier.padding(top = 6.dp))
                FlowRow {
                    listOf(t("أذكار", "Dhikr"), t("الأيام وفوائدها", "Days & benefits"), t("كلاهما", "Both")).forEachIndexed { i, l ->
                        Choice(l, ovMode == i) { ovMode = i; prefs.overlayMode = i }
                    }
                }
                Button(
                    onClick = {
                        if (Overlay.allowed(ctx)) Overlay.show(ctx, DhikrText.compose(ctx))
                        else ctx.startActivity(Overlay.permissionIntent(ctx))
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) { IconLabel(Icons.Filled.Visibility, t("تجربة ظهور الشريط", "Try the bar now")) }
                Text(t("يظهر الشريط في أي وقت حسب المدة التي اخترتها. أقل مدة يسمح بها أندرويد 15 دقيقة.", "The bar appears at any time according to your interval. Android's minimum interval is 15 minutes."),
                    color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }

        /* ---- الإشعارات ---- */
        item { SectionTitle(Icons.Filled.NotificationsActive, t("إشعارات المناسبات", "Occasion notifications")) }
        items(Cat.entries.toList()) { c ->
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.title, color = Ink, modifier = Modifier.weight(1f))
                    Switch(checked = c in enabled, onCheckedChange = { onCat(c, it) })
                }
            }
        }
        item {
            Box2 {
                Text(t("تعديل التاريخ حسب رؤية بلدك: ", "Adjust date to local moon sighting: ") + "${if (adj > 0) "+" else ""}$adj " + t("يوم", "day(s)"), color = Ink)
                Slider(value = adj.toFloat(), onValueChange = { onAdj(it.toInt()) }, valueRange = -2f..2f, steps = 3)
                Text(t("ساعة التذكير (الليلة السابقة): ", "Reminder time (evening before): ") + "$hour:00", color = Ink)
                Slider(value = hour.toFloat(), onValueChange = { hour = it.toInt() },
                    onValueChangeFinished = { prefs.hour = hour; ReminderWorker.schedule(ctx) },
                    valueRange = 0f..23f, steps = 22)
            }
            Button(onClick = {
                if (Build.VERSION.SDK_INT >= 33) perm.launch(Manifest.permission.POST_NOTIFICATIONS)
                else ReminderWorker.testNow(ctx)
            }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                IconLabel(Icons.Filled.NotificationsActive, t("تفعيل الإشعارات وتجربتها", "Enable & test notifications"))
            }
        }

        /* ---- الويدجت ---- */
        item {
            SectionTitle(Icons.Filled.Widgets, t("الويدجت", "Widgets"))
            Box2 {
                Text(t("اضغط مطولاً على الشاشة الرئيسية ← الأدوات (Widgets) ← التقويم الهجري، واختر:", "Long-press your home screen → Widgets → Hijri Calendar, then choose:"), color = Ink, lineHeight = 24.sp)
                Text(t("• الصغير: التاريخ الهجري والمناسبة القادمة.", "• Small: Hijri date and next occasion."), color = Ink, lineHeight = 24.sp)
                Text(t("• الكبير: التاريخ، الأشهر الحرم، ثلاث مناسبات قادمة وفائدتها، مع زر للطي والفتح.", "• Large: date, sacred months, three upcoming occasions and a benefit, with a collapse/expand button."), color = Ink, lineHeight = 24.sp)
            }
            Text(t("الحساب وفق تقويم أم القرى. الترجمات: معاني القرآن من Sahih International، والأحاديث من ترجمات sunnah.com.", "Calculated with the Umm al-Qura calendar. Translations of meaning: Qur'an — Sahih International; hadith — sunnah.com."), color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 10.dp))
        }
    }
}


/* ---------- التقويم الهجري الشهري ---------- */
fun hijriMonthStart(today: LocalDate, adj: Int, offset: Int): LocalDate {
    var d = today
    while (HijriEngine.hijri(d, adj).day != 1) d = d.minusDays(1)
    repeat(kotlin.math.abs(offset)) {
        if (offset > 0) { d = d.plusDays(30); while (HijriEngine.hijri(d, adj).day != 1) d = d.minusDays(1) }
        else { d = d.minusDays(1); while (HijriEngine.hijri(d, adj).day != 1) d = d.minusDays(1) }
    }
    return d
}

@Composable
fun CalendarTab(today: LocalDate, adj: Int, enabled: Set<Cat>) {
    val pal = LocalPal.current
    var offset by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(today) }
    val start = remember(offset, adj) { hijriMonthStart(today, adj, offset) }
    val h0 = HijriEngine.hijri(start, adj)
    val days = remember(start, adj) {
        generateSequence(start) { it.plusDays(1) }.takeWhile { HijriEngine.hijri(it, adj).month == h0.month }.toList()
    }
    val lead = start.dayOfWeek.value % 7 // الأحد = 0
    val names = if (Lang.en) listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    else listOf("أحد", "اثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة", "سبت")
    val gFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Lang.locale)

    LazyColumn {
        item {
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { offset-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, t("السابق", "Previous"), tint = pal.gold) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${HijriEngine.month(h0.month)} ${h0.year}", color = pal.gold, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text("${start.format(gFmt)} – ${days.last().format(gFmt)}", color = pal.muted, fontSize = 12.sp)
                        if (h0.month in HijriEngine.SACRED)
                            Text(t("من الأشهر الحرم", "A sacred month"), color = pal.gold, fontSize = 12.sp)
                    }
                    IconButton(onClick = { offset++ }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, t("التالي", "Next"), tint = pal.gold) }
                }
                if (offset != 0) TextButton(onClick = { offset = 0; selected = today }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.Filled.Today, null, tint = pal.gold, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                    Text(t("العودة لليوم", "Back to today"), color = pal.gold)
                }
                Spacer(Modifier.height(6.dp))
                Row { names.forEach { Text(it, color = pal.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) } }
                val cells: List<LocalDate?> = List(lead) { null } + days
                cells.chunked(7).forEach { week ->
                    Row {
                        (0 until 7).forEach { i ->
                            val d = week.getOrNull(i)
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp)) {
                                if (d != null) {
                                    val ev = HijriEngine.eventsOn(d, adj).filter { it.cat in enabled && it.cat != Cat.MONTHU }
                                    val isToday = d == today; val isSel = d == selected
                                    Column(
                                        Modifier.fillMaxSize()
                                            .background(
                                                when { isSel -> pal.gold; ev.isNotEmpty() -> pal.gold.copy(alpha = .22f); else -> pal.card },
                                                RoundedCornerShape(10.dp)
                                            )
                                            .then(if (isToday && !isSel) Modifier.border(1.5.dp, pal.gold, RoundedCornerShape(10.dp)) else Modifier)
                                            .clickable { selected = d },
                                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                                    ) {
                                        Text("${HijriEngine.hijri(d, adj).day}", color = if (isSel) Color.Black else pal.ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text("${d.dayOfMonth}", color = if (isSel) Color.Black.copy(alpha = .6f) else pal.muted, fontSize = 9.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val ev = HijriEngine.eventsOn(selected, adj).filter { it.cat in enabled }
            Box2 {
                Text("${HijriEngine.hijri(selected, adj)} — ${selected.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Lang.locale))}",
                    color = pal.gold, fontWeight = FontWeight.Bold)
                if (ev.isEmpty()) Text(t("لا مناسبة في هذا اليوم.", "No occasion on this day."), color = pal.muted, modifier = Modifier.padding(top = 6.dp))
                ev.forEach { e ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(Icons.Filled.EventAvailable, null, tint = pal.gold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp)); Text(e.name, color = pal.ink, fontWeight = FontWeight.Bold)
                    }
                    Content.INFO[e.key]?.let { FadlBlock(it) }
                }
            }
        }
    }
}
