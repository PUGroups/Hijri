package com.hijri.reminder

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.work.*
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** شريط رقيق يظهر فوق التطبيقات، يختفي باللمس أو بعد 12 ثانية */
object Overlay {
    private var current: View? = null

    fun allowed(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun permissionIntent(ctx: Context) =
        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    data class Action(val label: String, val primary: Boolean = false, val run: (Context) -> Unit)

    /**
     * صوت ظهور البطاقة: 4 صوت ينطق التذكير، 6 ملف من الهاتف.
     * voice مفتاح واحد أو عدة مفاتيح مفصولة بفاصلة تُنطق بالترتيب (حين تجمع البطاقة أكثر من تذكير).
     * يحترم الوضع الصامت والاهتزاز في الهاتف.
     */
    fun chime(ctx: Context, mode: Int = Prefs(ctx).cardSound, voice: String? = null) {
        val am = ctx.getSystemService(android.media.AudioManager::class.java)
        if (am.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL) return
        // الاحتياط: صوت «فائدة اليوم» حين لا يوجد تسجيل خاص بالتذكير
        val spoken: List<Any> = (voice ?: "").split(',').filter { it.isNotBlank() }.mapNotNull { Voice.res(ctx, it.trim()) }
            .distinct().ifEmpty { listOfNotNull(Voice.res(ctx, "benefit_today")) }
        val src: List<Any> = when (mode) {
            6 -> Prefs(ctx).customSound?.let { listOf(android.net.Uri.parse(it)) } ?: spoken
            else -> spoken
        }
        playQueue(ctx, src)
    }

    private var player: android.media.MediaPlayer? = null

    /** تشغيل الأصوات واحداً بعد الآخر */
    private fun playQueue(ctx: Context, queue: List<Any>) {
        if (queue.isEmpty()) return
        runCatching { player?.release() }
        val attrs = android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        runCatching {
            val mp = android.media.MediaPlayer()
            mp.setAudioAttributes(attrs)
            when (val src = queue[0]) {
                is Int -> ctx.resources.openRawResourceFd(src).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                is android.net.Uri -> mp.setDataSource(ctx, src)
            }
            mp.setOnCompletionListener { it.release(); if (player === it) player = null; playQueue(ctx, queue.drop(1)) }
            mp.setOnErrorListener { p, _, _ -> p.release(); playQueue(ctx, queue.drop(1)); true }
            mp.prepare(); mp.start(); player = mp
        }.onFailure { playQueue(ctx, queue.drop(1)) }
    }

    private data class Pending(val text: String, val actions: List<Action>, val voice: String?)
    private val pending = ArrayDeque<Pending>()

    /**
     * عرض بطاقة. إن كانت بطاقة أخرى ظاهرة تُحفظ الجديدة وتظهر بعد إغلاق الحالية،
     * فلا يُمحى سؤال الصلاة مثلاً ولا ينقطع صوته بتذكير آخر وصل في الوقت نفسه.
     * waitIfBusy=false للبطاقات الدورية (الأذكار) فتُترك إن كانت بطاقة أخرى ظاهرة.
     */
    fun show(ctx: Context, text: String, actions: List<Action> = emptyList(), voice: String? = null, waitIfBusy: Boolean = true) {
        val app = ctx.applicationContext
        if (!allowed(app)) return
        Handler(Looper.getMainLooper()).post {
            if (current != null) {
                if (waitIfBusy && pending.none { it.text == text } && pending.size < 6) pending.addLast(Pending(text, actions, voice))
                return@post
            }
            showNow(app, text, actions, voice)
        }
    }

    private fun showNext(app: Context) {
        val next = pending.removeFirstOrNull() ?: return
        Handler(Looper.getMainLooper()).postDelayed({ if (current == null) showNow(app, next.text, next.actions, next.voice) else pending.addFirst(next) }, 700)
    }

    private fun showNow(app: Context, text: String, actions: List<Action>, voice: String?) {
        chime(app, voice = voice)
        run {
            val wm = app.getSystemService(WindowManager::class.java)
            val dp = app.resources.displayMetrics.density

            val tv = TextView(app).apply {
                this.text = text
                setTextColor(0xFFF3EFE3.toInt())
                textSize = 15f
                gravity = Gravity.CENTER
                textDirection = if (Lang.en) View.TEXT_DIRECTION_FIRST_STRONG else View.TEXT_DIRECTION_RTL
                setLineSpacing(0f, 1.2f)
                setPadding((18 * dp).toInt(), (10 * dp).toInt(), (18 * dp).toInt(), (10 * dp).toInt())
                background = GradientDrawable(
                    GradientDrawable.Orientation.RIGHT_LEFT,
                    intArrayOf(0xF20F2A22.toInt(), 0xF21D4036.toInt())
                ).apply {
                    cornerRadius = 22 * dp
                    setStroke((1 * dp).toInt(), 0xFFD4AF37.toInt())
                }
                elevation = 8 * dp
            }
            val card = android.widget.LinearLayout(app).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                background = tv.background; tv.background = null
                elevation = 8 * dp
                addView(tv)
            }
            val box = FrameLayout(app).apply {
                setPadding((12 * dp).toInt(), 0, (12 * dp).toInt(), 0)
                addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            val lp = WindowManager.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP; y = (40 * dp).toInt() }

            fun remove() {
                if (box.isAttachedToWindow) runCatching { wm.removeView(box) }
                if (current === box) { current = null; showNext(app) }
            }
            fun dismiss() { box.animate().alpha(0f).translationY(-20 * dp).setDuration(200).withEndAction { remove() } }
            tv.setOnClickListener { dismiss() }
            if (actions.isNotEmpty()) {
                val row = android.widget.LinearLayout(app).apply {
                    orientation = android.widget.LinearLayout.HORIZONTAL
                    layoutDirection = if (Lang.en) View.LAYOUT_DIRECTION_LTR else View.LAYOUT_DIRECTION_RTL
                    setPadding((10 * dp).toInt(), 0, (10 * dp).toInt(), (10 * dp).toInt())
                }
                actions.forEach { a ->
                    val b = TextView(app).apply {
                        this.text = a.label
                        textSize = 14f
                        gravity = Gravity.CENTER
                        setTextColor(if (a.primary) 0xFF111111.toInt() else 0xFFF3EFE3.toInt())
                        setPadding((12 * dp).toInt(), (9 * dp).toInt(), (12 * dp).toInt(), (9 * dp).toInt())
                        background = GradientDrawable().apply {
                            cornerRadius = 14 * dp
                            if (a.primary) setColor(0xFFD4AF37.toInt())
                            else { setColor(0x33FFFFFF); setStroke((1 * dp).toInt(), 0x99D4AF37.toInt()) }
                        }
                        setOnClickListener { a.run(app); dismiss() }
                    }
                    row.addView(b, android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = (4 * dp).toInt(); marginEnd = (4 * dp).toInt()
                    })
                }
                card.addView(row)
            }
            box.alpha = 0f
            box.translationY = -20 * dp
            runCatching { wm.addView(box, lp); current = box }
            box.animate().alpha(1f).translationY(0f).setDuration(300)
            box.postDelayed({ remove() }, if (actions.isEmpty()) 12_000L else 60_000L)
        }
    }
}

