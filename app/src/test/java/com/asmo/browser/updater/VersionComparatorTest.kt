package com.asmo.browser.updater

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {
    @Test
    fun `detects newer semantic versions`() {
        assertTrue(VersionComparator.isNewer("0.2.0", "0.1.0"))
        assertTrue(VersionComparator.isNewer("v0.10.0", "0.2.0"))
        assertTrue(VersionComparator.isNewer("1.0", "0.9.9"))
        assertTrue(VersionComparator.isNewer("0.2.0", "0.2.0-rc1"))
        assertTrue(VersionComparator.isNewer("0.2.0-beta.2", "0.2.0-beta.1"))
    }

    @Test
    fun `returns false for equal older or invalid versions`() {
        assertFalse(VersionComparator.isNewer("0.1.0", "0.1.0"))
        assertFalse(VersionComparator.isNewer("v1.0.0", "1.0"))
        assertFalse(VersionComparator.isNewer("0.1.0", "0.2.0"))
        assertFalse(VersionComparator.isNewer("0.2.0-alpha", "0.2.0"))
        assertFalse(VersionComparator.isNewer("invalid", "0.1.0"))
    }
}
