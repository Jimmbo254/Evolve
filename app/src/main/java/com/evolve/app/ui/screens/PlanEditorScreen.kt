package com.evolve.app.ui.screens

import com.evolve.app.ui.Strings

import com.evolve.app.R

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.api.PlanBody
import com.evolve.app.data.api.PlanDetail
import com.evolve.app.data.api.PlanDayBody
import com.evolve.app.data.api.PlanExerciseBody
import com.evolve.app.ui.components.ErrorBox
import com.evolve.app.ui.components.EvolveCard
import com.evolve.app.ui.components.ExerciseImage
import com.evolve.app.ui.components.ExercisePickerDialog
import com.evolve.app.ui.components.LoadingBox
import com.evolve.app.ui.components.PrimaryButton
import com.evolve.app.ui.components.SectionTitle
import com.evolve.app.ui.components.userMessage
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.ForestCharcoal
import com.evolve.app.ui.theme.ObsidianBlack
import com.evolve.app.ui.theme.SteelGray
import com.evolve.app.ui.weekdayLetter
import com.evolve.app.ui.weekdayName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class PlanDraft(
    val name: String = "",
    val goal: String = "Hipertrofia",
    val days: List<DayDraft> = emptyList()
)

@Serializable
private data class DayDraft(
    val weekday: Int,
    val name: String,
    val exercises: List<ExerciseDraft> = emptyList()
)

@Serializable
private data class ExerciseDraft(
    val exerciseId: String,
    val name: String,
    val imageUrl: String = "",
    val sets: String = "3",
    val reps: String = "10",
    val restSeconds: String = "90"
)

private val draftJson = Json { ignoreUnknownKeys = true }

