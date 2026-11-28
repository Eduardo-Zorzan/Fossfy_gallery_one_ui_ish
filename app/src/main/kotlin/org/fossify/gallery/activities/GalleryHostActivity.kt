package org.fossify.gallery.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import org.fossify.gallery.oneui.SurfaceColors
import org.fossify.gallery.extensions.launchSettings
import org.fossify.commons.extensions.handleHiddenFolderPasswordProtection
import androidx.appcompat.content.res.AppCompatResources
import android.widget.TextView
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.GridLayout
import android.view.Gravity
import android.util.TypedValue
import android.graphics.drawable.GradientDrawable
import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.view.Menu
import org.fossify.gallery.interfaces.SelectionState
import org.fossify.commons.extensions.beVisible
import org.fossify.commons.extensions.beGone
import androidx.appcompat.widget.PopupMenu
import android.view.ViewTreeObserver
import android.view.View
import android.view.MenuItem
import android.view.ViewGroup
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import org.fossify.commons.extensions.appLockManager
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.handleLockedFolderOpening
import org.fossify.commons.extensions.hasAllPermissions
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.FAVORITES
import org.fossify.commons.helpers.isRPlus
import org.fossify.gallery.R
import org.fossify.gallery.databases.GalleryDatabase
import org.fossify.gallery.databinding.ActivityGalleryHostBinding
import org.fossify.gallery.extensions.config
import org.fossify.gallery.extensions.handleMediaManagementPrompt
import org.fossify.gallery.fragments.AlbumsFragment
import org.fossify.gallery.fragments.MediaFragment
import org.fossify.gallery.helpers.LauncherStartup
import org.fossify.gallery.helpers.PickIntents
import org.fossify.gallery.helpers.RECYCLE_BIN
import org.fossify.gallery.helpers.SHOW_TEMP_HIDDEN_DURATION
import org.fossify.gallery.helpers.getPermissionsToRequest
import org.fossify.gallery.interfaces.HostContract
import org.fossify.gallery.interfaces.HostedScreen
import org.fossify.gallery.interfaces.PickerMode
import org.fossify.gallery.oneui.OneUiHeader
import org.fossify.gallery.oneui.oneUiColors
import org.fossify.gallery.views.PillNavView
import java.io.File

/**
 * The main screen: Photos and Albums tabs under a One UI style collapsing header, a floating pill
 * navigation bar, and folders opened as pushed screens. Also serves other apps picking media.
 */
class GalleryHostActivity : SimpleActivity(), HostContract {
    companion object {
        private const val MENU_FADE_MS = 150L
        private const val MENU_LABEL_SP = 13f
        private const val TAG_PHOTOS = "tab_photos"
        private const val TAG_ALBUMS = "tab_albums"
        private const val STATE_TAB = "state_tab"
        private const val TAB_PHOTOS = 0
        private const val TAB_ALBUMS = 1
    }

    private val binding by viewBinding(ActivityGalleryHostBinding::inflate)
    private var currentTab = TAB_PHOTOS
    private lateinit var header: OneUiHeader
    private var wasMediaManagementPromptShown = false
    private var wasDefaultFolderChecked = false
    private val tempShowHiddenHandler = Handler(Looper.getMainLooper())

    override lateinit var pickerMode: PickerMode
        private set

    override val isTabbedHost = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        pickerMode = PickIntents.pickerModeOf(intent)
        LauncherStartup.onCreate(this, isFreshStart = savedInstanceState == null)

        setupHeader()
        setupNav()
        setupSelectionBar()

        if (savedInstanceState == null) {
            currentTab = if (pickerMode.isPicking) TAB_PHOTOS else config.lastHostTab.coerceIn(TAB_PHOTOS, TAB_ALBUMS)
            val photos = MediaFragment.newInstance("")
            val albums = AlbumsFragment()
            supportFragmentManager.beginTransaction()
                .add(R.id.host_fragment_container, photos, TAG_PHOTOS)
                .add(R.id.host_fragment_container, albums, TAG_ALBUMS)
                .apply { if (currentTab == TAB_PHOTOS) hide(albums) else hide(photos) }
                .commitNow()
        } else {
            currentTab = savedInstanceState.getInt(STATE_TAB, TAB_PHOTOS)
        }

        setupAlbumsFragment()
        supportFragmentManager.addOnBackStackChangedListener { onScreenStackChanged() }
        onScreenStackChanged()

