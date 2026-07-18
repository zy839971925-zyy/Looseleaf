package com.looseleaf.data.dao

import androidx.room.*
import com.looseleaf.data.entity.TagEntity

/**
 * 标签 DAO
 */
@Dao
interface TagDao {

    @Query("SELECT * FROM tags WHERE pageId = :pageId")
    suspend fun getTagsByPage(pageId: Long): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: TagEntity): Long

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @Query("DELETE FROM tags WHERE pageId = :pageId")
    suspend fun deleteTagsByPage(pageId: Long)

    @Query("SELECT * FROM tags")
    suspend fun getAllTags(): List<TagEntity>

    @Query("UPDATE tags SET name = :name WHERE id = :id")
    suspend fun updateTagName(id: Long, name: String)

    @Query("DELETE FROM tags")
    suspend fun deleteAllTags()
}
