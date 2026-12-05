package com.evolve.app.ui.screens

import com.evolve.app.ui.Strings

import com.evolve.app.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evolve.app.ui.viewmodel.PlanesUiState
import com.evolve.app.ui.viewmodel.PlanesViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.evolve.app.data.EvolveRepository
import com.evolve.app.ui.components.EmptyMessage
import com.evolve.app.ui.components.ErrorBox
import com.evolve.app.ui.components.EvolveCard
import com.evolve.app.ui.components.LoadingBox
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.ForestCharcoal
import com.evolve.app.ui.theme.ObsidianBlack
import com.evolve.app.ui.theme.SteelGray
import com.evolve.app.ui.weekdayLetter

@Composable
fun PlanesScreen(
    repo: EvolveRepository,
    version: Int,
    onCreate: () -> Unit,
    onEdit: (String) -> Unit
) {
    val vm: PlanesViewModel = viewModel(factory = PlanesViewModel.factory(repo))
    LaunchedEffect(version) { vm.ensureLoaded(version) }
    val ui by vm.state.collectAsState()
    val state = ui.plans
    val busy = ui.busy
    val actionError = ui.actionError

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(Strings.get(R.string.tab_plans), style = MaterialTheme.typography.headlineLarge)
            Text(
                Strings.get(R.string.plans_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = SteelGray
            )
        }

        if (state is Remote.Ready && state.value.isNotEmpty()) {
            item { PlanesSummaryCard(ui) }
        }

        if (actionError != null) {
            item {
                Text(
                    actionError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        when (state) {
            is Remote.Loading -> item { LoadingBox() }
            is Remote.Error -> item { ErrorBox(state.message, vm::reload) }
            is Remote.Ready -> {
                val plans = state.value
                if (plans.isEmpty()) {
                    item {
                        EvolveCard {
                            EmptyMessage(Strings.get(R.string.plans_empty))
                            TextButton(onClick = onCreate) {
                                Text(Strings.get(R.string.editor_create), color = EvolutionLime)
                            }
                        }
                    }
                } else {
                    items(plans, key = { it.id }) { plan ->
                        EvolveCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        plan.name.uppercase(),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        plan.goal.ifBlank { Strings.get(R.string.plans_no_goal) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SteelGray
                                    )
                                }
                                if (plan.isActive) {
                                    Text(
                                        Strings.get(R.string.plans_active),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ObsidianBlack,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(EvolutionLime)
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                plan.days.sorted().forEach { weekday ->
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(EvolutionLime),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            weekdayLetter(weekday),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ObsidianBlack
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                Strings.plural(R.plurals.exercise_count, plan.exerciseCount, plan.exerciseCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = SteelGray
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (!plan.isActive) {
                                    TextButton(
                                        onClick = { vm.activate(plan.id) },
                                        enabled = !busy
                                    ) {
                                        Text(Strings.get(R.string.plans_activate), color = EvolutionLime)
                                    }
                                }
                                TextButton(
                                    onClick = { onEdit(plan.id) },
                                    enabled = !busy
                                ) {
                                    Text(Strings.get(R.string.plans_edit), color = SteelGray)
                                }
                                TextButton(
                                    onClick = { vm.askDelete(plan) },
                                    enabled = !busy
                                ) {
                                    Text(Strings.get(R.string.delete), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val toDelete = ui.pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { vm.askDelete(null) },
            containerColor = ForestCharcoal,
            title = { Text(Strings.get(R.string.plans_delete_title)) },
            text = {
                Text(Strings.get(R.string.plans_delete_text, toDelete.name))
            },
            confirmButton = {
                TextButton(onClick = vm::confirmDelete) {
                    Text(Strings.get(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.askDelete(null) }) {
                    Text(Strings.get(R.string.cancel), color = SteelGray)
                }
            }
        )
    }
}

/** Tarjeta de resumen: los números vienen ya calculados en PlanesUiState. */
@Composable
private fun PlanesSummaryCard(ui: PlanesUiState) {
    EvolveCard {
        Text(
            Strings.get(R.string.plans_summary, ui.total, ui.activeDays, ui.totalExercises),
            style = MaterialTheme.typography.titleMedium,
            color = EvolutionLime
        )
        Text(
            ui.activePlan?.let { Strings.get(R.string.plans_summary_active, it.name) }
                ?: Strings.get(R.string.plans_summary_none),
            style = MaterialTheme.typography.bodySmall,
            color = SteelGray
        )
    }
}
