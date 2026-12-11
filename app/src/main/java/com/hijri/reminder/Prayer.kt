package com.hijri.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.*

/* ---------- طرق الحساب ---------- */
enum class Method(val ar: String, val en: String, val fajr: Double, val isha: Double, val ishaMinutes: Int = 0) {
    ALGERIA("وزارة الشؤون الدينية الجزائرية", "Algeria (Ministry of Religious Affairs)", 18.0, 17.0),
    MWL("رابطة العالم الإسلامي", "Muslim World League", 18.0, 17.0),
    UMM_AL_QURA("أم القرى (مكة)", "Umm al-Qura (Makkah)", 18.5, 0.0, 90),
    EGYPT("الهيئة المصرية العامة للمساحة", "Egyptian General Authority", 19.5, 17.5),
    ISNA("أمريكا الشمالية ISNA", "ISNA (North America)", 15.0, 15.0);
    val title get() = t(ar, en)
}

data class City(val ar: String, val en: String, val lat: Double, val lng: Double) { val name get() = t(ar, en) }

object Prayer {
    val NAMES_AR = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
    val NAMES_EN = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    fun name(i: Int) = if (Lang.en) NAMES_EN[i] else NAMES_AR[i]

    val CITIES = listOf(
        City("الجزائر العاصمة", "Algiers", 36.7538, 3.0588),
        City("وهران", "Oran", 35.6971, -0.6308),
        City("قسنطينة", "Constantine", 36.3650, 6.6147),
        City("سطيف", "Setif", 36.1911, 5.4137),
        City("مكة المكرمة", "Makkah", 21.4225, 39.8262),
        City("المدينة المنورة", "Madinah", 24.4672, 39.6111),
        City("القاهرة", "Cairo", 30.0444, 31.2357),
        City("الرباط", "Rabat", 34.0209, -6.8416),
        City("تونس", "Tunis", 36.8065, 10.1815),
    )

    private fun rad(d: Double) = d * PI / 180
    private fun deg(r: Double) = r * 180 / PI
    private fun fixAngle(a: Double) = (a % 360 + 360) % 360
    private fun fixHour(h: Double) = (h % 24 + 24) % 24

    /** يعيد أوقات الصلوات الخمس بالساعات المحلية (عشرية) */
    fun times(date: LocalDate, lat: Double, lng: Double, method: Method, hanafi: Boolean): List<Double> {
        val tz = ZoneId.systemDefault().rules.getOffset(date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant()).totalSeconds / 3600.0
        val jd = date.toEpochDay() + 2440587.5 + 0.5 - lng / (15 * 24)
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(rad(g)) + 0.020 * sin(rad(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(deg(atan2(cos(rad(e)) * sin(rad(l)), cos(rad(l)))) / 15)
        val eqt = q / 15 - ra
        val decl = deg(asin(sin(rad(e)) * sin(rad(l))))

        val noon = fixHour(12 - eqt)
        fun angleTime(angle: Double): Double {
            val c = (-sin(rad(angle)) - sin(rad(decl)) * sin(rad(lat))) / (cos(rad(decl)) * cos(rad(lat)))
            return deg(acos(c.coerceIn(-1.0, 1.0))) / 15
        }
        val asrAngle = -deg(atan(1 / ((if (hanafi) 2.0 else 1.0) + tan(rad(abs(lat - decl))))))
        val adjust = tz - lng / 15
        val fajr = noon - angleTime(method.fajr)
        val dhuhr = noon + 2.0 / 60 // احتياط دقيقتين بعد الزوال
        val asr = noon + angleTime(asrAngle)
        val maghrib = noon + angleTime(0.833)
        val isha = if (method.ishaMinutes > 0) maghrib + method.ishaMinutes / 60.0 else noon + angleTime(method.isha)
        return listOf(fajr, dhuhr, asr, maghrib, isha).map { fixHour(it + adjust) }
    }

    fun toTime(h: Double): LocalTime {
        val m = (h * 60).roundToInt().mod(24 * 60)
        return LocalTime.of(m / 60, m % 60)
    }

    fun todayTimes(ctx: Context, date: LocalDate = LocalDate.now()): List<LocalTime> {
        val p = Prefs(ctx)
        return times(date, p.lat, p.lng, Method.entries[p.method], p.hanafi).map { toTime(it) }
    }

    @SuppressLint("MissingPermission")
    fun locate(ctx: Context): Boolean {
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!ok) return false
        val lm = ctx.getSystemService(LocationManager::class.java)
        val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time } ?: return false
        val p = Prefs(ctx)
        p.lat = loc.latitude; p.lng = loc.longitude; p.cityName = t("موقعي الحالي", "My location")
        return true
    }
}

