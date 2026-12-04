package com.example.wisespend.data.entity

data class CategoryEntity(
    val categoryId: Long = 0,
    val name: String,
    val icon: String?,
    val color: String?,
    val type: String
)
