@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.hijri.reminder

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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

/** طلب فتح قسم معيّن من إشعار (1 الصباح، 2 المساء) */
object NavReq {
    val adhkar = mutableIntStateOf(0)
    val quran = mutableStateOf(false)
    const val OPEN_QURAN = "open_quran"
}

class MainActivity : ComponentActivity() {
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        intent.getIntExtra(AdhkarReminder.OPEN_ADHKAR, 0).let { if (it > 0) NavReq.adhkar.intValue = it }
        if (intent.getBooleanExtra(NavReq.OPEN_QURAN, false)) NavReq.quran.value = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifier.createChannel(this)
        ReminderWorker.schedule(this)
        DhikrWorker.schedule(this)
        Prayer.initDefaults(this)
        PrayerScheduler.scheduleNext(this)
        AdhkarReminder.scheduleNext(this)
        SeasonReminder.scheduleNext(this)
        KhatmahReminder.scheduleNext(this)
        if (intent?.getBooleanExtra(NavReq.OPEN_QURAN, false) == true) NavReq.quran.value = true
        FontScaleBus.scale.floatValue = Prefs(this).fontScale
        QuranData.appCtx = applicationContext
        intent?.getIntExtra(AdhkarReminder.OPEN_ADHKAR, 0)?.let { if (it > 0) NavReq.adhkar.intValue = it }
        val prefs = Prefs(this)
        Thread { HijriEngine.warmUp(prefs.adj, prefs.enabled()); Widgets.updateAll(this) }.start()
        Lang.load(prefs)
        setContent {
            var theme by remember { mutableIntStateOf(prefs.theme) }
            var lang by remember { mutableStateOf(prefs.lang) }
            val dark = when (theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
            val pal = if (dark) DarkPal else LightPal
            val scheme = if (dark) darkColorScheme(primary = pal.gold, surface = pal.card)
            else lightColorScheme(primary = pal.gold, surface = pal.card)
            val dir = if (lang == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
            val dens = androidx.compose.ui.platform.LocalDensity.current
            val scaled = androidx.compose.ui.unit.Density(dens.density, dens.fontScale * FontScaleBus.scale.floatValue)
            CompositionLocalProvider(LocalLayoutDirection provides dir, LocalPal provides pal, androidx.compose.ui.platform.LocalDensity provides scaled) {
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
    Spacer(Modifier.fillMaxSize().drawWithCache {
        val step = 80.dp.toPx()
        val pattern = Path()
        val circles = ArrayList<Offset>()
        var y = 0f
        while (y < size.height + step) {
            var x = 0f
            while (x < size.width + step) {
                val cx = x + step / 2; val cy = y + step / 2; val r = step * .32f
                for (i in 0 until 16) {
                    val a = Math.PI * i / 8
                    val rr = if (i % 2 == 0) r else r * .55f
                    val px = cx + (rr * Math.cos(a)).toFloat(); val py = cy + (rr * Math.sin(a)).toFloat()
                    if (i == 0) pattern.moveTo(px, py) else pattern.lineTo(px, py)
                }
                pattern.close()
                circles += Offset(cx, cy)
                x += step
            }
            y += step
        }
        val bg = Brush.verticalGradient(pal.bg)
        val glow = Brush.radialGradient(listOf(pal.gold.copy(alpha = .18f), Color.Transparent), Offset(size.width / 2, 0f), size.width)
        val stroke = Stroke(1.2f); val thin = Stroke(1f); val cr = step * .12f
        onDrawBehind {
            drawRect(bg); drawRect(glow)
            drawPath(pattern, pal.pattern, style = stroke)
            circles.forEach { drawCircle(pal.pattern, cr, it, style = thin) }
        }
    })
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
    var showRewards by remember { mutableStateOf(false) }
    val req = NavReq.adhkar.intValue
    LaunchedEffect(req) { if (req > 0) tab = 3 }
    val qreq = NavReq.quran.value
    LaunchedEffect(qreq) { if (qreq) { tab = 2; NavReq.quran.value = false } }
    var canOverlay by remember { mutableStateOf(Overlay.allowed(ctx)) }
    // يُطلب إذن الظهور فوق التطبيقات في كل فتح للتطبيق ما دام المستخدم اختار البطاقات ولم يمنحه
    var showIntro by remember { mutableStateOf(!Overlay.allowed(ctx) && prefs.reminderStyle != 0) }
    // إذن الإشعارات: يُطلب عند الفتح إن كانت الإشعارات مستعملة (اختياراً أو احتياطاً)
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && Remind.notif(ctx) &&
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) { canOverlay = Overlay.allowed(ctx); Rewards.check(ctx) } }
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
                IconButton(onClick = { showRewards = true }) { Icon(Icons.Filled.EmojiEvents, t("الأوسمة", "Badges"), tint = Gold) }
                ThemeIcon(Icons.Filled.BrightnessAuto, t("النظام", "System"), theme == 0) { onTheme(0) }
                ThemeIcon(Icons.Filled.LightMode, t("فاتح", "Light"), theme == 1) { onTheme(1) }
                ThemeIcon(Icons.Filled.DarkMode, t("داكن", "Dark"), theme == 2) { onTheme(2) }
            }
            TabRow(selectedTabIndex = tab, containerColor = Color.Transparent, contentColor = Gold) {
                listOf(
                    Icons.Filled.Home to t("اليوم", "Today"),
                    Icons.Filled.CalendarMonth to t("التقويم", "Calendar"),
                    Icons.Filled.MenuBook to t("القرآن", "Quran"),
                    Icons.Filled.AutoAwesome to t("الأذكار", "Adhkar"),
                    Icons.Filled.Settings to t("الإعدادات", "Settings")
                ).forEachIndexed { i, (ic, label) ->
                    Tab(
                        selected = tab == i, onClick = { tab = i },
                        icon = { Icon(ic, null, modifier = Modifier.size(22.dp)) },
                        text = { Text(label, maxLines = 1, softWrap = false, fontSize = 11.sp, overflow = androidx.compose.ui.text.style.TextOverflow.Clip) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            when (tab) {
                0 -> Column {
                    var sub by remember { mutableIntStateOf(0) }
                    Segment(listOf(t("اليوم", "Today"), t("الإحصائية", "Stats"), t("القبلة", "Qibla")), sub) { sub = it }
                    when (sub) {
                        0 -> TodayTab(today, h, adj, enabled, onRewards = { showRewards = true }) { tab = 1 }
                        1 -> StatsTab()
                        else -> QiblaTab()
                    }
                }
                1 -> Column {
                    var sub by remember { mutableIntStateOf(0) }
                    Segment(listOf(t("الشهر", "Month"), t("القادم", "Upcoming"), t("الفضائل", "Virtues"), t("مناسباتي", "My dates")), sub) { sub = it }
                    when (sub) {
                        0 -> CalendarTab(today, adj, enabled)
                        1 -> UpcomingTab(today, adj, enabled)
                        2 -> FadailTab()
                        else -> PersonalDatesTab()
                    }
                }
                2 -> QuranTab()
                3 -> AdhkarTab()
                4 -> Column {
                    var sub by remember { mutableIntStateOf(0) }
                    Segment(listOf(t("الإعدادات", "Settings"), t("المراجعة والإبلاغ", "Review & report")), sub) { sub = it }
                    if (sub == 0) SettingsTab(prefs, adj, { adj = it; prefs.adj = it; Widgets.updateAll(ctx) }, enabled,
                        { c, on -> prefs.set(c, on); enabled = prefs.enabled(); Widgets.updateAll(ctx) }, canOverlay)
                    else ReviewTab()
                }
            }
        }
    }

    if (showRewards) RewardsScreen { showRewards = false }
    val party = Rewards.celebrate.value
    if (party.isNotEmpty()) BadgeDialog(party.last(), true, null, celebrate = true) { Rewards.celebrate.value = emptyList() }

    if (showIntro) OverlayIntroDialog(
        onOpen = { showIntro = false; ctx.startActivity(Overlay.permissionIntent(ctx)) },
        onLater = { showIntro = false }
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
fun TodayTab(today: LocalDate, h: HDate, adj: Int, enabled: Set<Cat>, onRewards: () -> Unit = {}, onOpenCalendar: () -> Unit) {
    var kahf by remember { mutableStateOf(false) }
    if (kahf) {
        val c = LocalContext.current; val pr = remember { Prefs(c) }
        val page = remember { QuranData.suras(c)[17].page(pr.riwaya) }
        QuranReader(pr.riwaya, page, onReached = { pg -> if (Khatmah.isActive(pr)) Khatmah.reached(c, pg) }) { kahf = false }
    }
    val g = today.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Lang.locale))
    LazyColumn {
        item {
            Box2 {
                Text(h.toString(), color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().clickable { onOpenCalendar() }, textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth().clickable { onOpenCalendar() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = Muted, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
                    Text(t("اضغط لعرض التقويم الهجري", "Tap to open the Hijri calendar"), color = Muted, fontSize = 12.sp)
                }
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
        item { FridayCard { kahf = true } }
        item { RamadanCard() }
        item { PrayersCard(today) }
        item { RewardsEntry(onRewards) }
        item { DailyCards() }
        item { HaramCard(today, h, adj) }
    }
}

@Composable
fun HaramCard(today: LocalDate, h: HDate, adj: Int) {
    val pal = LocalPal.current
    val inS = h.month in HijriEngine.SACRED
    val next = remember(today, adj, Lang.en) { if (inS) null else (1..200).firstNotNullOfOrNull { i ->
        val x = HijriEngine.hijri(today.plusDays(i.toLong()), adj)
        if (x.day == 1 && x.month in HijriEngine.SACRED) t("يبدأ شهر ${HijriEngine.month(x.month)} بعد $i يوم", "${HijriEngine.month(x.month)} begins in $i days") else null
    } }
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
        items(list, key = { "${it.date}-${it.key}-${it.ar}" }) { e ->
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
        items(Content.INFO.values.toList(), key = { it.title }) { f ->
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
            SectionTitle(Icons.Filled.AutoAwesome, t("البطاقات فوق التطبيقات", "Cards over apps"))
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
                        if (Overlay.allowed(ctx)) { val tx = DhikrText.compose(ctx); Overlay.show(ctx, tx, voice = DhikrText.lastVoice) }
                        else ctx.startActivity(Overlay.permissionIntent(ctx))
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                ) { IconLabel(Icons.Filled.Visibility, t("تجربة ظهور الشريط", "Try the bar now")) }
                Text(t("يظهر الشريط في أي وقت حسب المدة التي اخترتها. أقل مدة يسمح بها أندرويد 15 دقيقة.", "The bar appears at any time according to your interval. Android's minimum interval is 15 minutes."),
                    color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                CardSoundSettings()
            }
        }

        /* ---- الصلاة ---- */
        item { ReminderStyleSettings(canOverlay) }
        item { SeasonSettings() }
        item { AdhkarSettings() }
        item { PrayerSettings() }

        /* ---- الإشعارات ---- */
        item { SectionTitle(Icons.Filled.NotificationsActive, t("إشعارات المناسبات", "Occasion notifications")) }
        item {
            var near by remember { mutableStateOf(prefs.nearOn) }
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("التذكير قبل المناسبات بشهر وبعشرين يوماً", "Remind me one month and 20 days before"), color = Ink)
                        Text(t("رمضان، العيدان، عشر ذي الحجة، عرفة، عاشوراء، والأشهر الحرم", "Ramadan, the Eids, Dhu al-Hijjah, 'Arafah, 'Ashura and the sacred months"),
                            color = Muted, fontSize = 12.sp)
                    }
                    Switch(checked = near, onCheckedChange = { near = it; prefs.nearOn = it })
                }
            }
        }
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
                val th = HijriEngine.hijri(today, adj)
                Text(t("أشهر سنة ${h0.year} هـ", "Months of ${h0.year} AH"), color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                    (1..12).forEach { m ->
                        val target = (h0.year * 12 + m) - (th.year * 12 + th.month)
                        val sel = m == h0.month
                        Column(
                            Modifier.padding(end = 6.dp)
                                .background(if (sel) pal.gold else if (m in HijriEngine.SACRED) pal.haramTint else pal.gold.copy(alpha = .10f), RoundedCornerShape(12.dp))
                                .clickable { offset = target }.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("$m", color = if (sel) Color.Black else pal.muted, fontSize = 11.sp)
                            Text(HijriEngine.month(m), color = if (sel) Color.Black else pal.ink, fontSize = 13.sp, maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                        }
                    }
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
                if (!selected.isAfter(today)) {
                    val cx = LocalContext.current; val pf = remember { Prefs(cx) }
                    var fasted by remember(selected) { mutableStateOf(pf.fasted(selected.toString())) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = fasted, onCheckedChange = { fasted = it; pf.setFasted(selected.toString(), it) })
                        Text(t("صمتُ هذا اليوم", "I fasted this day"), color = pal.ink)
                    }
                }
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


/* ---------- الصلاة ---------- */
@Composable
fun PrayersCard(today: LocalDate) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val prefs = remember { Prefs(ctx) }
    val key = today.toString()
    val times = remember(today) { Prayer.todayTimes(ctx, today) }
    var done by remember { mutableStateOf((0..4).map { prefs.prayed(key, it) }) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) done = (0..4).map { prefs.prayed(key, it) } }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
    }
    val now = java.time.LocalTime.now()
    Box2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Mosque, null, tint = pal.gold, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(t("صلوات اليوم", "Today's prayers"), color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${done.count { it }}/5", color = pal.gold, fontWeight = FontWeight.Bold)
        }
        Text(t("هل أدّيت صلواتك في أوقاتها؟ اضغط على الصلاة لتسجيلها.", "Have you offered your prayers at their times? Tap a prayer to mark it."),
            color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
        (0..4).forEach { i ->
            val started = !now.isBefore(times[i])
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    .background(if (done[i]) pal.gold.copy(alpha = .22f) else pal.gold.copy(alpha = .06f), RoundedCornerShape(12.dp))
                    .clickable(enabled = started) {
                        prefs.setPrayed(key, i, !done[i]); done = (0..4).map { prefs.prayed(key, it) }
                        Rewards.check(ctx)
                    }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (done[i]) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null,
                    tint = if (done[i]) pal.gold else pal.muted, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(Prayer.name(i), color = if (started) pal.ink else pal.muted, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(times[i].format(DateTimeFormatter.ofPattern("HH:mm")), color = pal.muted)
            }
        }
        Text("${prefs.cityName.ifEmpty { Prayer.CITIES[0].name }} · ${Method.entries[prefs.method].title}", color = pal.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun PrayerSettings() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    var on by remember { mutableStateOf(p.prayerOn) }
    var delay by remember { mutableIntStateOf(p.prayerDelay) }
    var method by remember { mutableIntStateOf(p.method) }
    var hanafi by remember { mutableStateOf(p.hanafi) }
    var city by remember { mutableStateOf(p.cityName) }
    fun reschedule() = PrayerScheduler.scheduleNext(ctx)
    val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it && Prayer.locate(ctx)) { city = p.cityName; reschedule() }
    }
    SectionTitle(Icons.Filled.Mosque, t("تذكير الصلاة: هل أدّيت صلواتك في أوقاتها؟", "Prayer reminder: have you offered your prayers at their times?"))
    Box2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("تفعيل تذكير الصلاة", "Enable prayer reminder"), color = pal.ink, modifier = Modifier.weight(1f))
            Switch(checked = on, onCheckedChange = { on = it; p.prayerOn = it; reschedule() })
        }
        Text(t("يسألك بعد دخول الوقت بـ:", "Ask me after the prayer time by:"), color = pal.muted, modifier = Modifier.padding(top = 6.dp))
        FlowRow {
            listOf(10, 20, 30, 45, 60).forEach { m ->
                Choice(t("$m دقيقة", "$m min"), delay == m) { delay = m; p.prayerDelay = m; reschedule() }
            }
        }
        Text(t("المدينة / الموقع:", "City / location:"), color = pal.muted, modifier = Modifier.padding(top = 6.dp))
        OutlinedButton(onClick = {
            if (Prayer.locate(ctx)) { city = p.cityName; reschedule() } else locPerm.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }) {
            Icon(Icons.Filled.MyLocation, null, tint = pal.gold, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(t("استخدام موقعي", "Use my location"), color = pal.gold)
        }
        var cq by remember { mutableStateOf("") }
        OutlinedTextField(value = cq, onValueChange = { cq = it }, singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            placeholder = { Text(t("ابحث عن مدينة (${Prayer.CITIES.size} مدينة)", "Search a city (${Prayer.CITIES.size} cities)")) },
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        val shown = Prayer.CITIES.filter { cq.isBlank() || it.ar.contains(cq) || it.en.contains(cq, true) }.take(if (cq.isBlank()) 10 else 30)
        FlowRow {
            shown.forEach { c ->
                Choice(c.name, city == c.name) {
                    p.lat = c.lat; p.lng = c.lng; p.cityName = c.name; city = c.name
                    method = Method.forCountry(c.cc).ordinal; p.method = method; reschedule()
                }
            }
        }
        Text(t("طريقة الحساب (تُختار تلقائياً حسب الدولة، ويمكنك تغييرها):", "Calculation method (auto-selected by country; you can change it):"), color = pal.muted, modifier = Modifier.padding(top = 6.dp))
        FlowRow {
            Method.entries.forEachIndexed { i, m -> Choice(m.title, method == i) { method = i; p.method = i; reschedule() } }
        }
        Text(t("حساب العصر:", "Asr calculation:"), color = pal.muted, modifier = Modifier.padding(top = 6.dp))
        FlowRow {
            Choice(t("الجمهور (المثل)", "Standard (Shafi'i, Maliki, Hanbali)"), !hanafi) { hanafi = false; p.hanafi = false; reschedule() }
            Choice(t("الحنفي (المثلين)", "Hanafi"), hanafi) { hanafi = true; p.hanafi = true; reschedule() }
        }
        Button(onClick = { PrayerScheduler.ask(ctx, PrayerScheduler.lastStarted(ctx), LocalDate.now().toString(), test = true) },
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
            IconLabel(Icons.Filled.NotificationsActive, t("تجربة تذكير الصلاة", "Test prayer reminder"))
        }
        Text(t("الأوقات محسوبة فلكياً وقد تختلف دقائق عن تقويم مسجدك؛ اختر الطريقة المعتمدة في بلدك.",
            "Times are calculated astronomically and may differ by a few minutes from your mosque; choose your country's method."),
            color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
    }
}


/* ---------- الأذكار مع عدّاد التسبيح ---------- */
@Composable
fun AdhkarTab() {
    val ctx = LocalContext.current
    val req = NavReq.adhkar.intValue
    var sub by remember { mutableIntStateOf(if (req > 0) req - 1 else if (MorningEvening.isEveningNow(ctx)) 1 else 0) }
    LaunchedEffect(req) { if (req > 0) { sub = req - 1; NavReq.adhkar.intValue = 0 } }
    Column {
        Segment(listOf(t("أذكار الصباح", "Morning"), t("أذكار المساء", "Evening"), t("تسبيح وأدعية", "Tasbih & duas")), sub) { sub = it }
        if (sub == 2) GeneralAdhkar() else MorningEveningList(evening = sub == 1)
    }
}

@Composable
fun MorningEveningList(evening: Boolean) {
    val pal = LocalPal.current
    val counts = remember(evening) { mutableStateMapOf<Int, Int>() }
    val list = remember(evening) { MorningEvening.forTime(evening) }
    val doneAll = list.indices.count { (counts[it] ?: 0) >= list[it].count }
    LazyColumn {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Icon(if (evening) Icons.Filled.NightsStay else Icons.Filled.WbSunny, null, tint = pal.gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("المس البطاقة للعدّ، والمطوّل لإعادة العدّاد.", "Tap to count; long-press to reset."), color = pal.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text("$doneAll/${list.size}", color = pal.gold, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(progress = { doneAll / list.size.toFloat() }, color = pal.gold, trackColor = pal.card,
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
        }
        items(list.size, key = { "${evening}-$it" }) { i ->
            val d = list[i]; val n = counts[i] ?: 0; val done = n >= d.count
            Column(
                Modifier.fillMaxWidth().padding(vertical = 5.dp)
                    .background(if (done) pal.gold.copy(alpha = .22f) else pal.card, RoundedCornerShape(16.dp))
                    .pointerInput(i, evening) {
                        detectTapGestures(onTap = { counts[i] = ((counts[i] ?: 0) + 1).coerceAtMost(d.count) }, onLongPress = { counts[i] = 0 })
                    }.padding(14.dp)
            ) {
                Text(d.text(evening), color = pal.ink, fontSize = 19.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Rtl), modifier = Modifier.fillMaxWidth())
                if (Lang.en) Text(d.meaning(evening), color = pal.ink, fontSize = 14.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 6.dp))
                Text(t(d.srcAr, d.srcEn), color = pal.hadith, fontSize = 13.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (done) Icons.Filled.CheckCircle else Icons.Filled.TouchApp, null, tint = pal.gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp)); Text("$n / ${d.count}", color = pal.gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun GeneralAdhkar() {
    val pal = LocalPal.current
    var cat by remember { mutableStateOf(DhikrCat.TASBIH) }
    val counts = remember { mutableStateMapOf<String, Int>() }
    LazyColumn {
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                DhikrCat.entries.forEach { c -> Choice(c.title, cat == c) { cat = c } }
            }
            Text(t("المس البطاقة للعدّ، والمطوّل لإعادة العدّاد.", "Tap a card to count; long-press to reset."),
                color = pal.muted, fontSize = 12.sp)
        }
        items(Adhkar.ALL.getValue(cat), key = { it.ar }) { d ->
            val n = counts[d.ar] ?: 0
            val done = d.count > 0 && n >= d.count
            Column(
                Modifier.fillMaxWidth().padding(vertical = 5.dp)
                    .background(if (done) pal.gold.copy(alpha = .22f) else pal.card, RoundedCornerShape(16.dp))
                    .pointerInput(d.ar) {
                        detectTapGestures(onTap = { counts[d.ar] = (counts[d.ar] ?: 0) + 1 }, onLongPress = { counts[d.ar] = 0 })
                    }
                    .padding(14.dp)
            ) {
                if (d.title.isNotEmpty()) Text(d.title, color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                Text(d.ar, color = pal.ink, fontSize = 19.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold,
                    style = LocalTextStyle.current.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Rtl),
                    modifier = Modifier.fillMaxWidth())
                if (Lang.en) Text(d.en, color = pal.ink, fontSize = 14.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 6.dp))
                Text(t(d.srcAr, d.srcEn), color = pal.hadith, fontSize = 13.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 8.dp))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (done) Icons.Filled.CheckCircle else Icons.Filled.TouchApp, null, tint = pal.gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (d.count > 0) "$n / ${d.count}" else "$n", color = pal.gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}


/* ---------- مراجعة النصوص والإبلاغ عن خطأ ---------- */
@Composable
fun ReviewTab() {
    val pal = LocalPal.current
    val all = remember { Review.items() }
    var q by remember { mutableStateOf("") }
    var type by remember { mutableStateOf<RType?>(null) }
    var reporting by remember { mutableStateOf<RItem?>(null) }
    var general by remember { mutableStateOf(false) }
    val list = all.filter { (type == null || it.type == type) && (q.isBlank() || it.text.contains(q) || it.title.contains(q, true) || it.source.contains(q, true)) }

    LazyColumn {
        item {
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.FactCheck, null, tint = pal.gold, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("مراجعة الآيات والأحاديث والأذكار", "Review verses, hadith and adhkar"), color = pal.gold, fontWeight = FontWeight.Bold)
                }
                Text(t("راجع كل نص مع مصدره. إن وجدت خطأ في النص أو المصدر أو الترجمة أو الدرجة فأبلغنا.",
                    "Check every text with its source. If you find a mistake in the text, source, translation or grading, report it."),
                    color = pal.muted, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.padding(vertical = 6.dp))
                OutlinedTextField(value = q, onValueChange = { q = it }, singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, null) },
                    placeholder = { Text(t("بحث في النصوص والمصادر", "Search texts and sources")) },
                    modifier = Modifier.fillMaxWidth())
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp)) {
                    Choice(t("الكل", "All") + " (${all.size})", type == null) { type = null }
                    RType.entries.forEach { rt -> Choice("${rt.title} (${all.count { it.type == rt }})", type == rt) { type = rt } }
                }
                OutlinedButton(onClick = { general = true }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Icon(Icons.Filled.Report, null, tint = pal.gold, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(t("إبلاغ عام عن خطأ أو اقتراح", "General report or suggestion"), color = pal.gold)
                }
            }
        }
        items(list, key = { it.id }) { it2 ->
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(it2.type.title, color = Color.Black, fontSize = 11.sp,
                        modifier = Modifier.background(pal.gold, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(it2.title, color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                }
                Text(it2.text, color = pal.ink, fontSize = 17.sp, lineHeight = 30.sp, modifier = Modifier.padding(top = 8.dp))
                Text(it2.source, color = pal.hadith, fontSize = 13.sp, lineHeight = 21.sp, modifier = Modifier.padding(top = 6.dp))
                TextButton(onClick = { reporting = it2 }, modifier = Modifier.align(Alignment.End)) {
                    Icon(Icons.Filled.Flag, null, tint = pal.muted, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                    Text(t("إبلاغ عن خطأ", "Report an error"), color = pal.muted, fontSize = 13.sp)
                }
            }
        }
    }
    if (reporting != null || general) ReportDialog(reporting) { reporting = null; general = false }
}

