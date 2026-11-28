package org.fossify.gallery.oneui

/** Selecting a whole date group from its header. Pure logic over item positions, unit-tested. */
object SectionSelection {
    enum class State { NONE, PARTIAL, ALL }

    /** Positions of the items under the header at [headerPosition], up to the next header. */
    fun groupPositions(isHeader: (Int) -> Boolean, itemCount: Int, headerPosition: Int): IntRange {
        var end = headerPosition + 1
        while (end < itemCount && !isHeader(end)) {
            end++
        }
        return headerPosition + 1 until end
    }

    fun state(group: IntRange, isSelected: (Int) -> Boolean): State {
        val selected = group.count(isSelected)
        return when {
            group.isEmpty() || selected == 0 -> State.NONE
            selected == group.count() -> State.ALL
            else -> State.PARTIAL
        }
    }

    /** Tapping a header selects the whole group unless it is already fully selected, then clears it. */
    fun shouldSelectOnTap(state: State) = state != State.ALL
}
