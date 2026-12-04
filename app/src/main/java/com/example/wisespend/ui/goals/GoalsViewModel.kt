package com.example.wisespend.ui.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.wisespend.data.ExpenseRepository
import com.example.wisespend.data.entity.SavingsGoalEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GoalsViewModel(
    private val repository: ExpenseRepository
) : ViewModel() {
    val goals: StateFlow<List<SavingsGoalEntity>> = repository.observeGoals().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    fun saveGoal(goal: SavingsGoalEntity) {
        viewModelScope.launch { repository.upsertGoal(goal) }
    }

    fun contribute(goalId: Long, amount: Long) {
        viewModelScope.launch { repository.addToGoal(goalId, amount) }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch { repository.deleteGoal(id) }
    }
}
