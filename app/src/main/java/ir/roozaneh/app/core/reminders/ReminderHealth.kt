package ir.roozaneh.app.core.reminders

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import ir.roozaneh.app.ui.components.hasNotificationPermission

/** Everything that can stop an alarm from ringing, checked in one place. */
data class ReminderHealth(
    val notificationsAllowed: Boolean,
    val alarmChannelOn: Boolean,
    val exactAlarms: Boolean,
    val fullScreen: Boolean,
    val batteryUnrestricted: Boolean,
    val alarmVolumeOn: Boolean,
    val manufacturer: String
) {
    val allGood: Boolean
        get() = notificationsAllowed && alarmChannelOn && exactAlarms && fullScreen && batteryUnrestricted && alarmVolumeOn

    companion object {
        fun check(context: Context): ReminderHealth {
            val power = context.getSystemService(PowerManager::class.java)
            return ReminderHealth(
                notificationsAllowed = hasNotificationPermission(context) && Notifier.canPost(context),
                alarmChannelOn = Notifier.channelEnabled(context, Notifier.CHANNEL_ALARM) &&
                    Notifier.channelEnabled(context, Notifier.CHANNEL_REMINDERS),
                exactAlarms = ReminderScheduler(context).canScheduleExact(),
                fullScreen = Notifier.canFullScreen(context),
                batteryUnrestricted = power?.isIgnoringBatteryOptimizations(context.packageName) ?: true,
                alarmVolumeOn = AlarmSound.isAlarmVolumeOn(context),
                manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
            )
        }
    }
}

object ReminderSettingsIntents {

    fun appNotifications(context: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun soundSettings(context: Context): Intent =
        Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun dndAccess(context: Context): Intent =
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun alarmChannel(context: Context): Intent =
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, Notifier.CHANNEL_ALARM)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun fullScreen(context: Context): Intent? =
        if (Build.VERSION.SDK_INT >= 34) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else null

    /** Direct "allow running in background" request; falls back to the full list. */
    @android.annotation.SuppressLint("BatteryLife")
    fun batteryOptimization(context: Context): List<Intent> = listOf(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    fun appDetails(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Known vendor "autostart" / background-run screens. Tried in order; app details as last resort. */
    fun oemAutostart(context: Context): List<Intent> {
        val m = Build.MANUFACTURER.orEmpty().lowercase()
        val components = when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> listOf(
                "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity"
            )
            m.contains("huawei") || m.contains("honor") -> listOf(
                "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
                "com.huawei.systemmanager" to "com.huawei.systemmanager.optimize.process.ProtectActivity"
            )
            m.contains("oppo") || m.contains("realme") -> listOf(
                "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
                "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity"
            )
            m.contains("vivo") -> listOf(
                "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
                "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"
            )
            m.contains("samsung") -> listOf(
                "com.samsung.android.lool" to "com.samsung.android.sm.battery.ui.BatteryActivity"
            )
            m.contains("oneplus") -> listOf(
                "com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"
            )
            else -> emptyList()
        }
        return components.map { (pkg, cls) ->
            Intent().setComponent(ComponentName(pkg, cls)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } + appDetails(context)
    }

    /** Starts the first intent that resolves. */
    fun launchFirst(context: Context, intents: List<Intent>): Boolean {
        for (intent in intents) {
            if (runCatching { context.startActivity(intent) }.isSuccess) return true
        }
        return false
    }

    /** Manufacturer-specific instructions (Persian / English). */
    fun oemGuide(manufacturer: String, persian: Boolean): String {
        val m = manufacturer.lowercase()
        return when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> if (persian)
                "شیائومی/ردمی/پوکو: تنظیمات ← برنامه‌ها ← روزانه ← «شروع خودکار» را روشن کن و در «صرفه‌جویی باتری» گزینه «بدون محدودیت» را انتخاب کن. در فهرست برنامه‌های اخیر، روزانه را قفل کن."
            else "Xiaomi/Redmi/POCO: Settings → Apps → Roozaneh → enable Autostart and set Battery saver to “No restrictions”. Lock the app in Recents."
            m.contains("huawei") || m.contains("honor") -> if (persian)
                "هواوی/آنر: تنظیمات ← باتری ← راه‌اندازی برنامه ← روزانه را «مدیریت دستی» کن و هر سه گزینه را روشن کن."
            else "Huawei/Honor: Settings → Battery → App launch → set Roozaneh to “Manage manually” and enable all three switches."
            m.contains("samsung") -> if (persian)
                "سامسونگ: صدای «هشدار/آلارم» را بالا ببر (نه صدای اعلان — اگر اعلان‌ها بی‌صدا باشند باز هم آلارم باید زنگ بزند). در حالت «مزاحم نشوید»، اجازهٔ «هشدارها و یادآورها» را بده. تنظیمات ← مراقبت از دستگاه ← باتری ← محدودیت‌های پس‌زمینه ← روزانه را از «برنامه‌های در خواب» خارج کن و به «برنامه‌های همیشه بیدار» اضافه کن."
            else "Samsung: Turn up Alarm volume (not Notification volume — alarms still need Alarm volume). In Do Not Disturb, allow “Alarms and reminders”. Settings → Device care → Battery → Background usage limits → remove Roozaneh from Sleeping apps and add it to Never sleeping apps."
            m.contains("oppo") || m.contains("realme") || m.contains("oneplus") -> if (persian)
                "اوپو/ریلمی/وان‌پلاس: تنظیمات ← باتری ← روزانه ← «اجازه فعالیت در پس‌زمینه» و «شروع خودکار» را روشن کن."
            else "OPPO/realme/OnePlus: Settings → Battery → Roozaneh → allow background activity and auto-launch."
            m.contains("vivo") -> if (persian)
                "ویوو: تنظیمات ← باتری ← مصرف زیاد در پس‌زمینه ← روزانه را مجاز کن و «شروع خودکار» را روشن کن."
            else "vivo: Settings → Battery → High background power consumption → allow Roozaneh, and enable Autostart."
            else -> if (persian)
                "در تنظیمات باتری گوشی، روزانه را «بدون محدودیت» کن تا آلارم‌ها به‌موقع زنگ بزنند."
            else "In your phone's battery settings set Roozaneh to “Unrestricted” so alarms ring on time."
        }
    }
}
