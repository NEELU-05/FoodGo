package com.foodgo.app.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.foodgo.app.data.repository.CatalogRepository
import com.foodgo.app.domain.model.CatalogSearchResult
import com.foodgo.app.domain.usecase.SearchCatalogUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val recentQueries: List<String> = DEFAULT_SUGGESTIONS,
    val result: CatalogSearchResult = CatalogSearchResult()
) {
    companion object {
        val DEFAULT_SUGGESTIONS = listOf("Biryani", "Momos", "North Indian", "Chinese", "Pizza", "Rolls")
    }
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    catalogRepository: CatalogRepository,
    private val searchCatalogUseCase: SearchCatalogUseCase
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _recent = MutableStateFlow(SearchUiState.DEFAULT_SUGGESTIONS)

    val uiState: StateFlow<SearchUiState> = combine(
        _query,
        _recent,
        catalogRepository.observeRestaurants(),
        catalogRepository.observeAllFoodItems(),
        catalogRepository.observeAllCategories()
    ) { q, recent, restaurants, foods, categories ->
        SearchUiState(
            query = q,
            recentQueries = recent,
            result = searchCatalogUseCase(q, restaurants, foods, categories)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun onQueryChanged(value: String) {
        _query.value = value
    }

    fun selectSuggestion(suggestion: String) {
        _query.value = suggestion
        val updated = (listOf(suggestion) + _recent.value).distinct().take(6)
        _recent.value = updated
    }
}
