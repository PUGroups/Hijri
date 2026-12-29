package com.hijri.reminder

import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * تشغيل التذكيرات في الخلفية: تحسين البطارية، والمنبهات الدقيقة، وقيود الشركات المصنّعة
 * (شاومي وريدمي وسامسونغ وهواوي وأوبو وفيفو...) التي توقف التطبيقات في الخلفية فتضيع التذكيرات.
 */
object Battery {
    fun ignoring(ctx: Context): Boolean =
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    fun exactAlarms(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    val brand: String get() = Build.MANUFACTURER.lowercase()

    /** شاشات «التشغيل التلقائي» و«إدارة البطارية» الخاصة بكل شركة، تُجرّب بالترتيب */
    private val AUTOSTART = listOf(
        "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
        "com.samsung.android.lool" to "com.samsung.android.sm.battery.ui.BatteryActivity",
        "com.samsung.android.lool" to "com.samsung.android.sm.ui.battery.BatteryActivity",
        "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        "com.huawei.systemmanager" to "com.huawei.systemmanager.optimize.process.ProtectActivity",
        "com.hihonor.systemmanager" to "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
        "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
        "com.coloros.safecenter" to "com.coloros.safecenter.startupapp.StartupAppListActivity",
        "com.oplus.safecenter" to "com.oplus.safecenter.permission.startup.StartupAppListActivity",
        "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
        "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
        "com.asus.mobilemanager" to "com.asus.mobilemanager.MainActivity",
        "com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
    )

    private fun canOpen(ctx: Context, i: Intent) = i.resolveActivity(ctx.packageManager) != null

    fun autostartIntent(ctx: Context): Intent? = AUTOSTART.asSequence()
        .map { (p, c) -> Intent().setComponent(ComponentName(p, c)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        .firstOrNull { canOpen(ctx, it) }

    private fun start(ctx: Context, vararg intents: Intent) {
        for (i in intents) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (canOpen(ctx, i) && runCatching { ctx.startActivity(i) }.isSuccess) return
        }
    }

    /** صفحة البطارية: قائمة استثناء تحسين البطارية، ثم صفحة معلومات التطبيق */
    fun openBattery(ctx: Context) = start(ctx,
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))

    fun openAppInfo(ctx: Context) = start(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))

    fun openExactAlarms(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 31) start(ctx,
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
    }

    fun openAutostart(ctx: Context) { autostartIntent(ctx)?.let { runCatching { ctx.startActivity(it) } } ?: openAppInfo(ctx) }

    /** خطوات خاصة بشركة الهاتف */
    fun brandSteps(): List<String> = when {
        brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") -> listOf(
            t("فعّل «التشغيل التلقائي» للتطبيق.", "Turn on “Autostart” for the app."),
            t("البطارية ← «بلا قيود».", "Battery saver → “No restrictions”."),
            t("في قائمة التطبيقات الحديثة اسحب بطاقة التطبيق للأسفل واضغط القفل حتى لا يُغلق.", "In recent apps, pull the app card down and tap the lock so it is not cleared."))
        brand.contains("samsung") -> listOf(
            t("البطارية ← «غير مقيّد».", "Battery → “Unrestricted”."),
            t("العناية بالجهاز ← البطارية ← حدود استخدام الخلفية: أزل التطبيق من «التطبيقات النائمة» و«النائمة بعمق».", "Device care → Battery → Background usage limits: remove the app from “Sleeping” and “Deep sleeping” apps."),
            t("أضفه إلى «التطبيقات التي لا تنام أبداً».", "Add it to “Never sleeping apps”."))
        brand.contains("huawei") || brand.contains("honor") -> listOf(
            t("تشغيل التطبيقات ← أوقف «الإدارة التلقائية» للتطبيق.", "App launch → turn off “Manage automatically” for the app."),
            t("فعّل: التشغيل التلقائي، والتشغيل الثانوي، والتشغيل في الخلفية.", "Enable: Auto-launch, Secondary launch, Run in background."))
        brand.contains("oppo") || brand.contains("realme") || brand.contains("oneplus") -> listOf(
            t("فعّل «السماح بالتشغيل التلقائي».", "Enable “Allow auto launch”."),
            t("البطارية ← «السماح بالنشاط في الخلفية».", "Battery → “Allow background activity”."))
        brand.contains("vivo") || brand.contains("iqoo") -> listOf(
            t("فعّل «التشغيل التلقائي» و«السماح بالاستهلاك العالي في الخلفية».", "Enable “Autostart” and “Allow high background power consumption”."))
        else -> listOf(t("البطارية ← «غير مقيّد» أو «بلا قيود».", "Battery → “Unrestricted”."))
    }

    fun allGood(ctx: Context) = ignoring(ctx) && exactAlarms(ctx)
}

