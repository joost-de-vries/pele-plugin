package pele.mermaid

import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.FileEditorPolicy
import com.intellij.openapi.fileEditor.FileEditorProvider
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.fileEditor.impl.text.TextEditorProvider
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile

/**
 * Opens Mermaid files as text beside a live Pele preview.
 *
 * The Mermaid file type and language come from JetBrains' bundled Mermaid plugin, so the text
 * side keeps its highlighting and completion; this editor replaces only that plugin's preview.
 */
class MermaidEditorProvider : FileEditorProvider, DumbAware {
    override fun accept(project: Project, file: VirtualFile): Boolean =
        file.fileType.name == MERMAID || file.extension?.lowercase() in EXTENSIONS

    override fun createEditor(project: Project, file: VirtualFile): FileEditor {
        val text = TextEditorProvider.getInstance().createEditor(project, file) as TextEditor
        return PeleSplitEditor(text, MermaidPreviewEditor(file))
    }

    override fun getEditorTypeId(): String = "pele-mermaid-split-editor"

    // Hides the bundled Mermaid preview as well as the plain text editor.
    override fun getPolicy(): FileEditorPolicy = FileEditorPolicy.HIDE_OTHER_EDITORS

    private companion object {
        const val MERMAID = "Mermaid"
        val EXTENSIONS = setOf("mmd", "mermaid")
    }
}
