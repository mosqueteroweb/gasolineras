package com.gasolineras.app.data.local

import com.gasolineras.app.data.api.FuelApiResponse
import com.gasolineras.app.data.api.GeoportalSnapshot
import com.gasolineras.app.data.api.GeoportalSnapshots
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Last successful official response. Kept in filesDir, not Android's disposable cacheDir. */
class StationCache(private val file: File) {
    data class Snapshot(
        @SerializedName("savedAt") val savedAt: Long,
        @SerializedName("response") val response: FuelApiResponse
    )

    private val gson = Gson()

    fun read(): Snapshot? = try {
        if (!file.isFile || file.length() > 32L * 1024 * 1024) null else gson.fromJson(file.readText(), Snapshot::class.java)
            ?.takeIf { it.savedAt > 0 && !it.response.stations.isNullOrEmpty() }
    } catch (_: Exception) {
        null // A damaged cache must never prevent an online recovery.
    }

    fun clear() { check(!file.exists() || file.delete()) { "No se pudo borrar la consulta" } }

    fun write(snapshot: Snapshot) {
        file.writeAtomically(gson.toJson(snapshot))
    }
}

/** Last prices taken from the Ministry's website, for when there is no service nor connection. */
class GeoportalCache(private val file: File) {
    private val gson = Gson()

    fun read(): List<GeoportalSnapshot> = try {
        if (!file.isFile || file.length() > 32L * 1024 * 1024) emptyList()
        else gson.fromJson(file.readText(), GeoportalSnapshots::class.java)?.answers.orEmpty().filter { it.fetchedAt > 0 }
    } catch (_: Exception) {
        emptyList()
    }

    fun clear() { check(!file.exists() || file.delete()) { "No se pudo borrar la consulta" } }

    fun write(answers: List<GeoportalSnapshot>) = file.writeAtomically(gson.toJson(GeoportalSnapshots(answers)))
}

private fun File.writeAtomically(json: String) {
    val file = this
    file.parentFile?.mkdirs()
    val encoded = json.toByteArray(Charsets.UTF_8)
    require(encoded.size <= 32 * 1024 * 1024) { "Respuesta demasiado grande para guardar" }
    val temporary = File(file.path + ".tmp")
    try {
        temporary.outputStream().use { stream ->
            stream.write(encoded)
            stream.fd.sync()
        }
        Files.move(temporary.toPath(), file.toPath(),
            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } finally {
        temporary.delete()
    }
}
