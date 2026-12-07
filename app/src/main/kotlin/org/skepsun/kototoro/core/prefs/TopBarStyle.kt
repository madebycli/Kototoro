package org.skepsun.kototoro.core.prefs

import androidx.annotation.Keep

@Keep
enum class TopBarStyle {
    EXPANDED_SEARCH,
    COMPACT,

    /** Full-width search field with the page actions inside it, over a strip for tabs and filters. */
    SEARCH_STRIP,

    /** [SEARCH_STRIP] without the header surface: field and rails float over the content. */
    SEARCH_STRIP_FLOATING,
}
