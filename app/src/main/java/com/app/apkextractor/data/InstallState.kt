package com.app.apkextractor.data

import kotlinx.coroutines.flow.MutableStateFlow

sealed interface InstallState {
    data object Idle : InstallState
    data class Preparing(val fileName: String, val percent: Int) : InstallState
    data object AwaitingConfirm : InstallState
    data class Success(val fileName: String) : InstallState
    data class Failed(val message: String) : InstallState
}

object InstallStateHolder {
    val state = MutableStateFlow<InstallState>(InstallState.Idle)
    fun reset() { state.value = InstallState.Idle }
}