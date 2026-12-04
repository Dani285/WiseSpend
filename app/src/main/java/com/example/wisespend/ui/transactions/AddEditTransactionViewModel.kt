package com.example.wisespend.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wisespend.data.ExpenseRepository
import com.example.wisespend.data.entity.CategoryEntity
import com.example.wisespend.data.entity.TransactionEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddEditUiState(
    val transactionId: Long = 0,
    val amount: String = "",
    val type: String = "EXPENSE",
    val categoryId: Long? = null,
    val description: String = "",
    val merchant: String = "",
    val date: Long = System.currentTimeMillis(),
    val isRecurring: Boolean = false,
    val categories: List<CategoryEntity> = emptyList(),
    val isEdit: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
    val saving: Boolean = false
)

class AddEditTransactionViewModel(
    private val repository: ExpenseRepository,
    private val existingId: Long?
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        AddEditUiState(
            isEdit = existingId != null && existingId != 0L,
            transactionId = existingId ?: 0L
        )
    )
    val uiState: StateFlow<AddEditUiState> = _uiState.asStateFlow()

    private var categoriesJob: Job? = null

    init {
        observeCategories("EXPENSE")
        if (existingId != null && existingId != 0L) {
            viewModelScope.launch {
                val tx = repository.getTransaction(existingId) ?: return@launch
                _uiState.update {
                    it.copy(
                        transactionId = tx.transactionId,
                        amount = tx.amount.toString(),
                        type = tx.type,
                        categoryId = tx.categoryId,
                        description = tx.description.orEmpty(),
                        merchant = tx.merchant.orEmpty(),
                        date = tx.date,
                        isRecurring = tx.isRecurring == 1,
                        isEdit = true
                    )
                }
                observeCategories(tx.type)
            }
        }
    }

    private fun observeCategories(type: String) {
        categoriesJob?.cancel()
        categoriesJob = viewModelScope.launch {
            repository.observeCategoriesByType(type).collect { cats ->
                _uiState.update { state ->
                    val selected = when {
                        state.categoryId != null && cats.any { it.categoryId == state.categoryId } ->
                            state.categoryId
                        else -> cats.firstOrNull()?.categoryId
                    }
                    state.copy(categories = cats, categoryId = selected)
                }
            }
        }
    }

    fun setAmount(value: String) = _uiState.update {
        it.copy(amount = value.filter { ch -> ch.isDigit() }, error = null)
    }

    fun setType(type: String) {
        _uiState.update { it.copy(type = type, categoryId = null, error = null) }
        observeCategories(type)
    }

    fun setCategory(id: Long) = _uiState.update { it.copy(categoryId = id, error = null) }
    fun setDescription(value: String) = _uiState.update { it.copy(description = value) }
    fun setMerchant(value: String) = _uiState.update { it.copy(merchant = value) }
    fun setDate(value: Long) = _uiState.update { it.copy(date = value) }
    fun setRecurring(value: Boolean) = _uiState.update { it.copy(isRecurring = value) }

    fun save() {
        viewModelScope.launch {
            val state = _uiState.value
            val amount = state.amount.toLongOrNull()
            val categoryId = state.categoryId
            if (amount == null || amount <= 0) {
                _uiState.update { it.copy(error = "Enter a valid amount") }
                return@launch
            }
            if (categoryId == null) {
                _uiState.update { it.copy(error = "Pick a category") }
                return@launch
            }
            _uiState.update { it.copy(saving = true, error = null) }
            runCatching {
                repository.upsertTransaction(
                    TransactionEntity(
                        transactionId = state.transactionId,
                        amount = amount,
                        type = state.type,
                        categoryId = categoryId,
                        description = state.description.ifBlank { null },
                        date = state.date,
                        isRecurring = if (state.isRecurring) 1 else 0,
                        merchant = state.merchant.ifBlank { null }
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(saved = true, saving = false, error = null) }
            }.onFailure { e ->
                _uiState.update {
                    it.copy(saving = false, error = e.message ?: "Could not save transaction")
                }
            }
        }
    }
}
