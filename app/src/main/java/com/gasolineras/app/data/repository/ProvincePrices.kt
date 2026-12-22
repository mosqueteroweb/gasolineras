package com.gasolineras.app.data.repository

import androidx.annotation.StringRes
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.GasStation

/** What Gass knows about one province, whichever source it comes from. */
internal data class ProvincePrices(
    val stations: List<GasStation>,
    val savedAt: Long,
    val officialDate: String?,
    @StringRes val warning: Int? = null,
    /** By station, only for the prices that are not from [savedAt]. */
    val priceTimes: Map<String, Map<FuelType, Long>> = emptyMap(),
    /** The only fuels it knows about, if it comes from the website alone. Null for all of them. */
    val fuels: Set<FuelType>? = null
)

/** The provinces of one query. */
internal class LoadedPrices(
    val provinces: List<ProvincePrices>,
    @StringRes val warning: Int?,
    val refreshRequired: Boolean = false
)
