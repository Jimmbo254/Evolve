package com.evolve.app.ui.screens

import com.evolve.app.ui.Strings

import com.evolve.app.R

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evolve.app.notifications.WorkoutNotifier
import com.evolve.app.ui.exerciseLabel
import com.evolve.app.ui.viewmodel.WorkoutRow
import com.evolve.app.ui.viewmodel.WorkoutUiState
import com.evolve.app.ui.viewmodel.WorkoutViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.WeightUnit
import com.evolve.app.data.WorkoutExtras
import com.evolve.app.data.WorkoutExtrasStore
import com.evolve.app.data.formatWeight
import com.evolve.app.data.parseWeight
import com.evolve.app.ui.LocalWeightUnit
import com.evolve.app.data.api.ExerciseSummary
import com.evolve.app.ui.components.ErrorBox
import com.evolve.app.ui.components.EvolveCard
import com.evolve.app.ui.components.ExerciseImage
import com.evolve.app.ui.components.ExercisePickerDialog
import com.evolve.app.ui.components.LoadingBox
import com.evolve.app.ui.components.PrimaryButton
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.targetLabel
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.ForestCharcoal
import com.evolve.app.ui.theme.ObsidianBlack
import com.evolve.app.ui.theme.SteelGray
import kotlin.math.roundToInt

/** Registro de series de un entrenamiento abierto, con finalización. */
@Composable
fun WorkoutScreen(
    repo: EvolveRepository,
    extrasStore: WorkoutExtrasStore,
    notifier: WorkoutNotifier,
    workoutId: String,
    onBack: () -> Unit,
    onFinished: () -> Unit
) {
    val vm: WorkoutViewModel = viewModel(
        factory = WorkoutViewModel.factory(repo, extrasStore, notifier, workoutId)
    )
    val ui by vm.state.collectAsState()
    LaunchedEffect(vm) { vm.finishedEvents.collect { onFinished() } }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = Strings.get(R.string.back))
            }
            Text(Strings.get(R.string.training_title), style = MaterialTheme.typography.titleLarge)
        }

        when (val load = ui.load) {
            is Remote.Loading -> LoadingBox()
            is Remote.Error -> ErrorBox(load.message, vm::reload)
            is Remote.Ready -> WorkoutContent(
                repo = repo,
                ui = ui,
                onLog = vm::log,
                onNotes = vm::updateNotes,
                onAddExercises = vm::addExercises,
                onToggleHideCompleted = vm::toggleHideCompleted,
                onSkipRest = vm::skipRest,
                onFinish = vm::finish,
                onBack = onFinished
            )
        }
    }
}

