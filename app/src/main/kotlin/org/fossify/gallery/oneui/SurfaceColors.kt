package org.fossify.gallery.oneui

import android.content.Context
import androidx.core.content.res.ResourcesCompat
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getProperTextColor

/**
 * Surface colors for the One UI style screens, derived from the user's chosen background color so
 * the pill bar, cards and sheets keep contrast in both light and dark color settings.
 * Pure ARGB math so it can be unit-tested on the JVM.
 */
object SurfaceColors {
    private const val ALPHA_SHIFT = 24
    private const val RED_SHIFT = 16
    private const val GREEN_SHIFT = 8
    private const val BLUE_SHIFT = 0
    private const val CHANNEL_MASK = 0xFF
    private const val RGB_MASK = 0x00FFFFFF
    private const val ROUNDING = 0.5f

    // sRGB relative luminance (WCAG 2)
    private const val SRGB_LINEAR_LIMIT = 0.03928
    private const val SRGB_LINEAR_DIVISOR = 12.92
    private const val SRGB_OFFSET = 0.055
    private const val SRGB_SCALE = 1.055
    private const val SRGB_GAMMA = 2.4
    private const val RED_WEIGHT = 0.2126
    private const val GREEN_WEIGHT = 0.7152
    private const val BLUE_WEIGHT = 0.0722
    private const val CONTRAST_OFFSET = 0.05

    private const val SURFACE_SHIFT = 0.10f
    private const val ELEVATED_SHIFT = 0.16f
    private const val PILL_ALPHA = 0xF2
    private const val SCRIM_ALPHA = 0x99
    private const val LUMINANCE_DARK_THRESHOLD = 0.5
    private const val CHANNEL_MAX = 255

    fun isDark(color: Int): Boolean = luminance(color) < LUMINANCE_DARK_THRESHOLD

    /** Background shifted towards white on dark themes and towards black on light themes. */
    fun surface(background: Int, amount: Float = SURFACE_SHIFT): Int {
        val target = if (isDark(background)) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
        return blend(opaque(background), target, amount)
    }

    fun elevatedSurface(background: Int): Int = surface(background, ELEVATED_SHIFT)

    /** Translucent surface used by the floating pill bar so content shows through slightly. */
    fun pillBar(background: Int): Int = withAlpha(elevatedSurface(background), PILL_ALPHA)

    fun scrim(): Int = withAlpha(0xFF000000.toInt(), SCRIM_ALPHA)

    fun withAlpha(color: Int, alpha: Int): Int =
        (color and RGB_MASK) or (alpha.coerceIn(0, CHANNEL_MAX) shl ALPHA_SHIFT)

    fun blend(from: Int, to: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        fun ch(shift: Int): Int {
            val a = (from shr shift) and CHANNEL_MASK
            val b = (to shr shift) and CHANNEL_MASK
            return (a + (b - a) * r + ROUNDING).toInt() and CHANNEL_MASK
        }
        return (ch(ALPHA_SHIFT) shl ALPHA_SHIFT) or (ch(RED_SHIFT) shl RED_SHIFT) or
            (ch(GREEN_SHIFT) shl GREEN_SHIFT) or ch(BLUE_SHIFT)
    }

    /** Relative luminance (sRGB, WCAG) in 0..1. */
    fun luminance(color: Int): Double {
        fun lin(c: Int): Double {
            val v = c / CHANNEL_MAX.toDouble()
            return if (v <= SRGB_LINEAR_LIMIT) {
                v / SRGB_LINEAR_DIVISOR
            } else {
                Math.pow((v + SRGB_OFFSET) / SRGB_SCALE, SRGB_GAMMA)
            }
        }
        return RED_WEIGHT * lin((color shr RED_SHIFT) and CHANNEL_MASK) +
            GREEN_WEIGHT * lin((color shr GREEN_SHIFT) and CHANNEL_MASK) +
            BLUE_WEIGHT * lin(color and CHANNEL_MASK)
    }

    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + CONTRAST_OFFSET) / (minOf(la, lb) + CONTRAST_OFFSET)
    }

    private fun opaque(color: Int) = color or 0xFF000000.toInt()
}

data class OneUiColors(
    val background: Int,
    val text: Int,
    val accent: Int,
    val surface: Int,
    val elevatedSurface: Int,
    val pillBar: Int,
)

fun Context.oneUiColors(): OneUiColors {
    val background = getProperBackgroundColor()
    return OneUiColors(
        background = background,
        text = getProperTextColor(),
        accent = getProperPrimaryColor(),
        surface = SurfaceColors.surface(background),
        elevatedSurface = SurfaceColors.elevatedSurface(background),
        pillBar = SurfaceColors.pillBar(background),
    )
}

fun Context.hostHeaderExpandedHeight(): Int {
    val ratio = ResourcesCompat.getFloat(resources, org.fossify.gallery.R.dimen.host_header_expanded_ratio)
    val min = resources.getDimensionPixelSize(org.fossify.gallery.R.dimen.host_header_min_expanded_height)
    return maxOf(min, (resources.displayMetrics.heightPixels * ratio).toInt())
}
