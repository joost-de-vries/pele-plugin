package pele.mermaid.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.util.messages.Topic

/** How the previews lay out diagrams, for all projects. */
@Service(Service.Level.APP)
@State(name = "PeleMermaid", storages = [Storage("pele-mermaid.xml")])
class PeleSettings : SimplePersistentStateComponent<PeleSettings.State>(State()) {

    class State : BaseState() {
        /** Whether a diagram that runs across may run down when the pane is narrow (Pele's autoDirection). */
        var autoDirection by property(true)

        /** The pane width, in pixels, below which it does (Pele's directionBreakpoint). */
        var directionBreakpoint by property(DEFAULT_BREAKPOINT)
    }

    /** Sets the layout, and tells open previews. */
    fun setLayout(autoDirection: Boolean, directionBreakpoint: Int) {
        if (autoDirection == state.autoDirection && directionBreakpoint == state.directionBreakpoint) return
        state.autoDirection = autoDirection
        state.directionBreakpoint = directionBreakpoint
        ApplicationManager.getApplication().messageBus.syncPublisher(TOPIC).layoutChanged()
    }

    /** The layout as the preview scripts take it: a JSON object of Pele render options. */
    fun layoutJson(): String =
        """{"autoDirection":${state.autoDirection},"directionBreakpoint":${state.directionBreakpoint}}"""

    /** A script that gives the preview scripts the layout, run before them. */
    fun layoutScript(): String = "window.peleLayout = ${layoutJson()};"

    fun interface Listener {
        fun layoutChanged()
    }

    companion object {
        const val DEFAULT_BREAKPOINT = 640
        val WIDTHS = 100..4000

        @Topic.AppLevel
        val TOPIC: Topic<Listener> = Topic(Listener::class.java, Topic.BroadcastDirection.NONE)

        fun getInstance(): PeleSettings = service()
    }
}
