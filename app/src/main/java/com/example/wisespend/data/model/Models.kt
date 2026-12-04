package com.example.wisespend.data.model

import com.example.wisespend.data.entity.BudgetEntity
import com.example.wisespend.data.entity.TransactionEntity

data class TransactionWithCategory(
    val transaction: TransactionEntity,
    val categoryName: String,
    val categoryIcon: String?,
    val categoryColor: String?
)

data class CategorySpend(
    val categoryId: Long,
    val categoryName: String,
    val categoryIcon: String?,
    val categoryColor: String?,
    val total: Long
)

data class MonthlyTrend(
    val year: Int,
    val month: Int,
    val income: Long,
    val expense: Long
)

data class BudgetWithCategory(
    val budget: BudgetEntity,
    val categoryName: String,
    val categoryIcon: String?,
    val categoryColor: String?,
    val spent: Long
)

data class DashboardSummary(
    val balance: Long,
    val income: Long,
    val expense: Long,
    val transactionCount: Int
)
