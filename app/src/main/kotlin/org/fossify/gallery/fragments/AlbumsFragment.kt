package org.fossify.gallery.fragments

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.RelativeLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import org.fossify.commons.dialogs.CreateNewFolderDialog
import org.fossify.commons.dialogs.FilePickerDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.areSystemAnimationsEnabled
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.deleteFiles
import org.fossify.commons.extensions.getDoesFilePathExist
import org.fossify.commons.extensions.getFilenameFromPath
import org.fossify.commons.extensions.getLatestMediaByDateId
import org.fossify.commons.extensions.getLatestMediaId
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor
import org.fossify.commons.extensions.getStorageDirectories
import org.fossify.commons.extensions.getTimeFormat
import org.fossify.commons.extensions.handleHiddenFolderPasswordProtection
import org.fossify.commons.extensions.handleLockedFolderOpening
import org.fossify.commons.extensions.hasOTGConnected
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.internalStoragePath
import org.fossify.commons.extensions.isExternalStorageManager
import org.fossify.commons.extensions.isGif
import org.fossify.commons.extensions.isGone
import org.fossify.commons.extensions.isImageFast
import org.fossify.commons.extensions.isMediaFile
import org.fossify.commons.extensions.isPathOnOTG
import org.fossify.commons.extensions.isRawFast
import org.fossify.commons.extensions.isSvg
import org.fossify.commons.extensions.isVideoFast
import org.fossify.commons.extensions.launchMoreAppsFromUsIntent
import org.fossify.commons.extensions.sdCardPath
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toFileDirItem
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.underlineText
import org.fossify.commons.helpers.FAVORITES
import org.fossify.commons.helpers.PERMISSION_READ_STORAGE
import org.fossify.commons.helpers.SORT_BY_DATE_MODIFIED
import org.fossify.commons.helpers.SORT_BY_DATE_TAKEN
import org.fossify.commons.helpers.SORT_BY_SIZE
import org.fossify.commons.helpers.VIEW_TYPE_GRID
import org.fossify.commons.helpers.VIEW_TYPE_LIST
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isRPlus
import org.fossify.commons.models.FileDirItem
import org.fossify.commons.models.RadioItem
import org.fossify.commons.views.MyGridLayoutManager
import org.fossify.commons.views.MyRecyclerView
import org.fossify.gallery.R
import org.fossify.gallery.activities.SearchActivity
import org.fossify.gallery.activities.SimpleActivity
import org.fossify.gallery.adapters.DirectoryAdapter
import org.fossify.gallery.databinding.FragmentAlbumsBinding
import org.fossify.gallery.dialogs.ChangeSortingDialog
import org.fossify.gallery.dialogs.ChangeViewTypeDialog
import org.fossify.gallery.dialogs.FilterMediaDialog
import org.fossify.gallery.dialogs.GrantAllFilesDialog
import org.fossify.gallery.extensions.addTempFolderIfNeeded
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.createDirectoryFromMedia
import org.fossify.gallery.extensions.directoryDB
import org.fossify.gallery.extensions.getCachedDirectories
import org.fossify.gallery.extensions.getCachedMedia
import org.fossify.gallery.extensions.getDirectorySortingValue
import org.fossify.gallery.extensions.getDirsToShow
import org.fossify.gallery.extensions.getDistinctPath
import org.fossify.gallery.extensions.getFavoritePaths
import org.fossify.gallery.extensions.getNoMediaFoldersSync
import org.fossify.gallery.extensions.getOTGFolderChildrenNames
import org.fossify.gallery.extensions.getSortedDirectories
import org.fossify.gallery.extensions.handleExcludedFolderPasswordProtection
import org.fossify.gallery.extensions.isDownloadsFolder
import org.fossify.gallery.extensions.launchAbout
import org.fossify.gallery.extensions.launchCamera
import org.fossify.gallery.extensions.launchSettings
import org.fossify.gallery.extensions.mediaDB
import org.fossify.gallery.extensions.movePathsInRecycleBin
import org.fossify.gallery.extensions.movePinnedDirectoriesToFront
import org.fossify.gallery.extensions.openRecycleBin
import org.fossify.gallery.extensions.removeInvalidDBDirectories
import org.fossify.gallery.extensions.storeDirectoryItems
import org.fossify.gallery.extensions.tryDeleteFileDirItem
import org.fossify.gallery.extensions.updateDBDirectory
import org.fossify.gallery.helpers.GROUP_BY_DATE_TAKEN_DAILY
import org.fossify.gallery.helpers.GROUP_BY_DATE_TAKEN_MONTHLY
import org.fossify.gallery.helpers.GROUP_BY_LAST_MODIFIED_DAILY
import org.fossify.gallery.helpers.GROUP_BY_LAST_MODIFIED_MONTHLY
import org.fossify.gallery.helpers.LOCATION_INTERNAL
import org.fossify.gallery.helpers.MAX_COLUMN_COUNT
import org.fossify.gallery.helpers.MediaFetcher
import org.fossify.gallery.helpers.RECYCLE_BIN
import org.fossify.gallery.helpers.TYPE_GIFS
import org.fossify.gallery.helpers.TYPE_IMAGES
import org.fossify.gallery.helpers.TYPE_RAWS
import org.fossify.gallery.helpers.TYPE_SVGS
import org.fossify.gallery.helpers.TYPE_VIDEOS
import org.fossify.gallery.helpers.getDefaultFileFilter
import org.fossify.gallery.helpers.getPermissionToRequest
import org.fossify.gallery.interfaces.DirectoryOperationsListener
import org.fossify.gallery.interfaces.HostContract
import org.fossify.gallery.interfaces.HostedScreen
import org.fossify.gallery.interfaces.PickerMode
import org.fossify.gallery.interfaces.selectionBridge
import org.fossify.gallery.models.Directory
import org.fossify.gallery.models.Medium
import java.io.File

/**
 * The folder grid: loads, caches and refreshes directories, and handles sorting, filtering, view
 * type, pinch zoom and folder operations. Hosted by [HostContract] activities.
 */
class AlbumsFragment : Fragment(), DirectoryOperationsListener, HostedScreen {
    companion object {
        private const val LAST_MEDIA_CHECK_PERIOD = 3000L
    }

    private var _binding: FragmentAlbumsBinding? = null
    private val binding get() = _binding!!

