package com.evolve.app.navigation

import androidx.annotation.StringRes
import com.evolve.app.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.graphics.vector.ImageVector

/** Pestañas principales: Progreso, Entrenamiento, Planes, Ejercicios y Perfil. */
enum class Destination(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    Progreso("progreso", R.string.tab_progress, Icons.Rounded.BarChart),
    Entrenamiento("entrenamiento", R.string.tab_train, Icons.Rounded.FitnessCenter),
    Planes("planes", R.string.tab_plans, Icons.Rounded.CalendarMonth),
    Ejercicios("ejercicios", R.string.tab_exercises, Icons.Rounded.DirectionsRun),
    Perfil("perfil", R.string.tab_profile, Icons.Rounded.Person)
}
