package pele.mermaid

import pele.mermaid.settings.PeleSettings

/** The bundled Pele script and preview page. */
object PeleResources {
    const val PELE_JS = "pele/pele.global.js"
    const val MARKDOWN_JS = "pele/markdown.js"

    /** Not a file: made from the settings for the Markdown preview (see [PeleSettings.layoutScript]). */
    const val LAYOUT_JS = "pele/layout.js"
    private const val PREVIEW_HTML = "pele/preview.html"
    private const val THEME_TAG = "<style id=\"pele-theme\"></style>"
    private const val LAYOUT_TAG = "<script id=\"pele-layout\"></script>"
    private val SCRIPT_TAG = Regex("""<script src="([\w.-]+)"></script>""")

    fun text(path: String): String =
        PeleResources::class.java.getResourceAsStream("/$path")
            ?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: error("Missing plugin resource $path")

    private val page: String by lazy {
        // Inlined because the page is loaded as a string, with no base URL for script files.
        // A lambda replacement keeps the scripts byte for byte (no `$` group references).
        SCRIPT_TAG.replace(text(PREVIEW_HTML)) { "<script>" + text("pele/" + it.groupValues[1]) + "</script>" }
    }

    /** The standalone preview page, with Pele, the preview script, the current theme and layout inlined. */
    fun previewHtml(): String = page
        .replace(THEME_TAG, "<style id=\"pele-theme\">${PeleTheme.css()}</style>")
        .replace(LAYOUT_TAG, "<script id=\"pele-layout\">${PeleSettings.getInstance().layoutScript()}</script>")

    /** A JavaScript string literal for [value], safe to embed in a script or an HTML page. */
    fun jsString(value: String): String {
        val out = StringBuilder(value.length + 16).append('"')
        for (c in value) {
            when (c) {
                '\\' -> out.append("\\\\")
                '"' -> out.append("\\\"")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                '<' -> out.append("\\u003c")
                ' ' -> out.append("\\u2028")
                ' ' -> out.append("\\u2029")
                else -> if (c < ' ') out.append(String.format("\\u%04x", c.code)) else out.append(c)
            }
        }
        return out.append('"').toString()
    }
}
