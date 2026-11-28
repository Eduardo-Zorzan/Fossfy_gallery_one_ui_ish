package org.fossify.gallery.oneui

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.text.format.DateFormat
import androidx.exifinterface.media.ExifInterface
import org.fossify.commons.extensions.formatSize
import org.fossify.gallery.models.Medium
import java.io.File
import java.io.IOException
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

/** Reads what the details sheet shows from a file. All of it is local; call off the main thread. */
object MediaDetailsReader {
    private const val HALF_TURN_DEGREES = 180

    /** "Fri, 27 Nov 2026 • 19:26" in the device locale: date taken, or last modified when unknown. */
    fun formatDate(context: Context, medium: Medium): String {
        val millis = medium.taken.takeIf { it > 0 }
            ?: medium.modified.takeIf { it > 0 }
            ?: File(medium.path).lastModified()
        val locale = Locale.getDefault()
        val datePattern = DateFormat.getBestDateTimePattern(locale, "EEEdMMMyyyy")
        val timeSkeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hma"
        val timePattern = DateFormat.getBestDateTimePattern(locale, timeSkeleton)
        val date = Date(millis)
        return "${DateFormat.format(datePattern, date)} • ${DateFormat.format(timePattern, date)}"
    }

    /** Location from EXIF for images, from the ISO 6709 container tag for videos. */
    fun readLocation(path: String, isVideo: Boolean): MediaInfo.LatLon? = if (isVideo) {
        withRetriever(path) { MediaInfo.parseIso6709(it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION)) }
    } else {
        readExif(path)?.latLong
            ?.let { MediaInfo.LatLon(it[0], it[1]) }
            ?.takeIf { it.latitude != 0.0 || it.longitude != 0.0 }
    }

    /** Displayed width and height, with rotation applied. */
    fun readSize(path: String, isVideo: Boolean): Pair<Int, Int>? {
        val size = if (isVideo) {
            withRetriever(path) {
                val width = it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val height = it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val rotation =
                    it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                orient(width, height, rotation)
            }
        } else {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, options)
            orient(options.outWidth, options.outHeight, readExif(path)?.rotationDegrees ?: 0)
        }
        return size?.takeIf { it.first > 0 && it.second > 0 }
    }

    /** Folder, size, resolution, date modified and, for photos, camera and exposure data. */
    fun buildFullDetails(context: Context, medium: Medium, size: Pair<Int, Int>?, isVideo: Boolean): String {
        val file = File(medium.path)
        val lines = arrayListOf(file.parent.orEmpty(), file.length().formatSize())
        size?.let { lines.add(MediaInfo.formatResolution(it.first, it.second)) }
        val modified = file.lastModified()
        if (modified > 0) {
            val date = Date(modified)
            val day = DateFormat.getMediumDateFormat(context).format(date)
            lines.add("$day ${DateFormat.getTimeFormat(context).format(date)}")
        }

        if (!isVideo) {
            readExif(medium.path)?.let { exif ->
                lines.add(cameraName(exif))
                lines.add(exposure(exif))
            }
        }
        return lines.filter { it.isNotBlank() }.joinToString("\n")
    }

    private fun cameraName(exif: ExifInterface) = listOfNotNull(
        exif.getAttribute(ExifInterface.TAG_MAKE),
        exif.getAttribute(ExifInterface.TAG_MODEL),
    ).joinToString(" ").trim()

    private fun exposure(exif: ExifInterface) = listOfNotNull(
        exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { "f/$it" },
        exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0).takeIf { it > 0 }?.let {
            if (it < 1) "1/${(1 / it).roundToLong()}s" else "${it}s"
        },
        exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)?.let { "ISO $it" },
        exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0).takeIf { it > 0 }?.let { "${it}mm" },
    ).joinToString("  ")

    private fun orient(width: Int, height: Int, rotation: Int) =
        if (rotation % HALF_TURN_DEGREES != 0) height to width else width to height

    private fun readExif(path: String): ExifInterface? = try {
        ExifInterface(path)
    } catch (ignored: IOException) {
        null
    }

    private fun <T> withRetriever(path: String, read: (MediaMetadataRetriever) -> T?): T? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            read(retriever)
        } catch (ignored: RuntimeException) {
            // unreadable or unsupported file: show nothing for it
            null
        } finally {
            retriever.release()
        }
    }
}
