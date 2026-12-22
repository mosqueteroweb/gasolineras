package com.gasolineras.app

import com.gasolineras.app.data.api.ProvinceGrid
import com.gasolineras.app.data.local.TownList
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TownListTest {
    private val towns = File("src/main/res/raw/towns.txt").inputStream().use(TownList::read)

    @Test fun everyTownIsWhereTheGridHasStations() {
        assertTrue(towns.size > 3_000)
        assertEquals(towns.size, towns.distinctBy { it.name to it.province }.size)
        assertEquals(52, towns.distinctBy { it.province }.size)
        assertTrue(towns.all { ProvinceGrid.provincesNear(it.latitude, it.longitude, 0.1).isNotEmpty() })
    }

    @Test fun aTownIsPlacedAtACentralStation() {
        val madrid = towns.single { it.name == "Madrid" }
        assertEquals(40.42, madrid.latitude, 0.05)
        assertEquals(-3.70, madrid.longitude, 0.05)
    }
}
