package com.looseleaf.domain.model

import com.looseleaf.data.entity.NotebookEntity
import com.looseleaf.data.entity.PageEntity

/**
 * Domain model for a notebook. Maps from [NotebookEntity] for UI consumption.
 */
data class Notebook(
    val id: Long,
    val name: String,
    val coverColor: Int,
    val coverImageUri: String? = null,
    val sortOrder: Int = 0,
    val pageCount: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Domain model for a page. Maps from [PageEntity] for UI consumption.
 */
data class Page(
    val id: Long,
    val notebookId: Long,
    val title: String,
    val fileName: String = "",
    val sortOrder: Int = 0,
    val wordCount: Int = 0,
    val tagIds: String = "[]",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

fun NotebookEntity.toDomain(): Notebook = Notebook(
    id = id,
    name = name,
    coverColor = coverColor,
    coverImageUri = coverImageUri,
    sortOrder = sortOrder,
    pageCount = pageCount,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun PageEntity.toDomain(): Page = Page(
    id = id,
    notebookId = notebookId,
    title = title,
    fileName = fileName,
    sortOrder = sortOrder,
    wordCount = wordCount,
    tagIds = tagIds,
    createdAt = createdAt,
    updatedAt = updatedAt
)
