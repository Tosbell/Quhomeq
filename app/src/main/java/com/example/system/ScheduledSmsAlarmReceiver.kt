package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.CommunicationRepository
import com.example.model.ScheduledSmsMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Play-Policy-compliant AlarmManager scheduler and BroadcastReceiver for Scheduled SMS.
 * Uses standard inexact `setAndAllowWhileIdle` (zero SCHEDULE_EXACT_ALARM permission required)
 * so scheduled SMS messages still deliver reliably even when aggressive OEMs (Xiaomi, Tecno,
 * Infinix, Huawei, OPPO, Vivo) terminate QuHome in the background.
 */
object ScheduledSmsAlarmScheduler {

    private const val ACTION_DISPATCH_SCHEDULED_SMS = "com.example.action.DISPATCH_SCHEDULED_SMS"
    private const val REQUEST_CODE = 44091

    fun syncNextAlarm(context: Context, scheduledMessages: List<ScheduledSmsMessage>) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, ScheduledSmsAlarmReceiver::class.java).apply {
                action = ACTION_DISPATCH_SCHEDULED_SMS
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pi = PendingIntent.getBroadcast(context, REQUEST_CODE, intent, flags)

            val earliest = scheduledMessages.minByOrNull { it.scheduledAtMillis }
            if (earliest == null) {
                am.cancel(pi)
                return
            }

            val triggerAt = earliest.scheduledAtMillis.coerceAtLeast(System.currentTimeMillis() + 5_000L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: Throwable) {
        }
    }
}

class ScheduledSmsAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = CommunicationRepository(appContext)
                val suite = repo.loadSuiteState()
                if (suite.scheduledMessages.isEmpty()) return@launch

                val now = System.currentTimeMillis() + 5_000L
                val due = suite.scheduledMessages.filter { it.scheduledAtMillis <= now }
                val remaining = suite.scheduledMessages.filter { it.scheduledAtMillis > now }

                if (due.isNotEmpty()) {
                    due.forEach { msg ->
                        try {
                            repo.sendSmsAndStore(address = msg.address, body = msg.body)
                        } catch (_: Throwable) {
                        }
                    }
                    repo.saveSuiteState(suite.copy(scheduledMessages = remaining))
                }
                ScheduledSmsAlarmScheduler.syncNextAlarm(appContext, remaining)
            } catch (_: Throwable) {
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Throwable) {
                }
            }
        }
    }
}
