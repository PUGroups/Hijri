package com.hijri.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.work.*
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** الإعدادات المحفوظة */
class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("hijri", Context.MODE_PRIVATE)
    var adj: Int
        get() = p.getInt("adj", 0)
        set(v) = p.edit().putInt("adj", v).apply()
    var hour: Int
        get() = p.getInt("hour", 20)
        set(v) = p.edit().putInt("hour", v).apply()
    var lang: String
        get() = p.getString("lang", if (java.util.Locale.getDefault().language == "ar") "ar" else "en") ?: "ar"
        set(v) = p.edit().putString("lang", v).apply()
    var theme: Int // 0 النظام، 1 فاتح، 2 داكن
        get() = p.getInt("theme", 0)
        set(v) = p.edit().putInt("theme", v).apply()
    var overlayOn: Boolean
        get() = p.getBoolean("ov_on", true)
        set(v) = p.edit().putBoolean("ov_on", v).apply()
    var overlayMin: Int
        get() = p.getInt("ov_min", 60)
        set(v) = p.edit().putInt("ov_min", v).apply()
    var overlayMode: Int // 0 ذكر، 1 الأيام وفوائدها، 2 كلاهما
        get() = p.getInt("ov_mode", 2)
        set(v) = p.edit().putInt("ov_mode", v).apply()
    /** طريقة التذكير: 0 إشعارات، 1 بطاقات فوق التطبيقات (مستحسن)، 2 الاثنان */
    /** صوت البطاقة: 4 صوت ينطق التذكير، 6 ملف من الهاتف (القيم القديمة تتحوّل إلى الصوت) */
    var cardSound: Int
        get() = if (p.getInt("card_sound", 4) == 6) 6 else 4
        set(v) = p.edit().putInt("card_sound", v).apply()
    var customSound: String?
        get() = p.getString("custom_sound", null)
        set(v) = p.edit().putString("custom_sound", v).apply()
    var nearOn: Boolean
        get() = p.getBoolean("near_on", true)
        set(v) = p.edit().putBoolean("near_on", v).apply()
    /* ---- القرآن والختمة ---- */
    var riwaya: String
        get() = p.getString("riwaya", "hafs") ?: "hafs"
        set(v) = p.edit().putString("riwaya", v).apply()
    var khatmahDays: Int
        get() = p.getInt("kh_days", 30)
        set(v) = p.edit().putInt("kh_days", v).apply()
    var khatmahStart: Long
        get() = p.getLong("kh_start", 0)
        set(v) = p.edit().putLong("kh_start", v).apply()
    var lastPage: Int
        get() = p.getInt("kh_last", 0)
        set(v) = p.edit().putInt("kh_last", v).apply()
    var khatmahCount: Int
        get() = p.getInt("kh_count", 0)
        set(v) = p.edit().putInt("kh_count", v).apply()
    var readerPage: Int
        get() = p.getInt("reader_page", 1)
        set(v) = p.edit().putInt("reader_page", v).apply()
    var wirdOn: Boolean
        get() = p.getBoolean("wird_on", true)
        set(v) = p.edit().putBoolean("wird_on", v).apply()
    var wirdHour: Int
        get() = p.getInt("wird_hour", 21)
        set(v) = p.edit().putInt("wird_hour", v).apply()
    /* ---- الخط ---- */
    var fontScale: Float
        get() = p.getFloat("font_scale", 1f)
        set(v) = p.edit().putFloat("font_scale", v).apply()
    /** سجدات ورش: 13 كما في إصدار المجمع 3.0، أو 11 (عزائم السجود عند المالكية كما في المصاحف المغاربية) */
    var warshSajda11: Boolean
        get() = p.getBoolean("warsh_sajda_11", false)
        set(v) = p.edit().putBoolean("warsh_sajda_11", v).apply()
    var quranScale: Float
        get() = p.getFloat("quran_scale", 1f)
        set(v) = p.edit().putFloat("quran_scale", v).apply()
    /* ---- تذكيرات خاصة ---- */
    var fridayOn: Boolean
        get() = p.getBoolean("fri_on", true)
        set(v) = p.edit().putBoolean("fri_on", v).apply()
    var ramadanOn: Boolean
        get() = p.getBoolean("ram_on", true)
        set(v) = p.edit().putBoolean("ram_on", v).apply()
    var third1On: Boolean
        get() = p.getBoolean("third1_on", false)
        set(v) = p.edit().putBoolean("third1_on", v).apply()
    var third2On: Boolean
        get() = p.getBoolean("third2_on", false)
        set(v) = p.edit().putBoolean("third2_on", v).apply()
    var midnightOn: Boolean
        get() = p.getBoolean("midnight_on", false)
        set(v) = p.edit().putBoolean("midnight_on", v).apply()
    var qiyamOn: Boolean
        get() = p.getBoolean("qiyam_on", false)
        set(v) = p.edit().putBoolean("qiyam_on", v).apply()
    var sadaqahOn: Boolean
        get() = p.getBoolean("sadaqah_on", true)
        set(v) = p.edit().putBoolean("sadaqah_on", v).apply()
    /* ---- الصيام ---- */
    fun fasted(date: String) = p.getBoolean("fast_$date", false)
    fun setFasted(date: String, v: Boolean) = p.edit().putBoolean("fast_$date", v).apply()
    var qadaDays: Int
        get() = p.getInt("qada", 0)
        set(v) = p.edit().putInt("qada", v.coerceAtLeast(0)).apply()
    /* ---- مناسبات شخصية: سطر لكل مناسبة «يوم|شهر|العنوان» ---- */
    var personal: List<Triple<Int, Int, String>>
        get() = (p.getString("personal", "") ?: "").lines().mapNotNull { l ->
            val x = l.split('|', limit = 3); if (x.size == 3) Triple(x[0].toIntOrNull() ?: return@mapNotNull null, x[1].toIntOrNull() ?: return@mapNotNull null, x[2]) else null
        }
        set(v) = p.edit().putString("personal", v.joinToString("\n") { "${it.first}|${it.second}|${it.third.replace("\n", " ").replace("|", " ")}" }).apply()
    var reminderStyle: Int
        get() = p.getInt("rem_style", 1)
        set(v) = p.edit().putInt("rem_style", v).apply()
    var widgetExpanded: Boolean
        get() = p.getBoolean("w_exp", true)
        set(v) = p.edit().putBoolean("w_exp", v).apply()
    var adhkarOn: Boolean
        get() = p.getBoolean("ad_on", true)
        set(v) = p.edit().putBoolean("ad_on", v).apply()
    var prayerOn: Boolean
        get() = p.getBoolean("pr_on", true)
        set(v) = p.edit().putBoolean("pr_on", v).apply()
    var prayerDelay: Int
        get() = p.getInt("pr_delay", 30)
        set(v) = p.edit().putInt("pr_delay", v).apply()
    var method: Int
        get() = p.getInt("pr_method", 0)
        set(v) = p.edit().putInt("pr_method", v).apply()
    var hanafi: Boolean
        get() = p.getBoolean("pr_hanafi", false)
        set(v) = p.edit().putBoolean("pr_hanafi", v).apply()
    var lat: Double
        get() = p.getFloat("lat", 36.7538f).toDouble()
        set(v) = p.edit().putFloat("lat", v.toFloat()).apply()
    var lng: Double
        get() = p.getFloat("lng", 3.0588f).toDouble()
        set(v) = p.edit().putFloat("lng", v.toFloat()).apply()
    var cityName: String
        get() = p.getString("city", "") ?: ""
        set(v) = p.edit().putString("city", v).apply()
    fun prayed(date: String, i: Int) = p.getBoolean("prayed_${date}_$i", false)
    fun setPrayed(date: String, i: Int, v: Boolean) = p.edit().putBoolean("prayed_${date}_$i", v).apply()
    fun isOn(c: Cat) = p.getBoolean(c.name, true)
    fun set(c: Cat, on: Boolean) = p.edit().putBoolean(c.name, on).apply()
    fun enabled() = Cat.entries.filter { isOn(it) }.toSet()
}

