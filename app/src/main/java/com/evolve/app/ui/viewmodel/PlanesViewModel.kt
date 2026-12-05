package com.evolve.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.api.PlanSummary
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.components.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Todo lo que pinta la pantalla de Planes. La pantalla solo lee este estado. */
data class PlanesUiState(
    val plans: Remote<List<PlanSummary>> = Remote.Loading,
    val busy: Boolean = false,
    val actionError: String? = null,
    val pendingDelete: PlanSummary? = null
) {
    private val list: List<PlanSummary> get() = (plans as? Remote.Ready)?.value.orEmpty()

    /** Resumen derivado: se calcula aquí, no en el Composable. */
    val total: Int get() = list.size
    val activePlan: PlanSummary? get() = list.firstOrNull { it.isActive }
    val activeDays: Int get() = activePlan?.days?.size ?: 0
    val totalExercises: Int get() = list.sumOf { it.exerciseCount }
}

/**
 * MVVM de Planes: el estado vive aquí (sobrevive a la rotación) y la pantalla solo manda
 * eventos (activar, borrar, reintentar). Flujo de datos unidireccional.
 */
class PlanesViewModel(private val repo: EvolveRepository) : ViewModel() {

    private val _state = MutableStateFlow(PlanesUiState())
    val state: StateFlow<PlanesUiState> = _state.asStateFlow()

    private var loadedVersion: Int? = null
    private var job: Job? = null

    fun ensureLoaded(version: Int) {
        if (loadedVersion == version && _state.value.plans !is Remote.Error) return
        loadedVersion = version
        reload()
    }

    fun reload() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(plans = Remote.Loading, actionError = null) }
            val result = try {
                Remote.Ready(repo.plans())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Remote.Error(userMessage(e))
            }
            _state.update { it.copy(plans = result) }
        }
    }

    fun activate(id: String) = action { repo.activatePlan(id) }

    fun askDelete(plan: PlanSummary?) = _state.update { it.copy(pendingDelete = plan) }

    fun confirmDelete() {
        val plan = _state.value.pendingDelete ?: return
        _state.update { it.copy(pendingDelete = null) }
        action { repo.deletePlan(plan.id) }
    }

    private fun action(block: suspend () -> Unit) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, actionError = null) }
            try {
                block()
                _state.update { it.copy(busy = false) }
                reload()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(busy = false, actionError = userMessage(e)) }
            }
        }
    }

    companion object {
        fun factory(repo: EvolveRepository) = viewModelFactory {
            initializer { PlanesViewModel(repo) }
        }
    }
}
