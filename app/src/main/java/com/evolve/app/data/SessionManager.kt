package com.evolve.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import com.evolve.app.data.api.ApiException
import com.evolve.app.data.api.RegisterResult
import java.time.ZoneId

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data object LoggedIn : SessionState
    /** Hay sesión, pero el usuario debe aceptar la versión vigente de la política de privacidad. */
    data object NeedsPrivacyConsent : SessionState
}

/** Dueño del estado de sesión: bootstrap, login, registro y logout. */
class SessionManager(
    private val tokens: TokenStore,
    val repository: EvolveRepository,
    private val consents: ConsentStore,
    /** Limpia lo que la app guarda localmente de la cuenta (notas, RPE, recordatorio). */
    private val onSignedOut: () -> Unit = {}
) {

    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var bootstrapped = false
    private var consentEmail: String? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        // Si un refresh terminal limpia los tokens, la app vuelve al login sola.
        scope.launch {
            tokens.hasSession.drop(1).collect { hasSession ->
                if (!hasSession) {
                    onSignedOut()
                    _state.value = SessionState.LoggedOut
                }
            }
        }
    }

    suspend fun bootstrap() {
        if (bootstrapped) return
        bootstrapped = true
        val startedAt = System.currentTimeMillis()

        _state.value = when {
            tokens.refreshToken == null -> SessionState.LoggedOut
            repository.refreshSession() -> resolveConsent()
            else -> SessionState.LoggedOut
        }

        // Mantiene el splash un instante aunque el refresco sea instantáneo.
        val elapsed = System.currentTimeMillis() - startedAt
        if (elapsed < SPLASH_MILLIS) delay(SPLASH_MILLIS - elapsed)
    }

    suspend fun login(email: String, password: String) {
        val session = repository.login(email.trim(), password)
        tokens.save(session.accessToken, session.refreshToken)
        _state.value = resolveConsent()
    }

    /**
     * Pide crear la cuenta. Devuelve el correo al que se mandó la confirmación, o null si el
     * servidor ya creó la cuenta y devolvió tokens (entonces la sesión queda iniciada).
     */
    suspend fun signUp(name: String, email: String, password: String): String? {
        val cleanEmail = email.trim()
        val result = try {
            repository.register(
                email = cleanEmail,
                password = password,
                name = name.trim(),
                timezone = ZoneId.systemDefault().id,
                privacyPolicyVersion = PRIVACY_POLICY_VERSION
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Si Render tardó en despertar, la cuenta pudo crearse aunque la respuesta no llegó
            // (y el reintento dice "ya registrado"). Se prueba entrar con los mismos datos.
            val maybeCreated = e is java.io.IOException || (e is ApiException && e.status == 409)
            if (!maybeCreated || !tryLogin(cleanEmail, password)) throw e
            consents.markAccepted(cleanEmail, PRIVACY_POLICY_VERSION)
            _state.value = resolveConsent()
            return null
        }
        // Aceptó la política en el formulario; se guarda por si el servidor aún no la registra.
        consents.markAccepted(cleanEmail, PRIVACY_POLICY_VERSION)
        return when (result) {
            is RegisterResult.Pending -> result.email
            is RegisterResult.SignedIn -> {
                tokens.save(result.session.accessToken, result.session.refreshToken)
                _state.value = resolveConsent()
                null
            }
        }
    }

    /** true si los datos abren sesión; cualquier fallo se trata como "no". */
    private suspend fun tryLogin(email: String, password: String): Boolean = try {
        login(email, password)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    suspend fun resendVerification(email: String) = repository.resendVerification(email.trim())

    suspend fun forgotPassword(email: String) = repository.forgotPassword(email.trim())

    /**
     * Decide si hay que pedir la aceptación de la política. Si el perfil no se puede leer
     * (sin red, Render despertando) no se bloquea la app: se vuelve a revisar en el siguiente inicio.
     */
    private suspend fun resolveConsent(): SessionState {
        val profile = try {
            repository.profile()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return SessionState.LoggedIn
        }
        if (profile.privacyPolicyVersion == PRIVACY_POLICY_VERSION) return SessionState.LoggedIn
        if (consents.hasAccepted(profile.email, PRIVACY_POLICY_VERSION)) {
            // Ya aceptó en este teléfono pero el servidor no lo tiene: se reintenta en segundo plano.
            scope.launch { sendConsent() }
            return SessionState.LoggedIn
        }
        consentEmail = profile.email
        return SessionState.NeedsPrivacyConsent
    }

    /** El usuario aceptó la política vigente desde la pantalla de aceptación. */
    suspend fun acceptPrivacyPolicy() {
        consentEmail?.let { consents.markAccepted(it, PRIVACY_POLICY_VERSION) }
        sendConsent()
        _state.value = SessionState.LoggedIn
    }

    private suspend fun sendConsent() {
        try {
            repository.acceptPrivacyPolicy(PRIVACY_POLICY_VERSION)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Queda la copia local; se reintenta en el siguiente inicio de sesión.
        }
    }

    suspend fun logout() {
        repository.logout()
        _state.value = SessionState.LoggedOut
    }

    suspend fun deleteAccount() {
        repository.deleteAccount()
        _state.value = SessionState.LoggedOut
    }

    private companion object {
        const val SPLASH_MILLIS = 900L
    }
}