@Composable
fun ReportDialog(item: RItem?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val kinds = listOf(
        t("خطأ في النص", "Wrong text"), t("خطأ في المصدر أو الرقم", "Wrong source / number"),
        t("خطأ في الدرجة (صحيح/ضعيف)", "Wrong grading"), t("خطأ في الترجمة", "Wrong translation"),
        t("خطأ إملائي أو تشكيل", "Spelling / diacritics"), t("أخرى", "Other")
    )
    var kind by remember { mutableStateOf(kinds[0]) }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = if (pal.dark) Color(0xFF17302A) else Color.White,
        icon = { Icon(Icons.Filled.Report, null, tint = pal.gold) },
        title = { Text(t("الإبلاغ عن خطأ", "Report an error"), color = pal.gold, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                item?.let {
                    Text(it.title, color = pal.ink, fontWeight = FontWeight.Bold)
                    Text(it.text.take(160) + if (it.text.length > 160) "…" else "", color = pal.muted, fontSize = 13.sp, lineHeight = 20.sp)
                    Spacer(Modifier.height(8.dp))
                }
                Text(t("نوع الخطأ:", "Type:"), color = pal.muted)
                FlowRow { kinds.forEach { k -> Choice(k, kind == k) { kind = k } } }
                OutlinedTextField(value = note, onValueChange = { note = it }, minLines = 3,
                    placeholder = { Text(t("اكتب التصحيح ومصدره إن أمكن", "Describe the correction and its source if possible")) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
            }
        },
        confirmButton = {
            Button(onClick = { Review.report(ctx, item, kind, note); onClose() }, enabled = note.isNotBlank()) {
                IconLabel(Icons.Filled.Send, t("إرسال", "Send"))
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(t("إلغاء", "Cancel"), color = pal.muted) } }
    )
}


/** مفتاح تبديل بين قسمين داخل التبويب */
@Composable
fun Segment(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val pal = LocalPal.current
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).background(pal.card, RoundedCornerShape(14.dp)).padding(4.dp)) {
        options.forEachIndexed { i, o ->
            Box(
                Modifier.weight(1f).background(if (i == selected) pal.gold else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable { onSelect(i) }.padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) { Text(o, color = if (i == selected) Color.Black else pal.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1) }
        }
    }
}


