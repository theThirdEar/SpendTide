package com.spendtide.app.ui.navigation

import com.spendtide.app.R
import org.junit.Assert.assertEquals
import org.junit.Test

class TopLevelDestinationTest {
    @Test
    fun exposesThreeTopLevelDestinationsInOrder() {
        assertEquals(
            listOf(R.string.nav_bills, R.string.nav_stats, R.string.nav_settings),
            TopLevelDestination.entries.map { it.labelRes },
        )
    }

    @Test
    fun topLevelRouteTypesAreDistinct() {
        assertEquals(
            3,
            TopLevelDestination.entries
                .map { it.routeClass }
                .distinct()
                .size,
        )
    }
}
