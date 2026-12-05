package com.evolve.app.ui.components

import com.evolve.app.ui.Strings

import com.evolve.app.R

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.api.ExerciseSummary
import com.evolve.app.ui.equipmentLabel
import com.evolve.app.ui.exerciseLabel
import com.evolve.app.ui.viewmodel.ExercisesViewModel
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evolve.app.ui.targetLabel
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.ForestCharcoal
import com.evolve.app.ui.theme.ObsidianBlack
import com.evolve.app.ui.theme.SteelGray

/**
 * Catálogo reusable: búsqueda (en español o inglés) + grupos musculares.
 * Arriba de cada grupo salen los 10 ejercicios más comunes; luego el resto en orden alfabético.
 * Si `onToggle` no es null muestra el botón de agregar (selector de rutina).
 */
@Composable
fun ExerciseBrowser(
    repo: EvolveRepository,
    modifier: Modifier = Modifier,
    selectedIds: Set<String> = emptySet(),
    onToggle: ((ExerciseSummary) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(bottom = 16.dp)
) {
    val vm: ExercisesViewModel = viewModel(factory = ExercisesViewModel.factory(repo))
    val ui by vm.state.collectAsState()
    var detailFor by remember { mutableStateOf<ExerciseSummary?>(null) }

    Column(modifier) {
        OutlinedTextField(
            value = ui.query,
            onValueChange = vm::setQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(Strings.get(R.string.browser_search)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) }
        )

        if (ui.targets.isNotEmpty()) {
            Spacer(Modifier.padding(top = 8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    GroupChip(Strings.get(R.string.browser_all), ui.group == null) { vm.selectGroup(null) }
                }
                items(ui.targets) { target ->
                    GroupChip(targetLabel(target), ui.group == target) { vm.selectGroup(target) }
                }
            }
        }

        Spacer(Modifier.padding(top = 8.dp))

        when (val load = ui.load) {
            is Remote.Loading -> LoadingBox(Modifier.weight(1f))
            is Remote.Error -> ErrorBox(
                message = load.message,
                onRetry = vm::reload,
                modifier = Modifier.weight(1f)
            )
            is Remote.Ready -> if (ui.isEmpty) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                    EmptyMessage(Strings.get(R.string.browser_empty))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = contentPadding,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (ui.popular.isNotEmpty() && !ui.searching) {
                        item(key = "header-popular") { SectionTitle(Strings.get(R.string.exercises_popular)) }
                    }
                    items(ui.popular, key = { "p-" + it.id }) { exercise ->
                        ExerciseRow(
                            exercise = exercise,
                            popular = true,
                            selected = exercise.id in selectedIds,
                            onToggle = onToggle?.let { toggle -> { toggle(exercise) } },
                            onClick = { detailFor = exercise }
                        )
                    }
                    if (ui.others.isNotEmpty() && ui.popular.isNotEmpty() && !ui.searching) {
                        item(key = "header-rest") { SectionTitle(Strings.get(R.string.exercises_rest)) }
                    }
                    items(ui.others, key = { it.id }) { exercise ->
                        ExerciseRow(
                            exercise = exercise,
                            popular = false,
                            selected = exercise.id in selectedIds,
                            onToggle = onToggle?.let { toggle -> { toggle(exercise) } },
                            onClick = { detailFor = exercise }
                        )
                    }
                    item(key = "attribution") {
                        Text(
                            "© Gym visual — https://gymvisual.com/",
                            style = MaterialTheme.typography.labelSmall,
                            color = SteelGray,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }

    val detail = detailFor
    if (detail != null) {
        ExerciseDetailSheet(
            repo = repo,
            exercise = detail,
            selected = detail.id in selectedIds,
            onToggle = onToggle?.let { toggle -> { toggle(detail) } },
            onDismiss = { detailFor = null }
        )
    }
}

@Composable
private fun GroupChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = ForestCharcoal,
            labelColor = SteelGray,
            selectedContainerColor = EvolutionLime,
            selectedLabelColor = ObsidianBlack
        )
    )
}

@Composable
private fun ExerciseRow(
    exercise: ExerciseSummary,
    popular: Boolean,
    selected: Boolean,
    onToggle: (() -> Unit)?,
    onClick: () -> Unit
) {
    EvolveCard {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExerciseImage(imageUrl = exercise.imageUrl, size = 64.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    exerciseLabel(exercise),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${targetLabel(exercise.target)} · ${equipmentLabel(exercise.equipment)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray
                )
                if (popular) {
                    Text(
                        Strings.get(R.string.exercises_popular_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = EvolutionLime
                    )
                }
            }
            if (onToggle != null) {
                IconButton(onClick = onToggle) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircle,
                        contentDescription = if (selected) Strings.get(R.string.remove) else Strings.get(R.string.add),
                        tint = if (selected) EvolutionLime else SteelGray
                    )
                }
            }
        }
    }
}
