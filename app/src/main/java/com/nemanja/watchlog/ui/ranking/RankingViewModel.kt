package com.nemanja.watchlog.ui.ranking

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.AddBlock
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.RankableItem
import com.nemanja.watchlog.domain.model.RankedType
import com.nemanja.watchlog.domain.model.RankingDetail
import com.nemanja.watchlog.domain.model.RankingKind
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.model.rankingSuggestions
import com.nemanja.watchlog.domain.model.searchType
import com.nemanja.watchlog.domain.model.toRankable
import com.nemanja.watchlog.domain.repository.FavoriteRepository
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.RankingRepository
import com.nemanja.watchlog.domain.repository.TvFavoriteRepository
import com.nemanja.watchlog.domain.repository.TvProgressRepository
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import com.nemanja.watchlog.ui.navigation.RankingRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RankingUiState(
    val detail: RankingDetail? = null,
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    /** The catalog the add sheet is searching; fixed by the ranking unless it takes both. */
    val searchType: RankedType = RankedType.MOVIE,
    val results: List<RankableItem> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: ErrorKind? = null,
    /** Shown while nothing is typed: the user's favorites and best rated, minus what is already ranked. */
    val suggestions: List<RankableItem> = emptyList(),
    /** Why the last "add" did not go through. */
    val addBlock: AddBlock? = null
) {
    val isSearchActive: Boolean get() = searchQuery.isNotBlank()
}

@OptIn(FlowPreview::class)
@HiltViewModel
class RankingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: RankingRepository,
    private val movieRepository: MovieRepository,
    private val tvRepository: TvRepository,
    favoriteRepository: FavoriteRepository,
    tvFavoriteRepository: TvFavoriteRepository,
    watchedRepository: WatchedRepository,
    tvProgressRepository: TvProgressRepository
) : ViewModel() {

    private val rankingId: Long = savedStateHandle.toRoute<RankingRoute>().rankingId

    private val detail = repository.observeRanking(rankingId)
    private val rankingKind = detail.map { it?.ranking?.kind ?: RankingKind.MIXED }.distinctUntilChanged()

    private val searchQuery = MutableStateFlow("")
    private val preferredType = MutableStateFlow(RankedType.MOVIE)
    private val results = MutableStateFlow<List<RankableItem>>(emptyList())
    private val isSearching = MutableStateFlow(false)
    private val searchError = MutableStateFlow<ErrorKind?>(null)
    private val addBlock = MutableStateFlow<AddBlock?>(null)

    /** The catalog the sheet is searching right now. */
    private val searchType = combine(rankingKind, preferredType) { kind, preferred -> kind.searchType(preferred) }.distinctUntilChanged()

    init {
        viewModelScope.launch {
            // Typing is debounced; switching between Movies and Shows searches again straight away.
            combine(searchQuery.debounce(400).distinctUntilChanged(), searchType) { query, type -> query to type }
                .collectLatest { (query, type) ->
                    if (query.isBlank()) {
                        results.value = emptyList()
                        searchError.value = null
                        isSearching.value = false
                    } else {
                        runSearch(query, type)
                    }
                }
        }
    }

    private suspend fun runSearch(query: String, type: RankedType) {
        isSearching.value = true
        searchError.value = null
        val failure = when (type) {
            RankedType.MOVIE -> movieRepository.searchMovies(query).fold(
                onSuccess = { page -> results.value = page.items.map { it.toRankable() }; null },
                onFailure = { it }
            )

            RankedType.SHOW -> tvRepository.searchShows(query).fold(
                onSuccess = { page -> results.value = page.items.map { it.toRankable() }; null },
                onFailure = { it }
            )
        }
        failure?.let { searchError.value = it.errorKind() }
        isSearching.value = false
    }

    fun retrySearch() {
        val query = searchQuery.value
        if (query.isNotBlank()) viewModelScope.launch { runSearch(query, searchType.first()) }
    }

    private val favorites = combine(favoriteRepository.observeFavorites(), tvFavoriteRepository.observeFavorites()) { movies, shows ->
        movies.map { it.movie.toRankable() } + shows.map { it.show.toRankable() }
    }

    /** Everything the user gave a personal rating: a watch's rating (best one per movie) and a show's note. */
    private val rated = combine(watchedRepository.observeHistory(), tvProgressRepository.observeLibrary()) { history, library ->
        history.mapNotNull { entry -> entry.rating?.let { entry.movie.toRankable() to it } } +
            library.mapNotNull { item -> item.note?.rating?.let { item.show.toRankable() to it } }
    }

    private val suggestions = combine(detail, favorites, rated) { current, favoriteItems, ratedItems ->
        current?.let { rankingSuggestions(it.ranking.kind, it.entries, favoriteItems, ratedItems) }.orEmpty()
    }

    val uiState: StateFlow<RankingUiState> = combine(
        detail,
        combine(searchQuery, searchType) { query, type -> query to type },
        combine(results, isSearching, searchError) { found, searching, error -> Triple(found, searching, error) },
        suggestions,
        addBlock
    ) { current, query, search, suggested, block ->
        RankingUiState(
            detail = current,
            isLoading = false,
            searchQuery = query.first,
            searchType = query.second,
            results = search.first,
            isSearching = search.second,
            searchError = search.third,
            suggestions = suggested,
            addBlock = block
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RankingUiState())

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
        addBlock.value = null
    }

    fun onSearchTypeChanged(type: RankedType) {
        preferredType.value = type
    }

    /** Forgets what the add sheet was showing, so it opens fresh next time. */
    fun clearSearch() {
        searchQuery.value = ""
        addBlock.value = null
    }

    fun add(item: RankableItem) {
        viewModelScope.launch { addBlock.value = repository.addEntry(rankingId, item) }
    }

    fun remove(entryId: Long) {
        viewModelScope.launch { repository.removeEntry(rankingId, entryId) }
    }

    /** Stores the order the user dragged to (entry ids, number one first). */
    fun reorder(orderedEntryIds: List<Long>) {
        viewModelScope.launch { repository.reorder(rankingId, orderedEntryIds) }
    }

    fun update(name: String, description: String?, size: Int, kind: RankingKind) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.updateRanking(rankingId, name, description, size, kind) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteRanking(rankingId)
            onDeleted()
        }
    }
}
