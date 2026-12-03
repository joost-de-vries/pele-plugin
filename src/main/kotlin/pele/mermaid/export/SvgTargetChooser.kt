package pele.mermaid.export

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.intellij.openapi.fileChooser.FileChooserFactory
import com.intellij.openapi.fileChooser.FileSaverDescriptor
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import java.nio.file.Path

/** Asks where to save an exported SVG. A service, so tests can answer for the user. */
interface SvgTargetChooser {
    /** The file to write, starting in [folder] with [name]; null if the user cancels. */
    fun choose(project: Project, folder: VirtualFile?, name: String): Path?

    companion object {
        fun getInstance(): SvgTargetChooser = ApplicationManager.getApplication().service()
    }
}

class SaveDialogTargetChooser : SvgTargetChooser {
    override fun choose(project: Project, folder: VirtualFile?, name: String): Path? {
        val descriptor = FileSaverDescriptor("Save as SVG", "Save the diagram as an SVG file", "svg")
        return FileChooserFactory.getInstance().createSaveFileDialog(descriptor, project).save(folder, name)?.file?.toPath()
    }
}
