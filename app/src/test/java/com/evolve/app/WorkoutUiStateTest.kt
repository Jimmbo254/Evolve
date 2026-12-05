package com.evolve.app

import com.evolve.app.data.ExerciseNames
import com.evolve.app.data.api.ExerciseSummary
import com.evolve.app.data.api.TodayExercise
import com.evolve.app.data.api.WorkoutSet
import com.evolve.app.ui.viewmodel.WorkoutUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkoutUiStateTest {

    private val bench = ExerciseSummary(id = "0025", name = "barbell bench press")
    private val curl = ExerciseSummary(id = "0031", name = "barbell curl")
    private val squat = ExerciseSummary(id = "0043", name = "barbell full squat")

    private fun set(exercise: ExerciseSummary, n: Int) = WorkoutSet(id = "${exercise.id}-$n", exercise = exercise, setNumber = n)

    @Test
    fun `resumen total hechos y pendientes se calcula en el estado`() {
        val state = WorkoutUiState(
            planned = listOf(
                TodayExercise(id = "a", exercise = bench, sets = 2),
                TodayExercise(id = "b", exercise = curl, sets = 3)
            ),
            logged = listOf(set(bench, 1), set(bench, 2), set(curl, 1), set(squat, 1))
        )
        // Press banca completo (2/2), curl incompleto (1/3), sentadilla agregada con 1 serie.
        assertEquals(3, state.total)
        assertEquals(2, state.done)
        assertEquals(1, state.pending)
        assertEquals(4, state.setCount)
    }

    @Test
    fun `ocultar completados deja solo los pendientes`() {
        val state = WorkoutUiState(
            planned = listOf(
                TodayExercise(id = "a", exercise = bench, sets = 1),
                TodayExercise(id = "b", exercise = curl, sets = 3)
            ),
            logged = listOf(set(bench, 1)),
            hideCompleted = true
        )
        assertEquals(listOf("0031"), state.visibleRows.map { it.exercise.id })
    }

    @Test
    fun `nombres en espanol y populares por grupo`() {
        ExerciseNames.load(
            names = mapOf("0025" to "Press banca con barra"),
            popular = mapOf("pectorals" to listOf("0025"), ExerciseNames.ALL to listOf("0043"))
        )
        assertEquals("Press banca con barra", ExerciseNames.nameOf("0025", "barbell bench press"))
        // Sin traducción se usa el nombre de la API con mayúscula inicial.
        assertEquals("Barbell curl", ExerciseNames.nameOf("0031", "barbell curl"))
        assertEquals(listOf("0025"), ExerciseNames.popularIds("pectorals"))
        assertEquals(listOf("0043"), ExerciseNames.popularIds(null))
    }
}
