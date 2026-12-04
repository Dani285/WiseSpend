package com.example.wisespend.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wisespend.data.ExpenseRepository
import com.example.wisespend.data.model.TransactionWithCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TxFilter { ALL, EXPENSE, INCOME }

data class TransactionsUiState(
    val query: String = "",
    val filter: TxFilter = TxFilter.ALL,
    val items: List<TransactionWithCategory> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModel(
    private val repository: ExpenseRepository
) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(TxFilter.ALL)

    val uiState: StateFlow<TransactionsUiState> = combine(query, filter) { q, f ->
        q to f
    }.flatMapLatest { (q, f) ->
        repository.observeTransactions(q, f.name).map { items ->
            TransactionsUiState(query = q, filter = f, items = items)
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        TransactionsUiState()
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: TxFilter) {
        filter.value = value
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteTransaction(id) }
    }
}
