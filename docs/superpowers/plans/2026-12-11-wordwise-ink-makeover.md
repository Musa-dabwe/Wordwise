# WordWise Ink Makeover Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace WordWise's four pastel themes with one deliberate dark Ink theme, restyle Settings/About, and align the native chrome and launcher icon.

**Architecture:** The UI is server-rendered HTML in Kotlin raw strings (`Shell.kt` for the shell/CSS/JS, `Views.kt` for screens). Task 1 deletes the theme feature end to end and installs a fixed Ink token block; Task 2 rewrites the component CSS/markup and copy; Task 3 moves the native window/status colors and launcher icon to the same identity. Tests pin every contract that changes.

**Tech Stack:** Kotlin, Ktor (CIO), htmx, WebView, Gradle, JUnit 4, Robolectric, Node's built-in test runner.

**Spec:** `docs/superpowers/specs/2026-12-11-wordwise-ink-makeover-design.md`

## Global Constraints

- Canvas `#060606`, surface `#1c1c1c`, raised `#282828`, hairline `rgba(237,237,237,.08)`, ink `#ededed`, sub `#a8a8a8`, muted `#7c7c7c`, accent `#ffae61`, accent ink `#060606`, positive `#89d587`, link/focus `#8687fe`.
- Amber is the only chrome accent; green is semantic only; violet is link/selection/focus only. No hue gradients, gradient text, glows, colored shadows.
- Type: Outfit 400/500 (600 only for wordmark and About `h1`); system mono for commands, model IDs and meta. No uppercase tracked labels.
- Spacing on a 4px grid; radii: controls 10, cards 14, popup 14; no pills.
- Icons: inline Lucide paths, 18×18, stroke 1.5, `currentColor`; no emoji or glyph checks.
- Keep every feature, screen, section order and factual claim; key stays write-only; no mutating server routes.
- `minSdk = 26`, `compileSdk = 35`; the 480px phone column stays.
- No new font assets; no generated images.

## Review Focus

- **Every `ServerEnvironment` construction must compile after `theme` is removed** (main + `WwServerTest`); a missed one is a build failure.
- **No JS may still call `wwSetTheme`/`wwApplyTheme`/`WwNative.setTheme`** after the bridge methods are deleted; dead calls must be removed, not left throwing.
- **The eye toggle must not wipe its SVG** (the old code set `textContent = 'SHOW'`); reset must target a class and `aria-label`.
- **The key input must still render empty, `type="password"`, with no `value`**, and the saved key must never reach HTML.
- **Robolectric runs offline** against `.robolectric-deps/android-all-instrumented-14-robolectric-10818077-i7.jar`; if a test says the SDK jar is missing, restore that file rather than changing the build config.

---

### Task 1: Collapse the theme feature to one fixed token source

**Files:**
- Delete: `app/src/main/kotlin/com/musa/wordwise/server/Themes.kt`
- Modify: `app/src/main/kotlin/com/musa/wordwise/server/Shell.kt`
- Modify: `app/src/main/kotlin/com/musa/wordwise/server/Views.kt`
- Modify: `app/src/main/kotlin/com/musa/wordwise/server/WwServer.kt`
- Modify: `app/src/main/kotlin/com/musa/wordwise/MainActivity.kt`
- Modify: `app/src/main/kotlin/com/musa/wordwise/data/Prefs.kt`
- Test: `app/src/test/java/com/musa/wordwise/data/PrefsTest.kt`
- Test: `app/src/test/java/com/musa/wordwise/server/ViewsTest.kt`
- Test: `app/src/test/java/com/musa/wordwise/server/WwServerTest.kt`
- Test: `app/src/test/js/shell.test.js`

**Interfaces:**
- Consumes: nothing.
- Produces: `Shell.page(): String`; `Views.homeScreen(serviceEnabled: Boolean, currentModel: String): String`; `ServerEnvironment(loadAsset, model, isServiceEnabled, models)`; `Prefs` with model access only.

- [ ] **Step 1: Update the tests to the target API and remove theme coverage**

