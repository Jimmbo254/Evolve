package com.evolve.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.evolve.app.MainActivity
import com.evolve.app.R

/**
 * Punto único para mostrar notificaciones locales y push.
 *
 * Android 8+ obliga a agrupar las notificaciones en canales; la persona puede silenciar
 * cada canal por separado desde los ajustes del teléfono.
 */
object EvolveNotifications {

    /** Recordatorio diario "¿Ya entrenaste hoy?" (lo lanza WorkManager). */
    const val CHANNEL_REMINDERS = "training_reminders"

    /** Avisos durante la rutina: fin del descanso y rutina completada. */
    const val CHANNEL_WORKOUT = "workout_events"

    /** Avisos del gimnasio que llegan por Firebase Cloud Messaging. */
    const val CHANNEL_PUSH = "gym_announcements"

    const val ID_REMINDER = 4101
    const val ID_REST = 4102
    const val ID_WORKOUT_DONE = 4103
    private const val ID_PUSH_BASE = 5000

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    context.getString(R.string.reminder_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = context.getString(R.string.reminder_channel_description) },
                NotificationChannel(
                    CHANNEL_WORKOUT,
                    context.getString(R.string.notif_channel_workout),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = context.getString(R.string.notif_channel_workout_description) },
                NotificationChannel(
                    CHANNEL_PUSH,
                    context.getString(R.string.notif_channel_push),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = context.getString(R.string.notif_channel_push_description) }
            )
        )
    }

    /** En Android 13+ hace falta el permiso POST_NOTIFICATIONS; antes siempre se puede. */
    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** PendingIntent: deja que el sistema abra EVOLVE cuando se toca la notificación. */
    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun show(context: Context, channel: String, id: Int, title: String, text: String) {
        if (!canNotify(context)) return
        createChannels(context)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_evolve)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(
                if (channel == CHANNEL_REMINDERS) NotificationCompat.PRIORITY_DEFAULT
                else NotificationCompat.PRIORITY_HIGH
            )
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // La persona quitó el permiso justo ahora: no se muestra nada.
        }
    }

    fun dailyReminder(context: Context) = show(
        context,
        CHANNEL_REMINDERS,
        ID_REMINDER,
        context.getString(R.string.reminder_title),
        context.getString(R.string.reminder_text)
    )

    fun restFinished(context: Context) = show(
        context,
        CHANNEL_WORKOUT,
        ID_REST,
        context.getString(R.string.notif_rest_title),
        context.getString(R.string.notif_rest_text)
    )

    fun workoutCompleted(context: Context, exercises: Int, sets: Int) = show(
        context,
        CHANNEL_WORKOUT,
        ID_WORKOUT_DONE,
        context.getString(R.string.notif_done_title),
        context.getString(R.string.notif_done_text, exercises, sets)
    )

    /** Cada push usa su propio id para que un aviso nuevo no tape al anterior. */
    fun push(context: Context, title: String, text: String) = show(
        context,
        CHANNEL_PUSH,
        ID_PUSH_BASE + (System.currentTimeMillis() % 1000).toInt(),
        title,
        text
    )
}

/** Lo que el ViewModel del entrenamiento necesita avisar; así no depende de Android. */
interface WorkoutNotifier {
    fun restFinished()
    fun workoutCompleted(exercises: Int, sets: Int)
}

class AndroidWorkoutNotifier(context: Context) : WorkoutNotifier {
    private val appContext = context.applicationContext
    override fun restFinished() = EvolveNotifications.restFinished(appContext)
    override fun workoutCompleted(exercises: Int, sets: Int) =
        EvolveNotifications.workoutCompleted(appContext, exercises, sets)
}
