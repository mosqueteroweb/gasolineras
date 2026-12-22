package com.gasolineras.app.data.repository

import com.gasolineras.app.R
import com.gasolineras.app.data.api.FuelApiResponse
import com.gasolineras.app.data.api.FuelApiService
import com.gasolineras.app.data.api.FuelHistoryService
import com.gasolineras.app.data.api.ProvinceGrid
import com.gasolineras.app.data.local.ProvinceCache
import com.gasolineras.app.data.local.StationCache
import com.gasolineras.app.domain.model.GasStation
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * The Ministry's open data, one province at a time: in memory, on the phone and from the network.
 * The repository never asks for the same province twice at once.
 */
internal class MinistrySource(
    private val service: FuelApiService,
    private val cache: ProvinceCache?,
    /** Past days of the same service, for when neither it nor the website give today's prices. */
    private val history: FuelHistoryService?,
    /** Compare each list with the stations known to exist. */
    private val checkLists: Boolean,
    private val now: () -> Long
) {
    private class Province {
        var cacheRead = false
        var saved: ProvincePrices? = null
        var lastAttempt: Long? = null
        var lastError: Exception? = null
        var download: Download? = null
        var pastDay: ProvincePrices? = null
        var pastDownload: Deferred<ProvincePrices?>? = null
        var pastFailedAt: Long? = null
    }

    // A download outlives the query that asked for it: the prices can be asked for again (the car
    // moved, a filter changed) while they arrive, and the new query joins the same download.
    private class Download(val startedAt: Long, val response: Deferred<FuelApiResponse>)
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val turns = Semaphore(4)

    private val provinces = ConcurrentHashMap<String, Province>()

    /** Whether any download has been tried since Gass was opened. */
    @Volatile var asked = false
        private set

    private fun state(code: String): Province = provinces.getOrPut(code) { Province() }.also { state ->
        if (state.cacheRead) return@also
        state.cacheRead = true
        cache?.read(code)?.takeIf { it.savedAt <= now() + 60_000L }?.let { snapshot ->
            val stations = snapshot.response.toStations()
            if (stations.isNotEmpty()) state.saved = ProvincePrices(stations, snapshot.savedAt, snapshot.response.date)
        }
    }

    private fun FuelApiResponse.toStations() = stations.orEmpty().mapNotNull { it.toDomain() }

    fun saved(code: String): ProvincePrices? = state(code).saved

    fun isStale(prices: ProvincePrices): Boolean = now() - prices.savedAt >= CACHE_MILLIS

    /** Less stations than expected in the whole province. */
    fun isTooShort(code: String, stations: List<GasStation>) = checkLists && ProvinceGrid.isTooShort(code, stations)

    /** The latest prices, or the saved ones with a warning. Without saved ones, a failure is thrown. */
    suspend fun load(code: String, forceRefresh: Boolean, hasBackup: Boolean): ProvincePrices {
        val currentTime = now()
        val state = state(code)
        val saved = state.saved
        // With the backup on screen, a filter does not wait for the failing service again.
        if (saved == null && !forceRefresh && (hasBackup || state.pastDay != null)) state.lastError?.let { throw it }
        val arriving = state.download?.response?.isCancelled == false // Asked for by a query that was replaced.
        val retryAllowed = arriving || state.lastAttempt?.let { currentTime - it >= RETRY_MILLIS } ?: true
        if (!forceRefresh && saved != null && !(isStale(saved) && retryAllowed)) return saved
        asked = true
        state.lastAttempt = currentTime
        try {
            val response = awaitDownload(code, state, currentTime)
            if (response.stations.isNullOrEmpty()) throw MinistryEmptyException()
            val stations = response.toStations()
            require(stations.isNotEmpty()) { "La respuesta del Ministerio no contiene estaciones válidas." }
            val received = ProvincePrices(stations, currentTime, response.date)
            if (isTooShort(code, stations)) {
                // Half a list beats none, but it never replaces a longer one nor reaches the disk.
                if ((state.saved?.stations?.size ?: 0) <= stations.size) state.saved = received
                throw MinistryIncompleteException()
            }
            // Persist only a successful, usable response. Never erase valid data before a refresh.
            val persisted = runCatching { cache?.write(code, StationCache.Snapshot(currentTime, response)) }.isSuccess
            state.lastError = null
            state.pastDay = null
            return received.copy(warning = if (persisted) null else R.string.prices_updated_not_saved)
                .also { state.saved = it }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            state.lastError = e
            return (state.saved ?: throw e).copy(warning = when (e) {
                is MinistryEmptyException -> R.string.prices_ministry_empty
                is MinistryIncompleteException -> R.string.prices_ministry_incomplete
                else -> R.string.prices_update_failed_showing_saved
            }).also { state.saved = it }
        }
    }

    private suspend fun awaitDownload(code: String, state: Province, currentTime: Long): FuelApiResponse {
        val current = state.download?.takeIf {
            it.response.isActive || (!it.response.isCancelled && currentTime - it.startedAt < 120_000L)
        } ?: Download(currentTime, downloadScope.async { turns.withPermit { service.getStations(code) } })
            .also { state.download = it }
        val response = current.response.await()
        state.download = null
        return response
    }

    /** The last complete list of the past days, or null if there is none. */
    suspend fun pastDay(code: String): ProvincePrices? {
        val service = history ?: return null
        val currentTime = now()
        val state = state(code)
        if (state.pastDay == null && state.pastFailedAt?.let { currentTime - it in 0 until 120_000L } != true) {
            val running = state.pastDownload?.takeIf { !it.isCancelled }
                ?: downloadScope.async { downloadPastDay(service, code, currentTime) }.also { state.pastDownload = it }
            state.pastDay = running.await()
            state.pastDownload = null
            state.pastFailedAt = if (state.pastDay == null) currentTime else null
        }
        return state.pastDay
    }

    private suspend fun downloadPastDay(service: FuelHistoryService, code: String, currentTime: Long): ProvincePrices? {
        val madrid = TimeZone.getTimeZone("Europe/Madrid")
        val day = Calendar.getInstance(madrid, Locale.ROOT).apply {
            timeInMillis = currentTime
            listOf(Calendar.HOUR_OF_DAY, Calendar.MINUTE, Calendar.SECOND, Calendar.MILLISECOND).forEach { set(it, 0) }
        }
        val format = SimpleDateFormat("dd-MM-yyyy", Locale.ROOT).apply { timeZone = madrid }
        repeat(4) { // Just after midnight, yesterday's list may not be there yet.
            day.add(Calendar.DAY_OF_MONTH, -1)
            try {
                val response = turns.withPermit { service.getStationsOn(format.format(day.time), code) }
                val stations = response.toStations()
                if (stations.isNotEmpty() && !isTooShort(code, stations)) {
                    // Also kept for when there is no connection: it replaces a list with holes.
                    runCatching { cache?.write(code, StationCache.Snapshot(day.timeInMillis, response)) }
                    return ProvincePrices(stations, day.timeInMillis, response.date, R.string.prices_from_past_day)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return null // Without connection, the other days would fail as well.
            }
        }
        return null
    }

    fun clear() {
        provinces.values.forEach { it.download?.response?.cancel(); it.pastDownload?.cancel() }
        cache?.clear()
        provinces.clear()
        asked = false
    }

    private companion object {
        const val CACHE_MILLIS = 30 * 60 * 1000L
        const val RETRY_MILLIS = 30_000L
    }
}
