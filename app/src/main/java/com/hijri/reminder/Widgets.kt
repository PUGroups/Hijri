package com.hijri.reminder

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object Widgets {
    const val TOGGLE = "com.hijri.reminder.TOGGLE_WIDGET"

    fun updateAll(ctx: Context) {
        Lang.load(Prefs(ctx))
        val m = AppWidgetManager.getInstance(ctx)
        m.getAppWidgetIds(ComponentName(ctx, SmallWidget::class.java)).forEach { m.updateAppWidget(it, small(ctx)) }
        m.getAppWidgetIds(ComponentName(ctx, LargeWidget::class.java)).forEach { m.updateAppWidget(it, large(ctx)) }
    }

    private fun openApp(ctx: Context) = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun when_(today: LocalDate, e: Event) = when (val d = ChronoUnit.DAYS.between(today, e.date)) {
        0L -> t("اليوم", "Today"); 1L -> t("غداً", "Tomorrow"); else -> t("بعد $d يوم", "in $d days")
    }

    fun small(ctx: Context): RemoteViews {
        val p = Prefs(ctx); val today = LocalDate.now()
        val next = HijriEngine.upcoming(today, 120, p.adj, p.enabled()).firstOrNull()
        return RemoteViews(ctx.packageName, R.layout.widget_small).apply {
            setTextViewText(R.id.w_hijri, HijriEngine.hijri(today, p.adj).toString())
            setTextViewText(R.id.w_next, next?.let { "${it.name} · ${when_(today, it)}" } ?: "")
            setOnClickPendingIntent(R.id.w_root, openApp(ctx))
        }
    }

    fun large(ctx: Context): RemoteViews {
        val p = Prefs(ctx); val today = LocalDate.now()
        val h = HijriEngine.hijri(today, p.adj)
        val list = HijriEngine.upcoming(today, 200, p.adj, p.enabled()).distinctBy { it.key }.take(3)
        val exp = p.widgetExpanded
        return RemoteViews(ctx.packageName, R.layout.widget_large).apply {
            setTextViewText(R.id.w_hijri, h.toString())
            setTextViewText(R.id.w_greg, today.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Lang.locale)))
            setTextViewText(
                R.id.w_haram,
                if (h.month in HijriEngine.SACRED) t("🕌 شهر ${HijriEngine.month(h.month)} من الأشهر الحرم — أكثر من الطاعات واحذر الذنوب", "🕌 ${HijriEngine.month(h.month)} is a sacred month — increase good deeds, beware of sins")
                else t("الأشهر الحرم: ذو القعدة، ذو الحجة، محرم، رجب", "Sacred months: Dhu al-Qa'dah, Dhu al-Hijjah, Muharram, Rajab")
            )
            val ids = listOf(R.id.w_e1, R.id.w_e2, R.id.w_e3)
            ids.forEachIndexed { i, id ->
                val e = list.getOrNull(i)
                setViewVisibility(id, if (e == null) View.GONE else View.VISIBLE)
                if (e != null) setTextViewText(id, "• ${e.name} — ${when_(today, e)}")
            }
            setTextViewText(R.id.w_benefit, list.firstOrNull()?.let { Content.INFO[it.key]?.benefit } ?: "")
            setViewVisibility(R.id.w_body, if (exp) View.VISIBLE else View.GONE)
            setImageViewResource(R.id.w_toggle, if (exp) android.R.drawable.arrow_up_float else android.R.drawable.arrow_down_float)
            val t = Intent(ctx, LargeWidget::class.java).setAction(TOGGLE)
            setOnClickPendingIntent(R.id.w_toggle, PendingIntent.getBroadcast(ctx, 1, t, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            setOnClickPendingIntent(R.id.w_root, openApp(ctx))
        }
    }
}

class SmallWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) =
        ids.forEach { m.updateAppWidget(it, Widgets.small(c)) }
}

class LargeWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) =
        ids.forEach { m.updateAppWidget(it, Widgets.large(c)) }

    override fun onReceive(c: Context, i: Intent) {
        super.onReceive(c, i)
        if (i.action == Widgets.TOGGLE) {
            val p = Prefs(c); p.widgetExpanded = !p.widgetExpanded
            Widgets.updateAll(c)
        }
    }
}