In `ViewsTest.kt`:
- `private val script: String get() = Shell.page()`
- Every `Views.homeScreen(a, b, "peach")` becomes `Views.homeScreen(a, b)`.
- The signature test expects **2** parameters: `Boolean::class.javaPrimitiveType`, `String::class.java`.
- Delete the `unknown theme key falls back to a safe theme` test.
- Leave the old copy assertions (`SERVICE ACTIVE`, `Enabled ✓`, etc.) in place for this task; Task 2 changes them.

In `PrefsTest.kt`, delete the whole `// --- Theme ---` block (three tests).

In `WwServerTest.kt`, remove both `theme = { "peach" },` arguments from `ServerEnvironment(...)`.

In `shell.test.js`:
- Delete the three `.split('${Themes...}')`/`${jsonStr(themeKey)}` stubs in `extractShellJs()`.
- Delete the `WW_THEMES` seeding block in `loadScript()` and the stale comment above it.
- Remove `() => wwSetTheme('peach')` from the missing-bridge test.
- Delete test `13 wwSetTheme ...`.

- [ ] **Step 2: Run the unit tests and confirm they fail to compile**

Run: `./gradlew test --console=plain --tests "com.musa.wordwise.server.ViewsTest" --tests "com.musa.wordwise.data.PrefsTest" --tests "com.musa.wordwise.server.WwServerTest"`
Expected: FAIL, with unresolved references to `Shell.page(String)`, three-argument `homeScreen`, `ServerEnvironment.theme`, and `Prefs.getTheme`.

- [ ] **Step 3: Implement the removals**

`Themes.kt`: delete the file.

`Shell.kt`:
- `fun page(): String`
- `<html lang="en">` (no inline theme style).
- Start the `<style>` block with this fixed token block, keeping legacy aliases so existing component CSS still resolves until Task 2:

```css
:root{
  --bg:#060606; --surface:#1c1c1c; --raised:#282828;
  --hairline:rgba(237,237,237,.08);
  --ink:#ededed; --sub:#a8a8a8; --muted:#7c7c7c;
  --accent:#ffae61; --accent-ink:#060606;
  --positive:#89d587; --link:#8687fe;
  /* legacy aliases consumed until task 2 */
  --lab:var(--muted); --accent2:var(--accent); --accsolid:var(--accent);
  --accsh:transparent; --field:var(--raised); --soft:var(--surface);
  --border:var(--hairline); --logo:var(--accent); --popbg:var(--surface);
  --popbd:var(--hairline); --popsh:rgba(0,0,0,.5);
}
```

- Delete `var WW_THEMES`, `window.WW`, `wwSetTheme()`, `wwApplyTheme()`, and the `DOMContentLoaded` lines that call `wwApplyTheme`. Keep `wwGo('/screens/home')` and `wwPoll()` in `DOMContentLoaded`.

`Views.kt`:
- `fun homeScreen(serviceEnabled: Boolean, currentModel: String): String`
- Delete the THEME section and the whole `themePicker()` function.

`WwServer.kt`:
- `ServerEnvironment` drops `val theme: () -> String`.
- `Shell.page()` and `Views.homeScreen(env.isServiceEnabled(), env.model())`.

`MainActivity.kt`:
- Remove `import com.musa.wordwise.server.Themes` and both `getTheme`/`setTheme` bridge methods.
- In `onCreate`, replace the theme lookup with `applyStatusBarColor("#060606")`.

`Prefs.kt`:
- Delete `KEY_THEME`, `DEFAULT_THEME`, `getTheme`, `setTheme`.

- [ ] **Step 4: Run the tests and confirm they pass**

Run: `./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL; `ViewsTest`, `PrefsTest`, `WwServerTest`, `ShellJsTest` pass. Node tests pass with no theme test.

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "refactor: remove the theme feature for a single Ink token source"
```

---

### Task 2: Restyle the WebView UI in the Ink direction

