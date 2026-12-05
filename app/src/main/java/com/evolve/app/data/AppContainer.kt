package com.evolve.app.data

import android.content.Context
import com.evolve.app.data.api.ApiClient
import com.evolve.app.notifications.AndroidWorkoutNotifier
import com.evolve.app.reminders.ReminderScheduler
import com.evolve.app.work.BackupScheduler

/** Inyección manual: una sola instancia por proceso. */
class AppContainer(context: Context) {
    private val client = ApiClient(context)
    val settings = SettingsStore(context)
    val workoutExtras = WorkoutExtrasStore(context)
    val reminders = ReminderScheduler(context.applicationContext)
    val backup = BackupScheduler(context)
    val notifier = AndroidWorkoutNotifier(context)
    val repository = EvolveRepository(client.api, client.tokenStore, FileOfflineCache(context))
    val session = SessionManager(client.tokenStore, repository, ConsentStore(context)) {
        // Al salir de la cuenta no quedan notas, RPE, recordatorios ni respaldos de esa persona.
        workoutExtras.clear()
        repository.clearOfflineData()
        settings.setReminder(settings.reminder.value.copy(enabled = false))
        reminders.cancel()
        backup.cancel()
    }
}
