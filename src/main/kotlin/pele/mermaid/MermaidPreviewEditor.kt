package pele.mermaid

import com.intellij.ide.BrowserUtil
import com.intellij.ide.ui.LafManagerListener
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.colors.EditorColorsListener
import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.FileEditorState
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.UserDataHolderBase
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.ui.components.JBLabel
import com.intellij.ui.jcef.JBCefApp
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.ui.jcef.JBCefBrowserBase
import com.intellij.ui.jcef.JBCefJSQuery
import com.intellij.util.Alarm
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.handler.CefLoadHandlerAdapter
import org.cef.handler.CefRequestHandlerAdapter
import org.cef.network.CefRequest
import pele.mermaid.export.ExportTheme
import pele.mermaid.export.SvgExporter
import pele.mermaid.export.SvgResult
import pele.mermaid.settings.PeleSettings
import java.beans.PropertyChangeListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.swing.JComponent
import javax.swing.SwingConstants

/**
 * Renders a Mermaid file with Pele in an embedded browser, updating as the document changes,
 * and exports it as SVG through the page's peleExportSvg().
 */
class MermaidPreviewEditor(private val file: VirtualFile) : UserDataHolderBase(), FileEditor, SvgExporter {
    private val document: Document? = FileDocumentManager.getInstance().getDocument(file)
    private val browser: JBCefBrowser? = if (JBCefApp.isSupported()) JBCefBrowser() else null
    private val alarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, this)

    // Created before the page loads, so the page can call back into it.
    private val exportQuery: JBCefJSQuery? = browser?.let { JBCefJSQuery.create(it as JBCefBrowserBase) }
    private val pendingExports = ConcurrentHashMap<Int, (SvgResult) -> Unit>()
    private val nextExport = AtomicInteger()

    // Set once the page has loaded; scripts sent before then would be lost.
    @Volatile
    private var loaded = false

    @Volatile
    private var disposed = false

    private val component: JComponent = browser?.component
        ?: JBLabel("The Mermaid preview needs JCEF, which this IDE runtime does not support.", SwingConstants.CENTER)

    init {
        if (browser != null) {
            Disposer.register(this, browser)
            exportQuery?.let { query ->
                Disposer.register(this, query)
                query.addHandler { reply ->
                    onExported(reply)
                    null
                }
            }
            browser.jbCefClient.addLoadHandler(object : CefLoadHandlerAdapter() {
                override fun onLoadEnd(cefBrowser: CefBrowser, frame: CefFrame, httpStatusCode: Int) {
                    if (!frame.isMain) return
                    loaded = true
                    ApplicationManager.getApplication().invokeLater({ pushTheme(); pushSource() }) { disposed }
                }
            }, browser.cefBrowser)
            browser.jbCefClient.addRequestHandler(object : CefRequestHandlerAdapter() {
                override fun onBeforeBrowse(
                    cefBrowser: CefBrowser,
                    frame: CefFrame,
                    request: CefRequest,
                    userGesture: Boolean,
                    isRedirect: Boolean,
                ): Boolean {
                    if (!loaded) return false
                    // Diagram links open in the system browser; the preview never navigates away.
                    val url = request.url
                    if (userGesture && (url.startsWith("https://") || url.startsWith("http://") || url.startsWith("mailto:"))) {
                        BrowserUtil.browse(url)
                    }
                    return true
                }
            }, browser.cefBrowser)
            browser.loadHTML(PeleResources.previewHtml())

            document?.addDocumentListener(object : DocumentListener {
                override fun documentChanged(event: DocumentEvent) {
                    alarm.cancelAllRequests()
                    alarm.addRequest(::pushSource, UPDATE_DELAY_MS)
                }
            }, this)

            // A theme switch changes the editor colors before it installs the theme's fonts, so
            // the theme is pushed again once the switch is done.
            val bus = ApplicationManager.getApplication().messageBus.connect(this)
            bus.subscribe(EditorColorsManager.TOPIC, EditorColorsListener { pushTheme() })
            bus.subscribe(LafManagerListener.TOPIC, LafManagerListener { pushTheme() })
            bus.subscribe(PeleSettings.TOPIC, PeleSettings.Listener {
                run("peleSetLayout(${PeleSettings.getInstance().layoutJson()})")
            })
        }
    }

    private fun pushSource() {
        val text = document?.text ?: return
        run("peleSetSource(${PeleResources.jsString(text)})")
    }

    private fun pushTheme() {
        run("peleSetTheme(${PeleResources.jsString(PeleTheme.css())})")
    }

    override fun exportSvg(theme: ExportTheme, onResult: (SvgResult) -> Unit) {
        val query = exportQuery
        if (query == null) {
            onResult(SvgResult.Failed("The Pele preview needs JCEF, which this IDE runtime does not support."))
            return
        }
        if (!loaded) {
            onResult(SvgResult.Failed("The preview is still loading. Try again in a moment."))
            return
        }
        val id = nextExport.incrementAndGet()
        pendingExports[id] = onResult
        // The current text first: the preview redraws only after typing pauses.
        val text = document?.text ?: ""
        run(
            "(function () {" +
                "peleSetSource(" + PeleResources.jsString(text) + ");" +
                "var r = JSON.parse(peleExportSvg(" + PeleResources.jsString(theme.script) + "));" +
                "var reply = '" + id + ":' + (r.error !== undefined ? 'E' + r.error : 'S' + r.svg);" +
                query.inject("reply") +
                "})();",
        )
    }

    /** A reply from the page: `<id>:S<svg>` or `<id>:E<reason>`. */
    private fun onExported(reply: String) {
        val id = reply.substringBefore(':').toIntOrNull() ?: return
        val body = reply.substringAfter(':')
        val result = if (body.startsWith("S")) SvgResult.Svg(body.substring(1)) else SvgResult.Failed(body.removePrefix("E"))
        val callback = pendingExports.remove(id) ?: return
        ApplicationManager.getApplication().invokeLater({ callback(result) }) { disposed }
    }

    private fun run(script: String) {
        val cef = browser?.cefBrowser ?: return
        if (!loaded) return
        cef.executeJavaScript(script, cef.url, 0)
    }

    override fun getComponent(): JComponent = component
    override fun getPreferredFocusedComponent(): JComponent = component
    override fun getName(): String = "Preview"
    override fun getFile(): VirtualFile = file
    override fun setState(state: FileEditorState) {}
    override fun isModified(): Boolean = false
    override fun isValid(): Boolean = file.isValid
    override fun addPropertyChangeListener(listener: PropertyChangeListener) {}
    override fun removePropertyChangeListener(listener: PropertyChangeListener) {}
    override fun dispose() {
        disposed = true
    }

    private companion object {
        const val UPDATE_DELAY_MS = 150
    }
}