/** يقرّر كيف يصل التذكير حسب اختيار المستخدم */
object Remind {
    /** بطاقة فوق التطبيقات: إن اختارها المستخدم وكان الإذن ممنوحاً */
    fun card(ctx: Context) = Prefs(ctx).reminderStyle != 0 && Overlay.allowed(ctx)
    /** إشعار: إن اختاره المستخدم، أو احتياطاً إن اختار البطاقات ولم يمنح الإذن */
    fun notif(ctx: Context) = Prefs(ctx).reminderStyle != 1 || !Overlay.allowed(ctx)
}

object Notifier {
    const val CH = "hijri_reminders"

    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CH, t("تذكير المناسبات", "Occasion reminders"), NotificationManager.IMPORTANCE_HIGH)
            ch.description = t("تذكير بالصيام والمناسبات الهجرية", "Reminders for fasting days and Hijri occasions")
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    fun show(ctx: Context, id: Int, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val pi = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, CH)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFD4AF37.toInt())
            .setLargeIcon(ContextCompat.getDrawable(ctx, R.mipmap.ic_launcher)?.toBitmap(192, 192))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }
}

/** يعمل مرة كل يوم في الساعة المختارة، ويذكّر بمناسبات الغد */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        Lang.load(prefs)
        val tomorrow = LocalDate.now().plusDays(1)
        val events = HijriEngine.eventsOn(tomorrow, prefs.adj).filter { prefs.isOn(it.cat) }
        val ctx = applicationContext
        val cards = mutableListOf<String>()
        events.forEachIndexed { i, e ->
            val fadl = Content.INFO[e.key]
            val title = t("غداً: ${e.name}", "Tomorrow: ${e.name}")
            if (Remind.notif(ctx)) Notifier.show(ctx, tomorrow.hashCode() + i, title,
                (fadl?.benefit ?: "") + "\n" + HijriEngine.hijri(tomorrow, prefs.adj))
            cards += title + (fadl?.benefit?.let { "\n$it" } ?: "")
        }
        // تذكير بدخول الشهر الحرام
        val h = HijriEngine.hijri(tomorrow, prefs.adj)
        if (h.day == 1 && h.month in HijriEngine.SACRED) {
            val title = t("يدخل غداً شهر ${HijriEngine.month(h.month)} الحرام", "The sacred month of ${HijriEngine.month(h.month)} begins tomorrow")
            val body = t("أكثِر من العمل الصالح واحذر الذنوب، فالذنب فيه أعظم والأجر فيه أعظم.", "Increase in good deeds and beware of sins: sin in it is graver and reward greater.")
            if (Remind.notif(ctx)) Notifier.show(ctx, 9999, title, body)
            cards += "$title\n$body"
        }
        // مناسباتي الخاصة
        var personalVoice: String? = null
        prefs.personal.filter { it.first == h.day && it.second == h.month }.forEachIndexed { i, (_, _, title) ->
            val tt = t("غداً: $title", "Tomorrow: $title")
            if (Remind.notif(ctx)) Notifier.show(ctx, 8500 + i, tt, HijriEngine.hijri(tomorrow, prefs.adj).toString())
            cards += tt; personalVoice = "personal"
        }
        // التذكير قبل المناسبات بشهر وبعشرين يوماً
        val near = if (prefs.nearOn) Voice.nearOn(LocalDate.now(), prefs.adj) else emptyList()
        near.forEachIndexed { i, n ->
            if (Remind.notif(ctx)) Notifier.show(ctx, 8000 + i, t(n.ar, n.en), t("استعدّ لها بالنية والعمل الصالح.", "Prepare for it with intention and good deeds."))
            cards += t(n.ar, n.en)
        }
        // صوت أول تذكير في البطاقة
        val voice = events.firstNotNullOfOrNull { Voice.forEvent(it) }
            ?: Voice.forSacred(h.month).takeIf { h.day == 1 }
            ?: personalVoice
            ?: near.firstOrNull()?.key
        if (cards.isNotEmpty() && Remind.card(ctx))
            Overlay.show(ctx, cards.joinToString("\n\n"), listOf(Overlay.Action(t("حسناً", "OK"), primary = true) { }), voice)
        Widgets.updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        private const val NAME = "daily_hijri_reminder"

        fun schedule(ctx: Context) {
            val hour = Prefs(ctx).hour
            val now = LocalDateTime.now()
            var next = now.toLocalDate().atTime(hour, 0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val delay = Duration.between(now, next).toMinutes()
            val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delay, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }

        fun testNow(ctx: Context) {
            WorkManager.getInstance(ctx).enqueue(OneTimeWorkRequestBuilder<ReminderWorker>().build())
            Notifier.show(ctx, 1, t("تم تفعيل التذكير", "Reminders enabled"), t("سيصلك تنبيه في الليلة السابقة لكل مناسبة.", "You will be reminded the evening before each occasion."))
        }
    }
}
