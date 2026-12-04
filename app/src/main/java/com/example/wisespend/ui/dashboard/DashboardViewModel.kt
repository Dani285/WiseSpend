package com.example.wisespend.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wisespend.data.ExpenseRepository
import com.example.wisespend.data.model.CategorySpend
import com.example.wisespend.data.model.DashboardSummary
import com.example.wisespend.data.model.MonthlyTrend
import com.example.wisespend.data.model.TransactionWithCategory
import com.example.wisespend.util.DateRanges
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

enum class PeriodFilter { THIS_MONTH, ALL }

data class DashboardUiState(
    val period: PeriodFilter = PeriodFilter.THIS_MONTH,
    val summary: DashboardSummary = DashboardSummary(0, 0, 0, 0),
    val categorySpend: List<CategorySpend> = emptyList(),
    val trends: List<MonthlyTrend> = emptyList(),
    val recent: List<TransactionWithCategory> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val repository: ExpenseRepository
) : ViewModel() {
    private val period = MutableStateFlow(PeriodFilter.THIS_MONTH)

    private val rangeFlow = period.flatMapLatest { filter ->
        val start: Long?
        val end: Long?
        when (filter) {
            PeriodFilter.THIS_MONTH -> {
                val range = DateRanges.currentMonthRange()
                start = range.first
                end = range.second
            }
            PeriodFilter.ALL -> {
                start = null
                end = null
            }
        }
        combine(
            repository.observeDashboardSummary(start, end),
            repository.observeCategorySpend(start, end),
            repository.observeMonthlyTrend(),
            repository.observeRecentTransactions()
        ) { summary, spend, trends, recent ->
            DashboardUiState(
                period = filter,
                summary = summary,
                categorySpend = spend,
                trends = trends,
                recent = recent
            )
        }
    }

    val uiState: StateFlow<DashboardUiState> = rangeFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        DashboardUiState()
    )

    fun setPeriod(filter: PeriodFilter) {
        period.value = filter
    }
}
