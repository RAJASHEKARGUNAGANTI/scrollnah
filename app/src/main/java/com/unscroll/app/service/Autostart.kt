package com.unscroll.app.service

import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings

/**
 * Many phone brands stop apps nobody opened for a while, on top of Android's own battery setting:
 * Xiaomi and vivo call the switch "Autostart", OPPO/realme/OnePlus "Auto launch", Samsung puts
 * apps to sleep, Huawei/Honor have "App launch". While it's off, the phone can stop the blocker
 * and nothing starts it again until ScrollNah is opened (users noticed: "it only blocks after
 * I open the app"). This is the setup step for it ([com.unscroll.app.data.SetupStep.AUTOSTART]).
 *
 * Android has no public way to read these switches. Only Xiaomi's can be read (its own permission
 * number 10008); on the other brands the user taps "I've done it".
 */
object Autostart {

    enum class Brand { XIAOMI, VIVO, OPPO, SAMSUNG, HUAWEI, ASUS }

    /** This phone's brand, if it's one with such a switch (null on Pixel, Motorola, Nothing...). */
    val brand: Brand? = when (Build.MANUFACTURER.lowercase()) {
        "xiaomi", "redmi", "poco" -> Brand.XIAOMI // Redmi and POCO phones usually say "Xiaomi"
        "vivo", "iqoo" -> Brand.VIVO // iQOO phones say "vivo"
        "oppo", "realme", "oneplus" -> Brand.OPPO // all three use OPPO's ColorOS settings
        "samsung" -> Brand.SAMSUNG
        "huawei", "honor" -> Brand.HUAWEI
        "asus" -> Brand.ASUS
        else -> null
    }

    private const val XIAOMI_AUTOSTART = 10008

    /** Is Autostart on? Only Xiaomi phones can answer; null = can't tell (then the user confirms). */
    fun allowed(context: Context): Boolean? {
        if (brand != Brand.XIAOMI) return null
        return try {
            val appOps = context.getSystemService(AppOpsManager::class.java)
            val check = AppOpsManager::class.java.getMethod(
                "checkOpNoThrow", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, String::class.java
            )
            check.invoke(appOps, XIAOMI_AUTOSTART, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
        } catch (e: Exception) {
            null
        }
    }

    /** The user has to tell us it's done (every brand except Xiaomi). */
    fun needsConfirming(context: Context) = allowed(context) == null

    /** What to do on the brand's page: the setup step's line and the little hint over Settings. */
    val how: String
        get() = when (brand) {
            Brand.XIAOMI -> "Find ScrollNah and turn on Autostart."
            Brand.VIVO -> "Find ScrollNah and turn on Autostart (on some phones \"Allow background activity\")."
            Brand.OPPO -> "Allow \"Auto launch\" and \"Background activity\" for ScrollNah (in App info: Battery usage)."
            Brand.SAMSUNG -> "Tap Background usage limits, then Never sleeping apps, and add ScrollNah."
            Brand.HUAWEI -> "Find ScrollNah, turn off \"Manage automatically\" and allow all three switches."
            Brand.ASUS, null -> "Find ScrollNah and allow it to start by itself."
        }

    /** Opens the brand's own page; App info if this phone doesn't have it. */
    fun open(context: Context) {
        for (page in pages()) {
            try {
                context.startActivity(Intent().setComponent(page).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                // Not on this phone (or not allowed to be opened): try the next one.
            }
        }
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    // Each brand's page, newest phones first. Names from the brands' own Settings apps; newer
    // OPPO/realme/OnePlus phones moved the switch into App info, which is the fallback.
    private fun pages(): List<ComponentName> = when (brand) {
        Brand.XIAOMI -> listOf(
            ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
        )
        Brand.VIVO -> listOf(
            ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
            ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
            ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")
        )
        Brand.OPPO -> listOf(
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
            ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
            ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")
        )
        Brand.SAMSUNG -> listOf(
            ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
            ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity"),
            ComponentName("com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity")
        )
        Brand.HUAWEI -> listOf(
            ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
            ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")
        )
        Brand.ASUS -> listOf(
            ComponentName("com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity")
        )
        null -> emptyList()
    }
}
