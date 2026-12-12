// Extracts the inline <script> from Shell.kt (stubbing the Kotlin
// interpolations), syntax-checks it with `node --check`, evals it under the
// harness DOM, and asserts the shipped key-state/model behaviors.
'use strict';

const test = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');
const os = require('node:os');
const { execFileSync } = require('node:child_process');

const { install, makeBridge } = require('./harness.js');

function findShellKt() {
  const candidates = [
    path.resolve(process.cwd(), 'src/main/kotlin/com/musa/wordwise/server/Shell.kt'),
    path.resolve(__dirname, '../../main/kotlin/com/musa/wordwise/server/Shell.kt'),
  ];
  for (const c of candidates) if (fs.existsSync(c)) return c;
  throw new Error('Shell.kt not found; cwd=' + process.cwd());
}

// Same extraction the repo history did by hand, now codified.
function extractShellJs() {
  const src = fs.readFileSync(findShellKt(), 'utf8');
  const m = src.match(/return """([\s\S]*?)"""/);
  assert.ok(m, 'raw string body not found in Shell.kt');
  const raw = m[1]
    .split('${jsonStr(ModelId.DEFAULT)}').join('"openrouter/free"');
  const sm = raw.match(/<script>([\s\S]*?)<\/script>/);
  assert.ok(sm, 'inline <script> block not found');
  return sm[1];
}

const JS = extractShellJs();

// Fake timers for the whole file: several behaviors (wwSavedFeedback's 1700ms
// reset, wwToast) race a setTimeout, and tests tick explicitly. Enabling once
// avoids per-test enable/restore bookkeeping.
const { mock } = require('node:test');
mock.timers.enable({ apis: ['setTimeout'] });

// node --check must pass, or every later failure would be a syntax error.
test('extracted script parses (node --check)', () => {
  const tmp = path.join(fs.mkdtempSync(path.join(os.tmpdir(), 'wwjs-')), 'shell.js');
  fs.writeFileSync(tmp, JS);
  execFileSync(process.execPath, ['--check', tmp]); // throws on syntax error
});

let ctx;
function loadScript(bridge) {
  ctx = install();
  globalThis.WwNative = bridge; // harness aliases window === globalThis
  (0, eval)(JS); // indirect eval: vars/functions land on globalThis, like a <script>
  return ctx;
}

const SAVED = 'Key saved';
const REPLACE_HINT = 'A key is saved. Paste a new one to replace it.';
const $ = id => ctx.document.getElementById(id);

// ---------- key state machine ----------

test('1 fresh screen with no key: empty note, Save key button, remove hidden', () => {
  const bridge = makeBridge();
  loadScript(bridge);
  wwRefreshKeyState();
  assert.strictEqual($('key-state').textContent, '');
  assert.strictEqual($('save-btn').textContent, 'Save key');
  assert.strictEqual($('key-remove').style.display, 'none');
});

test('2 BUG: save with no prior key shows SAVED note, not the replace hint', () => {
  const bridge = makeBridge();
  loadScript(bridge);
  $('key-input').value = 'sk-test';
  wwSaveKey();
  // Shipped bug: wwRefreshKeyState() overwrote the confirmation with
  // KEY_REPLACE_HINT, reading as "your old key is still here".
  assert.strictEqual($('key-state').textContent, SAVED);
  assert.notStrictEqual($('key-state').textContent, REPLACE_HINT);
  assert.strictEqual($('save-btn').textContent, 'Saved');
  assert.strictEqual($('toast').textContent, 'Key saved');
});

test('3 save with existing key: SAVED note, button becomes Replace key after 1700ms', () => {
  const bridge = makeBridge();
  bridge.hasKey = true;
  loadScript(bridge);
  $('key-input').value = 'sk-new';
  wwSaveKey();
  assert.strictEqual($('key-state').textContent, SAVED);
  mock.timers.tick(1700);
  assert.strictEqual($('save-btn').textContent, 'Replace key');
  assert.strictEqual($('key-remove').style.display, 'inline-block');
});

test('4 remove confirmed: clearApiKey called, state reset', () => {
  const bridge = makeBridge();
  bridge.hasKey = true;
  loadScript(bridge);
  wwRefreshKeyState();
  globalThis.__confirmAnswer = true;
  wwRemoveKey();
  assert.strictEqual(bridge.clearApiKeyCalls, 1);
  assert.strictEqual($('key-state').textContent, '');
  assert.strictEqual($('save-btn').textContent, 'Save key');
  assert.strictEqual($('key-remove').style.display, 'none');
});

