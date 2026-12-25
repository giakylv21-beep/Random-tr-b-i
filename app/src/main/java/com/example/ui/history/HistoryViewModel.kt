package com.example.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PickHistoryEntity
import com.example.data.PickHistoryRepository
import com.example.data.PickStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryStats(
    val total: Int = 0,
    val answered: Int = 0,
    val bonus: Int = 0,
)

data class HistoryUiState(
    val allRecords: List<PickHistoryEntity> = emptyList(),
    val filteredRecords: List<PickHistoryEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: PickStatus? = null,
    val stats: HistoryStats = HistoryStats(),
)

class HistoryViewModel(
    private val repository: PickHistoryRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow<PickStatus?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(
        repository.allRecords,
        _searchQuery,
        _selectedFilter
    ) { records, query, filter ->
        val normalizedQuery = query.trim().lowercase()
        val filtered = records.filter { item ->
            val matchesFilter = filter == null || item.status == filter.storageKey
            val matchesQuery = normalizedQuery.isEmpty() ||
                item.displayName.lowercase().contains(normalizedQuery) ||
                item.aiLabel.lowercase().contains(normalizedQuery) ||
                item.seatPosition.lowercase().contains(normalizedQuery) ||
                item.subject.lowercase().contains(normalizedQuery) ||
                item.className.lowercase().contains(normalizedQuery)
            matchesFilter && matchesQuery
        }
        HistoryUiState(
            allRecords = records,
            filteredRecords = filtered,
            searchQuery = query,
            selectedFilter = filter,
            stats = HistoryStats(
                total = records.size,
                answered = records.count { it.status == PickStatus.ANSWERED.storageKey || it.status == PickStatus.BONUS.storageKey },
                bonus = records.count { it.status == PickStatus.BONUS.storageKey },
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HistoryUiState()
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterSelected(status: PickStatus?) {
        _selectedFilter.value = status
    }

    fun updateRecord(entity: PickHistoryEntity, newName: String, newStatus: PickStatus) {
        viewModelScope.launch {
            repository.update(
                entity.copy(
                    displayName = newName.trim().ifBlank { entity.aiLabel },
                    status = newStatus.storageKey
                )
            )
        }
    }

    fun deleteRecord(entity: PickHistoryEntity) {
        viewModelScope.launch {
            repository.delete(entity)
        }
    }

    fun clearAll() {
        val current = uiState.value.allRecords
        viewModelScope.launch {
            repository.clearAll(current)
        }
    }
}
