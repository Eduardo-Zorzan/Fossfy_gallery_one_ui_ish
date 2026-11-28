package org.fossify.gallery.fragments

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.drawable.GradientDrawable
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.SimpleTarget
import com.bumptech.glide.request.transition.Transition
import org.fossify.commons.dialogs.CreateNewFolderDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.areSystemAnimationsEnabled
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.deleteFiles
import org.fossify.commons.extensions.getDoesFilePathExist
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.getIsPathDirectory
import org.fossify.commons.extensions.getLatestMediaByDateId
import org.fossify.commons.extensions.getLatestMediaId
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.extensions.handleHiddenFolderPasswordProtection
import org.fossify.commons.extensions.handleLockedFolderOpening
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.isExternalStorageManager
import org.fossify.commons.extensions.isGone
import org.fossify.commons.extensions.isMediaFile
import org.fossify.commons.extensions.isVideoFast
import org.fossify.commons.extensions.isVisible
import org.fossify.commons.extensions.recycleBinPath
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.FAVORITES
import org.fossify.commons.helpers.IS_FROM_GALLERY
import org.fossify.commons.helpers.REQUEST_EDIT_IMAGE
import org.fossify.commons.helpers.SORT_BY_DATE_TAKEN
import org.fossify.commons.helpers.SORT_BY_RANDOM
import org.fossify.commons.helpers.SORT_DESCENDING
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.helpers.VIEW_TYPE_LIST
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isRPlus
import org.fossify.commons.models.FileDirItem
import org.fossify.commons.models.RadioItem
import org.fossify.commons.views.MyGridLayoutManager
import org.fossify.commons.views.MyRecyclerView
import org.fossify.gallery.R
import org.fossify.gallery.activities.GalleryHostActivity
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.activities.ViewPagerActivity
import org.fossify.gallery.adapters.MediaAdapter
import org.fossify.gallery.asynctasks.GetMediaAsynctask
import org.fossify.gallery.databinding.FragmentMediaBinding
import org.fossify.gallery.dialogs.ChangeGroupingDialog
import org.fossify.gallery.dialogs.ChangeSortingDialog
import org.fossify.gallery.dialogs.ChangeViewTypeDialog
import org.fossify.gallery.dialogs.FilterMediaDialog
import org.fossify.gallery.dialogs.GrantAllFilesDialog
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.deleteDBPath
import org.fossify.gallery.extensions.directoryDB
import org.fossify.gallery.extensions.emptyAndDisableTheRecycleBin
import org.fossify.gallery.extensions.emptyTheRecycleBin
import org.fossify.gallery.extensions.favoritesDB
import org.fossify.gallery.extensions.getCachedMedia
import org.fossify.gallery.extensions.getHumanizedFilename
import org.fossify.gallery.extensions.isDownloadsFolder
import org.fossify.gallery.extensions.launchAbout
import org.fossify.gallery.extensions.launchCamera
import org.fossify.gallery.extensions.launchGesturePlayer
import org.fossify.gallery.extensions.launchSettings
import org.fossify.gallery.extensions.mediaDB
import org.fossify.gallery.extensions.movePathsInRecycleBin
import org.fossify.gallery.extensions.openPath
import org.fossify.gallery.extensions.openRecycleBin
import org.fossify.gallery.extensions.restoreRecycleBinPaths
import org.fossify.gallery.extensions.showRecycleBinEmptyingDialog
import org.fossify.gallery.extensions.showRestoreConfirmationDialog
import org.fossify.gallery.extensions.tryDeleteFileDirItem
import org.fossify.gallery.helpers.GROUP_BY_DATE_TAKEN_DAILY
import org.fossify.gallery.helpers.GROUP_BY_DATE_TAKEN_MONTHLY
import org.fossify.gallery.helpers.GROUP_BY_LAST_MODIFIED_DAILY
import org.fossify.gallery.helpers.GROUP_DESCENDING
import org.fossify.gallery.helpers.GridSpacingItemDecoration
import org.fossify.gallery.helpers.IS_IN_RECYCLE_BIN
import org.fossify.gallery.helpers.MAX_COLUMN_COUNT
import org.fossify.gallery.helpers.MediaFetcher
import org.fossify.gallery.helpers.PATH
import org.fossify.gallery.helpers.PICKED_PATHS
import org.fossify.gallery.helpers.RECYCLE_BIN
import org.fossify.gallery.helpers.SHOW_ALL
import org.fossify.gallery.helpers.SHOW_FAVORITES
import org.fossify.gallery.helpers.SHOW_RECYCLE_BIN
import org.fossify.gallery.helpers.SKIP_AUTHENTICATION
import org.fossify.gallery.helpers.SLIDESHOW_START_ON_ENTER
import org.fossify.gallery.helpers.VIDEO_PLAYER_APP
import org.fossify.gallery.helpers.VIDEO_PLAYER_SYSTEM
import org.fossify.gallery.interfaces.HostContract
import org.fossify.gallery.interfaces.HostedScreen
import org.fossify.gallery.interfaces.MediaOperationsListener
import org.fossify.gallery.interfaces.PickerMode
import org.fossify.gallery.interfaces.selectionBridge
import org.fossify.gallery.models.Medium
import org.fossify.gallery.models.ThumbnailItem
import org.fossify.gallery.models.ThumbnailSection
import org.fossify.gallery.oneui.ZoomLadder
import org.fossify.gallery.oneui.oneUiColors
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * A grid of media: one folder (including the virtual Favorites and Recycle bin paths), or every
 * medium when [path] is empty and the "show all" setting is used. Hosted by [HostContract] activities.
 */
class MediaFragment : Fragment(), MediaOperationsListener, HostedScreen {
    private val LAST_MEDIA_CHECK_PERIOD = 3000L

    private var _binding: FragmentMediaBinding? = null
    private val binding get() = _binding!!

