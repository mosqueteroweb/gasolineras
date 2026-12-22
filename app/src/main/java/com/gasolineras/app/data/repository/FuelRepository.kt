package com.gasolineras.app.data.repository

import com.gasolineras.app.R
import androidx.annotation.StringRes
import com.gasolineras.app.data.api.ApiClient
import com.gasolineras.app.data.api.FuelApiService
import com.gasolineras.app.data.api.FuelHistoryService
import com.gasolineras.app.data.api.GeoportalApi
import com.gasolineras.app.data.api.ProvinceGrid
import com.gasolineras.app.data.local.GeoportalCache
import com.gasolineras.app.data.local.ProvinceCache
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.GasStation
import com.gasolineras.app.domain.model.SortOption
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    /** Distance to the nearest station of the provinces around, ignoring filters (Gass only covers Spain). */
    val nearestStationMeters: Double? = null
)

/** The Ministry answered «OK» with no stations, as it does for minutes while it renews its prices. */
class MinistryEmptyException : IOException("La lista del Ministerio está vacía.")

/** Nothing in memory answers this query: only the network or the disk can. */
class NotLoadedYetException : IOException("Todavía no hay datos cargados para esta zona.")

/** The Ministry left out a good part of the stations, as it did on 19-12-2026: 6,023 of some 11,500 in Spain. */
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
        comparisonFuel: FuelType? = null,
        /** Answer at once from what is in memory, without waiting for a download that may be running. */
        onlyLoaded: Boolean = false
    ): Result<NearbyStationsResult>
}

