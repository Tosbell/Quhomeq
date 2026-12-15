package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import com.example.model.PerformanceMode
import java.util.Locale

enum class HardwareTier(val label: String) {
    LOW_RAM("Compact / Low-RAM"),
    MID_RANGE("Balanced Mid-Range"),
    FLAGSHIP("High-Performance")
}

@Immutable
data class DeviceHardwareSnapshot(
    val totalRamGb: Float,
    val isLowRamDevice: Boolean,
    val sdkInt: Int,
    val cpuCores: Int,
    val tier: HardwareTier
)

@Immutable
data class DevicePerformanceProfile(
    val mode: PerformanceMode,
    val hardwareTier: HardwareTier,
    val totalRamGb: Float,
    val isLowRamDevice: Boolean,
    val sdkInt: Int,
    val isLiteActive: Boolean,
    val allowRealTimeBlur: Boolean,
    val allowWallpaperParallax: Boolean,
    val allowPageTransitions: Boolean,
    val allowTimeOfDayTint: Boolean,
    val allowFrostedGlassEffects: Boolean,
    val useRgb565Wallpapers: Boolean,
    val maxWallpaperEdgePx: Int,
    val recommendedIconCacheBytes: Int,
    val recommendedCuratedCacheBytes: Int
) {
    val summaryBadge: String
        get() {
            val ramStr = String.format(Locale.US, "%.1f GB RAM", totalRamGb)
            val status = when {
                mode == PerformanceMode.ULTRA_LITE -> "Ultra-Fast Lite (Forced)"
                mode == PerformanceMode.BALANCED -> "Full Visuals (Forced)"
                isLiteActive -> "Auto Lite Active"
                else -> "Auto Full Speed"
            }
            return "$status · $ramStr · Android ${sdkToAndroidVersion(sdkInt)}"
        }

    companion object {
        fun defaultBalanced(): DevicePerformanceProfile = DevicePerformanceHelper.resolveProfileForSpecs(
            mode = PerformanceMode.BALANCED,
            totalRamGb = 6.0f,
            isLowRamDevice = false,
            sdkInt = Build.VERSION.SDK_INT
        )

        private fun sdkToAndroidVersion(sdk: Int): String = when (sdk) {
            24 -> "7.0"
            25 -> "7.1"
            26 -> "8.0"
            27 -> "8.1"
            28 -> "9"
            29 -> "10"
            30 -> "11"
            31 -> "12"
            32 -> "12L"
            33 -> "13"
            34 -> "14"
            35 -> "15"
            36 -> "16"
            else -> "API $sdk"
        }
    }
}

/**
 * Hardware-aware performance profiler that keeps QuHome ultra-fast on 2-4 GB RAM
 * budget phones (Tecno, Infinix, itel, Samsung A0x/A1x, Redmi A-series) and older
 * Android 7-11 devices while preserving rich visuals on mid-range & flagship hardware.
 */
object DevicePerformanceHelper {

    @Volatile
    private var cachedSnapshot: DeviceHardwareSnapshot? = null

    fun detectHardwareSnapshot(context: Context): DeviceHardwareSnapshot {
        cachedSnapshot?.let { return it }
        val snap = try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(memInfo)
            val totalBytes = memInfo.totalMem.coerceAtLeast(1024L * 1024L * 1024L)
            val totalRamGb = (totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)).toFloat()
            val lowRam = am?.isLowRamDevice == true
            val sdk = Build.VERSION.SDK_INT
            val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
            val tier = classifyTier(totalRamGb, lowRam, sdk)
            DeviceHardwareSnapshot(
                totalRamGb = totalRamGb,
                isLowRamDevice = lowRam,
                sdkInt = sdk,
                cpuCores = cores,
                tier = tier
            )
        } catch (_: Throwable) {
            DeviceHardwareSnapshot(
                totalRamGb = 4.0f,
                isLowRamDevice = false,
                sdkInt = Build.VERSION.SDK_INT,
                cpuCores = 4,
                tier = HardwareTier.MID_RANGE
            )
        }
        cachedSnapshot = snap
        return snap
    }

    fun classifyTier(totalRamGb: Float, isLowRamDevice: Boolean, sdkInt: Int): HardwareTier = when {
        isLowRamDevice || totalRamGb <= 4.2f || sdkInt < Build.VERSION_CODES.R -> HardwareTier.LOW_RAM
        totalRamGb <= 6.5f || sdkInt < Build.VERSION_CODES.S -> HardwareTier.MID_RANGE
        else -> HardwareTier.FLAGSHIP
    }

    fun resolveProfile(context: Context, mode: PerformanceMode): DevicePerformanceProfile {
        val snap = detectHardwareSnapshot(context)
        return resolveProfileForSpecs(
            mode = mode,
            totalRamGb = snap.totalRamGb,
            isLowRamDevice = snap.isLowRamDevice,
            sdkInt = snap.sdkInt
        )
    }

    fun resolveProfileForSpecs(
        mode: PerformanceMode,
        totalRamGb: Float,
        isLowRamDevice: Boolean,
        sdkInt: Int
    ): DevicePerformanceProfile {
        val tier = classifyTier(totalRamGb, isLowRamDevice, sdkInt)
        val isLite = when (mode) {
            PerformanceMode.ULTRA_LITE -> true
            PerformanceMode.BALANCED -> false
            PerformanceMode.AUTO -> isLowRamDevice || totalRamGb <= 4.2f || sdkInt < Build.VERSION_CODES.S
        }
        val supportsHardwareBlur = sdkInt >= Build.VERSION_CODES.S
        val maxIconBytes = when {
            isLite -> 8 * 1024 * 1024
            tier == HardwareTier.MID_RANGE -> 18 * 1024 * 1024
            else -> 30 * 1024 * 1024
        }
        val maxCuratedBytes = when {
            isLite -> 6 * 1024 * 1024
            tier == HardwareTier.MID_RANGE -> 14 * 1024 * 1024
            else -> 24 * 1024 * 1024
        }
        val maxWallpaperEdge = when {
            isLite -> 1080
            tier == HardwareTier.MID_RANGE -> 1320
            else -> 1600
        }

        return DevicePerformanceProfile(
            mode = mode,
            hardwareTier = tier,
            totalRamGb = totalRamGb,
            isLowRamDevice = isLowRamDevice,
            sdkInt = sdkInt,
            isLiteActive = isLite,
            allowRealTimeBlur = !isLite && supportsHardwareBlur,
            allowWallpaperParallax = !isLite,
            allowPageTransitions = !isLite,
            allowTimeOfDayTint = !isLite,
            allowFrostedGlassEffects = !isLite,
            useRgb565Wallpapers = isLite || tier != HardwareTier.FLAGSHIP,
            maxWallpaperEdgePx = maxWallpaperEdge,
            recommendedIconCacheBytes = maxIconBytes,
            recommendedCuratedCacheBytes = maxCuratedBytes
        )
    }

    fun recommendedIconCacheBytes(context: Context): Int {
        val snap = detectHardwareSnapshot(context)
        val runtimeLimit = (Runtime.getRuntime().maxMemory() / 14L).toInt()
        val tierCap = when (snap.tier) {
            HardwareTier.LOW_RAM -> 8 * 1024 * 1024
            HardwareTier.MID_RANGE -> 18 * 1024 * 1024
            HardwareTier.FLAGSHIP -> 30 * 1024 * 1024
        }
        return runtimeLimit.coerceIn(4 * 1024 * 1024, tierCap)
    }
}
