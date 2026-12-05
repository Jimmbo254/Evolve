package com.evolve.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal
import java.math.RoundingMode

/** Unidad en la que el usuario ve y captura los pesos. La API siempre trabaja en kg. */
enum class WeightUnit(val symbol: String) {
    KG("kg"),
    LB("lb");

    /** Convierte un valor en kg a esta unidad. */
    fun fromKg(kg: Double): Double = if (this == KG) kg else kg * LB_PER_KG

    /** Convierte un valor capturado en esta unidad a kg (lo que espera la API). */
    fun toKg(value: Double): Double = if (this == KG) value else value / LB_PER_KG

    /** Número sin unidad, con a lo más un decimal: 40 → "40", 88.18 → "88.2". */
    fun number(kg: Double): String = formatWeight(fromKg(kg))

    /** Número con unidad: "40 kg" o "88.2 lb". */
    fun label(kg: Double): String = "${number(kg)} $symbol"

    companion object {
        const val LB_PER_KG = 2.2046226218

        fun fromName(name: String?): WeightUnit = entries.firstOrNull { it.name == name } ?: KG
    }
}

/** Redondea a un decimal y quita el ".0" sobrante. Usa punto decimal en cualquier idioma. */
fun formatWeight(value: Double): String {
    val rounded = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros()
    return rounded.toPlainString()
}

/** Convierte lo que escribe el usuario ("62,5", " 40 ") a número; null si no es válido. */
fun parseWeight(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

/** Tema de la app: seguir al teléfono, o forzar claro u oscuro con el botón. */
enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

/** Preferencias locales del usuario: unidad de peso, tema y recordatorio diario. */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("evolve_settings", Context.MODE_PRIVATE)

    private val _unit = MutableStateFlow(WeightUnit.fromName(prefs.getString(KEY_UNIT, null)))
    val unit: StateFlow<WeightUnit> = _unit.asStateFlow()

    private val _theme = MutableStateFlow(ThemeMode.fromName(prefs.getString(KEY_THEME, null)))
    val theme: StateFlow<ThemeMode> = _theme.asStateFlow()

    fun setTheme(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _theme.value = mode
    }

    private val _reminder = MutableStateFlow(readReminder())
    val reminder: StateFlow<ReminderSettings> = _reminder.asStateFlow()

    fun setUnit(unit: WeightUnit) {
        prefs.edit().putString(KEY_UNIT, unit.name).apply()
        _unit.value = unit
    }

    fun setReminder(settings: ReminderSettings) {
        prefs.edit()
            .putBoolean(KEY_REMINDER_ON, settings.enabled)
            .putInt(KEY_REMINDER_HOUR, settings.hour)
            .putInt(KEY_REMINDER_MINUTE, settings.minute)
            .apply()
        _reminder.value = settings
    }

    private fun readReminder() = ReminderSettings(
        enabled = prefs.getBoolean(KEY_REMINDER_ON, false),
        hour = prefs.getInt(KEY_REMINDER_HOUR, 18),
        minute = prefs.getInt(KEY_REMINDER_MINUTE, 0)
    )

    private companion object {
        const val KEY_UNIT = "weight_unit"
        const val KEY_THEME = "theme_mode"
        const val KEY_REMINDER_ON = "reminder_enabled"
        const val KEY_REMINDER_HOUR = "reminder_hour"
        const val KEY_REMINDER_MINUTE = "reminder_minute"
    }
}

data class ReminderSettings(val enabled: Boolean, val hour: Int, val minute: Int) {
    /** "07:05" */
    val timeText: String get() = String.format(java.util.Locale.ROOT, "%02d:%02d", hour, minute)
}
