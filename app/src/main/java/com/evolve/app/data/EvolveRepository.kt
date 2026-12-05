package com.evolve.app.data

import com.evolve.app.data.api.ApiData
import com.evolve.app.data.api.AuthSession
import com.evolve.app.data.api.EvolveApi
import com.evolve.app.data.api.EmailBody
import com.evolve.app.data.api.ExerciseDetail
import com.evolve.app.data.api.ExerciseSummary
import com.evolve.app.data.api.RegisterPending
import com.evolve.app.data.api.RegisterResult
import com.evolve.app.data.api.ExercisePage
import com.evolve.app.data.api.LoginBody
import com.evolve.app.data.api.LogoutBody
import com.evolve.app.data.api.Meta
import com.evolve.app.data.api.PlanBody
import com.evolve.app.data.api.PlanDetail
import com.evolve.app.data.api.PlanSummary
import com.evolve.app.data.api.PrivacyConsentBody
import com.evolve.app.data.api.ProfileUpdateBody
import com.evolve.app.data.api.ProgressSummary
import com.evolve.app.data.api.RecordItem
import com.evolve.app.data.api.RefreshBody
import com.evolve.app.data.api.RegisterBody
import com.evolve.app.data.api.StartWorkoutBody
import com.evolve.app.data.api.TodayWorkout
import com.evolve.app.data.api.UserProfile
import com.evolve.app.data.api.VolumeDay
import com.evolve.app.data.api.Workout
import com.evolve.app.data.api.WorkoutDetail
import com.evolve.app.data.api.WorkoutSet
import com.evolve.app.data.api.WorkoutSetBody
import com.evolve.app.data.api.WorkoutHistoryItem
import com.evolve.app.data.api.AppJson
import com.evolve.app.data.api.toApiException
import com.evolve.app.data.api.workoutInProgressId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable
import java.io.IOException
import retrofit2.Response

