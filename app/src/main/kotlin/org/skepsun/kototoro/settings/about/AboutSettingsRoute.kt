package org.skepsun.kototoro.settings.about

import androidx.compose.runtime.Composable
import org.skepsun.kototoro.settings.compose.AboutSettingsScreen

@Composable
fun AboutSettingsRoute(
    onChangelogClick: () -> Unit,
    onLinkClick: (String) -> Unit,
    onCrashLogsClick: () -> Unit,
) {
    AboutSettingsScreen(
        onChangelogClick = onChangelogClick,
        onLinkClick = { key -> onLinkClick(key) },
        onCrashLogsClick = onCrashLogsClick,
    )
}
