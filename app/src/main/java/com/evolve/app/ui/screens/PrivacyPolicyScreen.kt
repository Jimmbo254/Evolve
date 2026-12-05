package com.evolve.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.evolve.app.R
import com.evolve.app.data.SessionManager
import com.evolve.app.data.api.CONTACT_EMAIL
import com.evolve.app.ui.Strings
import com.evolve.app.ui.components.EvolveCard
import com.evolve.app.ui.components.PolicyLinkText
import com.evolve.app.ui.components.PrimaryButton
import com.evolve.app.ui.components.TextLink
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.SteelGray
import kotlinx.coroutines.launch

private class PolicySection(val title: String, val paragraphs: List<String>)

/** Pestañas de la pantalla de políticas. */
enum class PolicyTab { PRIVACY, SECURITY }

/**
 * Texto de la política. Debe coincidir con `docs/privacidad.html` (la URL pública que pide Google Play).
 * Si cambia, sube `PRIVACY_POLICY_VERSION` para que los usuarios la acepten de nuevo.
 */
private val policySections = listOf(
    PolicySection(
        "Datos que recopilamos",
        listOf(
            "• Nombre y correo electrónico: para crear tu cuenta e iniciar sesión.",
            "• Contraseña: para autenticarte. Se envía por conexión cifrada (HTTPS) y no se guarda en tu teléfono.",
            "• Peso, estatura, objetivo y nivel (opcionales): dan contexto a tu entrenamiento. Son datos de salud y condición física que tú decides capturar.",
            "• Planes, entrenamientos, series, repeticiones y pesos: para mostrar tu rutina y tu progreso (rachas, volumen y récords personales).",
            "• Zona horaria: para saber qué día de tu plan te toca.",
            "• Aceptación de esta política: guardamos la versión que aceptaste y la fecha, como constancia de tu consentimiento.",
            "No usamos publicidad, no vendemos tus datos, no usamos herramientas de análisis ni de seguimiento de terceros, y no accedemos a tu ubicación, contactos, cámara ni archivos."
        )
    ),
    PolicySection(
        "Cómo se protegen",
        listOf("Las medidas técnicas que protegen estos datos (cifrado, contraseñas, sesiones y borrado) se explican en la pestaña Seguridad de esta misma pantalla.")
    ),
    PolicySection(
        "Con quién se comparten",
        listOf(
            "Tus datos se guardan en nuestro servidor, alojado en Render. Los correos de confirmación de cuenta y de recuperación de contraseña se envían a través de Resend, que solo recibe tu correo electrónico para entregarlos. No compartimos tus datos con nadie más, salvo que la ley lo exija.",
            "Las imágenes y animaciones de ejercicios provienen de un catálogo con atribución a Gym Visual."
        )
    ),
    PolicySection(
        "Cuánto tiempo se conservan",
        listOf("Mientras tu cuenta exista. Al eliminarla, se borran de forma permanente tu cuenta, tus planes, tus entrenamientos y tu progreso.")
    ),
    PolicySection(
        "Tus derechos y cómo eliminar tu cuenta",
        listOf("Puedes ver y editar tus datos en la pestaña Perfil. Para eliminar tu cuenta y todos tus datos, usa Perfil → Eliminar cuenta.")
    ),
    PolicySection(
        "Menores de edad",
        listOf("EVOLVE no está dirigida a menores de 13 años y no recopilamos datos de ellos de forma intencional.")
    ),
    PolicySection(
        "Cambios a esta política",
        listOf("Si la política cambia, la app te mostrará la nueva versión y te pedirá aceptarla para seguir usándola.")
    ),
    PolicySection(
        "Contacto",
        listOf("Para dudas sobre privacidad o para solicitar el borrado de tus datos: $CONTACT_EMAIL")
    )
)

/**
 * Políticas de seguridad: solo describe medidas que la app y el backend aplican de verdad
 * (ver AndroidManifest, network_security_config, TokenStore, AppContainer y GUIA-API-EVOLVE.md).
 * Forman parte de la versión `PRIVACY_POLICY_VERSION`: si cambian, súbela.
 */
