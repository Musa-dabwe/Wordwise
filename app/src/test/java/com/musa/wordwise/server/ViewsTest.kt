package com.musa.wordwise.server

import com.musa.wordwise.network.ModelId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Regression guards for the server-rendered screens in [Views].
 *
 * The key-leak vulnerability these guard: `homeScreen` used to take the
 * OpenRouter API key as a parameter and render it into the HTML
 * (`value="${esc(key)}"`). The Ktor port is a shared loopback socket, so any
 * installed app could read that HTML and steal the key. The key is now
 * write-only: it is not a parameter at all, the input renders empty, and its
 * state is supplied client-side through the WebView bridge. Every part of that
 * property is locked down here.
 */
class ViewsTest {

    /** The shipped client-side script, as the WebView actually receives it. */
    private val script: String get() = Shell.page()

    // ---- 1. the key is not a parameter, and no key material is rendered ----

    /**
     * Vulnerability: the key used to be a `homeScreen` parameter rendered into
     * the HTML, readable by any app on the shared loopback namespace. The
     * signature must stay (boolean, String) — no Context, no key.
     */
    @Test
    fun `homeScreen signature takes no key parameter`() {
        val methods = Views::class.java.methods.filter { it.name == "homeScreen" }
        assertEquals("homeScreen must be uniquely defined", 1, methods.size)
        val params = methods.single().parameters
        assertEquals(2, params.size)
        assertEquals(Boolean::class.javaPrimitiveType, params[0].type)
        assertEquals(String::class.java, params[1].type)
    }

