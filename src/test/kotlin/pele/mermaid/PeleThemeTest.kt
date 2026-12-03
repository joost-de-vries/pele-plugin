package pele.mermaid

import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.ui.ColorUtil
import java.awt.Color

/** The colors and fonts the preview gives Pele, for the editor color scheme in use. */
class PeleThemeTest : BasePlatformTestCase() {
    private lateinit var original: EditorColorsScheme

    override fun setUp() {
        super.setUp()
        original = EditorColorsManager.getInstance().globalScheme
    }

    override fun tearDown() {
        try {
            EditorColorsManager.getInstance().setGlobalScheme(original)
        } finally {
            super.tearDown()
        }
    }

    fun `test a dark scheme gives a dark diagram on the editor background`() {
        val scheme = use(dark = true)

        val vars = PeleTheme.css().vars()

        assertEquals("dark", vars["color-scheme"])
        assertEquals(scheme.defaultBackground, color(vars["--pele-bg"]))
        assertEquals(scheme.defaultForeground, color(vars["--pele-fg"]))
    }

    fun `test a light scheme gives a light diagram on the editor background`() {
        val scheme = use(dark = false)

        val vars = PeleTheme.css().vars()

        assertEquals("light", vars["color-scheme"])
        assertEquals(scheme.defaultBackground, color(vars["--pele-bg"]))
        assertEquals(scheme.defaultForeground, color(vars["--pele-fg"]))
    }

    fun `test surfaces, borders and lines step from background to text in both schemes`() {
        for (dark in listOf(true, false)) {
            use(dark)
            val vars = PeleTheme.css().vars()
            val bg = color(vars["--pele-bg"])

            val steps = listOf("--pele-surface", "--pele-surface-alt", "--pele-border", "--pele-muted", "--pele-line", "--pele-fg")
                .map { distance(color(vars[it]), bg) }

            assertEquals("dark=$dark: $steps", steps.sorted(), steps)
            assertTrue("dark=$dark: surface must differ from the background", steps.first() > 0)
        }
    }

    fun `test code-like labels use the editor font`() {
        val scheme = use(dark = false)

        val vars = PeleTheme.css().vars()

        assertTrue(vars["--pele-font-mono"]!!.startsWith("\"${scheme.editorFontName}\""))
    }

    private fun use(dark: Boolean): EditorColorsScheme {
        val manager = EditorColorsManager.getInstance()
        val scheme = manager.allSchemes.first { ColorUtil.isDark(it.defaultBackground) == dark }
        manager.setGlobalScheme(scheme)
        return manager.globalScheme
    }

    /** `:root { --a: x; --b: y }` as a map. */
    private fun String.vars(): Map<String, String> =
        substringAfter('{').substringBeforeLast('}').split(';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .associate { it.substringBefore(':').trim() to it.substringAfter(':').trim() }

    private fun color(hex: String?): Color = Color.decode(hex ?: error("missing color"))

    private fun distance(a: Color, b: Color): Int =
        Math.abs(a.red - b.red) + Math.abs(a.green - b.green) + Math.abs(a.blue - b.blue)
}
