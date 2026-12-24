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
/* المعاملات الشائعة المعتمدة (كما في مكتبات PrayTimes و Adhan). الترتيب ثابت لأن الإعداد يُحفظ برقمه */
enum class Method(
    val ar: String, val en: String, val fajr: Double, val isha: Double,
    val ishaMinutes: Int = 0, val maghribAngle: Double = 0.833
) {
    ALGERIA("الجزائر — وزارة الشؤون الدينية", "Algeria — Ministry of Religious Affairs", 18.0, 17.0),
    MWL("رابطة العالم الإسلامي", "Muslim World League", 18.0, 17.0),
    UMM_AL_QURA("أم القرى (السعودية)", "Umm al-Qura (Saudi Arabia)", 18.5, 0.0, 90),
    EGYPT("الهيئة المصرية العامة للمساحة", "Egyptian General Authority of Survey", 19.5, 17.5),
    ISNA("أمريكا الشمالية ISNA", "ISNA (North America)", 15.0, 15.0),
    MOROCCO("المغرب — وزارة الأوقاف", "Morocco — Ministry of Habous", 19.0, 17.0),
    TUNISIA("تونس", "Tunisia", 18.0, 18.0),
    KARACHI("جامعة العلوم الإسلامية بكراتشي", "University of Islamic Sciences, Karachi", 18.0, 18.0),
    TURKEY("تركيا — رئاسة الشؤون الدينية", "Turkey — Diyanet", 18.0, 17.0),
    GULF("منطقة الخليج", "Gulf region", 19.5, 0.0, 90),
    DUBAI("الإمارات (دبي)", "UAE (Dubai)", 18.2, 18.2),
    KUWAIT("الكويت", "Kuwait", 18.0, 17.5),
    QATAR("قطر", "Qatar", 18.0, 0.0, 90),
    JORDAN("الأردن", "Jordan", 18.0, 18.0),
    SINGAPORE("سنغافورة وماليزيا (JAKIM)", "Singapore & Malaysia (JAKIM)", 20.0, 18.0),
    INDONESIA("إندونيسيا (Kemenag)", "Indonesia (Kemenag)", 20.0, 18.0),
    FRANCE("فرنسا (UOIF)", "France (UOIF)", 12.0, 12.0),
    RUSSIA("روسيا", "Russia", 16.0, 15.0),
    TEHRAN("معهد الجيوفيزياء بطهران", "Institute of Geophysics, Tehran", 17.7, 14.0, 0, 4.5);
    val title get() = t(ar, en)

    companion object {
        /** الطريقة المناسبة حسب رمز الدولة ISO */
        fun forCountry(cc: String?): Method = when (cc?.uppercase()) {
            "DZ" -> ALGERIA; "MA" -> MOROCCO; "TN" -> TUNISIA; "LY", "EG", "SD", "SY", "LB", "IQ", "PS", "YE" -> EGYPT
            "SA" -> UMM_AL_QURA; "AE" -> DUBAI; "KW" -> KUWAIT; "QA" -> QATAR; "BH", "OM" -> GULF; "JO" -> JORDAN
            "TR" -> TURKEY; "PK", "IN", "BD", "AF" -> KARACHI; "MY", "SG", "BN" -> SINGAPORE; "ID" -> INDONESIA
            "US", "CA" -> ISNA; "FR" -> FRANCE; "RU" -> RUSSIA; "IR" -> TEHRAN
            else -> MWL
        }
    }
}

data class City(val ar: String, val en: String, val lat: Double, val lng: Double, val cc: String = "") { val name get() = t(ar, en) }

object Prayer {
    val NAMES_AR = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
    val NAMES_EN = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    fun name(i: Int) = if (Lang.en) NAMES_EN[i] else NAMES_AR[i]

