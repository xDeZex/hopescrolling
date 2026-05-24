package com.hopescrolling

import androidx.test.core.app.ApplicationProvider
import coil3.SingletonImageLoader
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

    @Test
    fun application_imageLoader_isNonNull() {
        val app = HopescrollingApplication()
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val loader = (app as SingletonImageLoader.Factory).newImageLoader(context)
        assertNotNull(loader)
    }
}
