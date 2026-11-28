package org.fossify.gallery.oneui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaInfoTest {
    @Test
    fun parsesIso6709() {
        assertEquals(MediaInfo.LatLon(37.4219, -122.0840), MediaInfo.parseIso6709("+37.4219-122.0840/"))
        assertEquals(MediaInfo.LatLon(-28.262, -52.4083), MediaInfo.parseIso6709("-28.2620-052.4083+687.000/"))
        assertEquals(MediaInfo.LatLon(51.5, 0.12), MediaInfo.parseIso6709("+51.5+000.12"))
    }

    @Test
    fun rejectsBadIso6709() {
        assertNull(MediaInfo.parseIso6709(null))
        assertNull(MediaInfo.parseIso6709(""))
        assertNull(MediaInfo.parseIso6709("garbage"))
        assertNull(MediaInfo.parseIso6709("+95.0000+010.0000/"))
        assertNull(MediaInfo.parseIso6709("+0000.0000+00000.0000/"))
    }

    @Test
    fun qualityLabels() {
        assertEquals("FHD", MediaInfo.qualityLabel(1080, 1920))
        assertEquals("FHD", MediaInfo.qualityLabel(1920, 1080))
        assertEquals("4K", MediaInfo.qualityLabel(3840, 2160))
        assertEquals("HD", MediaInfo.qualityLabel(1280, 720))
        assertEquals("QHD", MediaInfo.qualityLabel(2560, 1440))
        assertEquals("SD", MediaInfo.qualityLabel(640, 480))
        assertEquals("8K", MediaInfo.qualityLabel(7680, 4320))
        assertNull(MediaInfo.qualityLabel(0, 0))
    }

    @Test
    fun resolutionAndCoordinates() {
        assertEquals("1080 x 1920", MediaInfo.formatResolution(1080, 1920))
        assertEquals("-28.26201, -52.40830", MediaInfo.formatCoordinates(MediaInfo.LatLon(-28.262012, -52.4083)))
        val a = MediaInfo.cacheKey(MediaInfo.LatLon(-28.26201, -52.40830))
        val b = MediaInfo.cacheKey(MediaInfo.LatLon(-28.26204, -52.40826))
        assertEquals(a, b)
    }

    @Test
    fun placeNames() {
        assertEquals(
            "Passo Fundo - RS",
            MediaInfo.placeName(
                "Passo Fundo", null, "Rio Grande do Sul",
                "R. Independência, 286 - Centro, Passo Fundo - RS, 99010-041, Brasil"
            )
        )
        assertEquals("Lisboa - Lisboa", MediaInfo.placeName("Lisboa", null, "Lisboa", "Lisboa, Portugal"))
        assertEquals("Springfield", MediaInfo.placeName(null, "Springfield", null, null))
        assertNull(MediaInfo.placeName(null, null, null, null))
    }
}
