package com.spendtide.app

import org.junit.Assert.assertEquals
import org.junit.Test

class FinalBuildInfoTest {
    @Test
    fun finalBuildCarriesThePlannedReleaseVersion() {
        assertEquals("1.0.0", BuildConfig.VERSION_NAME)
        assertEquals(2, BuildConfig.VERSION_CODE)
    }
}
