package pele.mermaid.export

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.FileEditorState
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.fileEditor.ex.FileEditorProviderManager
import com.intellij.openapi.fileEditor.impl.text.TextEditorProvider
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.ui.TestDialog
import com.intellij.openapi.ui.TestDialogManager
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.UserDataHolderBase
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.TestActionEvent
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.testFramework.replaceService
import pele.mermaid.PeleSplitEditor
import java.awt.datatransfer.DataFlavor
import java.beans.PropertyChangeListener
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.JComponent
import javax.swing.JPanel

/** The Export menu of the Pele editor: Save as SVG and Copy as SVG, in either theme. */
class SvgExportActionsTest : BasePlatformTestCase() {
    private lateinit var folder: Path
    private val chooser = StandInChooser()

    override fun setUp() {
        super.setUp()
        folder = Files.createTempDirectory("pele-export")
        ApplicationManager.getApplication().replaceService(SvgTargetChooser::class.java, chooser, testRootDisposable)
    }

    override fun tearDown() {
        try {
            folder.toFile().deleteRecursively()
        } finally {
            super.tearDown()
        }
    }

    fun `test the export actions are offered in the Pele editor and nowhere else`() {
        val mermaid = myFixture.configureByText("flow.mmd", FLOW).virtualFile
        val pele = FileEditorProviderManager.getInstance().getProviderList(project, mermaid).single().createEditor(project, mermaid)
        Disposer.register(testRootDisposable, pele)
        val text = myFixture.configureByText("notes.txt", "hello").virtualFile
        val plain = TextEditorProvider.getInstance().createEditor(project, text).also { Disposer.register(testRootDisposable, it) }
        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()

        for (id in ACTIONS) {
            assertTrue("$id in the Pele editor", update(id, pele, mermaid))
            assertFalse("$id in a text editor", update(id, plain, text))
        }
    }

    fun `test the toolbar shows the export actions as one Export menu`() {
        val (editor, _) = peleEditor { SvgResult.Svg("<svg/>") }
        val toolbar = (editor as PeleSplitEditor).createLeftToolbarActionGroup() ?: error("no toolbar")
        val manager = ActionManager.getInstance()

        val buttons = toolbar.getChildren(null).toList()
        val menu = buttons.singleOrNull() as? com.intellij.openapi.actionSystem.ActionGroup
            ?: error("one menu button expected, got ${buttons.map { manager.getId(it) ?: it }}")

        assertTrue("a drop-down menu", menu.templatePresentation.isPopupGroup)
        assertNotNull("with an icon", menu.templatePresentation.icon)
        assertEquals(ACTIONS, menu.getChildren(null).mapNotNull { manager.getId(it) })
    }

    fun `test Save as SVG writes the chosen theme's SVG where the user chose`() {
        for ((id, theme) in listOf("Pele.SaveSvg.Light" to ExportTheme.LIGHT, "Pele.SaveSvg.Current" to ExportTheme.CURRENT)) {
            val (editor, file) = peleEditor { SvgResult.Svg("<svg id=\"$it\"/>") }
            chooser.target = folder.resolve("$theme.svg")

            perform(id, editor, file)

            assertEquals("<svg id=\"$theme\"/>", Files.readString(folder.resolve("$theme.svg")))
        }
    }

    fun `test Save as SVG suggests the diagram's name beside it`() {
        val (editor, file) = peleEditor { SvgResult.Svg("<svg/>") }

        perform("Pele.SaveSvg.Light", editor, file)

        assertEquals(file.parent to "flow.svg", chooser.suggested)
    }

    fun `test cancelling the save dialog writes nothing`() {
        val (editor, file) = peleEditor { SvgResult.Svg("<svg/>") }
        chooser.target = null

        perform("Pele.SaveSvg.Light", editor, file)

        assertEquals(0L, Files.list(folder).count())
    }

    fun `test Copy as SVG puts the chosen theme's SVG on the clipboard`() {
        for ((id, theme) in listOf("Pele.CopySvg.Light" to ExportTheme.LIGHT, "Pele.CopySvg.Current" to ExportTheme.CURRENT)) {
            val (editor, file) = peleEditor { SvgResult.Svg("<svg id=\"$it\"/>") }

            perform(id, editor, file)

            assertEquals("<svg id=\"$theme\"/>", CopyPasteManager.getInstance().getContents<String>(DataFlavor.stringFlavor))
        }
    }