        registerFileUpdateListener()
        handleMediaPermissions {
            if (!wasDefaultFolderChecked && savedInstanceState == null) {
                wasDefaultFolderChecked = true
                openDefaultFolder()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_TAB, currentTab)
    }

    override fun onStart() {
        super.onStart()
        tempShowHiddenHandler.removeCallbacksAndMessages(null)
    }

    override fun onResume() {
        super.onResume()
        config.isThirdPartyIntent = false
        updateColors()
    }

    override fun onStop() {
        super.onStop()
        if (config.temporarilyShowHidden || config.tempSkipDeleteConfirmation || config.temporarilyShowExcluded) {
            tempShowHiddenHandler.postDelayed({
                config.temporarilyShowHidden = false
                config.temporarilyShowExcluded = false
                config.tempSkipDeleteConfirmation = false
                config.tempSkipRecycleBin = false
            }, SHOW_TEMP_HIDDEN_DURATION)
        } else {
            tempShowHiddenHandler.removeCallbacksAndMessages(null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            config.temporarilyShowHidden = false
            config.temporarilyShowExcluded = false
            config.tempSkipDeleteConfirmation = false
            config.tempSkipRecycleBin = false
            tempShowHiddenHandler.removeCallbacksAndMessages(null)
            LauncherStartup.removeTempFolder(this)
            unregisterFileUpdateListener()
            GalleryDatabase.destroyInstance()
        }
    }

    private fun handleMediaPermissions(callback: (() -> Unit)? = null) {
        requestMediaPermissions(enableRationale = true) {
            callback?.invoke()
            if (isRPlus() && !wasMediaManagementPromptShown) {
                wasMediaManagementPromptShown = true
                handleMediaManagementPrompt { }
            }
        }
    }

    // Header

    private fun setupHeader() {
        header = OneUiHeader(this, binding) { onBackPressedDispatcher.onBackPressed() }.apply {
            onBottomInset = { bottom ->
                val pillMargin = resources.getDimensionPixelSize(R.dimen.pill_bar_margin_bottom) + bottom
                binding.hostPillNav.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    bottomMargin = pillMargin
                }
                binding.hostMenuPanel.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    bottomMargin = pillMargin + resources.getDimensionPixelSize(R.dimen.pill_bar_height) +
                        resources.getDimensionPixelSize(R.dimen.pill_bar_margin_bottom)
                }
            }
        }
    }

    private fun updateColors() {
        header.updateColors()
        binding.hostPillNav.applyColors(oneUiColors())
    }

    // Navigation

    private fun setupNav() {
        val items = arrayListOf(
            PillNavView.Item(R.id.nav_photos, R.drawable.ic_nav_photos, getString(R.string.photos)),
            PillNavView.Item(R.id.nav_albums, R.drawable.ic_nav_albums, getString(R.string.albums)),
        )
        if (!pickerMode.isPicking) {
            items.add(PillNavView.Item(R.id.nav_menu, R.drawable.ic_nav_menu, getString(R.string.menu)))
        }

        binding.hostPillNav.setItems(items, navIdOf(currentTab), animate = false)
        binding.hostPillNav.onItemClick = { id ->
            when (id) {
                R.id.nav_photos -> switchTab(TAB_PHOTOS)
                R.id.nav_albums -> switchTab(TAB_ALBUMS)
                R.id.nav_menu -> openMenuPanel()
            }
        }
    }

    private fun navIdOf(tab: Int) = if (tab == TAB_ALBUMS) R.id.nav_albums else R.id.nav_photos

    private fun tabFragment(tab: Int): Fragment? =
        supportFragmentManager.findFragmentByTag(if (tab == TAB_ALBUMS) TAG_ALBUMS else TAG_PHOTOS)

    private fun switchTab(tab: Int) {
        if (tab == currentTab || isScreenPushed()) {
            return
        }

        val show = tabFragment(tab) ?: return
        val hide = tabFragment(currentTab)
        currentTab = tab
        if (!pickerMode.isPicking) {
            config.lastHostTab = tab
        }

        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .apply { if (hide != null) hide(hide) }
            .show(show)
            .commitNow()

        binding.hostPillNav.setSelected(navIdOf(tab))
        syncHeaderWith(show)
    }

    /** Expand the header for content at its top, keep it collapsed for content scrolled down. */
    private fun syncHeaderWith(screen: Fragment?) {
        val atTop = (screen as? HostedScreen)?.isScrolledToTop() ?: true
        header.setExpanded(atTop)
    }

    // Menu panel: shortcuts to filtered views and features without a tab of their own

    private class Shortcut(val id: Int, val icon: Int, val label: String)

    private fun menuShortcuts(): List<Shortcut> {
        return listOfNotNull(
            Shortcut(R.id.menu_videos, R.drawable.ic_videocam_vector, getString(R.string.videos)),
            Shortcut(
                R.id.menu_favorites,
                org.fossify.commons.R.drawable.ic_star_vector,
                getString(org.fossify.commons.R.string.favorites)
            ),
            Shortcut(R.id.menu_recents, R.drawable.ic_history_vector, getString(R.string.recents)),
            if (config.useRecycleBin) {
                Shortcut(R.id.menu_trash, R.drawable.ic_trash_outline_vector, getString(R.string.trash))
            } else {
                null
            },
            Shortcut(
                R.id.menu_hidden_folders,
                org.fossify.commons.R.drawable.ic_hide_vector,
                getString(R.string.hidden_folders_shortcut)
            ),
            Shortcut(
                R.id.menu_settings,
                org.fossify.commons.R.drawable.ic_settings_cog_vector,
                getString(org.fossify.commons.R.string.settings)
            ),
        )
    }

    private fun isMenuPanelOpen() = binding.hostMenuPanel.visibility == View.VISIBLE

    private fun openMenuPanel() {
        if (isMenuPanelOpen()) {
            closeMenuPanel()
            return
        }

        val colors = oneUiColors()
        val panel = binding.hostMenuPanel
        panel.removeAllViews()
        panel.background = GradientDrawable().apply {
            cornerRadius = resources.getDimension(R.dimen.panel_radius)
            setColor(colors.elevatedSurface)
        }

        val iconSize = resources.getDimensionPixelSize(R.dimen.pill_item_icon_size)
        val cellPadding = resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)
        menuShortcuts().forEach { shortcut ->
            val cell = LinearLayout(this).apply {
                id = shortcut.id
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, cellPadding, 0, cellPadding)
                isClickable = true
                isFocusable = true
                contentDescription = shortcut.label
                background = AppCompatResources.getDrawable(context, org.fossify.commons.R.drawable.ripple_all_corners)
                layoutParams = GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f)
                ).apply { width = 0 }
                setOnClickListener { onShortcutClicked(shortcut.id) }
            }
            cell.addView(ImageView(this).apply {
                setImageResource(shortcut.icon)
                imageTintList = ColorStateList.valueOf(colors.accent)
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            cell.addView(TextView(this).apply {
                text = shortcut.label
                setTextColor(colors.text)
                gravity = Gravity.CENTER
                maxLines = 2
                setTextSize(TypedValue.COMPLEX_UNIT_SP, MENU_LABEL_SP)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            panel.addView(cell)
        }

        binding.hostMenuScrim.setBackgroundColor(SurfaceColors.scrim())
        binding.hostMenuScrim.setOnClickListener { closeMenuPanel() }
        listOf(binding.hostMenuScrim, panel).forEach {
            it.alpha = 0f
            it.beVisible()
            it.animate().alpha(1f).setDuration(MENU_FADE_MS).start()
        }
        binding.hostPillNav.bringToFront()
        binding.hostPillNav.setSelected(R.id.nav_menu)
    }

    private fun closeMenuPanel() {
        if (!isMenuPanelOpen()) {
            return
        }

        listOf(binding.hostMenuScrim, binding.hostMenuPanel).forEach { view ->
            view.animate().alpha(0f).setDuration(MENU_FADE_MS).withEndAction { view.beGone() }.start()
        }
        binding.hostPillNav.setSelected(navIdOf(currentTab))
    }

    private fun onShortcutClicked(id: Int) {
        closeMenuPanel()
        when (id) {
            R.id.menu_videos -> pushScreen(MediaFragment.newInstance("", MediaFragment.FILTER_VIDEOS))
            R.id.menu_favorites -> pushFolder(FAVORITES)
            R.id.menu_recents -> pushScreen(MediaFragment.newInstance("", MediaFragment.FILTER_RECENTS))
            R.id.menu_trash -> pushFolder(RECYCLE_BIN)
            R.id.menu_hidden_folders -> handleHiddenFolderPasswordProtection {
                startActivity(Intent(this, HiddenFoldersActivity::class.java))
            }
            R.id.menu_settings -> launchSettings()
        }
    }

    private fun isScreenPushed() = supportFragmentManager.backStackEntryCount > 0

    private fun visibleScreen(): Fragment? =
        supportFragmentManager.fragments.lastOrNull { it.isAdded && !it.isHidden && it.view != null }

    private fun onScreenStackChanged() {
        val pushed = isScreenPushed()
        binding.hostPillNav.beVisibleIf(!pushed)
        header.setShowBackArrow(pushed)
        if (!pushed) {
            binding.hostPillNav.setSelected(navIdOf(currentTab))
        }

        val pillSpace = if (pushed) 0 else resources.getDimensionPixelSize(R.dimen.pill_bar_height) +
            resources.getDimensionPixelSize(R.dimen.pill_bar_margin_bottom)
        listOf(TAG_PHOTOS, TAG_ALBUMS).forEach { tag ->
            when (val fragment = supportFragmentManager.findFragmentByTag(tag)) {
                is MediaFragment -> fragment.extraBottomPadding = pillSpace
                is AlbumsFragment -> fragment.extraBottomPadding = pillSpace
            }
        }
        syncHeaderWith(visibleScreen())
    }

    private fun pushFolder(path: String) = pushScreen(MediaFragment.newInstance(path))

    private fun pushScreen(screen: Fragment) {
        val current = visibleScreen()
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .setCustomAnimations(
                R.anim.host_push_enter, R.anim.host_push_exit,
                R.anim.host_pop_enter, R.anim.host_pop_exit
            )
            .apply { if (current != null) hide(current) }
            .add(R.id.host_fragment_container, screen)
            .addToBackStack(null)
            .commit()
    }

    private fun setupAlbumsFragment() {
        (supportFragmentManager.findFragmentByTag(TAG_ALBUMS) as? AlbumsFragment)?.apply {
            permissionGate = { onReady ->
                // avoid loading right after granting the permission, it will be triggered again from onResume()
                val wasMissingPermission = config.appRunCount == 1 && !hasAllPermissions(getPermissionsToRequest())
                handleMediaPermissions {
                    if (!wasMissingPermission) {
                        onReady()
                    }
                }
            }
        }
    }

    private fun openDefaultFolder() {
        val defaultFolder = config.defaultFolder
        if (defaultFolder.isEmpty() || pickerMode.isPicking) {
            return
        }

        val defaultDir = File(defaultFolder)
        val isVirtualFolder = defaultFolder == RECYCLE_BIN || defaultFolder == FAVORITES
        if ((!defaultDir.exists() || !defaultDir.isDirectory) && !isVirtualFolder) {
            config.defaultFolder = ""
            return
        }

        handleLockedFolderOpening(defaultFolder) { success ->
            if (success) {
                pushFolder(defaultFolder)
            }
        }
    }

    override fun onBackPressedCompat(): Boolean {
        val screen = visibleScreen()
        return when {
            isMenuPanelOpen() -> {
                closeMenuPanel()
                true
            }

            (screen as? HostedScreen)?.onBackPressed() == true -> true
            isScreenPushed() -> {
                supportFragmentManager.popBackStack()
                true
            }

            currentTab != TAB_PHOTOS -> {
                switchTab(TAB_PHOTOS)
                true
            }

            else -> {
                appLockManager.lock()
                false
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        (visibleScreen() as? HostedScreen)?.onHostActivityResult(requestCode, resultCode, resultData)
        super.onActivityResult(requestCode, resultCode, resultData)
    }

    // HostContract

    override fun setScreenTitle(title: CharSequence) = header.setTitle(title)

    override fun setScreenMenu(menuRes: Int, onPrepare: (Menu) -> Unit, onItemClick: (MenuItem) -> Boolean) =
        header.setMenu(menuRes, onPrepare, onItemClick)

    override fun invalidateScreenMenu() = header.invalidateMenu()

    override fun expandScreenHeader() = header.setExpanded(true)

    override fun openFolder(path: String) {
        hideKeyboard()
        if (path.isEmpty()) {
            switchTab(TAB_PHOTOS)
        } else {
            pushFolder(path)
        }
    }

    // Selection mode: our own top bar and the pill's action set replace the default action bar

    private var selection: SelectionState? = null

    private val hideDefaultActionModeBar = ViewTreeObserver.OnPreDrawListener {
        if (selection != null) {
            listOf(androidx.appcompat.R.id.action_mode_bar, resources.getIdentifier("action_mode_bar", "id", "android"))
                .mapNotNull { id -> if (id != 0) window.decorView.findViewById<View>(id) else null }
                .filter { it.visibility != View.GONE }
                .forEach { it.visibility = View.GONE }
        }
        true
    }

    private fun setupSelectionBar() {
        window.decorView.viewTreeObserver.addOnPreDrawListener(hideDefaultActionModeBar)
        binding.hostSelectAll.setOnClickListener {
            val state = selection ?: return@setOnClickListener
            if (state.selectedCount < state.totalCount) state.onSelectAll() else state.onCancel()
        }
        binding.hostSelectionCancel.setOnClickListener { selection?.onCancel() }
    }

    override fun showSelection(state: SelectionState?): Boolean {
        val wasActive = selection != null
        selection = state
        if (state == null) {
            binding.hostSelectionBar.beGone()
            if (wasActive) {
                restoreNavItems()
            }
            return true
        }

        binding.hostSelectionBar.beVisible()
        binding.hostSelectionCount.text = if (state.selectedCount == 0) {
            getString(R.string.select_items)
        } else {
            resources.getQuantityString(R.plurals.items_selected, state.selectedCount, state.selectedCount)
        }
        binding.hostSelectAll.isChecked = state.totalCount > 0 && state.selectedCount >= state.totalCount

        val primary = state.primaryActions
            .mapNotNull { state.menu.findItem(it) }
            .filter { it.isVisible }
            .map { PillNavView.Item(it.itemId, actionIcon(it), it.title ?: "") }
        val items = if (overflowItems(state).isNotEmpty()) {
            primary + PillNavView.Item(R.id.pill_action_more, R.drawable.ic_more_horiz_vector, getString(R.string.more))
        } else {
            primary
        }

        binding.hostPillNav.beVisible()
        binding.hostPillNav.setItems(items, View.NO_ID)
        binding.hostPillNav.onItemClick = { id ->
            if (id == R.id.pill_action_more) showMoreActions() else selection?.onAction?.invoke(id)
        }
        return true
    }

    private fun overflowItems(state: SelectionState): List<MenuItem> {
        val skip = state.primaryActions + R.id.cab_select_all
        return (0 until state.menu.size()).map { state.menu.getItem(it) }
            .filter { it.isVisible && it.itemId !in skip }
    }

    private fun showMoreActions() {
        val state = selection ?: return
        val anchor = binding.hostPillNav.findViewById<View>(R.id.pill_action_more) ?: binding.hostPillNav
        PopupMenu(this, anchor).apply {
            overflowItems(state).forEach { addToPopup(menu, it) }
            setOnMenuItemClickListener {
                if (it.hasSubMenu()) return@setOnMenuItemClickListener false
                selection?.onAction?.invoke(it.itemId)
                true
            }
            show()
        }
    }

    /** Copy a selection action into the More popup, keeping its visible sub-actions (e.g. rotate). */
    private fun addToPopup(popup: Menu, item: MenuItem) {
        val sub = item.subMenu
        if (sub == null || sub.size() == 0) {
            popup.add(Menu.NONE, item.itemId, Menu.NONE, item.title)
            return
        }

        val popupSub = popup.addSubMenu(Menu.NONE, item.itemId, Menu.NONE, item.title)
        for (i in 0 until sub.size()) {
            val child = sub.getItem(i)
            if (child.isVisible) popupSub.add(Menu.NONE, child.itemId, Menu.NONE, child.title)
        }
    }

    private fun actionIcon(item: MenuItem) = when (item.itemId) {
        R.id.cab_share -> org.fossify.commons.R.drawable.ic_share_vector
        R.id.cab_delete -> org.fossify.commons.R.drawable.ic_delete_vector
        R.id.cab_pin -> org.fossify.commons.R.drawable.ic_pin_vector
        R.id.cab_unpin -> org.fossify.commons.R.drawable.ic_pin_filled_vector
        R.id.cab_hide -> org.fossify.commons.R.drawable.ic_hide_vector
        R.id.cab_unhide -> org.fossify.commons.R.drawable.ic_unhide_vector
        R.id.cab_confirm_selection -> org.fossify.commons.R.drawable.ic_check_vector
        else -> R.drawable.ic_more_horiz_vector
    }

    private fun restoreNavItems() {
        setupNav()
        binding.hostPillNav.beVisibleIf(!isScreenPushed())
    }

    override fun deliverResult(resultCode: Int, data: Intent?) {
        if (resultCode == Activity.RESULT_OK && data != null && pickerMode.isGetIntent) {
            setResult(Activity.RESULT_OK, PickIntents.buildPickResult(this, intent, data))
        } else {
            setResult(resultCode, data)
        }
        finish()
    }

    override fun closeScreen() {
        if (isScreenPushed()) {
            supportFragmentManager.popBackStack()
        } else {
            finish()
        }
    }
}
