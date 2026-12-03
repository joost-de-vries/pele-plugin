package pele.mermaid.settings

import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.options.ConfigurationException
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.Cell
import com.intellij.ui.dsl.builder.RightGap
import com.intellij.ui.dsl.builder.bindIntText
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.columns
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.layout.selected
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBTextField

/** Settings > Tools > Pele Mermaid. */
class PeleConfigurable : BoundConfigurable("Pele Mermaid") {
    private val settings get() = PeleSettings.getInstance()

    // Edited here, and given to the settings together so open previews redraw once.
    private var autoDirection = true
    private var breakpoint = PeleSettings.DEFAULT_BREAKPOINT
    private lateinit var width: JBTextField

    override fun createPanel(): DialogPanel {
        return panel {
            group("Layout") {
                lateinit var switching: Cell<JBCheckBox>
                row {
                    switching = checkBox("Run wide diagrams top to bottom in narrow panes")
                        .bindSelected(::autoDirection)
                        .comment("Off: diagrams keep the direction they are written in, and shrink to fit.")
                }
                indent {
                    row("When the pane is narrower than") {
                        width = intTextField(PeleSettings.WIDTHS)
                            .bindIntText(::breakpoint)
                            .columns(5)
                            .gap(RightGap.SMALL)
                            .component
                        label("pixels")
                    }.enabledIf(switching.component.selected)
                }
            }
        }
    }

    override fun reset() {
        autoDirection = settings.state.autoDirection
        breakpoint = settings.state.directionBreakpoint
        super.reset()
    }

    override fun isModified(): Boolean =
        super.isModified() || autoDirection != settings.state.autoDirection || breakpoint != settings.state.directionBreakpoint

    override fun apply() {
        val pixels = width.text.trim().toIntOrNull()
        if (pixels == null || pixels !in PeleSettings.WIDTHS) {
            throw ConfigurationException(
                "Enter a pane width from ${PeleSettings.WIDTHS.first} to ${PeleSettings.WIDTHS.last} pixels.",
                "Pele Mermaid",
            )
        }
        super.apply()
        settings.setLayout(autoDirection, breakpoint)
    }
}
