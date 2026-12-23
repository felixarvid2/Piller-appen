package se.pillerappen

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.toArgb

/** Schemalägger larm och visar notiser när en medicin får tas igen. */
object Reminders {
    private const val CHANNEL_ID = "medicine_ready"
    private const val ACTION_REMIND = "se.pillerappen.REMIND"
    private const val EXTRA_MED = "medicineId"

    /** Hur gammal en missad notis får vara för att visas i efterhand (t.ex. efter omstart). */
    private const val CATCH_UP_MS = 12 * 60 * DoseLogic.MINUTE_MS

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Medicin kan tas igen", NotificationManager.IMPORTANCE_HIGH,
            ).apply { description = "Säger till när väntetiden för en medicin är slut" }
            nm.createNotificationChannel(channel)
        }
    }

    private fun alarmIntent(ctx: Context, medId: String): PendingIntent {
        val intent = Intent(ctx, ReminderReceiver::class.java)
            .setAction(ACTION_REMIND)
            .setData(Uri.parse("piller://medicine/" + Uri.encode(medId)))
            .putExtra(EXTRA_MED, medId)
        return PendingIntent.getBroadcast(
            ctx, medId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun cancel(ctx: Context, medId: String) {
        ctx.getSystemService(AlarmManager::class.java).cancel(alarmIntent(ctx, medId))
        clearNotification(ctx, medId)
    }

    fun clearNotification(ctx: Context, medId: String) {
        ctx.getSystemService(NotificationManager::class.java).cancel(medId.hashCode())
    }

    /**
     * Lägger om alla larm utifrån sparade doser. Anropas efter varje ändring och vid omstart.
     * Med [catchUp] visas notiser som missats medan telefonen var avstängd.
     */
    fun scheduleAll(ctx: Context, catchUp: Boolean = false) {
        val store = Store(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val doses = store.doses()
        val now = System.currentTimeMillis()
        for (med in store.medicines()) {
            val pi = alarmIntent(ctx, med.id)
            am.cancel(pi)
            val next = DoseLogic.nextAllowed(med, doses) ?: continue
            if (next > now) {
                setAlarm(am, next, pi)
            } else if (catchUp && now - next < CATCH_UP_MS && store.notifiedAt(med.id) != next) {
                notifyReady(ctx, store, med, doses, next)
            }
        }
    }

    private fun setAlarm(am: AlarmManager, time: Long, pi: PendingIntent) {
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exactAllowed) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
        }
    }

    internal fun onAlarm(ctx: Context, medId: String) {
        val store = Store(ctx)
        val med = store.medicines().firstOrNull { it.id == medId } ?: return
        val doses = store.doses()
        val next = DoseLogic.nextAllowed(med, doses)
        val now = System.currentTimeMillis()
        // Larmet kan vara gammalt om en ny dos registrerats; visa bara notis om väntan verkligen är slut.
        if (next != null && next <= now + DoseLogic.MINUTE_MS && store.notifiedAt(med.id) != next) {
            notifyReady(ctx, store, med, doses, next)
        }
        scheduleAll(ctx)
    }

    private fun notifyReady(ctx: Context, store: Store, med: Medicine, doses: List<Dose>, next: Long) {
        ensureChannel(ctx)
        val now = System.currentTimeMillis()
        val last = DoseLogic.lastDose(med, doses)
        val text = if (last != null) {
            "Senaste dosen togs ${Format.clock(last, now)}, för ${Format.duration(now - last)} sedan."
        } else {
            "Väntetiden är slut."
        }
        val open = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pill)
            .setColor(Hues.of(med).solid.toArgb())
            .setContentTitle("Nu kan du ta ${med.name} igen")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            ctx.getSystemService(NotificationManager::class.java).notify(med.id.hashCode(), notification)
            store.setNotifiedAt(med.id, next)
        } catch (e: SecurityException) {
            // Notiser är avstängda för appen; inget mer att göra.
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val medId = intent.getStringExtra("medicineId") ?: return
        Reminders.onAlarm(context, medId)
    }
}

/** Larm försvinner vid omstart, uppdatering eller ändrad tid; lägg tillbaka dem. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminders.scheduleAll(context, catchUp = true)
    }
}
