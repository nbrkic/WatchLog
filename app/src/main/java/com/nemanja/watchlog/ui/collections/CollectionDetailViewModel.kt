package com.nemanja.watchlog.ui.collections

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.Collection
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.Movie
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.repository.CollectionRepository
import com.nemanja.watchlog.domain.repository.MovieRepository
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
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val searchResults: List<Movie> = emptyList(),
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
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val collectionId: Long = savedStateHandle.toRoute<CollectionDetailRoute>().collectionId

    private val searchQuery = MutableStateFlow("")
    private val searchResults = MutableStateFlow<List<Movie>>(emptyList())
    private val isSearching = MutableStateFlow(false)
    private val searchError = MutableStateFlow<ErrorKind?>(null)

    init {
        viewModelScope.launch {
            searchQuery
                .debounce(400)
                .distinctUntilChanged()
                .collectLatest { query ->
                    if (query.isBlank()) {
                        searchResults.value = emptyList()
                        searchError.value = null
                        isSearching.value = false
                    } else {
                        runSearch(query)
                    }
                }
        }
    }

    private suspend fun runSearch(query: String) {
        isSearching.value = true
        searchError.value = null
        movieRepository.searchMovies(query).fold(
            onSuccess = {
                searchResults.value = it.items
                isSearching.value = false
            },
            onFailure = { error ->
                searchError.value = error.errorKind()
                isSearching.value = false
            }
        )
    }

    fun retrySearch() {
        val query = searchQuery.value
        if (query.isNotBlank()) viewModelScope.launch { runSearch(query) }
    }

    val uiState: StateFlow<CollectionDetailUiState> = combine(
        collectionRepository.observeCollection(collectionId),
        searchQuery,
        searchResults,
        isSearching,
        searchError
    ) { withMovies, query, results, searching, error ->
        CollectionDetailUiState(
            collection = withMovies?.collection,
            movies = withMovies?.movies.orEmpty(),
            isLoading = false,
            searchQuery = query,
            searchResults = results,
            isSearching = searching,
            searchError = error
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CollectionDetailUiState())

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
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

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            collectionRepository.deleteCollection(collectionId)
            onDeleted()
        }
    }
}
