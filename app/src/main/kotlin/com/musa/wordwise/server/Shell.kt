// Copyright 2026 Fackson Mutetesha (Musa-dabwe)
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0

package com.musa.wordwise.server

import com.musa.wordwise.network.ModelId

/**
 * The single-page shell: design-system CSS, the htmx runtime, the
 * persistent header + Settings/About tabs, and the client-side glue JS
 * (status poller, dropdowns, toasts, back handling).
 */
object Shell {

    fun page(): String {
        return """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no, viewport-fit=cover">
<title>WordWise</title>
<script src="/assets/htmx.min.js"></script>
<style>
:root{
  --bg:#060606; --surface:#1c1c1c; --raised:#282828;
  --hairline:rgba(237,237,237,.08);
  --ink:#ededed; --sub:#a8a8a8; --muted:#7c7c7c;
  --accent:#ffae61; --accent-ink:#060606;
  --positive:#89d587; --link:#8687fe;
}
@font-face { font-family:'Outfit'; font-style:normal; font-weight:400 700; font-display:swap;
  src:url('/assets/outfit-latin.woff2') format('woff2');
  unicode-range:U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+2000-206F,U+2074,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD; }
@font-face { font-family:'Outfit'; font-style:normal; font-weight:400 700; font-display:swap;
  src:url('/assets/outfit-latin-ext.woff2') format('woff2');
  unicode-range:U+0100-024F,U+0259,U+1E00-1EFF,U+2020,U+20A0-20AB,U+20AD-20CF,U+2113,U+2C60-2C7F,U+A720-A7FF; }

* { box-sizing:border-box; -webkit-tap-highlight-color:transparent; }
html, body { margin:0; padding:0; }
body { background:var(--bg); color:var(--ink); font:15px/22px 'Outfit',sans-serif;
  -webkit-user-select:none; user-select:none;
  /* blocks pinch and double-tap zoom while keeping scroll + tap responsive */
  touch-action:manipulation; }
input, textarea { -webkit-user-select:text; user-select:text; }
button { font-family:inherit; color:var(--ink); }
a { color:var(--link); text-decoration:none; }
input:focus-visible, button:focus-visible, a:focus-visible {
  outline:2px solid var(--link); outline-offset:2px; }

@keyframes wwIn { from { opacity:0; transform:translateY(6px); } }

#app { width:100%; max-width:480px; min-height:100vh; margin:0 auto; position:relative;
  display:flex; flex-direction:column; padding:0 24px calc(32px + env(safe-area-inset-bottom)); }
#main-container { flex:1; }
/* fill-mode must stay "backwards": a filled transform keyframe would make .screen a
   permanent stacking context, trapping the dropdown popups (z-index 50/51) below the
   z-index 40 #ww-backdrop, which would then swallow their taps. */
.screen { animation:wwIn 300ms cubic-bezier(.22,1,.36,1) backwards; }

/* header */
.hdr { display:flex; align-items:center; gap:12px; padding-top:20px; margin:0 0 24px; }
.caret { width:4px; height:22px; border-radius:1px; background:var(--accent); flex:none; }
.hdr-name { font-weight:500; font-size:18px; color:var(--ink); line-height:1; }
.hdr-sub { color:var(--sub); font-size:13px; margin-top:4px; line-height:20px; }

/* tab bar */
.tabs { display:flex; gap:4px; padding:4px; background:var(--surface); border-radius:10px; margin-bottom:24px; }
.tab { flex:1; text-align:center; padding:12px; border:none; border-radius:8px; cursor:pointer;
  font-weight:500; font-size:14px; background:transparent; color:var(--sub);
  transition:color 150ms, background-color 150ms; }
.tab.active { background:var(--raised); color:var(--ink);
  box-shadow:inset 0 1px 0 rgba(255,255,255,.12); }

/* section labels */
.ww-lab { font-size:12px; font-weight:500; line-height:16px; letter-spacing:0; color:var(--muted); }

/* service status */
.status { display:flex; align-items:center; justify-content:space-between; gap:12px;
  background:var(--surface); border:1px solid var(--hairline); border-radius:14px; padding:16px; }
.status-left { display:flex; align-items:center; gap:12px; min-width:0; }
.status-dot { width:8px; height:8px; border-radius:50%; flex:none; background:var(--muted); }
.status-dot.on { background:var(--positive); }
.status-label { font-weight:500; font-size:15px; color:var(--ink);
  white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.status-btn { border:1px solid var(--hairline); cursor:pointer; background:var(--raised); border-radius:10px;
  padding:12px 14px; font-weight:500; color:var(--ink); font-size:14px; flex:none;
  transition:color 150ms, background-color 150ms, border-color 150ms, transform 150ms; }
.status-btn:active { transform:scale(.98); }

/* api key field */
.key-wrap { position:relative; border:1px solid var(--hairline); border-radius:10px; background:var(--raised);
  padding:0; }
.key-wrap input { width:100%; border:none; background:transparent; font-family:ui-monospace,monospace;
  font-size:15px; color:var(--ink); padding:13px 52px 13px 14px; border-radius:10px; }
.key-eye { position:absolute; right:8px; top:50%; transform:translateY(-50%); border:none; cursor:pointer;
  display:flex; align-items:center; justify-content:center; width:36px; height:36px;
  color:var(--sub); background:transparent; padding:6px; border-radius:8px;
  transition:color 150ms, background-color 150ms, transform 150ms; }
.key-eye:active { transform:translateY(-50%) scale(.98); }
.key-eye svg { width:18px; height:18px; display:block; }
.key-eye .eye-off { display:none; }
.key-eye.revealed .eye-off { display:block; }
.key-eye.revealed .eye-open { display:none; }
.key-link { display:inline-block; margin-top:12px; font-weight:500; font-size:14px; color:var(--link); }
/* The stored key is never rendered, so this line is what tells the user a key
   already exists and that typing a new one replaces it. */
.key-state { margin-top:12px; font-size:14px; font-weight:400; color:var(--sub); min-height:20px; }
.key-remove { display:none; margin-top:12px; border:none; cursor:pointer; background:transparent;
  color:var(--sub); font-family:inherit; font-size:14px; font-weight:500; padding:6px 0;
  text-decoration:underline; }

/* save button */
.ww-save { border:none; cursor:pointer; width:100%; background:var(--accent);
  color:var(--accent-ink); border-radius:10px; padding:14px; font-weight:500; font-size:15px;
  transition:color 150ms, background-color 150ms, border-color 150ms, transform 150ms; }
.ww-save:active { transform:scale(.98); }

/* secondary button (model save) */
.ww-secondary { border:1px solid var(--hairline); cursor:pointer; width:100%; background:var(--raised);
  color:var(--ink); border-radius:10px; padding:14px; font-weight:500; font-size:15px;
  transition:color 150ms, background-color 150ms, border-color 150ms, transform 150ms; }
.ww-secondary:active { transform:scale(.98); }

/* model picker (search box + note rows inside the dropdown popup) */
/* .key-wrap reserves room on the right for the eye button; the model
   field has no such button, so .plain restores even padding. */
.key-wrap.plain input { padding-right:14px; }
.ww-search { width:100%; border:1px solid var(--hairline); background:var(--raised); color:var(--ink);
  font-family:inherit; font-size:15px; padding:12px 14px; border-radius:10px; margin:0 0 8px; }
input::placeholder, textarea::placeholder { color:var(--sub); opacity:1; }
.ww-note { padding:12px 14px; font-size:14px; font-weight:400; color:var(--sub); }
.ww-row .tag { flex:none; font-family:ui-monospace,monospace; font-size:12px; font-weight:400;
  color:var(--sub); }
.ww-save-sm { padding:14px; font-size:15px; margin-top:16px; }

/* dropdown selector */
.ww-drop { position:relative; }
.ww-sel { display:flex; align-items:center; justify-content:space-between; cursor:pointer; user-select:none;
  width:100%; text-align:left; transition:color 150ms, background-color 150ms, border-color 150ms, transform 150ms;
  border:1px solid var(--hairline); border-radius:10px; background:var(--raised); padding:14px; }
.ww-sel:active { transform:scale(.98); }
.ww-selv { font-weight:500; font-size:15px; color:var(--ink); display:flex; align-items:center; gap:10px; min-width:0; }
.ww-selv .val { overflow:hidden; text-overflow:ellipsis; white-space:nowrap; }
.ww-chev { transition:transform 150ms; color:var(--muted); flex:none; display:flex; align-items:center; }
.ww-chev svg { width:18px; height:18px; display:block; }
.ww-drop.open .ww-chev { transform:rotate(180deg); }
.ww-drop.open { z-index:50; }
.ww-pop { display:none; position:absolute; left:0; right:0; top:calc(100% + 8px); z-index:51;
  background:var(--surface); border:1px solid var(--hairline); border-radius:14px;
  box-shadow:0 16px 32px rgba(0,0,0,.5); padding:8px;
  animation:wwIn 300ms cubic-bezier(.22,1,.36,1) backwards; }
.ww-drop.open .ww-pop { display:block; }
/* The model list can be 60+ rows tall. Without a height cap the popup overflows
   the viewport and #ww-backdrop (position:fixed, z-index 40) swallows every tap
   below the fold, so rows would be visible but untappable. */
#model-rows { max-height:min(52vh,420px); overflow-y:auto; -webkit-overflow-scrolling:touch;
  overscroll-behavior:contain; }
.ww-row { display:flex; align-items:center; justify-content:space-between; gap:12px; width:100%; border:none;
  cursor:pointer; text-align:left; padding:12px 14px; min-height:44px; border-radius:8px; background:transparent;
  transition:background-color 150ms; }
.ww-row:active { background:var(--raised); }
.ww-row .name { display:flex; align-items:center; gap:12px; font-weight:500; font-size:14px; color:var(--ink); min-width:0; }
.ww-row .check { color:var(--muted); flex:none; display:flex; align-items:center; }
.ww-row .check svg { width:18px; height:18px; display:block; }
.ww-row .sub { display:block; font-family:ui-monospace,monospace; font-weight:400; font-size:12px; color:var(--sub); margin-top:2px; }
#ww-backdrop { display:none; position:fixed; inset:0; z-index:40; background:rgba(0,0,0,.55); }
#ww-backdrop.show { display:block; }

/* how-it-works specimen: the one rich moment */
.specimen { background:var(--surface); border:1px solid var(--hairline); border-radius:14px; padding:16px;
  font-family:ui-monospace,monospace; font-size:13px; line-height:22px; color:var(--ink);
  display:flex; flex-direction:column; gap:4px; }
.specimen .wrong { color:var(--sub); }
.specimen .cmd { color:var(--accent); }
.specimen .fixed { color:var(--positive); }

/* how-to steps */
.step { display:flex; align-items:flex-start; gap:12px; }
.step-num { font-family:ui-monospace,monospace; color:var(--muted); font-size:12px; line-height:22px;
  flex:none; width:16px; text-align:center; }
.step-txt { color:var(--ink); font-size:15px; line-height:22px; }
.step-txt code, .md-body code { font-family:ui-monospace,monospace; font-size:13px; background:var(--raised); color:var(--ink);
  padding:2px 6px; border-radius:6px; }

/* about page (rendered markdown) */
.md-body { color:var(--ink); font-size:15px; line-height:22px; }
.md-body h1 { font-size:28px; font-weight:600; line-height:1.15; margin:4px 0 8px; color:var(--ink); }
.md-body h2 { font-size:18px; font-weight:500; margin:24px 0 8px; padding-bottom:8px;
  border-bottom:1px solid var(--hairline); color:var(--ink); }
.md-body p { margin:12px 0; }
.md-body strong { color:var(--ink); font-weight:500; }
.md-body a { color:var(--link); font-weight:500; }
.md-body ul, .md-body ol { margin:10px 0; padding-left:20px; }
.md-body li { margin:6px 0; }
.md-body blockquote { margin:14px 0; padding:12px 16px; background:var(--surface); border-left:2px solid var(--accent);
  border-radius:0 10px 10px 0; color:var(--ink); }
.md-body blockquote p { margin:0; }
.md-body table { width:100%; border-collapse:collapse; margin:12px 0; font-size:13px; }
.md-body th { text-align:left; font-weight:500; padding:9px 10px; background:var(--surface); color:var(--ink); }
.md-body th:first-child { border-radius:10px 0 0 0; } .md-body th:last-child { border-radius:0 10px 0 0; }
.md-body td { padding:9px 10px; border-bottom:1px solid var(--hairline); color:var(--ink); }
.md-body td code { font-size:12px; }

/* toast */
#toast { position:fixed; bottom:32px; left:50%; transform:translateX(-50%); z-index:90; background:var(--raised);
  border:1px solid var(--hairline); color:var(--ink); font-size:14px; font-weight:500; padding:12px 16px; border-radius:10px;
  box-shadow:0 16px 32px rgba(0,0,0,.5); opacity:0; pointer-events:none; transition:opacity 150ms;
  max-width:85vw; text-align:center; }
#toast.show { opacity:1; }
</style>
</head>
<body>
<div id="app">
  <div class="hdr"><span class="caret" aria-hidden="true"></span><div><div class="hdr-name">WordWise</div><div class="hdr-sub">Fix and ask, in any app</div></div></div>

  <div class="tabs">
    <button id="nav-home" class="tab active" hx-get="/screens/home" hx-target="#main-container">Settings</button>
    <button id="nav-about" class="tab" hx-get="/screens/about" hx-target="#main-container">About</button>
  </div>

  <div id="main-container"></div>

  <div id="ww-backdrop" onclick="wwCloseDrops()"></div>
  <div id="toast"></div>
</div>

<script>
var WW_DEFAULT_MODEL = ${jsonStr(ModelId.DEFAULT)};

var wwScreenUrl = '/screens/home';

function wwGo(url) { htmx.ajax('GET', url, { target: '#main-container', swap: 'innerHTML' }); }

function wwToast(msg) {
  var t = document.getElementById('toast');
  t.textContent = msg;
  t.classList.add('show');
  clearTimeout(t._h);
  t._h = setTimeout(function () { t.classList.remove('show'); }, 2200);
}

/* ---- native bridge ----
 * Every secret read and every settings write goes through WwNative, which only
 * the app's own WebView can reach. The local server has no mutating routes, so
 * a hostile page or a co-resident app cannot read the key or change settings.
 * Mutating bridge methods return "" on success or a reason to show the user. */
function wwBridge() { return window.WwNative; }

function wwOpenAccessibility() {
  var b = wwBridge();
  if (b && b.openAccessibilitySettings) b.openAccessibilitySettings();
}

document.body.addEventListener('htmx:afterSwap', function (e) {
  if (!e.detail.target) return;
  if (e.detail.target.id === 'main-container') {
    var path = e.detail.pathInfo && (e.detail.pathInfo.finalRequestPath || e.detail.pathInfo.requestPath);
    if (path && path.indexOf('/screens/') === 0) wwScreenUrl = path;
    var about = wwScreenUrl.indexOf('/screens/about') === 0;
    document.getElementById('nav-home').classList.toggle('active', !about);
    document.getElementById('nav-about').classList.toggle('active', about);
    wwCloseDrops();
    window.scrollTo(0, 0);
    wwPoll();
    wwRefreshKeyState();
  }
});

/* ---- API key ----
 * The stored key is write-only: the server never renders it, so the field
 * always starts empty and shows whether one exists instead. */

/*
 * Two distinct states, because they mean opposite things to the user:
 *   - the screen loads with a key already present -> how to replace it
 *   - the user just saved one -> confirmation, not a prompt to do it again
 * Showing the replace hint immediately after a save reads as "your old key is
 * still here", which is exactly the wrong thing to say at that moment.
 */
var KEY_REPLACE_HINT = 'A key is saved. Paste a new one to replace it.';
var KEY_SAVED_NOTE = 'Key saved';

function wwSetKeyNote(text) {
  var note = document.getElementById('key-state');
  if (note) note.textContent = text;
}

function wwKeyButtonLabel() {
  var b = wwBridge();
  return (b && b.hasApiKey && b.hasApiKey()) ? 'Replace key' : 'Save key';
}

/*
 * `note` overrides the default hint. Callers that just wrote the key pass
 * KEY_SAVED_NOTE, because the default hint would immediately contradict them.
 */
function wwRefreshKeyState(note) {
  var btn = document.getElementById('save-btn');
  var b = wwBridge();
  var has = !!(b && b.hasApiKey && b.hasApiKey());
  wwSetKeyNote(note !== undefined ? note : (has ? KEY_REPLACE_HINT : ''));
  if (btn) {
    /* Cancel a pending "Saved" reset first: its timeout would otherwise
       write a stale label over the correct one (see wwSavedFeedback). */
    clearTimeout(btn._h);
    btn.textContent = wwKeyButtonLabel();
  }
  var rm = document.getElementById('key-remove');
  if (rm) rm.style.display = has ? 'inline-block' : 'none';
}

/*
 * The key is write-only, so there is no way to read it back — which also means
 * the user needs an explicit way to delete it. Previously clearing app data was
 * the only option.
 */
function wwRemoveKey() {
  var b = wwBridge();
  if (!b || !b.clearApiKey) return;
  if (!window.confirm('Remove the stored OpenRouter API key?\n\nWordWise will stop working until you add one again.')) return;
  var err = b.clearApiKey();
  if (err) { wwToast(err); return; }
  wwSetKeyNote('');
  wwToast('API key removed');
  wwRefreshKeyState();
}

function wwSaveKey() {
  var input = document.getElementById('key-input');
  var b = wwBridge();
  if (!input || !b || !b.saveApiKey) { wwToast('Unavailable'); return; }
  var err = b.saveApiKey(input.value);
  if (err) { wwToast(err); return; }
  input.value = '';
  input.type = 'password';
  var eye = document.querySelector('.key-eye');
  if (eye) {
    eye.classList.remove('revealed');
    eye.setAttribute('aria-pressed', 'false');
    eye.setAttribute('aria-label', 'Show API key');
  }
  /* The note must be passed in, not set first: wwRefreshKeyState writes the
     note itself and would overwrite it with the "already saved, replace it"
     hint — the exact message that prompted this change. */
  wwRefreshKeyState(KEY_SAVED_NOTE);
  wwSavedFeedback('save-btn', 'Key saved', wwKeyButtonLabel);
}

/*
 * Shared "Saved" button feedback for the bridge-driven forms.
 * `resetLabel` may be a function, which is then evaluated when the timer
 * fires rather than now: the key button's label depends on whether a key
 * exists, and that can change inside the 1700ms window (save, then remove).
 */
function wwSavedFeedback(btnId, toastMsg, resetLabel) {
  var b = document.getElementById(btnId);
  wwToast(toastMsg);
  if (!b) return;
  b.textContent = 'Saved';
  b.classList.add('saved');
  clearTimeout(b._h);
  b._h = setTimeout(function () {
    b.textContent = typeof resetLabel === 'function' ? resetLabel() : resetLabel;
    b.classList.remove('saved');
  }, 1700);
}

/* Derived from live state rather than a fixed string: the key button reads
   REPLACE once a key exists, so hardcoding the reset label would put it out of
   sync with the note 1.7s after a successful save. See wwKeyButtonLabel above. */

function wwSaveModel() {
  var input = document.getElementById('model-input');
  var b = wwBridge();
  if (!input || !b || !b.setModel) { wwToast('Unavailable'); return; }
  var err = b.setModel(input.value);
  if (err) { wwToast(err); return; }
  wwSetModelField(b.getModel ? b.getModel() : input.value);
  wwSavedFeedback('model-save', 'Model saved', 'Save model');
}

document.body.addEventListener('htmx:load', function () {
  wwSetModelField(wwBridge() && wwBridge().getModel ? wwBridge().getModel() : WW_DEFAULT_MODEL);
});

/* ---- live accessibility-service status poller ---- */
function wwApplyStatus(s) {
  var dot = document.getElementById('status-dot');
  if (!dot) return;
  dot.classList.toggle('on', !!s.enabled);
  document.getElementById('status-label').textContent = s.enabled ? 'Service active' : 'Service paused';
  document.getElementById('status-btn').textContent = s.enabled ? 'Manage' : 'Enable';
}
function wwPoll() {
  fetch('/api/status').then(function (r) { return r.json(); }).then(wwApplyStatus).catch(function () {});
}
setInterval(wwPoll, 2000);

/* ---- API key show/hide toggle ---- */
function wwToggleKey(btn) {
  var i = document.getElementById('key-input');
  if (!i || !btn) return;
  var show = i.type === 'password';
  i.type = show ? 'text' : 'password';
  btn.classList.toggle('revealed', show);
  btn.setAttribute('aria-pressed', show ? 'true' : 'false');
  btn.setAttribute('aria-label', show ? 'Hide API key' : 'Show API key');
}

/* ---- model picker ---- */
/* Free models first, then alphabetical — most users want the free router. */
var WW_MODELS = [];
var WW_MODELS_LOADING = false;

/* Must be a consistent comparator: never returning 0 on a tie makes
   cmp(a,b) != -cmp(b,a), which can throw "comparison function violates general
   sorting algorithm" on the ~150-row catalog. Ties are common because
   ModelCatalog falls back to the id when a model has no name. */
function wwSortModels(a, b) {
  if (a.free !== b.free) return a.free ? -1 : 1;
  var na = a.name.toLowerCase(), nb = b.name.toLowerCase();
  if (na !== nb) return na < nb ? -1 : 1;
  return a.id < b.id ? -1 : (a.id > b.id ? 1 : 0);
}

/* WW_DEFAULT_MODEL is emitted by the server from ModelId.DEFAULT. */
function wwModelLabel(id) {
  return id === WW_DEFAULT_MODEL ? id + ' — Free Models Router' : id;
}

/* Keeps the dropdown label and checkmarks in step with the paste field. */
function wwSetModelField(id) {
  var i = document.getElementById('model-input');
  if (i) i.value = id;
  var l = document.getElementById('model-label');
  if (l) l.textContent = wwModelLabel(id);
  document.querySelectorAll('#model-rows .ww-row').forEach(function (row) {
    var c = row.querySelector('.check');
    if (c) c.style.visibility = row.getAttribute('data-id') === id ? 'visible' : 'hidden';
  });
}

function wwNote(text) {
  var d = document.createElement('div');
  d.className = 'ww-note';
  d.textContent = text;
  return d;
}

function wwLoadModels() {
  var rows = document.getElementById('model-rows');
  if (!rows) return;
  /* An htmx re-swap of #main-container replaces #model-rows with fresh
     "Loading…" markup, so a warm cache still has to re-render. Only skip the
     network call, never the render. */
  if (WW_MODELS.length) { wwFilterModels(); return; }
  if (WW_MODELS_LOADING) return;
  WW_MODELS_LOADING = true;

  rows.textContent = '';
  rows.appendChild(wwNote('Loading models…'));

  fetch('/api/models').then(function (r) {
    if (!r.ok) throw new Error('HTTP ' + r.status);
    return r.json();
  }).then(function (data) {
    WW_MODELS_LOADING = false;
    if (!Array.isArray(data)) throw new Error('unexpected payload');
    WW_MODELS = data.filter(function (m) {
      return m && typeof m.id === 'string' && typeof m.name === 'string';
    }).sort(wwSortModels);
    wwFilterModels();
  }).catch(function () {
    WW_MODELS_LOADING = false;
    /* Re-query: the user may have navigated to About while this was in
       flight, which detaches the node we captured. */
    var live = document.getElementById('model-rows');
    if (!live) return;
    live.textContent = '';
    live.appendChild(wwNote('Could not load models — paste an ID below'));
  });
}

/*
 * Rows are built with createElement/textContent, never innerHTML. Model names
 * come from a third-party catalog and are untrusted; textContent makes that
 * data structurally incapable of becoming markup.
 */
function wwFilterModels() {
  var rows = document.getElementById('model-rows');
  if (!rows || !WW_MODELS.length) return;
  var search = document.getElementById('model-search');
  var input = document.getElementById('model-input');
  var q = ((search && search.value) || '').trim().toLowerCase();
  var current = (input && input.value) || '';

  var frag = document.createDocumentFragment();
  var shown = 0;

  for (var i = 0; i < WW_MODELS.length && shown < 60; i++) {
    var m = WW_MODELS[i];
    if (q && m.name.toLowerCase().indexOf(q) === -1 && m.id.toLowerCase().indexOf(q) === -1) continue;

    var b = document.createElement('button');
    b.type = 'button';
    b.className = 'ww-row';
    b.setAttribute('data-id', m.id);
    b.addEventListener('click', wwChooseModel);

    var name = document.createElement('span');
    name.className = 'name';
    var val = document.createElement('span');
    val.className = 'val';
    val.textContent = m.name;
    name.appendChild(val);
    b.appendChild(name);

    /* The id disambiguates models that share a display name, and the context
       length is the main practical difference between candidates. */
    var sub = document.createElement('span');
    sub.className = 'sub';
    sub.textContent = (m.ctx ? Math.round(m.ctx / 1024) + 'k ctx · ' : '') + m.id;
    name.appendChild(sub);

    if (m.free === true) {
      var tag = document.createElement('span');
      tag.className = 'tag';
      tag.textContent = 'FREE';
      b.appendChild(tag);
    }

    var c = document.createElement('span');
    c.className = 'check';
    var svgNs = 'http://www.w3.org/2000/svg';
    var svg = document.createElementNS
      ? document.createElementNS(svgNs, 'svg') : document.createElement('svg');
    svg.setAttribute('viewBox', '0 0 24 24');
    svg.setAttribute('width', '18');
    svg.setAttribute('height', '18');
    svg.setAttribute('fill', 'none');
    svg.setAttribute('stroke', 'currentColor');
    svg.setAttribute('stroke-width', '1.5');
    svg.setAttribute('stroke-linecap', 'round');
    svg.setAttribute('stroke-linejoin', 'round');
    svg.setAttribute('aria-hidden', 'true');
    var checkPath = document.createElementNS
      ? document.createElementNS(svgNs, 'path') : document.createElement('path');
    checkPath.setAttribute('d', 'M20 6 9 17l-5-5');
    svg.appendChild(checkPath);
    c.appendChild(svg);
    c.style.visibility = m.id === current ? 'visible' : 'hidden';
    b.appendChild(c);

    frag.appendChild(b);
    shown++;
  }

  rows.textContent = '';
  if (shown === 0) {
    rows.appendChild(wwNote(q ? 'No models match' : 'Could not load models — paste an ID below'));
  } else {
    rows.appendChild(frag);
  }
  var empty = document.getElementById('model-empty');
  if (empty) empty.style.display = (q && shown === 0) ? 'block' : 'none';
}

function wwChooseModel(ev) {
  wwSetModelField(ev.currentTarget.getAttribute('data-id'));
  wwCloseDrops();
  wwToast('Model selected — tap Save model to apply');
}

/* ---- dropdowns ---- */
function wwToggleDrop(id) {
  var d = document.getElementById(id);
  var open = d.classList.contains('open');
  wwCloseDrops();
  if (!open) {
    d.classList.add('open');
    document.getElementById('ww-backdrop').classList.add('show');
    /* Lazy-load the catalog on first open so leaving the picker untouched
       never spends an OpenRouter request. */
    if (id === 'model-drop') {
      var s = document.getElementById('model-search');
      if (s) s.value = '';
      wwLoadModels();
    }
  }
}
function wwCloseDrops() {
  document.querySelectorAll('.ww-drop.open').forEach(function (d) { d.classList.remove('open'); });
  document.getElementById('ww-backdrop').classList.remove('show');
}

document.addEventListener('DOMContentLoaded', function () {
  wwGo('/screens/home');
  wwPoll();
});

/* back-button support: Android calls wwBack() */
function wwBack() {
  if (document.querySelector('.ww-drop.open')) { wwCloseDrops(); return 'handled'; }
  if (wwScreenUrl !== '/screens/home') { wwGo('/screens/home'); return 'handled'; }
  return 'exit';
}
</script>
</body>
</html>"""
    }
}
