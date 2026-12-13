package com.samyukthayoga.studio.ui.screens.studymaterials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.samyukthayoga.studio.data.model.StudyMaterialEntity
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class StudyMaterialsViewModel(
    private val repository: StudioRepository
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)
    private val selectedTypeFlow = MutableStateFlow<StudyMediaType?>(null)
    private val selectedCategoryFlow = MutableStateFlow(StudyMaterialCatalog.CATEGORY_ALL)
    private val searchQueryFlow = MutableStateFlow("")
    private val errorMessageFlow = MutableStateFlow<String?>(null)
    private val cloudLoadedFlow = MutableStateFlow(false)

    private val cloudItemsFlow = retryTrigger.flatMapLatest {
        repository.observeStudyMaterials()
            .onStart { cloudLoadedFlow.value = false }
            .onEach { cloudLoadedFlow.value = true }
            .catch { error ->
                cloudLoadedFlow.value = true
                errorMessageFlow.value = error.message ?: "Unable to sync cloud study materials."
                emit(emptyList())
            }
    }

    val uiState: StateFlow<StudyMaterialsUiState> = combine(
        cloudItemsFlow,
        selectedTypeFlow,
        selectedCategoryFlow,
        searchQueryFlow,
        cloudLoadedFlow,
        errorMessageFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val cloudEntities = values[0] as List<StudyMaterialEntity>
        val typeFilter = values[1] as StudyMediaType?
        val categoryFilter = values[2] as String
        val query = values[3] as String
        val loaded = values[4] as Boolean
        val error = values[5] as String?

        val cloudItems = cloudEntities
            .map(StudyMaterialCatalog::fromFirestoreEntity)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAtEpochMs }

        var videos = 0
        var images = 0
        var audios = 0
        var articles = 0
        var guides = 0
        for (item in cloudItems) {
            when (item.mediaType) {
                StudyMediaType.VIDEO -> videos++
                StudyMediaType.IMAGE -> images++
                StudyMediaType.AUDIO -> audios++
                StudyMediaType.ARTICLE -> articles++
                StudyMediaType.GUIDE -> guides++
            }
        }

        val extraCategories = cloudItems
            .map { it.category.trim() }
            .filter { it.isNotBlank() && it !in StudyMaterialCatalog.TOPIC_CATEGORIES && it != StudyMaterialCatalog.CATEGORY_ALL }
            .distinct()
            .sorted()
        val allCategories = listOf(StudyMaterialCatalog.CATEGORY_ALL) + StudyMaterialCatalog.TOPIC_CATEGORIES + extraCategories

        val filtered = StudyMaterialCatalog.filterItems(
            items = cloudItems,
            mediaType = typeFilter,
            category = categoryFilter,
            query = query
        )

        StudyMaterialsUiState(
            allItems = cloudItems,
            filteredItems = filtered,
            availableCategories = allCategories,
            videoCount = videos,
            imageCount = images,
            audioCount = audios,
            articleCount = articles,
            guideCount = guides,
            selectedTypeFilter = typeFilter,
            selectedCategory = if (categoryFilter in allCategories) categoryFilter else StudyMaterialCatalog.CATEGORY_ALL,
            searchQuery = query,
            isLoading = !loaded,
            errorMessage = error
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StudyMaterialsUiState(isLoading = true)
        )

    fun setTypeFilter(type: StudyMediaType?) {
        selectedTypeFlow.value = if (selectedTypeFlow.value == type) null else type
    }

    fun setCategoryFilter(category: String) {
        selectedCategoryFlow.value = category
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun clearFilters() {
        selectedTypeFlow.value = null
        selectedCategoryFlow.value = StudyMaterialCatalog.CATEGORY_ALL
        searchQueryFlow.value = ""
    }

    fun retrySync() {
        retryTrigger.value += 1
    }

    fun clearError() {
        errorMessageFlow.value = null
    }

    class Factory(
        private val repository: StudioRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudyMaterialsViewModel(repository) as T
        }
    }
}
