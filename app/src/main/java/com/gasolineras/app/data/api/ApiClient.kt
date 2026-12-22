package com.gasolineras.app.data.api

import com.google.gson.GsonBuilder
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import java.io.IOException
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

internal class FallbackFuelApiService(
    private val services: List<FuelApiService>
) : FuelApiService {
    init {
        require(services.isNotEmpty()) { "At least one FuelApiService is required" }
    }

    override suspend fun getStations(province: String): FuelApiResponse {
        var primaryError: Exception? = null
        var emptyResponse: FuelApiResponse? = null
        for (service in services) {
            try {
                val response = service.getStations(province)
                if (!response.stations.isNullOrEmpty()) return response
                if (emptyResponse == null) emptyResponse = response
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (primaryError == null) primaryError = e
            }
        }
        emptyResponse?.let { return it }
        throw primaryError!!
    }
}

object ApiClient {

    internal const val PRIMARY_BASE_URL = "https://energia.serviciosmin.gob.es/ServiciosRestCarburantes/"
    internal const val FALLBACK_BASE_URL = "https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/"

    private val okHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val response = chain.proceed(chain.request())
                val original = response.body
                if (original == null) response else {
                    val limit = 32L * 1024 * 1024
                    if (original.contentLength() > limit) {
                        response.close()
                        throw IOException("Respuesta demasiado grande")
                    }
                    val bounded = object : ResponseBody() {
                        private val boundedSource = object : ForwardingSource(original.source()) {
                            var total = 0L
                            override fun read(sink: Buffer, byteCount: Long): Long {
                                val count = super.read(sink, minOf(byteCount, limit - total + 1))
                                if (count > 0) total += count
                                if (total > limit) throw IOException("Respuesta demasiado grande")
                                return count
                            }
                        }.buffer()
                        override fun contentType() = original.contentType()
                        override fun contentLength() = original.contentLength()
                        override fun source(): BufferedSource = boundedSource
                    }
                    response.newBuilder().body(bounded).build()
                }
            }
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)

        if (com.gasolineras.app.BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }

        builder.build()
    }

    private val gson = GsonBuilder()
        .create()

    private inline fun <reified T> createService(baseUrl: String): T =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(T::class.java)

    val geoportalApi: GeoportalApi by lazy { createService("https://geoportalgasolineras.es/geoportal/rest/") }

    val fuelHistoryService: FuelHistoryService by lazy { createService(PRIMARY_BASE_URL) }

    val fuelApiService: FuelApiService by lazy {
        FallbackFuelApiService(
            listOf(
                createService(PRIMARY_BASE_URL),
                createService(FALLBACK_BASE_URL)
            )
        )
    }
}