@Composable
fun AdhkarSettings() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    var on by remember { mutableStateOf(p.adhkarOn) }
    SectionTitle(Icons.Filled.WbSunny, t("تذكير أذكار الصباح والمساء", "Morning & evening adhkar reminder"))
    Box2 {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("تفعيل التذكير", "Enable reminder"), color = pal.ink, modifier = Modifier.weight(1f))
            Switch(checked = on, onCheckedChange = { on = it; p.adhkarOn = it; AdhkarReminder.scheduleNext(ctx) })
        }
        Text(t("الصباح: بعد الفجر بـ 20 دقيقة. المساء: بعد العصر بـ 30 دقيقة.", "Morning: 20 min after Fajr. Evening: 30 min after Asr."),
            color = pal.muted, fontSize = 12.sp)
        Button(onClick = { AdhkarReminder.notify(ctx, MorningEvening.isEveningNow(ctx)) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            IconLabel(Icons.Filled.NotificationsActive, t("تجربة التذكير", "Test reminder"))
        }
    }
}


/* ---------- طريقة التذكير ---------- */
@Composable
fun ReminderStyleSettings(canOverlay: Boolean) {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    var style by remember { mutableIntStateOf(p.reminderStyle) }
    SectionTitle(Icons.Filled.Tune, t("طريقة التذكير", "How to remind me"))
    Box2 {
        Text(t("تُطبَّق على تذكير الصلاة وأذكار الصباح والمساء والمناسبات.", "Applies to prayer, morning/evening adhkar and occasion reminders."),
            color = pal.muted, fontSize = 12.sp)
        listOf(
            Triple(1, Icons.Filled.Layers, t("بطاقة فوق التطبيقات (مستحسن)", "Card over apps (recommended)")),
            Triple(0, Icons.Filled.Notifications, t("إشعار فقط", "Notification only")),
            Triple(2, Icons.Filled.DoneAll, t("الاثنان معاً", "Both"))
        ).forEach { (v, ic, label) ->
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp)
                    .background(if (style == v) pal.gold.copy(alpha = .22f) else pal.gold.copy(alpha = .06f), RoundedCornerShape(12.dp))
                    .clickable { style = v; p.reminderStyle = v }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = style == v, onClick = { style = v; p.reminderStyle = v })
                Icon(ic, null, tint = pal.gold, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                Text(label, color = pal.ink, fontWeight = if (v == 1) FontWeight.Bold else FontWeight.Normal)
            }
        }
        if (style != 0 && !canOverlay) {
            Text(t("البطاقات تحتاج إذن «الظهور فوق التطبيقات». إلى أن تمنحه ستصلك التذكيرات كإشعارات.",
                "Cards need the “display over other apps” permission. Until granted, reminders arrive as notifications."),
                color = pal.hadith, fontSize = 13.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
            Button(onClick = { ctx.startActivity(Overlay.permissionIntent(ctx)) }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                IconLabel(Icons.Filled.Layers, t("منح الإذن", "Grant permission"))
            }
        }
    }
}


