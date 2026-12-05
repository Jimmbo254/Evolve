package com.evolve.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.evolve.app.data.WeightUnit

/** Unidad de peso elegida en Perfil; la provee `MainNavigation`. */
val LocalWeightUnit = staticCompositionLocalOf { WeightUnit.KG }
