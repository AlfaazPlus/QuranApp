package com.quranapp.android.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.quranapp.android.db.DatabaseProvider
import com.quranapp.android.db.relations.SurahWithLocalizations
import com.quranapp.android.db.search.SearchHistoryDBHelper
import com.quranapp.android.db.search.SearchHistoryEntry
import com.quranapp.android.platform.Platform
import com.quranapp.android.search.CollectionSearchResult
import com.quranapp.android.search.ExclusiveVersesSearchProvider
import com.quranapp.android.search.FtsQueryBuilder
import com.quranapp.android.search.QuickLinkItem
import com.quranapp.android.search.SearchFilters
import com.quranapp.android.search.SearchFiltersStore
import com.quranapp.android.search.SearchIndexMonitor
import com.quranapp.android.search.SearchPagingSource
import com.quranapp.android.search.SearchQuickLinksParser
import com.quranapp.android.search.SearchResult
import com.quranapp.android.search.TranslationOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class QuranSearchViewModel() : AppViewModel() {
    companion object {
    }

    private val repository get() = DatabaseProvider.getQuranRepository()
    private val searchHistoryDb = SearchHistoryDBHelper()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _quranTextEnabled = MutableStateFlow(false)
    val quranTextEnabled: StateFlow<Boolean> = _quranTextEnabled

    private val _searchHistory = MutableStateFlow<List<SearchHistoryEntry>>(emptyList())
    val searchHistory: StateFlow<List<SearchHistoryEntry>> = _searchHistory

    private val _currentFilters = MutableStateFlow(SearchFilters())
    val currentFilters: StateFlow<SearchFilters> = _currentFilters

    private val _availableTranslations = MutableStateFlow<List<TranslationOption>>(emptyList())
    val availableTranslations: StateFlow<List<TranslationOption>> = _availableTranslations

    private val indexingFlow = SearchIndexMonitor.isIndexingFlow()
    val isSearchIndexing: StateFlow<Boolean> = indexingFlow.stateIn(
        viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )
    private val ftsIndexGeneration = MutableStateFlow(0)

    init {
        loadAvailableTranslations()

        viewModelScope.launch(Dispatchers.IO) {
            _currentFilters.value = SearchFiltersStore.readFirst()
        }

        viewModelScope.launch {
            var wasIndexing = false

            indexingFlow.collect { indexing ->
                if (wasIndexing && !indexing) {
                    ftsIndexGeneration.value += 1
                }

                wasIndexing = indexing
            }
        }
    }

    private val debouncedQuery = _searchQuery
        .debounce(200.milliseconds)
        .distinctUntilChanged()
        .shareIn(viewModelScope, started = SharingStarted.Lazily, replay = 1)

    val quickLinks: StateFlow<List<QuickLinkItem>> = debouncedQuery
        .mapLatest { query ->
            SearchQuickLinksParser.parse(repository, query)
        }
        .stateIn(
            viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = emptyList(),
        )

    val surahResults: StateFlow<List<SurahWithLocalizations>?> = debouncedQuery
        .mapLatest { query ->
            repository.searchSurahs(query)
        }
        .stateIn(
            viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = null,
        )

    val topicResults: StateFlow<List<CollectionSearchResult>> = debouncedQuery
        .mapLatest { query ->
            withContext(Dispatchers.IO) {
                ExclusiveVersesSearchProvider.search(query)
            }
        }
        .stateIn(
            viewModelScope,
            started = SharingStarted.Lazily,
            initialValue = emptyList(),
        )

    val searchResults: Flow<PagingData<SearchResult>> = combine(
        debouncedQuery,
        _quranTextEnabled,
        _currentFilters,
        ftsIndexGeneration,
    ) { query, sourceQuran, filters, _ ->
        Triple(query, sourceQuran, filters)
    }
        .flatMapLatest { [query, sourceQuran, filters] ->
            if (query.isBlank()) {
                return@flatMapLatest flowOf(PagingData.empty())
            }

            val paging = Platform.environment.deviceProfile.paging

            Pager(
                config = PagingConfig(
                    pageSize = paging.searchPageSize,
                    initialLoadSize = paging.searchPageSize,
                    prefetchDistance = paging.searchPrefetchDistance,
                    enablePlaceholders = false,
                )
            ) {
                SearchPagingSource(
                    query = query,
                    sourceQuran = sourceQuran,
                    filters = filters,
                )
            }.flow
        }
        .cachedIn(viewModelScope)

    fun onQueryChange(value: String, isQuranText: Boolean = false) {
        if (value.length > FtsQueryBuilder.MAX_QUERY_LENGTH) return

        _searchQuery.value = value

        if (isQuranText) {
            _quranTextEnabled.value = true
        }
    }

    fun toggleQuranTextEnabled(postRun: (Boolean) -> Unit) {
        val newValue = !_quranTextEnabled.value
        _quranTextEnabled.value = newValue

        postRun(newValue)
    }

    fun setFilters(filters: SearchFilters) {
        _currentFilters.value = filters
        viewModelScope.launch {
            SearchFiltersStore.write(filters)
        }
    }

    private fun loadAvailableTranslations() {
        viewModelScope.launch {
            val options = withContext(Dispatchers.IO) {
                DatabaseProvider.getTranslationRepository().let { repo ->
                    repo.getBooks()
                        .map { (slug, info) ->
                            TranslationOption(
                                slug = slug,
                                displayName = info.displayName,
                            )
                        }
                        .sortedBy { it.displayName.lowercase() }
                }
            }

            _availableTranslations.value = options
        }
    }

    fun refreshSearchHistory() {
        viewModelScope.launch {
            _searchHistory.value = withContext(Dispatchers.IO) {
                searchHistoryDb.getHistories("")
            }
        }
    }

    private fun commitSearchQuery(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            _searchHistory.value = withContext(Dispatchers.IO) {
                searchHistoryDb.addToHistory(trimmed)
                searchHistoryDb.getHistories("")
            }
        }
    }

    fun commitOnExplicitSubmit() {
        commitSearchQuery(_searchQuery.value)
    }

    fun commitOnIntentionalOutcome() {
        commitSearchQuery(_searchQuery.value)
    }

    fun commitSpecificQuery(text: String) {
        commitSearchQuery(text)
    }

    fun removeSearchHistory(id: Int) {
        viewModelScope.launch {
            _searchHistory.value = withContext(Dispatchers.IO) {
                searchHistoryDb.removeFromHistory(id)
                searchHistoryDb.getHistories("")
            }
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                searchHistoryDb.clearHistories()
            }
            _searchHistory.value = emptyList()
        }
    }

    override fun onCleared() {
        searchHistoryDb.close()
        super.onCleared()
    }

    fun historySuggestionsForDisplay(
        query: String,
        quickLinks: List<QuickLinkItem>,
    ): List<SearchHistoryEntry> {
        val q = query.trim()

        if (q.isEmpty() || quickLinks.isNotEmpty()) return emptyList()

        val ql = q.lowercase()
        val filtered = _searchHistory.value
            .asSequence()
            .filter { it.text.lowercase() != ql }
            .filter { it.text.contains(q, ignoreCase = true) }
            .toList()

        val prefix = filtered.filter { it.text.startsWith(q, ignoreCase = true) }
        val rest = filtered.filter { !it.text.startsWith(q, ignoreCase = true) }

        return (prefix + rest).distinctBy { it.id }.take(5)
    }
}
