package org.skepsun.kototoro.core.prefs

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The fork's own settings live in the main preferences, so a backup must carry them like any other. */
class ForkSettingsBackupTest {

    @Test
    fun `fork chrome settings are part of a backup`() {
        listOf(
            AppSettings.KEY_TOP_BAR_STYLE,
            AppSettings.KEY_NAV_PINNED,
            KEY_CHROME_SCROLL_BEHAVIOR,
        ).forEach { key ->
            assertTrue(BackupSettingsFilter.isBackupableKey(key), key)
        }
    }
}
