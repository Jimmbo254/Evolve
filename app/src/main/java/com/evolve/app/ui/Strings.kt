package com.evolve.app.ui

import android.content.Context
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes

/** Acceso a recursos de texto desde cualquier contexto (composables, lambdas y helpers). */
object Strings {
    private lateinit var app: Context

    fun init(context: Context) {
        app = context.applicationContext
    }

    fun get(@StringRes id: Int, vararg args: Any): String = app.getString(id, *args)

    fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String =
        app.resources.getQuantityString(id, count, *args)
}
