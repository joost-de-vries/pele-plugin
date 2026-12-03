package pele.mermaid

import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.TextEditorWithPreview
import com.intellij.openapi.fileEditor.ex.FileEditorProviderManager
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * How the IDE opens Mermaid files with the plugin installed. The IDE under test bundles
 * JetBrains' Mermaid plugin, which owns the Mermaid language; Pele replaces only its preview.
 */
class MermaidFileOpeningTest : BasePlatformTestCase() {

    fun `test mmd and mermaid files open in the Pele editor`() {
        for (name in listOf("flow.mmd", "flow.mermaid")) {
            val editor = open(myFixture.configureByText(name, "flowchart LR\n  A --> B").virtualFile)

            assertInstanceOf(editor, TextEditorWithPreview::class.java)
            assertEquals("Pele", editor.name)
            assertEquals("flowchart LR\n  A --> B", (editor as TextEditorWithPreview).textEditor.editor.document.text)
        }
    }

    fun `test Mermaid files keep the IDE's Mermaid language support`() {
        val file = myFixture.configureByText("flow.mmd", "flowchart LR\n  A --> B")

        assertEquals("Mermaid", file.language.id)
    }

    fun `test other files keep their own editors`() {
        val file = myFixture.configureByText("notes.txt", "flowchart LR").virtualFile

        val providers = FileEditorProviderManager.getInstance().getProviderList(project, file)

        assertTrue(providers.none { it is MermaidEditorProvider })
    }

    /** Opens [file] the way the IDE would: with the one editor its providers leave. */
    private fun open(file: VirtualFile): FileEditor {
        val provider = FileEditorProviderManager.getInstance().getProviderList(project, file).single()
        val editor = provider.createEditor(project, file)
        Disposer.register(testRootDisposable, editor)
        // The split editor builds its UI in a later EDT event, as it would in the IDE.
        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
        return editor
    }
}
