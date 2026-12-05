package com.evolve.app.push

import android.util.Log
import com.evolve.app.R
import com.evolve.app.notifications.EvolveNotifications
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Recibe las notificaciones push de Firebase Cloud Messaging (FCM).
 *
 * - Si la app está cerrada o en segundo plano y el mensaje trae "notification", Android lo
 *   muestra solo, usando el canal e ícono definidos en el Manifest.
 * - Si la app está abierta, o el mensaje solo trae "data", llega aquí y lo mostramos nosotros.
 */
class EvolveMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return
        EvolveNotifications.push(this, title, body)
    }

    /** El token es la "dirección" de este teléfono en FCM; cambia al reinstalar la app. */
    override fun onNewToken(token: String) {
        Log.d(TAG, "Nuevo token FCM: $token")
        PushSetup.saveToken(this, token)
    }

    companion object {
        const val TAG = "EVOLVE_FCM"
    }
}

/** Alta del teléfono en FCM: tema general del gimnasio y token para pruebas. */
object PushSetup {

    /** Todos los teléfonos con EVOLVE escuchan este tema; desde Firebase se manda a "avisos". */
    const val TOPIC_ALL = "avisos"

    private const val PREFS = "evolve_push"
    private const val KEY_TOKEN = "fcm_token"

    fun start(context: android.content.Context) {
        val messaging = try {
            FirebaseMessaging.getInstance()
        } catch (e: IllegalStateException) {
            // Sin google-services.json Firebase no arranca; la app sigue funcionando sin push.
            Log.w(EvolveMessagingService.TAG, "Firebase no está configurado", e)
            return
        }
        messaging.subscribeToTopic(TOPIC_ALL)
        messaging.token.addOnSuccessListener { token ->
            Log.d(EvolveMessagingService.TAG, "Token FCM: $token")
            saveToken(context, token)
        }
    }

    fun saveToken(context: android.content.Context, token: String) {
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .edit().putString(KEY_TOKEN, token).apply()
    }

    fun token(context: android.content.Context): String? =
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getString(KEY_TOKEN, null)
}
