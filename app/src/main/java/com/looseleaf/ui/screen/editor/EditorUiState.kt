package com.looseleaf.ui.screen.editor

/**
 * Immutable editor state owned by [EditorViewModel].
 */
data class EditorUiState(
    val title: String = "",
    val content: String = "",
    val saveState: SaveState = SaveState.Loading
)

/**
 * Visible durable-save lifecycle for the editor app bar.
 */
sealed class SaveState {
    data object Loading : SaveState()
    data object Editing : SaveState()
    data object Saving : SaveState()
    data object Saved : SaveState()
    data class Failed(val messageResId: Int) : SaveState()
}
