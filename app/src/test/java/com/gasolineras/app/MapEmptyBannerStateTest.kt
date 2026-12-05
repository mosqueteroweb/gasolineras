package com.gasolineras.app

import com.gasolineras.app.ui.home.MapEmptyBannerState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapEmptyBannerStateTest {

    @Test
    fun showsWhenViewportHasNoStationsAndNotLoading() {
        val state = MapEmptyBannerState()
        assertTrue(state.shouldShow(visibleCount = 0, isLoading = false))
        assertFalse(state.shouldShow(visibleCount = 0, isLoading = true))
        assertFalse(state.shouldShow(visibleCount = 3, isLoading = false))
    }

    @Test
    fun staysDismissedWhilePanningAcrossEmptyAreasWithoutLooping() {
        var state = MapEmptyBannerState().dismiss()
        assertFalse(state.shouldShow(visibleCount = 0, isLoading = false))

        // Simulate 50 consecutive camera idle callbacks in an area with 0 stations.
        repeat(50) {
            state = state.onVisibleCountChanged(0)
            assertFalse(state.shouldShow(visibleCount = 0, isLoading = false))
        }
    }

    @Test
    fun resetsAfterViewingStationsSoFutureEmptyAreaNotifiesOnce() {
        var state = MapEmptyBannerState().dismiss()
        assertFalse(state.shouldShow(visibleCount = 0, isLoading = false))

        state = state.onVisibleCountChanged(4)
        assertFalse(state.shouldShow(visibleCount = 4, isLoading = false))
        assertTrue(state.shouldShow(visibleCount = 0, isLoading = false))

        state = state.dismiss()
        state = state.onVisibleCountChanged(0)
        assertFalse(state.shouldShow(visibleCount = 0, isLoading = false))
    }

    @Test
    fun resetsWhenFilterOrSearchContextChanges() {
        var state = MapEmptyBannerState().dismiss()
        assertFalse(state.shouldShow(visibleCount = 0, isLoading = false))

        state = state.onContextChanged()
        assertTrue(state.shouldShow(visibleCount = 0, isLoading = false))
    }
}
