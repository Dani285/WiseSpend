package com.example.wisespend.data.entity

data class SavingsGoalEntity(
    val goalId: Long = 0,
    val name: String,
    val targetAmount: Long,
    val currentAmount: Long = 0,
    val deadline: Long? = null
)
