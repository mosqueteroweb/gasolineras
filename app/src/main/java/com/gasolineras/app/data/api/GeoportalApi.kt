package com.gasolineras.app.data.api

import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.GasStation
import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

/**
 * The Ministry's own price website. Its queries are not documented, so Gass only uses them when
 * the open data service fails. Each one returns the stations of a province that sell one fuel.
 */
interface GeoportalApi {
    @Headers("Accept: application/json")
    @POST("busquedaEstaciones")
    suspend fun search(@Body query: GeoportalQuery): GeoportalResponse
}

data class GeoportalQuery(
    @SerializedName("idProvincia") val province: String,
    @SerializedName("idProducto") val product: String,
    @SerializedName("tipoEstacion") val stationType: String = "EESS",
    @SerializedName("tipoVenta") val saleType: String = "P",
    @SerializedName("idMunicipio") val municipality: String = "",
    @SerializedName("rotulo") val brand: String = "",
    @SerializedName("eessEconomicas") val onlyCheapest: Boolean = false,
    @SerializedName("conPlanesDescuento") val onlyWithDiscounts: Boolean = false,
    @SerializedName("horarioInicial") val opensAt: String = "",
    @SerializedName("horarioFinal") val closesAt: String = "",
    @SerializedName("calle") val street: String = "",
    @SerializedName("numero") val number: String = "",
    @SerializedName("codPostal") val postalCode: String = "",
    @SerializedName("idOperador") val operator: String = "",
    @SerializedName("nombrePlan") val discountPlan: String = "",
    @SerializedName("x0") val x0: String = "",
    @SerializedName("y0") val y0: String = "",
    @SerializedName("x1") val x1: String = "",
    @SerializedName("y1") val y1: String = ""
)

data class GeoportalResponse(@SerializedName("estaciones") val results: List<GeoportalResult>?)

data class GeoportalResult(
    @SerializedName("precio") val price: Double?,
    @SerializedName("estacion") val station: GeoportalStation?
)

data class GeoportalStation(
    /** The same number as IDEESS in the open data service, so favourites are kept. */
    @SerializedName("id") val id: String?,
    @SerializedName("rotulo") val brand: String?,
    @SerializedName("direccion") val address: String?,
    @SerializedName("codPostal") val postalCode: String?,
    @SerializedName("municipio") val municipality: String?,
    @SerializedName("provincia") val province: String?,
    @SerializedName("horario") val schedule: String?,
    @SerializedName("coordenadaY_dec") val latitude: Double?,
    @SerializedName("coordenadaX_dec") val longitude: Double?,
    @SerializedName("tipoVenta") val saleType: String?,
    @SerializedName("margen") val margin: String?,
    @SerializedName("fechaPvp") val priceDate: String?,
    @SerializedName("horaPvp") val priceTime: String?
) {
    /** Goes through the open data DTO so that both sources share one validation. */
    fun toDomain(prices: Map<FuelType, Double>): GasStation? = FuelStationDto(
        id = id, rotulo = brand, direccion = address, cp = postalCode, municipio = municipality,
        provincia = province, horario = schedule, latitud = latitude?.toString(),
        longitud = longitude?.toString(), tipoVenta = saleType, margen = margin
    ).toDomain()?.copy(prices = prices.filterValues { it > 0.0 && it <= 1000.0 })
}

/** One answer of the website, as it is kept on the phone. */
data class GeoportalSnapshot(
    @SerializedName("province") val province: String,
    @SerializedName("fuel") val fuel: String,
    @SerializedName("fetchedAt") val fetchedAt: Long,
    @SerializedName("results") val results: List<GeoportalResult>
)

data class GeoportalSnapshots(@SerializedName("answers") val answers: List<GeoportalSnapshot>?)

internal val FuelType.geoportalProduct: String
    get() = when (this) {
        FuelType.GASOLINA_95_E5 -> "1"
        FuelType.GASOLINA_98_E5 -> "3"
        FuelType.GASOLEO_A -> "4"
        FuelType.GASOLEO_PREMIUM -> "5"
        FuelType.GASOLEO_B -> "6"
        FuelType.BIODIESEL -> "8"
        FuelType.GLP -> "17"
        FuelType.GNC -> "18"
        FuelType.GNL -> "19"
        FuelType.HIDROGENO -> "22"
        FuelType.ADBLUE -> "26"
        FuelType.DIESEL_RENOVABLE -> "27"
    }
