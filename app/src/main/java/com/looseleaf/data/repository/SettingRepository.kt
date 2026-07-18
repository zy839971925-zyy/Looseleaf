package com.looseleaf.data.repository

import com.looseleaf.data.dao.SettingDao
import com.looseleaf.data.entity.SettingEntity

/**
 * 设置仓库
 */
class SettingRepository(private val dao: SettingDao) {

    suspend fun getString(key: String, default: String = ""): String {
        val entity = dao.getSetting(key)
        return entity?.value ?: default
    }

    suspend fun getInt(key: String, default: Int = 0): Int {
        val entity = dao.getSetting(key)
        return entity?.value?.toIntOrNull() ?: default
    }

    suspend fun getBoolean(key: String, default: Boolean = false): Boolean {
        val entity = dao.getSetting(key)
        return entity?.value?.toBoolean() ?: default
    }

    suspend fun setString(key: String, value: String) {
        dao.upsertSetting(SettingEntity(key, value))
    }

    suspend fun setInt(key: String, value: Int) {
        dao.upsertSetting(SettingEntity(key, value.toString()))
    }

    suspend fun setBoolean(key: String, value: Boolean) {
        dao.upsertSetting(SettingEntity(key, value.toString()))
    }

    suspend fun delete(key: String) {
        dao.deleteSetting(key)
    }
}