/** قسم الإعدادات: حالة كل إذن مع زر يفتح صفحته، وخطوات خاصة بشركة الهاتف */
@Composable
fun BackgroundSettings() {
    val ctx = LocalContext.current
    val pal = LocalPal.current
    var ign by remember { mutableStateOf(Battery.ignoring(ctx)) }
    var exact by remember { mutableStateOf(Battery.exactAlarms(ctx)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) { ign = Battery.ignoring(ctx); exact = Battery.exactAlarms(ctx) } }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
    }
    SectionTitle(Icons.Filled.BatteryChargingFull, t("عمل التذكيرات في الخلفية", "Reminders in the background"))
    Box2 {
        Text(t("بعض الهواتف توقف التطبيقات في الخلفية لتوفير البطارية فتتأخر التذكيرات أو لا تصل. اضبط ما يلي مرة واحدة:",
            "Some phones stop background apps to save battery, so reminders arrive late or not at all. Set these once:"),
            color = pal.muted, fontSize = 13.sp, lineHeight = 20.sp)
        @Composable
        fun row(ok: Boolean, label: String, button: String, onClick: () -> Unit) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline, null, tint = if (ok) pal.gold else pal.muted, modifier = Modifier.size(20.dp))
                Text(label, color = pal.ink, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                if (!ok) OutlinedButton(onClick = onClick) { Text(button, color = pal.gold, fontSize = 13.sp) }
            }
        }
        row(ign, t("إيقاف تحسين البطارية للتطبيق", "Battery optimization off for the app"), t("فتح", "Open")) { Battery.openBattery(ctx) }
        row(exact, t("المنبهات الدقيقة (لمواعيد الصلاة والتذكيرات)", "Exact alarms (prayer and reminder times)"), t("سماح", "Allow")) { Battery.openExactAlarms(ctx) }
        Text(t("هاتفك: ${Build.MANUFACTURER}", "Your phone: ${Build.MANUFACTURER}"), color = pal.gold, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
        Battery.brandSteps().forEach { Text("• $it", color = pal.ink, fontSize = 14.sp, lineHeight = 22.sp, modifier = Modifier.padding(top = 4.dp)) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            if (Battery.autostartIntent(ctx) != null)
                OutlinedButton(onClick = { Battery.openAutostart(ctx) }, modifier = Modifier.weight(1f).padding(end = 4.dp)) { Text(t("التشغيل التلقائي", "Autostart"), color = pal.gold, fontSize = 13.sp) }
            OutlinedButton(onClick = { Battery.openAppInfo(ctx) }, modifier = Modifier.weight(1f)) { Text(t("معلومات التطبيق", "App info"), color = pal.gold, fontSize = 13.sp) }
        }
    }
}

/** نافذة تظهر مرة واحدة عند الفتح إن كانت قيود البطارية قد توقف التذكيرات */
@Composable
fun BackgroundIntroDialog(onSettings: () -> Unit, onLater: () -> Unit) {
    val pal = LocalPal.current
    AlertDialog(
        onDismissRequest = onLater,
        icon = { Icon(Icons.Filled.BatteryChargingFull, null, tint = pal.gold) },
        title = { Text(t("حتى تصلك التذكيرات في وقتها", "So reminders arrive on time")) },
        text = {
            Text(t("هاتفك قد يوقف التطبيق في الخلفية لتوفير البطارية، فتتأخر تذكيرات الصلاة والأذكار أو لا تصل. اضبط إعدادات البطارية مرة واحدة من «الإعدادات ← عمل التذكيرات في الخلفية».",
                "Your phone may stop the app in the background to save battery, delaying or blocking prayer and adhkar reminders. Adjust the battery settings once under “Settings → Reminders in the background”."),
                lineHeight = 22.sp)
        },
        confirmButton = { Button(onClick = onSettings) { Text(t("اضبطها الآن", "Set it now")) } },
        dismissButton = { TextButton(onClick = onLater) { Text(t("لاحقاً", "Later")) } }
    )
}
