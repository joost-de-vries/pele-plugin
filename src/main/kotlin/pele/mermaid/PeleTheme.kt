package pele.mermaid

import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.ui.ColorUtil
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import java.awt.Color

/**
 * Pele's CSS variables, taken from the IDE's editor color scheme and fonts.
 * Colors Pele derives itself (series, error) are left to its defaults.
 */
object PeleTheme {
    fun css(): String {
        val scheme = EditorColorsManager.getInstance().globalScheme
        val bg = scheme.defaultBackground
        val fg = scheme.defaultForeground
        val accent = JBUI.CurrentTheme.Link.Foreground.ENABLED
        val dark = ColorUtil.isDark(bg)
        val vars = linkedMapOf(
            "--pele-bg" to hex(bg),
            "--pele-fg" to hex(fg),
            "--pele-line" to hex(mix(fg, bg, 0.85)),
            "--pele-muted" to hex(mix(fg, bg, 0.6)),
            "--pele-surface" to hex(mix(fg, bg, 0.06)),
            "--pele-surface-alt" to hex(mix(fg, bg, 0.12)),
            "--pele-border" to hex(mix(fg, bg, 0.3)),
            "--pele-accent" to hex(accent),
            "--pele-font" to "${cssFont(UIUtil.getLabelFont().family)}, sans-serif",
            "--pele-font-mono" to "${cssFont(scheme.editorFontName)}, monospace",
            "color-scheme" to if (dark) "dark" else "light",
        )
        return vars.entries.joinToString(separator = "; ", prefix = ":root { ", postfix = " }") { "${it.key}: ${it.value}" }
    }

    /** [a] weighted by [amount] over [b]. */
    private fun mix(a: Color, b: Color, amount: Double): Color {
        fun channel(x: Int, y: Int) = (x * amount + y * (1 - amount)).toInt().coerceIn(0, 255)
        return Color(channel(a.red, b.red), channel(a.green, b.green), channel(a.blue, b.blue))
    }

    private fun hex(c: Color): String = "#%02x%02x%02x".format(c.red, c.green, c.blue)

    private fun cssFont(family: String): String =
        "\"" + family.filter { it != '"' && it != '\\' && it != '<' && it != ';' && it != '}' } + "\""
}
