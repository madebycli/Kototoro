# Kototoro-Fork (madebycli): Wartung und Updates

Dieser Fork ist ein **Soft Fork** von [Kototoro-app/Kototoro](https://github.com/Kototoro-app/Kototoro).
Er soll jederzeit auf das nächste Upstream-Release gehoben werden können. Eigene Features liegen
**obendrauf**: Sie fügen etwas hinzu (einen Stil, einen Modus, eine Option) und lassen das Vorhandene
weiter funktionieren, statt es zu ersetzen.

## 1. Grundsätze

1. **Neues in eigene Dateien.** Ein Feature bekommt eigene `.kt`- und Ressourcen-Dateien
   (z. B. `SearchStripTopBar.kt`, `strings_search_strip.xml`). Upstream-Dateien bekommen nur einen
   kleinen **Hook** (ein Parameter, ein `if`, ein Aufruf), der in die eigene Datei verzweigt.
2. **Zusätzlich statt verändernd.** Ein neues Verhalten ist eine weitere Option (z. B. ein weiterer
   `TopBarStyle`-Eintrag). Die bisherigen Stile, Modi und Einstellungen funktionieren unverändert weiter
   und werden bei jeder Änderung mitgetestet.
3. **Eine Technik.** Kototoro ist Jetpack Compose. Fork-Features werden nativ in Compose gebaut. Es
   gibt keine zweite UI-Schicht (Views, WebViews o. Ä.) über Compose.
4. **Fixes an Upstream-Code** (z. B. Pull-to-Refresh, Glas-Rand) bleiben klein, sind einzeln committet
   und haben einen Test. Wenn ein Fix auch Upstream hilft, ist er ein Kandidat für einen PR dorthin.
   Was Upstream übernimmt, fällt beim nächsten Update aus dem Fork heraus.
5. **Keine fremden Inhalte.** Kein Code und keine Ressourcen aus anderen Apps (z. B. Clio/Futon).
   Verhalten wird gemessen und mit Kototoros eigenen Mitteln nachgebaut.
   Dauerhaft ausgeschlossen: Manga/Light-Novel-Umschalter, Hintergrund-Schriftzug, fremde
   Willkommens-Screens. Die Entsprechung ist Kototoros eigene **Bereichs-Workbench** (Spaces).
6. **Einstellungen konsistent halten.** Optionen, die in einem Fork-Stil nichts bewirken, werden dort
   ausgeblendet (z. B. die Favoriten-Tab-Position im Search-Strip).
7. **Kleine Conventional Commits** (`feat(chrome): …`, `fix(refresh): …`). Pro Commit eine Sache, damit
   sich jeder Commit beim Update einzeln übertragen lässt.

## 2. Hook-Punkte in Upstream-Dateien

Beim Upstream-Update entstehen Konflikte nur hier. Stand: Basis `v2.6.1`.

| Upstream-Datei | Hook |
|---|---|
| `core/prefs/TopBarStyle.kt` | Einträge `SEARCH_STRIP`, `SEARCH_STRIP_FLOATING` |
| `main/ui/compose/KototoroApp.kt` | Scroll-Verhalten der Leiste (`rememberChromeOffsetScrollBehavior`), Einklapp-Range, `ChromeScrollCoupling`, Workbench-Button und -Dropdown statt Rand-Griff und Seitenschublade, `DockScrollConnection` und Überspringen der alten Dock-Logik im Modus `CLIO`; Clio-Modell: `shiftOfOffset` statt fester `chromeTopShift`-Lambda, die Leiste nimmt den Teil des Scrolls, dem die Seiten folgen (`contentShift`), das Dock folgt über `onContentFollowed` |
| `main/ui/compose/KototoroAppTopChrome.kt` | Durchreichen von Strip-Offset/Range/Workbench-Button |
| `main/ui/compose/KototoroTopBar.kt` | Verzweigung in `SearchStripFieldRow`/`SearchStripRails`; im Search-Strip nehmen alle Aktions-Icons die Feldfarbe (`actionTint`) |
| `settings/AppearanceSettingsRoute.kt`, `settings/compose/AppearanceSettingsScreen.kt` | Stil-Auswahl, Ausblenden der Tab-Position, Zeile `ChromeScrollBehaviorPreference()` nach „Navigation anheften“ |
| `explore/ui/compose/ExploreHostScreen.kt` | Zeile `KeepBrowseListAtTopWhenHeroArrives(...)`: Liste bleibt oben, wenn der Empfehlungs-Kopf nachlädt |
| `main/ui/compose/KototoroApp.kt` (Pin-Bedingung) | Ein Seiten-Umschalter (Erkunden) hält die Leiste im Search-Strip nicht mehr fest |
| `main/ui/compose/KototoroApp.kt` (Override-Auflösung) | Im Search-Strip zeigt die Leiste die zuletzt gemeldeten Tabs einer Seite, bis die Seite sie neu meldet (`RouteTopBarLayoutMemory`); verhindert den Höhensprung beim Tab-Wechsel |
| `main/ui/compose/MainShellScene.kt` | `rememberLeavingEntryPadding(...)` beim Seiten-Eintrag: Eine ausblendende Tab-Seite behält ihren Abstand, statt beim Tab-Wechsel nach oben zu rutschen. `MainRouteScene`: jede Seite außer Details bekommt `followChromeShift(...)` (Seite wandert mit der Unterkante der Leiste, wie unter AppBarLayout) |
| `core/prefs/AppSettings.kt` | Standardwerte für Neuinstallationen: Oberflächenstil Material, Leistenstil `SEARCH_STRIP`, Schrift Google Sans (beide Schrift-Presets). Dazu die Werte aus der Konfiguration des Maintainers (Backup vom 08.12.2026), gesammelt in `ForkDefaults`: Navigation Verlauf/Favoriten/Erkunden/Feed, Start auf dem Verlauf, Leiste ohne Kapsel/Beschriftung und nicht angeheftet, Farbschema Expressive (ohne dynamische Farben das eigene), Panorama ohne Animation/Unschärfe 30/Übergang 75/bis zur Mitte der Infokarte, oben kein immersives Glas, Browse als ausführliche Liste, Raster Favoriten/Suche 105, Kapitel ohne Download-/Übersetzen-Knopf, Übersetzung nicht vorausgewählt, keine Tracking-Empfehlungen beim Durchsuchen. Glaswerte des Backups = Upstream-Preset, unverändert. Test `AppSettingsAppearanceDefaultsTest` angepasst |
| Update-Funktion (entfernt) | `core/github/AppUpdateRepository.kt`, `AppVersion.kt`, `settings/about/AppUpdate*`, `AboutSettingsViewModel.kt` und ihre Tests gelöscht; Aufrufer bereinigt in `MainActivity.kt`, `MainViewModel.kt`, `MainAppState.kt`, `KototoroApp.kt`, `KototoroAppTopChrome.kt`, `KototoroTopBar.kt` (auch Menüeintrag „Hilfe & Feedback“), `ErrorDetailsActivity.kt`, `AppRouter.kt`, `AppSettings.kt`, `SettingsSearchHelper.kt`, `AndroidManifest.xml`. Die Änderungen-Seite liest über `ReleaseNotesRepository` |
| `settings/compose/AboutSettingsScreen.kt`, `settings/about/AboutSettingsRoute.kt`, `settings/SettingsActivity.kt`, `settings/compose/SettingsRootSections.kt` | Seite „Über die App“ statt „Hilfe & Feedback“, Version im Kopf, ein Eintrag „Kototoro unterstützen (Upstream)“ statt der Spendenlinks |
| `main/ui/compose/KototoroSearchOverlay.kt` | Im Search-Strip `SearchStripOverlayBar` statt `SearchPillTopBar` |
| `settings/sources/unified/UnifiedSourcesActivity.kt`, `UnifiedSourcesScreenBody.kt`, `settings/SettingsActivity.kt` (zweiter Einstieg) | Im Search-Strip `UnifiedSourcesStripHeader` (Tabs + Filter-Menüs) statt Kapsel-Tabs und Chip-Reihen |
| `space/ui/SpaceSwitcher.kt`, `settings/compose/SpacesSettingsScreen.kt` | Standard-Icons der eingebauten Bereiche Manga (`ic_read`) und Roman (`ic_space_novel`) |
| `space/ui/SpaceSwitcher.kt` | `SpaceSidekickCardContent`, `rememberSidekickCoverRequest` `internal` statt `private` (für das Dropdown) |
| `settings/compose/SpacesSettingsScreen.kt` | Griff-Position im Search-Strip ausgeblendet (`switcherHandleShown`) |
| `core/ui/compose/KototoroLoadingIndicator.kt` | Pull-to-Refresh: Indikator-Position (folgt mit seiner Seite, keine eigene Leisten-Verschiebung mehr), Halten der Leiste |
| `core/ui/glass/GlassSurface.kt` | kein Hairline-Rand im Material-Stil |
| `details/domain/DetailsLoadUseCase.kt`, `core-ui/.../ExpandableDescriptionText.kt`, `core-ui/.../markdown/MarkdownBlocks.kt` | Markdown in Beschreibungen |

Eigene Dateien (konfliktfrei): `main/ui/compose/SearchStripTopBar.kt`, `SearchStripWorkbenchButton.kt`, `space/ui/SpaceWorkbenchDropdown.kt`,
`ChromeOffsetScrollConnection.kt`, `DockScrollConnection.kt`, `core/ui/compose/ChromeScrollCoupling.kt`,
`core/prefs/ChromeScrollBehavior.kt`, `settings/compose/ChromeScrollBehaviorPreference.kt`,
`explore/ui/compose/BrowseHeroTopAnchor.kt`, `main/ui/compose/SearchStripOverlayBar.kt`,
`main/ui/compose/RouteTopBarLayoutMemory.kt`, `core/github/ReleaseNotesRepository.kt`, `res/values*/strings_fork_about.xml`, `main/ui/compose/SearchStripOverlayMotion.kt`, `main/ui/compose/LeavingEntryPadding.kt`, `core/prefs/ForkDefaults.kt`, `main/ui/compose/ChromeContentFollow.kt`, `settings/sources/unified/UnifiedSourcesStripHeader.kt`, `res/drawable/ic_space_novel.xml`,
`details/domain/DescriptionMarkup.kt`, `core-ui/.../markdown/MarkdownText.kt`,
`res/values*/strings_search_strip.xml`, `res/values*/strings_chrome_scroll.xml` und die zugehörigen Tests.

**Diese Tabelle bei jedem Feature, das eine Upstream-Datei anfasst, aktualisieren.**

## 3. Branches

- `main` des Forks wird nicht umgeschrieben (kein Force-Push, kein Rebase veröffentlichter Branches).
- Arbeit auf einem Upstream-Stand liegt auf `feat/<thema>-v<upstream-version>`, z. B. `feat/clio-chrome-v2.6.1`.
- Ein Upstream-Update erzeugt einen **neuen** Branch auf dem neuen Tag. Der alte Branch bleibt unverändert.

## 4. Upstream-Update (Ablauf)

Die Schritt-für-Schritt-Anleitung ist der Skill `.claude/skills/fork-upstream-update/SKILL.md`. Kurzfassung:

1. Nur **Stable-Releases** von Upstream: Tags `vX.Y.Z` ohne Suffix (keine `-beta`/`-rc`, keine Nightly).
2. Neuen Branch vom Upstream-Tag anlegen, die Fork-Commits der Reihe nach per Cherry-Pick übertragen.
3. Konflikte nur an den Hook-Punkten (Tabelle oben) lösen, Upstream-Änderungen dabei behalten.
4. Kompilieren, Unit-Tests, Emulator-Prüfung aller Top-Bar-Stile (alte und Fork-Stile).
5. Ergebnis ist ein **Stable-Release** des Forks auf der neuen Basis (siehe 5).

## 5. Versionen und Releases

| Art | Wann | Version | App-ID |
|---|---|---|---|
| **Stable** | Upstream hat ein Stable-Release veröffentlicht, und der Fork ist darauf gehoben | Upstream-Version (z. B. `2.6.1`) | wie Upstream |
| **Preview** | Eigene Fork-Änderungen zum Testen | Update-Nummer + Commit im Dateinamen, z. B. `Kototoro-Preview-Update-2-671a8475b-arm64-v8a.apk` | veröffentlicht: `io.github.madebycli.clionext`; lokal: `org.skepsun.kototoro.preview` |

- Ein reines Upstream-Update ohne Konflikte mit Fork-Features bekommt **kein** Preview, sondern direkt Stable.
- Previews gibt es nur für eigene Änderungen.
- **Previews sind immer Performance-Builds** (R8, nicht debuggable), nie die Debug-Variante: Nur
  daran lassen sich Animationen und Ruckler beurteilen. Gebaut wird der vorhandene Build-Typ
  `benchmark` (Release-Konfiguration mit Debug-Signatur). Eigene App-ID `.preview` und der Name
  „Kototoro Preview“ setzt `scripts/fork/preview.init.gradle`, damit die Preview neben der normalen App
  installierbar ist:
  `./gradlew --init-script scripts/fork/preview.init.gradle :app:assembleBenchmark`
  (APK unter `app/build/outputs/apk/benchmark/`, fürs Handy `app-arm64-v8a-benchmark.apk`).
- Die Preview muss neben der normalen App installierbar sein. Alles, was Android geräteweit eindeutig
  verlangt (Content-Provider-Authorities, Sync-Konto-Typ), bekommt in `scripts/fork/preview-res/values/constants.xml`
  einen eigenen `.preview`-Wert, wie es Upstream für Debug und Nightly macht. Gleiche Namen lassen die
  Installation mit „App nicht installiert“ scheitern. Prüfen mit `python3 scripts/fork/check_preview_apk.py <apk>`
  (muss `OK` melden).
  Kommt upstream ein neuer Provider mit festem Namen dazu, hier ergänzen.
- `profileable` ist gesetzt (Perfetto/Systrace möglich). `android.util.Log`-Ausgaben bleiben erhalten,
  Stellen hinter `BuildConfig.DEBUG` sind in Performance-Builds aus.
- **Veröffentlichte Previews** baut der Workflow `.github/workflows/kototoro-preview.yml` auf dem eigenen
  Branch `kototoro-preview` im Repo `madebycli/clio` (keine gemeinsame Historie mit Clio, ändert dort nichts
  anderes). Er baut den Fork-Commit aus `kototoro-preview.env` mit `-PforkAppId=io.github.madebycli.clionext`
  (eigene Sync-Namen in `scripts/fork/clionext-res`), signiert mit Clios vorhandenem Release-Schlüssel (Secrets
  `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`), prüft den Pflicht-Grep und jede APK
  (`check_preview_apk.py --app-id io.github.madebycli.clionext`) und veröffentlicht sie als Pre-Release
  „Kototoro Preview Update <n>“ (nie als „latest“). Auslösen: `KOTOTORO_REF` und `UPDATE` in der Datei setzen,
  committen, pushen. Lokale Test-Builds ohne Properties bleiben `org.skepsun.kototoro.preview` mit Debug-Signatur.
- `versionCode`/`versionName` bleiben auf Upstream-Werten, damit `app/build.gradle` konfliktfrei bleibt.
  Die Fork-Kennung steht im Dateinamen (Basis + Commit).
