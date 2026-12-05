package com.evolve.app.data

import android.content.Context
import java.io.File

/**
 * Copia local de las últimas respuestas buenas de la API (planes, entrenamiento de hoy,
 * progreso, perfil). Si no hay red, la app muestra esta copia en vez de un error.
 */
interface OfflineCache {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun clear()
}

class FileOfflineCache(context: Context) : OfflineCache {
    private val dir = File(context.filesDir, "offline").apply { mkdirs() }

    private fun file(key: String) = File(dir, key.replace(Regex("[^A-Za-z0-9_-]"), "_") + ".json")

    override fun get(key: String): String? =
        runCatching { file(key).takeIf { it.exists() }?.readText() }.getOrNull()

    override fun put(key: String, value: String) {
        runCatching {
            val target = file(key)
            val tmp = File(dir, target.name + ".tmp")
            tmp.writeText(value)
            if (!tmp.renameTo(target)) {
                target.writeText(value)
                tmp.delete()
            }
        }
    }

    override fun clear() {
        dir.listFiles()?.forEach { it.delete() }
    }
}

/** Implementación en memoria, útil en pruebas. */
class MemoryOfflineCache : OfflineCache {
    private val map = mutableMapOf<String, String>()
    override fun get(key: String): String? = map[key]
    override fun put(key: String, value: String) { map[key] = value }
    override fun clear() = map.clear()
}
