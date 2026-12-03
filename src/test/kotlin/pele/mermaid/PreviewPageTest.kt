package pele.mermaid

import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * The page the preview editor loads. JCEF gets it as a string with no base URL, so it must
 * carry its scripts inline; what those scripts do is covered by the browser tests.
 */
class PreviewPageTest : BasePlatformTestCase() {

    fun `test the preview page loads no external scripts`() {
        val page = PeleResources.previewHtml()

        assertFalse(Regex("<script[^>]*\\bsrc=").containsMatchIn(page))
        assertTrue(page.contains("window.peleSetSource"))
    }

    fun `test the preview page starts in the current theme`() {
        val page = PeleResources.previewHtml()

        assertTrue(page.contains("<style id=\"pele-theme\">${PeleTheme.css()}</style>"))
    }
}