    private var mIsGettingDirs = false
    private var mLoadedInitialPhotos = false
    private var mShouldStopFetching = false
    private var mLatestMediaId = 0L
    private var mLatestMediaDateId = 0L
    private var mLastSearchedText = ""

    // used at "Group direct subfolders" for navigation
    private var mCurrentPathPrefix = ""

    // used at "Group direct subfolders" for navigating Up with the back button
    private var mOpenedSubfolders = arrayListOf("")

    private var mLastMediaHandler = Handler(Looper.getMainLooper())
    private var mZoomListener: MyRecyclerView.MyZoomListener? = null
    private var mLastMediaFetcher: MediaFetcher? = null
    private var mDirs = ArrayList<Directory>()
    private var mDirsIgnoringSearch = ArrayList<Directory>()

    private var mStoredAnimateGifs = true
    private var mStoredCropThumbnails = true
    private var mStoredScrollHorizontally = true
    private var mStoredTextColor = 0
    private var mStoredPrimaryColor = 0
    private var mStoredStyleString = ""

    private val host get() = requireActivity() as HostContract
    private val act get() = requireActivity() as SimpleActivity
    private val config get() = requireContext().config
    private val pickerMode: PickerMode get() = host.pickerMode

    /** Called before each load once permissions are granted, e.g. to open the default folder. */
    var beforeLoad: (() -> Unit)? = null

    /** Extra space under the grid, e.g. for a floating navigation bar drawn by the host. */
    var extraBottomPadding = 0
        set(value) {
            field = value
            _binding?.directoriesGrid?.let { ViewCompat.requestApplyInsets(it) }
        }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        check(context is HostContract) { "AlbumsFragment must be hosted by a HostContract activity" }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAlbumsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.directoriesGrid.clipToPadding = false
        ViewCompat.setOnApplyWindowInsetsListener(binding.directoriesGrid) { grid, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            grid.updatePadding(bottom = bars.bottom + extraBottomPadding)
            insets
        }

        binding.directoriesRefreshLayout.setOnRefreshListener { getDirectories() }
        binding.directoriesSwitchSearching.setOnClickListener { launchSearchActivity() }
        storeStateVariables()
        setupLatestMediaId()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        mShouldStopFetching = true
        mLastMediaFetcher?.shouldStop = true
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

    override fun isScrolledToTop() = _binding?.directoriesGrid?.canScrollVertically(-1) != true

    /** [isTabSwitch]: shown again by the host without pausing; loaded folders are kept as they are. */
    private fun onBecameVisible(isTabSwitch: Boolean = false) {
        val context = requireContext()
        setupOptionsMenu()

        if (mStoredAnimateGifs != config.animateGifs) {
            getRecyclerAdapter()?.updateAnimateGifs(config.animateGifs)
        }

        if (mStoredCropThumbnails != config.cropThumbnails) {
            getRecyclerAdapter()?.updateCropThumbnails(config.cropThumbnails)
        }

        if (mStoredScrollHorizontally != config.scrollHorizontally) {
            mLoadedInitialPhotos = false
            binding.directoriesGrid.adapter = null
            getDirectories()
        }

        if (mStoredTextColor != context.getProperTextColor()) {
            getRecyclerAdapter()?.updateTextColor(context.getProperTextColor())
        }

        val primaryColor = context.getProperPrimaryColor()
        if (mStoredPrimaryColor != primaryColor) {
            getRecyclerAdapter()?.updatePrimaryColor()
        }

        val styleString = "${config.folderStyle}${config.showFolderMediaCount}${config.limitFolderTitle}"
        if (mStoredStyleString != styleString) {
            setupAdapter(mDirs, forceRecreate = true)
        }

        binding.directoriesFastscroller.updateColors(primaryColor)
        binding.directoriesRefreshLayout.isEnabled = config.enablePullToRefresh
        getRecyclerAdapter()?.apply {
            dateFormat = config.dateFormat
            timeFormat = context.getTimeFormat()
        }

        binding.directoriesEmptyPlaceholder.setTextColor(context.getProperTextColor())
        binding.directoriesEmptyPlaceholder2.setTextColor(primaryColor)
        binding.directoriesSwitchSearching.setTextColor(primaryColor)
        binding.directoriesSwitchSearching.underlineText()
        binding.directoriesEmptyPlaceholder2.bringToFront()

        if (isTabSwitch && mLoadedInitialPhotos) {
            checkLastMediaChanged()
        } else if (!host.isScreenSearchOpen()) {
            host.invalidateScreenMenu()
            tryLoadGallery()
        }

        setupSearch()
    }

    private fun onBecameHidden() {
        _binding?.directoriesRefreshLayout?.isRefreshing = false
        mIsGettingDirs = false
        storeStateVariables()
        mLastMediaHandler.removeCallbacksAndMessages(null)
    }

    override fun onBackPressed(): Boolean {
        return if (config.groupDirectSubfolders && mCurrentPathPrefix.isNotEmpty()) {
            mOpenedSubfolders.removeAt(mOpenedSubfolders.lastIndex)
            mCurrentPathPrefix = mOpenedSubfolders.last()
            setupAdapter(mDirs)
            true
        } else {
            false
        }
    }

    private fun prepareMenu(menu: Menu) {
        if (!pickerMode.isPicking) {
            menu.findItem(R.id.column_count)?.isVisible = config.viewTypeFolders == VIEW_TYPE_GRID
            menu.findItem(R.id.set_as_default_folder)?.isVisible = config.defaultFolder.isNotEmpty()
            menu.findItem(R.id.open_recycle_bin)?.isVisible =
                config.useRecycleBin && !config.showRecycleBinAtFolders
            menu.findItem(R.id.more_apps_from_us)?.isVisible =
                resources.getBoolean(org.fossify.commons.R.bool.is_google_play_build)
        }

        menu.findItem(R.id.temporarily_show_hidden)?.isVisible = !config.shouldShowHidden
        menu.findItem(R.id.stop_showing_hidden)?.isVisible =
            (!isRPlus() || isExternalStorageManager()) && config.temporarilyShowHidden

        menu.findItem(R.id.temporarily_show_excluded)?.isVisible = !config.temporarilyShowExcluded
        menu.findItem(R.id.stop_showing_excluded)?.isVisible = config.temporarilyShowExcluded
    }

