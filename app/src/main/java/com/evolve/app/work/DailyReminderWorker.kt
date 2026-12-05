package com.evolve.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.evolve.app.EvolveApplication
import com.evolve.app.data.SettingsStore
import com.evolve.app.notifications.EvolveNotifications
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * Tarea diaria en segundo plano: si hoy todavía no hay entrenamiento registrado, avisa
 * "¿Ya entrenaste hoy?". Corre aunque la app esté cerrada.
 */
class DailyReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!SettingsStore(applicationContext).reminder.value.enabled) return Result.success()
        if (!trainedToday()) EvolveNotifications.dailyReminder(applicationContext)
        return Result.success()
    }

    /** Si no se puede consultar (sin red o sin sesión) se avisa de todos modos. */
    private suspend fun trainedToday(): Boolean = try {
        val repo = (applicationContext as EvolveApplication).container.repository
        val last = repo.workoutHistory(1).firstOrNull()
        last != null && startedOn(last.startedAt) == LocalDate.now()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        false
    }

    private fun startedOn(iso: String): LocalDate? = try {
        OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate()
    } catch (_: Exception) {
        null
    }

    companion object {
        const val WORK_NAME = "evolve_daily_reminder"
    }
}
