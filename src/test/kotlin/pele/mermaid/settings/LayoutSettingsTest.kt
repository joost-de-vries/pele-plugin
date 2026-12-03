package pele.mermaid.settings

import com.intellij.openapi.options.ConfigurationException
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.util.ui.UIUtil
import pele.mermaid.PeleResources
import pele.mermaid.markdown.PeleMarkdownExtension
import javax.swing.JCheckBox
import javax.swing.JComponent
import javax.swing.JTextField

/**
 * Settings > Tools > Pele Mermaid: whether wide diagrams run top to bottom in narrow panes, and
 * below which width. Both previews get it as `window.peleLayout`, which the browser tests cover.
 */
class LayoutSettingsTest : BasePlatformTestCase() {
    private lateinit var page: PeleConfigurable
    private lateinit var component: JComponent

    override fun setUp() {
        super.setUp()
        PeleSettings.getInstance().loadState(PeleSettings.State())
        page = PeleConfigurable()
        component = page.createComponent()!!
        page.reset()
    }

    override fun tearDown() {
        try {
            page.disposeUIResources()
            PeleSettings.getInstance().loadState(PeleSettings.State())
        } finally {
            super.tearDown()
        }
    }

    fun `test the previews start with Pele's own layout`() {
        assertEquals(DEFAULT, previewLayout())
        assertEquals(DEFAULT, markdownLayout())
    }

    fun `test the settings page shows the layout the previews use`() {
        assertTrue(checkbox().isSelected)
        assertEquals("640", width().text)
        assertFalse(page.isModified)
    }

    fun `test a layout applied on the settings page reaches both previews`() {
        checkbox().isSelected = false
        width().text = "900"
        assertTrue(page.isModified)

        page.apply()

        val changed = """{"autoDirection":false,"directionBreakpoint":900}"""
        assertEquals(changed, previewLayout())
        assertEquals(changed, markdownLayout())
        assertFalse(page.isModified)
    }

    fun `test the width is only editable while switching is on`() {
        checkbox().doClick()
        assertFalse(width().isEnabled)
        checkbox().doClick()
        assertTrue(width().isEnabled)
    }

    fun `test a width that is not a sensible pane width is refused`() {
        for (text in listOf("10", "abc", "")) {
            width().text = text

            assertThrows(ConfigurationException::class.java) { page.apply() }
            assertEquals(text, DEFAULT, previewLayout())
        }
    }

    // --- Helpers ---------------------------------------------------------------------------

    private fun checkbox() = UIUtil.findComponentsOfType(component, JCheckBox::class.java).single()

    private fun width() = UIUtil.findComponentsOfType(component, JTextField::class.java).single()

    /** The layout the .mmd preview page starts with. */
    private fun previewLayout() = layoutIn(PeleResources.previewHtml())

    /** The layout the Markdown preview's layout script sets. */
    private fun markdownLayout(): String {
        val extension = PeleMarkdownExtension()
        val name = extension.scripts.first()
        val resource = extension.resourceProvider.loadResource(name) ?: error("no $name")
        return layoutIn(resource.content.toString(Charsets.UTF_8))
    }

    private fun layoutIn(script: String): String =
        Regex("""window\.peleLayout = (\{[^}]*\});""").findAll(script).map { it.groupValues[1] }.toList().single()

    private companion object {
        const val DEFAULT = """{"autoDirection":true,"directionBreakpoint":640}"""
    }
}
