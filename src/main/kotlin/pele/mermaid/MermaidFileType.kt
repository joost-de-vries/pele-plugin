package pele.mermaid

import com.intellij.openapi.fileTypes.FileType
import com.intellij.openapi.util.IconLoader
import com.intellij.openapi.vfs.VirtualFile
import javax.swing.Icon

// A plain-text file type: no lexer or PSI yet, only an extension the split editor can claim.
object MermaidFileType : FileType {
    private val icon: Icon = IconLoader.getIcon("/icons/mermaid.svg", MermaidFileType::class.java)

    override fun getName(): String = "Mermaid"
    override fun getDescription(): String = "Mermaid diagram"
    override fun getDefaultExtension(): String = "mmd"
    override fun getIcon(): Icon = icon
    override fun isBinary(): Boolean = false
    override fun getCharset(file: VirtualFile, content: ByteArray): String = Charsets.UTF_8.name()
}
