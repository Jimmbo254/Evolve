package com.evolve.app

import com.evolve.app.data.RecordPeriod
import com.evolve.app.data.api.RecordItem
import com.evolve.app.data.filterRecords
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RecordsFilterTest {

    private val today = LocalDate.of(2026, 11, 22)

    private val records = listOf(
        RecordItem(exerciseId = "1", exerciseName = "Sentadilla", weightKg = 100.0, reps = 5, date = "2026-11-22"),
        RecordItem(exerciseId = "2", exerciseName = "Press banca", weightKg = 70.0, reps = 6, date = "2026-11-16"),
        RecordItem(exerciseId = "3", exerciseName = "Peso muerto", weightKg = 120.0, reps = 3, date = "2026-10-01"),
        RecordItem(exerciseId = "4", exerciseName = "Remo", weightKg = 60.0, reps = 8, date = "fecha-rota")
    )

    private fun names(period: RecordPeriod) = filterRecords(records, period, today).map { it.exerciseId }

    @Test
    fun `todo devuelve la lista completa`() {
        assertEquals(listOf("1", "2", "3", "4"), names(RecordPeriod.All))
    }

    @Test
    fun `ultimos 7 dias incluye hoy y 6 dias atras`() {
        // 22 nov − 6 días = 16 nov, inclusivo.
        assertEquals(listOf("1", "2"), names(RecordPeriod.LastDays(7)))
    }

    @Test
    fun `ultimo dia solo hoy`() {
        assertEquals(listOf("1"), names(RecordPeriod.LastDays(1)))
    }

    @Test
    fun `rango personalizado es inclusivo y tolera fechas invertidas`() {
        val range = RecordPeriod.Range(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 10, 1))
        assertEquals(listOf("2", "3"), names(range))
    }

    @Test
    fun `fechas con hora tambien se leen`() {
        val withTime = listOf(RecordItem(exerciseId = "5", date = "2026-11-20T18:00:00.000Z"))
        assertEquals(1, filterRecords(withTime, RecordPeriod.LastDays(7), today).size)
    }
}
