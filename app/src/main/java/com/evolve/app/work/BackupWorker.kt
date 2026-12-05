package com.evolve.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.evolve.app.EvolveApplication
import com.evolve.app.data.api.ApiException
import kotlinx.coroutines.CancellationException
import java.io.IOException

/**
 * Respaldo del progreso en segundo plano: descarga del servidor tus planes, la rutina de hoy,
 * el historial y los récords, y los guarda en el teléfono para verlos sin internet.
 *
 * Solo corre cuando hay internet (y, si así se eligió, mientras el teléfono se carga).
 */
class BackupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as EvolveApplication).container
        val repo = container.repository
        return try {
            // Cada llamada guarda su copia en el caché offline del repositorio.
            val plans = repo.plans()
            repo.today()
            repo.progressSummary()
            repo.weeklyVolume()
            repo.records(100)
            val history = repo.workoutHistory(10)
            // Si el servidor no respondió, el repositorio devuelve la copia vieja: reintentar.
            if (repo.offline.value) return Result.retry()
            container.backup.markDone()
            Result.success(workDataOf(KEY_PLANS to plans.size, KEY_WORKOUTS to history.size))
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            Result.retry()
        } catch (e: ApiException) {
            // 401 = sesión cerrada: no tiene caso reintentar.
            if (e.status == 401) Result.failure() else Result.retry()
        } catch (_: Throwable) {
            Result.failure()
        }
    }

    companion object {
        const val KEY_PLANS = "plans"
        const val KEY_WORKOUTS = "workouts"
    }
}
