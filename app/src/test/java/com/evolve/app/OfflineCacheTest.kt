package com.evolve.app

import com.evolve.app.data.EvolveRepository
import com.evolve.app.data.MemoryOfflineCache
import com.evolve.app.data.TokenStore
import com.evolve.app.data.api.AppJson
import com.evolve.app.data.api.EvolveApi
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import java.io.IOException
import java.util.concurrent.TimeUnit

class OfflineCacheTest {

    private lateinit var server: MockWebServer
    private lateinit var api: EvolveApi

    private val plansJson = """
        {"data":[{"id":"p1","name":"Torso / Pierna","goal":"Fuerza","isActive":true,"exerciseCount":6,"days":[1,3,5]}]}
    """.trimIndent()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build())
            .addConverterFactory(AppJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(EvolveApi::class.java)
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    @Test
    fun `sin red se usan los ultimos planes guardados`() = runBlocking {
        val repo = EvolveRepository(api, FakeTokens(), MemoryOfflineCache())
        server.enqueue(MockResponse().setBody(plansJson))

        val online = repo.plans()
        assertEquals("Torso / Pierna", online.single().name)
        assertFalse(repo.offline.value)

        server.shutdown() // se cae la conexión

        val offline = repo.plans()
        assertEquals(online, offline)
        assertTrue(repo.offline.value)
    }

    @Test
    fun `sin red y sin copia se muestra el error`() = runBlocking {
        val repo = EvolveRepository(api, FakeTokens(), MemoryOfflineCache())
        server.shutdown()
        try {
            repo.plans()
            fail("Debía lanzar IOException")
        } catch (_: IOException) {
            assertFalse(repo.offline.value)
        }
    }

    @Test
    fun `errores del servidor no usan la copia`() = runBlocking {
        val repo = EvolveRepository(api, FakeTokens(), MemoryOfflineCache())
        server.enqueue(MockResponse().setBody(plansJson))
        repo.plans()
        server.enqueue(
            MockResponse().setResponseCode(500)
                .setBody("""{"error":{"code":"INTERNAL","message":"Falla"}}""")
        )
        try {
            repo.plans()
            fail("Debía lanzar ApiException")
        } catch (e: com.evolve.app.data.api.ApiException) {
            assertEquals(500, e.status)
        }
    }

    @Test
    fun `cerrar sesion borra la copia local`() = runBlocking {
        val cache = MemoryOfflineCache()
        val repo = EvolveRepository(api, FakeTokens(), cache)
        server.enqueue(MockResponse().setBody(plansJson))
        repo.plans()
        repo.logout() // sin refresh token no llama al servidor
        assertEquals(null, cache.get("plans"))
    }

    private class FakeTokens : TokenStore {
        override var accessToken: String? = null
        override var refreshToken: String? = null
        override val hasSession = MutableStateFlow(false)
        override fun save(accessToken: String, refreshToken: String) {
            this.accessToken = accessToken
            this.refreshToken = refreshToken
        }
        override fun clear() {
            accessToken = null
            refreshToken = null
        }
    }
}
