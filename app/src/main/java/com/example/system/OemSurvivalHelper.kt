package com.example.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import java.util.Locale

enum class OemBrand(
    val shortName: String,
    val romName: String,
    val riskBadge: String,
    val isHighRestriction: Boolean
) {
    INFINIX("Infinix", "XOS", "High background restriction", true),
    TECNO("Tecno", "HiOS", "High background restriction", true),
    ITEL("itel", "itelOS", "High background restriction", true),
    XIAOMI("Xiaomi / Redmi / POCO", "HyperOS & MIUI", "High background restriction", true),
    OPPO_REALME("OPPO / Realme / OnePlus", "ColorOS / Realme UI", "High background restriction", true),
    VIVO("Vivo / iQOO", "FuntouchOS / OriginOS", "High background restriction", true),
    HUAWEI_HONOR("Huawei / Honor", "EMUI / MagicOS", "High background restriction", true),
    SAMSUNG("Samsung", "One UI", "Moderate restriction", false),
    GENERIC("Android", "Stock / Standard Android", "Standard protection", false)
}

enum class OemActionType {
    AUTOSTART,
    BATTERY_SETTINGS,
    APP_INFO,
    DEFAULT_HOME,
    DEFAULT_DIALER
}

data class OemSurvivalStep(
    val id: String,
    val title: String,
    val pathHint: String,
    val description: String,
    val actionLabel: String,
    val actionType: OemActionType
)

data class OemSurvivalProfile(
    val brand: OemBrand,
    val whyItMatters: String,
    val steps: List<OemSurvivalStep>
)

/**
 * Play-Policy-compliant OEM survival helper tailored for Infinix (XOS), Tecno (HiOS),
 * itel (itelOS), Xiaomi/Redmi/POCO (MIUI/HyperOS), and other Android ROMs.
 *
 * Uses zero restricted permissions: battery status is read via PowerManager and users
 * are guided to standard Android Settings or verified OEM settings activities.
 */
object OemSurvivalHelper {

    fun detectBrand(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty()
    ): OemBrand {
        val combined = "$manufacturer $brand".lowercase(Locale.US)
        return when {
            combined.contains("infinix") -> OemBrand.INFINIX
            combined.contains("tecno") -> OemBrand.TECNO
            combined.contains("itel") -> OemBrand.ITEL
            combined.contains("transsion") -> OemBrand.TECNO
            combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") -> OemBrand.XIAOMI
            combined.contains("oppo") || combined.contains("realme") || combined.contains("oneplus") -> OemBrand.OPPO_REALME
            combined.contains("vivo") || combined.contains("iqoo") -> OemBrand.VIVO
            combined.contains("huawei") || combined.contains("honor") -> OemBrand.HUAWEI_HONOR
            combined.contains("samsung") -> OemBrand.SAMSUNG
            else -> OemBrand.GENERIC
        }
    }

