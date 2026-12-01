package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflinePageDao {

    @Query("SELECT * FROM offline_pages ORDER BY collectedAt DESC")
    fun observeAllPages(): Flow<List<OfflinePageEntity>>

    @Query("SELECT COALESCE(SUM(bytesSize), 0) FROM offline_pages")
    fun observeTotalBytes(): Flow<Long>

    @Query("SELECT COUNT(*) FROM offline_pages")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT * FROM offline_pages WHERE id = :id LIMIT 1")
    fun observePageById(id: Long): Flow<OfflinePageEntity?>

    @Query("SELECT * FROM offline_pages WHERE id = :id LIMIT 1")
    suspend fun getPageById(id: Long): OfflinePageEntity?

    @Query("SELECT id FROM offline_pages WHERE url = :url LIMIT 1")
    suspend fun findIdByUrl(url: String): Long?

    @Query("SELECT localHtmlPath FROM offline_pages")
    suspend fun getAllHtmlPaths(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPage(page: OfflinePageEntity): Long

    @Query("UPDATE offline_pages SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: Long)

    @Query("UPDATE offline_pages SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun updateLastOpened(id: Long, timestamp: Long)

    @Query("DELETE FROM offline_pages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM offline_pages")
    suspend fun deleteAll()
}
