package com.nemanja.watchlog.ui.person

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.domain.model.PersonDetails
import com.nemanja.watchlog.domain.model.PersonRole
import com.nemanja.watchlog.domain.model.errorKind
import com.nemanja.watchlog.domain.repository.PersonRepository
import com.nemanja.watchlog.ui.navigation.PersonRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PersonUiState {
    data object Loading : PersonUiState
    data class Failed(val kind: ErrorKind) : PersonUiState
    data class Loaded(val person: PersonDetails) : PersonUiState
}

@HiltViewModel
class PersonViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PersonRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<PersonRoute>()
    private val personId: Int = route.personId

    /** Whether the page lists what the person acted in or what they directed, by where it was opened from. */
    val role: PersonRole = PersonRole.entries.firstOrNull { it.name == route.role } ?: PersonRole.ACTOR

    private val _uiState = MutableStateFlow<PersonUiState>(PersonUiState.Loading)
    val uiState: StateFlow<PersonUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = PersonUiState.Loading
            _uiState.value = repository.getPersonDetails(personId).fold(
                onSuccess = { PersonUiState.Loaded(it) },
                onFailure = { PersonUiState.Failed(it.errorKind()) }
            )
        }
    }
}
