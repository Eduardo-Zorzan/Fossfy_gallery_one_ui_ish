package org.fossify.gallery.oneui

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/** Pure helpers for the viewer details sheet, unit-tested on the JVM. */
object MediaInfo {
    data class LatLon(val latitude: Double, val longitude: Double)

    private val ISO_6709 = Regex("""^([+-]\d+(?:\.\d+)?)([+-]\d+(?:\.\d+)?)([+-]\d+(?:\.\d+)?)?(?:CRS[^/]*)?/?$""")

    /**
     * Parses the location string videos store (ISO 6709, e.g. "+37.4219-122.0840/" or with altitude
     * "-28.2620-052.4083+687.000/"). Only the decimal-degrees form is used by cameras; anything else,
     * or out-of-range values, gives null.
     */
    fun parseIso6709(value: String?): LatLon? {
        val match = ISO_6709.find(value?.trim() ?: return null) ?: return null
        val lat = match.groupValues[1].toDoubleOrNull() ?: return null
        val lon = match.groupValues[2].toDoubleOrNull() ?: return null
        val inRange = abs(lat) <= MAX_LATITUDE && abs(lon) <= MAX_LONGITUDE
        val isNullIsland = lat == 0.0 && lon == 0.0
        return if (inRange && !isNullIsland) LatLon(lat, lon) else null
    }

    /** "FHD", "4K" and so on, from the frame size of a video. */
    fun qualityLabel(width: Int, height: Int): String? {
        if (width <= 0 || height <= 0) {
            return null
        }
        val shortSide = min(width, height)
        val longSide = max(width, height)
        return QUALITY_TIERS.first { shortSide >= it.minShortSide || longSide >= it.minLongSide }.label
    }

    private class QualityTier(val minShortSide: Int, val minLongSide: Int, val label: String)

    // highest first; the last tier catches everything
    private val QUALITY_TIERS = listOf(
        QualityTier(minShortSide = 4320, minLongSide = 7680, label = "8K"),
        QualityTier(minShortSide = 2160, minLongSide = 3840, label = "4K"),
        QualityTier(minShortSide = 1440, minLongSide = Int.MAX_VALUE, label = "QHD"),
        QualityTier(minShortSide = 1080, minLongSide = Int.MAX_VALUE, label = "FHD"),
        QualityTier(minShortSide = 720, minLongSide = Int.MAX_VALUE, label = "HD"),
        QualityTier(minShortSide = 0, minLongSide = 0, label = "SD"),
    )

    fun formatResolution(width: Int, height: Int) = "$width x $height"

    /** "-28.26201, -52.40830": the fallback shown when no place name is available. */
    fun formatCoordinates(location: LatLon) =
        String.format(Locale.ROOT, "%.5f, %.5f", location.latitude, location.longitude)

    /** Cache key for place names: about 100 m precision, so nearby photos share one lookup. */
    fun cacheKey(location: LatLon): String {
        fun round(v: Double) = (v * KEY_PRECISION).roundToLong()
        return "${round(location.latitude)},${round(location.longitude)}"
    }

    /** "Passo Fundo - RS" from a locality and a full address line such as "..., Passo Fundo - RS, 99010-...". */
    fun placeName(locality: String?, subAdminArea: String?, adminArea: String?, addressLine: String?): String? {
        val city = locality?.takeIf { it.isNotBlank() } ?: subAdminArea?.takeIf { it.isNotBlank() }
        val stateCode = city?.let {
            Regex(Regex.escape(it) + """ - ([A-Z]{2})\b""").find(addressLine.orEmpty())?.groupValues?.get(1)
        }
        return when {
            city != null && stateCode != null -> "$city - $stateCode"
            city != null && !adminArea.isNullOrBlank() -> "$city - $adminArea"
            city != null -> city
            !adminArea.isNullOrBlank() -> adminArea
            else -> null
        }
    }

    private const val MAX_LATITUDE = 90.0
    private const val MAX_LONGITUDE = 180.0
    private const val KEY_PRECISION = 1000.0
}
