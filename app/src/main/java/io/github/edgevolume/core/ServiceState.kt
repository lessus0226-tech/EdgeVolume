package io.github.edgevolume.core

import java.util.concurrent.CopyOnWriteArraySet

enum class ServiceState {
    STOPPED,
    ACTIVE,
    PAUSED
}

object ServiceStateHolder {
    @Volatile
    var current: ServiceState = ServiceState.STOPPED
        private set

    private val listeners = CopyOnWriteArraySet<(ServiceState) -> Unit>()

    fun update(newState: ServiceState) {
        if (current != newState) {
            current = newState
            listeners.forEach { it(newState) }
        }
    }

    fun addListener(listener: (ServiceState) -> Unit) {
        listeners.add(listener)
        listener(current)
    }

    fun removeListener(listener: (ServiceState) -> Unit) {
        listeners.remove(listener)
    }
}
