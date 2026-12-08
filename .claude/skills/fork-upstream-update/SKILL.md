---
name: fork-upstream-update
description: Lift the madebycli Kototoro fork onto the newest stable Upstream release (Kototoro-app/Kototoro), carry the fork's own commits over, and decide whether that is a Stable or a Preview release. Use when asked to "update from upstream", "auf das neueste Release heben", "Upstream nachziehen" or to build a preview/performance APK of the fork. Read FORK.md first.
---

# Fork: Upstream-Update und Releases

Regeln und Hook-Punkte stehen in `FORK.md` im Repo-Root. Dieser Skill ist der Ablauf.

## Harte Regeln

- Kein Force-Push, kein Merge in bestehende Branches, veröffentlichte Branches nicht umschreiben.
- Nur **Stable-Releases** von Upstream: Tags `vX.Y.Z` ohne Suffix. Keine Betas, RCs oder Nightlys,
  und nicht `devel`/`main` von Upstream.
- Kein Code und keine Ressourcen aus anderen Apps. Kein Manga/Light-Novel-Umschalter, kein Hintergrund-
  Schriftzug, kein fremder Willkommens-Screen (Grep in Schritt 6).
- Vor jeder Erfolgsmeldung: kompilieren, Tests und Emulator mit echter Ausgabe.

## 1. Neuestes Stable-Release finden

```bash
git remote get-url upstream || git remote add upstream https://github.com/Kototoro-app/Kototoro.git
git fetch upstream --tags
git tag --list 'v*' --sort=-v:refname | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$' | head -3
```

Der oberste Tag ist der Kandidat. Prüfen, dass er ein Release und kein Pre-Release ist, wenn die API
erreichbar ist (`gh api repos/Kototoro-app/Kototoro/releases/tags/<tag> --jq .prerelease` muss
`false` sein). Ist die API gesperrt, gilt: `release.yml` von Upstream veröffentlicht Tags `v*` als
`prerelease: false`. Melden, dass es nur indirekt geprüft ist.

Ist der Tag gleich der aktuellen Basis (letzter Teil des Branch-Namens `feat/<thema>-v<version>`),
gibt es nichts zu tun.

## 2. Fork-Commits bestimmen

```bash
OLD=v2.6.1                      # bisherige Basis
CUR=feat/clio-chrome-v2.6.1     # aktueller Fork-Branch
git log --oneline --reverse $OLD..$CUR
```

Das sind die zu übertragenden Commits, älteste zuerst.

## 3. Neuen Branch auf dem neuen Tag

```bash
NEW=v2.7.0                      # Beispiel
git switch -c feat/<thema>-$NEW $NEW
git cherry-pick $(git rev-list --reverse $OLD..$CUR)
```

Bei Konflikten:
- Konflikte sollten nur in den Hook-Punkten aus `FORK.md` Abschnitt 2 auftreten. Upstream-Änderungen
  behalten und den Hook neu einsetzen. Fork-eigene Dateien nicht an Upstream anpassen, sondern umgekehrt
  den Hook an den neuen Upstream-Code.
- Hat Upstream einen Fork-Fix inzwischen selbst gemacht, den Commit mit `git cherry-pick --skip`
  auslassen und das notieren.
- Lässt sich ein Commit nicht sinnvoll übertragen: `git cherry-pick --abort` und den Nutzer fragen.

## 4. Bauen und testen

```bash
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest --tests "org.skepsun.kototoro.main.ui.compose.*" \
  --tests "org.skepsun.kototoro.core.ui.compose.ChromeScrollCouplingTest" \
  --tests "org.skepsun.kototoro.core.ui.glass.GlassSurfacePolicyTest"
./gradlew :core-ui:jvmTest
```

Bei wenig Speicher (Emulator läuft parallel): `-Pkotlin.compiler.execution.strategy=in-process
-Dorg.gradle.workers.max=3`, oder den Emulator während R8 stoppen.

## 5. Emulator-Prüfung

Auf einem Performance-Build (Schritt 7), nicht auf Debug:
- Alle Top-Bar-Stile: die bisherigen Upstream-Stile **und** `SEARCH_STRIP` / `SEARCH_STRIP_FLOATING`
  (Einstellung `top_bar_style`).
- Favoriten (Tabs), Verlauf, Erkunden, Feed: Einklappen beim Hoch-/Runterscrollen, Pull-to-Refresh,
  Suche öffnen/schließen, Workbench-Button.
- Screenshots ansehen, bevor etwas als erledigt gilt. Belegtes von Vermutungen trennen.

## 6. Pflicht-Grep vor jeder APK

```bash
git diff $NEW..HEAD -- . ':(exclude)*.md' | grep '^+' | grep -inE "light ?novel|watermark|漫画|welcome|futon|landwarderer"
```

Muss leer sein. Ergebnis dem Nutzer zeigen. Markdown ist ausgenommen, weil `FORK.md` und dieser Skill die
Verbote selbst nennen; alles andere (Code, Ressourcen, Build-Skripte) zählt.

## 7. Release-Art

| Situation | Release |
|---|---|
| Upstream-Stable übernommen, Fork-Commits ohne inhaltliche Änderung übertragen | **Stable** auf der neuen Basis, kein Preview |
| Eigene Fork-Änderungen (Features, Fixes) | **Preview** |

Preview (Performance-Build, eigene App-ID `org.skepsun.kototoro.preview`):

```bash
./gradlew --init-script scripts/fork/preview.init.gradle :app:assembleBenchmark
# Handy: app/build/outputs/apk/benchmark/app-arm64-v8a-benchmark.apk
# Emulator: app-x86_64-benchmark.apk
```

Dateiname beim Weitergeben: `Kototoro-Preview-<kurzer-commit>-arm64-v8a.apk`, dazu SHA-256.
Prüfen mit `aapt2 dump badging` (Paket `.preview`, kein `debuggable`) und `apksigner verify`.
Außerdem: `python3 scripts/fork/check_preview_apk.py <apk>` muss `OK` melden. Es prüft, dass alle eigenen
Provider-Authorities und der Sync-Konto-Typ auf `.preview` enden (Ressourcen-Verweise aufgelöst), sonst lässt sich
die Preview nicht neben der normalen App installieren („App nicht installiert“).

GitHub-Release nur, wenn Signier-Secrets im Fork existieren (Workflow-Log von `release.yml`/`nightly.yml`
zeigt, ob `KEYSTORE_BASE64` gesetzt ist). Sonst APK direkt weitergeben und das so sagen.

## 8. Abschluss

- `FORK.md`: Basis-Version in Abschnitt 2 und die Hook-Tabelle aktualisieren.
- Neuen Branch pushen (`git push -u origin feat/<thema>-$NEW`), alten Branch nicht anfassen.
- Dem Nutzer berichten: neue Basis, übertragene/ausgelassene Commits, Konflikte und wie gelöst,
  Testergebnisse, Release-Art.
