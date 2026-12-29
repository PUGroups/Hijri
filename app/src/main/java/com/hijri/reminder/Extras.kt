@file:OptIn(ExperimentalLayoutApi::class)

package com.hijri.reminder

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.*

/* ===================== إحصائية الصلوات ===================== */
@Composable
fun StatsTab() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    val today = LocalDate.now()
    val now = LocalTime.now()
    val todayTimes = remember { Prayer.todayTimes(ctx) }

    /** الصلوات المستحقة في يوم: كل الخمس للأيام الماضية، وما دخل وقته لليوم */
    fun due(d: LocalDate) = if (d.isBefore(today)) 5 else todayTimes.count { !now.isBefore(it) }
    fun doneOf(d: LocalDate) = (0..4).count { p.prayed(d.toString(), it) }

    val week = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val weekDone = week.sumOf { doneOf(it) }
    val weekDue = week.sumOf { due(it) }.coerceAtLeast(1)
    val month = (29 downTo 0).map { today.minusDays(it.toLong()) }
    val monthPct = month.sumOf { doneOf(it) } * 100 / month.sumOf { due(it) }.coerceAtLeast(1)
    var streak = 0
    run {
        var d = if (doneOf(today) == 5) today else today.minusDays(1)
        while (doneOf(d) == 5 && streak < 3650) { streak++; d = d.minusDays(1) }
    }
    val perPrayer = (0..4).map { i -> week.count { p.prayed(it.toString(), i) } }
    val dayFmt = DateTimeFormatter.ofPattern("EEE d", Lang.locale)

    LazyColumn {
        item {
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Insights, null, tint = pal.gold, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("صلواتك في أوقاتها هذا الأسبوع", "Your prayers on time this week"), color = pal.gold, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    listOf(
                        "${weekDone * 100 / weekDue}%" to t("الأسبوع", "Week"),
                        "$monthPct%" to t("30 يوماً", "30 days"),
                        "$streak" to t("أيام متتالية 5/5", "5/5 day streak")
                    ).forEach { (v, l) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(v, color = pal.gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                            Text(l, color = pal.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        item {
            Box2 {
                Row {
                    Spacer(Modifier.width(64.dp))
                    (0..4).forEach { Text(Prayer.name(it), color = pal.muted, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.weight(1f)) }
                }
                week.reversed().forEach { d ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                        Text(if (d == today) t("اليوم", "Today") else d.format(dayFmt), color = if (d == today) pal.gold else pal.ink,
                            fontSize = 13.sp, modifier = Modifier.width(64.dp), maxLines = 1)
                        (0..4).forEach { i ->
                            val ok = p.prayed(d.toString(), i)
                            val pending = d == today && now.isBefore(todayTimes[i])
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(22.dp).background(
                                    when { ok -> pal.gold; pending -> Color.Transparent; else -> pal.muted.copy(alpha = .25f) }, CircleShape),
                                    contentAlignment = Alignment.Center) {
                                    if (ok) Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                    else if (pending) Icon(Icons.Filled.Schedule, null, tint = pal.muted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Box2 {
                Text(t("كل صلاة خلال الأسبوع", "Each prayer this week"), color = pal.gold, fontWeight = FontWeight.Bold)
                (0..4).forEach { i ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                        Text(Prayer.name(i), color = pal.ink, fontSize = 13.sp, modifier = Modifier.width(64.dp))
                        LinearProgressIndicator(progress = { perPrayer[i] / 7f }, color = pal.gold, trackColor = pal.gold.copy(alpha = .12f),
                            modifier = Modifier.weight(1f).height(8.dp))
                        Text("  ${perPrayer[i]}/7", color = pal.muted, fontSize = 12.sp)
                    }
                }
                val weakest = (0..4).minByOrNull { perPrayer[it] } ?: 0
                if (perPrayer[weakest] < 7)
                    Text(t("اجتهد أكثر في صلاة ${Prayer.name(weakest)} هذا الأسبوع.", "Try to improve your ${Prayer.name(weakest)} prayer this week."),
                        color = pal.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp))
            }
            FastingCard()
            Text(t("تُحسب الإحصائية مما تسجّله في «صلوات اليوم» أو من زر «نعم، أدّيتها» في التذكير.",
                "Stats come from what you mark in “Today's prayers” or with the “Yes, I prayed” button."),
                color = pal.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

/* ===================== اتجاه القبلة ===================== */
object Qibla {
    const val KAABA_LAT = 21.422487
    const val KAABA_LNG = 39.826206

    fun bearing(lat: Double, lng: Double): Double {
        val p1 = Math.toRadians(lat); val p2 = Math.toRadians(KAABA_LAT)
        val dl = Math.toRadians(KAABA_LNG - lng)
        val y = sin(dl) * cos(p2)
        val x = cos(p1) * sin(p2) - sin(p1) * cos(p2) * cos(dl)
        return (Math.toDegrees(atan2(y, x)) + 360) % 360
    }

    fun distanceKm(lat: Double, lng: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - lat); val dLng = Math.toRadians(KAABA_LNG - lng)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat)) * cos(Math.toRadians(KAABA_LAT)) * sin(dLng / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }
}

/** اتجاه الهاتف بالنسبة للشمال الحقيقي (درجات)، أو null إن لم يتوفر حسّاس */
@Composable
fun rememberHeading(lat: Double, lng: Double): State<Float?> {
    val ctx = LocalContext.current
    val heading = remember { mutableStateOf<Float?>(null) }
    DisposableEffect(lat, lng) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val decl = GeomagneticField(lat.toFloat(), lng.toFloat(), 0f, System.currentTimeMillis()).declination
        val rot = FloatArray(9); val ori = FloatArray(3)
        var smooth: Float? = null
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                SensorManager.getOrientation(rot, ori)
                val az = ((Math.toDegrees(ori[0].toDouble()).toFloat() + decl) + 360f) % 360f
                val prev = smooth
                smooth = if (prev == null) az else {
                    var diff = az - prev
                    if (diff > 180) diff -= 360f; if (diff < -180) diff += 360f
                    (prev + diff * 0.15f + 360f) % 360f
                }
                val s = smooth!!
                if (heading.value == null || abs(s - heading.value!!) > 0.5f) heading.value = s
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(l) }
    }
    return heading
}

@Composable
fun QiblaTab() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    val p = remember { Prefs(ctx) }
    val lat = p.lat; val lng = p.lng
    val qibla = remember(lat, lng) { Qibla.bearing(lat, lng).toFloat() }
    val dist = remember(lat, lng) { Qibla.distanceKm(lat, lng) }
    val headingState = rememberHeading(lat, lng)
    val measurer = rememberTextMeasurer()
    val ink = pal.ink
    val labels = remember(ink) {
        listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0).map { (lbl, deg) ->
            measurer.measure(lbl, TextStyle(color = if (lbl == "N") Color(0xFFD94A4A) else ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)) to deg
        }
    }
    fun diffOf(h: Float?) = if (h == null) null else ((qibla - h + 540f) % 360f) - 180f

    LazyColumn {
        item {
            Box2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Explore, null, tint = pal.gold, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text(t("اتجاه القبلة", "Qibla direction"), color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${p.cityName.ifEmpty { Prayer.CITIES[0].name }}", color = pal.muted, fontSize = 12.sp)
                }
                Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val h = headingState.value
                        val diff = diffOf(h); val aligned = diff != null && abs(diff) < 4f
                        val c = Offset(size.width / 2, size.height / 2)
                        val r = size.minDimension / 2 * 0.92f
                        val dialRot = -(h ?: 0f)
                        drawCircle(if (aligned) pal.gold.copy(alpha = .25f) else pal.card, r, c)
                        drawCircle(pal.gold, r, c, style = Stroke(3f))
                        rotate(dialRot, c) {
                            for (i in 0 until 72) {
                                val a = Math.toRadians(i * 5.0); val long = i % 18 == 0
                                val r1 = r * (if (long) 0.84f else 0.91f)
                                drawLine(if (long) pal.gold else pal.muted, Offset(c.x + r1 * sin(a).toFloat(), c.y - r1 * cos(a).toFloat()),
                                    Offset(c.x + r * 0.97f * sin(a).toFloat(), c.y - r * 0.97f * cos(a).toFloat()), strokeWidth = if (long) 4f else 2f)
                            }
                            labels.forEach { (tl, deg) ->
                                val a = Math.toRadians(deg)
                                val pos = Offset(c.x + r * 0.72f * sin(a).toFloat() - tl.size.width / 2, c.y - r * 0.72f * cos(a).toFloat() - tl.size.height / 2)
                                drawText(tl, topLeft = pos)
                            }
                            val qa = Math.toRadians(qibla.toDouble())
                            // سهم القبلة
                            val tip = Offset(c.x + r * 0.40f * sin(qa).toFloat(), c.y - r * 0.40f * cos(qa).toFloat())
                            drawLine(pal.gold, c, tip, strokeWidth = 8f)
                        }
                        // الكعبة: تُرسم قائمة دائماً (لا تدور مع القرص) في اتجاه القبلة
                        val ka = Math.toRadians((qibla + dialRot).toDouble())
                        drawKaaba(Offset(c.x + r * 0.58f * sin(ka).toFloat(), c.y - r * 0.58f * cos(ka).toFloat()), r * 0.24f, pal.gold)
                        // مؤشر أعلى الهاتف
                        val path = Path().apply { moveTo(c.x, c.y - r - 2f); lineTo(c.x - 14f, c.y - r + 26f); lineTo(c.x + 14f, c.y - r + 26f); close() }
                        drawPath(path, if (aligned) pal.gold else pal.ink)
                        drawCircle(pal.gold, 10f, c)
                    }
                }
                QiblaHint(headingState, qibla, ::diffOf)
Text(
                    when {
                        h == null -> t("لا يوجد حسّاس بوصلة في هاتفك. اتجه ${qibla.roundToInt()}° من الشمال.", "No compass sensor. Face ${qibla.roundToInt()}° from north.")
                        aligned -> t("أنت الآن باتجاه القبلة", "You are facing the Qibla")
                        diff!! > 0 -> t("استدر يميناً ${diff.roundToInt()}°", "Turn right ${diff.roundToInt()}°")
                        else -> t("استدر يساراً ${(-diff!!).roundToInt()}°", "Turn left ${(-diff!!).roundToInt()}°")
                    },
                    color = if (aligned) pal.gold else pal.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    listOf(
                        "${qibla.roundToInt()}°" to t("اتجاه القبلة من الشمال", "Qibla from north"),
                        "${"%,d".format(dist.roundToInt())} " + t("كم", "km") to t("المسافة إلى الكعبة", "Distance to the Kaaba")
                    ).forEach { (v, l) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(v, color = pal.gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text(l, color = pal.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            Text(t("ضع الهاتف أفقياً بعيداً عن المعادن والمغناطيس. إن كانت البوصلة غير دقيقة، حرّك الهاتف على شكل الرقم 8 لمعايرتها. الموقع يُؤخذ من إعدادات الصلاة.",
                "Hold the phone flat, away from metal and magnets. If the compass is inaccurate, move the phone in a figure-8 to calibrate. Location comes from prayer settings."),
                color = pal.muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}


/** رسم الكعبة المشرّفة بمنظور ثلاثي الأبعاد: الوجه والجانب والسقف، مع حزام الكسوة الذهبي والباب */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawKaaba(c: Offset, s: Float, gold: Color) {
    fun poly(vararg xy: Float) = Path().apply { moveTo(xy[0], xy[1]); var i = 2; while (i < xy.size) { lineTo(xy[i], xy[i + 1]); i += 2 }; close() }
    val l = c.x - .5f * s; val m = c.x + .18f * s; val rr = c.x + .5f * s
    val top = c.y - .32f * s; val bot = c.y + .5f * s; val dy = .18f * s
    // ظل خفيف
    drawOval(Color.Black.copy(alpha = .25f), Offset(l, bot - .06f * s), Size(s * 1.05f, .16f * s))
    // السقف
    drawPath(poly(l, top, m, top, rr, top - dy, l + (rr - m), top - dy), Color(0xFF3A3A3A))
    // الوجه الأمامي
    drawRect(Color(0xFF141414), Offset(l, top), Size(m - l, bot - top))
    // الجانب
    drawPath(poly(m, top, rr, top - dy, rr, bot - dy, m, bot), Color(0xFF262626))
    // حزام الكسوة الذهبي
    val by = top + .2f * s; val bh = .09f * s
    drawRect(gold, Offset(l, by), Size(m - l, bh))
    drawPath(poly(m, by, rr, by - dy, rr, by - dy + bh, m, by + bh), gold.copy(alpha = .8f))
    // الباب
    drawRect(gold, Offset(l + .10f * s, c.y + .02f * s), Size(.16f * s, .36f * s))
    drawRect(Color(0xFF8A6A12), Offset(l + .12f * s, c.y + .05f * s), Size(.12f * s, .3f * s), style = Stroke(s * .02f))
    // حواف رفيعة
    drawPath(poly(l, top, m, top, m, bot, l, bot), Color.White.copy(alpha = .12f), style = Stroke(s * .015f))
}


/** نص التوجيه وحده يُعاد رسمه مع تغيّر الحسّاس */
@Composable
private fun QiblaHint(heading: State<Float?>, qibla: Float, diffOf: (Float?) -> Float?) {
    val pal = LocalPal.current
    val h = heading.value
    val diff = diffOf(h)
    val aligned = diff != null && abs(diff) < 4f
    // تقريب لأقرب درجة حتى لا يتغير النص مع كل اهتزاز بسيط
    Text(
        when {
            h == null -> t("لا يوجد حسّاس بوصلة في هاتفك. اتجه ${qibla.roundToInt()}° من الشمال.", "No compass sensor. Face ${qibla.roundToInt()}° from north.")
            aligned -> t("أنت الآن باتجاه القبلة", "You are facing the Qibla")
            diff!! > 0 -> t("استدر يميناً ${diff.roundToInt()}°", "Turn right ${diff.roundToInt()}°")
            else -> t("استدر يساراً ${(-diff!!).roundToInt()}°", "Turn left ${(-diff!!).roundToInt()}°")
        },
        color = if (aligned) pal.gold else pal.ink, fontWeight = FontWeight.Bold, fontSize = 18.sp,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
    )
}
