package com.evolve.app.ui.screens

import com.evolve.app.ui.Strings

import com.evolve.app.R

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evolve.app.data.RecordPeriod
import com.evolve.app.data.filterRecords
import com.evolve.app.ui.LocalWeightUnit
import com.evolve.app.ui.viewmodel.ProgresoViewModel
import java.time.Instant
import java.time.ZoneOffset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.evolve.app.data.EvolveRepository
import com.evolve.app.ui.components.EmptyMessage
import com.evolve.app.ui.components.ErrorBox
import com.evolve.app.ui.components.EvolveCard
import com.evolve.app.ui.components.LoadingBox
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.components.SectionTitle
import com.evolve.app.ui.components.StatCard
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.ForestCharcoal
import com.evolve.app.ui.theme.ObsidianBlack
import com.evolve.app.ui.theme.PerformanceCoral
import com.evolve.app.ui.theme.SteelGray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgresoScreen(repo: EvolveRepository, version: Int = 0) {
    val vm: ProgresoViewModel = viewModel(factory = ProgresoViewModel.factory(repo))
    LaunchedEffect(version) { vm.ensureLoaded(version) }
    val state by vm.state.collectAsState()
    val period by vm.period.collectAsState()
    val unit = LocalWeightUnit.current
    var pickingRange by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(Strings.get(R.string.progress_title), style = MaterialTheme.typography.headlineLarge)

        when (val current = state) {
            is Remote.Loading -> LoadingBox()
            is Remote.Error -> ErrorBox(current.message, vm::reload)
            is Remote.Ready -> {
                Text(
                    Strings.get(R.string.progress_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SteelGray
                )
                val data = current.value

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        Strings.get(R.string.progress_streak),
                        Strings.plural(R.plurals.day_count, data.summary.streakDays, data.summary.streakDays),
                        Modifier.weight(1f),
                        EvolutionLime
                    )
                    StatCard(
                        Strings.get(R.string.progress_workouts),
                        "${data.summary.workoutsThisWeek}",
                        Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        Strings.get(R.string.progress_volume),
                        Strings.get(
                            R.string.weight_value,
                            String.format(java.util.Locale.getDefault(), "%,d", Math.round(unit.fromKg(data.summary.weeklyVolumeKg.toDouble()))),
                            unit.symbol
                        ),
                        Modifier.weight(1f)
                    )
                    StatCard(
                        Strings.get(R.string.progress_prs),
                        "${data.summary.newPrs}",
                        Modifier.weight(1f),
                        PerformanceCoral
                    )
                }

                SectionTitle(Strings.get(R.string.progress_volume_day))
                EvolveCard {
                    if (data.volume.isEmpty()) {
                        EmptyMessage(Strings.get(R.string.progress_empty_sets))
                    } else {
                        val max = (data.volume.maxOfOrNull { it.kg } ?: 0).coerceAtLeast(1)
                        val emptyBar = ObsidianBlack
                        val fullBar = EvolutionLime
                        val chartDescription = Strings.get(
                            R.string.progress_chart_description,
                            data.volume.joinToString("; ") { "${it.label}: ${unit.label(it.kg.toDouble())}" }
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .semantics { contentDescription = chartDescription }
                        ) {
                            val barWidth = size.width / (data.volume.size * 2f)
                            data.volume.forEachIndexed { i, day ->
                                val h = size.height *
                                    (day.kg / max.toFloat()).coerceAtLeast(0.03f)
                                val x = barWidth * (i * 2 + 0.5f)
                                drawRoundRect(
                                    color = if (day.kg == 0) emptyBar else fullBar,
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(barWidth, h),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            data.volume.forEach {
                                Text(
                                    it.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SteelGray
                                )
                            }
                        }
                    }
                }

                SectionTitle(Strings.get(R.string.progress_records))
                PeriodChips(
                    period = period,
                    onSelect = vm::selectPeriod,
                    onPickRange = { pickingRange = true }
                )
                val records = filterRecords(data.records, period)
                if (data.records.isEmpty()) {
                    EmptyMessage(Strings.get(R.string.progress_empty_records))
                } else if (records.isEmpty()) {
                    EmptyMessage(Strings.get(R.string.progress_empty_period))
                } else {
                    records.forEachIndexed { index, record ->
                        EvolveCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        com.evolve.app.ui.exerciseLabel(record.exerciseId, record.exerciseName),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        record.date,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelGray
                                    )
                                }
                                Text(
                                    Strings.get(R.string.weight_reps_unit, unit.number(record.weightKg), unit.symbol, record.reps),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (index == 0) PerformanceCoral else EvolutionLime
                                )
                            }
                        }
                    }
                }

                SectionTitle(Strings.get(R.string.progress_history))
                if (data.history.isEmpty()) {
                    EmptyMessage(Strings.get(R.string.progress_empty_history))
                } else {
                    EvolveCard {
                        data.history.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    item.startedAt.take(10),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    if (item.finishedAt == null) {
                                        Strings.get(R.string.history_in_progress)
                                    } else {
                                        Strings.get(R.string.history_line, item.setCount, unit.label(item.volumeKg))
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (item.finishedAt == null) EvolutionLime else SteelGray
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (pickingRange) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { pickingRange = false },
            confirmButton = {
                TextButton(
                    enabled = pickerState.selectedStartDateMillis != null,
                    onClick = {
                        val start = pickerState.selectedStartDateMillis
                        val end = pickerState.selectedEndDateMillis ?: start
                        if (start != null && end != null) {
                            vm.selectPeriod(RecordPeriod.Range(start.toLocalDate(), end.toLocalDate()))
                        }
                        pickingRange = false
                    }
                ) { Text(Strings.get(R.string.period_apply), color = EvolutionLime) }
            },
            dismissButton = {
                TextButton(onClick = { pickingRange = false }) {
                    Text(Strings.get(R.string.cancel), color = SteelGray)
                }
            },
            colors = DatePickerDefaults.colors(containerColor = ForestCharcoal)
        ) {
            DateRangePicker(
                state = pickerState,
                title = {
                    Text(
                        Strings.get(R.string.period_pick_title),
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp)
                    )
                },
                modifier = Modifier.height(480.dp)
            )
        }
    }
}

/** El DateRangePicker entrega medianoche UTC del día elegido. */
private fun Long.toLocalDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodChips(
    period: RecordPeriod,
    onSelect: (RecordPeriod) -> Unit,
    onPickRange: () -> Unit
) {
    val colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = EvolutionLime,
        selectedLabelColor = ObsidianBlack
    )
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = period == RecordPeriod.All,
            onClick = { onSelect(RecordPeriod.All) },
            label = { Text(Strings.get(R.string.period_all)) },
            colors = colors
        )
        FilterChip(
            selected = period == RecordPeriod.LastDays(7),
            onClick = { onSelect(RecordPeriod.LastDays(7)) },
            label = { Text(Strings.get(R.string.period_7)) },
            colors = colors
        )
        FilterChip(
            selected = period == RecordPeriod.LastDays(30),
            onClick = { onSelect(RecordPeriod.LastDays(30)) },
            label = { Text(Strings.get(R.string.period_30)) },
            colors = colors
        )
        FilterChip(
            selected = period is RecordPeriod.Range,
            onClick = onPickRange,
            label = {
                Text(
                    (period as? RecordPeriod.Range)
                        ?.let { Strings.get(R.string.period_range, it.from.toString(), it.to.toString()) }
                        ?: Strings.get(R.string.period_custom)
                )
            },
            colors = colors
        )
    }
}
