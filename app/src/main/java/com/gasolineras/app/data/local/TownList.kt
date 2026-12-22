package com.gasolineras.app.data.local

import com.gasolineras.app.domain.model.Town
import java.io.InputStream

/** The towns of res/raw/towns.txt, written by scripts/update-provinces.py. */
object TownList {
    fun read(input: InputStream): List<Town> = input.bufferedReader().readLines().map { line ->
        val (name, province, latitude, longitude) = line.split('|')
        Town(name, province, latitude.toDouble(), longitude.toDouble())
    }.sortedBy { it.name }
}
