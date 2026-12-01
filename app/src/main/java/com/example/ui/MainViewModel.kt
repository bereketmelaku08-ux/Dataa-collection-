package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.OfflinePageEntity
import com.example.data.network.ConnectionType
import com.example.data.network.NetworkMonitor
import com.example.data.network.NetworkStatus
import com.example.data.network.SeedUrl
import com.example.data.network.StarterPacks
import com.example.data.network.WebPageCollector
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.VaultRepository
import com.example.util.Formatters
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CollectionProgress(
    val isCollecting: Boolean = false,
    val currentTitle: String = "",
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val successCount: Int = 0,
    val failedCount: Int = 0,
    val sessionBytesCollected: Long = 0L
)

private data class StatusBanner(
    val message: String? = null,
    val isError: Boolean = false
)

private data class CoreSnapshot(
    val network: NetworkStatus,
    val wifiOnly: Boolean,
    val offlineMode: Boolean,
    val fontSize: Float,
    val totalBytes: Long,
    val totalCount: Int,
    val pages: List<OfflinePageEntity>
)

private data class InputStateSnapshot(
    val searchQuery: String,
    val selectedCategory: String,
    val customUrlInput: String,
    val queuedUrls: List<String>,
    val includeLinkedPages: Boolean,
    val progress: CollectionProgress,
    val status: StatusBanner
)