**Files:**
- Modify: `app/src/main/kotlin/com/musa/wordwise/server/Shell.kt`
- Modify: `app/src/main/kotlin/com/musa/wordwise/server/Views.kt`
- Test: `app/src/test/java/com/musa/wordwise/server/ViewsTest.kt`
- Test: `app/src/test/js/shell.test.js`

**Interfaces:**
- Consumes: `Shell.page()`, `Views.homeScreen(Boolean, String)` from Task 1.
- Produces: the shipped Ink UI. No signature changes.

- [ ] **Step 1: Write the failing UI assertions**

In `ViewsTest.kt`, update/add assertions:
- Service on: `Service active`, `Manage`, and `class="status-dot on"`; off: `Service paused`, `>Enable<`. Assert `SERVICE ACTIVE`, `SERVICE PAUSED`, `Enabled ✓` are absent.
- Key: `API key`, `OpenRouter API key`, `Save key`, `Get a free key`; assert `SAVE API KEY` absent.
- Model: `Save model`, `Browse models`, `Search models`; assert `SAVE MODEL` absent.
- Removed theme: assert `id="theme-drop"`, `Soft Peach`, `Lavender Mist` are absent.
- Specimen: assert `class="specimen"`, `Their going too the store`, `?fix`, `They're going to the store.`
- Header: assert `class="caret"` is present and `✦` is absent.
- Tokens/motion: assert the shell contains `--accent:#ffae61`, `--bg:#060606`, `--positive:#89d587`; and does **not** contain `wwPulse`, `linear-gradient(135deg`, `letter-spacing:.14em`, `animation:wwPulse`.
- Keep the key-safety, escaping and inline-handler tests unchanged.

In `shell.test.js`:
- `SAVED = 'Key saved'` and `REPLACE_HINT = 'A key is saved. Paste a new one to replace it.'`
- Fresh screen: `Save key`; after save: `Saved`; after the timer with a key: `Replace key`; after remove: `Save key`.
- Missing-bridge expectation: `Save key`.
- Status test: `Service active`, `Manage`, then `Service paused`, `Enable`.
- Any toast copy touched by the redesign must match the implemented string exactly.

- [ ] **Step 2: Run the tests and confirm they fail**

Run: `./gradlew test --console=plain --tests "com.musa.wordwise.server.ViewsTest" --tests "com.musa.wordwise.server.ShellJsTest"`
Expected: FAIL on the old uppercase copy, missing specimen, gradient/pulse CSS, and old JS labels.

- [ ] **Step 3: Rewrite the shell CSS and markup**

