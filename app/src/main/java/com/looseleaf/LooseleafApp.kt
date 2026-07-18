package com.looseleaf

import android.app.Application
import android.util.Log
import androidx.room.Room
import com.looseleaf.data.database.AppDatabase
import com.looseleaf.data.repository.SettingRepository
import com.looseleaf.data.storage.FileStorageManager
import com.looseleaf.ui.theme.publishPersistedAppearancePreferences
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Looseleaf 应用程序入口
 * 在后台初始化数据库和文件存储，并向 UI 暴露可观察的初始化状态
 */
class LooseleafApp : Application() {

    companion object {
        private const val TAG = "LooseleafApp"
        private const val DATABASE_FILE_NAME = "looseleaf_database"

        @JvmStatic
        lateinit var INSTANCE: LooseleafApp
            private set

        @JvmStatic
        fun getDatabase(): AppDatabase = INSTANCE.requireServices().database

        @JvmStatic
        fun getFileStorage(): FileStorageManager = INSTANCE.requireServices().fileStorage
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val servicesResult = CompletableDeferred<AppServices>()
    private val _initializationState =
        MutableStateFlow<AppInitializationState>(AppInitializationState.Initializing)

    val initializationState: StateFlow<AppInitializationState> =
        _initializationState.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        INSTANCE = this
        initializeServices()
    }

    suspend fun awaitServices(): AppServices = servicesResult.await()

    private fun requireServices(): AppServices {
        return when (val state = initializationState.value) {
            is AppInitializationState.Ready -> state.services
            is AppInitializationState.Failed -> throw IllegalStateException(
                "Looseleaf services failed to initialize",
                state.cause
            )
            AppInitializationState.Initializing -> throw IllegalStateException(
                "Looseleaf services are still initializing"
            )
        }
    }

    private fun initializeServices() {
        applicationScope.launch {
            var database: AppDatabase? = null
            try {
                database = Room.databaseBuilder(
                    applicationContext,
                    AppDatabase::class.java,
                    DATABASE_FILE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                database.openHelper.writableDatabase

                val services = AppServices(
                    database = database,
                    fileStorage = FileStorageManager(applicationContext)
                )
                // Apply saved theme / reduced motion / font size before first UI frame.
                try {
                    publishPersistedAppearancePreferences(
                        SettingRepository(database.settingDao())
                    )
                } catch (prefError: Throwable) {
                    Log.w(TAG, "Failed to publish appearance preferences", prefError)
                }
                _initializationState.value = AppInitializationState.Ready(services)
                servicesResult.complete(services)
            } catch (error: CancellationException) {
                database?.close()
                servicesResult.cancel(error)
                throw error
            } catch (error: Throwable) {
                database?.close()
                Log.e(TAG, "Application services failed to initialize", error)
                _initializationState.value = AppInitializationState.Failed(error)
                servicesResult.completeExceptionally(error)
            }
        }
    }
}
