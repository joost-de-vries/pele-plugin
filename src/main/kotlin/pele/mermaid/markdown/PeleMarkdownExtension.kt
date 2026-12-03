package pele.mermaid.markdown

import org.intellij.plugins.markdown.extensions.MarkdownBrowserPreviewExtension
import org.intellij.plugins.markdown.ui.preview.MarkdownHtmlPanel
import org.intellij.plugins.markdown.ui.preview.ResourceProvider
import pele.mermaid.PeleResources
import pele.mermaid.settings.PeleSettings

/** Adds Pele and the fence renderer to the Markdown preview's browser. */
class PeleMarkdownExtension : MarkdownBrowserPreviewExtension, ResourceProvider {
    // Order matters: markdown.js uses the layout and the `pele` global.
    override val scripts: List<String> = listOf(PeleResources.LAYOUT_JS, PeleResources.PELE_JS, PeleResources.MARKDOWN_JS)

    override val resourceProvider: ResourceProvider get() = this

    override fun canProvide(resourceName: String): Boolean = resourceName in scripts

    override fun loadResource(resourceName: String): ResourceProvider.Resource? =
        if (resourceName == PeleResources.LAYOUT_JS) {
            ResourceProvider.Resource(PeleSettings.getInstance().layoutScript().toByteArray(Charsets.UTF_8), "application/javascript")
        } else if (canProvide(resourceName)) {
            ResourceProvider.loadInternalResource(PeleMarkdownExtension::class.java, "/$resourceName", "application/javascript")
        } else {
            null
        }

    override fun dispose() {}

    class Provider : MarkdownBrowserPreviewExtension.Provider {
        override fun createBrowserExtension(panel: MarkdownHtmlPanel): MarkdownBrowserPreviewExtension = PeleMarkdownExtension()
    }
}
