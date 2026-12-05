package com.evolve.app.ui.screens

import com.evolve.app.ui.Strings

import com.evolve.app.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evolve.app.ui.viewmodel.EntrenamientoViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.evolve.app.data.EvolveRepository
import com.evolve.app.ui.components.ErrorBox
import com.evolve.app.ui.components.EvolveCard
import com.evolve.app.ui.components.ExerciseImage
import com.evolve.app.ui.components.LoadingBox
import com.evolve.app.ui.components.PrimaryButton
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.components.SectionTitle
import com.evolve.app.ui.LocalWeightUnit
import com.evolve.app.ui.targetLabel
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.SteelGray

@Composable
fun EntrenamientoScreen(repo: EvolveRepository, version: Int, onOpenWorkout: (String) -> Unit) {
    val vm: EntrenamientoViewModel = viewModel(factory = EntrenamientoViewModel.factory(repo))
    LaunchedEffect(version) { vm.ensureLoaded(version) }
    LaunchedEffect(vm) { vm.openWorkout.collect { id -> onOpenWorkout(id) } }
    val ui by vm.state.collectAsState()
    val state = ui.today
    val starting = ui.starting
    val actionError = ui.actionError
    val unit = LocalWeightUnit.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(Strings.get(R.string.training_title), style = MaterialTheme.typography.headlineLarge)
            Text(Strings.get(R.string.training_subtitle), style = MaterialTheme.typography.bodyMedium, color = SteelGray)
        }

        when (state) {
            is Remote.Loading -> item { LoadingBox() }
            is Remote.Error -> item { ErrorBox(state.message, vm::reload) }
            is Remote.Ready -> {
                val today = state.value
                if (actionError != null) {
                    item {
                        Text(
                            actionError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                if (today == null) {
                    item {
                        EvolveCard {
                            Text(
                                Strings.get(R.string.training_no_plan_today),
                                style = MaterialTheme.typography.labelMedium,
                                color = EvolutionLime
                            )
                            Text(Strings.get(R.string.training_free), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                Strings.get(R.string.training_free_text),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SteelGray
                            )
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(
                                text = if (starting) Strings.get(R.string.training_starting) else Strings.get(R.string.training_start_free),
                                onClick = { vm.start(null) },
                                enabled = !starting
                            )
                        }
                    }
                } else {
                    item {
                        EvolveCard {
                            Text(
                                today.planName.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = EvolutionLime
                            )
                            Text(today.dayName.uppercase(), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                Strings.plural(R.plurals.exercise_count, today.exercises.size, today.exercises.size),
                                style = MaterialTheme.typography.bodyMedium,
                                color = SteelGray
                            )
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(
                                text = when {
                                    today.workoutId != null -> Strings.get(R.string.training_resume)
                                    starting -> Strings.get(R.string.training_starting)
                                    else -> Strings.get(R.string.training_start)
                                },
                                onClick = {
                                    val openId = today.workoutId
                                    if (openId != null) onOpenWorkout(openId)
                                    else vm.start(today.dayId)
                                },
                                enabled = !starting
                            )
                        }
                    }

                    item { SectionTitle(Strings.get(R.string.training_exercises)) }
                    items(today.exercises, key = { it.id }) { todayExercise ->
                        EvolveCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ExerciseImage(imageUrl = todayExercise.exercise.imageUrl)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        com.evolve.app.ui.exerciseLabel(todayExercise.exercise),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        targetLabel(todayExercise.exercise.target),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelGray
                                    )
                                    Text(
                                        Strings.get(R.string.sets_reps, todayExercise.sets, todayExercise.reps),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EvolutionLime
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        Strings.get(R.string.training_last),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SteelGray
                                    )
                                    Text(
                                        todayExercise.lastWeightKg
                                            ?.let { unit.label(it) } ?: "—",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }

                    val attribution = today.exercises.firstOrNull()?.exercise?.attribution
                    if (!attribution.isNullOrBlank()) {
                        item {
                            Text(
                                attribution,
                                style = MaterialTheme.typography.labelSmall,
                                color = SteelGray,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
