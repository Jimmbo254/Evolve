package com.evolve.app.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

/** Estado del último respaldo pedido, tal como lo reporta WorkManager. */
enum class BackupStatus { NONE, QUEUED, RUNNING, DONE, FAILED }

/**
 * Programa el respaldo del progreso con WorkManager:
 * - uno automático cada día, y
 * - uno manual con el botón "Respaldar ahora".
 *
 * Restricciones (Constraints): siempre requiere internet; opcionalmente, que el teléfono
 * esté cargando. Si no se cumplen, la tarea queda EN COLA y arranca sola cuando se cumplan.
 */
class BackupScheduler(context: Context) {

    private val appContext = context.applicationContext
    private val work get() = WorkManager.getInstance(appContext)
    private val prefs = appContext.getSharedPreferences("evolve_backup", Context.MODE_PRIVATE)

    private val _requiresCharging = MutableStateFlow(prefs.getBoolean(KEY_CHARGING, false))
    val requiresCharging: StateFlow<Boolean> = _requiresCharging.asStateFlow()

    private val _lastBackupAt = MutableStateFlow(prefs.getLong(KEY_LAST, 0L).takeIf { it > 0 })

    /** Hora (epoch ms) del último respaldo correcto; null si nunca se ha hecho. */
    val lastBackupAt: StateFlow<Long?> = _lastBackupAt.asStateFlow()

    /** Estado del respaldo manual, en vivo. */
    val status: Flow<BackupStatus> =
        work.getWorkInfosForUniqueWorkFlow(MANUAL_WORK).map { infos -> infos.lastOrNull().toStatus() }

    fun setRequiresCharging(value: Boolean) {
        prefs.edit().putBoolean(KEY_CHARGING, value).apply()
        _requiresCharging.value = value
        schedulePeriodic()
    }

    private fun constraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresCharging(_requiresCharging.value)
        .build()

    /** Respaldo inmediato (si se cumplen las restricciones; si no, queda en cola). */
    fun runNow() {
        val request = OneTimeWorkRequestBuilder<BackupWorker>()
            .setConstraints(constraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        work.enqueueUniqueWork(MANUAL_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    /** Respaldo automático una vez al día. Se llama al iniciar sesión y al cambiar opciones. */
    fun schedulePeriodic() {
        val request = PeriodicWorkRequestBuilder<BackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(constraints())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        work.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    /** Al cerrar sesión no se respaldan datos de nadie. */
    fun cancel() {
        work.cancelUniqueWork(MANUAL_WORK)
        work.cancelUniqueWork(PERIODIC_WORK)
        prefs.edit().remove(KEY_LAST).apply()
        _lastBackupAt.value = null
    }

    internal fun markDone() {
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST, now).apply()
        _lastBackupAt.value = now
    }

    private fun WorkInfo?.toStatus(): BackupStatus = when (this?.state) {
        null -> BackupStatus.NONE
        WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> BackupStatus.QUEUED
        WorkInfo.State.RUNNING -> BackupStatus.RUNNING
        WorkInfo.State.SUCCEEDED -> BackupStatus.DONE
        WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> BackupStatus.FAILED
    }

    companion object {
        const val MANUAL_WORK = "evolve_backup_now"
        const val PERIODIC_WORK = "evolve_backup_daily"
        private const val KEY_CHARGING = "requires_charging"
        private const val KEY_LAST = "last_backup_at"
    }
}
