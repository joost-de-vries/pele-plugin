package pele.mermaid.export

/** The colors of an exported SVG. [script] is the name preview.js's peleExportSvg() takes. */
enum class ExportTheme(val script: String) {
    /** Pele's light colors on no background, whatever the IDE theme. */
    LIGHT("light"),

    /** The preview's colors, on the editor background. */
    CURRENT("current"),
}

sealed interface SvgResult {
    data class Svg(val svg: String) : SvgResult

    /** Why there is nothing to export, such as a parse error. */
    data class Failed(val reason: String) : SvgResult
}

/** Draws the diagram as a standalone SVG. */
interface SvgExporter {
    /** Calls [onResult] once, on the EDT. */
    fun exportSvg(theme: ExportTheme, onResult: (SvgResult) -> Unit)
}
