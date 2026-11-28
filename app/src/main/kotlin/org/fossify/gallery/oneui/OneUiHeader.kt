package org.fossify.gallery.oneui

import android.app.Activity
import android.view.Menu
import android.view.MenuItem
import android.view.ViewGroup
import androidx.annotation.MenuRes
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.google.android.material.appbar.AppBarLayout
import org.fossify.gallery.databinding.ActivityGalleryHostBinding
import kotlin.math.abs

/**
 * The One UI style collapsing header of [ActivityGalleryHostBinding]: a large centered title that
 * fades out as content scrolls, leaving a compact toolbar with the screen's actions.
 */
class OneUiHeader(
    private val activity: Activity,
    private val binding: ActivityGalleryHostBinding,
    private val onNavigateBack: () -> Unit,
) {
    private var menuPrepare: ((Menu) -> Unit)? = null

    /** Called with the bottom system inset whenever insets change. */
    var onBottomInset: ((Int) -> Unit)? = null

    init {
        binding.hostAppBar.addOnOffsetChangedListener(AppBarLayout.OnOffsetChangedListener { appBar, offset ->
            val range = appBar.totalScrollRange
            val fraction = if (range == 0) 1f else abs(offset).toFloat() / range
            binding.hostBigTitleHolder.alpha = (1f - fraction / BIG_TITLE_FADE_END).coerceIn(0f, 1f)
            binding.hostSmallTitle.alpha =
                ((fraction - SMALL_TITLE_FADE_START) / (1f - SMALL_TITLE_FADE_START)).coerceIn(0f, 1f)
        })

        binding.hostToolbar.setNavigationOnClickListener { onNavigateBack() }

        ViewCompat.setOnApplyWindowInsetsListener(binding.hostCoordinator) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.hostAppBar.updatePadding(top = bars.top, left = bars.left, right = bars.right)
            binding.hostSelectionBar.updatePadding(top = bars.top)
            binding.hostCollapsing.updateLayoutParams<ViewGroup.LayoutParams> {
                height = activity.hostHeaderExpandedHeight()
            }
            onBottomInset?.invoke(bars.bottom)
            insets
        }
    }

    fun setTitle(title: CharSequence) {
        binding.hostBigTitle.text = title
        binding.hostSmallTitle.text = title
    }

    fun setShowBackArrow(show: Boolean) {
        if (show) {
            binding.hostToolbar.setNavigationIcon(org.fossify.commons.R.drawable.ic_arrow_left_vector)
            binding.hostToolbar.setNavigationContentDescription(
                androidx.appcompat.R.string.abc_action_bar_up_description
            )
        } else {
            binding.hostToolbar.navigationIcon = null
        }
        binding.hostToolbar.navigationIcon?.setTint(activity.oneUiColors().text)
    }

    fun setMenu(@MenuRes menuRes: Int, onPrepare: (Menu) -> Unit, onItemClick: (MenuItem) -> Boolean) {
        val toolbar = binding.hostToolbar
        toolbar.menu.clear()
        toolbar.inflateMenu(menuRes)
        toolbar.setOnMenuItemClickListener { onItemClick(it) }
        menuPrepare = onPrepare
        onPrepare(toolbar.menu)
        tintMenu()
    }

    fun invalidateMenu() {
        menuPrepare?.invoke(binding.hostToolbar.menu)
    }

    fun setExpanded(expanded: Boolean) {
        binding.hostAppBar.setExpanded(expanded, false)
    }

    fun updateColors() {
        val colors = activity.oneUiColors()
        activity.window.decorView.setBackgroundColor(colors.background)
        binding.hostCoordinator.setBackgroundColor(colors.background)
        binding.hostCollapsing.setBackgroundColor(colors.background)
        binding.hostToolbar.setBackgroundColor(colors.background)
        binding.hostBigTitle.setTextColor(colors.text)
        binding.hostBigSubtitle.setTextColor(colors.text)
        binding.hostSmallTitle.setTextColor(colors.text)
        binding.hostSelectionBar.setBackgroundColor(colors.background)
        binding.hostSelectionCount.setTextColor(colors.text)
        binding.hostSelectionCancel.setTextColor(colors.accent)
        binding.hostSelectAll.buttonTintList = android.content.res.ColorStateList.valueOf(colors.accent)
        binding.hostToolbar.navigationIcon?.setTint(colors.text)
        tintMenu()
    }

    private fun tintMenu() {
        val textColor = activity.oneUiColors().text
        val menu = binding.hostToolbar.menu
        for (i in 0 until menu.size()) {
            menu.getItem(i).icon?.mutate()?.setTint(textColor)
        }
        binding.hostToolbar.overflowIcon?.setTint(textColor)
    }

    companion object {
        private const val BIG_TITLE_FADE_END = 0.6f
        private const val SMALL_TITLE_FADE_START = 0.7f
    }
}
