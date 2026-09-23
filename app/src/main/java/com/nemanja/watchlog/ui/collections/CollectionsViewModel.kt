package com.nemanja.watchlog.ui.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nemanja.watchlog.domain.model.Collection
import com.nemanja.watchlog.domain.repository.CollectionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CollectionsUiState(
    val collections: List<Collection> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class CollectionsViewModel @Inject constructor(
    private val collectionRepository: CollectionRepository
) : ViewModel() {

    val uiState: StateFlow<CollectionsUiState> = collectionRepository.observeCollections()
        .map { CollectionsUiState(collections = it, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CollectionsUiState())

    fun createCollection(name: String, description: String?) {
        if (name.isBlank()) return
        viewModelScope.launch { collectionRepository.createCollection(name.trim(), description?.trim()?.ifBlank { null }) }
    }
}