/** The prices of the provinces inside the radius: from the open data and, where it fails, from the website. */
class FuelRepositoryImpl(
    apiService: FuelApiService = ApiClient.fuelApiService,
    diskCache: ProvinceCache? = null,
    geoportal: GeoportalApi? = null,
    geoportalCache: GeoportalCache? = null,
    /** Fuels shown on the cards; the backup only asks for these and the selected ones. */
    private val visibleFuels: () -> Collection<FuelType> = { emptyList() },
    /** Compare the lists with the stations known to exist, to notice when some are missing. */
    private val checkLists: Boolean = false,
    /** Past days of the open data service, for when neither it nor the website give today's prices. */
    history: FuelHistoryService? = null,
    private val now: () -> Long = System::currentTimeMillis
) : FuelRepository {

    private val ministry = MinistrySource(apiService, diskCache, history, checkLists, now)
    private val website = WebsiteSource(geoportal, geoportalCache, now)
    private val mutex = Mutex()

    /** What the last queries used. Read without [mutex], which is held while the prices download. */
    private val shown = ConcurrentHashMap<String, ProvincePrices>()
    private var savedOffered = false

    private class Area(val latitude: Double, val longitude: Double, val radiusKm: Double) {
        val provinces = ProvinceGrid.provincesToAsk(latitude, longitude, radiusKm)
    }

    override suspend fun clearCache(): Unit = withContext(Dispatchers.IO) {
        mutex.withLock {
            shown.clear()
            savedOffered = false
            ministry.clear()
            website.clear()
        }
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
        comparisonFuel: FuelType?,
        onlyLoaded: Boolean
    ): Result<NearbyStationsResult> = withContext(Dispatchers.IO) {
        try {
            val area = Area(userLat, userLon, radiusKm)
            val loaded = if (onlyLoaded) alreadyShown(area, selectedFuels)
                else mutex.withLock { load(area, selectedFuels, forceRefresh) }
            Result.success(StationQuery(userLat, userLon, radiusKm, selectedFuels, sortOption, searchQuery,
                onlyFavorites, favoriteIds, comparisonFuel).answer(loaded, now()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun alreadyShown(area: Area, fuels: Set<FuelType>) = LoadedPrices(area.provinces.map { code ->
        shown[code]?.takeIf { it.fuels == null || it.fuels.containsAll(fuels) } ?: throw NotLoadedYetException()
    }, warning = null)

    /** Call with [mutex] held. */
    private suspend fun load(area: Area, selectedFuels: Set<FuelType>, forceRefresh: Boolean): LoadedPrices {
        website.readCache()
        val fuels = selectedFuels + visibleFuels()
        if (!ministry.asked && !forceRefresh) savedOnOpening(area, fuels)?.let { savedOffered = true; return it }
        // The refresh that follows those saved prices only needs the old and the missing ones.
        val refreshAll = forceRefresh && (ministry.asked || !savedOffered)
        val answers = coroutineScope {
            area.provinces.map { code ->
                async {
                    try {
                        Result.success(find(code, area, fuels, refreshAll))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                }
            }.awaitAll()
        }
        website.writeCache()
        area.provinces.zip(answers).forEach { (code, answer) -> answer.onSuccess { shown[code] = it } }
        val found = answers.mapNotNull { it.getOrNull() }
        if (found.isEmpty()) {
            val errors = answers.mapNotNull { it.exceptionOrNull() }
            throw errors.find { it is MinistryEmptyException } ?: errors.first()
        }
        val warnings = found.mapNotNullTo(mutableSetOf()) { it.warning }
        if (found.size < answers.size) warnings += R.string.prices_area_missing
        return LoadedPrices(found, WARNINGS.firstOrNull { it in warnings })
    }

    /**
     * Render saved prices immediately, even if the next network request times out. Not only for the
     * query that read them: on opening, another one replaces it before its answer is shown.
     */
    private fun savedOnOpening(area: Area, fuels: Set<FuelType>): LoadedPrices? {
        val saved = area.provinces.map { code ->
            // The website's saved prices may be newer than the saved list.
            listOfNotNull(ministry.saved(code), website.alone(website.saved(code, fuels))).maxByOrNull { it.savedAt }
                ?.also { shown[code] = it }
        }
        val known = saved.filterNotNull()
        if (known.isEmpty() || (known.size == saved.size && known.none(ministry::isStale))) return null
        return LoadedPrices(known, R.string.prices_showing_saved_while_updating, refreshRequired = true)
    }

    /** The open data service first; if it fails, or its list lacks stations around, the backups. */
    private suspend fun find(code: String, area: Area, fuels: Set<FuelType>, forceRefresh: Boolean): ProvincePrices {
        val prices = try {
            ministry.load(code, forceRefresh, hasBackup = website.knows(code))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return fallBack(code, null, area, fuels, forceRefresh) ?: throw e
        }
        if (prices.warning in FAILURES || hasHole(code, prices, area)) {
            return fallBack(code, prices, area, fuels, forceRefresh) ?: prices
        }
        website.forget(code)
        return prices
    }

    /**
     * Without today's list: the website if it answers everything. If not, the stations of the last
     * complete list, with whatever prices the website did give on top of the older ones.
     */
    private suspend fun fallBack(
        code: String, saved: ProvincePrices?, area: Area, fuels: Set<FuelType>, forceRefresh: Boolean
    ): ProvincePrices? {
        val currentTime = now()
        val complete = saved?.takeIf { !ministry.isTooShort(code, it.stations) && !hasHole(code, it, area) }
        val answers = website.ask(code, fuels, forceRefresh)
        website.alone(answers)?.takeIf { currentTime - it.savedAt < DAY_MILLIS }?.let { return it }
        val base = complete?.takeIf { currentTime - it.savedAt < 3 * DAY_MILLIS }
            ?: ministry.pastDay(code)?.takeIf { !hasHole(code, it, area) && it.savedAt > (complete?.savedAt ?: 0L) }
            ?: complete
        val merged = website.onTopOf(base ?: saved, answers)
        return if (base != null) merged ?: base
            else (merged ?: saved)?.copy(warning = R.string.prices_ministry_incomplete)
    }

    private fun hasHole(code: String, prices: ProvincePrices, area: Area) = checkLists &&
        ProvinceGrid.hasHoleNear(code, prices.stations, area.latitude, area.longitude, area.radiusKm)

    private companion object {
        const val DAY_MILLIS = 86_400_000L

        /** The open data service did not give today's prices. */
        val FAILURES = setOf(R.string.prices_ministry_empty, R.string.prices_ministry_incomplete,
            R.string.prices_update_failed_showing_saved)

        /** Each province can have its own; only the first of these is shown. */
        val WARNINGS = listOf(R.string.prices_area_missing, R.string.prices_ministry_incomplete,
            R.string.prices_partly_from_geoportal, R.string.prices_from_past_day,
            R.string.prices_from_geoportal_saved, R.string.prices_update_failed_showing_saved,
            R.string.prices_ministry_empty, R.string.prices_from_geoportal, R.string.prices_updated_not_saved)
    }
}
