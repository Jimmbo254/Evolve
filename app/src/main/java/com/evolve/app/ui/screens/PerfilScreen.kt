package com.evolve.app.ui.screens

import com.evolve.app.ui.Strings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.evolve.app.data.ReminderSettings
import com.evolve.app.data.SettingsStore
import com.evolve.app.data.WeightUnit
import com.evolve.app.data.parseWeight
import com.evolve.app.reminders.ReminderScheduler
import com.evolve.app.ui.viewmodel.BackupViewModel
import com.evolve.app.work.BackupScheduler
import com.evolve.app.work.BackupStatus
import com.evolve.app.data.ThemeMode
import com.evolve.app.ui.components.ThemeToggle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.evolve.app.ui.LocalWeightUnit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.evolve.app.R
import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.SessionManager
import com.evolve.app.data.api.ProfileUpdateBody
import com.evolve.app.data.api.UserProfile
import com.evolve.app.ui.components.ErrorBox
import com.evolve.app.ui.components.EvolveCard
import com.evolve.app.ui.components.InfoRow
import com.evolve.app.ui.components.LoadingBox
import com.evolve.app.ui.components.PrimaryButton
import com.evolve.app.ui.components.Remote
import com.evolve.app.ui.components.SectionTitle
import com.evolve.app.ui.components.rememberRemote
import com.evolve.app.ui.components.userMessage
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.ObsidianBlack
import com.evolve.app.ui.theme.SteelGray
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun PerfilScreen(
    repo: EvolveRepository,
    session: SessionManager,
    settings: SettingsStore,
    reminders: ReminderScheduler,
    backup: BackupScheduler
) {
    val unit = LocalWeightUnit.current
    val (state, retry) = rememberRemote(Unit) { repo.profile() }
    var editing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var showPolicy by remember { mutableStateOf<PolicyTab?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    showPolicy?.let { tab ->
        PrivacyPolicyScreen(onBack = { showPolicy = null }, initialTab = tab)
        return
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { if (!deleting) confirmDelete = false },
            title = { Text(Strings.get(R.string.delete_account_title)) },
            text = { Text(Strings.get(R.string.delete_account_text)) },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        scope.launch {
                            deleting = true
                            deleteError = null
                            try {
                                session.deleteAccount()
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Throwable) {
                                deleteError = userMessage(e)
                                confirmDelete = false
                            } finally {
                                deleting = false
                            }
                        }
                    }
                ) {
                    Text(
                        Strings.get(if (deleting) R.string.deleting else R.string.delete_account_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(enabled = !deleting, onClick = { confirmDelete = false }) {
                    Text(Strings.get(R.string.cancel), color = SteelGray)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(Strings.get(R.string.tab_profile), style = MaterialTheme.typography.headlineLarge)

        when (state) {
            is Remote.Loading -> LoadingBox()
            is Remote.Error -> ErrorBox(state.message, retry)
            is Remote.Ready -> {
                val user = state.value

                EvolveCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(ObsidianBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(R.drawable.logo_evolve_icon),
                                contentDescription = null,
                                modifier = Modifier.size(56.dp)
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(
                                user.name.ifBlank { Strings.get(R.string.profile_no_name) }.uppercase(),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                user.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelGray
                            )
                            Text(
                                user.level ?: Strings.get(R.string.profile_no_level),
                                style = MaterialTheme.typography.labelMedium,
                                color = EvolutionLime
                            )
                        }
                    }
                }

                SectionTitle(Strings.get(R.string.profile_physical))
                if (editing) {
                    ProfileForm(
                        user = user,
                        unit = unit,
                        saving = saving,
                        error = saveError,
                        onCancel = {
                            editing = false
                            saveError = null
                        },
                        onSave = { body ->
                            scope.launch {
                                saving = true
                                saveError = null
                                try {
                                    repo.updateProfile(body)
                                    editing = false
                                    retry()
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Throwable) {
                                    saveError = userMessage(e)
                                } finally {
                                    saving = false
                                }
                            }
                        }
                    )
                } else {
                    EvolveCard {
                        InfoRow(Strings.get(R.string.profile_weight), user.weightKg?.let { unit.label(it) } ?: "—")
                        InfoRow(Strings.get(R.string.profile_height), user.heightCm?.let { Strings.get(R.string.cm_value, it) } ?: "—")
                        InfoRow(Strings.get(R.string.goal), user.goal ?: "—")
                        InfoRow(Strings.get(R.string.level), user.level ?: "—")
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { editing = true },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(Strings.get(R.string.profile_edit), color = EvolutionLime)
                        }
                    }
                }

                SectionTitle(Strings.get(R.string.profile_units))
                UnitSelector(unit = unit, onSelect = settings::setUnit)

                SectionTitle(Strings.get(R.string.theme_section))
                ThemeCard(settings)

                SectionTitle(Strings.get(R.string.reminder_section))
                ReminderCard(settings = settings, reminders = reminders)

                SectionTitle(Strings.get(R.string.backup_section))
                BackupCard(backup)

                SectionTitle(Strings.get(R.string.profile_account))
                EvolveCard {
                    InfoRow(Strings.get(R.string.profile_version), com.evolve.app.BuildConfig.VERSION_NAME)
                    TextButton(onClick = { scope.launch { session.logout() } }) {
                        Text(Strings.get(R.string.profile_logout), color = MaterialTheme.colorScheme.error)
                    }
                    user.privacyAcceptedAt?.let {
                        InfoRow(Strings.get(R.string.profile_privacy_accepted), it.take(10))
                    }
                    TextButton(onClick = { showPolicy = PolicyTab.PRIVACY }) {
                        Text(Strings.get(R.string.link_privacy_policy), color = EvolutionLime, textDecoration = TextDecoration.Underline)
                    }
                    TextButton(onClick = { showPolicy = PolicyTab.SECURITY }) {
                        Text(Strings.get(R.string.link_security_policies), color = EvolutionLime, textDecoration = TextDecoration.Underline)
                    }
                    TextButton(onClick = { confirmDelete = true }) {
                        Text(Strings.get(R.string.profile_delete_account), color = MaterialTheme.colorScheme.error)
                    }
                    deleteError?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ProfileForm(
    user: UserProfile,
    unit: WeightUnit,
    saving: Boolean,
    error: String?,
    onCancel: () -> Unit,
    onSave: (ProfileUpdateBody) -> Unit
) {
    var weight by remember(user, unit) { mutableStateOf(user.weightKg?.let { unit.number(it) } ?: "") }
    var height by remember(user) { mutableStateOf(user.heightCm?.toString() ?: "") }
    var goal by remember(user) { mutableStateOf(user.goal ?: "") }
    var level by remember(user) { mutableStateOf(user.level ?: "") }
    var problem by remember { mutableStateOf<String?>(null) }

    fun save() {
        val weightKg = if (weight.isBlank()) null else parseWeight(weight)?.let { unit.toKg(it) }
        val heightCm = if (height.isBlank()) null else height.toIntOrNull()
        if (weight.isNotBlank() && (weightKg == null || weightKg !in 1.0..500.0)) {
            problem = Strings.get(R.string.profile_weight_invalid_unit, unit.number(1.0), unit.number(500.0), unit.symbol)
            return
        }
        if (height.isNotBlank() && (heightCm == null || heightCm !in 50..300)) {
            problem = Strings.get(R.string.profile_height_invalid)
            return
        }
        problem = null
        onSave(
            ProfileUpdateBody(
                weightKg = weightKg,
                heightCm = heightCm,
                goal = goal.trim().ifBlank { null },
                level = level.trim().ifBlank { null }
            )
        )
    }

    EvolveCard {
        OutlinedTextField(
            value = weight,
            onValueChange = { weight = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(Strings.get(R.string.profile_weight_label_unit, unit.symbol)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = height,
            onValueChange = { height = it.filter(Char::isDigit) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(Strings.get(R.string.profile_height_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.height(8.dp))
        Spacer(Modifier.height(4.dp))
        ChoiceChips(
            title = Strings.get(R.string.goal),
            options = listOf(
                Strings.get(R.string.goal_strength),
                Strings.get(R.string.goal_hypertrophy),
                Strings.get(R.string.goal_endurance)
            ),
            selected = goal,
            onSelect = { goal = it }
        )
        Spacer(Modifier.height(4.dp))
        ChoiceChips(
            title = Strings.get(R.string.level),
            options = listOf(
                Strings.get(R.string.level_beginner),
                Strings.get(R.string.level_intermediate),
                Strings.get(R.string.level_advanced)
            ),
            selected = level,
            onSelect = { level = it }
        )

        val message = problem ?: error
        if (message != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = if (saving) Strings.get(R.string.saving) else Strings.get(R.string.save_changes),
            onClick = { save() },
            enabled = !saving
        )
        TextButton(onClick = onCancel, enabled = !saving, modifier = Modifier.align(Alignment.End)) {
            Text(Strings.get(R.string.cancel), color = SteelGray)
        }
    }
}

/** Opciones de una sola elección (objetivo, nivel). Tocar la opción elegida la quita. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceChips(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Text(title, style = MaterialTheme.typography.labelMedium, color = SteelGray)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val isSelected = option.equals(selected.trim(), ignoreCase = true)
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(if (isSelected) "" else option) },
                label = { Text(option) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EvolutionLime,
                    selectedLabelColor = ObsidianBlack
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitSelector(unit: WeightUnit, onSelect: (WeightUnit) -> Unit) {
    EvolveCard {
        val options = listOf(
            WeightUnit.KG to Strings.get(R.string.profile_kilograms),
            WeightUnit.LB to Strings.get(R.string.profile_pounds)
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, (option, label) ->
                SegmentedButton(
                    selected = unit == option,
                    onClick = { onSelect(option) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = EvolutionLime,
                        activeContentColor = ObsidianBlack
                    )
                ) { Text(label) }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            Strings.get(R.string.profile_units_hint),
            style = MaterialTheme.typography.bodySmall,
            color = SteelGray
        )
    }
}

/** Interruptor y hora del recordatorio diario. Pide permiso de notificaciones en Android 13+. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderCard(settings: SettingsStore, reminders: ReminderScheduler) {
    val context = LocalContext.current
    val reminder by settings.reminder.collectAsState()
    var pickingTime by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }

    fun apply(value: ReminderSettings) {
        settings.setReminder(value)
        if (value.enabled) reminders.schedule(value.hour, value.minute) else reminders.cancel()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        denied = !granted
        if (granted) apply(reminder.copy(enabled = true))
    }

    fun enable() {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            denied = false
            apply(reminder.copy(enabled = true))
        }
    }

    EvolveCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Strings.get(R.string.reminder_daily), style = MaterialTheme.typography.titleMedium)
                Text(
                    Strings.get(R.string.reminder_at, reminder.timeText),
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray
                )
            }
            Switch(
                checked = reminder.enabled,
                onCheckedChange = { on -> if (on) enable() else apply(reminder.copy(enabled = false)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = EvolutionLime
                )
            )
        }
        TextButton(onClick = { pickingTime = true }) {
            Text(Strings.get(R.string.reminder_change_time), color = EvolutionLime)
        }
        if (denied) {
            Text(
                Strings.get(R.string.reminder_permission_denied),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }

    if (pickingTime) {
        val timeState = rememberTimePickerState(
            initialHour = reminder.hour,
            initialMinute = reminder.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            title = { Text(Strings.get(R.string.reminder_pick_title)) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    apply(reminder.copy(hour = timeState.hour, minute = timeState.minute))
                    pickingTime = false
                }) { Text(Strings.get(R.string.ok), color = EvolutionLime) }
            },
            dismissButton = {
                TextButton(onClick = { pickingTime = false }) {
                    Text(Strings.get(R.string.cancel), color = SteelGray)
                }
            }
        )
    }
}

/**
 * Respaldo del progreso con WorkManager. Muestra en vivo si la tarea está en cola, corriendo
 * o terminada. Con "Solo mientras está cargando" queda EN COLA hasta conectar el cargador.
 */
@Composable
private fun BackupCard(backup: BackupScheduler) {
    val vm: BackupViewModel = viewModel(factory = BackupViewModel.factory(backup))
    val ui by vm.state.collectAsState()

    EvolveCard {
        Text(Strings.get(R.string.backup_title), style = MaterialTheme.typography.titleMedium)
        Text(
            Strings.get(R.string.backup_text),
            style = MaterialTheme.typography.bodySmall,
            color = SteelGray
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Strings.get(R.string.backup_charging),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = ui.requiresCharging,
                onCheckedChange = vm::setRequiresCharging,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = EvolutionLime
                )
            )
        }
        Text(
            when (ui.status) {
                BackupStatus.NONE -> Strings.get(R.string.backup_status_none)
                BackupStatus.QUEUED -> Strings.get(
                    if (ui.requiresCharging) R.string.backup_status_queued_charging else R.string.backup_status_queued
                )
                BackupStatus.RUNNING -> Strings.get(R.string.backup_status_running)
                BackupStatus.DONE -> Strings.get(R.string.backup_status_done)
                BackupStatus.FAILED -> Strings.get(R.string.backup_status_failed)
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (ui.status == BackupStatus.FAILED) MaterialTheme.colorScheme.error else EvolutionLime
        )
        ui.lastBackupAt?.let { millis ->
            val text = java.time.Instant.ofEpochMilli(millis)
                .atZone(java.time.ZoneId.systemDefault())
                .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
            Text(
                Strings.get(R.string.backup_last, text),
                style = MaterialTheme.typography.bodySmall,
                color = SteelGray
            )
        }
        TextButton(
            onClick = vm::backupNow,
            enabled = ui.status != BackupStatus.RUNNING
        ) {
            Text(Strings.get(R.string.backup_now), color = EvolutionLime)
        }
    }
}

/** Botón animado para cambiar entre tema claro y oscuro. La elección se guarda. */
@Composable
private fun ThemeCard(settings: SettingsStore) {
    val mode by settings.theme.collectAsState()
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    EvolveCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    Strings.get(if (dark) R.string.theme_dark else R.string.theme_light),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    Strings.get(R.string.theme_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray
                )
            }
            ThemeToggle(
                dark = dark,
                onToggle = { on -> settings.setTheme(if (on) ThemeMode.DARK else ThemeMode.LIGHT) }
            )
        }
    }
}
