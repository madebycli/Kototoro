# Fork goals and decisions: Version 1

Living document for the madebycli Kototoro fork. It records what the owner decided, what is done, and
what is still open, so work does not depend on chat history. Rules for the fork itself are in
[`FORK.md`](../../FORK.md).

## Direction

- **Soft fork, standalone.** The fork stays its own app. Changes are not sent upstream for now.
  Upstream releases are pulled *downstream* into the fork; the fork is built so that this stays easy
  (own files, small hooks in upstream files).
- **Goal:** finish the app together, release by release. "Version 1" is defined by the owner in the
  coming phase; there is no fixed cut-off per round.
- **Decisions belong to the owner.** Small design details (spacing, durations) may be decided while
  working and shown afterwards. Anything that changes what the app does or adds a feature is asked
  first. Asking beats guessing.
- **Never in the app, not even as code:** a manga/light-novel toggle, background lettering
  (watermark), any Clio welcome screen. No Clio code or resources are copied. The one exception the owner
  made: the two icons of Clio's mode toggle become the default icons of the built-in Manga and Novel
  spaces (both are standard Material icons; the manga one already ships with Kototoro as `ic_read`).
- **New strings** only in English and German.
- **No glass look for new fork elements.** Existing glass code stays as it is.
- **Phones in portrait first.** Landscape must not break; tablets, TV and iOS are not a target.

## Testing and delivery

- Only performance builds (`benchmark`, R8) are handed out, never debug builds.
- Preview builds are numbered: `Kototoro-Preview-Update-<n>-<commit>-arm64-v8a.apk`.
- **Published previews** come from a workflow on the branch `kototoro-preview` of `madebycli/clio`
  (no shared history with Clio; nothing else there changes). It builds the fork as
  `io.github.madebycli.clionext`, signs it with Clio's existing release key and publishes a pre-release
  "Kototoro Preview Update <n>". The first such preview is a new app beside Updates 1 and 2 (they used the
  debug key and the id `org.skepsun.kototoro.preview`); from then on previews update each other.
- The preview installs beside the original Kototoro (own app ID, own provider authorities and sync
  account; checked by `scripts/fork/check_preview_apk.py`).
- Emulator checks run at **Pixel 9 size on Android 17** (AVD `pixel9_a17`, 1080x2424, 420 dpi).
- The owner imports real data from a backup of the original app; no test data is needed on the phone.
- Status reports describe what was changed and how it was checked. No screen recordings needed.
- Backups must contain the fork's own settings. They live in the main preferences and are covered by
  `ForkSettingsBackupTest`.

## Decisions

