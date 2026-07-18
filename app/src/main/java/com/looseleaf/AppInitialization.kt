package com.looseleaf

import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.storage.FileStorageManager

data class AppServices(
    val database: AppDatabase,
    val fileStorage: FileStorageManager
)

sealed interface AppInitializationState {
    data object Initializing : AppInitializationState
    data class Ready(val services: AppServices) : AppInitializationState
    data class Failed(val cause: Throwable) : AppInitializationState
}