private val securitySections = listOf(
    PolicySection(
        "Conexión cifrada",
        listOf(
            "• La app solo se comunica con el servidor por HTTPS: tus datos viajan cifrados.",
            "• Las conexiones sin cifrar (HTTP) están bloqueadas en la configuración de la app, así que no pueden usarse ni por error."
        )
    ),
    PolicySection(
        "Contraseñas",
        listOf(
            "• Tu contraseña debe tener al menos 8 caracteres.",
            "• En el servidor se guarda transformada con scrypt (un algoritmo de hash): nunca se guarda tal como la escribes y nadie puede leerla.",
            "• La app no guarda tu contraseña en el teléfono."
        )
    ),
    PolicySection(
        "Sesiones e inicio de sesión",
        listOf(
            "• Al iniciar sesión recibes dos llaves: una de acceso que vence a los 15 minutos y una de renovación que dura 30 días.",
            "• La llave de renovación sirve una sola vez y se cambia por una nueva en cada uso. En el servidor solo se guarda su hash.",
            "• Si alguien intenta usar una llave que ya se usó, el servidor lo toma como posible robo y cierra tu sesión en todos los dispositivos.",
            "• En el teléfono, estas llaves se guardan cifradas con el Keystore de Android."
        )
    ),
    PolicySection(
        "Confirmación de correo y recuperación de contraseña",
        listOf(
            "• Tu cuenta solo se crea cuando confirmas tu correo. El enlace de confirmación vence en 24 horas y sirve una sola vez.",
            "• El enlace para restablecer la contraseña vence en 30 minutos y sirve una sola vez; pedir otro anula los anteriores.",
            "• Al cambiar tu contraseña se cierran todas tus sesiones abiertas, en todos los dispositivos.",
            "• Al pedir un enlace, la app no revela si un correo está registrado o no."
        )
    ),
    PolicySection(
        "Protección contra intentos repetidos",
        listOf("El servidor limita los intentos de registro, inicio de sesión y recuperación de contraseña a 10 cada 15 minutos por conexión, para frenar a quien intente adivinar contraseñas.")
    ),
    PolicySection(
        "Datos guardados en tu teléfono",
        listOf(
            "• La app no participa en los respaldos ni en la transferencia de datos del sistema: nada se copia a la nube de Google ni a otro teléfono.",
            "• La copia para usar la app sin conexión y tus notas de entrenamiento se guardan en el almacenamiento privado de la app, que otras apps no pueden leer.",
            "• Al cerrar sesión o eliminar tu cuenta se borran del teléfono tus llaves de sesión, la copia sin conexión, tus notas y tus recordatorios. Si inicias sesión con otra cuenta, no se mezclan los datos."
        )
    ),
    PolicySection(
        "Permisos de la app",
        listOf("EVOLVE solo pide los permisos que necesita: Internet (para hablar con el servidor), notificaciones y reinicio del teléfono (para tus recordatorios de entrenamiento). No usa ubicación, cámara, micrófono, contactos ni archivos.")
    ),
    PolicySection(
        "Control de tu cuenta",
        listOf(
            "• Puedes cerrar sesión en cualquier momento desde Perfil.",
            "• Desde Perfil → Eliminar cuenta borras de forma permanente tu cuenta y todos tus datos del servidor."
        )
    ),
    PolicySection(
        "Reportar un problema de seguridad",
        listOf("Si notas algo raro en tu cuenta o encuentras una falla de seguridad, escríbenos a $CONTACT_EMAIL.")
    )
)

