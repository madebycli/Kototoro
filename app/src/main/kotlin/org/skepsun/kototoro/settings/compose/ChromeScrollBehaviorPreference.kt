package org.skepsun.kototoro.settings.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.skepsun.kototoro.R
import org.skepsun.kototoro.core.prefs.ChromeScrollBehavior
import org.skepsun.kototoro.core.prefs.chromeScrollBehavior
import org.skepsun.kototoro.core.prefs.observeChromeScrollBehavior
import org.skepsun.kototoro.core.prefs.rememberAppSettings

/** Chooses [ChromeScrollBehavior]; reads and writes the setting itself, so the screen only places it. */
@Composable
internal fun ChromeScrollBehaviorPreference() {
    val settings = rememberAppSettings()
    val value = observeChromeScrollBehavior()
    SettingsChoicePreference(
        title = stringResource(R.string.chrome_scroll_behavior),
        iconRes = R.drawable.ic_list_detailed,
        value = value,
        options = listOf(
            SettingsChoiceOption(ChromeScrollBehavior.CLIO, stringResource(R.string.chrome_scroll_behavior_settle)),
            SettingsChoiceOption(ChromeScrollBehavior.KOTOTORO, stringResource(R.string.chrome_scroll_behavior_classic)),
        ),
        summary = stringResource(R.string.chrome_scroll_behavior_summary),
        onValueChange = { settings.chromeScrollBehavior = it },
    )
}
