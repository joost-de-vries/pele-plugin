package pele.mermaid

import com.intellij.openapi.actionSystem.ActionGroup
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.DefaultActionGroup
import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.fileEditor.TextEditorWithPreview
import pele.mermaid.export.SvgExporter

/** Mermaid text beside its Pele preview, with the Export menu in the toolbar. */
class PeleSplitEditor(text: TextEditor, preview: FileEditor) :
    TextEditorWithPreview(text, preview, "Pele", Layout.SHOW_EDITOR_AND_PREVIEW) {

    /** What draws the diagram for export: the preview. */
    val exporter: SvgExporter? get() = previewEditor as? SvgExporter

    // The toolbar shows the children of this group as buttons, so Export goes inside one,
    // to show as a single button with its menu.
    public override fun createLeftToolbarActionGroup(): ActionGroup? {
        val export = ActionManager.getInstance().getAction(EXPORT_GROUP) ?: return null
        return DefaultActionGroup(export)
    }

    private companion object {
        const val EXPORT_GROUP = "Pele.Export"
    }
}
