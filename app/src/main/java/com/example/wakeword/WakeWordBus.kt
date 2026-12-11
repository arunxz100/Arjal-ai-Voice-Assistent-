package com.example.wakeword

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class WakeWordEvent(
    val detectedPhrase: String,
    val trailingCommand: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class WakeWordServiceState(
    val isRunning: Boolean = false,
    val isPausedForAssistant: Boolean = false,
    val statusMessage: String = "Off",
    val lastDetectedPhrase: String? = null
)

object WakeWordBus {
    private val _events = MutableSharedFlow<WakeWordEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<WakeWordEvent> = _events.asSharedFlow()

    private val _serviceState = MutableStateFlow(WakeWordServiceState())
    val serviceState: StateFlow<WakeWordServiceState> = _serviceState.asStateFlow()

    fun emitWakeWord(event: WakeWordEvent) {
        _serviceState.value = _serviceState.value.copy(
            lastDetectedPhrase = event.detectedPhrase
        )
        _events.tryEmit(event)
    }

    fun updateState(transform: (WakeWordServiceState) -> WakeWordServiceState) {
        _serviceState.value = transform(_serviceState.value)
    }
}
