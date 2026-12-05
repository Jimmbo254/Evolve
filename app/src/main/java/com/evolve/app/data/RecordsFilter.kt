package com.evolve.app.data

import com.evolve.app.data.api.RecordItem
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Periodo para consultar récords personales. */
sealed interface RecordPeriod {
    data object All : RecordPeriod
    data class LastDays(val days: Int) : RecordPeriod
    data class Range(val from: LocalDate, val to: LocalDate) : RecordPeriod

    /** Rango inclusivo de fechas que abarca el periodo, o null si es "todo". */
    fun bounds(today: LocalDate): Pair<LocalDate, LocalDate>? = when (this) {
        All -> null
        is LastDays -> today.minusDays((days - 1).coerceAtLeast(0).toLong()) to today
        is Range -> if (from <= to) from to to else to to from
    }
}

/**
 * Récords cuya fecha (`YYYY-MM-DD`, hora local del usuario) cae dentro del periodo.
 * Los registros con fecha ilegible solo se muestran en "todo".
 */
fun filterRecords(
    records: List<RecordItem>,
    period: RecordPeriod,
    today: LocalDate = LocalDate.now()
): List<RecordItem> {
    val (from, to) = period.bounds(today) ?: return records
    return records.filter { record ->
        val date = parseDate(record.date) ?: return@filter false
        date in from..to
    }
}

internal fun parseDate(text: String): LocalDate? = try {
    LocalDate.parse(text.take(10))
} catch (_: DateTimeParseException) {
    null
}