    fun `test a diagram that cannot be drawn is not exported, and the user is told why`() {
        val (editor, file) = peleEditor { SvgResult.Failed("Parse error on line 2") }
        chooser.target = folder.resolve("out.svg")
        CopyPasteManager.getInstance().setContents(java.awt.datatransfer.StringSelection("before"))
        val shown = mutableListOf<String>()
        val previous = TestDialogManager.setTestDialog(TestDialog { message -> shown += message; Messages.OK })
        try {
            perform("Pele.SaveSvg.Light", editor, file)
            perform("Pele.CopySvg.Light", editor, file)
        } finally {
            TestDialogManager.setTestDialog(previous)
        }

        assertFalse(Files.exists(folder.resolve("out.svg")))
        assertEquals("before", CopyPasteManager.getInstance().getContents<String>(DataFlavor.stringFlavor))
        assertEquals(2, shown.size)
        assertTrue(shown.all { "Parse error on line 2" in it })
    }

    // --- Helpers ---------------------------------------------------------------------------

    /** A Pele editor for flow.mmd whose preview exports with [export]. */
    private fun peleEditor(export: (ExportTheme) -> SvgResult): Pair<FileEditor, VirtualFile> {
        val file = myFixture.configureByText("flow.mmd", FLOW).virtualFile
        val text = TextEditorProvider.getInstance().createEditor(project, file) as TextEditor
        val editor = PeleSplitEditor(text, StandInPreview(file, export))
        Disposer.register(testRootDisposable, editor)
        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
        return editor to file
    }

    private fun event(action: AnAction, editor: FileEditor, file: VirtualFile) = TestActionEvent.createTestEvent(
        action,
        SimpleDataContext.builder()
            .add(CommonDataKeys.PROJECT, project)
            .add(PlatformCoreDataKeys.FILE_EDITOR, editor)
            .add(CommonDataKeys.VIRTUAL_FILE, file)
            .build(),
    )

    private fun update(id: String, editor: FileEditor, file: VirtualFile): Boolean {
        val action = ActionManager.getInstance().getAction(id) ?: error("no action $id")
        val event = event(action, editor, file)
        action.update(event)
        return event.presentation.isEnabledAndVisible
    }

    private fun perform(id: String, editor: FileEditor, file: VirtualFile) {
        val action = ActionManager.getInstance().getAction(id) ?: error("no action $id")
        val event = event(action, editor, file)
        action.update(event)
        assertTrue("$id enabled", event.presentation.isEnabled)
        action.actionPerformed(event)
        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
    }

    private class StandInChooser : SvgTargetChooser {
        var target: Path? = null
        var suggested: Pair<VirtualFile?, String>? = null

        override fun choose(project: com.intellij.openapi.project.Project, folder: VirtualFile?, name: String): Path? {
            suggested = folder to name
            return target
        }
    }

    /** Stands in for the JCEF preview, which tests run without. */
    private class StandInPreview(private val file: VirtualFile, private val export: (ExportTheme) -> SvgResult) :
        UserDataHolderBase(), FileEditor, SvgExporter {
        private val panel = JPanel()
        override fun exportSvg(theme: ExportTheme, onResult: (SvgResult) -> Unit) = onResult(export(theme))
        override fun getComponent(): JComponent = panel
        override fun getPreferredFocusedComponent(): JComponent = panel
        override fun getName() = "Preview"
        override fun getFile() = file
        override fun setState(state: FileEditorState) {}
        override fun isModified() = false
        override fun isValid() = true
        override fun addPropertyChangeListener(listener: PropertyChangeListener) {}
        override fun removePropertyChangeListener(listener: PropertyChangeListener) {}
        override fun dispose() {}
    }

    private companion object {
        const val FLOW = "flowchart LR\n  A --> B"
        val ACTIONS = listOf("Pele.SaveSvg.Light", "Pele.SaveSvg.Current", "Pele.CopySvg.Light", "Pele.CopySvg.Current")
    }
}
