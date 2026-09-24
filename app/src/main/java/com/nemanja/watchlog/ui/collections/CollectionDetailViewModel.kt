package com.nemanja.watchlog.ui.collections

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.Collection
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.TvShow
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.repository.CollectionRepository
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.TvRepository
import com.nemanja.watchlog.ui.common.MediaKind
import com.nemanja.watchlog.ui.navigation.CollectionDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CollectionDetailUiState(
    val collection: Collection? = null,
    val movies: List<Movie> = emptyList(),
    val shows: List<TvShow> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    /** Which catalog the search field looks in; the shelf itself always shows movies and shows together. */
    val searchKind: MediaKind = MediaKind.MOVIES,
    val movieResults: List<Movie> = emptyList(),
    val showResults: List<TvShow> = emptyList(),
    val isSearching: Boolean = false,
    val searchError: ErrorKind? = null
) {
    val isSearchActive: Boolean get() = searchQuery.isNotBlank()
}

@OptIn(FlowPreview::class)
@HiltViewModel
class CollectionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val collectionRepository: CollectionRepository,
    private val movieRepository: MovieRepository,
    private val tvRepository: TvRepository
) : ViewModel() {

    private val collectionId: Long = savedStateHandle.toRoute<CollectionDetailRoute>().collectionId

    private val searchQuery = MutableStateFlow("")
    private val searchKind = MutableStateFlow(MediaKind.MOVIES)
    private val movieResults = MutableStateFlow<List<Movie>>(emptyList())
    private val showResults = MutableStateFlow<List<TvShow>>(emptyList())
    private val isSearching = MutableStateFlow(false)
    private val searchError = MutableStateFlow<ErrorKind?>(null)

    init {
        viewModelScope.launch {
            // Typing is debounced; switching between Movies and Shows searches again straight away.
            combine(searchQuery.debounce(400).distinctUntilChanged(), searchKind) { query, kind -> query to kind }
                .collectLatest { (query, kind) ->
                    if (query.isBlank()) {
                        movieResults.value = emptyList()
                        showResults.value = emptyList()
                        searchError.value = null
                        isSearching.value = false
                    } else {
                        runSearch(query, kind)
                    }
                }
        }
    }

    private suspend fun runSearch(query: String, kind: MediaKind) {
        isSearching.value = true
        searchError.value = null
        val failure = when (kind) {
            MediaKind.MOVIES -> movieRepository.searchMovies(query).fold(
                onSuccess = { movieResults.value = it.items; null },
                onFailure = { it }
            )

            MediaKind.SHOWS -> tvRepository.searchShows(query).fold(
                onSuccess = { showResults.value = it.items; null },
                onFailure = { it }
            )
        }
        failure?.let { searchError.value = it.errorKind() }
        isSearching.value = false
    }

    fun retrySearch() {
        val query = searchQuery.value
        if (query.isNotBlank()) viewModelScope.launch { runSearch(query, searchKind.value) }
    }

    val uiState: StateFlow<CollectionDetailUiState> = combine(
        collectionRepository.observeCollection(collectionId),
        searchQuery,
        searchKind,
        combine(movieResults, showResults) { movies, shows -> movies to shows },
        combine(isSearching, searchError) { searching, error -> searching to error }
    ) { withItems, query, kind, results, status ->
        CollectionDetailUiState(
            collection = withItems?.collection,
            movies = withItems?.movies.orEmpty(),
            shows = withItems?.shows.orEmpty(),
            isLoading = false,
            searchQuery = query,
            searchKind = kind,
            movieResults = results.first,
            showResults = results.second,
            isSearching = status.first,
            searchError = status.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CollectionDetailUiState())

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onSearchKindChanged(kind: MediaKind) {
        searchKind.value = kind
    }

    fun rename(name: String, description: String?) {
        viewModelScope.launch { collectionRepository.renameCollection(collectionId, name, description) }
    }

    fun addMovie(movie: Movie) {
        viewModelScope.launch { collectionRepository.addMovieToCollection(collectionId, movie) }
    }

    fun removeMovie(movieId: Int) {
        viewModelScope.launch { collectionRepository.removeMovieFromCollection(collectionId, movieId) }
    }

    fun addShow(show: TvShow) {
        viewModelScope.launch { collectionRepository.addShowToCollection(collectionId, show) }
    }

    fun removeShow(showId: Int) {
        viewModelScope.launch { collectionRepository.removeShowFromCollection(collectionId, showId) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            collectionRepository.deleteCollection(collectionId)
            onDeleted()
        }
    }
}
