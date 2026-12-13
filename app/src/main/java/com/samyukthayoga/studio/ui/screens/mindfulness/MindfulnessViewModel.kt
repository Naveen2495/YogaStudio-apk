package com.samyukthayoga.studio.ui.screens.mindfulness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.repository.StudioRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class MindfulnessViewModel(
    private val repository: StudioRepository
) : ViewModel() {

    private sealed interface StreamState {
        data object Loading : StreamState
        data class Ready(val items: List<MindfulnessLibraryItem>) : StreamState
        data class Error(val message: String) : StreamState
    }

    private val retryTrigger = MutableStateFlow(0)
    private val selectedType = MutableStateFlow<MindfulnessMediaType?>(null)
    private val selectedCategory = MutableStateFlow(MindfulnessLibraryCatalog.CATEGORY_ALL)
    private val searchQuery = MutableStateFlow("")

    private val streamFlow = retryTrigger.flatMapLatest {
        repository.observeMindfulnessMaterials()
            .map<_, StreamState> { entities ->
                StreamState.Ready(entities.map(MindfulnessLibraryCatalog::fromEntity))
            }
            .onStart { emit(StreamState.Loading) }
            .catch { error ->
                emit(
                    StreamState.Error(
                        error.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Unable to sync mindfulness sessions from the studio right now."
                    )
                )
            }
    }

    val uiState: StateFlow<MindfulnessLibraryUiState> = combine(
        streamFlow,
        selectedType,
        selectedCategory,
        searchQuery
    ) { stream, typeFilter, categoryFilter, rawQuery ->
        when (stream) {
            StreamState.Loading -> MindfulnessLibraryUiState(
                selectedType = typeFilter,
                selectedCategory = categoryFilter,
                searchQuery = rawQuery,
                isLoading = true,
                errorMessage = null
            )

            is StreamState.Error -> MindfulnessLibraryUiState(
                selectedType = typeFilter,
                selectedCategory = categoryFilter,
                searchQuery = rawQuery,
                isLoading = false,
                errorMessage = stream.message
            )

            is StreamState.Ready -> {
                val allItems = stream.items
                val normalizedQuery = rawQuery.trim().lowercase(Locale.ENGLISH)

                val extraCategories = allItems
                    .map { it.category.trim() }
                    .filter { it.isNotBlank() && it !in MindfulnessLibraryCatalog.DEFAULT_CATEGORIES }
                    .distinct()
                    .sorted()
                val categories = MindfulnessLibraryCatalog.DEFAULT_CATEGORIES + extraCategories

                val filtered = allItems.filter { item ->
                    val matchesType = typeFilter == null || item.mediaType == typeFilter
                    val matchesCategory = categoryFilter == MindfulnessLibraryCatalog.CATEGORY_ALL ||
                        item.category.equals(categoryFilter, ignoreCase = true)
                    val matchesQuery = normalizedQuery.isBlank() ||
                        item.searchableText.contains(normalizedQuery)
                    matchesType && matchesCategory && matchesQuery
                }

                var audio = 0
                var video = 0
                var image = 0
                var article = 0
                var guide = 0
                for (item in allItems) {
                    when (item.mediaType) {
                        MindfulnessMediaType.AUDIO -> audio++
                        MindfulnessMediaType.VIDEO -> video++
                        MindfulnessMediaType.IMAGE -> image++
                        MindfulnessMediaType.ARTICLE -> article++
                        MindfulnessMediaType.GUIDE -> guide++
                    }
                }

                MindfulnessLibraryUiState(
                    items = allItems,
                    filteredItems = filtered,
                    availableCategories = categories,
                    selectedType = typeFilter,
                    selectedCategory = if (categoryFilter in categories) categoryFilter else MindfulnessLibraryCatalog.CATEGORY_ALL,
                    searchQuery = rawQuery,
                    isLoading = false,
                    errorMessage = null,
                    audioCount = audio,
                    videoCount = video,
                    imageCount = image,
                    articleCount = article,
                    guideCount = guide
                )
            }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MindfulnessLibraryUiState()
        )

    fun selectType(type: MindfulnessMediaType?) {
        selectedType.value = if (selectedType.value == type) null else type
    }

    fun selectCategory(category: String) {
        selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun clearFilters() {
        selectedType.value = null
        selectedCategory.value = MindfulnessLibraryCatalog.CATEGORY_ALL
        searchQuery.value = ""
    }

    fun retrySync() {
        retryTrigger.value += 1
    }

    class Factory(private val repository: StudioRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MindfulnessViewModel(repository) as T
        }
    }
}