test('5 remove declined: clearApiKey NOT called, state unchanged', () => {
  const bridge = makeBridge();
  bridge.hasKey = true;
  loadScript(bridge);
  wwRefreshKeyState();
  globalThis.__confirmAnswer = false;
  wwRemoveKey();
  assert.strictEqual(bridge.clearApiKeyCalls, 0);
  assert.strictEqual($('key-state').textContent, REPLACE_HINT);
  assert.strictEqual($('save-btn').textContent, 'Replace key');
  assert.strictEqual($('key-remove').style.display, 'inline-block');
  globalThis.__confirmAnswer = true;
});

test('6 BUG: save then remove inside 1700ms window leaves correct final label', () => {
  const bridge = makeBridge();
  loadScript(bridge);
  $('key-input').value = 'sk-x';
  wwSaveKey();            // arms the 1700ms "Saved" reset timer
  globalThis.__confirmAnswer = true;
  wwRemoveKey();          // must clear that timer / re-render
  mock.timers.tick(1700); // any stale timer would now clobber the label
  assert.strictEqual(bridge.clearApiKeyCalls, 1);
  assert.strictEqual($('save-btn').textContent, 'Save key'); // not stale Replace key
  assert.strictEqual($('key-state').textContent, '');
});

test('7 failed save shows error toast, note and button unchanged', () => {
  const bridge = makeBridge({ saveErr: 'invalid key' });
  loadScript(bridge);
  wwRefreshKeyState();
  $('key-input').value = 'sk-bad';
  wwSaveKey();
  assert.strictEqual($('toast').textContent, 'invalid key');
  assert.strictEqual($('key-state').textContent, '');
  assert.strictEqual($('save-btn').textContent, 'Save key');
  assert.strictEqual(bridge.hasKey, false);
});

test('8 missing bridge: every function degrades without throwing', () => {
  loadScript(undefined);
  delete globalThis.WwNative;
  const fns = [
    () => wwRefreshKeyState(), () => wwSaveKey(), () => wwRemoveKey(),
    () => wwKeyButtonLabel(), () => wwPoll(),
    () => wwOpenAccessibility(), () => wwBack(), () => wwCloseDrops(),
    () => wwGo('/screens/home'),
  ];
  for (const fn of fns) assert.doesNotThrow(fn);
  assert.strictEqual(wwKeyButtonLabel(), 'Save key');
});

// ---------- model picker ----------

test('9 wwSortModels is a consistent comparator (shipped ~150-row throw)', () => {
  loadScript(makeBridge());
  const rows = [];
  for (let i = 0; i < 40; i++) {
    rows.push({ id: 'm' + i, name: 'dup', free: i % 3 === 0 });
    rows.push({ id: 'x' + i, name: 'Model ' + i, free: i % 2 === 0 });
  }
  for (const a of rows) for (const b of rows) {
    assert.ok(wwSortModels(a, b) === -wwSortModels(b, a) ||
              (wwSortModels(a, b) === 0 && wwSortModels(b, a) === 0),
      `cmp(a,b)!==-cmp(b,a) for ${JSON.stringify(a)} / ${JSON.stringify(b)}`);
  }
  assert.doesNotThrow(() => rows.slice().sort(wwSortModels));
  const sorted = rows.slice().sort(wwSortModels);
  assert.ok(sorted.every((m, i, arr) => i === 0 || wwSortModels(arr[i - 1], m) <= 0));
  const firstPaid = sorted.findIndex(m => !m.free);
  assert.ok(sorted.slice(0, Math.max(firstPaid, 0)).every(m => m.free), 'free models first');
});

test('10 wwFilterModels caps at 60 rows and shows empty note', () => {
  loadScript(makeBridge());
  globalThis.WW_MODELS = [];
  for (let i = 0; i < 100; i++) globalThis.WW_MODELS.push({ id: 'id' + i, name: 'Model ' + i, free: false });
  $('model-search').value = '';
  $('model-input').value = '';
  wwFilterModels();
  const rows = $('model-rows').querySelectorAll('.ww-row');
  assert.strictEqual(rows.length, 60);
  $('model-search').value = 'zz-no-match';
  wwFilterModels();
  assert.strictEqual($('model-rows').querySelectorAll('.ww-row').length, 0);
  assert.strictEqual($('model-rows').textContent, 'No models match');
  assert.strictEqual($('model-empty').style.display, 'block');
});