/** Solo dibuja: todo el estado viene en [ui] y los cambios salen por las lambdas. */
@Composable
private fun WorkoutContent(
    repo: EvolveRepository,
    ui: WorkoutUiState,
    onLog: (WorkoutRow, Double, Int, Int?) -> Unit,
    onNotes: (String) -> Unit,
    onAddExercises: (List<ExerciseSummary>) -> Unit,
    onToggleHideCompleted: () -> Unit,
    onSkipRest: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit
) {
    // Solo estado de la vista (diálogos abiertos); sobrevive a la rotación.
    var picker by rememberSaveable { mutableStateOf(false) }
    var confirmFinish by rememberSaveable { mutableStateOf(false) }
    val finished = ui.finished
    val unit = LocalWeightUnit.current
    val extras = ui.extras

    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                if (finished) Strings.get(R.string.workout_closed) else Strings.get(R.string.workout_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = SteelGray
            )
        }

        if (ui.total > 0) {
            item {
                EvolveCard {
                    Text(
                        Strings.get(R.string.workout_summary, ui.total, ui.done, ui.pending),
                        style = MaterialTheme.typography.titleMedium,
                        color = EvolutionLime
                    )
                    if (ui.done > 0) {
                        TextButton(onClick = onToggleHideCompleted) {
                            Text(
                                if (ui.hideCompleted) Strings.get(R.string.workout_show_all)
                                else Strings.get(R.string.workout_hide_done),
                                color = SteelGray
                            )
                        }
                    }
                }
            }
        }

        if (ui.resting || ui.restJustEnded) {
            item {
                EvolveCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (ui.resting) {
                                Strings.get(R.string.rest_running, "%d:%02d".format(ui.restLeft / 60, ui.restLeft % 60))
                            } else {
                                Strings.get(R.string.rest_done)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = EvolutionLime,
                            modifier = Modifier.weight(1f)
                        )
                        if (ui.resting) {
                            TextButton(onClick = onSkipRest) {
                                Text(Strings.get(R.string.rest_skip), color = SteelGray)
                            }
                        }
                    }
                }
            }
        }

        if (ui.error != null) {
            item {
                Text(
                    ui.error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        if (ui.rows.isEmpty()) {
            item {
                EvolveCard {
                    Text(Strings.get(R.string.workout_none), style = MaterialTheme.typography.titleMedium)
                    Text(
                        Strings.get(R.string.workout_add_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelGray
                    )
                }
            }
        }

        items(ui.visibleRows, key = { it.exercise.id }) { row ->
            val exercise = row.exercise
            val plannedExercise = row.planned
            val sets = row.sets
            val nextSet = row.nextSet

            EvolveCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExerciseImage(imageUrl = exercise.imageUrl, size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            exerciseLabel(exercise),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            targetLabel(exercise.target),
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelGray
                        )
                    }
                }

                if (plannedExercise != null) {
                    Text(
                        Strings.get(R.string.sets_reps, plannedExercise.sets, plannedExercise.reps) +
                            (plannedExercise.restSeconds?.let { Strings.get(R.string.rest_suffix, it) } ?: ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = EvolutionLime
                    )
                }

                if (sets.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        sets.joinToString("\n") { set ->
                            Strings.get(R.string.set_line_unit, set.setNumber, unit.number(set.weightKg), unit.symbol, set.reps) +
                                (extras.rpeOf(set.exercise.id, set.setNumber)?.let { Strings.get(R.string.rpe_suffix, it) } ?: "")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SteelGray
                    )
                }

                if (!finished) {
                    Spacer(Modifier.height(8.dp))
                    SetLogger(
                        unit = unit,
                        defaultWeightKg = plannedExercise?.lastWeightKg
                            ?: sets.lastOrNull()?.weightKg,
                        nextSet = nextSet,
                        enabled = !ui.logging,
                        onLog = { weightKg, reps, rpe -> onLog(row, weightKg, reps, rpe) }
                    )
                }
            }
        }

        item {
            EvolveCard {
                Text(Strings.get(R.string.workout_notes), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = extras.notes,
                    onValueChange = onNotes,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    placeholder = { Text(Strings.get(R.string.workout_notes_hint)) }
                )
                Spacer(Modifier.height(6.dp))
                extras.averageRpe?.let {
                    Text(
                        Strings.get(R.string.workout_avg_rpe, formatWeight(it)),
                        style = MaterialTheme.typography.labelMedium,
                        color = EvolutionLime
                    )
                }
                Text(
                    Strings.get(R.string.workout_notes_local),
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray
                )
            }
        }

        if (!finished) {
            item {
                TextButton(
                    onClick = { picker = true },
                    enabled = !ui.logging,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = EvolutionLime)
                    Spacer(Modifier.width(4.dp))
                    Text(Strings.get(R.string.add_exercise), color = EvolutionLime)
                }
            }
            item {
                PrimaryButton(
                    text = if (ui.finishing) Strings.get(R.string.workout_finishing) else Strings.get(R.string.workout_finish),
                    onClick = { confirmFinish = true },
                    enabled = !ui.finishing && !ui.logging
                )
            }
        } else {
            item {
                PrimaryButton(text = Strings.get(R.string.back), onClick = onBack)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (picker) {
        ExercisePickerDialog(
            repo = repo,
            onDismiss = { picker = false },
            onConfirm = { picked ->
                onAddExercises(picked)
                picker = false
            }
        )
    }

    if (confirmFinish) {
        AlertDialog(
            onDismissRequest = { confirmFinish = false },
            containerColor = ForestCharcoal,
            title = { Text(Strings.get(R.string.workout_finish)) },
            text = { Text(Strings.get(R.string.workout_finish_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmFinish = false
                        onFinish()
                    },
                    enabled = !ui.finishing
                ) {
                    Text(Strings.get(R.string.workout_finish_short), color = EvolutionLime)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmFinish = false }) {
                    Text(Strings.get(R.string.workout_keep), color = SteelGray)
                }
            }
        )
    }
}

/** Campos de peso/reps, RPE y botón para registrar la próxima serie. */
@Composable
private fun SetLogger(
    unit: WeightUnit,
    defaultWeightKg: Double?,
    nextSet: Int,
    enabled: Boolean,
    onLog: (weightKg: Double, reps: Int, rpe: Int?) -> Unit
) {
    var weight by rememberSaveable(unit) { mutableStateOf(defaultWeightKg?.let { unit.number(it) } ?: "") }
    var reps by rememberSaveable { mutableStateOf("") }
    // 0 = sin RPE; 1–10 = esfuerzo percibido.
    var rpe by rememberSaveable { mutableIntStateOf(0) }

    val typed = if (weight.isBlank()) 0.0 else parseWeight(weight)
    val weightKg = typed?.let { unit.toKg(it) }
    val repsValue = reps.toIntOrNull()
    val valid = weightKg != null && weightKg in 0.0..2000.0 &&
        repsValue != null && repsValue in 1..1000

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = weight,
            onValueChange = { weight = it },
            modifier = Modifier.weight(1f),
            singleLine = true,
            label = { Text(unit.symbol) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        OutlinedTextField(
            value = reps,
            onValueChange = { reps = it.filter(Char::isDigit) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            label = { Text(Strings.get(R.string.reps_unit)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Button(
            onClick = {
                onLog(weightKg ?: 0.0, repsValue ?: 0, rpe.takeIf { it > 0 })
                reps = ""
                rpe = 0
            },
            enabled = enabled && valid,
            colors = ButtonDefaults.buttonColors(
                containerColor = EvolutionLime,
                contentColor = ObsidianBlack
            )
        ) {
            Text(Strings.get(R.string.workout_set, nextSet))
        }
    }

    Spacer(Modifier.height(4.dp))
    Text(
        if (rpe > 0) Strings.get(R.string.rpe_label, rpe) else Strings.get(R.string.rpe_none),
        style = MaterialTheme.typography.labelMedium,
        color = if (rpe > 0) EvolutionLime else SteelGray
    )
    Slider(
        value = rpe.toFloat(),
        onValueChange = { rpe = it.roundToInt() },
        valueRange = 0f..WorkoutExtras.RPE_MAX.toFloat(),
        steps = WorkoutExtras.RPE_MAX - 1,
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = EvolutionLime,
            activeTrackColor = EvolutionLime
        )
    )
    Text(
        Strings.get(R.string.rpe_hint),
        style = MaterialTheme.typography.bodySmall,
        color = SteelGray
    )
}
