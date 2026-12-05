package com.evolve.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.api.TodayWorkout
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.components.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EntrenamientoUiState(
    val today: Remote<TodayWorkout?> = Remote.Loading,
    val starting: Boolean = false,
    val actionError: String? = null
)

/** MVVM de la pestaña Entrenamiento: rutina de hoy y botón para iniciar/reanudar. */
class EntrenamientoViewModel(private val repo: EvolveRepository) : ViewModel() {

    private val _state = MutableStateFlow(EntrenamientoUiState())
    val state: StateFlow<EntrenamientoUiState> = _state.asStateFlow()

    /** Evento de una sola vez: abrir el entrenamiento con este id. */
    private val _openWorkout = Channel<String>(Channel.BUFFERED)
    val openWorkout: Flow<String> = _openWorkout.receiveAsFlow()

    private var loadedVersion: Int? = null
    private var job: Job? = null

    fun ensureLoaded(version: Int) {
        if (loadedVersion == version && _state.value.today !is Remote.Error) return
        loadedVersion = version
        reload()
    }

    fun reload() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(today = Remote.Loading, actionError = null) }
            val result = try {
                Remote.Ready(repo.today())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Remote.Error(userMessage(e))
            }
            _state.update { it.copy(today = result) }
        }
    }

    fun start(planDayId: String?) {
        if (_state.value.starting) return
        viewModelScope.launch {
            _state.update { it.copy(starting = true, actionError = null) }
            try {
                val id = repo.startOrResumeWorkout(planDayId)
                _state.update { it.copy(starting = false) }
                _openWorkout.send(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(starting = false, actionError = userMessage(e)) }
            }
        }
    }

    companion object {
        fun factory(repo: EvolveRepository) = viewModelFactory {
            initializer { EntrenamientoViewModel(repo) }
        }
    }
}
