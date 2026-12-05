package com.evolve.app.ui.screens

import android.util.Patterns
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.evolve.app.R
import com.evolve.app.data.SessionManager
import com.evolve.app.ui.Strings
import com.evolve.app.ui.components.PrimaryButton
import com.evolve.app.ui.components.userMessage
import com.evolve.app.ui.theme.EvolutionLime
import com.evolve.app.ui.theme.SteelGray
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Segundos de espera antes de poder volver a pedir un correo (la API limita 10 / 15 min por IP). */
private const val RESEND_COOLDOWN_SECONDS = 60

@Composable
private fun AuthFrame(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Image(
            painter = painterResource(R.drawable.logo_evolve_icon),
            contentDescription = null,
            modifier = Modifier.size(96.dp)
        )
        content()
    }
}

/** Cuenta regresiva que se reinicia cada vez que `restart` cambia. */
@Composable
private fun rememberCooldown(restart: Int): Int {
    var remaining by remember { mutableIntStateOf(RESEND_COOLDOWN_SECONDS) }
    LaunchedEffect(restart) {
        remaining = RESEND_COOLDOWN_SECONDS
        while (remaining > 0) {
            delay(1_000)
            remaining -= 1
        }
    }
    return remaining
}

/** Tras registrarse: el usuario debe tocar el enlace que llegó a su correo. */
@Composable
fun CheckEmailScreen(session: SessionManager, email: String, onGoToLogin: () -> Unit) {
    val scope = rememberCoroutineScope()
    var restart by remember { mutableIntStateOf(0) }
    val cooldown = rememberCooldown(restart)
    var sending by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    AuthFrame {
        Text(
            Strings.get(R.string.verify_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Text(
            Strings.get(R.string.verify_text, email),
            style = MaterialTheme.typography.bodyMedium,
            color = SteelGray,
            textAlign = TextAlign.Center
        )
        Text(
            Strings.get(R.string.verify_spam_hint),
            style = MaterialTheme.typography.labelMedium,
            color = SteelGray,
            textAlign = TextAlign.Center
        )

        info?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = EvolutionLime, textAlign = TextAlign.Center) }
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }

        Spacer(Modifier.height(4.dp))
        PrimaryButton(text = Strings.get(R.string.verify_go_login), onClick = onGoToLogin)
        TextButton(
            enabled = !sending && cooldown == 0,
            onClick = {
                scope.launch {
                    sending = true
                    info = null
                    error = null
                    try {
                        session.resendVerification(email)
                        info = Strings.get(R.string.verify_resent)
                        restart++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        error = userMessage(e)
                    } finally {
                        sending = false
                    }
                }
            }
        ) {
            Text(
                if (cooldown > 0) Strings.get(R.string.verify_resend_wait, cooldown) else Strings.get(R.string.verify_resend),
                color = if (cooldown > 0 || sending) SteelGray else EvolutionLime
            )
        }
    }
}

/** «Olvidé mi contraseña»: siempre muestra el mensaje genérico, exista o no el correo. */
@Composable
fun ForgotPasswordScreen(session: SessionManager, initialEmail: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var sending by remember { mutableStateOf(false) }
    var sent by rememberSaveable { mutableStateOf(false) }
    var restart by remember { mutableIntStateOf(0) }
    val cooldown = rememberCooldown(restart)
    var error by remember { mutableStateOf<String?>(null) }

    fun send() {
        if (!Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            error = Strings.get(R.string.auth_error_email)
            return
        }
        scope.launch {
            sending = true
            error = null
            try {
                session.forgotPassword(email)
                sent = true
                restart++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                error = userMessage(e)
            } finally {
                sending = false
            }
        }
    }

    AuthFrame {
        Text(
            Strings.get(R.string.forgot_title),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Text(
            Strings.get(if (sent) R.string.forgot_sent else R.string.forgot_text),
            style = MaterialTheme.typography.bodyMedium,
            color = if (sent) EvolutionLime else SteelGray,
            textAlign = TextAlign.Center
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(Strings.get(R.string.auth_email)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )

        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }

        PrimaryButton(
            text = when {
                sending -> Strings.get(R.string.auth_connecting)
                sent && cooldown > 0 -> Strings.get(R.string.verify_resend_wait, cooldown)
                sent -> Strings.get(R.string.forgot_resend)
                else -> Strings.get(R.string.forgot_send)
            },
            onClick = { send() },
            enabled = !sending && (!sent || cooldown == 0)
        )
        TextButton(onClick = onBack) {
            Text(Strings.get(R.string.forgot_back), color = SteelGray)
        }
    }
}
