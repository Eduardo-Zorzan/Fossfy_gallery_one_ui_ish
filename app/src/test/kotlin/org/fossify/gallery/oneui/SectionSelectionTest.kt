package org.fossify.gallery.oneui

import org.fossify.gallery.oneui.SectionSelection.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionSelectionTest {
    // H = header, m = medium: H m m m H m m H
    private val items = listOf(true, false, false, false, true, false, false, true)
    private val isHeader = { i: Int -> items[i] }

    @Test
    fun groupRunsToNextHeader() {
        assertEquals(1..3, SectionSelection.groupPositions(isHeader, items.size, 0))
        assertEquals(5..6, SectionSelection.groupPositions(isHeader, items.size, 4))
        assertTrue(SectionSelection.groupPositions(isHeader, items.size, 7).isEmpty())
    }

    @Test
    fun states() {
        val group = 1..3
        assertEquals(State.NONE, SectionSelection.state(group) { false })
        assertEquals(State.PARTIAL, SectionSelection.state(group) { it == 2 })
        assertEquals(State.ALL, SectionSelection.state(group) { true })
        assertEquals(State.NONE, SectionSelection.state(IntRange.EMPTY) { true })
    }

    @Test
    fun tapSelectsUnlessAllSelected() {
        assertTrue(SectionSelection.shouldSelectOnTap(State.NONE))
        assertTrue(SectionSelection.shouldSelectOnTap(State.PARTIAL))
        assertFalse(SectionSelection.shouldSelectOnTap(State.ALL))
    }
}
