package com.evolve.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.RecordPeriod
import com.evolve.app.data.api.ProgressSummary
import com.evolve.app.data.api.RecordItem
import com.evolve.app.data.api.VolumeDay
import com.evolve.app.data.api.WorkoutHistoryItem
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.components.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProgressData(
    val summary: ProgressSummary,
    val volume: List<VolumeDay>,
    val records: List<RecordItem>,
    val history: List<WorkoutHistoryItem>
)

/**
 * Estado de la pantalla de Progreso. Al vivir en un ViewModel, los datos sobreviven a la
 * rotación de pantalla y al cambio de pestaña sin volver a pedirlos al servidor.
 */
class ProgresoViewModel(private val repo: EvolveRepository) : ViewModel() {

    private val _state = MutableStateFlow<Remote<ProgressData>>(Remote.Loading)
    val state: StateFlow<Remote<ProgressData>> = _state.asStateFlow()

    private val _period = MutableStateFlow<RecordPeriod>(RecordPeriod.All)
    val period: StateFlow<RecordPeriod> = _period.asStateFlow()

    private var job: Job? = null
    private var loadedVersion: Int? = null

    /** Carga si es la primera vez o si cambiaron los datos (se terminó un entrenamiento). */
    fun ensureLoaded(version: Int) {
        if (loadedVersion == version && _state.value !is Remote.Error) return
        loadedVersion = version
        reload()
    }

    fun reload() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.value = Remote.Loading
            _state.value = try {
                coroutineScope {
                    val summary = async { repo.progressSummary() }
                    val volume = async { repo.weeklyVolume() }
                    val records = async { repo.records(RECORDS_LIMIT) }
                    val history = async { repo.workoutHistory(HISTORY_LIMIT) }
                    Remote.Ready(ProgressData(summary.await(), volume.await(), records.await(), history.await()))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Remote.Error(userMessage(e))
            }
        }
    }

    fun selectPeriod(period: RecordPeriod) {
        _period.value = period
    }

    companion object {
        /** El máximo que acepta la API; el filtro por fechas se hace en el teléfono. */
        const val RECORDS_LIMIT = 100
        const val HISTORY_LIMIT = 10

        fun factory(repo: EvolveRepository) = viewModelFactory {
            initializer { ProgresoViewModel(repo) }
        }
    }
}