| Topic | Decision |
| --- | --- |
| Top bar and dock show/hide (not pinned) | Behave like Clio 11.0: follow the scrolled content, never stop half way, settle fully open or closed. This is the default mode. |
| Classic dock behaviour | Stays selectable as "Classic" in *Appearance*. |
| Dock design | Not touched: shape, colours, icons, the round continue-reading button. The owner changes default dock settings later. |
| Selection UI (marked items) | Keep as it is. |
| Workbench pop-up | Keep the top and side margins. Grows with the number of spaces up to five cards; from the sixth on it scrolls (the next card shows half). |
| Explore page | The search field folds away on scroll like on other pages (no longer pinned). |
| Search overlay | Content and open animation stay Kototoro's. In the search-strip style the field must have the same size and position as the field in the top bar. |
| Search field menu (three dots, icons) | Stays as it is. |
| Signing | Published previews are signed with Clio's existing release key, through the workflow in the Clio repository. No new key. |
| App ID | `io.github.madebycli.clionext` (the name shown on the phone is still open; it must not be "Clio Next"). |
| Release rhythm | Every Upstream stable release is lifted at once, followed by a small preview release. |
| Spaces | Editing and creating spaces stay unchanged. Only the default icons of the built-in Manga and Novel spaces change (Clio's toggle icons); Anime keeps Kototoro's icon. Moving custom spaces up and down already exists in each row's menu. |
| Extension management | In the search-strip style: Clio-like Material tabs under the toolbar instead of the iOS-like capsule, and each filter group as one dropdown; content types and source types allow several picks. |
| Colour mode "Clio Expressive" | Dropped: no difference. Both apps' "Expressive" overlays inherit `ThemeOverlay.Material3Expressive.DynamicColors.DayNight`, set no colour of their own and use the same Material library (1.14.0-alpha05); Kototoro's Compose theme takes those colours unchanged unless an artwork background or AMOLED is on. |
| Shimmer on cards and chips | Gone in the Material style; fine. |

## Open work

- [ ] Explore tabs appear after the page: content first sits low, then jumps up (seen by the owner).
      Likely cause, found in the code: a page reports its tabs from a SideEffect and clears them when it
      leaves, so on every return the bar is drawn one frame without tabs, measures a different height and
      moves the content's top inset. In the search-strip style the bar now keeps the page's last tabs until
      the page reports again (`RouteTopBarLayoutMemory`). The first visit after app start still has the gap.
      Not measured frame by frame: the emulator runs without CPU acceleration and needs seconds per frame.
      Spot check on the Pixel 9 right after tapping Explore from Favourites: the bar already shows the
      Explore tabs while the Favourites content is still on screen, and the tab row ends at 457 px in both
      states, so the content does not move. Before the change that frame had no tabs at all.
- [x] Explore: let the search field fold away on scroll in the search-strip style (`37db10864`, to be
      checked on the emulator).
- [x] Search overlay field: same size and position as the top bar field (`b72fc939f`). Checked on the
      Pixel 9 emulator: both fields span x 42 to 1037 px and y 184 to 330 px.
- [x] Extension management: Clio-like tabs and filter dropdowns (`810b1ca00`). On the Pixel 9 the page
      opened from Explore still showed the capsule tabs above the new tabs: that entry point lives in
      `SettingsActivity` and lacked the hook. Fixed; the empty divider in a filter menu without options
      is gone too. Both checked on the Pixel 9 (`5bd36128d`). Tabs, counters and the content-type dropdown checked; repository filter, badge and a
      long list not yet, because the emulator could not load a repository (15 s fetch timeout without
      CPU acceleration).
- [ ] Repository filter: allow several repositories at once? (asked; today one at a time)
- [x] Workbench pop-up: background must not react while scrolling the pop-up (`93e9978d8`). Checked on
      the Pixel 9 with seven spaces: five cards plus part of the sixth, slow and fast swipes scroll the
      list to both ends, the top bar, the content and the dock behind it stay put.
- [ ] Landscape: setting "Allow landscape", off by default; tablets/TV keep Kototoro's behaviour (proposed,
      awaiting the owner's answer).
- [x] Favourites: gap between the search field and the tabs, measured on the 1080x2400 emulator
      (420 dpi): the field ends at 317 px in both apps; the tab indicator ends at 485 px in Clio and at
      442 px in the fork. The fork's gap is 43 px (about 16 dp) *smaller*, because the classic strip has no
      margin between field and tabs while Clio keeps the search bar's 16 dp margin. Whether to match Clio
      is the owner's call.
- [x] Built-in space icons: Clio's toggle icons for Manga and Novel (`27e8f6111`).
- [x] Colour mode "Clio Expressive": compared, identical, dropped.
- [ ] Stutter on Discover / Extensions (#7): the Explore hero has a perpetual background animation
      (*Panorama cover animation*, on by default) that redraws the page without pause. Not yet confirmed
      as the cause.
- [x] Release workflow in the Clio repository (branch `kototoro-preview`).
- [x] Emulator at Pixel 9 size with Android 17.
- [ ] Name of the app on the phone (open).

## Live test 3 (owner's phone, video analysed frame by frame)

- [x] Tab switch jump, measured in the owner's screen recording (60 fps): History → Favourites, the
      History content jumped 42 px up in the first frame of the switch, before the cross-fade began;
      Explore → Feed, frame 227 drops the Sources/Discover row and frame 228 moves the still visible
      Explore page up by that row's height. Cause: every page reads one content padding, and the bar
      switches to the selected tab at once. Fix: the page that fades out keeps its last padding
      (`LeavingEntryPadding.kt`). Not yet checked on the emulator.
- [x] Defaults for fresh installs: Material style, search strip, Google Sans (was iOS style, expanded
      search, Inter).
- [x] Top bar icons: the menu and extra actions were drawn in `onSurface` (RGB 231/229/241 in the video),
      the filter and type buttons in `onSurfaceVariant` (171/171/185). In the search strip all take the
      field's icon colour now.
- [x] Opening the search in the strip: the surface grows out of the strip's field, after the Material
      Components SearchView that Clio uses (timings read from the library: 300 ms open, 250 ms close,
      content fades in after 75 ms over 150 ms and scales from 95 %). No Clio code involved. Not yet
      checked on the emulator.
- [ ] Gap under the tabs when the bar is folded and another category or page is opened (owner's
      screenshots of Favourites and Explore → Sources). Cause: the content padding stays at the full bar
      height while the bar is folded. The owner chose Clio's model: the pages now move with the bar's
      bottom edge (as a list under AppBarLayout), and the bar takes the part of the scroll the pages
      followed, so a list at its top starts right under the tabs. Pulling down shows the bar before a
      pull to refresh starts, which also covers Explore with content that cannot scroll. Unit tests
      pass; not yet checked on the emulator.
- [ ] Overscroll at the top/bottom edge stutters; to be reproduced on the emulator after the change above.
- [x] In-app update check removed from the code (`d00023bfb`); the About page replaces "Help & feedback"
      in the menu.
- [x] Fresh installs start with the owner's configuration (backup of 2026-12-08, `76eb02a31`); its glass
      values equal the built-in preset and stay unchanged.

## Done (with evidence)

- Preview installs beside the original app: the old build failed with
  `INSTALL_FAILED_CONFLICTING_PROVIDER` (same sync provider as the original), the new one installs
  (`Success`) on an emulator that has the original app.
- Explore no longer opens with the recommendations hero scrolled half away (`89041b2ab`).
- Tab text colour switches during a swipe, from half way (checked on the emulator).
- Dock in the default mode settles fully open or closed after a drag (checked on the emulator).
