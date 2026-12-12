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
    var overlayAsked: Boolean
        get() = p.getBoolean("ov_asked", false)
        set(v) = p.edit().putBoolean("ov_asked", v).apply()
    var widgetExpanded: Boolean
        get() = p.getBoolean("w_exp", true)
        set(v) = p.edit().putBoolean("w_exp", v).apply()
    var adhkarOn: Boolean
        get() = p.getBoolean("ad_on", true)
        set(v) = p.edit().putBoolean("ad_on", v).apply()
    var adhkarOverlay: Boolean
        get() = p.getBoolean("ad_ov", true)
        set(v) = p.edit().putBoolean("ad_ov", v).apply()
    var prayerOn: Boolean
        get() = p.getBoolean("pr_on", true)
        set(v) = p.edit().putBoolean("pr_on", v).apply()
    var prayerOverlay: Boolean
        get() = p.getBoolean("pr_ov", true)
        set(v) = p.edit().putBoolean("pr_ov", v).apply()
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
        events.forEachIndexed { i, e ->
            val fadl = Content.INFO[e.key]
            Notifier.show(
                applicationContext, tomorrow.hashCode() + i,
                t("غداً: ${e.name}", "Tomorrow: ${e.name}"),
                (fadl?.benefit ?: "") + "\n" + HijriEngine.hijri(tomorrow, prefs.adj)
            )
        }
        // تذكير بدخول الشهر الحرام
        val h = HijriEngine.hijri(tomorrow, prefs.adj)
        if (h.day == 1 && h.month in HijriEngine.SACRED) {
            Notifier.show(
                applicationContext, 9999,
                t("يدخل غداً شهر ${HijriEngine.month(h.month)} الحرام", "The sacred month of ${HijriEngine.month(h.month)} begins tomorrow"),
                t("أكثِر من العمل الصالح واحذر الذنوب، فالذنب فيه أعظم والأجر فيه أعظم.", "Increase in good deeds and beware of sins: sin in it is graver and reward greater.")
            )
        }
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
