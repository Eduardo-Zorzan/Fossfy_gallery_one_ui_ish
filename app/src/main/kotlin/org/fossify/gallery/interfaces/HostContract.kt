package org.fossify.gallery.interfaces

import android.content.Intent
import android.view.Menu
import android.view.MenuItem
import androidx.annotation.MenuRes
import org.fossify.gallery.helpers.GET_ANY_INTENT
import org.fossify.gallery.helpers.GET_IMAGE_INTENT
import org.fossify.gallery.helpers.GET_VIDEO_INTENT
import org.fossify.gallery.helpers.SET_WALLPAPER_INTENT
import org.fossify.gallery.helpers.SKIP_AUTHENTICATION

/**
 * What a gallery screen fragment needs from whatever activity hosts it. Fragments only talk to their
 * host through this interface and never cast to a concrete activity.
 */
interface HostContract {
    /** How the host was launched (picking media for another app, choosing a wallpaper, or normal use). */
    val pickerMode: PickerMode

    /** True on the tabbed main screen, where Photos and Albums are separate tabs (no "show all" switching). */
    val isTabbedHost: Boolean get() = false

    fun setScreenTitle(title: CharSequence)

    /**
     * Replace the host toolbar menu with [menuRes]. [onPrepare] is called now and on every
     * [invalidateScreenMenu] so the fragment can toggle item visibility.
     */
    fun setScreenMenu(@MenuRes menuRes: Int, onPrepare: (Menu) -> Unit, onItemClick: (MenuItem) -> Boolean)

    fun invalidateScreenMenu()

    /** Optional inline search; hosts without an inline search field may ignore it. */
    fun setScreenSearch(hint: String, onQueryChanged: (String) -> Unit) {}

    fun isScreenSearchOpen(): Boolean = false

    /** Expand a collapsing header, if the host has one (e.g. after jumping back to the top). */
    fun expandScreenHeader() {}

    fun closeScreenSearch() {}

    /**
     * Open a folder's contents ([path] may also be a virtual path such as Favorites or the Recycle
     * bin, or "" for all media). Called after any folder lock has already been passed.
     */
    fun openFolder(path: String) {}

    /**
     * Called by fragments when their selection starts or changes ([state] set) or ends (null). Hosts
     * that draw their own selection bars return true; otherwise the default action bar is kept.
     */
    fun showSelection(state: SelectionState?): Boolean = false

    /** Hand a picked result back to the calling app and close. */
    fun deliverResult(resultCode: Int, data: Intent?)

    /** Close this screen (pop a pushed fragment or finish a single-screen host). */
    fun closeScreen()
}

interface HostedScreen {
    /** Return true when the fragment consumed the back press. */
    fun onBackPressed(): Boolean = false

    fun onHostActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {}

    /** Whether the content is scrolled to its start, so the host knows whether to expand its header. */
    fun isScrolledToTop(): Boolean = true
}

data class PickerMode(
    val isGetImage: Boolean = false,
    val isGetVideo: Boolean = false,
    val isGetAny: Boolean = false,
    val isSetWallpaper: Boolean = false,
    val allowMultiple: Boolean = false,
    val skipAuthentication: Boolean = false,
    /** ACTION_PICK, or GET_CONTENT for any type: folders are picked as a whole by the directory adapter. */
    val isPickOrGetAny: Boolean = false,
) {
    val isGetIntent get() = isGetImage || isGetVideo || isGetAny
    val isPicking get() = isGetIntent || isSetWallpaper
    val onlyImages get() = isGetImage && !isGetVideo
    val onlyVideos get() = isGetVideo && !isGetImage

    fun putInto(intent: Intent) {
        intent.putExtra(GET_IMAGE_INTENT, isGetImage)
        intent.putExtra(GET_VIDEO_INTENT, isGetVideo)
        intent.putExtra(GET_ANY_INTENT, isGetAny)
        intent.putExtra(SET_WALLPAPER_INTENT, isSetWallpaper)
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, allowMultiple)
        intent.putExtra(SKIP_AUTHENTICATION, skipAuthentication)
    }

    companion object {
        fun fromExtras(intent: Intent) = PickerMode(
            isGetImage = intent.getBooleanExtra(GET_IMAGE_INTENT, false),
            isGetVideo = intent.getBooleanExtra(GET_VIDEO_INTENT, false),
            isGetAny = intent.getBooleanExtra(GET_ANY_INTENT, false),
            isSetWallpaper = intent.getBooleanExtra(SET_WALLPAPER_INTENT, false),
            allowMultiple = intent.getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false),
            skipAuthentication = intent.getBooleanExtra(SKIP_AUTHENTICATION, false),
        )
    }
}

/** What a host needs to draw a selection: the counts and the selection's actions. */
class SelectionState(
    val selectedCount: Int,
    val totalCount: Int,
    /** The adapter's selection menu, with visibility already set for the current selection. */
    val menu: Menu,
    /** Menu item ids shown directly in the bottom bar, when visible; everything else goes under More. */
    val primaryActions: List<Int>,
    val onAction: (Int) -> Unit,
    val onSelectAll: () -> Unit,
    val onCancel: () -> Unit,
)

interface SelectionListener {
    fun onSelectionUpdated(menu: Menu, selectedCount: Int, totalCount: Int)

    fun onSelectionEnded()
}

/** Forwards an adapter's selection changes to its [HostContract] as [SelectionState]s. */
fun HostContract.selectionBridge(
    primaryActions: List<Int>,
    onAction: (Int) -> Unit,
    onSelectAll: () -> Unit,
    onCancel: () -> Unit,
) = object : SelectionListener {
    override fun onSelectionUpdated(menu: Menu, selectedCount: Int, totalCount: Int) {
        showSelection(SelectionState(selectedCount, totalCount, menu, primaryActions, onAction, onSelectAll, onCancel))
    }

    override fun onSelectionEnded() {
        showSelection(null)
    }
}
