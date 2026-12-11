# WordWise Ink Makeover — Design

Date: 2026-12-11
Status: awaiting approval

## Intent

WordWise is a system-wide grammar assistant: you type `?fix` or `?ask` in any
Android field and the text is rewritten in place. Its current UI is a centered
pastel column with four gradient themes, a sparkle logo, 800-weight type,
uppercase tracked labels, glowing pills and an infinite pulse. That is the
generic AI-assistant look, and it competes with the only thing the product
actually shows: text being corrected.

This makeover adopts the palette the user chose from the OpenCode/Termux TUI
screenshot and makes the interface quiet enough that the correction itself is
the one rich moment.

## Goals

- One deliberate dark theme, **Ink**, derived from the supplied palette.
- Remove the four pastel themes and the theme picker end to end.
- Apply the identity to the WebView UI, the native Android chrome and the
  launcher icon.
- Keep every existing feature, screen, section and factual claim.
- Preserve the security model: write-only key, no mutating local routes.
- Keep the existing test suite passing after updating tests that cover the
  removed theme feature.

## Non-goals

- No new features, no new data, no change to `?fix` / `?ask` behavior.
- No change to server security, bridge secrets or network policy.
- No marketing site, no generated imagery, no new font assets.

## Constraints

- The UI is server-rendered HTML in Kotlin string literals (`Shell.kt`,
  `Views.kt`), styled with plain CSS and driven by htmx in a WebView.
- Phone layout: `#app` stays capped at 480px; page padding 20–24px.
- Offline assets only. Outfit stays as the interface face; commands, model IDs
  and meta use `ui-monospace, monospace`.
- `minSdk = 26`, so an adaptive vector launcher icon works on every supported
  device. No image tooling is available, so the mark is a vector drawable.
- The theme key is persisted today in `Prefs`, passed through
  `ServerEnvironment`, `Views.homeScreen`, `Shell.page` and the `WwNative`
  bridge. Removing the picker means removing that whole path, not hiding it.

## Approaches considered

### Theme scope

1. **One Ink theme, remove the picker (chosen).** The makeover is the point;
   four near-identical dark variants would reintroduce choice without meaning.
2. Four dark variants of the same ramp. Keeps the picker but adds surface area
   and no product value.
3. Ink plus the four pastels. Smallest change, but the slop stays reachable and
   the identity is split.

### Launcher mark

1. **Vector drawable: amber text caret + off-white period on graphite
   (chosen).** Flat, matches the signature, no binary assets, scales cleanly.
2. Icons8 PNG. Free, but raster, a third-party look, and needs network/licence.
3. Reuse the existing PNG. Contradicts the makeover.

## Direction

- **Product.** WordWise fixes and answers your text in place, from any Android
  field, with `?fix` and `?ask`.
- **Character.** Exact, quiet, a little warm.
- **World.** Ink and the text cursor on a dark desk — near-black graphite,
  warm off-white type, an amber caret.
- **Moments.** The live service line as a calm terminal status; and a real
  `?fix` specimen showing wrong → corrected text, with only changed words in
  green.
- **Signature.** A solid amber caret before the wordmark and in the active
  field; monospace only for commands, model IDs and meta.

## Tokens

Extracted from `Screenshot_20261211_193545_Termux.jpg` (1080×2408).

| Role | Value |
| --- | --- |
| `--bg` | `#060606` |
| `--surface` | `#1c1c1c` |
| `--raised` | `#282828` |
| `--hairline` | `rgba(237,237,237,.08)` |
| `--ink` | `#ededed` |
| `--sub` | `#a8a8a8` |
| `--muted` | `#7c7c7c` |
| `--accent` | `#ffae61` |
| `--accent-ink` | `#060606` |
| `--positive` | `#89d587` |
| `--link` / focus | `#8687fe` |

Contrast on `#060606`: ink 17.31, sub 8.52, muted 4.85, accent 11.08,
positive 11.51, link 6.67. Amber on `#1c1c1c` is 9.32.

Amber is the only chrome accent. Green is semantic only (service active,
corrected text). Violet is link/selection/focus only. No hue gradients, glows,
gradient text or colored shadows.

Type scale: 12/16 meta, 13–14/20 secondary, 15/22 body, 18/1 wordmark,
28/1.15 About page title. Weights 400/500, 600 only for the wordmark and About
`h1`. No uppercase tracking. Numbers use `tabular-nums`.

Spacing: 4px grid. Page 20px (24px on wider WebView), section gap 32px, group
gap 12–16px, control padding 12–14, rows 44. Radii: controls 10, cards 14,
popup 14. No pills.

Icons: inline Lucide paths, 18×18, stroke 1.5, `currentColor` from the
secondary/muted role. Replaces ✦, ▾, ✓ and text SHOW/HIDE.

## Screens

### Header

Amber caret mark (4×22, radius 1) + `WordWise` at 18/500 + subline
`Fix and ask, in any app` at 13 in `--sub`. No tile, no shadow, no sparkle.

### Tabs

A segmented control on `--surface`: `Settings` and `About`, 14/500, active is
`--raised` with a hairline top highlight; inactive `--sub`. Radius 10.

### Service status

