package com.nemanja.watchlog.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.FavoriteItem
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.model.topPeople
import com.nemanja.watchlog.domain.repository.FavoriteRepository
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.PeopleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TOP_PEOPLE = 5

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val favoriteRepository: FavoriteRepository,
    peopleRepository: PeopleRepository,
    movieRepository: MovieRepository
) : ViewModel() {

    private val genreNames = MutableStateFlow<Map<Int, String>>(emptyMap())

    init {
        viewModelScope.launch {
            movieRepository.getGenres().onSuccess { genres ->
                genreNames.value = genres.associate { it.id to it.name }
            }
        }
    }

    val uiState: StateFlow<FavoritesUiState> = combine(
        favoriteRepository.observeFavorites(),
        genreNames,
        peopleRepository.observeAll()
    ) { items, names, people ->
        val movieIds = items.mapTo(HashSet()) { it.movie.id }
        FavoritesUiState(
            items = items,
            topGenres = topGenres(items, names),
            // One director per film is a real signal; an actor only counts once they recur across favorites.
            topDirectors = topPeople(movieIds, people, PersonRole.DIRECTOR, limit = TOP_PEOPLE),
            topActors = topPeople(movieIds, people, PersonRole.ACTOR, limit = TOP_PEOPLE, minMovies = 2),
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FavoritesUiState())

    private fun topGenres(items: List<FavoriteItem>, names: Map<Int, String>): List<Pair<String, Int>> =
        items
            .flatMap { it.movie.genreIds }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .mapNotNull { (id, count) -> names[id]?.let { it to count } }
            .take(5)

    fun remove(movieId: Int) {
        viewModelScope.launch { favoriteRepository.removeFavorite(movieId) }
    }
}
