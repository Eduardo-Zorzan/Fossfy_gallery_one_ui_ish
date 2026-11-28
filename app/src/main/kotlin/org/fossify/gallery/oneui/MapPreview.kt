package org.fossify.gallery.oneui

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import org.fossify.gallery.BuildConfig
import org.fossify.gallery.R
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

/**
 * Static OpenStreetMap preview for the details sheet. Only created when the user enabled
 * "Show map in details"; it is the only code in the app that downloads anything.
 */
class MapPreview(private val activity: Activity, private val holder: FrameLayout) {
    private var mapView: MapView? = null

    fun show(location: MediaInfo.LatLon, thumbnailPath: String, onTap: () -> Unit) {
        release()
        configureOsmdroid(activity)
        val point = GeoPoint(location.latitude, location.longitude)
        val map = MapView(activity).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(false)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(MAP_ZOOM)
            controller.setCenter(point)
            background = GradientDrawable().apply {
                cornerRadius = activity.resources.getDimension(R.dimen.card_radius)
            }
            outlineProvider = ViewOutlineProvider.BACKGROUND
            clipToOutline = true
            // a static preview: a tap opens the maps app instead of panning
            setOnClickListener { onTap() }
            setOnTouchListener { view, event ->
                if (event.actionMasked == MotionEvent.ACTION_UP) view.performClick()
                true
            }
        }

        val marker = Marker(map).apply {
            position = point
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
        }
        map.overlays.add(marker)
        loadMarkerThumbnail(thumbnailPath, marker, map)

        holder.addView(map)
        mapView = map
        map.onResume()
    }

    fun release() {
        mapView?.onDetach()
        mapView = null
        holder.removeAllViews()
    }

    fun onPause() {
        mapView?.onPause()
    }

    private fun loadMarkerThumbnail(path: String, marker: Marker, map: MapView) {
        val size = (MARKER_SIZE_DP * activity.resources.displayMetrics.density).toInt()
        Glide.with(activity).asBitmap().load(File(path)).circleCrop().override(size, size)
            .into(object : CustomTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    marker.icon = BitmapDrawable(activity.resources, resource)
                    map.invalidate()
                }

                override fun onLoadCleared(placeholder: Drawable?) {
                    // the marker keeps its last icon
                }
            })
    }

    companion object {
        private const val MAP_ZOOM = 15.0
        private const val MARKER_SIZE_DP = 44
        private const val CACHE_MAX_BYTES = 50L * 1024 * 1024
        private const val CACHE_TRIM_BYTES = 40L * 1024 * 1024
        private var configured = false

        private fun configureOsmdroid(activity: Activity) {
            if (configured) return
            Configuration.getInstance().apply {
                // per the OSM tile usage policy: identify the app, keep a capped local cache, no prefetching
                userAgentValue = BuildConfig.APPLICATION_ID
                osmdroidBasePath = File(activity.cacheDir, "osmdroid")
                osmdroidTileCache = File(activity.cacheDir, "osmdroid/tiles")
                tileFileSystemCacheMaxBytes = CACHE_MAX_BYTES
                tileFileSystemCacheTrimBytes = CACHE_TRIM_BYTES
            }
            configured = true
        }
    }
}
