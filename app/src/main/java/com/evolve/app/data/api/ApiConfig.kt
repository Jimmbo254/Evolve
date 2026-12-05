package com.evolve.app.data.api

import kotlinx.serialization.json.Json

/** Configuración única de JSON: tolera campos nuevos y no envía nulos en los cuerpos. */
internal val AppJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

// La política se muestra dentro de la app (PrivacyPolicyScreen). La versión web de docs/
// solo hace falta para la ficha de Google Play.
// TODO: reemplazar por el correo real (también en docs/privacidad.html y docs/eliminar-cuenta.html).
const val CONTACT_EMAIL = "CORREO_DE_CONTACTO"

const val DELETE_ACCOUNT_URL = "https://jimmbo254.github.io/Evolve/eliminar-cuenta.html"

const val API_BASE_URL = "https://back-evolve-yn3t.onrender.com/api/v1/"
