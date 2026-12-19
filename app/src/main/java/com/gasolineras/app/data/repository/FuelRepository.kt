package com.gasolineras.app.data.repository

import com.gasolineras.app.R
import androidx.annotation.StringRes
import com.gasolineras.app.data.api.ApiClient
import com.gasolineras.app.data.api.GeoportalSnapshot
import com.gasolineras.app.data.local.GeoportalCache
import com.gasolineras.app.data.local.StationCache
import com.gasolineras.app.data.api.FuelApiService
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.GasStation
import com.gasolineras.app.domain.model.SortOption
import com.gasolineras.app.domain.util.DistanceCalculator
import com.gasolineras.app.data.api.FuelApiResponse
import com.gasolineras.app.data.api.GeoportalApi
import com.gasolineras.app.data.api.GeoportalQuery
import com.gasolineras.app.data.api.GeoportalResult
import com.gasolineras.app.data.api.ProvinceGrid
import com.gasolineras.app.data.api.geoportalProduct
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class NearbyStationsResult(
    val stations: List<GasStation>,
    val mapStations: List<GasStation> = emptyList(),
    val minPrice: Double?,
    val maxPrice: Double?,
    val averagePrice: Double?,
    val minPricePerFuel: Map<FuelType, Double> = emptyMap(),
    val totalCountInRadius: Int,
    val savedAtMillis: Long = 0L,
    val officialDate: String? = null,
    @StringRes val warningRes: Int? = null,
    val refreshRequired: Boolean = false,
    /** Distance to the nearest station in the whole dataset, ignoring filters (Gass only covers Spain). */
    val nearestStationMeters: Double? = null
)

/** The Ministry answered «OK» with no stations, as it does for minutes while it renews its prices. */
class MinistryEmptyException : IOException("La lista del Ministerio está vacía.")

/** The Ministry left out a good part of the stations, as it did on 19-12-2026: 6,023 of some 11,500. */
class MinistryIncompleteException : IOException("La lista del Ministerio está incompleta.")

interface FuelRepository {
    suspend fun clearCache() {}

    suspend fun getNearbyStations(
        userLat: Double,
        userLon: Double,
        radiusKm: Double,
        selectedFuels: Set<FuelType>,
        sortOption: SortOption,
        searchQuery: String = "",
        onlyFavorites: Boolean = false,
        favoriteIds: Set<String> = emptySet(),
        forceRefresh: Boolean = false,
        comparisonFuel: FuelType? = null
    ): Result<NearbyStationsResult>
}

