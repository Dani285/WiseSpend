package com.example.wisespend.ui.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wisespend.data.ExpenseRepository
import com.example.wisespend.data.entity.BudgetEntity
import com.example.wisespend.data.entity.CategoryEntity
import com.example.wisespend.data.model.BudgetWithCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class BudgetsUiState(
    val month: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val budgets: List<BudgetWithCategory> = emptyList(),
    val categories: List<CategoryEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModel(
    private val repository: ExpenseRepository
) : ViewModel() {
    private val monthYear = MutableStateFlow(
        (Calendar.getInstance().get(Calendar.MONTH) + 1) to
            Calendar.getInstance().get(Calendar.YEAR)
    )

    val uiState: StateFlow<BudgetsUiState> = monthYear.flatMapLatest { (month, year) ->
        combine(
            repository.observeBudgets(month, year),
            repository.observeCategoriesByType("EXPENSE")
        ) { budgets, categories ->
            BudgetsUiState(month = month, year = year, budgets = budgets, categories = categories)
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BudgetsUiState()
    )

    fun shiftMonth(delta: Int) {
        monthYear.update { (month, year) ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                add(Calendar.MONTH, delta)
            }
            (cal.get(Calendar.MONTH) + 1) to cal.get(Calendar.YEAR)
        }
    }

    fun saveBudget(categoryId: Long, limit: Long) {
        viewModelScope.launch {
            val (month, year) = monthYear.value
            repository.upsertBudget(
                BudgetEntity(
                    categoryId = categoryId,
                    limitAmount = limit,
                    month = month,
                    year = year
                )
            )
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch { repository.deleteBudget(id) }
    }
}
