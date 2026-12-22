package com.gasolineras.app

import com.gasolineras.app.data.api.ApiClient
import com.gasolineras.app.data.api.FallbackFuelApiService
import com.gasolineras.app.data.api.FuelApiResponse
import com.gasolineras.app.data.api.FuelApiService
import com.gasolineras.app.data.api.FuelStationDto
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FallbackFuelApiServiceTest {

    private val sampleStation = FuelStationDto(
        id = "1",
        rotulo = "REPSOL",
        latitud = "40,416775",
        longitud = "-3,703790",
        precioG95 = "1,499"
    )
    private val validResponse = FuelApiResponse("05/12/2026 18:20:00", listOf(sampleStation))

    private class FakeApi(private val block: suspend () -> FuelApiResponse) : FuelApiService {
        val calls = AtomicInteger()
        override suspend fun getStations(province: String): FuelApiResponse {
            assertEquals("28", province)
            calls.incrementAndGet()
            return block()
        }
    }

    @Test
    fun primaryBaseUrlPointsToServiciosminHttps() {
        assertTrue(ApiClient.PRIMARY_BASE_URL.startsWith("https://energia.serviciosmin.gob.es/"))
        assertTrue(ApiClient.FALLBACK_BASE_URL.startsWith("https://"))
    }

    @Test
    fun returnsPrimaryWithoutCallingFallbackWhenPrimarySucceeds() = runBlocking {
        val primary = FakeApi { validResponse }
        val fallback = FakeApi { error("Fallback must not be called") }

        val result = FallbackFuelApiService(listOf(primary, fallback)).getStations("28")

        assertEquals(validResponse, result)
        assertEquals(1, primary.calls.get())
        assertEquals(0, fallback.calls.get())
    }

    @Test
    fun fallsBackWhenPrimaryFails() = runBlocking {
        val primary = FakeApi { throw IOException("HTTP 503") }
        val fallback = FakeApi { validResponse }

        val result = FallbackFuelApiService(listOf(primary, fallback)).getStations("28")

        assertEquals(validResponse, result)
        assertEquals(1, primary.calls.get())
        assertEquals(1, fallback.calls.get())
    }

    @Test
    fun fallsBackWhenPrimaryReturnsEmptyStations() = runBlocking {
        val primary = FakeApi { FuelApiResponse("05/12/2026 18:20:00", emptyList()) }
        val fallback = FakeApi { validResponse }

        val result = FallbackFuelApiService(listOf(primary, fallback)).getStations("28")

        assertEquals(validResponse, result)
        assertEquals(1, primary.calls.get())
        assertEquals(1, fallback.calls.get())
    }

    @Test
    fun rethrowsPrimaryErrorWhenAllEndpointsFail() = runBlocking {
        val primaryError = IOException("primary failure")
        val primary = FakeApi { throw primaryError }
        val fallback = FakeApi { throw IOException("fallback failure") }

        try {
            FallbackFuelApiService(listOf(primary, fallback)).getStations("28")
            fail("Expected primary error to be thrown")
        } catch (e: IOException) {
            assertSame(primaryError, e)
        }
        assertEquals(1, primary.calls.get())
        assertEquals(1, fallback.calls.get())
    }

    @Test
    fun propagatesCancellationImmediatelyWithoutCallingFallback() = runBlocking {
        val primary = FakeApi { throw CancellationException("cancelled") }
        val fallback = FakeApi { validResponse }

        try {
            FallbackFuelApiService(listOf(primary, fallback)).getStations("28")
            fail("Expected CancellationException")
        } catch (_: CancellationException) {
        }
        assertEquals(1, primary.calls.get())
        assertEquals(0, fallback.calls.get())
    }
}
