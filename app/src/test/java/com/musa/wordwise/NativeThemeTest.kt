package com.musa.wordwise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NativeThemeTest {

    private val app = RuntimeEnvironment.getApplication()

    @Test
    fun `ww_canvas is Ink black`() {
        assertEquals(0xFF060606.toInt(), app.getColor(R.color.ww_canvas))
    }

    @Test
    fun `ww_surface is Ink surface`() {
        assertEquals(0xFF1C1C1C.toInt(), app.getColor(R.color.ww_surface))
    }

    @Test
    fun `ww_accent is Ink amber`() {
        assertEquals(0xFFFFAE61.toInt(), app.getColor(R.color.ww_accent))
    }

    @Test
    fun `adaptive launcher icon exists`() {
        assertTrue(File("src/main/res/mipmap-anydpi-v26/ic_launcher.xml").isFile)
    }

    @Test
    fun `launcher foreground uses amber caret`() {
        val foreground = File("src/main/res/drawable/ic_launcher_foreground.xml").readText()
        assertTrue(foreground.contains("#FFAE61"))
    }

    @Test
    fun `toast strings have no check glyph`() {
        val strings = File("src/main/res/values/strings.xml").readText()
        assertFalse(strings.contains("✓"))
        assertFalse(strings.contains("\\u2713"))
    }

    @Test
    fun `native theme uses dark parent with dark status bar icons`() {
        val themes = File("src/main/res/values/themes.xml").readText()
        assertTrue(themes.contains("Theme.AppCompat.NoActionBar"))
        assertTrue(
            themes.contains(
                "<item name=\"android:windowLightStatusBar\">false</item>"
            )
        )
    }

    @Test
    fun `manifest points round icon at adaptive round icon`() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("@mipmap/ic_launcher_round"))
    }
}
