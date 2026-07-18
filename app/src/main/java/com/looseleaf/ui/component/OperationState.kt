package com.looseleaf.ui.component

sealed interface OperationState<out T> {
    data object Idle : OperationState<Nothing>
    data class Running(val labelResId: Int) : OperationState<Nothing>
    data class Succeeded<T>(val value: T) : OperationState<T>
    data class Failed(val messageResId: Int, val cause: Throwable? = null) : OperationState<Nothing>
}