    val CITIES = listOf(
        // الجزائر
        City("الجزائر العاصمة", "Algiers", 36.7538, 3.0588, "DZ"), City("وهران", "Oran", 35.6971, -0.6308, "DZ"),
        City("قسنطينة", "Constantine", 36.3650, 6.6147, "DZ"), City("سطيف", "Setif", 36.1911, 5.4137, "DZ"),
        City("عنابة", "Annaba", 36.9000, 7.7667, "DZ"), City("باتنة", "Batna", 35.5559, 6.1741, "DZ"),
        City("البليدة", "Blida", 36.4700, 2.8300, "DZ"), City("تلمسان", "Tlemcen", 34.8828, -1.3167, "DZ"),
        City("ورقلة", "Ouargla", 31.9493, 5.3250, "DZ"), City("بسكرة", "Biskra", 34.8500, 5.7333, "DZ"),
        // المغرب العربي
        City("الرباط", "Rabat", 34.0209, -6.8416, "MA"), City("الدار البيضاء", "Casablanca", 33.5731, -7.5898, "MA"),
        City("تونس", "Tunis", 36.8065, 10.1815, "TN"), City("طرابلس", "Tripoli", 32.8872, 13.1913, "LY"),
        City("نواكشوط", "Nouakchott", 18.0735, -15.9582, "MR"),
        // المشرق والخليج
        City("مكة المكرمة", "Makkah", 21.4225, 39.8262, "SA"), City("المدينة المنورة", "Madinah", 24.4672, 39.6111, "SA"),
        City("الرياض", "Riyadh", 24.7136, 46.6753, "SA"), City("دبي", "Dubai", 25.2048, 55.2708, "AE"),
        City("الكويت", "Kuwait City", 29.3759, 47.9774, "KW"), City("الدوحة", "Doha", 25.2854, 51.5310, "QA"),
        City("المنامة", "Manama", 26.2285, 50.5860, "BH"), City("مسقط", "Muscat", 23.5880, 58.3829, "OM"),
        City("عمّان", "Amman", 31.9539, 35.9106, "JO"), City("القدس", "Jerusalem", 31.7683, 35.2137, "PS"),
        City("بيروت", "Beirut", 33.8938, 35.5018, "LB"), City("دمشق", "Damascus", 33.5138, 36.2765, "SY"),
        City("بغداد", "Baghdad", 33.3152, 44.3661, "IQ"), City("صنعاء", "Sanaa", 15.3694, 44.1910, "YE"),
        City("القاهرة", "Cairo", 30.0444, 31.2357, "EG"), City("الخرطوم", "Khartoum", 15.5007, 32.5599, "SD"),
        // آسيا
        City("إسطنبول", "Istanbul", 41.0082, 28.9784, "TR"), City("كراتشي", "Karachi", 24.8607, 67.0011, "PK"),
        City("دلهي", "Delhi", 28.6139, 77.2090, "IN"), City("دكا", "Dhaka", 23.8103, 90.4125, "BD"),
        City("كوالالمبور", "Kuala Lumpur", 3.1390, 101.6869, "MY"), City("جاكرتا", "Jakarta", -6.2088, 106.8456, "ID"),
        City("طهران", "Tehran", 35.6892, 51.3890, "IR"),
        // إفريقيا
        City("داكار", "Dakar", 14.7167, -17.4677, "SN"), City("لاغوس", "Lagos", 6.5244, 3.3792, "NG"),
        // أوروبا وأمريكا
        City("باريس", "Paris", 48.8566, 2.3522, "FR"), City("لندن", "London", 51.5074, -0.1278, "GB"),
        City("برلين", "Berlin", 52.5200, 13.4050, "DE"), City("مدريد", "Madrid", 40.4168, -3.7038, "ES"),
        City("بروكسل", "Brussels", 50.8503, 4.3517, "BE"), City("ستوكهولم", "Stockholm", 59.3293, 18.0686, "SE"),
        City("موسكو", "Moscow", 55.7558, 37.6173, "RU"), City("نيويورك", "New York", 40.7128, -74.0060, "US"),
        City("تورنتو", "Toronto", 43.6532, -79.3832, "CA"), City("سيدني", "Sydney", -33.8688, 151.2093, "AU"),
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
            return if (c < -1 || c > 1) Double.NaN else deg(acos(c)) / 15
        }
        val asrAngle = -deg(atan(1 / ((if (hanafi) 2.0 else 1.0) + tan(rad(abs(lat - decl))))))
        val adjust = tz - lng / 15
        val riseT = angleTime(0.833).let { if (it.isNaN()) 6.0 else it } // نصف النهار (احتياط للمناطق القطبية)
        val sunrise = noon - riseT
        val sunset = noon + riseT
        val night = 24 - (sunset - sunrise)
        var fajr = noon - angleTime(method.fajr)
        val dhuhr = noon + 2.0 / 60 // احتياط دقيقتين بعد الزوال
        val asr = noon + angleTime(asrAngle).let { if (it.isNaN()) riseT * 0.6 else it }
        val maghrib = noon + angleTime(method.maghribAngle).let { if (it.isNaN()) riseT else it }
        var isha = if (method.ishaMinutes > 0) maghrib + method.ishaMinutes / 60.0 else noon + angleTime(method.isha)