class FuelRepositoryImpl(
    private val apiService: FuelApiService = ApiClient.fuelApiService,
    private val diskCache: StationCache? = null,
    private val geoportal: GeoportalApi? = null,
    private val geoportalCache: GeoportalCache? = null,
    /** Fuels shown on the cards; the backup only asks for these and the selected ones. */
    private val visibleFuels: () -> Collection<FuelType> = { emptyList() },
    /** A national list shorter than this is not trusted to know which station is the cheapest. */
    private val minimumStations: Int = 0,
    /** Also compare the list with the stations known to exist around the user. */
    private val checkArea: Boolean = false,
    private val now: () -> Long = System::currentTimeMillis
) : FuelRepository {

    private val cacheMutex = Mutex()
    private var cachedStations: List<GasStation> = emptyList()
    private var lastFetchTimestamp = 0L
    private var officialDate: String? = null
    private var cacheRead = false
    private var lastAttempt: Long? = null
    @StringRes private var warningRes: Int? = null
    private val cacheDurationMillis = 30 * 60 * 1000L

    // The download outlives the query that asked for it: the list can be asked for again (the car
    // moved, a filter changed) while its 12 MB arrive, and the new query joins the same download.
    private class Download(val startedAt: Long, val response: Deferred<FuelApiResponse>)
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var download: Download? = null

    /** Call with [cacheMutex] held. */
    private suspend fun awaitDownload(currentTime: Long): FuelApiResponse {
        val current = download?.takeIf {
            it.response.isActive || (!it.response.isCancelled && currentTime - it.startedAt < 120_000L)
        } ?: Download(currentTime, downloadScope.async { apiService.getAllStations() }).also { download = it }
        val response = current.response.await()
        download = null
        return response
    }

    override suspend fun clearCache(): Unit = withContext(Dispatchers.IO) {
        cacheMutex.withLock {
            download?.response?.cancel()
            download = null
            diskCache?.clear()
            cachedStations = emptyList()
            lastFetchTimestamp = 0L
            officialDate = null
            warningRes = null
            lastAttempt = null
            lastError = null
            backup.clear()
            backupRead = true
            geoportalCache?.clear()
        }
    }

    private data class LoadedStations(
        val stations: List<GasStation>, val savedAt: Long,
        val officialDate: String?, @StringRes val warning: Int?, val refreshRequired: Boolean = false
    )

    private class BackupPrices(val fetchedAt: Long, val results: List<GeoportalResult>)
    private val backup = ConcurrentHashMap<Pair<String, FuelType>, BackupPrices>()
    private var backupRead = false
    private var lastError: Exception? = null

    private fun readBackup() {
        if (backupRead) return
        backupRead = true
        geoportalCache?.read()?.filter { it.fetchedAt <= now() + 60_000L }?.forEach { saved ->
            FuelType.entries.find { it.name == saved.fuel }?.let { fuel ->
                backup[saved.province to fuel] = BackupPrices(saved.fetchedAt, saved.results)
            }
        }
    }

    /** The open data service first; if it fails, the Ministry's website for the provinces around. */
    private suspend fun loadStations(
        forceRefresh: Boolean, latitude: Double, longitude: Double, radiusKm: Double, selectedFuels: Set<FuelType>
    ): LoadedStations = cacheMutex.withLock {
        readBackup()
        val saved = try {
            loadOpenData(forceRefresh)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastError = e
            return@withLock loadBackup(latitude, longitude, radiusKm, selectedFuels) ?: throw e
        }
        val failed = saved.warning == R.string.prices_ministry_empty ||
            saved.warning == R.string.prices_ministry_incomplete ||
            saved.warning == R.string.prices_update_failed_showing_saved
        // A long national list can still lack half the stations of one area, wherever it was saved.
        // Choosing a town asks for the whole country at once: that is not an area to check.
        val hole = checkArea && !failed && radiusKm <= 200.0 &&
            ProvinceGrid.hasHoleNear(saved.stations, latitude, longitude, radiusKm)
        when {
            failed -> loadBackup(latitude, longitude, radiusKm, selectedFuels)
            hole && !saved.refreshRequired -> loadBackup(latitude, longitude, radiusKm, selectedFuels)
                ?: saved.copy(warning = R.string.prices_ministry_incomplete)
            // Just opened: the website's saved prices may be newer than the saved national list.
            saved.refreshRequired -> loadBackup(latitude, longitude, radiusKm, selectedFuels, onlySaved = true)
                ?.takeIf { it.savedAt > saved.savedAt }?.copy(warning = saved.warning, refreshRequired = true)
            else -> null
        } ?: saved
    }

    /** Null if the website has nothing to offer either. */
    private suspend fun loadBackup(
        latitude: Double, longitude: Double, radiusKm: Double, selectedFuels: Set<FuelType>,
        onlySaved: Boolean = false
    ): LoadedStations? {
        val api = geoportal ?: return null
        val currentTime = now()
        val keys = ProvinceGrid.provincesNear(latitude, longitude, radiusKm)
            .flatMap { province -> (selectedFuels + visibleFuels()).map { province to it } }
        if (keys.isEmpty()) return null
        val turns = Semaphore(4)
        val found = if (onlySaved) keys.map { backup[it] } else coroutineScope {
            keys.map { key ->
                async {
                    // The website renews its prices every five minutes.
                    backup[key]?.takeIf { currentTime - it.fetchedAt in 0 until 300_000L } ?: try {
                        val (province, fuel) = key
                        val answer = turns.withPermit { api.search(GeoportalQuery(province, fuel.geoportalProduct)) }
                        BackupPrices(currentTime, answer.results ?: throw IOException("Respuesta no válida del Geoportal"))
                            .also { backup[key] = it }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        backup[key]
                    }
                }
            }.awaitAll()
        }
        if (backup.values.any { it.fetchedAt == currentTime }) {
            runCatching { // Without space, they still serve until Gass is closed.
                geoportalCache?.write(backup.map { (key, prices) ->
                    GeoportalSnapshot(key.first, key.second.name, prices.fetchedAt, prices.results)
                })
            }
        }
        // With a fuel or a province missing the cheapest station could be wrong: better the saved list.
        if (found.any { it == null }) return null
        val entries = keys.zip(found.filterNotNull())
        val stations = entries
            .flatMap { (key, prices) -> prices.results.map { key.second to it } }
            .filter { (_, result) -> result.station != null && result.price != null }
            .groupBy { (_, result) -> result.station?.id }
            .values.mapNotNull { sold ->
                sold.first().second.station?.toDomain(sold.associate { (fuel, result) -> fuel to (result.price ?: 0.0) })
            }
        if (stations.isEmpty()) return null
        val fetchedAt = entries.minOf { it.second.fetchedAt }
        return LoadedStations(stations, fetchedAt, null,
            if (currentTime - fetchedAt < 300_000L) R.string.prices_from_geoportal else R.string.prices_from_geoportal_saved)
    }

    private suspend fun loadOpenData(forceRefresh: Boolean): LoadedStations {
        val currentTime = now()
        var restoredFromDisk = false
        if (!cacheRead) {
            diskCache?.read()?.takeIf { it.savedAt <= currentTime + 60_000L }?.let { snapshot ->
                val stations = snapshot.response.stations.orEmpty().mapNotNull { it.toDomain() }
                if (stations.isNotEmpty()) {
                    cachedStations = stations
                    lastFetchTimestamp = snapshot.savedAt
                    officialDate = snapshot.response.date
                    restoredFromDisk = true
                }
            }
            cacheRead = true
        }
        val stale = currentTime - lastFetchTimestamp >= cacheDurationMillis
        if (restoredFromDisk && stale && !forceRefresh) {
            // Render saved prices immediately, even if the next network request times out.
            return LoadedStations(cachedStations, lastFetchTimestamp, officialDate,
                R.string.prices_showing_saved_while_updating, refreshRequired = true)
        }
        val retryAllowed = lastAttempt?.let { currentTime - it >= 30_000L } ?: true
        // With the backup on screen, a filter does not wait for the failing service again.
        if (cachedStations.isEmpty() && backup.isNotEmpty() && !forceRefresh) lastError?.let { throw it }
        if (forceRefresh || cachedStations.isEmpty() || (stale && retryAllowed)) {
            lastAttempt = currentTime
            try {
                val response = awaitDownload(currentTime)
                if (response.stations.isNullOrEmpty()) throw MinistryEmptyException()
                val stations = response.stations.orEmpty().mapNotNull { it.toDomain() }
                require(stations.isNotEmpty()) { "La respuesta del Ministerio no contiene estaciones válidas." }
                if (stations.size < minimumStations) {
                    // Half a list beats none, but it never replaces a longer one nor reaches the disk.
                    if (cachedStations.size <= stations.size) {
                        cachedStations = stations
                        lastFetchTimestamp = currentTime
                        officialDate = response.date
                    }
                    throw MinistryIncompleteException()
                }
                // Persist only a successful, usable response. Never erase valid data before a refresh.
                val persisted = runCatching {
                    diskCache?.write(StationCache.Snapshot(currentTime, response))
                }.isSuccess
                cachedStations = stations
                lastFetchTimestamp = currentTime
                officialDate = response.date
                lastError = null
                backup.clear() // These are newer, for the whole country.
                runCatching { geoportalCache?.clear() }
                warningRes = if (persisted) null else
                    R.string.prices_updated_not_saved
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (cachedStations.isEmpty()) throw e
                warningRes = when (e) {
                    is MinistryEmptyException -> R.string.prices_ministry_empty
                    is MinistryIncompleteException -> R.string.prices_ministry_incomplete
                    else -> R.string.prices_update_failed_showing_saved
                }
            }
        }
        return LoadedStations(cachedStations, lastFetchTimestamp, officialDate, warningRes)
    }

    override suspend fun getNearbyStations(
        userLat: Double,
        userLon: Double,
        radiusKm: Double,
        selectedFuels: Set<FuelType>,
        sortOption: SortOption,
        searchQuery: String,
        onlyFavorites: Boolean,
        favoriteIds: Set<String>,
        forceRefresh: Boolean,
        comparisonFuel: FuelType?
    ): Result<NearbyStationsResult> = withContext(Dispatchers.IO) {
        try {
            val loaded = loadStations(forceRefresh, userLat, userLon, radiusKm, selectedFuels)

            val radiusMeters = radiusKm * 1000.0
            val normalizedQuery = searchQuery.trim().lowercase()

            // 1. Calculate distance from user GPS & map favorite status
            val withDistance = loaded.stations
                .map { station ->
                    val distance = DistanceCalculator.calculateDistanceMeters(
                        userLat, userLon,
                        station.latitude, station.longitude
                    )
                    station.copy(
                        distanceMeters = distance,
                        isFavorite = favoriteIds.contains(station.id)
                    )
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
            val inRadiusStations = processedStations.filter { (it.distanceMeters ?: Double.MAX_VALUE) <= radiusMeters }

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
                val minForFuel = inRadiusStations.mapNotNull { it.prices[fuel] }.minOrNull()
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

            Result.success(
                NearbyStationsResult(
                    stations = sortedStations,
                    mapStations = sortedStations,
                    minPrice = minPrice,
                    maxPrice = maxPrice,
                    averagePrice = avgPrice,
                    minPricePerFuel = minPricePerFuel,
                    totalCountInRadius = sortedStations.size,
                    savedAtMillis = loaded.savedAt,
                    officialDate = loaded.officialDate,
                    warningRes = loaded.warning,
                    refreshRequired = loaded.refreshRequired,
                    nearestStationMeters = nearestStationMeters
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

}