    private var mPath = ""
    private var mIsGettingMedia = false
    private var mShowAll = false
    private var mLoadedInitialPhotos = false
    private var mShowLoadingIndicator = true
    private var mWasFullscreenViewOpen = false
    private var mLastSearchedText = ""
    private var mLatestMediaId = 0L
    private var mLatestMediaDateId = 0L
    private var mLastMediaHandler = Handler(Looper.getMainLooper())
    private var mCurrAsyncTask: GetMediaAsynctask? = null
    private var mZoomListener: MyRecyclerView.MyZoomListener? = null
    private var mIsAuthenticated = false

    private var mFilter = FILTER_NONE

    private val onlyVideos get() = pickerMode.onlyVideos || mFilter == FILTER_VIDEOS

    /** This screen's media, with section headers. */
    private var mMedia = ArrayList<ThumbnailItem>()

    private var mStoredAnimateGifs = true
    private var mStoredCropThumbnails = true
    private var mStoredScrollHorizontally = true
    private var mStoredShowFileTypes = true
    private var mStoredRoundedCorners = false
    private var mStoredMarkFavoriteItems = true
    private var mStoredTextColor = 0
    private var mStoredPrimaryColor = 0
    private var mStoredThumbnailSpacing = 0

    private val host get() = requireActivity() as HostContract
    private val act get() = requireActivity() as SimpleActivity
    private val config get() = requireContext().config
    private val pickerMode: PickerMode get() = host.pickerMode

    val path get() = mPath

