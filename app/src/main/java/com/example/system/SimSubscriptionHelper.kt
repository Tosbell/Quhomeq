package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat

@Immutable
data class SimSlotInfo(
    val slotIndex: Int,
    val subscriptionId: Int,
    val displayName: String,
    val carrierName: String,
    val badgeColorHex: Long
)

/**
 * Reads active Dual-SIM subscriptions safely using SubscriptionManager with graceful fallback
 * when READ_PHONE_STATE is not yet granted or on single-SIM / Wi-Fi devices.
 */
object SimSubscriptionHelper {
    private val defaultColors = listOf(0xFF0EA5E9L, 0xFF10B981L, 0xFFF59E0BL)

    @SuppressLint("MissingPermission")
    fun getActiveSims(context: Context): List<SimSlotInfo> {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return emptyList()

        return try {
            val manager = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                ?: return emptyList()
            val list = manager.activeSubscriptionInfoList.orEmpty()
            list.sortedBy { it.simSlotIndex }.mapIndexed { idx, info ->
                val slot = (info.simSlotIndex.takeIf { it >= 0 } ?: idx)
                val color = if (info.iconTint != 0) {
                    (info.iconTint.toLong() and 0xFFFFFFFFL) or 0xFF000000L
                } else {
                    defaultColors[slot % defaultColors.size]
                }
                SimSlotInfo(
                    slotIndex = slot,
                    subscriptionId = info.subscriptionId,
                    displayName = info.displayName?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${slot + 1}",
                    carrierName = info.carrierName?.toString()?.takeIf { it.isNotBlank() } ?: "Mobile ${slot + 1}",
                    badgeColorHex = color
                )
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun formatSlotLabel(slotIndex: Int?, sims: List<SimSlotInfo> = emptyList()): String? {
        if (slotIndex == null) return null
        val matched = sims.firstOrNull { it.slotIndex == slotIndex }
        return matched?.let { "SIM ${it.slotIndex + 1} · ${it.displayName}" } ?: "SIM ${slotIndex + 1}"
    }

    fun badgeColorForSlot(slotIndex: Int?, sims: List<SimSlotInfo> = emptyList()): Long {
        if (slotIndex == null) return defaultColors[0]
        return sims.firstOrNull { it.slotIndex == slotIndex }?.badgeColorHex
            ?: defaultColors[slotIndex.coerceAtLeast(0) % defaultColors.size]
    }

    fun extraSlotKey(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) "com.android.phone.extra.slot" else "simSlot"
}
