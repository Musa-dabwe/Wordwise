// Copyright 2026 Fackson Mutetesha (Musa-dabwe)
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0

package com.musa.wordwise.server

import com.musa.wordwise.network.ModelId

/** Server-rendered htmx screens in the WordWise Ink design system. */
object Views {

    // ---------------- settings (home) ----------------

    /**
     * Settings screen.
     *
     * Takes no secret as a parameter, on purpose: whatever this returns is
     * readable by any app on the device, because the Ktor port is a shared
     * loopback socket. Account state reaches the page as booleans and non-secret
     * values only; the API key is write-only and lives behind the WebView bridge.
     */
    fun homeScreen(serviceEnabled: Boolean, currentModel: String): String {
        return """
        <div class="screen" data-screen="home" style="display:flex; flex-direction:column; gap:32px;">

          <div class="status">
            <div class="status-left">
              <div id="status-dot" class="status-dot${if (serviceEnabled) " on" else ""}"></div>
              <div id="status-label" class="status-label">${if (serviceEnabled) "Service active" else "Service paused"}</div>
            </div>
            <button id="status-btn" class="status-btn" onclick="wwOpenAccessibility()">${if (serviceEnabled) "Manage" else "Enable"}</button>
          </div>

          <div>
            <div class="ww-lab" style="margin-bottom:12px;">API key</div>
            <div class="key-wrap">
              <input id="key-input" type="password" placeholder="OpenRouter API key" autocomplete="off" autocapitalize="off" spellcheck="false">
              <button type="button" class="key-eye" onclick="wwToggleKey(this)" aria-label="Show API key" aria-pressed="false"><svg class="eye-open" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0"/><circle cx="12" cy="12" r="3"/></svg><svg class="eye-off" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.8 10.8 0 0 1-1.444 2.49"/><path d="M14.084 14.158a3 3 0 0 1-4.242-4.242"/><path d="M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143"/><path d="m2 2 20 20"/></svg></button>
            </div>
            <div id="key-state" class="key-state"></div>
            <a class="key-link" href="https://openrouter.ai/keys" target="_blank">Get a free key</a>
            <button id="save-btn" type="button" class="ww-save" style="margin-top:16px;" onclick="wwSaveKey()">Save key</button>
            <button id="key-remove" type="button" class="key-remove" style="display:none;" onclick="wwRemoveKey()">Remove saved key</button>
          </div>

          <div>
            <div class="ww-lab" style="margin-bottom:12px;">Model</div>
            ${modelPicker(currentModel)}
          </div>

          <div>
            <div class="ww-lab" style="margin-bottom:12px;">How it works</div>
            <div style="display:flex; flex-direction:column; gap:16px;">
              <div class="specimen" aria-label="Example correction">
                <div><span class="wrong">Their going too the store</span> <span class="cmd">?fix</span></div>
                <div><span class="fixed">They're</span> going <span class="fixed">to</span> the store.</div>
              </div>
              <div class="step"><div class="step-num">1</div><div class="step-txt">Type in any app.</div></div>
              <div class="step"><div class="step-num">2</div><div class="step-txt">Add <code>?fix</code> to correct, <code>?ask</code> to ask.</div></div>
              <div class="step"><div class="step-num">3</div><div class="step-txt">WordWise replaces the text in place.</div></div>
            </div>
          </div>
        </div>"""
    }

    /**
     * Model dropdown + paste field.
     *
     * Neither control writes anything by itself: picking a row or typing a path
     * only fills the field, and the single Save model submit persists it. That
     * keeps one code path for the user's intent, so a half-finished edit is
     * never silently applied, and makes the paste field the authoritative value.
     */
    private fun modelPicker(currentModel: String): String {
        return """
        <div id="model-card">
          <div id="model-drop" class="ww-drop">
            <button type="button" class="ww-sel" onclick="wwToggleDrop('model-drop')">
              <span class="ww-selv"><span id="model-label" class="val">${esc(labelFor(currentModel))}</span></span>
              <span class="ww-chev"><svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg></span>
            </button>
            <div class="ww-pop">
              <input id="model-search" class="ww-search" type="text" placeholder="Search models" autocomplete="off"
                     autocapitalize="off" spellcheck="false" oninput="wwFilterModels()">
              <div id="model-rows">
                <div class="ww-note">Loading models…</div>
              </div>
              <div class="ww-note" id="model-empty" style="display:none;">No models match. Paste an ID below instead.</div>
            </div>
          </div>

          <div style="margin-top:12px;">
            <div class="key-wrap plain">
              <input id="model-input" type="text" placeholder="vendor/model"
                     autocomplete="off" autocapitalize="off" spellcheck="false" oninput="wwSetModelField(this.value)">
            </div>
            <a class="key-link" href="https://openrouter.ai/models" target="_blank">Browse models</a>
            <button id="model-save" type="button" class="ww-secondary ww-save-sm" onclick="wwSaveModel()">Save model</button>
          </div>
        </div>"""
    }

