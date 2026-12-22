package com.gasolineras.app.data.repository

import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.GasStation
import com.gasolineras.app.domain.model.SortOption
import com.gasolineras.app.domain.util.DistanceCalculator
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** What the user asks for: which stations around a point, how to compare them and in which order. */
internal class StationQuery(
    private val userLat: Double,
    private val userLon: Double,
    private val radiusKm: Double,
    private val selectedFuels: Set<FuelType>,
    private val sortOption: SortOption,
    private val searchQuery: String,
    private val onlyFavorites: Boolean,
    private val favoriteIds: Set<String>,
    private val comparisonFuel: FuelType?
) {
    fun answer(loaded: LoadedPrices, currentTime: Long): NearbyStationsResult {
        val radiusMeters = radiusKm * 1000.0
        val normalizedQuery = searchQuery.trim().lowercase()

        // 1. Calculate distance from user GPS & map favorite status
        val oldTimes = mutableMapOf<Long, Boolean>()
        val withDistance = loaded.provinces.flatMap { province ->
            province.stations.map { station ->
                val times = province.priceTimes[station.id].orEmpty()
                station.copy(
                    distanceMeters = DistanceCalculator.calculateDistanceMeters(
                        userLat, userLon, station.latitude, station.longitude),
                    oldPrices = station.prices.keys.associateWith { times[it] ?: province.savedAt }
                        .filterValues { time -> oldTimes.getOrPut(time) { isFromAnotherDay(time, currentTime) } },
                    isFavorite = favoriteIds.contains(station.id)
                )
            }
        }
        val nearestStationMeters = withDistance.minOfOrNull { it.distanceMeters ?: Double.MAX_VALUE }
        val processedStations = withDistance
            .filter { station ->
                // Fuel availability check: must have ALL of the selected fuels (conjunction AND)
                val hasSelectedFuel = if (selectedFuels.isEmpty()) {
                    true
                } else {
                    selectedFuels.all { fuel -> (station.prices[fuel] ?: 0.0) > 0.0 }
                }

                // Favorites filter
                val matchesFavorites = !onlyFavorites || favoriteIds.contains(station.id)

                // Public sale filter (P = public sale, or blank)
                val isPublic = station.saleType.isBlank() || station.saleType.equals("P", ignoreCase = true)

                // Search text filter
                val matchesSearch = if (normalizedQuery.isBlank()) {
                    true
                } else {
                    station.brand.lowercase().contains(normalizedQuery) ||
                    station.municipality.lowercase().contains(normalizedQuery) ||
                    station.province.lowercase().contains(normalizedQuery) ||
                    station.address.lowercase().contains(normalizedQuery)
                }

                hasSelectedFuel && matchesFavorites && isPublic && matchesSearch
            }

        // Stations within user-selected radius (for List Mode)
        val inRadius = processedStations.filter { (it.distanceMeters ?: Double.MAX_VALUE) <= radiusMeters }
        // An older price cannot be called the cheapest while others are from today.
        val fuelsWithTodaysPrices = inRadius.flatMapTo(mutableSetOf()) { it.prices.keys - it.oldPrices.keys }
        val inRadiusStations = inRadius.map { it.copy(notCompared = it.oldPrices.keys.intersect(fuelsWithTodaysPrices)) }

        val priceFuel = comparisonFuel?.takeIf { it in selectedFuels }
            ?: FuelType.entries.firstOrNull { it in selectedFuels } ?: FuelType.default
        fun GasStation.bestPrice(): Double? = prices[priceFuel]

        // 2. Compute price stats for selected fuels in this local radius
        val pricesList = inRadiusStations.mapNotNull { it.bestPrice() }
        val minPrice = pricesList.minOrNull()
        val maxPrice = pricesList.maxOrNull()
        val avgPrice = if (pricesList.isNotEmpty()) pricesList.average() else null

        // Compute minimum price for EACH selected fuel individually
        val activeFuels = if (selectedFuels.isEmpty()) FuelType.values().toSet() else selectedFuels
        val minPricePerFuel = mutableMapOf<FuelType, Double>()
        for (fuel in activeFuels) {
            val minForFuel = inRadiusStations.filter { fuel !in it.notCompared }
                .mapNotNull { it.prices[fuel] }.minOrNull()
            if (minForFuel != null) {
                minPricePerFuel[fuel] = minForFuel
            }
        }

        // 3. Sort stations for List mode
        val sortedStations = when (sortOption) {
            SortOption.CHEAPEST -> {
                inRadiusStations.sortedWith(
                    compareBy<GasStation> {
                        val p = it.bestPrice()
                        if (p != null) Math.round(p * 1000.0) else Long.MAX_VALUE
                    }.thenBy {
                        it.distanceMeters ?: Double.MAX_VALUE
                    }
                )
            }
            SortOption.NEAREST -> {
                inRadiusStations.sortedWith(
                    compareBy<GasStation> { it.distanceMeters ?: Double.MAX_VALUE }
                        .thenBy {
                            val p = it.bestPrice()
                            if (p != null) Math.round(p * 1000.0) else Long.MAX_VALUE
                        }
                )
            }
        }

        val oldest = loaded.provinces.minBy { it.savedAt }
        return NearbyStationsResult(
            stations = sortedStations,
            mapStations = sortedStations,
            minPrice = minPrice,
            maxPrice = maxPrice,
            averagePrice = avgPrice,
            minPricePerFuel = minPricePerFuel,
            totalCountInRadius = sortedStations.size,
            savedAtMillis = oldest.savedAt,
            officialDate = oldest.officialDate,
            warningRes = loaded.warning,
            refreshRequired = loaded.refreshRequired,
            nearestStationMeters = nearestStationMeters
        )
    }

    /** From another day, though just after midnight the prices of the evening are still the current ones. */
    private fun isFromAnotherDay(time: Long, currentTime: Long): Boolean {
        val day = SimpleDateFormat("yyyyMMdd", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("Europe/Madrid") }
        return currentTime - time > 3 * 3_600_000L && day.format(time) != day.format(currentTime)
    }
}