    private fun setupOptionsMenu() {
        val menuId = when {
            pickerMode.isPicking -> R.menu.menu_main_intent
            host.isTabbedHost -> R.menu.menu_albums_host
            else -> R.menu.menu_main
        }
        host.setScreenMenu(menuId, ::prepareMenu, ::onMenuItemClick)
        host.setScreenTitle(getString(R.string.albums))
        setupSearch()
    }

    private fun setupSearch() {
        val hint = if (config.searchAllFilesByDefault) {
            getString(org.fossify.commons.R.string.search_files)
        } else {
            getString(org.fossify.commons.R.string.search_folders)
        }

        host.setScreenSearch(hint) { text ->
            mLastSearchedText = text
            setupAdapter(mDirsIgnoringSearch, text)
            _binding?.apply {
                directoriesRefreshLayout.isEnabled = text.isEmpty() && config.enablePullToRefresh
                directoriesSwitchSearching.beVisibleIf(text.isNotEmpty())
            }
        }
    }

    private fun onMenuItemClick(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.sort -> showSortingDialog()
            R.id.filter -> showFilterMediaDialog()
            R.id.search -> launchSearchActivity()
            R.id.open_camera -> act.launchCamera()
            R.id.show_all -> showAllMedia()
            R.id.change_view_type -> changeViewType()
            R.id.temporarily_show_hidden -> tryToggleTemporarilyShowHidden()
            R.id.stop_showing_hidden -> tryToggleTemporarilyShowHidden()
            R.id.temporarily_show_excluded -> tryToggleTemporarilyShowExcluded()
            R.id.stop_showing_excluded -> tryToggleTemporarilyShowExcluded()
            R.id.create_new_folder -> createNewFolder()
            R.id.open_recycle_bin -> act.openRecycleBin()
            R.id.column_count -> changeColumnCount()
            R.id.set_as_default_folder -> setAsDefaultFolder()
            R.id.more_apps_from_us -> act.launchMoreAppsFromUsIntent()
            R.id.settings -> act.launchSettings()
            R.id.about -> act.launchAbout()
            else -> return false
        }
        return true
    }

    private fun getRecyclerAdapter() = _binding?.directoriesGrid?.adapter as? DirectoryAdapter

    private fun storeStateVariables() {
        val context = context ?: return
        mStoredTextColor = context.getProperTextColor()
        mStoredPrimaryColor = context.getProperPrimaryColor()
        config.apply {
            mStoredAnimateGifs = animateGifs
            mStoredCropThumbnails = cropThumbnails
            mStoredScrollHorizontally = scrollHorizontally
            mStoredStyleString = "$folderStyle$showFolderMediaCount$limitFolderTitle"
        }
    }

    private fun checkOTGPath() {
        val activity = act
        ensureBackgroundThread {
            val config = activity.config
            if (!config.wasOTGHandled && activity.hasPermission(getPermissionToRequest()) && activity.hasOTGConnected() && config.OTGPath.isEmpty()) {
                activity.getStorageDirectories().firstOrNull {
                    it.trimEnd('/') != activity.internalStoragePath
                        && it.trimEnd('/') != activity.sdCardPath
                }?.apply {
                    config.wasOTGHandled = true
                    val otgPath = trimEnd('/')
                    config.OTGPath = otgPath
                    config.addIncludedFolder(otgPath)
                }
            }
        }
    }

    private fun checkDefaultSpamFolders() {
        if (!config.spamFoldersChecked) {
            val spamFolders = arrayListOf(
                "/storage/emulated/0/Android/data/com.facebook.orca/files/stickers"
            )

            val otgPath = config.OTGPath
            spamFolders.forEach {
                if (act.getDoesFilePathExist(it, otgPath)) {
                    config.addExcludedFolder(it)
                }
            }
            config.spamFoldersChecked = true
        }
    }

    /**
     * Wraps loading in the host's permission flow; it runs the callback only when loading should
     * happen now. Defaults to a plain media permission request.
     */
    var permissionGate: ((onReady: () -> Unit) -> Unit)? = null

    private fun tryLoadGallery() {
        val gate = permissionGate ?: { onReady ->
            act.requestMediaPermissions(enableRationale = true, onGranted = onReady)
        }
        gate {
            if (_binding == null) {
                return@gate
            }

            beforeLoad?.invoke()
            checkOTGPath()
            checkDefaultSpamFolders()

            if (config.showAll && !pickerMode.isPicking && !host.isTabbedHost) {
                showAllMedia()
            } else {
                getDirectories()
            }

            setupLayoutManager()
        }
    }

    private fun getDirectories() {
        if (mIsGettingDirs) {
            return
        }

        mShouldStopFetching = true
        mIsGettingDirs = true
        act.getCachedDirectories(pickerMode.onlyVideos, pickerMode.onlyImages) {
            gotDirectories(act.addTempFolderIfNeeded(it))
        }
    }

    private fun launchSearchActivity() {
        act.hideKeyboard()
        startActivity(Intent(act, SearchActivity::class.java))
        binding.root.postDelayed({ (activity as? HostContract)?.closeScreenSearch() }, 500)
    }

    fun onSearchOpened() {
        if (config.searchAllFilesByDefault) {
            launchSearchActivity()
        }
    }

    private fun showSortingDialog() {
        ChangeSortingDialog(act, true, false) {
            binding.directoriesGrid.adapter = null
            if (config.directorySorting and SORT_BY_DATE_MODIFIED != 0 || config.directorySorting and SORT_BY_DATE_TAKEN != 0) {
                getDirectories()
            } else {
                ensureBackgroundThread {
                    gotDirectories(getCurrentlyDisplayedDirs())
                }
            }

            getRecyclerAdapter()?.directorySorting = config.directorySorting
        }
    }

    private fun showFilterMediaDialog() {
        FilterMediaDialog(act) {
            mShouldStopFetching = true
            binding.directoriesRefreshLayout.isRefreshing = true
            binding.directoriesGrid.adapter = null
            getDirectories()
        }
    }

    private fun showAllMedia() {
        config.showAll = true
        host.openFolder("")
    }

    private fun changeViewType() {
        ChangeViewTypeDialog(act, true) {
            host.invalidateScreenMenu()
            setupLayoutManager()
            binding.directoriesGrid.adapter = null
            setupAdapter(getRecyclerAdapter()?.dirs ?: mDirs)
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
        binding.directoriesGrid.adapter = null
        getDirectories()
        host.invalidateScreenMenu()
    }

    private fun tryToggleTemporarilyShowExcluded() {
        if (config.temporarilyShowExcluded) {
            toggleTemporarilyShowExcluded(false)
        } else {
            act.handleExcludedFolderPasswordProtection {
                toggleTemporarilyShowExcluded(true)
            }
        }
    }

    private fun toggleTemporarilyShowExcluded(show: Boolean) {
        mLoadedInitialPhotos = false
        config.temporarilyShowExcluded = show
        binding.directoriesGrid.adapter = null
        getDirectories()
        host.invalidateScreenMenu()
    }

    override fun deleteFolders(folders: ArrayList<File>) {
        val activity = act
        @Suppress("UNCHECKED_CAST")
        val fileDirItems = folders
            .asSequence()
            .filter { it.isDirectory }
            .map { FileDirItem(it.absolutePath, it.name, true) }
            .toMutableList() as ArrayList<FileDirItem>

        when {
            fileDirItems.isEmpty() -> return
            fileDirItems.size == 1 -> {
                try {
                    activity.toast(
                        String.format(
                            getString(org.fossify.commons.R.string.deleting_folder),
                            fileDirItems.first().name
                        )
                    )
                } catch (e: Exception) {
                    activity.showErrorToast(e)
                }
            }

            else -> {
                val baseString = if (config.useRecycleBin && !config.tempSkipRecycleBin) {
                    org.fossify.commons.R.plurals.moving_items_into_bin
                } else {
                    org.fossify.commons.R.plurals.delete_items
                }

                activity.toast(
                    msg = resources.getQuantityString(baseString, fileDirItems.size, fileDirItems.size)
                )
            }
        }

        val itemsToDelete = ArrayList<FileDirItem>()
        val filter = config.filterMedia
        val showHidden = config.shouldShowHidden
        fileDirItems.filter { it.isDirectory }.forEach {
            val files = File(it.path).listFiles()
            files?.filter {
                it.absolutePath.isMediaFile()
                    && (showHidden || !it.name.startsWith('.'))
                    && ((it.isImageFast() && filter and TYPE_IMAGES != 0)
                    || (it.isVideoFast() && filter and TYPE_VIDEOS != 0)
                    || (it.isGif() && filter and TYPE_GIFS != 0)
                    || (it.isRawFast() && filter and TYPE_RAWS != 0)
                    || (it.isSvg() && filter and TYPE_SVGS != 0))
            }?.mapTo(itemsToDelete) { it.toFileDirItem(activity.applicationContext) }
        }

        if (config.useRecycleBin && !config.tempSkipRecycleBin) {
            val pathsToDelete = ArrayList<String>()
            itemsToDelete.mapTo(pathsToDelete) { it.path }

            activity.movePathsInRecycleBin(pathsToDelete) {
                if (it) {
                    deleteFilteredFileDirItems(itemsToDelete, folders)
                } else {
                    activity.toast(org.fossify.commons.R.string.unknown_error_occurred)
                }
            }
        } else {
            deleteFilteredFileDirItems(itemsToDelete, folders)
        }
    }

    private fun deleteFilteredFileDirItems(fileDirItems: ArrayList<FileDirItem>, folders: ArrayList<File>) {
        val activity = act
        val otgPath = config.OTGPath
        activity.deleteFiles(fileDirItems) {
            activity.runOnUiThread {
                if (_binding != null) {
                    refreshItems()
                }
            }

            ensureBackgroundThread {
                folders.filter { !activity.getDoesFilePathExist(it.absolutePath, otgPath) }.forEach {
                    activity.directoryDB.deleteDirPath(it.absolutePath)
                }

                if (activity.config.deleteEmptyFolders) {
                    folders.filter {
                        !it.absolutePath.isDownloadsFolder()
                            && it.isDirectory
                            && it.toFileDirItem(activity).getProperFileCount(activity, true) == 0
                    }.forEach {
                        activity.tryDeleteFileDirItem(it.toFileDirItem(activity), true, true)
                    }
                }
            }
        }
    }

    private fun setupLayoutManager() {
        if (config.viewTypeFolders == VIEW_TYPE_GRID) {
            setupGridLayoutManager()
        } else {
            setupListLayoutManager()
        }

        (binding.directoriesRefreshLayout.layoutParams as RelativeLayout.LayoutParams)
            .addRule(RelativeLayout.BELOW, R.id.directories_switch_searching)
    }

    private fun setupGridLayoutManager() {
        val layoutManager = binding.directoriesGrid.layoutManager as MyGridLayoutManager
        if (config.scrollHorizontally) {
            layoutManager.orientation = RecyclerView.HORIZONTAL
            binding.directoriesRefreshLayout.layoutParams = RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        } else {
            layoutManager.orientation = RecyclerView.VERTICAL
            binding.directoriesRefreshLayout.layoutParams = RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        layoutManager.spanCount = config.dirColumnCnt
    }

    private fun setupListLayoutManager() {
        val layoutManager = binding.directoriesGrid.layoutManager as MyGridLayoutManager
        layoutManager.spanCount = 1
        layoutManager.orientation = RecyclerView.VERTICAL
        binding.directoriesRefreshLayout.layoutParams = RelativeLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        mZoomListener = null
    }

    private fun initZoomListener() {
        if (config.viewTypeFolders == VIEW_TYPE_GRID) {
            val layoutManager = binding.directoriesGrid.layoutManager as MyGridLayoutManager
            mZoomListener = object : MyRecyclerView.MyZoomListener {
                override fun zoomIn() {
                    if (layoutManager.spanCount > 1) {
                        reduceColumnCount()
                        getRecyclerAdapter()?.finishActMode()
                    }
                }

                override fun zoomOut() {
                    if (layoutManager.spanCount < MAX_COLUMN_COUNT) {
                        increaseColumnCount()
                        getRecyclerAdapter()?.finishActMode()
                    }
                }
            }
        } else {
            mZoomListener = null
        }
    }

    fun createNewFolder() {
        val activity = act
        FilePickerDialog(activity, activity.internalStoragePath, false, config.shouldShowHidden, false, true) {
            CreateNewFolderDialog(activity, it) {
                activity.config.tempFolderPath = it
                ensureBackgroundThread {
                    gotDirectories(activity.addTempFolderIfNeeded(getCurrentlyDisplayedDirs()))
                }
            }
        }
    }

    private fun changeColumnCount() {
        val items = ArrayList<RadioItem>()
        for (i in 1..MAX_COLUMN_COUNT) {
            items.add(
                RadioItem(
                    id = i,
                    title = resources.getQuantityString(org.fossify.commons.R.plurals.column_counts, i, i)
                )
            )
        }

        val currentColumnCount = (binding.directoriesGrid.layoutManager as MyGridLayoutManager).spanCount
        RadioGroupDialog(act, items, currentColumnCount) {
            val newColumnCount = it as Int
            if (currentColumnCount != newColumnCount) {
                config.dirColumnCnt = newColumnCount
                columnCountChanged()
            }
        }
    }

    private fun increaseColumnCount() {
        config.dirColumnCnt += 1
        columnCountChanged()
    }

    private fun reduceColumnCount() {
        config.dirColumnCnt -= 1
        columnCountChanged()
    }

    private fun columnCountChanged() {
        (binding.directoriesGrid.layoutManager as MyGridLayoutManager).spanCount = config.dirColumnCnt
        host.invalidateScreenMenu()
        getRecyclerAdapter()?.apply {
            notifyItemRangeChanged(0, dirs.size)
        }
    }

    private fun itemClicked(path: String) {
        act.handleLockedFolderOpening(path) { success ->
            if (success) {
                act.hideKeyboard()
                host.openFolder(path)
            }
        }
    }

    private fun gotDirectories(newDirs: ArrayList<Directory>) {
        val activity = activity as? SimpleActivity ?: return
        val config = activity.config
        mIsGettingDirs = false
        mShouldStopFetching = false

        // if hidden item showing is disabled but all Favorite items are hidden, hide the Favorites folder
        if (!config.shouldShowHidden) {
            val favoritesFolder = newDirs.firstOrNull { it.areFavorites() }
            if (favoritesFolder != null && favoritesFolder.tmb.getFilenameFromPath().startsWith('.')) {
                newDirs.remove(favoritesFolder)
            }
        }

        val dirs = activity.getSortedDirectories(newDirs)
        if (config.groupDirectSubfolders) {
            @Suppress("UNCHECKED_CAST")
            mDirs = dirs.clone() as ArrayList<Directory>
        }

        var isPlaceholderVisible = dirs.isEmpty()

        activity.runOnUiThread {
            if (_binding != null) {
                checkPlaceholderVisibility(dirs)
                @Suppress("UNCHECKED_CAST")
                setupAdapter(dirs.clone() as ArrayList<Directory>)
            }
        }

        // cached folders have been loaded, recheck folders one by one starting with the first displayed
        mLastMediaFetcher?.shouldStop = true
        mLastMediaFetcher = MediaFetcher(activity.applicationContext)
        val getImagesOnly = pickerMode.onlyImages
        val getVideosOnly = pickerMode.onlyVideos
        val favoritePaths = activity.getFavoritePaths()
        val hiddenString = activity.getString(R.string.hidden)
        val albumCovers = config.parseAlbumCovers()
        val includedFolders = config.includedFolders
        val noMediaFolders = activity.getNoMediaFoldersSync()
        val tempFolderPath = config.tempFolderPath
        val getProperFileSize = config.directorySorting and SORT_BY_SIZE != 0
        val dirPathsToRemove = ArrayList<String>()
        val lastModifieds = mLastMediaFetcher!!.getLastModifieds()
        val dateTakens = mLastMediaFetcher!!.getDateTakens()

        if (config.showRecycleBinAtFolders && !config.showRecycleBinLast && !dirs.map { it.path }.contains(RECYCLE_BIN)) {
            try {
                if (activity.mediaDB.getDeletedMediaCount() > 0) {
                    val recycleBin = Directory().apply {
                        path = RECYCLE_BIN
                        name = activity.getString(org.fossify.commons.R.string.recycle_bin)
                        location = LOCATION_INTERNAL
                    }

                    dirs.add(0, recycleBin)
                }
            } catch (ignored: Exception) {
            }
        }

        if (dirs.map { it.path }.contains(FAVORITES)) {
            if (activity.mediaDB.getFavoritesCount() > 0) {
                val favorites = Directory().apply {
                    path = FAVORITES
                    name = activity.getString(org.fossify.commons.R.string.favorites)
                    location = LOCATION_INTERNAL
                }

                dirs.add(0, favorites)
            }
        }

        // fetch files from MediaStore only, unless the app has the MANAGE_EXTERNAL_STORAGE permission on Android 11+
        val android11Files = mLastMediaFetcher?.getAndroid11FolderMedia(
            isPickImage = getImagesOnly,
            isPickVideo = getVideosOnly,
            favoritePaths = favoritePaths,
            getFavoritePathsOnly = false,
            getProperDateTaken = true,
            dateTakens = dateTakens
        )
        try {
            for (directory in dirs) {
                if (mShouldStopFetching || activity.isDestroyed || activity.isFinishing) {
                    return
                }

                val sorting = config.getFolderSorting(directory.path)
                val grouping = config.getFolderGrouping(directory.path)
                val getProperDateTaken = config.directorySorting and SORT_BY_DATE_TAKEN != 0
                    || sorting and SORT_BY_DATE_TAKEN != 0
                    || grouping and GROUP_BY_DATE_TAKEN_DAILY != 0
                    || grouping and GROUP_BY_DATE_TAKEN_MONTHLY != 0

                val getProperLastModified = config.directorySorting and SORT_BY_DATE_MODIFIED != 0
                    || sorting and SORT_BY_DATE_MODIFIED != 0
                    || grouping and GROUP_BY_LAST_MODIFIED_DAILY != 0
                    || grouping and GROUP_BY_LAST_MODIFIED_MONTHLY != 0

                val curMedia = mLastMediaFetcher!!.getFilesFrom(
                    curPath = directory.path,
                    isPickImage = getImagesOnly,
                    isPickVideo = getVideosOnly,
                    getProperDateTaken = getProperDateTaken,
                    getProperLastModified = getProperLastModified,
                    getProperFileSize = getProperFileSize,
                    favoritePaths = favoritePaths,
                    getVideoDurations = false,
                    lastModifieds = lastModifieds,
                    dateTakens = dateTakens,
                    android11Files = android11Files
                )

                val newDir = if (curMedia.isEmpty()) {
                    if (directory.path != tempFolderPath) {
                        dirPathsToRemove.add(directory.path)
                    }
                    directory
                } else {
                    activity.createDirectoryFromMedia(
                        path = directory.path,
                        curMedia = curMedia,
                        albumCovers = albumCovers,
                        hiddenString = hiddenString,
                        includedFolders = includedFolders,
                        getProperFileSize = getProperFileSize,
                        noMediaFolders = noMediaFolders
                    )
                }

                // we are looping through the already displayed folders looking for changes, do not do anything if nothing changed
                if (directory.copy(subfoldersCount = 0, subfoldersMediaCount = 0) == newDir) {
                    continue
                }

                directory.apply {
                    tmb = newDir.tmb
                    name = newDir.name
                    mediaCnt = newDir.mediaCnt
                    modified = newDir.modified
                    taken = newDir.taken
                    this@apply.size = newDir.size
                    types = newDir.types
                    sortValue = activity.getDirectorySortingValue(curMedia, path, name, size, mediaCnt)
                }

                setupAdapter(dirs)

                // update directories and media files in the local db, delete invalid items. Intentionally creating a new thread
                activity.updateDBDirectory(directory)
                if (!directory.isRecycleBin() && !directory.areFavorites()) {
                    Thread {
                        try {
                            activity.mediaDB.insertAll(curMedia)
                        } catch (ignored: Exception) {
                        }
                    }.start()
                }

                if (!directory.isRecycleBin()) {
                    activity.getCachedMedia(directory.path, getVideosOnly, getImagesOnly) {
                        val mediaToDelete = ArrayList<Medium>()
                        it.forEach {
                            if (!curMedia.contains(it)) {
                                val medium = it as? Medium
                                val path = medium?.path
                                if (path != null) {
                                    mediaToDelete.add(medium)
                                }
                            }
                        }
                        activity.mediaDB.deleteMedia(*mediaToDelete.toTypedArray())
                    }
                }
            }

            if (dirPathsToRemove.isNotEmpty()) {
                val dirsToRemove = dirs.filter { dirPathsToRemove.contains(it.path) }
                dirsToRemove.forEach {
                    activity.directoryDB.deleteDirPath(it.path)
                }
                dirs.removeAll(dirsToRemove)
                setupAdapter(dirs)
            }
        } catch (ignored: Exception) {
        }

        val foldersToScan = mLastMediaFetcher!!.getFoldersToScan()
        foldersToScan.remove(FAVORITES)
        foldersToScan.add(0, FAVORITES)
        if (config.showRecycleBinAtFolders) {
            if (foldersToScan.contains(RECYCLE_BIN)) {
                foldersToScan.remove(RECYCLE_BIN)
                foldersToScan.add(0, RECYCLE_BIN)
            } else {
                foldersToScan.add(0, RECYCLE_BIN)
            }
        } else {
            foldersToScan.remove(RECYCLE_BIN)
        }

        dirs.filterNot { it.path == RECYCLE_BIN || it.path == FAVORITES }.forEach {
            foldersToScan.remove(it.path)
        }

        // check the remaining folders which were not cached at all yet
        for (folder in foldersToScan) {
            if (mShouldStopFetching || activity.isDestroyed || activity.isFinishing) {
                return
            }

            val sorting = config.getFolderSorting(folder)
            val grouping = config.getFolderGrouping(folder)
            val getProperDateTaken = config.directorySorting and SORT_BY_DATE_TAKEN != 0
                || sorting and SORT_BY_DATE_TAKEN != 0
                || grouping and GROUP_BY_DATE_TAKEN_DAILY != 0
                || grouping and GROUP_BY_DATE_TAKEN_MONTHLY != 0

            val getProperLastModified = config.directorySorting and SORT_BY_DATE_MODIFIED != 0
                || sorting and SORT_BY_DATE_MODIFIED != 0
                || grouping and GROUP_BY_LAST_MODIFIED_DAILY != 0
                || grouping and GROUP_BY_LAST_MODIFIED_MONTHLY != 0

            val newMedia = mLastMediaFetcher!!.getFilesFrom(
                curPath = folder,
                isPickImage = getImagesOnly,
                isPickVideo = getVideosOnly,
                getProperDateTaken = getProperDateTaken,
                getProperLastModified = getProperLastModified,
                getProperFileSize = getProperFileSize,
                favoritePaths = favoritePaths,
                getVideoDurations = false,
                lastModifieds = lastModifieds,
                dateTakens = dateTakens,
                android11Files = android11Files
            )

            if (newMedia.isEmpty()) {
                continue
            }

            if (isPlaceholderVisible) {
                isPlaceholderVisible = false
                activity.runOnUiThread {
                    _binding?.apply {
                        directoriesEmptyPlaceholder.beGone()
                        directoriesEmptyPlaceholder2.beGone()
                        directoriesFastscroller.beVisible()
                    }
                }
            }

            val newDir = activity.createDirectoryFromMedia(
                path = folder,
                curMedia = newMedia,
                albumCovers = albumCovers,
                hiddenString = hiddenString,
                includedFolders = includedFolders,
                getProperFileSize = getProperFileSize,
                noMediaFolders = noMediaFolders
            )
            dirs.add(newDir)
            setupAdapter(dirs)

            // make sure to create a new thread for these operations, dont just use the common bg thread
            Thread {
                try {
                    activity.directoryDB.insert(newDir)
                    if (folder != RECYCLE_BIN && folder != FAVORITES) {
                        activity.mediaDB.insertAll(newMedia)
                    }
                } catch (ignored: Exception) {
                }
            }.start()
        }

        mLoadedInitialPhotos = true
        if (config.appRunCount > 1) {
            checkLastMediaChanged()
        }

        activity.runOnUiThread {
            if (_binding != null) {
                binding.directoriesRefreshLayout.isRefreshing = false
                checkPlaceholderVisibility(dirs)
            }
        }

        checkInvalidDirectories(dirs)
        if (mDirs.size > 50) {
            excludeSpamFolders()
        }

        val excludedFolders = config.excludedFolders
        @Suppress("UNCHECKED_CAST")
        val everShownFolders = config.everShownFolders.toMutableSet() as HashSet<String>

        // do not add excluded folders and their subfolders at everShownFolders
        dirs.filter { dir ->
            return@filter !excludedFolders.any { dir.path.startsWith(it) }
        }.mapTo(everShownFolders) { it.path }

        try {
            // scan the internal storage from time to time for new folders
            if (config.appRunCount == 1 || config.appRunCount % 30 == 0) {
                everShownFolders.addAll(getFoldersWithMedia(config.internalStoragePath))
            }

            // catch some extreme exceptions like too many everShownFolders for storing, shouldnt really happen
            config.everShownFolders = everShownFolders
        } catch (e: Exception) {
            config.everShownFolders = HashSet()
        }

        @Suppress("UNCHECKED_CAST")
        mDirs = dirs.clone() as ArrayList<Directory>
    }

    private fun setAsDefaultFolder() {
        config.defaultFolder = ""
        host.invalidateScreenMenu()
    }

    private fun checkPlaceholderVisibility(dirs: ArrayList<Directory>) {
        val binding = _binding ?: return
        binding.directoriesEmptyPlaceholder.beVisibleIf(dirs.isEmpty() && mLoadedInitialPhotos)
        binding.directoriesEmptyPlaceholder2.beVisibleIf(dirs.isEmpty() && mLoadedInitialPhotos)

        if (host.isScreenSearchOpen()) {
            binding.directoriesEmptyPlaceholder.text = getString(org.fossify.commons.R.string.no_items_found)
            binding.directoriesEmptyPlaceholder2.beGone()
        } else if (dirs.isEmpty() && config.filterMedia == getDefaultFileFilter()) {
            if (isRPlus() && !isExternalStorageManager()) {
                binding.directoriesEmptyPlaceholder.text = getString(org.fossify.commons.R.string.no_items_found)
                binding.directoriesEmptyPlaceholder2.beGone()
            } else {
                binding.directoriesEmptyPlaceholder.text = getString(R.string.no_media_add_included)
                binding.directoriesEmptyPlaceholder2.text = getString(R.string.add_folder)
            }

            binding.directoriesEmptyPlaceholder2.setOnClickListener {
                act.showAddIncludedFolderDialog { refreshItems() }
            }
        } else {
            binding.directoriesEmptyPlaceholder.text = getString(R.string.no_media_with_filters)
            binding.directoriesEmptyPlaceholder2.text = getString(R.string.change_filters_underlined)

            binding.directoriesEmptyPlaceholder2.setOnClickListener {
                showFilterMediaDialog()
            }
        }

        binding.directoriesEmptyPlaceholder2.underlineText()
        binding.directoriesFastscroller.beVisibleIf(binding.directoriesEmptyPlaceholder.isGone())
        binding.directoriesSectionHeader.beVisibleIf(
            host.isTabbedHost && dirs.isNotEmpty() && mLastSearchedText.isEmpty() && mCurrentPathPrefix.isEmpty()
        )
        binding.directoriesSectionHeader.setTextColor(requireContext().getProperTextColor())
    }

    private fun setupAdapter(
        dirs: ArrayList<Directory>,
        textToSearch: String = mLastSearchedText,
        forceRecreate: Boolean = false
    ) {
        val activity = activity as? SimpleActivity ?: return
        val binding = _binding ?: return
        val currAdapter = binding.directoriesGrid.adapter
        @Suppress("UNCHECKED_CAST")
        val distinctDirs = dirs
            .distinctBy { it.path.getDistinctPath() }
            .toMutableList() as ArrayList<Directory>

        val sortedDirs = activity.getSortedDirectories(distinctDirs)
        @Suppress("UNCHECKED_CAST")
        var dirsToShow = activity.getDirsToShow(
            dirs = sortedDirs,
            allDirs = mDirs,
            currentPathPrefix = mCurrentPathPrefix
        ).clone() as ArrayList<Directory>

        if (currAdapter == null || forceRecreate) {
            mDirsIgnoringSearch = dirs
            activity.runOnUiThread {
                if (_binding == null) return@runOnUiThread
                initZoomListener()
                DirectoryAdapter(
                    activity,
                    dirsToShow,
                    this,
                    binding.directoriesGrid,
                    pickerMode.isPickOrGetAny,
                    binding.directoriesRefreshLayout
                ) {
                    val clickedDir = it as Directory
                    val path = clickedDir.path
                    if (clickedDir.subfoldersCount == 1 || !config.groupDirectSubfolders) {
                        if (path != config.tempFolderPath) {
                            itemClicked(path)
                        }
                    } else {
                        mCurrentPathPrefix = path
                        mOpenedSubfolders.add(path)
                        setupAdapter(mDirs, "")
                    }
                }.apply {
                    val adapter = this
                    selectionListener = host.selectionBridge(
                        primaryActions = listOf(
                            R.id.cab_pin, R.id.cab_unpin, R.id.cab_hide, R.id.cab_unhide, R.id.cab_delete
                        ),
                        onAction = { adapter.actionItemPressed(it) },
                        onSelectAll = { adapter.selectAllItems() },
                        onCancel = { adapter.finishActMode() },
                    )
                    oneUiCards = host.isTabbedHost
                    setupZoomListener(mZoomListener)
                    binding.directoriesGrid.adapter = this
                    setupScrollDirection()

                    if (config.viewTypeFolders == VIEW_TYPE_LIST && activity.areSystemAnimationsEnabled) {
                        binding.directoriesGrid.scheduleLayoutAnimation()
                    }
                }
            }
        } else {
            activity.runOnUiThread {
                if (_binding == null) return@runOnUiThread
                if (textToSearch.isNotEmpty()) {
                    @Suppress("UNCHECKED_CAST")
                    dirsToShow = dirsToShow
                        .filter { it.name.contains(textToSearch, true) }
                        .sortedBy { !it.name.startsWith(textToSearch, true) }
                        .toMutableList() as ArrayList
                }
                checkPlaceholderVisibility(dirsToShow)

                (binding.directoriesGrid.adapter as? DirectoryAdapter)?.updateDirs(dirsToShow)
            }
        }

        // recyclerview sometimes becomes empty at init/update, triggering an invisible refresh like this seems to work fine
        binding.directoriesGrid.postDelayed({
            _binding?.directoriesGrid?.scrollBy(0, 0)
        }, 500)
    }

    private fun setupScrollDirection() {
        val scrollHorizontally = config.scrollHorizontally && config.viewTypeFolders == VIEW_TYPE_GRID
        binding.directoriesFastscroller.setScrollVertically(!scrollHorizontally)
    }

    private fun checkInvalidDirectories(dirs: ArrayList<Directory>) {
        val activity = activity as? SimpleActivity ?: return
        val invalidDirs = ArrayList<Directory>()
        val otgPath = activity.config.OTGPath
        dirs.filter { !it.areFavorites() && !it.isRecycleBin() }.forEach {
            if (!activity.getDoesFilePathExist(it.path, otgPath)) {
                invalidDirs.add(it)
            } else if (it.path != activity.config.tempFolderPath && (!isRPlus() || isExternalStorageManager())) {
                // avoid calling file.list() or listfiles() on Android 11+, it became way too slow
                val children = if (activity.isPathOnOTG(it.path)) {
                    activity.getOTGFolderChildrenNames(it.path)
                } else {
                    File(it.path).list()?.asList()
                }

                val hasMediaFile = children?.any {
                    it != null && (it.isMediaFile() || (it.startsWith("img_", true) && File(it).isDirectory))
                } == true

                if (!hasMediaFile) {
                    invalidDirs.add(it)
                }
            }
        }

        if (activity.getFavoritePaths().isEmpty()) {
            val favoritesFolder = dirs.firstOrNull { it.areFavorites() }
            if (favoritesFolder != null) {
                invalidDirs.add(favoritesFolder)
            }
        }

        if (activity.config.useRecycleBin) {
            try {
                val binFolder = dirs.firstOrNull { it.path == RECYCLE_BIN }
                if (binFolder != null && activity.mediaDB.getDeletedMedia().isEmpty()) {
                    invalidDirs.add(binFolder)
                }
            } catch (ignored: Exception) {
            }
        }

        if (invalidDirs.isNotEmpty()) {
            dirs.removeAll(invalidDirs)
            setupAdapter(dirs)
            invalidDirs.forEach {
                try {
                    activity.directoryDB.deleteDirPath(it.path)
                } catch (ignored: Exception) {
                }
            }
        }
    }

    private fun getCurrentlyDisplayedDirs() = getRecyclerAdapter()?.dirs ?: ArrayList()

    private fun setupLatestMediaId() {
        val activity = act
        ensureBackgroundThread {
            if (activity.hasPermission(PERMISSION_READ_STORAGE)) {
                mLatestMediaId = activity.getLatestMediaId()
                mLatestMediaDateId = activity.getLatestMediaByDateId()
            }
        }
    }

    private fun checkLastMediaChanged() {
        val activity = activity ?: return
        if (activity.isDestroyed) {
            return
        }

        mLastMediaHandler.postDelayed({
            ensureBackgroundThread {
                val mediaId = activity.getLatestMediaId()
                val mediaDateId = activity.getLatestMediaByDateId()
                if (mLatestMediaId != mediaId || mLatestMediaDateId != mediaDateId) {
                    mLatestMediaId = mediaId
                    mLatestMediaDateId = mediaDateId
                    activity.runOnUiThread {
                        if (_binding != null) {
                            getDirectories()
                        }
                    }
                } else {
                    mLastMediaHandler.removeCallbacksAndMessages(null)
                    checkLastMediaChanged()
                }
            }
        }, LAST_MEDIA_CHECK_PERIOD)
    }

    // exclude probably unwanted folders, for example facebook stickers are split between hundreds of separate folders like
    // /storage/emulated/0/Android/data/com.facebook.orca/files/stickers/175139712676531/209575122566323
    // /storage/emulated/0/Android/data/com.facebook.orca/files/stickers/497837993632037/499671223448714
    private fun excludeSpamFolders() {
        val activity = activity ?: return
        val dirs = mDirs
        ensureBackgroundThread {
            try {
                val internalPath = activity.internalStoragePath
                val checkedPaths = ArrayList<String>()
                val oftenRepeatedPaths = ArrayList<String>()
                @Suppress("UNCHECKED_CAST")
                val paths = dirs
                    .map { it.path.removePrefix(internalPath) }
                    .toMutableList() as ArrayList<String>
                paths.forEach {
                    val parts = it.split("/")
                    var currentString = ""
                    for (i in parts.indices) {
                        currentString += "${parts[i]}/"

                        if (!checkedPaths.contains(currentString)) {
                            val cnt = paths.count { it.startsWith(currentString) }
                            if (cnt > 50 && currentString.startsWith("/Android/data", true)) {
                                oftenRepeatedPaths.add(currentString)
                            }
                        }

                        checkedPaths.add(currentString)
                    }
                }

                val substringToRemove = oftenRepeatedPaths.filter {
                    val path = it
                    it == "/" || oftenRepeatedPaths.any { it != path && it.startsWith(path) }
                }

                oftenRepeatedPaths.removeAll(substringToRemove)
                val otgPath = activity.config.OTGPath
                oftenRepeatedPaths.forEach {
                    val file = File("$internalPath/$it")
                    if (activity.getDoesFilePathExist(file.absolutePath, otgPath)) {
                        activity.config.addExcludedFolder(file.absolutePath)
                    }
                }
            } catch (e: Exception) {
            }
        }
    }

    private fun getFoldersWithMedia(path: String): HashSet<String> {
        val folders = HashSet<String>()
        try {
            val files = File(path).listFiles()
            if (files != null) {
                files.sortBy { !it.isDirectory }
                for (file in files) {
                    if (file.isDirectory && !file.startsWith("${config.internalStoragePath}/Android")) {
                        folders.addAll(getFoldersWithMedia(file.absolutePath))
                    } else if (file.isFile && file.isMediaFile()) {
                        folders.add(file.parent ?: "")
                        break
                    }
                }
            }
        } catch (ignored: Exception) {
        }

        return folders
    }

    override fun refreshItems() {
        getDirectories()
    }

    override fun recheckPinnedFolders() {
        val activity = act
        ensureBackgroundThread {
            gotDirectories(activity.movePinnedDirectoriesToFront(getCurrentlyDisplayedDirs()))
        }
    }

    override fun updateDirectories(directories: ArrayList<Directory>) {
        val activity = act
        ensureBackgroundThread {
            activity.storeDirectoryItems(directories)
            activity.removeInvalidDBDirectories()
        }
    }
}
