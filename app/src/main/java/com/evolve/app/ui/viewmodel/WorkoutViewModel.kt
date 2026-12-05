package com.evolve.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.WorkoutExtras
import com.evolve.app.data.WorkoutExtrasStore
import com.evolve.app.data.api.ExerciseSummary
import com.evolve.app.data.api.TodayExercise
import com.evolve.app.data.api.WorkoutDetail
import com.evolve.app.data.api.WorkoutSet
import com.evolve.app.notifications.WorkoutNotifier
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.components.userMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Un ejercicio de la sesión con sus series registradas. */
data class WorkoutRow(
    val exercise: ExerciseSummary,
    val planned: TodayExercise?,
    val sets: List<WorkoutSet>
) {
    val nextSet: Int get() = (sets.maxOfOrNull { it.setNumber } ?: 0) + 1

    /** Hecho = ya tiene todas las series del plan (o al menos una si no venía en el plan). */
    val completed: Boolean
        get() = if (planned != null && planned.sets > 0) sets.size >= planned.sets else sets.isNotEmpty()
}

data class WorkoutUiState(
    val load: Remote<Unit> = Remote.Loading,
    val workout: WorkoutDetail? = null,
    val planned: List<TodayExercise> = emptyList(),
    val logged: List<WorkoutSet> = emptyList(),
    val added: List<ExerciseSummary> = emptyList(),
    val extras: WorkoutExtras = WorkoutExtras(),
    val logging: Boolean = false,
    val finishing: Boolean = false,
    val error: String? = null,
    val restLeft: Int = 0,
    val resting: Boolean = false,
    val restJustEnded: Boolean = false,
    val hideCompleted: Boolean = false
) {
    val finished: Boolean get() = workout?.finishedAt != null

    /** Primero lo planeado para hoy, luego lo que se agregó a mano. */
    val rows: List<WorkoutRow>
        get() {
            val exercises = buildList<Pair<ExerciseSummary, TodayExercise?>> {
                planned.forEach { add(it.exercise to it) }
                (logged.map { it.exercise } + added).forEach { exercise ->
                    if (none { it.first.id == exercise.id }) add(exercise to null)
                }
            }
            return exercises.map { (exercise, plan) ->
                WorkoutRow(exercise, plan, logged.filter { it.exercise.id == exercise.id }.sortedBy { it.setNumber })
            }
        }

    /** Lo que se dibuja: si está activo "Ocultar completados", solo quedan los pendientes. */
    val visibleRows: List<WorkoutRow> get() = if (hideCompleted) rows.filterNot { it.completed } else rows

    // Resumen derivado (no se calcula en el Composable).
    val total: Int get() = rows.size
    val done: Int get() = rows.count { it.completed }
    val pending: Int get() = total - done
    val setCount: Int get() = logged.size
}

/**
 * MVVM del entrenamiento en curso: series, temporizador de descanso, notas/RPE y finalizar.
 * Al vivir en el ViewModel, nada se pierde al girar el teléfono.
 */
class WorkoutViewModel(
    private val repo: EvolveRepository,
    private val extrasStore: WorkoutExtrasStore,
    private val notifier: WorkoutNotifier,
    private val workoutId: String
) : ViewModel() {

    private val _state = MutableStateFlow(WorkoutUiState(extras = extrasStore.load(workoutId)))
    val state: StateFlow<WorkoutUiState> = _state.asStateFlow()

    /** Evento de una sola vez: el entrenamiento se finalizó. */
    private val _finished = Channel<Unit>(Channel.BUFFERED)
    val finishedEvents: Flow<Unit> = _finished.receiveAsFlow()

    private var restJob: Job? = null

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            _state.update { it.copy(load = Remote.Loading) }
            try {
                val (workout, today) = coroutineScope {
                    val workout = async { repo.workout(workoutId) }
                    // El plan de hoy solo sirve para precargar los ejercicios planificados.
                    val today = async {
                        try {
                            repo.today()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    workout.await() to today.await()
                }
                val planned = today?.takeIf { it.dayId == workout.planDayId }?.exercises.orEmpty()
                _state.update {
                    it.copy(load = Remote.Ready(Unit), workout = workout, planned = planned, logged = workout.sets)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(load = Remote.Error(userMessage(e))) }
            }
        }
    }

    fun log(row: WorkoutRow, weightKg: Double, reps: Int, rpe: Int?) {
        val current = _state.value
        if (current.logging || current.finished) return
        viewModelScope.launch {
            _state.update { it.copy(logging = true, error = null) }
            try {
                val saved = repo.addSet(workoutId, row.exercise.id, row.nextSet, weightKg, reps)
                _state.update { s ->
                    val logged = s.logged.filterNot {
                        it.exercise.id == saved.exercise.id && it.setNumber == saved.setNumber
                    } + saved
                    s.copy(logging = false, logged = logged)
                }
                updateExtras(_state.value.extras.withRpe(saved.exercise.id, saved.setNumber, rpe))
                row.planned?.restSeconds?.takeIf { it > 0 }?.let(::startRest)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(logging = false, error = userMessage(e)) }
            }
        }
    }

    fun updateNotes(text: String) = updateExtras(_state.value.extras.withNotes(text))

    private fun updateExtras(value: WorkoutExtras) {
        extrasStore.save(workoutId, value)
        _state.update { it.copy(extras = value) }
    }

    fun addExercises(picked: List<ExerciseSummary>) {
        _state.update { s ->
            val known = s.rows.map { it.exercise.id }.toSet()
            s.copy(added = s.added + picked.filter { it.id !in known })
        }
    }

    /** "Ocultar completados": deja en pantalla solo los ejercicios que faltan. */
    fun toggleHideCompleted() = _state.update { it.copy(hideCompleted = !it.hideCompleted) }

    private fun startRest(seconds: Int) {
        restJob?.cancel()
        restJob = viewModelScope.launch {
            val endsAt = System.currentTimeMillis() + seconds * 1000L
            _state.update { it.copy(resting = true, restJustEnded = false, restLeft = seconds) }
            while (true) {
                val left = ((endsAt - System.currentTimeMillis()) / 1000L).toInt()
                if (left <= 0) break
                _state.update { it.copy(restLeft = left) }
                delay(250)
            }
            _state.update { it.copy(resting = false, restJustEnded = true, restLeft = 0) }
            // Notificación local: suena aunque el teléfono esté bloqueado o en otra app.
            notifier.restFinished()
        }
    }

    fun skipRest() {
        restJob?.cancel()
        _state.update { it.copy(resting = false, restJustEnded = false, restLeft = 0) }
    }

    fun finish() {
        if (_state.value.finishing) return
        viewModelScope.launch {
            _state.update { it.copy(finishing = true, error = null) }
            try {
                repo.finishWorkout(workoutId)
                restJob?.cancel()
                val s = _state.value
                notifier.workoutCompleted(s.done, s.setCount)
                _state.update { it.copy(finishing = false) }
                _finished.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(finishing = false, error = userMessage(e)) }
            }
        }
    }

    companion object {
        fun factory(
            repo: EvolveRepository,
            extrasStore: WorkoutExtrasStore,
            notifier: WorkoutNotifier,
            workoutId: String
        ) = viewModelFactory {
            initializer { WorkoutViewModel(repo, extrasStore, notifier, workoutId) }
        }
    }
}
