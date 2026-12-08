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
  (watermark), any Clio welcome screen. No Clio code or resources are copied.

## Testing and delivery

- Only performance builds (`benchmark`, R8) are handed out, never debug builds.
- Preview builds are numbered: `Kototoro-Preview-Update-<n>-<commit>-arm64-v8a.apk`.
- The preview installs beside the original Kototoro (own app ID, own provider authorities and sync
  account; checked by `scripts/fork/check_preview_apk.py`).
- Emulator checks should run at **Pixel 9 size on Android 17**. Until that image is set up, checks run
  on the existing 1080x2400 emulator and say so.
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
| Signing | The preview should not stay on the debug key (open: where the release key is kept). |

## Open work

- [ ] Explore tabs appear after the page: content first sits low, then jumps up (seen by the owner).
- [ ] Explore: let the search field fold away on scroll in the search-strip style.
- [ ] Search overlay field: same size and position as the top bar field.
- [ ] Extension management: the top switcher (Sources / Repositories / Packages) looks like iOS; the owner
      wants it changed. The filter chips below could become a dropdown like in the top bar.
- [ ] Favourites: check whether the gap between the search field and the tabs grew compared to the
      original app.
- [ ] Workbench space icons: the manga icon reads as "gallery"; new icons to be chosen.
- [ ] Colour mode "Clio Expressive".
- [ ] Stutter on Discover / Extensions (#7): the Explore hero has a perpetual background animation
      (*Panorama cover animation*, on by default) that redraws the page without pause. Not yet confirmed
      as the cause.
- [ ] Release signing key for the fork.
- [ ] Emulator at Pixel 9 size with Android 17.

## Done (with evidence)

- Preview installs beside the original app: the old build failed with
  `INSTALL_FAILED_CONFLICTING_PROVIDER` (same sync provider as the original), the new one installs
  (`Success`) on an emulator that has the original app.
- Explore no longer opens with the recommendations hero scrolled half away (`89041b2ab`).
- Tab text colour switches during a swipe, from half way (checked on the emulator).
- Dock in the default mode settles fully open or closed after a drag (checked on the emulator).