@Composable
private fun PolicyFrame(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun PolicyTabs(selected: PolicyTab, onSelect: (PolicyTab) -> Unit) {
    TabRow(
        selectedTabIndex = selected.ordinal,
        containerColor = Color.Transparent,
        contentColor = EvolutionLime
    ) {
        PolicyTab.entries.forEach { tab ->
            Tab(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                selectedContentColor = EvolutionLime,
                unselectedContentColor = SteelGray,
                text = {
                    Text(
                        Strings.get(if (tab == PolicyTab.PRIVACY) R.string.policy_tab_privacy else R.string.policy_tab_security),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            )
        }
    }
}

@Composable
private fun PolicyBody(tab: PolicyTab) {
    val sections = if (tab == PolicyTab.PRIVACY) policySections else securitySections
    Text(
        Strings.get(if (tab == PolicyTab.PRIVACY) R.string.privacy_intro else R.string.security_intro),
        style = MaterialTheme.typography.bodyMedium
    )
    // Índice: el listado de lo que contiene la política.
    EvolveCard {
        Text(Strings.get(R.string.policy_contents), style = MaterialTheme.typography.titleSmall, color = SteelGray)
        Spacer(Modifier.height(4.dp))
        sections.forEachIndexed { i, section ->
            Text("${i + 1}. ${section.title}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
        }
    }
    sections.forEachIndexed { i, section ->
        EvolveCard {
            Text("${i + 1}. ${section.title}", style = MaterialTheme.typography.titleMedium, color = EvolutionLime)
            Spacer(Modifier.height(6.dp))
            section.paragraphs.forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp))
            }
        }
    }
}

/** Solo lectura: se abre desde los enlaces del registro, del inicio de sesión y de Perfil. */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit, initialTab: PolicyTab = PolicyTab.PRIVACY) {
    BackHandler(onBack = onBack)
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    PolicyFrame {
        IconButton(onClick = onBack) {
            Icon(Icons.Rounded.ArrowBack, contentDescription = Strings.get(R.string.back))
        }
        Text(Strings.get(R.string.privacy_title), style = MaterialTheme.typography.headlineMedium)
        Text(Strings.get(R.string.privacy_updated), style = MaterialTheme.typography.labelMedium, color = SteelGray)
        PolicyTabs(tab) { tab = it }
        PolicyBody(tab)
        PrimaryButton(text = Strings.get(R.string.back), onClick = onBack)
    }
}

/**
 * Bloquea la app hasta que el usuario acepte la versión vigente, o cierre sesión.
 * «Acepto» se habilita cuando ya abrió las dos pestañas, para que la aceptación sea informada.
 */
@Composable
fun PrivacyConsentScreen(session: SessionManager) {
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(PolicyTab.PRIVACY) }
    var seenSecurity by rememberSaveable { mutableStateOf(false) }
    fun select(t: PolicyTab) {
        tab = t
        if (t == PolicyTab.SECURITY) seenSecurity = true
    }

    PolicyFrame {
        Spacer(Modifier.height(16.dp))
        Text(Strings.get(R.string.privacy_consent_title), style = MaterialTheme.typography.headlineMedium)
        PolicyLinkText(
            text = Strings.get(R.string.privacy_consent_text, Strings.get(R.string.link_privacy_policy), Strings.get(R.string.link_security_policies)),
            links = listOf(
                TextLink(Strings.get(R.string.link_privacy_policy)) { select(PolicyTab.PRIVACY) },
                TextLink(Strings.get(R.string.link_security_policies)) { select(PolicyTab.SECURITY) }
            ),
            color = SteelGray
        )
        Text(Strings.get(R.string.privacy_updated), style = MaterialTheme.typography.labelMedium, color = SteelGray)
        PolicyTabs(tab, ::select)
        PolicyBody(tab)
        if (!seenSecurity) {
            TextButton(onClick = { select(PolicyTab.SECURITY) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(Strings.get(R.string.privacy_consent_read_security), color = EvolutionLime)
            }
        }
        PrimaryButton(
            text = if (working) Strings.get(R.string.saving) else Strings.get(R.string.privacy_accept),
            enabled = !working && seenSecurity,
            onClick = {
                scope.launch {
                    working = true
                    try {
                        session.acceptPrivacyPolicy()
                    } finally {
                        working = false
                    }
                }
            }
        )
        TextButton(
            enabled = !working,
            onClick = { scope.launch { session.logout() } },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(Strings.get(R.string.privacy_decline), color = MaterialTheme.colorScheme.error)
        }
    }
}
