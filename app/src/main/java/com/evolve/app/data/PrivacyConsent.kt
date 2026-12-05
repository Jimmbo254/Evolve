package com.evolve.app.data

import android.content.Context

/**
 * Versión de la política de privacidad incluida en la app (fecha de su última actualización).
 * Cubre la política de privacidad y las políticas de seguridad.
 * Al cambiar el texto de `ui/screens/PrivacyPolicyScreen.kt` (y `docs/privacidad.html`),
 * sube esta versión: todos los usuarios tendrán que aceptarla de nuevo.
 */
const val PRIVACY_POLICY_VERSION = "2026-12-02"

/**
 * Copia local de la aceptación, por correo. Sirve de respaldo mientras el servidor no la registre
 * (p. ej. backend sin desplegar o sin red): el usuario no tiene que aceptar dos veces y la app
 * reintenta enviarla al servidor en el siguiente inicio.
 */
class ConsentStore(context: Context) {
    private val prefs = context.getSharedPreferences("evolve_legal", Context.MODE_PRIVATE)

    fun hasAccepted(email: String, version: String): Boolean =
        prefs.getString(key(email), null) == version

    fun markAccepted(email: String, version: String) {
        prefs.edit().putString(key(email), version).apply()
    }

    private fun key(email: String) = "privacy:" + email.trim().lowercase()
}
