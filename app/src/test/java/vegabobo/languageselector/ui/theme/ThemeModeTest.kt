package vegabobo.languageselector.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeModeTest {
    @Test fun systemFollowsDeviceMode() {
        assertFalse(ThemeMode.SYSTEM.isDark(false))
        assertTrue(ThemeMode.SYSTEM.isDark(true))
    }

    @Test fun manualModeOverridesDeviceMode() {
        assertFalse(ThemeMode.LIGHT.isDark(true))
        assertTrue(ThemeMode.DARK.isDark(false))
    }

    @Test fun invalidPreferenceFallsBackToSystem() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromPreference("unknown"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromPreference(null))
        assertEquals(ThemeMode.DARK, ThemeMode.fromPreference("DARK"))
    }
}
