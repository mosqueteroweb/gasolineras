package com.gasolineras.app.data.repository

import com.gasolineras.app.R
import com.gasolineras.app.data.api.GeoportalApi
import com.gasolineras.app.data.api.GeoportalQuery
import com.gasolineras.app.data.api.GeoportalResult
import com.gasolineras.app.data.api.GeoportalSnapshot
import com.gasolineras.app.data.api.geoportalProduct
import com.gasolineras.app.data.local.GeoportalCache
import com.gasolineras.app.domain.model.FuelType
import com.gasolineras.app.domain.model.GasStation
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** The Ministry's website (Geoportal), only used where its open data fails. */
internal class WebsiteSource(
    private val api: GeoportalApi?,
    private val cache: GeoportalCache?,
    private val now: () -> Long
) {
    class Answer(val fetchedAt: Long, val results: List<GeoportalResult>)

    private val answers = ConcurrentHashMap<Pair<String, FuelType>, Answer>()
    private val failedAt = ConcurrentHashMap<Pair<String, FuelType>, Long>()
    private val turns = Semaphore(4)
    private var cacheRead = false
    @Volatile private var unsaved = false

    fun readCache() {
        if (cacheRead) return
        cacheRead = true
        cache?.read()?.filter { it.fetchedAt <= now() + 60_000L }?.forEach { saved ->
            FuelType.entries.find { it.name == saved.fuel }?.let { fuel ->
                answers[saved.province to fuel] = Answer(saved.fetchedAt, saved.results)
            }
        }
    }

    fun writeCache() {
        if (!unsaved) return
        unsaved = false
        runCatching { // Without space, they still serve until Gass is closed.
            if (answers.isEmpty()) cache?.clear() else cache?.write(answers.map { (key, prices) ->
                GeoportalSnapshot(key.first, key.second.name, prices.fetchedAt, prices.results)
            })
        }
    }

    fun knows(province: String): Boolean = answers.keys.any { it.first == province }

    fun saved(province: String, fuels: Set<FuelType>): Map<FuelType, Answer?> =
        fuels.associateWith { answers[province to it] }

    /** The prices of each fuel; null where the website has never answered. */
    suspend fun ask(province: String, fuels: Set<FuelType>, forceRefresh: Boolean): Map<FuelType, Answer?> {
        if (api == null) return emptyMap()
        val currentTime = now()
        return coroutineScope {
            fuels.map { fuel -> async { fuel to ask(api, province to fuel, currentTime, forceRefresh) } }.awaitAll()
        }.toMap()
    }

    private suspend fun ask(
        api: GeoportalApi, key: Pair<String, FuelType>, currentTime: Long, forceRefresh: Boolean
    ): Answer? {
        // The website renews its prices every five minutes.
        answers[key]?.takeIf { currentTime - it.fetchedAt in 0 until FRESH_MILLIS }?.let { return it }
        // Changing a filter does not wait again for a website that has just failed.
        if (!forceRefresh && failedAt[key]?.let { currentTime - it in 0 until 30_000L } == true) return answers[key]
        try {
            val response = turns.withPermit { api.search(GeoportalQuery(key.first, key.second.geoportalProduct)) }
            answers[key] = Answer(currentTime, response.results ?: throw IOException("Respuesta no válida del Geoportal"))
            unsaved = true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failedAt[key] = currentTime
        }
        return answers[key]
    }

    /** Null unless the website answered everything: with a fuel missing, stations would be too. */
    fun alone(answers: Map<FuelType, Answer?>): ProvincePrices? {
        val complete = answers.mapNotNull { (fuel, answer) -> answer?.let { fuel to it } }
        if (complete.isEmpty() || complete.size < answers.size) return null
        val stations = complete
            .flatMap { (fuel, answer) -> answer.results.map { fuel to it } }
            .filter { (_, result) -> result.station != null && result.price != null }
            .groupBy { (_, result) -> result.station?.id }
            .values.mapNotNull { sold ->
                sold.first().second.station?.toDomain(sold.associate { (fuel, result) -> fuel to (result.price ?: 0.0) })
            }
        if (stations.isEmpty()) return null
        val fetchedAt = complete.minOf { it.second.fetchedAt }
        return ProvincePrices(stations, fetchedAt, null,
            if (now() - fetchedAt < FRESH_MILLIS) R.string.prices_from_geoportal else R.string.prices_from_geoportal_saved,
            fuels = answers.keys)
    }

    /** [base] with the website's prices on top. Null if it has nothing newer. */
    fun onTopOf(base: ProvincePrices?, answers: Map<FuelType, Answer?>): ProvincePrices? {
        val newer = answers.mapNotNull { (fuel, answer) -> answer?.takeIf { it.fetchedAt > (base?.savedAt ?: 0L) }?.let { fuel to it } }
        if (newer.isEmpty()) return null
        val sold = newer.map { (fuel, answer) ->
            Triple(fuel, answer.fetchedAt, answer.results.filter { it.station?.id != null && (it.price ?: 0.0) > 0.0 }
                .associateBy { it.station?.id.orEmpty() })
        }
        val times = mutableMapOf<String, Map<FuelType, Long>>()
        fun merge(station: GasStation): GasStation {
            val prices = station.prices.toMutableMap()
            val priceTimes = mutableMapOf<FuelType, Long>()
            sold.forEach { (fuel, fetchedAt, results) ->
                val price = results[station.id]?.price
                if (price == null) prices.remove(fuel) // The website answered, and it is not sold there any more.
                else {
                    prices[fuel] = price
                    priceTimes[fuel] = fetchedAt
                }
            }
            if (priceTimes.isNotEmpty()) times[station.id] = priceTimes
            return station.copy(prices = prices)
        }
        val known = base?.stations.orEmpty()
        val knownIds = known.mapTo(HashSet()) { it.id }
        val added = sold.flatMap { it.third.values }.mapNotNull { it.station }.distinctBy { it.id }
            .filter { it.id !in knownIds }.mapNotNull { it.toDomain(emptyMap()) }
        return ProvincePrices((known + added).map(::merge), base?.savedAt ?: newer.minOf { it.second.fetchedAt },
            base?.officialDate, R.string.prices_partly_from_geoportal, times,
            fuels = if (base == null) newer.mapTo(HashSet()) { it.first } else base.fuels)
    }

    /** The open data has answered for this province: it is newer and has every fuel. */
    fun forget(province: String) {
        if (answers.keys.removeIf { it.first == province }) unsaved = true
    }

    fun clear() {
        failedAt.clear()
        answers.clear()
        unsaved = false
        cacheRead = true
        cache?.clear()
    }

    private companion object {
        const val FRESH_MILLIS = 300_000L
    }
}
