package com.example.data.repository

import com.example.data.local.OfflinePageDao
import com.example.data.local.OfflinePageEntity
import com.example.data.network.CollectedPageData
import com.example.data.network.SeedUrl
import com.example.data.network.WebPageCollector
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow

data class StoredCollectionOutcome(
    val page: OfflinePageEntity,
    val discoveredLinks: List<String>
)

class VaultRepository(
    private val dao: OfflinePageDao,
    private val collector: WebPageCollector,
    private val preferences: UserPreferencesRepository
) {
    val allPages: Flow<List<OfflinePageEntity>> = dao.observeAllPages()
    val totalBytes: Flow<Long> = dao.observeTotalBytes()
    val totalCount: Flow<Int> = dao.observeTotalCount()

    val wifiOnlyCollection: Flow<Boolean> = preferences.wifiOnlyCollection
    val offlineDataModeActive: Flow<Boolean> = preferences.offlineDataModeActive
    val readerFontSizeSp: Flow<Float> = preferences.readerFontSizeSp

    fun observePage(id: Long): Flow<OfflinePageEntity?> = dao.observePageById(id)

    suspend fun findSavedPageIdByUrl(url: String): Long? = dao.findIdByUrl(url)

    suspend fun collectAndStoreUrl(
        seed: SeedUrl,
        discoverSubLinks: Boolean = false
    ): Result<StoredCollectionOutcome> {
        val result = collector.collectUrl(
            rawUrl = seed.url,
            fallbackLabel = seed.label,
            category = seed.category,
            discoverSubLinks = discoverSubLinks
        )
        return result.map { collected ->
            val saved = saveCollectedPage(collected)
            StoredCollectionOutcome(
                page = saved,
                discoveredLinks = collected.discoveredLinks
            )
        }
    }

    private suspend fun saveCollectedPage(collected: CollectedPageData): OfflinePageEntity {
        val entity = OfflinePageEntity(
            url = collected.url,
            title = collected.title,
            domain = collected.domain,
            category = collected.category,
            summary = collected.summary,
            plainText = collected.plainText,
            localHtmlPath = collected.localHtmlPath,
            bytesSize = collected.bytesSize,
            collectedAt = System.currentTimeMillis()
        )
        val rowId = dao.upsertPage(entity)
        return entity.copy(id = rowId)
    }

    suspend fun markOpened(id: Long) {
        dao.updateLastOpened(id, System.currentTimeMillis())
    }

    suspend fun toggleFavorite(id: Long) {
        dao.toggleFavorite(id)
    }

    suspend fun deletePage(page: OfflinePageEntity) {
        collector.deleteLocalFile(page.localHtmlPath)
        dao.deleteById(page.id)
    }

    suspend fun clearAll() {
        collector.clearAllFiles()
        dao.deleteAll()
    }

    suspend fun setWifiOnly(enabled: Boolean) = preferences.setWifiOnlyCollection(enabled)
    suspend fun setOfflineDataMode(active: Boolean) = preferences.setOfflineDataModeActive(active)
    suspend fun setReaderFontSize(sizeSp: Float) = preferences.setReaderFontSizeSp(sizeSp)
}
