package pele.mermaid

/** The bundled Pele script and preview page. */
object PeleResources {
    const val PELE_JS = "pele/pele.global.js"
    const val PREVIEW_JS = "pele/preview.js"
    const val MARKDOWN_JS = "pele/markdown.js"

    fun text(path: String): String =
        PeleResources::class.java.getResourceAsStream("/$path")
            ?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: error("Missing plugin resource $path")

    private val peleJs: String by lazy { text(PELE_JS) }

    /** The standalone preview page, with Pele, the preview script and the current theme inlined. */
    fun previewHtml(): String {
        // Concatenated rather than trimMargin'd, so the inlined scripts stay byte for byte.
        return "<!DOCTYPE html>\n<html>\n<head>\n<meta charset=\"utf-8\">\n" +
            "<style id=\"pele-theme\">${PeleTheme.css()}</style>\n" +
            "<style>\n" +
            "html, body { margin: 0; min-height: 100%; background: var(--pele-bg); color: var(--pele-fg); font-family: var(--pele-font); font-size: 13px; }\n" +
            "#diagram { box-sizing: border-box; padding: 16px; }\n" +
            "</style>\n" +
            "<script>" + peleJs + "</script>\n" +
            "</head>\n<body>\n<div id=\"diagram\"></div>\n" +
            "<script>" + text(PREVIEW_JS) + "</script>\n" +
            "</body>\n</html>\n"
    }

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
