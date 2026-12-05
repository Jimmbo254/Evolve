package com.evolve.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.ExerciseNames
import com.evolve.app.data.api.ExerciseSummary
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.components.userMessage
import com.evolve.app.ui.equipmentLabel
import com.evolve.app.ui.exerciseLabel
import com.evolve.app.ui.sortedTargets
import com.evolve.app.ui.targetLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

data class ExercisesUiState(
    val load: Remote<Unit> = Remote.Loading,
    val targets: List<String> = emptyList(),
    val query: String = "",
    val group: String? = null,
    /** Los 10 más comunes del grupo elegido (o de todo el catálogo), en orden de popularidad. */
    val popular: List<ExerciseSummary> = emptyList(),
    /** El resto, en orden alfabético por su nombre en español. */
    val others: List<ExerciseSummary> = emptyList()
) {
    val isEmpty: Boolean get() = popular.isEmpty() && others.isEmpty()
    val searching: Boolean get() = query.isNotBlank()
}

/**
 * MVVM del catálogo: descarga el catálogo una vez y filtra/busca en el teléfono, así la
 * búsqueda funciona con los nombres en español ("press banca", "sentadilla hack"...).
 */
class ExercisesViewModel(private val repo: EvolveRepository) : ViewModel() {

    private val _state = MutableStateFlow(ExercisesUiState())
    val state: StateFlow<ExercisesUiState> = _state.asStateFlow()

    private var catalog: List<ExerciseSummary> = emptyList()
    private var searchIndex: Map<String, String> = emptyMap()
    private var job: Job? = null
    private val collator = Collator.getInstance(Locale("es", "MX")).apply { strength = Collator.PRIMARY }

    init {
        reload()
    }

    fun reload() {
        job?.cancel()
        job = viewModelScope.launch {
            _state.update { it.copy(load = Remote.Loading) }
            try {
                catalog = repo.allExercises()
                searchIndex = catalog.associate { exercise ->
                    exercise.id to normalize(
                        listOf(
                            exerciseLabel(exercise),
                            exercise.name,
                            targetLabel(exercise.target),
                            equipmentLabel(exercise.equipment),
                            exercise.equipment
                        ).joinToString(" ")
                    )
                }
                _state.update {
                    it.copy(
                        load = Remote.Ready(Unit),
                        targets = sortedTargets(catalog.map { e -> e.target }.distinct())
                    )
                }
                refilter()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(load = Remote.Error(userMessage(e))) }
            }
        }
    }

    fun setQuery(text: String) {
        _state.update { it.copy(query = text) }
        refilter()
    }

    fun selectGroup(target: String?) {
        _state.update { it.copy(group = target) }
        refilter()
    }

    private fun refilter() {
        val s = _state.value
        val words = normalize(s.query).split(' ').filter { it.isNotBlank() }
        val matches = catalog.filter { exercise ->
            (s.group == null || exercise.target == s.group) &&
                words.all { word -> searchIndex[exercise.id].orEmpty().contains(word) }
        }
        val popularOrder = ExerciseNames.popularIds(s.group)
        val byId = matches.associateBy { it.id }
        val popular = popularOrder.mapNotNull { byId[it] }
        val popularSet = popular.map { it.id }.toSet()
        val others = matches
            .filterNot { it.id in popularSet }
            .sortedWith { a, b -> collator.compare(exerciseLabel(a), exerciseLabel(b)) }
        _state.update { it.copy(popular = popular, others = others) }
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ")

    companion object {
        fun factory(repo: EvolveRepository) = viewModelFactory {
            initializer { ExercisesViewModel(repo) }
        }
    }
}