/* ---------- جدولة تذكير «هل صليت؟» ---------- */
object PrayerScheduler {
    const val EXTRA_I = "i"; const val EXTRA_DATE = "date"

    fun scheduleNext(ctx: Context) {
        val p = Prefs(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(ctx, 100, Intent(ctx, PrayerAlarmReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.cancel(pi)
        if (!p.prayerOn) return
        val now = LocalDateTime.now()
        for (dayOff in 0..1) {
            val date = now.toLocalDate().plusDays(dayOff.toLong())
            Prayer.todayTimes(ctx, date).forEachIndexed { i, tm ->
                val at = date.atTime(tm).plusMinutes(p.prayerDelay.toLong())
                if (at.isAfter(now)) {
                    val intent = Intent(ctx, PrayerAlarmReceiver::class.java)
                        .putExtra(EXTRA_I, i).putExtra(EXTRA_DATE, date.toString())
                    val pend = PendingIntent.getBroadcast(ctx, 100, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                    val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
                    if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pend)
                    else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pend)
                    return
                }
            }
        }
    }

    fun snooze(ctx: Context, i: Int, date: String, minutes: Int = 10) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val intent = Intent(ctx, PrayerAlarmReceiver::class.java)
            .putExtra(EXTRA_I, i).putExtra(EXTRA_DATE, date).putExtra("snooze", true)
        val pend = PendingIntent.getBroadcast(ctx, 200 + i, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + minutes * 60_000L, pend)
    }

    fun ask(ctx: Context, i: Int, date: String) {
        val p = Prefs(ctx); Lang.load(p)
        if (p.prayed(date, i)) return
        fun action(act: String, code: Int) = PendingIntent.getBroadcast(
            ctx, code, Intent(ctx, PrayerActionReceiver::class.java).setAction(act)
                .putExtra(EXTRA_I, i).putExtra(EXTRA_DATE, date),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val n = NotificationCompat.Builder(ctx, Notifier.CH)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFD4AF37.toInt())
            .setContentTitle(t("هل أدّيت صلاة ${Prayer.name(i)} في وقتها؟", "Have you offered ${Prayer.name(i)} prayer at its time?"))
            .setContentText(t("سُئل النبي ﷺ: أيّ العمل أحب إلى الله؟ قال: «الصَّلَاةُ عَلَى وَقْتِهَا» — متفق عليه",
                "The Prophet ﷺ was asked which deed is dearest to Allah. He said: “Prayer at its time.” — Agreed upon"))
            .setStyle(NotificationCompat.BigTextStyle().bigText(t(
                "سُئل النبي ﷺ: أيّ العمل أحب إلى الله؟ قال: «الصَّلَاةُ عَلَى وَقْتِهَا».\n— متفق عليه: البخاري (527)، مسلم (85)",
                "The Prophet ﷺ was asked: “Which deed is the dearest to Allah?” He replied: “To offer the prayers at their fixed times.”\n— Agreed upon: al-Bukhari 527, Muslim 85")))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(0, t("نعم، صليت", "Yes, I prayed"), action(PrayerActionReceiver.YES, 300 + i))
            .addAction(0, t("ذكّرني بعد 10 دقائق", "Remind me in 10 min"), action(PrayerActionReceiver.SNOOZE, 400 + i))
            .build()
        NotificationManagerCompat.from(ctx).notify(5000 + i, n)
        if (p.prayerOverlay && Overlay.allowed(ctx))
            Overlay.show(ctx, t("هل أدّيت صلاة ${Prayer.name(i)} في وقتها؟", "Have you offered ${Prayer.name(i)} prayer at its time?"))
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val idx = i.getIntExtra(PrayerScheduler.EXTRA_I, -1)
        val date = i.getStringExtra(PrayerScheduler.EXTRA_DATE)
        if (idx >= 0 && date != null) PrayerScheduler.ask(c, idx, date)
        if (!i.getBooleanExtra("snooze", false)) PrayerScheduler.scheduleNext(c)
    }
}

class PrayerActionReceiver : BroadcastReceiver() {
    companion object { const val YES = "com.hijri.reminder.PRAYED"; const val SNOOZE = "com.hijri.reminder.SNOOZE" }
    override fun onReceive(c: Context, i: Intent) {
        val idx = i.getIntExtra(PrayerScheduler.EXTRA_I, 0)
        val date = i.getStringExtra(PrayerScheduler.EXTRA_DATE) ?: LocalDate.now().toString()
        NotificationManagerCompat.from(c).cancel(5000 + idx)
        when (i.action) {
            YES -> Prefs(c).setPrayed(date, idx, true)
            SNOOZE -> PrayerScheduler.snooze(c, idx, date)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        PrayerScheduler.scheduleNext(c)
        ReminderWorker.schedule(c)
        DhikrWorker.schedule(c)
    }
}
