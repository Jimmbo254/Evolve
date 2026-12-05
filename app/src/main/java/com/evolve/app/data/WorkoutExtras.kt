package com.evolve.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Datos de la sesión que la API todavía no guarda: el esfuerzo percibido (RPE 1–10) de cada
 * serie y las notas del entrenamiento. Se guardan en el teléfono, por entrenamiento.
 */
@Serializable
data class WorkoutExtras(
    val notes: String = "",
    /** Clave "exerciseId:setNumber" → RPE. */
    val rpe: Map<String, Int> = emptyMap()
) {
    fun rpeOf(exerciseId: String, setNumber: Int): Int? = rpe[key(exerciseId, setNumber)]

    fun withRpe(exerciseId: String, setNumber: Int, value: Int?): WorkoutExtras {
        val k = key(exerciseId, setNumber)
        val updated = if (value == null) rpe - k else rpe + (k to value.coerceIn(RPE_MIN, RPE_MAX))
        return copy(rpe = updated)
    }

    fun withNotes(text: String): WorkoutExtras = copy(notes = text.take(NOTES_MAX))

    /** Promedio de RPE de las series registradas, o null si no hay ninguno. */
    val averageRpe: Double? get() = rpe.values.takeIf { it.isNotEmpty() }?.average()

    companion object {
        const val RPE_MIN = 1
        const val RPE_MAX = 10
        const val NOTES_MAX = 1000

        fun key(exerciseId: String, setNumber: Int) = "$exerciseId:$setNumber"

        private val json = Json { ignoreUnknownKeys = true }

        fun decode(raw: String?): WorkoutExtras =
            raw?.let { runCatching { json.decodeFromString<WorkoutExtras>(it) }.getOrNull() } ?: WorkoutExtras()

        fun encode(extras: WorkoutExtras): String = json.encodeToString(extras)
    }
}

class WorkoutExtrasStore(context: Context) {
    private val prefs = context.getSharedPreferences("evolve_workout_extras", Context.MODE_PRIVATE)

    fun load(workoutId: String): WorkoutExtras = WorkoutExtras.decode(prefs.getString(workoutId, null))

    fun save(workoutId: String, extras: WorkoutExtras) {
        prefs.edit().putString(workoutId, WorkoutExtras.encode(extras)).apply()
    }

    /** Al cerrar sesión no deben quedar datos de otra cuenta. */
    fun clear() {
        prefs.edit().clear().apply()
    }
}
