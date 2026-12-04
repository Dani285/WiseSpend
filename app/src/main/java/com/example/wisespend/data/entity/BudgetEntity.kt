package com.example.wisespend.data.entity

data class BudgetEntity(
    val budgetId: Long = 0,
    val categoryId: Long,
    val limitAmount: Long,
    val month: Int,
    val year: Int
)
