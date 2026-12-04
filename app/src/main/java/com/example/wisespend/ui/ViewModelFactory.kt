package com.example.wisespend.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.wisespend.data.ExpenseRepository
import com.example.wisespend.ui.budgets.BudgetsViewModel
import com.example.wisespend.ui.dashboard.DashboardViewModel
import com.example.wisespend.ui.goals.GoalsViewModel
import com.example.wisespend.ui.transactions.AddEditTransactionViewModel
import com.example.wisespend.ui.transactions.TransactionsViewModel

class ViewModelFactory(
    private val repository: ExpenseRepository,
    private val transactionId: Long? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(repository) as T
            modelClass.isAssignableFrom(TransactionsViewModel::class.java) ->
                TransactionsViewModel(repository) as T
            modelClass.isAssignableFrom(AddEditTransactionViewModel::class.java) ->
                AddEditTransactionViewModel(repository, transactionId) as T
            modelClass.isAssignableFrom(BudgetsViewModel::class.java) ->
                BudgetsViewModel(repository) as T
            modelClass.isAssignableFrom(GoalsViewModel::class.java) ->
                GoalsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
