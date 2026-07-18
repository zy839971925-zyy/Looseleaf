package com.looseleaf.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.looseleaf.data.dao.*
import com.looseleaf.data.entity.*

/**
 * Room 数据库主类
 * 管理所有实体和 DAO 的生命周期
 */
@Database(
    entities = [
        NotebookEntity::class,
        PageEntity::class,
        TagEntity::class,
        SettingEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun notebookDao(): NotebookDao
    abstract fun pageDao(): PageDao
    abstract fun tagDao(): TagDao
    abstract fun settingDao(): SettingDao

    companion object {
        const val DATABASE_VERSION = 1
        const val DATABASE_NAME = "looseleaf.db"
    }
}
