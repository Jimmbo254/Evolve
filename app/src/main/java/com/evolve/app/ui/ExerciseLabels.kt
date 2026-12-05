package com.evolve.app.ui

import com.evolve.app.R
import com.evolve.app.data.ExerciseNames
import com.evolve.app.data.api.ExerciseSummary

/** `target` del catálogo (inglés) a etiqueta de UI. Desconocido -> capitalizado. */
private val targetLabels = mapOf<String, Int>(
    "pectorals" to R.string.muscle_pectorals,
    "biceps" to R.string.muscle_biceps,
    "triceps" to R.string.muscle_triceps,
    "delts" to R.string.muscle_delts,
    "abs" to R.string.muscle_abs,
    "glutes" to R.string.muscle_glutes,
    "quads" to R.string.muscle_quads,
    "hamstrings" to R.string.muscle_hamstrings,
    "calves" to R.string.muscle_calves,
    "lats" to R.string.muscle_lats,
    "upper back" to R.string.muscle_upper_back,
    "spine" to R.string.muscle_spine,
    "traps" to R.string.muscle_traps,
    "forearms" to R.string.muscle_forearms,
    "adductors" to R.string.muscle_adductors,
    "abductors" to R.string.muscle_abductors,
    "serratus anterior" to R.string.muscle_serratus_anterior,
    "levator scapulae" to R.string.muscle_levator_scapulae,
    "cardiovascular system" to R.string.muscle_cardiovascular_system
)

private val targetOrder = listOf(
    "pectorals", "biceps", "triceps", "delts", "abs", "glutes", "quads",
    "hamstrings", "calves", "lats", "upper back", "spine", "traps",
    "forearms", "adductors", "abductors", "serratus anterior",
    "levator scapulae", "cardiovascular system"
)

fun targetLabel(target: String): String =
    targetLabels[target]?.let { Strings.get(it) } ?: target.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

fun sortedTargets(targets: List<String>): List<String> =
    targets.sortedBy { targetOrder.indexOf(it).let { index -> if (index < 0) targetOrder.size else index } }

private val weekdayRes = listOf(
    R.string.day_1, R.string.day_2, R.string.day_3, R.string.day_4,
    R.string.day_5, R.string.day_6, R.string.day_7
)

fun weekdayName(weekday: Int): String =
    weekdayRes.getOrNull(weekday - 1)?.let { Strings.get(it) } ?: Strings.get(R.string.day_n, weekday)

val weekdayLetters = listOf("L", "M", "X", "J", "V", "S", "D")

fun weekdayLetter(weekday: Int): String = weekdayLetters.getOrElse(weekday - 1) { "?" }

/** Nombre clásico en español del ejercicio (ver ExerciseNames). */
fun exerciseLabel(exercise: ExerciseSummary): String = ExerciseNames.nameOf(exercise.id, exercise.name)

fun exerciseLabel(id: String, fallback: String): String = ExerciseNames.nameOf(id, fallback)

/** Equipo del catálogo (inglés) a español. */
private val equipmentLabels = mapOf(
    "body weight" to "Peso corporal",
    "dumbbell" to "Mancuernas",
    "cable" to "Polea",
    "barbell" to "Barra",
    "leverage machine" to "Máquina",
    "band" to "Banda",
    "smith machine" to "Máquina Smith",
    "kettlebell" to "Kettlebell",
    "weighted" to "Con peso",
    "stability ball" to "Fitball",
    "ez barbell" to "Barra Z",
    "assisted" to "Asistido",
    "sled machine" to "Prensa / trineo",
    "medicine ball" to "Balón medicinal",
    "rope" to "Cuerda",
    "roller" to "Rodillo",
    "resistance band" to "Banda de resistencia",
    "bosu ball" to "Bosu",
    "olympic barbell" to "Barra olímpica",
    "wheel roller" to "Rueda abdominal",
    "upper body ergometer" to "Ergómetro de brazos",
    "skierg machine" to "Esquí ergómetro",
    "hammer" to "Mazo",
    "stationary bike" to "Bicicleta estática",
    "tire" to "Llanta",
    "trap bar" to "Barra hexagonal",
    "elliptical machine" to "Elíptica",
    "stepmill machine" to "Escaladora"
)

fun equipmentLabel(equipment: String): String =
    equipmentLabels[equipment.lowercase()]
        ?: equipment.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