object DhikrText {
    /** صوت آخر نص: «حان وقت الذِّكر» للأذكار */
    var lastVoice: String? = null

    fun compose(ctx: Context): String {
        val p = Prefs(ctx)
        Lang.load(p)
        val useDays = when (p.overlayMode) { 0 -> false; 1 -> true; else -> (0..1).random() == 1 }
        lastVoice = if (useDays) "benefit_today" else "dhikr_time"
        return if (useDays) dayText(p) else Content.randomDhikr()
    }

    private fun dayText(p: Prefs): String {
        val today = LocalDate.now()
        for (i in 0..1) {
            val e = HijriEngine.eventsOn(today.plusDays(i.toLong()), p.adj).firstOrNull { p.isOn(it.cat) }
            if (e != null) {
                val b = Content.INFO[e.key]?.benefit ?: ""
                return "${if (i == 0) t("اليوم", "Today") else t("غداً", "Tomorrow")}: ${e.name}\n$b"
            }
        }
        val h = HijriEngine.hijri(today, p.adj)
        if (h.month in HijriEngine.SACRED)
            return t("نحن في شهر ${HijriEngine.month(h.month)} الحرام\nالذنب فيه أعظم والعمل الصالح أعظم أجراً", "We are in the sacred month of ${HijriEngine.month(h.month)}\nSin is graver and good deeds carry greater reward")
        val f = Content.INFO.values.random()
        return "${f.title}\n${f.benefit}"
    }
}

class DhikrWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val text = DhikrText.compose(applicationContext)
        Overlay.show(applicationContext, text, voice = DhikrText.lastVoice, waitIfBusy = false)
        return Result.success()
    }

    companion object {
        private const val NAME = "dhikr_overlay"
        fun schedule(ctx: Context) {
            val p = Prefs(ctx)
            val wm = WorkManager.getInstance(ctx)
            if (!p.overlayOn) { wm.cancelUniqueWork(NAME); return }
            val m = p.overlayMin.toLong().coerceAtLeast(15)
            val req = PeriodicWorkRequestBuilder<DhikrWorker>(m, TimeUnit.MINUTES)
                .setInitialDelay(m, TimeUnit.MINUTES).build()
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
