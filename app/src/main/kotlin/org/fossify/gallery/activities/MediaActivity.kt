package org.fossify.gallery.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Menu
import android.view.MenuItem
import org.fossify.commons.extensions.appLockManager
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.viewBinding
import org.fossify.gallery.R
import org.fossify.gallery.databases.GalleryDatabase
import org.fossify.gallery.databinding.ActivityGalleryHostBinding
import org.fossify.gallery.oneui.OneUiHeader
import org.fossify.commons.extensions.beGone
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.updateWidgets
import org.fossify.gallery.fragments.MediaFragment
import org.fossify.gallery.helpers.DIRECTORY
import org.fossify.gallery.helpers.SHOW_TEMP_HIDDEN_DURATION
import org.fossify.gallery.interfaces.HostContract
import org.fossify.gallery.interfaces.HostedScreen
import org.fossify.gallery.interfaces.PickerMode
import org.fossify.gallery.models.ThumbnailItem

/**
 * Single-screen host for [MediaFragment], used by entry points outside the main screen
 * (home-screen widget, shortcuts, "show in folder" and other helpers that open a folder by path).
 * It looks like an album opened from the Albums tab: the same header, and no bottom navigation.
 */
class MediaActivity : SimpleActivity(), HostContract {
    private var mPath = ""
    private var mTempShowHiddenHandler = Handler(Looper.getMainLooper())
    private lateinit var header: OneUiHeader

    override lateinit var pickerMode: PickerMode
        private set

    private val binding by viewBinding(ActivityGalleryHostBinding::inflate)

    companion object {
        /** The list the viewer swipes through; see [MediaFragment.viewerMedia]. */
        var mMedia: ArrayList<ThumbnailItem>
            get() = MediaFragment.viewerMedia
            set(value) {
                MediaFragment.viewerMedia = value
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        pickerMode = PickerMode.fromExtras(intent)

        try {
            mPath = intent.getStringExtra(DIRECTORY) ?: ""
        } catch (e: Exception) {
            showErrorToast(e)
            finish()
            return
        }

        binding.hostPillNav.beGone()
        header = OneUiHeader(this, binding) { onBackPressedDispatcher.onBackPressed() }
        header.setShowBackArrow(true)

        if (isShowAll()) {
            registerFileUpdateListener()
        }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.host_fragment_container, MediaFragment.newInstance(mPath))
                .commitNow()
        }

        updateWidgets()
    }

    private fun isShowAll() = config.showAll && mPath != org.fossify.gallery.helpers.RECYCLE_BIN

    private fun currentScreen() = supportFragmentManager.findFragmentById(R.id.host_fragment_container)

    override fun onStart() {
        super.onStart()
        mTempShowHiddenHandler.removeCallbacksAndMessages(null)
    }

    override fun onResume() {
        super.onResume()
        header.updateColors()
    }

    override fun onStop() {
        super.onStop()

        if (config.temporarilyShowHidden || config.tempSkipDeleteConfirmation) {
            mTempShowHiddenHandler.postDelayed({
                config.temporarilyShowHidden = false
                config.tempSkipDeleteConfirmation = false
                config.tempSkipRecycleBin = false
            }, SHOW_TEMP_HIDDEN_DURATION)
        } else {
            mTempShowHiddenHandler.removeCallbacksAndMessages(null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (config.showAll && !isChangingConfigurations) {
            config.temporarilyShowHidden = false
            config.tempSkipDeleteConfirmation = false
            config.tempSkipRecycleBin = false
            unregisterFileUpdateListener()
            GalleryDatabase.destroyInstance()
        }

        mTempShowHiddenHandler.removeCallbacksAndMessages(null)
    }

    override fun onBackPressedCompat(): Boolean {
        return if ((currentScreen() as? HostedScreen)?.onBackPressed() == true) {
            true
        } else {
            if (config.showAll) {
                appLockManager.lock()
            }

            false
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        (currentScreen() as? HostedScreen)?.onHostActivityResult(requestCode, resultCode, resultData)
        super.onActivityResult(requestCode, resultCode, resultData)
    }

    // HostContract

    override fun setScreenTitle(title: CharSequence) = header.setTitle(title)

    override fun setScreenMenu(menuRes: Int, onPrepare: (Menu) -> Unit, onItemClick: (MenuItem) -> Boolean) =
        header.setMenu(menuRes, onPrepare, onItemClick)

    override fun invalidateScreenMenu() = header.invalidateMenu()

    override fun deliverResult(resultCode: Int, data: Intent?) {
        setResult(resultCode, data)
        finish()
    }

    override fun closeScreen() {
        finish()
    }
}
