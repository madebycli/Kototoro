package org.skepsun.kototoro.main.ui.compose

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * Keeps the padding a tab's page had while it was selected for as long as it is fading out.
 *
 * Every page reads the same content padding, and its top follows the top bar. The bar switches to the
 * selected tab's layout at once: leaving Explore for the feed drops the Sources/Discover row, leaving the
 * history for the favourites changes the bar's height as well. The page that is still fading out then took
 * the new, smaller inset and slid up by that height before the cross-fade had even started. Holding its
 * last padding keeps it where it was until it is gone; the selected page always gets the live padding.
 */
@Composable
internal fun rememberLeavingEntryPadding(isLeaving: Boolean, padding: PaddingValues): PaddingValues {
    val held = remember { HeldPadding(padding) }
    return held.resolve(isLeaving, padding)
}

internal class HeldPadding(private var value: PaddingValues) {

    fun resolve(isLeaving: Boolean, padding: PaddingValues): PaddingValues {
        if (!isLeaving) value = padding
        return value
    }
}