    /** Dropdown label for a model ID, with the free router spelled out. */
    private fun labelFor(modelId: String): String =
        if (modelId == ModelId.DEFAULT) "$modelId — Free Models Router" else modelId

    // ---------------- about ----------------

    fun aboutScreen(): String {
        return """
        <div class="screen" data-screen="about">
          <div class="md-body">
            <h1>WordWise</h1>
            <p><strong>System-wide grammar assistant and AI helper for Android.</strong> Type <code>?fix</code> to correct grammar or <code>?ask</code> to ask AI anything, right from any app, no copy-paste needed.</p>

            <h2>Commands</h2>
            <ul>
              <li><code>?fix</code> - Correct grammar, spelling, and style in-place.</li>
              <li><code>?ask</code> - Ask AI anything about your text and get a response.</li>
            </ul>

            <h2>Choosing a Model</h2>
            <p>WordWise runs on <strong>OpenRouter</strong>. By default it uses the free models router, so it costs nothing. To pick a different model, open <strong>Settings</strong> and either choose one from the searchable list or paste a model path such as <code>anthropic/claude-3.5-sonnet</code> into the <strong>AI MODEL</strong> field.</p>
            <p>Paid models use your OpenRouter account's own billing. If a model needs a subscription or is otherwise unavailable to your account, OpenRouter returns an error and WordWise leaves your text untouched.</p>

            <h2>How it works</h2>
            <p>WordWise runs as an Android <strong>Accessibility Service</strong>. When you type a command after your text, it:</p>
            <ol>
              <li>Reads the surrounding text from the input field.</li>
              <li>Sends it to your chosen <strong>OpenRouter</strong> model with the appropriate prompt.</li>
              <li>Replaces the text in place, instantly, in any app.</li>
            </ol>
            <p>Password fields are always skipped.</p>

            <h2>Tech Stack</h2>
            <ul>
              <li><strong>Frontend</strong> - <code>htmx</code> with server-rendered HTML, running in a native Android WebView.</li>
              <li><strong>Backend</strong> - embedded <strong>Ktor</strong> (CIO) server on-device, bound to localhost.</li>
              <li><strong>Language</strong> - <strong>Kotlin</strong>, front to back: the UI screens are rendered by the same Kotlin process that runs the accessibility service.</li>
              <li><strong>AI</strong> - <strong>OpenRouter</strong> API with your own key.</li>
            </ul>

            <h2>Security &amp; Privacy</h2>
            <ul>
              <li><strong>Key at rest</strong> - your OpenRouter key is stored with <code>EncryptedSharedPreferences</code> (AES-256-GCM / AES-256-SIV), using a key that never leaves the device keystore.</li>
              <li><strong>Key is write-only</strong> - the key is never rendered back into this page, and there is no way to read it out of the app. Once saved, the settings screen only tells you that a key exists.</li>
              <li><strong>No local write surface</strong> - the on-device server only serves display pages. Reading your key and saving the key, model or theme all happen inside the app, not over the local network socket.</li>
              <li><strong>In transit</strong> - text and key are sent only to <code>openrouter.ai</code> over TLS; cleartext traffic is blocked everywhere else.</li>
              <li><strong>No retention</strong> - text lives in memory only for the request. Never logged, cached, or stored.</li>
              <li><strong>Sensitive fields</strong> - password and web-password inputs are never read.</li>
              <li><strong>Backups excluded</strong> - the encrypted key store never leaves the device.</li>
            </ul>
            <blockquote><p>WordWise does <strong>not</strong> protect against a rooted device or other malicious accessibility services.</p></blockquote>

            <h2>License</h2>
            <p>Licensed under the <strong>Apache License 2.0</strong>.</p>
            <p>Copyright © 2026 Fackson Mutetesha. Distributed on an "AS IS" basis, without warranties of any kind.</p>

            <h2>Developer</h2>
            <p>Built by <strong>Fackson Mutetesha</strong>.</p>
            <p>GitHub: <a href="https://github.com/Musa-dabwe">@Musa-dabwe</a></p>
          </div>
        </div>"""
    }
}
