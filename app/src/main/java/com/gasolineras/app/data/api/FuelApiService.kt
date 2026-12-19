package com.gasolineras.app.data.api

import retrofit2.http.GET
import retrofit2.http.Path

interface FuelApiService {

    /**
     * Downloads all terrestrial fuel stations in Spain with up-to-date fuel prices.
     */
    @GET("PreciosCarburantes/EstacionesTerrestres/")
    suspend fun getAllStations(): FuelApiResponse
}

/** The same service, for a past day. It keeps answering while today's list comes empty. */
interface FuelHistoryService {
    /** [day] as dd-MM-yyyy. */
    @GET("PreciosCarburantes/EstacionesTerrestresHist/{day}")
    suspend fun getStationsOn(@Path("day") day: String): FuelApiResponse
}