class EvolveRepository(
    private val api: EvolveApi,
    private val tokens: TokenStore,
    private val cache: OfflineCache? = null
) {

    private var metaCache: Meta? = null

    private val _offline = MutableStateFlow(false)

    /** true mientras la app muestra datos guardados porque no pudo conectarse al servidor. */
    val offline: StateFlow<Boolean> = _offline.asStateFlow()

    /**
     * Pide los datos al servidor y guarda una copia. Si no hay red (IOException), devuelve
     * la última copia guardada; si no hay copia, deja pasar el error original.
     */
    private suspend fun <T> cached(key: String, serializer: KSerializer<T>, load: suspend () -> T): T {
        try {
            val value = load()
            _offline.value = false
            cache?.put(key, AppJson.encodeToString(serializer, value))
            return value
        } catch (e: IOException) {
            val raw = cache?.get(key) ?: throw e
            val value = try {
                AppJson.decodeFromString(serializer, raw)
            } catch (_: Exception) {
                throw e
            }
            _offline.value = true
            return value
        }
    }

    /** Borra la copia local (al cambiar de cuenta o cerrar sesión). */
    fun clearOfflineData() {
        cache?.clear()
        _offline.value = false
    }

    private suspend fun <T> call(block: suspend () -> Response<T>): T {
        val response = block()
        if (response.isSuccessful) {
            @Suppress("UNCHECKED_CAST")
            return (response.body() ?: Unit) as T
        }
        throw response.toApiException()
    }

    // --- Auth ---

    suspend fun register(
        email: String,
        password: String,
        name: String,
        timezone: String,
        privacyPolicyVersion: String
    ): RegisterResult {
        val json = call { api.register(RegisterBody(email, password, name, timezone, privacyPolicyVersion)) }
        // Servidor sin verificación de correo: crea la cuenta y devuelve tokens (en la raíz o en `data`).
        val data = json["data"] as? kotlinx.serialization.json.JsonObject ?: json
        if (data.containsKey("accessToken")) {
            val session = AppJson.decodeFromJsonElement(AuthSession.serializer(), data)
            clearOfflineData()
            return RegisterResult.SignedIn(session)
        }
        val pending = json["data"]?.let { AppJson.decodeFromJsonElement(RegisterPending.serializer(), it) }
        return RegisterResult.Pending(pending?.email?.ifBlank { null } ?: email)
    }

    suspend fun resendVerification(email: String) {
        call { api.resendVerification(EmailBody(email)) }
    }

    suspend fun forgotPassword(email: String) {
        call { api.forgotPassword(EmailBody(email)) }
    }

    suspend fun login(email: String, password: String): AuthSession {
        val session = call { api.login(LoginBody(email, password)) }
        // Otra cuenta pudo haber usado este teléfono: no se mezclan sus datos guardados.
        clearOfflineData()
        return session
    }

    /**
     * true = conservar la sesión. Solo un 401 la cierra: si Render está despertando
     * o no hay red, se mantienen los tokens para reintentar.
     */
    suspend fun refreshSession(): Boolean {
        val refreshToken = tokens.refreshToken ?: return false
        return try {
            val response = api.refresh(RefreshBody(refreshToken))
            val body = response.body()
            when {
                response.isSuccessful && body != null -> {
                    tokens.save(body.accessToken, body.refreshToken)
                    true
                }
                response.code() == 401 -> {
                    tokens.clear()
                    false
                }
                else -> true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            true
        }
    }

    suspend fun logout() {
        val refreshToken = tokens.refreshToken
        if (refreshToken != null) {
            try {
                api.logout(LogoutBody(refreshToken))
            } catch (_: Exception) {
                // El logout local debe funcionar aunque el servidor no responda.
            }
        }
        tokens.clear()
        clearOfflineData()
    }

    /** Borra la cuenta en el servidor; solo limpia los tokens locales si el servidor confirma. */
    suspend fun deleteAccount() {
        call<Unit> { api.deleteAccount() }
        tokens.clear()
        clearOfflineData()
    }

    // --- Perfil ---

    suspend fun profile(): UserProfile =
        cached("profile", UserProfile.serializer()) { call { api.profile() }.data }

    suspend fun acceptPrivacyPolicy(version: String): UserProfile =
        call { api.acceptPrivacyPolicy(PrivacyConsentBody(version)) }.data

    suspend fun updateProfile(body: ProfileUpdateBody): UserProfile =
        call { api.updateProfile(body) }.data

    // --- Planes ---

    suspend fun plans(): List<PlanSummary> =
        cached("plans", ListSerializer(PlanSummary.serializer())) { call { api.plans() }.data }

    suspend fun plan(id: String): PlanDetail = call { api.plan(id) }.data

    suspend fun createPlan(body: PlanBody): PlanDetail = call { api.createPlan(body) }.data

    suspend fun updatePlan(id: String, body: PlanBody): PlanDetail =
        call { api.updatePlan(id, body) }.data

    suspend fun deletePlan(id: String) {
        call<Unit> { api.deletePlan(id) }
    }

    suspend fun activatePlan(id: String): PlanDetail = call { api.activatePlan(id) }.data

    // --- Catálogo ---

    suspend fun meta(force: Boolean = false): Meta {
        metaCache?.takeIf { !force }?.let { return it }
        val meta = call { api.meta() }.data
        metaCache = meta
        return meta
    }

    suspend fun exercises(
        search: String?,
        target: String?,
        offset: Int = 0,
        limit: Int = PAGE_SIZE
    ): ExercisePage = call {
        api.exercises(
            search = search?.trim()?.takeIf { it.isNotEmpty() },
            target = target,
            limit = limit,
            offset = offset
        )
    }

    suspend fun exercise(id: String): ExerciseDetail = call { api.exercise(id, "es") }.data

    @Volatile
    private var catalogMemory: List<ExerciseSummary>? = null

    /**
     * Catálogo completo (1,324 ejercicios) en páginas de 100 pedidas en paralelo. Se guarda en
     * memoria y en el caché offline, así la búsqueda en español y el filtro se hacen en el teléfono.
     */
    suspend fun allExercises(): List<ExerciseSummary> {
        catalogMemory?.let { return it }
        val list = cached("catalog_all", ListSerializer(ExerciseSummary.serializer())) {
            coroutineScope {
                val first = call { api.exercises(search = null, target = null, limit = CATALOG_PAGE, offset = 0) }
                val rest = (CATALOG_PAGE until first.pagination.total step CATALOG_PAGE).map { offset ->
                    async {
                        call { api.exercises(search = null, target = null, limit = CATALOG_PAGE, offset = offset) }.data
                    }
                }
                (first.data + rest.awaitAll().flatten()).distinctBy { it.id }
            }
        }
        catalogMemory = list
        return list
    }

    // --- Entrenamientos ---

    suspend fun today(): TodayWorkout? =
        cached("today", TodayWorkout.serializer().nullable) { call { api.today() }.data }

    suspend fun startWorkout(planDayId: String?): Workout =
        call { api.startWorkout(StartWorkoutBody(planDayId)) }.data

    /** Inicia o retoma el workout abierto de hoy (409 WORKOUT_IN_PROGRESS). */
    suspend fun startOrResumeWorkout(planDayId: String?): String {
        return try {
            startWorkout(planDayId).id
        } catch (e: com.evolve.app.data.api.ApiException) {
            val openId = if (e.code == "WORKOUT_IN_PROGRESS") e.workoutInProgressId() else null
            openId ?: throw e
        }
    }

    suspend fun workout(id: String): WorkoutDetail = call { api.workout(id) }.data

    suspend fun addSet(
        workoutId: String,
        exerciseId: String,
        setNumber: Int,
        weightKg: Double,
        reps: Int
    ): WorkoutSet = call {
        api.addSet(workoutId, WorkoutSetBody(exerciseId, setNumber, weightKg, reps))
    }.data

    suspend fun finishWorkout(id: String): Workout = call { api.finishWorkout(id) }.data

    // --- Progreso ---

    suspend fun progressSummary(): ProgressSummary =
        cached("progress_summary", ProgressSummary.serializer()) { call { api.progressSummary() }.data }

    suspend fun weeklyVolume(): List<VolumeDay> =
        cached("progress_volume", ListSerializer(VolumeDay.serializer())) { call { api.weeklyVolume() }.data }

    suspend fun records(limit: Int = 20): List<RecordItem> =
        cached("progress_records_$limit", ListSerializer(RecordItem.serializer())) {
            call { api.records(limit) }.data
        }

    /** Últimos entrenamientos (incluye el que esté en curso), del más reciente al más antiguo. */
    suspend fun workoutHistory(limit: Int = 10): List<WorkoutHistoryItem> =
        cached("workouts_$limit", ListSerializer(WorkoutHistoryItem.serializer())) {
            call { api.workouts(limit, 0) }.data
        }

    private companion object {
        const val PAGE_SIZE = 40

        /** Máximo que acepta la API por página. */
        const val CATALOG_PAGE = 100
    }
}