    /**
     * Vulnerability: no OpenRouter key material (`sk-or-...`) may appear anywhere
     * in the rendered settings screen, whatever the inputs.
     */
    @Test
    fun `home screen renders no api key material`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        assertFalse("key material must never reach the HTML", html.contains("sk-or-"))
        assertFalse("no value attribute may carry a key", html.contains("value=\"sk-"))
    }

    // ---- 2. the key input renders empty ----

    /**
     * The key input must render with no `value` attribute at all: the field
     * always starts empty and the stored key is never rendered back.
     */
    @Test
    fun `key input renders empty`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        val tag = Regex("""<input id="key-input"[^>]*>""").find(html)
            if (tag == null) {
                fail("key-input element missing")
                return
            }
        assertFalse("key input must not carry a value", tag.value.contains("value="))
        assertTrue("key input must stay a password field", tag.value.contains("type=\"password\""))
    }

    // ---- 3. the key-state note renders empty ----

    /**
     * `#key-state` must render empty; its text is supplied client-side by
     * `wwRefreshKeyState()` through the WebView bridge, never by the server.
     */
    @Test
    fun `key-state note renders empty and is filled client-side`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        assertTrue(
            "key-state must render as an empty element",
            Regex("""<div id="key-state"[^>]*></div>""").containsMatchIn(html)
        )
        assertTrue(
            "the shell script must define wwRefreshKeyState",
            script.contains("function wwRefreshKeyState(")
        )
        assertTrue(
            "the afterSwap wiring must refresh the key state on screen load",
            script.contains("wwRefreshKeyState()")
        )
    }

    // ---- 4. the remove-key control exists ----

    /**
     * The user must be able to delete the stored key (previously clearing app
     * data was the only option). The control exists, is hidden by default, and
     * is revealed client-side by `wwRefreshKeyState()`.
     */
    @Test
    fun `remove-key control exists and is hidden by default`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        val tag = Regex("""<button id="key-remove"[^>]*>""").find(html)
            if (tag == null) {
                fail("key-remove control missing")
                return
            }
        assertTrue("key-remove must be hidden initially", tag.value.contains("display:none"))
        assertTrue(
            "key-remove must be wired to wwRemoveKey",
            tag.value.contains("onclick=\"wwRemoveKey()\"")
        )
        assertTrue("the shell script must define wwRemoveKey", script.contains("function wwRemoveKey("))
        assertTrue("the shell script must reveal key-remove client-side", script.contains("key-remove"))
    }

    // ---- 5. escaping still works for the values that ARE rendered ----

    /**
     * A hostile model id must be escaped by `esc()` before interpolation, so a
     * catalog or preference value cannot inject markup into the page.
     */
    @Test
    fun `hostile model id is escaped not injected`() {
        val hostile = """"><script>alert(1)</script>"""
        val html = Views.homeScreen(true, hostile)
        assertFalse("no raw script tag may reach the page", html.contains("<script>"))
        assertFalse("the hostile prefix must not appear raw", html.contains(hostile))
        assertTrue(
            "the escaped payload must be present",
            html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")
        )
        assertTrue("quotes must be escaped too", html.contains("&quot;"))
    }

    // ---- 6. the model picker ----

    /**
     * The dropdown label (`#model-label`) renders the current model id and
     * spells out the free router for [ModelId.DEFAULT]. `#model-input` itself
     * is filled client-side by `wwSetModelField()` on `htmx:load` (the same
     * write-only pattern as the key field), so it renders empty.
     */
    @Test
    fun `model picker renders the current model and spells out the free router`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        assertTrue("free router must be spelled out", html.contains("Free Models Router"))
        assertTrue(
            "the default model id must label the dropdown",
            html.contains("""id="model-label" class="val">openrouter/free""")
        )

        val custom = Views.homeScreen(true, "anthropic/claude-3.5-sonnet")
        assertTrue(
            "a custom model id must label the dropdown",
            custom.contains("""id="model-label" class="val">anthropic/claude-3.5-sonnet""")
        )

        val input = Regex("""<input id="model-input"[^>]*>""").find(html)
            if (input == null) {
                fail("model-input element missing")
                return
            }
        assertFalse("model-input must render empty", input.value.contains("value="))
        assertTrue(
            "the shell must fill model-input via wwSetModelField",
            script.contains("function wwSetModelField(")
        )
    }

    // ---- 7. the service-enabled flag ----

    /**
     * The service-enabled flag renders both states: the status pill text and
     * the button label must agree with the flag.
     */
    @Test
    fun `service flag renders both states`() {
        val on = Views.homeScreen(true, ModelId.DEFAULT)
        assertTrue(on.contains("Service active"))
        assertTrue(on.contains("Manage"))
        assertTrue(on.contains("""class="status-dot on""""))
        assertFalse(on.contains("SERVICE ACTIVE"))
        assertFalse(on.contains("SERVICE PAUSED"))
        assertFalse(on.contains("Enabled ✓"))

        val off = Views.homeScreen(false, ModelId.DEFAULT)
        assertTrue(off.contains("Service paused"))
        assertTrue(off.contains(">Enable<"))
        assertTrue(off.contains("""class="status-dot""""))
        assertFalse(off.contains("status-dot on"))
        assertFalse(off.contains("SERVICE ACTIVE"))
        assertFalse(off.contains("SERVICE PAUSED"))
        assertFalse(off.contains("Enabled ✓"))
    }

    // ---- 7b. Ink copy: key and model sections ----

    @Test
    fun `key section uses sentence case copy`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        assertTrue(html.contains("API key"))
        assertTrue(html.contains("OpenRouter API key"))
        assertTrue(html.contains("Save key"))
        assertTrue(html.contains("Get a free key"))
        assertFalse(html.contains("SAVE API KEY"))
    }

    @Test
    fun `model section uses sentence case copy`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        assertTrue(html.contains("Save model"))
        assertTrue(html.contains("Browse models"))
        assertTrue(html.contains("Search models"))
        assertFalse(html.contains("SAVE MODEL"))
    }

    // ---- 7c. removed theme picker ----

    @Test
    fun `removed theme picker is absent`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        assertFalse(html.contains("id=\"theme-drop\""))
        assertFalse(html.contains("Soft Peach"))
        assertFalse(html.contains("Lavender Mist"))
        assertFalse(script.contains("id=\"theme-drop\""))
        assertFalse(script.contains("Soft Peach"))
        assertFalse(script.contains("Lavender Mist"))
    }

    // ---- 7d. how-it-works specimen ----

    @Test
    fun `how it works shows the fix specimen`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        assertTrue(html.contains("class=\"specimen\""))
        assertTrue(html.contains("Their going too the store"))
        assertTrue(html.contains("?fix"))
        // The corrected words are wrapped in spans, so the sentence only
        // exists as rendered text once tags are stripped.
        val text = html.replace(Regex("<[^>]+>"), "")
        assertTrue(text.contains("They're going to the store."))
    }

    // ---- 7e. header caret mark ----

    @Test
    fun `header uses a caret mark and no sparkle glyph`() {
        assertTrue(script.contains("class=\"caret\""))
        assertFalse(script.contains("✦"))
    }

    // ---- 7f. Ink tokens and motion ----

    @Test
    fun `shell carries the Ink tokens without pulse or gradient slop`() {
        assertTrue(script.contains("--accent:#ffae61"))
        assertTrue(script.contains("--bg:#060606"))
        assertTrue(script.contains("--positive:#89d587"))
        assertFalse(script.contains("wwPulse"))
        assertFalse(script.contains("linear-gradient(135deg"))
        assertFalse(script.contains("letter-spacing:.14em"))
        assertFalse(script.contains("animation:wwPulse"))
        assertFalse(script.contains("text-transform:uppercase"))
        assertFalse(script.contains("font-weight:800"))
        val subRule = script.substringAfter(".ww-row .sub").substringBefore("}")
        assertTrue(
            ".ww-row .sub must use var(--sub) for 4.5:1 contrast on --surface",
            subRule.contains("var(--sub)")
        )
        val tagRule = script.substringAfter(".ww-row .tag").substringBefore("}")
        assertTrue(
            ".ww-row .tag must use var(--sub) for 4.5:1 contrast on --surface",
            tagRule.contains("var(--sub)")
        )
        val statusDotRule = script.substringAfter(".status-dot").substringBefore("}")
        assertTrue(
            ".status-dot must use var(--sub) for 4.5:1 contrast on --surface",
            statusDotRule.contains("var(--sub)")
        )
        val chevRule = script.substringAfter(".ww-chev").substringBefore("}")
        assertTrue(
            ".ww-chev must use var(--sub) for 4.5:1 contrast on --surface",
            chevRule.contains("var(--sub)")
        )
        val checkRule = script.substringAfter(".ww-row .check").substringBefore("}")
        assertTrue(
            ".ww-row .check must use var(--sub) for 4.5:1 contrast on --surface",
            checkRule.contains("var(--sub)")
        )
        for (alias in listOf(
            "--lab", "--accent2", "--accsh", "--accsolid", "--field", "--soft",
            "--border", "--logo", "--popbg", "--popbd", "--popsh"
        )) {
            assertFalse("legacy alias $alias must not remain", script.contains(alias))
        }
    }

    // ---- 7g. Ink icon contract ----

    @Test
    fun `home screen pins the Ink icon contract`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        assertTrue(
            "eye-open svg must be 18px with stroke-width 1.5 and currentColor",
            html.contains("""<svg class="eye-open" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"""")
        )
        assertTrue(
            "eye-off svg must be 18px with stroke-width 1.5 and currentColor",
            html.contains("""<svg class="eye-off" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"""")
        )
        assertTrue(
            "chevron-down svg must be 18px with stroke-width 1.5 and currentColor",
            html.contains("""<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.5"""")
        )
        assertTrue(
            "chevron-down path must be present",
            html.contains("""<path d="m6 9 6 6 6-6"/>""")
        )
        val eyeButton = Regex("""<button type="button" class="key-eye"[^>]*>""").find(html)
        if (eyeButton == null) {
            fail("key-eye button missing")
            return
        }
        assertTrue(
            "eye button must start with aria-pressed false",
            eyeButton.value.contains("""aria-pressed="false"""")
        )
    }

    // ---- 8. the about screen ----

    /**
     * The About screen is static markdown: it must render with no key material
     * and no input controls at all.
     */
    @Test
    fun `about screen renders with no key material`() {
        val html = Views.aboutScreen()
        assertTrue(html.contains("WordWise"))
        assertTrue(html.contains("Security"))
        assertFalse("no key material on the about screen", html.contains("sk-or-"))
        assertFalse("the about screen has no inputs", html.contains("<input"))
        assertFalse("the about screen must not mention the removed theme", html.contains("theme"))
        assertFalse("the about screen must not name the removed AI MODEL field", html.contains("AI MODEL"))
    }

    // ---- 9. every inline handler exists in the shell script ----

    /**
     * Every inline `onclick`/`oninput` handler referenced by the settings screen
     * must be defined in the shell script. A broken reference is a silent dead
     * button: the HTML renders, the tap does nothing.
     */
    @Test
    fun `every inline handler in the home screen exists in the shell script`() {
        val html = Views.homeScreen(true, ModelId.DEFAULT)
        val handlers = Regex("""on(?:click|input)="(\w+)\(""")
            .findAll(html)
            .map { it.groupValues[1] }
            .toSet()
        assertTrue("the home screen must reference inline handlers", handlers.isNotEmpty())
        val missing = handlers.filterNot { script.contains("function $it(") }
        assertEquals(
            "handlers missing from the shell script: $missing",
            emptyList<String>(),
            missing
        )
    }
}