Follow the spec's Screens and Passes sections exactly. Key decisions:
- `body`: `background:var(--bg); color:var(--ink); font:15px/22px 'Outfit',sans-serif;` no background transition.
- `.hdr`: 20px padding top, 12px gap; `.caret { width:4px; height:22px; border-radius:1px; background:var(--accent); }`; wordmark 18/500; sub 13/`--sub`.
- `.tabs`: `--surface` track, radius 10, padding 4; `.tab` 14/500, `--sub`, radius 8; `.tab.active` `--raised`, `--ink`, `box-shadow:inset 0 1px 0 rgba(255,255,255,.12)`.
- `.ww-lab` → sentence-case `12px/500`, `--muted`, `letter-spacing:0`.
- `.status-pill` → `.status` card: `--surface`, hairline, radius 14, padding 16; dot 8px static, `--muted`; `.on` uses `--positive` with no animation; label 15/500; `.status-btn` secondary, radius 10, hairline, `--raised`.
- Inputs: `--raised`, hairline, radius 10, padding 12–14; focus-visible `outline:2px solid var(--link); outline-offset:2px`.
- `.ww-save`: solid `--accent`, `--accent-ink` text, radius 10, 15/500, padding 14; no gradient, no shadow, active `scale(.98)`.
- Remove `.swatch`, `.key-eye` text styling → icon button; keep `#model-rows`, `.ww-row`, `.tag` but style as mono muted text, not a pill.
- Popup: `--surface`, hairline, radius 14, `box-shadow:0 16px 32px rgba(0,0,0,.5)`; backdrop `rgba(0,0,0,.55)`.
- Add `.specimen` styles: `--surface`, hairline, radius 14, padding 16, `font-family:ui-monospace,monospace`, 13px/22px; `.specimen .cmd { color:var(--accent); }`; `.fixed { color:var(--positive); }`.
- Motion: delete `@keyframes wwPulse` and all uses; one entrance `@keyframes wwIn { from { opacity:0; transform:translateY(6px); } }`, 300ms, `cubic-bezier(.22,1,.36,1)`; transitions limited to `color, background-color, border-color, opacity, transform` at 150ms.
- Header markup: `<div class="hdr"><span class="caret" aria-hidden="true"></span><div><div class="hdr-name">WordWise</div><div class="hdr-sub">Fix and ask, in any app</div></div></div>`.
- `wwApplyStatus`: label `Service active` / `Service paused`; button `Manage` / `Enable`.
- Key copy/JS: `Save key`, `Replace key`, `Key saved`, `A key is saved. Paste a new one to replace it.`, `Saved` feedback.
- Eye toggle: two inline SVGs (`.eye-open`, `.eye-off`) inside the button; `wwToggleKey` toggles a `revealed` class and `aria-label`/`aria-pressed`; `wwSaveKey` resets via the class, never `textContent`.
- Replace `▾` with a Lucide `chevron-down` SVG (18/1.5, `currentColor`); replace `✓` checks with a Lucide `check` SVG.
- No `innerHTML` writes anywhere (the JS test asserts zero).

- [ ] **Step 4: Rewrite the screens**

`Views.homeScreen`:
- Sections in order: status, API key, model, how-it-works. No theme section.
- Labels: `API key`, `Model`, `How it works`.
- Key placeholder `OpenRouter API key`; link `Get a free key`; button `Save key`; remove-key text `Remove saved key`.
- Model placeholder `vendor/model`; link `Browse models`; button `Save model`.
- `How it works`: the specimen block first:

```html
<div class="specimen" aria-label="Example correction">
  <div><span class="wrong">Their going too the store</span> <span class="cmd">?fix</span></div>
  <div><span class="fixed">They're</span> going <span class="fixed">to</span> the store.</div>
</div>
```

Then the three steps with mono numerals: `Type in any app.`, `Add ?fix to correct, ?ask to ask.`, `WordWise replaces the text in place.`

`Views.aboutScreen`: keep every word. Restyle only through the shared CSS (`h1` 28/600, `h2` 18/500 with hairline, body 15/22, links `--link`, `code` `--raised`, blockquote `--surface` with a 2px amber left rule).

- [ ] **Step 5: Run the tests and build**

Run: `./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `ANDROID_HOME=/root/Android/Sdk ./gradlew assembleDebug --console=plain -Pandroid.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit**

```bash
git add -A
git commit -m "feat: restyle WordWise in the Ink direction"
```

---

### Task 3: Native chrome and launcher icon

