package com.example.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Privacy-minimal AccessibilityService whose only capability is locking the screen
 * on user-initiated Double-Tap gesture. Cannot read screen text or inject gestures.
 */
class QuietLockAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        private var instanceRef: WeakReference<QuietLockAccessibilityService>? = null

        fun isConnected(): Boolean = instanceRef?.get() != null

        fun lockScreenNow(): Boolean {
            val service = instanceRef?.get() ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }
        }

        fun expandNotificationsNow(): Boolean {
            val service = instanceRef?.get() ?: return false
            return try {
                service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            } catch (_: Exception) {
                false
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: zero screen reading for strict privacy.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instanceRef = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instanceRef = null
        super.onDestroy()
    }
}
