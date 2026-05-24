package com.hopescrolling

import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HopescrollingApplicationTest {

    @Test
    fun application_exposesContainerProperty() {
        val app = HopescrollingApplication()
        app.onCreate()
        assertNotNull(app.container)
    }
}
