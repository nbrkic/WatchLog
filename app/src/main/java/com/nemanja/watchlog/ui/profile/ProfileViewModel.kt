package com.nemanja.watchlog.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.repository.MovieRepository
import com.nemanja.watchlog.domain.repository.WatchedRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val totalWatched: Int = 0,
    val averageRating: Double? = null,
    val favoriteGenre: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val watchedRepository: WatchedRepository,
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val genreNames = MutableStateFlow<Map<Int, String>>(emptyMap())

    init {
        viewModelScope.launch {
            movieRepository.getGenres().onSuccess { genres ->
                genreNames.value = genres.associate { it.id to it.name }
            }
        }
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        watchedRepository.observeHistory(),
        genreNames
    ) { history, names ->
        val ratings = history.mapNotNull { it.rating }
        val favoriteGenreId = history
            .flatMap { it.movie.genreIds }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        ProfileUiState(
            totalWatched = history.size,
            averageRating = if (ratings.isNotEmpty()) ratings.average() else null,
            favoriteGenre = favoriteGenreId?.let { names[it] }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProfileUiState())
}