test('11 XSS: hostile catalog name never becomes an element or executes', () => {
  loadScript(makeBridge());
  globalThis.WW_MODELS = [{ id: 'evil', name: '<img src=x onerror=alert(1)>', free: false }];
  $('model-search').value = '';
  wwFilterModels();
  const rows = $('model-rows');
  assert.strictEqual(rows.querySelectorAll('img').length, 0, 'hostile name became markup');
  assert.deepStrictEqual(ctx.alerts, [], 'onerror executed');
  // the name must appear as inert text only
  assert.ok(rows.textContent.indexOf('<img src=x onerror=alert(1)>') !== -1);
  // and nothing anywhere used innerHTML
  assert.deepStrictEqual(ctx.getInnerHTMLWrites(), []);
});

test('12 wwSetModelField syncs label field and checkmarks', () => {
  loadScript(makeBridge());
  const rowsEl = $('model-rows');
  rowsEl.textContent = '';
  for (const id of ['a/b', 'openrouter/free']) {
    const b = ctx.document.createElement('button');
    b.className = 'ww-row';
    b.setAttribute('data-id', id);
    const c = ctx.document.createElement('span');
    c.className = 'check';
    b.appendChild(c);
    rowsEl.appendChild(b);
  }
  wwSetModelField('openrouter/free');
  assert.strictEqual($('model-input').value, 'openrouter/free');
  assert.strictEqual($('model-label').textContent, 'openrouter/free — Free Models Router');
  const checks = rowsEl.querySelectorAll('.ww-row').map(r => r.querySelector('.check').style.visibility);
  assert.deepStrictEqual(checks, ['hidden', 'visible']);
  wwSetModelField('a/b');
  const checks2 = rowsEl.querySelectorAll('.ww-row').map(r => r.querySelector('.check').style.visibility);
  assert.deepStrictEqual(checks2, ['visible', 'hidden']);
  assert.strictEqual($('model-label').textContent, 'a/b');
});

// ---------- status ----------

test('14 wwApplyStatus handles {enabled} shape (no hasKey anymore)', () => {
  loadScript(makeBridge());
  wwApplyStatus({ enabled: true });
  assert.ok($('status-dot').classList.contains('on'));
  assert.strictEqual($('status-label').textContent, 'Service active');
  assert.strictEqual($('status-btn').textContent, 'Manage');
  wwApplyStatus({ enabled: false });
  assert.ok(!$('status-dot').classList.contains('on'));
  assert.strictEqual($('status-label').textContent, 'Service paused');
  assert.strictEqual($('status-btn').textContent, 'Enable');
});

// ---------- API key eye toggle ----------

test('15 wwToggleKey toggles the revealed class and aria, never button text', () => {
  loadScript(makeBridge());
  const eye = ctx.document.querySelector('.key-eye');
  const input = $('key-input');
  input.type = 'password';
  wwToggleKey(eye);
  assert.strictEqual(input.type, 'text');
  assert.ok(eye.classList.contains('revealed'));
  assert.strictEqual(eye.getAttribute('aria-pressed'), 'true');
  assert.strictEqual(eye.getAttribute('aria-label'), 'Hide API key');
  assert.strictEqual(eye.textContent, '');
  wwToggleKey(eye);
  assert.strictEqual(input.type, 'password');
  assert.ok(!eye.classList.contains('revealed'));
  assert.strictEqual(eye.getAttribute('aria-pressed'), 'false');
  assert.strictEqual(eye.getAttribute('aria-label'), 'Show API key');
  assert.strictEqual(eye.textContent, '');
  // Saving resets the reveal through the class, not textContent.
  wwToggleKey(eye);
  $('key-input').value = 'sk-test';
  wwSaveKey();
  assert.strictEqual($('key-input').type, 'password');
  assert.ok(!eye.classList.contains('revealed'));
  assert.strictEqual(eye.getAttribute('aria-pressed'), 'false');
  assert.strictEqual(eye.getAttribute('aria-label'), 'Show API key');
});

test('16 wwChooseModel toast uses sentence-case Save model copy', () => {
  loadScript(makeBridge());
  const b = ctx.document.createElement('button');
  b.setAttribute('data-id', 'a/b');
  wwChooseModel({ currentTarget: b });
  assert.strictEqual($('model-input').value, 'a/b');
  assert.strictEqual($('toast').textContent, 'Model selected — tap Save model to apply');
});

test('17 rendered model row check contains an svg child', () => {
  loadScript(makeBridge());
  globalThis.WW_MODELS = [{ id: 'openrouter/free', name: 'Free Models Router', free: true }];
  $('model-search').value = '';
  $('model-input').value = 'openrouter/free';
  wwFilterModels();
  const row = $('model-rows').querySelector('.ww-row');
  assert.ok(row, 'a model row must be rendered');
  const check = row.querySelector('.check');
  assert.ok(check, 'the model row must have a check element');
  assert.ok(check.querySelector('svg') !== null, 'the check element must contain an svg child');
});
