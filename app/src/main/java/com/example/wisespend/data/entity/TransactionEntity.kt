package com.example.wisespend.data.entity

data class TransactionEntity(
    val transactionId: Long = 0,
    val amount: Long,
    val type: String,
    val categoryId: Long,
    val description: String? = null,
    val date: Long,
    val isRecurring: Int = 0,
    val merchant: String? = null
)
