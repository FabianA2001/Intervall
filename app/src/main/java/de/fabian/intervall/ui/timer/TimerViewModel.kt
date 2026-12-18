package de.fabian.intervall.ui.timer

import androidx.lifecycle.ViewModel
import de.fabian.intervall.AppContainer
import de.fabian.intervall.domain.TimerState
import kotlinx.coroutines.flow.StateFlow

class TimerViewModel(private val container: AppContainer) : ViewModel() {
    private val controller = container.timer
    val state: StateFlow<TimerState> = controller.state

    fun toggle() = controller.toggle()
    fun next() = controller.next()
    fun previous() = controller.previous()
    fun addTime() = controller.addTime()
    fun stop() = controller.stop()
    fun dismissFinished() = controller.dismissFinished()

    fun restart() {
        val finished = state.value as? TimerState.Finished ?: return
        container.launcher.launch(finished.config, finished.source)
    }
}
