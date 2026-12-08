package org.skepsun.kototoro.core.prefs

import com.google.android.material.color.DynamicColors
import org.skepsun.kototoro.list.ui.ListDisplaySection

/**
 * Fork: what a fresh install starts with, taken from the maintainer's own configuration (backup of
 * 2026-12-08). Only the starting values change: every one of them is still a setting the user can change,
 * and a restored backup overrides them as before.
 */
internal object ForkDefaults {

    /** History, favourites, Explore and the feed; the home page is left out. */
    val mainNavItems: List<NavItem> = listOf(
        NavItem.HISTORY,
        NavItem.FAVORITES,
        NavItem.EXPLORE,
        NavItem.FEED,
    )

    /** The page the app opens on. */
    val startupPage: String = NavItem.HISTORY.name

    const val NAV_LABELS = false
    const val NAV_LABELS_ALWAYS_VISIBLE = false
    const val NAV_PINNED = false
    const val NAV_CAPSULE = false

    const val GLASS_IMMERSIVE_TOP = false

    const val PANORAMA_ANIMATION = false
    const val PANORAMA_BLUR = 30
    const val PANORAMA_TRANSITION_INTENSITY = 75
    const val DETAILS_PANORAMA_LIMIT_TO_INFO_CARD_MIDPOINT = true

    const val CHAPTER_DOWNLOAD_BUTTON = false
    const val CHAPTER_TRANSLATE_BUTTON = false
    const val READER_TRANSLATION_SHOW_TRANSLATED = false
    const val BROWSE_TRACKING_RECOMMENDATIONS = false

    val browseListMode: ListMode = ListMode.DETAILED_LIST

    /** Favourites and search start a little larger; every other page follows the general grid size. */
    fun gridSizeOf(section: ListDisplaySection): Int? = when (section) {
        ListDisplaySection.FAVORITES, ListDisplaySection.SEARCH -> 105
        else -> null
    }

    /** Expressive needs dynamic colours, so without them the app keeps its own palette. */
    val colorScheme: ColorScheme
        get() = if (DynamicColors.isDynamicColorAvailable()) ColorScheme.EXPRESSIVE else ColorScheme.DEFAULT
}
