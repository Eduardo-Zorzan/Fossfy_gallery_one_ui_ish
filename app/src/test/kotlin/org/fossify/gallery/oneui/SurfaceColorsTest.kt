package org.fossify.gallery.oneui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SurfaceColorsTest {
    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val darkTextOnLight = 0xFF333333.toInt()
    private val lightTextOnDark = 0xFFEEEEEE.toInt()

    @Test
    fun darkBackgroundSurfaceIsLighter() {
        assertTrue(SurfaceColors.isDark(black))
        val surface = SurfaceColors.surface(black)
        assertTrue(SurfaceColors.luminance(surface) > SurfaceColors.luminance(black))
        assertTrue(SurfaceColors.contrast(surface, lightTextOnDark) > 4.5)
    }

    @Test
    fun lightBackgroundSurfaceIsDarker() {
        assertFalse(SurfaceColors.isDark(white))
        val surface = SurfaceColors.surface(white)
        assertTrue(SurfaceColors.luminance(surface) < SurfaceColors.luminance(white))
        assertTrue(SurfaceColors.contrast(surface, darkTextOnLight) > 4.5)
    }

    @Test
    fun pillBarIsTranslucent() {
        val pill = SurfaceColors.pillBar(black)
        assertEquals(0xF2, (pill ushr 24) and 0xFF)
    }

    @Test
    fun blendEndpoints() {
        assertEquals(black, SurfaceColors.blend(black, white, 0f))
        assertEquals(white, SurfaceColors.blend(black, white, 1f))
    }
}
