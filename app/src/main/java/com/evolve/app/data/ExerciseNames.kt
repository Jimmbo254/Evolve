package com.evolve.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Nombres en español (los clásicos del gimnasio: "Press banca con barra", "Sentadilla libre",
 * "Elevaciones laterales"...) para los 1,324 ejercicios del catálogo, más los 10 más comunes
 * de cada grupo muscular. La API manda los nombres en inglés; aquí se traducen por id.
 *
 * Los datos viven en assets/ejercicios_es.json.
 */
object ExerciseNames {

    /** Clave de la lista de populares cuando no hay filtro de músculo ("Todos"). */
    const val ALL = "all"

    @Serializable
    private data class Catalog(
        val names: Map<String, String> = emptyMap(),
        val popular: Map<String, List<String>> = emptyMap()
    )

    @Volatile
    private var catalog = Catalog()

    private val json = Json { ignoreUnknownKeys = true }

    fun init(context: Context) {
        catalog = try {
            context.assets.open("ejercicios_es.json").bufferedReader(Charsets.UTF_8).use {
                json.decodeFromString(Catalog.serializer(), it.readText())
            }
        } catch (_: Exception) {
            // Si el archivo faltara, la app sigue mostrando los nombres en inglés.
            Catalog()
        }
    }

    /** Solo para pruebas unitarias (no hay assets en la JVM). */
    internal fun load(names: Map<String, String>, popular: Map<String, List<String>>) {
        catalog = Catalog(names, popular)
    }

    /** Nombre en español; si el id no está, el nombre original con mayúscula inicial. */
    fun nameOf(id: String, fallback: String): String =
        catalog.names[id] ?: fallback.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }

    /** Ids de los más comunes del grupo (o de todo el catálogo si target es null), en orden. */
    fun popularIds(target: String?): List<String> = catalog.popular[target ?: ALL].orEmpty()
}