@Composable
fun PlanEditorScreen(
    repo: EvolveRepository,
    planId: String?,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    // El borrador se guarda como JSON para sobrevivir a la rotación.
    var draftJsonString by rememberSaveable { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loadAttempt by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var pickerWeekday by rememberSaveable { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(planId, loadAttempt) {
        if (draftJsonString != null) {
            loading = false
            return@LaunchedEffect
        }
        if (planId == null) {
            draftJsonString = draftJson.encodeToString(PlanDraft())
            loading = false
        } else {
            loading = true
            loadError = null
            try {
                draftJsonString = draftJson.encodeToString(repo.plan(planId).toDraft())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                loadError = userMessage(e)
            }
            loading = false
        }
    }

    val draft = draftJsonString?.let { draftJson.decodeFromString<PlanDraft>(it) }

    fun update(transform: (PlanDraft) -> PlanDraft) {
        val current = draft ?: return
        draftJsonString = draftJson.encodeToString(transform(current))
    }

    fun toggleDay(weekday: Int) {
        update { current ->
            if (current.days.any { it.weekday == weekday }) {
                current.copy(days = current.days.filterNot { it.weekday == weekday })
            } else {
                current.copy(
                    days = (current.days + DayDraft(weekday, weekdayName(weekday)))
                        .sortedBy { it.weekday }
                )
            }
        }
    }

    fun updateDay(weekday: Int, transform: (DayDraft) -> DayDraft) {
        update { current ->
            current.copy(
                days = current.days.map { if (it.weekday == weekday) transform(it) else it }
            )
        }
    }

    fun updateExercise(weekday: Int, exerciseId: String, transform: (ExerciseDraft) -> ExerciseDraft) {
        updateDay(weekday) { day ->
            day.copy(
                exercises = day.exercises.map {
                    if (it.exerciseId == exerciseId) transform(it) else it
                }
            )
        }
    }

    fun buildBody(): PlanBody? {
        val current = draft ?: return null
        if (current.name.isBlank()) {
            formError = Strings.get(R.string.editor_error_plan_name)
            return null
        }
        if (current.days.isEmpty()) {
            formError = Strings.get(R.string.editor_error_days)
            return null
        }

        val days = mutableListOf<PlanDayBody>()
        for (day in current.days.sortedBy { it.weekday }) {
            if (day.name.isBlank()) {
                formError = Strings.get(R.string.editor_error_day_name, weekdayName(day.weekday))
                return null
            }
            if (day.exercises.isEmpty()) {
                formError = Strings.get(R.string.editor_error_day_exercises, day.name)
                return null
            }
            val exercises = mutableListOf<PlanExerciseBody>()
            for (exercise in day.exercises) {
                val sets = exercise.sets.toIntOrNull()
                if (sets == null || sets !in 1..50) {
                    formError = Strings.get(R.string.editor_error_sets, exercise.name)
                    return null
                }
                val reps = exercise.reps.trim()
                if (reps.isEmpty() || reps.length > 30) {
                    formError = Strings.get(R.string.editor_error_reps, exercise.name)
                    return null
                }
                val restText = exercise.restSeconds.trim()
                val rest = restText.toIntOrNull()
                if (restText.isNotEmpty() && (rest == null || rest !in 0..3600)) {
                    formError = Strings.get(R.string.editor_error_rest, exercise.name)
                    return null
                }
                exercises += PlanExerciseBody(exercise.exerciseId, sets, reps, rest)
            }
            days += PlanDayBody(day.weekday, day.name.trim(), exercises)
        }

        return PlanBody(
            name = current.name.trim(),
            goal = current.goal.trim().ifBlank { "Hipertrofia" },
            days = days
        )
    }

    fun save() {
        formError = null
        val body = buildBody() ?: return
        scope.launch {
            saving = true
            try {
                if (planId == null) repo.createPlan(body) else repo.updatePlan(planId, body)
                onSaved()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                formError = userMessage(e)
            } finally {
                saving = false
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = Strings.get(R.string.back))
            }
            Text(
                if (planId == null) Strings.get(R.string.editor_new) else Strings.get(R.string.editor_edit),
                style = MaterialTheme.typography.titleLarge
            )
        }

        when {
            loading -> LoadingBox()
            loadError != null -> ErrorBox(
                message = loadError!!,
                onRetry = {
                    loadError = null
                    draftJsonString = null
                    loadAttempt++
                }
            )
            draft == null -> LoadingBox()
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f).imePadding(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = draft.name,
                            onValueChange = { value -> update { it.copy(name = value) } },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(Strings.get(R.string.editor_plan_name)) }
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = draft.goal,
                            onValueChange = { value -> update { it.copy(goal = value) } },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(Strings.get(R.string.goal)) }
                        )
                    }

                    item {
                        SectionTitle(Strings.get(R.string.editor_days))
                        // Cada día es un objetivo táctil de 48 dp; en pantallas angostas pasa a dos filas.
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            (1..7).forEach { weekday ->
                                val included = draft.days.any { it.weekday == weekday }
                                val dayName = weekdayName(weekday)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .toggleable(
                                            value = included,
                                            role = Role.Checkbox,
                                            onValueChange = { toggleDay(weekday) }
                                        )
                                        .semantics { contentDescription = dayName }
                                        .padding(5.dp)
                                        .clip(CircleShape)
                                        .background(if (included) EvolutionLime else ForestCharcoal),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        weekdayLetter(weekday),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (included) ObsidianBlack else SteelGray
                                    )
                                }
                            }
                        }
                    }

                    items(draft.days, key = { it.weekday }) { day ->
                        EvolveCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        weekdayName(day.weekday),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        Strings.plural(R.plurals.exercise_count, day.exercises.size, day.exercises.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SteelGray
                                    )
                                }
                                IconButton(onClick = { toggleDay(day.weekday) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = Strings.get(R.string.editor_remove_day),
                                        tint = SteelGray
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = day.name,
                                onValueChange = { value ->
                                    updateDay(day.weekday) { it.copy(name = value) }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(Strings.get(R.string.editor_day_name)) }
                            )

                            day.exercises.forEach { exercise ->
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExerciseImage(imageUrl = exercise.imageUrl, size = 44.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        exercise.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            updateDay(day.weekday) { currentDay ->
                                                currentDay.copy(
                                                    exercises = currentDay.exercises.filterNot {
                                                        it.exerciseId == exercise.exerciseId
                                                    }
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = Strings.get(R.string.editor_remove_exercise),
                                            tint = SteelGray
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = exercise.sets,
                                        onValueChange = { value ->
                                            updateExercise(day.weekday, exercise.exerciseId) {
                                                it.copy(sets = value.filter(Char::isDigit))
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        label = { Text(Strings.get(R.string.editor_sets)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                    OutlinedTextField(
                                        value = exercise.reps,
                                        onValueChange = { value ->
                                            updateExercise(day.weekday, exercise.exerciseId) {
                                                it.copy(reps = value)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        label = { Text(Strings.get(R.string.editor_reps)) }
                                    )
                                    OutlinedTextField(
                                        value = exercise.restSeconds,
                                        onValueChange = { value ->
                                            updateExercise(day.weekday, exercise.exerciseId) {
                                                it.copy(restSeconds = value.filter(Char::isDigit))
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                        label = { Text(Strings.get(R.string.editor_rest)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                    )
                                }
                            }

                            TextButton(onClick = { pickerWeekday = day.weekday }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = EvolutionLime)
                                Spacer(Modifier.width(4.dp))
                                Text(Strings.get(R.string.add_exercise), color = EvolutionLime)
                            }
                        }
                    }

                    item {
                        if (formError != null) {
                            Text(
                                formError!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        PrimaryButton(
                            text = when {
                                saving -> Strings.get(R.string.saving)
                                planId == null -> Strings.get(R.string.editor_create)
                                else -> Strings.get(R.string.save_changes)
                            },
                            onClick = { save() },
                            enabled = !saving
                        )
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    val picker = pickerWeekday
    if (picker != null) {
        ExercisePickerDialog(
            repo = repo,
            title = Strings.get(R.string.editor_picker_title, weekdayName(picker)),
            onDismiss = { pickerWeekday = null },
            onConfirm = { picked ->
                updateDay(picker) { day ->
                    val known = day.exercises.map { it.exerciseId }.toSet()
                    val added = picked
                        .filterNot { it.id in known }
                        .map { ExerciseDraft(it.id, com.evolve.app.ui.exerciseLabel(it), it.imageUrl) }
                    day.copy(exercises = day.exercises + added)
                }
                pickerWeekday = null
            }
        )
    }
}

private fun PlanDetail.toDraft(): PlanDraft = PlanDraft(
    name = name,
    goal = goal.ifBlank { "Hipertrofia" },
    days = days.map { day ->
        DayDraft(
            weekday = day.weekday,
            name = day.name,
            exercises = day.exercises.map { planExercise ->
                ExerciseDraft(
                    exerciseId = planExercise.exercise.id,
                    name = com.evolve.app.ui.exerciseLabel(planExercise.exercise),
                    imageUrl = planExercise.exercise.imageUrl,
                    sets = planExercise.sets.toString(),
                    reps = planExercise.reps,
                    restSeconds = planExercise.restSeconds?.toString() ?: ""
                )
            }
        )
    }
)
