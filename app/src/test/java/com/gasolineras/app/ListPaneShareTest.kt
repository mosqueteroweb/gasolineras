package com.gasolineras.app

import com.gasolineras.app.ui.home.listPaneShare
import org.junit.Assert.assertEquals
import org.junit.Test

class ListPaneShareTest {
    @Test fun largeTextGetsAWiderListButTheMapKeepsAlmostHalf() {
        assertEquals(0.42f, listPaneShare(1280, 1f), 0.001f)
        assertEquals(0.42f, listPaneShare(865, 1f), 0.005f)
        assertEquals(0.54f, listPaneShare(865, 1.7f), 0.001f)
        assertEquals(0.54f, listPaneShare(640, 1f), 0.001f)
    }
}