data class VaultUiState(
    val networkStatus: NetworkStatus = NetworkStatus(),
    val wifiOnlyCollection: Boolean = true,
    val offlineDataModeActive: Boolean = false,
    val readerFontSizeSp: Float = 17f,
    val totalStoredBytes: Long = 0L,
    val totalSavedPages: Int = 0,
    val allPages: List<OfflinePageEntity> = emptyList(),
    val filteredPages: List<OfflinePageEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = StarterPacks.CATEGORY_ALL,
    val customUrlInput: String = "",
    val queuedUrls: List<String> = emptyList(),
    val includeLinkedPages: Boolean = true,
    val progress: CollectionProgress = CollectionProgress(),
    val statusMessage: String? = null,
    val isErrorStatus: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val networkMonitor = NetworkMonitor(application)
    private val collector = WebPageCollector(application)
    private val database = AppDatabase.getInstance(application)
    private val preferences = UserPreferencesRepository(application)
    private val repository = VaultRepository(
        dao = database.offlinePageDao(),
        collector = collector,
        preferences = preferences
    )

    private val searchQueryFlow = MutableStateFlow("")
    private val selectedCategoryFlow = MutableStateFlow(StarterPacks.CATEGORY_ALL)
    private val customUrlInputFlow = MutableStateFlow("")
    private val queuedUrlsFlow = MutableStateFlow<List<String>>(emptyList())
    private val includeLinkedPagesFlow = MutableStateFlow(true)
    private val progressFlow = MutableStateFlow(CollectionProgress())
    private val statusMessageFlow = MutableStateFlow(StatusBanner())

    private var activeJob: Job? = null

    private val coreSnapshotFlow = combine(
        networkMonitor.networkStatus,
        repository.wifiOnlyCollection,
        repository.offlineDataModeActive,
        repository.readerFontSizeSp,
        repository.totalBytes,
        repository.totalCount,
        repository.allPages
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CoreSnapshot(
            network = values[0] as NetworkStatus,
            wifiOnly = values[1] as Boolean,
            offlineMode = values[2] as Boolean,
            fontSize = values[3] as Float,
            totalBytes = values[4] as Long,
            totalCount = values[5] as Int,
            pages = values[6] as List<OfflinePageEntity>
        )
    }

    private val inputSnapshotFlow = combine(
        searchQueryFlow,
        selectedCategoryFlow,
        customUrlInputFlow,
        queuedUrlsFlow,
        includeLinkedPagesFlow,
        progressFlow,
        statusMessageFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        InputStateSnapshot(
            searchQuery = values[0] as String,
            selectedCategory = values[1] as String,
            customUrlInput = values[2] as String,
            queuedUrls = values[3] as List<String>,
            includeLinkedPages = values[4] as Boolean,
            progress = values[5] as CollectionProgress,
            status = values[6] as StatusBanner
        )
    }

    val uiState: StateFlow<VaultUiState> = combine(
        coreSnapshotFlow,
        inputSnapshotFlow
    ) { core, input ->
        val q = input.searchQuery.trim()
        val filtered = core.pages.filter { page ->
            val matchesCategory = when (input.selectedCategory) {
                StarterPacks.CATEGORY_ALL -> true
                StarterPacks.CATEGORY_FAVORITES -> page.isFavorite
                else -> page.category == input.selectedCategory
            }
            val matchesQuery = q.isEmpty() ||
                page.title.contains(q, ignoreCase = true) ||
                page.domain.contains(q, ignoreCase = true) ||
                page.summary.contains(q, ignoreCase = true) ||
                page.plainText.contains(q, ignoreCase = true)
            matchesCategory && matchesQuery
        }

        VaultUiState(
            networkStatus = core.network,
            wifiOnlyCollection = core.wifiOnly,
            offlineDataModeActive = core.offlineMode,
            readerFontSizeSp = core.fontSize,
            totalStoredBytes = core.totalBytes,
            totalSavedPages = core.totalCount,
            allPages = core.pages,
            filteredPages = filtered,
            searchQuery = input.searchQuery,
            selectedCategory = input.selectedCategory,
            customUrlInput = input.customUrlInput,
            queuedUrls = input.queuedUrls,
            includeLinkedPages = input.includeLinkedPages,
            progress = input.progress,
            statusMessage = input.status.message,
            isErrorStatus = input.status.isError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VaultUiState()
    )

    fun observePage(id: Long): Flow<OfflinePageEntity?> = repository.observePage(id)

    fun onSearchQueryChange(query: String) {
        searchQueryFlow.value = query
    }

    fun onCategorySelected(category: String) {
        selectedCategoryFlow.value = category
    }

    fun onCustomUrlChanged(url: String) {
        customUrlInputFlow.value = url
    }

    fun onToggleIncludeLinkedPages(enabled: Boolean) {
        includeLinkedPagesFlow.value = enabled
    }

    fun addCurrentUrlToQueue() {
        val raw = customUrlInputFlow.value.trim()
        if (raw.isBlank()) {
            statusMessageFlow.value = StatusBanner("መጀመሪያ ሊንክ (URL) ያስገቡ ወይም 'ለጥፍ' ይንኩ።", true)
            return
        }
        val currentQueue = queuedUrlsFlow.value
        if (!currentQueue.contains(raw)) {
            queuedUrlsFlow.value = currentQueue + raw
        }
        customUrlInputFlow.value = ""
        statusMessageFlow.value = StatusBanner("ሊንኩ ወደ ዝርዝር ገብቷል — 'ጀምር' ሲነኩ ይወርዳል።", false)
    }

    fun removeQueuedUrl(url: String) {
        queuedUrlsFlow.update { list -> list.filterNot { it == url } }
    }

    fun clearStatusMessage() {
        statusMessageFlow.value = StatusBanner()
    }

    fun showStatus(message: String, isError: Boolean = false) {
        statusMessageFlow.value = StatusBanner(message, isError)
    }

    fun toggleOfflineDataMode(active: Boolean) {
        viewModelScope.launch {
            repository.setOfflineDataMode(active)
            if (active) {
                val count = uiState.value.totalSavedPages
                val sizeLabel = Formatters.formatBytes(uiState.value.totalStoredBytes)
                statusMessageFlow.value = if (count > 0) {
                    StatusBanner(
                        "ዳታ አብርተዋል! $count የተከማቹ ገጾች ($sizeLabel) ያለ ኢንተርኔት ለማንበብ ዝግጁ ናቸው።",
                        false
                    )
                } else {
                    StatusBanner(
                        "ዳታ አብርተዋል፣ ግን ገና የተከማቸ ገጽ የለም። በዋይፋይ ሊንክ አስገብተው 'ጀምር' ይበሉ።",
                        true
                    )
                }
            } else {
                statusMessageFlow.value = StatusBanner("የኦፍላይን ዳታ ሁነታ ጠፍቷል።", false)
            }
        }
    }

    fun toggleWifiOnly(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWifiOnly(enabled)
        }
    }

    fun adjustReaderFontSize(delta: Float) {
        viewModelScope.launch {
            repository.setReaderFontSize(uiState.value.readerFontSizeSp + delta)
        }
    }

    fun startCollectingFromPasteOrQueue() {
        val typedUrl = customUrlInputFlow.value.trim()
        val queued = queuedUrlsFlow.value
        val urlsToCollect = buildList {
            addAll(queued)
            if (typedUrl.isNotBlank() && !queued.contains(typedUrl)) {
                add(typedUrl)
            }
        }

        if (urlsToCollect.isNotEmpty()) {
            val seeds = urlsToCollect.map { url ->
                SeedUrl(
                    url = url,
                    label = url.removePrefix("https://").removePrefix("http://").take(40),
                    category = StarterPacks.CATEGORY_WEB
                )
            }
            collectSeeds(
                initialSeeds = seeds,
                crawlSubLinks = includeLinkedPagesFlow.value,
                clearPasteAndQueue = true
            )
            return
        }

        val existing = uiState.value.allPages
        if (existing.isEmpty()) {
            statusMessageFlow.value = StatusBanner(
                "መጀመሪያ ከጎግል ያመጡትን ሊንክ (URL) ከላይ ባለው ሳጥን ውስጥ 'ለጥፍ' ይበሉ።",
                true
            )
            return
        }
        val seeds = existing.map {
            SeedUrl(url = it.url, label = it.title, category = it.category)
        }
        collectSeeds(initialSeeds = seeds, crawlSubLinks = false, clearPasteAndQueue = false)
    }

    fun stopCollection() {
        activeJob?.cancel()
        activeJob = null
        progressFlow.update { it.copy(isCollecting = false, currentTitle = "") }
        statusMessageFlow.value = StatusBanner("ዳታ መሰብሰብ ቆሟል። እስካሁን የወረዱት ገጾች ተቀምጠዋል።", false)
    }

    private fun collectSeeds(
        initialSeeds: List<SeedUrl>,
        crawlSubLinks: Boolean,
        clearPasteAndQueue: Boolean
    ) {
        if (progressFlow.value.isCollecting) {
            statusMessageFlow.value = StatusBanner("ዳታ በመሰብሰብ ላይ ነው — እባክዎ ትንሽ ይጠብቁ።", false)
            return
        }

        networkMonitor.refresh()
        val currentNet = networkMonitor.networkStatus.value
        val wifiOnly = uiState.value.wifiOnlyCollection

        if (!currentNet.hasInternet || currentNet.connectionType == ConnectionType.OFFLINE) {
            statusMessageFlow.value = StatusBanner(
                "ኢንተርኔት የለም! ዳታ ለመሰብሰብ መጀመሪያ ዋይፋይ (Wi-Fi) ያገናኙ።",
                true
            )
            return
        }

        if (wifiOnly && !currentNet.isWifiOrUnmetered) {
            statusMessageFlow.value = StatusBanner(
                "አሁን የተገናኘው በሞባይል ዳታ ነው። 'በዋይፋይ ብቻ' ስለበራ ዋይፋይ ያብሩ ወይም ማስተካከያ ውስጥ ይቀይሩ።",
                true
            )
            return
        }

        activeJob = viewModelScope.launch {
            if (uiState.value.offlineDataModeActive) {
                repository.setOfflineDataMode(false)
            }

            val pendingQueue = ArrayDeque<SeedUrl>(initialSeeds)
            val visitedUrls = HashSet<String>()
            var totalPlanned = pendingQueue.size
            var completed = 0
            var success = 0
            var failed = 0
            var sessionBytes = 0L

            progressFlow.value = CollectionProgress(
                isCollecting = true,
                currentTitle = pendingQueue.firstOrNull()?.label.orEmpty(),
                completedCount = 0,
                totalCount = totalPlanned,
                successCount = 0,
                failedCount = 0,
                sessionBytesCollected = 0L
            )
            statusMessageFlow.value = StatusBanner()

            while (pendingQueue.isNotEmpty()) {
                val seed = pendingQueue.removeFirst()
                if (!visitedUrls.add(seed.url)) continue

                progressFlow.update {
                    it.copy(
                        currentTitle = seed.label,
                        totalCount = totalPlanned
                    )
                }

                val shouldDiscover = crawlSubLinks && visitedUrls.size <= initialSeeds.size
                val result = repository.collectAndStoreUrl(seed, discoverSubLinks = shouldDiscover)

                result.onSuccess { outcome ->
                    success++
                    sessionBytes += outcome.page.bytesSize
                    if (shouldDiscover && outcome.discoveredLinks.isNotEmpty()) {
                        for (link in outcome.discoveredLinks) {
                            if (!visitedUrls.contains(link) &&
                                pendingQueue.none { it.url == link } &&
                                totalPlanned < 20
                            ) {
                                pendingQueue.addLast(
                                    SeedUrl(
                                        url = link,
                                        label = link.removePrefix("https://").removePrefix("http://").take(40),
                                        category = StarterPacks.CATEGORY_WEB
                                    )
                                )
                                totalPlanned++
                            }
                        }
                    }
                }.onFailure {
                    failed++
                }

                completed++
                progressFlow.update {
                    it.copy(
                        completedCount = completed,
                        totalCount = totalPlanned,
                        successCount = success,
                        failedCount = failed,
                        sessionBytesCollected = sessionBytes
                    )
                }
            }

            if (clearPasteAndQueue && success > 0) {
                customUrlInputFlow.value = ""
                queuedUrlsFlow.value = emptyList()
            }

            progressFlow.update { it.copy(isCollecting = false, currentTitle = "") }
            statusMessageFlow.value = when {
                success > 0 && failed == 0 ->
                    StatusBanner(
                        "$success ገጾች (${Formatters.formatBytes(sessionBytes)}) ተሰብስበው ተቀምጠዋል! አሁን ያለ ኢንተርኔት ማየት ይችላሉ።",
                        false
                    )
                success > 0 ->
                    StatusBanner(
                        "$success ገጾች ተሰብስበዋል (${Formatters.formatBytes(sessionBytes)})፣ $failed አልተገኙም።",
                        false
                    )
                else ->
                    StatusBanner(
                        "ሊንኩን ማውረድ አልተቻለም። የሊንኩን ትክክለኛነት ወይም ዋይፋይዎን ያረጋግጡ።",
                        true
                    )
            }
        }
    }

    suspend fun findSavedPageIdForUrl(url: String): Long? =
        repository.findSavedPageIdByUrl(url)

    fun markOpened(id: Long) {
        viewModelScope.launch {
            repository.markOpened(id)
        }
    }

    fun toggleFavorite(id: Long) {
        viewModelScope.launch {
            repository.toggleFavorite(id)
        }
    }

    fun deletePage(page: OfflinePageEntity) {
        viewModelScope.launch {
            repository.deletePage(page)
            statusMessageFlow.value = StatusBanner("'${page.title}' ከተከማቸ ዳታ ተሰርዟል።", false)
        }
    }

    fun clearAllStoredData() {
        viewModelScope.launch {
            repository.clearAll()
            statusMessageFlow.value = StatusBanner("ሁሉም የተከማቸ ዳታ ጸድቷል።", false)
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.unregister()
    }
}