/* ---------- صوت البطاقات ---------- */
@Composable
fun CardSoundSettings() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    Column(Modifier.padding(top = 6.dp)) {
        HorizontalDivider(color = pal.gold.copy(alpha = .2f), modifier = Modifier.padding(vertical = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.MusicNote, null, tint = pal.gold, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(t("صوت ظهور البطاقات", "Card sound"), color = pal.gold, fontWeight = FontWeight.Bold)
        }
        var snd by remember { mutableIntStateOf(p.cardSound) }
        FlowRow {
            listOf(t("صوت ينطق التذكير", "Spoken reminder") to 4, t("ملف من الهاتف", "File from phone") to 6)
                .forEach { (l, v) -> Choice(l, snd == v) { snd = v; p.cardSound = v; Overlay.chime(ctx, v, voice = "adhkar_morning") } }
        }
        if (snd == 6) {
            var name by remember { mutableStateOf(p.customSound?.let { android.net.Uri.parse(it).lastPathSegment } ?: "") }
            val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) {
                    runCatching { ctx.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    p.customSound = uri.toString(); name = uri.lastPathSegment ?: ""
                    Overlay.chime(ctx, 6)
                }
            }
            Button(onClick = { pick.launch(arrayOf("audio/*")) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                IconLabel(Icons.Filled.LibraryMusic, t("اختيار ملف صوتي", "Choose an audio file"))
            }
            Text(if (name.isNotEmpty()) t("الملف المختار: ", "Selected: ") + name else t("لم يُختر ملف بعد؛ سيُستعمل الصوت الناطق.", "No file yet; the spoken reminder will be used."),
                color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            Text(t("اختر مقطعاً قصيراً (ثوانٍ قليلة).", "Pick a short clip (a few seconds)."), color = pal.muted, fontSize = 12.sp)
        } else {
            Text(t("ينطق الصوت نوع التذكير: «حان وقت أذكار الصباح»، «هل أدّيت صلاة العصر في وقتها؟»، «غداً صيام يوم عرفة»…",
                "The voice announces the reminder: “Time for the morning adhkar”, “Have you offered Asr on time?”…"),
                color = pal.muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 6.dp))
            FlowRow {
                listOf(
                    t("أذكار الصباح", "Morning adhkar") to "adhkar_morning", t("صلاة العصر", "Asr") to "prayer_asr",
                    t("يوم عرفة", "'Arafah") to "ev_arafa", t("قبل رمضان بشهر", "Month before Ramadan") to "near30_ram"
                ).forEach { (l, k) -> AssistChip(onClick = { Overlay.chime(ctx, 4, voice = k) }, label = { Text(l) },
                    leadingIcon = { Icon(Icons.Filled.PlayArrow, null, tint = pal.gold) }, modifier = Modifier.padding(end = 6.dp)) }
            }
        }
        Text(t("يحترم الصوت وضع الهاتف: لا صوت في الوضع الصامت أو الاهتزاز.", "Sound respects your phone's silent and vibrate modes."),
            color = pal.muted, fontSize = 12.sp)
    }
}
