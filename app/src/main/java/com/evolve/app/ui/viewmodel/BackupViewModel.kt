package com.evolve.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.evolve.app.work.BackupScheduler
import com.evolve.app.work.BackupStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class BackupUiState(
    val status: BackupStatus = BackupStatus.NONE,
    val requiresCharging: Boolean = false,
    val lastBackupAt: Long? = null
)

/** Tarjeta "Respaldo en segundo plano" de Perfil: estado en vivo de WorkManager. */
class BackupViewModel(private val backup: BackupScheduler) : ViewModel() {

    val state: StateFlow<BackupUiState> = combine(
        backup.status,
        backup.requiresCharging,
        backup.lastBackupAt
    ) { status, charging, last -> BackupUiState(status, charging, last) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            BackupUiState(requiresCharging = backup.requiresCharging.value, lastBackupAt = backup.lastBackupAt.value)
        )

    fun backupNow() = backup.runNow()

    fun setRequiresCharging(value: Boolean) = backup.setRequiresCharging(value)

    companion object {
        fun factory(backup: BackupScheduler) = viewModelFactory {
            initializer { BackupViewModel(backup) }
        }
    }
}
