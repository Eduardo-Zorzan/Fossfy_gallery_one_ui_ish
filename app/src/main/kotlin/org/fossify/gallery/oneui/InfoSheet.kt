package org.fossify.gallery.oneui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.location.Geocoder
import android.view.View
import androidx.core.net.toUri
import com.google.android.material.bottomsheet.BottomSheetBehavior
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.isVideoFast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.gallery.R
import org.fossify.gallery.databinding.ViewerInfoSheetBinding
import org.fossify.gallery.extensions.config
import org.fossify.gallery.models.Medium
import java.io.IOException
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * The viewer's swipe-up details sheet: when and where an item was taken, an optional map, and file
 * details. Nothing here touches the network unless the user turned on "Show map in details".
 */
class InfoSheet(
    private val activity: BaseSimpleActivity,
    private val binding: ViewerInfoSheetBinding,
) {
    private val behavior = BottomSheetBehavior.from(binding.infoSheet)
    private val map = MapPreview(activity, binding.infoMapHolder)
    private var currentPath = ""
    private var currentLocation: MediaInfo.LatLon? = null
    private var detailsExpanded = false

    var isOpen = false
        private set

    init {
        // a fixed height: details arrive in the background, and a sheet sized to its first content would not grow
        val sheetHeight = (activity.resources.displayMetrics.heightPixels * MAX_HEIGHT_RATIO).toInt()
        binding.infoSheet.layoutParams = binding.infoSheet.layoutParams.apply { height = sheetHeight }
        behavior.maxHeight = sheetHeight
        behavior.isHideable = true
        behavior.skipCollapsed = true
        behavior.isFitToContents = true
        behavior.state = BottomSheetBehavior.STATE_HIDDEN
        binding.infoOpenInMaps.setOnClickListener { openInMaps() }
        binding.infoDetailsHeader.setOnClickListener { setDetailsExpanded(!detailsExpanded) }
        behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(sheet: View, newState: Int) {
                if (newState == BottomSheetBehavior.STATE_HIDDEN) {
                    isOpen = false
                    releaseMap()
                }
            }

            override fun onSlide(sheet: View, slideOffset: Float) {
                // nothing follows the drag
            }
        })
    }

    fun show(medium: Medium) {
        isOpen = true
        bind(medium)
        // expand after the content is measured, or the sheet stops at a collapsed height
        binding.infoSheet.post { if (isOpen) behavior.state = BottomSheetBehavior.STATE_EXPANDED }
    }

    fun hide() {
        isOpen = false
        behavior.state = BottomSheetBehavior.STATE_HIDDEN
    }

    fun onPause() = map.onPause()

    /** Fill the sheet for [medium]; also used when the viewer moves to another item while open. */
    fun bind(medium: Medium) {
        currentPath = medium.path
        currentLocation = null
        applyColors()
        setDetailsExpanded(false)
        binding.infoFileName.text = medium.name.ifEmpty { medium.path.getFilenameFromPath() }
        binding.infoDate.text = MediaDetailsReader.formatDate(activity, medium)
        binding.infoLocationSection.beGone()
        binding.infoQuality.beGone()
        binding.infoResolution.text = ""
        binding.infoFullDetails.text = ""
        releaseMap()

        val path = medium.path
        val isVideo = path.isVideoFast()
        ensureBackgroundThread {
            val size = MediaDetailsReader.readSize(path, isVideo)
            val location = MediaDetailsReader.readLocation(path, isVideo)
            val details = MediaDetailsReader.buildFullDetails(activity, medium, size, isVideo)
            activity.runOnUiThread {
                if (path == currentPath) {
                    showDetails(size, isVideo, details)
                    showLocation(location)
                }
            }
        }
    }

    private fun showDetails(size: Pair<Int, Int>?, isVideo: Boolean, details: String) {
        if (size != null) {
            binding.infoResolution.text = MediaInfo.formatResolution(size.first, size.second)
            val quality = if (isVideo) MediaInfo.qualityLabel(size.first, size.second) else null
            binding.infoQuality.text = quality
            binding.infoQuality.beVisibleIf(quality != null)
        }
        binding.infoFullDetails.text = details
    }

    private fun showLocation(location: MediaInfo.LatLon?) {
        currentLocation = location
        if (location == null) {
            binding.infoLocationSection.beGone()
            return
        }

        binding.infoLocationSection.beVisible()
        binding.infoPlace.text = placeNameCache[MediaInfo.cacheKey(location)] ?: MediaInfo.formatCoordinates(location)
        binding.infoOpenInMaps.beVisibleIf(mapsIntent(location).resolveActivity(activity.packageManager) != null)
        resolvePlaceName(location)
        if (activity.config.showMapInDetails) {
            map.show(location, currentPath) { openInMaps() }
            binding.infoMapHolder.beVisible()
            binding.infoMapAttribution.beVisible()
        }
    }

    /** Device place-name service, off the main thread, cached; coordinates stay shown if it fails. */
    private fun resolvePlaceName(location: MediaInfo.LatLon) {
        val key = MediaInfo.cacheKey(location)
        if (placeNameCache.containsKey(key) || !Geocoder.isPresent()) {
            return
        }

        val path = currentPath
        ensureBackgroundThread {
            val name = try {
                @Suppress("DEPRECATION")
                Geocoder(activity, Locale.getDefault()).getFromLocation(location.latitude, location.longitude, 1)
                    ?.firstOrNull()
                    ?.let { MediaInfo.placeName(it.locality, it.subAdminArea, it.adminArea, it.getAddressLine(0)) }
            } catch (ignored: IOException) {
                // no network or no service behind the geocoder: keep the coordinates
                null
            } catch (ignored: IllegalArgumentException) {
                null
            }

            // failures are remembered too, so a missing service never retries or blocks
            val text = name ?: MediaInfo.formatCoordinates(location)
            placeNameCache[key] = text
            activity.runOnUiThread {
                if (path == currentPath) {
                    binding.infoPlace.text = text
                }
            }
        }
    }

    private fun mapsIntent(location: MediaInfo.LatLon): Intent {
        val coords = "${location.latitude},${location.longitude}"
        return Intent(Intent.ACTION_VIEW, "geo:$coords?q=$coords".toUri())
    }

    private fun openInMaps() {
        val location = currentLocation ?: return
        try {
            val chooser = Intent.createChooser(mapsIntent(location), activity.getString(R.string.open_in_maps))
            activity.startActivity(chooser)
        } catch (ignored: ActivityNotFoundException) {
            // the action is hidden when nothing can open it; a race with an uninstall lands here
        }
    }

    private fun releaseMap() {
        map.release()
        binding.infoMapHolder.beGone()
        binding.infoMapAttribution.beGone()
    }

    private fun setDetailsExpanded(expanded: Boolean) {
        detailsExpanded = expanded
        binding.infoFullDetails.beVisibleIf(expanded)
        binding.infoExpand.rotation = if (expanded) EXPANDED_ROTATION else 0f
    }

    private fun applyColors() {
        val colors = activity.oneUiColors()
        val radius = activity.resources.getDimension(R.dimen.sheet_radius)
        binding.infoSheet.background = GradientDrawable().apply {
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
            setColor(colors.background)
        }
        binding.infoHandle.background = rounded(SurfaceColors.withAlpha(colors.text, HANDLE_ALPHA), HANDLE_RADIUS)
        val cardRadius = activity.resources.getDimension(R.dimen.card_radius)
        binding.infoDetailsCard.background = rounded(colors.surface, cardRadius)
        binding.infoQuality.background = rounded(colors.accent, HANDLE_RADIUS)
        binding.infoQuality.setTextColor(SurfaceColors.surface(colors.accent, 1f))
        listOf(
            binding.infoDate, binding.infoPlace, binding.infoFileName,
            binding.infoResolution, binding.infoFullDetails, binding.infoMapAttribution,
        ).forEach { it.setTextColor(colors.text) }
        binding.infoOpenInMaps.setTextColor(colors.accent)
        binding.infoExpand.imageTintList = ColorStateList.valueOf(colors.text)
        binding.infoPlace.setCompoundDrawablesRelativeWithIntrinsicBounds(
            org.fossify.commons.R.drawable.ic_place_vector, 0, 0, 0
        )
        binding.infoPlace.compoundDrawablesRelative[0]?.setTint(colors.text)
    }

    private fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        cornerRadius = radius
        setColor(color)
    }

    companion object {
        private const val MAX_HEIGHT_RATIO = 0.62f
        private const val EXPANDED_ROTATION = 180f
        private const val HANDLE_RADIUS = 8f
        private const val HANDLE_ALPHA = 0x55

        /** Place names by rounded coordinates, for this process only. */
        private val placeNameCache = ConcurrentHashMap<String, String>()
    }
}
