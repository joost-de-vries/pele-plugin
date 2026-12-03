package pele.mermaid.export

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile
import pele.mermaid.PeleSplitEditor
import java.awt.datatransfer.StringSelection
import java.io.IOException
import java.nio.file.Files

/** Exports the diagram of the Pele editor in focus, in [theme]. Offered only in that editor. */
abstract class ExportSvgAction(private val theme: ExportTheme) : AnAction(), DumbAware {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = e.project != null && exporter(e) != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val exporter = exporter(e) ?: return
        val file = e.getData(PlatformCoreDataKeys.FILE_EDITOR)?.file
        exporter.exportSvg(theme) { result ->
            when (result) {
                is SvgResult.Svg -> export(project, file, result.svg)
                is SvgResult.Failed -> Messages.showErrorDialog(project, "The diagram cannot be exported:\n${result.reason}", ERROR_TITLE)
            }
        }
    }

    protected abstract fun export(project: Project, file: VirtualFile?, svg: String)

    private fun exporter(e: AnActionEvent): SvgExporter? = (e.getData(PlatformCoreDataKeys.FILE_EDITOR) as? PeleSplitEditor)?.exporter

    protected companion object {
        const val ERROR_TITLE = "Export as SVG"
    }
}

/** Saves the SVG to a file the user chooses, suggested beside the diagram. */
sealed class SaveSvgAction(theme: ExportTheme) : ExportSvgAction(theme) {
    override fun export(project: Project, file: VirtualFile?, svg: String) {
        val name = (file?.nameWithoutExtension ?: "diagram") + ".svg"
        val target = SvgTargetChooser.getInstance().choose(project, file?.parent, name) ?: return
        try {
            Files.writeString(target, svg)
        } catch (e: IOException) {
            Messages.showErrorDialog(project, "Could not write $target:\n${e.message}", ERROR_TITLE)
            return
        }
        LocalFileSystem.getInstance().refreshNioFiles(listOf(target))
    }

    class Light : SaveSvgAction(ExportTheme.LIGHT)
    class Current : SaveSvgAction(ExportTheme.CURRENT)
}

/** Puts the SVG markup on the clipboard, for pasting into documents and design tools. */
sealed class CopySvgAction(theme: ExportTheme) : ExportSvgAction(theme) {
    override fun export(project: Project, file: VirtualFile?, svg: String) {
        CopyPasteManager.getInstance().setContents(StringSelection(svg))
    }

    class Light : CopySvgAction(ExportTheme.LIGHT)
    class Current : CopySvgAction(ExportTheme.CURRENT)
}
