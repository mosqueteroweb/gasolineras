package com.gasolineras.app.data.api

import retrofit2.http.GET
import retrofit2.http.Path

/** The Ministry's open data. Its national list takes some 12 MB, so Gass asks by province. */
interface FuelApiService {
    /** The stations of a [province], by its two-digit code, with their latest prices. */
    @GET("PreciosCarburantes/EstacionesTerrestres/FiltroProvincia/{province}")
    suspend fun getStations(@Path("province") province: String): FuelApiResponse
}

/** The same service, for a past day. It keeps answering while today's list comes empty. */
interface FuelHistoryService {
    /** [day] as dd-MM-yyyy. */
    @GET("PreciosCarburantes/EstacionesTerrestresHist/FiltroProvincia/{day}/{province}")
    suspend fun getStationsOn(@Path("day") day: String, @Path("province") province: String): FuelApiResponse
}
