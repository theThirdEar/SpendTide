package com.spendtide.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WideLayoutTest {
    @Test
    fun compactWidthUsesBottomNavigation() {
        assertFalse(useNavigationRail(599))
    }

    @Test
    fun mediumAndExpandedWidthsUseNavigationRail() {
        assertTrue(useNavigationRail(600))
        assertTrue(useNavigationRail(840))
    }
}
