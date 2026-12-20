package com.evrx.gatsu.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey val uri: String,
    val name: String,
    val mimeType: String?,
    val extension: String?,
    val lastPage: Int = 0,
    val pageCount: Int = 0,
    val lastOpenedAt: Long = System.currentTimeMillis()
)