    fun deviceDisplayLabel(): String {
        val mfr = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            mfr.isBlank() && model.isBlank() -> "Android Device"
            model.startsWith(mfr, ignoreCase = true) -> model
            else -> "$mfr $model".trim()
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } catch (_: Throwable) {
            false
        }
    }

    fun profileFor(brand: OemBrand): OemSurvivalProfile {
        return when (brand) {
            OemBrand.INFINIX -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "Infinix XOS Phone Master & Power Marathon aggressively close custom launchers and incoming call screens when the phone sleeps.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "infinix_autostart",
                        title = "Enable Auto-Start in Phone Master",
                        pathHint = "Phone Master → Toolbox → Auto-start Management → QuHome",
                        description = "Allows QuHome to stay ready for incoming calls and instant Home button launches after reboot.",
                        actionLabel = "Open Auto-Start",
                        actionType = OemActionType.AUTOSTART
                    ),
                    OemSurvivalStep(
                        id = "infinix_battery",
                        title = "Set Battery to Unrestricted",
                        pathHint = "Settings → Battery Lab → App Power Consumption → QuHome → Unrestricted",
                        description = "Prevents Power Marathon from killing your custom incoming call screen in the background.",
                        actionLabel = "Battery Settings",
                        actionType = OemActionType.BATTERY_SETTINGS
                    ),
                    OemSurvivalStep(
                        id = "infinix_lock_recents",
                        title = "Lock QuHome in Recent Apps",
                        pathHint = "Open Recents → Tap the lock icon on QuHome",
                        description = "Keeps QuHome resident in RAM even when you tap 'Clear All' in Recents.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "infinix_defaults",
                        title = "Confirm Default Home & Phone App",
                        pathHint = "Settings → App Management → Default Apps",
                        description = "Prevents XOS Launcher from snapping back after system updates.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )

            OemBrand.TECNO -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "Tecno HiOS Phone Master & Battery Lab pause background apps aggressively, which can delay custom caller screens or reset your home screen.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "tecno_autostart",
                        title = "Allow Auto-Start in Phone Master",
                        pathHint = "Phone Master → Toolbox → Auto-start Management → QuHome",
                        description = "Lets QuHome stay alive cleanly without HiOS forcing the stock dialer back.",
                        actionLabel = "Open Auto-Start",
                        actionType = OemActionType.AUTOSTART
                    ),
                    OemSurvivalStep(
                        id = "tecno_battery",
                        title = "Disable Battery Optimization",
                        pathHint = "Settings → Battery Lab → Battery Optimization → QuHome → Don't optimize",
                        description = "Stops HiOS from freezing QuHome's incoming call screen while the phone is locked.",
                        actionLabel = "Battery Settings",
                        actionType = OemActionType.BATTERY_SETTINGS
                    ),
                    OemSurvivalStep(
                        id = "tecno_app_perms",
                        title = "Allow Background Pop-ups & Lock Screen",
                        pathHint = "App Info → Battery & Permissions → Allow background activity",
                        description = "Ensures your custom call themes appear instantaneously when calls arrive.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "tecno_lock_recents",
                        title = "Lock QuHome in Recents & Disable Auto-Clean",
                        pathHint = "Open Recents → Tap the lock icon on QuHome (and exclude from Phone Master Clean)",
                        description = "Prevents HiOS from evicting QuHome from RAM after heavy apps like Chrome or games.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "tecno_defaults",
                        title = "Confirm Default Launcher & Dialer",
                        pathHint = "Settings → App Management → Default Apps",
                        description = "Locks in QuHome as both your Home screen and Phone interface.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )

            OemBrand.ITEL -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "itelOS Phone Master restricts background apps to save RAM on compact devices. Allowing QuHome ensures smooth home swipes and instant call UI.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "itel_autostart",
                        title = "Enable Auto-Start for QuHome",
                        pathHint = "Phone Master → Auto-start Management → QuHome",
                        description = "Keeps QuHome ready without cold-restarting every time you tap Home.",
                        actionLabel = "Open Auto-Start",
                        actionType = OemActionType.AUTOSTART
                    ),
                    OemSurvivalStep(
                        id = "itel_battery",
                        title = "Set Battery Usage to Unrestricted",
                        pathHint = "Settings → Battery → Battery Optimization → QuHome",
                        description = "Prevents background killing during incoming calls.",
                        actionLabel = "Battery Settings",
                        actionType = OemActionType.BATTERY_SETTINGS
                    ),
                    OemSurvivalStep(
                        id = "itel_defaults",
                        title = "Set as Default Home & Phone",
                        pathHint = "Settings → Apps → Default Apps",
                        description = "Replaces stock launcher and dialer cleanly.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )

            OemBrand.XIAOMI -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "Xiaomi HyperOS & MIUI block background pop-ups and kill non-system launchers unless Autostart, No Restrictions, and Lock-Screen display are enabled.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "xiaomi_autostart",
                        title = "Turn On Background Autostart",
                        pathHint = "Security → Permissions → Background autostart → QuHome",
                        description = "Required on MIUI/HyperOS so QuHome stays responsive and survives reboots.",
                        actionLabel = "Open Autostart",
                        actionType = OemActionType.AUTOSTART
                    ),
                    OemSurvivalStep(
                        id = "xiaomi_battery",
                        title = "Set Battery Saver to 'No restrictions'",
                        pathHint = "App Info → Battery saver → No restrictions",
                        description = "Prevents MIUI Battery Saver from terminating custom incoming call screens.",
                        actionLabel = "Battery Settings",
                        actionType = OemActionType.BATTERY_SETTINGS
                    ),
                    OemSurvivalStep(
                        id = "xiaomi_other_perms",
                        title = "Enable 'Show on Lock screen' & Background Pop-ups",
                        pathHint = "App Info → Other permissions → Show on Lock screen + Display pop-up windows",
                        description = "Essential on Xiaomi phones so custom incoming call themes display over the lock screen.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "xiaomi_lock_recents",
                        title = "Lock QuHome in Recents (Zero Reloads)",
                        pathHint = "Open Recents → Long-press QuHome → Tap the padlock icon",
                        description = "Keeps QuHome pinned in RAM on 3–4 GB Redmi/POCO devices when you clear Recents.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "xiaomi_defaults",
                        title = "Set QuHome as Default Launcher",
                        pathHint = "Settings → Home screen → Default launcher → QuHome",
                        description = "Keeps gesture/button Home taps returning smoothly to QuHome.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )

            OemBrand.OPPO_REALME -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "ColorOS / Realme UI auto-freeze background apps after inactivity, which can hide incoming call themes unless background activity is allowed.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "oppo_autostart",
                        title = "Allow Auto-Launch",
                        pathHint = "App Info → Battery usage → Allow auto-launch & foreground activity",
                        description = "Keeps QuHome fast and ensures call screens appear without delay.",
                        actionLabel = "Open Auto-Launch",
                        actionType = OemActionType.AUTOSTART
                    ),
                    OemSurvivalStep(
                        id = "oppo_battery",
                        title = "Disable Battery Optimization",
                        pathHint = "Settings → Battery → More settings → Optimize battery use → QuHome → Don't optimize",
                        description = "Prevents ColorOS from putting QuHome into deep sleep.",
                        actionLabel = "Battery Settings",
                        actionType = OemActionType.BATTERY_SETTINGS
                    ),
                    OemSurvivalStep(
                        id = "oppo_lock_recents",
                        title = "Lock QuHome in Recent Tasks",
                        pathHint = "Open Recents → Tap the three dots on QuHome → Lock",
                        description = "Keeps QuHome pinned in RAM on ColorOS / Realme UI when clearing recent apps.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "oppo_defaults",
                        title = "Set Default Home & Phone App",
                        pathHint = "Settings → Apps → Default apps",
                        description = "Activates QuHome across Home and Phone.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )

            OemBrand.VIVO -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "Vivo FuntouchOS & OriginOS restrict high background power consumption by default.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "vivo_autostart",
                        title = "Enable Autostart & Background Power",
                        pathHint = "iManager → App Manager → Autostart manager → QuHome",
                        description = "Allows QuHome to render custom incoming call screens immediately.",
                        actionLabel = "Open Autostart",
                        actionType = OemActionType.AUTOSTART
                    ),
                    OemSurvivalStep(
                        id = "vivo_battery",
                        title = "Allow High Background Power Usage",
                        pathHint = "Settings → Battery → Background power consumption management → QuHome",
                        description = "Prevents FuntouchOS from killing QuHome in standby.",
                        actionLabel = "Battery Settings",
                        actionType = OemActionType.BATTERY_SETTINGS
                    ),
                    OemSurvivalStep(
                        id = "vivo_lock_recents",
                        title = "Lock QuHome in Recent Apps",
                        pathHint = "Open Recents → Tap the menu / lock icon on QuHome",
                        description = "Prevents FuntouchOS RAM Cleaner from reloading your Home screen.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "vivo_defaults",
                        title = "Confirm Default Home & Phone",
                        pathHint = "Settings → Apps → Default apps",
                        description = "Keeps QuHome set as your primary launcher and dialer.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )

            OemBrand.HUAWEI_HONOR -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "Huawei EMUI & Honor MagicOS PowerGenie aggressively stops third-party launchers and call screens unless App Launch is switched to Manage Manually.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "huawei_app_launch",
                        title = "Switch App Launch to 'Manage Manually'",
                        pathHint = "Settings → Battery → App launch → QuHome → Turn off Automatic & enable all 3 toggles",
                        description = "Allows Auto-launch, Secondary launch, and Run in background so QuHome stays instant.",
                        actionLabel = "Open App Launch",
                        actionType = OemActionType.AUTOSTART
                    ),
                    OemSurvivalStep(
                        id = "huawei_battery",
                        title = "Ignore Battery Optimization",
                        pathHint = "Settings → Apps → Special access → Battery optimization → QuHome → Don't allow",
                        description = "Stops PowerGenie from closing QuHome or delaying incoming call themes.",
                        actionLabel = "Battery Settings",
                        actionType = OemActionType.BATTERY_SETTINGS
                    ),
                    OemSurvivalStep(
                        id = "huawei_lock_recents",
                        title = "Lock QuHome in Recent Tasks",
                        pathHint = "Open Recents → Swipe down on QuHome card until the padlock appears",
                        description = "Prevents EMUI/MagicOS from clearing QuHome out of memory.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "huawei_defaults",
                        title = "Set Default Home & Phone App",
                        pathHint = "Settings → Apps → Default apps → Home app & Phone app → QuHome",
                        description = "Locks in QuHome across Home and Phone.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )

            OemBrand.SAMSUNG -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "Samsung One UI Device Care can place apps into 'Sleeping apps', delaying custom call UI or icon badges.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "samsung_battery",
                        title = "Set Battery to 'Unrestricted'",
                        pathHint = "App Info → Battery → Unrestricted",
                        description = "Prevents One UI from putting QuHome into Sleeping or Deep Sleeping apps.",
                        actionLabel = "App Info",
                        actionType = OemActionType.APP_INFO
                    ),
                    OemSurvivalStep(
                        id = "samsung_defaults",
                        title = "Set Default Home & Phone App",
                        pathHint = "Settings → Apps → Choose default apps",
                        description = "Ensures Home button and calls always route through QuHome.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )

            OemBrand.GENERIC -> OemSurvivalProfile(
                brand = brand,
                whyItMatters = "Keeping battery usage unrestricted ensures smooth home transitions and instant incoming call themes on every Android device.",
                steps = listOf(
                    OemSurvivalStep(
                        id = "generic_battery",
                        title = "Allow Unrestricted Battery Usage",
                        pathHint = "App Info → App battery usage → Unrestricted",
                        description = "Ensures Android never delays your incoming call UI or notification badges.",
                        actionLabel = "Battery Settings",
                        actionType = OemActionType.BATTERY_SETTINGS
                    ),
                    OemSurvivalStep(
                        id = "generic_defaults",
                        title = "Set Default Home & Phone App",
                        pathHint = "Settings → Apps → Default apps",
                        description = "Makes QuHome your default launcher and custom call screen.",
                        actionLabel = "Default Home",
                        actionType = OemActionType.DEFAULT_HOME
                    )
                )
            )
        }
    }

    fun openOemAutostartSettings(context: Context, brand: OemBrand): Boolean {
        val candidates = when (brand) {
            OemBrand.INFINIX, OemBrand.TECNO, OemBrand.ITEL -> listOf(
                ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
                ComponentName("com.transsion.phonemaster", "com.transsion.phonemaster.autostart.AutoStartActivity"),
                ComponentName("com.transsion.phonemanager", "com.cyin.himgr.autostart.AutoStartActivity")
            )
            OemBrand.XIAOMI -> listOf(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                ComponentName("com.miui.securitycenter", "com.miui.powercenter.PowerSettings")
            )
            OemBrand.OPPO_REALME -> listOf(
                ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
                ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")
            )
            OemBrand.VIVO -> listOf(
                ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
                ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
            )
            OemBrand.HUAWEI_HONOR -> listOf(
                ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
                ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity")
            )
            OemBrand.SAMSUNG, OemBrand.GENERIC -> emptyList()
        }

        for (comp in candidates) {
            val intent = Intent().apply {
                component = comp
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (canResolve(context, intent)) {
                return tryStart(context, intent)
            }
        }
        return openAppInfoSettings(context)
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean {
        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (canResolve(context, batteryIntent) && tryStart(context, batteryIntent)) {
            return true
        }
        return openAppInfoSettings(context)
    }

    fun openAppInfoSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStart(context, intent)
    }

    private fun canResolve(context: Context, intent: Intent): Boolean {
        return try {
            val pm = context.packageManager
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved != null
        } catch (_: Throwable) {
            false
        }
    }

    private fun tryStart(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