    companion object {
        private const val ARG_PATH = "path"
        private const val ARG_FILTER = "filter"
        private const val RECENT_DAYS = 30L

        /** All media of [path]. */
        const val FILTER_NONE = 0

        /** Only videos, from every folder (Menu > Videos). */
        const val FILTER_VIDEOS = 1

        /** Media modified in the last 30 days, newest first (Menu > Recents). */
        const val FILTER_RECENTS = 2

        /** The list the viewer swipes through, published by the screen that opens it. */
        var viewerMedia = ArrayList<ThumbnailItem>()

        fun newInstance(path: String, filter: Int = FILTER_NONE) = MediaFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_PATH, path)
                putInt(ARG_FILTER, filter)
            }
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        check(context is HostContract) { "MediaFragment must be hosted by a HostContract activity" }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mPath = arguments?.getString(ARG_PATH).orEmpty()
        mFilter = arguments?.getInt(ARG_FILTER, FILTER_NONE) ?: FILTER_NONE
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentMediaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.mediaRefreshLayout.setOnRefreshListener { getMedia() }
        binding.mediaEmptyTextPlaceholder2.setOnClickListener { showFilterMediaDialog() }
        binding.mediaGrid.clipToPadding = false
        trackPinchFocus(binding.mediaGrid)
        ViewCompat.setOnApplyWindowInsetsListener(binding.mediaGrid) { grid, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            systemBottomInset = bars.bottom
            grid.updatePadding(bottom = bars.bottom + extraBottomPadding)
            updateScrollToTopPosition()
            insets
        }
        setupScrollToTop()

        storeStateVariables()
    }

    private var systemBottomInset = 0

    /** A round "back to the newest items" button floating above the navigation, on the timeline only. */
    private fun setupScrollToTop() {
        val button = binding.mediaScrollToTop
        val colors = requireContext().oneUiColors()
        button.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(colors.pillBar)
        }
        button.imageTintList = ColorStateList.valueOf(colors.text)
        button.setOnClickListener {
            binding.mediaGrid.scrollToPosition(0)
            host.expandScreenHeader()
            button.beGone()
        }

        binding.mediaGrid.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val farFromTop = recyclerView.computeVerticalScrollOffset() > recyclerView.height
                button.beVisibleIf(isTimeline && farFromTop)
            }
        })
    }

    private fun updateScrollToTopPosition() {
        val button = _binding?.mediaScrollToTop ?: return
        val gap = resources.getDimensionPixelSize(R.dimen.pill_bar_margin_bottom)
        button.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            bottomMargin = systemBottomInset + extraBottomPadding + gap
        }
    }

    /** Extra space under the grid, e.g. for a floating navigation bar drawn by the host. */
    var extraBottomPadding = 0
        set(value) {
            field = value
            _binding?.mediaGrid?.let { ViewCompat.requestApplyInsets(it) }
        }

    override fun onDestroyView() {
        super.onDestroyView()
        mCurrAsyncTask?.stopFetching()
        mLastMediaHandler.removeCallbacksAndMessages(null)
        _binding = null
    }

    override fun onResume() {
        super.onResume()
        if (!isHidden) {
            onBecameVisible()
        }
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (hidden) {
            onBecameHidden()
        } else if (isResumed) {
            onBecameVisible(isTabSwitch = true)
        }
    }

    override fun onPause() {
        super.onPause()
        if (!isHidden) {
            onBecameHidden()
        }
    }

    override fun isScrolledToTop() = _binding?.mediaGrid?.canScrollVertically(-1) != true

    /**
     * [isTabSwitch]: shown again by the host without the activity pausing. Loaded content is kept
     * as is then, and only the cheap "did the newest media change" check runs.
     */
    private fun onBecameVisible(isTabSwitch: Boolean = false) {
        val context = requireContext()
        setupOptionsMenu()
        if (mStoredAnimateGifs != config.animateGifs) {
            getMediaAdapter()?.updateAnimateGifs(config.animateGifs)
        }

        if (mStoredCropThumbnails != config.cropThumbnails) {
            getMediaAdapter()?.updateCropThumbnails(config.cropThumbnails)
        }

        if (mStoredScrollHorizontally != config.scrollHorizontally) {
            mLoadedInitialPhotos = false
            binding.mediaGrid.adapter = null
            getMedia()
        }

        if (mStoredShowFileTypes != config.showThumbnailFileTypes) {
            getMediaAdapter()?.updateShowFileTypes(config.showThumbnailFileTypes)
        }

        if (mStoredTextColor != context.getProperTextColor()) {
            getMediaAdapter()?.updateTextColor(context.getProperTextColor())
        }

        val primaryColor = context.getProperPrimaryColor()
        if (mStoredPrimaryColor != primaryColor) {
            getMediaAdapter()?.updatePrimaryColor()
        }

        if (
            mStoredThumbnailSpacing != config.thumbnailSpacing
            || mStoredRoundedCorners != config.fileRoundedCorners
            || mStoredMarkFavoriteItems != config.markFavoriteItems
        ) {
            binding.mediaGrid.adapter = null
            setupAdapter()
        }

        host.invalidateScreenMenu()

        binding.mediaFastscroller.updateColors(primaryColor)
        binding.mediaRefreshLayout.isEnabled = config.enablePullToRefresh
        getMediaAdapter()?.apply {
            dateFormat = config.dateFormat
            timeFormat = context.getTimeFormat()
        }

        binding.loadingIndicator.setIndicatorColor(primaryColor)
        binding.mediaEmptyTextPlaceholder.setTextColor(context.getProperTextColor())
        binding.mediaEmptyTextPlaceholder2.setTextColor(primaryColor)
        binding.mediaEmptyTextPlaceholder2.bringToFront()

        if (isTabSwitch && mLoadedInitialPhotos) {
            checkLastMediaChanged()
            return
        }

        // do not refresh Random sorted files after opening a fullscreen image and going Back
        val isRandomSorting = config.getFolderSorting(mPath) and SORT_BY_RANDOM != 0
        if (mMedia.isEmpty() || !isRandomSorting || !mWasFullscreenViewOpen) {
            if (shouldSkipAuthentication() || mIsAuthenticated) {
                tryLoadGallery()
            } else {
                act.handleLockedFolderOpening(mPath) { success ->
                    if (success) {
                        mIsAuthenticated = true
                        tryLoadGallery()
                    } else {
                        host.closeScreen()
                    }
                }
            }
        }
    }

    private fun onBecameHidden() {
        mIsGettingMedia = false
        _binding?.mediaRefreshLayout?.isRefreshing = false
        storeStateVariables()
        mLastMediaHandler.removeCallbacksAndMessages(null)
        if (mMedia.isNotEmpty()) {
            mCurrAsyncTask?.stopFetching()
        }
    }

    override fun onHostActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_EDIT_IMAGE && resultCode == Activity.RESULT_OK && data != null) {
            mMedia.clear()
            refreshItems()
        }
    }

    private fun prepareMenu(menu: Menu) {
        val isDefaultFolder = config.defaultFolder.isNotEmpty()
            && File(config.defaultFolder).compareTo(File(mPath)) == 0

        menu.apply {
            findItem(R.id.group)?.isVisible = !config.scrollHorizontally

            findItem(R.id.empty_recycle_bin)?.isVisible = mPath == RECYCLE_BIN
            findItem(R.id.empty_disable_recycle_bin)?.isVisible = mPath == RECYCLE_BIN
            findItem(R.id.restore_all_files)?.isVisible = mPath == RECYCLE_BIN

            findItem(R.id.folder_view)?.isVisible = mShowAll && !host.isTabbedHost
            findItem(R.id.open_camera)?.isVisible = mShowAll
            findItem(R.id.about)?.isVisible = mShowAll
            findItem(R.id.create_new_folder)?.isVisible =
                !mShowAll && mPath != RECYCLE_BIN && mPath != FAVORITES
            findItem(R.id.open_recycle_bin)?.isVisible = config.useRecycleBin && mPath != RECYCLE_BIN

            findItem(R.id.temporarily_show_hidden)?.isVisible = !config.shouldShowHidden
            findItem(R.id.stop_showing_hidden)?.isVisible =
                (!isRPlus() || isExternalStorageManager()) && config.temporarilyShowHidden

            findItem(R.id.set_as_default_folder)?.isVisible = !isDefaultFolder
            findItem(R.id.unset_as_default_folder)?.isVisible = isDefaultFolder

            val viewType = currentViewType()
            findItem(R.id.column_count)?.isVisible = viewType == VIEW_TYPE_GRID && !isTimeline
            findItem(R.id.toggle_filename)?.isVisible = viewType == VIEW_TYPE_GRID

            // the timeline is always newest first, grouped by date, with pinch to zoom
            if (isTimeline) {
                findItem(R.id.sort)?.isVisible = false
                findItem(R.id.group)?.isVisible = false
                findItem(R.id.change_view_type)?.isVisible = false
            }
        }
    }

    private fun setupOptionsMenu() {
        host.setScreenMenu(R.menu.menu_media, ::prepareMenu, ::onMenuItemClick)
        host.setScreenTitle(getScreenTitle())
        val searchHint = if (mShowAll) {
            getString(org.fossify.commons.R.string.search_files)
        } else {
            getString(org.fossify.commons.R.string.search_in_placeholder, getScreenTitle())
        }

        host.setScreenSearch(searchHint) { text ->
            mLastSearchedText = text
            searchQueryChanged(text)
            _binding?.mediaRefreshLayout?.isEnabled = text.isEmpty() && config.enablePullToRefresh
        }
    }

    fun getScreenTitle(): String = when {
        mFilter == FILTER_VIDEOS -> getString(R.string.videos)
        mFilter == FILTER_RECENTS -> getString(R.string.recents)
        mPath.isEmpty() -> getString(R.string.photos)
        mPath == FAVORITES -> getString(org.fossify.commons.R.string.favorites)
        mPath == RECYCLE_BIN -> getString(org.fossify.commons.R.string.recycle_bin)
        mPath == config.OTGPath -> getString(org.fossify.commons.R.string.usb)
        else -> requireContext().getHumanizedFilename(mPath)
    }

    private fun onMenuItemClick(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.sort -> showSortingDialog()
            R.id.filter -> showFilterMediaDialog()
            R.id.empty_recycle_bin -> emptyRecycleBin()
            R.id.empty_disable_recycle_bin -> emptyAndDisableRecycleBin()
            R.id.restore_all_files -> restoreAllFiles()
            R.id.toggle_filename -> toggleFilenameVisibility()
            R.id.open_camera -> act.launchCamera()
            R.id.folder_view -> switchToFolderView()
            R.id.change_view_type -> changeViewType()
            R.id.group -> showGroupByDialog()
            R.id.create_new_folder -> createNewFolder()
            R.id.open_recycle_bin -> act.openRecycleBin()
            R.id.temporarily_show_hidden -> tryToggleTemporarilyShowHidden()
            R.id.stop_showing_hidden -> tryToggleTemporarilyShowHidden()
            R.id.column_count -> changeColumnCount()
            R.id.set_as_default_folder -> setAsDefaultFolder()
            R.id.unset_as_default_folder -> unsetAsDefaultFolder()
            R.id.slideshow -> startSlideshow()
            R.id.settings -> act.launchSettings()
            R.id.about -> act.launchAbout()
            else -> return false
        }
        return true
    }

    private fun startSlideshow() {
        if (mMedia.isNotEmpty()) {
            act.hideKeyboard()
            val item = mMedia.firstOrNull { it is Medium } as? Medium ?: return
            viewerMedia = mMedia
            Intent(act, ViewPagerActivity::class.java).apply {
                putExtra(SKIP_AUTHENTICATION, shouldSkipAuthentication())
                putExtra(PATH, item.path)
                putExtra(SHOW_ALL, mShowAll)
                putExtra(SLIDESHOW_START_ON_ENTER, true)
                startActivity(this)
            }
        }
    }

    private fun storeStateVariables() {
        val context = context ?: return
        mStoredTextColor = context.getProperTextColor()
        mStoredPrimaryColor = context.getProperPrimaryColor()
        config.apply {
            mStoredAnimateGifs = animateGifs
            mStoredCropThumbnails = cropThumbnails
            mStoredScrollHorizontally = scrollHorizontally
            mStoredShowFileTypes = showThumbnailFileTypes
            mStoredMarkFavoriteItems = markFavoriteItems
            mStoredThumbnailSpacing = thumbnailSpacing
            mStoredRoundedCorners = fileRoundedCorners
            // an empty path means all media; a real folder path always shows just that folder
            mShowAll = mPath.isEmpty()
        }
    }

    private fun searchQueryChanged(text: String) {
        val appContext = requireContext().applicationContext
        ensureBackgroundThread {
            try {
                val filtered = mMedia
                    .filter { it is Medium && it.name.contains(text, true) } as ArrayList
                filtered.sortBy { it is Medium && !it.name.startsWith(text, true) }
                @Suppress("UNCHECKED_CAST")
                val grouped = MediaFetcher(appContext).groupMedia(
                    media = filtered as ArrayList<Medium>, path = mPath
                )
                activity?.runOnUiThread {
                    val binding = _binding ?: return@runOnUiThread
                    if (grouped.isEmpty()) {
                        binding.mediaEmptyTextPlaceholder.text =
                            getString(org.fossify.commons.R.string.no_items_found)
                        binding.mediaEmptyTextPlaceholder.beVisible()
                        binding.mediaFastscroller.beGone()
                    } else {
                        binding.mediaEmptyTextPlaceholder.beGone()
                        binding.mediaFastscroller.beVisible()
                    }

                    handleGridSpacing(grouped)
                    getMediaAdapter()?.updateMedia(grouped)
                }
            } catch (ignored: Exception) {
            }
        }
    }

    private fun tryLoadGallery() {
        act.requestMediaPermissions {
            if (_binding == null) {
                return@requestMediaPermissions
            }

            if (mShowLoadingIndicator) {
                binding.loadingIndicator.show()
                mShowLoadingIndicator = false
            }

            getMedia()
            setupLayoutManager()
        }
    }

    private fun getMediaAdapter() = _binding?.mediaGrid?.adapter as? MediaAdapter

    private fun setupAdapter() {
        val binding = _binding ?: return
        if (!mShowAll && isDirEmpty()) {
            return
        }

        val currAdapter = binding.mediaGrid.adapter
        if (currAdapter == null) {
            initZoomListener()
            @Suppress("UNCHECKED_CAST")
            MediaAdapter(
                activity = act,
                media = mMedia.clone() as ArrayList<ThumbnailItem>,
                listener = this,
                isAGetIntent = pickerMode.isGetIntent,
                allowMultiplePicks = pickerMode.allowMultiple,
                path = mPath,
                recyclerView = binding.mediaGrid
            ) {
                if (it is Medium && activity?.isFinishing == false) {
                    itemClicked(it.path)
                }
            }.apply {
                val adapter = this
                selectionListener = host.selectionBridge(
                    primaryActions = listOf(R.id.cab_confirm_selection, R.id.cab_share, R.id.cab_delete),
                    onAction = { adapter.actionItemPressed(it) },
                    onSelectAll = { adapter.selectAllItems() },
                    onCancel = { adapter.finishActMode() },
                )
                if (!pickerMode.isPicking) {
                    onExpandClick = { openInViewPager(it.path) }
                }
                setupZoomListener(mZoomListener)
                binding.mediaGrid.adapter = this
            }

            val viewType = currentViewType()
            if (viewType == VIEW_TYPE_LIST && requireContext().areSystemAnimationsEnabled) {
                binding.mediaGrid.scheduleLayoutAnimation()
            }

            setupLayoutManager()
            handleGridSpacing()
        } else if (mLastSearchedText.isEmpty()) {
            (currAdapter as MediaAdapter).updateMedia(mMedia)
            handleGridSpacing()
        } else {
            searchQueryChanged(mLastSearchedText)
        }

        setupScrollDirection()
    }

    private fun setupScrollDirection() {
        val viewType = currentViewType()
        val scrollHorizontally = config.scrollHorizontally && viewType == VIEW_TYPE_GRID
        binding.mediaFastscroller.setScrollVertically(!scrollHorizontally)
    }

    private fun checkLastMediaChanged() {
        val context = context ?: return
        if (config.getFolderSorting(mPath) and SORT_BY_RANDOM != 0) {
            return
        }

        mLastMediaHandler.removeCallbacksAndMessages(null)
        mLastMediaHandler.postDelayed({
            ensureBackgroundThread {
                val mediaId = context.getLatestMediaId()
                val mediaDateId = context.getLatestMediaByDateId()
                if (mLatestMediaId != mediaId || mLatestMediaDateId != mediaDateId) {
                    mLatestMediaId = mediaId
                    mLatestMediaDateId = mediaDateId
                    activity?.runOnUiThread {
                        if (_binding != null) {
                            getMedia()
                        }
                    }
                } else {
                    checkLastMediaChanged()
                }
            }
        }, LAST_MEDIA_CHECK_PERIOD)
    }

    private fun reloadFromScratch() {
        mLoadedInitialPhotos = false
        binding.mediaGrid.adapter = null
        getMedia()
    }

    private fun showSortingDialog() {
        ChangeSortingDialog(act, false, true, mPath) { reloadFromScratch() }
    }

    private fun showFilterMediaDialog() {
        FilterMediaDialog(act) {
            binding.mediaRefreshLayout.isRefreshing = true
            reloadFromScratch()
        }
    }

    private fun emptyRecycleBin() {
        act.showRecycleBinEmptyingDialog {
            act.emptyTheRecycleBin { host.closeScreen() }
        }
    }

    private fun emptyAndDisableRecycleBin() {
        act.showRecycleBinEmptyingDialog {
            act.emptyAndDisableTheRecycleBin { host.closeScreen() }
        }
    }

    private fun restoreAllFiles() {
        @Suppress("UNCHECKED_CAST")
        val paths = mMedia.filter { it is Medium }.map { (it as Medium).path } as ArrayList<String>
        act.showRestoreConfirmationDialog(paths.size) {
            act.restoreRecycleBinPaths(paths) {
                val appContext = act.applicationContext
                ensureBackgroundThread {
                    appContext.directoryDB.deleteDirPath(RECYCLE_BIN)
                }
                host.closeScreen()
            }
        }
    }

    private fun toggleFilenameVisibility() {
        config.displayFileNames = !config.displayFileNames
        getMediaAdapter()?.updateDisplayFilenames(config.displayFileNames)
    }

    private fun switchToFolderView() {
        act.hideKeyboard()
        config.showAll = false
        config.lastHostTab = 1
        startActivity(Intent(act, GalleryHostActivity::class.java))
        act.finish()
    }

    private fun changeViewType() {
        ChangeViewTypeDialog(act, false, mPath) {
            host.invalidateScreenMenu()
            setupLayoutManager()
            binding.mediaGrid.adapter = null
            setupAdapter()
        }
    }

    private fun showGroupByDialog() {
        ChangeGroupingDialog(act, mPath) { reloadFromScratch() }
    }

    private fun deleteDirectoryIfEmpty() {
        if (config.deleteEmptyFolders) {
            val fileDirItem = FileDirItem(mPath, mPath.getFilenameFromPath(), true)
            if (!fileDirItem.isDownloadsFolder() && fileDirItem.isDirectory) {
                val activity = act
                ensureBackgroundThread {
                    if (fileDirItem.getProperFileCount(activity, true) == 0) {
                        activity.tryDeleteFileDirItem(fileDirItem, true, true)
                    }
                }
            }
        }
    }

    private fun getMedia() {
        if (mIsGettingMedia) {
            return
        }

        applyTimelineSettings()

        mIsGettingMedia = true
        if (mLoadedInitialPhotos) {
            startAsyncTask()
        } else {
            act.getCachedMedia(mPath, onlyVideos, pickerMode.onlyImages) {
                if (it.isEmpty()) {
                    activity?.runOnUiThread {
                        _binding?.mediaRefreshLayout?.isRefreshing = true
                    }
                } else {
                    gotMedia(it, true)
                }
                activity?.runOnUiThread {
                    if (_binding != null) {
                        startAsyncTask()
                    }
                }
            }
        }

        mLoadedInitialPhotos = true
    }

    private fun startAsyncTask() {
        val appContext = requireContext().applicationContext
        mCurrAsyncTask?.stopFetching()
        mCurrAsyncTask = GetMediaAsynctask(
            context = appContext,
            mPath = mPath,
            isPickImage = pickerMode.onlyImages,
            isPickVideo = onlyVideos,
            showAll = mShowAll
        ) {
            ensureBackgroundThread {
                @Suppress("UNCHECKED_CAST")
                val oldMedia = mMedia.clone() as ArrayList<ThumbnailItem>
                val newMedia = it
                try {
                    gotMedia(newMedia, false)

                    // remove cached files that are no longer valid for whatever reason
                    val newPaths = newMedia.mapNotNull { it as? Medium }.map { it.path }
                    oldMedia
                        .mapNotNull { it as? Medium }
                        .filter { !newPaths.contains(it.path) }
                        .forEach {
                            if (mPath == FAVORITES && appContext.getDoesFilePathExist(it.path)) {
                                appContext.favoritesDB.deleteFavoritePath(it.path)
                                appContext.mediaDB.updateFavorite(it.path, false)
                            } else {
                                appContext.mediaDB.deleteMediumPath(it.path)
                            }
                        }
                } catch (e: Exception) {
                }
            }
        }

        mCurrAsyncTask!!.execute()
    }

    private fun isDirEmpty(): Boolean {
        return if (mMedia.isEmpty() && config.filterMedia > 0) {
            if (mPath != FAVORITES && mPath != RECYCLE_BIN) {
                deleteDirectoryIfEmpty()
                deleteDBDirectory()
            }

            if (mPath == FAVORITES) {
                val appContext = requireContext().applicationContext
                ensureBackgroundThread {
                    appContext.directoryDB.deleteDirPath(FAVORITES)
                }
            }

            if (mPath == RECYCLE_BIN) {
                binding.mediaEmptyTextPlaceholder.setText(org.fossify.commons.R.string.no_items_found)
                binding.mediaEmptyTextPlaceholder.beVisible()
                binding.mediaEmptyTextPlaceholder2.beGone()
            } else {
                host.closeScreen()
            }

            true
        } else {
            false
        }
    }

    private fun deleteDBDirectory() {
        val appContext = requireContext().applicationContext
        ensureBackgroundThread {
            try {
                appContext.directoryDB.deleteDirPath(mPath)
            } catch (ignored: Exception) {
            }
        }
    }

    private fun createNewFolder() {
        CreateNewFolderDialog(act, mPath) {
            config.tempFolderPath = it
        }
    }

    private fun tryToggleTemporarilyShowHidden() {
        if (config.temporarilyShowHidden) {
            toggleTemporarilyShowHidden(false)
        } else {
            if (isRPlus() && !isExternalStorageManager()) {
                GrantAllFilesDialog(act)
            } else {
                act.handleHiddenFolderPasswordProtection {
                    toggleTemporarilyShowHidden(true)
                }
            }
        }
    }

    private fun toggleTemporarilyShowHidden(show: Boolean) {
        mLoadedInitialPhotos = false
        config.temporarilyShowHidden = show
        getMedia()
        host.invalidateScreenMenu()
    }

    private fun setupLayoutManager() {
        val viewType = currentViewType()
        if (viewType == VIEW_TYPE_GRID) {
            setupGridLayoutManager()
        } else {
            setupListLayoutManager()
        }
    }

    private fun setupGridLayoutManager() {
        val layoutManager = binding.mediaGrid.layoutManager as MyGridLayoutManager
        if (config.scrollHorizontally) {
            layoutManager.orientation = RecyclerView.HORIZONTAL
            binding.mediaRefreshLayout.layoutParams = RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        } else {
            layoutManager.orientation = RecyclerView.VERTICAL
            binding.mediaRefreshLayout.layoutParams = RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        layoutManager.spanCount = columnCount()
        val adapter = getMediaAdapter()
        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int {
                return if (adapter?.isASectionTitle(position) == true) {
                    layoutManager.spanCount
                } else {
                    1
                }
            }
        }
    }

    private fun setupListLayoutManager() {
        val layoutManager = binding.mediaGrid.layoutManager as MyGridLayoutManager
        layoutManager.spanCount = 1
        layoutManager.orientation = RecyclerView.VERTICAL
        binding.mediaRefreshLayout.layoutParams = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        mZoomListener = null
    }

    private fun handleGridSpacing(media: ArrayList<ThumbnailItem> = mMedia) {
        val binding = _binding ?: return
        val viewType = currentViewType()
        if (viewType == VIEW_TYPE_GRID) {
            val spanCount = columnCount()
            val spacing = config.thumbnailSpacing
            val useGridPosition = media.firstOrNull() is ThumbnailSection

            var currentGridDecoration: GridSpacingItemDecoration? = null
            if (binding.mediaGrid.itemDecorationCount > 0) {
                currentGridDecoration =
                    binding.mediaGrid.getItemDecorationAt(0) as GridSpacingItemDecoration
                currentGridDecoration.items = media
            }

            val newGridDecoration = GridSpacingItemDecoration(
                spanCount = spanCount,
                spacing = spacing,
                isScrollingHorizontally = config.scrollHorizontally,
                addSideSpacing = config.fileRoundedCorners,
                items = media,
                useGridPosition = useGridPosition
            )
            if (currentGridDecoration.toString() != newGridDecoration.toString()) {
                if (currentGridDecoration != null) {
                    binding.mediaGrid.removeItemDecoration(currentGridDecoration)
                }
                binding.mediaGrid.addItemDecoration(newGridDecoration)
            }
        }
    }

    private fun initZoomListener() {
        val viewType = currentViewType()
        if (viewType == VIEW_TYPE_GRID) {
            val layoutManager = binding.mediaGrid.layoutManager as MyGridLayoutManager
            mZoomListener = object : MyRecyclerView.MyZoomListener {
                override fun zoomIn() {
                    if (isTimeline) {
                        setTimelineZoomLevel(ZoomLadder.spreadOut(config.timelineZoomLevel))
                    } else if (layoutManager.spanCount > 1) {
                        reduceColumnCount()
                        getMediaAdapter()?.finishActMode()
                    }
                }

                override fun zoomOut() {
                    if (isTimeline) {
                        setTimelineZoomLevel(ZoomLadder.pinchIn(config.timelineZoomLevel))
                    } else if (layoutManager.spanCount < MAX_COLUMN_COUNT) {
                        increaseColumnCount()
                        getMediaAdapter()?.finishActMode()
                    }
                }
            }
        } else {
            mZoomListener = null
        }
    }

    /** The Photos tab of the main screen: every medium, newest first, on the zoom ladder. */
    private val isTimeline
        get() = mPath.isEmpty() && mFilter != FILTER_RECENTS && (activity as? HostContract)?.isTabbedHost == true

    private fun isLandscape() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun currentViewType() =
        if (isTimeline) VIEW_TYPE_GRID else config.getFolderViewType(if (mShowAll) SHOW_ALL else mPath)

    private fun columnCount() = if (isTimeline) {
        ZoomLadder.columns(config.timelineZoomLevel, isLandscape())
    } else {
        config.mediaColumnCnt
    }

    /** Make "show all" sort and group the way the timeline needs for the current zoom level. */
    private fun applyTimelineSettings() {
        if (!isTimeline) {
            return
        }

        val unit = if (ZoomLadder.isMonthly(config.timelineZoomLevel, isLandscape())) {
            GROUP_BY_DATE_TAKEN_MONTHLY
        } else {
            GROUP_BY_DATE_TAKEN_DAILY
        }
        config.saveFolderGrouping(SHOW_ALL, unit or GROUP_DESCENDING)
        config.saveCustomSorting(SHOW_ALL, SORT_BY_DATE_TAKEN or SORT_DESCENDING)
    }

    private fun setTimelineZoomLevel(level: Int) {
        val oldLevel = config.timelineZoomLevel
        if (level == oldLevel) {
            return
        }

        val anchor = findZoomAnchor()
        val wasMonthly = ZoomLadder.isMonthly(oldLevel, isLandscape())
        config.timelineZoomLevel = level
        getMediaAdapter()?.finishActMode()
        if (wasMonthly != ZoomLadder.isMonthly(level, isLandscape())) {
            applyTimelineSettings()
            regroupLoadedMedia()
        }
        columnCountChanged()
        anchor?.let { restoreZoomAnchor(it) }
    }

    /** The medium under the pinch (or the screen center) and where it was, to keep it in view across a zoom change. */
    private class ZoomAnchor(val path: String, val focalY: Float)

    private fun findZoomAnchor(): ZoomAnchor? {
        val grid = _binding?.mediaGrid ?: return null
        val focalY = if (lastPinchFocalY >= 0f) lastPinchFocalY else grid.height / 2f
        val focalX = if (lastPinchFocalX >= 0f) lastPinchFocalX else grid.width / 2f
        val child = grid.findChildViewUnder(focalX, focalY)
            ?: (0 until grid.childCount).map { grid.getChildAt(it) }
                .minByOrNull { abs(it.top + it.height / 2f - focalY) }
            ?: return null
        val position = grid.getChildAdapterPosition(child)
        val adapterMedia = getMediaAdapter()?.media ?: return null
        val medium = adapterMedia.getOrNull(position) as? Medium
            ?: adapterMedia.drop(position.coerceAtLeast(0)).firstOrNull { it is Medium } as? Medium
            ?: return null
        return ZoomAnchor(medium.path, focalY)
    }

    private fun restoreZoomAnchor(anchor: ZoomAnchor) {
        val grid = _binding?.mediaGrid ?: return
        val position = getMediaAdapter()?.media?.indexOfFirst { (it as? Medium)?.path == anchor.path } ?: -1
        if (position < 0) {
            return
        }

        val itemSize = grid.width / columnCount().coerceAtLeast(1)
        val offset = (anchor.focalY - itemSize / 2f).toInt().coerceAtLeast(0)
        val layoutManager = grid.layoutManager as? MyGridLayoutManager ?: return
        layoutManager.scrollToPositionWithOffset(position, offset)
    }

    private var lastPinchFocalX = -1f
    private var lastPinchFocalY = -1f

    /** Remembers where two fingers are, so a pinch zoom keeps that spot in view. */
    private fun trackPinchFocus(grid: RecyclerView) {
        grid.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                if (e.pointerCount >= 2) {
                    lastPinchFocalX = (0 until e.pointerCount).map { e.getX(it) }.average().toFloat()
                    lastPinchFocalY = (0 until e.pointerCount).map { e.getY(it) }.average().toFloat()
                } else if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                    lastPinchFocalX = -1f
                    lastPinchFocalY = -1f
                }
                return false
            }
        })
    }

    /** Re-group the already loaded media (day / month headers) without fetching anything again. */
    private fun regroupLoadedMedia() {
        val appContext = requireContext().applicationContext
        @Suppress("UNCHECKED_CAST")
        val media = mMedia.filterIsInstance<Medium>() as ArrayList<Medium>
        val grouped = MediaFetcher(appContext).groupMedia(media, mPath)
        mMedia = grouped
        handleGridSpacing(grouped)
        getMediaAdapter()?.updateMedia(grouped)
    }

    private fun changeColumnCount() {
        val items = ArrayList<RadioItem>()
        for (i in 1..MAX_COLUMN_COUNT) {
            items.add(
                RadioItem(
                    id = i,
                    title = resources.getQuantityString(
                        org.fossify.commons.R.plurals.column_counts, i, i
                    )
                )
            )
        }

        val currentColumnCount = (binding.mediaGrid.layoutManager as MyGridLayoutManager).spanCount
        RadioGroupDialog(act, items, currentColumnCount) {
            val newColumnCount = it as Int
            if (currentColumnCount != newColumnCount) {
                config.mediaColumnCnt = newColumnCount
                columnCountChanged()
            }
        }
    }

    private fun increaseColumnCount() {
        config.mediaColumnCnt += 1
        columnCountChanged()
    }

    private fun reduceColumnCount() {
        config.mediaColumnCnt -= 1
        columnCountChanged()
    }

    private fun columnCountChanged() {
        (binding.mediaGrid.layoutManager as MyGridLayoutManager).spanCount = columnCount()
        handleGridSpacing()
        host.invalidateScreenMenu()
        getMediaAdapter()?.apply {
            notifyItemRangeChanged(0, media.size)
        }
    }

    private fun itemClicked(path: String) {
        act.hideKeyboard()
        if (pickerMode.isSetWallpaper) {
            setWallpaper(path)
        } else if (pickerMode.isGetIntent) {
            host.deliverResult(Activity.RESULT_OK, Intent().apply { data = path.toUri() })
        } else {
            mWasFullscreenViewOpen = true
            if (!path.isVideoFast()) {
                openInViewPager(path)
                return
            }

            when (config.videoPlayerType) {
                VIDEO_PLAYER_SYSTEM -> openSystemDefaultPlayer(path)
                VIDEO_PLAYER_APP -> if (config.gestureVideoPlayer) act.launchGesturePlayer(path) else openInViewPager(path)
                else -> openInViewPager(path) // unreachable by design
            }
        }
    }

    private fun setWallpaper(path: String) {
        val activity = act
        activity.toast(R.string.setting_wallpaper)

        val wantedWidth = activity.wallpaperDesiredMinimumWidth
        val wantedHeight = activity.wallpaperDesiredMinimumHeight
        val ratio = wantedWidth.toFloat() / wantedHeight

        val options = RequestOptions()
            .override((wantedWidth * ratio).toInt(), wantedHeight)
            .fitCenter()

        Glide.with(activity)
            .asBitmap()
            .load(File(path))
            .apply(options)
            .into(object : SimpleTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    var resultCode = Activity.RESULT_CANCELED
                    try {
                        WallpaperManager.getInstance(activity.applicationContext).setBitmap(resource)
                        resultCode = Activity.RESULT_OK
                    } catch (ignored: IOException) {
                    }

                    (activity as? HostContract)?.deliverResult(resultCode, null)
                }
            })
    }

    private fun openInViewPager(path: String) {
        viewerMedia = mMedia
        Intent(act, ViewPagerActivity::class.java).apply {
            putExtra(SKIP_AUTHENTICATION, shouldSkipAuthentication())
            putExtra(PATH, path)
            putExtra(SHOW_ALL, mShowAll)
            putExtra(SHOW_FAVORITES, mPath == FAVORITES)
            putExtra(SHOW_RECYCLE_BIN, mPath == RECYCLE_BIN)
            putExtra(IS_FROM_GALLERY, true)
            startActivity(this)
        }
    }

    private fun openSystemDefaultPlayer(path: String) {
        act.openPath(
            path = path,
            forceChooser = false,
            extras = hashMapOf(SHOW_FAVORITES to (mPath == FAVORITES)).apply {
                if (path.startsWith(act.recycleBinPath)) put(IS_IN_RECYCLE_BIN, true)
                if (shouldSkipAuthentication()) put(SKIP_AUTHENTICATION, true)
            }
        )
    }

    /** Recents: only media modified in the last 30 days, newest first, grouped by that date. */
    private fun applyFilter(media: ArrayList<ThumbnailItem>, appContext: Context): ArrayList<ThumbnailItem> {
        if (mFilter != FILTER_RECENTS) {
            return media
        }

        val since = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(RECENT_DAYS)
        @Suppress("UNCHECKED_CAST")
        // the all-media fetch only reads modification dates when sorting by them, so fill them in here
        val withDates = media.filterIsInstance<Medium>().onEach {
            if (it.modified <= 0L) {
                it.modified = File(it.path).lastModified()
            }
        }
        val recent = withDates
            .filter { it.modified >= since }
            .sortedByDescending { it.modified }
            .toMutableList() as ArrayList<Medium>
        return MediaFetcher(appContext).groupMedia(recent, mPath, GROUP_BY_LAST_MODIFIED_DAILY or GROUP_DESCENDING)
    }

    private fun gotMedia(unfiltered: ArrayList<ThumbnailItem>, isFromCache: Boolean) {
        val activity = activity ?: return
        val media = applyFilter(unfiltered, activity.applicationContext)
        mIsGettingMedia = false
        checkLastMediaChanged()
        mMedia = media

        activity.runOnUiThread {
            val binding = _binding ?: return@runOnUiThread
            binding.loadingIndicator.hide()
            binding.mediaRefreshLayout.isRefreshing = false
            binding.mediaEmptyTextPlaceholder.beVisibleIf(media.isEmpty() && !isFromCache)
            binding.mediaEmptyTextPlaceholder2.beVisibleIf(media.isEmpty() && !isFromCache)

            if (binding.mediaEmptyTextPlaceholder.isVisible()) {
                binding.mediaEmptyTextPlaceholder.text = getString(R.string.no_media_with_filters)
            }
            binding.mediaFastscroller.beVisibleIf(binding.mediaEmptyTextPlaceholder.isGone())
            setupAdapter()
        }

        mLatestMediaId = activity.getLatestMediaId()
        mLatestMediaDateId = activity.getLatestMediaByDateId()
        if (!isFromCache) {
            val mediaToInsert = mMedia
                .filter { it is Medium && it.deletedTS == 0L }.map { it as Medium }
            val appContext = activity.applicationContext
            Thread {
                try {
                    appContext.mediaDB.insertAll(mediaToInsert)
                } catch (e: Exception) {
                }
            }.start()
        }
    }

    override fun tryDeleteFiles(fileDirItems: ArrayList<FileDirItem>, skipRecycleBin: Boolean) {
        val activity = act
        val filtered = fileDirItems
            .filter { !activity.getIsPathDirectory(it.path) && it.path.isMediaFile() } as ArrayList
        if (filtered.isEmpty()) {
            return
        }

        if (
            config.useRecycleBin
            && !skipRecycleBin
            && !filtered.first().path.startsWith(activity.recycleBinPath)
        ) {
            val movingItems = resources.getQuantityString(
                org.fossify.commons.R.plurals.moving_items_into_bin,
                filtered.size,
                filtered.size
            )
            activity.toast(movingItems)

            @Suppress("UNCHECKED_CAST")
            activity.movePathsInRecycleBin(filtered.map { it.path } as ArrayList<String>) {
                if (it) {
                    deleteFilteredFiles(filtered)
                } else {
                    activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
                }
            }
        } else {
            val deletingItems = resources.getQuantityString(
                org.fossify.commons.R.plurals.deleting_items,
                filtered.size,
                filtered.size
            )
            activity.toast(deletingItems)
            deleteFilteredFiles(filtered)
        }
    }

    private fun shouldSkipAuthentication() = pickerMode.skipAuthentication

    private fun deleteFilteredFiles(filtered: ArrayList<FileDirItem>) {
        val activity = act
        activity.deleteFiles(filtered) {
            if (!it) {
                activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
                return@deleteFiles
            }

            mMedia.removeAll { filtered.map { it.path }.contains((it as? Medium)?.path) }

            ensureBackgroundThread {
                val useRecycleBin = activity.config.useRecycleBin
                filtered.forEach {
                    if (it.path.startsWith(activity.recycleBinPath) || !useRecycleBin) {
                        activity.deleteDBPath(it.path)
                    }
                }
            }

            if (mMedia.isEmpty() && mPath.isNotEmpty()) {
                deleteDirectoryIfEmpty()
                deleteDBDirectory()
                activity.runOnUiThread { (activity as? HostContract)?.closeScreen() }
            }
        }
    }

    override fun refreshItems() {
        getMedia()
    }

    override fun selectedPaths(paths: ArrayList<String>) {
        host.deliverResult(Activity.RESULT_OK, Intent().apply { putExtra(PICKED_PATHS, paths) })
    }

    override fun updateMediaGridDecoration(media: ArrayList<ThumbnailItem>) {
        var currentGridPosition = 0
        media.forEach {
            if (it is Medium) {
                it.gridPosition = currentGridPosition++
            } else if (it is ThumbnailSection) {
                currentGridPosition = 0
            }
        }

        val binding = _binding ?: return
        if (binding.mediaGrid.itemDecorationCount > 0) {
            val currentGridDecoration =
                binding.mediaGrid.getItemDecorationAt(0) as GridSpacingItemDecoration
            currentGridDecoration.items = media
        }
    }

    private fun setAsDefaultFolder() {
        config.defaultFolder = mPath
        host.invalidateScreenMenu()
    }

    private fun unsetAsDefaultFolder() {
        config.defaultFolder = ""
        host.invalidateScreenMenu()
    }
}
