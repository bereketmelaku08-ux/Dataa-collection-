package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "offline_pages",
    indices = [Index(value = ["url"], unique = true)]
)
data class OfflinePageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val domain: String,
    val category: String,
    val summary: String,
    val plainText: String,
    val localHtmlPath: String,
    val bytesSize: Long,
    val isFavorite: Boolean = false,
    val collectedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long? = null
)
