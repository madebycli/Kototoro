package org.skepsun.kototoro.core.prefs

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Resources
import android.net.ConnectivityManager
import androidx.preference.PreferenceManager
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class AppSettingsAppearanceDefaultsTest {

	private val context = mockk<Context>()
	private val preferences = mockk<SharedPreferences>()
	private val editor = mockk<SharedPreferences.Editor>(relaxed = true)

	@BeforeEach
	fun setUp() {
		mockkStatic(PreferenceManager::class)
		every { PreferenceManager.getDefaultSharedPreferences(context) } returns preferences
		every { context.getSystemService(Context.CONNECTIVITY_SERVICE) } returns mockk<ConnectivityManager>()
		every { context.resources } returns mockk<Resources> {
			every { getStringArray(any()) } returns emptyArray()
		}
		every { preferences.edit() } returns editor
		every { preferences.contains(any()) } returns false
		every { preferences.getBoolean(any(), any()) } answers { secondArg() }
		every { preferences.getInt(any(), any()) } answers { secondArg() }
		every { preferences.getString(any(), any()) } answers { secondArg() }
		every { preferences.getStringSet(any(), any()) } answers { (secondArg<Set<String>?>() ?: emptySet()).toMutableSet() }
	}

	@AfterEach
	fun tearDown() {
		unmockkStatic(PreferenceManager::class)
	}

	@Test
	fun `modern details dock is enabled by default`() {
		val settings = AppSettings(context)

		settings.isModernDetailsDockEnabled shouldBe true
	}

	// Fork: 75 from the maintainer's configuration.
	@Test
	fun `panorama transition range defaults to the fork value`() {
		val settings = AppSettings(context)

		settings.panoramaTransitionRange shouldBe 75
	}

	@Test
	fun `panorama top opacity defaults to preset value`() {
		val settings = AppSettings(context)

		settings.panoramaTopOpacity shouldBe 90
	}

	// Fork: Google Sans instead of Inter.
	@Test
	fun `interface font presets default to Google Sans`() {
		val settings = AppSettings(context)

		settings.appFontPreset shouldBe AppFontPreset.GOOGLE_SANS
		settings.expressiveAppFontPreset shouldBe AppFontPreset.GOOGLE_SANS
	}

	// Fork: fresh installs start in the Material style with the search strip.
	@Test
	fun `fresh install uses the Material style with the search strip`() {
		val settings = AppSettings(context)

		settings.interfaceStyle shouldBe InterfaceStyle.MATERIAL_3_EXPRESSIVE
		settings.topBarStyle shouldBe TopBarStyle.SEARCH_STRIP
	}

	@Test
	fun `navigation indicator defaults to labels below with full width off`() {
		val settings = AppSettings(context)

		settings.navIndicatorStyle shouldBe NavIndicatorStyle.LABELS_BELOW
		settings.isNavFullWidth shouldBe false
	}

	// Fork: the bottom bar starts without the capsule, without labels and unpinned.
	@Test
	fun `navigation bar starts plain and unpinned`() {
		val settings = AppSettings(context)

		settings.isNavCapsuleEnabled shouldBe false
		settings.isNavLabelsVisible shouldBe false
		settings.isNavLabelsAlwaysVisible shouldBe false
		settings.isNavBarPinned shouldBe false
	}

	// Fork: history, favourites, Explore and the feed; the app opens on the history.
	@Test
	fun `default main navigation buttons are history favourites browse and feed`() {
		val settings = AppSettings(context)

		settings.mainNavItems shouldBe listOf(
			NavItem.HISTORY,
			NavItem.FAVORITES,
			NavItem.EXPLORE,
			NavItem.FEED,
		)
		settings.startupPage shouldBe NavItem.HISTORY.name
	}

	@Test
	fun `2_0_1 forced three item nav default is re-expanded to the default`() {
		every { preferences.getString(AppSettings.KEY_NAV_MAIN, null) } returns "HOME,FAVORITES,EXPLORE"

		val settings = AppSettings(context)

		settings.mainNavItems shouldBe listOf(
			NavItem.HISTORY,
			NavItem.FAVORITES,
			NavItem.EXPLORE,
			NavItem.FEED,
		)
	}

	// Fork: the rest of the maintainer's configuration.
	@Test
	fun `fresh install starts with the fork configuration`() {
		val settings = AppSettings(context)

		settings.isGlassImmersiveTopEnabled shouldBe false
		settings.isPanoramaCoverAnimationEnabled shouldBe false
		settings.panoramaCoverBlur shouldBe 30
		settings.isDetailsPanoramaLimitedToInfoCardMidpoint shouldBe true
		settings.browseListMode shouldBe ListMode.DETAILED_LIST
		settings.isChapterDownloadButtonVisible shouldBe false
		settings.isChapterTranslateButtonVisible shouldBe false
		settings.isReaderTranslationShowTranslated shouldBe false
		settings.isBrowseTrackingRecommendationsEnabled shouldBe false
	}

	@Test
	fun `user can save home favourites and explore as a custom three item navigation`() {
		var storedNavigation: String? = null
		var legacyMigrationCompleted = false
		every { preferences.getString(AppSettings.KEY_NAV_MAIN, null) } answers { storedNavigation }
		every {
			preferences.getBoolean(AppSettings.KEY_NAV_MAIN_LEGACY_THREE_MIGRATED, false)
		} answers { legacyMigrationCompleted }
		every { editor.putString(AppSettings.KEY_NAV_MAIN, any()) } answers {
			storedNavigation = secondArg()
			editor
		}
		every { editor.putBoolean(AppSettings.KEY_NAV_MAIN_LEGACY_THREE_MIGRATED, any()) } answers {
			legacyMigrationCompleted = secondArg()
			editor
		}
		val settings = AppSettings(context)

		settings.mainNavItems = listOf(
			NavItem.HOME,
			NavItem.FAVORITES,
			NavItem.EXPLORE,
		)

		settings.mainNavItems shouldBe listOf(
			NavItem.HOME,
			NavItem.FAVORITES,
			NavItem.EXPLORE,
		)
	}

	@Test
	fun `legacy surface choices normalize to the standard background`() {
		BackgroundStyle.DYNAMIC_TONAL_GLASS.normalized() shouldBe BackgroundStyle.DEFAULT
		BackgroundStyle.SYSTEM_DYNAMIC_TINT.normalized() shouldBe BackgroundStyle.DEFAULT
		BackgroundStyle.ELEVATED_CONTAINERS.normalized() shouldBe BackgroundStyle.DEFAULT
		BackgroundStyle.DYNAMIC_ARTWORK_BLUR.normalized() shouldBe BackgroundStyle.DYNAMIC_ARTWORK_BLUR
		BackgroundStyle.DYNAMIC_ARTWORK_GALLERY.normalized() shouldBe BackgroundStyle.DYNAMIC_ARTWORK_GALLERY
	}

	@Test
	fun `only semantic page backgrounds are selectable`() {
		BackgroundStyle.selectableEntries shouldBe listOf(
			BackgroundStyle.DEFAULT,
			BackgroundStyle.DYNAMIC_ARTWORK_BLUR,
			BackgroundStyle.DYNAMIC_ARTWORK_GALLERY,
		)
	}

	@Test
	fun `legacy layered background is recognized as a navigation surface`() {
		BackgroundStyle.ELEVATED_CONTAINERS.usesLayeredNavigationSurface shouldBe true
		BackgroundStyle.DEFAULT.usesLayeredNavigationSurface shouldBe false
		BackgroundStyle.DYNAMIC_ARTWORK_BLUR.usesLayeredNavigationSurface shouldBe false
	}

	@Test
	fun `artwork backdrop styles are recognized across both presets`() {
		BackgroundStyle.DYNAMIC_ARTWORK_BLUR.usesArtworkBackdrop shouldBe true
		BackgroundStyle.DYNAMIC_ARTWORK_GALLERY.usesArtworkBackdrop shouldBe true
		BackgroundStyle.DEFAULT.usesArtworkBackdrop shouldBe false
	}
}
