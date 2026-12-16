package com.nexora.tv
import org.junit.Assert.*
import org.junit.Test
class LauncherModesTest {
    @Test fun legacyModesMigrate() {
        assertEquals("pro", normalizeLauncherMode("balanced"))
        assertEquals("ultra", normalizeLauncherMode("premium"))
        assertEquals("lite", normalizeLauncherMode("lite"))
        assertEquals("pro", normalizeLauncherMode(null))
    }
    @Test fun caseInsensitiveSearch() {
        assertTrue(matchesLauncherApp("YouTube", "com.google.android.youtube", " YOUTUBE "))
        assertTrue(matchesLauncherApp("YouTube", "com.google.android.youtube", "google"))
        assertFalse(matchesLauncherApp("YouTube", "com.google.android.youtube", "music"))
    }
}
