package org.fossify.gallery.views

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import org.fossify.gallery.R
import org.fossify.gallery.oneui.OneUiColors
import org.fossify.gallery.oneui.SurfaceColors

/**
 * Floating, rounded bottom bar. Shows either navigation destinations (one of them selected) or, in
 * selection mode, a set of actions; [setItems] swaps between the two with a short cross-fade.
 */
class PillNavView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    data class Item(
        @IdRes val id: Int,
        @DrawableRes val icon: Int,
        val label: CharSequence,
    )

    var onItemClick: ((Int) -> Unit)? = null

    private var items: List<Item> = emptyList()
    private var selectedId: Int = NO_ID
    private var colors: OneUiColors? = null
    private val itemViews = LinkedHashMap<Int, LinearLayout>()

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        val pad = dp(PADDING_DP)
        setPadding(pad, pad, pad, pad)
        elevation = resources.getDimension(R.dimen.pill_bar_elevation)
        clipToPadding = false
    }

    fun applyColors(colors: OneUiColors) {
        this.colors = colors
        background = GradientDrawable().apply {
            cornerRadius = resources.getDimension(R.dimen.pill_bar_radius)
            setColor(colors.pillBar)
        }
        refreshItemStates()
    }

    /** Replace the shown items. [selected] is the highlighted destination, or [View.NO_ID] for actions. */
    fun setItems(newItems: List<Item>, selected: Int = NO_ID, animate: Boolean = isLaidOut) {
        if (newItems == items) {
            setSelected(selected)
            return
        }

        val swap = {
            items = newItems
            selectedId = selected
            rebuild()
        }

        if (animate && items.isNotEmpty()) {
            animate().alpha(0f).setDuration(FADE_MS).withEndAction {
                swap()
                animate().alpha(1f).setDuration(FADE_MS).start()
            }.start()
        } else {
            swap()
        }
    }

    fun setSelected(@IdRes id: Int) {
        selectedId = id
        refreshItemStates()
    }

    fun getSelected() = selectedId

    fun hasItem(@IdRes id: Int) = items.any { it.id == id }

    private fun rebuild() {
        removeAllViews()
        itemViews.clear()
        items.forEach { item ->
            val holder = LinearLayout(context).apply {
                id = item.id
                orientation = VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                }
                isClickable = true
                isFocusable = true
                contentDescription = item.label
                setOnClickListener { onItemClick?.invoke(item.id) }
            }

            val icon = ImageView(context).apply {
                setImageResource(item.icon)
                val size = resources.getDimensionPixelSize(R.dimen.pill_item_icon_size)
                layoutParams = LayoutParams(size, size)
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }

            val label = TextView(context).apply {
                text = item.label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, LABEL_TEXT_SP)
                maxLines = 1
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(2)
                }
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            }

            holder.addView(icon)
            holder.addView(label)
            addView(holder)
            itemViews[item.id] = holder
        }
        refreshItemStates()
    }

    private fun refreshItemStates() {
        val colors = colors ?: return
        itemViews.forEach { (id, holder) ->
            val isSelected = id == selectedId
            val tint = if (isSelected) colors.accent else SurfaceColors.withAlpha(colors.text, UNSELECTED_ALPHA)
            (holder.getChildAt(0) as ImageView).imageTintList = ColorStateList.valueOf(tint)
            (holder.getChildAt(1) as TextView).apply {
                setTextColor(tint)
                paint.isFakeBoldText = isSelected
            }
            holder.isSelected = isSelected
            holder.background = GradientDrawable().apply {
                cornerRadius = resources.getDimension(R.dimen.pill_bar_radius)
                setColor(if (isSelected) SurfaceColors.withAlpha(colors.accent, SELECTED_BG_ALPHA) else 0)
            }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val FADE_MS = 90L
        private const val PADDING_DP = 6
        private const val LABEL_TEXT_SP = 12f
        private const val UNSELECTED_ALPHA = 0xB3
        private const val SELECTED_BG_ALPHA = 0x29
    }
}
