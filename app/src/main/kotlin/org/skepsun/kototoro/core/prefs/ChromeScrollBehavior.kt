package org.skepsun.kototoro.core.prefs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import dagger.hilt.android.EntryPointAccessors
import org.skepsun.kototoro.core.ui.BaseActivityEntryPoint
import org.skepsun.kototoro.core.util.ext.getEnumValue
import org.skepsun.kototoro.core.util.ext.putEnumValue

/**
 * How the unpinned main chrome (top bar and bottom dock) leaves and comes back while the content scrolls.
 *
 * [CLIO]: the dock follows only what the content really scrolled, at the pace of the top bar, and settles fully
 * open or closed once scrolling stops; a top bar left partly shown opens fully after a short rest.
 * [KOTOTORO]: the original behaviour, where the dock follows every drag and stays where the drag left it.
 */
enum class ChromeScrollBehavior {
    CLIO,
    KOTOTORO,
}

const val KEY_CHROME_SCROLL_BEHAVIOR = "chrome_scroll_behavior"

var AppSettings.chromeScrollBehavior: ChromeScrollBehavior
    get() = prefs.getEnumValue(KEY_CHROME_SCROLL_BEHAVIOR, ChromeScrollBehavior.CLIO)
    set(value) = prefs.edit { putEnumValue(KEY_CHROME_SCROLL_BEHAVIOR, value) }

@Composable
fun rememberAppSettings(): AppSettings {
    val context = LocalContext.current
    return remember(context.applicationContext) {
        EntryPointAccessors.fromApplication<BaseActivityEntryPoint>(context.applicationContext).settings
    }
}

@Composable
fun observeChromeScrollBehavior(): ChromeScrollBehavior =
    rememberAppSettings().observeAsState(KEY_CHROME_SCROLL_BEHAVIOR) { chromeScrollBehavior }.value