One `--surface` card, radius 14, hairline, 16px padding:
green 8px dot (static) + `Service active` / `Service paused` at 15/500 +
a secondary `Enable`/`Manage` button (raised surface, hairline, radius 10).
No pulse, no glow, no pill.

### API key

Label `API key` (12/500, `--muted`). Input on `--raised`, hairline, radius 10,
mono 15; eye icon button inside the field with `aria-label`. Helper link
`Get a free key` in `--link`. Primary `Save key` button: amber fill,
`--accent-ink` text, radius 10, 15/500. A `key-state` line in `--sub`; an
underlined quiet `Remove saved key` text button.

Copy: placeholder `OpenRouter API key`; button `Save key`; saved note
`Key saved`; replace hint `A key is saved. Paste a new one to replace it.`

### Model

Same card rhythm. Dropdown trigger on `--raised`, hairline, radius 10,
with `chevron-down`. Popup `--surface`, hairline, radius 14, neutral shadow
`0 16px 32px rgba(0,0,0,.5)`, backdrop `rgba(0,0,0,.55)`. Search input
`Search models`; rows 44 with model name 14/500 and mono meta 12/`--muted`;
`FREE` becomes quiet mono text, not a tag. Paste field placeholder
`vendor/model`; link `Browse models`; secondary `Save model` button.

### How it works — the moment

A `--surface` specimen, radius 14, hairline, mono:

```
Their going too the store ▍?fix
They're going to the store.
```

Line 1 in `--sub`, command `?fix` in `--accent`; line 2 in `--ink` with
`They're` and `to` in `--positive`. Below it, the three real steps, tightened:
`Type in any app.` / `Add ?fix to correct, ?ask to ask.` /
`WordWise replaces the text in place.` Step numbers become quiet mono digits,
not colored circles.

### About

Same content, no changes to facts. Markdown styles use the ramp: `h1` 28/600,
`h2` 18/500 with a hairline rule, body 15/22, links `--link`, `code` on
`--raised` in mono, blockquote with an amber 2px left rule and `--surface`
background. No marker color, no gradient.

## Pass order (unslop)

1. Spacing — 4px grid, equal rows, grouped rhythm.
2. Color — one graphite ramp, three text roles, amber accent, semantic green
   and violet.
3. Icons — one Lucide set at 18/1.5, aligned columns.
4. Copy — sentence case, short placeholders/buttons, no glyph checks.
5. Type — 400/500, two families, no tracking on small text.
6. Layout — keep section order, 480px phone column, specimen as the moment.
7. Details — nested radii, quiet meta, keycaps for `?fix`/`?ask`, focus ring.
8. Visuals — no generated images; the specimen is the visual.
9. Motion — remove `wwPulse`, `transition:background .5s`, per-item fly-in and
   scale hover. Keep a 150ms color/surface press, one 300ms fade/rise entrance.

## Code changes

- `Shell.kt`: fixed tokens in CSS, new component styles, Lucide SVGs, specimen
  markup helpers if needed; delete `WW_THEMES`, `wwSetTheme`, `wwApplyTheme`,
  theme substitutions; `page()` loses the `themeKey` parameter.
- `Views.kt`: restyle `homeScreen`, drop `currentTheme`/`themePicker`, add the
  specimen, update copy; restyle `aboutScreen`.
- `Themes.kt`: delete.
- `MainActivity.kt`: fixed `applyStatusBarColor("#060606")`; delete theme bridge
  methods and the `Themes` import.
- `Prefs.kt`: delete `KEY_THEME`, `DEFAULT_THEME`, `getTheme`, `setTheme`.
- `WwServer.kt`: `ServerEnvironment` loses `theme`; routes stop passing it.
- `res/values/colors.xml`, `themes.xml`: dark window/status/navigation colors,
  light bars off.
- `res/drawable/ic_launcher_foreground.xml`, `res/mipmap-anydpi-v26/` adaptive
  icon XML, launcher background color.
- `strings.xml`: remove glyph checks from native toasts (`Fixed`, `Answered`).
- Tests: `PrefsTest`, `ViewsTest`, `WwServerTest`, `ShellJsTest`/`shell.test.js`
  updated for the removed theme path; no assertions on the old copy.

## Verification

- `./gradlew test` passes.
- `./gradlew assembleDebug -Pandroid.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2`
  succeeds.
- Install over the existing build and capture Settings + About on the device.
- Contrast script over every text/surface pair used.
- Rerun the unslop checklist; no purple gradients, glows, emoji/glyph icons,
  uppercase tracked labels, or looping motion remain.

## Open calls

- Keep bundled Outfit for the interface; use system mono instead of adding a
  font file. (Tradeoff: system mono varies by device; adding a woff2 would
  guarantee it but grows the APK.)
- Specimen sentence uses `They're` / `to` as the corrected tokens; plausible
  and grammar-real, no new claim.
- Device screenshots require ADB to stay connected; the current wireless link
  drops intermittently.

## Implementation workflow

After approval: write the implementation plan, then run it with
subagent-driven development. Each implementer subagent uses
`opencode-go/kimi-k3`; reviews are read-only; the main agent runs final
verification and owns commits.
