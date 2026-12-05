package com.evolve.app.reminders

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.evolve.app.work.DailyReminderWorker
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Programa el recordatorio diario "¿Ya entrenaste hoy?" con WorkManager.
 *
 * WorkManager guarda la tarea en su propia base de datos: sigue funcionando aunque se cierre
 * la app o se reinicie el teléfono, sin receptores de alarma propios. Android puede moverla
 * unos minutos para ahorrar batería.
 */
class ReminderScheduler(private val context: Context) {

    fun schedule(hour: Int, minute: Int) {
        val now = LocalDateTime.now()
        val delay = Duration.between(now, nextTrigger(now, hour, minute)).toMillis()
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(DailyReminderWorker.WORK_NAME)
            .build()
        // Reemplaza la programación anterior (por ejemplo, si cambió la hora).
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DailyReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            request
        )
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(DailyReminderWorker.WORK_NAME)
    }

    /**
     * Versiones anteriores usaban AlarmManager. Una sola vez: se borra esa alarma vieja y,
     * si el recordatorio estaba activo, se vuelve a programar con WorkManager.
     */
    fun migrateFromAlarms(enabled: Boolean, hour: Int, minute: Int) {
        val prefs = context.getSharedPreferences("evolve_settings", Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_MIGRATED, false)) return
        val oldIntent = android.content.Intent().setComponent(
            android.content.ComponentName(context.packageName, "com.evolve.app.reminders.ReminderReceiver")
        )
        val old = android.app.PendingIntent.getBroadcast(
            context,
            OLD_REQUEST_CODE,
            oldIntent,
            android.app.PendingIntent.FLAG_NO_CREATE or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        if (old != null) {
            context.getSystemService(android.app.AlarmManager::class.java).cancel(old)
            old.cancel()
        }
        if (enabled) schedule(hour, minute)
        prefs.edit().putBoolean(KEY_MIGRATED, true).apply()
    }

    companion object {
        private const val KEY_MIGRATED = "reminder_workmanager_v2"
        private const val OLD_REQUEST_CODE = 4100

        /** Próxima vez que toca el aviso: hoy a esa hora si aún no pasa, si no mañana. */
        fun nextTrigger(now: LocalDateTime, hour: Int, minute: Int): LocalDateTime {
            val today = now.toLocalDate().atTime(LocalTime.of(hour, minute))
            return if (today.isAfter(now)) today else today.plusDays(1)
        }
    }
}