        // قاعدة خطوط العرض العليا (Angle-based): إذا لم يغب الشفق أو طال الوقت عن جزء من الليل
        val fajrPortion = method.fajr / 60 * night
        if (fajr.isNaN() || sunrise - fajr > fajrPortion) fajr = sunrise - fajrPortion
        if (method.ishaMinutes == 0) {
            val ishaPortion = method.isha / 60 * night
            if (isha.isNaN() || isha - sunset > ishaPortion) isha = sunset + ishaPortion
        }
        return listOf(fajr, dhuhr, asr, maghrib, isha).map { fixHour(it + adjust) }
    }

    fun toTime(h: Double): LocalTime {
        val m = (h * 60).roundToInt().mod(24 * 60)
        return LocalTime.of(m / 60, m % 60)
    }

    /** عند أول تشغيل: نختار مدينة وطريقة حسب منطقة الجهاز */
    fun initDefaults(ctx: Context) {
        val p = Prefs(ctx)
        if (p.cityName.isNotEmpty()) return
        val cc = java.util.Locale.getDefault().country
        val city = CITIES.firstOrNull { it.cc == cc } ?: CITIES[0]
        p.lat = city.lat; p.lng = city.lng; p.cityName = city.name
        p.method = Method.forCountry(cc.ifEmpty { city.cc }).ordinal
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
        val cc = runCatching {
            @Suppress("DEPRECATION")
            android.location.Geocoder(ctx).getFromLocation(loc.latitude, loc.longitude, 1)?.firstOrNull()?.countryCode
        }.getOrNull()
        if (cc != null) p.method = Method.forCountry(cc).ordinal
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

    /** آخر صلاة دخل وقتها الآن (للتجربة)، أو الفجر إن لم تدخل أي صلاة بعد */
    fun lastStarted(ctx: Context): Int {
        val now = LocalTime.now()
        return Prayer.todayTimes(ctx).indexOfLast { !now.isBefore(it) }.coerceAtLeast(0)
    }

    fun ask(ctx: Context, i: Int, date: String, test: Boolean = false) {
        val p = Prefs(ctx); Lang.load(p)
        if (!test) {
            if (p.prayed(date, i)) return
            // حماية: لا نسأل عن صلاة لم يدخل وقتها بعد
            val d = LocalDate.parse(date)
            val start = d.atTime(Prayer.todayTimes(ctx, d)[i])
            if (LocalDateTime.now().isBefore(start)) { scheduleNext(ctx); return }
        }
        fun action(act: String, code: Int) = PendingIntent.getBroadcast(
            ctx, code, Intent(ctx, PrayerActionReceiver::class.java).setAction(act)
                .putExtra(EXTRA_I, i).putExtra(EXTRA_DATE, date),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val canNotify = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (Remind.notif(ctx) && canNotify) {
        val n = NotificationCompat.Builder(ctx, Notifier.CH)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFD4AF37.toInt())
            .setContentTitle((if (test) t("[تجربة] ", "[Test] ") else "") + t("هل أدّيت صلاة ${Prayer.name(i)} في وقتها؟", "Have you offered ${Prayer.name(i)} prayer at its time?"))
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
        }
        if (Remind.card(ctx))
            Overlay.show(
                ctx, (if (test) t("[تجربة] ", "[Test] ") else "") + t("هل أدّيت صلاة ${Prayer.name(i)} في وقتها؟", "Have you offered ${Prayer.name(i)} prayer at its time?"),
                listOf(
                    Overlay.Action(t("نعم، أدّيتها", "Yes, I prayed"), primary = true) { c ->
                        Prefs(c).setPrayed(date, i, true); NotificationManagerCompat.from(c).cancel(5000 + i)
                        Rewards.notifyIfNew(c)
                    },
                    Overlay.Action(t("ذكّرني بعد 10 دقائق", "Remind me in 10 min")) { c ->
                        NotificationManagerCompat.from(c).cancel(5000 + i); snooze(c, i, date)
                    }
                ),
                voice = Voice.prayer(i)
            )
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
            YES -> { Prefs(c).setPrayed(date, idx, true); Rewards.notifyIfNew(c) }
            SNOOZE -> PrayerScheduler.snooze(c, idx, date)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        PrayerScheduler.scheduleNext(c)
        AdhkarReminder.scheduleNext(c)
        SeasonReminder.scheduleNext(c)
        KhatmahReminder.scheduleNext(c)
        ReminderWorker.schedule(c)
        DhikrWorker.schedule(c)
    }
}