**Files:**
- Modify: `app/src/main/res/values/colors.xml`
- Modify: `app/src/main/res/values/themes.xml`
- Modify: `app/src/main/kotlin/com/musa/wordwise/MainActivity.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Create: `app/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- Create: `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- Test: `app/src/test/java/com/musa/wordwise/NativeThemeTest.kt`

**Interfaces:**
- Consumes: the Ink palette from Task 2.
- Produces: Android resources `ww_canvas`, `ww_surface`, `ww_accent`, `ic_launcher_background`, and adaptive icon `@mipmap/ic_launcher`.

- [ ] **Step 1: Write the failing resource test**

`NativeThemeTest.kt` (Robolectric, `@Config(sdk = [34])`):
- `RuntimeEnvironment.getApplication().getColor(R.color.ww_canvas) == 0xFF060606.toInt()`
- `...ww_surface == 0xFF1C1C1C.toInt()`
- `...ww_accent == 0xFFFFAE61.toInt()`
- `File("src/main/res/mipmap-anydpi-v26/ic_launcher.xml").isFile` is true.
- `File("src/main/res/drawable/ic_launcher_foreground.xml").readText().contains("#FFAE61")` is true.

- [ ] **Step 2: Run it and confirm it fails**

Run: `./gradlew test --console=plain --tests "com.musa.wordwise.NativeThemeTest"`
Expected: FAIL, missing colors/resources.

- [ ] **Step 3: Implement the native identity**

`colors.xml`:

```xml
<color name="ww_canvas">#060606</color>
<color name="ww_surface">#1C1C1C</color>
<color name="ww_accent">#FFAE61</color>
<color name="ww_positive">#89D587</color>
<color name="ww_link">#8687FE</color>
<color name="ic_launcher_background">#1C1C1C</color>
```

`themes.xml`: `windowBackground` `@color/ww_canvas`, `statusBarColor` `@color/ww_canvas`, `navigationBarColor` `@color/ww_canvas`, `windowLightStatusBar` `false`, `windowLightNavigationBar` `false`, `forceDarkAllowed` `false`.

`MainActivity.kt`: remove the now-unused `setStatusBarColor` bridge method and the `isDestroyed` branch; keep one `applyStatusBarColor("#060606")` call in `onCreate` and make the helper private (it already is).

`ic_launcher_foreground.xml`: 108×108 vector, amber caret rounded bar (`#FFAE61`) and an off-white `#EDEDED` period dot, both inside the 66dp safe zone.

`mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`:

```xml
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
  <background android:drawable="@color/ic_launcher_background"/>
  <foreground android:drawable="@drawable/ic_launcher_foreground"/>
</adaptive-icon>
```

`strings.xml`: `toast_fixed` → `Fixed`, `toast_ask_done` → `Answered`. Grep for tests asserting the old `✓` strings and update them in the owning test.

- [ ] **Step 4: Run the tests and build**

Run: `./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL.
Run: `ANDROID_HOME=/root/Android/Sdk ./gradlew assembleDebug --console=plain -Pandroid.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "feat: dark native chrome and flat Ink launcher icon"
```

---

### Task 4: Device verification and unslop checklist

**Files:**
- Modify only if a check fails.

**Interfaces:**
- Consumes: the built APK from Task 3.
- Produces: verified before/after screenshots and a checklist report.

- [ ] **Step 1: Install and capture**

Run: `adb devices` (expect the wireless `device` entry).
Run: `adb install -r app/build/outputs/apk/debug/app-debug.apk`
Run: `adb shell am start -n com.musa.wordwise/.MainActivity`
Run: `adb exec-out screencap -p > /tmp/opencode/wordwise-settings.png`
Run: `adb exec-out screencap -p > /tmp/opencode/wordwise-about.png` after opening About.
Open both images and compare against the spec.

- [ ] **Step 2: Re-run the unslop checklist**

Verify: tokens on the 4px grid; one icon set/size/stroke; no emoji or glyph checks; no hue gradients/glows; three text roles; one amber accent; no uppercase tracking; no looping motion; supplies `focus-visible`; key input empty/password; specimen present and readable at 360px wide.

- [ ] **Step 3: Contrast**

Re-run the contrast pairs for every text/surface combination actually used; every body/link/accent pair is ≥ 4.5:1.

- [ ] **Step 4: Final test and commit**

Run: `./gradlew test --console=plain`
Expected: BUILD SUCCESSFUL.
If verification forced changes, commit them:

```bash
git add -A
git commit -m "fix: polish Ink makeover after device verification"
```

---

## Self-Review

- Spec coverage: theme removal (Task 1), palette/type/spacing/icons/copy/layout/details/visual/motion (Task 2), native chrome/launcher (Task 3), verification (Task 4).
- Type consistency: `Shell.page()` and `homeScreen(Boolean, String)` used by every task after Task 1.
- Review Focus items each have a task: compile/env (Task 1), stale theme JS (Task 1/2), eye toggle (Task 2), key input (existing + Task 2), Robolectric jar (Global Constraints + Task 1).
