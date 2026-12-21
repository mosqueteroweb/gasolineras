package com.gasolineras.app

import com.gasolineras.app.data.api.FuelApiResponse
import com.gasolineras.app.data.api.FuelApiService
import com.gasolineras.app.data.api.FuelHistoryService
import com.gasolineras.app.data.api.FuelStationDto
import com.gasolineras.app.data.api.GeoportalApi
import com.gasolineras.app.data.api.GeoportalQuery
import com.gasolineras.app.data.api.GeoportalResponse
import com.gasolineras.app.data.api.GeoportalResult
import com.gasolineras.app.data.api.GeoportalStation
import com.gasolineras.app.data.api.ProvinceGrid
import com.gasolineras.app.data.local.GeoportalCache
import com.gasolineras.app.data.local.StationCache
import com.gasolineras.app.data.repository.FuelRepositoryImpl
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.SortOption
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import com.gasolineras.app.data.repository.MinistryEmptyException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FuelRepositoryTest {
    @get:Rule val folder = TemporaryFolder()
    private val madrid = station("madrid", "40,416775", "-3,703790")
    private val barcelona = station("barcelona", "41,3874", "2,1686")
    private val response = FuelApiResponse("22/10/2026 22:48:28", listOf(madrid, barcelona))
    private var time = 1_800_000_000_000L

    private class Api(var fetch: suspend () -> FuelApiResponse) : FuelApiService {
        val calls = AtomicInteger()
        override suspend fun getAllStations(): FuelApiResponse { calls.incrementAndGet(); return fetch() }
    }

    private fun station(id: String, lat: String, lon: String, price: String = "0,95") = FuelStationDto(
        id = id, rotulo = "REPSOL", latitud = lat, longitud = lon,
        precioGLP = price, precioG95 = "1,70", tipoVenta = "P"
    )

    private suspend fun FuelRepositoryImpl.near(lat: Double = 40.416775, lon: Double = -3.703790,
        refresh: Boolean = false, favorites: Set<String> = emptySet(), onlyFavorites: Boolean = false) =
        getNearbyStations(lat, lon, 10.0, setOf(FuelType.GLP), SortOption.CHEAPEST,
            onlyFavorites = onlyFavorites, favoriteIds = favorites, forceRefresh = refresh)

    @Test fun restartWithoutNetworkRestoresStationsAndDate() = runBlocking {
        val cache = StationCache(folder.newFile("stations.json"))
        val online = Api { response }
        FuelRepositoryImpl(online, cache) { time }.near().getOrThrow()
        val offline = Api { throw IOException("offline") }
        val data = FuelRepositoryImpl(offline, cache) { time }.near().getOrThrow()
        assertEquals(listOf("madrid"), data.stations.map { it.id })
        assertEquals(response.date, data.officialDate)
        assertEquals(time, data.savedAtMillis)
        assertEquals(0, offline.calls.get())
    }

    @Test fun failedForcedRefreshKeepsPersistentResponseAndWarns() = runBlocking {
        val cache = StationCache(folder.newFile("stations.json"))
        val api = Api { response }
        val repo = FuelRepositoryImpl(api, cache) { time }
        repo.near().getOrThrow()
        api.fetch = { throw IOException("DNS details must not reach the UI") }
        time += 60_000L
        val data = repo.near(refresh = true).getOrThrow()
        assertNotNull(data.warningRes)
        assertEquals(R.string.prices_update_failed_showing_saved, data.warningRes)
        assertEquals(listOf("madrid"), data.stations.map { it.id })
        assertEquals(time - 60_000L, cache.read()!!.savedAt)
        assertNotNull(repo.near().getOrThrow().warningRes)
    }

    @Test fun expiredDiskCacheRemainsUsableOfflineAndRetriesWhenRequested() = runBlocking {
        val cache = StationCache(folder.newFile("stations.json"))
        cache.write(StationCache.Snapshot(time - 86_400_000, response))
        val api = Api { throw IOException("offline") }
        val repo = FuelRepositoryImpl(api, cache) { time }
        val restored = repo.near().getOrThrow()
        assertTrue(restored.refreshRequired)
        assertEquals(0, api.calls.get()) // Show disk data before attempting a possibly slow network request.
        assertNotNull(repo.near(refresh = true).getOrThrow().warningRes)
        repo.near().getOrThrow()
        assertEquals(1, api.calls.get()) // Local filters do not repeatedly retry a failed download.
        api.fetch = { response }
        val recovered = repo.near(refresh = true).getOrThrow()
        assertNull(recovered.warningRes)
        assertEquals(time, recovered.savedAtMillis)
    }

    @Test fun emptyResponseDoesNotOverwriteValidCache() = runBlocking {
        val cache = StationCache(folder.newFile("stations.json"))
        val api = Api { response }
        val repo = FuelRepositoryImpl(api, cache) { time }
        repo.near().getOrThrow()
        api.fetch = { FuelApiResponse("bad", emptyList()) }
        assertEquals(R.string.prices_ministry_empty, repo.near(refresh = true).getOrThrow().warningRes)
        assertEquals(response.date, cache.read()!!.response.date)
        api.fetch = { response }
        assertNull(repo.near(refresh = true).getOrThrow().warningRes)
    }

    @Test fun emptyResponseWithoutSavedPricesIsToldApartFromBeingOffline() = runBlocking {
        val repo = FuelRepositoryImpl(Api { FuelApiResponse("now", emptyList()) })
        assertTrue(repo.near().exceptionOrNull() is MinistryEmptyException)
    }

    @Test fun movingDuringARefreshJoinsTheSameDownloadInsteadOfRestartingIt() = runBlocking {
        val api = Api { response }
        val repo = FuelRepositoryImpl(api)
        repo.near().getOrThrow()
        val started = CompletableDeferred<Unit>()
        val finish = CompletableDeferred<Unit>()
        api.fetch = { started.complete(Unit); finish.await(); response.copy(date = "new") }
        val superseded = launch { repo.near(refresh = true) }
        started.await()
        superseded.cancelAndJoin()
        val moved = async { repo.near(41.3874, 2.1686, refresh = true) }
        finish.complete(Unit)
        assertEquals("new", moved.await().getOrThrow().officialDate)
        assertEquals(2, api.calls.get()) // The first load plus one refresh.
    }

    @Test fun malformedResponseDoesNotOverwriteValidCache() = runBlocking {
        val api = Api { response }
        val repo = FuelRepositoryImpl(api)
        repo.near().getOrThrow()
        api.fetch = { FuelApiResponse(null, listOf(madrid.copy(latitud = "invalid"))) }
        assertEquals("madrid", repo.near(refresh = true).getOrThrow().stations.single().id)
    }

    @Test fun corruptedCacheAllowsOnlineRecovery() = runBlocking {
        val file = folder.newFile("broken.json").apply { writeText("{not valid JSON") }
        val api = Api { response }
        val data = FuelRepositoryImpl(api, StationCache(file)) { time }.near().getOrThrow()
        assertEquals("madrid", data.stations.single().id)
        assertNotNull(StationCache(file).read())
    }

    @Test fun noCacheAndNoNetworkReturnsFailure() = runBlocking {
        val api = Api { throw IOException("offline") }
        assertTrue(FuelRepositoryImpl(api).near().isFailure)
    }

    @Test fun nearestStationDistanceIgnoresFiltersToDetectBeingOutsideSpain() = runBlocking {
        val repo = FuelRepositoryImpl(Api { response })
        // Paris: no station within the radius, and the nearest Spanish one (Barcelona) is ~830 km away.
        val paris = repo.near(48.8566, 2.3522, onlyFavorites = true).getOrThrow()
        assertTrue(paris.stations.isEmpty())
        assertTrue(paris.nearestStationMeters!! > 800_000.0)
        assertEquals(0.0, repo.near().getOrThrow().nearestStationMeters!!, 0.01)
    }

    @Test fun movingCitiesRecalculatesCachedDistancesAndBothViews() = runBlocking {
        val api = Api { response }
        val repo = FuelRepositoryImpl(api)
        val first = repo.near().getOrThrow()
        val next = repo.near(41.3874, 2.1686).getOrThrow()
        assertEquals("madrid", first.stations.single().id)
        assertEquals("barcelona", next.stations.single().id)
        assertEquals(0.0, next.stations.single().distanceMeters!!, 0.01)
        assertEquals(next.stations, next.mapStations)
        assertEquals(1, api.calls.get())
    }

    @Test fun favoriteRemovalRecalculatesMinimumPrice() = runBlocking {
        val cheap = madrid.copy(id = "cheap", precioGLP = "0,80")
        val api = Api { FuelApiResponse(null, listOf(cheap, madrid)) }
        val repo = FuelRepositoryImpl(api)
        assertEquals(0.8, repo.near().getOrThrow().minPricePerFuel[FuelType.GLP]!!, 0.001)
        val favorites = repo.near(favorites = setOf("madrid"), onlyFavorites = true).getOrThrow()
        assertEquals(0.95, favorites.minPricePerFuel[FuelType.GLP]!!, 0.001)
        assertTrue(repo.near(onlyFavorites = true).getOrThrow().stations.isEmpty())
    }

    @Test fun concurrentQueriesShareOneDownload() = runBlocking {
        val api = Api { delay(100); response }
        val repo = FuelRepositoryImpl(api)
        val first = async { repo.near() }
        val second = async { repo.near(41.3874, 2.1686) }
        assertEquals("madrid", first.await().getOrThrow().stations.single().id)
        assertEquals("barcelona", second.await().getOrThrow().stations.single().id)
        assertEquals(1, api.calls.get())
    }

    @Test fun cancellationIsNotReportedAsAnOfflineSuccess() = runBlocking {
        val api = Api { response }
        val repo = FuelRepositoryImpl(api)
        repo.near().getOrThrow()
        api.fetch = { throw CancellationException("superseded query") }
        try {
            repo.near(refresh = true)
            fail("Cancellation must propagate")
        } catch (_: CancellationException) { }
    }

    @Test fun comparisonUsesChosenFuelInsteadOfCheapestDifferentProduct() = runBlocking {
        val first = madrid.copy(id = "cheapGas", precioG95 = "1,40", precioGLP = "1,10")
        val second = madrid.copy(id = "cheapGlp", precioG95 = "1,80", precioGLP = "0,80")
        val repo = FuelRepositoryImpl(Api { response.copy(stations = listOf(first, second)) }) { time }
        suspend fun sorted(fuel: FuelType) = repo.getNearbyStations(40.416775, -3.703790, 10.0,
            setOf(FuelType.GLP, FuelType.GASOLINA_95_E5), SortOption.CHEAPEST,
            comparisonFuel = fuel).getOrThrow()
        assertEquals("cheapGas", sorted(FuelType.GASOLINA_95_E5).stations.first().id)
        assertEquals("cheapGlp", sorted(FuelType.GLP).stations.first().id)
        assertEquals(1.4, sorted(FuelType.GASOLINA_95_E5).minPrice!!, 0.0001)
    }

    @Test fun explicitClearRemovesDiskAndMemoryAndNextQueryReloads() = runBlocking {
        val cache = StationCache(folder.newFile("clear.json"))
        val api = Api { response }
        val repo = FuelRepositoryImpl(api, cache) { time }
        repo.near().getOrThrow()
        repo.clearCache()
        assertNull(cache.read())
        repo.near().getOrThrow()
        assertEquals(2, api.calls.get())
    }

    private class Website(var fail: Boolean = false) : GeoportalApi {
        val asked = java.util.concurrent.CopyOnWriteArrayList<String>()
        override suspend fun search(query: GeoportalQuery): GeoportalResponse {
            asked += "${query.province}-${query.product}"
            if (fail) throw IOException("website down")
            val station = GeoportalStation("madrid", "REPSOL", "Calle", "28001", "Madrid", "MADRID", "L-D: 24H",
                40.416775, -3.703790, "P", "D", "19/12/2026", "15:00")
            return GeoportalResponse(if (query.province != "28") emptyList()
                else listOf(GeoportalResult(if (query.product == "17") 0.91 else 1.55, station)))
        }
    }

    private fun withWebsite(api: Api, site: Website, cache: StationCache? = null,
        websiteCache: GeoportalCache? = null) =
        FuelRepositoryImpl(api, cache, site, websiteCache, { listOf(FuelType.GASOLINA_95_E5, FuelType.GLP) }) { time }

    @Test fun websiteReplacesSavedPricesWhileTheServiceIsEmptyAndLeavesWhenItReturns() = runBlocking {
        val api = Api { response }
        val site = Website()
        val repo = withWebsite(api, site)
        assertEquals(0.95, repo.near().getOrThrow().stations.single().prices[FuelType.GLP]!!, 0.0001)
        assertTrue(site.asked.isEmpty())
        api.fetch = { FuelApiResponse("now", emptyList()) }
        time += 60_000L
        val data = repo.near(refresh = true).getOrThrow()
        assertEquals(R.string.prices_from_geoportal, data.warningRes)
        assertEquals(time, data.savedAtMillis)
        assertEquals(mapOf(FuelType.GASOLINA_95_E5 to 1.55, FuelType.GLP to 0.91), data.stations.single().prices)
        val asked = site.asked.size
        repo.near(refresh = true).getOrThrow()
        assertEquals(asked, site.asked.size) // Asked again only after five minutes.
        time += 300_000L
        repo.near(refresh = true).getOrThrow()
        assertEquals(asked * 2, site.asked.size)
        api.fetch = { response }
        val back = repo.near(refresh = true).getOrThrow()
        assertNull(back.warningRes)
        assertEquals(0.95, back.stations.single().prices[FuelType.GLP]!!, 0.0001)
    }

    @Test fun websiteServesAFirstInstallAndFiltersDoNotRepeatTheFailingService() = runBlocking {
        val api = Api { throw IOException("timeout") }
        val repo = withWebsite(api, Website())
        assertEquals("madrid", repo.near().getOrThrow().stations.single().id)
        repo.near().getOrThrow()
        assertEquals(1, api.calls.get())
    }

    @Test fun savedPricesStayWhenTheWebsiteFailsToo() = runBlocking {
        val api = Api { response }
        val repo = withWebsite(api, Website(fail = true))
        repo.near().getOrThrow()
        api.fetch = { FuelApiResponse("now", emptyList()) }
        val data = repo.near(refresh = true).getOrThrow()
        assertEquals(R.string.prices_ministry_empty, data.warningRes)
        assertEquals(0.95, data.stations.single().prices[FuelType.GLP]!!, 0.0001)
    }

    @Test fun provincesComeFromThePosition() {
        assertEquals(setOf("28"), ProvinceGrid.provincesNear(40.4168, -3.7038, 3.0))
        assertTrue(ProvinceGrid.provincesNear(40.03, -3.60, 25.0).containsAll(listOf("28", "45")))
        assertEquals(setOf("38"), ProvinceGrid.provincesNear(28.4636, -16.2518, 10.0))
        assertTrue(ProvinceGrid.provincesNear(48.8566, 2.3522, 100.0).isEmpty())
    }

    @Test fun incompleteNationalListGivesWayToTheWebsite() = runBlocking {
        val cache = StationCache(folder.newFile("stations.json"))
        val api = Api { response.copy(stations = listOf(madrid)) }
        val site = Website()
        val repo = FuelRepositoryImpl(api, cache, site, minimumStations = 2) { time }
        assertEquals(R.string.prices_from_geoportal, repo.near().getOrThrow().warningRes)
        assertNull(cache.read())
        site.fail = true
        time += 3_600_000L
        // Not fetched within five minutes, but the website's last answer is still the best there is.
        assertEquals(R.string.prices_from_geoportal_saved, repo.near(refresh = true).getOrThrow().warningRes)
        api.fetch = { response }
        assertNull(repo.near(refresh = true).getOrThrow().warningRes)
        assertNotNull(cache.read())
        api.fetch = { response.copy(stations = listOf(madrid)) }
        val kept = repo.near(41.3874, 2.1686, refresh = true).getOrThrow()
        assertEquals(R.string.prices_ministry_incomplete, kept.warningRes)
        assertEquals("barcelona", kept.stations.single().id)
    }

    @Test fun websitePricesSurviveARestartWithoutConnection() = runBlocking {
        val cache = StationCache(folder.newFile("stations.json"))
        val file = folder.newFile("geoportal.json")
        val api = Api { response }
        withWebsite(api, Website(), cache, GeoportalCache(file)).near().getOrThrow()
        time += 3_600_000L
        api.fetch = { FuelApiResponse("now", emptyList()) }
        withWebsite(api, Website(), cache, GeoportalCache(file)).near(refresh = true).getOrThrow()
        val websiteTime = time
        time += 3_600_000L

        api.fetch = { throw IOException("offline") }
        val restarted = withWebsite(api, Website(fail = true), cache, GeoportalCache(file))
        val opened = restarted.near().getOrThrow()
        assertTrue(opened.refreshRequired)
        assertEquals(0.91, opened.stations.single().prices[FuelType.GLP]!!, 0.0001)
        val data = restarted.near(refresh = true).getOrThrow()
        assertEquals(R.string.prices_from_geoportal_saved, data.warningRes)
        assertEquals(websiteTime, data.savedAtMillis)
        assertEquals(0.91, data.stations.single().prices[FuelType.GLP]!!, 0.0001)
        // Somewhere the website was not asked about, the national list is all there is.
        assertEquals("barcelona", restarted.near(41.3874, 2.1686).getOrThrow().stations.single().id)

        api.fetch = { response }
        assertNull(restarted.near(refresh = true).getOrThrow().warningRes)
        assertTrue(GeoportalCache(file).read().isEmpty())
    }

    @Test fun clearingPricesAlsoClearsTheWebsiteOnes() = runBlocking {
        val file = folder.newFile("geoportal.json")
        val repo = withWebsite(Api { throw IOException("down") }, Website(), null, GeoportalCache(file))
        repo.near().getOrThrow()
        assertEquals(2, GeoportalCache(file).read().size)
        repo.clearCache()
        assertTrue(GeoportalCache(file).read().isEmpty())
    }

    /** Every station the grid knows of within 30 km of Valdemoro, at the centre of its cell. */
    private fun valdemoroStations(southOnly: Boolean? = null) = ProvinceGrid.countsNear(40.187, -3.675, 30.0)
        .filter { (cell, _) -> southOnly == null || (cell.first < 402) == southOnly }
        .flatMap { (cell, count) -> List(count) { index ->
            station("${cell.first}/${cell.second}/$index", "${cell.first / 10.0 + 0.05}", "${cell.second / 10.0 + 0.05}")
                .copy(precioDiesel = "1,40")
        } }

    @Test fun aHoleAroundTheUserIsNoticed() {
        val all = valdemoroStations().mapNotNull { it.toDomain() }
        assertFalse(ProvinceGrid.hasHoleNear(all, 40.187, -3.675, 25.0))
        assertFalse(ProvinceGrid.hasHoleNear(all.filterIndexed { index, _ -> index % 20 != 0 }, 40.187, -3.675, 25.0))
        val north = valdemoroStations(southOnly = false).mapNotNull { it.toDomain() }
        assertTrue(ProvinceGrid.hasHoleNear(north, 40.187, -3.675, 25.0))
        assertTrue(ProvinceGrid.hasHoleNear(north, 40.187, -3.675, 3.0))
        assertFalse(ProvinceGrid.hasHoleNear(north, 48.8566, 2.3522, 25.0)) // Outside Spain nothing is missing.
    }

    @Test fun listWithAHoleNearbyGivesWayToTheWebsiteEvenIfItWasSavedBefore() = runBlocking {
        val cache = StationCache(folder.newFile("stations.json"))
        val north = response.copy(stations = valdemoroStations(southOnly = false))
        cache.write(StationCache.Snapshot(time, north))
        val api = Api { north }
        val site = Website()
        val repo = FuelRepositoryImpl(api, cache, site, checkArea = true) { time }
        suspend fun valdemoro(refresh: Boolean) = repo.getNearbyStations(40.187, -3.675, 25.0, setOf(FuelType.GLP),
            SortOption.CHEAPEST, forceRefresh = refresh).getOrThrow()
        assertEquals(R.string.prices_from_geoportal, valdemoro(false).warningRes)
        site.fail = true
        time += 3_600_000L
        assertEquals(R.string.prices_ministry_incomplete, valdemoro(true).warningRes)
        api.fetch = { response.copy(stations = valdemoroStations()) }
        assertNull(valdemoro(true).warningRes)
    }

    private class History(var answers: Map<String, FuelApiResponse>, var fail: Boolean = false) : FuelHistoryService {
        val asked = java.util.concurrent.CopyOnWriteArrayList<String>()
        override suspend fun getStationsOn(day: String): FuelApiResponse {
            asked += day
            if (fail) throw IOException("history down")
            return answers[day] ?: FuelApiResponse(day, emptyList())
        }
    }

    @Test fun savedListWithAHoleGivesWayToThePastDayWhenEverythingFails() = runBlocking {
        time = 1_797_722_245_000L // 20-12-2026 00:17 in Madrid, with yesterday's list still empty.
        val file = folder.newFile("stations.json")
        StationCache(file).write(StationCache.Snapshot(time - 20_000_000L,
            response.copy(stations = valdemoroStations(southOnly = false))))
        val api = Api { FuelApiResponse("now", emptyList()) }
        val history = History(mapOf("18-12-2026" to FuelApiResponse("18/12/2026 0:00:00", valdemoroStations())))
        suspend fun FuelRepositoryImpl.valdemoro(refresh: Boolean) = getNearbyStations(40.187, -3.675, 25.0,
            setOf(FuelType.GLP), SortOption.CHEAPEST, forceRefresh = refresh).getOrThrow()
        val repo = FuelRepositoryImpl(api, StationCache(file), Website(fail = true), checkArea = true, history = history) { time }
        assertTrue(repo.valdemoro(false).refreshRequired)
        val data = repo.valdemoro(true)
        assertEquals(R.string.prices_from_past_day, data.warningRes)
        assertEquals("18/12/2026 0:00:00", data.officialDate)
        assertTrue(data.stations.any { it.latitude < 40.187 })
        assertEquals(listOf("19-12-2026", "18-12-2026"), history.asked.toList())
        repo.valdemoro(false)
        time += 600_000L
        repo.valdemoro(true)
        assertEquals(2, history.asked.size) // 12 MB are not downloaded again on every retry.

        // Reopened without connection, the complete list is the saved one.
        history.fail = true
        api.fetch = { throw IOException("offline") }
        val restarted = FuelRepositoryImpl(api, StationCache(file), Website(fail = true), checkArea = true, history = history) { time }
        assertTrue(restarted.valdemoro(false).stations.any { it.latitude < 40.187 })
        val offline = restarted.valdemoro(true)
        assertEquals(R.string.prices_update_failed_showing_saved, offline.warningRes)
        assertTrue(offline.stations.any { it.latitude < 40.187 })
        assertEquals(2, history.asked.size)

        api.fetch = { response.copy(stations = valdemoroStations()) }
        assertNull(repo.valdemoro(true).warningRes)
    }

    @Test fun pastDayServesAFirstInstallButNeverReplacesACompleteSavedList() = runBlocking {
        val api = Api { throw IOException("timeout") }
        val history = History(emptyMap())
        val first = FuelRepositoryImpl(api, null, Website(fail = true), history = history) { time }
        assertTrue(first.near().isFailure)
        assertEquals(4, history.asked.size)
        assertTrue(first.near(refresh = true).isFailure)
        assertEquals(4, history.asked.size) // Nor are failures repeated at once.
        time += 120_000L
        history.answers = history.asked.associateWith { response }
        assertEquals(R.string.prices_from_past_day, first.near(refresh = true).getOrThrow().warningRes)
        assertEquals(R.string.prices_from_past_day, first.near().getOrThrow().warningRes)

        val asked = history.asked.size
        api.fetch = { response }
        val saved = FuelRepositoryImpl(api, null, Website(fail = true), history = history) { time }
        saved.near().getOrThrow()
        api.fetch = { FuelApiResponse("now", emptyList()) }
        assertEquals(R.string.prices_ministry_empty, saved.near(refresh = true).getOrThrow().warningRes)
        assertEquals(asked, history.asked.size)
    }

    @Test fun partialWebsiteGoesOnTopOfThePastDayAndOnlyTodaysPricesWinTheTrophy() = runBlocking {
        time = 1_797_762_000_000L // 20-12-2026 11:20 in Madrid.
        fun madridStation(id: String, glp: String) = station(id, "40,416775", "-3,703790", glp).copy(cp = "28001")
        val past = listOf(madridStation("madrid", "0,95"), madridStation("cheapBefore", "0,80"), madridStation("closed", "0,70"))
        val history = History(mapOf("19-12-2026" to FuelApiResponse("19/12/2026 0:00:00", past)))
        fun result(id: String, price: Double) = GeoportalResult(price, GeoportalStation(id, "REPSOL", "Calle", "28001",
            "Madrid", "MADRID", "L-D: 24H", 40.416775, -3.703790, "P", "D", "20/12/2026", "11:00"))
        var answered = "1" // First the website only knows about petrol 95.
        val site = object : GeoportalApi {
            override suspend fun search(query: GeoportalQuery): GeoportalResponse {
                if (query.product != answered) throw IOException("503")
                return GeoportalResponse(if (query.province != "28") emptyList() else
                    listOf(result("madrid", 1.01), result("cheapBefore", 1.02), result("new", 1.03)))
            }
        }
        val both = setOf(FuelType.GLP, FuelType.GASOLINA_95_E5)
        fun repo() = FuelRepositoryImpl(Api { FuelApiResponse("now", emptyList()) }, null, site, history = history) { time }
        suspend fun FuelRepositoryImpl.ask(fuels: Set<FuelType>) =
            getNearbyStations(40.416775, -3.703790, 3.0, fuels, SortOption.CHEAPEST, forceRefresh = true).getOrThrow()

        val petrol = repo().ask(both)
        assertEquals(R.string.prices_partly_from_geoportal, petrol.warningRes)
        // «closed» no longer sells petrol 95 and «new» has no LPG price, so neither sells both.
        assertEquals(setOf("madrid", "cheapBefore"), petrol.stations.map { it.id }.toSet())
        val first = petrol.stations.first { it.id == "madrid" }
        assertEquals(1.01, first.prices[FuelType.GASOLINA_95_E5]!!, 0.0001)
        assertNull(first.oldPriceDay(FuelType.GASOLINA_95_E5))
        assertEquals("19/12", first.oldPriceDay(FuelType.GLP))
        // Every LPG price is old, so the cheapest of them still gets the trophy.
        assertEquals(listOf("cheapBefore"), petrol.stations.filter { it.isCheapestFor(FuelType.GLP, petrol.minPricePerFuel) }.map { it.id })

        answered = "17"
        val lpg = repo().ask(both)
        assertEquals(setOf("madrid", "cheapBefore"), lpg.stations.map { it.id }.toSet())
        assertEquals(1.01, lpg.minPricePerFuel[FuelType.GLP]!!, 0.0001)
        assertTrue(lpg.stations.all { it.oldPriceDay(FuelType.GASOLINA_95_E5) == "19/12" })
    }

    @Test fun olderPriceDoesNotBeatTodaysInAnotherProvince() = runBlocking {
        time = 1_797_762_000_000L
        val toledo = station("toledo", "40,20", "-3,70", "0,50").copy(cp = "45001")
        val madridSouth = station("south", "40,21", "-3,70", "0,95").copy(cp = "28300")
        val history = History(mapOf("19-12-2026" to FuelApiResponse("19/12/2026 0:00:00", listOf(toledo, madridSouth))))
        val site = object : GeoportalApi {
            override suspend fun search(query: GeoportalQuery): GeoportalResponse {
                if (query.province != "28") throw IOException("503")
                return GeoportalResponse(listOf(GeoportalResult(0.91, GeoportalStation("south", "REPSOL", "Calle", "28300",
                    "Aranjuez", "MADRID", "L-D: 24H", 40.21, -3.70, "P", "D", "20/12/2026", "11:00"))))
            }
        }
        val data = FuelRepositoryImpl(Api { FuelApiResponse("now", emptyList()) }, null, site, history = history) { time }
            .getNearbyStations(40.19, -3.70, 10.0, setOf(FuelType.GLP), SortOption.CHEAPEST, forceRefresh = true).getOrThrow()
        assertEquals(listOf("toledo", "south"), data.stations.map { it.id })
        assertEquals(listOf("south"), data.stations.filter { it.isCheapestFor(FuelType.GLP, data.minPricePerFuel) }.map { it.id })
    }

    @Test fun loadedPricesAnswerANewFilterWhileTheListDownloads() = runBlocking {
        val gate = CompletableDeferred<FuelApiResponse>()
        val api = Api { response }
        val repo = FuelRepositoryImpl(api) { time }
        suspend fun loaded(lat: Double, lon: Double) = repo.getNearbyStations(lat, lon, 10.0, setOf(FuelType.GASOLINA_95_E5),
            SortOption.CHEAPEST, onlyLoaded = true)
        assertTrue(loaded(40.416775, -3.703790).isFailure)
        assertEquals(0, api.calls.get())
        repo.near().getOrThrow()
        api.fetch = { gate.await() }
        val refresh = async { repo.near(refresh = true) }
        while (api.calls.get() < 2) delay(5)
        kotlinx.coroutines.withTimeout(2_000) {
            assertEquals(listOf("barcelona"), loaded(41.3874, 2.1686).getOrThrow().stations.map { it.id })
        }
        assertTrue(refresh.isActive)
        gate.complete(response)
        assertEquals(listOf("madrid"), refresh.await().getOrThrow().stations.map { it.id })
        assertEquals(2, api.calls.get())
        repo.clearCache()
        assertTrue(loaded(40.416775, -3.703790).isFailure)
    }

    @Test fun loadedWebsitePricesDoNotAnswerForOtherProvincesOrFuels() = runBlocking {
        val site = object : GeoportalApi {
            override suspend fun search(query: GeoportalQuery) = GeoportalResponse(if (query.province != "28") emptyList() else
                listOf(GeoportalResult(0.9, GeoportalStation("madrid", "REPSOL", "Calle", "28001", "Madrid", "MADRID",
                    "L-D: 24H", 40.416775, -3.703790, "P", "D", "20/12/2026", "11:00"))))
        }
        val repo = FuelRepositoryImpl(Api { throw IOException("503") }, null, site) { time }
        repo.getNearbyStations(40.416775, -3.703790, 3.0, setOf(FuelType.GLP), SortOption.CHEAPEST).getOrThrow()
        suspend fun loaded(lat: Double, lon: Double, fuel: FuelType) =
            repo.getNearbyStations(lat, lon, 3.0, setOf(fuel), SortOption.CHEAPEST, onlyLoaded = true)
        assertEquals(1, loaded(40.416775, -3.703790, FuelType.GLP).getOrThrow().stations.size)
        assertTrue(loaded(40.416775, -3.703790, FuelType.GASOLEO_A).isFailure)
        assertTrue(loaded(41.3874, 2.1686, FuelType.GLP).isFailure)
    }

    @Test fun savedPricesAreOfferedUntilADownloadIsTried() = runBlocking {
        val cache = StationCache(folder.newFile("stations.json"))
        FuelRepositoryImpl(Api { response }, cache) { time }.near().getOrThrow()
        time += 3 * 3_600_000L
        val api = Api { response }
        val repo = FuelRepositoryImpl(api, cache) { time }
        repeat(2) { // The answer of the first one is lost when a second query replaces it.
            val data = repo.near().getOrThrow()
            assertTrue(data.refreshRequired)
            assertEquals(listOf("madrid"), data.stations.map { it.id })
        }
        assertEquals(0, api.calls.get())
        assertFalse(repo.near(refresh = true).getOrThrow().refreshRequired)
        assertFalse(repo.near().getOrThrow().refreshRequired)
        assertEquals(1, api.calls.get())
    }
}
