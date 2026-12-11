# Frontend Migration: Android Views → HTMX + Ktor (Ink design system)

WordWise's configuration UI has been migrated from XML layouts + Material 3
to an **embedded Ktor server** bound to `127.0.0.1` inside the app process,
serving an **HTMX**-driven web UI in the Ink design system into a fullscreen
**WebView**. The grammar-fixing backend (accessibility service, OpenRouter
client, encrypted key storage) is unchanged in purpose. In the 2026-12 Ink
makeover the former pastel theme system was removed: the server is now
GET-only, the API key is write-only via the native bridge, and there is a
single fixed dark design instead of accent/tint choices.

## 1. Functionality map (everything the app does)

### Background service (unchanged)
| Feature | Where |
|---|---|
| Listen for `TYPE_VIEW_TEXT_CHANGED` across all apps | `GrammarFixService` |
| Detect `?fix` suffix, strip it, skip password fields | `GrammarFixService` |
| Inline Unicode spinner while the request is in flight | `GrammarFixService` |
| Call OpenRouter chat completions with strict correction prompt | `AiClient` |
| Replace field text via `ACTION_SET_TEXT`; toast results/errors | `GrammarFixService` |
| Rate-limit (429), auth, 404-model, 5xx error mapping | `AiClient` |
| Encrypted API key storage (AES-256-GCM / SIV, self-healing) | `ApiKeyRepository` |

### Frontend (migrated)
| Feature | Before | After |
|---|---|---|
| API key: save, empty-check, OpenRouter keys link | `activity_main.xml` + ViewBinding | `/screens/home` card; write-only via the `WwNative.saveApiKey` bridge (never rendered back) |
| Accessibility status dot (live), Enable button | `onResume` check | 2s poller on `GET /api/status`; `WwNative.openAccessibilitySettings` fires a native intent |
| Model selector (searchable OpenRouter catalog, paste-an-ID fallback) | `AutoCompleteTextView` | Searchable dropdown rows fed by `GET /api/models`; persisted via `WwNative.setModel` / `getModel` |
| Appearance | 6 IDE themes (`setTheme` + `recreate()`), later a pastel theme picker | Fixed Ink dark design; no appearance picker (pastel themes removed in the 2026-12 Ink makeover) |
| How-to steps 1-2-3 | XML text views | `/screens/home` card |
| Toasts for save/errors | Android `Toast` | Ink web toast via `wwToast()` (service toasts stay native) |

## 2. Architecture

```
┌────────────────────────────────────────────────────────┐
│ MainActivity (WebView host)                            │
│  - waits for server port, loads http://127.0.0.1:8977  │
│  - intercepts /assets/* straight from the APK          │
│  - external links → ACTION_VIEW (OpenRouter)           │
│  - WwNative JS bridge: hasApiKey, saveApiKey,          │
│    clearApiKey, getModel, setModel,                    │
│    openAccessibilitySettings; fixed dark status bar    │
│  - back button → wwBack() in JS                        │
└──────────────┬─────────────────────────────────────────┘
               │ http (localhost only, GET only)
┌──────────────▼─────────────────────────────────────────┐
│ WwServer (Ktor CIO, 127.0.0.1:8977)                    │
│  GET  /                  → Shell.page (CSS+JS+htmx)    │
│  GET  /assets/{name}     → htmx.min.js, Outfit fonts   │
│  GET  /screens/home      → status/key/model/how-to     │
│  GET  /screens/about     → about markdown              │
│  GET  /api/status        → {enabled} JSON              │
│  GET  /api/models        → public model catalog JSON   │
│  (no mutating routes; key/model writes via bridge)     │
└────────────────────────────────────────────────────────┘
               │ via bridge (WebView only)
   ApiKeyRepository (encrypted)  ·  Prefs (model only)
```

- `WordWiseApp : Application` starts the server before the WebView exists.
- Port **8977** (not 8080) so WordWise can coexist with other local servers on one device.
- `Prefs` stores the selected model only; `GrammarFixService` reads the model from it. The API key lives in `ApiKeyRepository` and is write-only via the bridge.
- Cleartext is allowed **only** for `127.0.0.1` in `network_security_config.xml`;
  everything else remains TLS-only.

## 3. Design system (Ink)

- Font: **Outfit** (latin + latin-ext woff2, bundled).
- Tokens (`Shell.kt` CSS variables): canvas `--bg:#060606`, surface
  `--surface:#1c1c1c`, raised `--raised:#282828`, hairline borders,
  text `--ink:#ededed` / `--sub:#a8a8a8` / `--muted:#7c7c7c`, single amber
  `--accent:#ffae61` (with `--accent-ink:#060606` text on it), semantic
  `--positive:#89d587`, link/focus `--link:#8687fe`. One fixed dark design:
  there are no appearance choices to store or apply.
- Type: body 15px/22px, section labels 12px, meta in mono 12px; sentence
  case throughout, no tracked uppercase.
- Radii: named surfaces 14px (status card, dropdown popup, specimen),
  controls 10px (inputs, buttons, tab track), nested children 8px
  (active tab, key eye button, model rows); spacing sits on a 4px grid.
- Icons: inline Lucide SVGs only, 18px, `stroke-width="1.5"`,
  `currentColor` (key eye/eye-off, chevron-down, model-row check); no
  emoji or glyph substitutes.
- No gradients, glows, or pill-shaped nav/buttons; the tab bar is a flat
  surface track with a raised active tab, and the primary action is the
  flat amber save button.
- Status bar is fixed dark (`#060606`) in `MainActivity`; it does not
  follow any accent.

## 4. Removed

- `activity_main.xml`, the six IDE themes formerly selected through
  `themes.xml`, the old `colors.xml` tokens, `attrs.xml` (`wwSuccess`),
  `status_dot.xml`, ViewBinding, the Material Components dependency,
  `NoFilterAdapter`, and the Kotlin `AppTheme` enum. (`themes.xml` now
  holds only the minimal native style matching the Ink canvas, and
  `colors.xml` holds the small `ww_` Ink tokens mirroring the WebView CSS.)
- 2026-12 Ink makeover: the pastel theme picker, its accent/tint settings
  and routes, and the status-bar-colour bridge method (the last pastel
  theme claims). The server became GET-only; key and model writes moved
  to the `WwNative` bridge.

## 5. Build changes

- `minSdk` 23 → **26** (Ktor server engine floor).
- Added `io.ktor:ktor-server-core` + `ktor-server-cio` 2.3.13, `slf4j-nop`.
- `packaging.resources.excludes` for Ktor META-INF duplicates.
- ProGuard keep rules for Ktor.
- Assets: `web/htmx.min.js`, `web/outfit-latin.woff2`, `web/outfit-latin-ext.woff2`.
